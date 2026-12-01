package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DirectionsSubway
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.SyncAlt
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import java.util.Calendar

private data class ExpenseCategoryOption(
    val name: String,
    val subLabel: String,
    val icon: ImageVector
)

private val expenseCategories = listOf(
    ExpenseCategoryOption("Market", "Market & Gıda", Icons.Filled.ShoppingCart),
    ExpenseCategoryOption("Fatura", "Faturalar", Icons.Filled.ReceiptLong),
    ExpenseCategoryOption("Kira", "Konut & Kira", Icons.Filled.Home),
    ExpenseCategoryOption("Ulaşım", "Ulaşım & Yakıt", Icons.Filled.DirectionsSubway),
    ExpenseCategoryOption("Alışveriş", "Giyim & Alışveriş", Icons.Filled.Checkroom),
    ExpenseCategoryOption("Sağlık", "Sağlık & Bakım", Icons.Filled.Favorite),
    ExpenseCategoryOption("Eğlence", "Kültür & Eğlence", Icons.Filled.Movie),
    ExpenseCategoryOption("Diğer", "Diğer Harcamalar", Icons.Filled.MoreHoriz)
)

private enum class ExpenseDateQuickOption { TODAY, YESTERDAY, CUSTOM }

@Composable
fun AddExpenseScreen(
    currency: CurrencyOption,
    existingTransaction: TransactionEntity?,
    onBack: () -> Unit,
    onSave: (TransactionEntity) -> Unit
) {
    val vaultColors = LocalVaultColors.current
    var rawDigits by remember(existingTransaction) {
        mutableStateOf(existingTransaction?.amountMinor?.toString() ?: "0")
    }
    var isAmountHidden by remember { mutableStateOf(false) }
    var selectedCategory by remember(existingTransaction) {
        mutableStateOf(existingTransaction?.category ?: "Market")
    }
    var selectedPaymentMethod by remember(existingTransaction) {
        mutableStateOf(
            when {
                existingTransaction?.paymentChannel?.contains("Nakit", ignoreCase = true) == true -> "Nakit"
                existingTransaction?.paymentChannel?.contains("Havale", ignoreCase = true) == true -> "Havale"
                else -> "Kredi Kartı"
            }
        )
    }
    var dateQuickOption by remember(existingTransaction) {
        mutableStateOf(
            if (existingTransaction != null) ExpenseDateQuickOption.CUSTOM else ExpenseDateQuickOption.TODAY
        )
    }
    var selectedDateMillis by remember(existingTransaction) {
        mutableLongStateOf(existingTransaction?.timestampMillis ?: System.currentTimeMillis())
    }
    var noteText by remember(existingTransaction) {
        mutableStateOf(existingTransaction?.note ?: "")
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var amountPulseError by remember { mutableStateOf(false) }

    val amountMinor = rawDigits.toLongOrNull() ?: 0L
    val accountLabel = when (selectedPaymentMethod) {
        "Kredi Kartı" -> "Platin Kart (*4821)"
        "Nakit" -> "Nakit Cüzdan"
        else -> "Ana Vadesiz Hesap"
    }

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
                dateQuickOption = ExpenseDateQuickOption.CUSTOM
                showDatePicker = false
            }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            VaultStackTopBar(
                title = if (existingTransaction == null) "Yeni Kayıt Ekle" else "Gideri Düzenle",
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
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Period Badge & Live Amount Display Card
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(vaultColors.surfaceContainerHigh)
                                    .padding(horizontal = 12.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CalendarMonth,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "${VaultFormatters.formatMonthYear(selectedDateMillis)} Dönemi",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "GİDER KAYDI",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }

                        Surface(
                            color = vaultColors.surfaceContainerLow,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Çıkış Tutarı",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.outline
                                    )
                                    IconButton(
                                        onClick = { isAmountHidden = !isAmountHidden },
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(vaultColors.surfaceContainer)
                                            .testTag("expense_privacy_toggle")
                                    ) {
                                        Icon(
                                            imageVector = if (isAmountHidden) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                            contentDescription = "Tutarı Gizle/Göster",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.Bottom,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "-${currency.symbol}",
                                        style = MaterialTheme.typography.displaySmall.copy(
                                            fontFamily = ManropeFontFamily,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = if (amountPulseError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary
                                    )
                                    Text(
                                        text = if (isAmountHidden) "••••••" else VaultFormatters.formatAmountNumber(amountMinor),
                                        style = MaterialTheme.typography.displaySmall.copy(
                                            fontFamily = ManropeFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = if (amountPulseError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.testTag("expense_amount_display")
                                    )
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.AccountBalanceWallet,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.tertiary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = accountLabel,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = selectedCategory,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                }
                            }
                        }
                    }
                }

                // Category Grid: 4-Column Squircle Tiles
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Harcama Kategorisi",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Zorunlu",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.outline
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            expenseCategories.chunked(4).forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    rowItems.forEach { cat ->
                                        val isSelected = selectedCategory == cat.name
                                        val tileBg by animateColorAsState(
                                            targetValue = if (isSelected) vaultColors.surfaceContainerHighest else vaultColors.surfaceContainer,
                                            label = "expCatBg"
                                        )
                                        val iconColor = if (isSelected) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
                                        val labelColor = if (isSelected) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface

                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(tileBg)
                                                .clickable { selectedCategory = cat.name }
                                                .padding(vertical = 12.dp, horizontal = 4.dp)
                                                .testTag("expense_cat_${cat.name}"),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(40.dp)
                                                    .clip(CircleShape)
                                                    .background(vaultColors.surfaceContainerHighest),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = cat.icon,
                                                    contentDescription = cat.name,
                                                    tint = iconColor,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                            Text(
                                                text = cat.name,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = labelColor,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Description Field
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Açıklama",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 2.dp)
                        )
                        OutlinedTextField(
                            value = noteText,
                            onValueChange = { noteText = it },
                            placeholder = {
                                Text(
                                    "Örn: Haftalık süpermarket alışverişi",
                                    color = MaterialTheme.colorScheme.outline
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.EditNote,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.outline
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = vaultColors.surfaceContainerHigh,
                                unfocusedContainerColor = vaultColors.surfaceContainerLow,
                                focusedBorderColor = MaterialTheme.colorScheme.tertiary,
                                unfocusedBorderColor = Color.Transparent,
                                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("expense_note_input")
                        )
                    }
                }

                // Payment Methods + Date Selector
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Surface(
                            color = vaultColors.surfaceContainerLow,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Ödeme Yöntemi / Hesap",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.outline
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(
                                        "Kredi Kartı" to Icons.Filled.CreditCard,
                                        "Nakit" to Icons.Filled.Payments,
                                        "Havale" to Icons.Filled.SyncAlt
                                    ).forEach { (method, icon) ->
                                        val isSelected = selectedPaymentMethod == method
                                        val bg = if (isSelected) vaultColors.surfaceContainerHighest else vaultColors.surfaceContainer
                                        val fg = if (isSelected) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant

                                        Row(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(42.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(bg)
                                                .clickable { selectedPaymentMethod = method }
                                                .padding(horizontal = 6.dp)
                                                .testTag("expense_method_$method"),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = null,
                                                tint = fg,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = method,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = fg,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Surface(
                            color = vaultColors.surfaceContainerLow,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "İşlem Tarihi",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.outline
                                    )
                                    Text(
                                        text = VaultFormatters.formatDateFull(selectedDateMillis),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    DateChip(
                                        label = "Bugün",
                                        selected = dateQuickOption == ExpenseDateQuickOption.TODAY,
                                        testTag = "expense_date_today",
                                        onClick = {
                                            dateQuickOption = ExpenseDateQuickOption.TODAY
                                            selectedDateMillis = System.currentTimeMillis()
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    DateChip(
                                        label = "Dün",
                                        selected = dateQuickOption == ExpenseDateQuickOption.YESTERDAY,
                                        testTag = "expense_date_yesterday",
                                        onClick = {
                                            dateQuickOption = ExpenseDateQuickOption.YESTERDAY
                                            selectedDateMillis = Calendar.getInstance().apply {
                                                add(Calendar.DAY_OF_YEAR, -1)
                                            }.timeInMillis
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    DateChip(
                                        label = "Özel Tarih",
                                        icon = Icons.Filled.Event,
                                        selected = dateQuickOption == ExpenseDateQuickOption.CUSTOM,
                                        testTag = "expense_date_custom",
                                        onClick = { showDatePicker = true },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                // Numeric Touch Keypad (C, 0, Backspace)
                item {
                    Surface(
                        color = vaultColors.surfaceContainerLowest,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val rows = listOf(
                                listOf("1", "2", "3"),
                                listOf("4", "5", "6"),
                                listOf("7", "8", "9"),
                                listOf("C", "0", "DEL")
                            )
                            rows.forEach { row ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    row.forEach { key ->
                                        val isSpecial = key == "C" || key == "DEL"
                                        KeypadButton(
                                            label = key,
                                            isBackspace = key == "DEL",
                                            accentColor = MaterialTheme.colorScheme.outline,
                                            backgroundColor = if (isSpecial) vaultColors.surfaceContainerHigh else vaultColors.surfaceContainer,
                                            textColor = if (key == "C") MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface,
                                            testTag = "expense_key_$key",
                                            onClick = {
                                                rawDigits = applyMinorKeypadInput(rawDigits, key)
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Primary Save Button
                item {
                    Button(
                        onClick = {
                            if (amountMinor <= 0L) {
                                amountPulseError = true
                                return@Button
                            }
                            val catMeta = expenseCategories.find { it.name == selectedCategory }
                            val title = noteText.trim().ifEmpty { "$selectedCategory Harcaması" }
                            val entity = TransactionEntity(
                                id = existingTransaction?.id ?: 0L,
                                type = RecordType.EXPENSE,
                                amountMinor = amountMinor,
                                category = selectedCategory,
                                categorySubLabel = catMeta?.subLabel ?: "Harcama",
                                title = title,
                                note = noteText.trim().ifEmpty { "Kişisel temel harcama" },
                                paymentChannel = accountLabel,
                                paymentChannelTag = if (selectedPaymentMethod == "Kredi Kartı") "Temassız" else selectedPaymentMethod,
                                timestampMillis = selectedDateMillis,
                                hasDigitalReceipt = existingTransaction?.hasDigitalReceipt ?: false
                            )
                            onSave(entity)
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .testTag("save_expense_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (existingTransaction == null) "Gideri Kaydet" else "Değişiklikleri Kaydet",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DateChip(
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    val vaultColors = LocalVaultColors.current
    val bg = if (selected) vaultColors.surfaceContainerHighest else vaultColors.surfaceContainer
    val fg = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        modifier = modifier
            .height(42.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
