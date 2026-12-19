package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.ExternalLink
import com.example.ui.components.AccentBadge
import com.example.ui.components.BlueChatAvatar
import com.example.ui.components.EmptyStateView
import com.example.ui.components.GlassCard3D
import com.example.ui.components.HonestNoticeBanner
import com.example.ui.components.formatDateTime
import com.example.ui.theme.BlueBright
import com.example.ui.theme.LocalBlueChatAccents
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PurplePremium
import com.example.ui.theme.RedAlert
import com.example.viewmodel.BlueChatViewModel

enum class SettingsSubRoute {
    HUB, PROFILE, PRIVACY, NOTIFICATIONS, THEME, LOCKED_CHATS, LINKED_DEVICES, EXTERNAL_LINKS, HELP, ADMIN
}

@Composable
fun SettingsFlowScreen(
    viewModel: BlueChatViewModel,
    initialSubRoute: SettingsSubRoute = SettingsSubRoute.HUB,
    onBackToRoot: () -> Unit = {},
    onSignOut: () -> Unit = {}
) {
    var subRoute by remember { mutableStateOf(initialSubRoute) }

    when (subRoute) {
        SettingsSubRoute.HUB -> SettingsHub(viewModel, onOpen = { subRoute = it }, onSignOut = onSignOut)
        SettingsSubRoute.PROFILE -> ProfileEditorScreen(viewModel) {
            if (initialSubRoute == SettingsSubRoute.PROFILE) onBackToRoot() else subRoute = SettingsSubRoute.HUB
        }
        SettingsSubRoute.PRIVACY -> PrivacySettingsScreen(viewModel) { subRoute = SettingsSubRoute.HUB }
        SettingsSubRoute.NOTIFICATIONS -> NotificationPrefsScreen(viewModel) { subRoute = SettingsSubRoute.HUB }
        SettingsSubRoute.THEME -> ThemeSettingsScreen(viewModel) { subRoute = SettingsSubRoute.HUB }
        SettingsSubRoute.LOCKED_CHATS -> LockedChatsManagerScreen(viewModel) { subRoute = SettingsSubRoute.HUB }
        SettingsSubRoute.LINKED_DEVICES -> LinkedDevicesScreen { subRoute = SettingsSubRoute.HUB }
        SettingsSubRoute.EXTERNAL_LINKS -> ExternalLinksScreen(viewModel) { subRoute = SettingsSubRoute.HUB }
        SettingsSubRoute.HELP -> HelpAboutScreen(viewModel) { subRoute = SettingsSubRoute.HUB }
        SettingsSubRoute.ADMIN -> AdminDashboardScreen(viewModel) { subRoute = SettingsSubRoute.HUB }
    }
}

