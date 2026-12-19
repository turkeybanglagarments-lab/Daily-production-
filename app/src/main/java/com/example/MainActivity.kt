package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Factory
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Factory
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOut
import com.example.data.model.CustomerOrder
import com.example.data.model.DeliveryRecord
import com.example.data.model.DeliveryStatus
import com.example.data.model.ProductionBatch
import com.example.data.model.ProductionStatus
import com.example.data.repository.DailyOpsRepository
import com.example.ui.components.DailyOpsTopHeader
import com.example.ui.components.DateNavigatorBar
import com.example.ui.components.SearchFieldBar
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DeliveryScreen
import com.example.ui.screens.OrdersScreen
import com.example.ui.screens.OverviewScreen
import com.example.ui.screens.ProductionScreen
import com.example.ui.sheets.DeliveryEditorSheet
import com.example.ui.sheets.OrderEditorSheet
import com.example.ui.sheets.ProductionEditorSheet
import com.example.ui.theme.DailyOpsTheme
import com.example.ui.viewmodel.DailyOpsViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class DailyOpsTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    OVERVIEW("Today", Icons.Filled.Dashboard, Icons.Outlined.Dashboard, "tab_overview"),
    ORDERS("Orders", Icons.AutoMirrored.Filled.ReceiptLong, Icons.AutoMirrored.Outlined.ReceiptLong, "tab_orders"),
    PRODUCTION("Production", Icons.Filled.Factory, Icons.Outlined.Factory, "tab_production"),
    DELIVERY("Delivery", Icons.Filled.LocalShipping, Icons.Outlined.LocalShipping, "tab_delivery")
}

private sealed interface ActiveEditor {
    data class Order(val existing: CustomerOrder? = null) : ActiveEditor
    data class Production(val existing: ProductionBatch? = null) : ActiveEditor
    data class Delivery(
        val existing: DeliveryRecord? = null,
        val prefillOrder: CustomerOrder? = null
    ) : ActiveEditor
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DailyOpsTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent() {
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
                userName = user.displayName
            )
        }
    }
}

