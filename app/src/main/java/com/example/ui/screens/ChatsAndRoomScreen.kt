package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.ChatMessage
import com.example.data.model.Conversation
import com.example.ui.components.AccentBadge
import com.example.ui.components.BlueChatAvatar
import com.example.ui.components.EmptyStateView
import com.example.ui.components.GlassCard3D
import com.example.ui.components.HonestNoticeBanner
import com.example.ui.components.PinGateDialog
import com.example.ui.components.ReportDialog
import com.example.ui.components.formatTimeShort
import com.example.ui.theme.BlueBright
import com.example.ui.theme.BlueElectric
import com.example.ui.theme.GreenOnline
import com.example.ui.theme.LocalBlueChatAccents
import com.example.ui.theme.PurplePremium
import com.example.ui.theme.RedAlert
import com.example.viewmodel.BlueChatViewModel
import kotlinx.coroutines.delay
import java.io.File

@Composable
fun ChatsListScreen(
    viewModel: BlueChatViewModel,
    onOpenChat: (String) -> Unit,
    onOpenPeopleSearch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val conversations by viewModel.conversations.collectAsStateWithLifecycle()
    val unlockedIds by viewModel.unlockedChatIds.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    var showArchived by remember { mutableStateOf(false) }
    var pendingLockedChat by remember { mutableStateOf<Conversation?>(null) }
    var pinError by remember { mutableStateOf<String?>(null) }

    val archivedCount = remember(conversations) { conversations.count { it.archived } }
    val filtered = remember(conversations, query, showArchived) {
        conversations
            .filter { it.archived == showArchived }
            .filter {
                query.isBlank() ||
                    it.title.contains(query, ignoreCase = true) ||
                    it.lastMessagePreview.contains(query, ignoreCase = true)
            }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search chats or messages...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("chats_search_input")
                )
            }
            if (archivedCount > 0 || showArchived) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !showArchived,
                            onClick = { showArchived = false },
                            label = { Text("All Chats") }
                        )
                        FilterChip(
                            selected = showArchived,
                            onClick = { showArchived = true },
                            label = { Text("Archived ($archivedCount)") },
                            leadingIcon = { Icon(Icons.Rounded.Archive, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        )
                    }
                }
            }
            if (filtered.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = if (showArchived) Icons.Rounded.Archive else Icons.Rounded.AddComment,
                        title = when {
                            showArchived -> "No archived chats"
                            query.isBlank() -> "Start a free conversation"
                            else -> "No matching chats"
                        },
                        subtitle = when {
                            showArchived -> "Archive any conversation from its top-right menu."
                            query.isBlank() -> "Find friends by their unique BLUE CHAT UID or chat with the live AI assistant."
                            else -> "Try another name or message keyword."
                        },
                        actionLabel = if (!showArchived && query.isBlank()) "Find People by UID" else null,
                        onAction = if (!showArchived && query.isBlank()) onOpenPeopleSearch else null
                    )
                }
            } else {
                items(filtered, key = { it.id }) { conv ->
                    ConversationRowCard(
                        conversation = conv,
                        isUnlocked = conv.id in unlockedIds,
                        onClick = {
                            if (conv.locked && conv.id !in unlockedIds && !settings.chatLockPinHash.isNullOrBlank()) {
                                pinError = null
                                pendingLockedChat = conv
                            } else {
                                onOpenChat(conv.id)
                            }
                        }
                    )
                }
            }
        }

        FloatingActionButton(
            onClick = onOpenPeopleSearch,
            containerColor = BlueElectric,
            contentColor = Color.White,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(18.dp)
                .testTag("new_chat_fab")
        ) {
            Icon(Icons.Rounded.AddComment, contentDescription = stringResource(R.string.cd_new_chat))
        }
    }

    pendingLockedChat?.let { lockedConv ->
        PinGateDialog(
            title = "Unlock ${lockedConv.title}",
            subtitle = stringResource(R.string.chat_lock_boundary_note),
            errorMessage = pinError,
            onDismiss = { pendingLockedChat = null },
            onConfirm = { pin ->
                if (viewModel.verifyChatLockPin(pin)) {
                    viewModel.markChatUnlocked(lockedConv.id)
                    pendingLockedChat = null
                    onOpenChat(lockedConv.id)
                } else {
                    pinError = "Incorrect PIN. Try again."
                }
            }
        )
    }
}

