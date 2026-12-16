package com.gkerrowplazaadmin.plaza.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.gkerrowplazaadmin.plaza.data.AdminChatImageUtils
import com.gkerrowplazaadmin.plaza.data.AdminSupportMessageRecord
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

private val ADMIN_BUBBLE_BLUE = Color(0xFF0E74E7)

@Composable
fun AdminChatDetailScreen(
    userName: String,
    userEmail: String,
    messages: List<AdminSupportMessageRecord>,
    isSending: Boolean,
    onSendMessage: (text: String, imageBase64: String) -> Unit,
    onShowError: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val timeFormat = remember { SimpleDateFormat("MMM d • h:mm a", Locale.getDefault()) }

    var textInput by remember { mutableStateOf("") }
    var pendingImageBase64 by remember { mutableStateOf("") }
    var pendingImagePreview by remember { mutableStateOf<ImageBitmap?>(null) }
    var isEncodingPhoto by remember { mutableStateOf(false) }
    var fullScreenBitmap by remember { mutableStateOf<ImageBitmap?>(null) }

    // Zero-permission Android Photo Picker (Play Policy compliant)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isEncodingPhoto = true
                val encoded = AdminChatImageUtils.encodeUriToBase64(context, uri)
                if (encoded != null) {
                    pendingImageBase64 = encoded
                    pendingImagePreview = AdminChatImageUtils.decodeBase64ToImageBitmap(encoded)
                } else {
                    onShowError("Could not process that image. Please try another photo.")
                }
                isEncodingPhoto = false
            }
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFF1F5F9))
            .imePadding()
    ) {
        // User identity strip
        if (userEmail.isNotBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFEFF6FF))
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Chatting with $userName ($userEmail)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF1E3A8A)
                )
            }
        }

        // Messages list
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (messages.isEmpty()) {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFDBEAFE)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Forum,
                            contentDescription = null,
                            tint = ADMIN_BUBBLE_BLUE,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "No messages yet",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF0F172A)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Send a text message or image to $userName below.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF64748B),
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(messages, key = { it.id }) { msg ->
                        AdminChatBubble(
                            message = msg,
                            timeLabel = msg.createdAt?.toDate()?.let { timeFormat.format(it) } ?: "Sending...",
                            onImageClick = { bmp -> fullScreenBitmap = bmp },
                            onCopyMessage = { copiedText ->
                                copyTextToClipboard(context, "Received Message", copiedText)
                                onShowError("Message copied!")
                            }
                        )
                    }
                }
            }
        }

        // Pending image attachment preview
        if (pendingImagePreview != null || isEncodingPhoto) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isEncodingPhoto) {
                    CircularProgressIndicator(
                        color = ADMIN_BUBBLE_BLUE,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Preparing photo...",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF475569)
                    )
                } else if (pendingImagePreview != null) {
                    Box {
                        Image(
                            bitmap = pendingImagePreview!!,
                            contentDescription = "Selected photo attachment",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(68.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.5.dp, ADMIN_BUBBLE_BLUE, RoundedCornerShape(12.dp))
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(2.dp)
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFDC2626))
                                .clickable {
                                    pendingImageBase64 = ""
                                    pendingImagePreview = null
                                }
                                .testTag("admin_chat_remove_photo_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Remove photo",
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Image attached — ready to send",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF0F172A)
                    )
                }
            }
        }

        // Composer Bar
        Surface(
            color = Color.White,
            shadowElevation = 6.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                IconButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    enabled = !isSending && !isEncodingPhoto,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("admin_chat_attach_image_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddPhotoAlternate,
                        contentDescription = "Send image",
                        tint = ADMIN_BUBBLE_BLUE,
                        modifier = Modifier.size(26.dp)
                    )
                }

                Spacer(Modifier.width(4.dp))

                OutlinedTextField(
                    value = textInput,
                    onValueChange = { textInput = it.take(1000) },
                    placeholder = { Text("Reply to $userName...", fontSize = 14.sp) },
                    maxLines = 4,
                    shape = RoundedCornerShape(22.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ADMIN_BUBBLE_BLUE,
                        unfocusedBorderColor = Color(0xFFCBD5E1),
                        focusedContainerColor = Color(0xFFF8FAFC),
                        unfocusedContainerColor = Color(0xFFF8FAFC)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_chat_message_input")
                )

                Spacer(Modifier.width(8.dp))

                val canSend = !isSending && !isEncodingPhoto &&
                    (textInput.isNotBlank() || pendingImageBase64.isNotBlank())

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (canSend) ADMIN_BUBBLE_BLUE else Color(0xFFCBD5E1))
                        .clickable(enabled = canSend) {
                            val msgText = textInput.trim()
                            val img = pendingImageBase64
                            textInput = ""
                            pendingImageBase64 = ""
                            pendingImagePreview = null
                            onSendMessage(msgText, img)
                        }
                        .testTag("admin_chat_send_button"),
                    contentAlignment = Alignment.Center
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
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }

    fullScreenBitmap?.let { bmp ->
        AdminZoomableImageDialog(
            bitmap = bmp,
            onDismiss = { fullScreenBitmap = null }
        )
    }
}

