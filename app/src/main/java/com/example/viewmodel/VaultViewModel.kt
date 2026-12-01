package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.VaultDatabase
import com.example.data.model.AutoLockOption
import com.example.data.model.CurrencyOption
import com.example.data.model.DefaultPeriodOption
import com.example.data.model.FirstDayOption
import com.example.data.model.RecordType
import com.example.data.model.ThemeModeOption
import com.example.data.model.TransactionEntity
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.ExportFormat
import com.example.data.repository.ExportResult
import com.example.data.repository.VaultRepository
import com.example.security.DeviceSecurityStatus
import com.example.security.VaultDeviceSecurity
import com.example.util.VaultFormatters
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar

enum class HistoryFilterTab { ALL, EXPENSE, INCOME, SAVING }

enum class AnalysisRangeMode { MATRIX, CUSTOM_RANGE }

enum class ExportScope { ALL, SELECTED_MONTH, SELECTED_YEAR, CUSTOM_RANGE }

data class CategoryBreakdownItem(
    val label: String,
    val amountMinor: Long,
    val percentage: Float,
    val colorRole: Int // 0=tertiary, 1=primary, 2=secondary, 3=surfaceBright, 4=outline
)

private fun currentYear(): Int = Calendar.getInstance().get(Calendar.YEAR)

private fun currentMonth(): Int = Calendar.getInstance().get(Calendar.MONTH)

private fun currentMonthStartMillis(): Long = Calendar.getInstance().apply {
    set(Calendar.DAY_OF_MONTH, 1)
    set(Calendar.HOUR_OF_DAY, 0)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
}.timeInMillis

private fun currentMonthEndMillis(): Long = Calendar.getInstance().apply {
    set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
    set(Calendar.HOUR_OF_DAY, 23)
    set(Calendar.MINUTE, 59)
    set(Calendar.SECOND, 59)
    set(Calendar.MILLISECOND, 999)
}.timeInMillis

data class AnalysisSelectionState(
    val mode: AnalysisRangeMode = AnalysisRangeMode.MATRIX,
    val selectedYear: Int = currentYear(),
    val selectedMonths: Set<Int> = setOf(currentMonth()),
    val customStartMillis: Long = currentMonthStartMillis(),
    val customEndMillis: Long = currentMonthEndMillis(),
    val includeIncome: Boolean = true,
    val includeExpense: Boolean = true,
    val includeSaving: Boolean = true,
    val showResults: Boolean = false
)

data class AnalysisResultSummary(
    val rangeTitle: String,
    val monthCountLabel: String,
    val totalIncomeMinor: Long,
    val incomeCount: Int,
    val totalExpenseMinor: Long,
    val expenseCount: Int,
    val totalSavingMinor: Long,
    val savingCategories: List<String>,
    val netDifferenceMinor: Long,
    val freeCashFlowMinor: Long,
    val savingsRatePercent: Float,
    val expenseBreakdown: List<CategoryBreakdownItem>
)

data class VaultUiState(
    val transactions: List<TransactionEntity> = emptyList(),
    val preferences: UserPreferences = UserPreferences(),
    val historySelectedYear: Int = currentYear(),
    val historySelectedMonth: Int = currentMonth(),
    val historyFilterTab: HistoryFilterTab = HistoryFilterTab.ALL,
    val historyPrivacyMasked: Boolean = false,
    val historySearchQuery: String = "",
    val analysisSelection: AnalysisSelectionState = AnalysisSelectionState(),
    val deviceSecurityStatus: DeviceSecurityStatus = DeviceSecurityStatus(
        deviceDisplayName = VaultDeviceSecurity.deviceName(),
        isHardwareKeyBound = false,
        isDeviceSecureLockSet = false,
        installationTag = ""
    ),
    val snackbarMessage: String? = null
)

class VaultViewModel(application: Application) : AndroidViewModel(application) {
    private val db = VaultDatabase.getInstance(application)
    private val repository = VaultRepository(db.transactionDao())
    private val prefsRepo = UserPreferencesRepository(application)
    private val deviceSecurity = VaultDeviceSecurity.ensureDeviceBinding(application)

