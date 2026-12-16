package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ads.FixedSizeAdMobBanner
import com.example.firebase.AdMobConfigDoc
import com.example.firebase.ReferralClaimDoc
import com.example.ui.components.AnimatedGoldenCoin
import com.example.ui.theme.LocalPlazaPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val REF_GOLD_START = Color(0xFFFFF8E1)
private val REF_GOLD_END = Color(0xFFFFE082)
private val REF_GOLD_RIM = Color(0xFFF59E0B)
private val REF_GOLD_TEXT = Color(0xFFB45309)
private val REF_BLUE = Color(0xFF0E74E7)
private val REF_GREEN = Color(0xFF16A34A)
private val REF_GREEN_BG = Color(0xFFDCFCE7)
private val REF_RED = Color(0xFFDC2626)
private val REF_RED_BG = Color(0xFFFEE2E2)

@Composable
fun ReferEarnScreen(
    appName: String,
    referralBonusCoins: Int,
    referralShareUrl: String,
    referralCode: String,
    referredByCode: String,
    referralCount: Int,
    referralEarningsCoins: Int,
    referredFriends: List<ReferralClaimDoc>,
    isApplying: Boolean,
    feedbackMessage: String?,
    feedbackIsError: Boolean,
    adMobConfig: AdMobConfigDoc,
    onApplyReferralCode: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val palette = LocalPlazaPalette.current
    var enteredCode by rememberSaveable { mutableStateOf("") }
    val dateFormatter = remember { SimpleDateFormat("MMM d, yyyy", Locale.getDefault()) }
    val cleanShareUrl = referralShareUrl.trim()

    val copyCode: () -> Unit = {
        if (referralCode.isNotBlank()) {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("Referral Code", referralCode))
            Toast.makeText(context, "Referral code copied: $referralCode", Toast.LENGTH_SHORT).show()
        }
    }

    val shareCode: () -> Unit = {
        if (referralCode.isNotBlank() || cleanShareUrl.isNotBlank()) {
            val shareText = buildString {
                append("Play $appName & earn real coins!")
                if (referralCode.isNotBlank()) {
                    append(" Use my referral code $referralCode to get +$referralBonusCoins Bonus Coins instantly!")
                }
                if (cleanShareUrl.isNotBlank()) {
                    append("\nDownload here: $cleanShareUrl")
                }
            }
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "Join $appName & Get +$referralBonusCoins Bonus Coins")
                putExtra(Intent.EXTRA_TEXT, shareText)
            }
            runCatching {
                context.startActivity(Intent.createChooser(sendIntent, "Share Referral Link"))
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bgSubtle)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter)
        ) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(palette.surfaceCard)
                        .border(1.dp, palette.pillBorder, CircleShape)
                        .testTag("referral_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = palette.onBackground
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.CardGiftcard,
                        contentDescription = null,
                        tint = REF_GOLD_RIM,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Refer & Earn",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.onBackground
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Hero Bonus Card
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(10.dp, RoundedCornerShape(26.dp), spotColor = REF_GOLD_RIM.copy(alpha = 0.28f))
                            .clip(RoundedCornerShape(26.dp))
                            .background(Brush.linearGradient(colors = listOf(REF_GOLD_START, REF_GOLD_END)))
                            .border(2.dp, REF_GOLD_RIM, RoundedCornerShape(26.dp))
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        AnimatedGoldenCoin(size = 52.dp)
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Invite Friends & Earn",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = REF_GOLD_TEXT
                        )
                        Text(
                            text = "+$referralBonusCoins Coins Per Referral",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF1E293B),
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Share your unique referral code with friends. When they apply your code, BOTH you and your friend instantly receive $referralBonusCoins Bonus Coins!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF475569),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                // My Referral Code Card
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(palette.surfaceCard)
                            .border(1.2.dp, palette.pillBorder, RoundedCornerShape(22.dp))
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "YOUR REFERRAL CODE",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.onSurfaceMuted
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0xFFF8FAFC))
                                .border(1.5.dp, REF_BLUE.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                                .padding(vertical = 14.dp, horizontal = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = referralCode.ifBlank { "Generating..." },
                                style = MaterialTheme.typography.headlineMedium.copy(letterSpacing = 3.sp),
                                fontWeight = FontWeight.ExtraBold,
                                color = REF_BLUE,
                                modifier = Modifier.testTag("referral_my_code_text")
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = copyCode,
                                enabled = referralCode.isNotBlank(),
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("referral_copy_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "Copy Code",
                                    modifier = Modifier.size(18.dp),
                                    tint = REF_BLUE
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Copy Code", fontWeight = FontWeight.Bold, color = REF_BLUE)
                            }

                            Button(
                                onClick = shareCode,
                                enabled = referralCode.isNotBlank() || cleanShareUrl.isNotBlank(),
                                shape = RoundedCornerShape(18.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = REF_BLUE,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("referral_share_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = "Share Code",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Share", fontWeight = FontWeight.ExtraBold)
                            }
                        }

                        if (cleanShareUrl.isNotBlank()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(REF_BLUE.copy(alpha = 0.08f))
                                    .border(1.dp, REF_BLUE.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
                                    .clickable(onClick = shareCode)
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .testTag("referral_share_url_row"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Link,
                                        contentDescription = null,
                                        tint = REF_BLUE,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = cleanShareUrl,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = REF_BLUE,
                                        maxLines = 1
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = "Share Link",
                                    tint = REF_BLUE,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                // Stats Strip
                item {
                    val effectiveCount = maxOf(referralCount, referredFriends.size)
                    val summedClaims = referredFriends.sumOf { it.rewardCoins.toInt() }
                    val effectiveCoins = maxOf(referralEarningsCoins, summedClaims)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(18.dp))
                                .background(palette.surfaceCard)
                                .border(1.dp, palette.pillBorder, RoundedCornerShape(18.dp))
                                .padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Groups,
                                contentDescription = null,
                                tint = REF_BLUE,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = effectiveCount.toString(),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = palette.onBackground
                            )
                            Text(
                                text = "Friends Referred",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.onSurfaceMuted
                            )
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(18.dp))
                                .background(palette.surfaceCard)
                                .border(1.dp, palette.pillBorder, RoundedCornerShape(18.dp))
                                .padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MonetizationOn,
                                contentDescription = null,
                                tint = REF_GREEN,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "+$effectiveCoins",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = REF_GREEN
                            )
                            Text(
                                text = "Bonus Coins Earned",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.onSurfaceMuted
                            )
                        }
                    }
                }

                // Apply Friend's Referral Code Card
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(palette.surfaceCard)
                            .border(1.2.dp, palette.pillBorder, RoundedCornerShape(22.dp))
                            .padding(18.dp)
                    ) {
                        Text(
                            text = "Have a Friend's Referral Code?",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.onBackground
                        )
                        Spacer(modifier = Modifier.height(4.dp))

                        if (referredByCode.isNotBlank()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(REF_GREEN_BG)
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = REF_GREEN,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Referral Bonus Claimed!",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = REF_GREEN
                                    )
                                    Text(
                                        text = "Code $referredByCode applied • Bonus Coins credited",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF166534)
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = "Enter your friend's code below to claim +$referralBonusCoins Bonus Coins immediately.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.onSurfaceMuted
                            )
                            Spacer(modifier = Modifier.height(12.dp))

                            OutlinedTextField(
                                value = enteredCode,
                                onValueChange = { enteredCode = it.uppercase().take(20) },
                                label = { Text("Enter Referral Code (e.g. GK7X4P9Q)") },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("referral_code_input")
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            Button(
                                onClick = { onApplyReferralCode(enteredCode) },
                                enabled = enteredCode.trim().length >= 4 && !isApplying,
                                shape = RoundedCornerShape(18.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = REF_GREEN,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("referral_claim_button")
                            ) {
                                if (isApplying) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = Color.White,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Applying...", fontWeight = FontWeight.Bold)
                                } else {
                                    Text("CLAIM +$referralBonusCoins COINS", fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }

                        if (!feedbackMessage.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = feedbackMessage,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = if (feedbackIsError) REF_RED else REF_GREEN,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (feedbackIsError) REF_RED_BG else REF_GREEN_BG)
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                // Referred Friends History
                if (referredFriends.isNotEmpty()) {
                    item {
                        Text(
                            text = "Referred Friends (${referredFriends.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.onBackground,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    items(items = referredFriends, key = { it.claimedByUid.ifBlank { it.id } }) { friend ->
                        val dateText = friend.createdAt?.toDate()?.let { dateFormatter.format(it) } ?: "Recently"
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(palette.surfaceCard)
                                .border(1.dp, palette.pillBorder, RoundedCornerShape(16.dp))
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = friend.claimedByName.ifBlank { "Friend" },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = palette.onBackground
                                )
                                Text(
                                    text = "Joined • $dateText",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.onSurfaceMuted
                                )
                            }
                            Text(
                                text = "+${friend.rewardCoins} Coins",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = REF_GREEN,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(REF_GREEN_BG)
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            FixedSizeAdMobBanner(adMobConfig = adMobConfig)
        }
    }
}