@Composable
private fun AdminZoomableImageDialog(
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
                    // Smooth pinch zoom-in / zoom-out AND smooth swipe/pan in all directions
                    detectTransformGestures { _, pan, zoom, _ ->
                        val newScale = (scaleAnim.value * zoom).coerceIn(0.85f, 5f)
                        val maxX = ((containerSize.width * (newScale - 1f).coerceAtLeast(0f)) / 2f)
                            .coerceAtLeast(containerSize.width * 0.35f)
                        val maxY = ((containerSize.height * (newScale - 1f).coerceAtLeast(0f)) / 2f)
                            .coerceAtLeast(containerSize.height * 0.35f)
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
                }
                .testTag("admin_chat_zoomable_image_viewer"),
            contentAlignment = Alignment.Center
        ) {
            Image(
                bitmap = bitmap,
                contentDescription = "Full-screen zoomable chat photo",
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

            // Top overlay controls: zoom percentage + Reset + Close
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 42.dp, end = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.2f))
                        .clickable {
                            scope.launch {
                                val spec = spring<Float>(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                                launch { scaleAnim.animateTo(1f, spec) }
                                launch { offsetXAnim.animateTo(0f, spec) }
                                launch { offsetYAnim.animateTo(0f, spec) }
                            }
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "${(scaleAnim.value * 100).toInt()}% • Reset",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.22f))
                        .testTag("admin_chat_close_image_preview")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close preview",
                        tint = Color.White
                    )
                }
            }

            // Bottom subtle hint pill
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 28.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f))
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "Pinch to zoom in/out • Drag to swipe • Double-tap to zoom",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AdminChatBubble(
    message: AdminSupportMessageRecord,
    timeLabel: String,
    onImageClick: (ImageBitmap) -> Unit,
    onCopyMessage: (String) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val isAdmin = message.senderRole == "ADMIN"
    val isBot = message.senderRole == "BOT"
    val decodedBitmap = remember(message.imageBase64) {
        if (message.imageBase64.isNotBlank()) {
            AdminChatImageUtils.decodeBase64ToImageBitmap(message.imageBase64)
        } else {
            null
        }
    }

    val bubbleShape = RoundedCornerShape(
        topStart = 18.dp,
        topEnd = 18.dp,
        bottomStart = if (isAdmin) 18.dp else 4.dp,
        bottomEnd = if (isAdmin) 4.dp else 18.dp
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isAdmin) Alignment.End else Alignment.Start
    ) {
        Text(
            text = when {
                isAdmin -> "You (Admin)"
                isBot -> "Auto-Reply Assistant"
                else -> message.senderName.ifBlank { "Player" }
            },
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = if (isBot) Color(0xFF0E74E7) else Color(0xFF64748B),
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )

        val bubbleBg = if (isAdmin) ADMIN_BUBBLE_BLUE else Color.White

        Column(
            modifier = Modifier
                .widthIn(max = 290.dp)
                .clip(bubbleShape)
                .background(bubbleBg)
                .then(
                    if (!isAdmin && message.text.isNotBlank()) {
                        Modifier.combinedClickable(
                            onClick = {},
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onCopyMessage(message.text)
                            }
                        )
                    } else {
                        Modifier
                    }
                )
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (decodedBitmap != null) {
                Image(
                    bitmap = decodedBitmap,
                    contentDescription = "Chat image attachment",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp, max = 220.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onImageClick(decodedBitmap) }
                )
            }

            if (message.text.isNotBlank()) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isAdmin) Color.White else Color(0xFF0F172A)
                )
            }

            Text(
                text = timeLabel,
                fontSize = 10.sp,
                color = if (isAdmin) Color.White.copy(alpha = 0.78f) else Color(0xFF94A3B8),
                modifier = Modifier.align(Alignment.End)
            )
        }
    }
}
