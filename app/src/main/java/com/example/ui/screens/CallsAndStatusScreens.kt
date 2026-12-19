package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.SettingsInputAntenna
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.components.AccentBadge
import com.example.ui.components.BlueChatAvatar
import com.example.ui.components.EmptyStateView
import com.example.ui.components.GlassCard3D
import com.example.ui.components.HonestNoticeBanner
import com.example.ui.components.formatTimeShort
import com.example.ui.theme.BlueBright
import com.example.ui.theme.BlueElectric
import com.example.ui.theme.GreenOnline
import com.example.ui.theme.LocalBlueChatAccents
import com.example.ui.theme.PurplePremium
import com.example.ui.theme.RedAlert
import com.example.viewmodel.BlueChatViewModel

data class ActiveCallSession(
    val conversationId: String,
    val peerName: String,
    val peerUid: String,
    val callType: String // AUDIO, VIDEO
)

@Composable
fun CallsScreen(
    viewModel: BlueChatViewModel,
    onStartCall: (ActiveCallSession) -> Unit,
    modifier: Modifier = Modifier
) {
    val calls by viewModel.calls.collectAsStateWithLifecycle()
    val contacts by viewModel.contacts.collectAsStateWithLifecycle()
    val publicProfiles by viewModel.publicProfiles.collectAsStateWithLifecycle()
    val profileById = remember(publicProfiles) { publicProfiles.associateBy { it.userId } }
    val accents = LocalBlueChatAccents.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            HonestNoticeBanner(
                text = stringResource(R.string.calling_setup_notice),
                accent = accents.purplePremium,
                containerColor = accents.purpleContainer,
                icon = Icons.Rounded.SettingsInputAntenna
            )
        }
        val accepted = contacts.filter { it.status == "ACCEPTED" }
        if (accepted.isNotEmpty()) {
            item { Text("Quick Call", style = MaterialTheme.typography.titleMedium) }
            items(accepted.take(4), key = { "qc_${it.id}" }) { rel ->
                val p = profileById[rel.targetUserId]
                val name = p?.displayName ?: rel.targetName.ifBlank { "Contact" }
                val uid = p?.publicUid ?: rel.targetPublicUid
                GlassCard3D(contentPadding = PaddingValues(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        BlueChatAvatar(name = name, avatarUri = p?.avatarUrl, size = 44.dp)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(name, style = MaterialTheme.typography.titleSmall)
                            Text(uid, style = MaterialTheme.typography.labelSmall, color = BlueBright)
                        }
                        IconButton(onClick = {
                            onStartCall(ActiveCallSession("call_${rel.targetUserId}", name, uid, "AUDIO"))
                        }) {
                            Icon(Icons.Rounded.Call, contentDescription = "Audio call", tint = accents.onlineGreen)
                        }
                        IconButton(onClick = {
                            onStartCall(ActiveCallSession("call_${rel.targetUserId}", name, uid, "VIDEO"))
                        }) {
                            Icon(Icons.Rounded.Videocam, contentDescription = "Video call", tint = BlueBright)
                        }
                    }
                }
            }
        }
        item { Text("Call History", style = MaterialTheme.typography.titleMedium) }
        if (calls.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.Rounded.Call,
                    title = "No calls yet",
                    subtitle = "Start an audio or video call from a chat or contact to inspect the permission flow and call interface."
                )
            }
        } else {
            items(calls, key = { it.id }) { call ->
                GlassCard3D(contentPadding = PaddingValues(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        BlueChatAvatar(name = call.peerName, size = 44.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(call.peerName, style = MaterialTheme.typography.titleSmall)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                AccentBadge(
                                    label = call.callType,
                                    color = if (call.callType == "VIDEO") accents.purplePremium else accents.onlineGreen,
                                    containerColor = if (call.callType == "VIDEO") accents.purpleContainer else accents.onlineContainer
                                )
                                Text(call.status.replace("_", " "), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Text(formatTimeShort(call.createdAt?.toDate()?.time ?: System.currentTimeMillis()), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
fun ActiveCallScreen(
    session: ActiveCallSession,
    viewModel: BlueChatViewModel,
    onEnd: () -> Unit
) {
    BackHandler(onBack = onEnd)
    val context = LocalContext.current
    var muted by remember { mutableStateOf(false) }
    var cameraOff by remember { mutableStateOf(session.callType != "VIDEO") }
    var speakerOn by remember { mutableStateOf(session.callType == "VIDEO") }
    var frontCamera by remember { mutableStateOf(true) }
    var micGranted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
    }
    var camGranted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { map ->
        micGranted = map[Manifest.permission.RECORD_AUDIO] ?: micGranted
        camGranted = map[Manifest.permission.CAMERA] ?: camGranted
    }

    LaunchedEffect(Unit) {
        val needed = buildList {
            if (!micGranted) add(Manifest.permission.RECORD_AUDIO)
            if (session.callType == "VIDEO" && !camGranted) add(Manifest.permission.CAMERA)
        }
        if (needed.isNotEmpty()) permLauncher.launch(needed.toTypedArray())
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0A1432), Color(0xFF141845), Color(0xFF070D1D))
                )
            )
            .safeDrawingPadding()
            .padding(24.dp)
    ) {
        Column(
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AccentBadge(
                label = "SETUP REQUIRED • NO TURN/SIGNALING",
                color = Color(0xFFFBBF24),
                containerColor = Color(0xFF451A03).copy(alpha = 0.8f),
                icon = Icons.Rounded.SettingsInputAntenna
            )
            Spacer(Modifier.height(28.dp))
            BlueChatAvatar(name = session.peerName, size = 112.dp, colorIndex = if (session.callType == "VIDEO") 1 else 0)
            Spacer(Modifier.height(16.dp))
            Text(session.peerName, style = MaterialTheme.typography.displayMedium, color = Color.White, textAlign = TextAlign.Center)
            if (session.peerUid.isNotBlank()) {
                Text(session.peerUid, style = MaterialTheme.typography.labelSmall, color = BlueBright)
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "${session.callType} Call — WebRTC TURN/signaling server not configured",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.8f),
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AccentBadge(
                    label = if (micGranted) "MIC OK" else "MIC DENIED",
                    color = if (micGranted) GreenOnline else RedAlert,
                    containerColor = Color.White.copy(alpha = 0.1f)
                )
                if (session.callType == "VIDEO") {
                    AccentBadge(
                        label = if (camGranted) "CAM OK" else "CAM DENIED",
                        color = if (camGranted) GreenOnline else RedAlert,
                        containerColor = Color.White.copy(alpha = 0.1f)
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
            HonestNoticeBanner(
                text = "This screen does not simulate a connected remote call. Add a WebRTC signaling service and STUN/TURN credentials to enable live audio and video calls.",
                accent = BlueBright,
                containerColor = Color.White.copy(alpha = 0.08f)
            )
        }

        Row(
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(bottom = 16.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CallControlCircle(
                icon = if (muted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                label = if (muted) "Unmute" else "Mute",
                active = muted,
                onClick = { muted = !muted }
            )
            CallControlCircle(
                icon = if (cameraOff) Icons.Rounded.VideocamOff else Icons.Rounded.Videocam,
                label = "Camera",
                active = !cameraOff,
                onClick = { cameraOff = !cameraOff }
            )
            CallControlCircle(
                icon = Icons.Rounded.VolumeUp,
                label = "Speaker",
                active = speakerOn,
                onClick = { speakerOn = !speakerOn }
            )
            if (session.callType == "VIDEO") {
                CallControlCircle(
                    icon = Icons.Rounded.Cameraswitch,
                    label = if (frontCamera) "Front" else "Rear",
                    active = false,
                    onClick = { frontCamera = !frontCamera }
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                    onClick = {
                        viewModel.logCallAttempt(
                            session.conversationId,
                            session.peerName,
                            session.peerUid,
                            session.callType
                        )
                        onEnd()
                    },
                    modifier = Modifier.size(60.dp).clip(CircleShape).background(RedAlert)
                ) {
                    Icon(Icons.Rounded.CallEnd, contentDescription = "End call", tint = Color.White, modifier = Modifier.size(28.dp))
                }
                Spacer(Modifier.height(4.dp))
                Text("End", style = MaterialTheme.typography.labelSmall, color = Color.White)
            }
        }
    }
}

@Composable
private fun CallControlCircle(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(if (active) BlueElectric else Color.White.copy(alpha = 0.14f))
                .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
        ) {
            Icon(icon, contentDescription = label, tint = Color.White)
        }
        Spacer(Modifier.height(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f))
    }
}

@Composable
fun StatusFeedScreen(
    viewModel: BlueChatViewModel,
    modifier: Modifier = Modifier
) {
    val statuses by viewModel.statuses.collectAsStateWithLifecycle()
    var showCreate by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Status Updates", style = MaterialTheme.typography.titleLarge)
                        Text("Share public vibe cards with the Blue Chat community.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Button(onClick = { showCreate = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Post")
                    }
                }
            }

            if (statuses.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = Icons.Rounded.Add,
                        title = "No active statuses",
                        subtitle = "Share a quick thought or vibe card with your contacts.",
                        actionLabel = "Create Status",
                        onAction = { showCreate = true }
                    )
                }
            } else {
                items(statuses, key = { it.id }) { status ->
                    val gradient = statusGradient(status.gradientKey)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(Brush.linearGradient(gradient))
                            .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(22.dp))
                            .padding(18.dp)
                    ) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(status.authorName, style = MaterialTheme.typography.titleSmall, color = Color.White, fontWeight = FontWeight.Bold)
                                    Text("${status.authorUid} • ${formatTimeShort(status.createdAt?.toDate()?.time ?: System.currentTimeMillis())}", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
                                }
                                if (status.userId == viewModel.currentUserId) {
                                    IconButton(onClick = { viewModel.deleteStatus(status.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete status", tint = Color.White)
                                    }
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            Text(status.content, style = MaterialTheme.typography.titleLarge, color = Color.White)
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showCreate = true },
            containerColor = GreenOnline,
            contentColor = Color.White,
            modifier = Modifier.align(Alignment.BottomEnd).padding(18.dp)
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Create status")
        }
    }

    if (showCreate) {
        var text by remember { mutableStateOf("") }
        var selectedKey by remember { mutableStateOf("BLUE") }
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("Create Status") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it.take(280) },
                        label = { Text("What's on your mind?") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Card Accent", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf("BLUE", "PURPLE", "GREEN", "RED").forEach { key ->
                            val grad = statusGradient(key)
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(grad))
                                    .border(
                                        width = if (selectedKey == key) 3.dp else 1.dp,
                                        color = if (selectedKey == key) Color.White else Color.Transparent,
                                        shape = CircleShape
                                    )
                                    .clickable { selectedKey = key }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.postStatus(text, selectedKey)
                    showCreate = false
                }, enabled = text.isNotBlank()) { Text("Publish") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Cancel") } }
        )
    }
}

private fun statusGradient(key: String): List<Color> = when (key) {
    "PURPLE" -> listOf(PurplePremium, Color(0xFF4F46E5))
    "GREEN" -> listOf(GreenOnline, Color(0xFF0D9488))
    "RED" -> listOf(RedAlert, Color(0xFFBE123C))
    else -> listOf(BlueElectric, Color(0xFF0284C7))
}