@Composable
private fun SettingsHub(
    viewModel: BlueChatViewModel,
    onOpen: (SettingsSubRoute) -> Unit,
    onSignOut: () -> Unit
) {
    val user by viewModel.currentUser.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val accents = LocalBlueChatAccents.current
    var showDeleteConfirm by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            GlassCard3D(
                modifier = Modifier.fillMaxWidth(),
                onClick = { onOpen(SettingsSubRoute.PROFILE) },
                borderColor = BlueBright.copy(alpha = 0.5f)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    BlueChatAvatar(name = user?.displayName ?: "User", avatarUri = user?.avatarUrl, showPresence = true, isOnline = true, size = 56.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(user?.displayName ?: "User", style = MaterialTheme.typography.titleLarge)
                            if (isAdmin) {
                                Spacer(Modifier.width(6.dp))
                                AccentBadge("ADMIN", accents.purplePremium, accents.purpleContainer)
                            }
                        }
                        Text(user?.publicUid ?: "", style = MaterialTheme.typography.labelSmall, color = BlueBright)
                        Text(user?.bio ?: "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null)
                }
            }
        }

        item {
            HonestNoticeBanner(
                text = "BLUE CHAT — CONNECT BEYOND LIMITS. All text, voice, image, and group messaging is 100% free.",
                accent = accents.onlineGreen,
                containerColor = accents.onlineContainer,
                icon = Icons.Rounded.AutoAwesome
            )
        }
        item {
            SettingsRow("Edit Profile & UID", "Avatar, name, bio, status", Icons.Rounded.Person, BlueBright) { onOpen(SettingsSubRoute.PROFILE) }
        }
        item {
            SettingsRow("Theme & Chat Appearance", "Dark / Light / System, spacing, motion", Icons.Rounded.Palette, PurplePremium) { onOpen(SettingsSubRoute.THEME) }
        }
        item {
            SettingsRow("Locked Chats & PIN", "Salted SHA-256 chat lock vault", Icons.Rounded.Lock, PurplePremium) { onOpen(SettingsSubRoute.LOCKED_CHATS) }
        }
        item {
            SettingsRow("Privacy & Security", "Online visibility, read receipts, policy", Icons.Rounded.PrivacyTip, BlueBright) { onOpen(SettingsSubRoute.PRIVACY) }
        }
        item {
            SettingsRow("Notifications", "Messages, calls, groups, status", Icons.Rounded.Notifications, accents.onlineGreen) { onOpen(SettingsSubRoute.NOTIFICATIONS) }
        }
        item {
            SettingsRow("Linked Devices", "Active Firebase Auth session info", Icons.Rounded.Devices, BlueBright) { onOpen(SettingsSubRoute.LINKED_DEVICES) }
        }
        item {
            SettingsRow("External Links", "Optional owner-provided destinations", Icons.Rounded.Link, BlueBright) { onOpen(SettingsSubRoute.EXTERNAL_LINKS) }
        }
        item {
            SettingsRow("Admin Dashboard & Moderation", "Reports, users, links, config, audit logs", Icons.Rounded.AdminPanelSettings, accents.purplePremium, testTag = "open_admin_button") {
                onOpen(SettingsSubRoute.ADMIN)
            }
        }
        item {
            SettingsRow("Help, About & Terms", "Cloud setup info, privacy policy, support", Icons.Rounded.Info, MaterialTheme.colorScheme.onSurfaceVariant) { onOpen(SettingsSubRoute.HELP) }
        }
        item {
            Spacer(Modifier.height(6.dp))
            OutlinedButton(
                onClick = onSignOut,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = RedAlert)
                Spacer(Modifier.width(8.dp))
                Text("Sign Out", color = RedAlert)
            }
        }
        item {
            TextButton(
                onClick = { showDeleteConfirm = true },
                modifier = Modifier.fillMaxWidth().testTag("delete_account_button")
            ) {
                Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = RedAlert, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Delete My Profile Data", color = RedAlert)
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Profile Data?") },
            text = { Text("This deletes your Cloud Firestore profile, settings, contacts, calls, and notifications permanently and signs you out.") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = RedAlert),
                    onClick = {
                        showDeleteConfirm = false
                        viewModel.deleteAccountData(onDone = onSignOut)
                    }
                ) { Text("Delete & Sign Out") }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun SettingsRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    testTag: String? = null,
    onClick: () -> Unit
) {
    GlassCard3D(
        modifier = Modifier.fillMaxWidth().then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        onClick = onClick,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SubHeader(title: String, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    TopAppBar(
        title = { Text(title) },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back))
            }
        }
    )
}

