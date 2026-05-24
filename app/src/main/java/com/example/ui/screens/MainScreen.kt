package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.ChatWithContact
import com.example.data.local.StatusWithContact
import com.example.data.local.CallWithContact
import com.example.data.model.Contact
import com.example.ui.theme.*
import com.example.ui.viewmodel.ChatViewModel
import com.example.ui.viewmodel.Screen
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: ChatViewModel,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableStateOf(0) } // 0: Chats, 1: Status, 2: Calls, 3: Settings
    var searchQuery by remember { mutableStateOf("") }
    var showSearchRow by remember { mutableStateOf(false) }

    val chats by viewModel.chats.collectAsStateWithLifecycle()
    val searchHistory by viewModel.searchHistory.collectAsStateWithLifecycle()
    val statusUpdates by viewModel.statusUpdates.collectAsStateWithLifecycle()
    val calls by viewModel.calls.collectAsStateWithLifecycle()
    val viewingStatus by viewModel.viewingStatus.collectAsStateWithLifecycle()

    // Status composer dialog state
    var showAddStatusDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Text(
                            text = if (selectedTab == 0) "واتساب البنفسجي" else if (selectedTab == 1) "آخر الأخبار والحالات" else if (selectedTab == 2) "المكالمات" else "الملف الشخصي والإعدادات",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp
                        )
                    },
                    actions = {
                        if (selectedTab == 0) {
                            IconButton(onClick = { showSearchRow = !showSearchRow }) {
                                Icon(
                                    imageVector = if (showSearchRow) Icons.Default.Close else Icons.Default.Search,
                                    contentDescription = "بحث",
                                    tint = Color.White
                                )
                            }
                        }
                        IconButton(onClick = { /* Extra Actions Menu */ }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "قائمة الخيارات", tint = Color.White)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = VioletPrimaryDark
                    ),
                    modifier = Modifier.testTag("app_top_bar")
                )

                // High-fidelity search bar overlay under the topbar when active
                AnimatedVisibility(
                    visible = showSearchRow && selectedTab == 0,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(VioletPrimaryDark)
                            .padding(bottom = 8.dp, start = 16.dp, end = 16.dp)
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("بحث عن دردشة أو جهة اتصال...", color = Color.LightGray) },
                            singleLine = true,
                            textStyle = LocalTextStyle.current.copy(color = Color.White),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("search_input"),
                            shape = RoundedCornerShape(26.dp),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = {
                                    if (searchQuery.isNotBlank()) {
                                        viewModel.saveSearchQuery(searchQuery)
                                    }
                                }
                            ),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color.White,
                                unfocusedBorderColor = Color.LightGray.copy(alpha = 0.5f),
                                focusedLabelColor = Color.White,
                                cursorColor = Color.White
                            ),
                            leadingIcon = {
                                Icon(Icons.Default.Search, contentDescription = "أيقونة بحث", tint = Color.LightGray)
                            },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Default.Clear, contentDescription = "مسح", tint = Color.LightGray)
                                    }
                                }
                            }
                        )

                        // Search History Display
                        if (searchHistory.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "البحوث الأخيرة 💜",
                                    color = Color.White.copy(alpha = 0.7f),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "مسح الكل",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .clickable { viewModel.clearSearchHistory() }
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                        .testTag("clear_all_searches")
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            searchHistory.take(5).forEach { item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            searchQuery = item.query
                                            viewModel.saveSearchQuery(item.query)
                                        }
                                        .padding(vertical = 8.dp)
                                        .testTag("search_history_item"),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.History,
                                        contentDescription = null,
                                        tint = Color.White.copy(alpha = 0.6f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = item.query,
                                        color = Color.White,
                                        fontSize = 14.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = { viewModel.deleteSearchQuery(item.query) },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "حذف الكل",
                                            tint = Color.White.copy(alpha = 0.6f),
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp,
                modifier = Modifier.testTag("main_navigation_bar")
            ) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.Comment, contentDescription = "الدردشات") },
                    label = { Text("الدردشات") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = VioletPrimary,
                        selectedTextColor = VioletPrimary,
                        indicatorColor = VioletPrimary.copy(alpha = 0.15f)
                    )
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.Star, contentDescription = "الحالات") },
                    label = { Text("الحالات") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = VioletPrimary,
                        selectedTextColor = VioletPrimary,
                        indicatorColor = VioletPrimary.copy(alpha = 0.15f)
                    )
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.Call, contentDescription = "المكالمات") },
                    label = { Text("المكالمات") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = VioletPrimary,
                        selectedTextColor = VioletPrimary,
                        indicatorColor = VioletPrimary.copy(alpha = 0.15f)
                    )
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = { Icon(Icons.Default.Person, contentDescription = "الإعدادات") },
                    label = { Text("الإعدادات") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = VioletPrimary,
                        selectedTextColor = VioletPrimary,
                        indicatorColor = VioletPrimary.copy(alpha = 0.15f)
                    )
                )
            }
        },
        floatingActionButton = {
            when (selectedTab) {
                0 -> {
                    FloatingActionButton(
                        onClick = { viewModel.navigateTo(Screen.NewChat) },
                        containerColor = VioletPrimary,
                        contentColor = Color.White,
                        modifier = Modifier.testTag("new_chat_fab")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "دردشة جديدة")
                    }
                }
                1 -> {
                    FloatingActionButton(
                        onClick = { showAddStatusDialog = true },
                        containerColor = VioletAccent,
                        contentColor = Color.White,
                        modifier = Modifier.testTag("new_status_fab")
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = "إضافة حالة جديدة")
                    }
                }
                2 -> {
                    FloatingActionButton(
                        onClick = {
                            // Quick Action to simulate an incoming call from Gemini for users to test calling UI!
                            val aiContact = statusUpdates.firstOrNull { it.contact.isAi }?.contact
                            if (aiContact != null) {
                                viewModel.addLocalCallRecord(
                                    contactId = aiContact.id,
                                    isVideo = true,
                                    isIncoming = true,
                                    isMissed = false
                                )
                            }
                        },
                        containerColor = VioletPrimary,
                        contentColor = Color.White,
                        modifier = Modifier.testTag("call_fab")
                    ) {
                        Icon(Icons.Default.Call, contentDescription = "مكالمة جديدة")
                    }
                }
            }
        },
        modifier = modifier
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                0 -> ChatsListScreen(viewModel, chats, searchQuery)
                1 -> StatusListScreen(viewModel, statusUpdates, onAddStatusClick = { showAddStatusDialog = true })
                2 -> CallsHistoryScreen(viewModel, calls)
                3 -> ProfileSettingsScreen(viewModel)
            }

            // Beautiful Fullscreen Overlay Dialog to watch status updates (Stories popup)
            viewingStatus?.let { status ->
                StatusViewerOverlay(
                    status = status,
                    onDismiss = { viewModel.setViewingStatus(null) }
                )
            }

            // Add Text Status Dialog Composer
            if (showAddStatusDialog) {
                AddStatusDialog(
                    onDismiss = { showAddStatusDialog = false },
                    onPostStatus = { text, color, type, mediaUrl ->
                        viewModel.createStatusUpdate(text, color, type, mediaUrl)
                        showAddStatusDialog = false
                    }
                )
            }
        }
    }
}

