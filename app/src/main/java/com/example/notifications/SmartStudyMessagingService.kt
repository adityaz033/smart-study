package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.AppPreferences
import com.example.data.local.SecretChatPrefs
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

data class FormattedNotificationPayload(
    val title: String,
    val body: String,
    val allowConversationDeepLink: Boolean
)

object NotificationPrivacyFormatter {
    private val SECRET_CATEGORIES = setOf("messages", "groups", "calls")

    fun formatNotification(
        appName: String,
        category: String,
        rawTitle: String,
        rawBody: String,
        remoteHidePreview: Boolean,
        secretPrefs: SecretChatPrefs
    ): FormattedNotificationPayload {
        val isSecretCategory = category in SECRET_CATEGORIES
        if (isSecretCategory) {
            val maskContent = remoteHidePreview || (secretPrefs.enabled && secretPrefs.notificationPrivacyEnabled)
            return FormattedNotificationPayload(
                title = if (maskContent) appName else rawTitle,
                body = if (maskContent) "New study update available" else rawBody,
                // Secret Chat is Calculator-only; notifications must never deep-link directly into conversations.
                allowConversationDeepLink = false
            )
        }
        return FormattedNotificationPayload(
            title = rawTitle,
            body = if (remoteHidePreview) "New activity in $appName" else rawBody,
            allowConversationDeepLink = false
        )
    }
}

class SmartStudyMessagingService : FirebaseMessagingService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Suppress("OVERRIDE_DEPRECATION", "DEPRECATION")
    override fun onNewToken(token: String) {
        @Suppress("DEPRECATION")
        super.onNewToken(token)
        val uid = try {
            Firebase.auth.currentUser?.uid
        } catch (_: IllegalStateException) {
            null
        } ?: return

        serviceScope.launch {
            try {
                val db = FirebaseFirestore.getInstance(
                    applicationContext.getString(R.string.firestore_database_id)
                )
                db.collection("users_private").document(uid)
                    .update(
                        mapOf(
                            "fcmToken" to token.take(512),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    .await()
            } catch (e: Exception) {
                Log.w("SmartStudyFCM", "Unable to store FCM token: ${e.message}")
            }
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val data = message.data
        val category = data["category"] ?: "announcements"
        val appName = getString(R.string.app_name)
        val rawTitle = message.notification?.title ?: data["title"] ?: appName
        val rawBody = message.notification?.body ?: data["body"] ?: "You have a new update"

        val uid = try {
            Firebase.auth.currentUser?.uid
        } catch (_: IllegalStateException) {
            null
        }

        serviceScope.launch {
            var allowDisplay = true
            var hidePreview = false
            var secretPrefs = SecretChatPrefs()
            if (uid != null) {
                try {
                    secretPrefs = AppPreferences(applicationContext).getSecretChatPrefsOnce(uid)
                } catch (_: Exception) {
                }
                try {
                    val db = FirebaseFirestore.getInstance(
                        applicationContext.getString(R.string.firestore_database_id)
                    )
                    val snap = db.collection("users_private").document(uid).get().await()
                    if (snap.exists()) {
                        hidePreview = snap.getBoolean("notifyHidePreview") == true
                        allowDisplay = when (category) {
                            "messages" -> snap.getBoolean("notifyMessages") != false
                            "groups" -> snap.getBoolean("notifyGroups") != false
                            "friends" -> snap.getBoolean("notifyFriends") != false
                            "stories" -> snap.getBoolean("notifyStories") != false
                            "likes" -> snap.getBoolean("notifyLikes") != false
                            "comments" -> snap.getBoolean("notifyComments") != false
                            "calls" -> snap.getBoolean("notifyCalls") != false
                            else -> snap.getBoolean("notifyAnnouncements") != false
                        }
                    }
                } catch (_: Exception) {
                    // Fall back to local SecretChatPrefs default privacy if offline
                }
            }
            if (allowDisplay) {
                val formatted = NotificationPrivacyFormatter.formatNotification(
                    appName = appName,
                    category = category,
                    rawTitle = rawTitle,
                    rawBody = rawBody,
                    remoteHidePreview = hidePreview,
                    secretPrefs = secretPrefs
                )
                showNotification(
                    title = formatted.title,
                    body = formatted.body
                )
            }
        }
    }

    private fun showNotification(title: String, body: String) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val channelId = "smart_study_updates"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                channelId,
                "Smart Study Notifications",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Messages, study reminders, social activity, calls & announcements"
            }
            nm.createNotificationChannel(channel)
        }

        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            channelId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notif = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        NotificationManagerCompat.from(this).notify((System.currentTimeMillis() and 0x7FFFFFFF).toInt(), notif)
    }
}