    private val _historyYear = MutableStateFlow(currentYear())
    private val _historyMonth = MutableStateFlow(currentMonth())
    private val _historyFilter = MutableStateFlow(HistoryFilterTab.ALL)
    private val _historyPrivacyMasked = MutableStateFlow(false)
    private val _historySearch = MutableStateFlow("")
    private val _analysisSelection = MutableStateFlow(AnalysisSelectionState())
    private val _snackbarMessage = MutableStateFlow<String?>(null)

    private val _exportStatus = MutableStateFlow<ExportResult?>(null)
    val exportStatus: StateFlow<ExportResult?> = _exportStatus.asStateFlow()

    val uiState: StateFlow<VaultUiState> = combine(
        repository.allTransactions,
        prefsRepo.preferencesFlow,
        _historyYear,
        _historyMonth,
        _historyFilter,
        _historyPrivacyMasked,
        _historySearch,
        _analysisSelection,
        _snackbarMessage
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        VaultUiState(
            transactions = values[0] as List<TransactionEntity>,
            preferences = values[1] as UserPreferences,
            historySelectedYear = values[2] as Int,
            historySelectedMonth = values[3] as Int,
            historyFilterTab = values[4] as HistoryFilterTab,
            historyPrivacyMasked = values[5] as Boolean,
            historySearchQuery = values[6] as String,
            analysisSelection = values[7] as AnalysisSelectionState,
            deviceSecurityStatus = deviceSecurity,
            snackbarMessage = values[8] as String?
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = VaultUiState(deviceSecurityStatus = deviceSecurity)
    )

    fun observeTransaction(id: Long) = repository.observeTransaction(id)

    suspend fun getTransactionOnce(id: Long): TransactionEntity? =
        repository.getTransactionOnce(id)

    fun setHistoryYear(year: Int) {
        _historyYear.value = year
    }

    fun setHistoryMonth(monthZeroBased: Int) {
        _historyMonth.value = monthZeroBased
    }

    fun setHistoryFilter(tab: HistoryFilterTab) {
        _historyFilter.value = tab
    }

    fun toggleHistoryPrivacyMask() {
        _historyPrivacyMasked.update { !it }
    }

    fun setHistorySearchQuery(query: String) {
        _historySearch.value = query
    }

    fun saveTransaction(entity: TransactionEntity, onComplete: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val savedId = repository.saveTransaction(entity)
            // Automatically switch history period to the saved transaction's month/year so it's immediately visible
            _historyYear.value = VaultFormatters.yearOf(entity.timestampMillis)
            _historyMonth.value = VaultFormatters.monthOf(entity.timestampMillis)
            onComplete(savedId)
        }
    }

    fun deleteTransaction(id: Long, message: String = "Kayıt silindi ve analizler güncellendi.") {
        viewModelScope.launch {
            repository.deleteTransaction(id)
            _snackbarMessage.value = message
        }
    }

    // Analysis Selection Actions
    fun setAnalysisMode(mode: AnalysisRangeMode) {
        _analysisSelection.update { it.copy(mode = mode) }
    }

    fun setAnalysisYear(year: Int) {
        _analysisSelection.update { it.copy(selectedYear = year) }
    }

    fun toggleAnalysisMonth(monthIndex: Int) {
        _analysisSelection.update { state ->
            val updated = state.selectedMonths.toMutableSet()
            if (updated.contains(monthIndex)) {
                updated.remove(monthIndex)
            } else {
                updated.add(monthIndex)
            }
            state.copy(selectedMonths = updated)
        }
    }

    fun clearAnalysisMonths() {
        _analysisSelection.update { it.copy(selectedMonths = emptySet()) }
    }

    fun setAnalysisCustomDates(startMillis: Long, endMillis: Long) {
        _analysisSelection.update {
            it.copy(customStartMillis = startMillis, customEndMillis = endMillis)
        }
    }

    fun setAnalysisScope(
        includeIncome: Boolean? = null,
        includeExpense: Boolean? = null,
        includeSaving: Boolean? = null
    ) {
        _analysisSelection.update {
            it.copy(
                includeIncome = includeIncome ?: it.includeIncome,
                includeExpense = includeExpense ?: it.includeExpense,
                includeSaving = includeSaving ?: it.includeSaving
            )
        }
    }

    fun showAnalysisResults(show: Boolean) {
        _analysisSelection.update { it.copy(showResults = show) }
    }

