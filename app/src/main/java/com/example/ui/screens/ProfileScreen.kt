package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.ErrowGameUiState
import com.example.game.PlayerAchievement
import com.example.ui.components.HomeDesignTokens
import com.example.ui.components.PlayerAvatarBadge
import com.example.ui.components.PlayerAvatarPresets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max

@Composable
fun ProfileScreen(
    uiState: ErrowGameUiState,
    onBack: () -> Unit,
    onUpdateProfile: (displayName: String, avatarPreset: String, avatarBase64: String) -> Unit,
    onToggleSound: () -> Unit,
    onToggleMusic: () -> Unit,
    onToggleVibration: () -> Unit,
    onResetGameProgress: () -> Unit,
    onOpenWallet: () -> Unit,
    onClearFeedback: () -> Unit,
    onSignOut: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showEditDialog by remember { mutableStateOf(false) }
    var showAvatarDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var showLogoutConfirm by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val encoded = withContext(Dispatchers.IO) { encodeCompressedAvatar(context, uri) }
            if (encoded != null) {
                onUpdateProfile(uiState.userDisplayName, PlayerAvatarPresets.DEFAULT, encoded)
                showAvatarDialog = false
            } else {
                Toast.makeText(
                    context,
                    "Could not process photo. Please choose a smaller image.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    LaunchedEffect(uiState.profileFeedback) {
        val msg = uiState.profileFeedback
        if (!msg.isNullOrBlank()) {
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            onClearFeedback()
        }
    }

    val blueAccent = Color(0xFF0072F5)
    val orangeAccent = Color(0xFFFF7A00)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFFEAF3FF), Color(0xFFF6F9FF), Color(0xFFF1F6FF))
                )
            )
    ) {
        // Top Header Bar
        Surface(
            color = blueAccent,
            shadowElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("profile_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }
                Text(
                    text = "Player Profile",
                    color = Color.White,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onOpenWallet,
                    modifier = Modifier.testTag("profile_wallet_shortcut")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountBalanceWallet,
                        contentDescription = "Open Wallet",
                        tint = Color(0xFFFFDF5D)
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. PROFILE HEADER CARD
                ProfileHeaderCard(
                    uiState = uiState,
                    blueAccent = blueAccent,
                    orangeAccent = orangeAccent,
                    onEditAvatar = { showAvatarDialog = true },
                    onEditProfile = { showEditDialog = true },
                    onCopyId = {
                        val safeId = uiState.userId.ifBlank { "LOCAL-PLAYER" }
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("Player ID", safeId))
                        Toast.makeText(context, "Player ID copied!", Toast.LENGTH_SHORT).show()
                    }
                )

                // 2. CURRENT LEVEL PROGRESS SECTION
                LevelProgressSectionCard(
                    uiState = uiState,
                    blueAccent = blueAccent,
                    orangeAccent = orangeAccent
                )

                // 3. 8 PLAYER STATISTIC CARDS (2-column grid)
                SectionHeading(title = "Player Statistics", accent = blueAccent)
                val statPairs = listOf(
                    ProfileStatItem("Current Level", "Level ${uiState.level}", Icons.Rounded.Star, blueAccent) to
                        ProfileStatItem("Levels Completed", uiState.totalLevelsCompleted.toString(), Icons.Rounded.CheckCircle, Color(0xFF10B981)),
                    ProfileStatItem("Arrows Completed", formatCompactInt(uiState.totalArrowsCompleted), Icons.Rounded.Navigation, orangeAccent) to
                        ProfileStatItem("Total Coins Earned", formatCompactInt(uiState.wallet.totalCoinsEarned), Icons.Rounded.AccountBalanceWallet, Color(0xFFEAB308)),
                    ProfileStatItem("Best Level", "Level ${uiState.bestLevel}", Icons.Rounded.WorkspacePremium, Color(0xFF7C3AED)) to
                        ProfileStatItem("Games Played", uiState.totalGamesPlayed.toString(), Icons.Rounded.SportsEsports, Color(0xFF0284C7)),
                    ProfileStatItem("Games Won", uiState.totalGamesWon.toString(), Icons.Rounded.EmojiEvents, Color(0xFFF97316)) to
                        ProfileStatItem("Total Play Time", formatPlayTime(uiState.totalPlayTimeSeconds), Icons.Rounded.Schedule, Color(0xFF0D9488))
                )
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    statPairs.forEach { (left, right) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StatCard(item = left, modifier = Modifier.weight(1f))
                            StatCard(item = right, modifier = Modifier.weight(1f))
                        }
                    }
                }

                // 4. ACHIEVEMENTS SECTION (8 Auto-unlocking achievements)
                val unlockedCount = uiState.achievements.count { it.isUnlocked }
                SectionHeading(
                    title = "Achievements ($unlockedCount/${uiState.achievements.size})",
                    accent = orangeAccent
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    uiState.achievements.forEach { achievement ->
                        AchievementCard(
                            achievement = achievement,
                            blueAccent = blueAccent,
                            orangeAccent = orangeAccent
                        )
                    }
                }

                // 5. PROFILE SETTINGS SECTION
                SectionHeading(title = "Profile Settings", accent = blueAccent)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White,
                    shadowElevation = 3.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Color(0xFFE2ECF8), RoundedCornerShape(18.dp))
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        ProfileActionRow(
                            icon = Icons.Rounded.Edit,
                            iconTint = blueAccent,
                            title = "Change Player Name",
                            subtitle = uiState.userDisplayName.ifBlank { "Player" },
                            testTag = "profile_change_name_row",
                            onClick = { showEditDialog = true }
                        )
                        RowDivider()
                        ProfileActionRow(
                            icon = Icons.Rounded.PhotoCamera,
                            iconTint = orangeAccent,
                            title = "Change Avatar",
                            subtitle = "Pick a preset badge or upload a photo",
                            testTag = "profile_change_avatar_row",
                            onClick = { showAvatarDialog = true }
                        )
                        RowDivider()
                        ProfileSwitchRow(
                            icon = if (uiState.soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                            iconTint = Color(0xFF10B981),
                            title = "Sound Effects",
                            subtitle = "Arrow tap, launch, and victory chimes",
                            checked = uiState.soundEnabled,
                            testTag = "profile_sound_switch",
                            onCheckedChange = { onToggleSound() }
                        )
                        RowDivider()
                        ProfileSwitchRow(
                            icon = if (uiState.musicEnabled) Icons.Rounded.MusicNote else Icons.Rounded.MusicOff,
                            iconTint = Color(0xFF6366F1),
                            title = "Background Music",
                            subtitle = "Calm ambient puzzle soundtrack",
                            checked = uiState.musicEnabled,
                            testTag = "profile_music_switch",
                            onCheckedChange = { onToggleMusic() }
                        )
                        RowDivider()
                        ProfileSwitchRow(
                            icon = Icons.Rounded.Vibration,
                            iconTint = Color(0xFFF59E0B),
                            title = "Vibration Feedback",
                            subtitle = "Tactile buzz on taps and errors",
                            checked = uiState.vibrationEnabled,
                            testTag = "profile_vibration_switch",
                            onCheckedChange = { onToggleVibration() }
                        )
                        RowDivider()
                        ProfileActionRow(
                            icon = Icons.Rounded.PrivacyTip,
                            iconTint = Color(0xFF0284C7),
                            title = "Privacy Policy",
                            subtitle = "How your player account and progress are stored",
                            testTag = "profile_privacy_row",
                            onClick = { showPrivacyDialog = true }
                        )
                        RowDivider()
                        ProfileActionRow(
                            icon = Icons.Rounded.Info,
                            iconTint = Color(0xFF64748B),
                            title = "About Game",
                            subtitle = "Version ${uiState.installedVersionName} • Unlimited Arrow Levels",
                            testTag = "profile_about_row",
                            onClick = { showAboutDialog = true }
                        )
                        RowDivider()
                        ProfileActionRow(
                            icon = Icons.Rounded.RestartAlt,
                            iconTint = Color(0xFFDC2626),
                            title = "Reset Game Progress",
                            subtitle = "Resets levels & stats only — coins stay safe",
                            titleColor = Color(0xFFDC2626),
                            testTag = "profile_reset_progress_row",
                            onClick = { showResetConfirm = true }
                        )
                    }
                }

                // 6. LOGOUT BUTTON
                Button(
                    onClick = { showLogoutConfirm = true },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFDC2626),
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("profile_logout_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = "Log out",
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Logout",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))
            }
        }
    }

    if (showEditDialog) {
        EditPlayerNameDialog(
            initialName = uiState.userDisplayName,
            isSaving = uiState.isSavingProfile,
            onDismiss = { showEditDialog = false },
            onSave = { newName ->
                onUpdateProfile(newName, uiState.avatarPreset, uiState.avatarBase64)
                showEditDialog = false
            }
        )
    }

    if (showAvatarDialog) {
        AvatarPickerDialog(
            selectedPreset = uiState.avatarPreset,
            hasCustomPhoto = uiState.avatarBase64.isNotBlank(),
            onDismiss = { showAvatarDialog = false },
            onSelectPreset = { presetId ->
                onUpdateProfile(uiState.userDisplayName, presetId, "")
                showAvatarDialog = false
            },
            onPickFromGallery = {
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            containerColor = Color.White,
            title = { Text("Privacy Policy", fontWeight = FontWeight.Bold, color = HomeDesignTokens.DarkNavy) },
            text = {
                Text(
                    "Errow Plaza stores your player display name, avatar preference, level progress, " +
                        "coin balance, achievements, and gameplay statistics securely under your authenticated " +
                        "account in Firebase Firestore and local device preferences. Custom avatar photos are " +
                        "selected using the zero-permission Android Photo Picker and compressed before saving. " +
                        "We never sell personal data or access your device gallery outside the photos you choose.",
                    color = Color(0xFF334155),
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = { showPrivacyDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = blueAccent)
                ) {
                    Text("Close")
                }
            }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            containerColor = Color.White,
            title = { Text("About Errow Plaza", fontWeight = FontWeight.Bold, color = HomeDesignTokens.DarkNavy) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "Errow Plaza Game — Arrow Escape Puzzle",
                        fontWeight = FontWeight.Bold,
                        color = blueAccent
                    )
                    Text(
                        "Version: ${uiState.installedVersionName} (Build ${uiState.installedVersionCode})",
                        fontSize = 13.sp,
                        color = Color(0xFF334155)
                    )
                    Text(
                        "Package: ${uiState.installedPackageName}",
                        fontSize = 12.sp,
                        color = HomeDesignTokens.TextMuted
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Features automatic unlimited arrow progression: Level 1 starts at 100 arrows " +
                            "and every next level adds +50 arrows inside one dynamic puzzle board.",
                        fontSize = 13.sp,
                        color = Color(0xFF334155),
                        lineHeight = 19.sp
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { showAboutDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = blueAccent)
                ) {
                    Text("Got It")
                }
            }
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            containerColor = Color.White,
            title = {
                Text(
                    "Reset Game Progress?",
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFDC2626)
                )
            },
            text = {
                Text(
                    "This resets your Current Level back to Level 1, completed levels, arrows completed, " +
                        "games played/won, play time, and unlocked achievements.\n\n" +
                        "Your Coin Wallet balance (${uiState.coins} Coins) and transaction history will NOT be reset.",
                    fontSize = 14.sp,
                    color = Color(0xFF334155),
                    lineHeight = 20.sp
                )
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("Cancel", color = HomeDesignTokens.DarkNavy)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetConfirm = false
                        onResetGameProgress()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                    modifier = Modifier.testTag("profile_reset_confirm_button")
                ) {
                    Text("Reset Progress")
                }
            }
        )
    }

    if (showLogoutConfirm) {
        AlertDialog(
            onDismissRequest = { showLogoutConfirm = false },
            containerColor = Color.White,
            title = {
                Text(
                    "Log Out?",
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFDC2626)
                )
            },
            text = {
                Text(
                    "Are you sure you want to log out of your Errow Plaza account? " +
                        "Your level progress, coins, and profile stats remain safely saved.",
                    fontSize = 14.sp,
                    color = Color(0xFF334155),
                    lineHeight = 20.sp
                )
            },
            dismissButton = {
                TextButton(onClick = { showLogoutConfirm = false }) {
                    Text("Cancel", color = HomeDesignTokens.DarkNavy)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutConfirm = false
                        onSignOut()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                    modifier = Modifier.testTag("profile_logout_confirm_button")
                ) {
                    Text("Logout")
                }
            }
        )
    }
}

