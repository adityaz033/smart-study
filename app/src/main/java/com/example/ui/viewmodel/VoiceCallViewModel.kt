package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AppConfig
import com.example.data.model.CallSession
import com.example.data.remote.CallRepository
import com.example.webrtc.VoiceCallManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ActiveCallUiState(
    val session: CallSession? = null,
    val connectionState: String = "IDLE",
    val muted: Boolean = false,
    val speakerOn: Boolean = false,
    val elapsedSeconds: Long = 0L,
    val error: String? = null
)

class VoiceCallViewModel(
    private val callRepo: CallRepository,
    val currentUserId: String
) : ViewModel() {

    private val _activeCall = MutableStateFlow(ActiveCallUiState())
    val activeCall: StateFlow<ActiveCallUiState> = _activeCall.asStateFlow()

    private var rtcManager: VoiceCallManager? = null
    private var sessionJob: Job? = null
    private var iceJob: Job? = null
    private var timerJob: Job? = null
    private val processedIceIds = mutableSetOf<String>()
    private var appliedRemoteAnswer = false

    fun startOutgoingCall(
        context: Context,
        appConfig: AppConfig,
        callerName: String,
        calleeId: String,
        calleeName: String
    ) {
        cleanupRtc()
        _activeCall.value = ActiveCallUiState(connectionState = "INITIALIZING")
        var activeCallId = ""
        val participants = listOf(currentUserId, calleeId)

        rtcManager = VoiceCallManager(
            context = context,
            stunUrl = appConfig.stunUrl,
            turnUrl = appConfig.turnUrl,
            onLocalIceCandidate = { cand ->
                if (activeCallId.isNotBlank()) {
                    viewModelScope.launch {
                        callRepo.addIceCandidate(activeCallId, participants, cand.sdpMid ?: "", cand.sdpMLineIndex, cand.sdp)
                    }
                }
            },
            onConnectionStateChanged = { state ->
                _activeCall.value = _activeCall.value.copy(connectionState = state)
            }
        )

        rtcManager?.createOffer(
            onSuccess = { sdp ->
                viewModelScope.launch {
                    val res = callRepo.startCallSession(callerName, calleeId, calleeName, sdp)
                    res.fold(
                        onSuccess = { callId ->
                            activeCallId = callId
                            observeActiveSession(callId, isCaller = true)
                        },
                        onFailure = { err ->
                            _activeCall.value = ActiveCallUiState(error = err.message ?: "Call setup failed")
                            cleanupRtc()
                        }
                    )
                }
            },
            onFailure = { err ->
                _activeCall.value = ActiveCallUiState(error = err)
                cleanupRtc()
            }
        )
    }

    fun acceptIncomingCall(context: Context, appConfig: AppConfig, session: CallSession) {
        cleanupRtc()
        _activeCall.value = ActiveCallUiState(session = session, connectionState = "CONNECTING")
        rtcManager = VoiceCallManager(
            context = context,
            stunUrl = appConfig.stunUrl,
            turnUrl = appConfig.turnUrl,
            onLocalIceCandidate = { cand ->
                viewModelScope.launch {
                    callRepo.addIceCandidate(session.id, session.participantUids, cand.sdpMid ?: "", cand.sdpMLineIndex, cand.sdp)
                }
            },
            onConnectionStateChanged = { state ->
                _activeCall.value = _activeCall.value.copy(connectionState = state)
            }
        )

        rtcManager?.handleOfferAndCreateAnswer(
            offerSdp = session.offerSdp,
            onSuccess = { answerSdp ->
                viewModelScope.launch {
                    callRepo.acceptCall(session.id, answerSdp)
                    observeActiveSession(session.id, isCaller = false)
                    startDurationTimer()
                }
            },
            onFailure = { err ->
                _activeCall.value = ActiveCallUiState(error = err)
                cleanupRtc()
            }
        )
    }

    fun rejectIncomingCall(callId: String) {
        viewModelScope.launch {
            callRepo.updateCallStatus(callId, "rejected", 0L)
        }
        cleanupRtc()
        _activeCall.value = ActiveCallUiState()
    }

    fun endActiveCall() {
        val current = _activeCall.value.session
        val duration = _activeCall.value.elapsedSeconds
        if (current != null) {
            val nextStatus = if (current.status == "ringing" && current.callerId == currentUserId) "missed" else "ended"
            viewModelScope.launch {
                callRepo.updateCallStatus(current.id, nextStatus, duration)
            }
        }
        cleanupRtc()
        _activeCall.value = ActiveCallUiState()
    }

    fun toggleMute() {
        val next = !_activeCall.value.muted
        rtcManager?.setMuted(next)
        _activeCall.value = _activeCall.value.copy(muted = next)
    }

    fun toggleSpeaker() {
        val next = !_activeCall.value.speakerOn
        rtcManager?.setSpeakerphone(next)
        _activeCall.value = _activeCall.value.copy(speakerOn = next)
    }

    fun dismissError() {
        _activeCall.value = ActiveCallUiState()
    }

    private fun observeActiveSession(callId: String, isCaller: Boolean) {
        sessionJob?.cancel()
        sessionJob = viewModelScope.launch {
            callRepo.observeCall(callId).collect { session ->
                if (session == null) return@collect
                _activeCall.value = _activeCall.value.copy(session = session)
                if (isCaller && session.status == "accepted" && session.answerSdp.isNotBlank() && !appliedRemoteAnswer) {
                    appliedRemoteAnswer = true
                    rtcManager?.applyRemoteAnswer(session.answerSdp)
                    startDurationTimer()
                }
                if (session.status in listOf("rejected", "ended", "missed")) {
                    cleanupRtc()
                    _activeCall.value = ActiveCallUiState()
                }
            }
        }

        iceJob?.cancel()
        iceJob = viewModelScope.launch {
            callRepo.observeIceCandidates(callId, currentUserId).collect { records ->
                for (rec in records) {
                    if (rec.senderId != currentUserId && processedIceIds.add(rec.id)) {
                        rtcManager?.addRemoteIceCandidate(rec.sdpMid, rec.sdpMLineIndex.toInt(), rec.candidate)
                    }
                }
            }
        }
    }

    private fun startDurationTimer() {
        if (timerJob != null) return
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                _activeCall.value = _activeCall.value.copy(elapsedSeconds = _activeCall.value.elapsedSeconds + 1L)
            }
        }
    }

    private fun cleanupRtc() {
        sessionJob?.cancel()
        iceJob?.cancel()
        timerJob?.cancel()
        sessionJob = null
        iceJob = null
        timerJob = null
        processedIceIds.clear()
        appliedRemoteAnswer = false
        rtcManager?.release()
        rtcManager = null
    }

    override fun onCleared() {
        super.onCleared()
        cleanupRtc()
    }
}