@Composable
private fun DailyOpsMainFeature(
    currentUserId: String,
    userEmail: String?,
    userName: String?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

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
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    var currentTab by rememberSaveable { mutableStateOf(DailyOpsTab.OVERVIEW) }
    var activeEditor by remember { mutableStateOf<ActiveEditor?>(null) }

    if (currentTab != DailyOpsTab.OVERVIEW) {
        BackHandler {
            currentTab = DailyOpsTab.OVERVIEW
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar {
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
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                FloatingActionButton(
                    onClick = {
                        activeEditor = when (currentTab) {
                            DailyOpsTab.OVERVIEW, DailyOpsTab.ORDERS -> ActiveEditor.Order()
                            DailyOpsTab.PRODUCTION -> ActiveEditor.Production()
                            DailyOpsTab.DELIVERY -> ActiveEditor.Delivery()
                        }
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("main_fab_add")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = when (currentTab) {
                            DailyOpsTab.PRODUCTION -> "Add production batch"
                            DailyOpsTab.DELIVERY -> "Schedule delivery"
                            else -> "Add customer order"
                        }
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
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
                                label = { Text(tab.label) },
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
                            onSignOutConfirmed = {
                                signOut(credentialManager = credentialManager, scope = scope)
                            }
                        )

                        when (val state = dashboardState) {
                            is UiState.Loading -> {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator()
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
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Text(
                                            text = state.message,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                                DateNavigatorBar(
                                    selectedDateKey = data.selectedDateKey,
                                    showAllDates = data.showAllDates,
                                    onPreviousDay = { viewModel.shiftDate(-1) },
                                    onNextDay = { viewModel.shiftDate(1) },
                                    onDateSelected = { viewModel.selectDate(it) },
                                    onToggleAllDates = { viewModel.toggleShowAllDates() }
                                )

                                if (currentTab != DailyOpsTab.OVERVIEW) {
                                    SearchFieldBar(
                                        query = data.searchQuery,
                                        placeholder = when (currentTab) {
                                            DailyOpsTab.ORDERS -> "Search customer, item, phone..."
                                            DailyOpsTab.PRODUCTION -> "Search product, batch, supervisor..."
                                            DailyOpsTab.DELIVERY -> "Search recipient, driver, address..."
                                            DailyOpsTab.OVERVIEW -> ""
                                        },
                                        onQueryChange = { viewModel.updateSearchQuery(it) }
                                    )
                                }

                                when (currentTab) {
                                    DailyOpsTab.OVERVIEW -> OverviewScreen(
                                        dashboard = data,
                                        onAddOrderClick = { activeEditor = ActiveEditor.Order() },
                                        onAddProductionClick = { activeEditor = ActiveEditor.Production() },
                                        onAddDeliveryClick = { activeEditor = ActiveEditor.Delivery() },
                                        onNavigateOrders = { currentTab = DailyOpsTab.ORDERS },
                                        onNavigateProduction = { currentTab = DailyOpsTab.PRODUCTION },
                                        onNavigateDelivery = { currentTab = DailyOpsTab.DELIVERY },
                                        onDispatchOrder = { order ->
                                            activeEditor = ActiveEditor.Delivery(prefillOrder = order)
                                        },
                                        onStepProduction = { batch, delta ->
                                            viewModel.stepProductionQty(batch, delta)
                                        },
                                        onMarkDelivered = { delivery ->
                                            viewModel.updateDeliveryStatus(delivery, DeliveryStatus.DELIVERED)
                                        },
                                        modifier = Modifier.weight(1f)
                                    )

                                    DailyOpsTab.ORDERS -> OrdersScreen(
                                        orders = data.orders,
                                        showDateBadge = data.showAllDates,
                                        onAddOrder = { activeEditor = ActiveEditor.Order() },
                                        onEditOrder = { order -> activeEditor = ActiveEditor.Order(order) },
                                        onUpdateOrderStatus = { order, status, pay ->
                                            viewModel.updateOrderStatus(order, status, pay)
                                        },
                                        onDispatchOrder = { order ->
                                            activeEditor = ActiveEditor.Delivery(prefillOrder = order)
                                        },
                                        onDeleteOrder = { orderId -> viewModel.deleteOrder(orderId) },
                                        modifier = Modifier.weight(1f)
                                    )

                                    DailyOpsTab.PRODUCTION -> ProductionScreen(
                                        batches = data.productions,
                                        showDateBadge = data.showAllDates,
                                        onAddBatch = { activeEditor = ActiveEditor.Production() },
                                        onEditBatch = { batch -> activeEditor = ActiveEditor.Production(batch) },
                                        onStepBatch = { batch, delta ->
                                            viewModel.stepProductionQty(batch, delta)
                                        },
                                        onMarkCompleted = { batch ->
                                            viewModel.updateProductionStatus(batch, ProductionStatus.COMPLETED)
                                        },
                                        onDeleteBatch = { batchId -> viewModel.deleteProduction(batchId) },
                                        modifier = Modifier.weight(1f)
                                    )

                                    DailyOpsTab.DELIVERY -> DeliveryScreen(
                                        deliveries = data.deliveries,
                                        showDateBadge = data.showAllDates,
                                        onAddDelivery = { activeEditor = ActiveEditor.Delivery() },
                                        onEditDelivery = { delivery -> activeEditor = ActiveEditor.Delivery(delivery) },
                                        onUpdateStatus = { delivery, status ->
                                            viewModel.updateDeliveryStatus(delivery, status)
                                        },
                                        onDeleteDelivery = { deliveryId -> viewModel.deleteDelivery(deliveryId) },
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

    val currentDateKey = (dashboardState as? UiState.Success)?.data?.selectedDateKey
        ?: viewModel.selectedDateKey.collectAsStateWithLifecycle().value

    when (val editor = activeEditor) {
        is ActiveEditor.Order -> {
            OrderEditorSheet(
                existingOrder = editor.existing,
                defaultDateKey = currentDateKey,
                isSaving = isSaving,
                onDismiss = { activeEditor = null },
                onSave = { dateKey, customerName, customerPhone, itemName, quantity, unit,
                           unitPrice, totalAmount, deliveryAddress, notes, status, paymentStatus ->
                    viewModel.saveOrder(
                        existingOrder = editor.existing,
                        dateKey = dateKey,
                        customerName = customerName,
                        customerPhone = customerPhone,
                        itemName = itemName,
                        quantity = quantity,
                        unit = unit,
                        unitPrice = unitPrice,
                        totalAmount = totalAmount,
                        deliveryAddress = deliveryAddress,
                        notes = notes,
                        status = status,
                        paymentStatus = paymentStatus,
                        onSaved = { activeEditor = null }
                    )
                }
            )
        }

        is ActiveEditor.Production -> {
            ProductionEditorSheet(
                existingBatch = editor.existing,
                defaultDateKey = currentDateKey,
                isSaving = isSaving,
                onDismiss = { activeEditor = null },
                onSave = { dateKey, productName, batchCode, targetQty, producedQty, unit,
                           shiftOrLine, supervisor, rawMaterialNotes, status ->
                    viewModel.saveProduction(
                        existingBatch = editor.existing,
                        dateKey = dateKey,
                        productName = productName,
                        batchCode = batchCode,
                        targetQty = targetQty,
                        producedQty = producedQty,
                        unit = unit,
                        shiftOrLine = shiftOrLine,
                        supervisor = supervisor,
                        rawMaterialNotes = rawMaterialNotes,
                        status = status,
                        onSaved = { activeEditor = null }
                    )
                }
            )
        }

        is ActiveEditor.Delivery -> {
            DeliveryEditorSheet(
                existingDelivery = editor.existing,
                prefillOrder = editor.prefillOrder,
                defaultDateKey = currentDateKey,
                isSaving = isSaving,
                onDismiss = { activeEditor = null },
                onSave = { dateKey, orderId, customerName, customerPhone, deliveryAddress,
                           itemsSummary, driverName, vehicleNote, codAmount, deliveryFee, notes, status ->
                    viewModel.saveDelivery(
                        existingDelivery = editor.existing,
                        dateKey = dateKey,
                        orderId = orderId,
                        customerName = customerName,
                        customerPhone = customerPhone,
                        deliveryAddress = deliveryAddress,
                        itemsSummary = itemsSummary,
                        driverName = driverName,
                        vehicleNote = vehicleNote,
                        codAmount = codAmount,
                        deliveryFee = deliveryFee,
                        notes = notes,
                        status = status,
                        onSaved = { activeEditor = null }
                    )
                }
            )
        }

        null -> Unit
    }
}
