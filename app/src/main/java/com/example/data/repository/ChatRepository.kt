package com.example.data.repository

import com.example.data.local.*
import com.example.data.model.*
import com.example.network.GeminiClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import android.util.Log

class ChatRepository(private val database: AppDatabase) {
    private val TAG = "ChatRepository"
    private val repositoryScope = CoroutineScope(Dispatchers.IO)

    // Exposed Flows for Reactive UI Updates
    val chatsFlow: Flow<List<ChatWithContact>> = database.chatDao().getChatsWithContactFlow()
    val contactsFlow: Flow<List<Contact>> = database.contactDao().getAllContactsFlow()
    
    // Auto-disappear after 24 hours filter
    val statusUpdatesFlow: Flow<List<StatusWithContact>> = database.statusDao().getStatusWithContactFlow().map { list ->
        val cutoff = System.currentTimeMillis() - (24 * 60 * 60 * 1000L) // 24 Hours
        list.filter { it.statusUpdate.timestamp >= cutoff }
    }
    
    val callsFlow: Flow<List<CallWithContact>> = database.callDao().getCallsWithContactFlow()
    val searchHistoryFlow: Flow<List<SearchQuery>> = database.searchHistoryDao().getRecentSearchesFlow()

    fun getMessagesForChatFlow(chatId: Long): Flow<List<Message>> {
        return database.messageDao().getMessagesForChatFlow(chatId)
    }

    suspend fun getContactById(contactId: Long): Contact? = withContext(Dispatchers.IO) {
        database.contactDao().getContactById(contactId)
    }

    suspend fun getChatById(chatId: Long): Chat? = withContext(Dispatchers.IO) {
        database.chatDao().getChatById(chatId)
    }

    suspend fun markChatAsRead(chatId: Long) = withContext(Dispatchers.IO) {
        database.chatDao().markChatAsRead(chatId)
    }

    suspend fun createChatWithContact(contactId: Long): Long = withContext(Dispatchers.IO) {
        val existing = database.chatDao().getChatForContact(contactId)
        if (existing != null) {
            return@withContext existing.chat.id
        }
        val newChat = Chat(contactId = contactId)
        database.chatDao().insertChat(newChat)
    }

    suspend fun createGroupChat(groupName: String, selectedContactIds: List<Long>): Long = withContext(Dispatchers.IO) {
        val membersList = selectedContactIds.mapNotNull { database.contactDao().getContactById(it) }
        val membersCsv = membersList.joinToString(", ") { it.name }

        // Create group contact
        val groupContact = Contact(
            name = groupName,
            phoneNumber = "مجموعة 👥",
            status = "الأعضاء: $membersCsv",
            avatarColorHex = "#673AB7",
            isGroupChat = true,
            groupMembersCsv = membersCsv
        )
        val contactId = database.contactDao().insertContact(groupContact)

        // Create Chat Conversation
        val newChat = Chat(
            contactId = contactId,
            lastMessage = "نشأت المجموعة بمشاركة: $membersCsv",
            lastMessageTime = System.currentTimeMillis()
        )
        val chatId = database.chatDao().insertChat(newChat)

        // Add Initial system message
        database.messageDao().insertMessage(
            Message(
                chatId = chatId,
                senderId = -1,
                content = "🎉 تم إنشاء مجموعة \"$groupName\" وتضم: $membersCsv. أرسل رسالة للحديث مع الجميع!",
                isOutgoing = false,
                senderName = "النظام"
            )
        )

        return@withContext chatId
    }

    suspend fun sendMessage(chatId: Long, text: String): Long = withContext(Dispatchers.IO) {
        // 1. Insert Sent Message
        val message = Message(
            chatId = chatId,
            senderId = 0, // Local User
            content = text,
            isOutgoing = true,
            isRead = true
        )
        val messageId = database.messageDao().insertMessage(message)

        // 2. Update Chat Last Message
        val currentChat = database.chatDao().getChatById(chatId)
        if (currentChat != null) {
            database.chatDao().updateChat(
                currentChat.copy(
                    lastMessage = text,
                    lastMessageTime = System.currentTimeMillis(),
                    unreadCount = 0
                )
            )
        }

        // 3. Auto-Trigger AI response or Group response
        triggerAiResponseIfApplicable(chatId, text)
        triggerGroupResponseIfApplicable(chatId, text)

        return@withContext messageId
    }

