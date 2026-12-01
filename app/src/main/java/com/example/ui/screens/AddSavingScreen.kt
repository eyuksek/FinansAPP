package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CurrencyOption
import com.example.data.model.RecordType
import com.example.data.model.TransactionEntity
import com.example.ui.components.VaultDatePickerDialog
import com.example.ui.components.VaultStackTopBar
import com.example.ui.theme.LocalVaultColors
import com.example.ui.theme.ManropeFontFamily
import com.example.util.VaultFormatters
import kotlinx.coroutines.delay

private data class SavingAssetOption(
    val name: String,
    val subLabel: String,
    val icon: ImageVector
)

private val savingAssetTypes = listOf(
    SavingAssetOption("Nakit", "Nakit Rezerv", Icons.Filled.Payments),
    SavingAssetOption("Altın", "Kıymetli Maden", Icons.Filled.MonetizationOn),
    SavingAssetOption("Döviz", "Döviz Varlığı", Icons.Filled.CurrencyExchange),
    SavingAssetOption("Borsa", "Hisse & Fon", Icons.Filled.TrendingUp),
    SavingAssetOption("Mevduat", "Vadeli Mevduat", Icons.Filled.AccountBalance),
    SavingAssetOption("Diğer", "Genel Birikim", Icons.Filled.Savings)
)

