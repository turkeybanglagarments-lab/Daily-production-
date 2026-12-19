package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.CustomerOrder
import com.example.data.model.DeliveryRecord
import com.example.data.model.DeliveryStatus
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentStatus
import com.example.data.model.ProductionBatch
import com.example.data.model.ProductionStatus
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class DailyOpsRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun requireMatchingUser(userId: String): String {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed; refusing cross-user operation." }
        return uid
    }

    private fun validateDateKey(dateKey: String) {
        require(Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$").matches(dateKey)) {
            "Date must be in YYYY-MM-DD format."
        }
    }

    // --- Real-Time Observation Streams ---

    fun observeOrders(userId: String): Flow<List<CustomerOrder>> = flow {
        val uid = requireMatchingUser(userId)
        val path = "users/$uid/orders"
        emitAll(
            db.collection("users").document(uid).collection("orders")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CustomerOrder::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeProductions(userId: String): Flow<List<ProductionBatch>> = flow {
        val uid = requireMatchingUser(userId)
        val path = "users/$uid/productions"
        emitAll(
            db.collection("users").document(uid).collection("productions")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ProductionBatch::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeDeliveries(userId: String): Flow<List<DeliveryRecord>> = flow {
        val uid = requireMatchingUser(userId)
        val path = "users/$uid/deliveries"
        emitAll(
            db.collection("users").document(uid).collection("deliveries")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        DeliveryRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    // --- Customer Orders CRUD ---

    suspend fun saveOrder(
        userId: String,
        existingOrderId: String?,
        existingStatus: OrderStatus?,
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
        paymentStatus: PaymentStatus
    ): Result<Unit> {
        var docPath = "users/$userId/orders"
        return try {
            val uid = requireMatchingUser(userId)
            validateDateKey(dateKey)
            val cleanCustomer = customerName.trim().take(80)
            val cleanPhone = customerPhone.trim().take(30)
            val cleanItem = itemName.trim().take(100)
            val cleanUnit = unit.trim().ifBlank { "pcs" }.take(20)
            val cleanAddress = deliveryAddress.trim().take(200)
            val cleanNotes = notes.trim().take(300)

            require(cleanCustomer.isNotEmpty()) { "Customer name is required." }
            require(cleanItem.isNotEmpty()) { "Item name is required." }
            require(quantity > 0.0 && quantity <= 1_000_000.0) { "Quantity must be greater than 0." }
            require(unitPrice >= 0.0 && unitPrice <= 10_000_000.0) { "Unit price is out of range." }
            require(totalAmount >= 0.0 && totalAmount <= 100_000_000.0) { "Total amount is out of range." }

            val ordersCol = db.collection("users").document(uid).collection("orders")
            if (existingOrderId.isNullOrBlank()) {
                val docRef = ordersCol.document()
                docPath = docRef.path
                val payload = mapOf(
                    "userId" to uid,
                    "dateKey" to dateKey,
                    "customerName" to cleanCustomer,
                    "customerPhone" to cleanPhone,
                    "itemName" to cleanItem,
                    "quantity" to quantity,
                    "unit" to cleanUnit,
                    "unitPrice" to unitPrice,
                    "totalAmount" to totalAmount,
                    "deliveryAddress" to cleanAddress,
                    "notes" to cleanNotes,
                    "status" to status.name,
                    "paymentStatus" to paymentStatus.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                require(existingStatus != OrderStatus.CANCELLED) {
                    "Cancelled orders cannot be modified."
                }
                val docRef = ordersCol.document(existingOrderId)
                docPath = docRef.path
                val updatePayload = if (existingStatus == OrderStatus.DELIVERED) {
                    mapOf(
                        "paymentStatus" to paymentStatus.name,
                        "notes" to cleanNotes,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                } else {
                    mapOf(
                        "dateKey" to dateKey,
                        "customerName" to cleanCustomer,
                        "customerPhone" to cleanPhone,
                        "itemName" to cleanItem,
                        "quantity" to quantity,
                        "unit" to cleanUnit,
                        "unitPrice" to unitPrice,
                        "totalAmount" to totalAmount,
                        "deliveryAddress" to cleanAddress,
                        "notes" to cleanNotes,
                        "status" to status.name,
                        "paymentStatus" to paymentStatus.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                }
                docRef.update(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (existingOrderId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE,
                docPath
            )
            Result.failure(e)
        }
    }

    suspend fun updateOrderStatus(
        userId: String,
        orderId: String,
        status: OrderStatus,
        paymentStatus: PaymentStatus
    ): Result<Unit> {
        var docPath = "users/$userId/orders/$orderId"
        return try {
            val uid = requireMatchingUser(userId)
            require(orderId.isNotBlank()) { "Order ID is required." }
            val docRef = db.collection("users").document(uid).collection("orders").document(orderId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "status" to status.name,
                    "paymentStatus" to paymentStatus.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteOrder(userId: String, orderId: String): Result<Unit> {
        var docPath = "users/$userId/orders/$orderId"
        return try {
            val uid = requireMatchingUser(userId)
            require(orderId.isNotBlank()) { "Order ID is required." }
            val docRef = db.collection("users").document(uid).collection("orders").document(orderId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Production Batches CRUD ---

    suspend fun saveProduction(
        userId: String,
        existingBatchId: String?,
        dateKey: String,
        productName: String,
        batchCode: String,
        targetQty: Double,
        producedQty: Double,
        unit: String,
        shiftOrLine: String,
        supervisor: String,
        rawMaterialNotes: String,
        status: ProductionStatus
    ): Result<Unit> {
        var docPath = "users/$userId/productions"
        return try {
            val uid = requireMatchingUser(userId)
            validateDateKey(dateKey)
            val cleanProduct = productName.trim().take(100)
            val cleanBatch = batchCode.trim().take(40)
            val cleanUnit = unit.trim().ifBlank { "pcs" }.take(20)
            val cleanShift = shiftOrLine.trim().take(60)
            val cleanSupervisor = supervisor.trim().take(60)
            val cleanNotes = rawMaterialNotes.trim().take(300)

            require(cleanProduct.isNotEmpty()) { "Product name is required." }
            require(targetQty > 0.0 && targetQty <= 1_000_000.0) { "Target quantity must be greater than 0." }
            require(producedQty >= 0.0 && producedQty <= 1_000_000.0) { "Produced quantity must be 0 or more." }

            val col = db.collection("users").document(uid).collection("productions")
            if (existingBatchId.isNullOrBlank()) {
                val docRef = col.document()
                docPath = docRef.path
                val payload = mapOf(
                    "userId" to uid,
                    "dateKey" to dateKey,
                    "productName" to cleanProduct,
                    "batchCode" to cleanBatch,
                    "targetQty" to targetQty,
                    "producedQty" to producedQty,
                    "unit" to cleanUnit,
                    "shiftOrLine" to cleanShift,
                    "supervisor" to cleanSupervisor,
                    "rawMaterialNotes" to cleanNotes,
                    "status" to status.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                val docRef = col.document(existingBatchId)
                docPath = docRef.path
                docRef.update(
                    mapOf(
                        "dateKey" to dateKey,
                        "productName" to cleanProduct,
                        "batchCode" to cleanBatch,
                        "targetQty" to targetQty,
                        "producedQty" to producedQty,
                        "unit" to cleanUnit,
                        "shiftOrLine" to cleanShift,
                        "supervisor" to cleanSupervisor,
                        "rawMaterialNotes" to cleanNotes,
                        "status" to status.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (existingBatchId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE,
                docPath
            )
            Result.failure(e)
        }
    }

    suspend fun updateProductionProgress(
        userId: String,
        productionId: String,
        producedQty: Double,
        status: ProductionStatus
    ): Result<Unit> {
        var docPath = "users/$userId/productions/$productionId"
        return try {
            val uid = requireMatchingUser(userId)
            require(productionId.isNotBlank()) { "Production ID is required." }
            require(producedQty >= 0.0 && producedQty <= 1_000_000.0) { "Produced quantity must be 0 or more." }
            val docRef = db.collection("users").document(uid).collection("productions").document(productionId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "producedQty" to producedQty,
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteProduction(userId: String, productionId: String): Result<Unit> {
        var docPath = "users/$userId/productions/$productionId"
        return try {
            val uid = requireMatchingUser(userId)
            require(productionId.isNotBlank()) { "Production ID is required." }
            val docRef = db.collection("users").document(uid).collection("productions").document(productionId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Delivery Records CRUD ---

    suspend fun saveDelivery(
        userId: String,
        existingDeliveryId: String?,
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
        status: DeliveryStatus
    ): Result<Unit> {
        var docPath = "users/$userId/deliveries"
        return try {
            val uid = requireMatchingUser(userId)
            validateDateKey(dateKey)
            val cleanOrderId = orderId.trim().take(128)
            val cleanCustomer = customerName.trim().take(80)
            val cleanPhone = customerPhone.trim().take(30)
            val cleanAddress = deliveryAddress.trim().take(200)
            val cleanItems = itemsSummary.trim().take(200)
            val cleanDriver = driverName.trim().take(60)
            val cleanVehicle = vehicleNote.trim().take(60)
            val cleanNotes = notes.trim().take(300)

            require(cleanCustomer.isNotEmpty()) { "Recipient name is required." }
            require(cleanAddress.isNotEmpty()) { "Delivery address is required." }
            require(cleanItems.isNotEmpty()) { "Items summary is required." }
            require(codAmount >= 0.0 && codAmount <= 100_000_000.0) { "COD amount is out of range." }
            require(deliveryFee >= 0.0 && deliveryFee <= 1_000_000.0) { "Delivery fee is out of range." }

            val col = db.collection("users").document(uid).collection("deliveries")
            if (existingDeliveryId.isNullOrBlank()) {
                val docRef = col.document()
                docPath = docRef.path
                val payload = mapOf(
                    "userId" to uid,
                    "dateKey" to dateKey,
                    "orderId" to cleanOrderId,
                    "customerName" to cleanCustomer,
                    "customerPhone" to cleanPhone,
                    "deliveryAddress" to cleanAddress,
                    "itemsSummary" to cleanItems,
                    "driverName" to cleanDriver,
                    "vehicleNote" to cleanVehicle,
                    "codAmount" to codAmount,
                    "deliveryFee" to deliveryFee,
                    "notes" to cleanNotes,
                    "status" to status.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                val docRef = col.document(existingDeliveryId)
                docPath = docRef.path
                docRef.update(
                    mapOf(
                        "dateKey" to dateKey,
                        "orderId" to cleanOrderId,
                        "customerName" to cleanCustomer,
                        "customerPhone" to cleanPhone,
                        "deliveryAddress" to cleanAddress,
                        "itemsSummary" to cleanItems,
                        "driverName" to cleanDriver,
                        "vehicleNote" to cleanVehicle,
                        "codAmount" to codAmount,
                        "deliveryFee" to deliveryFee,
                        "notes" to cleanNotes,
                        "status" to status.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (existingDeliveryId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE,
                docPath
            )
            Result.failure(e)
        }
    }

    suspend fun updateDeliveryStatus(
        userId: String,
        deliveryId: String,
        status: DeliveryStatus,
        notes: String
    ): Result<Unit> {
        var docPath = "users/$userId/deliveries/$deliveryId"
        return try {
            val uid = requireMatchingUser(userId)
            require(deliveryId.isNotBlank()) { "Delivery ID is required." }
            val docRef = db.collection("users").document(uid).collection("deliveries").document(deliveryId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "status" to status.name,
                    "notes" to notes.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteDelivery(userId: String, deliveryId: String): Result<Unit> {
        var docPath = "users/$userId/deliveries/$deliveryId"
        return try {
            val uid = requireMatchingUser(userId)
            require(deliveryId.isNotBlank()) { "Delivery ID is required." }
            val docRef = db.collection("users").document(uid).collection("deliveries").document(deliveryId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
