package com.example

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.DailyOpsAiViewModel
import com.example.ai.configureAppCheck
import com.example.auth.findActivity
import com.example.auth.signOut
import com.example.data.backup.BackupSnapshotCodec
import com.example.data.backup.DriveAuthOutcome
import com.example.data.backup.GoogleDriveBackupManager
import com.example.data.model.CustomerIdentityUtils
import com.example.data.model.CustomerOrder
import com.example.data.model.CustomerProfile
import com.example.data.model.DailyExpense
import com.example.data.model.DailyProductionLog
import com.example.data.model.DashboardSearchAction
import com.example.data.model.DashboardSearchSection
import com.example.data.model.DateKeyUtils
import com.example.data.model.DeliveryRecord
import com.example.data.model.DeliveryStatus
import com.example.data.model.ItemCatalogUtils
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentStatus
import com.example.data.model.ProductionBatch
import com.example.data.model.ProductionQcSyncHelper
import com.example.data.model.QcItemReadySummary
import com.example.data.model.QcRecord
import com.example.data.model.RawMaterialBalanceSummary
import com.example.data.model.RawMaterialEntry
import com.example.data.model.RawMaterialEntryType
import com.example.data.model.RegularPriceItem
import com.example.data.repository.DailyOpsRepository
import com.example.notifications.DeliveryNotificationHelper
import com.example.notifications.DeliveryReminderPrefs
import com.example.notifications.DeliveryReminderScheduler
import com.example.reports.ReportDataBuilder
import com.example.reports.ReportMode
import com.example.ui.components.DailyOpsSidebarContent
import com.example.ui.components.DailyOpsTopHeader
import com.example.ui.components.DashboardUniversalSearchSection
import com.example.ui.components.DateNavigatorBar
import com.example.ui.components.SearchFieldBar
import com.example.ui.components.SidebarDestination
import com.example.ui.components.SpaceCyberBackdrop
import com.example.ui.components.VaultSecurityPrefs
import com.example.ui.screens.AiToolsDashboardScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BankMobileStatementScreen
import com.example.ui.screens.CustomersScreen
import com.example.ui.screens.DailyProductionScreen
import com.example.ui.screens.DeliveryScreen
import com.example.ui.screens.DueListScreen
import com.example.ui.screens.ItemsScreen
import com.example.ui.screens.OrdersScreen
import com.example.ui.screens.OverviewScreen
import com.example.ui.screens.ProductionScreen
import com.example.ui.screens.RawMaterialScreen
import com.example.ui.screens.RegularPriceScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SecurityScannerScreen
import com.example.ui.sheets.BackupAndRestoreScreen
import com.example.ui.sheets.CollectDeliveryPaymentSheet
import com.example.ui.sheets.CollectPaymentSheet
import com.example.ui.sheets.CustomerEditorSheet
import com.example.ui.sheets.DailyProductionEditorSheet
import com.example.ui.sheets.Dec2026RawMaterialSyncSheet
import com.example.ui.sheets.DeliveryEditorSheet
import com.example.ui.sheets.DeliveryNotificationsSheet
import com.example.ui.sheets.DeliveryReminderBanner
import com.example.ui.sheets.ExpenseEditorSheet
import com.example.ui.sheets.LogProductionRunSheet
import com.example.ui.sheets.OrderEditorSheet
import com.example.ui.sheets.ProductionEditorSheet
import com.example.ui.sheets.QcDispatchReadyDialog
import com.example.ui.sheets.QcEditorSheet
import com.example.ui.sheets.RawMaterialEditorSheet
import com.example.ui.sheets.RegularPriceEditorSheet
import com.example.ui.sheets.SubmitProductionToDeliverySheet
import com.example.ui.theme.DailyOpsTheme
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.TextIcePrimary
import com.example.ui.theme.TextNebulaMuted
import com.example.ui.viewmodel.DailyOpsDashboardUi
import com.example.ui.viewmodel.DailyOpsViewModel
import com.example.ui.viewmodel.UiState
import com.google.android.gms.auth.api.identity.Identity
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class DailyOpsTab(val label: String) {
    OVERVIEW("Dashboard"),
    ORDERS("Orders"),
    PRODUCTION("Production"),
    DAILY_PRODUCTION("Daily Prod & QC"),
    RAW_MATERIAL("Raw Material"),
    DELIVERY("Delivery"),
    BANK_MOBILE("Bank & Mobile"),
    ITEMS("Items"),
    CUSTOMERS("Customers"),
    REGULAR_PRICE("Regular Price")
}

private enum class OverlayHub {
    NONE,
    REPORTS,
    BACKUP_DRIVE,
    DUE_LIST,
    AI_TOOLS,
    SECURITY_VAULT
}

private sealed interface PendingDriveAction {
    data object Upload : PendingDriveAction
    data object RefreshList : PendingDriveAction
    data class Restore(val fileId: String, val fileName: String) : PendingDriveAction
}

private sealed interface ActiveEditor {
    data class Order(
        val existing: CustomerOrder? = null,
        val prefillCustomer: CustomerProfile? = null
    ) : ActiveEditor

    data class CollectPayment(val order: CustomerOrder) : ActiveEditor
    data class CollectDeliveryPayment(val delivery: DeliveryRecord) : ActiveEditor
    data class Production(
        val existing: ProductionBatch? = null,
        val multiCustomerMode: Boolean = false
    ) : ActiveEditor
    data class DailyProduction(
        val existing: DailyProductionLog? = null,
        val prefillCustomerName: String = "",
        val prefillItemName: String = "",
        val prefillItemSize: String = "",
        val prefillBrandType: String = "",
        val prefillUnit: String = "pcs"
    ) : ActiveEditor

    data class RawMaterial(
        val existing: RawMaterialEntry? = null,
        val initialType: RawMaterialEntryType = RawMaterialEntryType.IN,
        val prefillBalance: RawMaterialBalanceSummary? = null
    ) : ActiveEditor

    data class Qc(
        val existing: QcRecord? = null,
        val prefillSummary: QcItemReadySummary? = null
    ) : ActiveEditor

    data class QcDispatch(val record: QcRecord) : ActiveEditor

    data class LogProductionRun(val batch: ProductionBatch) : ActiveEditor
    data class SubmitToDelivery(val batch: ProductionBatch) : ActiveEditor
    data class Delivery(val existing: DeliveryRecord) : ActiveEditor
    data class Customer(val existing: CustomerProfile? = null) : ActiveEditor
    data class RegularPrice(
        val existing: RegularPriceItem? = null,
        val defaultBrandType: String = ItemCatalogUtils.BRANDED
    ) : ActiveEditor

    data class Expense(val existing: DailyExpense? = null) : ActiveEditor
    data object GlobalProfitSettings : ActiveEditor
}

class MainActivity : ComponentActivity() {
    private var openNotificationsTrigger by mutableStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before UI, ViewModels, or Firebase operations.
        configureAppCheck(this, intent)
        DeliveryNotificationHelper.createChannel(this)
        if (intent?.getBooleanExtra(DeliveryNotificationHelper.EXTRA_OPEN_NOTIFICATIONS, false) == true) {
            openNotificationsTrigger++
        }

        enableEdgeToEdge()
        setContent {
            DailyOpsTheme {
                AppContent(openNotificationsTrigger = openNotificationsTrigger)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(DeliveryNotificationHelper.EXTRA_OPEN_NOTIFICATIONS, false)) {
            openNotificationsTrigger++
        }
    }
}

@Composable
fun AppContent(openNotificationsTrigger: Int = 0) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = {
                currentUser = Firebase.auth.currentUser
            }
        )
    } else {
        val uid = user.uid
        key(uid) {
            DailyOpsMainFeature(
                currentUserId = uid,
                userEmail = user.email,
                userName = user.displayName,
                openNotificationsTrigger = openNotificationsTrigger
            )
        }
    }
}