// ---------------- CHARTS LIST VIEW ----------------
@Composable
fun ChatsListScreen(
    viewModel: ChatViewModel,
    chats: List<ChatWithContact>,
    query: String
) {
    // Filter chats based on contact name or last message content
    val filteredChats = remember(chats, query) {
        if (query.isEmpty()) {
            chats
        } else {
            chats.filter {
                it.contact.name.contains(query, ignoreCase = true) ||
                        it.chat.lastMessage.contains(query, ignoreCase = true)
            }
        }
    }

    if (filteredChats.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                Icons.Default.Comment,
                contentDescription = null,
                modifier = Modifier.size(72.dp),
                tint = VioletPrimary.copy(alpha = 0.3f)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "لا توجد أي دردشات حالياً",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "اضغط على زر الإضافة بالأسفل للمحادثة أو تحدث مع مساعد الذكاء الاصطناعي 🤖💜",
                textAlign = TextAlign.Center,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize()
        ) {
            items(filteredChats) { chatWithContact ->
                ChatItemRow(
                    chatWithContact = chatWithContact,
                    onChatClick = {
                        if (query.isNotBlank()) {
                            viewModel.saveSearchQuery(query)
                        }
                        viewModel.selectChat(chatWithContact.chat.id)
                    }
                )
                Divider(
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                    thickness = 0.5.dp,
                    modifier = Modifier.padding(start = 76.dp, end = 16.dp)
                )
            }
        }
    }
}

