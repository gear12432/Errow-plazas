package com.example.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

object HomeDesignTokens {
    val PrimaryBlue = Color(0xFF087BFF)
    val SecondaryBlue = Color(0xFF00B7F5)
    val DarkNavy = Color(0xFF102B62)
    val PureWhite = Color(0xFFFFFFFF)
    val LightBackground = Color(0xFFF3F8FF)
    val CardBorder = Color(0xFFE1ECFC)
    val TextMuted = Color(0xFF64748B)
    val Green = Color(0xFF16B86A)
    val GreenDark = Color(0xFF0D9252)
    val LightGreenBg = Color(0xFFE9FBF2)
    val LightGreenBorder = Color(0xFFA7EBC8)
    val Gold = Color(0xFFFFB900)
    val Orange = Color(0xFFFF7A18)
    val OrangeDark = Color(0xFFEA580C)
    val Purple = Color(0xFF8B35E8)
    val PurpleDark = Color(0xFF6D28D9)
    val Pink = Color(0xFFF43F85)
    val PinkDark = Color(0xFFDB2777)
    val BannerIndigo = Color(0xFF1E3A8A)
    val BannerPurple = Color(0xFF5B21B6)
    val DangerRed = Color(0xFFEF4444)
}

@Composable
fun RemoteAvatarImage(
    photoUrl: String,
    displayName: String,
    size: Dp,
    borderColor: Color = HomeDesignTokens.PrimaryBlue.copy(alpha = 0.25f),
    modifier: Modifier = Modifier
) {
    var loadedBitmap by remember(photoUrl) { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(photoUrl) {
        val clean = photoUrl.trim()
        if (clean.startsWith("https://", ignoreCase = true)) {
            loadedBitmap = withContext(Dispatchers.IO) {
                runCatching {
                    val conn = (URL(clean).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 4000
                        readTimeout = 4000
                        instanceFollowRedirects = true
                    }
                    try {
                        if (conn.responseCode in 200..299) {
                            conn.inputStream.use { stream ->
                                BitmapFactory.decodeStream(stream)?.asImageBitmap()
                            }
                        } else null
                    } finally {
                        conn.disconnect()
                    }
                }.getOrNull()
            }
        } else {
            loadedBitmap = null
        }
    }

    val initials = remember(displayName) {
        displayName.trim()
            .split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .mapNotNull { it.firstOrNull()?.uppercaseChar() }
            .joinToString("")
            .ifBlank { "P" }
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(HomeDesignTokens.PrimaryBlue, HomeDesignTokens.SecondaryBlue)
                )
            )
            .border(2.dp, borderColor, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        val bmp = loadedBitmap
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = initials,
                color = Color.White,
                fontSize = (size.value * 0.36f).sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

enum class HomeNavTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    HOME("Home", Icons.Rounded.Home, Icons.Rounded.Home, "bottom_nav_home"),
    GAME("Game", Icons.Rounded.SportsEsports, Icons.Rounded.SportsEsports, "bottom_nav_game"),
    WALLET("Wallet", Icons.Rounded.AccountBalanceWallet, Icons.Rounded.AccountBalanceWallet, "bottom_nav_wallet"),
    REPORT("Report", Icons.Rounded.Assessment, Icons.Rounded.Assessment, "bottom_nav_report"),
    SETTING("Setting", Icons.Rounded.Settings, Icons.Rounded.Settings, "bottom_nav_setting")
}

@Composable
fun PlazaBottomNavBar(
    selectedTab: HomeNavTab,
    onSelectTab: (HomeNavTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(16.dp, RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp), spotColor = HomeDesignTokens.DarkNavy.copy(alpha = 0.14f)),
        color = HomeDesignTokens.PureWhite,
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color(0xFFE4ECF7))
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                HomeNavTab.entries.forEach { tab ->
                    val isSelected = tab == selectedTab
                    val iconTint = if (isSelected) HomeDesignTokens.PrimaryBlue else Color(0xFF6B7C93)
                    val textTint = if (isSelected) HomeDesignTokens.PrimaryBlue else Color(0xFF334155)
                    val interaction = remember { MutableInteractionSource() }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(
                                interactionSource = interaction,
                                indication = ripple(bounded = true, color = HomeDesignTokens.PrimaryBlue.copy(alpha = 0.14f)),
                                onClick = { onSelectTab(tab) }
                            )
                            .padding(vertical = 4.dp)
                            .testTag(tab.testTag),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = tab.label,
                            tint = iconTint,
                            modifier = Modifier.size(25.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = tab.label,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                            color = textTint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
