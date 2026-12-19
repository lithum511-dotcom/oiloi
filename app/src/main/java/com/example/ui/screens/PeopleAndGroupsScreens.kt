package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Report
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.PublicProfile
import com.example.data.security.SecurityUtils
import com.example.ui.components.AccentBadge
import com.example.ui.components.BlueChatAvatar
import com.example.ui.components.BlueChatPrimaryButton
import com.example.ui.components.EmptyStateView
import com.example.ui.components.GlassCard3D
import com.example.ui.components.HonestNoticeBanner
import com.example.ui.components.ReportDialog
import com.example.ui.theme.BlueBright
import com.example.ui.theme.LocalBlueChatAccents
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PurplePremium
import com.example.ui.theme.RedAlert
import com.example.viewmodel.BlueChatViewModel

@Composable
fun PeopleScreen(
    viewModel: BlueChatViewModel,
    onOpenChat: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val contacts by viewModel.contacts.collectAsStateWithLifecycle()
    val publicProfiles by viewModel.publicProfiles.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
    val searching by viewModel.searchingUid.collectAsStateWithLifecycle()
    val accents = LocalBlueChatAccents.current

    var uidInput by remember { mutableStateOf("") }
    var searchedOnce by remember { mutableStateOf(false) }
    var filter by remember { mutableStateOf("ACCEPTED") }
    var reportTarget by remember { mutableStateOf<Pair<String, String>?>(null) }

    val profileById = remember(publicProfiles) { publicProfiles.associateBy { it.userId } }
    val filteredContacts = remember(contacts, filter) { contacts.filter { it.status == filter } }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlassCard3D(
                modifier = Modifier.fillMaxWidth(),
                borderColor = BlueBright.copy(alpha = 0.55f)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.QrCode2, contentDescription = "UID QR Card", tint = BlueBright, modifier = Modifier.size(40.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Your Public UID", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            currentUser?.publicUid ?: "—",
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                            color = BlueBright
                        )
                        Text("Share this UID so friends find you without seeing your email.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = {
                        currentUser?.publicUid?.let { uid ->
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("Blue Chat UID", uid))
                            viewModel.showToast("UID copied: $uid")
                        }
                    }) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = stringResource(R.string.cd_copy_uid))
                    }
                }
            }
        }

        item {
            GlassCard3D(modifier = Modifier.fillMaxWidth()) {
                Text("Find Person by UID", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Search queries Cloud Firestore public_profiles only. Private emails are never exposed.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = uidInput,
                        onValueChange = { uidInput = it; searchedOnce = false },
                        placeholder = { Text("BC-XXXX-XXXX") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("uid_search_input")
                    )
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            searchedOnce = true
                            viewModel.searchByPublicUid(uidInput)
                        },
                        enabled = !searching,
                        modifier = Modifier.height(54.dp).testTag("uid_search_button")
                    ) {
                        if (searching) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                        } else {
                            Icon(Icons.Rounded.Search, contentDescription = "Search UID")
                        }
                    }
                }
                if (searchedOnce && !searching && searchResults.isEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text("No profile found for that UID. Ask your friend to copy their BC-XXXX-XXXX code.", color = accents.redAlert, style = MaterialTheme.typography.bodySmall)
                }
                searchResults.forEach { found ->
                    Spacer(Modifier.height(10.dp))
                    PublicProfileCard(
                        profile = found,
                        onAdd = { viewModel.addContact(found) },
                        onChat = { viewModel.openDirectChat(found, onOpenChat) },
                        onBlock = { viewModel.updateContactStatus(found.userId, "BLOCKED") },
                        onReport = { reportTarget = found.userId to found.displayName }
                    )
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("ACCEPTED" to "Contacts", "PENDING" to "Pending", "BLOCKED" to "Blocked").forEach { (key, label) ->
                    FilterChip(
                        selected = filter == key,
                        onClick = { filter = key },
                        label = { Text(label) }
                    )
                }
            }
        }

        if (filteredContacts.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.Rounded.Groups,
                    title = "No ${filter.lowercase()} contacts",
                    subtitle = if (filter == "ACCEPTED") "Search a friend by their unique BLUE CHAT UID above to start a free chat." else "Nothing in this list yet."
                )
            }
        } else {
            items(filteredContacts, key = { it.id }) { relation ->
                val p = profileById[relation.targetUserId]
                val displayName = p?.displayName ?: relation.targetName.ifBlank { "Blue Chat User" }
                val displayUid = p?.publicUid ?: relation.targetPublicUid
                GlassCard3D(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        BlueChatAvatar(
                            name = displayName,
                            avatarUri = p?.avatarUrl,
                            colorIndex = (p?.avatarColorIndex ?: 0L).toInt(),
                            showPresence = filter == "ACCEPTED",
                            isOnline = p?.online == true,
                            size = 46.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(displayName, style = MaterialTheme.typography.titleSmall)
                            Text(displayUid, style = MaterialTheme.typography.labelSmall, color = BlueBright)
                            if (!p?.statusMessage.isNullOrBlank() && filter == "ACCEPTED") {
                                Text(p!!.statusMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            }
                        }
                        when (filter) {
                            "ACCEPTED" -> {
                                Button(onClick = {
                                    val target = p ?: PublicProfile(
                                        id = relation.targetUserId,
                                        userId = relation.targetUserId,
                                        publicUid = relation.targetPublicUid,
                                        displayName = displayName
                                    )
                                    viewModel.openDirectChat(target, onOpenChat)
                                }) {
                                    Text("Chat")
                                }
                                IconButton(onClick = { reportTarget = relation.targetUserId to displayName }) {
                                    Icon(Icons.Rounded.Report, contentDescription = "Report user", tint = accents.redAlert)
                                }
                            }
                            "PENDING" -> {
                                IconButton(onClick = { viewModel.updateContactStatus(relation.targetUserId, "ACCEPTED") }) {
                                    Icon(Icons.Rounded.Check, contentDescription = "Accept", tint = accents.onlineGreen)
                                }
                                IconButton(onClick = { viewModel.removeContact(relation.targetUserId) }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Decline", tint = accents.redAlert)
                                }
                            }
                            "BLOCKED" -> {
                                TextButton(onClick = { viewModel.removeContact(relation.targetUserId) }) {
                                    Text("Unblock")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    reportTarget?.let { (id, label) ->
        ReportDialog(
            targetLabel = label,
            onDismiss = { reportTarget = null },
            onSubmit = { cat, exp ->
                viewModel.submitReport("USER", id, label, cat, exp)
                reportTarget = null
            }
        )
    }
}

@Composable
private fun PublicProfileCard(
    profile: PublicProfile,
    onAdd: () -> Unit,
    onChat: () -> Unit,
    onBlock: () -> Unit,
    onReport: () -> Unit
) {
    val accents = LocalBlueChatAccents.current
    GlassCard3D(
        borderColor = BlueBright.copy(alpha = 0.6f),
        backgroundColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
        contentPadding = PaddingValues(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BlueChatAvatar(
                name = profile.displayName,
                avatarUri = profile.avatarUrl,
                colorIndex = profile.avatarColorIndex.toInt(),
                showPresence = true,
                isOnline = profile.online
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(profile.displayName, style = MaterialTheme.typography.titleMedium)
                Text(profile.publicUid, style = MaterialTheme.typography.labelSmall, color = BlueBright)
                Text(profile.bio, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onAdd, modifier = Modifier.weight(1f)) { Text("Add") }
            OutlinedButton(onClick = onChat, modifier = Modifier.weight(1f)) { Text("Message") }
            IconButton(onClick = onBlock) { Icon(Icons.Rounded.Block, contentDescription = "Block", tint = accents.redAlert) }
            IconButton(onClick = onReport) { Icon(Icons.Rounded.Report, contentDescription = "Report", tint = accents.redAlert) }
        }
    }
}

@Composable
fun GroupsScreen(
    viewModel: BlueChatViewModel,
    onOpenChat: (String) -> Unit,
    onOpenGroupDetails: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val conversations by viewModel.conversations.collectAsStateWithLifecycle()
    val contacts by viewModel.contacts.collectAsStateWithLifecycle()
    val groups = remember(conversations) { conversations.filter { it.isGroup } }

    var showCreate by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                BlueChatPrimaryButton(
                    text = "Create Free Group",
                    onClick = { showCreate = true },
                    icon = Icons.Rounded.GroupAdd,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "create_group_button"
                )
            }
            if (groups.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = Icons.Rounded.Groups,
                        title = "No groups yet",
                        subtitle = "Create a group with Owner, Admin, and Member roles. Group messaging is 100% free."
                    )
                }
            } else {
                items(groups, key = { it.id }) { grp ->
                    GlassCard3D(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onOpenChat(grp.id) },
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            BlueChatAvatar(name = grp.title, isGroup = true, colorIndex = 2, size = 50.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(grp.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${grp.memberUids.size} members · ${grp.description.ifBlank { grp.lastMessagePreview }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                            TextButton(onClick = { onOpenGroupDetails(grp.id) }) {
                                Text("Manage")
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showCreate = true },
            containerColor = PurplePremium,
            contentColor = Color.White,
            modifier = Modifier.align(Alignment.BottomEnd).padding(18.dp)
        ) {
            Icon(Icons.Rounded.GroupAdd, contentDescription = "Create group")
        }
    }

    if (showCreate) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        val selectedIds = remember { mutableStateListOf<String>() }
        val acceptedContacts = contacts.filter { it.status == "ACCEPTED" }

        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("Create Group") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Group Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description (optional)") }, modifier = Modifier.fillMaxWidth())
                    Text("Select members:", style = MaterialTheme.typography.labelMedium)
                    if (acceptedContacts.isEmpty()) {
                        Text("You can create the group now and add contacts later.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        acceptedContacts.forEach { rel ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = rel.targetUserId in selectedIds,
                                    onCheckedChange = { checked ->
                                        if (checked) selectedIds.add(rel.targetUserId) else selectedIds.remove(rel.targetUserId)
                                    }
                                )
                                Text(rel.targetName.ifBlank { rel.targetPublicUid })
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.createGroup(name, desc, selectedIds.toList()) { convId ->
                            showCreate = false
                            onOpenChat(convId)
                        }
                    },
                    enabled = name.isNotBlank()
                ) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Cancel") } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupDetailsScreen(
    groupId: String,
    viewModel: BlueChatViewModel,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val conversations by viewModel.conversations.collectAsStateWithLifecycle()
    val conv = remember(conversations, groupId) { conversations.firstOrNull { it.id == groupId } }
    val publicProfiles by viewModel.publicProfiles.collectAsStateWithLifecycle()
    val profileById = remember(publicProfiles) { publicProfiles.associateBy { it.userId } }
    val myUid = viewModel.currentUserId
    val myRole = when {
        conv?.ownerId == myUid -> "OWNER"
        conv?.adminUids?.contains(myUid) == true -> "ADMIN"
        else -> "MEMBER"
    }
    val canManage = myRole == "OWNER" || myRole == "ADMIN"
    val accents = LocalBlueChatAccents.current

    var editTitle by remember(conv?.title) { mutableStateOf(conv?.title.orEmpty()) }
    var editDesc by remember(conv?.description) { mutableStateOf(conv?.description.orEmpty()) }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Group Details") },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                }
            }
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                GlassCard3D(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BlueChatAvatar(name = conv?.title ?: "Group", isGroup = true, colorIndex = 2, size = 56.dp)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(conv?.title ?: "", style = MaterialTheme.typography.titleLarge)
                            AccentBadge("YOUR ROLE: $myRole", BlueBright, MaterialTheme.colorScheme.primaryContainer)
                        }
                    }
                    if (canManage) {
                        Spacer(Modifier.height(12.dp))
                        OutlinedTextField(value = editTitle, onValueChange = { editTitle = it }, label = { Text("Group Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(value = editDesc, onValueChange = { editDesc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(10.dp))
                        Button(onClick = { viewModel.updateGroup(groupId, title = editTitle, description = editDesc) }) {
                            Text("Save Changes")
                        }
                    } else if (!conv?.description.isNullOrBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(conv!!.description, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            item {
                GlassCard3D(modifier = Modifier.fillMaxWidth()) {
                    Text("Invite Code", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (conv?.inviteRevoked == true) "Invite link revoked." else (conv?.inviteCode ?: "None"),
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                        color = if (conv?.inviteRevoked == true) accents.redAlert else BlueBright
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (conv?.inviteRevoked != true && !conv?.inviteCode.isNullOrBlank()) {
                            OutlinedButton(onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("Group Invite", conv!!.inviteCode))
                                viewModel.showToast("Invite code copied.")
                            }) { Text("Copy") }
                        }
                        if (canManage) {
                            OutlinedButton(onClick = {
                                viewModel.updateGroup(
                                    groupId,
                                    inviteCode = SecurityUtils.generateInviteToken(),
                                    inviteRevoked = false,
                                    feedback = "Invite code rotated."
                                )
                            }) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Rotate")
                            }
                            TextButton(onClick = {
                                viewModel.updateGroup(groupId, inviteRevoked = true, feedback = "Invite code revoked.")
                            }) {
                                Text("Revoke", color = RedAlert)
                            }
                        }
                    }
                }
            }

            val memberIds = conv?.memberUids.orEmpty()
            item {
                Text("Members (${memberIds.size})", style = MaterialTheme.typography.titleMedium)
            }

            items(memberIds, key = { it }) { memberUid ->
                val p = profileById[memberUid]
                val role = when {
                    memberUid == conv?.ownerId -> "OWNER"
                    conv?.adminUids?.contains(memberUid) == true -> "ADMIN"
                    else -> "MEMBER"
                }
                GlassCard3D(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        BlueChatAvatar(name = p?.displayName ?: "Member", avatarUri = p?.avatarUrl, size = 42.dp)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(p?.displayName ?: "Blue Chat Member", style = MaterialTheme.typography.titleSmall)
                            Text(p?.publicUid ?: "", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        AccentBadge(
                            label = role,
                            color = if (role == "OWNER") accents.purplePremium else if (role == "ADMIN") BlueBright else MaterialTheme.colorScheme.onSurfaceVariant,
                            containerColor = if (role == "OWNER") accents.purpleContainer else MaterialTheme.colorScheme.surfaceVariant
                        )
                    }
                    if (myRole == "OWNER" && memberUid != myUid) {
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = {
                                val nextAdmins = if (role == "ADMIN") {
                                    conv?.adminUids.orEmpty() - memberUid
                                } else {
                                    (conv?.adminUids.orEmpty() + memberUid).distinct()
                                }
                                viewModel.updateGroup(groupId, adminUids = nextAdmins, feedback = "Member role updated.")
                            }) { Text(if (role == "ADMIN") "Demote" else "Make Admin") }
                            TextButton(onClick = {
                                viewModel.updateGroup(
                                    groupId,
                                    memberUids = memberIds - memberUid,
                                    adminUids = conv?.adminUids.orEmpty() - memberUid,
                                    feedback = "Member removed."
                                )
                            }) {
                                Text("Remove", color = RedAlert)
                            }
                        }
                    }
                }
            }

            item {
                HonestNoticeBanner(
                    text = "Group role checks are enforced server-side in Firestore Security Rules. Removed members lose read/write access immediately.",
                    accent = BlueBright,
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                )
            }
            if (conv?.ownerId == myUid) {
                item {
                    Button(
                        onClick = {
                            viewModel.deleteConversation(groupId) { onBack() }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RedAlert),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Delete Group") }
                }
            }
        }
    }
}
