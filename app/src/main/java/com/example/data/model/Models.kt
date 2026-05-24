package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "contacts")
data class Contact(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phoneNumber: String,
    val status: String,
    val avatarColorHex: String,
    val isAi: Boolean = false,
    val isOnline: Boolean = false,
    val lastSeenText: String = "نشط مؤخراً",
    val isGroupChat: Boolean = false,
    val groupMembersCsv: String = "" // comma-separated names of members
)

@Entity(tableName = "chats")
data class Chat(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val contactId: Long,
    val lastMessage: String = "",
    val lastMessageTime: Long = System.currentTimeMillis(),
    val unreadCount: Int = 0
)

@Entity(tableName = "messages")
data class Message(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val chatId: Long,
    val senderId: Long, // 0 for local user, otherwise contactId
    val content: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isOutgoing: Boolean, // True if sent by me, False if received
    val isRead: Boolean = false,
    val isPending: Boolean = false,
    val senderName: String = "" // Useful for Group messages to display who sent what (e.g., "أحمد:", "فاطمة:")
)

@Entity(tableName = "status_updates")
data class StatusUpdate(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val contactId: Long,
    val textContent: String,
    val isTextOnly: Boolean = true,
    val backgroundColorHex: String = "#FF673AB7", // Defaults to purple
    val timestamp: Long = System.currentTimeMillis(),
    val isViewed: Boolean = false,
    val statusType: String = "TEXT", // TEXT, IMAGE, VIDEO
    val mediaUrlOrUri: String = "" // Uri string for image or mockup identifier
)

@Entity(tableName = "call_records")
data class CallRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val contactId: Long,
    val timestamp: Long = System.currentTimeMillis(),
    val isVideo: Boolean = false,
    val isIncoming: Boolean = true,
    val isMissed: Boolean = false
)

@Entity(tableName = "search_history")
data class SearchQuery(
    @PrimaryKey val query: String,
    val timestamp: Long = System.currentTimeMillis()
)

