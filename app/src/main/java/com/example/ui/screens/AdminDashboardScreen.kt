package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.ExternalLink
import com.example.ui.components.AccentBadge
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    viewModel: BlueChatViewModel,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    var tab by remember { mutableStateOf("OVERVIEW") }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Admin Dashboard") },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                }
            }
        )

        if (!isAdmin) {
            Column(modifier = Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.Center) {
                EmptyStateView(
                    icon = Icons.Rounded.AdminPanelSettings,
                    title = "Administrator Access Required",
                    subtitle = "Admin access is enforced server-side in Firestore Security Rules via verified admin membership. No hardcoded passwords exist."
                )
            }
            return@Column
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "OVERVIEW" to "Overview",
                "REPORTS" to "Reports",
                "USERS" to "Users",
                "LINKS" to "External Links",
                "APP" to "App Config",
                "AUDIT" to "Audit Log"
            ).forEach { (key, label) ->
                FilterChip(selected = tab == key, onClick = { tab = key }, label = { Text(label) })
            }
        }

        when (tab) {
            "OVERVIEW" -> AdminOverviewTab(viewModel)
            "REPORTS" -> AdminReportsTab(viewModel)
            "USERS" -> AdminUsersTab(viewModel)
            "LINKS" -> AdminLinksTab(viewModel)
            "APP" -> AdminAppConfigTab(viewModel)
            "AUDIT" -> AdminAuditTab(viewModel)
        }
    }
}

@Composable
private fun AdminOverviewTab(viewModel: BlueChatViewModel) {
    val users by viewModel.allUsersAdmin.collectAsStateWithLifecycle()
    val reports by viewModel.reports.collectAsStateWithLifecycle()
    val conversations by viewModel.conversations.collectAsStateWithLifecycle()
    val links by viewModel.externalLinks.collectAsStateWithLifecycle()
    val accents = LocalBlueChatAccents.current
    val openReports = remember(reports) { reports.count { it.status == "OPEN" } }
    val groupCount = remember(conversations) { conversations.count { it.isGroup } }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            HonestNoticeBanner(
                text = "Firebase Admin RBAC active. Private message contents are excluded from overview metrics. All messaging on BLUE CHAT is 100% free.",
                accent = accents.purplePremium,
                containerColor = accents.purpleContainer,
                icon = Icons.Rounded.Shield
            )
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricTile("Users", "${users.size}", BlueBright, Modifier.weight(1f))
                MetricTile("Groups", "$groupCount", accents.onlineGreen, Modifier.weight(1f))
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricTile("Open Reports", "$openReports", accents.redAlert, Modifier.weight(1f))
                MetricTile("External Links", "${links.size}", PurplePremium, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun MetricTile(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    GlassCard3D(modifier = modifier, borderColor = color.copy(alpha = 0.45f)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(4.dp))
        Text(value, style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold), color = color)
    }
}

