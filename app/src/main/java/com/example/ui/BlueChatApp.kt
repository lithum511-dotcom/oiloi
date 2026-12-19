package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material.icons.outlined.RadioButtonChecked
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.data.firebase.attemptAutoSignIn
import com.example.data.firebase.performSignOut
import com.example.data.repository.BlueChatRepository
import com.example.ui.components.BlueChatAvatar
import com.example.ui.components.BlueChatLogo3D
import com.example.ui.components.EmptyStateView
import com.example.ui.components.HonestNoticeBanner
import com.example.ui.screens.ActiveCallScreen
import com.example.ui.screens.ActiveCallSession
import com.example.ui.screens.AuthFlowScreen
import com.example.ui.screens.CallsScreen
import com.example.ui.screens.ChatRoomScreen
import com.example.ui.screens.ChatsListScreen
import com.example.ui.screens.GroupDetailsScreen
import com.example.ui.screens.GroupsScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.PeopleScreen
import com.example.ui.screens.SettingsFlowScreen
import com.example.ui.screens.SettingsSubRoute
import com.example.ui.screens.StatusFeedScreen
import com.example.ui.theme.BlueBright
import com.example.ui.theme.BlueChatTheme
import com.example.ui.theme.LocalBlueChatAccents
import com.example.ui.theme.ThemeMode
import com.example.viewmodel.AsyncUiState
import com.example.viewmodel.BlueChatViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

private enum class MainTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    CHATS(R.string.nav_chats, Icons.Rounded.ChatBubble, Icons.Outlined.ChatBubbleOutline),
    PEOPLE(R.string.nav_contacts, Icons.Rounded.People, Icons.Outlined.PeopleOutline),
    GROUPS(R.string.nav_groups, Icons.Rounded.Groups, Icons.Outlined.Groups),
    CALLS(R.string.nav_calls, Icons.Rounded.Call, Icons.Outlined.Call),
    STATUS(R.string.nav_status, Icons.Rounded.RadioButtonChecked, Icons.Outlined.RadioButtonChecked),
    SETTINGS(R.string.nav_settings, Icons.Rounded.Settings, Icons.Outlined.Settings)
}

