package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.CustomerOrder
import com.example.data.model.DailySummary
import com.example.data.model.DateKeyUtils
import com.example.data.model.DeliveryRecord
import com.example.data.model.DeliveryStatus
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentStatus
import com.example.data.model.ProductionBatch
import com.example.data.model.ProductionStatus
import com.example.data.repository.DailyOpsRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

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
    val summary: DailySummary = DailySummary()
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

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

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

    val dashboardState: StateFlow<UiState<DailyOpsDashboardUi>> = combine(
        ordersState,
        productionsState,
        deliveriesState,
        combine(_selectedDateKey, _showAllDates, _searchQuery) { date, allDates, query ->
            Triple(date, allDates, query)
        }
    ) { ordersUi, prodUi, delivUi, filterTriple ->
        val (dateKey, allDates, rawQuery) = filterTriple
        val query = rawQuery.trim().lowercase()

        val firstError = (ordersUi as? UiState.Error)?.message
            ?: (prodUi as? UiState.Error)?.message
            ?: (delivUi as? UiState.Error)?.message

        if (firstError != null) {
            UiState.Error(firstError)
        } else if (ordersUi is UiState.Loading && prodUi is UiState.Loading && delivUi is UiState.Loading) {
            UiState.Loading
        } else {
            val allOrders = (ordersUi as? UiState.Success)?.data.orEmpty()
            val allProds = (prodUi as? UiState.Success)?.data.orEmpty()
            val allDelivs = (delivUi as? UiState.Success)?.data.orEmpty()

            val dateOrders = if (allDates) allOrders else allOrders.filter { it.dateKey == dateKey }
            val dateProds = if (allDates) allProds else allProds.filter { it.dateKey == dateKey }
            val dateDelivs = if (allDates) allDelivs else allDelivs.filter { it.dateKey == dateKey }

            val filteredOrders = if (query.isEmpty()) dateOrders else dateOrders.filter {
                it.customerName.lowercase().contains(query) ||
                    it.itemName.lowercase().contains(query) ||
                    it.customerPhone.lowercase().contains(query) ||
                    it.deliveryAddress.lowercase().contains(query)
            }
            val filteredProds = if (query.isEmpty()) dateProds else dateProds.filter {
                it.productName.lowercase().contains(query) ||
                    it.batchCode.lowercase().contains(query) ||
                    it.supervisor.lowercase().contains(query) ||
                    it.shiftOrLine.lowercase().contains(query)
            }
            val filteredDelivs = if (query.isEmpty()) dateDelivs else dateDelivs.filter {
                it.customerName.lowercase().contains(query) ||
                    it.itemsSummary.lowercase().contains(query) ||
                    it.driverName.lowercase().contains(query) ||
                    it.deliveryAddress.lowercase().contains(query) ||
                    it.customerPhone.lowercase().contains(query)
            }

            val nonCancelledOrders = dateOrders.filter { it.orderStatus != OrderStatus.CANCELLED }
            val summary = DailySummary(
                totalOrders = dateOrders.size,
                activeOrders = dateOrders.count {
                    it.orderStatus == OrderStatus.PENDING || it.orderStatus == OrderStatus.IN_PRODUCTION
                },
                readyOrders = dateOrders.count { it.orderStatus == OrderStatus.READY },
                totalOrderValue = nonCancelledOrders.sumOf { it.totalAmount },
                paidOrdersCount = nonCancelledOrders.count { it.paymentState == PaymentStatus.PAID },
                totalBatches = dateProds.size,
                completedBatches = dateProds.count { it.productionStatus == ProductionStatus.COMPLETED },
                totalTargetQty = dateProds.sumOf { it.targetQty },
                totalProducedQty = dateProds.sumOf { it.producedQty },
                totalDeliveries = dateDelivs.size,
                outForDeliveryCount = dateDelivs.count { it.deliveryStatus == DeliveryStatus.OUT_FOR_DELIVERY },
                deliveredCount = dateDelivs.count { it.deliveryStatus == DeliveryStatus.DELIVERED },
                pendingCodAmount = dateDelivs
                    .filter { it.deliveryStatus == DeliveryStatus.PENDING || it.deliveryStatus == DeliveryStatus.OUT_FOR_DELIVERY }
                    .sumOf { it.codAmount }
            )

            UiState.Success(
                DailyOpsDashboardUi(
                    selectedDateKey = dateKey,
                    showAllDates = allDates,
                    searchQuery = rawQuery,
                    orders = filteredOrders,
                    productions = filteredProds,
                    deliveries = filteredDelivs,
                    summary = summary
                )
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading
    )

    fun selectDate(dateKey: String) {
        _selectedDateKey.value = dateKey
        _showAllDates.value = false
    }

    fun shiftDate(deltaDays: Int) {
        _showAllDates.value = false
        _selectedDateKey.value = DateKeyUtils.shiftDays(_selectedDateKey.value, deltaDays)
    }

    fun toggleShowAllDates() {
        _showAllDates.value = !_showAllDates.value
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun saveOrder(
        existingOrder: CustomerOrder?,
        dateKey: String,
        customerName: String,
        customerPhone: String,
        itemName: String,
        quantity: Double,
        unit: String,
        unitPrice: Double,
        totalAmount: Double,
        deliveryAddress: String,
        notes: String,
        status: OrderStatus,
        paymentStatus: PaymentStatus,
        onSaved: () -> Unit
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.saveOrder(
                userId = currentUserId,
                existingOrderId = existingOrder?.id?.takeIf { it.isNotBlank() },
                existingStatus = existingOrder?.orderStatus,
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
                paymentStatus = paymentStatus
            )
            _isSaving.value = false
            result.onSuccess {
                _messages.tryEmit(if (existingOrder == null) "Order added" else "Order updated")
                onSaved()
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Failed to save order")
            }
        }
    }

    fun updateOrderStatus(order: CustomerOrder, newStatus: OrderStatus, newPayment: PaymentStatus) {
        viewModelScope.launch {
            val result = repository.updateOrderStatus(currentUserId, order.id, newStatus, newPayment)
            result.onSuccess {
                _messages.tryEmit("Order marked ${newStatus.label}")
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Could not update order")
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

    fun saveProduction(
        existingBatch: ProductionBatch?,
        dateKey: String,
        productName: String,
        batchCode: String,
        targetQty: Double,
        producedQty: Double,
        unit: String,
        shiftOrLine: String,
        supervisor: String,
        rawMaterialNotes: String,
        status: ProductionStatus,
        onSaved: () -> Unit
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.saveProduction(
                userId = currentUserId,
                existingBatchId = existingBatch?.id?.takeIf { it.isNotBlank() },
                dateKey = dateKey,
                productName = productName,
                batchCode = batchCode,
                targetQty = targetQty,
                producedQty = producedQty,
                unit = unit,
                shiftOrLine = shiftOrLine,
                supervisor = supervisor,
                rawMaterialNotes = rawMaterialNotes,
                status = status
            )
            _isSaving.value = false
            result.onSuccess {
                _messages.tryEmit(if (existingBatch == null) "Production batch added" else "Production batch updated")
                onSaved()
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Failed to save production batch")
            }
        }
    }

    fun stepProductionQty(batch: ProductionBatch, delta: Double) {
        viewModelScope.launch {
            val updatedQty = (batch.producedQty + delta).coerceIn(0.0, 1_000_000.0)
            val autoStatus = when {
                updatedQty >= batch.targetQty -> ProductionStatus.COMPLETED
                updatedQty > 0.0 -> ProductionStatus.IN_PROGRESS
                else -> ProductionStatus.PLANNED
            }
            val result = repository.updateProductionProgress(currentUserId, batch.id, updatedQty, autoStatus)
            result.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Failed to update batch")
            }
        }
    }

    fun updateProductionStatus(batch: ProductionBatch, status: ProductionStatus) {
        viewModelScope.launch {
            val targetReachedQty = if (status == ProductionStatus.COMPLETED && batch.producedQty < batch.targetQty) {
                batch.targetQty
            } else {
                batch.producedQty
            }
            val result = repository.updateProductionProgress(currentUserId, batch.id, targetReachedQty, status)
            result.onSuccess {
                _messages.tryEmit("Batch marked ${status.label}")
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Failed to update batch")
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

    fun saveDelivery(
        existingDelivery: DeliveryRecord?,
        dateKey: String,
        orderId: String,
        customerName: String,
        customerPhone: String,
        deliveryAddress: String,
        itemsSummary: String,
        driverName: String,
        vehicleNote: String,
        codAmount: Double,
        deliveryFee: Double,
        notes: String,
        status: DeliveryStatus,
        onSaved: () -> Unit
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.saveDelivery(
                userId = currentUserId,
                existingDeliveryId = existingDelivery?.id?.takeIf { it.isNotBlank() },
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
                status = status
            )
            _isSaving.value = false
            result.onSuccess {
                _messages.tryEmit(if (existingDelivery == null) "Delivery scheduled" else "Delivery updated")
                onSaved()
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Failed to save delivery")
            }
        }
    }

    fun updateDeliveryStatus(delivery: DeliveryRecord, status: DeliveryStatus) {
        viewModelScope.launch {
            val result = repository.updateDeliveryStatus(currentUserId, delivery.id, status, delivery.notes)
            result.onSuccess {
                _messages.tryEmit("Delivery marked ${status.label}")
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Failed to update delivery")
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

    private companion object {
        const val TAG = "DailyOpsVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