@Composable
fun ChatItemRow(
    chatWithContact: ChatWithContact,
    onChatClick: () -> Unit
) {
    val contact = chatWithContact.contact
    val chat = chatWithContact.chat

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onChatClick() }
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("chat_item_${chat.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Styled Profile Picture with a Purple theme base
        Box(
            modifier = Modifier.size(56.dp)
        ) {
            val backgroundHex = contact.avatarColorHex
            val bgColor = remember(backgroundHex) { Color(android.graphics.Color.parseColor(backgroundHex)) }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(bgColor),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = contact.name.take(1),
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                )
            }

            // Online indicator dot
            if (contact.isOnline) {
                Box(
                    modifier = Modifier
                        .size(15.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .padding(2.dp)
                        .align(Alignment.BottomEnd)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(GreenOnline)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(16.dp))

        // Name, Message details
        Column(
            modifier = Modifier.weight(1f)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = contact.name,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                // Date/Time formatting
                val formattedTime = remember(chat.lastMessageTime) {
                    val sdf = SimpleDateFormat("hh:mm a", Locale("ar"))
                    sdf.format(Date(chat.lastMessageTime))
                }

                Text(
                    text = formattedTime,
                    fontSize = 11.sp,
                    color = if (chat.unreadCount > 0) VioletPrimary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    fontWeight = if (chat.unreadCount > 0) FontWeight.Bold else FontWeight.Normal
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // If the contact is Gemini, display AI tag indicator
                if (contact.isAi) {
                    Box(
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(VioletPrimary.copy(alpha = 0.15f))
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "ذكاء اصطناعي",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = VioletPrimary
                        )
                    }
                }

                Text(
                    text = chat.lastMessage,
                    fontSize = 14.sp,
                    color = if (chat.unreadCount > 0) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = if (chat.unreadCount > 0) FontWeight.SemiBold else FontWeight.Normal,
                    modifier = Modifier.weight(1f)
                )

                // Unread Count Badge (Themed in bold royal purple)
                if (chat.unreadCount > 0) {
                    Box(
                        modifier = Modifier
                            .padding(start = 8.dp)
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(VioletPrimary),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = chat.unreadCount.toString(),
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}


// ---------------- STATUS LIST VIEW ----------------
@Composable
fun StatusListScreen(
    viewModel: ChatViewModel,
    statusUpdates: List<StatusWithContact>,
    onAddStatusClick: () -> Unit
) {
    val myName = "حالتي الشخصية 💜"

    // Group statuses by Contact ID to display unique contact rings
    val groupedStatuses = remember(statusUpdates) {
        statusUpdates.groupBy { it.statusUpdate.contactId }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        // 1. Current user status placeholder
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onAddStatusClick() }
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(56.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(VioletPrimary.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Person,
                            contentDescription = "الملف الشخصي",
                            tint = VioletPrimary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(VioletAccent)
                            .align(Alignment.BottomEnd),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = "إضافة حالة",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column {
                    Text(
                        text = myName,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "اضغط لإضافة تحديث لحالتك للآخرين",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Section header
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "التحديثات الأخيرة لكل الأصدقاء",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = VioletPrimary
                )
            }
        }

        if (groupedStatuses.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "لا توجد تحديثات حالة متوفرة حالياً",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 14.sp
                    )
                }
            }
        } else {
            items(groupedStatuses.keys.toList()) { contactId ->
                val list = groupedStatuses[contactId] ?: emptyList()
                val latestUpdateWithContact = list.first()
                val contact = latestUpdateWithContact.contact
                val statusCount = list.size
                val allViewed = list.all { it.statusUpdate.isViewed }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            // View entire stories thread
                            viewModel.setViewingStatus(latestUpdateWithContact)
                        }
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .testTag("status_contact_$contactId"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Contact profile circle, styled with beautiful purple dashed-like outer circle representing WhatsApp stories
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .border(
                                width = 2.5.dp,
                                brush = if (allViewed) {
                                    Brush.linearGradient(listOf(Color.LightGray, Color.LightGray))
                                } else {
                                    Brush.linearGradient(listOf(VioletAccent, VioletAccentLight))
                                },
                                shape = CircleShape
                            )
                            .padding(3.dp)
                    ) {
                        val backgroundHex = contact.avatarColorHex
                        val bgColor = remember(backgroundHex) { Color(android.graphics.Color.parseColor(backgroundHex)) }

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .background(bgColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = contact.name.take(1),
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column {
                        Text(
                            text = contact.name,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(4.dp))

                        val formattedTime = remember(latestUpdateWithContact.statusUpdate.timestamp) {
                            val sdf = SimpleDateFormat("hh:mm a", Locale("ar"))
                            sdf.format(Date(latestUpdateWithContact.statusUpdate.timestamp))
                        }

                        Text(
                            text = "اليوم، $formattedTime • ($statusCount تحديث)",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Divider(
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                    thickness = 0.5.dp,
                    modifier = Modifier.padding(start = 80.dp, end = 16.dp)
                )
            }
        }
    }
}


// ---------------- CALL HISTORY LIST VIEW ----------------
@Composable
fun CallsHistoryScreen(
    viewModel: ChatViewModel,
    calls: List<CallWithContact>
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "سجل المكالمات الأخيرة",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (calls.isNotEmpty()) {
                TextButton(
                    onClick = { viewModel.clearCallLogs() },
                    colors = ButtonDefaults.textButtonColors(contentColor = VioletAccent)
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("مسح السجل")
                }
            }
        }

        if (calls.isEmpty()) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    Icons.Default.Call,
                    contentDescription = null,
                    modifier = Modifier.size(72.dp),
                    tint = VioletPrimary.copy(alpha = 0.3f)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "سجل المكالمات فارغ",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "سوق تظهر المكالمات الصوتية والمرئية التي تجريها هنا لاحقاً",
                    textAlign = TextAlign.Center,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize()
            ) {
                items(calls) { callWithContact ->
                    CallHistoryRow(
                        callWithContact = callWithContact,
                        onCallClick = {
                            // Dial back the contact
                            viewModel.addLocalCallRecord(
                                contactId = callWithContact.contact.id,
                                isVideo = callWithContact.callRecord.isVideo,
                                isIncoming = false,
                                isMissed = false
                            )
                        }
                    )
                    Divider(
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                        thickness = 0.5.dp,
                        modifier = Modifier.padding(start = 76.dp, end = 16.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun CallHistoryRow(
    callWithContact: CallWithContact,
    onCallClick: () -> Unit
) {
    val contact = callWithContact.contact
    val call = callWithContact.callRecord

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCallClick() }
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("call_item_${call.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Picture
        val backgroundHex = contact.avatarColorHex
        val bgColor = remember(backgroundHex) { Color(android.graphics.Color.parseColor(backgroundHex)) }

        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(bgColor),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = contact.name.take(1),
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
        }

        Spacer(modifier = Modifier.width(16.dp))

        // Call details
        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = contact.name,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = if (call.isMissed) Color.Red else MaterialTheme.colorScheme.onBackground
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                // Incoming vs Outgoing icon with specific WhatsApp color schemes
                Icon(
                    imageVector = if (call.isIncoming) Icons.Default.ArrowDownward else Icons.Default.ArrowUpward,
                    contentDescription = null,
                    tint = if (call.isMissed) Color.Red else if (call.isIncoming) GreenOnline else VioletAccent,
                    modifier = Modifier.size(16.dp)
                )

                Spacer(modifier = Modifier.width(4.dp))

                val formattedTime = remember(call.timestamp) {
                    val sdf = SimpleDateFormat("MMM d, hh:mm a", Locale("ar"))
                    sdf.format(Date(call.timestamp))
                }

                Text(
                    text = "${if (call.isIncoming) "واردة" else "صادرة"} ($formattedTime)",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        IconButton(onClick = onCallClick) {
            Icon(
                imageVector = if (call.isVideo) Icons.Default.Videocam else Icons.Default.Call,
                contentDescription = "اتصال",
                tint = VioletPrimary
            )
        }
    }
}


// ---------------- PROFILE SETTINGS VIEW ----------------
@Composable
fun ProfileSettingsScreen(viewModel: ChatViewModel) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Big Violet Profile Card with Gradient
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(VioletPrimaryDark, VioletPrimary)
                    )
                )
                .padding(vertical = 32.dp, horizontal = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .clip(CircleShape)
                        .border(3.dp, Color.White, CircleShape)
                        .background(Color.White.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    // Profile Initials
                    Text("أنا", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 36.sp)
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "أحمد البرمجي (مستخدِم البنفسج) 💜",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "+966 59 999 8888",
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 14.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Profile Details list
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "تفاصيل الحساب والمميزات",
                        fontWeight = FontWeight.Bold,
                        color = VioletPrimary,
                        fontSize = 14.sp
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    ListItem(
                        headlineContent = { Text("الاسم") },
                        supportingContent = { Text("أحمد البرمجي") },
                        leadingContent = { Icon(Icons.Default.Person, contentDescription = null, tint = VioletAccent) }
                    )

                    Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))

                    ListItem(
                        headlineContent = { Text("الحالة الحالية") },
                        supportingContent = { Text("الجمال يكمن في البساطة... واللون البنفسجي 💜✨") },
                        leadingContent = { Icon(Icons.Default.Info, contentDescription = null, tint = VioletAccent) }
                    )

                    Divider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))

                    ListItem(
                        headlineContent = { Text("المميزات النشطة") },
                        supportingContent = { Text("مساعد Gemini الذكي ذو الاستجابة الفورية بالذكاء الاصطناعي") },
                        leadingContent = { Icon(Icons.Default.Star, contentDescription = null, tint = VioletAccent) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Info alert on API Key Security as instructed by the Gemini rules
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = VioletPrimary.copy(alpha = 0.06f)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Star,
                        contentDescription = null,
                        tint = VioletAccent,
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(
                            text = "الذكاء الاصطناعي الآمن",
                            fontWeight = FontWeight.Bold,
                            color = VioletPrimary,
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "يتمتع هذا التطبيق بـ Gemini API مدمج وسري عبر ملفات البيئة للدردشة التفاعلية الفورية بشكل كامل وآمن.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}


// ---------------- VIEWERS & OVERLAYS ----------------

@Composable
fun StatusViewerOverlay(
    status: StatusWithContact,
    onDismiss: () -> Unit
) {
    val contact = status.contact
    val update = status.statusUpdate

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable { onDismiss() }
    ) {
        // Base purple background colors
        val backgroundHex = update.backgroundColorHex
        val statusBgColor = remember(backgroundHex) { Color(android.graphics.Color.parseColor(backgroundHex)) }

        // Dynamic playback progress bar animation for the story look (auto-closes or simulates reading)
        val infiniteTransition = rememberInfiniteTransition(label = "playback")
        val progress by infiniteTransition.animateFloat(
            initialValue = 0.0f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 5000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "story_progress"
        )

        // Rendering Background based on media statusType
        Box(
            modifier = Modifier.fillMaxSize()
        ) {
            when (update.statusType) {
                "IMAGE" -> {
                    // Draw a spectacular aesthetic purple scene
                    androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                        // Fill bottom with smooth dark mountain wave
                        drawRect(color = statusBgColor)
                        
                        // Golden sunset glow
                        drawCircle(
                            color = Color(0xFFFFB74D).copy(alpha = 0.6f),
                            radius = size.width * 0.45f,
                            center = androidx.compose.ui.geometry.Offset(size.width * 0.5f, size.height * 0.5f)
                        )
                        // Sun reflects
                        drawCircle(
                            color = Color.White.copy(alpha = 0.8f),
                            radius = size.width * 0.18f,
                            center = androidx.compose.ui.geometry.Offset(size.width * 0.5f, size.height * 0.45f)
                        )
                        // Floating clouds
                        drawArc(
                            color = Color(0xFFE1BEE7).copy(alpha = 0.4f),
                            startAngle = 180f,
                            sweepAngle = 180f,
                            useCenter = true,
                            size = androidx.compose.ui.geometry.Size(size.width * 0.6f, size.width * 0.3f),
                            topLeft = androidx.compose.ui.geometry.Offset(size.width * 0.1f, size.height * 0.35f)
                        )
                    }
                    // Darkening overlay
                    Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.25f)))
                }
                "VIDEO" -> {
                    // Draw simulated video player background
                    androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                        drawRect(color = statusBgColor)
                        // Drawing moving particle rings
                        drawCircle(
                            color = Color.White.copy(alpha = 0.08f),
                            radius = size.width * (0.3f + (progress * 0.4f)),
                            center = androidx.compose.ui.geometry.Offset(size.width * 0.5f, size.height * 0.5f),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 4f)
                        )
                        drawCircle(
                            color = Color(0xFFE1BEE7).copy(alpha = 0.12f),
                            radius = size.width * (0.15f + ((1f - progress) * 0.3f)),
                            center = androidx.compose.ui.geometry.Offset(size.width * 0.5f, size.height * 0.5f),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 6f)
                        )
                    }
                    // Video player action watermark icon
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "جاري تشغيل الفيديو",
                            tint = Color.White,
                            modifier = Modifier.size(42.dp)
                        )
                    }
                }
                else -> {
                    // Plain TEXT background
                    Box(modifier = Modifier.fillMaxSize().background(statusBgColor))
                }
            }
        }

        // Details Layer
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Unrolling Progress Bar at very top
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .weight(1f)
                        .height(3.dp),
                    color = Color.White,
                    trackColor = Color.White.copy(alpha = 0.3f)
                )
            }

            // Profile header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val avatarColor = Color(android.graphics.Color.parseColor(contact.avatarColorHex))
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(avatarColor),
                    contentAlignment = Alignment.Center
                ) {
                    Text(contact.name.take(1), color = Color.White, fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(contact.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    val formattedTime = remember(update.timestamp) {
                        val sdf = SimpleDateFormat("hh:mm a", Locale("ar"))
                        sdf.format(Date(update.timestamp))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("اليوم، $formattedTime", color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color.White.copy(alpha = 0.2f))
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = when(update.statusType) {
                                    "IMAGE" -> "صورة 📸"
                                    "VIDEO" -> "فيديو 🎥"
                                    else -> "حالة نصية 📝"
                                },
                                color = Color.White,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                IconButton(onClick = onDismiss) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "إغلاق", tint = Color.White)
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // Text / Caption Display
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = update.textContent,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (update.statusType == "TEXT") 26.sp else 20.sp,
                        textAlign = TextAlign.Center,
                        lineHeight = if (update.statusType == "TEXT") 40.sp else 30.sp,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (update.statusType == "VIDEO") {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "🎬 محاكاة مشغل فيديو البنفسج",
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            Text(
                text = "انقر في أي مكان لمتابعة التصفح 💜",
                color = Color.White.copy(alpha = 0.5f),
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.navigationBarsPadding()
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddStatusDialog(
    onDismiss: () -> Unit,
    onPostStatus: (String, String, String, String) -> Unit // (Content, ColorHex, Type, MediaUrl)
) {
    var text by remember { mutableStateOf("") }
    val colors = listOf("#E1BEE7", "#B39DDB", "#7E57C2", "#673AB7", "#4A148C", "#311B92", "#AB47BC", "#8E24AA")
    var selectedColorIndex by remember { mutableStateOf(3) }
    var selectedType by remember { mutableStateOf("TEXT") } // TEXT, IMAGE, VIDEO

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            Button(
                onClick = { 
                    // Post status update with correct parameters
                    onPostStatus(
                        text.ifEmpty { if (selectedType == "IMAGE") "غروب نفسي رائع 💜🌅" else "مقطع فيديو من الأكاديمية 🎥✨" }, 
                        colors[selectedColorIndex], 
                        selectedType, 
                        if (selectedType == "TEXT") "" else "local_mock"
                    ) 
                },
                colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary)
            ) {
                Text("نشر الآن")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, colors = ButtonDefaults.textButtonColors(contentColor = VioletPrimary)) {
                Text("إلغاء")
            }
        },
        title = { Text("إنشاء تحديث حالة جديد") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
                // Type Selector Tab
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("TEXT" to "نصية 📝", "IMAGE" to "صورة 📸", "VIDEO" to "فيديو 🎥").forEach { (type, label) ->
                        val isSel = selectedType == type
                        Button(
                            onClick = { selectedType = type },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isSel) VioletPrimary else VioletPrimary.copy(alpha = 0.08f),
                                contentColor = if (isSel) Color.White else VioletPrimary
                            ),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)
                        ) {
                            Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Background color selector
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("لون المظهر:", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Row {
                        colors.take(4).forEachIndexed { index, colorStr ->
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 4.dp)
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(Color(android.graphics.Color.parseColor(colorStr)))
                                    .border(
                                        width = if (selectedColorIndex == index) 2.dp else 0.dp,
                                        color = if (selectedColorIndex == index) Color.Black else Color.Transparent,
                                        shape = CircleShape
                                    )
                                    .clickable { selectedColorIndex = index }
                            )
                        }
                    }
                }

                // Input Box
                val textBgColor = Color(android.graphics.Color.parseColor(colors[selectedColorIndex]))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(textBgColor)
                        .padding(12.dp)
                ) {
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        placeholder = { 
                            Text(
                                text = when (selectedType) {
                                    "IMAGE" -> "أكتب شرحاً للصورة البنفسجية..."
                                    "VIDEO" -> "أكتب وصفاً لمقطع الفيديو..."
                                    else -> "أكتب ما تفكر فيه حالياً..."
                                }, 
                                color = Color.White.copy(alpha = 0.7f),
                                fontSize = 13.sp
                            ) 
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            cursorColor = Color.White
                        ),
                        textStyle = LocalTextStyle.current.copy(
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        ),
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                // Explanatory note
                Text(
                    text = "💡 تنبيه: ستختفي الحالة تلقائياً بعد مرور 24 ساعة وفقاً لخطوط المظهر المخصصة للخصوصية والراحة 👥💜",
                    fontSize = 11.sp,
                    color = VioletPrimary,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 16.sp
                )
            }
        }
    )
}
