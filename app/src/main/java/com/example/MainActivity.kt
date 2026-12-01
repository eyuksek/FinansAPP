package com.example

import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.model.AutoLockOption
import com.example.data.model.RecordType
import com.example.data.model.ThemeModeOption
import com.example.data.model.TransactionEntity
import com.example.security.VaultDeviceSecurity
import com.example.ui.components.QuickAddRecordSheet
import com.example.ui.components.VaultBottomBar
import com.example.ui.components.VaultBrandTopBar
import com.example.ui.components.VaultNavigationRail
import com.example.ui.components.VaultNotificationsSheet
import com.example.ui.components.VaultTab
import com.example.ui.screens.AddExpenseScreen
import com.example.ui.screens.AddIncomeScreen
import com.example.ui.screens.AddSavingScreen
import com.example.ui.screens.AnalysisScreen
import com.example.ui.screens.ExportDataScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.RecordDetailScreen
import com.example.ui.screens.RecordsHistoryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.LocalVaultColors
import com.example.ui.theme.ManropeFontFamily
import com.example.ui.theme.OneVaultTheme
import com.example.viewmodel.VaultViewModel

object VaultRoutes {
    const val ADD_INCOME_BASE = "gelir_ekle"
    const val ADD_INCOME = "gelir_ekle?editId={editId}"
    const val ADD_EXPENSE_BASE = "gider_ekle"
    const val ADD_EXPENSE = "gider_ekle?editId={editId}"
    const val ADD_SAVING_BASE = "birikim_ekle"
    const val ADD_SAVING = "birikim_ekle?editId={editId}"
    const val RECORD_DETAIL_BASE = "kayit_detayi"
    const val RECORD_DETAIL = "kayit_detayi/{id}"
    const val EXPORT_DATA = "veri_disa_aktarma"

    fun addIncome(editId: Long? = null): String =
        if (editId != null) "$ADD_INCOME_BASE?editId=$editId" else ADD_INCOME_BASE

    fun addExpense(editId: Long? = null): String =
        if (editId != null) "$ADD_EXPENSE_BASE?editId=$editId" else ADD_EXPENSE_BASE

    fun addSaving(editId: Long? = null): String =
        if (editId != null) "$ADD_SAVING_BASE?editId=$editId" else ADD_SAVING_BASE

