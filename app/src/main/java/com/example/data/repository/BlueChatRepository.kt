package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.ai.BlueChatAiRepository
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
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
import com.example.data.security.SecurityUtils
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

private const val BOOTSTRAPPED_ADMIN_EMAIL = "lithum5020@gmail.com"
private const val ESTIMATE = "ESTIMATE"

class BlueChatRepository(
    context: Context,
    private val aiRepository: BlueChatAiRepository = BlueChatAiRepository()
) {
    private val databaseId: String = context.getString(R.string.firestore_database_id)
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(databaseId)
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()

    private val estimateBehavior = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("User not signed in.")

    private fun requireCurrentUser(): FirebaseUser =
        auth.currentUser ?: throw IllegalStateException("User not signed in.")

    fun isCurrentUserBootstrappedAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.isEmailVerified && user.email.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true)
    }

    suspend fun checkIsAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        if (isCurrentUserBootstrappedAdmin()) return true
        return try {
            val doc = db.collection("admins").document(user.uid).get().await()
            doc.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    // -------------------------------------------------------------------------
    // User bootstrap & Profile
    // -------------------------------------------------------------------------

    suspend fun ensureUserProfile(): Result<UserProfile> {
        return safeCall(OperationType.WRITE, "users/${auth.currentUser?.uid ?: "anon"}") {
            val user = requireCurrentUser()
            val uid = user.uid
            val userRef = db.collection("users").document(uid)
            val snap = userRef.get().await()
            if (snap.exists()) {
                val existing = snap.toObject(UserProfile::class.java, estimateBehavior)
                    ?: UserProfile(id = uid, userId = uid)
                // Ensure public profile and settings exist (self-healing)
                ensureSettingsAndPublicProfile(uid, existing)
                ensureBotConversation(uid)
                // Update online status
                try {
                    userRef.update(mapOf("online" to true, "updatedAt" to FieldValue.serverTimestamp())).await()
                    db.collection("public_profiles").document(uid)
                        .update(mapOf("online" to true, "updatedAt" to FieldValue.serverTimestamp())).await()
                } catch (_: Exception) {
                    // Best effort presence update
                }
                if (checkIsAdmin()) {
                    bootstrapPlatformDefaultsIfAdmin()
                }
                return@safeCall existing.copy(online = true)
            }

            val publicUid = SecurityUtils.generatePublicUid()
            val defaultName = (user.displayName?.takeIf { it.isNotBlank() }
                ?: user.email?.substringBefore("@")
                ?: "Blue Chat User").take(80)
            val avatarUrl = user.photoUrl?.toString()?.take(600)
            val colorIdx = kotlin.math.abs(uid.hashCode() % 4).toLong()

            val privateData = mapOf<String, Any?>(
                "userId" to uid,
                "publicUid" to publicUid,
                "email" to user.email?.take(160),
                "displayName" to defaultName,
                "bio" to "Connecting beyond limits on Blue Chat.",
                "statusMessage" to "Available on Blue Chat",
                "avatarUrl" to avatarUrl,
                "avatarColorIndex" to colorIdx,
                "online" to true,
                "suspended" to false,
                "suspensionReason" to null,
                "warningCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            val publicData = mapOf<String, Any?>(
                "userId" to uid,
                "publicUid" to publicUid,
                "displayName" to defaultName,
                "bio" to "Connecting beyond limits on Blue Chat.",
                "statusMessage" to "Available on Blue Chat",
                "avatarUrl" to avatarUrl,
                "avatarColorIndex" to colorIdx,
                "online" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            val settingsData = mapOf<String, Any?>(
                "themeMode" to "DARK",
                "compactSpacing" to false,
                "reducedMotion" to false,
                "onlineVisibility" to "EVERYONE",
                "lastSeenVisibility" to "CONTACTS",
                "readReceiptsEnabled" to true,
                "notifyMessages" to true,
                "notifyCalls" to true,
                "notifyGroups" to true,
                "notifyStatus" to true,
                "chatLockPinHash" to null,
                "autoReplyEnabled" to false,
                "autoReplyMessage" to "Thanks for messaging! I'm away right now.",
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            val batch = db.batch()
            batch.set(userRef, privateData)
            batch.set(db.collection("public_profiles").document(uid), publicData)
            batch.set(userRef.collection("settings").document("prefs"), settingsData)
            batch.commit().await()

            ensureBotConversation(uid)
            addNotificationInternal(
                userId = uid,
                category = "SYSTEM",
                title = "Welcome to BLUE CHAT",
                body = "CONNECT BEYOND LIMITS. Your free cloud profile is ready. Share your UID ($publicUid) to connect.",
                refId = null
            )
            if (checkIsAdmin()) {
                bootstrapPlatformDefaultsIfAdmin()
            }

            UserProfile(
                id = uid,
                userId = uid,
                publicUid = publicUid,
                email = user.email,
                displayName = defaultName,
                bio = "Connecting beyond limits on Blue Chat.",
                statusMessage = "Available on Blue Chat",
                avatarUrl = avatarUrl,
                avatarColorIndex = colorIdx,
                online = true,
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now()
            )
        }
    }

    private suspend fun ensureSettingsAndPublicProfile(uid: String, profile: UserProfile) {
        val pubRef = db.collection("public_profiles").document(uid)
        if (!pubRef.get().await().exists()) {
            val publicData = mapOf<String, Any?>(
                "userId" to uid,
                "publicUid" to profile.publicUid,
                "displayName" to profile.displayName.ifBlank { "Blue Chat User" },
                "bio" to profile.bio.take(200),
                "statusMessage" to profile.statusMessage.take(120),
                "avatarUrl" to profile.avatarUrl?.take(600),
                "avatarColorIndex" to profile.avatarColorIndex,
                "online" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            pubRef.set(publicData).await()
        }
        val settingsRef = db.collection("users").document(uid).collection("settings").document("prefs")
        if (!settingsRef.get().await().exists()) {
            val settingsData = mapOf<String, Any>(
                "themeMode" to "DARK",
                "compactSpacing" to false,
                "reducedMotion" to false,
                "onlineVisibility" to "EVERYONE",
                "lastSeenVisibility" to "CONTACTS",
                "readReceiptsEnabled" to true,
                "notifyMessages" to true,
                "notifyCalls" to true,
                "notifyGroups" to true,
                "notifyStatus" to true,
                "autoReplyEnabled" to false,
                "autoReplyMessage" to "Thanks for messaging! I'm away right now.",
                "updatedAt" to FieldValue.serverTimestamp()
            )
            settingsRef.set(settingsData).await()
        }
    }

    private suspend fun ensureBotConversation(uid: String) {
        val convId = "bot_conv_$uid"
        val convRef = db.collection("conversations").document(convId)
        val snap = convRef.get().await()
        if (snap.exists()) return
        val convData = mapOf<String, Any>(
            "isGroup" to false,
            "isBot" to true,
            "title" to "Blue Chat AI Assistant",
            "description" to "Free live AI assistant powered by Gemini.",
            "ownerId" to uid,
            "memberUids" to listOf(uid),
            "adminUids" to listOf(uid),
            "backgroundKey" to "DEFAULT",
            "locked" to false,
            "muted" to false,
            "pinned" to true,
            "archived" to false,
            "inviteRevoked" to false,
            "lastMessagePreview" to "Ask me anything — 100% free!",
            "lastMessageAt" to FieldValue.serverTimestamp(),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        convRef.set(convData).await()

        val welcomeMsgId = "welcome_bot_$uid"
        val welcomeMsg = mapOf<String, Any>(
            "conversationId" to convId,
            "memberUids" to listOf(uid),
            "senderId" to "bluechat_ai_bot",
            "senderName" to "Blue Chat AI",
            "senderIsBot" to true,
            "content" to "Welcome to BLUE CHAT — CONNECT BEYOND LIMITS. I'm your live AI assistant. All messaging, voice notes, images, and groups are 100% free. How can I help today?",
            "messageType" to "TEXT",
            "mediaDurationSec" to 0L,
            "edited" to false,
            "deleted" to false,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        convRef.collection("messages").document(welcomeMsgId).set(welcomeMsg).await()
    }

    private suspend fun bootstrapPlatformDefaultsIfAdmin() {
        try {
            val configRef = db.collection("app_config").document("platform")
            if (!configRef.get().await().exists()) {
                val configData = mapOf<String, Any>(
                    "botEnabled" to true,
                    "maintenanceMode" to false,
                    "supportContact" to "support@bluechat.example",
                    "welcomeBanner" to "BLUE CHAT — CONNECT BEYOND LIMITS. Messaging is 100% free.",
                    "announcement" to "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                configRef.set(configData).await()
            }

            val defaultLinks = listOf(
                Triple("ext_link_1", "Partner Resource 1", "https://uplcm.com/4/12381511"),
                Triple("ext_link_2", "Partner Resource 2", "https://uplcm.com/4/12381510"),
                Triple("ext_link_3", "Partner Resource 3", "https://uplcm.com/4/12401961")
            )
            defaultLinks.forEachIndexed { idx, (id, label, url) ->
                val ref = db.collection("external_links").document(id)
                if (!ref.get().await().exists()) {
                    ref.set(
                        mapOf(
                            "label" to label,
                            "url" to url,
                            "description" to "Optional owner-provided external web link.",
                            "enabled" to true,
                            "sortOrder" to idx.toLong(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Non-fatal bootstrap attempt
        }
    }

    fun observeCurrentUser(uid: String): Flow<UserProfile?> =
        db.collection("users").document(uid)
            .snapshots()
            .map { snap -> snap.toObject(UserProfile::class.java, estimateBehavior) }
            .catch { e ->
                handleFirestoreError(e, OperationType.GET, "users/$uid")
                throw e
            }

    fun observeSettings(uid: String): Flow<UserSettings> =
        db.collection("users").document(uid).collection("settings").document("prefs")
            .snapshots()
            .map { snap -> snap.toObject(UserSettings::class.java, estimateBehavior) ?: UserSettings(id = "prefs") }
            .catch { e ->
                handleFirestoreError(e, OperationType.GET, "users/$uid/settings/prefs")
                emit(UserSettings(id = "prefs"))
            }

    suspend fun updateProfile(
        displayName: String,
        bio: String,
        statusMessage: String,
        avatarUrl: String?
    ): Result<Unit> = safeCall(OperationType.UPDATE, "users/${auth.currentUser?.uid}") {
        val uid = requireUserId()
        val cleanName = displayName.trim().take(80)
        require(cleanName.isNotEmpty()) { "Display name cannot be empty." }
        val updates = mapOf<String, Any?>(
            "displayName" to cleanName,
            "bio" to bio.trim().take(200),
            "statusMessage" to statusMessage.trim().take(120),
            "avatarUrl" to avatarUrl?.trim()?.takeIf { it.isNotEmpty() }?.take(600),
            "online" to true,
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null }
        val batch = db.batch()
        batch.update(db.collection("users").document(uid), updates)
        batch.update(db.collection("public_profiles").document(uid), updates)
        batch.commit().await()
    }

    suspend fun updateSettings(updates: Map<String, Any?>): Result<Unit> =
        safeCall(OperationType.UPDATE, "users/${auth.currentUser?.uid}/settings/prefs") {
            val uid = requireUserId()
            val payload = updates.toMutableMap().apply {
                this["updatedAt"] = FieldValue.serverTimestamp()
            }
            val ref = db.collection("users").document(uid).collection("settings").document("prefs")
            ref.update(payload).await()
        }

    suspend fun setChatLockPin(newPin: String?): Result<Unit> =
        safeCall(OperationType.UPDATE, "users/${auth.currentUser?.uid}/settings/prefs") {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("settings").document("prefs")
            if (newPin.isNullOrBlank()) {
                ref.update(mapOf("chatLockPinHash" to null, "updatedAt" to FieldValue.serverTimestamp())).await()
            } else {
                require(newPin.length in 4..8 && newPin.all { it.isDigit() }) { "PIN must be 4–8 digits." }
                ref.update(
                    mapOf(
                        "chatLockPinHash" to SecurityUtils.hashSecret(newPin),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }

    suspend fun setOnlinePresence(online: Boolean) {
        val uid = auth.currentUser?.uid ?: return
        try {
            val payload = mapOf("online" to online, "updatedAt" to FieldValue.serverTimestamp())
            db.collection("users").document(uid).update(payload).await()
            db.collection("public_profiles").document(uid).update(payload).await()
        } catch (_: Exception) {
            // Best effort
        }
    }

    suspend fun deleteOwnAccountData(): Result<Unit> =
        safeCall(OperationType.DELETE, "users/${auth.currentUser?.uid}") {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            listOf("settings", "contacts", "calls", "notifications").forEach { sub ->
                val docs = userRef.collection(sub).get().await().documents
                docs.chunked(400).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { batch.delete(it.reference) }
                    batch.commit().await()
                }
            }
            val batch = db.batch()
            batch.delete(db.collection("public_profiles").document(uid))
            batch.delete(userRef)
            batch.commit().await()
        }

    // -------------------------------------------------------------------------
    // Public Profiles & Contacts (NO email exposure)
    // -------------------------------------------------------------------------

    fun observePublicProfiles(): Flow<List<PublicProfile>> =
        db.collection("public_profiles")
            .orderBy("publicUid")
            .limit(100)
            .snapshots()
            .map { snap -> snap.documents.mapNotNull { it.toObject(PublicProfile::class.java, estimateBehavior) } }
            .catch { e ->
                handleFirestoreError(e, OperationType.LIST, "public_profiles")
                emit(emptyList())
            }

    suspend fun searchByPublicUid(query: String): Result<List<PublicProfile>> =
        safeCall(OperationType.LIST, "public_profiles") {
            val uid = requireUserId()
            val normalized = SecurityUtils.normalizeUid(query)
            if (normalized.isBlank()) return@safeCall emptyList()
            val exact = db.collection("public_profiles")
                .whereEqualTo("publicUid", normalized)
                .limit(20)
                .get()
                .await()
                .documents
                .mapNotNull { it.toObject(PublicProfile::class.java, estimateBehavior) }
                .filter { it.userId != uid }
            if (exact.isNotEmpty()) return@safeCall exact
            // Also check prefix match on publicUid using Firestore range query
            db.collection("public_profiles")
                .whereGreaterThanOrEqualTo("publicUid", normalized)
                .whereLessThanOrEqualTo("publicUid", normalized + "\uf8ff")
                .limit(20)
                .get()
                .await()
                .documents
                .mapNotNull { it.toObject(PublicProfile::class.java, estimateBehavior) }
                .filter { it.userId != uid }
        }

    fun observeContacts(uid: String): Flow<List<ContactRelation>> =
        db.collection("users").document(uid).collection("contacts")
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snap -> snap.documents.mapNotNull { it.toObject(ContactRelation::class.java, estimateBehavior) } }
            .catch { e ->
                handleFirestoreError(e, OperationType.LIST, "users/$uid/contacts")
                emit(emptyList())
            }

    suspend fun upsertContact(target: PublicProfile, status: String): Result<Unit> =
        safeCall(OperationType.WRITE, "users/${auth.currentUser?.uid}/contacts/${target.userId}") {
            val uid = requireUserId()
            require(target.userId.isNotBlank() && target.userId != uid) { "Cannot add yourself as a contact." }
            val data = mapOf<String, Any>(
                "targetUserId" to target.userId,
                "targetPublicUid" to target.publicUid.take(24),
                "targetName" to target.displayName.ifBlank { target.publicUid }.take(80),
                "targetBio" to target.bio.take(200),
                "status" to status,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid).collection("contacts")
                .document(target.userId).set(data).await()
        }

    suspend fun updateContactStatus(targetUserId: String, status: String): Result<Unit> =
        safeCall(OperationType.UPDATE, "users/${auth.currentUser?.uid}/contacts/$targetUserId") {
            val uid = requireUserId()
            db.collection("users").document(uid).collection("contacts")
                .document(targetUserId)
                .update(mapOf("status" to status, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
        }

    suspend fun removeContact(targetUserId: String): Result<Unit> =
        safeCall(OperationType.DELETE, "users/${auth.currentUser?.uid}/contacts/$targetUserId") {
            val uid = requireUserId()
            db.collection("users").document(uid).collection("contacts")
                .document(targetUserId).delete().await()
        }

    // -------------------------------------------------------------------------
    // Conversations & Messages (100% free — zero token system)
    // -------------------------------------------------------------------------

    fun observeConversations(uid: String): Flow<List<Conversation>> =
        db.collection("conversations")
            .whereArrayContains("memberUids", uid)
            .limit(100)
            .snapshots()
            .map { snap ->
                snap.documents
                    .mapNotNull { it.toObject(Conversation::class.java, estimateBehavior) }
                    .sortedWith(
                        compareByDescending<Conversation> { it.pinned }
                            .thenByDescending { it.lastMessageAt?.toDate()?.time ?: 0L }
                    )
            }
            .catch { e ->
                handleFirestoreError(e, OperationType.LIST, "conversations")
                emit(emptyList())
            }

    fun observeMessages(conversationId: String, uid: String): Flow<List<ChatMessage>> =
        db.collection("conversations").document(conversationId).collection("messages")
            .whereArrayContains("memberUids", uid)
            .limit(250)
            .snapshots()
            .map { snap ->
                snap.documents
                    .mapNotNull { it.toObject(ChatMessage::class.java, estimateBehavior) }
                    .sortedBy { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { e ->
                handleFirestoreError(e, OperationType.LIST, "conversations/$conversationId/messages")
                emit(emptyList())
            }

    suspend fun getOrCreateDirectConversation(target: PublicProfile): Result<String> =
        safeCall(OperationType.CREATE, "conversations") {
            val uid = requireUserId()
            require(target.userId.isNotBlank() && target.userId != uid) { "Invalid recipient." }
            val sorted = listOf(uid, target.userId).sorted()
            val convId = "dm_${sorted[0].take(20)}_${sorted[1].take(20)}"
            val ref = db.collection("conversations").document(convId)
            val snap = try {
                ref.get().await()
            } catch (_: Exception) {
                null
            }
            if (snap != null && snap.exists()) return@safeCall convId

            val convData = mapOf<String, Any>(
                "isGroup" to false,
                "isBot" to false,
                "title" to target.displayName.ifBlank { target.publicUid }.take(100),
                "description" to "Direct chat · ${target.publicUid}",
                "ownerId" to uid,
                "memberUids" to listOf(uid, target.userId),
                "adminUids" to listOf(uid),
                "backgroundKey" to "DEFAULT",
                "locked" to false,
                "muted" to false,
                "pinned" to false,
                "archived" to false,
                "inviteRevoked" to false,
                "lastMessagePreview" to "Start a free conversation",
                "lastMessageAt" to FieldValue.serverTimestamp(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(convData).await()
            convId
        }

    suspend fun createGroup(
        title: String,
        description: String,
        memberUids: List<String>,
        creatorName: String
    ): Result<String> = safeCall(OperationType.CREATE, "conversations") {
        val uid = requireUserId()
        val cleanTitle = title.trim().take(100)
        require(cleanTitle.isNotEmpty()) { "Group name is required." }
        val allMembers = (listOf(uid) + memberUids).distinct().take(50)
        val convId = "grp_${SecurityUtils.newId().replace("-", "").take(20)}"
        val inviteCode = SecurityUtils.generateInviteToken()
        val convData = mapOf<String, Any>(
            "isGroup" to true,
            "isBot" to false,
            "title" to cleanTitle,
            "description" to description.trim().take(240),
            "ownerId" to uid,
            "memberUids" to allMembers,
            "adminUids" to listOf(uid),
            "backgroundKey" to "DEFAULT",
            "locked" to false,
            "muted" to false,
            "pinned" to false,
            "archived" to false,
            "inviteCode" to inviteCode,
            "inviteRevoked" to false,
            "lastMessagePreview" to "$creatorName created $cleanTitle",
            "lastMessageAt" to FieldValue.serverTimestamp(),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        val convRef = db.collection("conversations").document(convId)
        convRef.set(convData).await()
        val sysMsg = mapOf<String, Any>(
            "conversationId" to convId,
            "memberUids" to allMembers,
            "senderId" to uid,
            "senderName" to "System",
            "senderIsBot" to false,
            "content" to "$creatorName created the group \"$cleanTitle\". Group messaging is 100% free.",
            "messageType" to "SYSTEM",
            "mediaDurationSec" to 0L,
            "edited" to false,
            "deleted" to false,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        convRef.collection("messages").document("sys_${SecurityUtils.newId().take(12)}").set(sysMsg).await()
        convId
    }

    suspend fun sendMessage(
        conversation: Conversation,
        senderName: String,
        content: String,
        messageType: String = "TEXT",
        mediaUrl: String? = null,
        mediaDurationSec: Long = 0L,
        replyToMessageId: String? = null,
        replyToPreview: String? = null
    ): Result<String> = safeCall(OperationType.CREATE, "conversations/${conversation.id}/messages") {
        val uid = requireUserId()
        val safeMembers = if (uid in conversation.memberUids) conversation.memberUids else (conversation.memberUids + uid).distinct()
        val msgId = "m_${SecurityUtils.newId().replace("-", "").take(20)}"
        val cleanContent = content.trim().take(4000)
        val preview = when (messageType) {
            "IMAGE" -> "Photo" + if (cleanContent.isNotBlank()) " · $cleanContent" else ""
            "AUDIO" -> "Voice note (${mediaDurationSec}s)"
            else -> cleanContent
        }.take(240)

        val msgData = mapOf<String, Any?>(
            "conversationId" to conversation.id,
            "memberUids" to safeMembers,
            "senderId" to uid,
            "senderName" to senderName.ifBlank { "Me" }.take(80),
            "senderIsBot" to false,
            "content" to cleanContent,
            "messageType" to messageType,
            "mediaUrl" to mediaUrl?.take(800),
            "mediaDurationSec" to mediaDurationSec.coerceIn(0L, 600L),
            "replyToMessageId" to replyToMessageId?.take(128),
            "replyToPreview" to replyToPreview?.take(120),
            "edited" to false,
            "deleted" to false,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null }

        val convRef = db.collection("conversations").document(conversation.id)
        convRef.collection("messages").document(msgId).set(msgData).await()
        convRef.update(
            mapOf(
                "lastMessagePreview" to preview.ifBlank { "Message" },
                "lastMessageAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        msgId
    }

    suspend fun requestAiBotReply(
        conversation: Conversation,
        userPrompt: String,
        historyPairs: List<Pair<Boolean, String>>,
        onStreamingText: (String) -> Unit
    ): Result<String> {
        val result = aiRepository.streamReply(userPrompt, historyPairs, onStreamingText)
        val replyText = result.getOrElse { return Result.failure(it) }
        return safeCall(OperationType.CREATE, "conversations/${conversation.id}/messages") {
            val uid = requireUserId()
            val safeMembers = if (uid in conversation.memberUids) conversation.memberUids else (conversation.memberUids + uid).distinct()
            val cleanReply = replyText.trim().take(4000)
            val msgId = "bot_${SecurityUtils.newId().replace("-", "").take(20)}"
            val msgData = mapOf<String, Any>(
                "conversationId" to conversation.id,
                "memberUids" to safeMembers,
                "senderId" to "bluechat_ai_bot",
                "senderName" to "Blue Chat AI",
                "senderIsBot" to true,
                "content" to cleanReply,
                "messageType" to "TEXT",
                "mediaDurationSec" to 0L,
                "edited" to false,
                "deleted" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val convRef = db.collection("conversations").document(conversation.id)
            convRef.collection("messages").document(msgId).set(msgData).await()
            convRef.update(
                mapOf(
                    "lastMessagePreview" to cleanReply.take(240),
                    "lastMessageAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            cleanReply
        }
    }

    suspend fun editMessage(conversationId: String, messageId: String, newContent: String): Result<Unit> =
        safeCall(OperationType.UPDATE, "conversations/$conversationId/messages/$messageId") {
            val clean = newContent.trim().take(4000)
            require(clean.isNotEmpty()) { "Message cannot be empty." }
            db.collection("conversations").document(conversationId)
                .collection("messages").document(messageId)
                .update(
                    mapOf(
                        "content" to clean,
                        "edited" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            db.collection("conversations").document(conversationId)
                .update(
                    mapOf(
                        "lastMessagePreview" to clean.take(240),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
        }

    suspend fun deleteMessage(conversationId: String, messageId: String): Result<Unit> =
        safeCall(OperationType.UPDATE, "conversations/$conversationId/messages/$messageId") {
            db.collection("conversations").document(conversationId)
                .collection("messages").document(messageId)
                .update(
                    mapOf(
                        "content" to "This message was deleted",
                        "deleted" to true,
                        "mediaUrl" to null,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
        }

    suspend fun reactToMessage(conversationId: String, messageId: String, reaction: String?): Result<Unit> =
        safeCall(OperationType.UPDATE, "conversations/$conversationId/messages/$messageId") {
            db.collection("conversations").document(conversationId)
                .collection("messages").document(messageId)
                .update(
                    mapOf(
                        "reaction" to reaction?.take(16),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
        }

    suspend fun updateConversationMemberFlags(
        conversationId: String,
        pinned: Boolean? = null,
        muted: Boolean? = null,
        locked: Boolean? = null,
        archived: Boolean? = null,
        backgroundKey: String? = null
    ): Result<Unit> = safeCall(OperationType.UPDATE, "conversations/$conversationId") {
        val payload = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
        if (pinned != null) payload["pinned"] = pinned
        if (muted != null) payload["muted"] = muted
        if (locked != null) payload["locked"] = locked
        if (archived != null) payload["archived"] = archived
        if (backgroundKey != null) payload["backgroundKey"] = backgroundKey.take(32)
        db.collection("conversations").document(conversationId).update(payload).await()
    }

    suspend fun updateGroupDetails(
        conversationId: String,
        title: String? = null,
        description: String? = null,
        memberUids: List<String>? = null,
        adminUids: List<String>? = null,
        inviteCode: String? = null,
        inviteRevoked: Boolean? = null
    ): Result<Unit> = safeCall(OperationType.UPDATE, "conversations/$conversationId") {
        val payload = mutableMapOf<String, Any?>("updatedAt" to FieldValue.serverTimestamp())
        if (title != null) payload["title"] = title.trim().take(100)
        if (description != null) payload["description"] = description.trim().take(240)
        if (memberUids != null) payload["memberUids"] = memberUids.distinct().take(50)
        if (adminUids != null) payload["adminUids"] = adminUids.distinct().take(20)
        if (inviteCode != null) payload["inviteCode"] = inviteCode.take(40)
        if (inviteRevoked != null) payload["inviteRevoked"] = inviteRevoked
        db.collection("conversations").document(conversationId).update(payload).await()
    }

    suspend fun deleteConversation(conversationId: String): Result<Unit> =
        safeCall(OperationType.DELETE, "conversations/$conversationId") {
            db.collection("conversations").document(conversationId).delete().await()
        }

    // -------------------------------------------------------------------------
    // Status Updates
    // -------------------------------------------------------------------------

    fun observeStatuses(): Flow<List<StatusPost>> =
        db.collection("statuses")
            .whereEqualTo("visibility", "PUBLIC")
            .limit(80)
            .snapshots()
            .map { snap ->
                snap.documents
                    .mapNotNull { it.toObject(StatusPost::class.java, estimateBehavior) }
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { e ->
                handleFirestoreError(e, OperationType.LIST, "statuses")
                emit(emptyList())
            }

    suspend fun postStatus(authorName: String, authorUid: String, content: String, gradientKey: String): Result<Unit> =
        safeCall(OperationType.CREATE, "statuses") {
            val uid = requireUserId()
            val clean = content.trim().take(280)
            require(clean.isNotEmpty()) { "Status cannot be empty." }
            val safeGradient = if (gradientKey in listOf("BLUE", "PURPLE", "GREEN", "RED")) gradientKey else "BLUE"
            val statusId = "st_${SecurityUtils.newId().replace("-", "").take(18)}"
            db.collection("statuses").document(statusId).set(
                mapOf(
                    "userId" to uid,
                    "authorName" to authorName.ifBlank { "Blue Chat User" }.take(80),
                    "authorUid" to authorUid.take(24),
                    "content" to clean,
                    "gradientKey" to safeGradient,
                    "visibility" to "PUBLIC",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun deleteStatus(statusId: String): Result<Unit> =
        safeCall(OperationType.DELETE, "statuses/$statusId") {
            db.collection("statuses").document(statusId).delete().await()
        }

    // -------------------------------------------------------------------------
    // Calls Log (honest WebRTC setup state — zero fake connected calls)
    // -------------------------------------------------------------------------

    fun observeCalls(uid: String): Flow<List<CallLog>> =
        db.collection("users").document(uid).collection("calls")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(60)
            .snapshots()
            .map { snap -> snap.documents.mapNotNull { it.toObject(CallLog::class.java, estimateBehavior) } }
            .catch { e ->
                handleFirestoreError(e, OperationType.LIST, "users/$uid/calls")
                emit(emptyList())
            }

    suspend fun logCallAttempt(
        conversationId: String,
        peerName: String,
        peerUid: String,
        callType: String,
        status: String = "SETUP_REQUIRED"
    ): Result<Unit> = safeCall(OperationType.CREATE, "users/${auth.currentUser?.uid}/calls") {
        val uid = requireUserId()
        val id = "call_${SecurityUtils.newId().replace("-", "").take(18)}"
        db.collection("users").document(uid).collection("calls").document(id).set(
            mapOf(
                "conversationId" to conversationId.take(128),
                "peerName" to peerName.ifBlank { "Contact" }.take(80),
                "peerUid" to peerUid.take(40),
                "callType" to if (callType == "VIDEO") "VIDEO" else "AUDIO",
                "direction" to "OUTGOING",
                "status" to status,
                "durationSec" to 0L,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    // -------------------------------------------------------------------------
    // Notifications
    // -------------------------------------------------------------------------

    fun observeNotifications(uid: String): Flow<List<NotificationItem>> =
        db.collection("users").document(uid).collection("notifications")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(60)
            .snapshots()
            .map { snap -> snap.documents.mapNotNull { it.toObject(NotificationItem::class.java, estimateBehavior) } }
            .catch { e ->
                handleFirestoreError(e, OperationType.LIST, "users/$uid/notifications")
                emit(emptyList())
            }

    private suspend fun addNotificationInternal(
        userId: String,
        category: String,
        title: String,
        body: String,
        refId: String?
    ) {
        val id = "n_${SecurityUtils.newId().replace("-", "").take(18)}"
        val data = mapOf<String, Any?>(
            "category" to category.take(24),
            "title" to title.take(100),
            "body" to body.take(300),
            "refId" to refId?.take(128),
            "read" to false,
            "createdAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null }
        db.collection("users").document(userId).collection("notifications").document(id).set(data).await()
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> =
        safeCall(OperationType.UPDATE, "users/${auth.currentUser?.uid}/notifications/$notificationId") {
            val uid = requireUserId()
            db.collection("users").document(uid).collection("notifications")
                .document(notificationId).update("read", true).await()
        }

    suspend fun markAllNotificationsRead(items: List<NotificationItem>): Result<Unit> =
        safeCall(OperationType.UPDATE, "users/${auth.currentUser?.uid}/notifications") {
            val uid = requireUserId()
            val unread = items.filter { !it.read }
            if (unread.isEmpty()) return@safeCall
            val batch = db.batch()
            unread.forEach { item ->
                batch.update(
                    db.collection("users").document(uid).collection("notifications").document(item.id),
                    "read", true
                )
            }
            batch.commit().await()
        }

    // -------------------------------------------------------------------------
    // Reports & Moderation
    // -------------------------------------------------------------------------

    fun observeReports(uid: String, isAdmin: Boolean): Flow<List<ModerationReport>> {
        val query = if (isAdmin) {
            db.collection("reports").orderBy("createdAt", Query.Direction.DESCENDING).limit(100)
        } else {
            db.collection("reports")
                .whereEqualTo("reporterId", uid)
                .limit(50)
        }
        return query.snapshots()
            .map { snap ->
                snap.documents
                    .mapNotNull { it.toObject(ModerationReport::class.java, estimateBehavior) }
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { e ->
                handleFirestoreError(e, OperationType.LIST, "reports")
                emit(emptyList())
            }
    }

    suspend fun submitReport(
        targetType: String,
        targetId: String,
        targetLabel: String,
        category: String,
        explanation: String
    ): Result<Unit> = safeCall(OperationType.CREATE, "reports") {
        val uid = requireUserId()
        val id = "rep_${SecurityUtils.newId().replace("-", "").take(18)}"
        val safeType = if (targetType in listOf("USER", "CHAT", "GROUP")) targetType else "USER"
        db.collection("reports").document(id).set(
            mapOf(
                "reporterId" to uid,
                "targetType" to safeType,
                "targetId" to targetId.take(128),
                "targetLabel" to targetLabel.take(120),
                "category" to category.take(40),
                "explanation" to explanation.trim().take(600),
                "status" to "OPEN",
                "moderatorNote" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    // -------------------------------------------------------------------------
    // App Config & External Links
    // -------------------------------------------------------------------------

    fun observeAppConfig(): Flow<AppConfig> =
        db.collection("app_config").document("platform")
            .snapshots()
            .map { snap -> snap.toObject(AppConfig::class.java, estimateBehavior) ?: AppConfig() }
            .catch { e ->
                handleFirestoreError(e, OperationType.GET, "app_config/platform")
                emit(AppConfig())
            }

    fun observeExternalLinks(): Flow<List<ExternalLink>> =
        db.collection("external_links")
            .orderBy("sortOrder", Query.Direction.ASCENDING)
            .limit(40)
            .snapshots()
            .map { snap -> snap.documents.mapNotNull { it.toObject(ExternalLink::class.java, estimateBehavior) } }
            .catch { e ->
                handleFirestoreError(e, OperationType.LIST, "external_links")
                emit(emptyList())
            }

    // -------------------------------------------------------------------------
    // Admin Operations (protected by firestore.rules isAdmin())
    // -------------------------------------------------------------------------

    fun observeAllUsersAdmin(): Flow<List<UserProfile>> =
        db.collection("users")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(150)
            .snapshots()
            .map { snap -> snap.documents.mapNotNull { it.toObject(UserProfile::class.java, estimateBehavior) } }
            .catch { e ->
                handleFirestoreError(e, OperationType.LIST, "users")
                emit(emptyList())
            }

    fun observeAuditLogs(): Flow<List<AuditLog>> =
        db.collection("audit_logs")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(100)
            .snapshots()
            .map { snap -> snap.documents.mapNotNull { it.toObject(AuditLog::class.java, estimateBehavior) } }
            .catch { e ->
                handleFirestoreError(e, OperationType.LIST, "audit_logs")
                emit(emptyList())
            }

    suspend fun adminWriteAudit(action: String, target: String, reason: String) {
        val uid = auth.currentUser?.uid ?: return
        val id = "aud_${SecurityUtils.newId().replace("-", "").take(18)}"
        db.collection("audit_logs").document(id).set(
            mapOf(
                "actorId" to uid,
                "action" to action.take(80),
                "target" to target.take(128),
                "reason" to reason.take(300),
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun adminResolveReport(reportId: String, status: String, note: String): Result<Unit> =
        safeCall(OperationType.UPDATE, "reports/$reportId") {
            db.collection("reports").document(reportId).update(
                mapOf(
                    "status" to status,
                    "moderatorNote" to note.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            adminWriteAudit("REPORT_$status", reportId, note.ifBlank { "Updated report status." })
        }

    suspend fun adminSetUserSuspended(user: UserProfile, suspended: Boolean, reason: String): Result<Unit> =
        safeCall(OperationType.UPDATE, "users/${user.userId}") {
            val payload = mapOf<String, Any?>(
                "suspended" to suspended,
                "suspensionReason" to if (suspended) reason.trim().take(300) else null,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(user.userId).update(payload).await()
            adminWriteAudit(
                if (suspended) "USER_SUSPEND" else "USER_RESTORE",
                user.publicUid,
                reason.ifBlank { "Admin moderation action" }
            )
        }

    suspend fun adminWarnUser(user: UserProfile, reason: String): Result<Unit> =
        safeCall(OperationType.UPDATE, "users/${user.userId}") {
            db.collection("users").document(user.userId).update(
                mapOf(
                    "warningCount" to user.warningCount + 1L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            addNotificationInternal(
                userId = user.userId,
                category = "SECURITY",
                title = "Moderation Warning",
                body = reason.ifBlank { "Please follow Blue Chat community guidelines." },
                refId = null
            )
            adminWriteAudit("USER_WARN", user.publicUid, reason.ifBlank { "Issued community warning" })
        }

    suspend fun adminUpdateAppConfig(
        botEnabled: Boolean,
        maintenanceMode: Boolean,
        supportContact: String,
        welcomeBanner: String,
        announcement: String
    ): Result<Unit> = safeCall(OperationType.WRITE, "app_config/platform") {
        db.collection("app_config").document("platform").set(
            mapOf(
                "botEnabled" to botEnabled,
                "maintenanceMode" to maintenanceMode,
                "supportContact" to supportContact.trim().take(160),
                "welcomeBanner" to welcomeBanner.trim().take(280),
                "announcement" to announcement.trim().take(280),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        adminWriteAudit("CONFIG_UPDATE", "platform", "Updated app configuration (maintenance=$maintenanceMode, bot=$botEnabled)")
    }

    suspend fun adminUpsertExternalLink(
        id: String?,
        label: String,
        url: String,
        description: String,
        enabled: Boolean,
        sortOrder: Long
    ): Result<Unit> = safeCall(OperationType.WRITE, "external_links/${id ?: "new"}") {
        val cleanUrl = url.trim()
        require(cleanUrl.startsWith("https://") || cleanUrl.startsWith("http://")) {
            "URL must start with https:// or http://"
        }
        val docId = id?.takeIf { it.isNotBlank() } ?: "ext_${SecurityUtils.newId().replace("-", "").take(14)}"
        db.collection("external_links").document(docId).set(
            mapOf(
                "label" to label.trim().take(80),
                "url" to cleanUrl.take(300),
                "description" to description.trim().take(200),
                "enabled" to enabled,
                "sortOrder" to sortOrder,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        adminWriteAudit("LINK_SAVE", docId, label.trim())
    }

    suspend fun adminDeleteExternalLink(linkId: String): Result<Unit> =
        safeCall(OperationType.DELETE, "external_links/$linkId") {
            db.collection("external_links").document(linkId).delete().await()
            adminWriteAudit("LINK_DELETE", linkId, "Removed external link")
        }

    // -------------------------------------------------------------------------
    // Safe error wrapper
    // -------------------------------------------------------------------------

    private suspend fun <T> safeCall(
        op: OperationType,
        path: String,
        block: suspend () -> T
    ): Result<T> {
        return try {
            Result.success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            handleFirestoreError(e, op, path)
            Result.failure(e)
        } catch (e: Exception) {
            handleFirestoreError(e, op, path)
            Result.failure(e)
        }
    }
}