@Composable
private fun ProfileHeaderCard(
    uiState: ErrowGameUiState,
    blueAccent: Color,
    orangeAccent: Color,
    onEditAvatar: () -> Unit,
    onEditProfile: () -> Unit,
    onCopyId: () -> Unit
) {
    val shortId = remember(uiState.userId) {
        val raw = uiState.userId.ifBlank { "LOCAL" }
        if (raw.length > 14) "${raw.take(8)}…${raw.takeLast(4)}" else raw
    }
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color.White,
        shadowElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color(0xFFDCE8FA), RoundedCornerShape(22.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(contentAlignment = Alignment.BottomEnd) {
                PlayerAvatarBadge(
                    avatarPreset = uiState.avatarPreset,
                    avatarBase64 = uiState.avatarBase64,
                    photoUrl = uiState.userPhotoUrl,
                    displayName = uiState.userDisplayName,
                    size = 92.dp,
                    borderColor = blueAccent.copy(alpha = 0.35f),
                    borderWidth = 3.dp
                )
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(orangeAccent)
                        .border(2.dp, Color.White, CircleShape)
                        .clickable(onClick = onEditAvatar)
                        .testTag("profile_edit_avatar_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoCamera,
                        contentDescription = "Edit profile picture",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            Text(
                text = uiState.userDisplayName.ifBlank { "Player" },
                fontSize = 21.sp,
                fontWeight = FontWeight.ExtraBold,
                color = HomeDesignTokens.DarkNavy,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(4.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Level badge
                Surface(
                    shape = CircleShape,
                    color = blueAccent.copy(alpha = 0.12f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = orangeAccent,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Level ${uiState.level}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = blueAccent
                        )
                    }
                }
                // Copyable Player ID pill
                Surface(
                    shape = CircleShape,
                    color = Color(0xFFF1F5F9),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable(onClick = onCopyId)
                        .testTag("profile_copy_id_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "ID: $shortId",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF475569)
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Copy Player ID",
                            tint = blueAccent,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            OutlinedButton(
                onClick = onEditProfile,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("profile_edit_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = null,
                    tint = blueAccent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Edit Profile",
                    fontWeight = FontWeight.Bold,
                    color = blueAccent
                )
            }
        }
    }
}

@Composable
private fun LevelProgressSectionCard(
    uiState: ErrowGameUiState,
    blueAccent: Color,
    orangeAccent: Color
) {
    val target = uiState.currentLevelArrowTarget
    val completed = uiState.totalClearedInLevel.coerceIn(0, target)
    val remaining = uiState.remainingArrowsInLevel
    val progress = uiState.currentLevelProgressFraction

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        shadowElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color(0xFFDCE8FA), RoundedCornerShape(18.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Level ${uiState.level} Progress",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = HomeDesignTokens.DarkNavy
                )
                Text(
                    text = "${(progress * 100).toInt()}%",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = orangeAccent
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFFE5EEF9))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.coerceAtLeast(0.02f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(blueAccent, orangeAccent)
                            )
                        )
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MiniProgressMetric(label = "Target", value = "$target")
                MiniProgressMetric(label = "Completed", value = "$completed")
                MiniProgressMetric(label = "Remaining", value = "$remaining")
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFF3F8FF))
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "Next: Level ${uiState.level + 1} requires ${uiState.nextLevelArrowTarget} arrows (+50 per level)",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = blueAccent
                )
            }
        }
    }
}