    private suspend fun triggerAiResponseIfApplicable(chatId: Long, userText: String) {
        val chat = database.chatDao().getChatById(chatId) ?: return
        val contact = database.contactDao().getContactById(chat.contactId) ?: return

        if (contact.isAi) {
            // Initiate background trigger for AI reply in order to keep UI instant and non-blocking
            repositoryScope.launch {
                try {
                    // Update chat to show AI is "typing..."
                    // Wait, we can manage typing status in ViewModel, or simply make a slight delay to feel natural
                    kotlinx.coroutines.delay(1200)

                    // Fetch conversation history for context (up to last 10 messages for simplicity and speed)
                    val rawMessages = database.messageDao().getMessagesForChatDirect(chatId)
                        .takeLast(10)

                    // Map messages into Gemini request Content formats
                    val historyList = rawMessages.dropLast(1).map { msg ->
                        com.example.network.Content(
                            parts = listOf(com.example.network.Part(msg.content))
                        )
                    }

                    // Get response from Gemini API
                    val aiResponse = GeminiClient.getGeminiResponse(userText, historyList)

                    // Insert the AI message as incoming
                    val reply = Message(
                        chatId = chatId,
                        senderId = contact.id,
                        content = aiResponse,
                        isOutgoing = false,
                        isRead = false
                    )
                    database.messageDao().insertMessage(reply)

                    // Update Chat summary description
                    val updatedChat = database.chatDao().getChatById(chatId)
                    if (updatedChat != null) {
                        database.chatDao().updateChat(
                            updatedChat.copy(
                                lastMessage = aiResponse,
                                lastMessageTime = System.currentTimeMillis(),
                                unreadCount = updatedChat.unreadCount + 1
                            )
                        )
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to get Gemini response", e)
                }
            }
        }
    }

    private suspend fun triggerGroupResponseIfApplicable(chatId: Long, userText: String) {
        val chat = database.chatDao().getChatById(chatId) ?: return
        val contact = database.contactDao().getContactById(chat.contactId) ?: return

        if (contact.isGroupChat) {
            repositoryScope.launch {
                try {
                    // Short simulated wait for typography feel
                    kotlinx.coroutines.delay(1500)

                    // Pick random member names from members csv or general list
                    val members = contact.groupMembersCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                    if (members.isEmpty()) return@launch

                    // Select 1 or 2 repliers
                    val firstBacker = members.random()
                    
                    // Choose message template based on user input
                    val hasQuestion = userText.contains("؟") || userText.contains("كيف") || userText.contains("هل") || userText.contains("ماذا")
                    val greeting = userText.contains("مرحبا") || userText.contains("اهل") || userText.contains("سلام")
                    
                    val responseContent = when {
                        greeting -> {
                            "أهلاً وسهلاً بك في المجموعة! كيف حالك وصحتك اليوم؟ 💜"
                        }
                        hasQuestion -> {
                            // If Gemini is in the group, we can trigger an AI-backed smart reply from the bot!
                            val isGeminiInGroup = members.any { it.contains("جيميناي") || it.contains("🤖") }
                            if (isGeminiInGroup) {
                                val promptOverride = "أنت تجيب كأحد أعضاء المجموعة البرمجية والاجتماعية في واتساب البنفسجي. أجب على السؤال التالي بلهجة سريعة وذكية باختصار شديد: $userText"
                                try {
                                    val aiRes = GeminiClient.getGeminiResponse(promptOverride, emptyList())
                                    "✨ جيميناي: $aiRes"
                                } catch (e: Exception) {
                                    "مثير للاهتمام للغاية! دعني أبحث في الأمر وأرجع لك في الحال."
                                }
                            } else {
                                "سؤال رائع جداً! أعتقد أننا بحاجة لمناقشة هذا الأمر بالتفصيل عندما نتجمع الليلة."
                            }
                        }
                        else -> {
                            "أتفق معك تماماً فيما قلته! 👍"
                        }
                    }

                    // Insert Group reply
                    val reply = Message(
                        chatId = chatId,
                        senderId = contact.id, // Group contact ID represents group messages sender
                        content = responseContent,
                        isOutgoing = false,
                        isRead = false,
                        senderName = firstBacker
                    )
                    database.messageDao().insertMessage(reply)

                    // Update Chat summary description
                    val updatedChat = database.chatDao().getChatById(chatId)
                    if (updatedChat != null) {
                        database.chatDao().updateChat(
                            updatedChat.copy(
                                lastMessage = "$firstBacker: $responseContent",
                                lastMessageTime = System.currentTimeMillis(),
                                unreadCount = updatedChat.unreadCount + 1
                            )
                        )
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Failed group simulation", e)
                }
            }
        }
    }

    suspend fun createStatusUpdate(
        textContent: String, 
        colorHex: String,
        statusType: String = "TEXT",
        mediaUrlOrUri: String = ""
    ) = withContext(Dispatchers.IO) {
        // Here contactId = 0 represents the user ("أنا" / "حالتك")
        val update = StatusUpdate(
            contactId = 0, 
            textContent = textContent,
            isTextOnly = statusType == "TEXT",
            backgroundColorHex = colorHex,
            timestamp = System.currentTimeMillis(),
            statusType = statusType,
            mediaUrlOrUri = mediaUrlOrUri
        )
        database.statusDao().insertStatus(update)
    }

    suspend fun clearCallHistory() = withContext(Dispatchers.IO) {
        database.callDao().clearCallHistory()
    }

    suspend fun insertStatus(statusUpdate: StatusUpdate) = withContext(Dispatchers.IO) {
        database.statusDao().insertStatus(statusUpdate)
    }

    suspend fun insertCall(callRecord: CallRecord) = withContext(Dispatchers.IO) {
        database.callDao().insertCall(callRecord)
    }

    suspend fun insertSearchQuery(query: String) = withContext(Dispatchers.IO) {
        if (query.isNotBlank()) {
            database.searchHistoryDao().insertSearchQuery(SearchQuery(query = query, timestamp = System.currentTimeMillis()))
        }
    }

    suspend fun deleteSearchQuery(query: String) = withContext(Dispatchers.IO) {
        database.searchHistoryDao().deleteSearchQuery(query)
    }

    suspend fun clearSearchHistory() = withContext(Dispatchers.IO) {
        database.searchHistoryDao().clearSearchHistory()
    }

    // Seed beautiful mock database
    suspend fun checkAndSeedDatabase() = withContext(Dispatchers.IO) {
        val contacts = database.contactDao().getAllContactsDirect()
        if (contacts.isNotEmpty()) {
            return@withContext // Database already seeded
        }

        Log.d(TAG, "Database is empty. Seeding initial WhatsApp elements...")

        // 1. Seed Contacts (Arabic Names, Purple Colors)
        val contactList = listOf(
            Contact(
                name = "مساعد جيميناي الذكي 🤖",
                phoneNumber = "+966 50 000 1234",
                status = "نشط ومستعد للإجابة على جميع تساؤلاتك بدعم من الذكاء الاصطناعي 💜",
                avatarColorHex = "#7C4DFF", // Dark Deep Violet
                isAi = true,
                isOnline = true,
                lastSeenText = "نشط الآن"
            ),
            Contact(
                name = "أحمد خالد 🤝",
                phoneNumber = "+966 54 123 4567",
                status = "لا مبرر للقلق، كل شيء سيكون على ما يرام ✨",
                avatarColorHex = "#673AB7", // Purple
                isAi = false,
                isOnline = true,
                lastSeenText = "نشط الآن"
            ),
            Contact(
                name = "فاطمة محمد 🌸",
                phoneNumber = "+966 56 987 6543",
                status = "القراءة غذاء للروح 📚☕️",
                avatarColorHex = "#8E24AA", // Violet
                isAi = false,
                isOnline = false,
                lastSeenText = "آخر ظهور: اليوم 05:30 ص"
            ),
            Contact(
                name = "مجموعة المطورين 💻💜",
                phoneNumber = "مجموعة برمجية",
                status = "تطوير تطبيق واتساب البنفسجي المخصص",
                avatarColorHex = "#5E35B1", // Deep Purple
                isAi = false,
                isOnline = true,
                lastSeenText = "أحمد، فاطمة، يوسف نشطون",
                isGroupChat = true,
                groupMembersCsv = "أحمد، فاطمة، يوسف"
            ),
            Contact(
                name = "سارة عبد الله ✨",
                phoneNumber = "+966 55 555 4433",
                status = "الحياة مغامرة جميلة 🕊️🎨",
                avatarColorHex = "#AB47BC", // Light Violet
                isAi = false,
                isOnline = false,
                lastSeenText = "آخر ظهور: أمس 11:22 م"
            ),
            Contact(
                name = "يوسف الحربي ⚽",
                phoneNumber = "+966 53 444 8822",
                status = "إذا لم تحاول فلن تنجح أبداً 🥇",
                avatarColorHex = "#9575CD", // Lavender Gray
                isAi = false,
                isOnline = true,
                lastSeenText = "نشط الآن"
            )
        )

        // Insert contacts and retrieve their assigned primary key IDs
        database.contactDao().insertContacts(contactList)
        val savedContacts = database.contactDao().getAllContactsDirect()

        val aiContact = savedContacts.find { it.isAi } ?: return@withContext
        val ahmed = savedContacts.find { it.name.startsWith("أحمد") } ?: return@withContext
        val fatima = savedContacts.find { it.name.startsWith("فاطمة") } ?: return@withContext
        val devs = savedContacts.find { it.name.contains("المطورين") } ?: return@withContext
        val sara = savedContacts.find { it.name.startsWith("سارة") } ?: return@withContext
        val yosef = savedContacts.find { it.name.startsWith("يوسف") } ?: return@withContext

        // 2. Generate Chat threads
        val chatIdAi = database.chatDao().insertChat(Chat(contactId = aiContact.id, lastMessage = "مرحباً بك في واتساب البنفسجي المطور! أنا مساعدك الذكي، كيف يمكنني مساعدتك اليوم؟ 💜", unreadCount = 1))
        val chatIdAhmed = database.chatDao().insertChat(Chat(contactId = ahmed.id, lastMessage = "اتفقنا، نلتقي عند الساعة السابعة مساءً بإذن الله.", unreadCount = 0))
        val chatIdFatima = database.chatDao().insertChat(Chat(contactId = fatima.id, lastMessage = "أرسلت لك الملفات المطلوبة للجامعة، تفقديها رجاءً.", unreadCount = 2))
        val chatIdDevs = database.chatDao().insertChat(Chat(contactId = devs.id, lastMessage = "يوسف: لقد قمت بتحديث نظام الألوان البنفسجي الجديد في التطبيق، يبدو مدهشاً!", unreadCount = 0))
        val chatIdSara = database.chatDao().insertChat(Chat(contactId = sara.id, lastMessage = "أين أنتم؟ نحن في انتظارك في المقهى دعينا نرى بعضنا قريباً.", unreadCount = 0))

        // 3. Seed messages
        // Chat AI
        database.messageDao().insertMessage(Message(chatId = chatIdAi, senderId = aiContact.id, content = "مرحباً يا صديقي! أهلاً بك في تطبيق واتساب البنفسجي المخصص (VioletChat) 💜", isOutgoing = false))
        database.messageDao().insertMessage(Message(chatId = chatIdAi, senderId = aiContact.id, content = "أنا مساعدك الذكي المدمج في التطبيق، ومستعد للإجابة على جميع أسئلتك أو الحديث معك في أي وقت. عمّ تبحث اليوم؟ 😊", isOutgoing = false))

        // Chat Ahmed
        database.messageDao().insertMessage(Message(chatId = chatIdAhmed, senderId = 0, content = "أهلاً أحمد، هل موعدنا الليلة ما زال قائماً؟", isOutgoing = true))
        database.messageDao().insertMessage(Message(chatId = chatIdAhmed, senderId = ahmed.id, content = "أهلاً يا غالي! نعم أكيد لم أنسَ.", isOutgoing = false))
        database.messageDao().insertMessage(Message(chatId = chatIdAhmed, senderId = 0, content = "ممتاز، هل نلتقي في المقهى البنفسجي المعتاد؟", isOutgoing = true))
        database.messageDao().insertMessage(Message(chatId = chatIdAhmed, senderId = ahmed.id, content = "اتفقنا، نلتقي عند الساعة السابعة مساءً بإذن الله.", isOutgoing = false))

        // Chat Fatima
        database.messageDao().insertMessage(Message(chatId = chatIdFatima, senderId = fatima.id, content = "السلام عليكم، هل تملك رابط التسجيل للفصل الجديد؟", isOutgoing = false))
        database.messageDao().insertMessage(Message(chatId = chatIdFatima, senderId = 0, content = "وعليكم السلام، نعم بالطبع دقيقة واحدة وسأرسله لك.", isOutgoing = true))
        database.messageDao().insertMessage(Message(chatId = chatIdFatima, senderId = 0, content = "هذا هو الرابط: registration.university.edu", isOutgoing = true))
        database.messageDao().insertMessage(Message(chatId = chatIdFatima, senderId = fatima.id, content = "شكراً جزيلاً لك يسّر الله أمرك!", isOutgoing = false))
        database.messageDao().insertMessage(Message(chatId = chatIdFatima, senderId = fatima.id, content = "أرسلت لك الملفات المطلوبة للجامعة، تفقديها رجاءً.", isOutgoing = false))

        // Chat Devs
        database.messageDao().insertMessage(Message(chatId = chatIdDevs, senderId = ahmed.id, content = "يا شباب، هل قمنا بإنهاء تصميم شريط الحالة باللون البنفسجي؟", isOutgoing = false))
        database.messageDao().insertMessage(Message(chatId = chatIdDevs, senderId = fatima.id, content = "نعم أحمد، قمت بتجربته واللون البنفسجي الدافئ يضفي تفرداً وراحة للعين الكبيرة.", isOutgoing = false))
        database.messageDao().insertMessage(Message(chatId = chatIdDevs, senderId = yosef.id, content = "يوسف: لقد قمت بتحديث نظام الألوان البنفسجي الجديد في التطبيق، يبدو مدهشاً!", isOutgoing = false))

        // Chat Sara
        database.messageDao().insertMessage(Message(chatId = chatIdSara, senderId = sara.id, content = "أين أنتم؟ نحن في انتظارك في المقهى دعينا نرى بعضنا قريباً.", isOutgoing = false))

        // 4. Seed Status Updates (Stories)
        database.statusDao().insertStatus(StatusUpdate(contactId = fatima.id, textContent = "صباح جميل ملون بالطاعات والأمنيات الطيبة ☕🌸", backgroundColorHex = "#7B1FA2", timestamp = System.currentTimeMillis() - 7200000))
        database.statusDao().insertStatus(StatusUpdate(contactId = ahmed.id, textContent = "تحدي البرمجة مستمر! واليوم قمنا بتجربة النمط البنفسجي الفاتن على التصاميم 💻💜", backgroundColorHex = "#4A148C", timestamp = System.currentTimeMillis() - 14400000))
        database.statusDao().insertStatus(StatusUpdate(contactId = aiContact.id, textContent = "مرحباً بكم يا مستخدمي محادث البنفسج! جربوا سؤالي عن أي شيء وسأجيب فوراً بالذكاء الاصطناعي 🧠✨", backgroundColorHex = "#6A1B9A", timestamp = System.currentTimeMillis() - 25000000))
        database.statusDao().insertStatus(StatusUpdate(contactId = yosef.id, textContent = "الفوز للأفضل الليلة! ⚽🏆", backgroundColorHex = "#8E24AA", timestamp = System.currentTimeMillis() - 36000000))

        // 5. Seed Call Logs
        database.callDao().insertCall(CallRecord(contactId = ahmed.id, timestamp = System.currentTimeMillis() - 1800000, isVideo = false, isIncoming = true, isMissed = false))
        database.callDao().insertCall(CallRecord(contactId = fatima.id, timestamp = System.currentTimeMillis() - 10800000, isVideo = true, isIncoming = true, isMissed = true))
        database.callDao().insertCall(CallRecord(contactId = yosef.id, timestamp = System.currentTimeMillis() - 86400000, isVideo = false, isIncoming = false, isMissed = false))
        database.callDao().insertCall(CallRecord(contactId = sara.id, timestamp = System.currentTimeMillis() - 172800000, isVideo = true, isIncoming = true, isMissed = false))

        Log.d(TAG, "Mock data populated successfully.")
    }
}
