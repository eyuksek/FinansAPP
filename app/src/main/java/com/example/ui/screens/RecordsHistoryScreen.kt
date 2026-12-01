package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CurrencyOption
import com.example.data.model.RecordType
import com.example.data.model.TransactionEntity
import com.example.ui.theme.LocalVaultColors
import com.example.ui.theme.ManropeFontFamily
import com.example.util.VaultFormatters
import com.example.viewmodel.HistoryFilterTab
import com.example.viewmodel.VaultUiState
import java.util.Calendar
import kotlin.math.roundToInt

@Composable
fun RecordsHistoryScreen(
    uiState: VaultUiState,
    showSearchBar: Boolean,
    onToggleSearchBar: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectYear: (Int) -> Unit,
    onSelectMonth: (Int) -> Unit,
    onSelectFilterTab: (HistoryFilterTab) -> Unit,
    onTogglePrivacy: () -> Unit,
    onOpenDetail: (Long) -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    onDeleteTransaction: (Long) -> Unit,
    onNewRecordClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vaultColors = LocalVaultColors.current
    var expandedCardId by remember { mutableStateOf<Long?>(null) }
    var pendingDeleteId by remember { mutableStateOf<Long?>(null) }

    val availableYears = remember(uiState.transactions) {
        val currentYear = Calendar.getInstance().get(Calendar.YEAR)
        val base = (currentYear downTo (currentYear - 4)).toSet()
        val fromData = uiState.transactions.map { VaultFormatters.yearOf(it.timestampMillis) }
        (base + fromData).sortedDescending()
    }

    val monthTransactions = remember(
        uiState.transactions,
        uiState.historySelectedYear,
        uiState.historySelectedMonth,
        uiState.historySearchQuery
    ) {
        val query = uiState.historySearchQuery.trim().lowercase()
        uiState.transactions.filter { tx ->
            val matchesPeriod = VaultFormatters.yearOf(tx.timestampMillis) == uiState.historySelectedYear &&
                VaultFormatters.monthOf(tx.timestampMillis) == uiState.historySelectedMonth
            val matchesSearch = query.isEmpty() ||
                tx.title.lowercase().contains(query) ||
                tx.category.lowercase().contains(query) ||
                tx.note.lowercase().contains(query)
            matchesPeriod && matchesSearch
        }
    }

    val allCount = monthTransactions.size
    val expenseCount = monthTransactions.count { it.type == RecordType.EXPENSE }
    val incomeCount = monthTransactions.count { it.type == RecordType.INCOME }
    val savingCount = monthTransactions.count { it.type == RecordType.SAVING }

    val filteredRecords = remember(monthTransactions, uiState.historyFilterTab) {
        when (uiState.historyFilterTab) {
            HistoryFilterTab.ALL -> monthTransactions
            HistoryFilterTab.EXPENSE -> monthTransactions.filter { it.type == RecordType.EXPENSE }
            HistoryFilterTab.INCOME -> monthTransactions.filter { it.type == RecordType.INCOME }
            HistoryFilterTab.SAVING -> monthTransactions.filter { it.type == RecordType.SAVING }
        }
    }

    val monthNetMinor = remember(monthTransactions) {
        val inc = monthTransactions.filter { it.type == RecordType.INCOME }.sumOf { it.amountMinor }
        val exp = monthTransactions.filter { it.type == RecordType.EXPENSE }.sumOf { it.amountMinor }
        inc - exp
    }

    val prevMonthDeltaPercent = remember(
        uiState.transactions,
        uiState.historySelectedYear,
        uiState.historySelectedMonth,
        monthNetMinor
    ) {
        val prevCal = Calendar.getInstance().apply {
            set(Calendar.YEAR, uiState.historySelectedYear)
            set(Calendar.MONTH, uiState.historySelectedMonth)
            add(Calendar.MONTH, -1)
        }
        val prevYear = prevCal.get(Calendar.YEAR)
        val prevMonth = prevCal.get(Calendar.MONTH)
        val prevTx = uiState.transactions.filter {
            VaultFormatters.yearOf(it.timestampMillis) == prevYear &&
                VaultFormatters.monthOf(it.timestampMillis) == prevMonth
        }
        val prevNet = prevTx.filter { it.type == RecordType.INCOME }.sumOf { it.amountMinor } -
            prevTx.filter { it.type == RecordType.EXPENSE }.sumOf { it.amountMinor }
        if (prevNet == 0L) null else (((monthNetMinor - prevNet).toDouble() / kotlin.math.abs(prevNet.toDouble())) * 100.0).roundToInt()
    }

    val groupedRecords = remember(filteredRecords) {
        filteredRecords.groupBy { tx ->
            val cal = Calendar.getInstance().apply { timeInMillis = tx.timestampMillis }
            VaultFormatters.dayKey(cal)
        }.values.toList()
    }

    if (pendingDeleteId != null) {
        AlertDialog(
            onDismissRequest = { pendingDeleteId = null },
            containerColor = vaultColors.surfaceContainerHigh,
            title = {
                Text(
                    text = "Kayıt Silinsin mi?",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Text(
                    text = "Bu kayıt silindiğinde dönemsel analiz sonuçlarınız otomatik olarak yeniden hesaplanacaktır.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDeleteId?.let(onDeleteTransaction)
                        pendingDeleteId = null
                        expandedCardId = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text("Evet, Sil")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteId = null }) {
                    Text("Vazgeç", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Large Title
            item {
                Text(
                    text = "Kayıtlar",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            // Optional Search Bar
            item {
                AnimatedVisibility(visible = showSearchBar) {
                    OutlinedTextField(
                        value = uiState.historySearchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = { Text("Başlık, kategori veya not ara...") },
                        leadingIcon = {
                            Icon(Icons.Filled.Search, contentDescription = null)
                        },
                        trailingIcon = {
                            if (uiState.historySearchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchQueryChange("") }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Temizle")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = vaultColors.surfaceContainerHigh,
                            unfocusedContainerColor = vaultColors.surfaceContainerLow,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = Color.Transparent,
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("history_search_input")
                    )
                }
            }

            // Privacy & Filter Quick Controls Bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "DÖNEM FİLTRESİ",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .height(36.dp)
                                .clip(RoundedCornerShape(50))
                                .background(vaultColors.surfaceContainer)
                                .clickable(onClick = onTogglePrivacy)
                                .padding(horizontal = 12.dp)
                                .testTag("history_privacy_toggle"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (uiState.historyPrivacyMasked) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = "Gizlilik",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Gizlilik",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(vaultColors.surfaceContainer)
                                .clickable(onClick = onToggleSearchBar)
                                .testTag("history_tune_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Tune,
                                contentDescription = "Arama ve Filtre",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }

            // Year & Month Chips
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        availableYears.forEach { year ->
                            val selected = uiState.historySelectedYear == year
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(if (selected) vaultColors.surfaceContainerHigh else vaultColors.surfaceContainerLow)
                                    .clickable { onSelectYear(year) }
                                    .padding(horizontal = 16.dp, vertical = 6.dp)
                                    .testTag("history_year_$year")
                            ) {
                                Text(
                                    text = year.toString(),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                    ),
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VaultFormatters.turkishMonthsFull.forEachIndexed { idx, monthName ->
                            val selected = uiState.historySelectedMonth == idx
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.primaryContainer
                                        else vaultColors.surfaceContainerLow
                                    )
                                    .clickable { onSelectMonth(idx) }
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                                    .testTag("history_month_$idx")
                            ) {
                                Text(
                                    text = monthName,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Segmented Tabs
            item {
                Surface(
                    color = vaultColors.surfaceContainerLow,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        SegmentTabItem(
                            label = "Tümü",
                            count = allCount,
                            selected = uiState.historyFilterTab == HistoryFilterTab.ALL,
                            badgeBg = vaultColors.surfaceContainer,
                            badgeText = MaterialTheme.colorScheme.onSurfaceVariant,
                            testTag = "history_tab_all",
                            onClick = { onSelectFilterTab(HistoryFilterTab.ALL) },
                            modifier = Modifier.weight(1f)
                        )
                        SegmentTabItem(
                            label = "Gider",
                            count = expenseCount,
                            selected = uiState.historyFilterTab == HistoryFilterTab.EXPENSE,
                            badgeBg = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.3f),
                            badgeText = MaterialTheme.colorScheme.tertiary,
                            testTag = "history_tab_expense",
                            onClick = { onSelectFilterTab(HistoryFilterTab.EXPENSE) },
                            modifier = Modifier.weight(1f)
                        )
                        SegmentTabItem(
                            label = "Gelir",
                            count = incomeCount,
                            selected = uiState.historyFilterTab == HistoryFilterTab.INCOME,
                            badgeBg = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f),
                            badgeText = MaterialTheme.colorScheme.secondary,
                            testTag = "history_tab_income",
                            onClick = { onSelectFilterTab(HistoryFilterTab.INCOME) },
                            modifier = Modifier.weight(1f)
                        )
                        SegmentTabItem(
                            label = "Birikim",
                            count = savingCount,
                            selected = uiState.historyFilterTab == HistoryFilterTab.SAVING,
                            badgeBg = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
                            badgeText = MaterialTheme.colorScheme.primary,
                            testTag = "history_tab_saving",
                            onClick = { onSelectFilterTab(HistoryFilterTab.SAVING) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Total Summary Bar in Active Month
            item {
                val monthLabel = "${VaultFormatters.turkishMonthsFull[uiState.historySelectedMonth]} ${uiState.historySelectedYear}"
                Surface(
                    color = vaultColors.surfaceContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(vaultColors.surfaceContainerHigh),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AccountBalanceWallet,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "$monthLabel NET AKIŞ",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = if (uiState.historyPrivacyMasked) {
                                        "••••••"
                                    } else {
                                        VaultFormatters.formatNetCurrency(monthNetMinor, uiState.preferences.currency)
                                    },
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = ManropeFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (prevMonthDeltaPercent != null) {
                            val positive = prevMonthDeltaPercent >= 0
                            Column(horizontalAlignment = Alignment.End) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = if (positive) Icons.Filled.TrendingUp else Icons.Filled.TrendingDown,
                                        contentDescription = null,
                                        tint = if (positive) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "%${kotlin.math.abs(prevMonthDeltaPercent)}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (positive) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary
                                    )
                                }
                                Text(
                                    text = "Önceki aya göre",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Empty State or Chronological Grouped List
            if (groupedRecords.isEmpty()) {
                item {
                    Surface(
                        color = vaultColors.surfaceContainer,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.History,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = "Bu dönem için kayıt bulunamadı",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Farklı bir ay veya kategori seçebilir ya da sağ alttaki + Yeni Kayıt butonu ile işlem ekleyebilirsiniz.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(groupedRecords, key = { it.first().timestampMillis }) { dayGroup ->
                    val first = dayGroup.first()
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                )
                                Text(
                                    text = VaultFormatters.formatGroupHeader(first.timestampMillis),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = "${dayGroup.size} İşlem",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        dayGroup.forEach { tx ->
                            val isExpanded = expandedCardId == tx.id
                            HistoryRecordCard(
                                transaction = tx,
                                currency = uiState.preferences.currency,
                                privacyMasked = uiState.historyPrivacyMasked,
                                drawerExpanded = isExpanded,
                                onCardClick = { onOpenDetail(tx.id) },
                                onMoreClick = {
                                    expandedCardId = if (isExpanded) null else tx.id
                                },
                                onDetailClick = {
                                    expandedCardId = null
                                    onOpenDetail(tx.id)
                                },
                                onEditClick = {
                                    expandedCardId = null
                                    onEditTransaction(tx)
                                },
                                onDeleteClick = {
                                    pendingDeleteId = tx.id
                                }
                            )
                        }
                    }
                }
            }
        }

        // Bottom Floating Action Button ("+ Yeni Kayıt")
        FloatingActionButton(
            onClick = onNewRecordClick,
            shape = RoundedCornerShape(50),
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 18.dp)
                .testTag("history_new_record_fab")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = "Yeni Kayıt Ekle"
                )
                Text(
                    text = "Yeni Kayıt",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

@Composable
private fun SegmentTabItem(
    label: String,
    count: Int,
    selected: Boolean,
    badgeBg: Color,
    badgeText: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vaultColors = LocalVaultColors.current
    Row(
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(50))
            .background(if (selected) vaultColors.surfaceContainerHigh else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
        Spacer(modifier = Modifier.width(4.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(badgeBg)
                .padding(horizontal = 5.dp, vertical = 1.dp)
        ) {
            Text(
                text = count.toString(),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = badgeText
            )
        }
    }
}

@Composable
private fun HistoryRecordCard(
    transaction: TransactionEntity,
    currency: CurrencyOption,
    privacyMasked: Boolean,
    drawerExpanded: Boolean,
    onCardClick: () -> Unit,
    onMoreClick: () -> Unit,
    onDetailClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val vaultColors = LocalVaultColors.current
    val accentColor = when (transaction.type) {
        RecordType.INCOME -> MaterialTheme.colorScheme.secondary
        RecordType.EXPENSE -> MaterialTheme.colorScheme.tertiary
        RecordType.SAVING -> MaterialTheme.colorScheme.primary
    }
    val accentBg = when (transaction.type) {
        RecordType.INCOME -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.22f)
        RecordType.EXPENSE -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.22f)
        RecordType.SAVING -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f)
    }

    Surface(
        color = vaultColors.surfaceContainer,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onCardClick)
            .testTag("history_card_${transaction.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(accentBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = VaultFormatters.categoryIcon(
                                transaction.category,
                                transaction.type,
                                transaction.title
                            ),
                            contentDescription = transaction.category,
                            tint = accentColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = transaction.title,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(vaultColors.surfaceContainerHigh)
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = transaction.categorySubLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                            Text(
                                text = VaultFormatters.formatTimeOnly(transaction.timestampMillis),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = if (privacyMasked) {
                                "••••••"
                            } else {
                                VaultFormatters.formatSignedCurrency(
                                    transaction.amountMinor,
                                    transaction.type,
                                    currency
                                )
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = accentColor
                        )
                        Text(
                            text = transaction.paymentChannel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }

                    IconButton(
                        onClick = onMoreClick,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("history_card_more_${transaction.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MoreVert,
                            contentDescription = "Hızlı Menü",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = drawerExpanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DrawerActionChip(
                        label = "Detay",
                        icon = Icons.Filled.Visibility,
                        bgColor = vaultColors.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.primary,
                        testTag = "history_drawer_detail_${transaction.id}",
                        onClick = onDetailClick
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    DrawerActionChip(
                        label = "Düzenle",
                        icon = Icons.Filled.Edit,
                        bgColor = vaultColors.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        testTag = "history_drawer_edit_${transaction.id}",
                        onClick = onEditClick
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    DrawerActionChip(
                        label = "Sil",
                        icon = Icons.Filled.Delete,
                        bgColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                        contentColor = MaterialTheme.colorScheme.error,
                        testTag = "history_drawer_delete_${transaction.id}",
                        onClick = onDeleteClick
                    )
                }
            }
        }
    }
}

@Composable
private fun DrawerActionChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    bgColor: Color,
    contentColor: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = contentColor,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = contentColor
        )
    }
}