@Composable
fun ProfileEditorScreen(viewModel: BlueChatViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val user by viewModel.currentUser.collectAsStateWithLifecycle()
    var name by remember(user?.displayName) { mutableStateOf(user?.displayName.orEmpty()) }
    var bio by remember(user?.bio) { mutableStateOf(user?.bio.orEmpty()) }
    var statusMsg by remember(user?.statusMessage) { mutableStateOf(user?.statusMessage.orEmpty()) }
    var pickedAvatar by remember(user?.avatarUrl) { mutableStateOf(user?.avatarUrl) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) pickedAvatar = uri.toString()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SubHeader("Profile", onBack)
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                GlassCard3D(modifier = Modifier.fillMaxWidth()) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        BlueChatAvatar(name = name.ifBlank { "U" }, avatarUri = pickedAvatar, size = 84.dp)
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                            Text("Choose Photo")
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(user?.publicUid ?: "", style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily), color = BlueBright)
                            IconButton(onClick = {
                                user?.publicUid?.let { uid ->
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("Blue Chat UID", uid))
                                    viewModel.showToast("UID copied: $uid")
                                }
                            }) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = stringResource(R.string.cd_copy_uid))
                            }
                        }
                        Text("Account email (private): ${user?.email.orEmpty()}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            item {
                GlassCard3D(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Display Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(value = bio, onValueChange = { bio = it.take(200) }, label = { Text("Bio / About") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(value = statusMsg, onValueChange = { statusMsg = it.take(120) }, label = { Text("Status Message") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = { viewModel.updateProfile(name, bio, statusMsg, pickedAvatar) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Save Profile") }
                }
            }
        }
    }
}

@Composable
private fun PrivacySettingsScreen(viewModel: BlueChatViewModel, onBack: () -> Unit) {
    val s by viewModel.settings.collectAsStateWithLifecycle()
    Column(modifier = Modifier.fillMaxSize()) {
        SubHeader("Privacy & Security", onBack)
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                GlassCard3D(modifier = Modifier.fillMaxWidth()) {
                    Text("Who can see my Online Status", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("EVERYONE", "CONTACTS", "NOBODY").forEach { opt ->
                            FilterChip(
                                selected = s.onlineVisibility == opt,
                                onClick = { viewModel.updateSettingFlags(mapOf("onlineVisibility" to opt)) },
                                label = { Text(opt.lowercase().replaceFirstChar { it.uppercase() }) }
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("Who can see my Last Seen", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("EVERYONE", "CONTACTS", "NOBODY").forEach { opt ->
                            FilterChip(
                                selected = s.lastSeenVisibility == opt,
                                onClick = { viewModel.updateSettingFlags(mapOf("lastSeenVisibility" to opt)) },
                                label = { Text(opt.lowercase().replaceFirstChar { it.uppercase() }) }
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    ToggleRow("Read receipts", "Show double checks when read", s.readReceiptsEnabled) {
                        viewModel.updateSettingFlags(mapOf("readReceiptsEnabled" to it))
                    }
                }
            }
            item {
                GlassCard3D(modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.privacy_policy_title), style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Text(stringResource(R.string.privacy_policy_body), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun NotificationPrefsScreen(viewModel: BlueChatViewModel, onBack: () -> Unit) {
    val s by viewModel.settings.collectAsStateWithLifecycle()
    Column(modifier = Modifier.fillMaxSize()) {
        SubHeader("Notification Settings", onBack)
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                GlassCard3D(modifier = Modifier.fillMaxWidth()) {
                    ToggleRow("Direct messages", "In-app alerts for new texts", s.notifyMessages) {
                        viewModel.updateSettingFlags(mapOf("notifyMessages" to it))
                    }
                    ToggleRow("Calls", "Alert on incoming call events", s.notifyCalls) {
                        viewModel.updateSettingFlags(mapOf("notifyCalls" to it))
                    }
                    ToggleRow("Groups", "Group activity & invites", s.notifyGroups) {
                        viewModel.updateSettingFlags(mapOf("notifyGroups" to it))
                    }
                    ToggleRow("Status updates", "New posts from contacts", s.notifyStatus) {
                        viewModel.updateSettingFlags(mapOf("notifyStatus" to it))
                    }
                }
            }
            item {
                HonestNoticeBanner("In-app Cloud Firestore notifications work immediately. Background push alerts require enabling Firebase Cloud Messaging (FCM) in your Firebase Console.")
            }
        }
    }
}

@Composable
private fun ThemeSettingsScreen(viewModel: BlueChatViewModel, onBack: () -> Unit) {
    val s by viewModel.settings.collectAsStateWithLifecycle()
    Column(modifier = Modifier.fillMaxSize()) {
        SubHeader("Theme & Appearance", onBack)
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                GlassCard3D(modifier = Modifier.fillMaxWidth()) {
                    Text("Color Theme", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("DARK" to "Dark", "LIGHT" to "Light", "SYSTEM" to "System").forEach { (key, label) ->
                            FilterChip(
                                selected = s.themeMode == key,
                                onClick = { viewModel.setThemeMode(key) },
                                label = { Text(label) }
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    ToggleRow("Compact message spacing", "Fit more messages on screen", s.compactSpacing) {
                        viewModel.updateSettingFlags(mapOf("compactSpacing" to it))
                    }
                    ToggleRow("Reduced motion", "Minimize animations", s.reducedMotion) {
                        viewModel.updateSettingFlags(mapOf("reducedMotion" to it))
                    }
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = {
                        viewModel.updateSettingFlags(
                            mapOf("themeMode" to "DARK", "compactSpacing" to false, "reducedMotion" to false),
                            feedback = "Appearance reset to default."
                        )
                    }) {
                        Text("Reset Appearance to Default")
                    }
                }
            }
        }
    }
}

@Composable
private fun LockedChatsManagerScreen(viewModel: BlueChatViewModel, onBack: () -> Unit) {
    val s by viewModel.settings.collectAsStateWithLifecycle()
    var pin by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        SubHeader("Locked Chats & PIN", onBack)
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                HonestNoticeBanner(
                    text = stringResource(R.string.chat_lock_boundary_note),
                    accent = LocalBlueChatAccents.current.purplePremium,
                    containerColor = LocalBlueChatAccents.current.purpleContainer,
                    icon = Icons.Rounded.Shield
                )
            }
            item {
                GlassCard3D(modifier = Modifier.fillMaxWidth()) {
                    Text(if (s.chatLockPinHash.isNullOrBlank()) "Create Chat Lock PIN" else "Update Chat Lock PIN", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = pin,
                        onValueChange = { if (it.length <= 8 && it.all { c -> c.isDigit() }) pin = it },
                        label = { Text("New PIN (4–8 digits)") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                viewModel.setChatLockPin(pin)
                                pin = ""
                            },
                            enabled = pin.length >= 4
                        ) { Text("Save PIN") }
                        if (!s.chatLockPinHash.isNullOrBlank()) {
                            OutlinedButton(onClick = { viewModel.setChatLockPin(null) }) {
                                Text("Remove PIN", color = RedAlert)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LinkedDevicesScreen(onBack: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize()) {
        SubHeader("Linked Devices", onBack)
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                GlassCard3D(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Devices, contentDescription = null, tint = LocalBlueChatAccents.current.onlineGreen, modifier = Modifier.size(32.dp))
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("This Android Device", style = MaterialTheme.typography.titleMedium)
                            Text("Active now • Firebase Auth Google session", style = MaterialTheme.typography.bodySmall, color = LocalBlueChatAccents.current.onlineGreen)
                        }
                    }
                }
            }
            item {
                HonestNoticeBanner("Your chats, contacts, groups, and settings sync in real time with Cloud Firestore whenever you sign in with the same Google account.")
            }
        }
    }
}

@Composable
private fun ExternalLinksScreen(viewModel: BlueChatViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val links by viewModel.externalLinks.collectAsStateWithLifecycle()
    var pendingLink by remember { mutableStateOf<ExternalLink?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        SubHeader("External Links", onBack)
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                HonestNoticeBanner(stringResource(R.string.external_link_warning), accent = BlueBright, containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
            }
            val enabledLinks = links.filter { it.enabled }
            if (enabledLinks.isEmpty()) {
                item {
                    EmptyStateView(icon = Icons.Rounded.Link, title = "No external links", subtitle = "Admins can configure optional external resources in Admin → External Links.")
                }
            } else {
                items(enabledLinks, key = { it.id }) { link ->
                    GlassCard3D(modifier = Modifier.fillMaxWidth(), onClick = { pendingLink = link }) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Rounded.Link, contentDescription = null, tint = BlueBright)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(link.label, style = MaterialTheme.typography.titleSmall)
                                Text(link.url, style = MaterialTheme.typography.labelSmall, color = BlueBright)
                                Text(link.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = "External link")
                        }
                    }
                }
            }
        }
    }

    pendingLink?.let { link ->
        AlertDialog(
            onDismissRequest = { pendingLink = null },
            title = { Text("Leave Blue Chat?") },
            text = {
                Text("${stringResource(R.string.external_link_warning)}\n\nDestination: ${link.url}")
            },
            confirmButton = {
                Button(onClick = {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link.url)))
                    }.onFailure { viewModel.showToast("Could not open browser for this URL.") }
                    pendingLink = null
                }) { Text("Open Externally") }
            },
            dismissButton = { TextButton(onClick = { pendingLink = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun HelpAboutScreen(viewModel: BlueChatViewModel, onBack: () -> Unit) {
    val config by viewModel.appConfig.collectAsStateWithLifecycle()
    Column(modifier = Modifier.fillMaxSize()) {
        SubHeader("Help, About & Terms", onBack)
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                HonestNoticeBanner(
                    text = stringResource(R.string.ai_bot_badge_notice),
                    icon = Icons.Rounded.AutoAwesome
                )
            }
            item {
                GlassCard3D(modifier = Modifier.fillMaxWidth()) {
                    Text("BLUE CHAT — Android Edition", style = MaterialTheme.typography.titleLarge)
                    Text(stringResource(R.string.tagline), style = MaterialTheme.typography.labelSmall, color = BlueBright)
                    Spacer(Modifier.height(6.dp))
                    Text(config.welcomeBanner, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(6.dp))
                    Text("Support Contact: ${config.supportContact}", style = MaterialTheme.typography.labelSmall, color = BlueBright)
                }
            }
            item {
                GlassCard3D(modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.terms_title), style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Text(stringResource(R.string.terms_body), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun NotificationsScreen(viewModel: BlueChatViewModel, onBack: () -> Unit) {
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    Column(modifier = Modifier.fillMaxSize()) {
        SubHeader("Notifications", onBack)
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = { viewModel.markAllNotificationsRead() }) { Text("Mark all read") }
        }
        if (notifications.isEmpty()) {
            EmptyStateView(icon = Icons.Rounded.Notifications, title = "All caught up", subtitle = "No notifications right now.")
        } else {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(notifications, key = { it.id }) { n ->
                    GlassCard3D(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { if (!n.read) viewModel.markNotificationRead(n.id) },
                        borderColor = if (!n.read) BlueBright.copy(alpha = 0.6f) else null,
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            AccentBadge(n.category, BlueBright, MaterialTheme.colorScheme.primaryContainer)
                            Text(formatDateTime(n.createdAt?.toDate()?.time ?: System.currentTimeMillis()), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(n.title, style = MaterialTheme.typography.titleSmall)
                        Text(n.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun ToggleRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
