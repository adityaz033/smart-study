package com.example.ui.messaging

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.model.CallSession
import com.example.ui.components.GlassCard
import com.example.ui.components.SmartAtmosphericBackground
import com.example.ui.components.SmartSecondaryButton
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFont
import com.example.ui.theme.LocalSmartStudyColors
import com.example.ui.viewmodel.ActiveCallUiState

@Composable
fun VoiceCallScreen(
    callState: ActiveCallUiState,
    currentUserId: String,
    onToggleMute: () -> Unit,
    onToggleSpeaker: () -> Unit,
    onEndCall: () -> Unit,
    onDismissError: () -> Unit
) {
    val context = LocalContext.current
    val ext = LocalSmartStudyColors.current
    val micPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}

    LaunchedEffect(Unit) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val session = callState.session
    val peerName = when {
        session == null -> "Connecting..."
        session.callerId == currentUserId -> session.calleeName
        else -> session.callerName
    }.ifBlank { "Smart Study Member" }

    val mins = callState.elapsedSeconds / 60L
    val secs = callState.elapsedSeconds % 60L
    val timerLabel = "%02d:%02d".format(mins, secs)

    val pulse = rememberInfiniteTransition(label = "call_pulse")
    val ringScale by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 1.24f,
        animationSpec = infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "call_ring_scale"
    )

    SmartAtmosphericBackground(modifier = Modifier.systemBarsPadding()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Spacer(Modifier.height(20.dp))
                StatusPill("WebRTC 1:1 Voice Call (DTLS/SRTP)", MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(24.dp))
                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(152.dp)
                            .graphicsLayer { scaleX = ringScale; scaleY = ringScale }
                            .clip(CircleShape)
                            .background(ext.softPink.copy(alpha = 0.7f))
                    )
                    Box(
                        modifier = Modifier
                            .size(116.dp)
                            .clip(CircleShape)
                            .background(ext.primaryButtonGradient)
                            .border(2.dp, Color.White.copy(alpha = 0.45f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            peerName.firstOrNull()?.uppercaseChar()?.toString() ?: "C",
                            style = MaterialTheme.typography.displaySmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(peerName, style = MaterialTheme.typography.headlineMedium)
                Text(
                    if (session?.status == "accepted") timerLabel else "Status: ${session?.status ?: callState.connectionState}",
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFont),
                    color = ext.mintProgress
                )
                Text(
                    "ICE: ${callState.connectionState}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (callState.error != null) {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(callState.error, color = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.height(8.dp))
                    SmartSecondaryButton(text = "Dismiss", onClick = onDismissError, modifier = Modifier.fillMaxWidth())
                }
            }

            Row(
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (callState.muted) ext.coralAccent.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    IconButton(onClick = onToggleMute, modifier = Modifier.size(62.dp).testTag("call_mute_button")) {
                        Icon(if (callState.muted) Icons.Filled.MicOff else Icons.Filled.Mic, contentDescription = "Toggle Mute")
                    }
                }

                Surface(shape = CircleShape, color = ext.coralAccent) {
                    IconButton(onClick = onEndCall, modifier = Modifier.size(72.dp).testTag("call_end_button")) {
                        Icon(Icons.Filled.CallEnd, contentDescription = "End Call", tint = Color.White, modifier = Modifier.size(30.dp))
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = if (callState.speakerOn) MaterialTheme.colorScheme.primary.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    IconButton(onClick = onToggleSpeaker, modifier = Modifier.size(62.dp).testTag("call_speaker_button")) {
                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Toggle Speaker")
                    }
                }
            }
        }
    }
}

@Composable
fun IncomingCallBanner(
    incomingCall: CallSession,
    onAccept: () -> Unit,
    onReject: () -> Unit
) {
    val ext = LocalSmartStudyColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.5.dp, ext.mintProgress)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(Modifier.weight(1f)) {
                Text("Incoming Voice Call", style = MaterialTheme.typography.labelMedium, color = ext.mintProgress)
                Text(incomingCall.callerName.ifBlank { "Smart Study Member" }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onReject,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = ext.coralAccent),
                    modifier = Modifier.height(48.dp).testTag("reject_call_button")
                ) {
                    Icon(Icons.Filled.CallEnd, contentDescription = "Reject", tint = Color.White)
                }
                Button(
                    onClick = onAccept,
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ext.mintProgress),
                    modifier = Modifier.height(48.dp).testTag("accept_call_button")
                ) {
                    Icon(Icons.Filled.Call, contentDescription = "Accept", tint = Color.White)
                    Spacer(Modifier.width(4.dp))
                    Text("Answer", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