@Composable
private fun AdminReportsTab(viewModel: BlueChatViewModel) {
    val reports by viewModel.reports.collectAsStateWithLifecycle()
    val accents = LocalBlueChatAccents.current

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (reports.isEmpty()) {
            item { EmptyStateView(icon = Icons.Rounded.Shield, title = "No reports in queue", subtitle = "Submitted user, chat, and group reports appear here.") }
        } else {
            items(reports, key = { it.id }) { report ->
                GlassCard3D(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        AccentBadge(
                            report.status,
                            if (report.status == "OPEN") accents.redAlert else accents.onlineGreen,
                            if (report.status == "OPEN") accents.redContainer else accents.onlineContainer
                        )
                        Text(formatDateTime(report.createdAt?.toDate()?.time ?: System.currentTimeMillis()), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text("${report.targetType}: ${report.targetLabel}", style = MaterialTheme.typography.titleSmall)
                    Text("Category: ${report.category}", style = MaterialTheme.typography.labelSmall, color = BlueBright)
                    if (report.explanation.isNotBlank()) {
                        Text(report.explanation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { viewModel.adminResolveReport(report.id, "REVIEWED", "Marked under review") }) { Text("Review") }
                        Button(onClick = { viewModel.adminResolveReport(report.id, "RESOLVED", "Resolved by admin") }) { Text("Resolve") }
                        TextButton(onClick = { viewModel.adminResolveReport(report.id, "DISMISSED", "No policy violation") }) { Text("Dismiss") }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminUsersTab(viewModel: BlueChatViewModel) {
    val users by viewModel.allUsersAdmin.collectAsStateWithLifecycle()
    val accents = LocalBlueChatAccents.current

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (users.isEmpty()) {
            item { EmptyStateView(icon = Icons.Rounded.AdminPanelSettings, title = "No users loaded", subtitle = "Registered user profiles appear here.") }
        } else {
            items(users, key = { it.userId }) { u ->
                GlassCard3D(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(u.displayName, style = MaterialTheme.typography.titleSmall)
                            Text(u.publicUid, style = MaterialTheme.typography.labelSmall, color = BlueBright)
                            Text("Warnings: ${u.warningCount}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (u.suspended) AccentBadge("SUSPENDED", accents.redAlert, accents.redContainer)
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { viewModel.adminWarnUser(u, "Moderator warning issued") }) { Text("Warn") }
                        if (u.userId != viewModel.currentUserId) {
                            TextButton(onClick = {
                                viewModel.adminSetUserSuspended(
                                    u,
                                    !u.suspended,
                                    if (!u.suspended) "Suspended by admin" else "Restored by admin"
                                )
                            }) {
                                Text(if (u.suspended) "Restore" else "Suspend", color = if (u.suspended) accents.onlineGreen else RedAlert)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminLinksTab(viewModel: BlueChatViewModel) {
    val links by viewModel.externalLinks.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<ExternalLink?>(null) }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            HonestNoticeBanner(
                text = "These optional owner-supplied external URLs are clearly marked external and never used for authentication or payments.",
                accent = BlueBright,
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            )
        }
        item {
            OutlinedButton(
                onClick = {
                    editing = ExternalLink(
                        id = "",
                        label = "New External Link",
                        url = "https://",
                        description = "External destination",
                        enabled = true,
                        sortOrder = links.size.toLong() + 1L
                    )
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Add External Link")
            }
        }
        items(links, key = { it.id }) { link ->
            GlassCard3D(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(link.label, style = MaterialTheme.typography.titleSmall)
                        Text(link.url, style = MaterialTheme.typography.labelSmall, color = BlueBright)
                    }
                    Switch(checked = link.enabled, onCheckedChange = {
                        viewModel.adminSaveExternalLink(link.id, link.label, link.url, link.description, it, link.sortOrder)
                    })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { editing = link }) { Text("Edit") }
                    IconButton(onClick = { viewModel.adminDeleteExternalLink(link.id) }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete link", tint = RedAlert)
                    }
                }
            }
        }
    }

    editing?.let { current ->
        var label by remember(current.id) { mutableStateOf(current.label) }
        var url by remember(current.id) { mutableStateOf(current.url) }
        var desc by remember(current.id) { mutableStateOf(current.description) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(if (current.id.isBlank()) "Add External Link" else "Edit External Link") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Label") })
                    OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("URL") })
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.adminSaveExternalLink(
                        current.id.takeIf { it.isNotBlank() },
                        label,
                        url,
                        desc,
                        current.enabled,
                        current.sortOrder
                    )
                    editing = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun AdminAppConfigTab(viewModel: BlueChatViewModel) {
    val config by viewModel.appConfig.collectAsStateWithLifecycle()
    var botEnabled by remember(config) { mutableStateOf(config.botEnabled) }
    var maintenanceMode by remember(config) { mutableStateOf(config.maintenanceMode) }
    var support by remember(config) { mutableStateOf(config.supportContact) }
    var banner by remember(config) { mutableStateOf(config.welcomeBanner) }
    var announcement by remember(config) { mutableStateOf(config.announcement) }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            GlassCard3D(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Blue Chat AI Assistant Enabled", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    Switch(checked = botEnabled, onCheckedChange = { botEnabled = it })
                }
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Maintenance Mode Banner", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    Switch(checked = maintenanceMode, onCheckedChange = { maintenanceMode = it })
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(value = announcement, onValueChange = { announcement = it.take(280) }, label = { Text("Global Announcement Banner") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = support, onValueChange = { support = it.take(160) }, label = { Text("Support Contact") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = banner, onValueChange = { banner = it.take(280) }, label = { Text("Welcome Banner Text") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        viewModel.adminUpdateAppConfig(botEnabled, maintenanceMode, support, banner, announcement)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Save Configuration") }
            }
        }
    }
}

@Composable
private fun AdminAuditTab(viewModel: BlueChatViewModel) {
    val logs by viewModel.auditLogs.collectAsStateWithLifecycle()
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (logs.isEmpty()) {
            item { EmptyStateView(icon = Icons.Rounded.Shield, title = "No audit events", subtitle = "Moderation and config actions are logged automatically.") }
        } else {
            items(logs, key = { it.id }) { log ->
                GlassCard3D(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(10.dp)) {
                    Text(log.action, style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily), color = BlueBright)
                    Text("${log.target} — ${log.reason}", style = MaterialTheme.typography.bodySmall)
                    Text(formatDateTime(log.createdAt?.toDate()?.time ?: System.currentTimeMillis()), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
