package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.HomeDesignTokens

@Composable
fun LevelsScreen(
    currentLevel: Int,
    bestLevel: Int,
    completedLevelIds: Set<String>,
    onSelectLevel: (Int) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val highestUnlocked = bestLevel.coerceAtLeast(currentLevel).coerceAtLeast(1)
    val totalShown = maxOf(24, ((highestUnlocked + 11) / 4) * 4)
    val levels = remember(totalShown) { (1..totalShown).toList() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(HomeDesignTokens.LightBackground)
            .navigationBarsPadding()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(HomeDesignTokens.PrimaryBlue, HomeDesignTokens.SecondaryBlue)
                    )
                )
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("levels_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.SportsEsports,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Game Levels",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                    Text(
                        text = "Current: Level $currentLevel • Best: Level $highestUnlocked",
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.88f)
                    )
                }
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(levels, key = { it }) { lvl ->
                val isCompleted = "level_$lvl" in completedLevelIds || lvl < highestUnlocked
                val isCurrent = lvl == highestUnlocked
                val isUnlocked = lvl <= highestUnlocked

                val bgBrush = when {
                    isCurrent -> Brush.linearGradient(listOf(HomeDesignTokens.PrimaryBlue, HomeDesignTokens.SecondaryBlue))
                    isCompleted -> Brush.linearGradient(listOf(HomeDesignTokens.LightGreenBg, Color.White))
                    else -> Brush.linearGradient(listOf(Color(0xFFE2E8F0), Color(0xFFF1F5F9)))
                }
                val borderColor = when {
                    isCurrent -> HomeDesignTokens.PrimaryBlue
                    isCompleted -> HomeDesignTokens.Green.copy(alpha = 0.45f)
                    else -> Color(0xFFCBD5E1)
                }
                val textColor = when {
                    isCurrent -> Color.White
                    isCompleted -> HomeDesignTokens.DarkNavy
                    else -> HomeDesignTokens.TextMuted
                }

                Box(
                    modifier = Modifier
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(bgBrush)
                        .border(1.5.dp, borderColor, RoundedCornerShape(18.dp))
                        .clickable(enabled = isUnlocked) { onSelectLevel(lvl) }
                        .testTag("level_tile_$lvl"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = lvl.toString(),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = textColor
                        )
                        Spacer(Modifier.height(2.dp))
                        when {
                            isCurrent -> Icon(
                                Icons.Rounded.PlayArrow,
                                contentDescription = "Play current level $lvl",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            isCompleted -> Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = "Completed level $lvl",
                                tint = HomeDesignTokens.Green,
                                modifier = Modifier.size(16.dp)
                            )
                            else -> Icon(
                                Icons.Rounded.Lock,
                                contentDescription = "Locked level $lvl",
                                tint = HomeDesignTokens.TextMuted,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
