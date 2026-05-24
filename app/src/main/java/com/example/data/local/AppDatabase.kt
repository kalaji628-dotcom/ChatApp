package com.example.data.local

import androidx.room.*
import com.example.data.model.*
import kotlinx.coroutines.flow.Flow

// POJOs for complete relational views
data class ChatWithContact(
    @Embedded val chat: Chat,
    @Relation(
        parentColumn = "contactId",
        entityColumn = "id"
    )
    val contact: Contact
)

data class StatusWithContact(
    @Embedded val statusUpdate: StatusUpdate,
    @Relation(
        parentColumn = "contactId",
        entityColumn = "id"
    )
    val contact: Contact
)

data class CallWithContact(
    @Embedded val callRecord: CallRecord,
    @Relation(
        parentColumn = "contactId",
        entityColumn = "id"
    )
    val contact: Contact
)

@Dao
interface ChatDao {
    @Transaction
    @Query("SELECT * FROM chats ORDER BY lastMessageTime DESC")
    fun getChatsWithContactFlow(): Flow<List<ChatWithContact>>

    @Transaction
    @Query("SELECT * FROM chats WHERE contactId = :contactId LIMIT 1")
    suspend fun getChatForContact(contactId: Long): ChatWithContact?

    @Query("SELECT * FROM chats WHERE id = :chatId LIMIT 1")
    suspend fun getChatById(chatId: Long): Chat?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChat(chat: Chat): Long

    @Update
    suspend fun updateChat(chat: Chat)

    @Query("UPDATE chats SET unreadCount = 0 WHERE id = :chatId")
    suspend fun markChatAsRead(chatId: Long)

    @Query("DELETE FROM chats WHERE id = :chatId")
    suspend fun deleteChatById(chatId: Long)
}

@Dao
interface ContactDao {
    @Query("SELECT * FROM contacts ORDER BY name ASC")
    fun getAllContactsFlow(): Flow<List<Contact>>

    @Query("SELECT * FROM contacts ORDER BY name ASC")
    suspend fun getAllContactsDirect(): List<Contact>

    @Query("SELECT * FROM contacts WHERE id = :id LIMIT 1")
    suspend fun getContactById(id: Long): Contact?

    @Query("SELECT * FROM contacts WHERE isAi = 1 LIMIT 1")
    suspend fun getAiContact(): Contact?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContact(contact: Contact): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContacts(contacts: List<Contact>)
}

@Dao
interface MessageDao {
    @Query("SELECT * FROM messages WHERE chatId = :chatId ORDER BY timestamp ASC")
    fun getMessagesForChatFlow(chatId: Long): Flow<List<Message>>

    @Query("SELECT * FROM messages WHERE chatId = :chatId ORDER BY timestamp ASC")
    suspend fun getMessagesForChatDirect(chatId: Long): List<Message>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: Message): Long

    @Query("DELETE FROM messages WHERE chatId = :chatId")
    suspend fun deleteMessagesForChat(chatId: Long)
}

@Dao
interface StatusDao {
    @Transaction
    @Query("SELECT * FROM status_updates ORDER BY timestamp DESC")
    fun getStatusWithContactFlow(): Flow<List<StatusWithContact>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStatus(statusUpdate: StatusUpdate): Long

    @Query("UPDATE status_updates SET isViewed = 1 WHERE id = :id")
    suspend fun markStatusAsViewed(id: Long)
}

@Dao
interface CallDao {
    @Transaction
    @Query("SELECT * FROM call_records ORDER BY timestamp DESC")
    fun getCallsWithContactFlow(): Flow<List<CallWithContact>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCall(callRecord: CallRecord): Long

    @Query("DELETE FROM call_records")
    suspend fun clearCallHistory()
}

@Dao
interface SearchHistoryDao {
    @Query("SELECT * FROM search_history ORDER BY timestamp DESC")
    fun getRecentSearchesFlow(): Flow<List<SearchQuery>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSearchQuery(searchQuery: SearchQuery)

    @Query("DELETE FROM search_history WHERE `query` = :queryVal")
    suspend fun deleteSearchQuery(queryVal: String)

    @Query("DELETE FROM search_history")
    suspend fun clearSearchHistory()
}

@Database(
    entities = [Contact::class, Chat::class, Message::class, StatusUpdate::class, CallRecord::class, SearchQuery::class],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun contactDao(): ContactDao
    abstract fun chatDao(): ChatDao
    abstract fun messageDao(): MessageDao
    abstract fun statusDao(): StatusDao
    abstract fun callDao(): CallDao
    abstract fun searchHistoryDao(): SearchHistoryDao
}