    fun computeAnalysisResult(state: VaultUiState): AnalysisResultSummary {
        val sel = state.analysisSelection
        val filtered = state.transactions.filter { tx ->
            val inTimeRange = if (sel.mode == AnalysisRangeMode.MATRIX) {
                val txYear = VaultFormatters.yearOf(tx.timestampMillis)
                val txMonth = VaultFormatters.monthOf(tx.timestampMillis)
                txYear == sel.selectedYear && sel.selectedMonths.contains(txMonth)
            } else {
                tx.timestampMillis in sel.customStartMillis..sel.customEndMillis
            }
            if (!inTimeRange) return@filter false
            when (tx.type) {
                RecordType.INCOME -> sel.includeIncome
                RecordType.EXPENSE -> sel.includeExpense
                RecordType.SAVING -> sel.includeSaving
            }
        }

        val incomes = filtered.filter { it.type == RecordType.INCOME }
        val expenses = filtered.filter { it.type == RecordType.EXPENSE }
        val savings = filtered.filter { it.type == RecordType.SAVING }

        val totalIncome = incomes.sumOf { it.amountMinor }
        val totalExpense = expenses.sumOf { it.amountMinor }
        val totalSaving = savings.sumOf { it.amountMinor }
        val netDiff = totalIncome - totalExpense
        val freeCash = totalIncome - totalExpense - totalSaving

        val savingsRate = if (totalIncome > 0L) {
            ((netDiff.toDouble() / totalIncome.toDouble()) * 100.0)
                .toFloat()
                .coerceIn(0f, 100f)
        } else {
            0f
        }

        val rangeTitle = if (sel.mode == AnalysisRangeMode.MATRIX) {
            val sorted = sel.selectedMonths.sorted()
            when {
                sorted.isEmpty() -> "${sel.selectedYear} (Seçim Yok)"
                sorted.size == 1 -> "${VaultFormatters.turkishMonthsFull[sorted.first()]} ${sel.selectedYear}"
                else -> {
                    val first = VaultFormatters.turkishMonthsFull[sorted.first()]
                    val last = VaultFormatters.turkishMonthsFull[sorted.last()]
                    "$first – $last ${sel.selectedYear}"
                }
            }
        } else {
            "${VaultFormatters.formatShortDate(sel.customStartMillis)} – ${VaultFormatters.formatShortDate(sel.customEndMillis)}"
        }

        val countLabel = if (sel.mode == AnalysisRangeMode.MATRIX) {
            "(${sel.selectedMonths.size} Ay)"
        } else {
            "(Özel Aralık)"
        }

        val savingCats = savings.map { it.category }.distinct().ifEmpty { listOf("Altın", "Borsa", "Mevduat") }

        // Group expenses into top breakdown buckets
        val groupedExpenses = expenses.groupBy { expenseBucketLabel(it.category) }
            .mapValues { (_, list) -> list.sumOf { it.amountMinor } }
            .entries
            .sortedByDescending { it.value }

        val breakdown = if (totalExpense > 0L) {
            groupedExpenses.take(5).mapIndexed { idx, entry ->
                val pct = ((entry.value.toDouble() / totalExpense.toDouble()) * 100.0).toFloat()
                CategoryBreakdownItem(
                    label = entry.key,
                    amountMinor = entry.value,
                    percentage = pct,
                    colorRole = idx.coerceAtMost(4)
                )
            }
        } else {
            emptyList()
        }

        return AnalysisResultSummary(
            rangeTitle = rangeTitle,
            monthCountLabel = countLabel,
            totalIncomeMinor = totalIncome,
            incomeCount = incomes.size,
            totalExpenseMinor = totalExpense,
            expenseCount = expenses.size,
            totalSavingMinor = totalSaving,
            savingCategories = savingCats,
            netDifferenceMinor = netDiff,
            freeCashFlowMinor = freeCash,
            savingsRatePercent = savingsRate,
            expenseBreakdown = breakdown
        )
    }

    private fun expenseBucketLabel(category: String): String = when (category) {
        "Kira" -> "Konut & Kira"
        "Market" -> "Market & Gıda"
        "Fatura" -> "Faturalar & Aidat"
        "Ulaşım" -> "Ulaşım & Yakıt"
        else -> "Diğer Harcamalar"
    }

