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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CurrencyRupee
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ads.FixedSizeAdMobBanner
import com.example.firebase.AdMobConfigDoc
import com.example.firebase.AppSettingsDoc
import com.example.firebase.BankAccountDoc
import com.example.ui.components.AnimatedGoldenCoin
import com.example.ui.theme.LocalPlazaPalette
import java.text.NumberFormat
import java.util.Locale

private val WD_GOLD_START = Color(0xFFFFF8E1)
private val WD_GOLD_END = Color(0xFFFFECB3)
private val WD_GOLD_RIM = Color(0xFFF59E0B)
private val WD_GOLD_TEXT = Color(0xFFB45309)
private val WD_BLUE = Color(0xFF0E74E7)

@Composable
fun WithdrawalScreen(
    coinBalance: Int,
    totalWithdrawnRupees: Int,
    appSettings: AppSettingsDoc,
    bankAccounts: List<BankAccountDoc>,
    selectedBankId: String?,
    isSubmitting: Boolean,
    feedbackMessage: String?,
    feedbackIsError: Boolean,
    adMobConfig: AdMobConfigDoc,
    onOpenAddBank: () -> Unit,
    onSelectBank: (String) -> Unit,
    onDeleteBank: (String) -> Unit,
    onSubmitBankWithdrawal: (amountRupees: Int, bank: BankAccountDoc) -> Unit,
    onOpenHistory: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val palette = LocalPlazaPalette.current
    val coinsPerRupee = appSettings.safeCoinsPerRupee
    val minRs = appSettings.safeMinWithdrawal
    val maxRs = appSettings.safeMaxWithdrawal
    val numberFmt = remember { NumberFormat.getIntegerInstance(Locale.US) }

    val quickPresets = remember(minRs, maxRs) {
        buildQuickPresets(minRs, maxRs)
    }

    var amountText by remember { mutableStateOf(minRs.toString()) }
    LaunchedEffect(minRs, maxRs) {
        val current = amountText.toIntOrNull()
        if (current == null || current < minRs || current > maxRs) {
            amountText = minRs.toString()
        }
    }

    val selectedBank = remember(bankAccounts, selectedBankId) {
        bankAccounts.firstOrNull { it.id == selectedBankId } ?: bankAccounts.firstOrNull()
    }

    val parsedRupees = amountText.toIntOrNull() ?: 0
    val coinsRequired = parsedRupees.toLong() * coinsPerRupee.toLong()
    val availableRupees = coinBalance / coinsPerRupee
    val isAmountValid = parsedRupees in minRs..maxRs
    val hasEnoughCoins = coinBalance.toLong() >= coinsRequired && coinsRequired > 0L
    val canSubmit = isAmountValid && hasEnoughCoins && selectedBank != null && !isSubmitting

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
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(palette.surfaceCard)
                            .border(1.dp, palette.pillBorder, CircleShape)
                            .testTag("withdraw_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = palette.onBackground
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = "Withdraw Coins",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.onBackground
                    )
                }

                IconButton(
                    onClick = onOpenHistory,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(palette.surfaceCard)
                        .border(1.dp, palette.pillBorder, CircleShape)
                        .testTag("withdraw_open_history_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = "Withdrawal History",
                        tint = WD_BLUE
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Coin Wallet Balance Summary Card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(8.dp, RoundedCornerShape(24.dp), spotColor = WD_GOLD_RIM.copy(alpha = 0.25f))
                        .clip(RoundedCornerShape(24.dp))
                        .background(Brush.linearGradient(listOf(WD_GOLD_START, WD_GOLD_END)))
                        .border(1.8.dp, WD_GOLD_RIM, RoundedCornerShape(24.dp))
                        .padding(18.dp)
                ) {
                    Text(
                        text = "COIN WALLET BALANCE",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = WD_GOLD_TEXT
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AnimatedGoldenCoin(size = 34.dp)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "$coinBalance Coins",
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF1E293B)
                                )
                                Text(
                                    text = "Withdrawable Value: ₹$availableRupees",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF15803D)
                                )
                            }
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "Withdrawn",
                                style = MaterialTheme.typography.labelSmall,
                                color = WD_GOLD_TEXT
                            )
                            Text(
                                text = "₹$totalWithdrawnRupees",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF1E293B)
                            )
                        }
                    }
                }

                // Live Conversion Rate & Min/Max Rules Info Card (synced from Admin Settings)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xFFEFF6FF))
                        .border(1.2.dp, Color(0xFFBFDBFE), RoundedCornerShape(18.dp))
                        .padding(14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = WD_BLUE,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "${numberFmt.format(coinsPerRupee)} Coins = ₹1",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF1E3A8A)
                        )
                        val minCoins = minRs.toLong() * coinsPerRupee.toLong()
                        val maxCoins = maxRs.toLong() * coinsPerRupee.toLong()
                        Text(
                            text = "Minimum Withdrawal: ₹$minRs (${numberFmt.format(minCoins)} Coins)\n" +
                                "Maximum Withdrawal: ₹$maxRs (${numberFmt.format(maxCoins)} Coins)",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF1E40AF)
                        )
                    }
                }

                // Main Withdrawal Card (Bank-Only, UPI & Paytm Removed)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(palette.surfaceCard)
                        .border(1.dp, palette.pillBorder, RoundedCornerShape(22.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Select Withdrawal Amount (₹$minRs – ₹$maxRs)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.onBackground
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        quickPresets.forEach { preset ->
                            val selected = parsedRupees == preset
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (selected) WD_BLUE else palette.pillSurface)
                                    .border(
                                        1.2.dp,
                                        if (selected) WD_BLUE else palette.pillBorder,
                                        RoundedCornerShape(14.dp)
                                    )
                                    .clickable { amountText = preset.toString() }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "₹$preset",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (selected) Color.White else palette.onBackground,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { raw ->
                            amountText = raw.filter { it.isDigit() }.take(6)
                        },
                        label = { Text("Amount in Rupees (₹)") },
                        leadingIcon = { Icon(Icons.Rounded.CurrencyRupee, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("withdraw_amount_input")
                    )

                    // Row directly below Amount input: Deduction message on left, + Add Bank button on right
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val msg = when {
                            !isAmountValid -> "Enter ₹$minRs – ₹$maxRs"
                            !hasEnoughCoins -> "Need $coinsRequired Coins"
                            else -> "Will deduct $coinsRequired Coins"
                        }
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isAmountValid && hasEnoughCoins) Color(0xFF15803D) else Color(0xFFDC2626),
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = onOpenAddBank,
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = WD_BLUE,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("withdraw_add_bank_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Add Bank",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    // Bank Payout Section (Bank Only — UPI & PAYTM removed)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.AccountBalance,
                                contentDescription = null,
                                tint = WD_BLUE,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Bank Account",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = palette.onBackground
                            )
                        }
                        Text(
                            text = "BANK TRANSFER",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = WD_BLUE,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFFEFF6FF))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    if (bankAccounts.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(palette.pillSurface)
                                .border(1.2.dp, palette.pillBorder, RoundedCornerShape(16.dp))
                                .clickable(onClick = onOpenAddBank)
                                .padding(16.dp)
                                .testTag("withdraw_empty_bank_card"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountBalance,
                                contentDescription = null,
                                tint = WD_BLUE,
                                modifier = Modifier.size(28.dp)
                            )
                            Text(
                                text = "No Bank Account Added",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = palette.onBackground
                            )
                            Text(
                                text = "Tap 'Add Bank' to save your Holder Name, Account Number, IFSC & Bank Name.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.onSurfaceMuted
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            bankAccounts.forEach { bank ->
                                val isSelected = selectedBank?.id == bank.id
                                BankAccountSelectableCard(
                                    bank = bank,
                                    selected = isSelected,
                                    onSelect = { onSelectBank(bank.id) },
                                    onDelete = { onDeleteBank(bank.id) }
                                )
                            }
                        }
                    }

                    if (feedbackMessage != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (feedbackIsError) Color(0xFFFEE2E2) else Color(0xFFDCFCE7))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (feedbackIsError) Icons.Rounded.Info else Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = if (feedbackIsError) Color(0xFFDC2626) else Color(0xFF15803D),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = feedbackMessage,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (feedbackIsError) Color(0xFF991B1B) else Color(0xFF166534),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Button(
                        onClick = {
                            if (selectedBank != null) {
                                onSubmitBankWithdrawal(parsedRupees, selectedBank)
                            }
                        },
                        enabled = canSubmit,
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WD_BLUE,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("withdraw_submit_button")
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(22.dp)
                            )
                        } else {
                            Text(
                                text = when {
                                    selectedBank == null -> "ADD BANK TO WITHDRAW"
                                    isAmountValid -> "WITHDRAW ₹$parsedRupees ($coinsRequired COINS)"
                                    else -> "WITHDRAW TO BANK"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
            }

            FixedSizeAdMobBanner(adMobConfig = adMobConfig)
        }
    }
}

