package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.backup.BackupUiState
import com.example.data.backup.DeviceBackupManager
import com.example.data.backup.GoogleDriveBackupManager
import com.example.data.model.BankMobileStatementCalculator
import com.example.data.model.BankMobileStatementSummary
import com.example.data.model.CourierChargePayer
import com.example.data.model.CustomerIdentityUtils
import com.example.data.model.CustomerItemPreset
import com.example.data.model.CustomerOrder
import com.example.data.model.CustomerProductionDueSummary
import com.example.data.model.CustomerProfile
import com.example.data.model.DailyExpense
import com.example.data.model.DailyProductionBatchItemInput
import com.example.data.model.DailyProductionConsumption
import com.example.data.model.DailyProductionLog
import com.example.data.model.DailyProductionPoolCalculator
import com.example.data.model.DailyProductionPoolSummary
import com.example.data.model.DailySummary
import com.example.data.model.DashboardCollectionCalculator
import com.example.data.model.DateKeyUtils
import com.example.data.model.Dec2026ProductionRawMaterialSync
import com.example.data.model.Dec2026SyncOverview
import com.example.data.model.DeliveryLineItem
import com.example.data.model.DeliveryMedia
import com.example.data.model.DeliveryPaymentTerm
import com.example.data.model.DeliveryRecord
import com.example.data.model.DeliveryStatus
import com.example.data.model.ItemCatalogUtils
import com.example.data.model.ItemPreviousDueInfo
import com.example.data.model.MultiCustomerProductionGroupInput
import com.example.data.model.OrderLineItem
import com.example.data.model.OrderProfitResolver
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentStatus
import com.example.data.model.PreviousCustomerDueItem
import com.example.data.model.ProductionBatch
import com.example.data.model.ProductionLineItem
import com.example.data.model.ProductionPriceCalculator
import com.example.data.model.ProductionQcLineInput
import com.example.data.model.ProductionRunEntry
import com.example.data.model.ProductionStatus
import com.example.data.model.ProfitSettings
import com.example.data.model.QcBatchItemInput
import com.example.data.model.QcLedgerCalculator
import com.example.data.model.QcLedgerSummary
import com.example.data.model.QcRecord
import com.example.data.model.RawMaterialEntry
import com.example.data.model.RawMaterialEntryType
import com.example.data.model.RawMaterialLedgerCalculator
import com.example.data.model.RawMaterialLedgerSummary
import com.example.data.model.RawMaterialLinkSpec
import com.example.data.model.RawMaterialNature
import com.example.data.model.RawMaterialUnitConverter
import com.example.data.model.RegularPriceItem
import com.example.data.model.SavedItem
import com.example.data.repository.DailyOpsRepository
import com.example.notifications.DeliveryReminderCalculator
import com.example.notifications.DeliveryReminderItem
import com.example.ui.sheets.ProductionDeliveryDraft
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.security.MessageDigest

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class DailyOpsDashboardUi(
    val selectedDateKey: String = DateKeyUtils.todayKey(),
    val showAllDates: Boolean = false,
    val searchQuery: String = "",
    val orders: List<CustomerOrder> = emptyList(),
    val productions: List<ProductionBatch> = emptyList(),
    val deliveries: List<DeliveryRecord> = emptyList(),
    val customers: List<CustomerProfile> = emptyList(),
    val allOrders: List<CustomerOrder> = emptyList(),
    val allProductions: List<ProductionBatch> = emptyList(),
    val allDeliveries: List<DeliveryRecord> = emptyList(),
    val allCustomers: List<CustomerProfile> = emptyList(),
    val savedItems: List<SavedItem> = emptyList(),
    val customerItemPresets: List<CustomerItemPreset> = emptyList(),
    val regularPrices: List<RegularPriceItem> = emptyList(),
    val allRegularPrices: List<RegularPriceItem> = emptyList(),
    val dailyProductions: List<DailyProductionLog> = emptyList(),
    val allDailyProductions: List<DailyProductionLog> = emptyList(),
    val dailyProductionPools: List<DailyProductionPoolSummary> = emptyList(),
    val expenses: List<DailyExpense> = emptyList(),
    val allExpenses: List<DailyExpense> = emptyList(),
    val profitSettings: ProfitSettings = ProfitSettings(),
    val rawMaterialEntries: List<RawMaterialEntry> = emptyList(),
    val allRawMaterialEntries: List<RawMaterialEntry> = emptyList(),
    val rawMaterialSummary: RawMaterialLedgerSummary = RawMaterialLedgerSummary(),
    val qcRecords: List<QcRecord> = emptyList(),
    val allQcRecords: List<QcRecord> = emptyList(),
    val qcSummary: QcLedgerSummary = QcLedgerSummary(),
    val customerPrevDueMap: Map<String, CustomerProductionDueSummary> = emptyMap(),
    val deliveryReminders: List<DeliveryReminderItem> = emptyList(),
    val bankMobileStatementSummary: BankMobileStatementSummary = BankMobileStatementSummary(),
    val dec2026SyncOverview: Dec2026SyncOverview = Dec2026SyncOverview(),
    val summary: DailySummary = DailySummary()
)

private data class ExtraLedgersInputs(
    val rawMaterialsUi: UiState<List<RawMaterialEntry>>,
    val qcRecordsUi: UiState<List<QcRecord>>,
    val profitSettingsUi: UiState<ProfitSettings>
)

private data class CatalogAndPoolInputs(
    val itemsUi: UiState<List<SavedItem>>,
    val presetsUi: UiState<List<CustomerItemPreset>>,
    val regularPricesUi: UiState<List<RegularPriceItem>>,
    val dailyProductionsUi: UiState<List<DailyProductionLog>>,
    val expensesUi: UiState<List<DailyExpense>>
)

private data class DashboardTailInputs(
    val itemsUi: UiState<List<SavedItem>>,
    val presetsUi: UiState<List<CustomerItemPreset>>,
    val regularPricesUi: UiState<List<RegularPriceItem>>,
    val dailyProductionsUi: UiState<List<DailyProductionLog>>,
    val expensesUi: UiState<List<DailyExpense>>,
    val extraLedgers: ExtraLedgersInputs,
    val dateKey: String,
    val showAllDates: Boolean,
    val query: String
)