@Composable
fun AddSavingScreen(
    currency: CurrencyOption,
    existingTransaction: TransactionEntity?,
    onBack: () -> Unit,
    onSave: (TransactionEntity) -> Unit
) {
    val vaultColors = LocalVaultColors.current
    var rawDigits by remember(existingTransaction) {
        mutableStateOf(
            if (existingTransaction != null) {
                val whole = existingTransaction.amountMinor / 100
                val dec = existingTransaction.amountMinor % 100
                if (dec == 0L) whole.toString() else "$whole,${dec.toString().padStart(2, '0')}"
            } else {
                "0"
            }
        )
    }
    var selectedAsset by remember(existingTransaction) {
        mutableStateOf(existingTransaction?.category ?: "Nakit")
    }
    var selectedDateMillis by remember(existingTransaction) {
        mutableLongStateOf(existingTransaction?.timestampMillis ?: System.currentTimeMillis())
    }
    var noteText by remember(existingTransaction) {
        mutableStateOf(existingTransaction?.note ?: "")
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var amountPulseError by remember { mutableStateOf(false) }

    val amountMinor = parseCommaInputToMinor(rawDigits)

    val caretTransition = rememberInfiniteTransition(label = "savingCaret")
    val caretAlpha by caretTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
        label = "savingCaretAlpha"
    )

    LaunchedEffect(amountPulseError) {
        if (amountPulseError) {
            delay(700)
            amountPulseError = false
        }
    }

    if (showDatePicker) {
        VaultDatePickerDialog(
            initialMillis = selectedDateMillis,
            onDismiss = { showDatePicker = false },
            onDateSelected = {
                selectedDateMillis = it
                showDatePicker = false
            }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            VaultStackTopBar(
                title = if (existingTransaction == null) "Yeni Kayıt Ekle" else "Birikimi Düzenle",
                onBackClick = onBack
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Focal Amount & Quick Chips
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(vaultColors.surfaceContainerHigh.copy(alpha = 0.7f))
                                .padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LockOpen,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "ÖZKAYNAK PORTFÖYÜ",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "EKLENECEK TUTAR",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = currency.symbol,
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = ManropeFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = formatCommaInputDisplay(rawDigits),
                                style = MaterialTheme.typography.displaySmall.copy(
                                    fontFamily = ManropeFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (amountPulseError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.testTag("saving_amount_display")
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Box(
                                modifier = Modifier
                                    .width(2.5.dp)
                                    .height(30.dp)
                                    .alpha(caretAlpha)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf(500 to "+${currency.symbol}500", 1000 to "+${currency.symbol}1.000", 5000 to "+${currency.symbol}5.000").forEach { (inc, label) ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(vaultColors.surfaceContainer)
                                        .clickable {
                                            val newMinor = amountMinor + inc * 100L
                                            val whole = newMinor / 100L
                                            val dec = newMinor % 100L
                                            rawDigits = if (dec == 0L) whole.toString() else "$whole,${dec.toString().padStart(2, '0')}"
                                        }
                                        .padding(horizontal = 14.dp, vertical = 7.dp)
                                        .testTag("saving_quick_$inc")
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(vaultColors.surfaceContainerHigh)
                                    .clickable { rawDigits = "0" }
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                                    .testTag("saving_reset_amount")
                            ) {
                                Text(
                                    text = "Sıfırla",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // 3-Column Asset Type Grid
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "BİRİKİM VARLIK TÜRÜ",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = selectedAsset,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            savingAssetTypes.chunked(3).forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    rowItems.forEach { asset ->
                                        val isSelected = selectedAsset == asset.name
                                        val tileBg by animateColorAsState(
                                            targetValue = if (isSelected) vaultColors.surfaceContainerHigh else vaultColors.surfaceContainer,
                                            label = "assetBg"
                                        )
                                        val circleBg = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else vaultColors.surfaceContainerHighest
                                        val iconTint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant

                                        Box(modifier = Modifier.weight(1f)) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(tileBg)
                                                    .clickable { selectedAsset = asset.name }
                                                    .padding(vertical = 14.dp, horizontal = 8.dp)
                                                    .testTag("saving_asset_${asset.name}"),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(40.dp)
                                                        .clip(CircleShape)
                                                        .background(circleBg),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = asset.icon,
                                                        contentDescription = asset.name,
                                                        tint = iconTint,
                                                        modifier = Modifier.size(21.dp)
                                                    )
                                                }
                                                Text(
                                                    text = asset.name,
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            if (isSelected) {
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .offset(x = 3.dp, y = (-3).dp)
                                                        .size(18.dp)
                                                        .clip(CircleShape)
                                                        .background(MaterialTheme.colorScheme.primary),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Check,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onPrimary,
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Informational Wealth Note Callout
                item {
                    Surface(
                        color = vaultColors.surfaceContainerLow,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.VerifiedUser,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Özkaynak Güvencesi",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Birikimler harcama veya gider değildir; özkaynak ve net servet varlığı olarak güvenle kaydedilir.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Note & Date
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = noteText,
                            onValueChange = { noteText = it },
                            label = { Text("Açıklama & Detay") },
                            placeholder = {
                                Text(
                                    "Örn: 5 gr fiziki altın alımı veya Fon yatırımı",
                                    color = MaterialTheme.colorScheme.outline
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.EditNote,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = vaultColors.surfaceContainer,
                                unfocusedContainerColor = vaultColors.surfaceContainer,
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = Color.Transparent,
                                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                                focusedLabelColor = MaterialTheme.colorScheme.primary,
                                unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("saving_note_input")
                        )

                        Surface(
                            color = vaultColors.surfaceContainer,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { showDatePicker = true }
                                .testTag("saving_date_row")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(vaultColors.surfaceContainerHighest),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.CalendarToday,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = "İşlem Tarihi Dönemi",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "${VaultFormatters.formatDateFull(selectedDateMillis)} • ${VaultFormatters.formatMonthYear(selectedDateMillis)}",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.Filled.ChevronRight,
                                    contentDescription = "Tarih Seç",
                                    tint = MaterialTheme.colorScheme.outline
                                )
                            }
                        }
                    }
                }

                // Interactive Keypad with Comma
                item {
                    Surface(
                        color = vaultColors.surfaceContainerLowest.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val rows = listOf(
                                listOf("1", "2", "3"),
                                listOf("4", "5", "6"),
                                listOf("7", "8", "9"),
                                listOf(",", "0", "DEL")
                            )
                            rows.forEach { row ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    row.forEach { key ->
                                        KeypadButton(
                                            label = key,
                                            isBackspace = key == "DEL",
                                            accentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            backgroundColor = vaultColors.surfaceContainer.copy(alpha = 0.7f),
                                            testTag = "saving_key_$key",
                                            onClick = {
                                                rawDigits = applyCommaKeypadInput(rawDigits, key)
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom Save CTA ("Biriktir")
                item {
                    Button(
                        onClick = {
                            if (amountMinor <= 0L) {
                                amountPulseError = true
                                return@Button
                            }
                            val assetMeta = savingAssetTypes.find { it.name == selectedAsset }
                            val title = noteText.trim().ifEmpty { "$selectedAsset Birikimi" }
                            val entity = TransactionEntity(
                                id = existingTransaction?.id ?: 0L,
                                type = RecordType.SAVING,
                                amountMinor = amountMinor,
                                category = selectedAsset,
                                categorySubLabel = assetMeta?.subLabel ?: "Genel Birikim",
                                title = title,
                                note = noteText.trim().ifEmpty { "Özkaynak portföy aktarımı" },
                                paymentChannel = existingTransaction?.paymentChannel ?: "Kasa Hesabı",
                                paymentChannelTag = existingTransaction?.paymentChannelTag ?: "Özkaynak",
                                timestampMillis = selectedDateMillis,
                                hasDigitalReceipt = existingTransaction?.hasDigitalReceipt ?: false
                            )
                            onSave(entity)
                        },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .testTag("save_saving_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Savings,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (existingTransaction == null) "Biriktir" else "Değişiklikleri Kaydet",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }
}

private fun applyCommaKeypadInput(current: String, key: String): String {
    return when (key) {
        "DEL" -> if (current.length > 1) current.dropLast(1) else "0"
        "," -> if (current.contains(",")) current else "$current,"
        else -> {
            if (current == "0") key
            else if (current.contains(",")) {
                val parts = current.split(",")
                val dec = parts.getOrNull(1) ?: ""
                if (dec.length < 2) current + key else current
            } else {
                if (current.length < 9) current + key else current
            }
        }
    }
}

private fun parseCommaInputToMinor(raw: String): Long {
    if (raw.isBlank() || raw == "0") return 0L
    val parts = raw.split(",")
    val whole = parts[0].toLongOrNull() ?: 0L
    val decStr = parts.getOrNull(1) ?: ""
    val dec = when (decStr.length) {
        0 -> 0L
        1 -> (decStr.toLongOrNull() ?: 0L) * 10L
        else -> decStr.take(2).toLongOrNull() ?: 0L
    }
    return whole * 100L + dec
}

private fun formatCommaInputDisplay(raw: String): String {
    if (raw.isBlank() || raw == "0") return "0,00"
    val minor = parseCommaInputToMinor(raw)
    if (raw.endsWith(",")) {
        val (wholeStr, _) = VaultFormatters.splitWholeAndDecimal(minor)
        return "$wholeStr,"
    }
    if (raw.contains(",")) {
        val parts = raw.split(",")
        val decPart = parts.getOrNull(1) ?: ""
        val wholeVal = parts[0].toLongOrNull() ?: 0L
        val (wholeStr, _) = VaultFormatters.splitWholeAndDecimal(wholeVal * 100L)
        return "$wholeStr,${decPart.padEnd(2, '0')}"
    }
    return VaultFormatters.formatAmountNumber(minor)
}