@Composable
private fun ConversationRowCard(
    conversation: Conversation,
    isUnlocked: Boolean,
    onClick: () -> Unit
) {
    val accents = LocalBlueChatAccents.current
    GlassCard3D(
        modifier = Modifier.fillMaxWidth().testTag("chat_item_${conversation.id}"),
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        borderColor = when {
            conversation.isBot -> accents.purplePremium.copy(alpha = 0.5f)
            conversation.pinned -> BlueBright.copy(alpha = 0.5f)
            else -> null
        },
        contentPadding = PaddingValues(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BlueChatAvatar(
                name = conversation.title,
                isBot = conversation.isBot,
                isGroup = conversation.isGroup,
                colorIndex = if (conversation.isBot) 1 else if (conversation.isGroup) 2 else 0,
                showPresence = !conversation.isGroup,
                isOnline = conversation.isBot,
                size = 50.dp
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Text(
                            text = conversation.title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (conversation.isBot) {
                            Spacer(Modifier.width(6.dp))
                            AccentBadge(
                                label = "AI",
                                color = accents.purplePremium,
                                containerColor = accents.purpleContainer,
                                icon = Icons.Rounded.AutoAwesome
                            )
                        }
                        if (conversation.locked) {
                            Spacer(Modifier.width(5.dp))
                            Icon(
                                if (isUnlocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                                contentDescription = stringResource(R.string.cd_lock_status),
                                tint = accents.purplePremium,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        if (conversation.muted) {
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                Icons.Rounded.NotificationsOff,
                                contentDescription = stringResource(R.string.cd_muted),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (conversation.pinned) {
                            Icon(
                                Icons.Rounded.PushPin,
                                contentDescription = "Pinned",
                                tint = BlueBright,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                        }
                        Text(
                            text = formatTimeShort(conversation.lastMessageAt?.toDate()?.time ?: System.currentTimeMillis()),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (conversation.locked && !isUnlocked) "Locked chat — tap to unlock with PIN" else conversation.lastMessagePreview,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontStyle = if (conversation.locked && !isUnlocked) FontStyle.Italic else FontStyle.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatRoomScreen(
    conversationId: String,
    viewModel: BlueChatViewModel,
    onBack: () -> Unit,
    onStartCall: (peerName: String, peerUid: String, callType: String) -> Unit,
    onOpenGroupDetails: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val conversations by viewModel.conversations.collectAsStateWithLifecycle()
    val conv = remember(conversations, conversationId) { conversations.firstOrNull { it.id == conversationId } }
    val messages by viewModel.activeMessages.collectAsStateWithLifecycle()
    val isBotThinking by viewModel.isBotThinking.collectAsStateWithLifecycle()
    val streamingBotReply by viewModel.streamingBotReply.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val accents = LocalBlueChatAccents.current

    var draft by remember { mutableStateOf("") }
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showMenu by remember { mutableStateOf(false) }
    var showBgPicker by remember { mutableStateOf(false) }
    var showReport by remember { mutableStateOf(false) }
    var showEmojiBar by remember { mutableStateOf(false) }
    var replyTarget by remember { mutableStateOf<ChatMessage?>(null) }
    var editTarget by remember { mutableStateOf<ChatMessage?>(null) }

    // Voice Recording state
    var isRecording by remember { mutableStateOf(false) }
    var recordSeconds by remember { mutableIntStateOf(0) }
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var recordingPath by remember { mutableStateOf<String?>(null) }
    var previewVoiceFile by remember { mutableStateOf<Pair<String, Int>?>(null) }

    // Playback state
    var playingMsgId by remember { mutableStateOf<String?>(null) }
    var activePlayer by remember { mutableStateOf<MediaPlayer?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            try { recorder?.release() } catch (_: Exception) {}
            try { activePlayer?.release() } catch (_: Exception) {}
        }
    }

    LaunchedEffect(isRecording) {
        if (isRecording) {
            recordSeconds = 0
            while (isRecording) {
                delay(1000L)
                recordSeconds++
            }
        }
    }

    fun beginRecording() {
        try {
            val outFile = File(context.cacheDir, "voice_${System.currentTimeMillis()}.m4a")
            val r = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(context) else @Suppress("DEPRECATION") MediaRecorder()
            r.setAudioSource(MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            r.setOutputFile(outFile.absolutePath)
            r.prepare()
            r.start()
            recorder = r
            recordingPath = outFile.absolutePath
            isRecording = true
        } catch (_: Exception) {
            viewModel.showToast("Microphone unavailable on this device. You can still send text messages.")
            isRecording = false
        }
    }

    fun stopRecording(keepPreview: Boolean) {
        try { recorder?.stop() } catch (_: Exception) {}
        try { recorder?.release() } catch (_: Exception) {}
        recorder = null
        val path = recordingPath
        val dur = recordSeconds.coerceAtLeast(1)
        isRecording = false
        if (keepPreview && path != null && File(path).exists()) {
            previewVoiceFile = path to dur
        } else if (path != null) {
            File(path).delete()
        }
        recordingPath = null
    }

    val micPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) beginRecording()
        else viewModel.showToast("Microphone permission denied. Enable it in Settings to record voice notes.")
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val c = conv ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            viewModel.sendMessage(
                conversation = c,
                content = "Shared a photo (on-device preview; enable Firebase Storage for cross-device media)",
                messageType = "IMAGE",
                mediaUrl = uri.toString()
            )
        }
    }

    val listState = rememberLazyListState()
    val visibleMessages = remember(messages, searchQuery) {
        if (searchQuery.isBlank()) messages
        else messages.filter { it.content.contains(searchQuery, ignoreCase = true) }
    }

    LaunchedEffect(visibleMessages.size, streamingBotReply) {
        if (visibleMessages.isNotEmpty() && searchQuery.isBlank()) {
            listState.animateScrollToItem(visibleMessages.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopAppBar(
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                }
            },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable(enabled = conv?.isGroup == true) {
                        onOpenGroupDetails(conversationId)
                    }
                ) {
                    BlueChatAvatar(
                        name = conv?.title ?: "Chat",
                        isBot = conv?.isBot == true,
                        isGroup = conv?.isGroup == true,
                        size = 38.dp
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                conv?.title ?: "Loading...",
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (conv?.isBot == true) {
                                Spacer(Modifier.width(6.dp))
                                AccentBadge("AI", accents.purplePremium, accents.purpleContainer)
                            }
                        }
                        Text(
                            text = when {
                                conv?.isBot == true -> "Live Gemini AI • Free"
                                conv?.isGroup == true -> "${conv.memberUids.size} members • Tap for details"
                                else -> conv?.description?.ifBlank { "Free direct conversation" } ?: "Direct"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            },
            actions = {
                if (conv?.isBot != true) {
                    IconButton(onClick = { onStartCall(conv?.title ?: "Peer", conv?.description ?: "", "AUDIO") }) {
                        Icon(Icons.Rounded.Call, contentDescription = stringResource(R.string.cd_audio_call))
                    }
                    IconButton(onClick = { onStartCall(conv?.title ?: "Peer", conv?.description ?: "", "VIDEO") }) {
                        Icon(Icons.Rounded.Videocam, contentDescription = stringResource(R.string.cd_video_call))
                    }
                }
                Box {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.cd_chat_options))
                    }
                    DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                        DropdownMenuItem(
                            text = { Text(if (searchOpen) "Close search" else "Search messages") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            onClick = { searchOpen = !searchOpen; showMenu = false }
                        )
                        DropdownMenuItem(
                            text = { Text("Chat background") },
                            leadingIcon = { Icon(Icons.Rounded.Wallpaper, contentDescription = null) },
                            onClick = { showBgPicker = true; showMenu = false }
                        )
                        DropdownMenuItem(
                            text = { Text(if (conv?.muted == true) "Unmute chat" else "Mute chat") },
                            leadingIcon = { Icon(Icons.Rounded.NotificationsOff, contentDescription = null) },
                            onClick = {
                                viewModel.updateConversationFlags(conversationId, muted = conv?.muted != true)
                                showMenu = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(if (conv?.pinned == true) "Unpin chat" else "Pin chat") },
                            leadingIcon = { Icon(Icons.Rounded.PushPin, contentDescription = null) },
                            onClick = {
                                viewModel.updateConversationFlags(conversationId, pinned = conv?.pinned != true)
                                showMenu = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(if (conv?.archived == true) "Unarchive chat" else "Archive chat") },
                            leadingIcon = {
                                Icon(
                                    if (conv?.archived == true) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                                    contentDescription = null
                                )
                            },
                            onClick = {
                                viewModel.updateConversationFlags(
                                    conversationId,
                                    archived = conv?.archived != true,
                                    feedback = if (conv?.archived == true) "Chat restored." else "Chat archived."
                                )
                                showMenu = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(if (conv?.locked == true) "Unlock chat" else "Lock chat with PIN") },
                            leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                            onClick = {
                                if (conv?.locked != true && settings.chatLockPinHash.isNullOrBlank()) {
                                    viewModel.showToast("Set a Chat Lock PIN in Settings → Locked Chats first.")
                                } else {
                                    viewModel.updateConversationFlags(
                                        conversationId,
                                        locked = conv?.locked != true,
                                        feedback = if (conv?.locked == true) "Chat unlocked." else "Chat locked with PIN."
                                    )
                                }
                                showMenu = false
                            }
                        )
                        if (conv?.isGroup == true) {
                            DropdownMenuItem(
                                text = { Text("Group details & roles") },
                                onClick = { showMenu = false; onOpenGroupDetails(conversationId) }
                            )
                        }
                        if (conv?.isBot != true) {
                            DropdownMenuItem(
                                text = { Text("Report chat", color = RedAlert) },
                                onClick = { showReport = true; showMenu = false }
                            )
                        }
                    }
                }
            }
        )

        if (searchOpen) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search in conversation...") },
                trailingIcon = {
                    IconButton(onClick = { searchQuery = ""; searchOpen = false }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            ChatBackgroundLayer(backgroundKey = conv?.backgroundKey ?: "DEFAULT")

            Column(modifier = Modifier.fillMaxSize()) {
                if (conv?.isBot == true) {
                    HonestNoticeBanner(
                        text = stringResource(R.string.ai_bot_badge_notice),
                        accent = accents.purplePremium,
                        containerColor = accents.purpleContainer.copy(alpha = 0.94f),
                        icon = Icons.Rounded.SmartToy,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("UID help", "Groups", "Chat lock", "Voice notes", "Calling setup", "Privacy").forEach { topic ->
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = accents.glassSurface,
                                modifier = Modifier.clickable {
                                    conv.let { viewModel.sendMessage(it, topic) }
                                }
                            ) {
                                Text(
                                    topic,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(
                        horizontal = 12.dp,
                        vertical = if (settings.compactSpacing) 8.dp else 14.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(if (settings.compactSpacing) 6.dp else 10.dp)
                ) {
                    items(visibleMessages, key = { it.id }) { msg ->
                        val isMine = msg.senderId == viewModel.currentUserId && !msg.senderIsBot
                        MessageBubble(
                            message = msg,
                            isMine = isMine,
                            isPlaying = playingMsgId == msg.id,
                            onPlayToggle = { path ->
                                if (playingMsgId == msg.id) {
                                    try { activePlayer?.stop(); activePlayer?.release() } catch (_: Exception) {}
                                    activePlayer = null
                                    playingMsgId = null
                                } else {
                                    try {
                                        activePlayer?.release()
                                        val mp = MediaPlayer().apply {
                                            setDataSource(path)
                                            prepare()
                                            setOnCompletionListener {
                                                playingMsgId = null
                                                release()
                                            }
                                            start()
                                        }
                                        activePlayer = mp
                                        playingMsgId = msg.id
                                    } catch (_: Exception) {
                                        viewModel.showToast("Audio preview unavailable on this device.")
                                    }
                                }
                            },
                            onReply = { replyTarget = msg },
                            onReact = { emoji ->
                                viewModel.reactToMessage(
                                    conversationId,
                                    msg.id,
                                    if (msg.reaction == emoji) null else emoji
                                )
                            },
                            onCopy = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("Blue Chat", msg.content))
                                viewModel.showToast("Copied to clipboard.")
                            },
                            onEdit = {
                                editTarget = msg
                                draft = msg.content
                            },
                            onDelete = { viewModel.deleteMessage(conversationId, msg.id) }
                        )
                    }
                    if (isBotThinking) {
                        item(key = "streaming_bot") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Start
                            ) {
                                Column(
                                    modifier = Modifier
                                        .widthIn(max = 290.dp)
                                        .clip(RoundedCornerShape(18.dp, 18.dp, 18.dp, 4.dp))
                                        .background(accents.bubbleIncoming)
                                        .border(0.8.dp, accents.purplePremium.copy(alpha = 0.5f), RoundedCornerShape(18.dp, 18.dp, 18.dp, 4.dp))
                                        .padding(horizontal = 12.dp, vertical = 9.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 2.dp, color = accents.purplePremium)
                                        Spacer(Modifier.width(6.dp))
                                        Text("AI • LIVE", style = MaterialTheme.typography.labelSmall, color = accents.purplePremium)
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = streamingBotReply?.takeIf { it.isNotBlank() } ?: "Thinking…",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        previewVoiceFile?.let { (path, dur) ->
            Surface(color = accents.purpleContainer, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Mic, contentDescription = null, tint = accents.purplePremium)
                    Spacer(Modifier.width(8.dp))
                    Text("Voice note ready (${dur}s)", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    TextButton(onClick = {
                        File(path).delete()
                        previewVoiceFile = null
                    }) { Text("Discard", color = RedAlert) }
                    Button(onClick = {
                        conv?.let {
                            viewModel.sendMessage(
                                conversation = it,
                                content = "Voice message (on-device preview; enable Firebase Storage to share audio across devices)",
                                messageType = "AUDIO",
                                mediaUrl = path,
                                mediaDurationSec = dur.toLong()
                            )
                        }
                        previewVoiceFile = null
                    }) { Text("Send") }
                }
            }
        }

        if (replyTarget != null || editTarget != null) {
            Surface(color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        if (editTarget != null) Icons.Rounded.Edit else Icons.AutoMirrored.Rounded.Reply,
                        contentDescription = null,
                        tint = BlueBright,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (editTarget != null) "Editing message" else "Replying to ${replyTarget?.senderName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = BlueBright
                        )
                        Text(
                            (editTarget?.content ?: replyTarget?.content).orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = { replyTarget = null; editTarget = null; draft = "" }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Cancel")
                    }
                }
            }
        }

        if (showEmojiBar) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("😊", "👍", "🔥", "🎉", "💙", "💜", "💚", "🚀", "🙌", "✨", "😄", "❤️").forEach { emoji ->
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable { draft += emoji },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(emoji, style = MaterialTheme.typography.titleLarge)
                    }
                }
            }
        }

        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 4.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isRecording) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(24.dp))
                            .background(accents.redContainer)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(RedAlert))
                        Spacer(Modifier.width(8.dp))
                        Text("Recording ${recordSeconds}s...", color = accents.redAlert, modifier = Modifier.weight(1f))
                        TextButton(onClick = { stopRecording(keepPreview = false) }) { Text("Cancel") }
                    }
                    Spacer(Modifier.width(6.dp))
                    IconButton(
                        onClick = { stopRecording(keepPreview = true) },
                        modifier = Modifier.clip(CircleShape).background(RedAlert)
                    ) {
                        Icon(Icons.Rounded.Stop, contentDescription = "Stop recording", tint = Color.White)
                    }
                } else {
                    IconButton(onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }) {
                        Icon(Icons.Rounded.Image, contentDescription = stringResource(R.string.cd_attach_image))
                    }
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        placeholder = { Text(if (conv?.isBot == true) "Ask Blue Chat AI..." else "Message (100% free)...") },
                        maxLines = 4,
                        shape = RoundedCornerShape(24.dp),
                        trailingIcon = {
                            TextButton(onClick = { showEmojiBar = !showEmojiBar }) {
                                Text("😊", style = MaterialTheme.typography.titleMedium)
                            }
                        },
                        modifier = Modifier.weight(1f).testTag("chat_message_input")
                    )
                    Spacer(Modifier.width(6.dp))
                    if (draft.isBlank() && editTarget == null) {
                        IconButton(
                            onClick = {
                                val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                if (granted) beginRecording() else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            },
                            modifier = Modifier.clip(CircleShape).background(PurplePremium)
                        ) {
                            Icon(Icons.Rounded.Mic, contentDescription = stringResource(R.string.cd_record_voice), tint = Color.White)
                        }
                    } else {
                        IconButton(
                            onClick = {
                                val text = draft.trim()
                                val c = conv
                                if (text.isNotEmpty() && c != null) {
                                    val editing = editTarget
                                    if (editing != null) {
                                        viewModel.editMessage(conversationId, editing.id, text)
                                        editTarget = null
                                    } else {
                                        viewModel.sendMessage(
                                            conversation = c,
                                            content = text,
                                            replyToMessageId = replyTarget?.id,
                                            replyToPreview = replyTarget?.content?.take(80)
                                        )
                                        replyTarget = null
                                    }
                                    draft = ""
                                }
                            },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(BlueElectric, PurplePremium)))
                                .testTag("chat_send_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = stringResource(R.string.cd_send_message), tint = Color.White)
                        }
                    }
                }
            }
        }
    }

    if (showBgPicker) {
        val options = listOf(
            "DEFAULT" to "Default Theme",
            "PRISM" to "3D Glass Prism",
            "MIDNIGHT" to "Deep Midnight Blue",
            "VIOLET" to "Royal Violet Glow",
            "EMERALD" to "Emerald Horizon",
            "SUNSET" to "Crimson Dusk"
        )
        AlertDialog(
            onDismissRequest = { showBgPicker = false },
            title = { Text("Chat Background") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "High-contrast bubble surfaces keep messages sharp over every prism backdrop.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    options.forEach { (key, label) ->
                        val selected = (conv?.backgroundKey ?: "DEFAULT") == key
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.updateConversationFlags(conversationId, backgroundKey = key)
                                    showBgPicker = false
                                }
                        ) {
                            Text(
                                label,
                                modifier = Modifier.padding(14.dp),
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showBgPicker = false }) { Text("Close") } }
        )
    }

    if (showReport) {
        ReportDialog(
            targetLabel = conv?.title ?: "Chat",
            onDismiss = { showReport = false },
            onSubmit = { category, explanation ->
                viewModel.submitReport(
                    targetType = if (conv?.isGroup == true) "GROUP" else "CHAT",
                    targetId = conversationId,
                    targetLabel = conv?.title ?: "Chat",
                    category = category,
                    explanation = explanation
                )
                showReport = false
            }
        )
    }
}