@Composable
private fun MiniProgressMetric(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            fontSize = 15.sp,
            fontWeight = FontWeight.ExtraBold,
            color = HomeDesignTokens.DarkNavy
        )
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = HomeDesignTokens.TextMuted
        )
    }
}

private data class ProfileStatItem(
    val label: String,
    val value: String,
    val icon: ImageVector,
    val tint: Color
)

@Composable
private fun StatCard(item: ProfileStatItem, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        shadowElevation = 2.dp,
        modifier = modifier
            .border(1.dp, Color(0xFFE3ECF8), RoundedCornerShape(16.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(item.tint.copy(alpha = 0.13f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = null,
                    tint = item.tint,
                    modifier = Modifier.size(21.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.value,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = HomeDesignTokens.DarkNavy,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.label,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = HomeDesignTokens.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun AchievementCard(
    achievement: PlayerAchievement,
    blueAccent: Color,
    orangeAccent: Color
) {
    val bgColor = if (achievement.isUnlocked) Color(0xFFFFFBF0) else Color.White
    val borderColor = if (achievement.isUnlocked) orangeAccent.copy(alpha = 0.45f) else Color(0xFFE3ECF8)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, borderColor, RoundedCornerShape(16.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(
                        if (achievement.isUnlocked) orangeAccent.copy(alpha = 0.16f)
                        else Color(0xFFF1F5F9)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (achievement.isUnlocked) Icons.Rounded.EmojiEvents else Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = if (achievement.isUnlocked) orangeAccent else Color(0xFF94A3B8),
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = achievement.title,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = HomeDesignTokens.DarkNavy,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (achievement.isUnlocked) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Unlocked",
                            tint = Color(0xFF10B981),
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Text(
                            text = "${achievement.currentValue}/${achievement.targetValue}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = blueAccent
                        )
                    }
                }
                Text(
                    text = achievement.description,
                    fontSize = 11.5.sp,
                    color = HomeDesignTokens.TextMuted,
                    maxLines = 2
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFFE5EEF9))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(achievement.progressFraction.coerceAtLeast(if (achievement.isUnlocked) 1f else 0f))
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(50))
                            .background(if (achievement.isUnlocked) Color(0xFF10B981) else blueAccent)
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionHeading(title: String, accent: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(18.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(accent)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = title,
            fontSize = 16.sp,
            fontWeight = FontWeight.ExtraBold,
            color = HomeDesignTokens.DarkNavy
        )
    }
}

@Composable
private fun ProfileActionRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    titleColor: Color = HomeDesignTokens.DarkNavy,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(testTag)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(iconTint.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = titleColor)
            Text(text = subtitle, fontSize = 11.5.sp, color = HomeDesignTokens.TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun ProfileSwitchRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(iconTint.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = HomeDesignTokens.DarkNavy)
            Text(text = subtitle, fontSize = 11.5.sp, color = HomeDesignTokens.TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Color(0xFF0072F5)
            )
        )
    }
}

@Composable
private fun RowDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .height(1.dp)
            .background(Color(0xFFEDF2F8))
    )
}

