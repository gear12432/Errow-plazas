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
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.LevelGenerator
import com.example.game.MazeShape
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
    var extraLevelsLoaded by remember { mutableIntStateOf(0) }
    val baseShown = maxOf(24, ((highestUnlocked + 11) / 3) * 3)
    val totalShown = baseShown + extraLevelsLoaded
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
                        text = "Unlimited Levels",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                    Text(
                        text = "Current: Lvl $currentLevel • Unlocked: Lvl $highestUnlocked • ${LevelGenerator.totalArrowsForLevel(currentLevel)} arrows",
                        fontSize = 11.5.sp,
                        color = Color.White.copy(alpha = 0.90f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(levels, key = { it }) { lvl ->
                val isCompleted = "level_$lvl" in completedLevelIds
                val isCurrent = lvl == highestUnlocked && !isCompleted
                val isUnlocked = lvl <= highestUnlocked || isCompleted
                val arrowsRequired = remember(lvl) { LevelGenerator.totalArrowsForLevel(lvl) }
                val shapeName = remember(lvl) { MazeShape.forLevel(lvl).displayName }

                val bgBrush = when {
                    isCurrent -> Brush.linearGradient(listOf(HomeDesignTokens.PrimaryBlue, HomeDesignTokens.SecondaryBlue))
                    isCompleted -> Brush.linearGradient(listOf(HomeDesignTokens.LightGreenBg, Color.White))
                    isUnlocked -> Brush.linearGradient(listOf(Color(0xFFEFF6FF), Color.White))
                    else -> Brush.linearGradient(listOf(Color(0xFFE2E8F0), Color(0xFFF1F5F9)))
                }
                val borderColor = when {
                    isCurrent -> HomeDesignTokens.PrimaryBlue
                    isCompleted -> HomeDesignTokens.Green.copy(alpha = 0.50f)
                    isUnlocked -> HomeDesignTokens.PrimaryBlue.copy(alpha = 0.35f)
                    else -> Color(0xFFCBD5E1)
                }
                val textColor = when {
                    isCurrent -> Color.White
                    isCompleted || isUnlocked -> HomeDesignTokens.DarkNavy
                    else -> HomeDesignTokens.TextMuted
                }
                val subTextColor = when {
                    isCurrent -> Color.White.copy(alpha = 0.90f)
                    isCompleted || isUnlocked -> HomeDesignTokens.TextMuted
                    else -> Color(0xFF94A3B8)
                }

                Box(
                    modifier = Modifier
                        .aspectRatio(0.92f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(bgBrush)
                        .border(1.5.dp, borderColor, RoundedCornerShape(18.dp))
                        .clickable(enabled = isUnlocked) { onSelectLevel(lvl) }
                        .testTag("level_tile_$lvl")
                        .padding(8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = "LVL $lvl",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = textColor,
                                maxLines = 1
                            )
                            when {
                                isCurrent -> Icon(
                                    Icons.Rounded.PlayArrow,
                                    contentDescription = "Play current level $lvl",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                isCompleted -> Icon(
                                    Icons.Rounded.CheckCircle,
                                    contentDescription = "Completed level $lvl",
                                    tint = HomeDesignTokens.Green,
                                    modifier = Modifier.size(15.dp)
                                )
                                !isUnlocked -> Icon(
                                    Icons.Rounded.Lock,
                                    contentDescription = "Locked level $lvl",
                                    tint = HomeDesignTokens.TextMuted,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = shapeName,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = subTextColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "$arrowsRequired arrows",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isCurrent) Color(0xFFFFE066) else Color(0xFF0072F5).copy(alpha = if (isUnlocked) 1f else 0.55f),
                            maxLines = 1
                        )
                    }
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }, key = "load_more_levels") {
                Button(
                    onClick = { extraLevelsLoaded += 21 },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = HomeDesignTokens.PrimaryBlue),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, bottom = 14.dp)
                        .height(48.dp)
                        .testTag("levels_load_more_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Load More Levels (${totalShown + 1}–${totalShown + 21})",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