    // Export & Import
    fun filterRecordsForExport(
        all: List<TransactionEntity>,
        scope: ExportScope,
        selectedMonthZeroBased: Int,
        selectedYear: Int,
        customStartMillis: Long,
        customEndMillis: Long
    ): List<TransactionEntity> {
        return when (scope) {
            ExportScope.ALL -> all
            ExportScope.SELECTED_MONTH -> all.filter {
                VaultFormatters.yearOf(it.timestampMillis) == selectedYear &&
                    VaultFormatters.monthOf(it.timestampMillis) == selectedMonthZeroBased
            }
            ExportScope.SELECTED_YEAR -> all.filter {
                VaultFormatters.yearOf(it.timestampMillis) == selectedYear
            }
            ExportScope.CUSTOM_RANGE -> all.filter {
                it.timestampMillis in customStartMillis..customEndMillis
            }
        }
    }

    fun performExport(
        context: Context,
        scope: ExportScope,
        selectedMonthZeroBased: Int,
        selectedYear: Int,
        customStartMillis: Long,
        customEndMillis: Long,
        format: ExportFormat,
        onReady: (ExportResult) -> Unit
    ) {
        viewModelScope.launch {
            val all = repository.getAllTransactionsOnce()
            val filtered = filterRecordsForExport(
                all = all,
                scope = scope,
                selectedMonthZeroBased = selectedMonthZeroBased,
                selectedYear = selectedYear,
                customStartMillis = customStartMillis,
                customEndMillis = customEndMillis
            )
            val result = repository.exportTransactions(
                context = context,
                records = filtered,
                format = format,
                currencySymbol = uiState.value.preferences.currency.symbol
            )
            _exportStatus.value = result
            onReady(result)
        }
    }

    fun clearExportStatus() {
        _exportStatus.value = null
    }

    fun restoreBackup(context: Context, uri: Uri) {
        viewModelScope.launch {
            runCatching {
                repository.importJsonBackup(context, uri)
            }.onSuccess { count ->
                _snackbarMessage.value = "$count kayıt yedekten başarıyla geri yüklendi."
            }.onFailure {
                _snackbarMessage.value = "Yedek dosyası okunamadı. Geçerli bir OneVault JSON dosyası seçin."
            }
        }
    }

    fun resetAllData() {
        viewModelScope.launch {
            repository.clearAllTransactions()
            _snackbarMessage.value = "Cihazdaki tüm finansal kayıtlar kalıcı olarak silindi."
        }
    }

    fun restoreDemoData() {
        viewModelScope.launch {
            repository.clearAllTransactions()
            VaultDatabase.initialSeedData().forEach { repository.saveTransaction(it) }
            _snackbarMessage.value = "Örnek kasa verileri yeniden yüklendi."
        }
    }

    // Settings updates
    fun updateThemeMode(option: ThemeModeOption) {
        viewModelScope.launch { prefsRepo.setThemeMode(option) }
    }

    fun updateCurrency(option: CurrencyOption) {
        viewModelScope.launch { prefsRepo.setCurrency(option) }
    }

    fun updateDefaultPeriod(option: DefaultPeriodOption) {
        viewModelScope.launch {
            prefsRepo.setDefaultPeriod(option)
            val nowMonth = currentMonth()
            when (option) {
                DefaultPeriodOption.MONTHLY -> _analysisSelection.update {
                    it.copy(mode = AnalysisRangeMode.MATRIX, selectedMonths = setOf(nowMonth))
                }
                DefaultPeriodOption.QUARTERLY -> _analysisSelection.update {
                    val months = setOf(nowMonth, (nowMonth + 11) % 12, (nowMonth + 10) % 12)
                    it.copy(mode = AnalysisRangeMode.MATRIX, selectedMonths = months)
                }
                DefaultPeriodOption.YEARLY -> _analysisSelection.update {
                    it.copy(mode = AnalysisRangeMode.MATRIX, selectedMonths = (0..11).toSet())
                }
            }
        }
    }

    fun updateFirstDay(option: FirstDayOption) {
        viewModelScope.launch { prefsRepo.setFirstDayOfWeek(option) }
    }

    fun toggleBiometric(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setBiometricEnabled(enabled) }
    }

    fun toggleHideAmountsOnHome(hidden: Boolean) {
        viewModelScope.launch { prefsRepo.setHideAmountsOnHome(hidden) }
    }

    fun updateAutoLock(option: AutoLockOption) {
        viewModelScope.launch { prefsRepo.setAutoLock(option) }
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun clearMessage() {
        _snackbarMessage.value = null
    }
}