@Composable
fun BlueChatApp() {
    val context = LocalContext.current
    val credentialManager = remember { CredentialManager.create(context) }
    val repository = remember(context.applicationContext) { BlueChatRepository(context.applicationContext) }
    val authScope = rememberCoroutineScope()

    var currentUid by remember { mutableStateOf(Firebase.auth.currentUser?.uid) }
    var autoSignInChecked by remember { mutableStateOf(Firebase.auth.currentUser != null) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUid = auth.currentUser?.uid
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (Firebase.auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                    currentUid = Firebase.auth.currentUser?.uid
                    autoSignInChecked = true
                },
                onUnauthenticated = { autoSignInChecked = true },
                scope = authScope
            )
        }
    }

    val uid = currentUid
    if (uid == null) {
        BlueChatTheme(themeMode = ThemeMode.DARK) {
            AuthFlowScreen(
                credentialManager = credentialManager,
                isCheckingSession = !autoSignInChecked,
                onAuthSuccess = { currentUid = Firebase.auth.currentUser?.uid }
            )
        }
        return
    }

    key(uid) {
        val viewModel: BlueChatViewModel = viewModel(
            key = uid,
            factory = BlueChatViewModel.Factory(repository = repository, currentUserId = uid)
        )
        AuthenticatedBlueChatShell(
            viewModel = viewModel,
            onSignOut = {
                performSignOut(
                    credentialManager = credentialManager,
                    scope = authScope,
                    onComplete = { currentUid = null }
                )
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedBlueChatShell(
    viewModel: BlueChatViewModel,
    onSignOut: () -> Unit
) {
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val bootstrapState by viewModel.bootstrapState.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
    val unreadNotifs by viewModel.unreadNotificationCount.collectAsStateWithLifecycle()
    val appConfig by viewModel.appConfig.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(toastMessage) {
        val msg = toastMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.consumeToast()
    }

    val resolvedThemeMode = remember(themeMode) {
        ThemeMode.entries.firstOrNull { it.name == themeMode } ?: ThemeMode.DARK
    }
    BlueChatTheme(themeMode = resolvedThemeMode) {
        val accents = LocalBlueChatAccents.current

        when (val bs = bootstrapState) {
            is AsyncUiState.Loading -> {
                if (currentUser == null) {
                    Box(
                        modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            BlueChatLogo3D(size = 64.dp)
                            CircularProgressIndicator()
                            Text("Connecting to BLUE CHAT…", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    return@BlueChatTheme
                }
            }
            is AsyncUiState.Error -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(24.dp).windowInsetsPadding(WindowInsets.safeDrawing),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        BlueChatLogo3D(size = 56.dp)
                        Text("Connection issue", style = MaterialTheme.typography.titleLarge)
                        Text(bs.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(onClick = { viewModel.bootstrap() }) { Text("Retry") }
                            Button(onClick = onSignOut) { Text("Sign Out") }
                        }
                    }
                }
                return@BlueChatTheme
            }
            AsyncUiState.Idle -> Unit
        }

        var activeTab by remember { mutableStateOf(MainTab.CHATS) }
        var openChatId by remember { mutableStateOf<String?>(null) }
        var openGroupDetailsId by remember { mutableStateOf<String?>(null) }
        var activeCall by remember { mutableStateOf<ActiveCallSession?>(null) }
        var showNotifications by remember { mutableStateOf(false) }
        var showProfileQuick by remember { mutableStateOf(false) }

        LaunchedEffect(openChatId) {
            viewModel.selectConversation(openChatId)
        }

        if (activeCall != null) {
            ActiveCallScreen(
                session = activeCall!!,
                viewModel = viewModel,
                onEnd = { activeCall = null }
            )
            return@BlueChatTheme
        }

        if (openGroupDetailsId != null) {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.safeDrawing
            ) { innerPadding ->
                Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                    GroupDetailsScreen(
                        groupId = openGroupDetailsId!!,
                        viewModel = viewModel,
                        onBack = { openGroupDetailsId = null }
                    )
                }
            }
            return@BlueChatTheme
        }

        if (showNotifications) {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.safeDrawing
            ) { innerPadding ->
                Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                    NotificationsScreen(viewModel = viewModel, onBack = { showNotifications = false })
                }
            }
            return@BlueChatTheme
        }

        if (showProfileQuick) {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.safeDrawing
            ) { innerPadding ->
                Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                    SettingsFlowScreen(
                        viewModel = viewModel,
                        initialSubRoute = SettingsSubRoute.PROFILE,
                        onBackToRoot = { showProfileQuick = false },
                        onSignOut = onSignOut
                    )
                }
            }
            return@BlueChatTheme
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWideScreen = maxWidth >= 720.dp

            if (!isWideScreen && openChatId != null) {
                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    contentWindowInsets = WindowInsets.safeDrawing
                ) { innerPadding ->
                    Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                        ChatRoomScreen(
                            conversationId = openChatId!!,
                            viewModel = viewModel,
                            onBack = { openChatId = null },
                            onStartCall = { name, uid, type ->
                                activeCall = ActiveCallSession(openChatId!!, name, uid, type)
                            },
                            onOpenGroupDetails = { gid -> openGroupDetailsId = gid }
                        )
                    }
                }
                return@BoxWithConstraints
            }

            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.safeDrawing,
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                BlueChatLogo3D(size = 34.dp)
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        "BLUE CHAT",
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        stringResource(R.string.tagline),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = BlueBright
                                    )
                                }
                            }
                        },
                        actions = {
                            IconButton(onClick = { showNotifications = true }) {
                                BadgedBox(
                                    badge = {
                                        if (unreadNotifs > 0) {
                                            Badge { Text(unreadNotifs.coerceAtMost(9).toString()) }
                                        }
                                    }
                                ) {
                                    Icon(
                                        Icons.Rounded.Notifications,
                                        contentDescription = stringResource(R.string.cd_notifications)
                                    )
                                }
                            }
                            IconButton(onClick = { showProfileQuick = true }) {
                                BlueChatAvatar(
                                    name = currentUser?.displayName ?: "Me",
                                    avatarUri = currentUser?.avatarUrl,
                                    showPresence = true,
                                    isOnline = true,
                                    size = 32.dp
                                )
                            }
                        }
                    )
                },
                bottomBar = {
                    if (!isWideScreen) {
                        Column {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                                MainTab.entries.forEach { tab ->
                                    val selected = activeTab == tab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { activeTab = tab },
                                        icon = {
                                            Icon(
                                                if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = stringResource(tab.labelRes)
                                            )
                                        },
                                        label = { Text(stringResource(tab.labelRes), maxLines = 1) }
                                    )
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (isWideScreen) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            Spacer(Modifier.weight(0.1f))
                            MainTab.entries.forEach { tab ->
                                val selected = activeTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { activeTab = tab },
                                    icon = {
                                        Icon(
                                            if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = stringResource(tab.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(tab.labelRes)) }
                                )
                            }
                            Spacer(Modifier.weight(1f))
                        }
                        VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }

                    Column(modifier = Modifier.weight(if (isWideScreen) 0.42f else 1f).fillMaxHeight()) {
                        if (appConfig.maintenanceMode) {
                            Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                                HonestNoticeBanner(
                                    text = "Maintenance mode is active. Some services may be temporarily paused.",
                                    accent = accents.redAlert,
                                    containerColor = accents.redContainer,
                                    icon = Icons.Rounded.Warning
                                )
                            }
                        } else if (appConfig.announcement.isNotBlank()) {
                            Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                                HonestNoticeBanner(
                                    text = appConfig.announcement,
                                    accent = accents.purplePremium,
                                    containerColor = accents.purpleContainer,
                                    icon = Icons.Rounded.Campaign
                                )
                            }
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            when (activeTab) {
                                MainTab.CHATS -> ChatsListScreen(
                                    viewModel = viewModel,
                                    onOpenChat = { openChatId = it },
                                    onOpenPeopleSearch = { activeTab = MainTab.PEOPLE }
                                )
                                MainTab.PEOPLE -> PeopleScreen(
                                    viewModel = viewModel,
                                    onOpenChat = {
                                        openChatId = it
                                        activeTab = MainTab.CHATS
                                    }
                                )
                                MainTab.GROUPS -> GroupsScreen(
                                    viewModel = viewModel,
                                    onOpenChat = {
                                        openChatId = it
                                        activeTab = MainTab.CHATS
                                    },
                                    onOpenGroupDetails = { openGroupDetailsId = it }
                                )
                                MainTab.CALLS -> CallsScreen(
                                    viewModel = viewModel,
                                    onStartCall = { activeCall = it }
                                )
                                MainTab.STATUS -> StatusFeedScreen(viewModel = viewModel)
                                MainTab.SETTINGS -> SettingsFlowScreen(
                                    viewModel = viewModel,
                                    onSignOut = onSignOut
                                )
                            }
                        }
                    }

                    if (isWideScreen) {
                        VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Box(modifier = Modifier.weight(0.58f).fillMaxHeight()) {
                            val cid = openChatId
                            if (cid != null) {
                                ChatRoomScreen(
                                    conversationId = cid,
                                    viewModel = viewModel,
                                    onBack = { openChatId = null },
                                    onStartCall = { name, uid, type ->
                                        activeCall = ActiveCallSession(cid, name, uid, type)
                                    },
                                    onOpenGroupDetails = { gid -> openGroupDetailsId = gid }
                                )
                            } else {
                                Box(
                                    modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets(0)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    EmptyStateView(
                                        icon = Icons.Rounded.ChatBubble,
                                        title = "Select a conversation",
                                        subtitle = "Choose a chat on the left or find someone by public UID."
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