@Composable
private fun EditPlayerNameDialog(
    initialName: String,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var draftName by remember(initialName) { mutableStateOf(initialName) }
    val trimmed = draftName.trim()
    val valid = trimmed.length >= 2

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = { Text("Edit Player Name", fontWeight = FontWeight.Bold, color = HomeDesignTokens.DarkNavy) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = draftName,
                    onValueChange = { if (it.length <= 40) draftName = it },
                    label = { Text("Display Name") },
                    singleLine = true,
                    isError = draftName.isNotEmpty() && !valid,
                    supportingText = {
                        if (draftName.isNotEmpty() && !valid) {
                            Text("Enter at least 2 characters")
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_name_input")
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = HomeDesignTokens.DarkNavy)
            }
        },
        confirmButton = {
            Button(
                onClick = { if (valid) onSave(trimmed) },
                enabled = valid && !isSaving,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0072F5)),
                modifier = Modifier.testTag("profile_name_save_button")
            ) {
                Text("Save")
            }
        }
    )
}

@Composable
private fun AvatarPickerDialog(
    selectedPreset: String,
    hasCustomPhoto: Boolean,
    onDismiss: () -> Unit,
    onSelectPreset: (String) -> Unit,
    onPickFromGallery: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = { Text("Choose Avatar", fontWeight = FontWeight.Bold, color = HomeDesignTokens.DarkNavy) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = onPickFromGallery,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF7A00)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_pick_photo_button")
                ) {
                    Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Upload Photo from Device")
                }

                Text(
                    text = "Or pick a player badge:",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = HomeDesignTokens.TextMuted
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PlayerAvatarPresets.all.chunked(4).forEach { rowPresets ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            rowPresets.forEach { option ->
                                val isSelected = !hasCustomPhoto &&
                                    selectedPreset.equals(option.id, ignoreCase = true)
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onSelectPreset(option.id) }
                                        .padding(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.linearGradient(listOf(option.startColor, option.endColor))
                                            )
                                            .border(
                                                width = if (isSelected) 3.dp else 1.dp,
                                                color = if (isSelected) Color(0xFF0072F5) else Color.White,
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = option.icon,
                                            contentDescription = option.label,
                                            tint = Color.White,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = option.label,
                                        fontSize = 10.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = HomeDesignTokens.DarkNavy
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = Color(0xFF0072F5))
            }
        }
    )
}