class DailyOpsViewModel(
    private val repository: DailyOpsRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _selectedDateKey = MutableStateFlow(DateKeyUtils.todayKey())
    val selectedDateKey: StateFlow<String> = _selectedDateKey.asStateFlow()

    private val _showAllDates = MutableStateFlow(false)
    val showAllDates: StateFlow<Boolean> = _showAllDates.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _saveError = MutableStateFlow<String?>(null)
    val saveError: StateFlow<String?> = _saveError.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val _syncAlert = MutableStateFlow<String?>(null)
    val syncAlert: StateFlow<String?> = _syncAlert.asStateFlow()

    private val _backupUiState = MutableStateFlow(BackupUiState())
    val backupUiState: StateFlow<BackupUiState> = _backupUiState.asStateFlow()

    fun clearSaveError() {
        _saveError.value = null
    }

    fun clearSyncAlert() {
        _syncAlert.value = null
    }

    private fun handleDelayedWriteError(action: String): (Throwable) -> Unit = { err ->
        val msg = formatSaveError(err, "Sync failed while $action. Changes were not saved on server.")
        _syncAlert.value = msg
        _messages.tryEmit(msg)
    }

    private fun formatSaveError(err: Throwable, fallback: String): String {
        val fsErr = generateSequence(err) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        val msg = fsErr?.localizedMessage ?: err.localizedMessage
        return when {
            fsErr != null && !msg.isNullOrBlank() -> "${fsErr.code.name}: $msg"
            !msg.isNullOrBlank() -> msg
            else -> fallback
        }
    }

    val savedItemsState: StateFlow<UiState<List<SavedItem>>> = repository.observeSavedItems(currentUserId)
        .map<List<SavedItem>, UiState<List<SavedItem>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing saved items", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Failed to load saved items"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val customerItemPresetsState: StateFlow<UiState<List<CustomerItemPreset>>> =
        repository.observeCustomerItemPresets(currentUserId)
            .map<List<CustomerItemPreset>, UiState<List<CustomerItemPreset>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing customer item presets", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load customer item presets"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val customersState: StateFlow<UiState<List<CustomerProfile>>> = repository.observeCustomers(currentUserId)
        .map<List<CustomerProfile>, UiState<List<CustomerProfile>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing customers", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Failed to load customer directory"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val ordersState: StateFlow<UiState<List<CustomerOrder>>> = repository.observeOrders(currentUserId)
        .map<List<CustomerOrder>, UiState<List<CustomerOrder>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing orders", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Failed to load customer orders"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val productionsState: StateFlow<UiState<List<ProductionBatch>>> = repository.observeProductions(currentUserId)
        .map<List<ProductionBatch>, UiState<List<ProductionBatch>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing productions", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Failed to load production batches"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val deliveriesState: StateFlow<UiState<List<DeliveryRecord>>> = repository.observeDeliveries(currentUserId)
        .map<List<DeliveryRecord>, UiState<List<DeliveryRecord>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing deliveries", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Failed to load delivery records"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val regularPricesState: StateFlow<UiState<List<RegularPriceItem>>> =
        repository.observeRegularPrices(currentUserId)
            .map<List<RegularPriceItem>, UiState<List<RegularPriceItem>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing regular prices", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load regular price list"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val dailyProductionsState: StateFlow<UiState<List<DailyProductionLog>>> =
        repository.observeDailyProductions(currentUserId)
            .map<List<DailyProductionLog>, UiState<List<DailyProductionLog>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing daily productions", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load daily production entries"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val expensesState: StateFlow<UiState<List<DailyExpense>>> =
        repository.observeExpenses(currentUserId)
            .map<List<DailyExpense>, UiState<List<DailyExpense>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing daily expenses", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load daily expenses"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val profitSettingsState: StateFlow<UiState<ProfitSettings>> =
        repository.observeProfitSettings(currentUserId)
            .map<ProfitSettings, UiState<ProfitSettings>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing profit settings", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load profit settings"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Success(ProfitSettings(userId = currentUserId))
            )

    val rawMaterialEntriesState: StateFlow<UiState<List<RawMaterialEntry>>> =
        repository.observeRawMaterialEntries(currentUserId)
            .map<List<RawMaterialEntry>, UiState<List<RawMaterialEntry>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing raw material entries", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load raw materials"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val qcRecordsState: StateFlow<UiState<List<QcRecord>>> =
        repository.observeQcRecords(currentUserId)
            .map<List<QcRecord>, UiState<List<QcRecord>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing QC records", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load QC records"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    @OptIn(FlowPreview::class)
    val dashboardState: StateFlow<UiState<DailyOpsDashboardUi>> = combine(
        ordersState,
        productionsState,
        deliveriesState,
        customersState,
        combine(
            combine(
                savedItemsState,
                customerItemPresetsState,
                regularPricesState,
                dailyProductionsState,
                expensesState
            ) { items, presets, prices, dailyProds, expenses ->
                CatalogAndPoolInputs(items, presets, prices, dailyProds, expenses)
            },
            combine(
                rawMaterialEntriesState,
                qcRecordsState,
                profitSettingsState
            ) { rawMaterialsUi, qcRecordsUi, profitSettingsUi ->
                ExtraLedgersInputs(rawMaterialsUi, qcRecordsUi, profitSettingsUi)
            },
            _selectedDateKey,
            _showAllDates,
            _searchQuery.debounce(90L)
        ) { catalogInputs, extraLedgers, date, allDates, query ->
            DashboardTailInputs(
                itemsUi = catalogInputs.itemsUi,
                presetsUi = catalogInputs.presetsUi,
                regularPricesUi = catalogInputs.regularPricesUi,
                dailyProductionsUi = catalogInputs.dailyProductionsUi,
                expensesUi = catalogInputs.expensesUi,
                extraLedgers = extraLedgers,
                dateKey = date,
                showAllDates = allDates,
                query = query
            )
        }
    ) { ordersUi, prodUi, delivUi, custUi, tail ->
        val itemsUi = tail.itemsUi
        val presetsUi = tail.presetsUi
        val regularPricesUi = tail.regularPricesUi
        val dailyProductionsUi = tail.dailyProductionsUi
        val expensesUi = tail.expensesUi
        val rawMaterialsUi = tail.extraLedgers.rawMaterialsUi
        val qcRecordsUi = tail.extraLedgers.qcRecordsUi
        val profitSettingsUi = tail.extraLedgers.profitSettingsUi
        val dateKey = tail.dateKey
        val allDates = tail.showAllDates
        val rawQuery = tail.query
        val query = rawQuery.trim().lowercase()

        val firstError = (ordersUi as? UiState.Error)?.message
            ?: (prodUi as? UiState.Error)?.message
            ?: (delivUi as? UiState.Error)?.message
            ?: (custUi as? UiState.Error)?.message

        if (firstError != null) {
            UiState.Error(firstError)
        } else if (ordersUi is UiState.Loading && prodUi is UiState.Loading && delivUi is UiState.Loading) {
            UiState.Loading
        } else {
            val allOrders = (ordersUi as? UiState.Success)?.data.orEmpty()
            val allProds = (prodUi as? UiState.Success)?.data.orEmpty()
            val allDelivs = (delivUi as? UiState.Success)?.data.orEmpty()
            val allCustomers = (custUi as? UiState.Success)?.data.orEmpty()
            val catalogItems = (itemsUi as? UiState.Success)?.data.orEmpty()
            val firestorePresets = (presetsUi as? UiState.Success)?.data.orEmpty()
            val allRegularPrices = (regularPricesUi as? UiState.Success)?.data.orEmpty()
            val allDailyProds = (dailyProductionsUi as? UiState.Success)?.data.orEmpty()
            val allExpenses = (expensesUi as? UiState.Success)?.data.orEmpty()
            val allRawMaterials = (rawMaterialsUi as? UiState.Success)?.data.orEmpty()
            val allQcRecords = (qcRecordsUi as? UiState.Success)?.data.orEmpty()
            val profitSettings = (profitSettingsUi as? UiState.Success)?.data
                ?: ProfitSettings(userId = currentUserId)
            val mergedSavedItems = mergeSavedCatalogItems(
                catalogItems = catalogItems,
                allOrders = allOrders,
                allProds = allProds,
                allDailyProds = allDailyProds
            )
            val mergedCustomerItemPresets = mergeCustomerItemPresets(
                firestorePresets = firestorePresets,
                allOrders = allOrders
            )

            val dateOrders = if (allDates) allOrders else allOrders.filter {
                (DateKeyUtils.normalizeDateKey(it.dateKey) ?: it.dateKey) == dateKey
            }
            val delivDatesByBatchId = allDelivs
                .filter { it.productionId.isNotBlank() }
                .groupBy { it.productionId }
                .mapValues { (_, list) ->
                    list.map { DateKeyUtils.normalizeDateKey(it.dateKey) ?: it.dateKey }.toSet()
                }
            val dateProds = if (allDates) {
                allProds
            } else {
                allProds.filter { batch ->
                    val batchDate = DateKeyUtils.normalizeDateKey(batch.dateKey) ?: batch.dateKey
                    val hasDelivOnDate = delivDatesByBatchId[batch.id]?.contains(dateKey) == true
                    val hasOpenOrderDue = !batch.isFullyDelivered && batchDate <= dateKey
                    batchDate == dateKey ||
                        batch.productionRuns.any { (DateKeyUtils.normalizeDateKey(it.runDate) ?: it.runDate) == dateKey } ||
                        hasDelivOnDate ||
                        hasOpenOrderDue
                }
            }
            val dateDelivs = if (allDates) allDelivs else allDelivs.filter {
                (DateKeyUtils.normalizeDateKey(it.dateKey) ?: it.dateKey) == dateKey
            }

            val filteredOrders = if (query.isEmpty()) dateOrders else dateOrders.filter { order ->
                order.customerName.lowercase().contains(query) ||
                    order.itemName.lowercase().contains(query) ||
                    order.items.any {
                        it.itemName.lowercase().contains(query) ||
                            it.brandType.lowercase().contains(query)
                    } ||
                    order.customerPhone.lowercase().contains(query) ||
                    order.deliveryAddress.lowercase().contains(query) ||
                    order.lastChequeNumber.lowercase().contains(query) ||
                    order.lastChequePersonName.lowercase().contains(query) ||
                    order.paymentHistory.any {
                        it.chequeNumber.lowercase().contains(query) ||
                            it.chequePersonName.lowercase().contains(query)
                    } ||
                    (order.urgentDelivery && "urgent".contains(query))
            }
            val filteredProds = if (query.isEmpty()) dateProds else dateProds.filter { batch ->
                batch.productName.lowercase().contains(query) ||
                    batch.customerName.lowercase().contains(query) ||
                    batch.batchCode.lowercase().contains(query) ||
                    batch.supervisor.lowercase().contains(query) ||
                    batch.shiftOrLine.lowercase().contains(query) ||
                    (batch.urgentDelivery && "urgent".contains(query)) ||
                    batch.items.any {
                        it.itemName.lowercase().contains(query) ||
                            it.brandType.lowercase().contains(query)
                    } ||
                    batch.productionRuns.any {
                        it.itemName.lowercase().contains(query) ||
                            it.notes.lowercase().contains(query) ||
                            it.supervisor.lowercase().contains(query)
                    }
            }
            val filteredDelivs = if (query.isEmpty()) dateDelivs else dateDelivs.filter {
                it.customerName.lowercase().contains(query) ||
                    it.itemsSummary.lowercase().contains(query) ||
                    it.driverName.lowercase().contains(query) ||
                    it.courierName.lowercase().contains(query) ||
                    it.courierBranch.lowercase().contains(query) ||
                    it.courierSlipNo.lowercase().contains(query) ||
                    it.companyChallanNo.lowercase().contains(query) ||
                    it.deliveryMedia.lowercase().contains(query) ||
                    it.deliveryAddress.lowercase().contains(query) ||
                    it.customerPhone.lowercase().contains(query) ||
                    it.lastChequeNumber.lowercase().contains(query) ||
                    it.lastChequePersonName.lowercase().contains(query) ||
                    it.paymentHistory.any { p ->
                        p.chequeNumber.lowercase().contains(query) ||
                            p.chequePersonName.lowercase().contains(query)
                    }
            }
            val filteredCustomers = if (query.isEmpty()) allCustomers else allCustomers.filter {
                it.name.lowercase().contains(query) ||
                    it.businessType.lowercase().contains(query) ||
                    it.phone.lowercase().contains(query) ||
                    it.address.lowercase().contains(query) ||
                    it.notes.lowercase().contains(query)
            }
            val filteredRegularPrices = if (query.isEmpty()) allRegularPrices else allRegularPrices.filter {
                it.itemName.lowercase().contains(query) ||
                    it.itemSize.lowercase().contains(query) ||
                    it.itemColor.lowercase().contains(query) ||
                    it.brandType.lowercase().contains(query) ||
                    it.unit.lowercase().contains(query) ||
                    it.notes.lowercase().contains(query)
            }

            val nonCancelledOrders = dateOrders.filter { it.orderStatus != OrderStatus.CANCELLED }
            val allNonCancelledOrders = allOrders.filter { it.orderStatus != OrderStatus.CANCELLED }
            val cancelledOrderIds = allOrders
                .filter { it.orderStatus == OrderStatus.CANCELLED }
                .map { it.id }
                .toSet()
            val activePeriodDelivs = dateDelivs.filter { it.orderId !in cancelledOrderIds }
            val activeOrderIds = allNonCancelledOrders.map { it.id }.toSet()
            val allUnlinkedDelivs = allDelivs.filter {
                it.orderId !in cancelledOrderIds && (it.orderId.isBlank() || it.orderId !in activeOrderIds)
            }
            val collectedFromOrders = if (allDates) {
                allNonCancelledOrders.sumOf { it.effectivePaidAmount }
            } else {
                allNonCancelledOrders.sumOf { it.collectedAmountOnDate(dateKey) }
            }
            val collectedFromUnlinkedDelivs = if (allDates) {
                allUnlinkedDelivs.sumOf { d ->
                    val paid = d.effectivePaidAmount
                    val codCond = if (paid <= 0.009 &&
                        d.paymentTermType == DeliveryPaymentTerm.COD &&
                        d.conditionEnabled &&
                        d.conditionReceived
                    ) {
                        (if (d.conditionAmount > 0.0) d.conditionAmount else d.codAmount).coerceAtLeast(0.0)
                    } else 0.0
                    paid + codCond
                }
            } else {
                allUnlinkedDelivs.sumOf { d ->
                    val paidOnDate = DashboardCollectionCalculator.deliveryCollectedOnDate(d, dateKey)
                    val codCondOnDate = if (d.effectivePaidAmount <= 0.009 &&
                        d.paymentTermType == DeliveryPaymentTerm.COD &&
                        d.conditionEnabled &&
                        d.conditionReceived &&
                        (DateKeyUtils.normalizeDateKey(d.conditionReceivedDate) ?: d.conditionReceivedDate) == dateKey
                    ) {
                        (if (d.conditionAmount > 0.0) d.conditionAmount else d.codAmount).coerceAtLeast(0.0)
                    } else 0.0
                    paidOnDate + codCondOnDate
                }
            }
            val collectedForSelectedPeriod = collectedFromOrders + collectedFromUnlinkedDelivs
            val periodDeliverySales = activePeriodDelivs.sumOf { it.effectiveDeliveryAmount.coerceAtLeast(0.0) }
            val periodDeliveryDue = activePeriodDelivs.sumOf { it.effectiveReceivableDue }
            val dateExpenses = if (allDates) allExpenses else allExpenses.filter {
                (DateKeyUtils.normalizeDateKey(it.dateKey) ?: it.dateKey) == dateKey
            }
            val filteredExpenses = if (query.isEmpty()) dateExpenses else dateExpenses.filter {
                it.title.lowercase().contains(query) ||
                    it.category.lowercase().contains(query) ||
                    it.paymentMethod.lowercase().contains(query) ||
                    it.chequeNumber.lowercase().contains(query) ||
                    it.chequePersonName.lowercase().contains(query) ||
                    it.notes.lowercase().contains(query)
            }
            val companyCourierCost = dateDelivs.sumOf { it.companyCourierCharge }
            val profitCompanyCourierCost = dateDelivs
                .filter { it.orderId !in cancelledOrderIds }
                .sumOf { it.companyCourierCharge.coerceAtLeast(0.0) }
            val customerCourierCost = dateDelivs.sumOf { it.customerCourierCharge }
            val totalCourierCost = companyCourierCost + customerCourierCost
            val netAccountBalance = collectedForSelectedPeriod - companyCourierCost
            val profitLookupIndex = OrderProfitResolver.LookupIndex(
                allCustomers = allCustomers,
                savedItems = mergedSavedItems,
                regularPrices = allRegularPrices,
                customerItemPresets = mergedCustomerItemPresets,
                profitSettings = profitSettings
            )
            val activeOrdersById = allNonCancelledOrders.associateBy { it.id }
            val resolvedPeriodDeliveries = activePeriodDelivs.map { delivery ->
                OrderProfitResolver.resolveDeliveryWithIndex(
                    delivery = delivery,
                    linkedOrder = activeOrdersById[delivery.orderId],
                    index = profitLookupIndex
                )
            }
            val totalRevenueExclTax = resolvedPeriodDeliveries.sumOf { it.revenueExclTax }
            val totalCostAmount = resolvedPeriodDeliveries.sumOf { it.explicitCostAmount }
            val grossProfitAmount = resolvedPeriodDeliveries.sumOf { it.grossProfitAmount }
            val ordersWithCostOrPercentCount = resolvedPeriodDeliveries.count { it.hasProfitBasis }
            val dailyExpensesAmount = dateExpenses.sumOf { it.amount.coerceAtLeast(0.0) }
            val netProfitAmount = grossProfitAmount - profitCompanyCourierCost - dailyExpensesAmount
            val summary = DailySummary(
                totalOrders = dateOrders.size,
                activeOrders = dateOrders.count {
                    it.orderStatus == OrderStatus.PENDING || it.orderStatus == OrderStatus.IN_PRODUCTION
                },
                readyOrders = dateOrders.count { it.orderStatus == OrderStatus.READY },
                totalOrderValue = nonCancelledOrders.sumOf { it.totalAmount },
                totalDeliverySalesValue = periodDeliverySales,
                totalDeliveryDueValue = periodDeliveryDue,
                totalPaidValue = collectedForSelectedPeriod,
                paidOrdersCount = nonCancelledOrders.count { it.paymentState == PaymentStatus.PAID },
                totalBatches = dateProds.size,
                completedBatches = dateProds.count { it.productionStatus == ProductionStatus.COMPLETED },
                totalTargetQty = dateProds.sumOf { it.targetQty },
                totalProducedQty = if (allDates) {
                    dateProds.sumOf { it.producedQty }
                } else {
                    dateProds.sumOf { it.producedQtyOnDate(dateKey) }
                },
                totalDeliveries = dateDelivs.size,
                outForDeliveryCount = dateDelivs.count { it.deliveryStatus == DeliveryStatus.OUT_FOR_DELIVERY },
                deliveredCount = dateDelivs.count { it.deliveryStatus == DeliveryStatus.DELIVERED },
                pendingCodAmount = dateDelivs
                    .filter { it.deliveryStatus == DeliveryStatus.PENDING || it.deliveryStatus == DeliveryStatus.OUT_FOR_DELIVERY }
                    .sumOf { it.codAmount },
                totalCourierCharge = totalCourierCost,
                companyCourierCharge = companyCourierCost,
                customerCourierCharge = customerCourierCost,
                netAccountBalance = netAccountBalance,
                totalCustomers = allCustomers.size,
                totalRevenueExclTax = totalRevenueExclTax,
                totalCostAmount = totalCostAmount,
                grossProfitAmount = grossProfitAmount,
                dailyExpensesAmount = dailyExpensesAmount,
                netProfitAmount = netProfitAmount,
                ordersWithCostOrPercentCount = ordersWithCostOrPercentCount,
                globalSellProfitPercent = profitSettings.defaultSellProfitPercent.coerceIn(0.0, 100.0)
            )

            val dateDailyProds = if (allDates) allDailyProds else allDailyProds.filter {
                (DateKeyUtils.normalizeDateKey(it.dateKey) ?: it.dateKey) == dateKey
            }
            val filteredDailyProds = if (query.isEmpty()) dateDailyProds else dateDailyProds.filter {
                it.customerName.lowercase().contains(query) ||
                    it.itemName.lowercase().contains(query) ||
                    it.itemSize.lowercase().contains(query) ||
                    it.brandType.lowercase().contains(query) ||
                    it.shiftOrLine.lowercase().contains(query) ||
                    it.supervisor.lowercase().contains(query) ||
                    it.notes.lowercase().contains(query)
            }
            val dailyProductionPools = DailyProductionPoolCalculator.buildPools(allDailyProds)

            val dateRawMaterials = if (allDates) allRawMaterials else allRawMaterials.filter {
                (DateKeyUtils.normalizeDateKey(it.dateKey) ?: it.dateKey) == dateKey
            }
            val filteredRawMaterials = if (query.isEmpty()) dateRawMaterials else dateRawMaterials.filter {
                it.materialName.lowercase().contains(query) ||
                    it.materialCategory.lowercase().contains(query) ||
                    it.materialSize.lowercase().contains(query) ||
                    it.supplierName.lowercase().contains(query) ||
                    it.referenceNo.lowercase().contains(query) ||
                    it.usedFor.lowercase().contains(query) ||
                    it.entryType.lowercase().contains(query) ||
                    it.notes.lowercase().contains(query)
            }
            val rawMaterialSummary = RawMaterialLedgerCalculator.compute(
                periodEntries = filteredRawMaterials,
                allEntries = allRawMaterials
            )

            val dateQcRecords = if (allDates) allQcRecords else allQcRecords.filter {
                (DateKeyUtils.normalizeDateKey(it.dateKey) ?: it.dateKey) == dateKey
            }
            val filteredQcRecords = if (query.isEmpty()) dateQcRecords else dateQcRecords.filter {
                it.customerName.lowercase().contains(query) ||
                    it.itemName.lowercase().contains(query) ||
                    it.itemSize.lowercase().contains(query) ||
                    it.brandType.lowercase().contains(query) ||
                    it.inspectorName.lowercase().contains(query) ||
                    it.packBatchNo.lowercase().contains(query) ||
                    it.notes.lowercase().contains(query)
            }
            val qcSummary = QcLedgerCalculator.compute(
                periodRecords = filteredQcRecords,
                allRecords = allQcRecords
            )

            val customerPrevDueMap = computeCustomerPrevDueMap(
                allOrders = allOrders,
                allProds = allProds,
                allDelivs = allDelivs
            )
            val deliveryReminders = DeliveryReminderCalculator.computeReminders(
                orders = allOrders,
                deliveries = allDelivs
            )
            val bankMobileSummary = BankMobileStatementCalculator.compute(
                allOrders = allOrders,
                allDeliveries = allDelivs,
                allExpenses = allExpenses,
                selectedDateKey = dateKey,
                showAllDates = allDates
            )
            val dec2026SyncOverview = Dec2026ProductionRawMaterialSync.buildOverview(
                orders = allOrders,
                productions = allProds,
                savedItems = mergedSavedItems,
                dailyProductions = allDailyProds,
                qcRecords = allQcRecords,
                rawMaterialEntries = allRawMaterials
            )

            UiState.Success(
                DailyOpsDashboardUi(
                    selectedDateKey = dateKey,
                    showAllDates = allDates,
                    searchQuery = rawQuery,
                    orders = filteredOrders,
                    productions = filteredProds,
                    deliveries = filteredDelivs,
                    customers = filteredCustomers,
                    allOrders = allOrders,
                    allProductions = allProds,
                    allDeliveries = allDelivs,
                    allCustomers = allCustomers,
                    savedItems = mergedSavedItems,
                    customerItemPresets = mergedCustomerItemPresets,
                    regularPrices = filteredRegularPrices,
                    allRegularPrices = allRegularPrices,
                    dailyProductions = filteredDailyProds,
                    allDailyProductions = allDailyProds,
                    dailyProductionPools = dailyProductionPools,
                    expenses = filteredExpenses,
                    allExpenses = allExpenses,
                    profitSettings = profitSettings,
                    rawMaterialEntries = filteredRawMaterials,
                    allRawMaterialEntries = allRawMaterials,
                    rawMaterialSummary = rawMaterialSummary,
                    qcRecords = filteredQcRecords,
                    allQcRecords = allQcRecords,
                    qcSummary = qcSummary,
                    customerPrevDueMap = customerPrevDueMap,
                    deliveryReminders = deliveryReminders,
                    bankMobileStatementSummary = bankMobileSummary,
                    dec2026SyncOverview = dec2026SyncOverview,
                    summary = summary
                )
            )
        }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    fun selectDate(dateKey: String) {
        _selectedDateKey.value = DateKeyUtils.normalizeDateKey(dateKey) ?: dateKey
        _showAllDates.value = false
    }

    fun shiftDate(deltaDays: Int) {
        _showAllDates.value = false
        _selectedDateKey.value = DateKeyUtils.shiftDays(_selectedDateKey.value, deltaDays)
    }

    fun toggleShowAllDates() {
        _showAllDates.value = !_showAllDates.value
    }

    fun showAllDatesMode() {
        _showAllDates.value = true
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    // --- Customer Directory ---

    fun saveCustomer(
        existingCustomer: CustomerProfile?,
        name: String,
        businessType: String,
        phone: String,
        address: String,
        notes: String,
        defaultProfitPercent: Double = 0.0,
        onSaved: () -> Unit
    ) {
        viewModelScope.launch {
            _saveError.value = null
            _syncAlert.value = null
            _isSaving.value = true
            val result = repository.saveCustomer(
                userId = currentUserId,
                existingCustomerId = existingCustomer?.id?.takeIf { it.isNotBlank() },
                name = name,
                businessType = businessType,
                phone = phone,
                address = address,
                notes = notes,
                defaultProfitPercent = defaultProfitPercent,
                onDelayedFailure = handleDelayedWriteError("saving customer")
            )
            _isSaving.value = false
            result.onSuccess {
                _saveError.value = null
                _messages.tryEmit(if (existingCustomer == null) "Customer saved" else "Customer updated")
                onSaved()
            }.onFailure { err ->
                val msg = formatSaveError(err, "Failed to save customer")
                _saveError.value = msg
                _messages.tryEmit(msg)
            }
        }
    }

    fun deleteCustomer(customerId: String) {
        viewModelScope.launch {
            val result = repository.deleteCustomer(currentUserId, customerId)
            result.onSuccess {
                _messages.tryEmit("Customer deleted")
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Could not delete customer")
            }
        }
    }

    // --- Global Sell Profit % Settings & Daily Operating Expenses ---

    fun saveProfitSettings(
        defaultSellProfitPercent: Double,
        onSaved: () -> Unit
    ) {
        viewModelScope.launch {
            _saveError.value = null
            _syncAlert.value = null
            _isSaving.value = true
            val result = repository.saveProfitSettings(
                userId = currentUserId,
                defaultSellProfitPercent = defaultSellProfitPercent,
                onDelayedFailure = handleDelayedWriteError("saving global sell profit percentage")
            )
            _isSaving.value = false
            result.onSuccess { synced ->
                _saveError.value = null
                val pctLabel = DateKeyUtils.formatQty(defaultSellProfitPercent.coerceIn(0.0, 100.0))
                _messages.tryEmit(
                    when {
                        !synced -> "Profit setting saved offline — will sync when online"
                        defaultSellProfitPercent <= 0.0 -> "Global sell profit % cleared"
                        else -> "Global sell profit set to $pctLabel%"
                    }
                )
                onSaved()
            }.onFailure { err ->
                val msg = formatSaveError(err, "Failed to save profit percentage setting")
                _saveError.value = msg
                _messages.tryEmit(msg)
            }
        }
    }

    fun saveExpense(
        existingExpense: DailyExpense?,
        dateKey: String,
        category: String,
        title: String,
        amount: Double,
        paymentMethod: String,
        notes: String,
        chequeNumber: String = "",
        chequePersonName: String = "",
        onSaved: () -> Unit
    ) {
        viewModelScope.launch {
            _saveError.value = null
            _syncAlert.value = null
            _isSaving.value = true
            val normalizedDate = DateKeyUtils.normalizeDateKey(dateKey) ?: dateKey.trim()
            val result = repository.saveExpense(
                userId = currentUserId,
                existingExpenseId = existingExpense?.id?.takeIf { it.isNotBlank() },
                dateKey = normalizedDate,
                category = category,
                title = title,
                amount = amount,
                paymentMethod = paymentMethod,
                notes = notes,
                chequeNumber = chequeNumber,
                chequePersonName = chequePersonName,
                onDelayedFailure = handleDelayedWriteError("saving daily expense")
            )
            _isSaving.value = false
            result.onSuccess { synced ->
                _saveError.value = null
                _messages.tryEmit(
                    when {
                        !synced -> "Expense saved offline — will sync when online"
                        existingExpense == null -> "Daily expense recorded (${DateKeyUtils.formatCurrency(amount)})"
                        else -> "Daily expense updated"
                    }
                )
                onSaved()
            }.onFailure { err ->
                val msg = formatSaveError(err, "Failed to save daily expense")
                _saveError.value = msg
                _messages.tryEmit(msg)
            }
        }
    }

    fun deleteExpense(expenseId: String, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            val result = repository.deleteExpense(currentUserId, expenseId)
            result.onSuccess {
                _messages.tryEmit("Expense deleted")
                onDeleted()
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Could not delete expense")
            }
        }
    }

    // --- Regular Price Catalog (Branded & Non Branded) ---

    fun saveRegularPrice(
        existingPrice: RegularPriceItem?,
        brandType: String,
        itemName: String,
        itemSize: String,
        itemColor: String,
        unit: String,
        unitPrice: Double,
        costPrice: Double = 0.0,
        profitPercent: Double = 0.0,
        notes: String,
        onSaved: () -> Unit
    ) {
        viewModelScope.launch {
            _saveError.value = null
            _syncAlert.value = null
            _isSaving.value = true
            val result = repository.saveRegularPrice(
                userId = currentUserId,
                existingId = existingPrice?.id?.takeIf { it.isNotBlank() },
                brandType = brandType,
                itemName = itemName,
                itemSize = itemSize,
                itemColor = itemColor,
                unit = unit,
                unitPrice = unitPrice,
                costPrice = costPrice,
                profitPercent = profitPercent,
                notes = notes,
                onDelayedFailure = handleDelayedWriteError("saving regular price")
            )
            _isSaving.value = false
            result.onSuccess { synced ->
                _saveError.value = null
                _messages.tryEmit(
                    when {
                        !synced -> "Price saved offline — will sync when online"
                        existingPrice == null -> "$brandType item price saved"
                        else -> "$brandType item price updated"
                    }
                )
                onSaved()
            }.onFailure { err ->
                val msg = formatSaveError(err, "Failed to save regular price")
                _saveError.value = msg
                _messages.tryEmit(msg)
            }
        }
    }

    fun saveRegularPricesBatch(
        entries: List<com.example.data.model.RegularPriceDraftEntry>,
        onSaved: () -> Unit
    ) {
        if (entries.isEmpty()) return
        viewModelScope.launch {
            _saveError.value = null
            _syncAlert.value = null
            _isSaving.value = true
            val result = repository.saveRegularPricesBatch(
                userId = currentUserId,
                entries = entries,
                onDelayedFailure = handleDelayedWriteError("saving regular prices")
            )
            _isSaving.value = false
            result.onSuccess { synced ->
                _saveError.value = null
                val count = entries.size
                _messages.tryEmit(
                    when {
                        !synced -> "$count item price${if (count == 1) "" else "s"} saved offline — will sync when online"
                        count == 1 -> "${entries.first().brandType} item price saved"
                        else -> "$count regular price items saved"
                    }
                )
                onSaved()
            }.onFailure { err ->
                val msg = formatSaveError(err, "Failed to save regular prices")
                _saveError.value = msg
                _messages.tryEmit(msg)
            }
        }
    }

    fun deleteRegularPrice(priceId: String) {
        viewModelScope.launch {
            val result = repository.deleteRegularPrice(currentUserId, priceId)
            result.onSuccess {
                _messages.tryEmit("Regular price item deleted")
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Could not delete regular price item")
            }
        }
    }

    fun saveItemToCatalog(
        name: String,
        defaultSize: String = "",
        defaultBrandType: String = "",
        unit: String,
        unitPrice: Double,
        defaultCostPrice: Double = 0.0,
        defaultProfitPercent: Double = 0.0
    ) {
        val cleanName = ItemCatalogUtils.normalizeItemName(name)
        if (cleanName.isEmpty()) return
        viewModelScope.launch {
            val result = repository.saveItemToCatalog(
                userId = currentUserId,
                name = cleanName,
                defaultSize = defaultSize,
                defaultBrandType = defaultBrandType,
                unit = unit,
                unitPrice = unitPrice,
                defaultCostPrice = defaultCostPrice,
                defaultProfitPercent = defaultProfitPercent,
                onDelayedFailure = handleDelayedWriteError("saving item")
            )
            result.onFailure { err ->
                Log.w(TAG, "Failed saving item to catalog", err)
            }
        }
    }

    fun saveCustomerItemPreset(
        customerName: String,
        customerPhone: String,
        itemName: String,
        itemSize: String,
        brandType: String = "",
        unit: String,
        unitPrice: Double,
        costPrice: Double = 0.0,
        profitPercent: Double = 0.0
    ) {
        val cleanCustomer = customerName.trim().take(80)
        val cleanItem = ItemCatalogUtils.normalizeItemName(itemName)
        if (cleanCustomer.isEmpty() || cleanItem.isEmpty()) return
        viewModelScope.launch {
            val result = repository.saveCustomerItemPreset(
                userId = currentUserId,
                customerName = cleanCustomer,
                customerPhone = customerPhone,
                itemName = cleanItem,
                itemSize = itemSize,
                brandType = brandType,
                unit = unit,
                unitPrice = unitPrice,
                costPrice = costPrice,
                profitPercent = profitPercent,
                onDelayedFailure = handleDelayedWriteError("saving customer item preset")
            )
            result.onFailure { err ->
                Log.w(TAG, "Failed saving customer item preset", err)
            }
        }
    }

    // --- Customer Orders ---

    fun saveOrder(
        existingOrder: CustomerOrder?,
        dateKey: String,
        customerId: String,
        customerName: String,
        customerPhone: String,
        items: List<OrderLineItem>,
        subtotalAmount: Double = items.sumOf { (it.quantity * it.unitPrice).coerceAtLeast(0.0) },
        vatPercent: Double = 0.0,
        vatAmount: Double = 0.0,
        taxPercent: Double = 0.0,
        taxAmount: Double = 0.0,
        totalAmount: Double,
        totalCostAmount: Double = items.sumOf { (it.quantity * it.costPrice).coerceAtLeast(0.0) },
        profitPercent: Double = 0.0,
        paidAmount: Double,
        deliveryAddress: String,
        estimatedDeliveryDate: String,
        urgentDelivery: Boolean = false,
        deliveryWithinDays: Int = 0,
        notes: String,
        status: OrderStatus,
        paymentStatus: PaymentStatus,
        paymentMethod: String = "Cash",
        collectedBy: String = "",
        chequeNumber: String = "",
        chequePersonName: String = "",
        saveCustomerToDirectory: Boolean,
        onSaved: () -> Unit
    ) {
        viewModelScope.launch {
            _saveError.value = null
            _syncAlert.value = null
            _isSaving.value = true
            val normalizedDate = DateKeyUtils.normalizeDateKey(dateKey) ?: dateKey.trim()
            val cleanWithinDays = deliveryWithinDays.coerceIn(0, 3650)
            val normalizedEstDate = if (estimatedDeliveryDate.isBlank()) {
                if (cleanWithinDays > 0) DateKeyUtils.shiftDays(normalizedDate, cleanWithinDays) else ""
            } else {
                DateKeyUtils.normalizeDateKey(estimatedDeliveryDate) ?: estimatedDeliveryDate.trim()
            }
            val result = repository.saveOrder(
                userId = currentUserId,
                existingOrderId = existingOrder?.id?.takeIf { it.isNotBlank() },
                existingStatus = existingOrder?.orderStatus,
                dateKey = normalizedDate,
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
                estimatedDeliveryDate = normalizedEstDate,
                urgentDelivery = urgentDelivery,
                deliveryWithinDays = cleanWithinDays,
                notes = notes,
                status = status,
                paymentStatus = paymentStatus,
                paymentMethod = paymentMethod,
                collectedBy = collectedBy,
                chequeNumber = chequeNumber,
                chequePersonName = chequePersonName,
                saveCustomerToDirectory = saveCustomerToDirectory,
                onDelayedFailure = handleDelayedWriteError("saving order")
            )
            _isSaving.value = false
            result.onSuccess { synced ->
                _saveError.value = null
                if (!_showAllDates.value && normalizedDate != _selectedDateKey.value) {
                    _selectedDateKey.value = normalizedDate
                }
                _messages.tryEmit(
                    when {
                        !synced -> "Order saved offline — will sync when online"
                        existingOrder == null -> "Order saved & added to Production"
                        else -> "Order updated"
                    }
                )
                onSaved()
            }.onFailure { err ->
                val msg = formatSaveError(err, "Failed to save order")
                _saveError.value = msg
                _messages.tryEmit(msg)
            }
        }
    }

    fun collectDuePayment(
        order: CustomerOrder,
        amountPaidNow: Double,
        paidDate: String,
        paymentMethod: String,
        collectedBy: String,
        referenceNote: String,
        markConditionDeliveryIds: List<String> = emptyList(),
        chequeNumber: String = "",
        chequePersonName: String = "",
        onSaved: () -> Unit
    ) {
        viewModelScope.launch {
            _saveError.value = null
            _syncAlert.value = null
            _isSaving.value = true
            val normalizedPaidDate = DateKeyUtils.normalizeDateKey(paidDate) ?: DateKeyUtils.todayKey()
            val cleanCollector = collectedBy.trim().take(80)
            val result = repository.recordOrderPayment(
                userId = currentUserId,
                order = order,
                amountPaidNow = amountPaidNow,
                paidDate = normalizedPaidDate,
                paymentMethod = paymentMethod,
                collectedBy = cleanCollector,
                referenceNote = referenceNote,
                markConditionDeliveryIds = markConditionDeliveryIds,
                chequeNumber = chequeNumber,
                chequePersonName = chequePersonName,
                onDelayedFailure = handleDelayedWriteError("recording due payment")
            )
            _isSaving.value = false
            result.onSuccess { synced ->
                _saveError.value = null
                val bySuffix = if (cleanCollector.isNotBlank()) " by $cleanCollector" else ""
                _messages.tryEmit(
                    if (synced) {
                        "Payment ${DateKeyUtils.formatCurrency(amountPaidNow)} collected$bySuffix ($paymentMethod)"
                    } else {
                        "Payment saved offline — will sync when online"
                    }
                )
                onSaved()
            }.onFailure { err ->
                val msg = formatSaveError(err, "Failed to record payment")
                _saveError.value = msg
                _messages.tryEmit(msg)
            }
        }
    }

    fun updateOrderStatus(order: CustomerOrder, newStatus: OrderStatus, newPayment: PaymentStatus) {
        viewModelScope.launch {
            _syncAlert.value = null
            val nextPaid = when (newPayment) {
                PaymentStatus.PAID -> order.totalAmount
                PaymentStatus.UNPAID -> 0.0
                PaymentStatus.PARTIAL -> order.effectivePaidAmount
            }
            val effectivePaidDate = if (!_showAllDates.value) {
                _selectedDateKey.value
            } else {
                DateKeyUtils.normalizeDateKey(order.dateKey) ?: DateKeyUtils.todayKey()
            }
            val result = repository.updateOrderStatus(
                userId = currentUserId,
                orderId = order.id,
                status = newStatus,
                paymentStatus = newPayment,
                paidAmount = nextPaid,
                paidDate = effectivePaidDate,
                onDelayedFailure = handleDelayedWriteError("updating order")
            )
            result.onSuccess { synced ->
                _messages.tryEmit(
                    if (synced) "Order marked ${newStatus.label}"
                    else "Order update saved offline — will sync when online"
                )
            }.onFailure { err ->
                val msg = formatSaveError(err, "Could not update order")
                _syncAlert.value = msg
                _messages.tryEmit(msg)
            }
        }
    }

    fun deleteOrder(orderId: String) {
        viewModelScope.launch {
            val result = repository.deleteOrder(currentUserId, orderId)
            result.onSuccess {
                _messages.tryEmit("Order deleted")
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Could not delete order")
            }
        }
    }

    // --- Daily Production Pool ---

    private fun buildRawMaterialWarningSuffix(
        linksWithQty: List<Pair<List<RawMaterialLinkSpec>, Double>>
    ): String {
        val allLinks = linksWithQty.flatMap { it.first }
        if (allLinks.isEmpty()) return ""
        val entries = (rawMaterialEntriesState.value as? UiState.Success)?.data.orEmpty()
        if (entries.isEmpty()) return ""
        val balances = RawMaterialLedgerCalculator.buildBalances(entries)
            .associateBy { it.balanceKey }

        val deductedByKey = mutableMapOf<String, Double>()
        val nameByKey = mutableMapOf<String, String>()
        val unitByKey = mutableMapOf<String, String>()
        linksWithQty.forEach { (links, baseQty) ->
            links.forEach { link ->
                val cleanName = RawMaterialLedgerCalculator.normalizeMaterialName(link.materialName)
                if (cleanName.isNotEmpty() && link.qtyPerPiece > 0.0 && baseQty > 0.0) {
                    val key = RawMaterialLedgerCalculator.normalizeMaterialKey(cleanName, link.materialUnit)
                    val amt = RawMaterialUnitConverter.calculateDeductedQty(
                        producedOrPassedQty = baseQty,
                        qtyPerPiece = link.qtyPerPiece,
                        inputUnit = link.inputUnit,
                        materialUnit = link.materialUnit
                    )
                    deductedByKey[key] = (deductedByKey[key] ?: 0.0) + amt
                    nameByKey[key] = cleanName
                    unitByKey[key] = link.materialUnit.ifBlank { "kg" }
                }
            }
        }

        val warnings = mutableListOf<String>()
        deductedByKey.forEach { (key, deductedNow) ->
            val bal = balances[key] ?: return@forEach
            val estimatedAfter = (bal.balanceQty - deductedNow)
            val threshold = bal.effectiveThreshold
            val matName = nameByKey[key] ?: bal.materialName
            val matUnit = unitByKey[key] ?: bal.unit
            when {
                estimatedAfter <= 0.001 -> {
                    warnings.add("$matName OUT OF STOCK (${DateKeyUtils.formatQty(estimatedAfter)} $matUnit)")
                }
                threshold > 0.0 && estimatedAfter <= threshold + 0.0001 -> {
                    warnings.add("$matName LOW STOCK (${DateKeyUtils.formatQty(estimatedAfter)} $matUnit left)")
                }
            }
        }
        return if (warnings.isEmpty()) "" else " • ⚠ ${warnings.joinToString("; ")}"
    }

    fun saveDailyProduction(
        existingLog: DailyProductionLog?,
        dateKey: String,
        customerName: String,
        itemName: String,
        itemSize: String,
        brandType: String,
        producedQty: Double,
        qcPassedQty: Double = 0.0,
        packedQty: Double? = null,
        rejectedQty: Double? = null,
        unit: String,
        shiftOrLine: String,
        supervisor: String,
        packBatchNo: String = "",
        notes: String,
        rawMaterialLinks: List<RawMaterialLinkSpec> = existingLog?.rawMaterialLinks.orEmpty(),
        qcRawMaterialLinks: List<RawMaterialLinkSpec> = emptyList(),
        onSaved: () -> Unit
    ) {
        viewModelScope.launch {
            _saveError.value = null
            _syncAlert.value = null
            _isSaving.value = true
            val normalizedDate = DateKeyUtils.normalizeDateKey(dateKey) ?: dateKey.trim()
            val warningSuffix = if (existingLog == null) {
                buildRawMaterialWarningSuffix(
                    listOfNotNull(
                        rawMaterialLinks to producedQty,
                        if (qcPassedQty > 0.0) (qcRawMaterialLinks to qcPassedQty) else null
                    )
                )
            } else {
                ""
            }
            val result = repository.saveDailyProduction(
                userId = currentUserId,
                existingLog = existingLog,
                dateKey = normalizedDate,
                customerName = customerName,
                itemName = itemName,
                itemSize = itemSize,
                brandType = brandType,
                producedQty = producedQty,
                usedQty = existingLog?.usedQty ?: 0.0,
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
                onDelayedFailure = handleDelayedWriteError("saving daily production")
            )
            _isSaving.value = false
            result.onSuccess { synced ->
                _saveError.value = null
                if (!_showAllDates.value && normalizedDate != _selectedDateKey.value) {
                    _selectedDateKey.value = normalizedDate
                }
                val totalLinks = rawMaterialLinks.size + qcRawMaterialLinks.size
                val linkSuffix = if (totalLinks > 0) {
                    " • $totalLinks raw material(s) deducted"
                } else ""
                val qcSuffix = if (qcPassedQty > 0.0) {
                    " • QC ${DateKeyUtils.formatQty(qcPassedQty)}"
                } else ""
                _messages.tryEmit(
                    when {
                        !synced -> "Daily production saved offline — will sync when online$warningSuffix"
                        existingLog == null -> "Daily production added$qcSuffix$linkSuffix$warningSuffix"
                        else -> "Daily production updated$qcSuffix$linkSuffix"
                    }
                )
                onSaved()
            }.onFailure { err ->
                val msg = formatSaveError(err, "Failed to save daily production")
                _saveError.value = msg
                _messages.tryEmit(msg)
            }
        }
    }

    fun saveDailyProductionBatch(
        dateKey: String,
        items: List<DailyProductionBatchItemInput>,
        shiftOrLine: String,
        supervisor: String,
        packBatchNo: String = "",
        notes: String,
        onSaved: () -> Unit
    ) {
        viewModelScope.launch {
            _saveError.value = null
            _syncAlert.value = null
            _isSaving.value = true
            val normalizedDate = DateKeyUtils.normalizeDateKey(dateKey) ?: dateKey.trim()
            val warningSuffix = buildRawMaterialWarningSuffix(
                items.map { it.rawMaterialLinks to it.producedQty } +
                    items.filter { it.qcPassedQty > 0.0 }.map { it.qcRawMaterialLinks to it.qcPassedQty }
            )
            val result = repository.saveDailyProductionBatch(
                userId = currentUserId,
                dateKey = normalizedDate,
                items = items,
                shiftOrLine = shiftOrLine,
                supervisor = supervisor,
                packBatchNo = packBatchNo,
                notes = notes,
                onDelayedFailure = handleDelayedWriteError("saving daily production items")
            )
            _isSaving.value = false
            result.onSuccess { synced ->
                _saveError.value = null
                if (!_showAllDates.value && normalizedDate != _selectedDateKey.value) {
                    _selectedDateKey.value = normalizedDate
                }
                val count = items.size
                _messages.tryEmit(
                    when {
                        !synced -> "$count daily production item(s) saved offline — will sync when online$warningSuffix"
                        count == 1 -> "Daily production added$warningSuffix"
                        else -> "$count daily production items added$warningSuffix"
                    }
                )
                onSaved()
            }.onFailure { err ->
                val msg = formatSaveError(err, "Failed to save daily production items")
                _saveError.value = msg
                _messages.tryEmit(msg)
            }
        }
    }

    fun deleteDailyProduction(logId: String) {
        viewModelScope.launch {
            val result = repository.deleteDailyProduction(currentUserId, logId)
            result.onSuccess {
                _messages.tryEmit("Daily production entry deleted")
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Failed to delete daily production entry")
            }
        }
    }

    // --- Raw Material IN / OUT Ledger Actions ---

    fun saveRawMaterialEntry(
        existingEntry: RawMaterialEntry?,
        dateKey: String,
        entryType: RawMaterialEntryType,
        materialName: String,
        materialCategory: String,
        materialSize: String,
        materialNature: RawMaterialNature? = null,
        lowStockThreshold: Double = existingEntry?.lowStockThreshold ?: 0.0,
        quantity: Double,
        unit: String,
        unitCost: Double,
        totalCost: Double,
        paidAmount: Double,
        supplierName: String,
        referenceNo: String,
        usedFor: String,
        notes: String,
        onSaved: () -> Unit
    ) {
        viewModelScope.launch {
            _saveError.value = null
            _syncAlert.value = null
            _isSaving.value = true
            val normalizedDate = DateKeyUtils.normalizeDateKey(dateKey) ?: dateKey.trim()
            val result = repository.saveRawMaterialEntry(
                userId = currentUserId,
                existingEntry = existingEntry,
                dateKey = normalizedDate,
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
                onDelayedFailure = handleDelayedWriteError("saving raw material entry")
            )
            _isSaving.value = false
            result.onSuccess { synced ->
                _saveError.value = null
                if (!_showAllDates.value && normalizedDate != _selectedDateKey.value) {
                    _selectedDateKey.value = normalizedDate
                }
                _messages.tryEmit(
                    when {
                        !synced -> "Raw material saved offline — will sync when online"
                        existingEntry == null -> "${entryType.label} recorded"
                        else -> "Raw material entry updated"
                    }
                )
                onSaved()
            }.onFailure { err ->
                val msg = formatSaveError(err, "Failed to save raw material entry")
                _saveError.value = msg
                _messages.tryEmit(msg)
            }
        }
    }

    fun deleteRawMaterialEntry(entryId: String) {
        viewModelScope.launch {
            val result = repository.deleteRawMaterialEntry(currentUserId, entryId)
            result.onSuccess {
                _messages.tryEmit("Raw material entry deleted")
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Failed to delete raw material entry")
            }
        }
    }

    // --- QC Inspection & Packing Actions ---

    fun saveQcRecord(
        existingRecord: QcRecord?,
        dateKey: String,
        customerName: String,
        itemName: String,
        itemSize: String,
        brandType: String,
        qcPassedQty: Double,
        packedQty: Double,
        rejectedQty: Double,
        dispatchedQty: Double = existingRecord?.dispatchedQty ?: 0.0,
        unit: String,
        inspectorName: String,
        packBatchNo: String,
        notes: String,
        rawMaterialLinks: List<RawMaterialLinkSpec> = existingRecord?.rawMaterialLinks.orEmpty(),
        onSaved: () -> Unit
    ) {
        viewModelScope.launch {
            _saveError.value = null
            _syncAlert.value = null
            _isSaving.value = true
            val normalizedDate = DateKeyUtils.normalizeDateKey(dateKey) ?: dateKey.trim()
            val warningSuffix = if (existingRecord == null) {
                buildRawMaterialWarningSuffix(listOf(rawMaterialLinks to qcPassedQty))
            } else {
                ""
            }
            val result = repository.saveQcRecord(
                userId = currentUserId,
                existingRecord = existingRecord,
                dateKey = normalizedDate,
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
                onDelayedFailure = handleDelayedWriteError("saving QC record")
            )
            _isSaving.value = false
            result.onSuccess { synced ->
                _saveError.value = null
                if (!_showAllDates.value && normalizedDate != _selectedDateKey.value) {
                    _selectedDateKey.value = normalizedDate
                }
                val linkSuffix = if (rawMaterialLinks.isNotEmpty()) {
                    " • ${rawMaterialLinks.size} countable material(s) deducted"
                } else ""
                _messages.tryEmit(
                    when {
                        !synced -> "QC record saved offline — will sync when online$warningSuffix"
                        existingRecord == null -> "QC & Pack record added$linkSuffix$warningSuffix"
                        else -> "QC record updated$linkSuffix"
                    }
                )
                onSaved()
            }.onFailure { err ->
                val msg = formatSaveError(err, "Failed to save QC record")
                _saveError.value = msg
                _messages.tryEmit(msg)
            }
        }
    }

    fun saveQcRecordBatch(
        dateKey: String,
        items: List<QcBatchItemInput>,
        inspectorName: String,
        packBatchNo: String,
        notes: String,
        onSaved: () -> Unit
    ) {
        viewModelScope.launch {
            _saveError.value = null
            _syncAlert.value = null
            _isSaving.value = true
            val normalizedDate = DateKeyUtils.normalizeDateKey(dateKey) ?: dateKey.trim()
            val warningSuffix = buildRawMaterialWarningSuffix(
                items.map { it.rawMaterialLinks to it.qcPassedQty }
            )
            val result = repository.saveQcRecordBatch(
                userId = currentUserId,
                dateKey = normalizedDate,
                items = items,
                inspectorName = inspectorName,
                packBatchNo = packBatchNo,
                notes = notes,
                onDelayedFailure = handleDelayedWriteError("saving QC records")
            )
            _isSaving.value = false
            result.onSuccess { synced ->
                _saveError.value = null
                if (!_showAllDates.value && normalizedDate != _selectedDateKey.value) {
                    _selectedDateKey.value = normalizedDate
                }
                val count = items.size
                _messages.tryEmit(
                    when {
                        !synced -> "$count QC item(s) saved offline — will sync when online$warningSuffix"
                        count == 1 -> "QC & Pack record added$warningSuffix"
                        else -> "$count QC & Pack items added$warningSuffix"
                    }
                )
                onSaved()
            }.onFailure { err ->
                val msg = formatSaveError(err, "Failed to save QC items")
                _saveError.value = msg
                _messages.tryEmit(msg)
            }
        }
    }

    fun updateQcDispatchedQty(
        record: QcRecord,
        newDispatchedQty: Double
    ) {
        viewModelScope.launch {
            val result = repository.updateQcDispatchedQty(
                userId = currentUserId,
                record = record,
                newDispatchedQty = newDispatchedQty,
                onDelayedFailure = handleDelayedWriteError("updating QC ready dispatch")
            )
            result.onSuccess { synced ->
                _messages.tryEmit(
                    if (synced) "QC ready stock updated" else "QC stock update queued offline"
                )
            }.onFailure { err ->
                _messages.tryEmit(formatSaveError(err, "Failed to update QC ready stock"))
            }
        }
    }

    fun deleteQcRecord(recordId: String) {
        viewModelScope.launch {
            val result = repository.deleteQcRecord(currentUserId, recordId)
            result.onSuccess {
                _messages.tryEmit("QC record deleted")
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Failed to delete QC record")
            }
        }
    }

    // --- Production & Auto-Delivery Submit ---

    fun saveProduction(
        existingBatch: ProductionBatch?,
        dateKey: String,
        productName: String,
        batchCode: String,
        targetQty: Double,
        producedQty: Double,
        unit: String,
        unitPrice: Double = existingBatch?.unitPrice ?: 0.0,
        shiftOrLine: String,
        supervisor: String,
        rawMaterialNotes: String,
        status: ProductionStatus,
        items: List<ProductionLineItem> = existingBatch?.items.orEmpty(),
        customerName: String = existingBatch?.customerName.orEmpty(),
        dailyProdConsumptions: List<DailyProductionConsumption> = emptyList(),
        rawMaterialLinks: List<RawMaterialLinkSpec> = existingBatch?.rawMaterialLinks.orEmpty(),
        syncInlineQc: Boolean = false,
        qcLines: List<ProductionQcLineInput> = emptyList(),
        onSaved: () -> Unit
    ) {
        viewModelScope.launch {
            _saveError.value = null
            _syncAlert.value = null
            _isSaving.value = true
            val normalizedDate = DateKeyUtils.normalizeDateKey(dateKey) ?: dateKey.trim()
            val qcWarningSuffix = if (syncInlineQc) {
                buildRawMaterialWarningSuffix(
                    qcLines.filter { it.qcQty > 0.0 }.map { it.rawMaterialLinks to it.qcQty }
                )
            } else ""
            val result = repository.saveProduction(
                userId = currentUserId,
                existingBatch = existingBatch,
                dateKey = normalizedDate,
                productName = productName,
                batchCode = batchCode,
                targetQty = targetQty,
                producedQty = producedQty,
                unit = unit,
                shiftOrLine = shiftOrLine,
                supervisor = supervisor,
                rawMaterialNotes = rawMaterialNotes,
                status = status,
                items = items,
                unitPrice = unitPrice,
                customerName = customerName,
                dailyProdConsumptions = dailyProdConsumptions,
                rawMaterialLinks = rawMaterialLinks,
                syncInlineQc = syncInlineQc,
                qcLines = qcLines,
                onDelayedFailure = handleDelayedWriteError("saving production")
            )
            _isSaving.value = false
            result.onSuccess { synced ->
                _saveError.value = null
                if (!_showAllDates.value && normalizedDate != _selectedDateKey.value) {
                    _selectedDateKey.value = normalizedDate
                }
                val excessQty = com.example.data.model.ExcessProductionCarryoverCalculator.totalExcessQty(
                    targetQty = targetQty,
                    producedQty = producedQty,
                    deliveredQty = existingBatch?.deliveredQty ?: 0.0,
                    items = items
                )
                val excessSuffix = if (excessQty > 0.001) {
                    " • Extra +${DateKeyUtils.formatQty(excessQty)} ${unit.ifBlank { "pcs" }} -> Daily Stock"
                } else ""
                val qcCount = if (syncInlineQc) qcLines.count { it.qcQty > 0.0 } else 0
                val qcSuffix = if (qcCount > 0) " • QC synced ($qcCount)" else ""
                _messages.tryEmit(
                    when {
                        !synced -> "Production saved offline — will sync when online$qcWarningSuffix"
                        existingBatch == null -> "Production batch added$excessSuffix$qcSuffix$qcWarningSuffix"
                        else -> "Production batch updated$excessSuffix$qcSuffix$qcWarningSuffix"
                    }
                )
                onSaved()
            }.onFailure { err ->
                val msg = formatSaveError(err, "Failed to save production batch")
                _saveError.value = msg
                _messages.tryEmit(msg)
            }
        }
    }

    fun saveMultiCustomerProductionBatch(
        dateKey: String,
        groups: List<MultiCustomerProductionGroupInput>,
        onSaved: () -> Unit
    ) {
        viewModelScope.launch {
            _saveError.value = null
            _syncAlert.value = null
            _isSaving.value = true
            val normalizedDate = DateKeyUtils.normalizeDateKey(dateKey) ?: dateKey.trim()
            val qcPairs = groups.flatMap { grp ->
                grp.items.filter { it.qcQty > 0.0 }.map { it.qcRawMaterialLinks to it.qcQty }
            }
            val warningSuffix = buildRawMaterialWarningSuffix(qcPairs)
            val result = repository.saveMultiCustomerProductionBatch(
                userId = currentUserId,
                dateKey = normalizedDate,
                groups = groups,
                onDelayedFailure = handleDelayedWriteError("saving multi-customer production")
            )
            _isSaving.value = false
            result.onSuccess { synced ->
                _saveError.value = null
                if (!_showAllDates.value && normalizedDate != _selectedDateKey.value) {
                    _selectedDateKey.value = normalizedDate
                }
                val custCount = groups.size
                val itemCount = groups.sumOf { it.items.size }
                val qcCount = qcPairs.size
                val qcPart = if (qcCount > 0) " + $qcCount QC" else ""
                _messages.tryEmit(
                    if (synced) {
                        "Saved $custCount customer(s), $itemCount item(s)$qcPart$warningSuffix"
                    } else {
                        "Saved $custCount customer(s) offline — will sync when online$warningSuffix"
                    }
                )
                onSaved()
            }.onFailure { err ->
                val msg = formatSaveError(err, "Failed to save multi-customer production")
                _saveError.value = msg
                _messages.tryEmit(msg)
            }
        }
    }

    fun addProductionRun(
        batch: ProductionBatch,
        runDate: String,
        runLines: List<ProductionRunEntry>,
        shiftOrLine: String,
        supervisor: String,
        notes: String,
        dailyProdConsumptions: List<DailyProductionConsumption> = emptyList(),
        onSaved: (ProductionBatch) -> Unit
    ) {
        viewModelScope.launch {
            _saveError.value = null
            _syncAlert.value = null
            _isSaving.value = true
            val result = repository.addProductionRun(
                userId = currentUserId,
                batch = batch,
                runDate = runDate,
                runLines = runLines,
                shiftOrLine = shiftOrLine,
                supervisor = supervisor,
                notes = notes,
                dailyProdConsumptions = dailyProdConsumptions,
                onDelayedFailure = handleDelayedWriteError("logging production run")
            )
            _isSaving.value = false
            result.onSuccess { updatedBatch ->
                _saveError.value = null
                val normalizedDate = DateKeyUtils.normalizeDateKey(runDate) ?: runDate.trim()
                if (!_showAllDates.value && normalizedDate.isNotBlank() && normalizedDate != _selectedDateKey.value) {
                    _selectedDateKey.value = normalizedDate
                }
                val addedQty = runLines.sumOf { it.qty }
                val excessQty = updatedBatch.excessProducedQty
                val excessSuffix = if (excessQty > 0.001) {
                    " • Extra +${DateKeyUtils.formatQty(excessQty)} ${batch.unit} -> Daily Stock"
                } else ""
                _messages.tryEmit("Production run logged (+${DateKeyUtils.formatQty(addedQty)} ${batch.unit})$excessSuffix")
                onSaved(updatedBatch)
            }.onFailure { err ->
                val msg = formatSaveError(err, "Failed to log production run")
                _saveError.value = msg
                _messages.tryEmit(msg)
            }
        }
    }

    fun applyDailyProductionToBatch(
        batch: ProductionBatch,
        runLines: List<ProductionRunEntry>,
        consumptions: List<DailyProductionConsumption>
    ) {
        if (runLines.isEmpty() || consumptions.isEmpty()) return
        viewModelScope.launch {
            _syncAlert.value = null
            _isSaving.value = true
            val resolvedRunDate = DateKeyUtils.normalizeDateKey(runLines.firstOrNull()?.runDate.orEmpty())
                ?: if (!_showAllDates.value) _selectedDateKey.value else DateKeyUtils.normalizeDateKey(batch.dateKey) ?: DateKeyUtils.todayKey()
            val result = repository.addProductionRun(
                userId = currentUserId,
                batch = batch,
                runDate = resolvedRunDate,
                runLines = runLines,
                shiftOrLine = batch.shiftOrLine,
                supervisor = batch.supervisor,
                notes = "Applied from Daily Production",
                dailyProdConsumptions = consumptions,
                onDelayedFailure = handleDelayedWriteError("applying daily production")
            )
            _isSaving.value = false
            result.onSuccess {
                val addedQty = runLines.sumOf { it.qty }
                _messages.tryEmit("Added +${DateKeyUtils.formatQty(addedQty)} ${batch.unit} from Daily Production")
            }.onFailure { err ->
                val msg = formatSaveError(err, "Failed to apply daily production")
                _syncAlert.value = msg
                _messages.tryEmit(msg)
            }
        }
    }

    fun syncDecember2026ProductionsToRawMaterials(
        itemRecipes: Map<String, List<RawMaterialLinkSpec>>,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _saveError.value = null
            _syncAlert.value = null
            _isSaving.value = true
            val result = repository.syncDecember2026ProductionsToRawMaterials(
                userId = currentUserId,
                itemRecipes = itemRecipes,
                onDelayedFailure = handleDelayedWriteError("balancing Dec 2026 raw materials")
            )
            _isSaving.value = false
            result.onSuccess { summary ->
                _saveError.value = null
                val msg = if (summary.updatedBatchesCount == 0 &&
                    summary.upsertedOutEntriesCount == 0 &&
                    summary.deletedOutEntriesCount == 0
                ) {
                    "Dec 2026 er sob production & raw material agei balanced ache"
                } else {
                    "Dec 2026 balanced: ${summary.updatedBatchesCount} batch, ${summary.upsertedOutEntriesCount} OUT entry synced"
                }
                _messages.tryEmit(msg)
                onComplete()
            }.onFailure { err ->
                val msg = formatSaveError(err, "Failed to balance Dec 2026 raw materials")
                _saveError.value = msg
                _messages.tryEmit(msg)
            }
        }
    }

    fun saveAndSubmitProductionFromEditor(
        existingBatch: ProductionBatch,
        dateKey: String,
        productName: String,
        batchCode: String,
        targetQty: Double,
        producedQty: Double,
        unit: String,
        unitPrice: Double,
        shiftOrLine: String,
        supervisor: String,
        rawMaterialNotes: String,
        items: List<ProductionLineItem>,
        customerName: String = existingBatch.customerName,
        dailyProdConsumptions: List<DailyProductionConsumption> = emptyList(),
        rawMaterialLinks: List<RawMaterialLinkSpec> = existingBatch.rawMaterialLinks,
        syncInlineQc: Boolean = false,
        qcLines: List<ProductionQcLineInput> = emptyList(),
        deliveryDraft: ProductionDeliveryDraft? = null,
        onPreparedForDelivery: ((ProductionBatch) -> Unit)? = null,
        onSubmitted: () -> Unit
    ) {
        viewModelScope.launch {
            _saveError.value = null
            _syncAlert.value = null
            _isSaving.value = true
            val normalizedDate = DateKeyUtils.normalizeDateKey(dateKey) ?: dateKey.trim()
            val prevByName = existingBatch.items.associateBy { it.itemName.trim().lowercase() }
            val preservedItems = items.mapIndexed { idx, line ->
                val prev = prevByName[line.itemName.trim().lowercase()] ?: existingBatch.items.getOrNull(idx)
                line.copy(deliveredQty = prev?.deliveredQty ?: line.deliveredQty)
            }
            val cleanCustomerName = DailyProductionPoolCalculator.normalizeCustomerName(customerName)
                .ifBlank { existingBatch.customerName }
            val updatedBatch = existingBatch.copy(
                dateKey = normalizedDate,
                customerName = cleanCustomerName,
                productName = productName,
                batchCode = batchCode,
                targetQty = targetQty,
                producedQty = producedQty,
                unit = unit,
                unitPrice = unitPrice,
                shiftOrLine = shiftOrLine,
                supervisor = supervisor,
                rawMaterialNotes = rawMaterialNotes,
                items = preservedItems,
                rawMaterialLinks = rawMaterialLinks
            )

            if (deliveryDraft == null) {
                val autoStatus = when {
                    producedQty >= targetQty && targetQty > 0.0 -> ProductionStatus.COMPLETED
                    producedQty > 0.0 -> ProductionStatus.IN_PROGRESS
                    else -> existingBatch.productionStatus
                }
                val saveRes = repository.saveProduction(
                    userId = currentUserId,
                    existingBatch = existingBatch,
                    dateKey = normalizedDate,
                    productName = productName,
                    batchCode = batchCode,
                    targetQty = targetQty,
                    producedQty = producedQty,
                    unit = unit,
                    shiftOrLine = shiftOrLine,
                    supervisor = supervisor,
                    rawMaterialNotes = rawMaterialNotes,
                    status = autoStatus,
                    items = preservedItems,
                    unitPrice = unitPrice,
                    customerName = cleanCustomerName,
                    dailyProdConsumptions = dailyProdConsumptions,
                    rawMaterialLinks = rawMaterialLinks,
                    syncInlineQc = syncInlineQc,
                    qcLines = qcLines,
                    onDelayedFailure = handleDelayedWriteError("saving production")
                )
                _isSaving.value = false
                saveRes.onSuccess {
                    _saveError.value = null
                    if (onPreparedForDelivery != null) {
                        onPreparedForDelivery(updatedBatch)
                    } else {
                        onSubmitted()
                    }
                }.onFailure { err ->
                    val msg = formatSaveError(err, "Failed to save production details")
                    _saveError.value = msg
                    _messages.tryEmit(msg)
                }
                return@launch
            }

            if (syncInlineQc) {
                val autoStatus = when {
                    producedQty >= targetQty && targetQty > 0.0 -> ProductionStatus.COMPLETED
                    producedQty > 0.0 -> ProductionStatus.IN_PROGRESS
                    else -> existingBatch.productionStatus
                }
                val qcSyncRes = repository.saveProduction(
                    userId = currentUserId,
                    existingBatch = existingBatch,
                    dateKey = normalizedDate,
                    productName = productName,
                    batchCode = batchCode,
                    targetQty = targetQty,
                    producedQty = producedQty,
                    unit = unit,
                    shiftOrLine = shiftOrLine,
                    supervisor = supervisor,
                    rawMaterialNotes = rawMaterialNotes,
                    status = autoStatus,
                    items = preservedItems,
                    unitPrice = unitPrice,
                    customerName = cleanCustomerName,
                    dailyProdConsumptions = emptyList(),
                    rawMaterialLinks = rawMaterialLinks,
                    syncInlineQc = true,
                    qcLines = qcLines,
                    onDelayedFailure = handleDelayedWriteError("syncing production QC")
                )
                if (qcSyncRes.isFailure) {
                    _isSaving.value = false
                    val msg = formatSaveError(
                        qcSyncRes.exceptionOrNull() ?: IllegalStateException("Failed to sync inline QC details"),
                        "Failed to sync inline QC details"
                    )
                    _saveError.value = msg
                    _messages.tryEmit(msg)
                    return@launch
                }
            }

            val isNewDispatch = deliveryDraft.targetDeliveryId.isNullOrBlank()
            val nextDispatchNum = existingBatch.deliveryCount + 1
            val result = repository.submitProductionToDelivery(
                userId = currentUserId,
                batch = updatedBatch,
                dispatchDateKey = deliveryDraft.dispatchDateKey,
                dispatchedQty = deliveryDraft.dispatchedQty,
                dispatchedItems = deliveryDraft.dispatchedItems,
                targetDeliveryId = deliveryDraft.targetDeliveryId,
                producedQtyOverride = producedQty,
                updatedProductionItems = preservedItems,
                customerName = deliveryDraft.customerName,
                customerPhone = deliveryDraft.customerPhone,
                deliveryAddress = deliveryDraft.deliveryAddress,
                deliveryMedia = deliveryDraft.deliveryMedia,
                driverName = deliveryDraft.driverName,
                vehicleNote = deliveryDraft.vehicleNote,
                courierName = deliveryDraft.courierName,
                courierBranch = deliveryDraft.courierBranch,
                courierSlipNo = deliveryDraft.courierSlipNo,
                companyChallanNo = deliveryDraft.companyChallanNo,
                conditionEnabled = deliveryDraft.conditionEnabled,
                conditionAmount = deliveryDraft.conditionAmount,
                conditionReceived = deliveryDraft.conditionReceived,
                conditionReceivedDate = deliveryDraft.conditionReceivedDate,
                deliveryAmount = deliveryDraft.deliveryAmount,
                codAmount = deliveryDraft.codAmount,
                deliveryFee = deliveryDraft.deliveryFee,
                courierChargePayer = deliveryDraft.courierChargePayer,
                paymentTerm = deliveryDraft.paymentTerm,
                paidAmount = deliveryDraft.paidAmount,
                dueAmount = deliveryDraft.dueAmount,
                paymentMethod = deliveryDraft.paymentMethod,
                collectedBy = deliveryDraft.collectedBy,
                chequeNumber = deliveryDraft.chequeNumber,
                chequePersonName = deliveryDraft.chequePersonName,
                notes = deliveryDraft.notes,
                dailyProdConsumptions = dailyProdConsumptions,
                onDelayedFailure = handleDelayedWriteError("submitting production to delivery")
            )
            _isSaving.value = false
            result.onSuccess { synced ->
                _saveError.value = null
                if (!_showAllDates.value && normalizedDate != _selectedDateKey.value) {
                    _selectedDateKey.value = normalizedDate
                }
                _messages.tryEmit(
                    when {
                        !synced -> "Submitted locally — will sync to cloud when online"
                        isNewDispatch -> "Dispatch #$nextDispatchNum created (${DateKeyUtils.formatCurrency(deliveryDraft.deliveryAmount)})"
                        else -> "Production & Delivery updated (${DateKeyUtils.formatCurrency(deliveryDraft.deliveryAmount)})"
                    }
                )
                onSubmitted()
            }.onFailure { err ->
                val msg = formatSaveError(err, "Failed to submit to delivery")
                _saveError.value = msg
                _messages.tryEmit(msg)
            }
        }
    }

    fun stepProductionQty(batch: ProductionBatch, delta: Double) {
        viewModelScope.launch {
            _syncAlert.value = null
            val updatedQty = (batch.producedQty + delta).coerceIn(0.0, 1_000_000.0)
            val autoStatus = when {
                updatedQty >= batch.targetQty -> ProductionStatus.COMPLETED
                updatedQty > 0.0 -> ProductionStatus.IN_PROGRESS
                else -> ProductionStatus.PLANNED
            }
            val updatedItems = if (batch.items.size == 1) {
                listOf(batch.items.first().copy(producedQty = updatedQty))
            } else {
                batch.items
            }
            val resolvedRunDate = if (!_showAllDates.value) {
                _selectedDateKey.value
            } else {
                DateKeyUtils.normalizeDateKey(batch.dateKey) ?: DateKeyUtils.todayKey()
            }
            val result = repository.updateProductionProgress(
                userId = currentUserId,
                batch = batch,
                producedQty = updatedQty,
                status = autoStatus,
                updatedItems = updatedItems,
                runDate = resolvedRunDate,
                onDelayedFailure = handleDelayedWriteError("updating production")
            )
            result.onFailure { err ->
                val msg = formatSaveError(err, "Failed to update batch")
                _syncAlert.value = msg
                _messages.tryEmit(msg)
            }
        }
    }

    fun submitProductionToDelivery(
        batch: ProductionBatch,
        dispatchDateKey: String,
        dispatchedQty: Double,
        dispatchedItems: List<DeliveryLineItem>,
        targetDeliveryId: String?,
        producedQtyOverride: Double? = null,
        updatedProductionItems: List<ProductionLineItem>? = null,
        customerName: String,
        customerPhone: String,
        deliveryAddress: String,
        deliveryMedia: DeliveryMedia,
        driverName: String,
        vehicleNote: String,
        courierName: String,
        courierBranch: String,
        courierSlipNo: String,
        companyChallanNo: String = "",
        conditionEnabled: Boolean,
        conditionAmount: Double,
        conditionReceived: Boolean = false,
        conditionReceivedDate: String = "",
        deliveryAmount: Double,
        codAmount: Double,
        deliveryFee: Double,
        courierChargePayer: CourierChargePayer = CourierChargePayer.COMPANY,
        paymentTerm: DeliveryPaymentTerm = DeliveryPaymentTerm.COD,
        paidAmount: Double = 0.0,
        dueAmount: Double = 0.0,
        paymentMethod: String = "",
        collectedBy: String = "",
        chequeNumber: String = "",
        chequePersonName: String = "",
        notes: String,
        dailyProdConsumptions: List<DailyProductionConsumption> = emptyList(),
        onSubmitted: () -> Unit
    ) {
        viewModelScope.launch {
            _saveError.value = null
            _syncAlert.value = null
            _isSaving.value = true
            val result = repository.submitProductionToDelivery(
                userId = currentUserId,
                batch = batch,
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
                dailyProdConsumptions = dailyProdConsumptions,
                onDelayedFailure = handleDelayedWriteError("submitting delivery")
            )
            _isSaving.value = false
            result.onSuccess { synced ->
                _saveError.value = null
                val nextNum = batch.deliveryCount + 1
                _messages.tryEmit(
                    when {
                        !synced -> "Dispatch saved offline — will sync when online"
                        !targetDeliveryId.isNullOrBlank() -> "Delivery dispatch updated"
                        else -> "Dispatch #$nextNum submitted to Delivery"
                    }
                )
                onSubmitted()
            }.onFailure { err ->
                val msg = formatSaveError(err, "Failed to submit to delivery")
                _saveError.value = msg
                _messages.tryEmit(msg)
            }
        }
    }

    fun deleteProduction(productionId: String) {
        viewModelScope.launch {
            val result = repository.deleteProduction(currentUserId, productionId)
            result.onSuccess {
                _messages.tryEmit("Production batch deleted")
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Failed to delete production batch")
            }
        }
    }

    // --- Delivery ---

    fun updateExistingDelivery(
        delivery: DeliveryRecord,
        dateKey: String = delivery.dateKey,
        customerName: String,
        customerPhone: String,
        deliveryAddress: String,
        itemsSummary: String,
        deliveryMedia: DeliveryMedia,
        driverName: String,
        vehicleNote: String,
        courierName: String,
        courierBranch: String,
        courierSlipNo: String,
        companyChallanNo: String = "",
        conditionEnabled: Boolean,
        conditionAmount: Double,
        conditionReceived: Boolean = false,
        conditionReceivedDate: String = "",
        deliveryAmount: Double = delivery.deliveryAmount,
        paymentTerm: DeliveryPaymentTerm = delivery.paymentTermType,
        paidAmount: Double = delivery.paidAmount,
        dueAmount: Double = delivery.dueAmount,
        codAmount: Double,
        deliveryFee: Double,
        courierChargePayer: CourierChargePayer = CourierChargePayer.COMPANY,
        notes: String,
        status: DeliveryStatus,
        paymentMethod: String = delivery.lastPaymentMethod,
        collectedBy: String = delivery.lastCollectedBy,
        chequeNumber: String = delivery.lastChequeNumber,
        chequePersonName: String = delivery.lastChequePersonName,
        onSaved: () -> Unit
    ) {
        viewModelScope.launch {
            _saveError.value = null
            _syncAlert.value = null
            _isSaving.value = true
            val normalizedDate = DateKeyUtils.normalizeDateKey(dateKey) ?: delivery.dateKey
            val result = repository.updateExistingDelivery(
                userId = currentUserId,
                delivery = delivery,
                dateKey = normalizedDate,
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
                onDelayedFailure = handleDelayedWriteError("updating delivery")
            )
            _isSaving.value = false
            result.onSuccess { synced ->
                _saveError.value = null
                if (!_showAllDates.value && normalizedDate != _selectedDateKey.value) {
                    _selectedDateKey.value = normalizedDate
                }
                _messages.tryEmit(if (synced) "Delivery details updated" else "Delivery updated offline — will sync when online")
                onSaved()
            }.onFailure { err ->
                val msg = formatSaveError(err, "Failed to update delivery")
                _saveError.value = msg
                _messages.tryEmit(msg)
            }
        }
    }

    fun collectDeliveryPayment(
        delivery: DeliveryRecord,
        amountPaidNow: Double,
        paidDate: String,
        paymentMethod: String,
        collectedBy: String,
        referenceNote: String,
        alsoSyncLinkedOrder: Boolean = true,
        chequeNumber: String = "",
        chequePersonName: String = "",
        onSaved: () -> Unit
    ) {
        viewModelScope.launch {
            _saveError.value = null
            _syncAlert.value = null
            _isSaving.value = true
            val normalizedPaidDate = DateKeyUtils.normalizeDateKey(paidDate) ?: DateKeyUtils.todayKey()
            val cleanCollector = collectedBy.trim().take(80)
            val result = repository.collectDeliveryPayment(
                userId = currentUserId,
                delivery = delivery,
                amountPaidNow = amountPaidNow,
                paidDate = normalizedPaidDate,
                paymentMethod = paymentMethod,
                collectedBy = cleanCollector,
                referenceNote = referenceNote,
                alsoSyncLinkedOrder = alsoSyncLinkedOrder,
                chequeNumber = chequeNumber,
                chequePersonName = chequePersonName,
                onDelayedFailure = handleDelayedWriteError("collecting delivery due payment")
            )
            _isSaving.value = false
            result.onSuccess { synced ->
                _saveError.value = null
                val bySuffix = if (cleanCollector.isNotBlank()) " by $cleanCollector" else ""
                _messages.tryEmit(
                    if (synced) {
                        "Delivery payment ${DateKeyUtils.formatCurrency(amountPaidNow)} received$bySuffix ($paymentMethod)"
                    } else {
                        "Delivery payment saved offline — will sync when online"
                    }
                )
                onSaved()
            }.onFailure { err ->
                val msg = formatSaveError(err, "Failed to record delivery payment")
                _saveError.value = msg
                _messages.tryEmit(msg)
            }
        }
    }

    fun markConditionPaymentReceived(
        delivery: DeliveryRecord,
        receivedDate: String,
        alsoRecordOrderPayment: Boolean,
        collectedBy: String = "",
        onSaved: () -> Unit
    ) {
        viewModelScope.launch {
            _saveError.value = null
            _syncAlert.value = null
            _isSaving.value = true
            val normalizedDate = DateKeyUtils.normalizeDateKey(receivedDate) ?: DateKeyUtils.todayKey()
            val result = repository.markConditionPaymentReceived(
                userId = currentUserId,
                delivery = delivery,
                receivedDate = normalizedDate,
                alsoRecordOrderPayment = alsoRecordOrderPayment,
                collectedBy = collectedBy,
                onDelayedFailure = handleDelayedWriteError("recording condition payment")
            )
            _isSaving.value = false
            result.onSuccess { synced ->
                _saveError.value = null
                _messages.tryEmit(
                    if (synced) {
                        "Condition received (${DateKeyUtils.formatDisplay(normalizedDate)})"
                    } else {
                        "Condition received date saved offline — will sync when online"
                    }
                )
                onSaved()
            }.onFailure { err ->
                val msg = formatSaveError(err, "Failed to mark condition received")
                _saveError.value = msg
                _messages.tryEmit(msg)
            }
        }
    }

    fun updateDeliveryStatus(delivery: DeliveryRecord, status: DeliveryStatus) {
        viewModelScope.launch {
            _syncAlert.value = null
            val result = repository.updateDeliveryStatus(
                userId = currentUserId,
                deliveryId = delivery.id,
                status = status,
                notes = delivery.notes,
                onDelayedFailure = handleDelayedWriteError("updating delivery status")
            )
            result.onSuccess { synced ->
                _messages.tryEmit(
                    if (synced) "Delivery marked ${status.label}"
                    else "Delivery status saved offline — will sync when online"
                )
            }.onFailure { err ->
                val msg = formatSaveError(err, "Failed to update delivery")
                _syncAlert.value = msg
                _messages.tryEmit(msg)
            }
        }
    }

    fun deleteDelivery(deliveryId: String) {
        viewModelScope.launch {
            val result = repository.deleteDelivery(currentUserId, deliveryId)
            result.onSuccess {
                _messages.tryEmit("Delivery record deleted")
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Failed to delete delivery")
            }
        }
    }

    private fun computeCustomerPrevDueMap(
        allOrders: List<CustomerOrder>,
        allProds: List<ProductionBatch>,
        allDelivs: List<DeliveryRecord>
    ): Map<String, CustomerProductionDueSummary> {
        if (allProds.size < 2) return emptyMap()

        val ordersById = allOrders.associateBy { it.id }
        val deliveriesById = allDelivs.associateBy { it.id }
        val deliveriesByProdId = allDelivs.filter { it.productionId.isNotBlank() }.groupBy { it.productionId }
        val deliveriesByOrderId = allDelivs.filter { it.orderId.isNotBlank() }.groupBy { it.orderId }

        fun resolveDeliveries(batch: ProductionBatch): List<DeliveryRecord> {
            val fromIds = batch.effectiveDeliveryIds.mapNotNull { deliveriesById[it] }
            val fromProd = deliveriesByProdId[batch.id].orEmpty()
            val fromOrder = batch.orderId.takeIf { it.isNotBlank() }?.let { deliveriesByOrderId[it] }.orEmpty()
            return (fromIds + fromProd + fromOrder).distinctBy { it.id }
        }

        val batchesByCustomer = mutableMapOf<String, MutableList<ProductionBatch>>()
        allProds.forEach { batch ->
            val linkedOrder = batch.orderId.takeIf { it.isNotBlank() }?.let { ordersById[it] }
            if (linkedOrder?.orderStatus == OrderStatus.CANCELLED) return@forEach

            val resolvedName = batch.customerName.ifBlank { linkedOrder?.customerName.orEmpty() }
            val resolvedPhone = batch.customerPhone.ifBlank { linkedOrder?.customerPhone.orEmpty() }
            val key = CustomerIdentityUtils.normalizeKey(resolvedName, resolvedPhone)
            if (key.isNotBlank()) {
                batchesByCustomer.getOrPut(key) { mutableListOf() }.add(batch)
            }
        }

        val result = mutableMapOf<String, CustomerProductionDueSummary>()
        batchesByCustomer.forEach { (customerKey, group) ->
            if (group.size < 2) return@forEach
            val sorted = group.sortedWith(
                compareBy<ProductionBatch> { it.dateKey }
                    .thenBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                    .thenBy { it.id }
            )

            sorted.forEachIndexed { idx, current ->
                if (idx == 0) return@forEachIndexed
                val prevDueItems = mutableListOf<PreviousCustomerDueItem>()
                val prevItemRemByName = mutableMapOf<String, Double>()
                val prevItemPriceByName = mutableMapOf<String, Double>()

                for (j in 0 until idx) {
                    val prevBatch = sorted[j]
                    val prevDeliveries = resolveDeliveries(prevBatch)
                    val allDispatchesDelivered = prevDeliveries.isNotEmpty() &&
                        prevDeliveries.all { it.deliveryStatus == DeliveryStatus.DELIVERED }
                    val remProd = (prevBatch.targetQty - prevBatch.producedQty).coerceAtLeast(0.0)
                    val remDelivQty = if (prevBatch.deliveredQty > 0.0) {
                        (prevBatch.targetQty - prevBatch.deliveredQty).coerceAtLeast(0.0)
                    } else {
                        0.0
                    }
                    // Include previous order/batch whenever full delivery is not yet completed or production/dispatch remains
                    if (!allDispatchesDelivered || remProd > 0.0 || remDelivQty > 0.001) {
                        val linkedOrder = prevBatch.orderId.takeIf { it.isNotBlank() }?.let { ordersById[it] }
                        val codDue = linkedOrder?.dueAmount ?: prevBatch.codAmount
                        val deliveryLabel = when {
                            prevDeliveries.isEmpty() -> "Not Sent to Delivery"
                            prevDeliveries.size == 1 -> prevDeliveries.first().deliveryStatus.label
                            else -> {
                                val doneCount = prevDeliveries.count { it.deliveryStatus == DeliveryStatus.DELIVERED }
                                "${prevDeliveries.size} Dispatches ($doneCount Deliv)"
                            }
                        }
                        prevDueItems.add(
                            PreviousCustomerDueItem(
                                batchId = prevBatch.id,
                                orderId = prevBatch.orderId,
                                dateKey = prevBatch.dateKey,
                                productName = prevBatch.productName,
                                batchCode = prevBatch.batchCode,
                                targetQty = prevBatch.targetQty,
                                producedQty = prevBatch.producedQty,
                                remainingProductionQty = remProd,
                                unit = prevBatch.unit,
                                deliveryStatusLabel = deliveryLabel,
                                codDueAmount = codDue
                            )
                        )
                    }

                    // Track item-level remaining production due (for matching with new order items)
                    if (prevBatch.items.isNotEmpty()) {
                        prevBatch.items.forEach { pLine ->
                            val itemRem = (pLine.targetQty - pLine.producedQty).coerceAtLeast(0.0)
                            if (itemRem > 0.0) {
                                val itemKey = pLine.itemName.trim().lowercase()
                                if (itemKey.isNotEmpty()) {
                                    prevItemRemByName[itemKey] = (prevItemRemByName[itemKey] ?: 0.0) + itemRem
                                    val unitP = when {
                                        pLine.unitPrice > 0.0 -> pLine.unitPrice
                                        prevBatch.unitPrice > 0.0 -> prevBatch.unitPrice
                                        prevBatch.orderTotalAmount > 0.0 && prevBatch.targetQty > 0.0 ->
                                            prevBatch.orderTotalAmount / prevBatch.targetQty
                                        else -> 0.0
                                    }
                                    prevItemPriceByName[itemKey] = (prevItemPriceByName[itemKey] ?: 0.0) + (itemRem * unitP)
                                }
                            }
                        }
                    } else if (remProd > 0.0 && prevBatch.productName.isNotBlank()) {
                        val itemKey = prevBatch.productName.trim().lowercase()
                        prevItemRemByName[itemKey] = (prevItemRemByName[itemKey] ?: 0.0) + remProd
                        val unitP = when {
                            prevBatch.unitPrice > 0.0 -> prevBatch.unitPrice
                            prevBatch.orderTotalAmount > 0.0 && prevBatch.targetQty > 0.0 ->
                                prevBatch.orderTotalAmount / prevBatch.targetQty
                            prevBatch.codAmount > 0.0 && prevBatch.targetQty > 0.0 ->
                                (prevBatch.codAmount + prevBatch.orderPaidAmount) / prevBatch.targetQty
                            else -> 0.0
                        }
                        prevItemPriceByName[itemKey] = (prevItemPriceByName[itemKey] ?: 0.0) + (remProd * unitP)
                    }
                }

                val currentOrder = current.orderId.takeIf { it.isNotBlank() }?.let { ordersById[it] }
                val itemDueDetails = if (current.items.isNotEmpty()) {
                    current.items.map { line ->
                        val itemKey = line.itemName.trim().lowercase()
                        val prevQty = prevItemRemByName[itemKey] ?: 0.0
                        val unitP = if (line.unitPrice > 0.0) line.unitPrice else current.unitPrice
                        val prevPrice = (prevItemPriceByName[itemKey] ?: 0.0).let {
                            if (it > 0.0) it else prevQty * unitP
                        }
                        val newPrice = line.targetQty * unitP
                        ItemPreviousDueInfo(
                            itemName = line.itemName,
                            unit = line.unit,
                            unitPrice = unitP,
                            newOrderTargetQty = line.targetQty,
                            prevDueProdQty = prevQty,
                            totalTargetQty = line.targetQty + prevQty,
                            newOrderPrice = newPrice,
                            prevDuePrice = prevPrice,
                            totalCombinedPrice = newPrice + prevPrice
                        )
                    }
                } else {
                    val itemKey = current.productName.trim().lowercase()
                    val prevQty = prevItemRemByName[itemKey] ?: 0.0
                    val unitP = when {
                        current.unitPrice > 0.0 -> current.unitPrice
                        current.orderTotalAmount > 0.0 && current.targetQty > 0.0 ->
                            current.orderTotalAmount / current.targetQty
                        else -> 0.0
                    }
                    val prevPrice = (prevItemPriceByName[itemKey] ?: 0.0).let {
                        if (it > 0.0) it else prevQty * unitP
                    }
                    val newPrice = if (current.orderTotalAmount > 0.0) current.orderTotalAmount else current.targetQty * unitP
                    listOf(
                        ItemPreviousDueInfo(
                            itemName = current.productName,
                            unit = current.unit,
                            unitPrice = unitP,
                            newOrderTargetQty = current.targetQty,
                            prevDueProdQty = prevQty,
                            totalTargetQty = current.targetQty + prevQty,
                            newOrderPrice = newPrice,
                            prevDuePrice = prevPrice,
                            totalCombinedPrice = newPrice + prevPrice
                        )
                    )
                }

                val matchingItemPrevDueQty = itemDueDetails.sumOf { it.prevDueProdQty }
                val matchingItemPrevDuePrice = itemDueDetails.sumOf { it.prevDuePrice }
                val combinedTotalTargetQty = itemDueDetails.sumOf { it.totalTargetQty }
                val combinedTotalPrice = itemDueDetails.sumOf { it.totalCombinedPrice }

                if (prevDueItems.isNotEmpty() || matchingItemPrevDueQty > 0.0) {
                    val prevTarget = prevDueItems.sumOf { it.targetQty }
                    val prevProduced = prevDueItems.sumOf { it.producedQty }
                    val prevRemaining = prevDueItems.sumOf { it.remainingProductionQty }
                    val currentRemaining = (current.targetQty - current.producedQty).coerceAtLeast(0.0)
                    val currentCod = currentOrder?.dueAmount ?: current.codAmount
                    val displayName = current.customerName.ifBlank { currentOrder?.customerName.orEmpty() }

                    result[current.id] = CustomerProductionDueSummary(
                        customerKey = customerKey,
                        customerDisplayName = displayName,
                        totalCustomerBatches = sorted.size,
                        previousPendingCount = prevDueItems.size,
                        previousTargetQty = prevTarget,
                        previousProducedQty = prevProduced,
                        previousRemainingProductionQty = prevRemaining,
                        currentRemainingQty = currentRemaining,
                        combinedRemainingQty = prevRemaining + currentRemaining,
                        previousUndeliveredItems = prevDueItems,
                        totalPendingCodDue = prevDueItems.sumOf { it.codDueAmount } + currentCod,
                        matchingItemPrevDueQty = matchingItemPrevDueQty,
                        matchingItemPrevDuePrice = matchingItemPrevDuePrice,
                        combinedTotalTargetQty = combinedTotalTargetQty,
                        combinedTotalPrice = combinedTotalPrice,
                        itemDueDetails = itemDueDetails
                    )
                }
            }
        }
        return result
    }

    private fun mergeSavedCatalogItems(
        catalogItems: List<SavedItem>,
        allOrders: List<CustomerOrder>,
        allProds: List<ProductionBatch>,
        allDailyProds: List<DailyProductionLog> = emptyList()
    ): List<SavedItem> {
        val byKey = linkedMapOf<String, SavedItem>()
        allOrders.asReversed().forEach { order ->
            order.effectiveItems.forEach { line ->
                val cleanName = ItemCatalogUtils.normalizeItemName(line.itemName)
                if (cleanName.isNotEmpty()) {
                    val key = cleanName.lowercase()
                    val cleanSize = ItemCatalogUtils.normalizeItemSize(line.itemSize)
                    val cleanBrand = ItemCatalogUtils.normalizeBrandType(line.brandType)
                    val prevSize = byKey[key]?.defaultSize.orEmpty()
                    val prevBrand = byKey[key]?.defaultBrandType.orEmpty()
                    val prevCost = byKey[key]?.defaultCostPrice ?: 0.0
                    val lineCost = line.costPrice.coerceAtLeast(0.0)
                    val prevProfitPct = byKey[key]?.defaultProfitPercent ?: 0.0
                    val lineProfitPct = line.profitPercent.coerceIn(0.0, 100.0)
                    byKey[key] = SavedItem(
                        id = ItemCatalogUtils.catalogDocId(cleanName),
                        userId = currentUserId,
                        name = cleanName,
                        nameLower = key,
                        defaultSize = cleanSize.ifBlank { prevSize },
                        defaultBrandType = cleanBrand.ifBlank { prevBrand },
                        unit = line.unit.trim().ifBlank { "pcs" }.take(20),
                        unitPrice = line.unitPrice.coerceAtLeast(0.0),
                        defaultCostPrice = if (lineCost > 0.0) lineCost else prevCost,
                        defaultProfitPercent = if (lineProfitPct > 0.0) lineProfitPct else prevProfitPct
                    )
                }
            }
        }
        allProds.asReversed().forEach { batch ->
            if (batch.items.isNotEmpty()) {
                batch.items.forEach { line ->
                    val cleanName = ItemCatalogUtils.normalizeItemName(line.itemName)
                    if (cleanName.isNotEmpty()) {
                        val key = cleanName.lowercase()
                        byKey.putIfAbsent(
                            key,
                            SavedItem(
                                id = ItemCatalogUtils.catalogDocId(cleanName),
                                userId = currentUserId,
                                name = cleanName,
                                nameLower = key,
                                defaultSize = ItemCatalogUtils.normalizeItemSize(line.itemSize),
                                defaultBrandType = ItemCatalogUtils.normalizeBrandType(line.brandType),
                                unit = line.unit.trim().ifBlank { "pcs" }.take(20),
                                unitPrice = line.unitPrice.coerceAtLeast(0.0)
                            )
                        )
                    }
                }
            } else if (batch.productName.isNotBlank() && !batch.productName.contains("(+")) {
                val cleanName = ItemCatalogUtils.normalizeItemName(batch.productName)
                if (cleanName.isNotEmpty()) {
                    val key = cleanName.lowercase()
                    byKey.putIfAbsent(
                        key,
                        SavedItem(
                            id = ItemCatalogUtils.catalogDocId(cleanName),
                            userId = currentUserId,
                            name = cleanName,
                            nameLower = key,
                            defaultSize = "",
                            defaultBrandType = "",
                            unit = batch.unit.trim().ifBlank { "pcs" }.take(20),
                            unitPrice = batch.unitPrice.coerceAtLeast(0.0)
                        )
                    )
                }
            }
        }
        allDailyProds.asReversed().forEach { log ->
            val cleanName = ItemCatalogUtils.normalizeItemName(log.itemName)
            if (cleanName.isNotEmpty()) {
                val key = cleanName.lowercase()
                byKey.putIfAbsent(
                    key,
                    SavedItem(
                        id = ItemCatalogUtils.catalogDocId(cleanName),
                        userId = currentUserId,
                        name = cleanName,
                        nameLower = key,
                        defaultSize = ItemCatalogUtils.normalizeItemSize(log.itemSize),
                        defaultBrandType = ItemCatalogUtils.normalizeBrandType(log.brandType),
                        unit = log.unit.trim().ifBlank { "pcs" }.take(20),
                        unitPrice = 0.0
                    )
                )
            }
        }
        catalogItems.forEach { item ->
            val cleanName = ItemCatalogUtils.normalizeItemName(item.name)
            if (cleanName.isNotEmpty()) {
                val key = cleanName.lowercase()
                val fallbackSize = byKey[key]?.defaultSize.orEmpty()
                val fallbackBrand = byKey[key]?.defaultBrandType.orEmpty()
                val fallbackCost = byKey[key]?.defaultCostPrice ?: 0.0
                val fallbackProfitPct = byKey[key]?.defaultProfitPercent ?: 0.0
                byKey[key] = item.copy(
                    name = cleanName,
                    nameLower = key,
                    defaultSize = item.defaultSize.ifBlank { fallbackSize },
                    defaultBrandType = ItemCatalogUtils.normalizeBrandType(item.defaultBrandType).ifBlank { fallbackBrand },
                    defaultCostPrice = if (item.defaultCostPrice > 0.0) item.defaultCostPrice.coerceAtLeast(0.0) else fallbackCost,
                    defaultProfitPercent = if (item.defaultProfitPercent > 0.0) item.defaultProfitPercent.coerceIn(0.0, 100.0) else fallbackProfitPct
                )
            }
        }
        return byKey.values.sortedBy { it.name.lowercase() }
    }

    private fun mergeCustomerItemPresets(
        firestorePresets: List<CustomerItemPreset>,
        allOrders: List<CustomerOrder>
    ): List<CustomerItemPreset> {
        val byPair = linkedMapOf<String, CustomerItemPreset>()
        firestorePresets
            .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
            .forEach { preset ->
                val cleanCustomer = preset.customerName.trim().take(80)
                val cleanItem = ItemCatalogUtils.normalizeItemName(preset.itemName)
                val cKey = preset.customerKey.trim().lowercase().ifBlank {
                    CustomerIdentityUtils.normalizeKey(cleanCustomer, "")
                }
                if (cKey.isNotEmpty() && cleanItem.isNotEmpty()) {
                    val iLower = cleanItem.lowercase()
                    val pairKey = "$cKey||$iLower"
                    byPair.putIfAbsent(
                        pairKey,
                        preset.copy(
                            customerKey = cKey,
                            customerName = cleanCustomer,
                            itemName = cleanItem,
                            itemNameLower = iLower,
                            itemSize = ItemCatalogUtils.normalizeItemSize(preset.itemSize),
                            brandType = ItemCatalogUtils.normalizeBrandType(preset.brandType),
                            unit = preset.unit.trim().ifBlank { "pcs" }.take(20),
                            unitPrice = preset.unitPrice.coerceAtLeast(0.0),
                            costPrice = preset.costPrice.coerceAtLeast(0.0),
                            profitPercent = preset.profitPercent.coerceIn(0.0, 100.0)
                        )
                    )
                }
            }

        allOrders
            .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
            .forEach { order ->
                val cleanCustomer = order.customerName.trim().take(80)
                val cKey = CustomerIdentityUtils.normalizeKey(cleanCustomer, order.customerPhone)
                if (cleanCustomer.isNotEmpty() && cKey.isNotEmpty()) {
                    order.effectiveItems.forEach { line ->
                        val cleanItem = ItemCatalogUtils.normalizeItemName(line.itemName)
                        if (cleanItem.isNotEmpty()) {
                            val iLower = cleanItem.lowercase()
                            val pairKey = "$cKey||$iLower"
                            val lineCost = line.costPrice.coerceAtLeast(0.0)
                            val lineProfitPct = line.profitPercent.coerceIn(0.0, 100.0)
                            val existing = byPair[pairKey]
                            if (existing == null) {
                                byPair[pairKey] = CustomerItemPreset(
                                    id = CustomerIdentityUtils.customerItemPresetDocId(cKey, cleanItem),
                                    userId = currentUserId,
                                    customerKey = cKey,
                                    customerName = cleanCustomer,
                                    itemName = cleanItem,
                                    itemNameLower = iLower,
                                    itemSize = ItemCatalogUtils.normalizeItemSize(line.itemSize),
                                    brandType = ItemCatalogUtils.normalizeBrandType(line.brandType),
                                    unit = line.unit.trim().ifBlank { "pcs" }.take(20),
                                    unitPrice = line.unitPrice.coerceAtLeast(0.0),
                                    costPrice = lineCost,
                                    profitPercent = lineProfitPct,
                                    createdAt = order.createdAt,
                                    updatedAt = order.updatedAt
                                )
                            } else {
                                val updatedCost = if (existing.costPrice <= 0.0 && lineCost > 0.0) lineCost else existing.costPrice
                                val updatedPct = if (existing.profitPercent <= 0.0 && lineProfitPct > 0.0) lineProfitPct else existing.profitPercent
                                if (updatedCost != existing.costPrice || updatedPct != existing.profitPercent) {
                                    byPair[pairKey] = existing.copy(
                                        costPrice = updatedCost,
                                        profitPercent = updatedPct
                                    )
                                }
                            }
                        }
                    }
                }
            }
        return byPair.values.toList()
    }

    // --- Device & Google Drive Backup / Restore ---

    fun initializeBackupState(context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            val manager = DeviceBackupManager(context)
            val backups = manager.listDeviceBackups()
            _backupUiState.update {
                it.copy(
                    autoDeviceBackupEnabled = manager.isAutoBackupEnabled(),
                    lastDeviceBackupEpochMs = manager.getLastDeviceBackupEpochMs(),
                    lastDriveBackupEpochMs = manager.getLastDriveBackupEpochMs(),
                    isDriveConnected = manager.isDriveConnected(),
                    deviceBackups = backups
                )
            }
        }
    }

    fun computeBackupDigest(dashboard: DailyOpsDashboardUi): String {
        val raw = buildString {
            append(dashboard.allOrders.size).append('|')
            append(dashboard.allOrders.sumOf { it.totalAmount }).append('|')
            append(dashboard.allOrders.sumOf { it.paidAmount }).append('|')
            append(dashboard.allProductions.size).append('|')
            append(dashboard.allProductions.sumOf { it.producedQty }).append('|')
            append(dashboard.allDeliveries.size).append('|')
            append(dashboard.allDeliveries.sumOf { it.effectiveDeliveryAmount }).append('|')
            append(dashboard.allDeliveries.sumOf { it.effectivePaidAmount }).append('|')
            append(dashboard.allDailyProductions.size).append('|')
            append(dashboard.allDailyProductions.sumOf { it.producedQty }).append('|')
            append(dashboard.allExpenses.size).append('|')
            append(dashboard.allExpenses.sumOf { it.amount }).append('|')
            append(dashboard.allRawMaterialEntries.size).append('|')
            append(dashboard.allRawMaterialEntries.sumOf { it.quantity }).append('|')
            append(dashboard.allQcRecords.size).append('|')
            append(dashboard.allCustomers.size).append('|')
            append(dashboard.savedItems.size).append('|')
            append(dashboard.allRegularPrices.size).append('|')
            append(dashboard.customerItemPresets.size).append('|')
            append(dashboard.profitSettings.defaultSellProfitPercent)
        }
        val bytes = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun runAutoDeviceBackupIfChanged(context: Context, digest: String) {
        if (digest.isBlank()) return
        viewModelScope.launch {
            val manager = DeviceBackupManager(context)
            if (!manager.isAutoBackupEnabled()) return@launch
            if (manager.getLastAutoSnapshotHash() == digest) return@launch
            if (_backupUiState.value.isWorking) return@launch

            val exportResult = repository.exportFullBackupSnapshot(currentUserId)
            exportResult.onSuccess { snapshot ->
                if (snapshot.totalDocumentsCount == 0) return@onSuccess
                val summary = withContext(Dispatchers.IO) {
                    manager.saveBackupToDevice(
                        snapshot = snapshot,
                        isAuto = true,
                        snapshotHash = digest
                    )
                }
                val list = withContext(Dispatchers.IO) { manager.listDeviceBackups() }
                _backupUiState.update {
                    it.copy(
                        lastDeviceBackupEpochMs = summary.createdAtEpochMs,
                        deviceBackups = list
                    )
                }
            }
        }
    }

    fun setAutoDeviceBackupEnabled(context: Context, enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            DeviceBackupManager(context).setAutoBackupEnabled(enabled)
            _backupUiState.update {
                it.copy(
                    autoDeviceBackupEnabled = enabled,
                    statusMessage = if (enabled) {
                        "Automatic device backup enabled."
                    } else {
                        "Automatic device backup paused."
                    },
                    errorMessage = null
                )
            }
        }
    }

    fun backupNowToDevice(context: Context) {
        viewModelScope.launch {
            _backupUiState.update { it.copy(isWorking = true, errorMessage = null, statusMessage = null) }
            val exportResult = repository.exportFullBackupSnapshot(currentUserId)
            exportResult.onSuccess { snapshot ->
                runCatching {
                    withContext(Dispatchers.IO) {
                        val manager = DeviceBackupManager(context)
                        val summary = manager.saveBackupToDevice(snapshot = snapshot, isAuto = false)
                        val list = manager.listDeviceBackups()
                        summary to list
                    }
                }.onSuccess { (summary, list) ->
                    val msg = "Saved ${summary.totalDocsCount} record(s) to ${summary.sourceLabel}."
                    _backupUiState.update {
                        it.copy(
                            isWorking = false,
                            lastDeviceBackupEpochMs = summary.createdAtEpochMs,
                            deviceBackups = list,
                            statusMessage = msg,
                            errorMessage = null
                        )
                    }
                    _messages.tryEmit(msg)
                }.onFailure { err ->
                    val msg = err.localizedMessage ?: "Failed to save device backup."
                    _backupUiState.update { it.copy(isWorking = false, errorMessage = msg) }
                    _messages.tryEmit(msg)
                }
            }.onFailure { err ->
                val msg = formatSaveError(err, "Failed to read data for backup.")
                _backupUiState.update { it.copy(isWorking = false, errorMessage = msg) }
                _messages.tryEmit(msg)
            }
        }
    }

    fun exportBackupToSafUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            _backupUiState.update { it.copy(isWorking = true, errorMessage = null, statusMessage = null) }
            val exportResult = repository.exportFullBackupSnapshot(currentUserId)
            exportResult.onSuccess { snapshot ->
                runCatching {
                    withContext(Dispatchers.IO) {
                        val manager = DeviceBackupManager(context)
                        val bytes = manager.exportToSafUri(uri, snapshot)
                        val list = manager.listDeviceBackups()
                        bytes to list
                    }
                }.onSuccess { (bytes, list) ->
                    val kb = ((bytes + 1023L) / 1024L).coerceAtLeast(1L)
                    val msg = "Exported ${snapshot.totalDocumentsCount} record(s) ($kb KB) to selected folder."
                    _backupUiState.update {
                        it.copy(
                            isWorking = false,
                            lastDeviceBackupEpochMs = snapshot.createdAtEpochMs,
                            deviceBackups = list,
                            statusMessage = msg,
                            errorMessage = null
                        )
                    }
                    _messages.tryEmit(msg)
                }.onFailure { err ->
                    val msg = err.localizedMessage ?: "Failed to export backup file."
                    _backupUiState.update { it.copy(isWorking = false, errorMessage = msg) }
                    _messages.tryEmit(msg)
                }
            }.onFailure { err ->
                val msg = formatSaveError(err, "Failed to prepare backup export.")
                _backupUiState.update { it.copy(isWorking = false, errorMessage = msg) }
                _messages.tryEmit(msg)
            }
        }
    }

    fun importBackupFromSafUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            _backupUiState.update { it.copy(isWorking = true, errorMessage = null, statusMessage = null) }
            runCatching {
                withContext(Dispatchers.IO) {
                    DeviceBackupManager(context).importFromSafUri(uri)
                }
            }.onSuccess { snapshot ->
                val restoreRes = repository.restoreFullBackupSnapshot(currentUserId, snapshot)
                restoreRes.onSuccess { count ->
                    val msg = "Restored $count record(s) from backup file."
                    _backupUiState.update {
                        it.copy(isWorking = false, statusMessage = msg, errorMessage = null)
                    }
                    _messages.tryEmit(msg)
                }.onFailure { err ->
                    val msg = formatSaveError(err, "Failed to restore backup file.")
                    _backupUiState.update { it.copy(isWorking = false, errorMessage = msg) }
                    _messages.tryEmit(msg)
                }
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "Could not read selected backup file."
                _backupUiState.update { it.copy(isWorking = false, errorMessage = msg) }
                _messages.tryEmit(msg)
            }
        }
    }

    fun restoreDeviceBackup(context: Context, fileName: String) {
        viewModelScope.launch {
            _backupUiState.update { it.copy(isWorking = true, errorMessage = null, statusMessage = null) }
            runCatching {
                withContext(Dispatchers.IO) {
                    DeviceBackupManager(context).readDeviceBackup(fileName)
                }
            }.onSuccess { snapshot ->
                val restoreRes = repository.restoreFullBackupSnapshot(currentUserId, snapshot)
                restoreRes.onSuccess { count ->
                    val msg = "Restored $count record(s) from $fileName."
                    _backupUiState.update {
                        it.copy(isWorking = false, statusMessage = msg, errorMessage = null)
                    }
                    _messages.tryEmit(msg)
                }.onFailure { err ->
                    val msg = formatSaveError(err, "Failed to restore device backup.")
                    _backupUiState.update { it.copy(isWorking = false, errorMessage = msg) }
                    _messages.tryEmit(msg)
                }
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "Could not load device backup."
                _backupUiState.update { it.copy(isWorking = false, errorMessage = msg) }
                _messages.tryEmit(msg)
            }
        }
    }

    fun deleteDeviceBackup(context: Context, fileName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val manager = DeviceBackupManager(context)
            manager.deleteDeviceBackup(fileName)
            val list = manager.listDeviceBackups()
            _backupUiState.update {
                it.copy(
                    deviceBackups = list,
                    statusMessage = "Removed device snapshot $fileName.",
                    errorMessage = null
                )
            }
        }
    }

    fun backupNowToGoogleDrive(context: Context, accessToken: String) {
        viewModelScope.launch {
            _backupUiState.update { it.copy(isWorking = true, errorMessage = null, statusMessage = null) }
            val exportResult = repository.exportFullBackupSnapshot(currentUserId)
            exportResult.onSuccess { snapshot ->
                runCatching {
                    val uploaded = GoogleDriveBackupManager.uploadBackup(accessToken, snapshot)
                    val driveList = GoogleDriveBackupManager.listBackups(accessToken)
                    val manager = DeviceBackupManager(context)
                    withContext(Dispatchers.IO) {
                        manager.setDriveConnected(true)
                        manager.recordDriveBackupEpochMs(uploaded.createdAtEpochMs)
                    }
                    uploaded to driveList
                }.onSuccess { (uploaded, driveList) ->
                    val msg = "Uploaded ${uploaded.totalDocsCount} record(s) to Google Drive (${uploaded.fileName})."
                    _backupUiState.update {
                        it.copy(
                            isWorking = false,
                            isDriveConnected = true,
                            lastDriveBackupEpochMs = uploaded.createdAtEpochMs,
                            driveBackups = driveList,
                            statusMessage = msg,
                            errorMessage = null
                        )
                    }
                    _messages.tryEmit(msg)
                }.onFailure { err ->
                    val msg = err.localizedMessage ?: "Google Drive upload failed."
                    _backupUiState.update { it.copy(isWorking = false, errorMessage = msg) }
                    _messages.tryEmit(msg)
                }
            }.onFailure { err ->
                val msg = formatSaveError(err, "Failed to read data for Google Drive backup.")
                _backupUiState.update { it.copy(isWorking = false, errorMessage = msg) }
                _messages.tryEmit(msg)
            }
        }
    }

    fun refreshDriveBackups(context: Context, accessToken: String) {
        viewModelScope.launch {
            _backupUiState.update { it.copy(isWorking = true, errorMessage = null, statusMessage = null) }
            runCatching {
                val driveList = GoogleDriveBackupManager.listBackups(accessToken)
                withContext(Dispatchers.IO) {
                    DeviceBackupManager(context).setDriveConnected(true)
                }
                driveList
            }.onSuccess { driveList ->
                val latestMs = driveList.maxOfOrNull { it.createdAtEpochMs }
                    ?: _backupUiState.value.lastDriveBackupEpochMs
                _backupUiState.update {
                    it.copy(
                        isWorking = false,
                        isDriveConnected = true,
                        lastDriveBackupEpochMs = latestMs,
                        driveBackups = driveList,
                        statusMessage = "Found ${driveList.size} backup(s) in Google Drive.",
                        errorMessage = null
                    )
                }
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "Failed to load Google Drive backups."
                _backupUiState.update { it.copy(isWorking = false, errorMessage = msg) }
                _messages.tryEmit(msg)
            }
        }
    }

    fun restoreDriveBackup(
        context: Context,
        accessToken: String,
        fileId: String,
        fileName: String
    ) {
        viewModelScope.launch {
            _backupUiState.update { it.copy(isWorking = true, errorMessage = null, statusMessage = null) }
            runCatching {
                val snapshot = GoogleDriveBackupManager.downloadBackup(accessToken, fileId)
                withContext(Dispatchers.IO) {
                    DeviceBackupManager(context).setDriveConnected(true)
                }
                snapshot
            }.onSuccess { snapshot ->
                val restoreRes = repository.restoreFullBackupSnapshot(currentUserId, snapshot)
                restoreRes.onSuccess { count ->
                    val msg = "Restored $count record(s) from Google Drive ($fileName)."
                    _backupUiState.update {
                        it.copy(
                            isWorking = false,
                            isDriveConnected = true,
                            statusMessage = msg,
                            errorMessage = null
                        )
                    }
                    _messages.tryEmit(msg)
                }.onFailure { err ->
                    val msg = formatSaveError(err, "Failed to restore Google Drive backup.")
                    _backupUiState.update { it.copy(isWorking = false, errorMessage = msg) }
                    _messages.tryEmit(msg)
                }
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "Google Drive download failed."
                _backupUiState.update { it.copy(isWorking = false, errorMessage = msg) }
                _messages.tryEmit(msg)
            }
        }
    }

    fun setBackupError(message: String) {
        _backupUiState.update { it.copy(isWorking = false, errorMessage = message) }
    }

    private companion object {
        const val TAG = "DailyOpsVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
