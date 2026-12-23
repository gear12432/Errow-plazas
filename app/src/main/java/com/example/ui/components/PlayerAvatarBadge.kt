package com.example.ui.components

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

data class AvatarPresetOption(
    val id: String,
    val label: String,
    val startColor: Color,
    val endColor: Color,
    val icon: ImageVector
)

object PlayerAvatarPresets {
    const val DEFAULT = "DEFAULT"
    const val CROWN = "CROWN"
    const val STAR = "STAR"
    const val FLAME = "FLAME"
    const val ROCKET = "ROCKET"
    const val TROPHY = "TROPHY"
    const val SHIELD = "SHIELD"
    const val DIAMOND = "DIAMOND"

    val all: List<AvatarPresetOption> = listOf(
        AvatarPresetOption(DEFAULT, "Photo", Color(0xFF0077FF), Color(0xFF00C2FF), Icons.Rounded.AutoAwesome),
        AvatarPresetOption(CROWN, "Crown", Color(0xFFFF9800), Color(0xFFFFD54F), Icons.Rounded.WorkspacePremium),
        AvatarPresetOption(STAR, "Star", Color(0xFF0061F2), Color(0xFF38BDF8), Icons.Rounded.Star),
        AvatarPresetOption(FLAME, "Flame", Color(0xFFFF512F), Color(0xFFF09819), Icons.Rounded.LocalFireDepartment),
        AvatarPresetOption(ROCKET, "Rocket", Color(0xFF6366F1), Color(0xFFEC4899), Icons.Rounded.RocketLaunch),
        AvatarPresetOption(TROPHY, "Trophy", Color(0xFFEAB308), Color(0xFFF97316), Icons.Rounded.EmojiEvents),
        AvatarPresetOption(SHIELD, "Shield", Color(0xFF0D9488), Color(0xFF2DD4BF), Icons.Rounded.Shield),
        AvatarPresetOption(DIAMOND, "Diamond", Color(0xFF7C3AED), Color(0xFFA855F7), Icons.Rounded.Diamond)
    )

    fun find(id: String): AvatarPresetOption? = all.firstOrNull { it.id.equals(id.trim(), ignoreCase = true) }
}

@Composable
fun PlayerAvatarBadge(
    avatarPreset: String,
    avatarBase64: String,
    photoUrl: String,
    displayName: String,
    size: Dp,
    borderColor: Color = Color(0xFFB3DCFF),
    borderWidth: Dp = 2.dp,
    modifier: Modifier = Modifier
) {
    val decodedBitmap: ImageBitmap? = remember(avatarBase64) {
        val clean = avatarBase64.trim()
        if (clean.isEmpty()) return@remember null
        runCatching {
            val bytes = Base64.decode(clean, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
        }.getOrNull()
    }

    val preset = PlayerAvatarPresets.find(avatarPreset)
    val showPresetIcon = preset != null && preset.id != PlayerAvatarPresets.DEFAULT

    when {
        decodedBitmap != null -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(CircleShape)
                    .border(borderWidth, borderColor, CircleShape)
                    .background(Color(0xFFEAF3FF)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    bitmap = decodedBitmap,
                    contentDescription = displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        showPresetIcon && preset != null -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(preset.startColor, preset.endColor)
                        )
                    )
                    .border(borderWidth, borderColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = preset.icon,
                    contentDescription = preset.label,
                    tint = Color.White,
                    modifier = Modifier.size(size * 0.54f)
                )
            }
        }
        else -> {
            RemoteAvatarImage(
                photoUrl = photoUrl,
                displayName = displayName,
                size = size,
                borderColor = borderColor,
                modifier = modifier
            )
        }
    }
}
