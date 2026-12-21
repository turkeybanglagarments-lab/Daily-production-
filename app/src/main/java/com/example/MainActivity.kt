package com.example

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Factory
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Factory
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.People
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.configureAppCheck
import com.example.auth.signOut
import com.example.data.model.CustomerIdentityUtils
import com.example.data.model.CustomerOrder
import com.example.data.model.CustomerProfile
import com.example.data.model.DeliveryRecord
import com.example.data.model.DeliveryStatus
import com.example.data.model.ProductionBatch
import com.example.data.repository.DailyOpsRepository
import com.example.notifications.DeliveryNotificationHelper
import com.example.notifications.DeliveryReminderPrefs
import com.example.notifications.DeliveryReminderScheduler
import com.example.reports.ReportMode
import com.example.ui.components.DailyOpsTopHeader
import com.example.ui.components.DateNavigatorBar
import com.example.ui.components.SearchFieldBar
import com.example.ui.components.SpaceCyberBackdrop
import com.example.ui.components.VaultSecurityPrefs
import com.example.ui.screens.AiToolsDashboardScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CustomersScreen
import com.example.ui.screens.DeliveryScreen
import com.example.ui.screens.DueListScreen
import com.example.ui.screens.OrdersScreen
import com.example.ui.screens.OverviewScreen
import com.example.ui.screens.ProductionScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SecurityScannerScreen
import com.example.ui.sheets.CollectPaymentSheet
import com.example.ui.sheets.CustomerEditorSheet
import com.example.ui.sheets.DeliveryEditorSheet
import com.example.ui.sheets.DeliveryNotificationsSheet
import com.example.ui.sheets.DeliveryReminderBanner
import com.example.ui.sheets.OrderEditorSheet
import com.example.ui.sheets.ProductionEditorSheet
import com.example.ui.sheets.SubmitProductionToDeliverySheet
import com.example.ui.theme.CosmicNavySurface
import com.example.ui.theme.DailyOpsTheme
import com.example.ui.theme.DeepNavyBg
import com.example.ui.theme.GlassNavyElevated
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.TextIcePrimary
import com.example.ui.theme.TextNebulaMuted
import com.example.ui.viewmodel.DailyOpsDashboardUi
import com.example.ui.viewmodel.DailyOpsViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private enum class DailyOpsTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    OVERVIEW("Dashboard", Icons.Filled.Dashboard, Icons.Outlined.Dashboard, "tab_overview"),
    ORDERS("Orders", Icons.AutoMirrored.Filled.ReceiptLong, Icons.AutoMirrored.Outlined.ReceiptLong, "tab_orders"),
    PRODUCTION("Production", Icons.Filled.Factory, Icons.Outlined.Factory, "tab_production"),
    DELIVERY("Delivery", Icons.Filled.LocalShipping, Icons.Outlined.LocalShipping, "tab_delivery"),
    CUSTOMERS("Customers", Icons.Filled.People, Icons.Outlined.People, "tab_customers")
}

private enum class OverlayHub {
    NONE,
    REPORTS,
    DUE_LIST,
    AI_TOOLS,
    SECURITY_VAULT
}

private sealed interface ActiveEditor {
    data class Order(
        val existing: CustomerOrder? = null,
        val prefillCustomer: CustomerProfile? = null
    ) : ActiveEditor

    data class CollectPayment(val order: CustomerOrder) : ActiveEditor
    data class Production(val existing: ProductionBatch? = null) : ActiveEditor
    data class SubmitToDelivery(val batch: ProductionBatch) : ActiveEditor
    data class Delivery(val existing: DeliveryRecord) : ActiveEditor
    data class Customer(val existing: CustomerProfile? = null) : ActiveEditor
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
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val saveError by viewModel.saveError.collectAsStateWithLifecycle()
    val syncAlert by viewModel.syncAlert.collectAsStateWithLifecycle()
    val vmSelectedDateKey by viewModel.selectedDateKey.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var currentTab by rememberSaveable { mutableStateOf(DailyOpsTab.OVERVIEW) }
    var activeEditor by remember { mutableStateOf<ActiveEditor?>(null) }
    var showNotificationsSheet by rememberSaveable { mutableStateOf(false) }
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