@Composable
private fun DailyOpsMainFeature(
    currentUserId: String,
    userEmail: String?,
    userName: String?,
    openNotificationsTrigger: Int
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isVaultLocked by rememberSaveable { mutableStateOf(VaultSecurityPrefs.isLockEnabled(context)) }
    var activeOverlay by rememberSaveable { mutableStateOf(OverlayHub.NONE) }
    var reportInitialCustomerKey by rememberSaveable { mutableStateOf<String?>(null) }
    var reportInitialItemKey by rememberSaveable { mutableStateOf<String?>(null) }
    var reportInitialMode by rememberSaveable { mutableStateOf<ReportMode?>(null) }

    val viewModel: DailyOpsViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                DailyOpsViewModel(DailyOpsRepository(db), currentUserId)
            }
        }
    )

    val dashboardState by viewModel.dashboardState.collectAsStateWithLifecycle()
    val backupUiState by viewModel.backupUiState.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val saveError by viewModel.saveError.collectAsStateWithLifecycle()
    val syncAlert by viewModel.syncAlert.collectAsStateWithLifecycle()
    val vmSelectedDateKey by viewModel.selectedDateKey.collectAsStateWithLifecycle()
    val liveSearchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var currentTab by rememberSaveable { mutableStateOf(DailyOpsTab.OVERVIEW) }
    var activePriceBrandTab by rememberSaveable { mutableStateOf(ItemCatalogUtils.BRANDED) }
    var activeEditor by remember { mutableStateOf<ActiveEditor?>(null) }
    var showTopUniversalSearch by rememberSaveable { mutableStateOf(false) }
    var topSearchOpenTrigger by remember { mutableIntStateOf(0) }
    var showNotificationsSheet by rememberSaveable { mutableStateOf(false) }
    var showDec2026SyncSheet by rememberSaveable { mutableStateOf(false) }
    var pendingDriveAction by remember { mutableStateOf<PendingDriveAction?>(null) }
    var hasPhoneNotifPermission by remember {
        mutableStateOf(DeliveryNotificationHelper.hasNotificationPermission(context))
    }
    var dismissedBannerKeys by remember {
        mutableStateOf(DeliveryReminderPrefs.getDismissedBannerKeys(context))
    }
    var readInAppKeys by remember {
        mutableStateOf(DeliveryReminderPrefs.getReadInAppKeys(context))
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPhoneNotifPermission = granted || DeliveryNotificationHelper.hasNotificationPermission(context)
        if (hasPhoneNotifPermission) {
            val reminders = (dashboardState as? UiState.Success)?.data?.deliveryReminders.orEmpty()
            DeliveryNotificationHelper.dispatchOneDayBeforeNotifications(context, reminders)
        }
    }

    val exportBackupJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportBackupToSafUri(context, uri)
        }
    }

    val importBackupJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importBackupFromSafUri(context, uri)
        }
    }

    fun executeDriveActionWithToken(token: String, action: PendingDriveAction) {
        when (action) {
            PendingDriveAction.Upload -> viewModel.backupNowToGoogleDrive(context, token)
            PendingDriveAction.RefreshList -> viewModel.refreshDriveBackups(context, token)
            is PendingDriveAction.Restore -> viewModel.restoreDriveBackup(context, token, action.fileId, action.fileName)
        }
    }

    val driveConsentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { activityResult ->
        val action = pendingDriveAction
        pendingDriveAction = null
        if (activityResult.resultCode == Activity.RESULT_OK && action != null) {
            val token = runCatching {
                Identity.getAuthorizationClient(context)
                    .getAuthorizationResultFromIntent(activityResult.data)
                    .accessToken
            }.getOrNull()
            if (!token.isNullOrBlank()) {
                executeDriveActionWithToken(token, action)
            } else {
                viewModel.setBackupError("Could not obtain Google Drive access token.")
            }
        } else {
            viewModel.setBackupError("Google Drive authorization was cancelled.")
        }
    }

    fun launchDriveAction(action: PendingDriveAction) {
        val activity = context.findActivity()
        if (activity == null) {
            viewModel.setBackupError("Google Drive requires an active screen context.")
            return
        }
        scope.launch {
            runCatching { GoogleDriveBackupManager.authorizeDriveAccess(activity) }
                .onSuccess { outcome ->
                    when (outcome) {
                        is DriveAuthOutcome.Authorized -> executeDriveActionWithToken(outcome.accessToken, action)
                        is DriveAuthOutcome.NeedsConsent -> {
                            pendingDriveAction = action
                            driveConsentLauncher.launch(IntentSenderRequest.Builder(outcome.intentSender).build())
                        }
                    }
                }
                .onFailure { err ->
                    viewModel.setBackupError(err.localizedMessage ?: "Failed to authorize Google Drive.")
                }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.initializeBackupState(context)
        DeliveryNotificationHelper.createChannel(context)
        DeliveryReminderScheduler.scheduleDailyCheck(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasPhoneNotifPermission) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(openNotificationsTrigger) {
        if (openNotificationsTrigger > 0) {
            showNotificationsSheet = true
        }
    }

    val aiViewModel: DailyOpsAiViewModel = viewModel()
    val dashboardSearchAiState by aiViewModel.searchAiState.collectAsStateWithLifecycle()

    val loadedDashboard = (dashboardState as? UiState.Success)?.data
    val backupDigest = remember(loadedDashboard) {
        loadedDashboard?.let { viewModel.computeBackupDigest(it) }.orEmpty()
    }
    LaunchedEffect(backupDigest, backupUiState.autoDeviceBackupEnabled) {
        if (backupDigest.isNotBlank() && backupUiState.autoDeviceBackupEnabled) {
            delay(12_000L)
            viewModel.runAutoDeviceBackupIfChanged(context, backupDigest)
        }
    }

    val allReminders = loadedDashboard?.deliveryReminders.orEmpty()
    val urgentReminders = allReminders.filter { it.isUrgent }
    val activeBannerReminders = urgentReminders.filter { it.notificationKey !in dismissedBannerKeys }
    val unreadUrgentCount = urgentReminders.count { it.notificationKey !in readInAppKeys }

    LaunchedEffect(loadedDashboard?.allOrders, loadedDashboard?.allDeliveries, hasPhoneNotifPermission) {
        val data = loadedDashboard ?: return@LaunchedEffect
        withContext(Dispatchers.IO) {
            DeliveryReminderPrefs.saveTrackedOrders(context, data.allOrders, data.allDeliveries)
            DeliveryNotificationHelper.dispatchOneDayBeforeNotifications(context, data.deliveryReminders)
        }
    }

    LaunchedEffect(activeEditor) {
        viewModel.clearSaveError()
    }

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message ->
            if (activeEditor != null ||
                message.contains("fail", ignoreCase = true) ||
                message.contains("could not", ignoreCase = true) ||
                message.contains("error", ignoreCase = true) ||
                message.contains("denied", ignoreCase = true) ||
                message.contains("offline", ignoreCase = true)
            ) {
                Toast.makeText(context, message, Toast.LENGTH_LONG).show()
            }
            scope.launch {
                snackbarHostState.showSnackbar(message)
            }
        }
    }

    if (isVaultLocked) {
        SpaceCyberBackdrop {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 24.dp, bottom = 16.dp)
                    .navigationBarsPadding()
            ) {
                SecurityScannerScreen(
                    isLockGate = true,
                    onUnlocked = { isVaultLocked = false },
                    onBackToHome = { isVaultLocked = false }
                )
            }
        }
        return
    }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    when {
        drawerState.isOpen -> {
            BackHandler {
                scope.launch { drawerState.close() }
            }
        }
        showTopUniversalSearch -> {
            BackHandler {
                showTopUniversalSearch = false
                aiViewModel.clearSearchAiState()
            }
        }
        activeOverlay != OverlayHub.NONE -> {
            BackHandler {
                activeOverlay = OverlayHub.NONE
                reportInitialCustomerKey = null
                reportInitialItemKey = null
                reportInitialMode = null
            }
        }
        currentTab != DailyOpsTab.OVERVIEW -> {
            BackHandler { currentTab = DailyOpsTab.OVERVIEW }
        }
    }

    val activeDestination = when (activeOverlay) {
        OverlayHub.REPORTS -> SidebarDestination.REPORTS
        OverlayHub.BACKUP_DRIVE -> SidebarDestination.BACKUP_DRIVE
        OverlayHub.DUE_LIST -> SidebarDestination.DUE_LIST
        OverlayHub.AI_TOOLS -> SidebarDestination.AI_TOOLS
        OverlayHub.SECURITY_VAULT -> SidebarDestination.SECURITY_VAULT
        OverlayHub.NONE -> when (currentTab) {
            DailyOpsTab.OVERVIEW -> SidebarDestination.OVERVIEW
            DailyOpsTab.ORDERS -> SidebarDestination.ORDERS
            DailyOpsTab.PRODUCTION -> SidebarDestination.PRODUCTION
            DailyOpsTab.DAILY_PRODUCTION -> SidebarDestination.DAILY_PRODUCTION
            DailyOpsTab.RAW_MATERIAL -> SidebarDestination.RAW_MATERIAL
            DailyOpsTab.DELIVERY -> SidebarDestination.DELIVERY
            DailyOpsTab.BANK_MOBILE -> SidebarDestination.BANK_MOBILE
            DailyOpsTab.ITEMS -> SidebarDestination.ITEMS
            DailyOpsTab.CUSTOMERS -> SidebarDestination.CUSTOMERS
            DailyOpsTab.REGULAR_PRICE -> SidebarDestination.REGULAR_PRICE
        }
    }

    val activeSectionTitle = when (activeOverlay) {
        OverlayHub.REPORTS -> "Reports"
        OverlayHub.BACKUP_DRIVE -> "Backup & Drive"
        OverlayHub.DUE_LIST -> "Due List"
        OverlayHub.AI_TOOLS -> "AI Hub"
        OverlayHub.SECURITY_VAULT -> "3D Vault"
        OverlayHub.NONE -> currentTab.label
    }

    val cancelledOrderIds = remember(loadedDashboard?.allOrders) {
        loadedDashboard?.allOrders
            ?.filter { it.orderStatus == OrderStatus.CANCELLED }
            ?.map { it.id }
            ?.toSet()
            ?: emptySet()
    }
    val dueOrdersCount = remember(loadedDashboard?.allDeliveries, cancelledOrderIds) {
        loadedDashboard?.allDeliveries
            ?.filter { it.orderId !in cancelledOrderIds }
            ?.count { it.hasAnyReceivableDue }
            ?: 0
    }
    val dailyProdDueCount = remember(loadedDashboard?.dailyProductionPools) {
        loadedDashboard?.dailyProductionPools?.count { it.totalAvailableQty > 0.001 } ?: 0
    }
    val brandedPriceCount = remember(loadedDashboard?.allRegularPrices) {
        loadedDashboard?.allRegularPrices?.count { it.brandType == ItemCatalogUtils.BRANDED } ?: 0
    }
    val nonBrandedPriceCount = remember(loadedDashboard?.allRegularPrices) {
        loadedDashboard?.allRegularPrices?.count { it.brandType == ItemCatalogUtils.NON_BRANDED } ?: 0
    }
    val trackedItemsCount = remember(
        loadedDashboard?.allOrders,
        loadedDashboard?.allProductions,
        loadedDashboard?.allDeliveries,
        loadedDashboard?.allCustomers,
        loadedDashboard?.savedItems,
        loadedDashboard?.allRegularPrices,
        loadedDashboard?.customerItemPresets,
        loadedDashboard?.profitSettings
    ) {
        val data = loadedDashboard ?: return@remember 0
        ReportDataBuilder.collectItemOptions(
            allOrders = data.allOrders,
            allProductions = data.allProductions,
            allDeliveries = data.allDeliveries,
            allCustomers = data.allCustomers,
            savedItems = data.savedItems,
            allRegularPrices = data.allRegularPrices,
            customerItemPresets = data.customerItemPresets,
            profitSettings = data.profitSettings
        ).size
    }

    val originalLayoutDirection = LocalLayoutDirection.current

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                CompositionLocalProvider(LocalLayoutDirection provides originalLayoutDirection) {
                    DailyOpsSidebarContent(
                        userEmail = userEmail,
                        userName = userName,
                        activeDestination = activeDestination,
                        showAllDates = loadedDashboard?.showAllDates ?: false,
                        ordersCount = loadedDashboard?.allOrders?.size ?: 0,
                        batchesCount = loadedDashboard?.allProductions?.size ?: 0,
                        dailyProdDueCount = dailyProdDueCount,
                        rawMaterialCount = loadedDashboard?.rawMaterialSummary?.totalMaterialsCount ?: 0,
                        qcReadyItemsCount = loadedDashboard?.qcSummary?.readyItemsCount ?: 0,
                        deliveriesCount = loadedDashboard?.allDeliveries?.size ?: 0,
                        bankMobileTxCount = loadedDashboard?.bankMobileStatementSummary?.totalTxCount ?: 0,
                        bankMobileNetAmount = loadedDashboard?.bankMobileStatementSummary?.combinedNet ?: 0.0,
                        trackedItemsCount = trackedItemsCount,
                        customersCount = loadedDashboard?.allCustomers?.size ?: 0,
                        brandedPriceCount = brandedPriceCount,
                        nonBrandedPriceCount = nonBrandedPriceCount,
                        dueOrdersCount = dueOrdersCount,
                        unreadUrgentCount = unreadUrgentCount,
                        onCloseDrawer = { scope.launch { drawerState.close() } },
                        onSelectDestination = { destination ->
                            scope.launch { drawerState.close() }
                            reportInitialCustomerKey = null
                            reportInitialItemKey = null
                            reportInitialMode = null
                            when (destination) {
                                SidebarDestination.OVERVIEW -> {
                                    activeOverlay = OverlayHub.NONE
                                    currentTab = DailyOpsTab.OVERVIEW
                                }
                                SidebarDestination.ORDERS -> {
                                    activeOverlay = OverlayHub.NONE
                                    currentTab = DailyOpsTab.ORDERS
                                }
                                SidebarDestination.PRODUCTION -> {
                                    activeOverlay = OverlayHub.NONE
                                    currentTab = DailyOpsTab.PRODUCTION
                                }
                                SidebarDestination.DAILY_PRODUCTION -> {
                                    activeOverlay = OverlayHub.NONE
                                    currentTab = DailyOpsTab.DAILY_PRODUCTION
                                }
                                SidebarDestination.RAW_MATERIAL -> {
                                    activeOverlay = OverlayHub.NONE
                                    currentTab = DailyOpsTab.RAW_MATERIAL
                                }
                                SidebarDestination.DELIVERY -> {
                                    activeOverlay = OverlayHub.NONE
                                    currentTab = DailyOpsTab.DELIVERY
                                }
                                SidebarDestination.BANK_MOBILE -> {
                                    activeOverlay = OverlayHub.NONE
                                    currentTab = DailyOpsTab.BANK_MOBILE
                                }
                                SidebarDestination.ITEMS -> {
                                    activeOverlay = OverlayHub.NONE
                                    currentTab = DailyOpsTab.ITEMS
                                }
                                SidebarDestination.CUSTOMERS -> {
                                    activeOverlay = OverlayHub.NONE
                                    currentTab = DailyOpsTab.CUSTOMERS
                                }
                                SidebarDestination.REGULAR_PRICE -> {
                                    activeOverlay = OverlayHub.NONE
                                    currentTab = DailyOpsTab.REGULAR_PRICE
                                }
                                SidebarDestination.DUE_LIST -> activeOverlay = OverlayHub.DUE_LIST
                                SidebarDestination.REPORTS -> activeOverlay = OverlayHub.REPORTS
                                SidebarDestination.BACKUP_DRIVE -> activeOverlay = OverlayHub.BACKUP_DRIVE
                                SidebarDestination.AI_TOOLS -> activeOverlay = OverlayHub.AI_TOOLS
                                SidebarDestination.SECURITY_VAULT -> activeOverlay = OverlayHub.SECURITY_VAULT
                            }
                        },
                        onAddOrder = {
                            scope.launch { drawerState.close() }
                            activeEditor = ActiveEditor.Order()
                        },
                        onAddProduction = {
                            scope.launch { drawerState.close() }
                            activeEditor = ActiveEditor.Production()
                        },
                        onAddDailyProduction = {
                            scope.launch { drawerState.close() }
                            activeEditor = ActiveEditor.DailyProduction()
                        },
                        onAddRawMaterial = {
                            scope.launch { drawerState.close() }
                            activeEditor = ActiveEditor.RawMaterial(initialType = RawMaterialEntryType.IN)
                        },
                        onAddCustomer = {
                            scope.launch { drawerState.close() }
                            activeEditor = ActiveEditor.Customer()
                        },
                        onAddExpense = {
                            scope.launch { drawerState.close() }
                            activeEditor = ActiveEditor.Expense()
                        },
                        onAddRegularPrice = { brandType ->
                            scope.launch { drawerState.close() }
                            activePriceBrandTab = brandType
                            activeOverlay = OverlayHub.NONE
                            currentTab = DailyOpsTab.REGULAR_PRICE
                            activeEditor = ActiveEditor.RegularPrice(defaultBrandType = brandType)
                        },
                        onOpenNotifications = {
                            scope.launch { drawerState.close() }
                            val urgentKeys = urgentReminders.map { it.notificationKey }
                            DeliveryReminderPrefs.markAllRead(context, urgentKeys)
                            readInAppKeys = DeliveryReminderPrefs.getReadInAppKeys(context)
                            showNotificationsSheet = true
                        },
                        onToggleAllDates = {
                            scope.launch { drawerState.close() }
                            viewModel.toggleShowAllDates()
                        },
                        onSignOutConfirmed = {
                            scope.launch { drawerState.close() }
                            signOut(credentialManager = credentialManager, scope = scope)
                        }
                    )
                }
            }
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides originalLayoutDirection) {
                SpaceCyberBackdrop {
                    Scaffold(
                        containerColor = Color.Transparent,
                        contentWindowInsets = WindowInsets.safeDrawing,
                        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            Column(
                                modifier = Modifier
                                    .widthIn(max = 840.dp)
                                    .fillMaxSize()
                            ) {
                                DailyOpsTopHeader(
                                    activeSectionTitle = activeSectionTitle,
                                    userEmail = userEmail,
                                    userName = userName,
                                    unreadNotificationsCount = unreadUrgentCount,
                                    showSearchButton = loadedDashboard != null,
                                    isSearchOpen = showTopUniversalSearch,
                                    onToggleSearch = {
                                        val nextOpen = !showTopUniversalSearch
                                        showTopUniversalSearch = nextOpen
                                        if (nextOpen) {
                                            topSearchOpenTrigger += 1
                                        } else {
                                            aiViewModel.clearSearchAiState()
                                        }
                                    },
                                    onOpenMenuDrawer = {
                                        scope.launch { drawerState.open() }
                                    }
                                )

                                AnimatedVisibility(visible = showTopUniversalSearch && loadedDashboard != null) {
                                    val searchData = loadedDashboard ?: DailyOpsDashboardUi()
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 4.dp)
                                    ) {
                                        DashboardUniversalSearchSection(
                                            dashboard = searchData,
                                            searchAiState = dashboardSearchAiState,
                                            onAskAiFormat = { q, matchedCtx ->
                                                aiViewModel.searchAndFormat(q, searchData, matchedCtx)
                                            },
                                            onClearAiState = { aiViewModel.clearSearchAiState() },
                                            onCloseSearch = {
                                                showTopUniversalSearch = false
                                                aiViewModel.clearSearchAiState()
                                            },
                                            autoFocusTrigger = topSearchOpenTrigger,
                                            onExecuteAction = { action ->
                                                when (action) {
                                                    is DashboardSearchAction.EditOrder -> activeEditor = ActiveEditor.Order(existing = action.order)
                                                    is DashboardSearchAction.EditProduction -> activeEditor = ActiveEditor.Production(action.batch)
                                                    is DashboardSearchAction.EditDailyProduction -> activeEditor = ActiveEditor.DailyProduction(existing = action.log)
                                                    is DashboardSearchAction.EditQc -> {
                                                        val rec = action.record
                                                        val dailyLogId = ProductionQcSyncHelper.extractDailyLogIdFromQcDoc(rec.id)
                                                        val matchedLog = dailyLogId?.let { id ->
                                                            loadedDashboard?.allDailyProductions?.firstOrNull {
                                                                ProductionQcSyncHelper.sanitizeBatchIdForDoc(it.id) == id || it.id == id
                                                            }
                                                        }
                                                        val batchId = ProductionQcSyncHelper.extractBatchIdFromQcDoc(rec.id)
                                                        val matchedBatch = batchId?.let { id ->
                                                            loadedDashboard?.allProductions?.firstOrNull {
                                                                ProductionQcSyncHelper.sanitizeBatchIdForDoc(it.id) == id || it.id == id
                                                            }
                                                        }
                                                        activeEditor = when {
                                                            matchedLog != null -> ActiveEditor.DailyProduction(existing = matchedLog)
                                                            matchedBatch != null -> ActiveEditor.Production(existing = matchedBatch)
                                                            else -> ActiveEditor.Qc(existing = rec)
                                                        }
                                                    }
                                                    is DashboardSearchAction.EditRawMaterial -> activeEditor = ActiveEditor.RawMaterial(
                                                        existing = action.entry,
                                                        initialType = action.entry.type
                                                    )
                                                    is DashboardSearchAction.EditDelivery -> activeEditor = ActiveEditor.Delivery(action.delivery)
                                                    is DashboardSearchAction.EditExpense -> activeEditor = ActiveEditor.Expense(existing = action.expense)
                                                    is DashboardSearchAction.CreateOrderForCustomer -> activeEditor = ActiveEditor.Order(prefillCustomer = action.customer)
                                                    is DashboardSearchAction.OpenSection -> {
                                                        showTopUniversalSearch = false
                                                        activeOverlay = OverlayHub.NONE
                                                        currentTab = when (action.section) {
                                                            DashboardSearchSection.ORDER -> DailyOpsTab.ORDERS
                                                            DashboardSearchSection.PRODUCTION -> DailyOpsTab.PRODUCTION
                                                            DashboardSearchSection.DAILY_PROD -> DailyOpsTab.DAILY_PRODUCTION
                                                            DashboardSearchSection.RAW_MATERIAL -> DailyOpsTab.RAW_MATERIAL
                                                            DashboardSearchSection.DELIVERY -> DailyOpsTab.DELIVERY
                                                            DashboardSearchSection.EXPENSE -> DailyOpsTab.BANK_MOBILE
                                                            DashboardSearchSection.CUSTOMER -> DailyOpsTab.CUSTOMERS
                                                            DashboardSearchSection.ITEM_CATALOG -> DailyOpsTab.ITEMS
                                                            DashboardSearchSection.BANK_MOBILE -> DailyOpsTab.BANK_MOBILE
                                                        }
                                                    }
                                                }
                                            }
                                        )
                                    }
                                }

                            if (activeOverlay == OverlayHub.NONE && activeBannerReminders.isNotEmpty()) {
                                DeliveryReminderBanner(
                                    urgentReminders = activeBannerReminders,
                                    onViewAll = {
                                        val urgentKeys = urgentReminders.map { it.notificationKey }
                                        DeliveryReminderPrefs.markAllRead(context, urgentKeys)
                                        readInAppKeys = DeliveryReminderPrefs.getReadInAppKeys(context)
                                        showNotificationsSheet = true
                                    },
                                    onDismiss = {
                                        activeBannerReminders.forEach { item ->
                                            DeliveryReminderPrefs.dismissBannerKey(context, item.notificationKey)
                                        }
                                        dismissedBannerKeys = DeliveryReminderPrefs.getDismissedBannerKeys(context)
                                    }
                                )
                            }

                            val currentSyncAlert = syncAlert
                            if (!currentSyncAlert.isNullOrBlank()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 4.dp)
                                        .testTag("sync_alert_banner")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = currentSyncAlert,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.weight(1f)
                                        )
                                        TextButton(onClick = { viewModel.clearSyncAlert() }) {
                                            Text("Dismiss")
                                        }
                                    }
                                }
                            }

                            when (activeOverlay) {
                                OverlayHub.REPORTS -> {
                                    val data = (dashboardState as? UiState.Success)?.data ?: DailyOpsDashboardUi()
                                    ReportsScreen(
                                        dashboard = data,
                                        initialCustomerKey = reportInitialCustomerKey,
                                        initialItemKey = reportInitialItemKey,
                                        initialMode = reportInitialMode,
                                        onShowMessage = { msg ->
                                            scope.launch { snackbarHostState.showSnackbar(msg) }
                                        },
                                        onBackToHome = {
                                            activeOverlay = OverlayHub.NONE
                                            reportInitialCustomerKey = null
                                            reportInitialItemKey = null
                                            reportInitialMode = null
                                            currentTab = DailyOpsTab.OVERVIEW
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                OverlayHub.BACKUP_DRIVE -> {
                                    BackupAndRestoreScreen(
                                        uiState = backupUiState,
                                        userEmail = userEmail,
                                        onToggleAutoDeviceBackup = { enabled ->
                                            viewModel.setAutoDeviceBackupEnabled(context, enabled)
                                        },
                                        onBackupNowToDevice = {
                                            viewModel.backupNowToDevice(context)
                                        },
                                        onExportBackupJson = {
                                            exportBackupJsonLauncher.launch(BackupSnapshotCodec.buildDefaultFileName())
                                        },
                                        onImportBackupJson = {
                                            importBackupJsonLauncher.launch(arrayOf("application/json", "*/*"))
                                        },
                                        onRestoreDeviceBackup = { summary ->
                                            viewModel.restoreDeviceBackup(context, summary.fileName)
                                        },
                                        onDeleteDeviceBackup = { summary ->
                                            viewModel.deleteDeviceBackup(context, summary.fileName)
                                        },
                                        onBackupNowToDrive = {
                                            launchDriveAction(PendingDriveAction.Upload)
                                        },
                                        onRefreshDriveBackups = {
                                            launchDriveAction(PendingDriveAction.RefreshList)
                                        },
                                        onRestoreDriveBackup = { summary ->
                                            launchDriveAction(PendingDriveAction.Restore(summary.id, summary.fileName))
                                        },
                                        onBackToHome = {
                                            activeOverlay = OverlayHub.NONE
                                            currentTab = DailyOpsTab.OVERVIEW
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                OverlayHub.SECURITY_VAULT -> {
                                    SecurityScannerScreen(
                                        isLockGate = false,
                                        onUnlocked = {},
                                        onBackToHome = {
                                            activeOverlay = OverlayHub.NONE
                                            currentTab = DailyOpsTab.OVERVIEW
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                OverlayHub.DUE_LIST -> {
                                    val data = (dashboardState as? UiState.Success)?.data ?: DailyOpsDashboardUi()
                                    DueListScreen(
                                        dashboard = data,
                                        onCollectPayment = { order ->
                                            activeEditor = ActiveEditor.CollectPayment(order)
                                        },
                                        onCollectDeliveryPayment = { deliv ->
                                            activeEditor = ActiveEditor.CollectDeliveryPayment(deliv)
                                        },
                                        onEditOrder = { order ->
                                            activeEditor = ActiveEditor.Order(existing = order)
                                        },
                                        onEditDelivery = { deliv ->
                                            activeEditor = ActiveEditor.Delivery(deliv)
                                        },
                                        onBackToHome = {
                                            activeOverlay = OverlayHub.NONE
                                            currentTab = DailyOpsTab.OVERVIEW
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                OverlayHub.AI_TOOLS -> {
                                    val data = (dashboardState as? UiState.Success)?.data ?: DailyOpsDashboardUi()
                                    AiToolsDashboardScreen(
                                        dashboard = data,
                                        onBackToHome = {
                                            activeOverlay = OverlayHub.NONE
                                            currentTab = DailyOpsTab.OVERVIEW
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                OverlayHub.NONE -> {
                                    when (val state = dashboardState) {
                                        is UiState.Loading -> {
                                            Box(
                                                modifier = Modifier.fillMaxSize(),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                CircularProgressIndicator(color = NeonCyan)
                                            }
                                        }

                                        is UiState.Error -> {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(24.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                    Text(
                                                        text = "Could not load daily records",
                                                        style = MaterialTheme.typography.titleMedium,
                                                        color = TextIcePrimary
                                                    )
                                                    Text(
                                                        text = state.message,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = TextNebulaMuted,
                                                        modifier = Modifier.padding(top = 6.dp, bottom = 14.dp)
                                                    )
                                                    Button(onClick = { viewModel.shiftDate(0) }) {
                                                        Text("Retry")
                                                    }
                                                }
                                            }
                                        }

                                        is UiState.Success -> {
                                            val data = state.data
                                            if (currentTab != DailyOpsTab.CUSTOMERS &&
                                                currentTab != DailyOpsTab.REGULAR_PRICE &&
                                                currentTab != DailyOpsTab.ITEMS
                                            ) {
                                                DateNavigatorBar(
                                                    selectedDateKey = data.selectedDateKey,
                                                    showAllDates = data.showAllDates,
                                                    onPreviousDay = { viewModel.shiftDate(-1) },
                                                    onNextDay = { viewModel.shiftDate(1) },
                                                    onDateSelected = { viewModel.selectDate(it) },
                                                    onToggleAllDates = { viewModel.toggleShowAllDates() }
                                                )
                                            }

                                            if (currentTab != DailyOpsTab.OVERVIEW) {
                                                SearchFieldBar(
                                                    query = liveSearchQuery,
                                                    placeholder = when (currentTab) {
                                                        DailyOpsTab.ORDERS -> "Search customer, item, phone..."
                                                        DailyOpsTab.PRODUCTION -> "Search product, order, batch..."
                                                        DailyOpsTab.DAILY_PRODUCTION -> "Search customer, item, size, QC, lot..."
                                                        DailyOpsTab.RAW_MATERIAL -> "Search item name, size, unit..."
                                                        DailyOpsTab.DELIVERY -> "Search recipient, driver, address..."
                                                        DailyOpsTab.BANK_MOBILE -> "Search customer, Bank, bKash, Nagad, TrxID..."
                                                        DailyOpsTab.ITEMS -> "Search item name, brand, size, unit..."
                                                        DailyOpsTab.CUSTOMERS -> "Search customer name, phone, address..."
                                                        DailyOpsTab.REGULAR_PRICE -> "Search item name, size, colour, price..."
                                                        DailyOpsTab.OVERVIEW -> ""
                                                    },
                                                    onQueryChange = { viewModel.updateSearchQuery(it) }
                                                )
                                            }

                                            when (currentTab) {
                                                DailyOpsTab.OVERVIEW -> OverviewScreen(
                                                    dashboard = data,
                                                    onToggleAllDates = { viewModel.toggleShowAllDates() },
                                                    onAddOrderClick = { activeEditor = ActiveEditor.Order() },
                                                    onAddProductionClick = { activeEditor = ActiveEditor.Production() },
                                                    onAddDailyProductionClick = { activeEditor = ActiveEditor.DailyProduction() },
                                                    onAddRawMaterialInClick = {
                                                        activeEditor = ActiveEditor.RawMaterial(initialType = RawMaterialEntryType.IN)
                                                    },
                                                    onAddRawMaterialOutClick = {
                                                        activeEditor = ActiveEditor.RawMaterial(initialType = RawMaterialEntryType.OUT)
                                                    },
                                                    onAddCustomerClick = { activeEditor = ActiveEditor.Customer() },
                                                    onAddExpenseClick = { activeEditor = ActiveEditor.Expense() },
                                                    onEditProfitSettingsClick = {
                                                        viewModel.clearSaveError()
                                                        activeEditor = ActiveEditor.GlobalProfitSettings
                                                    },
                                                    onOpenReports = {
                                                        reportInitialCustomerKey = null
                                                        reportInitialItemKey = null
                                                        reportInitialMode = null
                                                        activeOverlay = OverlayHub.REPORTS
                                                    },
                                                    onOpenDueList = { activeOverlay = OverlayHub.DUE_LIST },
                                                    onOpenAiHub = { activeOverlay = OverlayHub.AI_TOOLS },
                                                    onOpenSecurityVault = { activeOverlay = OverlayHub.SECURITY_VAULT },
                                                    onNavigateOrders = { currentTab = DailyOpsTab.ORDERS },
                                                    onNavigateProduction = { currentTab = DailyOpsTab.PRODUCTION },
                                                    onNavigateDailyProduction = { currentTab = DailyOpsTab.DAILY_PRODUCTION },
                                                    onNavigateRawMaterial = { currentTab = DailyOpsTab.RAW_MATERIAL },
                                                    onNavigateDelivery = { currentTab = DailyOpsTab.DELIVERY },
                                                    onNavigateBankMobile = { currentTab = DailyOpsTab.BANK_MOBILE },
                                                    onNavigateCustomers = { currentTab = DailyOpsTab.CUSTOMERS },
                                                    onNavigateItems = { currentTab = DailyOpsTab.ITEMS },
                                                    onEditOrder = { order -> activeEditor = ActiveEditor.Order(existing = order) },
                                                    onEditExpense = { expense -> activeEditor = ActiveEditor.Expense(existing = expense) },
                                                    onEditProduction = { batch -> activeEditor = ActiveEditor.Production(batch) },
                                                    onEditDailyProduction = { log -> activeEditor = ActiveEditor.DailyProduction(existing = log) },
                                                    onEditRawMaterial = { entry ->
                                                        activeEditor = ActiveEditor.RawMaterial(
                                                            existing = entry,
                                                            initialType = entry.type
                                                        )
                                                    },
                                                    onSubmitProductionToDelivery = { batch ->
                                                        activeEditor = ActiveEditor.SubmitToDelivery(batch)
                                                    },
                                                    onStepProduction = { batch, delta ->
                                                        viewModel.stepProductionQty(batch, delta)
                                                    },
                                                    onEditDelivery = { delivery -> activeEditor = ActiveEditor.Delivery(delivery) },
                                                    onMarkDelivered = { delivery ->
                                                        viewModel.updateDeliveryStatus(delivery, DeliveryStatus.DELIVERED)
                                                    },
                                                    onCreateOrderForCustomer = { customer ->
                                                        activeEditor = ActiveEditor.Order(prefillCustomer = customer)
                                                    },
                                                    modifier = Modifier.weight(1f)
                                                )

                                                DailyOpsTab.ORDERS -> OrdersScreen(
                                                    orders = data.orders,
                                                    showDateBadge = data.showAllDates,
                                                    dueDeliveriesCount = remember(data.allDeliveries, data.allOrders) {
                                                        val cancelled = data.allOrders
                                                            .filter { it.orderStatus == OrderStatus.CANCELLED }
                                                            .map { it.id }
                                                            .toSet()
                                                        data.allDeliveries
                                                            .filter { it.orderId !in cancelled }
                                                            .count { it.hasAnyReceivableDue }
                                                    },
                                                    onAddOrder = { activeEditor = ActiveEditor.Order() },
                                                    onOpenDueList = { activeOverlay = OverlayHub.DUE_LIST },
                                                    onEditOrder = { order -> activeEditor = ActiveEditor.Order(existing = order) },
                                                    onCollectPayment = { order -> activeEditor = ActiveEditor.CollectPayment(order) },
                                                    onUpdateOrderStatus = { order, status, pay ->
                                                        viewModel.updateOrderStatus(order, status, pay)
                                                    },
                                                    onDeleteOrder = { orderId -> viewModel.deleteOrder(orderId) },
                                                    allCustomers = data.allCustomers,
                                                    savedItems = data.savedItems,
                                                    allRegularPrices = data.allRegularPrices,
                                                    customerItemPresets = data.customerItemPresets,
                                                    profitSettings = data.profitSettings,
                                                    modifier = Modifier.weight(1f)
                                                )

                                                DailyOpsTab.PRODUCTION -> ProductionScreen(
                                                    batches = data.productions,
                                                    customerPrevDueMap = data.customerPrevDueMap,
                                                    deliveriesByBatchId = remember(data.allDeliveries) {
                                                        data.allDeliveries
                                                            .filter { it.productionId.isNotBlank() }
                                                            .groupBy { it.productionId }
                                                    },
                                                    qcQtyByBatchId = remember(data.allQcRecords) {
                                                        ProductionQcSyncHelper.buildQcQtyByBatchId(data.allQcRecords)
                                                    },
                                                    dailyProductionPools = data.dailyProductionPools,
                                                    activeDateKey = if (data.showAllDates) DateKeyUtils.todayKey() else data.selectedDateKey,
                                                    showDateBadge = data.showAllDates,
                                                    dec2026SyncOverview = data.dec2026SyncOverview,
                                                    onOpenDec2026Sync = { showDec2026SyncSheet = true },
                                                    onAddBatch = { activeEditor = ActiveEditor.Production() },
                                                    onAddMultiCustomerBatch = {
                                                        activeEditor = ActiveEditor.Production(multiCustomerMode = true)
                                                    },
                                                    onEditBatch = { batch -> activeEditor = ActiveEditor.Production(batch) },
                                                    onLogProductionRun = { batch ->
                                                        activeEditor = ActiveEditor.LogProductionRun(batch)
                                                    },
                                                    onStepBatch = { batch, delta ->
                                                        viewModel.stepProductionQty(batch, delta)
                                                    },
                                                    onSubmitToDelivery = { batch ->
                                                        activeEditor = ActiveEditor.SubmitToDelivery(batch)
                                                    },
                                                    onApplyDailyProductionToBatch = { batch, runLines, consumptions ->
                                                        viewModel.applyDailyProductionToBatch(batch, runLines, consumptions)
                                                    },
                                                    onOpenDailyProduction = {
                                                        currentTab = DailyOpsTab.DAILY_PRODUCTION
                                                    },
                                                    onDeleteBatch = { batchId -> viewModel.deleteProduction(batchId) },
                                                    modifier = Modifier.weight(1f)
                                                )

                                                DailyOpsTab.DAILY_PRODUCTION -> DailyProductionScreen(
                                                    logs = data.dailyProductions,
                                                    allLogs = data.allDailyProductions,
                                                    allPools = data.dailyProductionPools,
                                                    qcRecords = data.qcRecords,
                                                    allQcRecords = data.allQcRecords,
                                                    qcSummary = data.qcSummary,
                                                    searchQuery = data.searchQuery,
                                                    showDateBadge = data.showAllDates,
                                                    onAddLog = { activeEditor = ActiveEditor.DailyProduction() },
                                                    onAddToPool = { pool ->
                                                        activeEditor = ActiveEditor.DailyProduction(
                                                            prefillCustomerName = pool.customerName,
                                                            prefillItemName = pool.itemName,
                                                            prefillItemSize = pool.itemSize,
                                                            prefillBrandType = pool.brandType,
                                                            prefillUnit = pool.unit
                                                        )
                                                    },
                                                    onAddQcForSummary = { readySummary ->
                                                        activeEditor = ActiveEditor.DailyProduction(
                                                            prefillCustomerName = readySummary.customerName,
                                                            prefillItemName = readySummary.itemName,
                                                            prefillItemSize = readySummary.itemSize,
                                                            prefillBrandType = readySummary.brandType,
                                                            prefillUnit = readySummary.unit
                                                        )
                                                    },
                                                    onEditLog = { log ->
                                                        activeEditor = ActiveEditor.DailyProduction(existing = log)
                                                    },
                                                    onEditQcRecord = { rec ->
                                                        val batchId = ProductionQcSyncHelper.extractBatchIdFromQcDoc(rec.id)
                                                        val matchedBatch = batchId?.let { id ->
                                                            data.allProductions.firstOrNull {
                                                                ProductionQcSyncHelper.sanitizeBatchIdForDoc(it.id) == id || it.id == id
                                                            }
                                                        }
                                                        activeEditor = if (matchedBatch != null) {
                                                            ActiveEditor.Production(existing = matchedBatch)
                                                        } else {
                                                            ActiveEditor.Qc(existing = rec)
                                                        }
                                                    },
                                                    onDispatchQcRecord = { rec ->
                                                        activeEditor = ActiveEditor.QcDispatch(rec)
                                                    },
                                                    onDeleteLog = { logId -> viewModel.deleteDailyProduction(logId) },
                                                    onDeleteQcRecord = { recId -> viewModel.deleteQcRecord(recId) },
                                                    onShowAllDates = { viewModel.showAllDatesMode() },
                                                    onOpenProductionTab = {
                                                        currentTab = DailyOpsTab.PRODUCTION
                                                    },
                                                    modifier = Modifier.weight(1f)
                                                )

                                                DailyOpsTab.RAW_MATERIAL -> RawMaterialScreen(
                                                    entries = data.rawMaterialEntries,
                                                    summary = data.rawMaterialSummary,
                                                    searchQuery = data.searchQuery,
                                                    showDateBadge = data.showAllDates,
                                                    dec2026SyncOverview = data.dec2026SyncOverview,
                                                    onOpenDec2026Sync = { showDec2026SyncSheet = true },
                                                    onAddIn = { bal ->
                                                        activeEditor = ActiveEditor.RawMaterial(
                                                            initialType = RawMaterialEntryType.IN,
                                                            prefillBalance = bal
                                                        )
                                                    },
                                                    onAddOut = { bal ->
                                                        activeEditor = ActiveEditor.RawMaterial(
                                                            initialType = RawMaterialEntryType.OUT,
                                                            prefillBalance = bal
                                                        )
                                                    },
                                                    onEditEntry = { entry ->
                                                        activeEditor = ActiveEditor.RawMaterial(
                                                            existing = entry,
                                                            initialType = entry.type
                                                        )
                                                    },
                                                    onDeleteEntry = { entryId -> viewModel.deleteRawMaterialEntry(entryId) },
                                                    modifier = Modifier.weight(1f)
                                                )

                                                DailyOpsTab.DELIVERY -> DeliveryScreen(
                                                    deliveries = data.deliveries,
                                                    ordersById = remember(data.allOrders) {
                                                        data.allOrders.associateBy { it.id }
                                                    },
                                                    collectorSuggestions = remember(userName, data.allOrders) {
                                                        val seen = linkedSetOf<String>()
                                                        buildList {
                                                            fun addUnique(raw: String?) {
                                                                val clean = raw?.trim()?.take(80).orEmpty()
                                                                if (clean.isNotEmpty() && seen.add(clean.lowercase())) {
                                                                    add(clean)
                                                                }
                                                            }
                                                            addUnique(userName)
                                                            data.allOrders.forEach { order ->
                                                                addUnique(order.lastCollectedBy)
                                                                order.paymentHistory.forEach { addUnique(it.collectedBy) }
                                                            }
                                                        }
                                                    },
                                                    showDateBadge = data.showAllDates,
                                                    activeDateKey = if (data.showAllDates) "" else data.selectedDateKey,
                                                    onGoToProduction = { currentTab = DailyOpsTab.PRODUCTION },
                                                    onEditDelivery = { delivery -> activeEditor = ActiveEditor.Delivery(delivery) },
                                                    onCollectDeliveryPayment = { delivery ->
                                                        activeEditor = ActiveEditor.CollectDeliveryPayment(delivery)
                                                    },
                                                    onUpdateStatus = { delivery, status ->
                                                        viewModel.updateDeliveryStatus(delivery, status)
                                                    },
                                                    onMarkConditionReceived = { delivery, receivedDate, alsoSyncOrder, collectedBy ->
                                                        viewModel.markConditionPaymentReceived(
                                                            delivery = delivery,
                                                            receivedDate = receivedDate,
                                                            alsoRecordOrderPayment = alsoSyncOrder,
                                                            collectedBy = collectedBy,
                                                            onSaved = {}
                                                        )
                                                    },
                                                    onDeleteDelivery = { deliveryId -> viewModel.deleteDelivery(deliveryId) },
                                                    modifier = Modifier.weight(1f)
                                                )

                                                DailyOpsTab.BANK_MOBILE -> BankMobileStatementScreen(
                                                    dashboard = data,
                                                    onOpenDueList = { activeOverlay = OverlayHub.DUE_LIST },
                                                    onAddExpenseClick = { activeEditor = ActiveEditor.Expense() },
                                                    onOpenOrder = { order -> activeEditor = ActiveEditor.Order(existing = order) },
                                                    onOpenDelivery = { delivery -> activeEditor = ActiveEditor.Delivery(delivery) },
                                                    onOpenExpense = { expense -> activeEditor = ActiveEditor.Expense(existing = expense) },
                                                    modifier = Modifier.weight(1f)
                                                )

                                                DailyOpsTab.ITEMS -> ItemsScreen(
                                                    dashboard = data,
                                                    onOpenItemLedger = { itemKey ->
                                                        reportInitialCustomerKey = null
                                                        reportInitialItemKey = itemKey
                                                        reportInitialMode = ReportMode.PRODUCT_WISE
                                                        activeOverlay = OverlayHub.REPORTS
                                                    },
                                                    onGoToOrders = {
                                                        currentTab = DailyOpsTab.ORDERS
                                                    },
                                                    modifier = Modifier.weight(1f)
                                                )

                                                DailyOpsTab.CUSTOMERS -> CustomersScreen(
                                                    customers = data.customers,
                                                    onAddCustomer = { activeEditor = ActiveEditor.Customer() },
                                                    onEditCustomer = { customer -> activeEditor = ActiveEditor.Customer(customer) },
                                                    onCreateOrderForCustomer = { customer ->
                                                        activeEditor = ActiveEditor.Order(prefillCustomer = customer)
                                                    },
                                                    onOpenReport = { customer ->
                                                        reportInitialCustomerKey = CustomerIdentityUtils.normalizeKey(
                                                            customer.name,
                                                            customer.phone
                                                        )
                                                        reportInitialMode = ReportMode.CUSTOMER_WISE
                                                        activeOverlay = OverlayHub.REPORTS
                                                    },
                                                    onDeleteCustomer = { customerId -> viewModel.deleteCustomer(customerId) },
                                                    modifier = Modifier.weight(1f)
                                                )

                                                DailyOpsTab.REGULAR_PRICE -> RegularPriceScreen(
                                                    items = data.regularPrices,
                                                    allItems = data.allRegularPrices,
                                                    activeBrandType = activePriceBrandTab,
                                                    searchQuery = data.searchQuery,
                                                    onSelectBrandType = { activePriceBrandTab = it },
                                                    onAddPriceItem = { brand ->
                                                        activeEditor = ActiveEditor.RegularPrice(defaultBrandType = brand)
                                                    },
                                                    onEditPriceItem = { priceItem ->
                                                        activeEditor = ActiveEditor.RegularPrice(
                                                            existing = priceItem,
                                                            defaultBrandType = priceItem.brandType
                                                        )
                                                    },
                                                    onDeletePriceItem = { priceId ->
                                                        viewModel.deleteRegularPrice(priceId)
                                                    },
                                                    modifier = Modifier.weight(1f)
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
        }
    }
    }

    val successData = (dashboardState as? UiState.Success)?.data
    val currentDateKey = successData?.selectedDateKey ?: vmSelectedDateKey
    val savedCustomers = successData?.allCustomers.orEmpty()
    val savedItems = successData?.savedItems.orEmpty()
    val customerItemPresets = successData?.customerItemPresets.orEmpty()
    val allRegularPrices = successData?.allRegularPrices.orEmpty()
    val collectorSuggestions = remember(
        userName,
        successData?.allOrders,
        successData?.allDeliveries
    ) {
        val seen = linkedSetOf<String>()
        buildList {
            fun addUnique(raw: String?) {
                val clean = raw?.trim()?.take(80).orEmpty()
                if (clean.isNotEmpty() && seen.add(clean.lowercase())) {
                    add(clean)
                }
            }
            addUnique(userName)
            successData?.allOrders?.forEach { order ->
                addUnique(order.lastCollectedBy)
                order.paymentHistory.forEach { addUnique(it.collectedBy) }
            }
            successData?.allDeliveries?.forEach { deliv ->
                addUnique(deliv.driverName)
            }
        }
    }

    when (val editor = activeEditor) {
        is ActiveEditor.Order -> {
            OrderEditorSheet(
                existingOrder = editor.existing,
                prefillCustomer = editor.prefillCustomer,
                savedCustomers = savedCustomers,
                savedItems = savedItems,
                customerItemPresets = customerItemPresets,
                allRegularPrices = allRegularPrices,
                existingOrders = successData?.allOrders.orEmpty(),
                collectorSuggestions = collectorSuggestions,
                globalSellProfitPercent = successData?.profitSettings?.defaultSellProfitPercent ?: 0.0,
                rawMaterialBalances = successData?.rawMaterialSummary?.balances.orEmpty(),
                historicalDailyProductions = successData?.allDailyProductions.orEmpty(),
                historicalQcRecords = successData?.allQcRecords.orEmpty(),
                defaultDateKey = currentDateKey,
                isSaving = isSaving,
                saveError = saveError,
                onDismiss = {
                    viewModel.clearSaveError()
                    activeEditor = null
                },
                onSaveItemToCatalog = { name, defaultSize, defaultBrandType, unit, unitPrice, defaultCostPrice, defaultProfitPercent ->
                    viewModel.saveItemToCatalog(
                        name = name,
                        defaultSize = defaultSize,
                        defaultBrandType = defaultBrandType,
                        unit = unit,
                        unitPrice = unitPrice,
                        defaultCostPrice = defaultCostPrice,
                        defaultProfitPercent = defaultProfitPercent
                    )
                },
                onSaveCustomerItemPreset = { custName, custPhone, itemName, itemSize, brandType, unit, unitPrice, costPrice, profitPercent ->
                    viewModel.saveCustomerItemPreset(
                        customerName = custName,
                        customerPhone = custPhone,
                        itemName = itemName,
                        itemSize = itemSize,
                        brandType = brandType,
                        unit = unit,
                        unitPrice = unitPrice,
                        costPrice = costPrice,
                        profitPercent = profitPercent
                    )
                },
                onSave = { targetExistingOrder, dateKey, customerId, customerName, customerPhone, items,
                           subtotalAmount, vatPercent, vatAmount, taxPercent, taxAmount,
                           totalAmount, totalCostAmount, profitPercent, paidAmount, deliveryAddress, estimatedDeliveryDate,
                           urgentDelivery, deliveryWithinDays, notes, status,
                           paymentStatus, paymentMethod, collectedBy, chequeNumber, chequePersonName, saveCustomerToDirectory ->
                    viewModel.saveOrder(
                        existingOrder = targetExistingOrder ?: editor.existing,
                        dateKey = dateKey,
                        customerId = customerId,
                        customerName = customerName,
                        customerPhone = customerPhone,
                        items = items,
                        subtotalAmount = subtotalAmount,
                        vatPercent = vatPercent,
                        vatAmount = vatAmount,
                        taxPercent = taxPercent,
                        taxAmount = taxAmount,
                        totalAmount = totalAmount,
                        totalCostAmount = totalCostAmount,
                        profitPercent = profitPercent,
                        paidAmount = paidAmount,
                        deliveryAddress = deliveryAddress,
                        estimatedDeliveryDate = estimatedDeliveryDate,
                        urgentDelivery = urgentDelivery,
                        deliveryWithinDays = deliveryWithinDays,
                        notes = notes,
                        status = status,
                        paymentStatus = paymentStatus,
                        paymentMethod = paymentMethod,
                        collectedBy = collectedBy,
                        chequeNumber = chequeNumber,
                        chequePersonName = chequePersonName,
                        saveCustomerToDirectory = saveCustomerToDirectory,
                        onSaved = { activeEditor = null }
                    )
                }
            )
        }

        is ActiveEditor.Production -> {
            val editBatchDeliveries = remember(successData?.allDeliveries, editor.existing?.id) {
                val bid = editor.existing?.id.orEmpty()
                if (bid.isBlank()) emptyList()
                else successData?.allDeliveries?.filter { it.productionId == bid }.orEmpty()
            }
            val editBatchOrderDue = remember(successData?.allOrders, editor.existing?.orderId) {
                editor.existing?.orderId?.takeIf { it.isNotBlank() }?.let { oid ->
                    successData?.allOrders?.firstOrNull { it.id == oid }?.dueAmount
                }
            }
            val combinedCustomerProfiles = remember(
                savedCustomers,
                successData?.allOrders,
                successData?.allProductions,
                successData?.allDailyProductions
            ) {
                ProductionQcSyncHelper.buildCombinedCustomerProfiles(
                    savedCustomers = savedCustomers,
                    allOrders = successData?.allOrders.orEmpty(),
                    allProductions = successData?.allProductions.orEmpty(),
                    allDailyProductions = successData?.allDailyProductions.orEmpty()
                )
            }
            ProductionEditorSheet(
                existingBatch = editor.existing,
                existingDeliveries = editBatchDeliveries,
                orderRemainingDue = editBatchOrderDue,
                savedCustomers = savedCustomers,
                allCustomerProfiles = combinedCustomerProfiles,
                activeDateKey = currentDateKey,
                prevDueSummary = editor.existing?.let { successData?.customerPrevDueMap?.get(it.id) },
                savedItems = savedItems,
                customerItemPresets = customerItemPresets,
                allRegularPrices = allRegularPrices,
                dailyProductionPools = successData?.dailyProductionPools.orEmpty(),
                rawMaterialBalances = successData?.rawMaterialSummary?.balances.orEmpty(),
                historicalDailyProductions = successData?.allDailyProductions.orEmpty(),
                historicalQcRecords = successData?.allQcRecords.orEmpty(),
                defaultDateKey = currentDateKey,
                initialMultiCustomerMode = editor.multiCustomerMode,
                isSaving = isSaving,
                saveError = saveError,
                onDismiss = {
                    viewModel.clearSaveError()
                    activeEditor = null
                },
                onOpenLogRun = editor.existing?.let { batch ->
                    {
                        viewModel.clearSaveError()
                        activeEditor = ActiveEditor.LogProductionRun(batch)
                    }
                },
                onSaveMultiCustomer = { dateKey, groups ->
                    viewModel.saveMultiCustomerProductionBatch(
                        dateKey = dateKey,
                        groups = groups,
                        onSaved = { activeEditor = null }
                    )
                },
                onSave = { dateKey, productName, batchCode, targetQty, producedQty, unit, unitPrice,
                           shiftOrLine, supervisor, rawMaterialNotes, status, items,
                           customerName, dailyProdConsumptions, rawMaterialLinks, qcLines ->
                    viewModel.saveProduction(
                        existingBatch = editor.existing,
                        dateKey = dateKey,
                        productName = productName,
                        batchCode = batchCode,
                        targetQty = targetQty,
                        producedQty = producedQty,
                        unit = unit,
                        unitPrice = unitPrice,
                        shiftOrLine = shiftOrLine,
                        supervisor = supervisor,
                        rawMaterialNotes = rawMaterialNotes,
                        status = status,
                        items = items,
                        customerName = customerName,
                        dailyProdConsumptions = dailyProdConsumptions,
                        rawMaterialLinks = rawMaterialLinks,
                        syncInlineQc = true,
                        qcLines = qcLines,
                        onSaved = { activeEditor = null }
                    )
                },
                onSubmitToDelivery = { dateKey, productName, batchCode, targetQty, producedQty, unit, unitPrice,
                                       shiftOrLine, supervisor, rawMaterialNotes, items,
                                       customerName, dailyProdConsumptions, deliveryDraft, rawMaterialLinks, qcLines ->
                    val existing = editor.existing
                    if (existing != null) {
                        viewModel.saveAndSubmitProductionFromEditor(
                            existingBatch = existing,
                            dateKey = dateKey,
                            productName = productName,
                            batchCode = batchCode,
                            targetQty = targetQty,
                            producedQty = producedQty,
                            unit = unit,
                            unitPrice = unitPrice,
                            shiftOrLine = shiftOrLine,
                            supervisor = supervisor,
                            rawMaterialNotes = rawMaterialNotes,
                            items = items,
                            customerName = customerName,
                            dailyProdConsumptions = dailyProdConsumptions,
                            deliveryDraft = deliveryDraft,
                            rawMaterialLinks = rawMaterialLinks,
                            syncInlineQc = true,
                            qcLines = qcLines,
                            onPreparedForDelivery = { updatedBatch ->
                                activeEditor = ActiveEditor.SubmitToDelivery(updatedBatch)
                            },
                            onSubmitted = { activeEditor = null }
                        )
                    }
                }
            )
        }

        is ActiveEditor.DailyProduction -> {
            DailyProductionEditorSheet(
                existingLog = editor.existing,
                prefillCustomerName = editor.prefillCustomerName,
                prefillItemName = editor.prefillItemName,
                prefillItemSize = editor.prefillItemSize,
                prefillBrandType = editor.prefillBrandType,
                prefillUnit = editor.prefillUnit,
                savedCustomers = savedCustomers,
                savedItems = savedItems,
                customerItemPresets = customerItemPresets,
                allRegularPrices = allRegularPrices,
                existingPools = successData?.dailyProductionPools.orEmpty(),
                rawMaterialBalances = successData?.rawMaterialSummary?.balances.orEmpty(),
                historicalDailyProductions = successData?.allDailyProductions.orEmpty(),
                existingQcRecords = successData?.allQcRecords.orEmpty(),
                defaultDateKey = currentDateKey,
                isSaving = isSaving,
                saveError = saveError,
                onDismiss = {
                    viewModel.clearSaveError()
                    activeEditor = null
                },
                onSave = { dateKey, customerName, itemName, itemSize, brandType,
                           producedQty, qcPassedQty, packedQty, rejectedQty, unit,
                           shiftOrLine, supervisor, packBatchNo, notes,
                           rawMaterialLinks, qcRawMaterialLinks ->
                    viewModel.saveDailyProduction(
                        existingLog = editor.existing,
                        dateKey = dateKey,
                        customerName = customerName,
                        itemName = itemName,
                        itemSize = itemSize,
                        brandType = brandType,
                        producedQty = producedQty,
                        qcPassedQty = qcPassedQty,
                        packedQty = packedQty,
                        rejectedQty = rejectedQty,
                        unit = unit,
                        shiftOrLine = shiftOrLine,
                        supervisor = supervisor,
                        packBatchNo = packBatchNo,
                        notes = notes,
                        rawMaterialLinks = rawMaterialLinks,
                        qcRawMaterialLinks = qcRawMaterialLinks,
                        onSaved = { activeEditor = null }
                    )
                },
                onSaveBatch = { dateKey, items, shiftOrLine, supervisor, packBatchNo, notes ->
                    viewModel.saveDailyProductionBatch(
                        dateKey = dateKey,
                        items = items,
                        shiftOrLine = shiftOrLine,
                        supervisor = supervisor,
                        packBatchNo = packBatchNo,
                        notes = notes,
                        onSaved = { activeEditor = null }
                    )
                }
            )
        }

        is ActiveEditor.RawMaterial -> {
            RawMaterialEditorSheet(
                existingEntry = editor.existing,
                initialEntryType = editor.initialType,
                prefillBalance = editor.prefillBalance,
                existingBalances = successData?.rawMaterialSummary?.balances.orEmpty(),
                defaultDateKey = currentDateKey,
                isSaving = isSaving,
                saveError = saveError,
                onDismiss = {
                    viewModel.clearSaveError()
                    activeEditor = null
                },
                onSave = { dateKey, entryType, materialName, materialCategory, materialSize,
                           materialNature, lowStockThreshold,
                           quantity, unit, unitCost, totalCost, paidAmount,
                           supplierName, referenceNo, usedFor, notes ->
                    viewModel.saveRawMaterialEntry(
                        existingEntry = editor.existing,
                        dateKey = dateKey,
                        entryType = entryType,
                        materialName = materialName,
                        materialCategory = materialCategory,
                        materialSize = materialSize,
                        materialNature = materialNature,
                        lowStockThreshold = lowStockThreshold,
                        quantity = quantity,
                        unit = unit,
                        unitCost = unitCost,
                        totalCost = totalCost,
                        paidAmount = paidAmount,
                        supplierName = supplierName,
                        referenceNo = referenceNo,
                        usedFor = usedFor,
                        notes = notes,
                        onSaved = { activeEditor = null }
                    )
                }
            )
        }

        is ActiveEditor.Qc -> {
            QcEditorSheet(
                existingRecord = editor.existing,
                prefillSummary = editor.prefillSummary,
                savedCustomers = savedCustomers,
                savedItems = savedItems,
                allRegularPrices = allRegularPrices,
                rawMaterialBalances = successData?.rawMaterialSummary?.balances.orEmpty(),
                historicalQcRecords = successData?.allQcRecords.orEmpty(),
                defaultDateKey = currentDateKey,
                isSaving = isSaving,
                saveError = saveError,
                onDismiss = {
                    viewModel.clearSaveError()
                    activeEditor = null
                },
                onSaveSingle = { dateKey, customerName, itemName, itemSize, brandType,
                                 qcPassedQty, packedQty, rejectedQty, dispatchedQty, unit,
                                 inspectorName, packBatchNo, notes, rawMaterialLinks ->
                    viewModel.saveQcRecord(
                        existingRecord = editor.existing,
                        dateKey = dateKey,
                        customerName = customerName,
                        itemName = itemName,
                        itemSize = itemSize,
                        brandType = brandType,
                        qcPassedQty = qcPassedQty,
                        packedQty = packedQty,
                        rejectedQty = rejectedQty,
                        dispatchedQty = dispatchedQty,
                        unit = unit,
                        inspectorName = inspectorName,
                        packBatchNo = packBatchNo,
                        notes = notes,
                        rawMaterialLinks = rawMaterialLinks,
                        onSaved = { activeEditor = null }
                    )
                },
                onSaveBatch = { dateKey, items, inspectorName, packBatchNo, notes ->
                    viewModel.saveQcRecordBatch(
                        dateKey = dateKey,
                        items = items,
                        inspectorName = inspectorName,
                        packBatchNo = packBatchNo,
                        notes = notes,
                        onSaved = { activeEditor = null }
                    )
                }
            )
        }

        is ActiveEditor.QcDispatch -> {
            QcDispatchReadyDialog(
                record = editor.record,
                onDismiss = { activeEditor = null },
                onConfirmDispatchedQty = { newDispatchedQty ->
                    viewModel.updateQcDispatchedQty(
                        record = editor.record,
                        newDispatchedQty = newDispatchedQty
                    )
                    activeEditor = null
                }
            )
        }

        is ActiveEditor.LogProductionRun -> {
            val runBatchDeliveries = remember(successData?.allDeliveries, editor.batch.id) {
                successData?.allDeliveries?.filter { it.productionId == editor.batch.id }.orEmpty()
            }
            LogProductionRunSheet(
                batch = editor.batch,
                existingDeliveries = runBatchDeliveries,
                dailyProductionPools = successData?.dailyProductionPools.orEmpty(),
                defaultDateKey = currentDateKey,
                isSaving = isSaving,
                saveError = saveError,
                onDismiss = {
                    viewModel.clearSaveError()
                    activeEditor = null
                },
                onSaveRun = { runDate, runLines, shiftOrLine, supervisor, notes, dailyProdConsumptions, dispatchAfterSave ->
                    viewModel.addProductionRun(
                        batch = editor.batch,
                        runDate = runDate,
                        runLines = runLines,
                        shiftOrLine = shiftOrLine,
                        supervisor = supervisor,
                        notes = notes,
                        dailyProdConsumptions = dailyProdConsumptions,
                        onSaved = { updatedBatch ->
                            activeEditor = if (dispatchAfterSave) {
                                ActiveEditor.SubmitToDelivery(updatedBatch)
                            } else {
                                null
                            }
                        }
                    )
                }
            )
        }

        is ActiveEditor.SubmitToDelivery -> {
            val allDelivsForBatch = remember(successData?.allDeliveries, editor.batch.id) {
                successData?.allDeliveries
                    ?.filter { d ->
                        d.productionId == editor.batch.id || d.id in editor.batch.effectiveDeliveryIds
                    }
                    .orEmpty()
            }
            val linkedOrderDue = remember(successData?.allOrders, editor.batch.orderId) {
                editor.batch.orderId.takeIf { it.isNotBlank() }?.let { oid ->
                    successData?.allOrders?.firstOrNull { it.id == oid }?.dueAmount
                }
            }
            SubmitProductionToDeliverySheet(
                batch = editor.batch,
                existingDeliveries = allDelivsForBatch,
                orderRemainingDue = linkedOrderDue,
                savedCustomers = savedCustomers,
                savedItems = savedItems,
                customerItemPresets = customerItemPresets,
                allRegularPrices = allRegularPrices,
                defaultDateKey = currentDateKey,
                isSaving = isSaving,
                saveError = saveError,
                onDismiss = {
                    viewModel.clearSaveError()
                    activeEditor = null
                },
                onSubmit = { dispatchDateKey, dispatchedQty, dispatchedItems, targetDeliveryId,
                             producedQtyOverride, updatedProductionItems,
                             customerName, customerPhone, deliveryAddress, deliveryMedia,
                             driverName, vehicleNote, courierName, courierBranch, courierSlipNo, companyChallanNo,
                             conditionEnabled, conditionAmount, conditionReceived, conditionReceivedDate,
                             deliveryAmount, codAmount, deliveryFee, courierChargePayer,
                             paymentTerm, paidAmount, dueAmount, paymentMethod, collectedBy,
                             chequeNumber, chequePersonName, notes ->
                    viewModel.submitProductionToDelivery(
                        batch = editor.batch,
                        dispatchDateKey = dispatchDateKey,
                        dispatchedQty = dispatchedQty,
                        dispatchedItems = dispatchedItems,
                        targetDeliveryId = targetDeliveryId,
                        producedQtyOverride = producedQtyOverride,
                        updatedProductionItems = updatedProductionItems,
                        customerName = customerName,
                        customerPhone = customerPhone,
                        deliveryAddress = deliveryAddress,
                        deliveryMedia = deliveryMedia,
                        driverName = driverName,
                        vehicleNote = vehicleNote,
                        courierName = courierName,
                        courierBranch = courierBranch,
                        courierSlipNo = courierSlipNo,
                        companyChallanNo = companyChallanNo,
                        conditionEnabled = conditionEnabled,
                        conditionAmount = conditionAmount,
                        conditionReceived = conditionReceived,
                        conditionReceivedDate = conditionReceivedDate,
                        deliveryAmount = deliveryAmount,
                        codAmount = codAmount,
                        deliveryFee = deliveryFee,
                        courierChargePayer = courierChargePayer,
                        paymentTerm = paymentTerm,
                        paidAmount = paidAmount,
                        dueAmount = dueAmount,
                        paymentMethod = paymentMethod,
                        collectedBy = collectedBy,
                        chequeNumber = chequeNumber,
                        chequePersonName = chequePersonName,
                        notes = notes,
                        onSubmitted = { activeEditor = null }
                    )
                }
            )
        }

        is ActiveEditor.Delivery -> {
            DeliveryEditorSheet(
                existingDelivery = editor.existing,
                isSaving = isSaving,
                saveError = saveError,
                onDismiss = {
                    viewModel.clearSaveError()
                    activeEditor = null
                },
                onSave = { dateKey, customerName, customerPhone, deliveryAddress, itemsSummary,
                           deliveryMedia, driverName, vehicleNote, courierName,
                           courierBranch, courierSlipNo, companyChallanNo, conditionEnabled,
                           conditionAmount, conditionReceived, conditionReceivedDate,
                           deliveryAmount, paymentTerm, paidAmount, dueAmount,
                           codAmount, deliveryFee, courierChargePayer, notes, status,
                           paymentMethod, collectedBy, chequeNumber, chequePersonName ->
                    viewModel.updateExistingDelivery(
                        delivery = editor.existing,
                        dateKey = dateKey,
                        customerName = customerName,
                        customerPhone = customerPhone,
                        deliveryAddress = deliveryAddress,
                        itemsSummary = itemsSummary,
                        deliveryMedia = deliveryMedia,
                        driverName = driverName,
                        vehicleNote = vehicleNote,
                        courierName = courierName,
                        courierBranch = courierBranch,
                        courierSlipNo = courierSlipNo,
                        companyChallanNo = companyChallanNo,
                        conditionEnabled = conditionEnabled,
                        conditionAmount = conditionAmount,
                        conditionReceived = conditionReceived,
                        conditionReceivedDate = conditionReceivedDate,
                        deliveryAmount = deliveryAmount,
                        paymentTerm = paymentTerm,
                        paidAmount = paidAmount,
                        dueAmount = dueAmount,
                        codAmount = codAmount,
                        deliveryFee = deliveryFee,
                        courierChargePayer = courierChargePayer,
                        notes = notes,
                        status = status,
                        paymentMethod = paymentMethod,
                        collectedBy = collectedBy,
                        chequeNumber = chequeNumber,
                        chequePersonName = chequePersonName,
                        onSaved = { activeEditor = null }
                    )
                }
            )
        }

        is ActiveEditor.Customer -> {
            CustomerEditorSheet(
                existingCustomer = editor.existing,
                isSaving = isSaving,
                saveError = saveError,
                onDismiss = {
                    viewModel.clearSaveError()
                    activeEditor = null
                },
                onSave = { name, businessType, phone, address, notes, defaultProfitPercent ->
                    viewModel.saveCustomer(
                        existingCustomer = editor.existing,
                        name = name,
                        businessType = businessType,
                        phone = phone,
                        address = address,
                        notes = notes,
                        defaultProfitPercent = defaultProfitPercent,
                        onSaved = { activeEditor = null }
                    )
                }
            )
        }

        is ActiveEditor.CollectPayment -> {
            val pendingCondDelivs = remember(successData?.allDeliveries, editor.order.id) {
                successData?.allDeliveries
                    ?.filter { d ->
                        d.orderId == editor.order.id &&
                            d.conditionEnabled &&
                            !d.conditionReceived
                    }
                    .orEmpty()
            }
            CollectPaymentSheet(
                order = editor.order,
                pendingConditionDeliveries = pendingCondDelivs,
                collectorSuggestions = collectorSuggestions,
                defaultDateKey = currentDateKey,
                isSaving = isSaving,
                saveError = saveError,
                onDismiss = {
                    viewModel.clearSaveError()
                    activeEditor = null
                },
                onConfirmPayment = { amountPaidNow, paidDate, paymentMethod, collectedBy, referenceNote, markConditionDeliveryIds, chequeNumber, chequePersonName ->
                    viewModel.collectDuePayment(
                        order = editor.order,
                        amountPaidNow = amountPaidNow,
                        paidDate = paidDate,
                        paymentMethod = paymentMethod,
                        collectedBy = collectedBy,
                        referenceNote = referenceNote,
                        markConditionDeliveryIds = markConditionDeliveryIds,
                        chequeNumber = chequeNumber,
                        chequePersonName = chequePersonName,
                        onSaved = { activeEditor = null }
                    )
                }
            )
        }

        is ActiveEditor.CollectDeliveryPayment -> {
            CollectDeliveryPaymentSheet(
                delivery = editor.delivery,
                collectorSuggestions = collectorSuggestions,
                defaultDateKey = currentDateKey,
                isSaving = isSaving,
                saveError = saveError,
                onDismiss = {
                    viewModel.clearSaveError()
                    activeEditor = null
                },
                onConfirmPayment = { amountPaidNow, paidDate, paymentMethod, collectedBy, referenceNote, alsoSyncLinkedOrder, chequeNumber, chequePersonName ->
                    viewModel.collectDeliveryPayment(
                        delivery = editor.delivery,
                        amountPaidNow = amountPaidNow,
                        paidDate = paidDate,
                        paymentMethod = paymentMethod,
                        collectedBy = collectedBy,
                        referenceNote = referenceNote,
                        alsoSyncLinkedOrder = alsoSyncLinkedOrder,
                        chequeNumber = chequeNumber,
                        chequePersonName = chequePersonName,
                        onSaved = { activeEditor = null }
                    )
                }
            )
        }

        is ActiveEditor.RegularPrice -> {
            RegularPriceEditorSheet(
                existingPrice = editor.existing,
                defaultBrandType = editor.defaultBrandType,
                savedItems = savedItems,
                allRegularPrices = successData?.allRegularPrices.orEmpty(),
                isSaving = isSaving,
                saveError = saveError,
                onDismiss = {
                    viewModel.clearSaveError()
                    activeEditor = null
                },
                onSave = { brandType, itemName, itemSize, itemColor, unit, unitPrice, costPrice, profitPercent, notes ->
                    viewModel.saveRegularPrice(
                        existingPrice = editor.existing,
                        brandType = brandType,
                        itemName = itemName,
                        itemSize = itemSize,
                        itemColor = itemColor,
                        unit = unit,
                        unitPrice = unitPrice,
                        costPrice = costPrice,
                        profitPercent = profitPercent,
                        notes = notes,
                        onSaved = {
                            activePriceBrandTab = brandType
                            activeEditor = null
                        }
                    )
                },
                onSaveBatch = { entries ->
                    viewModel.saveRegularPricesBatch(
                        entries = entries,
                        onSaved = {
                            val lastBrand = entries.lastOrNull()?.brandType
                            if (lastBrand in ItemCatalogUtils.BRAND_TYPES) {
                                activePriceBrandTab = lastBrand!!
                            }
                            activeEditor = null
                        }
                    )
                }
            )
        }

        is ActiveEditor.Expense -> {
            ExpenseEditorSheet(
                existingExpense = editor.existing,
                defaultDateKey = currentDateKey,
                isSaving = isSaving,
                saveError = saveError,
                onDismiss = {
                    viewModel.clearSaveError()
                    activeEditor = null
                },
                onSave = { dateKey, category, title, amount, paymentMethod, notes, chequeNumber, chequePersonName ->
                    viewModel.saveExpense(
                        existingExpense = editor.existing,
                        dateKey = dateKey,
                        category = category,
                        title = title,
                        amount = amount,
                        paymentMethod = paymentMethod,
                        notes = notes,
                        chequeNumber = chequeNumber,
                        chequePersonName = chequePersonName,
                        onSaved = { activeEditor = null }
                    )
                },
                onDelete = { expenseId ->
                    viewModel.deleteExpense(
                        expenseId = expenseId,
                        onDeleted = { activeEditor = null }
                    )
                }
            )
        }

        is ActiveEditor.GlobalProfitSettings -> {
            val allTimeProfitStats = remember(successData) {
                if (successData != null) {
                    com.example.data.model.DashboardProfitCalculator.compute(
                        allOrders = successData.allOrders,
                        allDeliveries = successData.allDeliveries,
                        allExpenses = successData.allExpenses,
                        selectedDateKey = successData.selectedDateKey,
                        allCustomers = successData.allCustomers,
                        savedItems = successData.savedItems,
                        regularPrices = successData.allRegularPrices,
                        customerItemPresets = successData.customerItemPresets,
                        profitSettings = successData.profitSettings
                    ).allTime
                } else {
                    com.example.data.model.PeriodProfitStats()
                }
            }
            com.example.ui.components.GlobalProfitPercentDialog(
                currentPercent = successData?.profitSettings?.defaultSellProfitPercent ?: 0.0,
                totalRevenueExclTax = allTimeProfitStats.revenueExclTax,
                totalOperatingExpenses = allTimeProfitStats.totalOperatingExpenses,
                isSaving = isSaving,
                saveError = saveError,
                onDismiss = {
                    viewModel.clearSaveError()
                    activeEditor = null
                },
                onSave = { percent ->
                    viewModel.saveProfitSettings(
                        defaultSellProfitPercent = percent,
                        onSaved = { activeEditor = null }
                    )
                }
            )
        }

        null -> Unit
    }

    if (showNotificationsSheet) {
        DeliveryNotificationsSheet(
            reminders = allReminders,
            hasPhonePermission = hasPhoneNotifPermission,
            onRequestPhonePermission = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            },
            onOpenOrder = { orderId ->
                showNotificationsSheet = false
                val matched = successData?.allOrders?.firstOrNull { it.id == orderId }
                if (matched != null) {
                    activeEditor = ActiveEditor.Order(existing = matched)
                } else {
                    currentTab = DailyOpsTab.ORDERS
                }
            },
            onDismiss = { showNotificationsSheet = false }
        )
    }

    if (showDec2026SyncSheet && successData != null) {
        Dec2026RawMaterialSyncSheet(
            overview = successData.dec2026SyncOverview,
            rawMaterialBalances = successData.rawMaterialSummary.balances,
            isSaving = isSaving,
            onDismiss = { showDec2026SyncSheet = false },
            onSyncNow = { recipes ->
                viewModel.syncDecember2026ProductionsToRawMaterials(
                    itemRecipes = recipes,
                    onComplete = { showDec2026SyncSheet = false }
                )
            }
        )
    }
}
