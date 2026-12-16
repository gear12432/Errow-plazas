package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ads.FixedSizeAdMobBanner
import com.example.firebase.AdMobConfigDoc
import com.example.ui.theme.LocalPlazaPalette

private val BANK_BLUE = Color(0xFF0E74E7)

@Composable
fun AddBankScreen(
    isSaving: Boolean,
    feedbackMessage: String?,
    feedbackIsError: Boolean,
    adMobConfig: AdMobConfigDoc,
    onSaveBank: (holderName: String, accountNumber: String, ifscCode: String, bankName: String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val palette = LocalPlazaPalette.current
    var holderName by remember { mutableStateOf("") }
    var accountNumber by remember { mutableStateOf("") }
    var ifscCode by remember { mutableStateOf("") }
    var bankName by remember { mutableStateOf("") }

    val cleanHolder = holderName.trim()
    val cleanAccount = accountNumber.filter { it.isDigit() }
    val cleanIfsc = ifscCode.trim().uppercase().filter { it.isLetterOrDigit() }
    val cleanBank = bankName.trim()

    val isHolderValid = cleanHolder.length in 2..100
    val isAccountValid = cleanAccount.length in 6..30
    val isIfscValid = cleanIfsc.length in 4..20
    val isBankValid = cleanBank.length in 2..100
    val canSave = isHolderValid && isAccountValid && isIfscValid && isBankValid && !isSaving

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
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(palette.surfaceCard)
                        .border(1.dp, palette.pillBorder, CircleShape)
                        .testTag("add_bank_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = palette.onBackground
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Add Bank Account",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.onBackground
                    )
                    Text(
                        text = "Save your bank details for direct withdrawals",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.onSurfaceMuted
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Info banner
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xFFEFF6FF))
                        .border(1.2.dp, Color(0xFFBFDBFE), RoundedCornerShape(18.dp))
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountBalance,
                        contentDescription = null,
                        tint = BANK_BLUE,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Double-check your Account Number and IFSC code. Saved bank accounts are securely linked to your wallet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF1E40AF)
                    )
                }

                // Bank form card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(palette.surfaceCard)
                        .border(1.dp, palette.pillBorder, RoundedCornerShape(22.dp))
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    OutlinedTextField(
                        value = holderName,
                        onValueChange = { holderName = it.take(100) },
                        label = { Text("Bank Holder Name") },
                        placeholder = { Text("e.g. Rahul Sharma") },
                        leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_bank_holder_input")
                    )

                    OutlinedTextField(
                        value = accountNumber,
                        onValueChange = { raw -> accountNumber = raw.filter { it.isDigit() }.take(30) },
                        label = { Text("Bank Account Number") },
                        placeholder = { Text("Enter 6–30 digit account number") },
                        leadingIcon = { Icon(Icons.Rounded.CreditCard, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        supportingText = {
                            if (accountNumber.isNotEmpty() && !isAccountValid) {
                                Text("Must be at least 6 digits", color = Color(0xFFDC2626))
                            }
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_bank_account_input")
                    )

                    OutlinedTextField(
                        value = ifscCode,
                        onValueChange = { raw ->
                            ifscCode = raw.uppercase().filter { it.isLetterOrDigit() }.take(20)
                        },
                        label = { Text("IFSC Code") },
                        placeholder = { Text("e.g. SBIN0001234") },
                        leadingIcon = { Icon(Icons.Rounded.Badge, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                        supportingText = {
                            if (ifscCode.isNotEmpty() && !isIfscValid) {
                                Text("Enter a valid IFSC code", color = Color(0xFFDC2626))
                            }
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_bank_ifsc_input")
                    )

                    OutlinedTextField(
                        value = bankName,
                        onValueChange = { bankName = it.take(100) },
                        label = { Text("Bank Name") },
                        placeholder = { Text("e.g. State Bank of India") },
                        leadingIcon = { Icon(Icons.Rounded.AccountBalance, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_bank_name_input")
                    )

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
                            onSaveBank(cleanHolder, cleanAccount, cleanIfsc, cleanBank)
                        },
                        enabled = canSave,
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BANK_BLUE,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("add_bank_save_button")
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(22.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Save,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "SAVE BANK ACCOUNT",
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