@Composable
private fun BankAccountSelectableCard(
    bank: BankAccountDoc,
    selected: Boolean,
    onSelect: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = LocalPlazaPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) Color(0xFFEFF6FF) else palette.pillSurface)
            .border(
                width = if (selected) 1.8.dp else 1.dp,
                color = if (selected) WD_BLUE else palette.pillBorder,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onSelect)
            .padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 6.dp)
            .testTag("saved_bank_card_${bank.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = if (selected) "Selected bank" else "Select bank",
            tint = if (selected) WD_BLUE else palette.onSurfaceMuted,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = bank.holderName,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = palette.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = bank.bankName,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = WD_BLUE,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "A/C: ${bank.accountNumber}  •  IFSC: ${bank.ifscCode}",
                style = MaterialTheme.typography.labelSmall,
                color = palette.onSurfaceMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(
            onClick = onDelete,
            modifier = Modifier
                .size(48.dp)
                .testTag("delete_bank_button_${bank.id}")
        ) {
            Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = "Delete bank account",
                tint = Color(0xFFDC2626),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

private fun buildQuickPresets(minRs: Int, maxRs: Int): List<Int> {
    if (minRs == 10 && maxRs == 100) return listOf(10, 20, 50, 100)
    if (maxRs <= minRs) return listOf(minRs)
    val span = maxRs - minRs
    val p2 = minRs + (span / 3).coerceAtLeast(1)
    val p3 = minRs + ((span * 2) / 3).coerceAtLeast(2)
    return listOf(minRs, p2.coerceAtMost(maxRs), p3.coerceAtMost(maxRs), maxRs).distinct()
}
