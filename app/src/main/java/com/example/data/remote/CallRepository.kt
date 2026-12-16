package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.model.CallSession
import com.example.data.model.IceCandidateRecord
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class CallRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(context.applicationContext.getString(R.string.firestore_database_id))
    )

    private fun requireUid(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Authentication required")

    fun observeMyCalls(uid: String): Flow<List<CallSession>> =
        db.collection("call_sessions")
            .whereArrayContains("participantUids", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(CallSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { error ->
                val fsErr = unwrapFirestoreError(error)
                if (fsErr == null && error is CancellationException) throw error
                val ex = fsErr ?: (error as? Exception)
                if (ex != null && auth.currentUser?.uid == uid) {
                    handleFirestoreError(ex, OperationType.LIST, "call_sessions")
                }
                throw error
            }

    fun observeCall(callId: String): Flow<CallSession?> =
        db.collection("call_sessions").document(callId)
            .snapshots()
            .map { snap ->
                if (snap.exists()) snap.toObject(CallSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                else null
            }
            .catch { error ->
                val fsErr = unwrapFirestoreError(error)
                if (fsErr == null && error is CancellationException) throw error
                throw error
            }

    fun observeIceCandidates(callId: String, uid: String): Flow<List<IceCandidateRecord>> =
        db.collection("call_sessions").document(callId)
            .collection("candidates")
            .whereArrayContains("participantUids", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(IceCandidateRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val fsErr = unwrapFirestoreError(error)
                if (fsErr == null && error is CancellationException) throw error
                throw error
            }

    suspend fun startCallSession(
        callerName: String,
        calleeId: String,
        calleeName: String,
        offerSdp: String
    ): Result<String> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val callId = "call_${UUID.randomUUID().toString().replace("-", "").take(18)}"
        return try {
            db.collection("call_sessions").document(callId).set(
                mapOf(
                    "callerId" to uid,
                    "callerName" to callerName.take(60),
                    "calleeId" to calleeId,
                    "calleeName" to calleeName.take(60),
                    "participantUids" to listOf(uid, calleeId),
                    "status" to "ringing",
                    "offerSdp" to offerSdp.take(20000),
                    "durationSeconds" to 0L,
                    "startedAtMillis" to System.currentTimeMillis(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(callId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "call_sessions/$callId")
            Result.failure(e)
        }
    }

    suspend fun acceptCall(callId: String, answerSdp: String): Result<Unit> {
        try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        return try {
            db.collection("call_sessions").document(callId).update(
                mapOf(
                    "status" to "accepted",
                    "answerSdp" to answerSdp.take(20000),
                    "startedAtMillis" to System.currentTimeMillis(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "call_sessions/$callId")
            Result.failure(e)
        }
    }

    suspend fun updateCallStatus(callId: String, status: String, durationSeconds: Long = 0L): Result<Unit> {
        try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        return try {
            db.collection("call_sessions").document(callId).update(
                mapOf(
                    "status" to status,
                    "durationSeconds" to durationSeconds.coerceAtLeast(0L),
                    "endedAtMillis" to System.currentTimeMillis(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "call_sessions/$callId")
            Result.failure(e)
        }
    }

    suspend fun addIceCandidate(
        callId: String,
        participantUids: List<String>,
        sdpMid: String,
        sdpMLineIndex: Int,
        candidate: String
    ) {
        val uid = auth.currentUser?.uid ?: return
        val candId = "ice_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        try {
            db.collection("call_sessions").document(callId)
                .collection("candidates").document(candId)
                .set(
                    mapOf(
                        "senderId" to uid,
                        "participantUids" to participantUids,
                        "sdpMid" to sdpMid.take(64),
                        "sdpMLineIndex" to sdpMLineIndex.coerceAtLeast(0),
                        "candidate" to candidate.take(2000),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
        } catch (_: Exception) {}
    }
}
