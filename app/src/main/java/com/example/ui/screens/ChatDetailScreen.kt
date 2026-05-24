package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.Contact
import com.example.data.model.Message
import com.example.ui.theme.*
import com.example.ui.viewmodel.ChatViewModel
import java.text.SimpleDateFormat
import java.util.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatDetailScreen(
    viewModel: ChatViewModel,
    modifier: Modifier = Modifier
) {
    val contact by viewModel.activeContact.collectAsStateWithLifecycle()
    val messages by viewModel.activeChatMessages.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    var textInput by remember { mutableStateOf("") }

    // Calling simulation states
    var showCallingOverlay by remember { mutableStateOf(false) }
    var isVideoCall by remember { mutableStateOf(false) }
    var isCallConnected by remember { mutableStateOf(false) }
    var callTimeSeconds by remember { mutableStateOf(0) }

    // Auto-scroll to lowest message whenever the message count updates
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    // Call timer simulation job
    LaunchedEffect(isCallConnected) {
        if (isCallConnected) {
            callTimeSeconds = 0
            while (isCallConnected) {
                delay(1000)
                callTimeSeconds++
            }
        }
    }

    if (contact == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = VioletPrimary)
        }
        return
    }

    val currentContact = contact!!

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { /* View Contact Details */ }
                    ) {
                        // Small avatar in topbar
                        val backgroundHex = currentContact.avatarColorHex
                        val bgColor = remember(backgroundHex) { Color(android.graphics.Color.parseColor(backgroundHex)) }
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(bgColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = currentContact.name.take(1),
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Column {
                            Text(
                                text = currentContact.name,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = Color.White
                            )
                            Text(
                                text = if (currentContact.isOnline) "نشط الآن" else currentContact.lastSeenText,
                                fontSize = 11.sp,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = { viewModel.navigateBack() },
                        modifier = Modifier.testTag("chat_detail_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "رجوع",
                            tint = Color.White
                        )
                    }
                },
                actions = {
                    IconButton(onClick = {
                        isVideoCall = false
                        showCallingOverlay = true
                        viewModel.addLocalCallRecord(currentContact.id, isVideo = false, isIncoming = false, isMissed = false)
                    }) {
                        Icon(Icons.Default.Call, contentDescription = "اتصال صوتي", tint = Color.White)
                    }
                    IconButton(onClick = {
                        isVideoCall = true
                        showCallingOverlay = true
                        viewModel.addLocalCallRecord(currentContact.id, isVideo = true, isIncoming = false, isMissed = false)
                    }) {
                        Icon(Icons.Default.VideoCall, contentDescription = "اتصال مرئي", tint = Color.White)
                    }
                    IconButton(onClick = { /* More details */ }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "المزيد", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = VioletPrimary
                )
            )
        },
        modifier = modifier
    ) { innerPadding ->
        // Use a layered layout with simulated purple WhatsApp wallpaper background
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            VioletBgLight,
                            VioletBgLight.copy(alpha = 0.85f)
                        )
                    )
                )
        ) {
            // Elegant background pattern using tiny purple elements
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 80.dp) // Leave height space for typing row
            ) {
                // Main messages list
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 14.dp),
                    contentPadding = PaddingValues(top = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        // Security notice banner (Themed beautifully in a purple-tinted secure alert)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color(0xFFF1EEFA)),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = "🔒 الرسائل والمكالمات في هذه الدردشة آمنة ومحفوظة محلياً بالكامل. يمكنك أيضاً مخاطبة الذكاء الاصطناعي مباشرة هنا وستتلقى إجابات فورية بدعم من جيميناي.",
                                    fontSize = 11.sp,
                                    color = VioletPrimary,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }

                    items(messages) { message ->
                        MessageBubble(message = message)
                    }
                }
            }

            // Floating Quick emoji shortcuts panel right above the typing bar
            val shortcuts = listOf("👍", "❤️", "😂", "💜", "💡", "شكراً")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 68.dp, start = 12.dp, end = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                shortcuts.forEach { emoji ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(15.dp))
                            .background(Color.White.copy(alpha = 0.92f))
                            .clickable {
                                if (emoji == "شكراً") {
                                    textInput += "شكراً جزيلاً! "
                                } else {
                                    textInput += emoji
                                }
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .border(0.5.dp, VioletPrimary.copy(alpha = 0.15f), RoundedCornerShape(15.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = emoji, fontSize = 13.sp)
                    }
                }
            }

            // Modern Bottom typing bar with purple borders
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(10.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(28.dp),
                elevation = CardDefaults.cardElevation(3.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { /* Simulate file attachment actions */ }) {
                        Icon(Icons.Default.AddCircle, contentDescription = "مرفقات", tint = VioletPrimary)
                    }

                    OutlinedTextField(
                        value = textInput,
                        onValueChange = { textInput = it },
                        placeholder = { Text("أكتب رسالتك الآن...", color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("message_input_field"),
                        maxLines = 4,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            cursorColor = VioletPrimary
                        )
                    )

                    IconButton(
                        onClick = {
                            if (textInput.trim().isNotEmpty()) {
                                viewModel.sendMessage(textInput)
                                textInput = ""
                            }
                        },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(VioletPrimary)
                            .size(40.dp)
                            .testTag("send_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "إرسال",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Beautiful interactive fullscreen calling simulator overlay
            AnimatedVisibility(
                visible = showCallingOverlay,
                enter = fadeIn() + slideInVertically { it },
                exit = fadeOut() + slideOutVertically { it }
            ) {
                InteractiveCallingOverlay(
                    contact = currentContact,
                    isVideo = isVideoCall,
                    isCallConnected = isCallConnected,
                    callTimeSeconds = callTimeSeconds,
                    onAccept = { isCallConnected = true },
                    onDecline = {
                        isCallConnected = false
                        showCallingOverlay = false
                    }
                )
            }
        }
    }
}

// ---------------- MESSAGE BUBBLE RENDERING ----------------
@Composable
fun MessageBubble(message: Message) {
    val isOutgoing = message.isOutgoing

    val alignment = if (isOutgoing) Alignment.CenterEnd else Alignment.CenterStart
    val bubbleBgColor = if (isOutgoing) VioletPrimary else Color.White
    val contentColor = if (isOutgoing) Color.White else TextPrimaryLight

    // Formatting message timestamp
    val formattedTime = remember(message.timestamp) {
        val sdf = SimpleDateFormat("hh:mm a", Locale("ar"))
        sdf.format(Date(message.timestamp))
    }

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = alignment
    ) {
        Card(
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (isOutgoing) 16.dp else 2.dp,
                bottomEnd = if (isOutgoing) 2.dp else 16.dp
            ),
            colors = CardDefaults.cardColors(containerColor = bubbleBgColor),
            elevation = CardDefaults.cardElevation(1.dp),
            modifier = Modifier
                .widthIn(max = 280.dp)
                .padding(vertical = 2.dp)
                .testTag("message_bubble_${message.id}")
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                if (!isOutgoing && message.senderName.isNotEmpty()) {
                    Text(
                        text = message.senderName,
                        color = VioletPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }

                Text(
                    text = message.content,
                    color = contentColor,
                    fontSize = 15.sp,
                    lineHeight = 22.sp
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.align(Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = formattedTime,
                        fontSize = 9.sp,
                        color = if (isOutgoing) Color.White.copy(alpha = 0.7f) else TextSecondaryLight.copy(alpha = 0.7f)
                    )

                    if (isOutgoing) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "تم القراءة",
                            tint = Color(0xFFAEEA00), // Double green checkmark representation in filled circle
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }
            }
        }
    }
}


