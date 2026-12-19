package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.AppConfig
import com.example.data.model.AuditLog
import com.example.data.model.CallLog
import com.example.data.model.ChatMessage
import com.example.data.model.ContactRelation
import com.example.data.model.Conversation
import com.example.data.model.ExternalLink
import com.example.data.model.ModerationReport
import com.example.data.model.NotificationItem
import com.example.data.model.PublicProfile
import com.example.data.model.StatusPost
import com.example.data.model.UserProfile
import com.example.data.model.UserSettings
import com.example.data.repository.BlueChatRepository
import com.example.data.security.SecurityUtils
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface AsyncUiState {
    data object Idle : AsyncUiState
    data object Loading : AsyncUiState
    data class Error(val message: String) : AsyncUiState
}

class BlueChatViewModel(
    val repository: BlueChatRepository,
    val currentUserId: String
) : ViewModel() {

    private val _isAdmin = MutableStateFlow(repository.isCurrentUserBootstrappedAdmin())
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _bootstrapState = MutableStateFlow<AsyncUiState>(AsyncUiState.Loading)
    val bootstrapState: StateFlow<AsyncUiState> = _bootstrapState.asStateFlow()

    private val _searchResults = MutableStateFlow<List<PublicProfile>>(emptyList())
    val searchResults: StateFlow<List<PublicProfile>> = _searchResults.asStateFlow()

    private val _searchingUid = MutableStateFlow(false)
    val searchingUid: StateFlow<Boolean> = _searchingUid.asStateFlow()

    private val _streamingBotReply = MutableStateFlow<String?>(null)
    val streamingBotReply: StateFlow<String?> = _streamingBotReply.asStateFlow()

    private val _isBotThinking = MutableStateFlow(false)
    val isBotThinking: StateFlow<Boolean> = _isBotThinking.asStateFlow()

    private val _unlockedChatIds = MutableStateFlow<Set<String>>(emptySet())
    val unlockedChatIds: StateFlow<Set<String>> = _unlockedChatIds.asStateFlow()

    private var activeMessagesJob: Job? = null
    private val _activeConversationId = MutableStateFlow<String?>(null)
    private val _activeMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val activeMessages: StateFlow<List<ChatMessage>> = _activeMessages.asStateFlow()

    val currentUser: StateFlow<UserProfile?> = repository.observeCurrentUser(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val settings: StateFlow<UserSettings> = repository.observeSettings(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSettings())

    val themeMode: StateFlow<String> = settings.map { it.themeMode }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "DARK")

    val publicProfiles: StateFlow<List<PublicProfile>> = repository.observePublicProfiles()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val contacts: StateFlow<List<ContactRelation>> = repository.observeContacts(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val conversations: StateFlow<List<Conversation>> = repository.observeConversations(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val statuses: StateFlow<List<StatusPost>> = repository.observeStatuses()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val calls: StateFlow<List<CallLog>> = repository.observeCalls(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notifications: StateFlow<List<NotificationItem>> = repository.observeNotifications(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val unreadNotificationCount: StateFlow<Int> = notifications.map { list -> list.count { !it.read } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val appConfig: StateFlow<AppConfig> = repository.observeAppConfig()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppConfig())

    val externalLinks: StateFlow<List<ExternalLink>> = repository.observeExternalLinks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val reports: StateFlow<List<ModerationReport>> = _isAdmin
        .flatMapLatest { admin -> repository.observeReports(currentUserId, admin) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val allUsersAdmin: StateFlow<List<UserProfile>> = _isAdmin
        .flatMapLatest { admin -> if (admin) repository.observeAllUsersAdmin() else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val auditLogs: StateFlow<List<AuditLog>> = _isAdmin
        .flatMapLatest { admin -> if (admin) repository.observeAuditLogs() else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        bootstrap()
    }

    fun bootstrap() {
        viewModelScope.launch {
            _bootstrapState.value = AsyncUiState.Loading
            try {
                val res = repository.ensureUserProfile()
                res.onSuccess {
                    _isAdmin.value = repository.checkIsAdmin()
                    _bootstrapState.value = AsyncUiState.Idle
                }.onFailure { err ->
                    _bootstrapState.value = AsyncUiState.Error(userFriendlyError(err))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _bootstrapState.value = AsyncUiState.Error(userFriendlyError(e))
            }
        }
    }

    fun showToast(message: String) {
        _toastMessage.value = message
    }

    fun consumeToast() {
        _toastMessage.value = null
    }

    fun selectConversation(conversationId: String?) {
        if (_activeConversationId.value == conversationId && activeMessagesJob?.isActive == true) return
        _activeConversationId.value = conversationId
        activeMessagesJob?.cancel()
        if (conversationId == null) {
            _activeMessages.value = emptyList()
            return
        }
        activeMessagesJob = viewModelScope.launch {
            repository.observeMessages(conversationId, currentUserId).collect { list ->
                _activeMessages.value = list
            }
        }
    }

    fun markChatUnlocked(conversationId: String) {
        _unlockedChatIds.value = _unlockedChatIds.value + conversationId
    }

    fun verifyChatLockPin(pin: String): Boolean {
        val stored = settings.value.chatLockPinHash ?: return true
        return SecurityUtils.verifySecret(pin, stored)
    }

    // -------------------------------------------------------------------------
    // Profile & Settings
    // -------------------------------------------------------------------------

    fun updateProfile(displayName: String, bio: String, statusMessage: String, avatarUrl: String?) {
        runAction("Profile updated.") {
            repository.updateProfile(displayName, bio, statusMessage, avatarUrl)
        }
    }

    fun setThemeMode(mode: String) {
        runAction {
            repository.updateSettings(mapOf("themeMode" to mode))
        }
    }

    fun updateSettingFlags(updates: Map<String, Any?>, feedback: String? = null) {
        runAction(feedback) {
            repository.updateSettings(updates)
        }
    }

    fun setChatLockPin(pin: String?) {
        runAction(if (pin.isNullOrBlank()) "Chat Lock PIN removed." else "Chat Lock PIN saved.") {
            repository.setChatLockPin(pin)
        }
    }

    fun deleteAccountData(onDone: () -> Unit) {
        viewModelScope.launch {
            val res = repository.deleteOwnAccountData()
            res.onSuccess {
                _toastMessage.value = "Account profile data deleted."
                onDone()
            }.onFailure {
                _toastMessage.value = userFriendlyError(it)
            }
        }
    }

    // -------------------------------------------------------------------------
    // People & Contacts
    // -------------------------------------------------------------------------

    fun searchByPublicUid(query: String) {
        viewModelScope.launch {
            if (query.isBlank()) {
                _searchResults.value = emptyList()
                return@launch
            }
            _searchingUid.value = true
            try {
                val res = repository.searchByPublicUid(query)
                res.onSuccess { list ->
                    _searchResults.value = list
                }.onFailure {
                    _toastMessage.value = userFriendlyError(it)
                }
            } catch (e: CancellationException) {
                throw e
            } finally {
                _searchingUid.value = false
            }
        }
    }

    fun clearSearch() {
        _searchResults.value = emptyList()
    }

    fun addContact(target: PublicProfile) {
        runAction("Added ${target.displayName} to contacts.") {
            repository.upsertContact(target, "ACCEPTED")
        }
    }

    fun updateContactStatus(targetUserId: String, status: String) {
        runAction("Contact updated.") {
            repository.updateContactStatus(targetUserId, status)
        }
    }

    fun removeContact(targetUserId: String) {
        runAction("Contact removed.") {
            repository.removeContact(targetUserId)
        }
    }

    fun openDirectChat(target: PublicProfile, onOpened: (String) -> Unit) {
        viewModelScope.launch {
            val res = repository.getOrCreateDirectConversation(target)
            res.onSuccess { convId -> onOpened(convId) }
                .onFailure { _toastMessage.value = userFriendlyError(it) }
        }
    }

    // -------------------------------------------------------------------------
    // Groups
    // -------------------------------------------------------------------------

    fun createGroup(title: String, description: String, memberUids: List<String>, onCreated: (String) -> Unit) {
        viewModelScope.launch {
            val creator = currentUser.value?.displayName ?: "Me"
            val res = repository.createGroup(title, description, memberUids, creator)
            res.onSuccess { id ->
                _toastMessage.value = "Group created."
                onCreated(id)
            }.onFailure {
                _toastMessage.value = userFriendlyError(it)
            }
        }
    }

    fun updateGroup(
        conversationId: String,
        title: String? = null,
        description: String? = null,
        memberUids: List<String>? = null,
        adminUids: List<String>? = null,
        inviteCode: String? = null,
        inviteRevoked: Boolean? = null,
        feedback: String = "Group updated."
    ) {
        runAction(feedback) {
            repository.updateGroupDetails(
                conversationId = conversationId,
                title = title,
                description = description,
                memberUids = memberUids,
                adminUids = adminUids,
                inviteCode = inviteCode,
                inviteRevoked = inviteRevoked
            )
        }
    }

    // -------------------------------------------------------------------------
    // Messaging & AI Assistant (100% Free)
    // -------------------------------------------------------------------------

    fun sendMessage(
        conversation: Conversation,
        content: String,
        messageType: String = "TEXT",
        mediaUrl: String? = null,
        mediaDurationSec: Long = 0L,
        replyToMessageId: String? = null,
        replyToPreview: String? = null
    ) {
        val sender = currentUser.value?.displayName ?: "Me"
        viewModelScope.launch {
            val res = repository.sendMessage(
                conversation = conversation,
                senderName = sender,
                content = content,
                messageType = messageType,
                mediaUrl = mediaUrl,
                mediaDurationSec = mediaDurationSec,
                replyToMessageId = replyToMessageId,
                replyToPreview = replyToPreview
            )
            res.onFailure {
                _toastMessage.value = userFriendlyError(it)
                return@launch
            }
            if (conversation.isBot && messageType == "TEXT" && content.isNotBlank()) {
                if (!appConfig.value.botEnabled) {
                    _toastMessage.value = "Blue Chat AI Assistant is temporarily paused by admin."
                    return@launch
                }
                triggerBotReply(conversation, content)
            }
        }
    }

    private fun triggerBotReply(conversation: Conversation, prompt: String) {
        viewModelScope.launch {
            _isBotThinking.value = true
            _streamingBotReply.value = ""
            try {
                val history = _activeMessages.value
                    .filter { !it.deleted && it.messageType == "TEXT" && it.content.isNotBlank() }
                    .takeLast(10)
                    .map { (it.senderIsBot) to it.content }
                val res = repository.requestAiBotReply(conversation, prompt, history) { partial ->
                    _streamingBotReply.value = partial
                }
                res.onFailure { err ->
                    _toastMessage.value = userFriendlyError(err)
                }
            } catch (e: CancellationException) {
                throw e
            } finally {
                _isBotThinking.value = false
                _streamingBotReply.value = null
            }
        }
    }

    fun editMessage(conversationId: String, messageId: String, newContent: String) {
        runAction("Message updated.") {
            repository.editMessage(conversationId, messageId, newContent)
        }
    }

    fun deleteMessage(conversationId: String, messageId: String) {
        runAction("Message deleted.") {
            repository.deleteMessage(conversationId, messageId)
        }
    }

    fun reactToMessage(conversationId: String, messageId: String, reaction: String?) {
        runAction {
            repository.reactToMessage(conversationId, messageId, reaction)
        }
    }

    fun updateConversationFlags(
        conversationId: String,
        pinned: Boolean? = null,
        muted: Boolean? = null,
        locked: Boolean? = null,
        archived: Boolean? = null,
        backgroundKey: String? = null,
        feedback: String? = null
    ) {
        runAction(feedback) {
            repository.updateConversationMemberFlags(conversationId, pinned, muted, locked, archived, backgroundKey)
        }
    }

    fun deleteConversation(conversationId: String, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            val res = repository.deleteConversation(conversationId)
            res.onSuccess {
                _toastMessage.value = "Conversation deleted."
                onDeleted()
            }.onFailure {
                _toastMessage.value = userFriendlyError(it)
            }
        }
    }

    // -------------------------------------------------------------------------
    // Status, Calls, Notifications, Reports
    // -------------------------------------------------------------------------

    fun postStatus(content: String, gradientKey: String) {
        val user = currentUser.value ?: return
        runAction("Status posted.") {
            repository.postStatus(user.displayName, user.publicUid, content, gradientKey)
        }
    }

    fun deleteStatus(statusId: String) {
        runAction("Status deleted.") {
            repository.deleteStatus(statusId)
        }
    }

    fun logCallAttempt(conversationId: String, peerName: String, peerUid: String, callType: String) {
        runAction {
            repository.logCallAttempt(conversationId, peerName, peerUid, callType, "SETUP_REQUIRED")
        }
    }

    fun markNotificationRead(id: String) {
        runAction { repository.markNotificationRead(id) }
    }

    fun markAllNotificationsRead() {
        runAction("All notifications marked read.") {
            repository.markAllNotificationsRead(notifications.value)
        }
    }

    fun submitReport(targetType: String, targetId: String, targetLabel: String, category: String, explanation: String) {
        runAction("Report submitted for review.") {
            repository.submitReport(targetType, targetId, targetLabel, category, explanation)
        }
    }

    // -------------------------------------------------------------------------
    // Admin Controls
    // -------------------------------------------------------------------------

    fun adminResolveReport(reportId: String, status: String, note: String) {
        runAction("Report marked $status.") {
            repository.adminResolveReport(reportId, status, note)
        }
    }

    fun adminSetUserSuspended(user: UserProfile, suspended: Boolean, reason: String) {
        runAction(if (suspended) "${user.displayName} suspended." else "${user.displayName} restored.") {
            repository.adminSetUserSuspended(user, suspended, reason)
        }
    }

    fun adminWarnUser(user: UserProfile, reason: String) {
        runAction("Warning sent to ${user.displayName}.") {
            repository.adminWarnUser(user, reason)
        }
    }

    fun adminUpdateAppConfig(
        botEnabled: Boolean,
        maintenanceMode: Boolean,
        supportContact: String,
        welcomeBanner: String,
        announcement: String
    ) {
        runAction("Platform settings saved.") {
            repository.adminUpdateAppConfig(botEnabled, maintenanceMode, supportContact, welcomeBanner, announcement)
        }
    }

    fun adminSaveExternalLink(
        id: String?,
        label: String,
        url: String,
        description: String,
        enabled: Boolean,
        sortOrder: Long
    ) {
        runAction("External link saved.") {
            repository.adminUpsertExternalLink(id, label, url, description, enabled, sortOrder)
        }
    }

    fun adminDeleteExternalLink(linkId: String) {
        runAction("External link removed.") {
            repository.adminDeleteExternalLink(linkId)
        }
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private fun runAction(successToast: String? = null, block: suspend () -> Result<*>) {
        viewModelScope.launch {
            try {
                val res = block()
                res.onSuccess {
                    if (successToast != null) _toastMessage.value = successToast
                }.onFailure { err ->
                    _toastMessage.value = userFriendlyError(err)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _toastMessage.value = userFriendlyError(e)
            }
        }
    }

    private fun userFriendlyError(error: Throwable): String {
        val causes = generateSequence(error) { it.cause }
        val firestoreErr = causes.firstOrNull { it is FirebaseFirestoreException } as? FirebaseFirestoreException
        if (firestoreErr != null) {
            return when (firestoreErr.code) {
                FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                    "You do not have permission for this action."
                FirebaseFirestoreException.Code.UNAVAILABLE ->
                    "Cloud service temporarily unavailable. Check your connection."
                FirebaseFirestoreException.Code.UNAUTHENTICATED ->
                    "Please sign in again to continue."
                else -> firestoreErr.localizedMessage ?: "Firestore error (${firestoreErr.code.name})."
            }
        }
        return error.localizedMessage?.takeIf { it.isNotBlank() } ?: "Something went wrong."
    }

    class Factory(
        private val repository: BlueChatRepository,
        private val currentUserId: String
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return BlueChatViewModel(repository, currentUserId) as T
        }
    }
}