@Composable
private fun ChatBackgroundLayer(backgroundKey: String) {
    when (backgroundKey) {
        "PRISM" -> {
            Image(
                painter = painterResource(id = R.drawable.img_bg_prism),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(modifier = Modifier.fillMaxSize().background(Color(0xFF070D1D).copy(alpha = 0.25f)))
        }
        "MIDNIGHT" -> Box(
            Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF071330), Color(0xFF0E255C))))
        )
        "VIOLET" -> Box(
            Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF150E36), Color(0xFF2B1B61))))
        )
        "EMERALD" -> Box(
            Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF07211B), Color(0xFF0E3B31))))
        )
        "SUNSET" -> Box(
            Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF2A0F1A), Color(0xFF141838))))
        )
        else -> Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
    }
}

@Composable
private fun MessageBubble(
    message: ChatMessage,
    isMine: Boolean,
    isPlaying: Boolean,
    onPlayToggle: (String) -> Unit,
    onReply: () -> Unit,
    onReact: (String) -> Unit,
    onCopy: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val accents = LocalBlueChatAccents.current
    var showActions by remember { mutableStateOf(false) }

    if (message.messageType == "SYSTEM") {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f)
            ) {
                Text(
                    message.content,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
        }
        return
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
    ) {
        Box {
            Column(
                modifier = Modifier
                    .widthIn(max = 290.dp)
                    .clip(
                        RoundedCornerShape(
                            topStart = 18.dp,
                            topEnd = 18.dp,
                            bottomStart = if (isMine) 18.dp else 4.dp,
                            bottomEnd = if (isMine) 4.dp else 18.dp
                        )
                    )
                    .background(
                        if (isMine) {
                            Brush.linearGradient(listOf(accents.bubbleOutgoingStart, accents.bubbleOutgoingEnd))
                        } else {
                            Brush.linearGradient(listOf(accents.bubbleIncoming, accents.bubbleIncoming))
                        }
                    )
                    .border(
                        width = 0.8.dp,
                        color = if (isMine) Color.White.copy(alpha = 0.2f) else accents.glassBorder,
                        shape = RoundedCornerShape(
                            topStart = 18.dp,
                            topEnd = 18.dp,
                            bottomStart = if (isMine) 18.dp else 4.dp,
                            bottomEnd = if (isMine) 4.dp else 18.dp
                        )
                    )
                    .clickable(enabled = !message.deleted) { showActions = true }
                    .padding(horizontal = 12.dp, vertical = 9.dp)
            ) {
                if (!isMine && message.senderIsBot) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.SmartToy, contentDescription = null, tint = accents.purplePremium, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("BLUE CHAT AI", style = MaterialTheme.typography.labelSmall, color = accents.purplePremium)
                    }
                    Spacer(Modifier.height(3.dp))
                } else if (!isMine) {
                    Text(message.senderName, style = MaterialTheme.typography.labelSmall, color = BlueBright)
                    Spacer(Modifier.height(2.dp))
                }

                if (!message.replyToPreview.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.Black.copy(alpha = 0.2f))
                            .padding(6.dp)
                    ) {
                        Text(
                            message.replyToPreview,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isMine) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.height(5.dp))
                }

                when (message.messageType) {
                    "IMAGE" -> {
                        if (!message.mediaUrl.isNullOrBlank() && !message.deleted) {
                            AsyncImage(
                                model = message.mediaUrl,
                                contentDescription = "Photo message",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(170.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            Spacer(Modifier.height(4.dp))
                        }
                        Text(
                            message.content,
                            color = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.bodyMedium,
                            fontStyle = if (message.deleted) FontStyle.Italic else FontStyle.Normal
                        )
                    }
                    "AUDIO" -> {
                        val path = message.mediaUrl
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { if (path != null) onPlayToggle(path) },
                                enabled = path != null && !message.deleted
                            ) {
                                Icon(
                                    if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (isPlaying) "Pause voice note" else "Play voice note",
                                    tint = if (isMine) Color.White else BlueBright
                                )
                            }
                            Text(
                                if (message.deleted) "Voice note deleted" else "Voice note • ${message.mediaDurationSec}s",
                                color = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                    else -> {
                        Text(
                            message.content,
                            color = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.bodyMedium,
                            fontStyle = if (message.deleted) FontStyle.Italic else FontStyle.Normal
                        )
                    }
                }

                Spacer(Modifier.height(3.dp))
                Row(
                    modifier = Modifier.align(Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!message.reaction.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.Black.copy(alpha = 0.25f)
                        ) {
                            Text(
                                message.reaction,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                    }
                    if (message.edited && !message.deleted) {
                        Text(
                            "edited • ",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isMine) Color.White.copy(alpha = 0.7f) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        formatTimeShort(message.createdAt?.toDate()?.time ?: System.currentTimeMillis()),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isMine) Color.White.copy(alpha = 0.75f) else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (isMine) {
                        Spacer(Modifier.width(4.dp))
                        Text(
                            "✓✓",
                            style = MaterialTheme.typography.labelSmall,
                            color = GreenOnline
                        )
                    }
                }
            }

            DropdownMenu(expanded = showActions, onDismissRequest = { showActions = false }) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("👍", "❤️", "😂", "🔥", "💙").forEach { emoji ->
                        Text(
                            emoji,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable {
                                    showActions = false
                                    onReact(emoji)
                                }
                                .padding(8.dp)
                        )
                    }
                }
                DropdownMenuItem(
                    text = { Text("Reply") },
                    leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Reply, contentDescription = null) },
                    onClick = { showActions = false; onReply() }
                )
                DropdownMenuItem(
                    text = { Text("Copy") },
                    leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null) },
                    onClick = { showActions = false; onCopy() }
                )
                if (isMine && message.messageType == "TEXT") {
                    DropdownMenuItem(
                        text = { Text("Edit") },
                        leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                        onClick = { showActions = false; onEdit() }
                    )
                }
                if (isMine) {
                    DropdownMenuItem(
                        text = { Text("Delete", color = RedAlert) },
                        leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null, tint = RedAlert) },
                        onClick = { showActions = false; onDelete() }
                    )
                }
            }
        }
    }
}
