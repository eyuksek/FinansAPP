package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.EnhancedEncryption
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.data.repository.ExportFormat
import com.example.data.repository.ExportResult
import com.example.ui.components.VaultDatePickerDialog
import com.example.ui.components.VaultStackTopBar
import com.example.ui.theme.LocalVaultColors
import com.example.ui.theme.ManropeFontFamily
import com.example.util.VaultFormatters
import com.example.viewmodel.ExportScope
import com.example.viewmodel.VaultUiState
import java.util.Calendar

@Composable
fun ExportDataScreen(
    uiState: VaultUiState,
    exportResult: ExportResult?,
    onBack: () -> Unit,
    onTriggerExport: (
        scope: ExportScope,
        selectedMonthZeroBased: Int,
        selectedYear: Int,
        customStartMillis: Long,
        customEndMillis: Long,
        format: ExportFormat,
        onReady: (ExportResult) -> Unit
    ) -> Unit
) {
    val context = LocalContext.current
    val vaultColors = LocalVaultColors.current

    val nowCal = remember { Calendar.getInstance() }
    val currentYear = remember(nowCal) { nowCal.get(Calendar.YEAR) }
    val currentMonth = remember(nowCal) { nowCal.get(Calendar.MONTH) }
    val availableYears = remember(uiState.transactions, currentYear) {
        val base = (currentYear downTo (currentYear - 4)).toSet()
        val fromData = uiState.transactions.map { VaultFormatters.yearOf(it.timestampMillis) }
        (base + fromData).sortedDescending()
    }

    var selectedScope by remember { mutableStateOf(ExportScope.ALL) }
    var selectedMonth by remember { mutableIntStateOf(currentMonth) }
    var selectedYear by remember { mutableIntStateOf(currentYear) }
    var customStartMillis by remember {
        mutableLongStateOf(
            Calendar.getInstance().apply {
                set(currentYear, currentMonth, 1, 0, 0, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        )
    }
    var customEndMillis by remember {
        mutableLongStateOf(
            Calendar.getInstance().apply {
                set(currentYear, currentMonth, getActualMaximum(Calendar.DAY_OF_MONTH), 23, 59, 59)
                set(Calendar.MILLISECOND, 999)
            }.timeInMillis
        )
    }
    var selectedFormat by remember { mutableStateOf(ExportFormat.CSV) }
    var isExporting by remember { mutableStateOf(false) }

    var pickStart by remember { mutableStateOf(false) }
    var pickEnd by remember { mutableStateOf(false) }

    if (pickStart) {
        VaultDatePickerDialog(
            initialMillis = customStartMillis,
            onDismiss = { pickStart = false },
            onDateSelected = {
                customStartMillis = it
                pickStart = false
            }
        )
    }
    if (pickEnd) {
        VaultDatePickerDialog(
            initialMillis = customEndMillis,
            onDismiss = { pickEnd = false },
            onDateSelected = {
                customEndMillis = it
                pickEnd = false
            }
        )
    }

    val monthCount = remember(uiState.transactions, selectedMonth, selectedYear) {
        uiState.transactions.count {
            VaultFormatters.yearOf(it.timestampMillis) == selectedYear &&
                VaultFormatters.monthOf(it.timestampMillis) == selectedMonth
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            VaultStackTopBar(
                title = "Veri Dışa Aktarma",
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
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Header Area
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(vaultColors.surfaceContainerHigh)
                                .padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Security,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "GİZLİ • CİHAZ İÇİ ÜRETİM",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = "Dışa Aktarma",
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontFamily = ManropeFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Finansal kayıtlarınızı yedekleyin veya analiz araçlarına anında aktarın.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Timeframe Scope Options
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Zaman Aralığı Kapsamı",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "4 Seçenek",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        // 1. Tüm Veriler
                        ExportScopeCard(
                            title = "Tüm Verileri Dışa Aktar",
                            subtitle = "Tüm geçmiş gelir, gider ve birikim hareketleri (${uiState.transactions.size} Kayıt)",
                            icon = Icons.Filled.Storage,
                            selected = selectedScope == ExportScope.ALL,
                            testTag = "export_scope_all",
                            onClick = { selectedScope = ExportScope.ALL }
                        )

                        // 2. Seçilen Ay
                        Surface(
                            color = vaultColors.surfaceContainerLow,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                ExportScopeRowContent(
                                    title = "Seçilen Ayı Dışa Aktar",
                                    subtitle = "${VaultFormatters.turkishMonthsFull[selectedMonth]} $selectedYear • $monthCount İşlem",
                                    icon = Icons.Filled.CalendarMonth,
                                    selected = selectedScope == ExportScope.SELECTED_MONTH,
                                    testTag = "export_scope_month",
                                    onClick = { selectedScope = ExportScope.SELECTED_MONTH }
                                )
                                AnimatedVisibility(visible = selectedScope == ExportScope.SELECTED_MONTH) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            availableYears.forEach { yr ->
                                                val isSelYear = selectedYear == yr
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(50))
                                                        .background(
                                                            if (isSelYear) MaterialTheme.colorScheme.primaryContainer
                                                            else vaultColors.surfaceContainerHigh
                                                        )
                                                        .clickable { selectedYear = yr }
                                                        .padding(horizontal = 12.dp, vertical = 5.dp)
                                                ) {
                                                    Text(
                                                        text = yr.toString(),
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontWeight = if (isSelYear) FontWeight.Bold else FontWeight.Medium
                                                        ),
                                                        color = if (isSelYear) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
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
                                            VaultFormatters.turkishMonthsFull.indices.forEach { m ->
                                                val isSelected = selectedMonth == m
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(50))
                                                        .background(
                                                            if (isSelected) MaterialTheme.colorScheme.primary
                                                            else vaultColors.surfaceContainerHigh
                                                        )
                                                        .clickable { selectedMonth = m }
                                                        .padding(horizontal = 14.dp, vertical = 7.dp)
                                                ) {
                                                    Text(
                                                        text = "${VaultFormatters.turkishMonthsFull[m]} $selectedYear",
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                                        ),
                                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // 3. Seçilen Yıl
                        Surface(
                            color = vaultColors.surfaceContainerLow,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                ExportScopeRowContent(
                                    title = "Seçilen Yılı Dışa Aktar",
                                    subtitle = "$selectedYear Yılı • Mali Konsolidasyon",
                                    icon = Icons.Filled.CalendarToday,
                                    selected = selectedScope == ExportScope.SELECTED_YEAR,
                                    testTag = "export_scope_year",
                                    onClick = { selectedScope = ExportScope.SELECTED_YEAR }
                                )
                                AnimatedVisibility(visible = selectedScope == ExportScope.SELECTED_YEAR) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState())
                                            .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        availableYears.forEach { yr ->
                                            val isSelected = selectedYear == yr
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(50))
                                                    .background(
                                                        if (isSelected) MaterialTheme.colorScheme.primary
                                                        else vaultColors.surfaceContainerHigh
                                                    )
                                                    .clickable { selectedYear = yr }
                                                    .padding(horizontal = 16.dp, vertical = 7.dp)
                                            ) {
                                                Text(
                                                    text = yr.toString(),
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                                    ),
                                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // 4. Belirli Tarih Aralığı
                        Surface(
                            color = vaultColors.surfaceContainerLow,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                ExportScopeRowContent(
                                    title = "Belirli Tarih Aralığı",
                                    subtitle = "Özelleştirilmiş başlangıç ve bitiş tarihi",
                                    icon = Icons.Filled.DateRange,
                                    selected = selectedScope == ExportScope.CUSTOM_RANGE,
                                    testTag = "export_scope_custom",
                                    onClick = { selectedScope = ExportScope.CUSTOM_RANGE }
                                )
                                AnimatedVisibility(visible = selectedScope == ExportScope.CUSTOM_RANGE) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(vaultColors.surfaceContainerHigh)
                                                .clickable { pickStart = true }
                                                .padding(12.dp)
                                        ) {
                                            Text(
                                                text = "Başlangıç",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = VaultFormatters.formatShortDate(customStartMillis),
                                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(vaultColors.surfaceContainerHigh)
                                                .clickable { pickEnd = true }
                                                .padding(12.dp)
                                        ) {
                                            Text(
                                                text = "Bitiş",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = VaultFormatters.formatShortDate(customEndMillis),
                                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Format Selector Cards
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Dosya Formatı",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "UTF-8 Destekli",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FormatCard(
                                title = "CSV",
                                ext = ".csv",
                                subtitle = "Ham Tablo",
                                icon = Icons.Filled.TableChart,
                                iconColor = MaterialTheme.colorScheme.primary,
                                selected = selectedFormat == ExportFormat.CSV,
                                testTag = "export_format_csv",
                                onClick = { selectedFormat = ExportFormat.CSV },
                                modifier = Modifier.weight(1f)
                            )
                            FormatCard(
                                title = "Excel",
                                ext = ".xls",
                                subtitle = "Biçimli Tablo",
                                icon = Icons.Filled.Analytics,
                                iconColor = MaterialTheme.colorScheme.secondary,
                                selected = selectedFormat == ExportFormat.EXCEL,
                                testTag = "export_format_excel",
                                onClick = { selectedFormat = ExportFormat.EXCEL },
                                modifier = Modifier.weight(1f)
                            )
                            FormatCard(
                                title = "JSON",
                                ext = ".json",
                                subtitle = "Geliştirici & Yedek",
                                icon = Icons.Filled.Code,
                                iconColor = MaterialTheme.colorScheme.tertiary,
                                selected = selectedFormat == ExportFormat.JSON,
                                testTag = "export_format_json",
                                onClick = { selectedFormat = ExportFormat.JSON },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Security Note Card
                item {
                    Surface(
                        color = vaultColors.surfaceContainerLow,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(vaultColors.surfaceContainerHighest),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.EnhancedEncryption,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Cihaz İçi AES-256 Şifreleme",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Verileriniz tamamen cihazınızda şifrelenerek üretilir; üçüncü taraf sunuculara veya harici analitik ağlarına iletilmez.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Primary Export CTA
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                if (isExporting) return@Button
                                isExporting = true
                                onTriggerExport(
                                    selectedScope,
                                    selectedMonth,
                                    selectedYear,
                                    customStartMillis,
                                    customEndMillis,
                                    selectedFormat
                                ) { result ->
                                    isExporting = false
                                    runCatching {
                                        val uri = FileProvider.getUriForFile(
                                            context,
                                            "${context.packageName}.fileprovider",
                                            result.file
                                        )
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = selectedFormat.mimeType
                                            putExtra(Intent.EXTRA_STREAM, uri)
                                            putExtra(Intent.EXTRA_SUBJECT, "OneVault Finansal Dışa Aktarım")
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(
                                            Intent.createChooser(shareIntent, "Dışa Aktarılan Dosyayı Paylaş")
                                        )
                                    }
                                }
                            },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .testTag("export_trigger_button")
                        ) {
                            if (isExporting) {
                                CircularProgressIndicator(
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Paketleniyor...",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.IosShare,
                                    contentDescription = null,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Dosyayı Oluştur ve Dışa Aktar",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }

                        AnimatedVisibility(visible = exportResult != null) {
                            exportResult?.let { res ->
                                val sizeKb = String.format(java.util.Locale.US, "%.1f KB", res.sizeBytes / 1024.0)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Verified,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Dışa aktarma paketi hazırlandı (${res.recordCount} kayıt • $sizeKb)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.secondary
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

@Composable
private fun ExportScopeCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val vaultColors = LocalVaultColors.current
    Surface(
        color = vaultColors.surfaceContainerLow,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        ExportScopeRowContent(
            title = title,
            subtitle = subtitle,
            icon = icon,
            selected = selected,
            testTag = testTag,
            onClick = onClick
        )
    }
}

@Composable
private fun ExportScopeRowContent(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val vaultColors = LocalVaultColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(16.dp)
            .testTag(testTag),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(vaultColors.surfaceContainerHigh),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(21.dp)
                )
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(
                    if (selected) MaterialTheme.colorScheme.primary
                    else vaultColors.surfaceContainerHighest
                ),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = "Seçili",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun FormatCard(
    title: String,
    ext: String,
    subtitle: String,
    icon: ImageVector,
    iconColor: Color,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vaultColors = LocalVaultColors.current
    Surface(
        color = if (selected) vaultColors.surfaceContainerHigh else vaultColors.surfaceContainerLow,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (selected) vaultColors.surfaceContainerHighest else vaultColors.surfaceContainerHigh),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = if (selected) MaterialTheme.colorScheme.primary else iconColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = ext,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
