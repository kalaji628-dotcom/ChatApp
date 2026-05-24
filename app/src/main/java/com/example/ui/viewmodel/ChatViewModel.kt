package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.ChatWithContact
import com.example.data.local.StatusWithContact
import com.example.data.local.CallWithContact
import com.example.data.model.Contact
import com.example.data.model.Message
import com.example.data.model.StatusUpdate
import com.example.data.model.CallRecord
import com.example.data.model.SearchQuery
import com.example.data.repository.ChatRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import android.util.Log

sealed class Screen {
    object Main : Screen()
    data class ChatDetail(val chatId: Long) : Screen()
    object NewChat : Screen()
}

class ChatViewModel(private val repository: ChatRepository) : ViewModel() {
    private val TAG = "ChatViewModel"

    // Multi-Screen Routing
    private val _currentScreen = MutableStateFlow<Screen>(Screen.Main)
    val currentScreen: StateFlow<Screen> = _currentScreen.asStateFlow()

    // Screen stack for simple back navigation support
    private val screenStack = mutableListOf<Screen>()

    // Exposed flows from database
    val chats: StateFlow<List<ChatWithContact>> = repository.chatsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val contacts: StateFlow<List<Contact>> = repository.contactsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val statusUpdates: StateFlow<List<StatusWithContact>> = repository.statusUpdatesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val calls: StateFlow<List<CallWithContact>> = repository.callsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val searchHistory: StateFlow<List<SearchQuery>> = repository.searchHistoryFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Active Chat details
    private val _activeChatId = MutableStateFlow<Long?>(null)
    val activeChatId: StateFlow<Long?> = _activeChatId.asStateFlow()

    // Active Chat Contact information
    private val _activeContact = MutableStateFlow<Contact?>(null)
    val activeContact: StateFlow<Contact?> = _activeContact.asStateFlow()

    // Selected Status for full-screen viewer overlay
    private val _viewingStatus = MutableStateFlow<StatusWithContact?>(null)
    val viewingStatus: StateFlow<StatusWithContact?> = _viewingStatus.asStateFlow()

    // Reactive messages stream for the currently active chat
    @OptIn(ExperimentalCoroutinesApi::class)
    val activeChatMessages: StateFlow<List<Message>> = _activeChatId
        .flatMapLatest { id ->
            if (id != null) {
                repository.getMessagesForChatFlow(id)
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        // Automatically check & seed DB if it is the first app launch
        viewModelScope.launch {
            try {
                repository.checkAndSeedDatabase()
            } catch (e: Exception) {
                Log.e(TAG, "Error seeding database on initialization", e)
            }
        }
    }

    // Navigation triggers
    fun navigateTo(screen: Screen) {
        screenStack.add(_currentScreen.value)
        _currentScreen.value = screen
    }

    fun navigateBack() {
        if (screenStack.isNotEmpty()) {
            _currentScreen.value = screenStack.removeAt(screenStack.size - 1)
        } else {
            _currentScreen.value = Screen.Main
        }
        // If navigating back to main list, clear active chat states
        if (_currentScreen.value == Screen.Main) {
            _activeChatId.value = null
            _activeContact.value = null
        }
    }

    fun selectChat(chatId: Long) {
        viewModelScope.launch {
            _activeChatId.value = chatId
            // Get chat database details to extract Contact ID
            val chatsList = chats.value
            val match = chatsList.find { it.chat.id == chatId }
            if (match != null) {
                _activeContact.value = match.contact
            }
            repository.markChatAsRead(chatId)
            navigateTo(Screen.ChatDetail(chatId))
        }
    }

    fun startChatWithContact(contactId: Long) {
        viewModelScope.launch {
            val chatId = repository.createChatWithContact(contactId)
            selectChat(chatId)
        }
    }

    // Messaging operations
    fun sendMessage(text: String) {
        val chatId = _activeChatId.value ?: return
        if (text.trim().isEmpty()) return

        viewModelScope.launch {
            try {
                repository.sendMessage(chatId, text)
            } catch (e: Exception) {
                Log.e(TAG, "Failed sending message", e)
            }
        }
    }

    // Group Chat operations
    fun createGroupChat(groupName: String, selectedContactIds: List<Long>) {
        if (groupName.trim().isEmpty() || selectedContactIds.isEmpty()) return
        viewModelScope.launch {
            try {
                val chatId = repository.createGroupChat(groupName, selectedContactIds)
                selectChat(chatId)
            } catch (e: Exception) {
                Log.e(TAG, "Failed creating group chat", e)
            }
        }
    }

    // Status / Updates operations
    fun createStatusUpdate(
        text: String, 
        backgroundColorHex: String,
        statusType: String = "TEXT",
        mediaUrlOrUri: String = ""
    ) {
        if (text.trim().isEmpty() && mediaUrlOrUri.isEmpty()) return
        viewModelScope.launch {
            try {
                repository.createStatusUpdate(text, backgroundColorHex, statusType, mediaUrlOrUri)
            } catch (e: Exception) {
                Log.e(TAG, "Failed creating status update", e)
            }
        }
    }

    fun setViewingStatus(status: StatusWithContact?) {
        _viewingStatus.value = status
    }

    // Call Log actions
    fun addLocalCallRecord(contactId: Long, isVideo: Boolean, isIncoming: Boolean, isMissed: Boolean) {
        viewModelScope.launch {
            try {
                val call = CallRecord(
                    contactId = contactId,
                    isVideo = isVideo,
                    isIncoming = isIncoming,
                    isMissed = isMissed
                )
                repository.insertCall(call)
            } catch (e: Exception) {
                Log.e(TAG, "Failed saving simulated call log", e)
            }
        }
    }

    fun clearCallLogs() {
        viewModelScope.launch {
            try {
                repository.clearCallHistory()
            } catch (e: Exception) {
                Log.e(TAG, "Failed clearing call records", e)
            }
        }
    }

    fun saveSearchQuery(query: String) {
        if (query.trim().isEmpty()) return
        viewModelScope.launch {
            try {
                repository.insertSearchQuery(query.trim())
            } catch (e: Exception) {
                Log.e(TAG, "Failed inserting search query", e)
            }
        }
    }

    fun deleteSearchQuery(query: String) {
        viewModelScope.launch {
            try {
                repository.deleteSearchQuery(query)
            } catch (e: Exception) {
                Log.e(TAG, "Failed deleting search query", e)
            }
        }
    }

    fun clearSearchHistory() {
        viewModelScope.launch {
            try {
                repository.clearSearchHistory()
            } catch (e: Exception) {
                Log.e(TAG, "Failed clearing search history", e)
            }
        }
    }
}