    fun recordDetail(id: Long): String = "$RECORD_DETAIL_BASE/$id"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Prevent OS recent-apps preview / screenshots from exposing private financial figures
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )
        enableEdgeToEdge()
        setContent {
            val viewModel: VaultViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            OneVaultTheme(themeMode = uiState.preferences.themeMode) {
                OneVaultApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun OneVaultApp(
    viewModel: VaultViewModel = viewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val navController = rememberNavController()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val exportStatus by viewModel.exportStatus.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val systemDark = isSystemInDarkTheme()
    val isDarkTheme = when (uiState.preferences.themeMode) {
        ThemeModeOption.SYSTEM -> systemDark
        ThemeModeOption.LIGHT -> false
        ThemeModeOption.DARK -> true
    }

    val canLockWithBiometrics = remember(context) {
        VaultDeviceSecurity.canUseBiometricPrompt(context)
    }
    var isVaultLocked by rememberSaveable {
        mutableStateOf(canLockWithBiometrics && uiState.preferences.biometricEnabled)
    }
    var lastBackgroundAt by remember { mutableStateOf(0L) }
    var lockErrorText by remember { mutableStateOf<String?>(null) }

    // Enforce Auto-Lock when returning from background
    DisposableEffect(lifecycleOwner, uiState.preferences.biometricEnabled, uiState.preferences.autoLock, canLockWithBiometrics) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    lastBackgroundAt = SystemClock.elapsedRealtime()
                }
                Lifecycle.Event.ON_START -> {
                    if (canLockWithBiometrics && uiState.preferences.biometricEnabled && lastBackgroundAt > 0L) {
                        val elapsedMs = SystemClock.elapsedRealtime() - lastBackgroundAt
                        val thresholdMs = when (uiState.preferences.autoLock) {
                            AutoLockOption.IMMEDIATE -> 0L
                            AutoLockOption.ONE_MINUTE -> 60_000L
                            AutoLockOption.FIVE_MINUTES -> 300_000L
                            AutoLockOption.OFF -> Long.MAX_VALUE
                        }
                        if (elapsedMs >= thresholdMs) {
                            isVaultLocked = true
                        }
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Unlock immediately if user preference disables biometric lock
    LaunchedEffect(uiState.preferences.biometricEnabled, canLockWithBiometrics) {
        if (!uiState.preferences.biometricEnabled || !canLockWithBiometrics) {
            isVaultLocked = false
        }
    }

    // Automatically prompt biometric / device PIN when vault locks
    LaunchedEffect(isVaultLocked) {
        if (isVaultLocked && canLockWithBiometrics && uiState.preferences.biometricEnabled) {
            lockErrorText = null
            VaultDeviceSecurity.authenticate(
                context = context,
                onSuccess = {
                    isVaultLocked = false
                    lockErrorText = null
                },
                onFailure = { err ->
                    lockErrorText = err
                }
            )
        } else if (!canLockWithBiometrics) {
            isVaultLocked = false
        }
    }

    var showSearchBar by remember { mutableStateOf(false) }
    var showQuickAddSheet by remember { mutableStateOf(false) }
    var showNotificationsSheet by remember { mutableStateOf(false) }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val currentTab = VaultTab.entries.find { it.route == currentRoute }
    val isTopLevelTab = currentTab != null

    val navigateToTab: (VaultTab) -> Unit = { tab ->
        navController.navigate(tab.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val navigateToEditor: (TransactionEntity) -> Unit = { tx ->
        val route = when (tx.type) {
            RecordType.INCOME -> VaultRoutes.addIncome(tx.id)
            RecordType.EXPENSE -> VaultRoutes.addExpense(tx.id)
            RecordType.SAVING -> VaultRoutes.addSaving(tx.id)
        }
        navController.navigate(route)
    }

    LaunchedEffect(uiState.snackbarMessage) {
        val message = uiState.snackbarMessage
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearMessage()
        }
    }

    if (showQuickAddSheet) {
        QuickAddRecordSheet(
            onDismiss = { showQuickAddSheet = false },
            onSelectType = { type ->
                val route = when (type) {
                    RecordType.INCOME -> VaultRoutes.addIncome()
                    RecordType.EXPENSE -> VaultRoutes.addExpense()
                    RecordType.SAVING -> VaultRoutes.addSaving()
                }
                navController.navigate(route)
            }
        )
    }

    if (showNotificationsSheet) {
        VaultNotificationsSheet(
            totalCount = uiState.transactions.size,
            hideAmountsOnHome = uiState.preferences.hideAmountsOnHome,
            deviceSecurityStatus = uiState.deviceSecurityStatus,
            onDismiss = { showNotificationsSheet = false }
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        val useNavigationRail = maxWidth >= 840.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.surface,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                if (isTopLevelTab) {
                    VaultBrandTopBar(
                        isDarkTheme = isDarkTheme,
                        onToggleTheme = {
                            val next = if (isDarkTheme) ThemeModeOption.LIGHT else ThemeModeOption.DARK
                            viewModel.updateThemeMode(next)
                        },
                        onSearchClick = {
                            showSearchBar = true
                            navigateToTab(VaultTab.HISTORY)
                        },
                        onNotificationsClick = { showNotificationsSheet = true },
                        onProfileClick = { showNotificationsSheet = true }
                    )
                }
            },
            bottomBar = {
                if (currentTab != null && !useNavigationRail) {
                    VaultBottomBar(
                        currentTab = currentTab,
                        onSelectTab = navigateToTab
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (currentTab != null && useNavigationRail) {
                    VaultNavigationRail(
                        currentTab = currentTab,
                        onSelectTab = navigateToTab,
                        modifier = Modifier.fillMaxHeight()
                    )
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    NavHost(
                        navController = navController,
                        startDestination = VaultTab.HOME.route,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        composable(VaultTab.HOME.route) {
                            HomeScreen(
                                uiState = uiState,
                                onAddIncome = { navController.navigate(VaultRoutes.addIncome()) },
                                onAddExpense = { navController.navigate(VaultRoutes.addExpense()) },
                                onAddSaving = { navController.navigate(VaultRoutes.addSaving()) },
                                onNavigateHistory = { navigateToTab(VaultTab.HISTORY) },
                                onNavigateAnalysis = { navigateToTab(VaultTab.ANALYSIS) },
                                onNavigateExport = { navController.navigate(VaultRoutes.EXPORT_DATA) },
                                onTransactionClick = { id ->
                                    navController.navigate(VaultRoutes.recordDetail(id))
                                }
                            )
                        }

                        composable(VaultTab.HISTORY.route) {
                            RecordsHistoryScreen(
                                uiState = uiState,
                                showSearchBar = showSearchBar,
                                onToggleSearchBar = { showSearchBar = !showSearchBar },
                                onSearchQueryChange = viewModel::setHistorySearchQuery,
                                onSelectYear = viewModel::setHistoryYear,
                                onSelectMonth = viewModel::setHistoryMonth,
                                onSelectFilterTab = viewModel::setHistoryFilter,
                                onTogglePrivacy = viewModel::toggleHistoryPrivacyMask,
                                onOpenDetail = { id ->
                                    navController.navigate(VaultRoutes.recordDetail(id))
                                },
                                onEditTransaction = navigateToEditor,
                                onDeleteTransaction = { id -> viewModel.deleteTransaction(id) },
                                onNewRecordClick = { showQuickAddSheet = true }
                            )
                        }

                        composable(VaultTab.ANALYSIS.route) {
                            val summary = remember(uiState) {
                                viewModel.computeAnalysisResult(uiState)
                            }
                            AnalysisScreen(
                                uiState = uiState,
                                summary = summary,
                                onModeChange = viewModel::setAnalysisMode,
                                onYearChange = viewModel::setAnalysisYear,
                                onToggleMonth = viewModel::toggleAnalysisMonth,
                                onClearMonths = viewModel::clearAnalysisMonths,
                                onCustomDatesChange = viewModel::setAnalysisCustomDates,
                                onScopeChange = viewModel::setAnalysisScope,
                                onShowResults = viewModel::showAnalysisResults,
                                onExportClick = { navController.navigate(VaultRoutes.EXPORT_DATA) }
                            )
                        }

                        composable(VaultTab.SETTINGS.route) {
                            SettingsScreen(
                                uiState = uiState,
                                onSelectThemeMode = viewModel::updateThemeMode,
                                onSelectCurrency = viewModel::updateCurrency,
                                onSelectDefaultPeriod = viewModel::updateDefaultPeriod,
                                onSelectFirstDay = viewModel::updateFirstDay,
                                onToggleBiometric = viewModel::toggleBiometric,
                                onToggleHideAmountsOnHome = viewModel::toggleHideAmountsOnHome,
                                onSelectAutoLock = viewModel::updateAutoLock,
                                onNavigateExport = { navController.navigate(VaultRoutes.EXPORT_DATA) },
                                onRestoreBackupUri = { uri -> viewModel.restoreBackup(context, uri) },
                                onResetAllData = viewModel::resetAllData
                            )
                        }

                        composable(
                            route = VaultRoutes.ADD_INCOME,
                            arguments = listOf(
                                navArgument("editId") {
                                    type = NavType.LongType
                                    defaultValue = -1L
                                }
                            )
                        ) { entry ->
                            val editId = entry.arguments?.getLong("editId") ?: -1L
                            val existing = remember(editId, uiState.transactions) {
                                if (editId > 0L) uiState.transactions.find { it.id == editId } else null
                            }
                            AddIncomeScreen(
                                currency = uiState.preferences.currency,
                                existingTransaction = existing,
                                onBack = { navController.popBackStack() },
                                onSave = { entity ->
                                    viewModel.saveTransaction(entity) {
                                        viewModel.showMessage(
                                            if (entity.id > 0L) "Gelir kaydı güncellendi." else "Gelir kaydı kasaya eklendi."
                                        )
                                        navController.popBackStack()
                                    }
                                }
                            )
                        }

                        composable(
                            route = VaultRoutes.ADD_EXPENSE,
                            arguments = listOf(
                                navArgument("editId") {
                                    type = NavType.LongType
                                    defaultValue = -1L
                                }
                            )
                        ) { entry ->
                            val editId = entry.arguments?.getLong("editId") ?: -1L
                            val existing = remember(editId, uiState.transactions) {
                                if (editId > 0L) uiState.transactions.find { it.id == editId } else null
                            }
                            AddExpenseScreen(
                                currency = uiState.preferences.currency,
                                existingTransaction = existing,
                                onBack = { navController.popBackStack() },
                                onSave = { entity ->
                                    viewModel.saveTransaction(entity) {
                                        viewModel.showMessage(
                                            if (entity.id > 0L) "Gider kaydı güncellendi." else "Gider kaydı kasaya eklendi."
                                        )
                                        navController.popBackStack()
                                    }
                                }
                            )
                        }

                        composable(
                            route = VaultRoutes.ADD_SAVING,
                            arguments = listOf(
                                navArgument("editId") {
                                    type = NavType.LongType
                                    defaultValue = -1L
                                }
                            )
                        ) { entry ->
                            val editId = entry.arguments?.getLong("editId") ?: -1L
                            val existing = remember(editId, uiState.transactions) {
                                if (editId > 0L) uiState.transactions.find { it.id == editId } else null
                            }
                            AddSavingScreen(
                                currency = uiState.preferences.currency,
                                existingTransaction = existing,
                                onBack = { navController.popBackStack() },
                                onSave = { entity ->
                                    viewModel.saveTransaction(entity) {
                                        viewModel.showMessage(
                                            if (entity.id > 0L) "Birikim kaydı güncellendi." else "Birikim kaydı kasaya eklendi."
                                        )
                                        navController.popBackStack()
                                    }
                                }
                            )
                        }

                        composable(
                            route = VaultRoutes.RECORD_DETAIL,
                            arguments = listOf(
                                navArgument("id") { type = NavType.LongType }
                            )
                        ) { entry ->
                            val id = entry.arguments?.getLong("id") ?: -1L
                            val transaction by viewModel.observeTransaction(id)
                                .collectAsStateWithLifecycle(
                                    initialValue = uiState.transactions.find { it.id == id }
                                )
                            RecordDetailScreen(
                                transaction = transaction,
                                currency = uiState.preferences.currency,
                                onBack = { navController.popBackStack() },
                                onEdit = navigateToEditor,
                                onDeleteConfirm = { deleteId ->
                                    viewModel.deleteTransaction(deleteId)
                                    navController.popBackStack()
                                }
                            )
                        }

                        composable(VaultRoutes.EXPORT_DATA) {
                            ExportDataScreen(
                                uiState = uiState,
                                exportResult = exportStatus,
                                onBack = {
                                    viewModel.clearExportStatus()
                                    navController.popBackStack()
                                },
                                onTriggerExport = { scope, month, year, startMs, endMs, format, onReady ->
                                    viewModel.performExport(
                                        context = context,
                                        scope = scope,
                                        selectedMonthZeroBased = month,
                                        selectedYear = year,
                                        customStartMillis = startMs,
                                        customEndMillis = endMs,
                                        format = format,
                                        onReady = onReady
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }

        if (isVaultLocked) {
            VaultLockOverlay(
                deviceName = uiState.deviceSecurityStatus.deviceDisplayName,
                errorMessage = lockErrorText,
                onUnlockClick = {
                    lockErrorText = null
                    VaultDeviceSecurity.authenticate(
                        context = context,
                        onSuccess = {
                            isVaultLocked = false
                            lockErrorText = null
                        },
                        onFailure = { err ->
                            lockErrorText = err
                        }
                    )
                }
            )
        }
    }
}

@Composable
private fun VaultLockOverlay(
    deviceName: String,
    errorMessage: String?,
    onUnlockClick: () -> Unit
) {
    val vaultColors = LocalVaultColors.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = vaultColors.surfaceContainerLow,
            shape = RoundedCornerShape(24.dp),
            tonalElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = "Kasa Kilitli",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(34.dp)
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "OneVault Kilitli",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = ManropeFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "$deviceName üzerinde yerel olarak korunan kasanızı açmak için kimliğinizi doğrulayın.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }

                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center
                    )
                }

                Button(
                    onClick = onUnlockClick,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("vault_unlock_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Fingerprint,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Parmak İzi / PIN ile Aç",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}