// ---------------- DETAILED AUDIO/VIDEO CALL SIMULATION OVERLAY ----------------
@Composable
fun InteractiveCallingOverlay(
    contact: Contact,
    isVideo: Boolean,
    isCallConnected: Boolean,
    callTimeSeconds: Int,
    onAccept: () -> Unit,
    onDecline: () -> Unit
) {
    var isMuted by remember { mutableStateOf(false) }
    var isSpeakerOn by remember { mutableStateOf(false) }
    var isVideoActive by remember { mutableStateOf(isVideo) }

    // Dynamic wave bouncers for voice level indicators when connected
    val infiniteTransition = rememberInfiniteTransition(label = "waveform")
    val waveHeightMultiplier by infiniteTransition.animateFloat(
        initialValue = 0.2f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 600, easing = FastOutLinearInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "height"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F0B18)) // Extreme Deep Violet/Black tone
            .padding(24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Profile & calling status header (supporting group calls)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 32.dp)
            ) {
                val backgroundHex = contact.avatarColorHex
                val bgColor = remember(backgroundHex) { Color(android.graphics.Color.parseColor(backgroundHex)) }

                Text(
                    text = if (contact.isGroupChat) "📞 مكالمة مجموعة بنفسجية نشطة" else "📞 مكالمة بنفسجية آمنة",
                    color = VioletAccentLight,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    modifier = Modifier
                        .padding(bottom = 16.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(VioletPrimary.copy(alpha = 0.2f))
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                )

                Box(
                    modifier = Modifier
                        .size(112.dp)
                        .clip(CircleShape)
                        .background(bgColor),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = contact.name.take(1),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 42.sp
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = contact.name,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp
                )

                if (contact.isGroupChat) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "الأعضاء المشاركون: ${contact.groupMembersCsv}",
                        color = Color.LightGray.copy(alpha = 0.8f),
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = if (isCallConnected) {
                        val minutes = callTimeSeconds / 60
                        val seconds = callTimeSeconds % 60
                        String.format("متصل في الوقت الفعلي • %02d:%02d", minutes, seconds)
                    } else "مكالمة جارية عبر خط البنفسج الفوري الآمن...",
                    color = if (isCallConnected) GreenOnline else Color.LightGray,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )

                // Render voice waveform line animations when connected under mic active
                if (isCallConnected && !isMuted) {
                    Spacer(modifier = Modifier.height(24.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.height(40.dp)
                    ) {
                        listOf(0.4f, 0.8f, 1f, 0.6f, 0.9f, 0.3f, 0.7f).forEach { scale ->
                            val height = 30.dp * scale * waveHeightMultiplier
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .height(height)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(VioletAccent)
                            )
                        }
                    }
                }
            }

            // Central Video feedback block
            if (isVideoActive) {
                Card(
                    modifier = Modifier
                        .width(220.dp)
                        .height(130.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = VioletPrimary.copy(alpha = 0.3f))
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.Videocam, contentDescription = null, tint = Color.LightGray)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("بث كاميرا البنفسج نشط 🎥", fontSize = 11.sp, color = Color.White)
                        }
                    }
                }
            } else if (isCallConnected) {
                Text(
                    text = "🔉 محاكاة البث الصوتي الفوري عبر ميكروفون الهاتف نشطة ومحمية بالتشفير البنفسجي التام.",
                    color = Color.LightGray.copy(alpha = 0.6f),
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 24.dp)
                )
            }

            // Dynamic calling options & control key buttons (mute/speaker/video togglers)
            if (isCallConnected) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Mute Toggle Button
                    IconButton(
                        onClick = { isMuted = !isMuted },
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(if (isMuted) Color.White else Color.White.copy(alpha = 0.15f))
                    ) {
                        Icon(
                            imageVector = if (isMuted) Icons.Default.MicOff else Icons.Default.Mic,
                            contentDescription = "كتم الصوت",
                            tint = if (isMuted) Color.Black else Color.White
                        )
                    }

                    // Speaker Toggle Button
                    IconButton(
                        onClick = { isSpeakerOn = !isSpeakerOn },
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(if (isSpeakerOn) Color.White else Color.White.copy(alpha = 0.15f))
                    ) {
                        Icon(
                            imageVector = if (isSpeakerOn) Icons.Default.VolumeUp else Icons.Default.VolumeDown,
                            contentDescription = "مكبر الصوت",
                            tint = if (isSpeakerOn) Color.Black else Color.White
                        )
                    }

                    // Camera Toggle Button
                    IconButton(
                        onClick = { isVideoActive = !isVideoActive },
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(if (isVideoActive) Color.White else Color.White.copy(alpha = 0.15f))
                    ) {
                        Icon(
                            imageVector = if (isVideoActive) Icons.Default.Videocam else Icons.Default.VideocamOff,
                            contentDescription = "الكاميرا",
                            tint = if (isVideoActive) Color.Black else Color.White
                        )
                    }
                }
            }

            // Control Trigger Buttons (Accept / Decline)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // RED Hangup/Decline Button
                IconButton(
                    onClick = onDecline,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(Color.Red)
                ) {
                    Icon(
                        imageVector = Icons.Default.CallEnd,
                        contentDescription = "إنهاء المكالمة",
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }

                if (!isCallConnected) {
                    // GREEN Accept/Answer Button (Only visible if dialing is active to simulate connect)
                    IconButton(
                        onClick = onAccept,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(GreenOnline)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Call,
                            contentDescription = "قبول المكالمة",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }
        }
    }
}
