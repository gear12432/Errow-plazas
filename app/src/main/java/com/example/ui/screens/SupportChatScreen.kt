package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CurrencyRupee
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.firebase.ChatImageUtils
import com.example.firebase.SupportMessageDoc
import com.example.ui.theme.LocalPlazaPalette
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

private val CHAT_BLUE = Color(0xFF0E74E7)

private data class QuickSupportTopic(
    val label: String,
    val messageToSend: String,
    val icon: ImageVector,
    val tag: String
)

private val QUICK_SUPPORT_TOPICS = listOf(
    QuickSupportTopic("Withdrawal", "Withdrawal", Icons.Rounded.CurrencyRupee, "quick_topic_withdrawal"),
    QuickSupportTopic("Login", "Login", Icons.Rounded.Login, "quick_topic_login"),
    QuickSupportTopic("Bonus", "Bonus", Icons.Rounded.CardGiftcard, "quick_topic_bonus"),
    QuickSupportTopic("Bank Account", "Bank Account", Icons.Rounded.AccountBalance, "quick_topic_bank_account")
)

@Composable
fun SupportChatScreen(
    messages: List<SupportMessageDoc>,
    supportEmail: String,
    isSending: Boolean,
    errorMessage: String?,
    onSendMessage: (text: String, imageBase64: String) -> Unit,
    onClearError: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val palette = LocalPlazaPalette.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var messageText by remember { mutableStateOf("") }
    var pendingImageBase64 by remember { mutableStateOf("") }
    var pendingImageBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var isProcessingImage by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }
    var fullScreenImage by remember { mutableStateOf<ImageBitmap?>(null) }

    val timeFormat = remember { SimpleDateFormat("MMM d • h:mm a", Locale.getDefault()) }

    // Zero-permission Android Photo Picker (Google Play Policy compliant)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                isProcessingImage = true
                localError = null
                val encoded = ChatImageUtils.encodeUriToBase64(context, uri)
                if (encoded != null) {
                    pendingImageBase64 = encoded
                    pendingImageBitmap = ChatImageUtils.decodeBase64ToImageBitmap(encoded)
                } else {
                    localError = "Could not attach image. Please pick another photo."
                }
                isProcessingImage = false
            }
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bgSubtle)
    ) {
        // Single unified bottom inset (max of navigationBars and IME) prevents keyboard double-shift gap
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter)
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.surfaceCard)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(palette.pillSurface)
                            .border(1.dp, palette.pillBorder, CircleShape)
                            .testTag("support_chat_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = palette.onBackground
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(CHAT_BLUE.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SupportAgent,
                            contentDescription = null,
                            tint = CHAT_BLUE,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Contact Us • Admin Chat",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.onBackground
                        )
                        Text(
                            text = "Send messages or screenshots directly",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF16A34A),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                if (supportEmail.isNotBlank()) {
                    IconButton(
                        onClick = {
                            val subject = Uri.encode("GK Errow Plaza Support")
                            val intent = Intent(Intent.ACTION_SENDTO).apply {
                                data = Uri.parse("mailto:$supportEmail?subject=$subject")
                            }
                            runCatching { context.startActivity(intent) }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(CHAT_BLUE.copy(alpha = 0.12f))
                            .testTag("support_chat_email_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Email,
                            contentDescription = "Email Support",
                            tint = CHAT_BLUE
                        )
                    }
                }
            }

            // Messages list
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (messages.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 36.dp, start = 20.dp, end = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(CHAT_BLUE.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SupportAgent,
                                    contentDescription = null,
                                    tint = CHAT_BLUE,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                            Text(
                                text = "Chat with Admin Support",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = palette.onBackground
                            )
                            Text(
                                text = "Tap a quick help topic below (Withdrawal, Login, Bonus, Bank Account) or send a message/screenshot directly.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.onSurfaceMuted,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    items(
                        items = messages,
                        key = { it.id.ifBlank { "${it.createdAt?.seconds}_${it.senderUid}_${it.text.hashCode()}" } }
                    ) { msg ->
                        val isFromUser = msg.senderRole.equals("USER", ignoreCase = true)
                        val isFromBot = msg.senderRole.equals("BOT", ignoreCase = true)
                        val timeText = msg.createdAt?.toDate()?.let { timeFormat.format(it) } ?: "Sending..."
                        UserChatBubble(
                            message = msg,
                            isFromUser = isFromUser,
                            isFromBot = isFromBot,
                            timeText = timeText,
                            onImageClick = { fullScreenImage = it }
                        )
                    }
                }
            }

            // Quick Support Buttons Strip (Withdrawal, Login, Bonus, Bank Account)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.bgSubtle)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                QUICK_SUPPORT_TOPICS.forEach { topic ->
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(palette.surfaceCard)
                            .border(1.2.dp, CHAT_BLUE.copy(alpha = 0.5f), CircleShape)
                            .clickable(enabled = !isSending) {
                                localError = null
                                onSendMessage(topic.messageToSend, "")
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag(topic.tag),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = topic.icon,
                            contentDescription = null,
                            tint = CHAT_BLUE,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = topic.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = CHAT_BLUE
                        )
                    }
                }
            }

            val shownError = localError ?: errorMessage
            if (shownError != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFFEE2E2))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = shownError,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFF991B1B),
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            localError = null
                            onClearError()
                        },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Dismiss error",
                            tint = Color(0xFF991B1B),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Pending image attachment preview bar
            if (pendingImageBitmap != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.surfaceCard)
                        .border(1.dp, palette.pillBorder)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            bitmap = pendingImageBitmap!!,
                            contentDescription = "Selected photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.dp, CHAT_BLUE, RoundedCornerShape(10.dp))
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Photo ready to send",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = palette.onBackground
                            )
                            Text(
                                text = "Add a caption or tap Send",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.onSurfaceMuted
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            pendingImageBase64 = ""
                            pendingImageBitmap = null
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Remove photo",
                            tint = Color(0xFFDC2626)
                        )
                    }
                }
            }

            // Bottom Composer Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.surfaceCard)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    enabled = !isSending && !isProcessingImage,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(CHAT_BLUE.copy(alpha = 0.12f))
                        .testTag("support_chat_attach_image_button")
                ) {
                    if (isProcessingImage) {
                        CircularProgressIndicator(
                            color = CHAT_BLUE,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.AddPhotoAlternate,
                            contentDescription = "Attach image",
                            tint = CHAT_BLUE
                        )
                    }
                }

                OutlinedTextField(
                    value = messageText,
                    onValueChange = { messageText = it.take(1000) },
                    placeholder = { Text("Type a message...") },
                    maxLines = 4,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("support_chat_message_input")
                )

                val canSend = (messageText.isNotBlank() || pendingImageBase64.isNotBlank()) &&
                    !isSending && !isProcessingImage

                IconButton(
                    onClick = {
                        val txt = messageText.trim()
                        val img = pendingImageBase64
                        onSendMessage(txt, img)
                        messageText = ""
                        pendingImageBase64 = ""
                        pendingImageBitmap = null
                        localError = null
                    },
                    enabled = canSend,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (canSend) CHAT_BLUE else Color(0xFFCBD5E1))
                        .testTag("support_chat_send_button")
                ) {
                    if (isSending) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Send message",
                            tint = Color.White
                        )
                    }
                }
            }
        }
    }

    // Full-screen zoomable & swipeable photo preview dialog
    fullScreenImage?.let { bitmap ->
        UserZoomableImageDialog(
            bitmap = bitmap,
            onDismiss = { fullScreenImage = null }
        )
    }
}