private fun formatCompactInt(value: Int): String = when {
    value >= 1_000_000 -> String.format("%.1fM", value / 1_000_000f)
    value >= 10_000 -> String.format("%.1fK", value / 1_000f)
    else -> value.toString()
}

private fun formatPlayTime(totalSeconds: Long): String {
    val safe = totalSeconds.coerceAtLeast(0L)
    val hours = safe / 3600L
    val minutes = (safe % 3600L) / 60L
    val seconds = safe % 60L
    return when {
        hours > 0 -> "${hours}h ${minutes}m"
        minutes > 0 -> "${minutes}m ${seconds}s"
        else -> "${seconds}s"
    }
}

private fun encodeCompressedAvatar(context: Context, uri: Uri): String? = runCatching {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    val maxOrig = max(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
    var sampleSize = 1
    while (maxOrig / sampleSize > 320) sampleSize *= 2

    val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
    val raw = context.contentResolver.openInputStream(uri)?.use {
        BitmapFactory.decodeStream(it, null, decodeOpts)
    } ?: return null

    val scale = (160f / max(raw.width, raw.height).coerceAtLeast(1)).coerceAtMost(1f)
    val resized = if (scale < 1f) {
        Bitmap.createScaledBitmap(
            raw,
            (raw.width * scale).toInt().coerceAtLeast(1),
            (raw.height * scale).toInt().coerceAtLeast(1),
            true
        )
    } else raw

    val out = ByteArrayOutputStream()
    var quality = 70
    var bytes: ByteArray
    do {
        out.reset()
        resized.compress(Bitmap.CompressFormat.JPEG, quality, out)
        bytes = out.toByteArray()
        quality -= 12
    } while (Base64.encodeToString(bytes, Base64.NO_WRAP).length > 38_000 && quality >= 22)

    val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
    if (b64.length <= 42_000) b64 else null
}.getOrNull()
