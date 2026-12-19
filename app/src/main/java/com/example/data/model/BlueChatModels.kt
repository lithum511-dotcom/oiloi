package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val publicUid: String = "",
    val email: String? = null,
    val displayName: String = "",
    val bio: String = "",
    val statusMessage: String = "Available on Blue Chat",
    val avatarUrl: String? = null,
    val avatarColorIndex: Long = 0L,
    val online: Boolean = true,
    val suspended: Boolean = false,
    val suspensionReason: String? = null,
    val warningCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PublicProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val publicUid: String = "",
    val displayName: String = "",
    val bio: String = "",
    val statusMessage: String = "",
    val avatarUrl: String? = null,
    val avatarColorIndex: Long = 0L,
    val online: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserSettings(
    @DocumentId val id: String = "",
    val themeMode: String = "DARK",
    val compactSpacing: Boolean = false,
    val reducedMotion: Boolean = false,
    val onlineVisibility: String = "EVERYONE",
    val lastSeenVisibility: String = "CONTACTS",
    val readReceiptsEnabled: Boolean = true,
    val notifyMessages: Boolean = true,
    val notifyCalls: Boolean = true,
    val notifyGroups: Boolean = true,
    val notifyStatus: Boolean = true,
    val chatLockPinHash: String? = null,
    val autoReplyEnabled: Boolean = false,
    val autoReplyMessage: String = "Thanks for messaging! I'm away right now.",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ContactRelation(
    @DocumentId val id: String = "",
    val targetUserId: String = "",
    val targetPublicUid: String = "",
    val targetName: String = "",
    val targetBio: String = "",
    val status: String = "PENDING", // PENDING, ACCEPTED, REJECTED, BLOCKED
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    @get:PropertyName("isGroup") @PropertyName("isGroup") val isGroup: Boolean = false,
    @get:PropertyName("isBot") @PropertyName("isBot") val isBot: Boolean = false,
    val title: String = "",
    val description: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val adminUids: List<String> = emptyList(),
    val backgroundKey: String = "DEFAULT",
    val locked: Boolean = false,
    val muted: Boolean = false,
    val pinned: Boolean = false,
    val archived: Boolean = false,
    val inviteCode: String? = null,
    val inviteRevoked: Boolean = false,
    val lastMessagePreview: String = "No messages yet",
    @ServerTimestamp val lastMessageAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val conversationId: String = "",
    val memberUids: List<String> = emptyList(),
    val senderId: String = "",
    val senderName: String = "",
    val senderIsBot: Boolean = false,
    val content: String = "",
    val messageType: String = "TEXT", // TEXT, IMAGE, AUDIO, SYSTEM
    val mediaUrl: String? = null,
    val mediaDurationSec: Long = 0L,
    val replyToMessageId: String? = null,
    val replyToPreview: String? = null,
    val reaction: String? = null,
    val edited: Boolean = false,
    val deleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StatusPost(
    @DocumentId val id: String = "",
    val userId: String = "",
    val authorName: String = "",
    val authorUid: String = "",
    val content: String = "",
    val gradientKey: String = "BLUE",
    val visibility: String = "PUBLIC",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CallLog(
    @DocumentId val id: String = "",
    val conversationId: String = "",
    val peerName: String = "",
    val peerUid: String = "",
    val callType: String = "AUDIO",
    val direction: String = "OUTGOING",
    val status: String = "SETUP_REQUIRED",
    val durationSec: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NotificationItem(
    @DocumentId val id: String = "",
    val category: String = "SYSTEM",
    val title: String = "",
    val body: String = "",
    val refId: String? = null,
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ModerationReport(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val targetType: String = "USER",
    val targetId: String = "",
    val targetLabel: String = "",
    val category: String = "OTHER",
    val explanation: String = "",
    val status: String = "OPEN",
    val moderatorNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppConfig(
    @DocumentId val id: String = "platform",
    val botEnabled: Boolean = true,
    val maintenanceMode: Boolean = false,
    val supportContact: String = "support@bluechat.example",
    val welcomeBanner: String = "BLUE CHAT — CONNECT BEYOND LIMITS. Messaging is 100% free.",
    val announcement: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ExternalLink(
    @DocumentId val id: String = "",
    val label: String = "",
    val url: String = "",
    val description: String = "",
    val enabled: Boolean = true,
    val sortOrder: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val actorId: String = "",
    val action: String = "",
    val target: String = "",
    val reason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)