@Composable
private fun UserZoomableImageDialog(
    bitmap: ImageBitmap,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val scaleAnim = remember { Animatable(1f) }
    val offsetXAnim = remember { Animatable(0f) }
    val offsetYAnim = remember { Animatable(0f) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.94f))
                .clipToBounds()
                .onSizeChanged { containerSize = it }
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val newScale = (scaleAnim.value * zoom).coerceIn(1f, 5f)
                        val maxX = ((containerSize.width * (newScale - 1f)) / 2f).coerceAtLeast(containerSize.width * 0.25f)
                        val maxY = ((containerSize.height * (newScale - 1f)) / 2f).coerceAtLeast(containerSize.height * 0.25f)
                        val targetX = (offsetXAnim.value + pan.x).coerceIn(-maxX, maxX)
                        val targetY = (offsetYAnim.value + pan.y).coerceIn(-maxY, maxY)
                        scope.launch {
                            scaleAnim.snapTo(newScale)
                            offsetXAnim.snapTo(targetX)
                            offsetYAnim.snapTo(targetY)
                        }
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = {
                            scope.launch {
                                val spec = spring<Float>(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                                if (scaleAnim.value > 1.25f) {
                                    launch { scaleAnim.animateTo(1f, spec) }
                                    launch { offsetXAnim.animateTo(0f, spec) }
                                    launch { offsetYAnim.animateTo(0f, spec) }
                                } else {
                                    launch { scaleAnim.animateTo(2.4f, spec) }
                                }
                            }
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Image(
                bitmap = bitmap,
                contentDescription = "Full size image",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp)
                    .graphicsLayer {
                        scaleX = scaleAnim.value
                        scaleY = scaleAnim.value
                        translationX = offsetXAnim.value
                        translationY = offsetYAnim.value
                    }
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(16.dp)
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.22f))
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close preview",
                    tint = Color.White
                )
            }
        }
    }
}

@Composable
private fun UserChatBubble(
    message: SupportMessageDoc,
    isFromUser: Boolean,
    isFromBot: Boolean,
    timeText: String,
    onImageClick: (ImageBitmap) -> Unit
) {
    val palette = LocalPlazaPalette.current
    val imageBitmap = remember(message.id, message.imageBase64) {
        if (message.imageBase64.isNotBlank()) {
            ChatImageUtils.decodeBase64ToImageBitmap(message.imageBase64)
        } else null
    }

    val bubbleBg = if (isFromUser) CHAT_BLUE else Color.White
    val bubbleShape = RoundedCornerShape(
        topStart = 18.dp,
        topEnd = 18.dp,
        bottomStart = if (isFromUser) 18.dp else 4.dp,
        bottomEnd = if (isFromUser) 4.dp else 18.dp
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isFromUser) Arrangement.End else Arrangement.Start
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 290.dp)
                .clip(bubbleShape)
                .background(bubbleBg)
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (!isFromUser) {
                Text(
                    text = if (isFromBot) {
                        "Support Assistant"
                    } else {
                        message.senderName.ifBlank { "Admin Support" }
                    },
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = CHAT_BLUE
                )
            }

            if (imageBitmap != null) {
                Image(
                    bitmap = imageBitmap,
                    contentDescription = "Chat attachment",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp, max = 240.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onImageClick(imageBitmap) }
                )
            }

            if (message.text.isNotBlank()) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isFromUser) Color.White else Color(0xFF0F172A)
                )
            }

            Text(
                text = timeText,
                fontSize = 10.sp,
                color = if (isFromUser) Color.White.copy(alpha = 0.78f) else Color(0xFF64748B),
                modifier = Modifier.align(Alignment.End)
            )
        }
    }
}