    LaunchedEffect(Unit) {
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

    val loadedDashboard = (dashboardState as? UiState.Success)?.data
    val allReminders = loadedDashboard?.deliveryReminders.orEmpty()
    val urgentReminders = allReminders.filter { it.isUrgent }
    val activeBannerReminders = urgentReminders.filter { it.notificationKey !in dismissedBannerKeys }
    val unreadUrgentCount = urgentReminders.count { it.notificationKey !in readInAppKeys }

    LaunchedEffect(loadedDashboard?.allOrders, loadedDashboard?.allDeliveries, hasPhoneNotifPermission) {
        val data = loadedDashboard ?: return@LaunchedEffect
        DeliveryReminderPrefs.saveTrackedOrders(context, data.allOrders, data.allDeliveries)
        DeliveryNotificationHelper.dispatchOneDayBeforeNotifications(context, data.deliveryReminders)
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

    if (activeOverlay != OverlayHub.NONE) {
        BackHandler {
            activeOverlay = OverlayHub.NONE
            reportInitialCustomerKey = null
            reportInitialMode = null
        }
    } else if (currentTab != DailyOpsTab.OVERVIEW) {
        BackHandler { currentTab = DailyOpsTab.OVERVIEW }
    }

    SpaceCyberBackdrop {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useNavRail && activeOverlay == OverlayHub.NONE) {
                        Surface(
                            color = CosmicNavySurface.copy(alpha = 0.94f),
                            border = BorderStroke(1.dp, GlassNavyElevated),
                            shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
                            modifier = Modifier.navigationBarsPadding()
                        ) {
                            NavigationBar(
                                containerColor = Color.Transparent,
                                tonalElevation = 0.dp
                            ) {
                                DailyOpsTab.entries.forEach { tab ->
                                    val selected = currentTab == tab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { currentTab = tab },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = tab.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = NeonCyan,
                                            selectedTextColor = NeonCyan,
                                            indicatorColor = NeonCyan.copy(alpha = 0.16f),
                                            unselectedIconColor = TextNebulaMuted,
                                            unselectedTextColor = TextNebulaMuted
                                        ),
                                        modifier = Modifier.testTag(tab.testTag)
                                    )
                                }
                            }
                        }
                    }
                },
                floatingActionButton = {
                    if (activeOverlay == OverlayHub.NONE && currentTab != DailyOpsTab.DELIVERY) {
                        FloatingActionButton(
                            onClick = {
                                activeEditor = when (currentTab) {
                                    DailyOpsTab.OVERVIEW, DailyOpsTab.ORDERS -> ActiveEditor.Order()
                                    DailyOpsTab.PRODUCTION -> ActiveEditor.Production()
                                    DailyOpsTab.CUSTOMERS -> ActiveEditor.Customer()
                                    DailyOpsTab.DELIVERY -> null
                                }
                            },
                            containerColor = NeonCyan,
                            contentColor = DeepNavyBg,
                            modifier = Modifier.testTag("main_fab_add")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = when (currentTab) {
                                    DailyOpsTab.PRODUCTION -> "Add production batch"
                                    DailyOpsTab.CUSTOMERS -> "Add customer"
                                    else -> "Add customer order"
                                }
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useNavRail && activeOverlay == OverlayHub.NONE) {
                        NavigationRail(
                            containerColor = CosmicNavySurface.copy(alpha = 0.92f),
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            DailyOpsTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = NeonCyan,
                                        selectedTextColor = NeonCyan,
                                        indicatorColor = NeonCyan.copy(alpha = 0.16f),
                                        unselectedIconColor = TextNebulaMuted,
                                        unselectedTextColor = TextNebulaMuted
                                    ),
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Column(
                            modifier = Modifier
                                .widthIn(max = 840.dp)
                                .fillMaxSize()
                        ) {
                            DailyOpsTopHeader(
                                userEmail = userEmail,
                                userName = userName,
                                unreadNotificationsCount = unreadUrgentCount,
                                onOpenNotifications = {
                                    val urgentKeys = urgentReminders.map { it.notificationKey }
                                    DeliveryReminderPrefs.markAllRead(context, urgentKeys)
                                    readInAppKeys = DeliveryReminderPrefs.getReadInAppKeys(context)
                                    showNotificationsSheet = true
                                },
                                onOpenReports = {
                                    reportInitialCustomerKey = null
                                    reportInitialMode = null
                                    activeOverlay = OverlayHub.REPORTS
                                },
                                onOpenAiHub = { activeOverlay = OverlayHub.AI_TOOLS },
                                onOpenSecurityVault = { activeOverlay = OverlayHub.SECURITY_VAULT },
                                onSignOutConfirmed = {
                                    signOut(credentialManager = credentialManager, scope = scope)
                                }
                            )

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
                                        initialMode = reportInitialMode,
                                        onShowMessage = { msg ->
                                            scope.launch { snackbarHostState.showSnackbar(msg) }
                                        },
                                        onBackToHome = {
                                            activeOverlay = OverlayHub.NONE
                                            reportInitialCustomerKey = null
                                            reportInitialMode = null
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
                                        onEditOrder = { order ->
                                            activeEditor = ActiveEditor.Order(existing = order)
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
                                            if (currentTab != DailyOpsTab.CUSTOMERS) {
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
                                                    query = data.searchQuery,
                                                    placeholder = when (currentTab) {
                                                        DailyOpsTab.ORDERS -> "Search customer, item, phone..."
                                                        DailyOpsTab.PRODUCTION -> "Search product, order, batch..."
                                                        DailyOpsTab.DELIVERY -> "Search recipient, driver, address..."
                                                        DailyOpsTab.CUSTOMERS -> "Search customer name, phone, address..."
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
                                                    onAddCustomerClick = { activeEditor = ActiveEditor.Customer() },
                                                    onOpenReports = {
                                                        reportInitialCustomerKey = null
                                                        reportInitialMode = null
                                                        activeOverlay = OverlayHub.REPORTS
                                                    },
                                                    onOpenDueList = { activeOverlay = OverlayHub.DUE_LIST },
                                                    onOpenAiHub = { activeOverlay = OverlayHub.AI_TOOLS },
                                                    onOpenSecurityVault = { activeOverlay = OverlayHub.SECURITY_VAULT },
                                                    onNavigateOrders = { currentTab = DailyOpsTab.ORDERS },
                                                    onNavigateProduction = { currentTab = DailyOpsTab.PRODUCTION },
                                                    onNavigateDelivery = { currentTab = DailyOpsTab.DELIVERY },
                                                    onNavigateCustomers = { currentTab = DailyOpsTab.CUSTOMERS },
                                                    onEditOrder = { order -> activeEditor = ActiveEditor.Order(existing = order) },
                                                    onEditProduction = { batch -> activeEditor = ActiveEditor.Production(batch) },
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
                                                    onAddOrder = { activeEditor = ActiveEditor.Order() },
                                                    onOpenDueList = { activeOverlay = OverlayHub.DUE_LIST },
                                                    onEditOrder = { order -> activeEditor = ActiveEditor.Order(existing = order) },
                                                    onCollectPayment = { order -> activeEditor = ActiveEditor.CollectPayment(order) },
                                                    onUpdateOrderStatus = { order, status, pay ->
                                                        viewModel.updateOrderStatus(order, status, pay)
                                                    },
                                                    onDeleteOrder = { orderId -> viewModel.deleteOrder(orderId) },
                                                    modifier = Modifier.weight(1f)
                                                )

                                                DailyOpsTab.PRODUCTION -> ProductionScreen(
                                                    batches = data.productions,
                                                    customerPrevDueMap = data.customerPrevDueMap,
                                                    showDateBadge = data.showAllDates,
                                                    onAddBatch = { activeEditor = ActiveEditor.Production() },
                                                    onEditBatch = { batch -> activeEditor = ActiveEditor.Production(batch) },
                                                    onStepBatch = { batch, delta ->
                                                        viewModel.stepProductionQty(batch, delta)
                                                    },
                                                    onSubmitToDelivery = { batch ->
                                                        activeEditor = ActiveEditor.SubmitToDelivery(batch)
                                                    },
                                                    onDeleteBatch = { batchId -> viewModel.deleteProduction(batchId) },
                                                    modifier = Modifier.weight(1f)
                                                )

                                                DailyOpsTab.DELIVERY -> DeliveryScreen(
                                                    deliveries = data.deliveries,
                                                    showDateBadge = data.showAllDates,
                                                    onGoToProduction = { currentTab = DailyOpsTab.PRODUCTION },
                                                    onEditDelivery = { delivery -> activeEditor = ActiveEditor.Delivery(delivery) },
                                                    onUpdateStatus = { delivery, status ->
                                                        viewModel.updateDeliveryStatus(delivery, status)
                                                    },
                                                    onDeleteDelivery = { deliveryId -> viewModel.deleteDelivery(deliveryId) },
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
                collectorSuggestions = collectorSuggestions,
                defaultDateKey = currentDateKey,
                isSaving = isSaving,
                saveError = saveError,
                onDismiss = {
                    viewModel.clearSaveError()
                    activeEditor = null
                },
                onSaveItemToCatalog = { name, defaultSize, defaultBrandType, unit, unitPrice ->
                    viewModel.saveItemToCatalog(name, defaultSize, defaultBrandType, unit, unitPrice)
                },
                onSaveCustomerItemPreset = { custName, custPhone, itemName, itemSize, brandType, unit, unitPrice ->
                    viewModel.saveCustomerItemPreset(
                        customerName = custName,
                        customerPhone = custPhone,
                        itemName = itemName,
                        itemSize = itemSize,
                        brandType = brandType,
                        unit = unit,
                        unitPrice = unitPrice
                    )
                },
                onSave = { dateKey, customerId, customerName, customerPhone, items,
                           totalAmount, paidAmount, deliveryAddress, estimatedDeliveryDate,
                           urgentDelivery, deliveryWithinDays, notes, status,
                           paymentStatus, collectedBy, saveCustomerToDirectory ->
                    viewModel.saveOrder(
                        existingOrder = editor.existing,
                        dateKey = dateKey,
                        customerId = customerId,
                        customerName = customerName,
                        customerPhone = customerPhone,
                        items = items,
                        totalAmount = totalAmount,
                        paidAmount = paidAmount,
                        deliveryAddress = deliveryAddress,
                        estimatedDeliveryDate = estimatedDeliveryDate,
                        urgentDelivery = urgentDelivery,
                        deliveryWithinDays = deliveryWithinDays,
                        notes = notes,
                        status = status,
                        paymentStatus = paymentStatus,
                        collectedBy = collectedBy,
                        saveCustomerToDirectory = saveCustomerToDirectory,
                        onSaved = { activeEditor = null }
                    )
                }
            )
        }

        is ActiveEditor.Production -> {
            ProductionEditorSheet(
                existingBatch = editor.existing,
                prevDueSummary = editor.existing?.let { successData?.customerPrevDueMap?.get(it.id) },
                savedItems = savedItems,
                defaultDateKey = currentDateKey,
                isSaving = isSaving,
                saveError = saveError,
                onDismiss = {
                    viewModel.clearSaveError()
                    activeEditor = null
                },
                onSave = { dateKey, productName, batchCode, targetQty, producedQty, unit, unitPrice,
                           shiftOrLine, supervisor, rawMaterialNotes, status, items ->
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
                        onSaved = { activeEditor = null }
                    )
                },
                onSubmitToDelivery = { dateKey, productName, batchCode, targetQty, producedQty, unit, unitPrice,
                                       shiftOrLine, supervisor, rawMaterialNotes, items ->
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
                            onSubmitted = { activeEditor = null }
                        )
                    }
                }
            )
        }

        is ActiveEditor.SubmitToDelivery -> {
            SubmitProductionToDeliverySheet(
                batch = editor.batch,
                savedCustomers = savedCustomers,
                isSaving = isSaving,
                saveError = saveError,
                onDismiss = {
                    viewModel.clearSaveError()
                    activeEditor = null
                },
                onSubmit = { producedQty, updatedItems, customerName, customerPhone,
                             deliveryAddress, deliveryMedia, driverName, vehicleNote,
                             courierName, courierBranch, courierSlipNo,
                             conditionEnabled, conditionAmount, deliveryAmount,
                             codAmount, deliveryFee, notes ->
                    viewModel.submitProductionToDelivery(
                        batch = editor.batch,
                        producedQty = producedQty,
                        updatedItems = updatedItems,
                        customerName = customerName,
                        customerPhone = customerPhone,
                        deliveryAddress = deliveryAddress,
                        deliveryMedia = deliveryMedia,
                        driverName = driverName,
                        vehicleNote = vehicleNote,
                        courierName = courierName,
                        courierBranch = courierBranch,
                        courierSlipNo = courierSlipNo,
                        conditionEnabled = conditionEnabled,
                        conditionAmount = conditionAmount,
                        deliveryAmount = deliveryAmount,
                        codAmount = codAmount,
                        deliveryFee = deliveryFee,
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
                onSave = { customerName, customerPhone, deliveryAddress, itemsSummary,
                           deliveryMedia, driverName, vehicleNote, courierName,
                           courierBranch, courierSlipNo, conditionEnabled,
                           conditionAmount, codAmount, deliveryFee, notes, status ->
                    viewModel.updateExistingDelivery(
                        delivery = editor.existing,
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
                        conditionEnabled = conditionEnabled,
                        conditionAmount = conditionAmount,
                        codAmount = codAmount,
                        deliveryFee = deliveryFee,
                        notes = notes,
                        status = status,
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
                onSave = { name, businessType, phone, address, notes ->
                    viewModel.saveCustomer(
                        existingCustomer = editor.existing,
                        name = name,
                        businessType = businessType,
                        phone = phone,
                        address = address,
                        notes = notes,
                        onSaved = { activeEditor = null }
                    )
                }
            )
        }

        is ActiveEditor.CollectPayment -> {
            CollectPaymentSheet(
                order = editor.order,
                collectorSuggestions = collectorSuggestions,
                isSaving = isSaving,
                saveError = saveError,
                onDismiss = {
                    viewModel.clearSaveError()
                    activeEditor = null
                },
                onConfirmPayment = { amountPaidNow, paidDate, paymentMethod, collectedBy, referenceNote ->
                    viewModel.collectDuePayment(
                        order = editor.order,
                        amountPaidNow = amountPaidNow,
                        paidDate = paidDate,
                        paymentMethod = paymentMethod,
                        collectedBy = collectedBy,
                        referenceNote = referenceNote,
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
}
