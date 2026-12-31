package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.backup.BackupDocRecord
import com.example.data.backup.BackupSchema
import com.example.data.backup.BackupSnapshotCodec
import com.example.data.backup.DailyOpsBackupSnapshot
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.CustomerIdentityUtils
import com.example.data.model.CustomerItemPreset
import com.example.data.model.CustomerOrder
import com.example.data.model.CustomerProfile
import com.example.data.model.DailyExpense
import com.example.data.model.DailyProductionBatchItemInput
import com.example.data.model.DailyProductionConsumption
import com.example.data.model.DailyProductionLog
import com.example.data.model.DailyProductionPoolCalculator
import com.example.data.model.DateKeyUtils
import com.example.data.model.Dec2026MaterialDeduction
import com.example.data.model.Dec2026ProductionRawMaterialSync
import com.example.data.model.ExpenseCategory
import com.example.data.model.DeliveryLineItem
import com.example.data.model.DeliveryMedia
import com.example.data.model.DeliveryPaymentTerm
import com.example.data.model.DeliveryRecord
import com.example.data.model.DeliveryStatus
import com.example.data.model.ExcessProductionCarryoverCalculator
import com.example.data.model.ExcessProductionEntry
import com.example.data.model.ItemCatalogUtils
import com.example.data.model.OrderLineItem
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentChannels
import com.example.data.model.PaymentEntry
import com.example.data.model.PaymentStatus
import com.example.data.model.MultiCustomerProductionGroupInput
import com.example.data.model.ProductionBatch
import com.example.data.model.ProductionLineItem
import com.example.data.model.ProductionQcLineInput
import com.example.data.model.ProductionQcSyncHelper
import com.example.data.model.ProductionRunEntry
import com.example.data.model.ProductionStatus
import com.example.data.model.ProfitSettings
import com.example.data.model.QcBatchItemInput
import com.example.data.model.QcRecord
import com.example.data.model.RawMaterialBalanceSummary
import com.example.data.model.RawMaterialClassificationHelper
import com.example.data.model.RawMaterialEntry
import com.example.data.model.RawMaterialEntryType
import com.example.data.model.RawMaterialLedgerCalculator
import com.example.data.model.RawMaterialLinkSpec
import com.example.data.model.RawMaterialNature
import com.example.data.model.RawMaterialSourceType
import com.example.data.model.RawMaterialUnitConverter
import com.example.data.model.RegularPriceItem
import com.example.data.model.SavedItem
import com.google.android.gms.tasks.Task
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.QuerySnapshot
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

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

    private fun validateDateKey(rawDateKey: String): String {
        val normalized = DateKeyUtils.normalizeDateKey(rawDateKey)
        require(normalized != null && Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$").matches(normalized)) {
            "Date must be in YYYY-MM-DD format."
        }
        return normalized
    }

    private fun validateOptionalDateKey(rawDateKey: String, fieldName: String): String {
        if (rawDateKey.isBlank()) return ""
        val normalized = DateKeyUtils.normalizeDateKey(rawDateKey)
        require(normalized != null && Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$").matches(normalized)) {
            "$fieldName must be in YYYY-MM-DD format."
        }
        return normalized
    }

    /**
     * Awaits server acknowledgment up to [serverTimeoutMs].
     * Firestore writes immediately into the local cache; if the network is offline or stalled,
     * returns `false` (queued for sync) instead of blocking the UI spinner forever, while keeping
     * a failure listener attached so any delayed server rejection (e.g. PERMISSION_DENIED rollback)
     * is surfaced to the user instead of silently disappearing.
     */
    private suspend fun Task<Void>.awaitWrite(
        operation: OperationType,
        path: String,
        onDelayedFailure: ((Throwable) -> Unit)? = null,
        serverTimeoutMs: Long = 10_000L
    ): Boolean {
        var settledInWait = false
        addOnFailureListener { err ->
            if (!settledInWait) {
                handleFirestoreError(err, operation, path)
                onDelayedFailure?.invoke(err)
            }
        }
        val synced = withTimeoutOrNull(serverTimeoutMs) {
            await()
            settledInWait = true
            true
        }
        if (synced == null) {
            return false
        }
        settledInWait = true
        return true
    }

    private suspend fun getDocumentSafe(docRef: DocumentReference): DocumentSnapshot? {
        return withTimeoutOrNull(4_000L) {
            try {
                docRef.get().await()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
        } ?: try {
            docRef.get(Source.CACHE).await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun getQuerySafe(query: Query): QuerySnapshot? {
        return withTimeoutOrNull(4_000L) {
            try {
                query.get().await()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
        } ?: try {
            query.get(Source.CACHE).await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    // --- Real-Time Observation Streams ---

    fun observeSavedItems(userId: String): Flow<List<SavedItem>> = flow {
        val uid = requireMatchingUser(userId)
        val path = "users/$uid/items"
        emitAll(
            db.collection("users").document(uid).collection("items")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SavedItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.name.lowercase() }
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

    fun observeCustomerItemPresets(userId: String): Flow<List<CustomerItemPreset>> = flow {
        val uid = requireMatchingUser(userId)
        val path = "users/$uid/customerItemPrices"
        emitAll(
            db.collection("users").document(uid).collection("customerItemPrices")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CustomerItemPreset::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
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

    fun observeRegularPrices(userId: String): Flow<List<RegularPriceItem>> = flow {
        val uid = requireMatchingUser(userId)
        val path = "users/$uid/regularPrices"
        emitAll(
            db.collection("users").document(uid).collection("regularPrices")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        RegularPriceItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareBy<RegularPriceItem> { it.brandType }
                            .thenBy { it.itemName.lowercase() }
                            .thenBy { it.itemSize.lowercase() }
                            .thenBy { it.itemColor.lowercase() }
                    )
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

    fun observeCustomers(userId: String): Flow<List<CustomerProfile>> = flow {
        val uid = requireMatchingUser(userId)
        val path = "users/$uid/customers"
        emitAll(
            db.collection("users").document(uid).collection("customers")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CustomerProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.name.lowercase() }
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

    fun observeDailyProductions(userId: String): Flow<List<DailyProductionLog>> = flow {
        val uid = requireMatchingUser(userId)
        val path = "users/$uid/dailyProductions"
        emitAll(
            db.collection("users").document(uid).collection("dailyProductions")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        DailyProductionLog::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareByDescending<DailyProductionLog> { it.dateKey }
                            .thenByDescending { it.createdAt?.seconds ?: 0L }
                    )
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

    fun observeExpenses(userId: String): Flow<List<DailyExpense>> = flow {
        val uid = requireMatchingUser(userId)
        val path = "users/$uid/expenses"
        emitAll(
            db.collection("users").document(uid).collection("expenses")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        DailyExpense::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareByDescending<DailyExpense> { it.dateKey }
                            .thenByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                            .thenByDescending { it.amount }
                    )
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

    fun observeRawMaterialEntries(userId: String): Flow<List<RawMaterialEntry>> = flow {
        val uid = requireMatchingUser(userId)
        val path = "users/$uid/rawMaterialEntries"
        emitAll(
            db.collection("users").document(uid).collection("rawMaterialEntries")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        RawMaterialEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareByDescending<RawMaterialEntry> { it.dateKey }
                            .thenByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                    )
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

    fun observeQcRecords(userId: String): Flow<List<QcRecord>> = flow {
        val uid = requireMatchingUser(userId)
        val path = "users/$uid/qcRecords"
        emitAll(
            db.collection("users").document(uid).collection("qcRecords")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        QcRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareByDescending<QcRecord> { it.dateKey }
                            .thenByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                    )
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

    fun observeProfitSettings(userId: String): Flow<ProfitSettings> = flow {
        val uid = requireMatchingUser(userId)
        val docRef = db.collection("users").document(uid).collection("settings").document("profitConfig")
        val path = docRef.path
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            ProfitSettings::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: ProfitSettings(userId = uid)
                    } else {
                        ProfitSettings(userId = uid)
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    // --- Profit Settings & Daily Operating Expenses CRUD ---

    suspend fun saveExpense(
        userId: String,
        existingExpenseId: String?,
        dateKey: String,
        category: String,
        title: String,
        amount: Double,
        paymentMethod: String,
        notes: String,
        chequeNumber: String = "",
        chequePersonName: String = "",
        onDelayedFailure: ((Throwable) -> Unit)? = null
    ): Result<Boolean> {
        var docPath = "users/$userId/expenses"
        return try {
            val uid = requireMatchingUser(userId)
            val normalizedDateKey = validateDateKey(dateKey)
            val cleanCategory = ExpenseCategory.fromRaw(category).label.take(40)
            val cleanTitle = title.trim().replace(Regex("\\s+"), " ").take(100)
            require(cleanTitle.isNotEmpty()) { "Expense title is required." }
            require(amount.isFinite() && amount > 0.0 && amount <= 100_000_000.0) {
                "Expense amount must be greater than 0."
            }
            val cleanMethod = paymentMethod.trim().ifBlank { "Cash" }.take(40)
            val isCheque = PaymentChannels.isChequeMethod(cleanMethod)
            val cleanChequeNumber = if (isCheque) chequeNumber.trim().take(60) else ""
            val cleanChequePerson = if (isCheque) chequePersonName.trim().take(80) else ""
            val cleanNotes = notes.trim().take(300)

            val col = db.collection("users").document(uid).collection("expenses")
            val synced = if (existingExpenseId.isNullOrBlank()) {
                val docRef = col.document()
                docPath = docRef.path
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "dateKey" to normalizedDateKey,
                        "category" to cleanCategory,
                        "title" to cleanTitle,
                        "amount" to amount,
                        "paymentMethod" to cleanMethod,
                        "chequeNumber" to cleanChequeNumber,
                        "chequePersonName" to cleanChequePerson,
                        "notes" to cleanNotes,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).awaitWrite(OperationType.CREATE, docPath, onDelayedFailure)
            } else {
                val docRef = col.document(existingExpenseId)
                docPath = docRef.path
                docRef.update(
                    mapOf(
                        "dateKey" to normalizedDateKey,
                        "category" to cleanCategory,
                        "title" to cleanTitle,
                        "amount" to amount,
                        "paymentMethod" to cleanMethod,
                        "chequeNumber" to cleanChequeNumber,
                        "chequePersonName" to cleanChequePerson,
                        "notes" to cleanNotes,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).awaitWrite(OperationType.UPDATE, docPath, onDelayedFailure)
            }
            Result.success(synced)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (existingExpenseId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE,
                docPath
            )
            Result.failure(e)
        }
    }

    suspend fun deleteExpense(userId: String, expenseId: String): Result<Unit> {
        var docPath = "users/$userId/expenses/$expenseId"
        return try {
            val uid = requireMatchingUser(userId)
            require(expenseId.isNotBlank()) { "Expense ID is required." }
            val docRef = db.collection("users").document(uid).collection("expenses").document(expenseId)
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

    suspend fun saveProfitSettings(
        userId: String,
        defaultSellProfitPercent: Double,
        onDelayedFailure: ((Throwable) -> Unit)? = null
    ): Result<Boolean> {
        var docPath = "users/$userId/settings/profitConfig"
        return try {
            val uid = requireMatchingUser(userId)
            require(defaultSellProfitPercent.isFinite() && defaultSellProfitPercent in 0.0..100.0) {
                "Sell profit percentage must be between 0% and 100%."
            }
            val docRef = db.collection("users").document(uid).collection("settings").document("profitConfig")
            docPath = docRef.path
            val existingDoc = getDocumentSafe(docRef)
            val synced = if (existingDoc != null && existingDoc.exists()) {
                docRef.update(
                    mapOf(
                        "defaultSellProfitPercent" to defaultSellProfitPercent,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).awaitWrite(OperationType.UPDATE, docPath, onDelayedFailure)
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "defaultSellProfitPercent" to defaultSellProfitPercent,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).awaitWrite(OperationType.CREATE, docPath, onDelayedFailure)
            }
            Result.success(synced)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    // --- Saved Customers CRUD ---

    suspend fun saveCustomer(
        userId: String,
        existingCustomerId: String?,
        name: String,
        businessType: String,
        phone: String,
        address: String,
        notes: String,
        defaultProfitPercent: Double = 0.0,
        onDelayedFailure: ((Throwable) -> Unit)? = null
    ): Result<String> {
        var docPath = "users/$userId/customers"
        return try {
            val uid = requireMatchingUser(userId)
            val cleanName = name.trim().take(80)
            val cleanBusinessType = businessType.trim().take(60)
            val cleanPhone = phone.trim().take(30)
            val cleanAddress = address.trim().take(200)
            val cleanNotes = notes.trim().take(300)
            require(defaultProfitPercent.isFinite() && defaultProfitPercent in 0.0..100.0) {
                "Customer profit percentage must be between 0% and 100%."
            }

            require(cleanName.isNotEmpty()) { "Customer name is required." }

            val col = db.collection("users").document(uid).collection("customers")
            if (existingCustomerId.isNullOrBlank()) {
                val docRef = col.document()
                docPath = docRef.path
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "name" to cleanName,
                        "businessType" to cleanBusinessType,
                        "phone" to cleanPhone,
                        "address" to cleanAddress,
                        "notes" to cleanNotes,
                        "defaultProfitPercent" to defaultProfitPercent,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).awaitWrite(OperationType.CREATE, docPath, onDelayedFailure)
                Result.success(docRef.id)
            } else {
                val docRef = col.document(existingCustomerId)
                docPath = docRef.path
                docRef.update(
                    mapOf(
                        "name" to cleanName,
                        "businessType" to cleanBusinessType,
                        "phone" to cleanPhone,
                        "address" to cleanAddress,
                        "notes" to cleanNotes,
                        "defaultProfitPercent" to defaultProfitPercent,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).awaitWrite(OperationType.UPDATE, docPath, onDelayedFailure)
                Result.success(existingCustomerId)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (existingCustomerId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE,
                docPath
            )
            Result.failure(e)
        }
    }

    suspend fun deleteCustomer(userId: String, customerId: String): Result<Unit> {
        var docPath = "users/$userId/customers/$customerId"
        return try {
            val uid = requireMatchingUser(userId)
            require(customerId.isNotBlank()) { "Customer ID is required." }
            val docRef = db.collection("users").document(uid).collection("customers").document(customerId)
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

    // --- Permanent Saved Items Catalog & Per-Customer Size/Price Presets ---

    private data class CatalogItemDraft(
        val name: String,
        val defaultSize: String,
        val defaultBrandType: String,
        val unit: String,
        val unitPrice: Double,
        val defaultCostPrice: Double = 0.0,
        val defaultProfitPercent: Double = 0.0,
        val rawMaterialLinks: List<RawMaterialLinkSpec>? = null
    )

    private fun rawMaterialLinksToMaps(links: List<RawMaterialLinkSpec>): List<Map<String, Any>> =
        Dec2026ProductionRawMaterialSync.sanitizeLinks(links)
            .map { it.toFirestoreMap(computedDeductedQty = 0.0, entryId = "") }

    private suspend fun upsertSavedItemsInBatch(
        uid: String,
        userDoc: DocumentReference,
        batch: com.google.firebase.firestore.WriteBatch,
        entries: List<CatalogItemDraft>
    ) {
        val deduped = linkedMapOf<String, CatalogItemDraft>()
        entries.forEach { entry ->
            val cleanName = ItemCatalogUtils.normalizeItemName(entry.name)
            if (cleanName.isNotEmpty()) {
                val cleanSize = ItemCatalogUtils.normalizeItemSize(entry.defaultSize)
                val cleanBrandType = ItemCatalogUtils.normalizeBrandType(entry.defaultBrandType)
                val cleanUnit = entry.unit.trim().ifBlank { "pcs" }.take(20)
                val cleanPrice = entry.unitPrice.takeIf { it.isFinite() }?.coerceIn(0.0, 10_000_000.0) ?: 0.0
                val cleanCost = entry.defaultCostPrice.takeIf { it.isFinite() }?.coerceIn(0.0, 10_000_000.0) ?: 0.0
                val cleanProfitPct = entry.defaultProfitPercent.takeIf { it.isFinite() }?.coerceIn(0.0, 100.0) ?: 0.0
                val docId = ItemCatalogUtils.catalogDocId(cleanName)
                val prev = deduped[docId]
                val prevCost = prev?.defaultCostPrice ?: 0.0
                val prevProfitPct = prev?.defaultProfitPercent ?: 0.0
                val resolvedLinks = when {
                    entry.rawMaterialLinks != null && entry.rawMaterialLinks.isNotEmpty() ->
                        Dec2026ProductionRawMaterialSync.sanitizeLinks(entry.rawMaterialLinks)
                    entry.rawMaterialLinks != null && entry.rawMaterialLinks.isEmpty() && prev?.rawMaterialLinks == null ->
                        emptyList()
                    else -> prev?.rawMaterialLinks ?: entry.rawMaterialLinks
                }
                deduped[docId] = CatalogItemDraft(
                    name = cleanName,
                    defaultSize = cleanSize,
                    defaultBrandType = cleanBrandType,
                    unit = cleanUnit,
                    unitPrice = cleanPrice,
                    defaultCostPrice = if (cleanCost > 0.0) cleanCost else prevCost,
                    defaultProfitPercent = if (cleanProfitPct > 0.0) cleanProfitPct else prevProfitPct,
                    rawMaterialLinks = resolvedLinks
                )
            }
        }
        val itemsCol = userDoc.collection("items")
        deduped.entries.take(50).forEach { (docId, itemDraft) ->
            val itemRef = itemsCol.document(docId)
            val existingDoc = getDocumentSafe(itemRef)
            if (existingDoc != null && existingDoc.exists()) {
                val updateFields = mutableMapOf<String, Any>(
                    "name" to itemDraft.name,
                    "nameLower" to itemDraft.name.lowercase(),
                    "unit" to itemDraft.unit,
                    "unitPrice" to itemDraft.unitPrice,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (itemDraft.defaultSize.isNotEmpty()) {
                    updateFields["defaultSize"] = itemDraft.defaultSize
                }
                if (itemDraft.defaultBrandType.isNotEmpty()) {
                    updateFields["defaultBrandType"] = itemDraft.defaultBrandType
                }
                if (itemDraft.defaultCostPrice > 0.0) {
                    updateFields["defaultCostPrice"] = itemDraft.defaultCostPrice
                }
                if (itemDraft.defaultProfitPercent > 0.0) {
                    updateFields["defaultProfitPercent"] = itemDraft.defaultProfitPercent
                }
                if (itemDraft.rawMaterialLinks != null && itemDraft.rawMaterialLinks.isNotEmpty()) {
                    updateFields["rawMaterialLinks"] = rawMaterialLinksToMaps(itemDraft.rawMaterialLinks)
                }
                batch.update(itemRef, updateFields)
            } else {
                val createFields = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "name" to itemDraft.name,
                    "nameLower" to itemDraft.name.lowercase(),
                    "defaultSize" to itemDraft.defaultSize,
                    "defaultBrandType" to itemDraft.defaultBrandType,
                    "unit" to itemDraft.unit,
                    "unitPrice" to itemDraft.unitPrice,
                    "defaultCostPrice" to itemDraft.defaultCostPrice,
                    "defaultProfitPercent" to itemDraft.defaultProfitPercent,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!itemDraft.rawMaterialLinks.isNullOrEmpty()) {
                    createFields["rawMaterialLinks"] = rawMaterialLinksToMaps(itemDraft.rawMaterialLinks)
                }
                batch.set(itemRef, createFields)
            }
        }
    }

    private suspend fun upsertCustomerItemPresetsInBatch(
        uid: String,
        userDoc: DocumentReference,
        batch: com.google.firebase.firestore.WriteBatch,
        customerName: String,
        customerPhone: String,
        items: List<OrderLineItem>
    ) {
        val cleanCustomerName = customerName.trim().take(80)
        val customerKey = CustomerIdentityUtils.normalizeKey(cleanCustomerName, customerPhone)
        if (cleanCustomerName.isEmpty() || customerKey.isEmpty()) return

        val deduped = linkedMapOf<String, OrderLineItem>()
        items.forEach { line ->
            val cleanItem = ItemCatalogUtils.normalizeItemName(line.itemName)
            if (cleanItem.isNotEmpty()) {
                val iLower = cleanItem.lowercase()
                val cleanCost = line.costPrice.takeIf { it.isFinite() }?.coerceIn(0.0, 10_000_000.0) ?: 0.0
                val cleanProfitPct = line.profitPercent.takeIf { it.isFinite() }?.coerceIn(0.0, 100.0) ?: 0.0
                val prevCost = deduped[iLower]?.costPrice ?: 0.0
                val prevProfitPct = deduped[iLower]?.profitPercent ?: 0.0
                deduped[iLower] = line.copy(
                    itemName = cleanItem,
                    itemSize = ItemCatalogUtils.normalizeItemSize(line.itemSize),
                    brandType = ItemCatalogUtils.normalizeBrandType(line.brandType),
                    unit = line.unit.trim().ifBlank { "pcs" }.take(20),
                    unitPrice = line.unitPrice.takeIf { it.isFinite() }?.coerceIn(0.0, 10_000_000.0) ?: 0.0,
                    costPrice = if (cleanCost > 0.0) cleanCost else prevCost,
                    profitPercent = if (cleanProfitPct > 0.0) cleanProfitPct else prevProfitPct
                )
            }
        }

        val presetsCol = userDoc.collection("customerItemPrices")
        deduped.values.take(50).forEach { line ->
            val docId = CustomerIdentityUtils.customerItemPresetDocId(customerKey, line.itemName)
            val docRef = presetsCol.document(docId)
            val existingDoc = getDocumentSafe(docRef)
            if (existingDoc != null && existingDoc.exists()) {
                val updateFields = mutableMapOf<String, Any>(
                    "customerKey" to customerKey,
                    "customerName" to cleanCustomerName,
                    "itemName" to line.itemName,
                    "itemNameLower" to line.itemName.lowercase(),
                    "itemSize" to line.itemSize,
                    "brandType" to line.brandType,
                    "unit" to line.unit,
                    "unitPrice" to line.unitPrice,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (line.costPrice > 0.0) {
                    updateFields["costPrice"] = line.costPrice
                }
                if (line.profitPercent > 0.0) {
                    updateFields["profitPercent"] = line.profitPercent
                }
                batch.update(docRef, updateFields)
            } else {
                batch.set(
                    docRef,
                    mapOf(
                        "userId" to uid,
                        "customerKey" to customerKey,
                        "customerName" to cleanCustomerName,
                        "itemName" to line.itemName,
                        "itemNameLower" to line.itemName.lowercase(),
                        "itemSize" to line.itemSize,
                        "brandType" to line.brandType,
                        "unit" to line.unit,
                        "unitPrice" to line.unitPrice,
                        "costPrice" to line.costPrice,
                        "profitPercent" to line.profitPercent,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
        }
    }

    suspend fun saveItemToCatalog(
        userId: String,
        name: String,
        defaultSize: String = "",
        defaultBrandType: String = "",
        unit: String,
        unitPrice: Double,
        defaultCostPrice: Double = 0.0,
        defaultProfitPercent: Double = 0.0,
        onDelayedFailure: ((Throwable) -> Unit)? = null
    ): Result<Boolean> {
        var docPath = "users/$userId/items"
        return try {
            val uid = requireMatchingUser(userId)
            val cleanName = ItemCatalogUtils.normalizeItemName(name)
            require(cleanName.isNotEmpty()) { "Item name is required." }
            val cleanSize = ItemCatalogUtils.normalizeItemSize(defaultSize)
            val cleanBrandType = ItemCatalogUtils.normalizeBrandType(defaultBrandType)
            val cleanUnit = unit.trim().ifBlank { "pcs" }.take(20)
            val cleanPrice = unitPrice.takeIf { it.isFinite() }?.coerceIn(0.0, 10_000_000.0) ?: 0.0
            val cleanCost = defaultCostPrice.takeIf { it.isFinite() }?.coerceIn(0.0, 10_000_000.0) ?: 0.0
            val cleanProfitPct = defaultProfitPercent.takeIf { it.isFinite() }?.coerceIn(0.0, 100.0) ?: 0.0
            val docId = ItemCatalogUtils.catalogDocId(cleanName)
            val docRef = db.collection("users").document(uid).collection("items").document(docId)
            docPath = docRef.path
            val existingDoc = getDocumentSafe(docRef)
            val synced = if (existingDoc != null && existingDoc.exists()) {
                val updateMap = mutableMapOf<String, Any>(
                    "name" to cleanName,
                    "nameLower" to cleanName.lowercase(),
                    "unit" to cleanUnit,
                    "unitPrice" to cleanPrice,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanSize.isNotEmpty()) {
                    updateMap["defaultSize"] = cleanSize
                }
                if (cleanBrandType.isNotEmpty()) {
                    updateMap["defaultBrandType"] = cleanBrandType
                }
                if (cleanCost > 0.0) {
                    updateMap["defaultCostPrice"] = cleanCost
                }
                if (cleanProfitPct > 0.0) {
                    updateMap["defaultProfitPercent"] = cleanProfitPct
                }
                docRef.update(updateMap).awaitWrite(OperationType.UPDATE, docPath, onDelayedFailure)
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "name" to cleanName,
                        "nameLower" to cleanName.lowercase(),
                        "defaultSize" to cleanSize,
                        "defaultBrandType" to cleanBrandType,
                        "unit" to cleanUnit,
                        "unitPrice" to cleanPrice,
                        "defaultCostPrice" to cleanCost,
                        "defaultProfitPercent" to cleanProfitPct,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).awaitWrite(OperationType.CREATE, docPath, onDelayedFailure)
            }
            Result.success(synced)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveCustomerItemPreset(
        userId: String,
        customerName: String,
        customerPhone: String,
        itemName: String,
        itemSize: String,
        brandType: String = "",
        unit: String,
        unitPrice: Double,
        costPrice: Double = 0.0,
        profitPercent: Double = 0.0,
        onDelayedFailure: ((Throwable) -> Unit)? = null
    ): Result<Boolean> {
        var docPath = "users/$userId/customerItemPrices"
        return try {
            val uid = requireMatchingUser(userId)
            val cleanCustomerName = customerName.trim().take(80)
            val cleanItemName = ItemCatalogUtils.normalizeItemName(itemName)
            val customerKey = CustomerIdentityUtils.normalizeKey(cleanCustomerName, customerPhone)
            require(cleanCustomerName.isNotEmpty() && customerKey.isNotEmpty()) {
                "Customer name is required to save customer item preset."
            }
            require(cleanItemName.isNotEmpty()) { "Item name is required." }

            val cleanSize = ItemCatalogUtils.normalizeItemSize(itemSize)
            val cleanBrandType = ItemCatalogUtils.normalizeBrandType(brandType)
            val cleanUnit = unit.trim().ifBlank { "pcs" }.take(20)
            val cleanPrice = unitPrice.takeIf { it.isFinite() }?.coerceIn(0.0, 10_000_000.0) ?: 0.0
            val cleanCost = costPrice.takeIf { it.isFinite() }?.coerceIn(0.0, 10_000_000.0) ?: 0.0
            val cleanProfitPct = profitPercent.takeIf { it.isFinite() }?.coerceIn(0.0, 100.0) ?: 0.0
            val docId = CustomerIdentityUtils.customerItemPresetDocId(customerKey, cleanItemName)
            val docRef = db.collection("users").document(uid).collection("customerItemPrices").document(docId)
            docPath = docRef.path
            val existingDoc = getDocumentSafe(docRef)
            val synced = if (existingDoc != null && existingDoc.exists()) {
                val updateMap = mutableMapOf<String, Any>(
                    "customerKey" to customerKey,
                    "customerName" to cleanCustomerName,
                    "itemName" to cleanItemName,
                    "itemNameLower" to cleanItemName.lowercase(),
                    "itemSize" to cleanSize,
                    "brandType" to cleanBrandType,
                    "unit" to cleanUnit,
                    "unitPrice" to cleanPrice,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanCost > 0.0) {
                    updateMap["costPrice"] = cleanCost
                }
                if (cleanProfitPct > 0.0) {
                    updateMap["profitPercent"] = cleanProfitPct
                }
                docRef.update(updateMap).awaitWrite(OperationType.UPDATE, docPath, onDelayedFailure)
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "customerKey" to customerKey,
                        "customerName" to cleanCustomerName,
                        "itemName" to cleanItemName,
                        "itemNameLower" to cleanItemName.lowercase(),
                        "itemSize" to cleanSize,
                        "brandType" to cleanBrandType,
                        "unit" to cleanUnit,
                        "unitPrice" to cleanPrice,
                        "costPrice" to cleanCost,
                        "profitPercent" to cleanProfitPct,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).awaitWrite(OperationType.CREATE, docPath, onDelayedFailure)
            }
            Result.success(synced)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveRegularPrice(
        userId: String,
        existingId: String?,
        brandType: String,
        itemName: String,
        itemSize: String,
        itemColor: String,
        unit: String,
        unitPrice: Double,
        costPrice: Double = 0.0,
        profitPercent: Double = 0.0,
        notes: String,
        onDelayedFailure: ((Throwable) -> Unit)? = null
    ): Result<Boolean> {
        var docPath = "users/$userId/regularPrices"
        return try {
            val uid = requireMatchingUser(userId)
            val cleanBrandType = ItemCatalogUtils.normalizeBrandType(brandType)
            require(cleanBrandType == ItemCatalogUtils.BRANDED || cleanBrandType == ItemCatalogUtils.NON_BRANDED) {
                "Please select Branded or Non Branded."
            }
            val cleanName = ItemCatalogUtils.normalizeItemName(itemName)
            require(cleanName.isNotEmpty()) { "Item name is required." }
            val cleanSize = ItemCatalogUtils.normalizeItemSize(itemSize)
            val cleanColor = ItemCatalogUtils.normalizeItemColor(itemColor)
            val cleanUnit = unit.trim().ifBlank { "pcs" }.take(20)
            require(unitPrice.isFinite() && unitPrice in 0.0..10_000_000.0) {
                "Unit price must be between 0 and 10,000,000."
            }
            require(costPrice.isFinite() && costPrice in 0.0..10_000_000.0) {
                "Cost price must be between 0 and 10,000,000."
            }
            require(profitPercent.isFinite() && profitPercent in 0.0..100.0) {
                "Profit percentage must be between 0% and 100%."
            }
            val cleanNotes = notes.trim().take(200)

            val colRef = db.collection("users").document(uid).collection("regularPrices")
            val isUpdate = !existingId.isNullOrBlank()
            val docRef = if (isUpdate) colRef.document(existingId!!) else colRef.document()
            docPath = docRef.path

            val synced = if (isUpdate) {
                docRef.update(
                    mapOf(
                        "brandType" to cleanBrandType,
                        "itemName" to cleanName,
                        "itemNameLower" to cleanName.lowercase(),
                        "itemSize" to cleanSize,
                        "itemColor" to cleanColor,
                        "unit" to cleanUnit,
                        "unitPrice" to unitPrice,
                        "costPrice" to costPrice,
                        "profitPercent" to profitPercent,
                        "notes" to cleanNotes,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).awaitWrite(OperationType.UPDATE, docPath, onDelayedFailure)
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "brandType" to cleanBrandType,
                        "itemName" to cleanName,
                        "itemNameLower" to cleanName.lowercase(),
                        "itemSize" to cleanSize,
                        "itemColor" to cleanColor,
                        "unit" to cleanUnit,
                        "unitPrice" to unitPrice,
                        "costPrice" to costPrice,
                        "profitPercent" to profitPercent,
                        "notes" to cleanNotes,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).awaitWrite(OperationType.CREATE, docPath, onDelayedFailure)
            }
            Result.success(synced)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveRegularPricesBatch(
        userId: String,
        entries: List<com.example.data.model.RegularPriceDraftEntry>,
        onDelayedFailure: ((Throwable) -> Unit)? = null
    ): Result<Boolean> {
        var docPath = "users/$userId/regularPrices"
        return try {
            val uid = requireMatchingUser(userId)
            require(entries.isNotEmpty()) { "Add at least one regular price item." }
            require(entries.size <= 50) { "You can add up to 50 items at once." }

            val colRef = db.collection("users").document(uid).collection("regularPrices")
            docPath = colRef.path
            val batch = db.batch()

            entries.forEachIndexed { index, entry ->
                val rowLabel = "Item #${index + 1}"
                val cleanBrandType = ItemCatalogUtils.normalizeBrandType(entry.brandType)
                require(cleanBrandType == ItemCatalogUtils.BRANDED || cleanBrandType == ItemCatalogUtils.NON_BRANDED) {
                    "$rowLabel: Please select Branded or Non Branded."
                }
                val cleanName = ItemCatalogUtils.normalizeItemName(entry.itemName)
                require(cleanName.isNotEmpty()) { "$rowLabel: Item name is required." }
                val cleanSize = ItemCatalogUtils.normalizeItemSize(entry.itemSize)
                val cleanColor = ItemCatalogUtils.normalizeItemColor(entry.itemColor)
                val cleanUnit = entry.unit.trim().ifBlank { "pcs" }.take(20)
                require(entry.unitPrice.isFinite() && entry.unitPrice in 0.0..10_000_000.0) {
                    "$rowLabel: Unit price must be between 0 and 10,000,000."
                }
                require(entry.costPrice.isFinite() && entry.costPrice in 0.0..10_000_000.0) {
                    "$rowLabel: Cost price must be between 0 and 10,000,000."
                }
                require(entry.profitPercent.isFinite() && entry.profitPercent in 0.0..100.0) {
                    "$rowLabel: Profit percentage must be between 0% and 100%."
                }
                val cleanNotes = entry.notes.trim().take(200)

                val docRef = colRef.document()
                batch.set(
                    docRef,
                    mapOf(
                        "userId" to uid,
                        "brandType" to cleanBrandType,
                        "itemName" to cleanName,
                        "itemNameLower" to cleanName.lowercase(),
                        "itemSize" to cleanSize,
                        "itemColor" to cleanColor,
                        "unit" to cleanUnit,
                        "unitPrice" to entry.unitPrice,
                        "costPrice" to entry.costPrice,
                        "profitPercent" to entry.profitPercent,
                        "notes" to cleanNotes,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            val synced = batch.commit().awaitWrite(OperationType.CREATE, docPath, onDelayedFailure)
            Result.success(synced)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteRegularPrice(
        userId: String,
        priceId: String
    ): Result<Unit> {
        var docPath = "users/$userId/regularPrices/$priceId"
        return try {
            val uid = requireMatchingUser(userId)
            val docRef = db.collection("users").document(uid).collection("regularPrices").document(priceId)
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

    // --- Customer Orders CRUD (Auto-Creates Production Entry on New Order) ---

    suspend fun saveOrder(
        userId: String,
        existingOrderId: String?,
        existingStatus: OrderStatus?,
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
        estimatedDeliveryDate: String = "",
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
        onDelayedFailure: ((Throwable) -> Unit)? = null
    ): Result<Boolean> {
        var docPath = "users/$userId/orders"
        return try {
            val uid = requireMatchingUser(userId)
            val normalizedDateKey = validateDateKey(dateKey)
            val cleanWithinDays = deliveryWithinDays.coerceIn(0, 3650)
            val normalizedEstDeliveryDate = validateOptionalDateKey(estimatedDeliveryDate, "Estimate delivery date")
                .let { parsedEst ->
                    if (parsedEst.isBlank() && cleanWithinDays > 0) {
                        DateKeyUtils.shiftDays(normalizedDateKey, cleanWithinDays)
                    } else {
                        parsedEst
                    }
                }
            val cleanCustomer = customerName.trim().take(80)
            val cleanPhone = customerPhone.trim().take(30)
            val cleanAddress = deliveryAddress.trim().take(200)
            val cleanNotes = notes.trim().take(300)
            val cleanPaymentMethod = paymentMethod.trim().ifBlank { "Cash" }.take(60)
            val cleanCollector = collectedBy.trim().take(80)
            val isChequeOrder = paymentStatus != PaymentStatus.UNPAID && PaymentChannels.isChequeMethod(cleanPaymentMethod)
            val cleanChequeNumber = if (isChequeOrder) chequeNumber.trim().take(60) else ""
            val cleanChequePerson = if (isChequeOrder) chequePersonName.trim().take(80) else ""

            require(cleanCustomer.isNotEmpty()) { "Customer name is required." }
            require(items.isNotEmpty() && items.size <= 50) { "Order must contain 1 to 50 items." }

            val sanitizedItems = items.map { line ->
                val itemTitle = line.itemName.trim().take(100)
                require(itemTitle.isNotEmpty()) { "Every item must have a name." }
                require(line.quantity > 0.0 && line.quantity <= 1_000_000.0) { "Item quantity must be greater than 0." }
                require(line.unitPrice.isFinite() && line.unitPrice >= 0.0 && line.unitPrice <= 10_000_000.0) { "Unit price is out of range." }
                require(line.costPrice.isFinite() && line.costPrice >= 0.0 && line.costPrice <= 10_000_000.0) { "Cost price is out of range." }
                require(line.profitPercent.isFinite() && line.profitPercent in 0.0..100.0) { "Item profit % must be between 0% and 100%." }
                val cleanSize = ItemCatalogUtils.normalizeItemSize(line.itemSize)
                val cleanBrandType = ItemCatalogUtils.normalizeBrandType(line.brandType)
                val cleanUnit = line.unit.trim().ifBlank { "pcs" }.take(20)
                val effectivePrice = if (line.gift) 0.0 else line.unitPrice
                val effectiveLinePct = if (line.gift) 0.0 else line.profitPercent.coerceIn(0.0, 100.0)
                val computedLineTotal = if (line.gift) 0.0 else (line.quantity * effectivePrice).coerceAtLeast(0.0)
                OrderLineItem(
                    itemName = itemTitle,
                    itemSize = cleanSize,
                    brandType = cleanBrandType,
                    quantity = line.quantity,
                    unit = cleanUnit,
                    unitPrice = effectivePrice,
                    lineTotal = computedLineTotal,
                    costPrice = line.costPrice.coerceIn(0.0, 10_000_000.0),
                    profitPercent = effectiveLinePct,
                    gift = line.gift,
                    rawMaterialLinks = Dec2026ProductionRawMaterialSync.sanitizeLinks(line.rawMaterialLinks)
                )
            }

            val totalQty = sanitizedItems.sumOf { it.quantity }.coerceIn(0.01, 1_000_000.0)
            val primaryItem = sanitizedItems.first()
            val summaryTitle = if (sanitizedItems.size == 1) {
                primaryItem.itemName.take(100)
            } else {
                val suffix = " (+${sanitizedItems.size - 1} more)"
                "${primaryItem.itemName.take((100 - suffix.length).coerceAtLeast(10))}$suffix"
            }

            val computedSubtotal = sanitizedItems.sumOf { it.lineTotal }.coerceIn(0.0, 100_000_000.0)
            val cleanSubtotal = subtotalAmount.takeIf { it.isFinite() && it >= 0.0 }
                ?.coerceIn(0.0, 100_000_000.0) ?: computedSubtotal
            val computedTotalCost = sanitizedItems.sumOf { it.costTotal }.coerceIn(0.0, 100_000_000.0)
            val cleanTotalCost = totalCostAmount.takeIf { it.isFinite() && it >= 0.0 }
                ?.coerceIn(0.0, 100_000_000.0) ?: computedTotalCost
            require(profitPercent.isFinite() && profitPercent in 0.0..100.0) { "Order profit (%) must be between 0 and 100." }
            require(vatPercent.isFinite() && vatPercent in 0.0..100.0) { "VAT (%) must be between 0 and 100." }
            require(taxPercent.isFinite() && taxPercent in 0.0..100.0) { "Tax (%) must be between 0 and 100." }
            require(vatAmount.isFinite() && vatAmount in 0.0..100_000_000.0) { "VAT amount is out of range." }
            require(taxAmount.isFinite() && taxAmount in 0.0..100_000_000.0) { "Tax amount is out of range." }
            require(totalAmount.isFinite() && totalAmount >= 0.0 && totalAmount <= 100_000_000.0) { "Total amount is out of range." }
            val resolvedPaid = when (paymentStatus) {
                PaymentStatus.PAID -> totalAmount
                PaymentStatus.UNPAID -> 0.0
                PaymentStatus.PARTIAL -> paidAmount.coerceIn(0.0, totalAmount)
            }
            val dueAmount = (totalAmount - resolvedPaid).coerceAtLeast(0.0)

            val itemMapList = sanitizedItems.map { line ->
                buildMap<String, Any> {
                    put("itemName", line.itemName)
                    put("itemSize", line.itemSize)
                    put("brandType", line.brandType)
                    put("quantity", line.quantity)
                    put("unit", line.unit)
                    put("unitPrice", line.unitPrice)
                    put("costPrice", line.costPrice)
                    put("profitPercent", line.profitPercent)
                    put("lineTotal", line.lineTotal)
                    put("gift", line.gift)
                    if (line.rawMaterialLinks.isNotEmpty()) {
                        put("rawMaterialLinks", rawMaterialLinksToMaps(line.rawMaterialLinks))
                    }
                }
            }

            val userDoc = db.collection("users").document(uid)
            val ordersCol = userDoc.collection("orders")

            if (existingOrderId.isNullOrBlank()) {
                val batch = db.batch()
                var resolvedCustomerId = customerId.trim().take(128)
                if (saveCustomerToDirectory && resolvedCustomerId.isBlank()) {
                    val custRef = userDoc.collection("customers").document()
                    resolvedCustomerId = custRef.id
                    batch.set(
                        custRef,
                        mapOf(
                            "userId" to uid,
                            "name" to cleanCustomer,
                            "businessType" to "",
                            "phone" to cleanPhone,
                            "address" to cleanAddress,
                            "notes" to "",
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                val orderRef = ordersCol.document()
                docPath = orderRef.path
                val initialHistoryMapList = if (resolvedPaid > 0.0) {
                    val baseOrderRef = if (paymentStatus == PaymentStatus.PAID) "Full payment on order" else "Advance payment"
                    val formattedRef = if (isChequeOrder) {
                        PaymentChannels.formatChequeReference(cleanChequeNumber, baseOrderRef)
                    } else {
                        baseOrderRef
                    }
                    listOf(
                        mapOf(
                            "amount" to resolvedPaid,
                            "paidDate" to normalizedDateKey,
                            "paymentMethod" to cleanPaymentMethod,
                            "collectedBy" to cleanCollector,
                            "referenceNote" to formattedRef,
                            "chequeNumber" to cleanChequeNumber,
                            "chequePersonName" to cleanChequePerson
                        )
                    )
                } else {
                    emptyList()
                }
                val orderPayload = mapOf(
                    "userId" to uid,
                    "dateKey" to normalizedDateKey,
                    "customerId" to resolvedCustomerId,
                    "customerName" to cleanCustomer,
                    "customerPhone" to cleanPhone,
                    "itemName" to summaryTitle,
                    "items" to itemMapList,
                    "quantity" to totalQty,
                    "unit" to primaryItem.unit,
                    "unitPrice" to primaryItem.unitPrice,
                    "subtotalAmount" to cleanSubtotal,
                    "vatPercent" to vatPercent,
                    "vatAmount" to vatAmount,
                    "taxPercent" to taxPercent,
                    "taxAmount" to taxAmount,
                    "totalAmount" to totalAmount,
                    "totalCostAmount" to cleanTotalCost,
                    "profitPercent" to profitPercent,
                    "paidAmount" to resolvedPaid,
                    "deliveryAddress" to cleanAddress,
                    "estimatedDeliveryDate" to normalizedEstDeliveryDate,
                    "urgentDelivery" to urgentDelivery,
                    "deliveryWithinDays" to cleanWithinDays,
                    "notes" to cleanNotes,
                    "status" to status.name,
                    "paymentStatus" to paymentStatus.name,
                    "lastPaidDate" to if (resolvedPaid > 0.0) normalizedDateKey else "",
                    "lastPaymentMethod" to if (resolvedPaid > 0.0) cleanPaymentMethod else "",
                    "lastCollectedBy" to if (resolvedPaid > 0.0) cleanCollector else "",
                    "lastChequeNumber" to if (resolvedPaid > 0.0) cleanChequeNumber else "",
                    "lastChequePersonName" to if (resolvedPaid > 0.0) cleanChequePerson else "",
                    "paymentHistory" to initialHistoryMapList,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(orderRef, orderPayload)

                // Automatically create linked Production entry from new Customer Order (preserving item unit prices, size & gift flag)
                val prodRef = userDoc.collection("productions").document()
                val prodItemsMap = sanitizedItems.map { line ->
                    buildMap<String, Any> {
                        put("itemName", line.itemName)
                        put("itemSize", line.itemSize)
                        put("brandType", line.brandType)
                        put("targetQty", line.quantity)
                        put("producedQty", 0.0)
                        put("deliveredQty", 0.0)
                        put("unit", line.unit)
                        put("unitPrice", line.unitPrice)
                        put("gift", line.gift)
                        if (line.rawMaterialLinks.isNotEmpty()) {
                            put("rawMaterialLinks", rawMaterialLinksToMaps(line.rawMaterialLinks))
                        }
                    }
                }
                val prodBatchCode = "ORD-${orderRef.id.takeLast(4).uppercase()}"
                val prodPrimaryUnitPrice = sanitizedItems.firstOrNull { !it.gift }?.unitPrice ?: primaryItem.unitPrice
                val prodPayload = mapOf(
                    "userId" to uid,
                    "dateKey" to normalizedDateKey,
                    "orderId" to orderRef.id,
                    "customerName" to cleanCustomer,
                    "customerPhone" to cleanPhone,
                    "deliveryAddress" to cleanAddress,
                    "estimatedDeliveryDate" to normalizedEstDeliveryDate,
                    "urgentDelivery" to urgentDelivery,
                    "deliveryWithinDays" to cleanWithinDays,
                    "codAmount" to dueAmount,
                    "unitPrice" to prodPrimaryUnitPrice,
                    "orderTotalAmount" to totalAmount,
                    "orderPaidAmount" to resolvedPaid,
                    "deliveryId" to "",
                    "deliveryIds" to emptyList<String>(),
                    "deliveredQty" to 0.0,
                    "productName" to summaryTitle,
                    "items" to prodItemsMap,
                    "productionRuns" to emptyList<Map<String, Any>>(),
                    "batchCode" to prodBatchCode,
                    "targetQty" to totalQty,
                    "producedQty" to 0.0,
                    "unit" to primaryItem.unit,
                    "shiftOrLine" to "",
                    "supervisor" to "",
                    "rawMaterialNotes" to cleanNotes,
                    "status" to ProductionStatus.PLANNED.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(prodRef, prodPayload)

                val billableCatalogItems = sanitizedItems.filter { !it.gift }
                upsertSavedItemsInBatch(
                    uid = uid,
                    userDoc = userDoc,
                    batch = batch,
                    entries = billableCatalogItems.map {
                        CatalogItemDraft(
                            it.itemName,
                            it.itemSize,
                            it.brandType,
                            it.unit,
                            it.unitPrice,
                            it.costPrice,
                            it.profitPercent,
                            it.rawMaterialLinks.takeIf { links -> links.isNotEmpty() }
                        )
                    }
                )
                upsertCustomerItemPresetsInBatch(
                    uid = uid,
                    userDoc = userDoc,
                    batch = batch,
                    customerName = cleanCustomer,
                    customerPhone = cleanPhone,
                    items = billableCatalogItems
                )

                val synced = batch.commit().awaitWrite(OperationType.CREATE, docPath, onDelayedFailure)
                Result.success(synced)
            } else {
                require(existingStatus != OrderStatus.CANCELLED) {
                    "Cancelled orders cannot be modified."
                }
                val docRef = ordersCol.document(existingOrderId)
                docPath = docRef.path
                val latestSnapshot = getDocumentSafe(docRef)
                val latestOrder = latestSnapshot?.toObject(CustomerOrder::class.java)
                val prevPaid = latestOrder?.effectivePaidAmount ?: 0.0
                val resolvedEditPaidDate = normalizedDateKey

                val resolvedCollectorForDelta = cleanCollector.ifBlank {
                    latestOrder?.lastCollectedBy?.trim()?.take(80).orEmpty()
                }

                val resolvedMethodForDelta = paymentMethod.trim().takeIf { it.isNotBlank() }
                    ?: latestOrder?.lastPaymentMethod?.ifBlank { "Cash" }
                    ?: "Cash"
                val isDeltaCheque = PaymentChannels.isChequeMethod(resolvedMethodForDelta)
                val resolvedChequeNumberForDelta = if (isDeltaCheque) cleanChequeNumber else ""
                val resolvedChequePersonForDelta = if (isDeltaCheque) cleanChequePerson else ""

                val updatedHistoryMaps: List<Map<String, Any>>? = when {
                    resolvedPaid <= 0.0 -> emptyList()
                    resolvedPaid > prevPaid + 0.009 -> {
                        val delta = resolvedPaid - prevPaid
                        val list = (latestOrder?.paymentHistory ?: emptyList()).toMutableList()
                        if (list.isEmpty() && prevPaid > 0.0) {
                            list.add(
                                PaymentEntry(
                                    amount = prevPaid,
                                    paidDate = DateKeyUtils.normalizeDateKey(latestOrder?.dateKey ?: normalizedDateKey) ?: normalizedDateKey,
                                    paymentMethod = latestOrder?.lastPaymentMethod?.ifBlank { resolvedMethodForDelta } ?: resolvedMethodForDelta,
                                    collectedBy = latestOrder?.lastCollectedBy?.trim()?.take(80).orEmpty(),
                                    referenceNote = "Prior paid balance",
                                    chequeNumber = latestOrder?.lastChequeNumber?.trim()?.take(60).orEmpty(),
                                    chequePersonName = latestOrder?.lastChequePersonName?.trim()?.take(80).orEmpty()
                                )
                            )
                        }
                        list.add(
                            PaymentEntry(
                                amount = delta,
                                paidDate = resolvedEditPaidDate,
                                paymentMethod = resolvedMethodForDelta,
                                collectedBy = resolvedCollectorForDelta,
                                referenceNote = if (isDeltaCheque) {
                                    PaymentChannels.formatChequeReference(resolvedChequeNumberForDelta, "Updated via order edit")
                                } else {
                                    "Updated via order edit"
                                },
                                chequeNumber = resolvedChequeNumberForDelta,
                                chequePersonName = resolvedChequePersonForDelta
                            )
                        )
                        paymentHistoryToMaps(list, resolvedEditPaidDate, resolvedMethodForDelta)
                    }
                    else -> null
                }

                val orderUpdateFields = mutableMapOf<String, Any>(
                    "dateKey" to normalizedDateKey,
                    "customerId" to customerId.trim().take(128),
                    "customerName" to cleanCustomer,
                    "customerPhone" to cleanPhone,
                    "itemName" to summaryTitle,
                    "items" to itemMapList,
                    "quantity" to totalQty,
                    "unit" to primaryItem.unit,
                    "unitPrice" to primaryItem.unitPrice,
                    "subtotalAmount" to cleanSubtotal,
                    "vatPercent" to vatPercent,
                    "vatAmount" to vatAmount,
                    "taxPercent" to taxPercent,
                    "taxAmount" to taxAmount,
                    "totalAmount" to totalAmount,
                    "totalCostAmount" to cleanTotalCost,
                    "profitPercent" to profitPercent,
                    "paidAmount" to resolvedPaid,
                    "deliveryAddress" to cleanAddress,
                    "estimatedDeliveryDate" to normalizedEstDeliveryDate,
                    "urgentDelivery" to urgentDelivery,
                    "deliveryWithinDays" to cleanWithinDays,
                    "notes" to cleanNotes,
                    "status" to status.name,
                    "paymentStatus" to paymentStatus.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (resolvedPaid <= 0.0) {
                    orderUpdateFields["lastPaidDate"] = ""
                    orderUpdateFields["lastPaymentMethod"] = ""
                    orderUpdateFields["lastCollectedBy"] = ""
                    orderUpdateFields["lastChequeNumber"] = ""
                    orderUpdateFields["lastChequePersonName"] = ""
                    orderUpdateFields["paymentHistory"] = emptyList<Map<String, Any>>()
                } else if (updatedHistoryMaps != null) {
                    orderUpdateFields["lastPaidDate"] = resolvedEditPaidDate
                    orderUpdateFields["lastPaymentMethod"] = resolvedMethodForDelta
                    orderUpdateFields["lastCollectedBy"] = resolvedCollectorForDelta
                    orderUpdateFields["lastChequeNumber"] = resolvedChequeNumberForDelta
                    orderUpdateFields["lastChequePersonName"] = resolvedChequePersonForDelta
                    orderUpdateFields["paymentHistory"] = updatedHistoryMaps
                } else {
                    var paymentMetaChanged = false
                    if (cleanCollector.isNotBlank() && cleanCollector != latestOrder?.lastCollectedBy) {
                        orderUpdateFields["lastCollectedBy"] = cleanCollector
                        paymentMetaChanged = true
                    }
                    if (paymentMethod.trim().isNotBlank() && cleanPaymentMethod != latestOrder?.lastPaymentMethod) {
                        orderUpdateFields["lastPaymentMethod"] = cleanPaymentMethod
                        paymentMetaChanged = true
                    }
                    if (resolvedChequeNumberForDelta != latestOrder?.lastChequeNumber.orEmpty()) {
                        orderUpdateFields["lastChequeNumber"] = resolvedChequeNumberForDelta
                        paymentMetaChanged = true
                    }
                    if (resolvedChequePersonForDelta != latestOrder?.lastChequePersonName.orEmpty()) {
                        orderUpdateFields["lastChequePersonName"] = resolvedChequePersonForDelta
                        paymentMetaChanged = true
                    }
                    val prevOrderDate = DateKeyUtils.normalizeDateKey(latestOrder?.dateKey.orEmpty()) ?: latestOrder?.dateKey.orEmpty()
                    val orderDateChanged = latestOrder != null && normalizedDateKey != prevOrderDate
                    val prevLastPaidNorm = DateKeyUtils.normalizeDateKey(latestOrder?.lastPaidDate.orEmpty()) ?: latestOrder?.lastPaidDate.orEmpty()
                    val canSyncInitialPaidDate = orderDateChanged &&
                        latestOrder != null &&
                        (prevLastPaidNorm.isBlank() || prevLastPaidNorm == prevOrderDate) &&
                        (latestOrder.paymentHistory.isEmpty() ||
                            (latestOrder.paymentHistory.size == 1 &&
                                ((DateKeyUtils.normalizeDateKey(latestOrder.paymentHistory[0].paidDate)
                                    ?: latestOrder.paymentHistory[0].paidDate) == prevOrderDate ||
                                    latestOrder.paymentHistory[0].paidDate.isBlank())))
                    if (canSyncInitialPaidDate) {
                        orderUpdateFields["lastPaidDate"] = normalizedDateKey
                    }
                    if ((paymentMetaChanged || canSyncInitialPaidDate) && latestOrder != null && latestOrder.paymentHistory.isNotEmpty()) {
                        val updatedExistingHist = latestOrder.paymentHistory.toMutableList()
                        val lastIdx = updatedExistingHist.lastIndex
                        val lastEntry = updatedExistingHist[lastIdx]
                        updatedExistingHist[lastIdx] = lastEntry.copy(
                            paidDate = if (canSyncInitialPaidDate && lastIdx == 0) normalizedDateKey else lastEntry.paidDate,
                            paymentMethod = if (paymentMetaChanged) resolvedMethodForDelta else lastEntry.paymentMethod,
                            collectedBy = if (paymentMetaChanged) resolvedCollectorForDelta else lastEntry.collectedBy,
                            chequeNumber = if (paymentMetaChanged) resolvedChequeNumberForDelta else lastEntry.chequeNumber,
                            chequePersonName = if (paymentMetaChanged) resolvedChequePersonForDelta else lastEntry.chequePersonName,
                            referenceNote = if (paymentMetaChanged && isDeltaCheque) {
                                PaymentChannels.formatChequeReference(resolvedChequeNumberForDelta, lastEntry.referenceNote)
                            } else {
                                lastEntry.referenceNote
                            }
                        )
                        orderUpdateFields["paymentHistory"] = paymentHistoryToMaps(
                            updatedExistingHist,
                            normalizedDateKey,
                            resolvedMethodForDelta
                        )
                    }
                }

                val writeBatch = db.batch()
                writeBatch.update(docRef, orderUpdateFields)

                // Keep linked production batch in sync with edited order fields
                val linkedProdsSnap = getQuerySafe(
                    userDoc.collection("productions").whereEqualTo("orderId", existingOrderId)
                )
                val updatedOrderModel = CustomerOrder(
                    id = existingOrderId,
                    userId = uid,
                    dateKey = normalizedDateKey,
                    customerId = customerId.trim().take(128),
                    customerName = cleanCustomer,
                    customerPhone = cleanPhone,
                    itemName = summaryTitle,
                    items = sanitizedItems,
                    quantity = totalQty,
                    unit = primaryItem.unit,
                    unitPrice = primaryItem.unitPrice,
                    subtotalAmount = cleanSubtotal,
                    vatPercent = vatPercent,
                    vatAmount = vatAmount,
                    taxPercent = taxPercent,
                    taxAmount = taxAmount,
                    totalAmount = totalAmount,
                    totalCostAmount = cleanTotalCost,
                    profitPercent = profitPercent,
                    paidAmount = resolvedPaid,
                    deliveryAddress = cleanAddress,
                    estimatedDeliveryDate = normalizedEstDeliveryDate,
                    urgentDelivery = urgentDelivery,
                    deliveryWithinDays = cleanWithinDays,
                    notes = cleanNotes,
                    status = status.name,
                    paymentStatus = paymentStatus.name
                )
                val needsDec26SyncForEdit = linkedProdsSnap?.documents.orEmpty().any { prodDoc ->
                    val b = prodDoc.toObject(ProductionBatch::class.java)
                    Dec2026ProductionRawMaterialSync.isDecember2026DateKey(normalizedDateKey) ||
                        (b != null && b.linkedRawMaterialIds.isNotEmpty())
                }
                val dec26EditCtx = if (needsDec26SyncForEdit) {
                    loadDec2026SyncContext(userDoc, itemOverrides = sanitizedItems.associate {
                        ItemCatalogUtils.normalizeItemName(it.itemName).lowercase() to it.rawMaterialLinks
                    }.filterValues { it.isNotEmpty() })
                } else null
                linkedProdsSnap?.documents?.forEach { prodDoc ->
                    val existingBatch = prodDoc.toObject(ProductionBatch::class.java)
                    val existingProdByName = existingBatch?.items?.associateBy {
                        it.itemName.trim().lowercase()
                    }.orEmpty()
                    val syncedProdLineItems = sanitizedItems.map { line ->
                        val prevItem = existingProdByName[line.itemName.trim().lowercase()]
                        val resolvedLineLinks = line.rawMaterialLinks.ifEmpty { prevItem?.rawMaterialLinks.orEmpty() }
                        ProductionLineItem(
                            itemName = line.itemName,
                            itemSize = line.itemSize,
                            brandType = line.brandType,
                            targetQty = line.quantity,
                            producedQty = (prevItem?.producedQty ?: 0.0).coerceAtLeast(0.0),
                            deliveredQty = (prevItem?.deliveredQty ?: 0.0).coerceAtLeast(0.0),
                            unit = line.unit,
                            unitPrice = line.unitPrice,
                            gift = line.gift,
                            rawMaterialLinks = resolvedLineLinks
                        )
                    }
                    val syncedProdItems = productionLineItemsToMaps(syncedProdLineItems)
                    val prodPrimaryUnitPrice = sanitizedItems.firstOrNull { !it.gift }?.unitPrice ?: primaryItem.unitPrice
                    val dec26LinkedIds = if (existingBatch != null && dec26EditCtx != null) {
                        val updatedBatchForSync = existingBatch.copy(
                            id = prodDoc.id,
                            dateKey = normalizedDateKey,
                            orderId = existingOrderId,
                            customerName = cleanCustomer,
                            productName = summaryTitle,
                            items = syncedProdLineItems,
                            targetQty = totalQty,
                            unit = primaryItem.unit
                        )
                        syncDec2026BatchRawMaterialsInBatch(
                            uid = uid,
                            userDoc = userDoc,
                            writeBatch = writeBatch,
                            batch = updatedBatchForSync,
                            linkedOrder = updatedOrderModel,
                            context = dec26EditCtx
                        )
                    } else {
                        existingBatch?.linkedRawMaterialIds.orEmpty()
                    }
                    val prodUpdateFields = mutableMapOf<String, Any>(
                        "dateKey" to normalizedDateKey,
                        "customerName" to cleanCustomer,
                        "customerPhone" to cleanPhone,
                        "deliveryAddress" to cleanAddress,
                        "estimatedDeliveryDate" to normalizedEstDeliveryDate,
                        "urgentDelivery" to urgentDelivery,
                        "deliveryWithinDays" to cleanWithinDays,
                        "codAmount" to dueAmount,
                        "unitPrice" to prodPrimaryUnitPrice,
                        "orderTotalAmount" to totalAmount,
                        "orderPaidAmount" to resolvedPaid,
                        "productName" to summaryTitle,
                        "items" to syncedProdItems,
                        "targetQty" to totalQty,
                        "unit" to primaryItem.unit,
                        "rawMaterialNotes" to cleanNotes,
                        "linkedRawMaterialIds" to dec26LinkedIds,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    writeBatch.update(prodDoc.reference, prodUpdateFields)
                    if (existingBatch != null) {
                        syncExcessProductionToDailyPoolInBatch(
                            uid = uid,
                            userDoc = userDoc,
                            writeBatch = writeBatch,
                            batchId = prodDoc.id,
                            dateKey = normalizedDateKey,
                            customerName = cleanCustomer,
                            productName = summaryTitle,
                            batchCode = existingBatch.batchCode,
                            targetQty = totalQty,
                            producedQty = existingBatch.producedQty,
                            deliveredQty = existingBatch.deliveredQty,
                            unit = primaryItem.unit,
                            shiftOrLine = existingBatch.shiftOrLine,
                            supervisor = existingBatch.supervisor,
                            items = syncedProdLineItems,
                            previousItems = existingBatch.items,
                            previousBatchHadExcess = existingBatch.excessProducedQty > 0.001
                        )
                    }
                }

                // Keep linked open DeliveryRecord COD balance synced with edited order payment
                val linkedDelivsSnap = getQuerySafe(
                    userDoc.collection("deliveries").whereEqualTo("orderId", existingOrderId)
                )
                val delivDocs = linkedDelivsSnap?.documents.orEmpty()
                delivDocs.forEach { delivDoc ->
                    val delivStatus = delivDoc.getString("status") ?: DeliveryStatus.PENDING.name
                    if (delivStatus != DeliveryStatus.DELIVERED.name) {
                        val delivAmt = (delivDoc.getDouble("deliveryAmount") ?: 0.0).coerceAtLeast(0.0)
                        val existingCod = (delivDoc.getDouble("codAmount") ?: 0.0).coerceAtLeast(0.0)
                        val updatedCod = if (delivDocs.size <= 1 && delivAmt > 0.0) {
                            (delivAmt - resolvedPaid).coerceAtLeast(0.0).coerceAtMost(dueAmount)
                        } else {
                            existingCod.coerceAtMost(dueAmount)
                        }
                        writeBatch.update(
                            delivDoc.reference,
                            mapOf(
                                "codAmount" to updatedCod,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }

                val billableCatalogItems = sanitizedItems.filter { !it.gift }
                upsertSavedItemsInBatch(
                    uid = uid,
                    userDoc = userDoc,
                    batch = writeBatch,
                    entries = billableCatalogItems.map {
                        CatalogItemDraft(
                            it.itemName,
                            it.itemSize,
                            it.brandType,
                            it.unit,
                            it.unitPrice,
                            it.costPrice,
                            it.profitPercent,
                            it.rawMaterialLinks.takeIf { links -> links.isNotEmpty() }
                        )
                    }
                )
                upsertCustomerItemPresetsInBatch(
                    uid = uid,
                    userDoc = userDoc,
                    batch = writeBatch,
                    customerName = cleanCustomer,
                    customerPhone = cleanPhone,
                    items = billableCatalogItems
                )

                val synced = writeBatch.commit().awaitWrite(OperationType.UPDATE, docPath, onDelayedFailure)
                Result.success(synced)
            }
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

    suspend fun recordOrderPayment(
        userId: String,
        order: CustomerOrder,
        amountPaidNow: Double,
        paidDate: String,
        paymentMethod: String,
        collectedBy: String,
        referenceNote: String,
        markConditionDeliveryIds: List<String> = emptyList(),
        chequeNumber: String = "",
        chequePersonName: String = "",
        onDelayedFailure: ((Throwable) -> Unit)? = null
    ): Result<Boolean> {
        var docPath = "users/$userId/orders/${order.id}"
        return try {
            val uid = requireMatchingUser(userId)
            require(order.id.isNotBlank()) { "Order ID is required." }
            require(order.orderStatus != OrderStatus.CANCELLED) { "Cancelled orders cannot accept payment." }

            val normalizedPaidDate = validateDateKey(paidDate)
            val cleanMethod = paymentMethod.trim().take(60)
            require(cleanMethod.isNotEmpty()) { "Payment method is required." }
            val cleanCollector = collectedBy.trim().take(80)
            val isCheque = PaymentChannels.isChequeMethod(cleanMethod)
            val cleanChequeNumber = if (isCheque) chequeNumber.trim().take(60) else ""
            val cleanChequePerson = if (isCheque) chequePersonName.trim().take(80) else ""
            val rawRef = referenceNote.trim().take(150)
            val cleanRef = if (isCheque) PaymentChannels.formatChequeReference(cleanChequeNumber, rawRef) else rawRef

            val userDoc = db.collection("users").document(uid)
            val orderRef = userDoc.collection("orders").document(order.id)
            docPath = orderRef.path

            val latestSnapshot = getDocumentSafe(orderRef)
            val latestOrder = latestSnapshot?.toObject(CustomerOrder::class.java) ?: order
            require(latestOrder.orderStatus != OrderStatus.CANCELLED) { "Cancelled orders cannot accept payment." }

            val total = latestOrder.totalAmount.coerceAtLeast(0.0)
            val currentPaid = latestOrder.effectivePaidAmount
            val currentDue = (total - currentPaid).coerceAtLeast(0.0)
            require(currentDue > 0.009) { "This order has no remaining due balance." }
            require(amountPaidNow > 0.0 && amountPaidNow <= 100_000_000.0) {
                "Payment amount must be greater than 0."
            }

            val appliedNow = amountPaidNow.coerceAtMost(currentDue)
            val rawNewPaid = (currentPaid + appliedNow).coerceIn(0.0, total)
            val remainingAfter = (total - rawNewPaid).coerceAtLeast(0.0)
            val nextPaymentStatus = when {
                remainingAfter <= 0.009 -> PaymentStatus.PAID
                rawNewPaid > 0.0 -> PaymentStatus.PARTIAL
                else -> PaymentStatus.UNPAID
            }
            val finalPaid = if (nextPaymentStatus == PaymentStatus.PAID) total else rawNewPaid
            val finalDue = (total - finalPaid).coerceAtLeast(0.0)

            val baseHistory = latestOrder.paymentHistory.toMutableList()
            if (baseHistory.isEmpty() && currentPaid > 0.0) {
                baseHistory.add(
                    PaymentEntry(
                        amount = currentPaid,
                        paidDate = DateKeyUtils.normalizeDateKey(latestOrder.dateKey) ?: normalizedPaidDate,
                        paymentMethod = latestOrder.lastPaymentMethod.ifBlank { "Previous Payment" },
                        collectedBy = latestOrder.lastCollectedBy.trim().take(80),
                        referenceNote = "Prior paid balance",
                        chequeNumber = latestOrder.lastChequeNumber.trim().take(60),
                        chequePersonName = latestOrder.lastChequePersonName.trim().take(80)
                    )
                )
            }
            baseHistory.add(
                PaymentEntry(
                    amount = appliedNow,
                    paidDate = normalizedPaidDate,
                    paymentMethod = cleanMethod,
                    collectedBy = cleanCollector,
                    referenceNote = cleanRef,
                    chequeNumber = cleanChequeNumber,
                    chequePersonName = cleanChequePerson
                )
            )
            val boundedHistoryMaps = paymentHistoryToMaps(baseHistory, normalizedPaidDate, cleanMethod)

            val writeBatch = db.batch()
            writeBatch.update(
                orderRef,
                mapOf(
                    "paymentStatus" to nextPaymentStatus.name,
                    "paidAmount" to finalPaid,
                    "lastPaidDate" to normalizedPaidDate,
                    "lastPaymentMethod" to cleanMethod,
                    "lastCollectedBy" to cleanCollector,
                    "lastChequeNumber" to cleanChequeNumber,
                    "lastChequePersonName" to cleanChequePerson,
                    "paymentHistory" to boundedHistoryMaps,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            // Sync linked ProductionBatch advance & COD due
            val linkedProds = getQuerySafe(
                userDoc.collection("productions").whereEqualTo("orderId", order.id)
            )
            linkedProds?.documents?.forEach { prodDoc ->
                writeBatch.update(
                    prodDoc.reference,
                    mapOf(
                        "orderPaidAmount" to finalPaid,
                        "codAmount" to finalDue,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            // Sync linked open DeliveryRecord COD balance & optional Condition Received status
            val markCondSet = markConditionDeliveryIds.map { it.trim() }.filter { it.isNotEmpty() }.toSet()
            val linkedDelivs = getQuerySafe(
                userDoc.collection("deliveries").whereEqualTo("orderId", order.id)
            )
            val delivDocs = linkedDelivs?.documents.orEmpty()
            delivDocs.forEach { delivDoc ->
                val delivStatus = delivDoc.getString("status") ?: DeliveryStatus.PENDING.name
                val delivAmt = (delivDoc.getDouble("deliveryAmount") ?: 0.0).coerceAtLeast(0.0)
                val existingCod = (delivDoc.getDouble("codAmount") ?: 0.0).coerceAtLeast(0.0)
                val shouldMarkCond = delivDoc.id in markCondSet && (delivDoc.getBoolean("conditionEnabled") == true)
                val delivUpdateMap = mutableMapOf<String, Any>(
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                val existingDelivDue = (delivDoc.getDouble("dueAmount") ?: 0.0).coerceAtLeast(0.0)
                if (delivStatus != DeliveryStatus.DELIVERED.name || shouldMarkCond) {
                    val updatedCod = if (delivDocs.size <= 1 && delivAmt > 0.0) {
                        (delivAmt - finalPaid).coerceAtLeast(0.0).coerceAtMost(finalDue)
                    } else {
                        (existingCod - appliedNow).coerceAtLeast(0.0).coerceAtMost(finalDue)
                    }
                    delivUpdateMap["codAmount"] = updatedCod
                }
                if (existingDelivDue > 0.009) {
                    val updatedDelivDue = (existingDelivDue - appliedNow).coerceAtLeast(0.0).coerceAtMost(finalDue)
                    val existingDelivPaid = (delivDoc.getDouble("paidAmount") ?: 0.0).coerceAtLeast(0.0)
                    val delivApplied = (existingDelivDue - updatedDelivDue).coerceAtLeast(0.0)
                    delivUpdateMap["dueAmount"] = updatedDelivDue
                    delivUpdateMap["paidAmount"] = existingDelivPaid + delivApplied
                    delivUpdateMap["paymentTerm"] = if (updatedDelivDue <= 0.009) {
                        DeliveryPaymentTerm.PAID.name
                    } else {
                        DeliveryPaymentTerm.PARTIAL.name
                    }
                }
                if (shouldMarkCond) {
                    delivUpdateMap["conditionReceived"] = true
                    delivUpdateMap["conditionReceivedDate"] = normalizedPaidDate
                }
                if (delivUpdateMap.size > 1) {
                    writeBatch.update(delivDoc.reference, delivUpdateMap)
                }
            }

            val synced = writeBatch.commit().awaitWrite(OperationType.UPDATE, docPath, onDelayedFailure)
            Result.success(synced)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateOrderStatus(
        userId: String,
        orderId: String,
        status: OrderStatus,
        paymentStatus: PaymentStatus,
        paidAmount: Double,
        paidDate: String = "",
        onDelayedFailure: ((Throwable) -> Unit)? = null
    ): Result<Boolean> {
        var docPath = "users/$userId/orders/$orderId"
        return try {
            val uid = requireMatchingUser(userId)
            require(orderId.isNotBlank()) { "Order ID is required." }
            val userDoc = db.collection("users").document(uid)
            val docRef = userDoc.collection("orders").document(orderId)
            docPath = docRef.path

            val latestOrder = getDocumentSafe(docRef)?.toObject(CustomerOrder::class.java)
            val orderTotal = (latestOrder?.totalAmount ?: paidAmount).coerceAtLeast(0.0)
            val prevPaid = latestOrder?.effectivePaidAmount ?: 0.0
            val finalPaid = when (paymentStatus) {
                PaymentStatus.PAID -> orderTotal
                PaymentStatus.UNPAID -> 0.0
                PaymentStatus.PARTIAL -> paidAmount.coerceIn(0.0, orderTotal)
            }
            val finalDue = (orderTotal - finalPaid).coerceAtLeast(0.0)
            val fallbackOrderDate = DateKeyUtils.normalizeDateKey(latestOrder?.dateKey.orEmpty()) ?: DateKeyUtils.todayKey()
            val todayKey = DateKeyUtils.normalizeDateKey(paidDate) ?: fallbackOrderDate

            val orderUpdateMap = mutableMapOf<String, Any>(
                "status" to status.name,
                "paymentStatus" to paymentStatus.name,
                "paidAmount" to finalPaid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (finalPaid <= 0.0) {
                orderUpdateMap["lastPaidDate"] = ""
                orderUpdateMap["lastPaymentMethod"] = ""
                orderUpdateMap["lastCollectedBy"] = ""
                orderUpdateMap["lastChequeNumber"] = ""
                orderUpdateMap["lastChequePersonName"] = ""
                orderUpdateMap["paymentHistory"] = emptyList<Map<String, Any>>()
            } else if (finalPaid > prevPaid + 0.009) {
                val delta = finalPaid - prevPaid
                val existingCollector = latestOrder?.lastCollectedBy?.trim()?.take(80).orEmpty()
                val existingMethod = latestOrder?.lastPaymentMethod?.ifBlank { "Cash" } ?: "Cash"
                val existingChequeNum = if (PaymentChannels.isChequeMethod(existingMethod)) {
                    latestOrder?.lastChequeNumber?.trim()?.take(60).orEmpty()
                } else ""
                val existingChequePerson = if (PaymentChannels.isChequeMethod(existingMethod)) {
                    latestOrder?.lastChequePersonName?.trim()?.take(80).orEmpty()
                } else ""
                val historyList = (latestOrder?.paymentHistory ?: emptyList()).toMutableList()
                if (historyList.isEmpty() && prevPaid > 0.0) {
                    val orderDate = DateKeyUtils.normalizeDateKey(latestOrder?.dateKey ?: todayKey) ?: todayKey
                    historyList.add(
                        PaymentEntry(
                            amount = prevPaid,
                            paidDate = orderDate,
                            paymentMethod = existingMethod,
                            collectedBy = existingCollector,
                            referenceNote = "Prior paid balance",
                            chequeNumber = existingChequeNum,
                            chequePersonName = existingChequePerson
                        )
                    )
                }
                historyList.add(
                    PaymentEntry(
                        amount = delta,
                        paidDate = todayKey,
                        paymentMethod = existingMethod,
                        collectedBy = existingCollector,
                        referenceNote = "Marked ${paymentStatus.label}",
                        chequeNumber = existingChequeNum,
                        chequePersonName = existingChequePerson
                    )
                )
                orderUpdateMap["lastPaidDate"] = todayKey
                orderUpdateMap["lastPaymentMethod"] = existingMethod
                orderUpdateMap["lastCollectedBy"] = existingCollector
                orderUpdateMap["lastChequeNumber"] = existingChequeNum
                orderUpdateMap["lastChequePersonName"] = existingChequePerson
                orderUpdateMap["paymentHistory"] = paymentHistoryToMaps(historyList, todayKey, "Cash")
            }

            val writeBatch = db.batch()
            writeBatch.update(docRef, orderUpdateMap)

            val linkedProds = getQuerySafe(
                userDoc.collection("productions").whereEqualTo("orderId", orderId)
            )
            linkedProds?.documents?.forEach { prodDoc ->
                val prodUpdates = mutableMapOf<String, Any>(
                    "orderPaidAmount" to finalPaid,
                    "codAmount" to finalDue,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (status == OrderStatus.CANCELLED) {
                    val existingProd = prodDoc.toObject(ProductionBatch::class.java)
                    val linkedRawIds = existingProd?.linkedRawMaterialIds.orEmpty().toMutableSet()
                    val bySourceSnap = getQuerySafe(
                        userDoc.collection("rawMaterialEntries").whereEqualTo("sourceId", prodDoc.id)
                    )
                    bySourceSnap?.documents?.forEach { rDoc ->
                        if (rDoc.id.startsWith("auto_dec26_") ||
                            rDoc.getString("referenceNo") == Dec2026ProductionRawMaterialSync.AUTO_DEC26_REF
                        ) {
                            linkedRawIds.add(rDoc.id)
                        }
                    }
                    linkedRawIds.filter { it.isNotBlank() }.forEach { rmId ->
                        writeBatch.delete(userDoc.collection("rawMaterialEntries").document(rmId))
                    }
                    if (existingProd?.linkedRawMaterialIds?.isNotEmpty() == true) {
                        prodUpdates["linkedRawMaterialIds"] = emptyList<String>()
                    }
                }
                writeBatch.update(prodDoc.reference, prodUpdates)
            }

            val linkedDelivs = getQuerySafe(
                userDoc.collection("deliveries").whereEqualTo("orderId", orderId)
            )
            linkedDelivs?.documents?.forEach { delivDoc ->
                val delivStatus = delivDoc.getString("status") ?: DeliveryStatus.PENDING.name
                if (delivStatus != DeliveryStatus.DELIVERED.name) {
                    val delivAmt = (delivDoc.getDouble("deliveryAmount") ?: 0.0).coerceAtLeast(0.0)
                    val updatedCod = if (delivAmt > 0.0) {
                        (delivAmt - finalPaid).coerceAtLeast(0.0)
                    } else {
                        finalDue
                    }
                    writeBatch.update(
                        delivDoc.reference,
                        mapOf(
                            "codAmount" to updatedCod,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }

            val synced = writeBatch.commit().awaitWrite(OperationType.UPDATE, docPath, onDelayedFailure)
            Result.success(synced)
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

    // --- Production Batches CRUD & Multi-Run / Multi-Dispatch Delivery ---

    private fun productionLineItemsToMaps(items: List<ProductionLineItem>): List<Map<String, Any>> =
        items.filter { it.itemName.trim().isNotEmpty() }.take(50).map { line ->
            buildMap {
                put("itemName", line.itemName.trim().take(100))
                put("itemSize", ItemCatalogUtils.normalizeItemSize(line.itemSize))
                put("brandType", ItemCatalogUtils.normalizeBrandType(line.brandType))
                put("targetQty", line.targetQty.coerceIn(0.01, 1_000_000.0))
                put("producedQty", line.producedQty.coerceIn(0.0, 1_000_000.0))
                put("deliveredQty", line.deliveredQty.coerceIn(0.0, 1_000_000.0))
                put("unit", line.unit.trim().ifBlank { "pcs" }.take(20))
                put("unitPrice", if (line.gift) 0.0 else line.unitPrice.coerceIn(0.0, 10_000_000.0))
                put("gift", line.gift)
                val cleanLinks = Dec2026ProductionRawMaterialSync.sanitizeLinks(line.rawMaterialLinks)
                if (cleanLinks.isNotEmpty()) {
                    put("rawMaterialLinks", rawMaterialLinksToMaps(cleanLinks))
                }
            }
        }

    private fun productionRunsToMaps(
        runs: List<ProductionRunEntry>,
        fallbackDateKey: String
    ): List<Map<String, Any>> =
        runs
            .filter { it.itemName.trim().isNotEmpty() && it.qty > 0.0 }
            .takeLast(100)
            .map { run ->
                mapOf(
                    "runDate" to (DateKeyUtils.normalizeDateKey(run.runDate) ?: fallbackDateKey),
                    "itemName" to run.itemName.trim().take(100),
                    "itemSize" to ItemCatalogUtils.normalizeItemSize(run.itemSize),
                    "brandType" to ItemCatalogUtils.normalizeBrandType(run.brandType),
                    "qty" to run.qty.coerceIn(0.001, 1_000_000.0),
                    "unit" to run.unit.trim().ifBlank { "pcs" }.take(20),
                    "shiftOrLine" to run.shiftOrLine.trim().take(60),
                    "supervisor" to run.supervisor.trim().take(60),
                    "notes" to run.notes.trim().take(200)
                )
            }

    private fun deliveryLineItemsToMaps(items: List<DeliveryLineItem>): List<Map<String, Any>> =
        items.filter { it.itemName.trim().isNotEmpty() && it.qty >= 0.0 }.take(50).map { line ->
            mapOf(
                "itemName" to line.itemName.trim().take(100),
                "itemSize" to ItemCatalogUtils.normalizeItemSize(line.itemSize),
                "brandType" to ItemCatalogUtils.normalizeBrandType(line.brandType),
                "qty" to line.qty.coerceIn(0.0, 1_000_000.0),
                "unit" to line.unit.trim().ifBlank { "pcs" }.take(20),
                "unitPrice" to if (line.gift) 0.0 else line.unitPrice.coerceIn(0.0, 10_000_000.0),
                "gift" to line.gift
            )
        }

    private fun paymentHistoryToMaps(
        entries: List<PaymentEntry>,
        fallbackDateKey: String,
        fallbackMethod: String
    ): List<Map<String, Any>> = entries.takeLast(50).map { entry ->
        mapOf(
            "amount" to entry.amount.coerceIn(0.01, 100_000_000.0),
            "paidDate" to (DateKeyUtils.normalizeDateKey(entry.paidDate) ?: fallbackDateKey),
            "paymentMethod" to entry.paymentMethod.trim().ifBlank { fallbackMethod }.take(60),
            "collectedBy" to entry.collectedBy.trim().take(80),
            "referenceNote" to entry.referenceNote.trim().take(150),
            "chequeNumber" to entry.chequeNumber.trim().take(60),
            "chequePersonName" to entry.chequePersonName.trim().take(80)
        )
    }

    // --- Raw Material Auto-Deduction Helpers (Uncountable -> Daily Prod, Countable -> QC) ---

    private suspend fun loadRawMaterialBalanceIndex(
        userDoc: DocumentReference
    ): Map<String, RawMaterialBalanceSummary> {
        val snap = getQuerySafe(userDoc.collection("rawMaterialEntries")) ?: return emptyMap()
        val entries = snap.documents.mapNotNull { doc ->
            doc.toObject(RawMaterialEntry::class.java)?.let {
                if (it.id.isBlank()) it.copy(id = doc.id) else it
            }
        }
        return RawMaterialLedgerCalculator.buildBalances(entries)
            .associateBy { it.balanceKey }
    }

    private suspend fun syncLinkedRawMaterialOutEntriesInBatch(
        uid: String,
        userDoc: DocumentReference,
        writeBatch: com.google.firebase.firestore.WriteBatch,
        sourceType: RawMaterialSourceType,
        sourceId: String,
        dateKey: String,
        usedForLabel: String,
        baseQty: Double,
        expectedNature: RawMaterialNature,
        links: List<RawMaterialLinkSpec>,
        previousLinkedIds: List<String>,
        balanceIndex: Map<String, RawMaterialBalanceSummary>
    ): Pair<List<Map<String, Any>>, List<String>> {
        val rawCol = userDoc.collection("rawMaterialEntries")
        val cleanedLinks = links
            .map { link ->
                val cleanName = RawMaterialLedgerCalculator.normalizeMaterialName(link.materialName)
                val cleanUnit = link.materialUnit.trim().ifBlank {
                    if (expectedNature == RawMaterialNature.COUNTABLE) "pcs" else "kg"
                }.take(20)
                link.copy(
                    materialName = cleanName,
                    materialUnit = cleanUnit,
                    inputUnit = link.inputUnit.trim().ifBlank { cleanUnit }.take(20)
                )
            }
            .filter { it.materialName.isNotEmpty() && it.qtyPerPiece > 0.0 }
            .take(20)

        val finalLinkMaps = mutableListOf<Map<String, Any>>()
        val finalIds = mutableListOf<String>()

        for (link in cleanedLinks) {
            val balKey = RawMaterialLedgerCalculator.normalizeMaterialKey(link.materialName, link.materialUnit)
            val matchedBalance = balanceIndex[balKey]
            val resolvedNature = matchedBalance?.materialNature
                ?: RawMaterialClassificationHelper.inferNature(
                    name = link.materialName,
                    unit = link.materialUnit,
                    explicitNature = link.materialNature
                )
            require(resolvedNature == expectedNature) {
                if (expectedNature == RawMaterialNature.UNCOUNTABLE) {
                    "Only Uncountable raw materials (e.g., Sugar, Coffee, Milk, Creamer) can be linked in Daily Production. '${link.materialName}' is ${resolvedNature.label}."
                } else {
                    "Only Countable raw materials (e.g., Straw, Paper Cup, Spoon, Stirrer) can be linked in QC & Pack. '${link.materialName}' is ${resolvedNature.label}."
                }
            }

            val deductedQty = RawMaterialUnitConverter.calculateDeductedQty(
                producedOrPassedQty = baseQty,
                qtyPerPiece = link.qtyPerPiece,
                inputUnit = link.inputUnit,
                materialUnit = link.materialUnit
            ).coerceIn(0.0, 1_000_000.0)
            require(deductedQty > 0.0) {
                "Calculated stock deduction for '${link.materialName}' must be greater than 0."
            }

            val avgUnitCost = (matchedBalance?.avgUnitCost ?: 0.0).coerceIn(0.0, 10_000_000.0)
            val totalCost = (deductedQty * avgUnitCost).coerceIn(0.0, 100_000_000.0)
            val cleanCategory = matchedBalance?.materialCategory.orEmpty().take(60)
            val cleanSize = matchedBalance?.materialSize.orEmpty().take(60)
            val perPieceNote = "${DateKeyUtils.formatQty(link.qtyPerPiece)} ${link.inputUnit}/pc × ${DateKeyUtils.formatQty(baseQty)} = ${DateKeyUtils.formatQty(deductedQty)} ${link.materialUnit}"

            val existingOutId = link.outEntryId.trim().takeIf {
                it.isNotEmpty() && it.matches(Regex("^[a-zA-Z0-9_\\-]+$"))
            }
            val existingOutSnap = if (existingOutId != null) {
                getDocumentSafe(rawCol.document(existingOutId))
            } else {
                null
            }
            val outRef = if (existingOutSnap != null && existingOutSnap.exists()) {
                existingOutSnap.reference
            } else if (existingOutId != null && existingOutId.startsWith("auto_")) {
                rawCol.document(existingOutId)
            } else {
                rawCol.document()
            }

            val payloadCommon = mapOf(
                "dateKey" to dateKey,
                "entryType" to RawMaterialEntryType.OUT.name,
                "materialName" to link.materialName,
                "materialNameLower" to link.materialName.lowercase(),
                "materialCategory" to cleanCategory,
                "materialSize" to cleanSize,
                "materialNature" to expectedNature.name,
                "lowStockThreshold" to (matchedBalance?.lowStockThreshold ?: 0.0).coerceIn(0.0, 1_000_000.0),
                "sourceType" to sourceType.name,
                "sourceId" to sourceId.take(128),
                "quantity" to deductedQty,
                "unit" to link.materialUnit,
                "unitCost" to avgUnitCost,
                "totalCost" to totalCost,
                "paidAmount" to 0.0,
                "supplierName" to "",
                "referenceNo" to if (sourceType == RawMaterialSourceType.DAILY_PRODUCTION) "AUTO-PROD" else "AUTO-QC",
                "usedFor" to usedForLabel.take(100),
                "notes" to perPieceNote.take(300),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existingOutSnap != null && existingOutSnap.exists()) {
                writeBatch.update(outRef, payloadCommon)
            } else {
                writeBatch.set(
                    outRef,
                    payloadCommon + mapOf(
                        "userId" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            finalIds.add(outRef.id)
            finalLinkMaps.add(
                link.copy(
                    materialNature = expectedNature.name,
                    deductedQty = deductedQty,
                    outEntryId = outRef.id
                ).toFirestoreMap(computedDeductedQty = deductedQty, entryId = outRef.id)
            )
        }

        previousLinkedIds
            .map { it.trim() }
            .filter { it.isNotEmpty() && it !in finalIds }
            .distinct()
            .forEach { staleId ->
                writeBatch.delete(rawCol.document(staleId))
            }

        return finalLinkMaps to finalIds
    }

    // --- Dec 2026 Production <-> Raw Material Auto-Balance (Dec 2026 ONLY; Jan 2027+ manual) ---

    data class Dec2026BulkSyncResult(
        val updatedBatchesCount: Int,
        val upsertedOutEntriesCount: Int,
        val deletedOutEntriesCount: Int
    )

    private data class Dec2026SyncContext(
        val savedItemsByLower: Map<String, SavedItem>,
        val historicalRecipesByLower: Map<String, List<RawMaterialLinkSpec>>,
        val balanceIndex: Map<String, RawMaterialBalanceSummary>,
        val qcRecordsByBatchId: Map<String, List<QcRecord>> = emptyMap()
    )

    private suspend fun loadDec2026SyncContext(
        userDoc: DocumentReference,
        itemOverrides: Map<String, List<RawMaterialLinkSpec>> = emptyMap()
    ): Dec2026SyncContext {
        val itemsSnap = getQuerySafe(userDoc.collection("items"))
        val savedItems = itemsSnap?.documents?.mapNotNull { doc ->
            doc.toObject(SavedItem::class.java)?.let { if (it.id.isBlank()) it.copy(id = doc.id) else it }
        }.orEmpty()
        val savedMap = savedItems.associateBy {
            ItemCatalogUtils.normalizeItemName(it.name).lowercase()
        }.toMutableMap()

        itemOverrides.forEach { (rawKey, rawLinks) ->
            val key = ItemCatalogUtils.normalizeItemName(rawKey).lowercase()
            if (key.isNotEmpty()) {
                val sanitized = Dec2026ProductionRawMaterialSync.sanitizeLinks(rawLinks)
                val existing = savedMap[key]
                if (existing != null) {
                    savedMap[key] = existing.copy(rawMaterialLinks = sanitized)
                } else if (sanitized.isNotEmpty()) {
                    savedMap[key] = SavedItem(
                        name = rawKey.trim().take(100),
                        nameLower = key,
                        rawMaterialLinks = sanitized
                    )
                }
            }
        }

        val dailySnap = getQuerySafe(userDoc.collection("dailyProductions"))
        val dailyLogs = dailySnap?.documents?.mapNotNull { doc ->
            doc.toObject(DailyProductionLog::class.java)?.let { if (it.id.isBlank()) it.copy(id = doc.id) else it }
        }.orEmpty()

        val qcSnap = getQuerySafe(userDoc.collection("qcRecords"))
        val qcRecords = qcSnap?.documents?.mapNotNull { doc ->
            doc.toObject(QcRecord::class.java)?.let { if (it.id.isBlank()) it.copy(id = doc.id) else it }
        }.orEmpty()

        val qcByBatch = mutableMapOf<String, MutableList<QcRecord>>()
        qcRecords.forEach { rec ->
            if (rec.id.startsWith(ProductionQcSyncHelper.QC_DOC_PREFIX)) {
                val body = rec.id.removePrefix(ProductionQcSyncHelper.QC_DOC_PREFIX)
                val splitIdx = body.lastIndexOf('_')
                if (splitIdx > 0) {
                    val bId = body.substring(0, splitIdx)
                    qcByBatch.getOrPut(bId) { mutableListOf() }.add(rec)
                }
            }
        }

        val historical = Dec2026ProductionRawMaterialSync.buildHistoricalRecipeIndex(dailyLogs, qcRecords)
        val balanceIndex = loadRawMaterialBalanceIndex(userDoc)
        return Dec2026SyncContext(
            savedItemsByLower = savedMap,
            historicalRecipesByLower = historical,
            balanceIndex = balanceIndex,
            qcRecordsByBatchId = qcByBatch
        )
    }

    private suspend fun syncDec2026BatchRawMaterialsInBatch(
        uid: String,
        userDoc: DocumentReference,
        writeBatch: com.google.firebase.firestore.WriteBatch,
        batch: ProductionBatch,
        linkedOrder: CustomerOrder?,
        context: Dec2026SyncContext,
        knownNewBatch: Boolean = false,
        qcHandledCountableItemsLowerOverride: Set<String>? = null
    ): List<String> {
        val rawCol = userDoc.collection("rawMaterialEntries")
        val existingBySourceSnap = if (knownNewBatch || batch.id.isBlank()) {
            null
        } else {
            getQuerySafe(rawCol.whereEqualTo("sourceId", batch.id))
        }
        val existingAutoDocsById = linkedMapOf<String, RawMaterialEntry>()
        existingBySourceSnap?.documents?.forEach { doc ->
            if (doc.id.startsWith("auto_dec26_") ||
                doc.getString("referenceNo") == Dec2026ProductionRawMaterialSync.AUTO_DEC26_REF
            ) {
                val parsed = doc.toObject(RawMaterialEntry::class.java)?.let {
                    if (it.id.isBlank()) it.copy(id = doc.id) else it
                } ?: RawMaterialEntry(id = doc.id)
                existingAutoDocsById[doc.id] = parsed
            }
        }
        if (!knownNewBatch) {
            batch.linkedRawMaterialIds
                .map { it.trim() }
                .filter { it.isNotBlank() && it !in existingAutoDocsById }
                .forEach { legacyId ->
                    val snap = getDocumentSafe(rawCol.document(legacyId))
                    if (snap != null && snap.exists()) {
                        val parsed = snap.toObject(RawMaterialEntry::class.java)?.let {
                            if (it.id.isBlank()) it.copy(id = snap.id) else it
                        } ?: RawMaterialEntry(id = snap.id)
                        existingAutoDocsById[snap.id] = parsed
                    }
                }
        }

        val qcHandledItemsLower = qcHandledCountableItemsLowerOverride
            ?: context.qcRecordsByBatchId[ProductionQcSyncHelper.sanitizeBatchIdForDoc(batch.id)]
                .orEmpty()
                .filter { it.qcPassedQty > 0.0 && it.rawMaterialLinks.isNotEmpty() }
                .map { ItemCatalogUtils.normalizeItemName(it.itemName).lowercase() }
                .toSet()

        val deductions = Dec2026ProductionRawMaterialSync.computeBatchDeductions(
            batch = batch,
            linkedOrder = linkedOrder,
            savedItemsByLower = context.savedItemsByLower,
            historicalRecipesByLower = context.historicalRecipesByLower,
            qcHandledCountableItemsLower = qcHandledItemsLower
        )

        val finalIds = mutableListOf<String>()
        deductions.forEach { ded ->
            val matchedBalance = context.balanceIndex[ded.materialKey]
            val avgUnitCost = (matchedBalance?.avgUnitCost ?: 0.0).coerceIn(0.0, 10_000_000.0)
            val totalCost = (ded.deductedQty * avgUnitCost).coerceIn(0.0, 100_000_000.0)
            val cleanCategory = matchedBalance?.materialCategory.orEmpty().take(60)
            val cleanSize = matchedBalance?.materialSize.orEmpty().take(60)
            val threshold = (matchedBalance?.lowStockThreshold ?: 0.0).coerceIn(0.0, 1_000_000.0)

            val outRef = rawCol.document(ded.docId)
            val existing = existingAutoDocsById[ded.docId]
            val payloadCommon = mapOf(
                "dateKey" to ded.dateKey,
                "entryType" to RawMaterialEntryType.OUT.name,
                "materialName" to ded.materialName,
                "materialNameLower" to ded.materialName.lowercase(),
                "materialCategory" to cleanCategory,
                "materialSize" to cleanSize,
                "materialNature" to ded.materialNature.name,
                "lowStockThreshold" to threshold,
                "sourceType" to RawMaterialSourceType.DAILY_PRODUCTION.name,
                "sourceId" to batch.id.take(128),
                "quantity" to ded.deductedQty,
                "unit" to ded.materialUnit,
                "unitCost" to avgUnitCost,
                "totalCost" to totalCost,
                "paidAmount" to 0.0,
                "supplierName" to "",
                "referenceNo" to Dec2026ProductionRawMaterialSync.AUTO_DEC26_REF,
                "usedFor" to ded.usedForLabel,
                "notes" to ded.notes,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existing != null) {
                writeBatch.update(outRef, payloadCommon)
            } else {
                writeBatch.set(
                    outRef,
                    payloadCommon + mapOf(
                        "userId" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            finalIds.add(ded.docId)
        }

        val finalSet = finalIds.toSet()
        existingAutoDocsById.keys
            .filter { it !in finalSet }
            .forEach { staleId ->
                writeBatch.delete(rawCol.document(staleId))
            }

        return finalIds
    }

    suspend fun syncDecember2026ProductionsToRawMaterials(
        userId: String,
        itemRecipes: Map<String, List<RawMaterialLinkSpec>> = emptyMap(),
        onDelayedFailure: ((Throwable) -> Unit)? = null
    ): Result<Dec2026BulkSyncResult> {
        val docPath = "users/$userId/productions"
        return try {
            val uid = requireMatchingUser(userId)
            val userDoc = db.collection("users").document(uid)

            val normalizedOverrides = linkedMapOf<String, List<RawMaterialLinkSpec>>()
            itemRecipes.forEach { (rawItemName, links) ->
                val cleanName = ItemCatalogUtils.normalizeItemName(rawItemName)
                if (cleanName.isNotEmpty()) {
                    normalizedOverrides[cleanName.lowercase()] = Dec2026ProductionRawMaterialSync.sanitizeLinks(links)
                }
            }

            val ctx = loadDec2026SyncContext(userDoc, itemOverrides = normalizedOverrides)
            val ordersSnap = getQuerySafe(userDoc.collection("orders"))
            val allOrders = ordersSnap?.documents?.mapNotNull { doc ->
                doc.toObject(CustomerOrder::class.java)?.let { if (it.id.isBlank()) it.copy(id = doc.id) else it }
            }.orEmpty()
            val ordersById = allOrders.associateBy { it.id }

            val prodsSnap = getQuerySafe(userDoc.collection("productions"))
            val allProds = prodsSnap?.documents?.mapNotNull { doc ->
                doc.toObject(ProductionBatch::class.java)?.let { if (it.id.isBlank()) it.copy(id = doc.id) else it }
            }.orEmpty()

            val rawSnap = getQuerySafe(userDoc.collection("rawMaterialEntries"))
            val existingAutoById = linkedMapOf<String, RawMaterialEntry>()
            val existingAutoByBatchId = linkedMapOf<String, MutableList<RawMaterialEntry>>()
            rawSnap?.documents?.forEach { doc ->
                if (doc.id.startsWith("auto_dec26_") ||
                    doc.getString("referenceNo") == Dec2026ProductionRawMaterialSync.AUTO_DEC26_REF
                ) {
                    val entry = doc.toObject(RawMaterialEntry::class.java)?.let {
                        if (it.id.isBlank()) it.copy(id = doc.id) else it
                    } ?: RawMaterialEntry(id = doc.id)
                    existingAutoById[entry.id] = entry
                    if (entry.sourceId.isNotBlank()) {
                        existingAutoByBatchId.getOrPut(entry.sourceId) { mutableListOf() }.add(entry)
                    }
                }
            }

            val writeOps = mutableListOf<(com.google.firebase.firestore.WriteBatch) -> Unit>()
            val itemsCol = userDoc.collection("items")
            itemRecipes.forEach { (rawItemName, links) ->
                val cleanName = ItemCatalogUtils.normalizeItemName(rawItemName)
                if (cleanName.isNotEmpty()) {
                    val cleanLinks = Dec2026ProductionRawMaterialSync.sanitizeLinks(links)
                    val catalogRef = itemsCol.document(ItemCatalogUtils.catalogDocId(cleanName))
                    val existingCatalog = getDocumentSafe(catalogRef)
                    val linksMaps = rawMaterialLinksToMaps(cleanLinks)
                    if (existingCatalog != null && existingCatalog.exists()) {
                        writeOps.add { wb ->
                            wb.update(
                                catalogRef,
                                mapOf(
                                    "rawMaterialLinks" to linksMaps,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        }
                    } else if (cleanLinks.isNotEmpty()) {
                        writeOps.add { wb ->
                            wb.set(
                                catalogRef,
                                mapOf(
                                    "userId" to uid,
                                    "name" to cleanName,
                                    "nameLower" to cleanName.lowercase(),
                                    "defaultSize" to "",
                                    "defaultBrandType" to "",
                                    "unit" to "pcs",
                                    "unitPrice" to 0.0,
                                    "defaultCostPrice" to 0.0,
                                    "defaultProfitPercent" to 0.0,
                                    "rawMaterialLinks" to linksMaps,
                                    "createdAt" to FieldValue.serverTimestamp(),
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        }
                    }
                }
            }

            val prodsCol = userDoc.collection("productions")
            val rawCol = userDoc.collection("rawMaterialEntries")
            var updatedBatches = 0
            var upsertedOuts = 0
            var deletedOuts = 0

            allProds.forEach { batch ->
                if (!Dec2026ProductionRawMaterialSync.isDecember2026DateKey(batch.dateKey)) return@forEach
                val linkedOrder = batch.orderId.takeIf { it.isNotBlank() }?.let { ordersById[it] }

                val updatedLines = if (batch.items.isNotEmpty()) {
                    batch.items.map { line ->
                        val lower = ItemCatalogUtils.normalizeItemName(line.itemName).lowercase()
                        val overrideLinks = normalizedOverrides[lower]
                        if (overrideLinks != null) line.copy(rawMaterialLinks = overrideLinks) else line
                    }
                } else {
                    batch.items
                }
                val batchOverride = if (batch.items.isEmpty()) {
                    normalizedOverrides[ItemCatalogUtils.normalizeItemName(batch.productName).lowercase()]
                } else {
                    null
                }
                val effectiveBatch = batch.copy(
                    items = updatedLines,
                    rawMaterialLinks = batchOverride ?: batch.rawMaterialLinks
                )

                val qcHandledItemsLower = ctx.qcRecordsByBatchId[
                    ProductionQcSyncHelper.sanitizeBatchIdForDoc(effectiveBatch.id)
                ].orEmpty()
                    .filter { it.qcPassedQty > 0.0 && it.rawMaterialLinks.isNotEmpty() }
                    .map { ItemCatalogUtils.normalizeItemName(it.itemName).lowercase() }
                    .toSet()

                val deductions = Dec2026ProductionRawMaterialSync.computeBatchDeductions(
                    batch = effectiveBatch,
                    linkedOrder = linkedOrder,
                    savedItemsByLower = ctx.savedItemsByLower,
                    historicalRecipesByLower = ctx.historicalRecipesByLower,
                    qcHandledCountableItemsLower = qcHandledItemsLower
                )
                val targetIds = deductions.map { it.docId }
                val targetIdSet = targetIds.toSet()

                deductions.forEach { ded ->
                    val existing = existingAutoById[ded.docId]
                    val needsWrite = existing == null ||
                        kotlin.math.abs(existing.quantity - ded.deductedQty) > 0.0005 ||
                        existing.dateKey != ded.dateKey ||
                        existing.usedFor != ded.usedForLabel ||
                        existing.notes != ded.notes
                    if (needsWrite) {
                        val matchedBalance = ctx.balanceIndex[ded.materialKey]
                        val avgUnitCost = (matchedBalance?.avgUnitCost ?: 0.0).coerceIn(0.0, 10_000_000.0)
                        val totalCost = (ded.deductedQty * avgUnitCost).coerceIn(0.0, 100_000_000.0)
                        val cleanCategory = matchedBalance?.materialCategory.orEmpty().take(60)
                        val cleanSize = matchedBalance?.materialSize.orEmpty().take(60)
                        val threshold = (matchedBalance?.lowStockThreshold ?: 0.0).coerceIn(0.0, 1_000_000.0)
                        val payloadCommon = mapOf(
                            "dateKey" to ded.dateKey,
                            "entryType" to RawMaterialEntryType.OUT.name,
                            "materialName" to ded.materialName,
                            "materialNameLower" to ded.materialName.lowercase(),
                            "materialCategory" to cleanCategory,
                            "materialSize" to cleanSize,
                            "materialNature" to ded.materialNature.name,
                            "lowStockThreshold" to threshold,
                            "sourceType" to RawMaterialSourceType.DAILY_PRODUCTION.name,
                            "sourceId" to batch.id.take(128),
                            "quantity" to ded.deductedQty,
                            "unit" to ded.materialUnit,
                            "unitCost" to avgUnitCost,
                            "totalCost" to totalCost,
                            "paidAmount" to 0.0,
                            "supplierName" to "",
                            "referenceNo" to Dec2026ProductionRawMaterialSync.AUTO_DEC26_REF,
                            "usedFor" to ded.usedForLabel,
                            "notes" to ded.notes,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                        val outRef = rawCol.document(ded.docId)
                        if (existing != null) {
                            writeOps.add { wb -> wb.update(outRef, payloadCommon) }
                        } else {
                            writeOps.add { wb ->
                                wb.set(
                                    outRef,
                                    payloadCommon + mapOf(
                                        "userId" to uid,
                                        "createdAt" to FieldValue.serverTimestamp()
                                    )
                                )
                            }
                        }
                        upsertedOuts++
                    }
                }

                val existingForBatchIds = buildSet {
                    existingAutoByBatchId[batch.id]?.forEach { add(it.id) }
                    batch.linkedRawMaterialIds.filter { it.isNotBlank() }.forEach { add(it) }
                }
                existingForBatchIds
                    .filter { it !in targetIdSet }
                    .forEach { staleId ->
                        writeOps.add { wb -> wb.delete(rawCol.document(staleId)) }
                        deletedOuts++
                    }

                val linesChanged = updatedLines != batch.items
                val batchLinksChanged = effectiveBatch.rawMaterialLinks != batch.rawMaterialLinks
                val linkedIdsChanged = targetIds != batch.linkedRawMaterialIds
                if (linesChanged || batchLinksChanged || linkedIdsChanged) {
                    val prodRef = prodsCol.document(batch.id)
                    val updates = mutableMapOf<String, Any>(
                        "linkedRawMaterialIds" to targetIds,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (linesChanged) {
                        updates["items"] = productionLineItemsToMaps(updatedLines)
                    }
                    if (batchLinksChanged) {
                        updates["rawMaterialLinks"] = rawMaterialLinksToMaps(effectiveBatch.rawMaterialLinks)
                    }
                    writeOps.add { wb -> wb.update(prodRef, updates) }
                    updatedBatches++
                }
            }

            if (writeOps.isNotEmpty()) {
                writeOps.chunked(350).forEach { chunk ->
                    val wb = db.batch()
                    chunk.forEach { op -> op(wb) }
                    wb.commit().awaitWrite(OperationType.UPDATE, docPath, onDelayedFailure)
                }
            }

            Result.success(
                Dec2026BulkSyncResult(
                    updatedBatchesCount = updatedBatches,
                    upsertedOutEntriesCount = upsertedOuts,
                    deletedOutEntriesCount = deletedOuts
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- Daily Production Pool CRUD & Atomic Consumption ---

    private suspend fun syncInlineQcForDailyProductionInBatch(
        uid: String,
        userDoc: DocumentReference,
        writeBatch: com.google.firebase.firestore.WriteBatch,
        logId: String,
        dateKey: String,
        customerName: String,
        itemName: String,
        itemSize: String,
        brandType: String,
        producedQty: Double,
        qcPassedQty: Double,
        packedQty: Double?,
        rejectedQty: Double?,
        unit: String,
        inspectorName: String,
        packBatchNo: String,
        notes: String,
        qcRawMaterialLinks: List<RawMaterialLinkSpec>,
        balanceIndex: Map<String, RawMaterialBalanceSummary>,
        knownNewLog: Boolean = false
    ) {
        val qcDocId = ProductionQcSyncHelper.buildDeterministicDailyProdQcDocId(logId)
        val qcCol = userDoc.collection("qcRecords")
        val rawCol = userDoc.collection("rawMaterialEntries")
        val qcRef = qcCol.document(qcDocId)
        val existingQc = if (!knownNewLog && logId.isNotBlank()) {
            getDocumentSafe(qcRef)?.toObject(QcRecord::class.java)?.let { rec ->
                if (rec.id.isBlank()) rec.copy(id = qcDocId) else rec
            }
        } else {
            null
        }
        val existingDispatched = (existingQc?.dispatchedQty ?: 0.0).coerceAtLeast(0.0)

        if (qcPassedQty <= 0.0) {
            if (existingQc != null) {
                require(existingDispatched <= 0.001) {
                    "QC qty for ${existingQc.itemName} cannot be cleared because ${DateKeyUtils.formatQty(existingDispatched)} ${existingQc.unit} is already dispatched."
                }
                val staleRmIds = (
                    existingQc.linkedRawMaterialIds +
                        existingQc.rawMaterialLinks.mapNotNull { it.outEntryId.takeIf(String::isNotBlank) }
                    ).filter { it.isNotBlank() }.distinct()
                staleRmIds.forEach { outId -> writeBatch.delete(rawCol.document(outId)) }
                val extraQuery = getQuerySafe(
                    rawCol.whereEqualTo("sourceType", RawMaterialSourceType.QC.name)
                        .whereEqualTo("sourceId", qcDocId)
                )
                extraQuery?.documents?.forEach { rDoc -> writeBatch.delete(rDoc.reference) }
                writeBatch.delete(qcRef)
            }
            return
        }

        val cleanQcPassed = qcPassedQty.coerceIn(0.001, 1_000_000.0)
        val resolvedPacked = (packedQty ?: cleanQcPassed).coerceIn(0.0, 1_000_000.0)
        require(resolvedPacked >= existingDispatched - 0.001) {
            "Packed qty (${DateKeyUtils.formatQty(resolvedPacked)}) cannot be less than already dispatched qty (${DateKeyUtils.formatQty(existingDispatched)})."
        }
        val safePacked = resolvedPacked.coerceAtLeast(existingDispatched)
        val safeDispatched = existingDispatched.coerceIn(0.0, safePacked)
        val resolvedRejected = (rejectedQty ?: (producedQty - cleanQcPassed).coerceAtLeast(0.0))
            .coerceIn(0.0, 1_000_000.0)
        val cleanCustomer = DailyProductionPoolCalculator.normalizeCustomerName(customerName)
        val cleanCustomerLower = DailyProductionPoolCalculator.normalizeCustomerKey(cleanCustomer)
        val cleanItem = ItemCatalogUtils.normalizeItemName(itemName)
        val cleanSize = ItemCatalogUtils.normalizeItemSize(itemSize)
        val cleanUnit = unit.trim().ifBlank { "pcs" }.take(20)
        val cleanBrand = ItemCatalogUtils.normalizeBrandType(brandType).ifBlank {
            if (cleanCustomer.isNotEmpty()) ItemCatalogUtils.BRANDED else ItemCatalogUtils.NON_BRANDED
        }

        val prevLinkedIds = existingQc?.let {
            (it.linkedRawMaterialIds + it.rawMaterialLinks.mapNotNull { l -> l.outEntryId.takeIf(String::isNotBlank) }).distinct()
        }.orEmpty()
        val countableOnlyLinks = qcRawMaterialLinks.filter { link ->
            val balKey = RawMaterialLedgerCalculator.normalizeMaterialKey(
                link.materialName,
                link.materialUnit.ifBlank { "pcs" }
            )
            val resolvedNature = balanceIndex[balKey]?.materialNature
                ?: RawMaterialClassificationHelper.inferNature(
                    name = link.materialName,
                    unit = link.materialUnit,
                    explicitNature = link.materialNature
                )
            resolvedNature == RawMaterialNature.COUNTABLE
        }
        val (linkMaps, linkedIds) = syncLinkedRawMaterialOutEntriesInBatch(
            uid = uid,
            userDoc = userDoc,
            writeBatch = writeBatch,
            sourceType = RawMaterialSourceType.QC,
            sourceId = qcDocId,
            dateKey = dateKey,
            usedForLabel = "QC: $cleanItem (${DateKeyUtils.formatQty(cleanQcPassed)} $cleanUnit)",
            baseQty = cleanQcPassed,
            expectedNature = RawMaterialNature.COUNTABLE,
            links = countableOnlyLinks,
            previousLinkedIds = prevLinkedIds,
            balanceIndex = balanceIndex
        )

        val commonFields = mapOf(
            "dateKey" to dateKey,
            "customerName" to cleanCustomer,
            "customerNameLower" to cleanCustomerLower,
            "itemName" to cleanItem,
            "itemNameLower" to cleanItem.lowercase(),
            "itemSize" to cleanSize,
            "brandType" to cleanBrand,
            "qcPassedQty" to cleanQcPassed,
            "packedQty" to safePacked,
            "rejectedQty" to resolvedRejected,
            "dispatchedQty" to safeDispatched,
            "unit" to cleanUnit,
            "inspectorName" to inspectorName.trim().take(60),
            "packBatchNo" to packBatchNo.trim().ifBlank {
                existingQc?.packBatchNo.orEmpty().ifBlank {
                    ProductionQcSyncHelper.buildQcPackBatchNo("", logId)
                }
            }.take(60),
            "notes" to notes.trim().take(300),
            "rawMaterialLinks" to linkMaps,
            "linkedRawMaterialIds" to linkedIds,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (existingQc != null) {
            writeBatch.update(qcRef, commonFields)
        } else {
            writeBatch.set(
                qcRef,
                commonFields + mapOf(
                    "userId" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
        }
    }

    suspend fun saveDailyProduction(
        userId: String,
        existingLog: DailyProductionLog?,
        dateKey: String,
        customerName: String,
        itemName: String,
        itemSize: String,
        brandType: String,
        producedQty: Double,
        usedQty: Double = existingLog?.usedQty ?: 0.0,
        qcPassedQty: Double = 0.0,
        packedQty: Double? = null,
        rejectedQty: Double? = null,
        unit: String,
        shiftOrLine: String,
        supervisor: String,
        packBatchNo: String = "",
        notes: String,
        rawMaterialLinks: List<RawMaterialLinkSpec> = emptyList(),
        qcRawMaterialLinks: List<RawMaterialLinkSpec> = emptyList(),
        onDelayedFailure: ((Throwable) -> Unit)? = null
    ): Result<Boolean> {
        var docPath = "users/$userId/dailyProductions"
        return try {
            val uid = requireMatchingUser(userId)
            val normalizedDateKey = validateDateKey(dateKey)
            val cleanBrand = ItemCatalogUtils.normalizeBrandType(brandType)
                .ifBlank { ItemCatalogUtils.BRANDED }
            require(
                cleanBrand == ItemCatalogUtils.BRANDED || cleanBrand == ItemCatalogUtils.NON_BRANDED
            ) { "Brand type must be Branded or Non Branded." }

            val cleanCustomer = DailyProductionPoolCalculator.normalizeCustomerName(customerName)
            val cleanCustomerLower = DailyProductionPoolCalculator.normalizeCustomerKey(cleanCustomer)
            if (cleanBrand == ItemCatalogUtils.BRANDED) {
                require(cleanCustomer.isNotEmpty()) { "Customer name is required for Branded daily production." }
            }

            val cleanItem = ItemCatalogUtils.normalizeItemName(itemName)
            require(cleanItem.isNotEmpty()) { "Item name is required." }
            val cleanItemLower = cleanItem.lowercase()
            val cleanSize = ItemCatalogUtils.normalizeItemSize(itemSize)
            val cleanUnit = unit.trim().ifBlank { "pcs" }.take(20)
            val cleanShift = shiftOrLine.trim().take(60)
            val cleanSupervisor = supervisor.trim().take(60)
            val cleanNotes = notes.trim().take(300)

            require(producedQty > 0.0 && producedQty <= 1_000_000.0) {
                "Produced quantity must be greater than 0."
            }
            require(qcPassedQty >= 0.0 && qcPassedQty <= 1_000_000.0) {
                "QC quantity must be between 0 and 1,000,000."
            }
            if (existingLog != null && existingLog.id.isNotBlank()) {
                require(producedQty >= existingLog.usedQty - 0.001) {
                    "Produced qty cannot be less than already used qty (${DateKeyUtils.formatQty(existingLog.usedQty)})."
                }
            }
            val safeUsedQty = usedQty.coerceIn(0.0, producedQty)

            val userDoc = db.collection("users").document(uid)
            val col = userDoc.collection("dailyProductions")
            val writeBatch = db.batch()

            // Save item to catalog only if it doesn't already exist so we don't clobber existing unitPrice
            val itemCatalogRef = userDoc.collection("items").document(ItemCatalogUtils.catalogDocId(cleanItem))
            val existingCatalogDoc = getDocumentSafe(itemCatalogRef)
            if (existingCatalogDoc == null || !existingCatalogDoc.exists()) {
                upsertSavedItemsInBatch(
                    uid = uid,
                    userDoc = userDoc,
                    batch = writeBatch,
                    entries = listOf(CatalogItemDraft(cleanItem, cleanSize, cleanBrand, cleanUnit, 0.0))
                )
            }

            val docRef = if (existingLog == null || existingLog.id.isBlank()) {
                col.document()
            } else {
                col.document(existingLog.id)
            }
            docPath = docRef.path

            val prevLinkedIds = existingLog?.let {
                (it.linkedRawMaterialIds + it.rawMaterialLinks.mapNotNull { l -> l.outEntryId.takeIf(String::isNotBlank) }).distinct()
            }.orEmpty()
            val needsBalanceIndex = rawMaterialLinks.isNotEmpty() ||
                qcRawMaterialLinks.isNotEmpty() ||
                prevLinkedIds.isNotEmpty() ||
                (existingLog != null)
            val balanceIndex = if (needsBalanceIndex) {
                loadRawMaterialBalanceIndex(userDoc)
            } else {
                emptyMap()
            }
            val usedForLabel = "$cleanItem (${DateKeyUtils.formatQty(producedQty)} $cleanUnit)"
            val (linkMaps, linkedIds) = syncLinkedRawMaterialOutEntriesInBatch(
                uid = uid,
                userDoc = userDoc,
                writeBatch = writeBatch,
                sourceType = RawMaterialSourceType.DAILY_PRODUCTION,
                sourceId = docRef.id,
                dateKey = normalizedDateKey,
                usedForLabel = usedForLabel,
                baseQty = producedQty,
                expectedNature = RawMaterialNature.UNCOUNTABLE,
                links = rawMaterialLinks,
                previousLinkedIds = prevLinkedIds,
                balanceIndex = balanceIndex
            )

            syncInlineQcForDailyProductionInBatch(
                uid = uid,
                userDoc = userDoc,
                writeBatch = writeBatch,
                logId = docRef.id,
                dateKey = normalizedDateKey,
                customerName = cleanCustomer,
                itemName = cleanItem,
                itemSize = cleanSize,
                brandType = cleanBrand,
                producedQty = producedQty,
                qcPassedQty = qcPassedQty,
                packedQty = packedQty,
                rejectedQty = rejectedQty,
                unit = cleanUnit,
                inspectorName = cleanSupervisor,
                packBatchNo = packBatchNo,
                notes = cleanNotes,
                qcRawMaterialLinks = qcRawMaterialLinks,
                balanceIndex = balanceIndex,
                knownNewLog = existingLog == null || existingLog.id.isBlank()
            )

            val synced = if (existingLog == null || existingLog.id.isBlank()) {
                writeBatch.set(
                    docRef,
                    mapOf(
                        "userId" to uid,
                        "dateKey" to normalizedDateKey,
                        "customerName" to cleanCustomer,
                        "customerNameLower" to cleanCustomerLower,
                        "itemName" to cleanItem,
                        "itemNameLower" to cleanItemLower,
                        "itemSize" to cleanSize,
                        "brandType" to cleanBrand,
                        "producedQty" to producedQty,
                        "usedQty" to safeUsedQty,
                        "unit" to cleanUnit,
                        "shiftOrLine" to cleanShift,
                        "supervisor" to cleanSupervisor,
                        "notes" to cleanNotes,
                        "rawMaterialLinks" to linkMaps,
                        "linkedRawMaterialIds" to linkedIds,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                writeBatch.commit().awaitWrite(OperationType.CREATE, docPath, onDelayedFailure)
            } else {
                writeBatch.update(
                    docRef,
                    mapOf(
                        "dateKey" to normalizedDateKey,
                        "customerName" to cleanCustomer,
                        "customerNameLower" to cleanCustomerLower,
                        "itemName" to cleanItem,
                        "itemNameLower" to cleanItemLower,
                        "itemSize" to cleanSize,
                        "brandType" to cleanBrand,
                        "producedQty" to producedQty,
                        "usedQty" to safeUsedQty,
                        "unit" to cleanUnit,
                        "shiftOrLine" to cleanShift,
                        "supervisor" to cleanSupervisor,
                        "notes" to cleanNotes,
                        "rawMaterialLinks" to linkMaps,
                        "linkedRawMaterialIds" to linkedIds,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                writeBatch.commit().awaitWrite(OperationType.UPDATE, docPath, onDelayedFailure)
            }
            Result.success(synced)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (existingLog == null) OperationType.CREATE else OperationType.UPDATE,
                docPath
            )
            Result.failure(e)
        }
    }

    suspend fun saveDailyProductionBatch(
        userId: String,
        dateKey: String,
        items: List<DailyProductionBatchItemInput>,
        shiftOrLine: String,
        supervisor: String,
        packBatchNo: String = "",
        notes: String,
        onDelayedFailure: ((Throwable) -> Unit)? = null
    ): Result<Boolean> {
        var docPath = "users/$userId/dailyProductions"
        return try {
            val uid = requireMatchingUser(userId)
            val normalizedDateKey = validateDateKey(dateKey)
            require(items.isNotEmpty()) { "Add at least 1 daily production item." }
            require(items.size <= 50) { "Maximum 50 items can be saved in one batch." }

            val cleanShift = shiftOrLine.trim().take(60)
            val cleanSupervisor = supervisor.trim().take(60)
            val cleanPackBatchNo = packBatchNo.trim().take(60)
            val cleanNotes = notes.trim().take(300)

            data class SanitizedDailyItem(
                val cleanCustomer: String,
                val cleanCustomerLower: String,
                val cleanItem: String,
                val cleanItemLower: String,
                val cleanSize: String,
                val cleanBrand: String,
                val producedQty: Double,
                val qcPassedQty: Double,
                val packedQty: Double?,
                val rejectedQty: Double?,
                val cleanUnit: String,
                val rawMaterialLinks: List<RawMaterialLinkSpec>,
                val qcRawMaterialLinks: List<RawMaterialLinkSpec>
            )

            val sanitized = items.mapIndexed { idx, raw ->
                val cleanBrand = ItemCatalogUtils.normalizeBrandType(raw.brandType)
                    .ifBlank { ItemCatalogUtils.BRANDED }
                require(
                    cleanBrand == ItemCatalogUtils.BRANDED || cleanBrand == ItemCatalogUtils.NON_BRANDED
                ) { "Item #${idx + 1}: Brand type must be Branded or Non Branded." }

                val cleanCustomer = DailyProductionPoolCalculator.normalizeCustomerName(raw.customerName)
                val cleanCustomerLower = DailyProductionPoolCalculator.normalizeCustomerKey(cleanCustomer)
                if (cleanBrand == ItemCatalogUtils.BRANDED) {
                    require(cleanCustomer.isNotEmpty()) {
                        "Item #${idx + 1}: Customer name is required for Branded production."
                    }
                }

                val cleanItem = ItemCatalogUtils.normalizeItemName(raw.itemName)
                require(cleanItem.isNotEmpty()) { "Item #${idx + 1}: Item name is required." }
                require(raw.producedQty > 0.0 && raw.producedQty <= 1_000_000.0) {
                    "Item #${idx + 1}: Produced quantity must be greater than 0."
                }
                require(raw.qcPassedQty >= 0.0 && raw.qcPassedQty <= 1_000_000.0) {
                    "Item #${idx + 1}: QC quantity must be 0 or more."
                }
                SanitizedDailyItem(
                    cleanCustomer = cleanCustomer,
                    cleanCustomerLower = cleanCustomerLower,
                    cleanItem = cleanItem,
                    cleanItemLower = cleanItem.lowercase(),
                    cleanSize = ItemCatalogUtils.normalizeItemSize(raw.itemSize),
                    cleanBrand = cleanBrand,
                    producedQty = raw.producedQty,
                    qcPassedQty = raw.qcPassedQty,
                    packedQty = raw.packedQty,
                    rejectedQty = raw.rejectedQty,
                    cleanUnit = raw.unit.trim().ifBlank { "pcs" }.take(20),
                    rawMaterialLinks = raw.rawMaterialLinks,
                    qcRawMaterialLinks = raw.qcRawMaterialLinks
                )
            }

            val userDoc = db.collection("users").document(uid)
            val col = userDoc.collection("dailyProductions")
            val writeBatch = db.batch()

            // Deduplicate missing catalog entries so existing item unitPrice is preserved and WriteBatch has no duplicate writes
            val missingCatalogEntries = mutableListOf<CatalogItemDraft>()
            val checkedCatalogIds = mutableSetOf<String>()
            for (entry in sanitized) {
                val catalogDocId = ItemCatalogUtils.catalogDocId(entry.cleanItem)
                if (checkedCatalogIds.add(catalogDocId)) {
                    val itemRef = userDoc.collection("items").document(catalogDocId)
                    val existingDoc = getDocumentSafe(itemRef)
                    if (existingDoc == null || !existingDoc.exists()) {
                        missingCatalogEntries.add(
                            CatalogItemDraft(
                                name = entry.cleanItem,
                                defaultSize = entry.cleanSize,
                                defaultBrandType = entry.cleanBrand,
                                unit = entry.cleanUnit,
                                unitPrice = 0.0
                            )
                        )
                    }
                }
            }
            if (missingCatalogEntries.isNotEmpty()) {
                upsertSavedItemsInBatch(
                    uid = uid,
                    userDoc = userDoc,
                    batch = writeBatch,
                    entries = missingCatalogEntries
                )
            }

            val hasAnyLinks = sanitized.any { it.rawMaterialLinks.isNotEmpty() || it.qcRawMaterialLinks.isNotEmpty() }
            val balanceIndex = if (hasAnyLinks) loadRawMaterialBalanceIndex(userDoc) else emptyMap()

            for (entry in sanitized) {
                val docRef = col.document()
                docPath = docRef.path
                val usedForLabel = "${entry.cleanItem} (${DateKeyUtils.formatQty(entry.producedQty)} ${entry.cleanUnit})"
                val (linkMaps, linkedIds) = syncLinkedRawMaterialOutEntriesInBatch(
                    uid = uid,
                    userDoc = userDoc,
                    writeBatch = writeBatch,
                    sourceType = RawMaterialSourceType.DAILY_PRODUCTION,
                    sourceId = docRef.id,
                    dateKey = normalizedDateKey,
                    usedForLabel = usedForLabel,
                    baseQty = entry.producedQty,
                    expectedNature = RawMaterialNature.UNCOUNTABLE,
                    links = entry.rawMaterialLinks,
                    previousLinkedIds = emptyList(),
                    balanceIndex = balanceIndex
                )
                writeBatch.set(
                    docRef,
                    mapOf(
                        "userId" to uid,
                        "dateKey" to normalizedDateKey,
                        "customerName" to entry.cleanCustomer,
                        "customerNameLower" to entry.cleanCustomerLower,
                        "itemName" to entry.cleanItem,
                        "itemNameLower" to entry.cleanItemLower,
                        "itemSize" to entry.cleanSize,
                        "brandType" to entry.cleanBrand,
                        "producedQty" to entry.producedQty,
                        "usedQty" to 0.0,
                        "unit" to entry.cleanUnit,
                        "shiftOrLine" to cleanShift,
                        "supervisor" to cleanSupervisor,
                        "notes" to cleanNotes,
                        "rawMaterialLinks" to linkMaps,
                        "linkedRawMaterialIds" to linkedIds,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (entry.qcPassedQty > 0.0) {
                    syncInlineQcForDailyProductionInBatch(
                        uid = uid,
                        userDoc = userDoc,
                        writeBatch = writeBatch,
                        logId = docRef.id,
                        dateKey = normalizedDateKey,
                        customerName = entry.cleanCustomer,
                        itemName = entry.cleanItem,
                        itemSize = entry.cleanSize,
                        brandType = entry.cleanBrand,
                        producedQty = entry.producedQty,
                        qcPassedQty = entry.qcPassedQty,
                        packedQty = entry.packedQty,
                        rejectedQty = entry.rejectedQty,
                        unit = entry.cleanUnit,
                        inspectorName = cleanSupervisor,
                        packBatchNo = cleanPackBatchNo,
                        notes = cleanNotes,
                        qcRawMaterialLinks = entry.qcRawMaterialLinks,
                        balanceIndex = balanceIndex,
                        knownNewLog = true
                    )
                }
            }

            val synced = writeBatch.commit().awaitWrite(OperationType.CREATE, docPath, onDelayedFailure)
            Result.success(synced)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteDailyProduction(userId: String, logId: String): Result<Unit> {
        var docPath = "users/$userId/dailyProductions/$logId"
        return try {
            val uid = requireMatchingUser(userId)
            require(logId.isNotBlank()) { "Daily production ID is required." }
            val userDoc = db.collection("users").document(uid)
            val docRef = userDoc.collection("dailyProductions").document(logId)
            docPath = docRef.path
            val existingLog = getDocumentSafe(docRef)?.toObject(DailyProductionLog::class.java)
            val qcDocId = ProductionQcSyncHelper.buildDeterministicDailyProdQcDocId(logId)
            val qcRef = userDoc.collection("qcRecords").document(qcDocId)
            val existingQc = getDocumentSafe(qcRef)?.toObject(QcRecord::class.java)
            if (existingQc != null && existingQc.dispatchedQty > 0.001) {
                throw IllegalArgumentException(
                    "Cannot delete: ${DateKeyUtils.formatQty(existingQc.dispatchedQty)} ${existingQc.unit} from linked QC stock is already dispatched."
                )
            }

            val writeBatch = db.batch()
            val rawCol = userDoc.collection("rawMaterialEntries")
            val linkedIds = (
                existingLog?.linkedRawMaterialIds.orEmpty() +
                    existingLog?.rawMaterialLinks.orEmpty().mapNotNull { it.outEntryId.takeIf(String::isNotBlank) }
                ).filter { it.isNotBlank() }.toMutableSet()
            val queriedLinked = getQuerySafe(
                rawCol.whereEqualTo("sourceType", RawMaterialSourceType.DAILY_PRODUCTION.name)
                    .whereEqualTo("sourceId", logId)
            )
            queriedLinked?.documents?.forEach { linkedIds.add(it.id) }

            if (existingQc != null) {
                existingQc.linkedRawMaterialIds.filter { it.isNotBlank() }.forEach { linkedIds.add(it) }
                existingQc.rawMaterialLinks.mapNotNull { it.outEntryId.takeIf(String::isNotBlank) }.forEach { linkedIds.add(it) }
                val queriedQcLinked = getQuerySafe(
                    rawCol.whereEqualTo("sourceType", RawMaterialSourceType.QC.name)
                        .whereEqualTo("sourceId", qcDocId)
                )
                queriedQcLinked?.documents?.forEach { linkedIds.add(it.id) }
                writeBatch.delete(qcRef)
            }

            linkedIds.forEach { outId -> writeBatch.delete(rawCol.document(outId)) }
            writeBatch.delete(docRef)
            writeBatch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun applyDailyProductionConsumptionsInBatch(
        userDoc: DocumentReference,
        writeBatch: com.google.firebase.firestore.WriteBatch,
        consumptions: List<DailyProductionConsumption>,
        excludedDocIds: Set<String> = emptySet()
    ): Set<String> {
        val valid = consumptions.filter { it.itemName.trim().isNotEmpty() && it.qtyToUse > 0.001 }
        if (valid.isEmpty()) return emptySet()

        val snap = getQuerySafe(userDoc.collection("dailyProductions")) ?: return emptySet()
        val docs = snap.documents
        if (docs.isEmpty()) return emptySet()

        val docSnapById = docs.associateBy { it.id }
        val logById = docs.mapNotNull { doc ->
            doc.toObject(DailyProductionLog::class.java)?.let { doc.id to it }
        }.toMap()
        if (logById.isEmpty()) return emptySet()

        val addedUsedByDocId = mutableMapOf<String, Double>()

        valid.forEach { req ->
            val targetItemLower = ItemCatalogUtils.normalizeItemName(req.itemName).lowercase()
            if (targetItemLower.isEmpty()) return@forEach
            val targetBrand = ItemCatalogUtils.normalizeBrandType(req.brandType)
            val targetCustLower = DailyProductionPoolCalculator.normalizeCustomerKey(req.customerName)

            val candidates = logById.values.filter { log ->
                if (log.id in excludedDocIds) return@filter false
                val alreadyTaken = addedUsedByDocId[log.id] ?: 0.0
                val avail = (log.producedQty - (log.usedQty + alreadyTaken)).coerceAtLeast(0.0)
                if (avail <= 0.001) return@filter false
                if (ItemCatalogUtils.normalizeItemName(log.itemName).lowercase() != targetItemLower) {
                    return@filter false
                }
                when (targetBrand) {
                    ItemCatalogUtils.NON_BRANDED -> log.isNonBranded
                    ItemCatalogUtils.BRANDED -> {
                        !log.isNonBranded &&
                            (targetCustLower.isEmpty() ||
                                DailyProductionPoolCalculator.normalizeCustomerKey(log.customerName) == targetCustLower)
                    }
                    else -> {
                        if (log.isNonBranded) {
                            true
                        } else {
                            targetCustLower.isNotEmpty() &&
                                DailyProductionPoolCalculator.normalizeCustomerKey(log.customerName) == targetCustLower
                        }
                    }
                }
            }.sortedWith(
                compareBy<DailyProductionLog> {
                    if (!req.preferredLogId.isNullOrBlank() && it.id == req.preferredLogId) 0 else 1
                }
                    .thenBy { if (!it.isNonBranded) 0 else 1 }
                    .thenBy { it.dateKey }
                    .thenBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                    .thenBy { it.id }
            )

            var need = req.qtyToUse.coerceAtLeast(0.0)
            for (log in candidates) {
                if (need <= 0.001) break
                val alreadyTaken = addedUsedByDocId[log.id] ?: 0.0
                val avail = (log.producedQty - (log.usedQty + alreadyTaken)).coerceAtLeast(0.0)
                if (avail <= 0.001) continue
                val take = minOf(need, avail)
                addedUsedByDocId[log.id] = alreadyTaken + take
                need -= take
            }
        }

        val writtenIds = linkedSetOf<String>()
        addedUsedByDocId.forEach { (docId, addedTake) ->
            val log = logById[docId] ?: return@forEach
            val docSnap = docSnapById[docId] ?: return@forEach
            val finalUsed = (log.usedQty + addedTake).coerceIn(0.0, log.producedQty)
            if (finalUsed > log.usedQty + 0.0001) {
                writeBatch.update(
                    docSnap.reference,
                    mapOf(
                        "usedQty" to finalUsed,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                writtenIds.add(docId)
            }
        }
        return writtenIds
    }

    private suspend fun syncExcessProductionToDailyPoolInBatch(
        uid: String,
        userDoc: DocumentReference,
        writeBatch: com.google.firebase.firestore.WriteBatch,
        batchId: String,
        dateKey: String,
        customerName: String,
        productName: String,
        batchCode: String,
        targetQty: Double,
        producedQty: Double,
        deliveredQty: Double,
        unit: String,
        shiftOrLine: String,
        supervisor: String,
        items: List<ProductionLineItem>,
        previousItems: List<ProductionLineItem> = emptyList(),
        previousBatchHadExcess: Boolean = false,
        knownNewBatch: Boolean = false,
        alreadyWrittenDocIds: Set<String> = emptySet()
    ): List<ExcessProductionEntry> {
        val targets = ExcessProductionCarryoverCalculator.calculateSyncTargets(
            batchId = batchId,
            productName = productName,
            customerName = customerName,
            targetQty = targetQty,
            producedQty = producedQty,
            deliveredQty = deliveredQty,
            unit = unit,
            items = items,
            previousItems = previousItems
        )
        if (targets.isEmpty()) return emptyList()

        val hasPositiveExcess = targets.any { it.excessQty > 0.001 }
        if (!hasPositiveExcess && (knownNewBatch || !previousBatchHadExcess)) {
            return emptyList()
        }

        val col = userDoc.collection("dailyProductions")
        val cleanShift = shiftOrLine.trim().take(60)
        val cleanSupervisor = supervisor.trim().take(60)
        val noteHeader = if (batchCode.trim().isNotBlank()) {
            "Auto excess from ${batchCode.trim()}"
        } else {
            "Auto excess from production"
        }
        val cleanNotes = (
            "$noteHeader • Order ${DateKeyUtils.formatQty(targetQty)}, " +
                "Prod ${DateKeyUtils.formatQty(producedQty)}, " +
                "Deliv ${DateKeyUtils.formatQty(deliveredQty)}"
            ).take(300)

        targets.forEach { entry ->
            if (entry.docId in alreadyWrittenDocIds) return@forEach
            if (entry.excessQty <= 0.001 && (knownNewBatch || !previousBatchHadExcess)) {
                return@forEach
            }

            val docRef = col.document(entry.docId)
            val existingDoc = if (knownNewBatch) null else getDocumentSafe(docRef)
            val exists = existingDoc != null && existingDoc.exists()
            val existingUsed = if (existingDoc != null && exists) {
                (existingDoc.getDouble("usedQty") ?: 0.0).coerceAtLeast(0.0)
            } else {
                0.0
            }

            if (entry.excessQty <= 0.001) {
                if (exists) {
                    if (existingUsed <= 0.001) {
                        writeBatch.delete(docRef)
                    } else {
                        val clamped = existingUsed.coerceIn(0.001, 1_000_000.0)
                        writeBatch.update(
                            docRef,
                            mapOf(
                                "dateKey" to dateKey,
                                "customerName" to entry.customerName,
                                "customerNameLower" to entry.customerNameLower,
                                "itemName" to entry.itemName,
                                "itemNameLower" to entry.itemNameLower,
                                "itemSize" to entry.itemSize,
                                "brandType" to entry.brandType,
                                "producedQty" to clamped,
                                "usedQty" to clamped,
                                "unit" to entry.unit,
                                "shiftOrLine" to cleanShift,
                                "supervisor" to cleanSupervisor,
                                "notes" to cleanNotes,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
            } else {
                val finalProduced = maxOf(entry.excessQty, existingUsed).coerceIn(0.001, 1_000_000.0)
                val safeUsed = existingUsed.coerceIn(0.0, finalProduced)
                if (!exists) {
                    writeBatch.set(
                        docRef,
                        mapOf(
                            "userId" to uid,
                            "dateKey" to dateKey,
                            "customerName" to entry.customerName,
                            "customerNameLower" to entry.customerNameLower,
                            "itemName" to entry.itemName,
                            "itemNameLower" to entry.itemNameLower,
                            "itemSize" to entry.itemSize,
                            "brandType" to entry.brandType,
                            "producedQty" to finalProduced,
                            "usedQty" to safeUsed,
                            "unit" to entry.unit,
                            "shiftOrLine" to cleanShift,
                            "supervisor" to cleanSupervisor,
                            "notes" to cleanNotes,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    writeBatch.update(
                        docRef,
                        mapOf(
                            "dateKey" to dateKey,
                            "customerName" to entry.customerName,
                            "customerNameLower" to entry.customerNameLower,
                            "itemName" to entry.itemName,
                            "itemNameLower" to entry.itemNameLower,
                            "itemSize" to entry.itemSize,
                            "brandType" to entry.brandType,
                            "producedQty" to finalProduced,
                            "usedQty" to safeUsed,
                            "unit" to entry.unit,
                            "shiftOrLine" to cleanShift,
                            "supervisor" to cleanSupervisor,
                            "notes" to cleanNotes,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
        }
        return targets.filter { it.excessQty > 0.001 }
    }

    private suspend fun syncInlineQcForProductionBatchInBatch(
        uid: String,
        userDoc: DocumentReference,
        writeBatch: com.google.firebase.firestore.WriteBatch,
        batchId: String,
        dateKey: String,
        customerName: String,
        batchCode: String,
        supervisor: String,
        notes: String,
        qcLines: List<ProductionQcLineInput>,
        balanceIndex: Map<String, RawMaterialBalanceSummary>,
        knownNewBatch: Boolean = false
    ) {
        val qcCol = userDoc.collection("qcRecords")
        val rawCol = userDoc.collection("rawMaterialEntries")
        val docPrefix = ProductionQcSyncHelper.buildDeterministicQcDocPrefix(batchId)
        val existingById = linkedMapOf<String, QcRecord>()
        if (!knownNewBatch && batchId.isNotBlank()) {
            val snap = getQuerySafe(
                qcCol.whereGreaterThanOrEqualTo(FieldPath.documentId(), docPrefix)
                    .whereLessThan(FieldPath.documentId(), "$docPrefix\uf8ff")
            )
            snap?.documents?.forEach { doc ->
                doc.toObject(QcRecord::class.java)?.let { rec ->
                    existingById[doc.id] = if (rec.id.isBlank()) rec.copy(id = doc.id) else rec
                }
            }
        }

        val cleanCustomer = DailyProductionPoolCalculator.normalizeCustomerName(customerName)
        val cleanCustomerLower = DailyProductionPoolCalculator.normalizeCustomerKey(cleanCustomer)
        val packBatchNo = ProductionQcSyncHelper.buildQcPackBatchNo(batchCode, batchId)
        val activeIds = mutableSetOf<String>()

        qcLines.forEachIndexed { fallbackIdx, line ->
            if (line.qcQty <= 0.0) return@forEachIndexed
            val cleanItem = ItemCatalogUtils.normalizeItemName(line.itemName)
            if (cleanItem.isEmpty()) return@forEachIndexed
            val qcPassedQty = line.qcQty.coerceIn(0.001, 1_000_000.0)
            val lineIdx = line.lineIndex.takeIf { it >= 0 } ?: fallbackIdx
            val qcDocId = ProductionQcSyncHelper.buildDeterministicQcDocId(batchId, lineIdx)
            val existingQc = existingById[qcDocId]
            val existingDispatched = (existingQc?.dispatchedQty ?: 0.0).coerceAtLeast(0.0)
            val packedQty = maxOf(qcPassedQty, existingDispatched).coerceIn(0.0, 1_000_000.0)
            val rejectedQty = (line.producedQty - qcPassedQty).coerceIn(0.0, 1_000_000.0)
            val cleanBrand = ProductionQcSyncHelper.resolveBrandType(line.brandType, cleanCustomer)
            val cleanUnit = line.unit.trim().ifBlank { "pcs" }.take(20)
            val cleanSize = ItemCatalogUtils.normalizeItemSize(line.itemSize)
            val qcRef = qcCol.document(qcDocId)

            val prevLinkedIds = existingQc?.let {
                (it.linkedRawMaterialIds + it.rawMaterialLinks.mapNotNull { l -> l.outEntryId.takeIf(String::isNotBlank) }).distinct()
            }.orEmpty()
            val countableOnlyLinks = line.rawMaterialLinks.filter { link ->
                val balKey = RawMaterialLedgerCalculator.normalizeMaterialKey(
                    link.materialName,
                    link.materialUnit.ifBlank { "pcs" }
                )
                val resolvedNature = balanceIndex[balKey]?.materialNature
                    ?: RawMaterialClassificationHelper.inferNature(
                        name = link.materialName,
                        unit = link.materialUnit,
                        explicitNature = link.materialNature
                    )
                resolvedNature == RawMaterialNature.COUNTABLE
            }
            val (linkMaps, linkedIds) = syncLinkedRawMaterialOutEntriesInBatch(
                uid = uid,
                userDoc = userDoc,
                writeBatch = writeBatch,
                sourceType = RawMaterialSourceType.QC,
                sourceId = qcDocId,
                dateKey = dateKey,
                usedForLabel = "QC: $cleanItem (${DateKeyUtils.formatQty(qcPassedQty)} $cleanUnit)",
                baseQty = qcPassedQty,
                expectedNature = RawMaterialNature.COUNTABLE,
                links = countableOnlyLinks,
                previousLinkedIds = prevLinkedIds,
                balanceIndex = balanceIndex
            )

            val commonFields = mapOf(
                "dateKey" to dateKey,
                "customerName" to cleanCustomer,
                "customerNameLower" to cleanCustomerLower,
                "itemName" to cleanItem,
                "itemNameLower" to cleanItem.lowercase(),
                "itemSize" to cleanSize,
                "brandType" to cleanBrand,
                "qcPassedQty" to qcPassedQty,
                "packedQty" to packedQty,
                "rejectedQty" to rejectedQty,
                "dispatchedQty" to existingDispatched.coerceIn(0.0, packedQty),
                "unit" to cleanUnit,
                "inspectorName" to supervisor.trim().take(60),
                "packBatchNo" to packBatchNo,
                "notes" to notes.trim().take(300),
                "rawMaterialLinks" to linkMaps,
                "linkedRawMaterialIds" to linkedIds,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existingQc != null) {
                writeBatch.update(qcRef, commonFields)
            } else {
                writeBatch.set(
                    qcRef,
                    commonFields + mapOf(
                        "userId" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            activeIds.add(qcDocId)
        }

        existingById.forEach { (staleQcId, staleRec) ->
            if (staleQcId !in activeIds) {
                require(staleRec.dispatchedQty <= 0.001) {
                    "QC qty for ${staleRec.itemName} cannot be cleared because ${DateKeyUtils.formatQty(staleRec.dispatchedQty)} ${staleRec.unit} is already dispatched."
                }
                val staleRmIds = (
                    staleRec.linkedRawMaterialIds +
                        staleRec.rawMaterialLinks.mapNotNull { it.outEntryId.takeIf(String::isNotBlank) }
                    ).filter { it.isNotBlank() }.distinct()
                staleRmIds.forEach { rmId ->
                    writeBatch.delete(rawCol.document(rmId))
                }
                val extraQuery = getQuerySafe(
                    rawCol.whereEqualTo("sourceType", RawMaterialSourceType.QC.name)
                        .whereEqualTo("sourceId", staleQcId)
                )
                extraQuery?.documents?.forEach { rDoc ->
                    writeBatch.delete(rDoc.reference)
                }
                writeBatch.delete(qcCol.document(staleQcId))
            }
        }
    }

    suspend fun saveProduction(
        userId: String,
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
        items: List<ProductionLineItem> = emptyList(),
        unitPrice: Double = existingBatch?.unitPrice ?: 0.0,
        customerName: String = existingBatch?.customerName.orEmpty(),
        dailyProdConsumptions: List<DailyProductionConsumption> = emptyList(),
        rawMaterialLinks: List<RawMaterialLinkSpec> = existingBatch?.rawMaterialLinks.orEmpty(),
        syncInlineQc: Boolean = false,
        qcLines: List<ProductionQcLineInput> = emptyList(),
        onDelayedFailure: ((Throwable) -> Unit)? = null
    ): Result<Boolean> {
        var docPath = "users/$userId/productions"
        return try {
            val uid = requireMatchingUser(userId)
            val normalizedDateKey = validateDateKey(dateKey)
            val cleanProduct = productName.trim().take(100)
            val cleanBatch = batchCode.trim().take(40)
            val cleanUnit = unit.trim().ifBlank { "pcs" }.take(20)
            val cleanShift = shiftOrLine.trim().take(60)
            val cleanSupervisor = supervisor.trim().take(60)
            val cleanNotes = rawMaterialNotes.trim().take(300)
            val cleanUnitPrice = unitPrice.coerceIn(0.0, 10_000_000.0)
            val cleanBatchLinks = Dec2026ProductionRawMaterialSync.sanitizeLinks(rawMaterialLinks)

            require(cleanProduct.isNotEmpty()) { "Product name is required." }
            require(targetQty > 0.0 && targetQty <= 1_000_000.0) { "Target quantity must be greater than 0." }
            require(producedQty >= 0.0 && producedQty <= 1_000_000.0) { "Produced quantity must be 0 or more." }

            val preservedItems = if (existingBatch != null) {
                val prevByName = existingBatch.items.associateBy { it.itemName.trim().lowercase() }
                items.mapIndexed { idx, line ->
                    val prev = prevByName[line.itemName.trim().lowercase()] ?: existingBatch.items.getOrNull(idx)
                    val resolvedLinks = Dec2026ProductionRawMaterialSync.sanitizeLinks(
                        line.rawMaterialLinks.ifEmpty { prev?.rawMaterialLinks.orEmpty() }
                    )
                    line.copy(
                        deliveredQty = prev?.deliveredQty ?: line.deliveredQty,
                        rawMaterialLinks = resolvedLinks
                    )
                }
            } else {
                items.map { line ->
                    line.copy(rawMaterialLinks = Dec2026ProductionRawMaterialSync.sanitizeLinks(line.rawMaterialLinks))
                }
            }
            val itemsMap = productionLineItemsToMaps(preservedItems)

            val userDoc = db.collection("users").document(uid)
            val col = userDoc.collection("productions")
            val catalogEntries = buildList {
                if (preservedItems.isNotEmpty()) {
                    preservedItems.filter { !it.gift }.forEach {
                        val linksForCatalog = it.rawMaterialLinks.ifEmpty {
                            if (preservedItems.size == 1) cleanBatchLinks else emptyList()
                        }
                        add(
                            CatalogItemDraft(
                                name = it.itemName,
                                defaultSize = it.itemSize,
                                defaultBrandType = it.brandType,
                                unit = it.unit,
                                unitPrice = it.unitPrice,
                                rawMaterialLinks = linksForCatalog.takeIf { l -> l.isNotEmpty() }
                            )
                        )
                    }
                } else {
                    add(
                        CatalogItemDraft(
                            name = cleanProduct,
                            defaultSize = "",
                            defaultBrandType = "",
                            unit = cleanUnit,
                            unitPrice = cleanUnitPrice,
                            rawMaterialLinks = cleanBatchLinks.takeIf { it.isNotEmpty() }
                        )
                    )
                }
            }
            val dec26Overrides = buildMap<String, List<RawMaterialLinkSpec>> {
                preservedItems.forEach { line ->
                    val links = line.rawMaterialLinks.ifEmpty {
                        if (preservedItems.size == 1) cleanBatchLinks else emptyList()
                    }
                    if (links.isNotEmpty()) {
                        put(ItemCatalogUtils.normalizeItemName(line.itemName).lowercase(), links)
                    }
                }
                if (preservedItems.isEmpty() && cleanBatchLinks.isNotEmpty()) {
                    put(ItemCatalogUtils.normalizeItemName(cleanProduct).lowercase(), cleanBatchLinks)
                }
            }
            val isDec26OrHadLinked = Dec2026ProductionRawMaterialSync.isDecember2026DateKey(normalizedDateKey) ||
                !existingBatch?.linkedRawMaterialIds.isNullOrEmpty()
            val dec26Ctx = if (isDec26OrHadLinked) {
                loadDec2026SyncContext(userDoc, itemOverrides = dec26Overrides)
            } else null

            if (existingBatch == null || existingBatch.id.isBlank()) {
                val initialRuns = buildList {
                    if (preservedItems.isNotEmpty()) {
                        preservedItems.filter { it.producedQty > 0.0 }.forEach { line ->
                            add(
                                ProductionRunEntry(
                                    runDate = normalizedDateKey,
                                    itemName = line.itemName,
                                    itemSize = line.itemSize,
                                    brandType = line.brandType,
                                    qty = line.producedQty,
                                    unit = line.unit,
                                    shiftOrLine = cleanShift,
                                    supervisor = cleanSupervisor,
                                    notes = "Initial run"
                                )
                            )
                        }
                    } else if (producedQty > 0.0) {
                        add(
                            ProductionRunEntry(
                                runDate = normalizedDateKey,
                                itemName = cleanProduct,
                                qty = producedQty,
                                unit = cleanUnit,
                                shiftOrLine = cleanShift,
                                supervisor = cleanSupervisor,
                                notes = "Initial run"
                            )
                        )
                    }
                }
                val docRef = col.document()
                docPath = docRef.path
                val cleanCustomerName = DailyProductionPoolCalculator.normalizeCustomerName(customerName)
                val writeBatch = db.batch()
                val newBatchModel = ProductionBatch(
                    id = docRef.id,
                    userId = uid,
                    dateKey = normalizedDateKey,
                    customerName = cleanCustomerName,
                    productName = cleanProduct,
                    items = preservedItems,
                    productionRuns = initialRuns,
                    batchCode = cleanBatch,
                    targetQty = targetQty,
                    producedQty = producedQty,
                    unit = cleanUnit,
                    shiftOrLine = cleanShift,
                    supervisor = cleanSupervisor,
                    rawMaterialNotes = cleanNotes,
                    rawMaterialLinks = cleanBatchLinks,
                    status = status.name
                )
                val qcHandledLower = if (syncInlineQc) {
                    qcLines
                        .filter { it.qcQty > 0.0 && it.rawMaterialLinks.isNotEmpty() }
                        .map { ItemCatalogUtils.normalizeItemName(it.itemName).lowercase() }
                        .toSet()
                } else null
                val dec26LinkedIds = if (dec26Ctx != null &&
                    Dec2026ProductionRawMaterialSync.isDecember2026DateKey(normalizedDateKey)
                ) {
                    syncDec2026BatchRawMaterialsInBatch(
                        uid = uid,
                        userDoc = userDoc,
                        writeBatch = writeBatch,
                        batch = newBatchModel,
                        linkedOrder = null,
                        context = dec26Ctx,
                        knownNewBatch = true,
                        qcHandledCountableItemsLowerOverride = qcHandledLower
                    )
                } else {
                    emptyList()
                }
                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    put("dateKey", normalizedDateKey)
                    put("orderId", "")
                    put("customerName", cleanCustomerName)
                    put("customerPhone", "")
                    put("deliveryAddress", "")
                    put("estimatedDeliveryDate", "")
                    put("urgentDelivery", false)
                    put("deliveryWithinDays", 0)
                    put("codAmount", 0.0)
                    put("unitPrice", cleanUnitPrice)
                    put("orderTotalAmount", (targetQty * cleanUnitPrice))
                    put("orderPaidAmount", 0.0)
                    put("deliveryId", "")
                    put("deliveryIds", emptyList<String>())
                    put("deliveredQty", 0.0)
                    put("productName", cleanProduct)
                    put("items", itemsMap)
                    put("productionRuns", productionRunsToMaps(initialRuns, normalizedDateKey))
                    put("batchCode", cleanBatch)
                    put("targetQty", targetQty)
                    put("producedQty", producedQty)
                    put("unit", cleanUnit)
                    put("shiftOrLine", cleanShift)
                    put("supervisor", cleanSupervisor)
                    put("rawMaterialNotes", cleanNotes)
                    if (cleanBatchLinks.isNotEmpty()) {
                        put("rawMaterialLinks", rawMaterialLinksToMaps(cleanBatchLinks))
                    }
                    put("linkedRawMaterialIds", dec26LinkedIds)
                    put("status", status.name)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                writeBatch.set(docRef, payload)
                upsertSavedItemsInBatch(uid, userDoc, writeBatch, catalogEntries)
                if (syncInlineQc) {
                    val balanceIdx = dec26Ctx?.balanceIndex ?: loadRawMaterialBalanceIndex(userDoc)
                    syncInlineQcForProductionBatchInBatch(
                        uid = uid,
                        userDoc = userDoc,
                        writeBatch = writeBatch,
                        batchId = docRef.id,
                        dateKey = normalizedDateKey,
                        customerName = cleanCustomerName,
                        batchCode = cleanBatch,
                        supervisor = cleanSupervisor,
                        notes = cleanNotes,
                        qcLines = qcLines,
                        balanceIndex = balanceIdx,
                        knownNewBatch = true
                    )
                }
                val consumedDocIds = applyDailyProductionConsumptionsInBatch(userDoc, writeBatch, dailyProdConsumptions)
                syncExcessProductionToDailyPoolInBatch(
                    uid = uid,
                    userDoc = userDoc,
                    writeBatch = writeBatch,
                    batchId = docRef.id,
                    dateKey = normalizedDateKey,
                    customerName = cleanCustomerName,
                    productName = cleanProduct,
                    batchCode = cleanBatch,
                    targetQty = targetQty,
                    producedQty = producedQty,
                    deliveredQty = 0.0,
                    unit = cleanUnit,
                    shiftOrLine = cleanShift,
                    supervisor = cleanSupervisor,
                    items = preservedItems,
                    knownNewBatch = true,
                    alreadyWrittenDocIds = consumedDocIds
                )
                val synced = writeBatch.commit().awaitWrite(OperationType.CREATE, docPath, onDelayedFailure)
                Result.success(synced)
            } else {
                val docRef = col.document(existingBatch.id)
                docPath = docRef.path
                val todayRunDate = normalizedDateKey
                val baseRuns = existingBatch.productionRuns.toMutableList()
                if (baseRuns.isEmpty() && existingBatch.producedQty > 0.0) {
                    if (existingBatch.items.isNotEmpty()) {
                        existingBatch.items.filter { it.producedQty > 0.0 }.forEach { prevLine ->
                            baseRuns.add(
                                ProductionRunEntry(
                                    runDate = existingBatch.dateKey,
                                    itemName = prevLine.itemName,
                                    itemSize = prevLine.itemSize,
                                    brandType = prevLine.brandType,
                                    qty = prevLine.producedQty,
                                    unit = prevLine.unit,
                                    shiftOrLine = existingBatch.shiftOrLine,
                                    supervisor = existingBatch.supervisor,
                                    notes = "Prior run"
                                )
                            )
                        }
                    } else {
                        baseRuns.add(
                            ProductionRunEntry(
                                runDate = existingBatch.dateKey,
                                itemName = existingBatch.productName,
                                qty = existingBatch.producedQty,
                                unit = existingBatch.unit,
                                shiftOrLine = existingBatch.shiftOrLine,
                                supervisor = existingBatch.supervisor,
                                notes = "Prior run"
                            )
                        )
                    }
                }
                if (preservedItems.isNotEmpty()) {
                    val prevByName = existingBatch.items.associateBy { it.itemName.trim().lowercase() }
                    preservedItems.forEachIndexed { idx, line ->
                        val prevProd = (prevByName[line.itemName.trim().lowercase()] ?: existingBatch.items.getOrNull(idx))?.producedQty ?: 0.0
                        val delta = (line.producedQty - prevProd).coerceAtLeast(0.0)
                        if (delta > 0.001) {
                            baseRuns.add(
                                ProductionRunEntry(
                                    runDate = todayRunDate,
                                    itemName = line.itemName,
                                    itemSize = line.itemSize,
                                    brandType = line.brandType,
                                    qty = delta,
                                    unit = line.unit,
                                    shiftOrLine = cleanShift,
                                    supervisor = cleanSupervisor,
                                    notes = "Produced update"
                                )
                            )
                        }
                    }
                } else {
                    val delta = (producedQty - existingBatch.producedQty).coerceAtLeast(0.0)
                    if (delta > 0.001) {
                        baseRuns.add(
                            ProductionRunEntry(
                                runDate = todayRunDate,
                                itemName = cleanProduct,
                                qty = delta,
                                unit = cleanUnit,
                                shiftOrLine = cleanShift,
                                supervisor = cleanSupervisor,
                                notes = "Produced update"
                            )
                        )
                    }
                }
                val runsMap = productionRunsToMaps(baseRuns, normalizedDateKey)
                val resolvedCustomerName = if (existingBatch.orderId.isBlank()) {
                    DailyProductionPoolCalculator.normalizeCustomerName(customerName)
                } else {
                    DailyProductionPoolCalculator.normalizeCustomerName(customerName)
                        .ifBlank { existingBatch.customerName }
                }
                val writeBatch = db.batch()
                val linkedOrder = if (dec26Ctx != null && existingBatch.orderId.isNotBlank()) {
                    getDocumentSafe(userDoc.collection("orders").document(existingBatch.orderId))
                        ?.toObject(CustomerOrder::class.java)
                } else {
                    null
                }
                val editedBatchModel = existingBatch.copy(
                    dateKey = normalizedDateKey,
                    customerName = resolvedCustomerName,
                    productName = cleanProduct,
                    items = preservedItems,
                    productionRuns = baseRuns,
                    batchCode = cleanBatch,
                    targetQty = targetQty,
                    producedQty = producedQty,
                    unit = cleanUnit,
                    shiftOrLine = cleanShift,
                    supervisor = cleanSupervisor,
                    rawMaterialNotes = cleanNotes,
                    rawMaterialLinks = cleanBatchLinks,
                    status = status.name
                )
                val qcHandledLower = if (syncInlineQc) {
                    qcLines
                        .filter { it.qcQty > 0.0 && it.rawMaterialLinks.isNotEmpty() }
                        .map { ItemCatalogUtils.normalizeItemName(it.itemName).lowercase() }
                        .toSet()
                } else null
                val dec26LinkedIds = if (dec26Ctx != null) {
                    syncDec2026BatchRawMaterialsInBatch(
                        uid = uid,
                        userDoc = userDoc,
                        writeBatch = writeBatch,
                        batch = editedBatchModel,
                        linkedOrder = linkedOrder,
                        context = dec26Ctx,
                        qcHandledCountableItemsLowerOverride = qcHandledLower
                    )
                } else {
                    existingBatch.linkedRawMaterialIds
                }
                val updateMap = mutableMapOf<String, Any>(
                    "dateKey" to normalizedDateKey,
                    "orderId" to existingBatch.orderId,
                    "customerName" to resolvedCustomerName,
                    "customerPhone" to existingBatch.customerPhone,
                    "deliveryAddress" to existingBatch.deliveryAddress,
                    "estimatedDeliveryDate" to existingBatch.estimatedDeliveryDate,
                    "urgentDelivery" to existingBatch.urgentDelivery,
                    "deliveryWithinDays" to existingBatch.deliveryWithinDays,
                    "codAmount" to existingBatch.codAmount,
                    "unitPrice" to cleanUnitPrice,
                    "orderTotalAmount" to existingBatch.orderTotalAmount,
                    "orderPaidAmount" to existingBatch.orderPaidAmount,
                    "deliveryId" to existingBatch.deliveryId,
                    "deliveryIds" to existingBatch.effectiveDeliveryIds,
                    "deliveredQty" to existingBatch.deliveredQty.coerceIn(0.0, 1_000_000.0),
                    "productName" to cleanProduct,
                    "items" to itemsMap,
                    "productionRuns" to runsMap,
                    "batchCode" to cleanBatch,
                    "targetQty" to targetQty,
                    "producedQty" to producedQty,
                    "unit" to cleanUnit,
                    "shiftOrLine" to cleanShift,
                    "supervisor" to cleanSupervisor,
                    "rawMaterialNotes" to cleanNotes,
                    "rawMaterialLinks" to rawMaterialLinksToMaps(cleanBatchLinks),
                    "linkedRawMaterialIds" to dec26LinkedIds,
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                writeBatch.update(docRef, updateMap)
                upsertSavedItemsInBatch(uid, userDoc, writeBatch, catalogEntries)
                if (syncInlineQc) {
                    val balanceIdx = dec26Ctx?.balanceIndex ?: loadRawMaterialBalanceIndex(userDoc)
                    syncInlineQcForProductionBatchInBatch(
                        uid = uid,
                        userDoc = userDoc,
                        writeBatch = writeBatch,
                        batchId = existingBatch.id,
                        dateKey = normalizedDateKey,
                        customerName = resolvedCustomerName,
                        batchCode = cleanBatch,
                        supervisor = cleanSupervisor,
                        notes = cleanNotes,
                        qcLines = qcLines,
                        balanceIndex = balanceIdx,
                        knownNewBatch = false
                    )
                }
                val ownExcessIds = ExcessProductionCarryoverCalculator.calculateSyncTargets(
                    batchId = existingBatch.id,
                    productName = cleanProduct,
                    customerName = resolvedCustomerName,
                    targetQty = targetQty,
                    producedQty = producedQty,
                    deliveredQty = existingBatch.deliveredQty,
                    unit = cleanUnit,
                    items = preservedItems,
                    previousItems = existingBatch.items
                ).map { it.docId }.toSet()
                val consumedDocIds = applyDailyProductionConsumptionsInBatch(
                    userDoc = userDoc,
                    writeBatch = writeBatch,
                    consumptions = dailyProdConsumptions,
                    excludedDocIds = ownExcessIds
                )
                syncExcessProductionToDailyPoolInBatch(
                    uid = uid,
                    userDoc = userDoc,
                    writeBatch = writeBatch,
                    batchId = existingBatch.id,
                    dateKey = normalizedDateKey,
                    customerName = resolvedCustomerName,
                    productName = cleanProduct,
                    batchCode = cleanBatch,
                    targetQty = targetQty,
                    producedQty = producedQty,
                    deliveredQty = existingBatch.deliveredQty,
                    unit = cleanUnit,
                    shiftOrLine = cleanShift,
                    supervisor = cleanSupervisor,
                    items = preservedItems,
                    previousItems = existingBatch.items,
                    previousBatchHadExcess = existingBatch.excessProducedQty > 0.001,
                    alreadyWrittenDocIds = consumedDocIds
                )
                val synced = writeBatch.commit().awaitWrite(OperationType.UPDATE, docPath, onDelayedFailure)
                Result.success(synced)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (existingBatch == null) OperationType.CREATE else OperationType.UPDATE,
                docPath
            )
            Result.failure(e)
        }
    }

    suspend fun saveMultiCustomerProductionBatch(
        userId: String,
        dateKey: String,
        groups: List<MultiCustomerProductionGroupInput>,
        onDelayedFailure: ((Throwable) -> Unit)? = null
    ): Result<Boolean> {
        var docPath = "users/$userId/productions"
        return try {
            val uid = requireMatchingUser(userId)
            val normalizedDateKey = validateDateKey(dateKey)
            require(groups.isNotEmpty()) { "Add at least 1 customer block." }
            require(groups.size <= 20) { "Maximum 20 customer batches can be saved together." }

            val userDoc = db.collection("users").document(uid)
            val col = userDoc.collection("productions")
            val isDec26 = Dec2026ProductionRawMaterialSync.isDecember2026DateKey(normalizedDateKey)
            val dec26Ctx = if (isDec26) loadDec2026SyncContext(userDoc) else null
            val balanceIndex = dec26Ctx?.balanceIndex ?: loadRawMaterialBalanceIndex(userDoc)

            val writeBatch = db.batch()
            val allCatalogEntries = mutableListOf<CatalogItemDraft>()

            groups.forEachIndexed { gIdx, rawGroup ->
                val cleanCustomer = DailyProductionPoolCalculator.normalizeCustomerName(rawGroup.customerName)
                val validItems = rawGroup.items.filter { it.itemName.trim().isNotEmpty() }
                require(validItems.isNotEmpty()) {
                    val label = cleanCustomer.ifBlank { "Customer #${gIdx + 1}" }
                    "$label: Add at least 1 item."
                }
                require(validItems.size <= 30) {
                    val label = cleanCustomer.ifBlank { "Customer #${gIdx + 1}" }
                    "$label: Maximum 30 items per customer."
                }

                val cleanShift = rawGroup.shiftOrLine.trim().take(60)
                val cleanSupervisor = rawGroup.supervisor.trim().take(60)
                val cleanNotes = rawGroup.notes.trim().take(300)
                val cleanBatchCode = rawGroup.batchCode.trim().take(40)

                val lineItems = mutableListOf<ProductionLineItem>()
                val qcLines = mutableListOf<ProductionQcLineInput>()

                validItems.forEachIndexed { iIdx, rawItem ->
                    val cleanItemName = ItemCatalogUtils.normalizeItemName(rawItem.itemName)
                    val cleanSize = ItemCatalogUtils.normalizeItemSize(rawItem.itemSize)
                    val cleanUnit = rawItem.unit.trim().ifBlank { "pcs" }.take(20)
                    val resolvedBrand = ProductionQcSyncHelper.resolveBrandType(
                        explicitBrand = rawItem.brandType.ifBlank { rawGroup.brandType },
                        customerName = cleanCustomer
                    )
                    val safeProd = rawItem.producedQty.coerceIn(0.0, 1_000_000.0)
                    val safeQc = rawItem.qcQty.coerceIn(0.0, 1_000_000.0)
                    val safeTarget = rawItem.targetQty.takeIf { it > 0.0 }
                        ?: maxOf(safeProd, safeQc, 1.0)
                    val safePrice = rawItem.unitPrice.coerceIn(0.0, 10_000_000.0)
                    val sanitizedProdLinks = Dec2026ProductionRawMaterialSync.sanitizeLinks(
                        rawItem.prodRawMaterialLinks
                    )
                    val sanitizedQcLinks = Dec2026ProductionRawMaterialSync.sanitizeLinks(
                        rawItem.qcRawMaterialLinks
                    )

                    lineItems.add(
                        ProductionLineItem(
                            itemName = cleanItemName,
                            itemSize = cleanSize,
                            brandType = resolvedBrand,
                            targetQty = safeTarget.coerceIn(0.001, 1_000_000.0),
                            producedQty = safeProd,
                            deliveredQty = 0.0,
                            unit = cleanUnit,
                            unitPrice = safePrice,
                            gift = false,
                            rawMaterialLinks = sanitizedProdLinks
                        )
                    )
                    if (safeQc > 0.0) {
                        qcLines.add(
                            ProductionQcLineInput(
                                lineIndex = iIdx,
                                itemName = cleanItemName,
                                itemSize = cleanSize,
                                brandType = resolvedBrand,
                                producedQty = safeProd,
                                qcQty = safeQc,
                                unit = cleanUnit,
                                rawMaterialLinks = sanitizedQcLinks
                            )
                        )
                    }
                    allCatalogEntries.add(
                        CatalogItemDraft(
                            name = cleanItemName,
                            defaultSize = cleanSize,
                            defaultBrandType = resolvedBrand,
                            unit = cleanUnit,
                            unitPrice = safePrice,
                            rawMaterialLinks = (sanitizedProdLinks + sanitizedQcLinks).takeIf { it.isNotEmpty() }
                        )
                    )
                }

                val totalTarget = lineItems.sumOf { it.targetQty }.coerceIn(0.001, 1_000_000.0)
                val totalProduced = lineItems.sumOf { it.producedQty }.coerceIn(0.0, 1_000_000.0)
                val primaryUnit = lineItems.first().unit
                val primaryProduct = lineItems.joinToString(", ") { it.itemName }.take(100)
                val totalOrderAmount = lineItems.sumOf { it.targetQty * it.unitPrice }.coerceIn(0.0, 100_000_000.0)
                val avgUnitPrice = if (totalTarget > 0.0) (totalOrderAmount / totalTarget).coerceIn(0.0, 10_000_000.0) else 0.0
                val batchStatus = when {
                    totalProduced >= totalTarget - 0.001 -> ProductionStatus.COMPLETED
                    totalProduced > 0.0 -> ProductionStatus.IN_PROGRESS
                    else -> ProductionStatus.PLANNED
                }
                val initialRuns = lineItems.filter { it.producedQty > 0.0 }.map { line ->
                    ProductionRunEntry(
                        runDate = normalizedDateKey,
                        itemName = line.itemName,
                        itemSize = line.itemSize,
                        brandType = line.brandType,
                        qty = line.producedQty,
                        unit = line.unit,
                        shiftOrLine = cleanShift,
                        supervisor = cleanSupervisor,
                        notes = "Multi-customer run"
                    )
                }

                val docRef = col.document()
                docPath = docRef.path
                val batchModel = ProductionBatch(
                    id = docRef.id,
                    userId = uid,
                    dateKey = normalizedDateKey,
                    customerName = cleanCustomer,
                    productName = primaryProduct,
                    items = lineItems,
                    productionRuns = initialRuns,
                    batchCode = cleanBatchCode,
                    targetQty = totalTarget,
                    producedQty = totalProduced,
                    unit = primaryUnit,
                    unitPrice = avgUnitPrice,
                    orderTotalAmount = totalOrderAmount,
                    shiftOrLine = cleanShift,
                    supervisor = cleanSupervisor,
                    rawMaterialNotes = cleanNotes,
                    status = batchStatus.name
                )

                val qcHandledLower = qcLines
                    .filter { it.qcQty > 0.0 && it.rawMaterialLinks.isNotEmpty() }
                    .map { ItemCatalogUtils.normalizeItemName(it.itemName).lowercase() }
                    .toSet()

                val dec26LinkedIds = if (dec26Ctx != null && isDec26) {
                    syncDec2026BatchRawMaterialsInBatch(
                        uid = uid,
                        userDoc = userDoc,
                        writeBatch = writeBatch,
                        batch = batchModel,
                        linkedOrder = null,
                        context = dec26Ctx,
                        knownNewBatch = true,
                        qcHandledCountableItemsLowerOverride = qcHandledLower
                    )
                } else {
                    emptyList()
                }

                writeBatch.set(
                    docRef,
                    mapOf(
                        "userId" to uid,
                        "dateKey" to normalizedDateKey,
                        "orderId" to "",
                        "customerName" to cleanCustomer,
                        "customerPhone" to "",
                        "deliveryAddress" to "",
                        "estimatedDeliveryDate" to "",
                        "urgentDelivery" to false,
                        "deliveryWithinDays" to 0,
                        "codAmount" to 0.0,
                        "unitPrice" to avgUnitPrice,
                        "orderTotalAmount" to totalOrderAmount,
                        "orderPaidAmount" to 0.0,
                        "deliveryId" to "",
                        "deliveryIds" to emptyList<String>(),
                        "deliveredQty" to 0.0,
                        "productName" to primaryProduct,
                        "items" to productionLineItemsToMaps(lineItems),
                        "productionRuns" to productionRunsToMaps(initialRuns, normalizedDateKey),
                        "batchCode" to cleanBatchCode,
                        "targetQty" to totalTarget,
                        "producedQty" to totalProduced,
                        "unit" to primaryUnit,
                        "shiftOrLine" to cleanShift,
                        "supervisor" to cleanSupervisor,
                        "rawMaterialNotes" to cleanNotes,
                        "linkedRawMaterialIds" to dec26LinkedIds,
                        "status" to batchStatus.name,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                if (qcLines.isNotEmpty()) {
                    syncInlineQcForProductionBatchInBatch(
                        uid = uid,
                        userDoc = userDoc,
                        writeBatch = writeBatch,
                        batchId = docRef.id,
                        dateKey = normalizedDateKey,
                        customerName = cleanCustomer,
                        batchCode = cleanBatchCode,
                        supervisor = cleanSupervisor,
                        notes = cleanNotes,
                        qcLines = qcLines,
                        balanceIndex = balanceIndex,
                        knownNewBatch = true
                    )
                }
                syncExcessProductionToDailyPoolInBatch(
                    uid = uid,
                    userDoc = userDoc,
                    writeBatch = writeBatch,
                    batchId = docRef.id,
                    dateKey = normalizedDateKey,
                    customerName = cleanCustomer,
                    productName = primaryProduct,
                    batchCode = cleanBatchCode,
                    targetQty = totalTarget,
                    producedQty = totalProduced,
                    deliveredQty = 0.0,
                    unit = primaryUnit,
                    shiftOrLine = cleanShift,
                    supervisor = cleanSupervisor,
                    items = lineItems,
                    knownNewBatch = true
                )
            }

            if (allCatalogEntries.isNotEmpty()) {
                upsertSavedItemsInBatch(uid, userDoc, writeBatch, allCatalogEntries)
            }

            val synced = writeBatch.commit().awaitWrite(OperationType.CREATE, docPath, onDelayedFailure)
            Result.success(synced)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addProductionRun(
        userId: String,
        batch: ProductionBatch,
        runDate: String,
        runLines: List<ProductionRunEntry>,
        shiftOrLine: String = "",
        supervisor: String = "",
        notes: String = "",
        dailyProdConsumptions: List<DailyProductionConsumption> = emptyList(),
        onDelayedFailure: ((Throwable) -> Unit)? = null
    ): Result<ProductionBatch> {
        var docPath = "users/$userId/productions/${batch.id}"
        return try {
            val uid = requireMatchingUser(userId)
            require(batch.id.isNotBlank()) { "Production ID is required." }
            val normalizedRunDate = validateDateKey(runDate)
            val validLines = runLines.filter { it.itemName.trim().isNotEmpty() && it.qty > 0.0 }
            require(validLines.isNotEmpty()) { "Enter at least one produced quantity greater than 0." }

            val userDoc = db.collection("users").document(uid)
            val prodRef = userDoc.collection("productions").document(batch.id)
            docPath = prodRef.path
            val latestSnap = getDocumentSafe(prodRef)
            val latestBatch = latestSnap?.toObject(ProductionBatch::class.java) ?: batch

            val cleanShift = shiftOrLine.trim().take(60)
            val cleanSupervisor = supervisor.trim().take(60)
            val cleanNotes = notes.trim().take(200)

            val addedEntries = validLines.map { entry ->
                entry.copy(
                    runDate = normalizedRunDate,
                    itemName = entry.itemName.trim().take(100),
                    itemSize = ItemCatalogUtils.normalizeItemSize(entry.itemSize),
                    brandType = ItemCatalogUtils.normalizeBrandType(entry.brandType),
                    qty = entry.qty.coerceIn(0.001, 1_000_000.0),
                    unit = entry.unit.trim().ifBlank { latestBatch.unit.ifBlank { "pcs" } }.take(20),
                    shiftOrLine = cleanShift.ifBlank { entry.shiftOrLine.trim().take(60) },
                    supervisor = cleanSupervisor.ifBlank { entry.supervisor.trim().take(60) },
                    notes = cleanNotes.ifBlank { entry.notes.trim().take(200) }
                )
            }

            val updatedItems = latestBatch.items.map { item ->
                val addedForItem = addedEntries
                    .filter { it.itemName.equals(item.itemName.trim(), ignoreCase = true) }
                    .sumOf { it.qty }
                item.copy(producedQty = (item.producedQty + addedForItem).coerceIn(0.0, 1_000_000.0))
            }
            val addedTotal = addedEntries.sumOf { it.qty }
            val newProducedQty = if (updatedItems.isNotEmpty()) {
                updatedItems.sumOf { it.producedQty }.coerceIn(0.0, 1_000_000.0)
            } else {
                (latestBatch.producedQty + addedTotal).coerceIn(0.0, 1_000_000.0)
            }
            val allRuns = (latestBatch.productionRuns + addedEntries).takeLast(100)
            val allItemsComplete = if (updatedItems.isNotEmpty()) {
                updatedItems.all { it.producedQty >= it.targetQty - 0.001 }
            } else {
                newProducedQty >= latestBatch.targetQty - 0.001
            }
            val nextStatus = when {
                allItemsComplete || newProducedQty >= latestBatch.targetQty - 0.001 -> ProductionStatus.COMPLETED
                newProducedQty > 0.0 -> ProductionStatus.IN_PROGRESS
                else -> ProductionStatus.PLANNED
            }

            val writeBatch = db.batch()
            val orderDoc = if (latestBatch.orderId.isNotBlank()) {
                getDocumentSafe(userDoc.collection("orders").document(latestBatch.orderId))
            } else {
                null
            }
            val linkedOrder = orderDoc?.toObject(CustomerOrder::class.java)
            val needsDec26Sync = Dec2026ProductionRawMaterialSync.isDecember2026DateKey(latestBatch.dateKey) ||
                latestBatch.linkedRawMaterialIds.isNotEmpty()
            val updatedBatchForDec26 = latestBatch.copy(
                producedQty = newProducedQty,
                items = updatedItems,
                productionRuns = allRuns,
                status = nextStatus.name
            )
            val dec26LinkedIds = if (needsDec26Sync) {
                val dec26Ctx = loadDec2026SyncContext(userDoc)
                syncDec2026BatchRawMaterialsInBatch(
                    uid = uid,
                    userDoc = userDoc,
                    writeBatch = writeBatch,
                    batch = updatedBatchForDec26,
                    linkedOrder = linkedOrder,
                    context = dec26Ctx
                )
            } else {
                latestBatch.linkedRawMaterialIds
            }

            writeBatch.update(
                prodRef,
                mapOf(
                    "producedQty" to newProducedQty,
                    "deliveredQty" to latestBatch.deliveredQty.coerceIn(0.0, 1_000_000.0),
                    "items" to productionLineItemsToMaps(updatedItems),
                    "productionRuns" to productionRunsToMaps(allRuns, normalizedRunDate),
                    "status" to nextStatus.name,
                    "deliveryId" to latestBatch.deliveryId,
                    "deliveryIds" to latestBatch.effectiveDeliveryIds,
                    "customerName" to latestBatch.customerName,
                    "customerPhone" to latestBatch.customerPhone,
                    "deliveryAddress" to latestBatch.deliveryAddress,
                    "linkedRawMaterialIds" to dec26LinkedIds,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            if (orderDoc != null && orderDoc.exists()) {
                val curOrderStatus = orderDoc.getString("status") ?: OrderStatus.PENDING.name
                if (curOrderStatus != OrderStatus.CANCELLED.name && curOrderStatus != "DELIVERED") {
                    val nextOrderStatus = if (nextStatus == ProductionStatus.COMPLETED) {
                        OrderStatus.READY.name
                    } else {
                        OrderStatus.IN_PRODUCTION.name
                    }
                    writeBatch.update(
                        orderDoc.reference,
                        mapOf(
                            "status" to nextOrderStatus,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }

            val ownExcessIds = ExcessProductionCarryoverCalculator.calculateSyncTargets(
                batchId = latestBatch.id,
                productName = latestBatch.productName,
                customerName = latestBatch.customerName,
                targetQty = latestBatch.targetQty,
                producedQty = newProducedQty,
                deliveredQty = latestBatch.deliveredQty,
                unit = latestBatch.unit,
                items = updatedItems,
                previousItems = latestBatch.items
            ).map { it.docId }.toSet()
            val consumedDocIds = applyDailyProductionConsumptionsInBatch(
                userDoc = userDoc,
                writeBatch = writeBatch,
                consumptions = dailyProdConsumptions,
                excludedDocIds = ownExcessIds
            )
            syncExcessProductionToDailyPoolInBatch(
                uid = uid,
                userDoc = userDoc,
                writeBatch = writeBatch,
                batchId = latestBatch.id,
                dateKey = normalizedRunDate,
                customerName = latestBatch.customerName,
                productName = latestBatch.productName,
                batchCode = latestBatch.batchCode,
                targetQty = latestBatch.targetQty,
                producedQty = newProducedQty,
                deliveredQty = latestBatch.deliveredQty,
                unit = latestBatch.unit,
                shiftOrLine = cleanShift.ifBlank { latestBatch.shiftOrLine },
                supervisor = cleanSupervisor.ifBlank { latestBatch.supervisor },
                items = updatedItems,
                previousItems = latestBatch.items,
                previousBatchHadExcess = latestBatch.excessProducedQty > 0.001,
                alreadyWrittenDocIds = consumedDocIds
            )
            writeBatch.commit().awaitWrite(OperationType.UPDATE, docPath, onDelayedFailure)
            Result.success(
                updatedBatchForDec26.copy(
                    linkedRawMaterialIds = dec26LinkedIds
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateProductionProgress(
        userId: String,
        batch: ProductionBatch,
        producedQty: Double,
        status: ProductionStatus,
        updatedItems: List<ProductionLineItem> = batch.items,
        runDate: String = "",
        onDelayedFailure: ((Throwable) -> Unit)? = null
    ): Result<Boolean> {
        var docPath = "users/$userId/productions/${batch.id}"
        return try {
            val uid = requireMatchingUser(userId)
            require(batch.id.isNotBlank()) { "Production ID is required." }
            require(producedQty >= 0.0 && producedQty <= 1_000_000.0) { "Produced quantity must be 0 or more." }
            val docRef = db.collection("users").document(uid).collection("productions").document(batch.id)
            docPath = docRef.path

            val prevByName = batch.items.associateBy { it.itemName.trim().lowercase() }
            val preservedItems = updatedItems.mapIndexed { idx, line ->
                val prev = prevByName[line.itemName.trim().lowercase()] ?: batch.items.getOrNull(idx)
                line.copy(deliveredQty = prev?.deliveredQty ?: line.deliveredQty)
            }
            val itemsMap = productionLineItemsToMaps(preservedItems)

            val todayRunDate = DateKeyUtils.normalizeDateKey(runDate)
                ?: DateKeyUtils.normalizeDateKey(batch.dateKey)
                ?: DateKeyUtils.todayKey()
            val updatedRuns = batch.productionRuns.toMutableList()
            if (updatedRuns.isEmpty() && batch.producedQty > 0.0) {
                updatedRuns.add(
                    ProductionRunEntry(
                        runDate = batch.dateKey,
                        itemName = batch.items.firstOrNull()?.itemName ?: batch.productName,
                        qty = batch.producedQty,
                        unit = batch.unit,
                        shiftOrLine = batch.shiftOrLine,
                        supervisor = batch.supervisor,
                        notes = "Prior run"
                    )
                )
            }
            val stepDelta = (producedQty - batch.producedQty).coerceAtLeast(0.0)
            if (stepDelta > 0.001) {
                val targetLine = preservedItems.firstOrNull()
                updatedRuns.add(
                    ProductionRunEntry(
                        runDate = todayRunDate,
                        itemName = targetLine?.itemName ?: batch.productName,
                        itemSize = targetLine?.itemSize.orEmpty(),
                        brandType = targetLine?.brandType.orEmpty(),
                        qty = stepDelta,
                        unit = targetLine?.unit ?: batch.unit,
                        shiftOrLine = batch.shiftOrLine,
                        supervisor = batch.supervisor,
                        notes = "Quick step"
                    )
                )
            }

            val userDoc = db.collection("users").document(uid)
            val writeBatch = db.batch()
            val needsDec26Sync = Dec2026ProductionRawMaterialSync.isDecember2026DateKey(batch.dateKey) ||
                batch.linkedRawMaterialIds.isNotEmpty()
            val dec26LinkedIds = if (needsDec26Sync) {
                val linkedOrder = if (batch.orderId.isNotBlank()) {
                    getDocumentSafe(userDoc.collection("orders").document(batch.orderId))
                        ?.toObject(CustomerOrder::class.java)
                } else null
                val dec26Ctx = loadDec2026SyncContext(userDoc)
                syncDec2026BatchRawMaterialsInBatch(
                    uid = uid,
                    userDoc = userDoc,
                    writeBatch = writeBatch,
                    batch = batch.copy(
                        producedQty = producedQty,
                        items = preservedItems,
                        productionRuns = updatedRuns,
                        status = status.name
                    ),
                    linkedOrder = linkedOrder,
                    context = dec26Ctx
                )
            } else {
                batch.linkedRawMaterialIds
            }
            writeBatch.update(
                docRef,
                mapOf(
                    "producedQty" to producedQty,
                    "deliveredQty" to batch.deliveredQty.coerceIn(0.0, 1_000_000.0),
                    "items" to itemsMap,
                    "productionRuns" to productionRunsToMaps(updatedRuns, batch.dateKey),
                    "status" to status.name,
                    "deliveryId" to batch.deliveryId,
                    "deliveryIds" to batch.effectiveDeliveryIds,
                    "customerName" to batch.customerName,
                    "customerPhone" to batch.customerPhone,
                    "deliveryAddress" to batch.deliveryAddress,
                    "linkedRawMaterialIds" to dec26LinkedIds,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            syncExcessProductionToDailyPoolInBatch(
                uid = uid,
                userDoc = userDoc,
                writeBatch = writeBatch,
                batchId = batch.id,
                dateKey = todayRunDate,
                customerName = batch.customerName,
                productName = batch.productName,
                batchCode = batch.batchCode,
                targetQty = batch.targetQty,
                producedQty = producedQty,
                deliveredQty = batch.deliveredQty,
                unit = batch.unit,
                shiftOrLine = batch.shiftOrLine,
                supervisor = batch.supervisor,
                items = preservedItems,
                previousItems = batch.items,
                previousBatchHadExcess = batch.excessProducedQty > 0.001
            )
            val synced = writeBatch.commit().awaitWrite(OperationType.UPDATE, docPath, onDelayedFailure)
            Result.success(synced)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun submitProductionToDelivery(
        userId: String,
        batch: ProductionBatch,
        dispatchDateKey: String = DateKeyUtils.todayKey(),
        dispatchedQty: Double,
        dispatchedItems: List<DeliveryLineItem> = emptyList(),
        targetDeliveryId: String? = null,
        producedQtyOverride: Double? = null,
        updatedProductionItems: List<ProductionLineItem>? = null,
        customerName: String,
        customerPhone: String,
        deliveryAddress: String,
        deliveryMedia: DeliveryMedia = DeliveryMedia.RIDER,
        driverName: String,
        vehicleNote: String,
        courierName: String = "",
        courierBranch: String = "",
        courierSlipNo: String = "",
        companyChallanNo: String = "",
        conditionEnabled: Boolean = false,
        conditionAmount: Double = 0.0,
        conditionReceived: Boolean = false,
        conditionReceivedDate: String = "",
        deliveryAmount: Double,
        codAmount: Double,
        deliveryFee: Double,
        courierChargePayer: com.example.data.model.CourierChargePayer = com.example.data.model.CourierChargePayer.COMPANY,
        paymentTerm: DeliveryPaymentTerm = DeliveryPaymentTerm.COD,
        paidAmount: Double = 0.0,
        dueAmount: Double = 0.0,
        paymentMethod: String = "",
        collectedBy: String = "",
        chequeNumber: String = "",
        chequePersonName: String = "",
        notes: String,
        dailyProdConsumptions: List<DailyProductionConsumption> = emptyList(),
        onDelayedFailure: ((Throwable) -> Unit)? = null
    ): Result<Boolean> {
        var docPath = "users/$userId/deliveries"
        return try {
            val uid = requireMatchingUser(userId)
            val normalizedBatchDateKey = validateDateKey(batch.dateKey)
            val normalizedDispatchDateKey = validateDateKey(dispatchDateKey)
            require(batch.id.isNotBlank()) { "Production batch ID is required." }

            val userDoc = db.collection("users").document(uid)
            val deliveriesCol = userDoc.collection("deliveries")
            val prodRef = userDoc.collection("productions").document(batch.id)
            val latestProdSnap = getDocumentSafe(prodRef)
            val latestBatch = latestProdSnap?.toObject(ProductionBatch::class.java) ?: batch

            val cleanTargetId = targetDeliveryId?.trim()?.takeIf { it.isNotBlank() }
            val existingDeliveryDoc = if (cleanTargetId != null) {
                getDocumentSafe(deliveriesCol.document(cleanTargetId))
            } else {
                null
            }
            val existingDelivery = if (existingDeliveryDoc != null && existingDeliveryDoc.exists()) {
                existingDeliveryDoc.toObject(DeliveryRecord::class.java)
            } else {
                null
            }

            val cleanDispatchedItems = dispatchedItems
                .filter { it.itemName.trim().isNotEmpty() && it.qty > 0.0 }
                .map { line ->
                    if (line.gift) line.copy(unitPrice = 0.0) else line
                }
            val effectiveDispatchedQty = when {
                cleanDispatchedItems.isNotEmpty() -> cleanDispatchedItems.sumOf { it.qty }
                dispatchedQty > 0.0 -> dispatchedQty
                else -> 0.0
            }.coerceIn(0.0, 1_000_000.0)
            require(effectiveDispatchedQty > 0.0) {
                "Dispatch quantity must be greater than 0 to send to delivery."
            }

            val oldDelivTotal = existingDelivery?.let {
                if (it.totalDispatchedQty > 0.0) it.totalDispatchedQty else it.items.sumOf { l -> l.qty }
            } ?: 0.0
            val oldByItemLower = existingDelivery?.items
                ?.groupBy { it.itemName.trim().lowercase() }
                ?.mapValues { (_, list) -> list.sumOf { it.qty } }
                .orEmpty()
            val newByItemLower = cleanDispatchedItems
                .groupBy { it.itemName.trim().lowercase() }
                .mapValues { (_, list) -> list.sumOf { it.qty } }

            val baseProdItems = updatedProductionItems ?: latestBatch.items
            val latestProdByName = latestBatch.items.associateBy { it.itemName.trim().lowercase() }

            val extraRuns = mutableListOf<ProductionRunEntry>()
            val mergedProdItems = baseProdItems.mapIndexed { idx, line ->
                val itemKey = line.itemName.trim().lowercase()
                val latestLine = latestProdByName[itemKey] ?: latestBatch.items.getOrNull(idx)
                val baseDelivered = latestLine?.deliveredQty ?: line.deliveredQty
                val deltaItemDeliv = (newByItemLower[itemKey] ?: 0.0) - (oldByItemLower[itemKey] ?: 0.0)
                val nextItemDelivered = (baseDelivered + deltaItemDeliv).coerceIn(0.0, 1_000_000.0)
                val requestedProduced = line.producedQty.coerceAtLeast(latestLine?.producedQty ?: 0.0)
                val nextItemProduced = maxOf(requestedProduced, nextItemDelivered).coerceIn(0.0, 1_000_000.0)
                val unloggedDelta = (nextItemProduced - (latestLine?.producedQty ?: 0.0)).coerceAtLeast(0.0)
                if (unloggedDelta > 0.001) {
                    extraRuns.add(
                        ProductionRunEntry(
                            runDate = normalizedDispatchDateKey,
                            itemName = line.itemName,
                            itemSize = line.itemSize,
                            brandType = line.brandType,
                            qty = unloggedDelta,
                            unit = line.unit,
                            shiftOrLine = batch.shiftOrLine,
                            supervisor = batch.supervisor,
                            notes = "Logged on Dispatch"
                        )
                    )
                }
                line.copy(
                    producedQty = nextItemProduced,
                    deliveredQty = nextItemDelivered
                )
            }

            val existingNamesLower = mergedProdItems.map { it.itemName.trim().lowercase() }.toMutableSet()
            val shouldSeedMainLine = mergedProdItems.isEmpty() && cleanDispatchedItems.size > 1
            val appendedExtraLines = cleanDispatchedItems.filter { d ->
                val k = d.itemName.trim().lowercase()
                k.isNotBlank() && (shouldSeedMainLine || k !in existingNamesLower)
            }.map { d ->
                val k = d.itemName.trim().lowercase()
                existingNamesLower.add(k)
                val isMainFallback = shouldSeedMainLine && k == latestBatch.productName.trim().lowercase()
                val tQty = if (isMainFallback) latestBatch.targetQty else d.qty
                val baseProdQty = if (isMainFallback) maxOf(latestBatch.producedQty, d.qty) else d.qty
                val baseDelivQty = if (isMainFallback) maxOf(latestBatch.deliveredQty, d.qty) else d.qty
                if (baseProdQty > 0.001 && !isMainFallback) {
                    extraRuns.add(
                        ProductionRunEntry(
                            runDate = normalizedDispatchDateKey,
                            itemName = d.itemName,
                            itemSize = d.itemSize,
                            brandType = d.brandType,
                            qty = baseProdQty,
                            unit = d.unit,
                            shiftOrLine = batch.shiftOrLine,
                            supervisor = batch.supervisor,
                            notes = "Extra Product Added on Dispatch"
                        )
                    )
                }
                ProductionLineItem(
                    itemName = d.itemName,
                    itemSize = d.itemSize,
                    brandType = d.brandType,
                    targetQty = tQty,
                    producedQty = baseProdQty,
                    deliveredQty = baseDelivQty,
                    unit = d.unit,
                    unitPrice = d.unitPrice,
                    gift = d.gift
                )
            }
            val finalMergedProdItems = mergedProdItems + appendedExtraLines

            val nextTotalDelivered = (latestBatch.deliveredQty - oldDelivTotal + effectiveDispatchedQty)
                .coerceIn(0.0, 1_000_000.0)
            val baseProduced = maxOf(
                producedQtyOverride ?: latestBatch.producedQty,
                latestBatch.producedQty
            )
            val nextTotalProduced = if (finalMergedProdItems.isNotEmpty()) {
                maxOf(finalMergedProdItems.sumOf { it.producedQty }, nextTotalDelivered).coerceIn(0.0, 1_000_000.0)
            } else {
                maxOf(baseProduced, nextTotalDelivered).coerceIn(0.0, 1_000_000.0)
            }
            if (finalMergedProdItems.isEmpty()) {
                val unloggedBatchDelta = (nextTotalProduced - latestBatch.producedQty).coerceAtLeast(0.0)
                if (unloggedBatchDelta > 0.001) {
                    extraRuns.add(
                        ProductionRunEntry(
                            runDate = normalizedDispatchDateKey,
                            itemName = batch.productName,
                            qty = unloggedBatchDelta,
                            unit = batch.unit,
                            shiftOrLine = batch.shiftOrLine,
                            supervisor = batch.supervisor,
                            notes = "Logged on Dispatch"
                        )
                    )
                }
            }

            val cleanCustomer = customerName.trim().ifBlank { "Walk-in / Stock Dispatch" }.take(80)
            val cleanPhone = customerPhone.trim().take(30)
            val cleanAddress = deliveryAddress.trim().take(200)
            val cleanDriver = driverName.trim().take(60)
            val cleanVehicle = vehicleNote.trim().take(60)
            val cleanCourierName = courierName.trim().take(80)
            val cleanCourierBranch = courierBranch.trim().take(80)
            val cleanCourierSlipNo = courierSlipNo.trim().take(60)
            val cleanCompanyChallanNo = companyChallanNo.trim().take(60)
            val cleanConditionAmt = if (conditionEnabled) conditionAmount.coerceIn(0.0, 100_000_000.0) else 0.0
            val cleanConditionReceived = conditionEnabled && conditionReceived
            val cleanConditionReceivedDate = if (cleanConditionReceived) {
                validateDateKey(conditionReceivedDate.ifBlank { normalizedDispatchDateKey })
            } else {
                ""
            }
            val cleanNotes = notes.trim().take(300)
            val cleanDeliveryAmt = deliveryAmount.coerceIn(0.0, 100_000_000.0)
            val cleanPaidAmt = paidAmount.coerceIn(0.0, 100_000_000.0)
            val cleanDueAmt = dueAmount.coerceIn(0.0, 100_000_000.0)
            val resolvedTerm = when (paymentTerm) {
                DeliveryPaymentTerm.DUE -> if (cleanPaidAmt > 0.0 && cleanDueAmt > 0.009) {
                    DeliveryPaymentTerm.PARTIAL
                } else if (cleanDueAmt <= 0.009 && cleanPaidAmt > 0.0) {
                    DeliveryPaymentTerm.PAID
                } else {
                    DeliveryPaymentTerm.DUE
                }
                DeliveryPaymentTerm.PARTIAL -> if (cleanDueAmt <= 0.009) DeliveryPaymentTerm.PAID else DeliveryPaymentTerm.PARTIAL
                DeliveryPaymentTerm.PAID -> DeliveryPaymentTerm.PAID
                DeliveryPaymentTerm.COD -> DeliveryPaymentTerm.COD
            }
            val cleanCod = if (resolvedTerm == DeliveryPaymentTerm.COD) {
                codAmount.coerceIn(0.0, 100_000_000.0)
            } else {
                0.0
            }
            val resolvedFinalDue = when (resolvedTerm) {
                DeliveryPaymentTerm.COD -> 0.0
                DeliveryPaymentTerm.PAID -> 0.0
                DeliveryPaymentTerm.DUE, DeliveryPaymentTerm.PARTIAL -> cleanDueAmt
            }
            val resolvedFinalPaid = when (resolvedTerm) {
                DeliveryPaymentTerm.PAID -> if (cleanPaidAmt > 0.0) cleanPaidAmt else cleanDeliveryAmt
                else -> cleanPaidAmt
            }
            val cleanMethod = paymentMethod.trim().take(60)
            val cleanCollector = collectedBy.trim().take(80)
            val isCheque = resolvedTerm != DeliveryPaymentTerm.COD && PaymentChannels.isChequeMethod(cleanMethod)
            val cleanChequeNumber = if (isCheque) chequeNumber.trim().take(60) else ""
            val cleanChequePerson = if (isCheque) chequePersonName.trim().take(80) else ""
            val existingHist = existingDelivery?.paymentHistory.orEmpty()
            val prevDelivDate = DateKeyUtils.normalizeDateKey(existingDelivery?.dateKey.orEmpty())
                ?: existingDelivery?.dateKey.orEmpty()
            val prevDelivLastPaid = DateKeyUtils.normalizeDateKey(existingDelivery?.lastPaidDate.orEmpty())
                ?: existingDelivery?.lastPaidDate.orEmpty()
            val canSyncInitialDelivPaidDate = existingDelivery != null &&
                normalizedDispatchDateKey != prevDelivDate &&
                existingHist.size <= 1 &&
                (prevDelivLastPaid.isBlank() || prevDelivLastPaid == prevDelivDate) &&
                (existingHist.isEmpty() ||
                    (DateKeyUtils.normalizeDateKey(existingHist[0].paidDate) ?: existingHist[0].paidDate) == prevDelivDate ||
                    existingHist[0].paidDate.isBlank())
            val resolvedPaymentHistoryMaps = if (existingHist.isNotEmpty()) {
                val updatedList = existingHist.toMutableList()
                if (canSyncInitialDelivPaidDate && updatedList.size == 1) {
                    updatedList[0] = updatedList[0].copy(paidDate = normalizedDispatchDateKey)
                }
                if (isCheque || cleanMethod.isNotBlank() || cleanCollector.isNotBlank()) {
                    val lastIdx = updatedList.lastIndex
                    val lastEntry = updatedList[lastIdx]
                    val nextMethod = cleanMethod.ifBlank { lastEntry.paymentMethod }.ifBlank { "Cash" }
                    val nextIsCheque = PaymentChannels.isChequeMethod(nextMethod)
                    val nextChequeNum = if (nextIsCheque) cleanChequeNumber.ifBlank { lastEntry.chequeNumber } else ""
                    val nextChequePerson = if (nextIsCheque) cleanChequePerson.ifBlank { lastEntry.chequePersonName } else ""
                    updatedList[lastIdx] = lastEntry.copy(
                        paymentMethod = nextMethod,
                        collectedBy = cleanCollector.ifBlank { lastEntry.collectedBy },
                        chequeNumber = nextChequeNum,
                        chequePersonName = nextChequePerson,
                        referenceNote = if (nextIsCheque) {
                            PaymentChannels.formatChequeReference(nextChequeNum, lastEntry.referenceNote)
                        } else {
                            lastEntry.referenceNote
                        }
                    )
                }
                paymentHistoryToMaps(updatedList, normalizedDispatchDateKey, "Cash")
            } else if (resolvedFinalPaid > 0.0 && resolvedTerm != DeliveryPaymentTerm.COD) {
                listOf(
                    mapOf(
                        "amount" to resolvedFinalPaid.coerceIn(0.01, 100_000_000.0),
                        "paidDate" to normalizedDispatchDateKey,
                        "paymentMethod" to cleanMethod.ifBlank { "Cash" },
                        "collectedBy" to cleanCollector,
                        "referenceNote" to if (isCheque) {
                            PaymentChannels.formatChequeReference(cleanChequeNumber, "Paid at dispatch")
                        } else {
                            "Paid at dispatch"
                        },
                        "chequeNumber" to cleanChequeNumber,
                        "chequePersonName" to cleanChequePerson
                    )
                )
            } else {
                emptyList()
            }
            val hasIncomingPaymentMeta = resolvedTerm != DeliveryPaymentTerm.COD &&
                (resolvedFinalPaid > 0.0 || cleanChequeNumber.isNotBlank() || cleanChequePerson.isNotBlank())
            val resolvedLastPaidDate = when {
                canSyncInitialDelivPaidDate && resolvedFinalPaid > 0.0 && resolvedTerm != DeliveryPaymentTerm.COD -> normalizedDispatchDateKey
                existingDelivery?.lastPaidDate?.isNotBlank() == true -> existingDelivery.lastPaidDate
                resolvedFinalPaid > 0.0 && resolvedTerm != DeliveryPaymentTerm.COD -> normalizedDispatchDateKey
                else -> ""
            }
            val resolvedLastMethod = when {
                hasIncomingPaymentMeta && cleanMethod.isNotBlank() -> cleanMethod
                existingDelivery?.lastPaymentMethod?.isNotBlank() == true -> existingDelivery.lastPaymentMethod
                resolvedFinalPaid > 0.0 && resolvedTerm != DeliveryPaymentTerm.COD -> "Cash"
                else -> ""
            }
            val resolvedLastCollector = cleanCollector.ifBlank { existingDelivery?.lastCollectedBy.orEmpty() }
            val resolvedLastChequeNumber = if (PaymentChannels.isChequeMethod(resolvedLastMethod)) {
                cleanChequeNumber.ifBlank { existingDelivery?.lastChequeNumber.orEmpty() }
            } else {
                ""
            }
            val resolvedLastChequePerson = if (PaymentChannels.isChequeMethod(resolvedLastMethod)) {
                cleanChequePerson.ifBlank { existingDelivery?.lastChequePersonName.orEmpty() }
            } else {
                ""
            }
            val cleanFee = deliveryFee.coerceIn(0.0, 1_000_000.0)

            val itemsSummary = if (cleanDispatchedItems.isNotEmpty()) {
                cleanDispatchedItems.joinToString(", ") {
                    val metaParts = listOfNotNull(
                        it.itemSize.takeIf { s -> s.isNotBlank() },
                        ItemCatalogUtils.normalizeBrandType(it.brandType).takeIf { b -> b.isNotBlank() },
                        if (it.gift) "Gift" else null
                    )
                    val metaSuffix = if (metaParts.isNotEmpty()) " (${metaParts.joinToString(" • ")})" else ""
                    "${DateKeyUtils.formatQty(it.qty)} ${it.unit} ${it.itemName}$metaSuffix"
                }.take(200)
            } else {
                "${DateKeyUtils.formatQty(effectiveDispatchedQty)} ${batch.unit} ${batch.productName}".take(200)
            }

            val delivRef = if (existingDeliveryDoc != null && existingDeliveryDoc.exists()) {
                existingDeliveryDoc.reference
            } else {
                deliveriesCol.document()
            }
            docPath = delivRef.path

            val existingIds = latestBatch.effectiveDeliveryIds
            val dispatchNum = if (existingDelivery != null) {
                existingDelivery.dispatchNumber.coerceIn(1, 1000)
            } else {
                (existingIds.size + 1).coerceIn(1, 1000)
            }
            val updatedDeliveryIds = (existingIds + delivRef.id).distinct().take(100)

            val orderDoc = if (batch.orderId.isNotBlank()) {
                getDocumentSafe(userDoc.collection("orders").document(batch.orderId))
            } else {
                null
            }

            val resolvedBatchTargetQty = if (finalMergedProdItems.isNotEmpty()) {
                maxOf(batch.targetQty, finalMergedProdItems.sumOf { it.targetQty }).coerceIn(0.01, 1_000_000.0)
            } else {
                batch.targetQty.coerceIn(0.01, 1_000_000.0)
            }
            val resolvedBatchProductName = if (finalMergedProdItems.isNotEmpty() && appendedExtraLines.isNotEmpty()) {
                finalMergedProdItems.joinToString(", ") { it.itemName }.take(100)
            } else {
                batch.productName.trim().take(100)
            }
            val allItemsComplete = if (finalMergedProdItems.isNotEmpty()) {
                finalMergedProdItems.all { it.producedQty >= it.targetQty - 0.001 }
            } else {
                nextTotalProduced >= resolvedBatchTargetQty - 0.001
            }
            val newProdStatus = if (allItemsComplete || nextTotalProduced >= resolvedBatchTargetQty - 0.001) {
                ProductionStatus.COMPLETED
            } else {
                ProductionStatus.IN_PROGRESS
            }

            val writeBatch = db.batch()
            val delivItemsMap = deliveryLineItemsToMaps(cleanDispatchedItems)
            if (existingDeliveryDoc != null && existingDeliveryDoc.exists()) {
                val existingDelivStatus = existingDeliveryDoc.getString("status") ?: DeliveryStatus.PENDING.name
                writeBatch.update(
                    delivRef,
                    mapOf(
                        "dateKey" to normalizedDispatchDateKey,
                        "orderId" to batch.orderId,
                        "productionId" to batch.id,
                        "dispatchNumber" to dispatchNum,
                        "totalDispatchedQty" to effectiveDispatchedQty,
                        "items" to delivItemsMap,
                        "customerName" to cleanCustomer,
                        "customerPhone" to cleanPhone,
                        "deliveryAddress" to cleanAddress,
                        "itemsSummary" to itemsSummary,
                        "deliveryMedia" to deliveryMedia.name,
                        "driverName" to cleanDriver,
                        "vehicleNote" to cleanVehicle,
                        "courierName" to cleanCourierName,
                        "courierBranch" to cleanCourierBranch,
                        "courierSlipNo" to cleanCourierSlipNo,
                        "companyChallanNo" to cleanCompanyChallanNo,
                        "conditionEnabled" to conditionEnabled,
                        "conditionAmount" to cleanConditionAmt,
                        "conditionReceived" to cleanConditionReceived,
                        "conditionReceivedDate" to cleanConditionReceivedDate,
                        "deliveryAmount" to cleanDeliveryAmt,
                        "paymentTerm" to resolvedTerm.name,
                        "paidAmount" to resolvedFinalPaid,
                        "dueAmount" to resolvedFinalDue,
                        "lastPaidDate" to resolvedLastPaidDate,
                        "lastPaymentMethod" to resolvedLastMethod,
                        "lastCollectedBy" to resolvedLastCollector,
                        "lastChequeNumber" to resolvedLastChequeNumber,
                        "lastChequePersonName" to resolvedLastChequePerson,
                        "paymentHistory" to resolvedPaymentHistoryMaps,
                        "codAmount" to cleanCod,
                        "deliveryFee" to cleanFee,
                        "courierChargePayer" to courierChargePayer.name,
                        "notes" to cleanNotes,
                        "status" to existingDelivStatus,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                writeBatch.set(
                    delivRef,
                    mapOf(
                        "userId" to uid,
                        "dateKey" to normalizedDispatchDateKey,
                        "orderId" to batch.orderId,
                        "productionId" to batch.id,
                        "dispatchNumber" to dispatchNum,
                        "totalDispatchedQty" to effectiveDispatchedQty,
                        "items" to delivItemsMap,
                        "customerName" to cleanCustomer,
                        "customerPhone" to cleanPhone,
                        "deliveryAddress" to cleanAddress,
                        "itemsSummary" to itemsSummary,
                        "deliveryMedia" to deliveryMedia.name,
                        "driverName" to cleanDriver,
                        "vehicleNote" to cleanVehicle,
                        "courierName" to cleanCourierName,
                        "courierBranch" to cleanCourierBranch,
                        "courierSlipNo" to cleanCourierSlipNo,
                        "companyChallanNo" to cleanCompanyChallanNo,
                        "conditionEnabled" to conditionEnabled,
                        "conditionAmount" to cleanConditionAmt,
                        "conditionReceived" to cleanConditionReceived,
                        "conditionReceivedDate" to cleanConditionReceivedDate,
                        "deliveryAmount" to cleanDeliveryAmt,
                        "paymentTerm" to resolvedTerm.name,
                        "paidAmount" to resolvedFinalPaid,
                        "dueAmount" to resolvedFinalDue,
                        "lastPaidDate" to resolvedLastPaidDate,
                        "lastPaymentMethod" to resolvedLastMethod,
                        "lastCollectedBy" to resolvedLastCollector,
                        "lastChequeNumber" to resolvedLastChequeNumber,
                        "lastChequePersonName" to resolvedLastChequePerson,
                        "paymentHistory" to resolvedPaymentHistoryMaps,
                        "codAmount" to cleanCod,
                        "deliveryFee" to cleanFee,
                        "courierChargePayer" to courierChargePayer.name,
                        "notes" to cleanNotes,
                        "status" to DeliveryStatus.PENDING.name,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            val allRuns = (latestBatch.productionRuns + extraRuns).takeLast(100)
            val linkedOrder = orderDoc?.toObject(CustomerOrder::class.java)
            val resolvedBatchLinks = Dec2026ProductionRawMaterialSync.sanitizeLinks(
                batch.rawMaterialLinks.ifEmpty { latestBatch.rawMaterialLinks }
            )
            val needsDec26Sync = Dec2026ProductionRawMaterialSync.isDecember2026DateKey(normalizedBatchDateKey) ||
                latestBatch.linkedRawMaterialIds.isNotEmpty()
            val dec26LinkedIds = if (needsDec26Sync) {
                val dec26Overrides = buildMap<String, List<RawMaterialLinkSpec>> {
                    finalMergedProdItems.forEach { line ->
                        val links = line.rawMaterialLinks.ifEmpty {
                            if (finalMergedProdItems.size == 1) resolvedBatchLinks else emptyList()
                        }
                        if (links.isNotEmpty()) {
                            put(ItemCatalogUtils.normalizeItemName(line.itemName).lowercase(), links)
                        }
                    }
                    if (finalMergedProdItems.isEmpty() && resolvedBatchLinks.isNotEmpty()) {
                        put(ItemCatalogUtils.normalizeItemName(resolvedBatchProductName).lowercase(), resolvedBatchLinks)
                    }
                }
                val dec26Ctx = loadDec2026SyncContext(userDoc, itemOverrides = dec26Overrides)
                syncDec2026BatchRawMaterialsInBatch(
                    uid = uid,
                    userDoc = userDoc,
                    writeBatch = writeBatch,
                    batch = latestBatch.copy(
                        dateKey = normalizedBatchDateKey,
                        productName = resolvedBatchProductName,
                        targetQty = resolvedBatchTargetQty,
                        producedQty = nextTotalProduced,
                        deliveredQty = nextTotalDelivered,
                        items = finalMergedProdItems,
                        productionRuns = allRuns,
                        rawMaterialLinks = resolvedBatchLinks,
                        status = newProdStatus.name
                    ),
                    linkedOrder = linkedOrder,
                    context = dec26Ctx
                )
            } else {
                latestBatch.linkedRawMaterialIds
            }
            writeBatch.update(
                prodRef,
                mapOf(
                    "dateKey" to normalizedBatchDateKey,
                    "productName" to resolvedBatchProductName,
                    "batchCode" to batch.batchCode.trim().take(40),
                    "targetQty" to resolvedBatchTargetQty,
                    "unit" to batch.unit.trim().ifBlank { "pcs" }.take(20),
                    "unitPrice" to batch.unitPrice.coerceIn(0.0, 10_000_000.0),
                    "shiftOrLine" to batch.shiftOrLine.trim().take(60),
                    "supervisor" to batch.supervisor.trim().take(60),
                    "rawMaterialNotes" to batch.rawMaterialNotes.trim().take(300),
                    "rawMaterialLinks" to rawMaterialLinksToMaps(resolvedBatchLinks),
                    "producedQty" to nextTotalProduced,
                    "deliveredQty" to nextTotalDelivered,
                    "items" to productionLineItemsToMaps(finalMergedProdItems),
                    "productionRuns" to productionRunsToMaps(allRuns, normalizedBatchDateKey),
                    "status" to newProdStatus.name,
                    "deliveryId" to delivRef.id,
                    "deliveryIds" to updatedDeliveryIds,
                    "customerName" to cleanCustomer,
                    "customerPhone" to cleanPhone,
                    "deliveryAddress" to cleanAddress,
                    "linkedRawMaterialIds" to dec26LinkedIds,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            if (orderDoc != null && orderDoc.exists()) {
                val currentOrderStatus = orderDoc.getString("status") ?: OrderStatus.PENDING.name
                if (currentOrderStatus != OrderStatus.CANCELLED.name && currentOrderStatus != "DELIVERED") {
                    val nextOrderStatus = if (newProdStatus == ProductionStatus.COMPLETED) {
                        OrderStatus.READY.name
                    } else {
                        OrderStatus.IN_PRODUCTION.name
                    }
                    writeBatch.update(
                        orderDoc.reference,
                        mapOf(
                            "status" to nextOrderStatus,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }

            val excessCustomerName = customerName.trim().ifBlank { latestBatch.customerName }
            val ownExcessIds = ExcessProductionCarryoverCalculator.calculateSyncTargets(
                batchId = batch.id,
                productName = batch.productName,
                customerName = excessCustomerName,
                targetQty = batch.targetQty,
                producedQty = nextTotalProduced,
                deliveredQty = nextTotalDelivered,
                unit = batch.unit,
                items = mergedProdItems,
                previousItems = latestBatch.items
            ).map { it.docId }.toSet()
            val consumedDocIds = applyDailyProductionConsumptionsInBatch(
                userDoc = userDoc,
                writeBatch = writeBatch,
                consumptions = dailyProdConsumptions,
                excludedDocIds = ownExcessIds
            )
            syncExcessProductionToDailyPoolInBatch(
                uid = uid,
                userDoc = userDoc,
                writeBatch = writeBatch,
                batchId = batch.id,
                dateKey = normalizedDispatchDateKey,
                customerName = excessCustomerName,
                productName = batch.productName,
                batchCode = batch.batchCode,
                targetQty = batch.targetQty,
                producedQty = nextTotalProduced,
                deliveredQty = nextTotalDelivered,
                unit = batch.unit,
                shiftOrLine = batch.shiftOrLine,
                supervisor = batch.supervisor,
                items = mergedProdItems,
                previousItems = latestBatch.items,
                previousBatchHadExcess = latestBatch.excessProducedQty > 0.001,
                alreadyWrittenDocIds = consumedDocIds
            )
            val synced = writeBatch.commit().awaitWrite(OperationType.WRITE, docPath, onDelayedFailure)
            Result.success(synced)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteProduction(userId: String, productionId: String): Result<Unit> {
        var docPath = "users/$userId/productions/$productionId"
        return try {
            val uid = requireMatchingUser(userId)
            require(productionId.isNotBlank()) { "Production ID is required." }
            val userDoc = db.collection("users").document(uid)
            val docRef = userDoc.collection("productions").document(productionId)
            docPath = docRef.path
            val existingBatch = getDocumentSafe(docRef)?.toObject(ProductionBatch::class.java)
            val writeBatch = db.batch()
            if (existingBatch != null && existingBatch.excessProducedQty > 0.001) {
                syncExcessProductionToDailyPoolInBatch(
                    uid = uid,
                    userDoc = userDoc,
                    writeBatch = writeBatch,
                    batchId = existingBatch.id,
                    dateKey = existingBatch.dateKey,
                    customerName = existingBatch.customerName,
                    productName = existingBatch.productName,
                    batchCode = existingBatch.batchCode,
                    targetQty = existingBatch.targetQty,
                    producedQty = 0.0,
                    deliveredQty = existingBatch.deliveredQty,
                    unit = existingBatch.unit,
                    shiftOrLine = existingBatch.shiftOrLine,
                    supervisor = existingBatch.supervisor,
                    items = existingBatch.items.map { it.copy(producedQty = 0.0) },
                    previousItems = existingBatch.items,
                    previousBatchHadExcess = true
                )
            }
            val rmIdsToDelete = existingBatch?.linkedRawMaterialIds.orEmpty().toMutableSet()
            val bySourceRmSnap = getQuerySafe(
                userDoc.collection("rawMaterialEntries").whereEqualTo("sourceId", productionId)
            )
            bySourceRmSnap?.documents?.forEach { rDoc ->
                if (rDoc.id.startsWith("auto_dec26_") ||
                    rDoc.getString("referenceNo") == Dec2026ProductionRawMaterialSync.AUTO_DEC26_REF
                ) {
                    rmIdsToDelete.add(rDoc.id)
                }
            }
            val qcPrefix = ProductionQcSyncHelper.buildDeterministicQcDocPrefix(productionId)
            val linkedQcSnap = getQuerySafe(
                userDoc.collection("qcRecords")
                    .whereGreaterThanOrEqualTo(FieldPath.documentId(), qcPrefix)
                    .whereLessThan(FieldPath.documentId(), "$qcPrefix\uf8ff")
            )
            linkedQcSnap?.documents?.forEach { qDoc ->
                val qcObj = qDoc.toObject(QcRecord::class.java)
                qcObj?.linkedRawMaterialIds.orEmpty().forEach { rmId ->
                    if (rmId.isNotBlank()) rmIdsToDelete.add(rmId)
                }
                qcObj?.rawMaterialLinks.orEmpty().forEach { link ->
                    if (link.outEntryId.isNotBlank()) rmIdsToDelete.add(link.outEntryId)
                }
                writeBatch.delete(qDoc.reference)
            }
            rmIdsToDelete.filter { it.isNotBlank() }.forEach { rmId ->
                writeBatch.delete(userDoc.collection("rawMaterialEntries").document(rmId))
            }
            writeBatch.delete(docRef)
            writeBatch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Delivery Records Updates (Entries are Auto-Created from Production) ---

    suspend fun updateExistingDelivery(
        userId: String,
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
        courierChargePayer: com.example.data.model.CourierChargePayer = com.example.data.model.CourierChargePayer.COMPANY,
        notes: String,
        status: DeliveryStatus,
        paymentMethod: String = delivery.lastPaymentMethod,
        collectedBy: String = delivery.lastCollectedBy,
        chequeNumber: String = delivery.lastChequeNumber,
        chequePersonName: String = delivery.lastChequePersonName,
        onDelayedFailure: ((Throwable) -> Unit)? = null
    ): Result<Boolean> {
        var docPath = "users/$userId/deliveries/${delivery.id}"
        return try {
            val uid = requireMatchingUser(userId)
            require(delivery.id.isNotBlank()) { "Delivery ID is required." }
            val normalizedDateKey = validateDateKey(dateKey)
            val cleanCustomer = customerName.trim().take(80)
            val cleanPhone = customerPhone.trim().take(30)
            val cleanAddress = deliveryAddress.trim().take(200)
            val cleanItems = itemsSummary.trim().take(200)
            val cleanConditionAmt = if (conditionEnabled) conditionAmount.coerceIn(0.0, 100_000_000.0) else 0.0
            val cleanConditionReceived = conditionEnabled && conditionReceived
            val cleanConditionReceivedDate = if (cleanConditionReceived) {
                validateDateKey(conditionReceivedDate.ifBlank { normalizedDateKey })
            } else {
                ""
            }
            require(cleanCustomer.isNotEmpty()) { "Recipient name is required." }
            require(cleanItems.isNotEmpty()) { "Items summary is required." }

            val cleanDeliveryAmt = deliveryAmount.coerceIn(0.0, 100_000_000.0)
            val cleanPaid = paidAmount.coerceIn(0.0, 100_000_000.0)
            val cleanDue = dueAmount.coerceIn(0.0, 100_000_000.0)
            val resolvedTerm = when (paymentTerm) {
                DeliveryPaymentTerm.DUE -> if (cleanPaid > 0.0 && cleanDue > 0.009) {
                    DeliveryPaymentTerm.PARTIAL
                } else if (cleanDue <= 0.009 && cleanPaid > 0.0) {
                    DeliveryPaymentTerm.PAID
                } else {
                    DeliveryPaymentTerm.DUE
                }
                DeliveryPaymentTerm.PARTIAL -> if (cleanDue <= 0.009) DeliveryPaymentTerm.PAID else DeliveryPaymentTerm.PARTIAL
                DeliveryPaymentTerm.PAID -> DeliveryPaymentTerm.PAID
                DeliveryPaymentTerm.COD -> DeliveryPaymentTerm.COD
            }
            val finalCod = if (resolvedTerm == DeliveryPaymentTerm.COD) {
                codAmount.coerceIn(0.0, 100_000_000.0)
            } else {
                0.0
            }
            val finalDue = when (resolvedTerm) {
                DeliveryPaymentTerm.COD, DeliveryPaymentTerm.PAID -> 0.0
                else -> cleanDue
            }

            val cleanMethod = paymentMethod.trim().take(60)
            val cleanCollector = collectedBy.trim().take(80)
            val isCheque = resolvedTerm != DeliveryPaymentTerm.COD && PaymentChannels.isChequeMethod(cleanMethod)
            val cleanChequeNumber = if (isCheque) chequeNumber.trim().take(60) else ""
            val cleanChequePerson = if (isCheque) chequePersonName.trim().take(80) else ""
            val hasPaymentMeta = resolvedTerm != DeliveryPaymentTerm.COD &&
                (cleanPaid > 0.0 || cleanChequeNumber.isNotBlank() || cleanChequePerson.isNotBlank())
            val resolvedLastMethod = if (hasPaymentMeta) cleanMethod.ifBlank { "Cash" } else ""
            val resolvedLastCollector = if (hasPaymentMeta) cleanCollector else ""
            val prevDeliveryDate = DateKeyUtils.normalizeDateKey(delivery.dateKey) ?: delivery.dateKey
            val prevLastPaidDate = DateKeyUtils.normalizeDateKey(delivery.lastPaidDate) ?: delivery.lastPaidDate
            val existingHist = delivery.paymentHistory.toMutableList()
            val canSyncInitialPaidDate = normalizedDateKey != prevDeliveryDate &&
                existingHist.size <= 1 &&
                (prevLastPaidDate.isBlank() || prevLastPaidDate == prevDeliveryDate) &&
                (existingHist.isEmpty() ||
                    (DateKeyUtils.normalizeDateKey(existingHist[0].paidDate) ?: existingHist[0].paidDate) == prevDeliveryDate ||
                    existingHist[0].paidDate.isBlank())
            val resolvedLastPaidDate = when {
                !hasPaymentMeta -> ""
                canSyncInitialPaidDate -> normalizedDateKey
                delivery.lastPaidDate.isNotBlank() -> delivery.lastPaidDate
                else -> normalizedDateKey
            }
            val resolvedHistMaps = when {
                cleanPaid <= 0.0 -> emptyList()
                existingHist.isEmpty() -> listOf(
                    mapOf(
                        "amount" to cleanPaid.coerceIn(0.01, 100_000_000.0),
                        "paidDate" to normalizedDateKey,
                        "paymentMethod" to resolvedLastMethod.ifBlank { "Cash" },
                        "collectedBy" to resolvedLastCollector,
                        "referenceNote" to if (isCheque) {
                            PaymentChannels.formatChequeReference(cleanChequeNumber, "Delivery payment")
                        } else {
                            "Delivery payment"
                        },
                        "chequeNumber" to cleanChequeNumber,
                        "chequePersonName" to cleanChequePerson
                    )
                )
                else -> {
                    if (canSyncInitialPaidDate && existingHist.size == 1) {
                        existingHist[0] = existingHist[0].copy(paidDate = normalizedDateKey)
                    }
                    if (hasPaymentMeta) {
                        val lastIdx = existingHist.lastIndex
                        val lastEntry = existingHist[lastIdx]
                        existingHist[lastIdx] = lastEntry.copy(
                            paymentMethod = resolvedLastMethod.ifBlank { lastEntry.paymentMethod },
                            collectedBy = resolvedLastCollector.ifBlank { lastEntry.collectedBy },
                            chequeNumber = cleanChequeNumber,
                            chequePersonName = cleanChequePerson,
                            referenceNote = if (isCheque) {
                                PaymentChannels.formatChequeReference(cleanChequeNumber, lastEntry.referenceNote)
                            } else {
                                lastEntry.referenceNote
                            }
                        )
                    }
                    paymentHistoryToMaps(existingHist, normalizedDateKey, resolvedLastMethod.ifBlank { "Cash" })
                }
            }

            val docRef = db.collection("users").document(uid).collection("deliveries").document(delivery.id)
            docPath = docRef.path
            val synced = docRef.update(
                mapOf(
                    "dateKey" to normalizedDateKey,
                    "orderId" to delivery.orderId,
                    "productionId" to delivery.productionId,
                    "customerName" to cleanCustomer,
                    "customerPhone" to cleanPhone,
                    "deliveryAddress" to cleanAddress,
                    "itemsSummary" to cleanItems,
                    "deliveryMedia" to deliveryMedia.name,
                    "driverName" to driverName.trim().take(60),
                    "vehicleNote" to vehicleNote.trim().take(60),
                    "courierName" to courierName.trim().take(80),
                    "courierBranch" to courierBranch.trim().take(80),
                    "courierSlipNo" to courierSlipNo.trim().take(60),
                    "companyChallanNo" to companyChallanNo.trim().take(60),
                    "conditionEnabled" to conditionEnabled,
                    "conditionAmount" to cleanConditionAmt,
                    "conditionReceived" to cleanConditionReceived,
                    "conditionReceivedDate" to cleanConditionReceivedDate,
                    "deliveryAmount" to cleanDeliveryAmt,
                    "paymentTerm" to resolvedTerm.name,
                    "paidAmount" to cleanPaid,
                    "dueAmount" to finalDue,
                    "lastPaidDate" to resolvedLastPaidDate,
                    "lastPaymentMethod" to resolvedLastMethod,
                    "lastCollectedBy" to resolvedLastCollector,
                    "lastChequeNumber" to cleanChequeNumber,
                    "lastChequePersonName" to cleanChequePerson,
                    "paymentHistory" to resolvedHistMaps,
                    "codAmount" to finalCod,
                    "deliveryFee" to deliveryFee.coerceIn(0.0, 1_000_000.0),
                    "courierChargePayer" to courierChargePayer.name,
                    "notes" to notes.trim().take(300),
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).awaitWrite(OperationType.UPDATE, docPath, onDelayedFailure)
            Result.success(synced)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun collectDeliveryPayment(
        userId: String,
        delivery: DeliveryRecord,
        amountPaidNow: Double,
        paidDate: String,
        paymentMethod: String,
        collectedBy: String,
        referenceNote: String,
        alsoSyncLinkedOrder: Boolean = true,
        chequeNumber: String = "",
        chequePersonName: String = "",
        onDelayedFailure: ((Throwable) -> Unit)? = null
    ): Result<Boolean> {
        var docPath = "users/$userId/deliveries/${delivery.id}"
        return try {
            val uid = requireMatchingUser(userId)
            require(delivery.id.isNotBlank()) { "Delivery ID is required." }
            val normalizedPaidDate = validateDateKey(paidDate)
            val cleanMethod = paymentMethod.trim().ifBlank { "Cash" }.take(60)
            val cleanCollector = collectedBy.trim().take(80)
            val isCheque = PaymentChannels.isChequeMethod(cleanMethod)
            val cleanChequeNumber = if (isCheque) chequeNumber.trim().take(60) else ""
            val cleanChequePerson = if (isCheque) chequePersonName.trim().take(80) else ""
            val rawRef = referenceNote.trim().take(150)
            val cleanRef = if (isCheque) PaymentChannels.formatChequeReference(cleanChequeNumber, rawRef) else rawRef

            val userDoc = db.collection("users").document(uid)
            val delivRef = userDoc.collection("deliveries").document(delivery.id)
            docPath = delivRef.path

            val latestDeliv = getDocumentSafe(delivRef)?.toObject(DeliveryRecord::class.java) ?: delivery
            val currentPaid = latestDeliv.effectivePaidAmount
            val currentDue = maxOf(latestDeliv.effectiveDueAmount, latestDeliv.codAmount)
            require(currentDue > 0.009) { "This delivery has no remaining due or COD balance." }
            require(amountPaidNow > 0.0 && amountPaidNow <= 100_000_000.0) {
                "Payment amount must be greater than 0."
            }

            val appliedNow = amountPaidNow.coerceAtMost(currentDue)
            val nextPaid = (currentPaid + appliedNow).coerceIn(0.0, 100_000_000.0)
            val rawRemainingAfter = (currentDue - appliedNow).coerceAtLeast(0.0)
            val finalDue = if (rawRemainingAfter <= 0.009) 0.0 else rawRemainingAfter
            val nextTerm = if (finalDue <= 0.009) DeliveryPaymentTerm.PAID else DeliveryPaymentTerm.PARTIAL
            val nextCod = if (finalDue <= 0.009 || latestDeliv.isDeferredDueOrPartial) {
                0.0
            } else {
                (latestDeliv.codAmount - appliedNow).coerceAtLeast(0.0)
            }

            val baseHistory = latestDeliv.paymentHistory.toMutableList()
            if (baseHistory.isEmpty() && currentPaid > 0.0) {
                baseHistory.add(
                    PaymentEntry(
                        amount = currentPaid,
                        paidDate = DateKeyUtils.normalizeDateKey(latestDeliv.lastPaidDate.ifBlank { latestDeliv.dateKey })
                            ?: normalizedPaidDate,
                        paymentMethod = latestDeliv.lastPaymentMethod.ifBlank { "Previous Payment" },
                        collectedBy = latestDeliv.lastCollectedBy.trim().take(80),
                        referenceNote = "Prior paid balance",
                        chequeNumber = latestDeliv.lastChequeNumber.trim().take(60),
                        chequePersonName = latestDeliv.lastChequePersonName.trim().take(80)
                    )
                )
            }
            baseHistory.add(
                PaymentEntry(
                    amount = appliedNow,
                    paidDate = normalizedPaidDate,
                    paymentMethod = cleanMethod,
                    collectedBy = cleanCollector,
                    referenceNote = cleanRef,
                    chequeNumber = cleanChequeNumber,
                    chequePersonName = cleanChequePerson
                )
            )
            val boundedHistoryMaps = paymentHistoryToMaps(baseHistory, normalizedPaidDate, cleanMethod)

            val writeBatch = db.batch()
            writeBatch.update(
                delivRef,
                mapOf(
                    "paymentTerm" to nextTerm.name,
                    "paidAmount" to nextPaid,
                    "dueAmount" to finalDue,
                    "codAmount" to nextCod,
                    "lastPaidDate" to normalizedPaidDate,
                    "lastPaymentMethod" to cleanMethod,
                    "lastCollectedBy" to cleanCollector,
                    "lastChequeNumber" to cleanChequeNumber,
                    "lastChequePersonName" to cleanChequePerson,
                    "paymentHistory" to boundedHistoryMaps,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            if (alsoSyncLinkedOrder && latestDeliv.orderId.isNotBlank()) {
                val orderRef = userDoc.collection("orders").document(latestDeliv.orderId)
                val latestOrder = getDocumentSafe(orderRef)?.toObject(CustomerOrder::class.java)
                if (latestOrder != null &&
                    latestOrder.orderStatus != OrderStatus.CANCELLED &&
                    latestOrder.dueAmount > 0.009
                ) {
                    val orderApplied = appliedNow.coerceAtMost(latestOrder.dueAmount)
                    if (orderApplied > 0.009) {
                        val orderTotal = latestOrder.totalAmount.coerceAtLeast(0.0)
                        val orderPrevPaid = latestOrder.effectivePaidAmount
                        val rawOrderPaid = (orderPrevPaid + orderApplied).coerceIn(0.0, orderTotal)
                        val orderRem = (orderTotal - rawOrderPaid).coerceAtLeast(0.0)
                        val nextOrderPayStatus = when {
                            orderRem <= 0.009 -> PaymentStatus.PAID
                            rawOrderPaid > 0.0 -> PaymentStatus.PARTIAL
                            else -> PaymentStatus.UNPAID
                        }
                        val finalOrderPaid = if (nextOrderPayStatus == PaymentStatus.PAID) orderTotal else rawOrderPaid
                        val finalOrderDue = (orderTotal - finalOrderPaid).coerceAtLeast(0.0)

                        val orderHistory = latestOrder.paymentHistory.toMutableList()
                        if (orderHistory.isEmpty() && orderPrevPaid > 0.0) {
                            orderHistory.add(
                                PaymentEntry(
                                    amount = orderPrevPaid,
                                    paidDate = DateKeyUtils.normalizeDateKey(latestOrder.dateKey) ?: normalizedPaidDate,
                                    paymentMethod = latestOrder.lastPaymentMethod.ifBlank { "Previous Payment" },
                                    collectedBy = latestOrder.lastCollectedBy.trim().take(80),
                                    referenceNote = "Prior paid balance",
                                    chequeNumber = latestOrder.lastChequeNumber.trim().take(60),
                                    chequePersonName = latestOrder.lastChequePersonName.trim().take(80)
                                )
                            )
                        }
                        val fallbackOrderNote = "Delivery #${latestDeliv.dispatchNumber} payment"
                        val orderEntryRef = if (isCheque) {
                            PaymentChannels.formatChequeReference(cleanChequeNumber, rawRef.ifBlank { fallbackOrderNote })
                        } else {
                            cleanRef.ifBlank { fallbackOrderNote }
                        }
                        orderHistory.add(
                            PaymentEntry(
                                amount = orderApplied,
                                paidDate = normalizedPaidDate,
                                paymentMethod = cleanMethod,
                                collectedBy = cleanCollector,
                                referenceNote = orderEntryRef,
                                chequeNumber = cleanChequeNumber,
                                chequePersonName = cleanChequePerson
                            )
                        )
                        val orderHistMaps = paymentHistoryToMaps(orderHistory, normalizedPaidDate, cleanMethod)
                        writeBatch.update(
                            orderRef,
                            mapOf(
                                "paymentStatus" to nextOrderPayStatus.name,
                                "paidAmount" to finalOrderPaid,
                                "lastPaidDate" to normalizedPaidDate,
                                "lastPaymentMethod" to cleanMethod,
                                "lastCollectedBy" to cleanCollector,
                                "lastChequeNumber" to cleanChequeNumber,
                                "lastChequePersonName" to cleanChequePerson,
                                "paymentHistory" to orderHistMaps,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )

                        val linkedProds = getQuerySafe(
                            userDoc.collection("productions").whereEqualTo("orderId", latestOrder.id)
                        )
                        linkedProds?.documents?.forEach { prodDoc ->
                            writeBatch.update(
                                prodDoc.reference,
                                mapOf(
                                    "orderPaidAmount" to finalOrderPaid,
                                    "codAmount" to finalOrderDue,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        }
                    }
                }
            }

            val synced = writeBatch.commit().awaitWrite(OperationType.UPDATE, docPath, onDelayedFailure)
            Result.success(synced)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun markConditionPaymentReceived(
        userId: String,
        delivery: DeliveryRecord,
        receivedDate: String,
        alsoRecordOrderPayment: Boolean,
        collectedBy: String = "",
        onDelayedFailure: ((Throwable) -> Unit)? = null
    ): Result<Boolean> {
        var docPath = "users/$userId/deliveries/${delivery.id}"
        return try {
            val uid = requireMatchingUser(userId)
            require(delivery.id.isNotBlank()) { "Delivery ID is required." }
            require(delivery.conditionEnabled) { "This delivery does not have a condition payment." }
            val normalizedReceivedDate = validateDateKey(receivedDate)
            val cleanCollector = collectedBy.trim().take(80)

            val userDoc = db.collection("users").document(uid)
            val delivRef = userDoc.collection("deliveries").document(delivery.id)
            docPath = delivRef.path

            val writeBatch = db.batch()
            var nextCodForDelivery = delivery.codAmount.coerceIn(0.0, 100_000_000.0)

            if (alsoRecordOrderPayment && delivery.orderId.isNotBlank()) {
                val orderRef = userDoc.collection("orders").document(delivery.orderId)
                val orderSnap = getDocumentSafe(orderRef)
                val latestOrder = orderSnap?.toObject(CustomerOrder::class.java)
                if (latestOrder != null &&
                    latestOrder.orderStatus != OrderStatus.CANCELLED &&
                    latestOrder.dueAmount > 0.009
                ) {
                    val targetConditionAmt = when {
                        delivery.conditionAmount > 0.0 -> delivery.conditionAmount
                        delivery.codAmount > 0.0 -> delivery.codAmount
                        else -> latestOrder.dueAmount
                    }
                    val total = latestOrder.totalAmount.coerceAtLeast(0.0)
                    val currentPaid = latestOrder.effectivePaidAmount
                    val currentDue = (total - currentPaid).coerceAtLeast(0.0)
                    val appliedNow = targetConditionAmt.coerceIn(0.0, currentDue)

                    if (appliedNow > 0.009) {
                        val rawNewPaid = (currentPaid + appliedNow).coerceIn(0.0, total)
                        val remainingAfter = (total - rawNewPaid).coerceAtLeast(0.0)
                        val nextPaymentStatus = when {
                            remainingAfter <= 0.009 -> PaymentStatus.PAID
                            rawNewPaid > 0.0 -> PaymentStatus.PARTIAL
                            else -> PaymentStatus.UNPAID
                        }
                        val finalPaid = if (nextPaymentStatus == PaymentStatus.PAID) total else rawNewPaid
                        val finalDue = (total - finalPaid).coerceAtLeast(0.0)

                        val courierTag = delivery.courierName.trim().take(25)
                        val methodStr = if (courierTag.isNotEmpty()) {
                            "Condition ($courierTag)"
                        } else {
                            "Courier Condition"
                        }.take(60)
                        val challanRef = listOfNotNull(
                            delivery.courierBranch.trim().takeIf { it.isNotBlank() }?.let { "Branch: $it" },
                            delivery.courierSlipNo.trim().takeIf { it.isNotBlank() }?.let { "Challan/Inv: $it" },
                            delivery.companyChallanNo.trim().takeIf { it.isNotBlank() }?.let { "Co. Challan: $it" }
                        ).joinToString(" • ").take(150)

                        val baseHistory = latestOrder.paymentHistory.toMutableList()
                        if (baseHistory.isEmpty() && currentPaid > 0.0) {
                            baseHistory.add(
                                PaymentEntry(
                                    amount = currentPaid,
                                    paidDate = DateKeyUtils.normalizeDateKey(latestOrder.dateKey) ?: normalizedReceivedDate,
                                    paymentMethod = latestOrder.lastPaymentMethod.ifBlank { "Previous Payment" },
                                    collectedBy = latestOrder.lastCollectedBy.trim().take(80),
                                    referenceNote = "Prior paid balance",
                                    chequeNumber = latestOrder.lastChequeNumber.trim().take(60),
                                    chequePersonName = latestOrder.lastChequePersonName.trim().take(80)
                                )
                            )
                        }
                        baseHistory.add(
                            PaymentEntry(
                                amount = appliedNow,
                                paidDate = normalizedReceivedDate,
                                paymentMethod = methodStr,
                                collectedBy = cleanCollector,
                                referenceNote = challanRef
                            )
                        )
                        val boundedHistoryMaps = paymentHistoryToMaps(baseHistory, normalizedReceivedDate, methodStr)

                        writeBatch.update(
                            orderRef,
                            mapOf(
                                "paymentStatus" to nextPaymentStatus.name,
                                "paidAmount" to finalPaid,
                                "lastPaidDate" to normalizedReceivedDate,
                                "lastPaymentMethod" to methodStr,
                                "lastCollectedBy" to cleanCollector,
                                "lastChequeNumber" to "",
                                "lastChequePersonName" to "",
                                "paymentHistory" to boundedHistoryMaps,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )

                        val linkedProds = getQuerySafe(
                            userDoc.collection("productions").whereEqualTo("orderId", latestOrder.id)
                        )
                        linkedProds?.documents?.forEach { prodDoc ->
                            writeBatch.update(
                                prodDoc.reference,
                                mapOf(
                                    "orderPaidAmount" to finalPaid,
                                    "codAmount" to finalDue,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        }
                        nextCodForDelivery = (nextCodForDelivery - appliedNow)
                            .coerceAtLeast(0.0)
                            .coerceAtMost(finalDue)
                    }
                }
            }

            writeBatch.update(
                delivRef,
                mapOf(
                    "conditionReceived" to true,
                    "conditionReceivedDate" to normalizedReceivedDate,
                    "codAmount" to nextCodForDelivery,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            val synced = writeBatch.commit().awaitWrite(OperationType.UPDATE, docPath, onDelayedFailure)
            Result.success(synced)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateDeliveryStatus(
        userId: String,
        deliveryId: String,
        status: DeliveryStatus,
        notes: String,
        onDelayedFailure: ((Throwable) -> Unit)? = null
    ): Result<Boolean> {
        var docPath = "users/$userId/deliveries/$deliveryId"
        return try {
            val uid = requireMatchingUser(userId)
            require(deliveryId.isNotBlank()) { "Delivery ID is required." }
            val docRef = db.collection("users").document(uid).collection("deliveries").document(deliveryId)
            docPath = docRef.path
            val synced = docRef.update(
                mapOf(
                    "status" to status.name,
                    "notes" to notes.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).awaitWrite(OperationType.UPDATE, docPath, onDelayedFailure)
            Result.success(synced)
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
            val userDoc = db.collection("users").document(uid)
            val delivRef = userDoc.collection("deliveries").document(deliveryId)
            docPath = delivRef.path

            val delivSnap = getDocumentSafe(delivRef)
            val deliv = delivSnap?.toObject(DeliveryRecord::class.java)
            val writeBatch = db.batch()

            if (deliv != null && deliv.productionId.isNotBlank()) {
                val prodRef = userDoc.collection("productions").document(deliv.productionId)
                val prodSnap = getDocumentSafe(prodRef)
                val batch = prodSnap?.toObject(ProductionBatch::class.java)
                if (batch != null) {
                    val removedQty = if (deliv.totalDispatchedQty > 0.0) {
                        deliv.totalDispatchedQty
                    } else {
                        deliv.items.sumOf { it.qty }
                    }
                    val removedByItem = deliv.items
                        .groupBy { it.itemName.trim().lowercase() }
                        .mapValues { (_, list) -> list.sumOf { it.qty } }

                    val updatedItems = batch.items.map { item ->
                        val dec = removedByItem[item.itemName.trim().lowercase()] ?: 0.0
                        item.copy(deliveredQty = (item.deliveredQty - dec).coerceAtLeast(0.0))
                    }
                    val nextDeliveredQty = if (updatedItems.isNotEmpty() && removedByItem.isNotEmpty()) {
                        updatedItems.sumOf { it.deliveredQty }.coerceAtLeast(0.0)
                    } else {
                        (batch.deliveredQty - removedQty).coerceAtLeast(0.0)
                    }
                    val remainingIds = batch.effectiveDeliveryIds.filter { it != deliveryId }
                    writeBatch.update(
                        prodRef,
                        mapOf(
                            "deliveredQty" to nextDeliveredQty,
                            "items" to productionLineItemsToMaps(updatedItems),
                            "deliveryId" to remainingIds.lastOrNull().orEmpty(),
                            "deliveryIds" to remainingIds,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    syncExcessProductionToDailyPoolInBatch(
                        uid = uid,
                        userDoc = userDoc,
                        writeBatch = writeBatch,
                        batchId = batch.id,
                        dateKey = batch.dateKey,
                        customerName = batch.customerName,
                        productName = batch.productName,
                        batchCode = batch.batchCode,
                        targetQty = batch.targetQty,
                        producedQty = batch.producedQty,
                        deliveredQty = nextDeliveredQty,
                        unit = batch.unit,
                        shiftOrLine = batch.shiftOrLine,
                        supervisor = batch.supervisor,
                        items = updatedItems,
                        previousItems = batch.items,
                        previousBatchHadExcess = batch.excessProducedQty > 0.001 ||
                            ExcessProductionCarryoverCalculator.totalExcessQty(
                                targetQty = batch.targetQty,
                                producedQty = batch.producedQty,
                                deliveredQty = nextDeliveredQty,
                                items = updatedItems
                            ) > 0.001
                    )
                }
            }

            writeBatch.delete(delivRef)
            writeBatch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Raw Material IN / OUT Ledger CRUD ---

    suspend fun saveRawMaterialEntry(
        userId: String,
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
        onDelayedFailure: ((Throwable) -> Unit)? = null
    ): Result<Boolean> {
        var docPath = "users/$userId/rawMaterialEntries"
        return try {
            val uid = requireMatchingUser(userId)
            val normalizedDateKey = validateDateKey(dateKey)
            val cleanName = RawMaterialLedgerCalculator.normalizeMaterialName(materialName)
            require(cleanName.isNotEmpty()) { "Raw material name is required." }
            val cleanNameLower = cleanName.lowercase()
            val cleanCategory = materialCategory.trim().take(60)
            val cleanSize = materialSize.trim().take(60)
            val cleanUnit = unit.trim().ifBlank { "kg" }.take(20)
            val resolvedNature = materialNature ?: RawMaterialClassificationHelper.inferNature(
                name = cleanName,
                category = cleanCategory,
                unit = cleanUnit,
                explicitNature = existingEntry?.materialNature.orEmpty()
            )
            val safeThreshold = lowStockThreshold.coerceIn(0.0, 1_000_000.0)
            val cleanSourceType = existingEntry?.sourceType?.takeIf { it.isNotBlank() } ?: RawMaterialSourceType.MANUAL.name
            val cleanSourceId = existingEntry?.sourceId.orEmpty().take(128)
            require(quantity > 0.0 && quantity <= 1_000_000.0) {
                "Quantity must be greater than 0."
            }
            val safeUnitCost = unitCost.coerceIn(0.0, 10_000_000.0)
            val safeTotalCost = (if (totalCost > 0.0) totalCost else quantity * safeUnitCost)
                .coerceIn(0.0, 100_000_000.0)
            val safePaid = if (entryType == RawMaterialEntryType.IN) {
                paidAmount.coerceIn(0.0, 100_000_000.0)
            } else {
                0.0
            }
            val cleanSupplier = if (entryType == RawMaterialEntryType.IN) supplierName.trim().take(80) else ""
            val cleanRef = referenceNo.trim().take(60)
            val cleanUsedFor = if (entryType == RawMaterialEntryType.OUT) usedFor.trim().take(100) else ""
            val cleanNotes = notes.trim().take(300)

            val col = db.collection("users").document(uid).collection("rawMaterialEntries")
            val synced = if (existingEntry == null || existingEntry.id.isBlank()) {
                val docRef = col.document()
                docPath = docRef.path
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "dateKey" to normalizedDateKey,
                        "entryType" to entryType.name,
                        "materialName" to cleanName,
                        "materialNameLower" to cleanNameLower,
                        "materialCategory" to cleanCategory,
                        "materialSize" to cleanSize,
                        "materialNature" to resolvedNature.name,
                        "lowStockThreshold" to safeThreshold,
                        "sourceType" to cleanSourceType,
                        "sourceId" to cleanSourceId,
                        "quantity" to quantity,
                        "unit" to cleanUnit,
                        "unitCost" to safeUnitCost,
                        "totalCost" to safeTotalCost,
                        "paidAmount" to safePaid,
                        "supplierName" to cleanSupplier,
                        "referenceNo" to cleanRef,
                        "usedFor" to cleanUsedFor,
                        "notes" to cleanNotes,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).awaitWrite(OperationType.CREATE, docPath, onDelayedFailure)
            } else {
                val docRef = col.document(existingEntry.id)
                docPath = docRef.path
                docRef.update(
                    mapOf(
                        "dateKey" to normalizedDateKey,
                        "entryType" to entryType.name,
                        "materialName" to cleanName,
                        "materialNameLower" to cleanNameLower,
                        "materialCategory" to cleanCategory,
                        "materialSize" to cleanSize,
                        "materialNature" to resolvedNature.name,
                        "lowStockThreshold" to safeThreshold,
                        "sourceType" to cleanSourceType,
                        "sourceId" to cleanSourceId,
                        "quantity" to quantity,
                        "unit" to cleanUnit,
                        "unitCost" to safeUnitCost,
                        "totalCost" to safeTotalCost,
                        "paidAmount" to safePaid,
                        "supplierName" to cleanSupplier,
                        "referenceNo" to cleanRef,
                        "usedFor" to cleanUsedFor,
                        "notes" to cleanNotes,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).awaitWrite(OperationType.UPDATE, docPath, onDelayedFailure)
            }
            Result.success(synced)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (existingEntry == null) OperationType.CREATE else OperationType.UPDATE,
                docPath
            )
            Result.failure(e)
        }
    }

    suspend fun deleteRawMaterialEntry(userId: String, entryId: String): Result<Unit> {
        var docPath = "users/$userId/rawMaterialEntries/$entryId"
        return try {
            val uid = requireMatchingUser(userId)
            require(entryId.isNotBlank()) { "Raw material entry ID is required." }
            val docRef = db.collection("users").document(uid).collection("rawMaterialEntries").document(entryId)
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

    // --- QC Inspection & Packing CRUD / Batch / Dispatch ---

    suspend fun saveQcRecord(
        userId: String,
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
        rawMaterialLinks: List<RawMaterialLinkSpec> = emptyList(),
        onDelayedFailure: ((Throwable) -> Unit)? = null
    ): Result<Boolean> {
        var docPath = "users/$userId/qcRecords"
        return try {
            val uid = requireMatchingUser(userId)
            val normalizedDateKey = validateDateKey(dateKey)
            val cleanBrand = ItemCatalogUtils.normalizeBrandType(brandType)
                .ifBlank { ItemCatalogUtils.BRANDED }
            require(
                cleanBrand == ItemCatalogUtils.BRANDED || cleanBrand == ItemCatalogUtils.NON_BRANDED
            ) { "Brand type must be Branded or Non Branded." }

            val cleanCustomer = DailyProductionPoolCalculator.normalizeCustomerName(customerName)
            val cleanCustomerLower = DailyProductionPoolCalculator.normalizeCustomerKey(cleanCustomer)
            if (cleanBrand == ItemCatalogUtils.BRANDED) {
                require(cleanCustomer.isNotEmpty()) { "Customer name is required for Branded QC entry." }
            }

            val cleanItem = ItemCatalogUtils.normalizeItemName(itemName)
            require(cleanItem.isNotEmpty()) { "Item name is required." }
            val cleanItemLower = cleanItem.lowercase()
            val cleanSize = ItemCatalogUtils.normalizeItemSize(itemSize)
            val cleanUnit = unit.trim().ifBlank { "pcs" }.take(20)
            val cleanInspector = inspectorName.trim().take(60)
            val cleanPackBatch = packBatchNo.trim().take(60)
            val cleanNotes = notes.trim().take(300)

            require(qcPassedQty > 0.0 && qcPassedQty <= 1_000_000.0) {
                "QC passed quantity must be greater than 0."
            }
            require(packedQty >= 0.0 && packedQty <= 1_000_000.0) {
                "Packed quantity must be between 0 and 1,000,000."
            }
            require(rejectedQty >= 0.0 && rejectedQty <= 1_000_000.0) {
                "Rejected quantity must be between 0 and 1,000,000."
            }
            require(dispatchedQty >= 0.0 && dispatchedQty <= 1_000_000.0) {
                "Dispatched quantity must be between 0 and 1,000,000."
            }
            require(packedQty >= dispatchedQty - 0.001) {
                "Packed qty cannot be less than dispatched qty (${DateKeyUtils.formatQty(dispatchedQty)})."
            }
            val safeDispatchedQty = dispatchedQty.coerceIn(0.0, packedQty)

            val userDoc = db.collection("users").document(uid)
            val col = userDoc.collection("qcRecords")
            val writeBatch = db.batch()
            val docRef = if (existingRecord == null || existingRecord.id.isBlank()) {
                col.document()
            } else {
                col.document(existingRecord.id)
            }
            docPath = docRef.path

            val prevLinkedIds = existingRecord?.let {
                (it.linkedRawMaterialIds + it.rawMaterialLinks.mapNotNull { l -> l.outEntryId.takeIf(String::isNotBlank) }).distinct()
            }.orEmpty()
            val balanceIndex = if (rawMaterialLinks.isNotEmpty() || prevLinkedIds.isNotEmpty()) {
                loadRawMaterialBalanceIndex(userDoc)
            } else {
                emptyMap()
            }
            val usedForLabel = "QC: $cleanItem (${DateKeyUtils.formatQty(qcPassedQty)} $cleanUnit)"
            val (linkMaps, linkedIds) = syncLinkedRawMaterialOutEntriesInBatch(
                uid = uid,
                userDoc = userDoc,
                writeBatch = writeBatch,
                sourceType = RawMaterialSourceType.QC,
                sourceId = docRef.id,
                dateKey = normalizedDateKey,
                usedForLabel = usedForLabel,
                baseQty = qcPassedQty,
                expectedNature = RawMaterialNature.COUNTABLE,
                links = rawMaterialLinks,
                previousLinkedIds = prevLinkedIds,
                balanceIndex = balanceIndex
            )

            val synced = if (existingRecord == null || existingRecord.id.isBlank()) {
                writeBatch.set(
                    docRef,
                    mapOf(
                        "userId" to uid,
                        "dateKey" to normalizedDateKey,
                        "customerName" to cleanCustomer,
                        "customerNameLower" to cleanCustomerLower,
                        "itemName" to cleanItem,
                        "itemNameLower" to cleanItemLower,
                        "itemSize" to cleanSize,
                        "brandType" to cleanBrand,
                        "qcPassedQty" to qcPassedQty,
                        "packedQty" to packedQty,
                        "rejectedQty" to rejectedQty,
                        "dispatchedQty" to safeDispatchedQty,
                        "unit" to cleanUnit,
                        "inspectorName" to cleanInspector,
                        "packBatchNo" to cleanPackBatch,
                        "notes" to cleanNotes,
                        "rawMaterialLinks" to linkMaps,
                        "linkedRawMaterialIds" to linkedIds,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                writeBatch.commit().awaitWrite(OperationType.CREATE, docPath, onDelayedFailure)
            } else {
                writeBatch.update(
                    docRef,
                    mapOf(
                        "dateKey" to normalizedDateKey,
                        "customerName" to cleanCustomer,
                        "customerNameLower" to cleanCustomerLower,
                        "itemName" to cleanItem,
                        "itemNameLower" to cleanItemLower,
                        "itemSize" to cleanSize,
                        "brandType" to cleanBrand,
                        "qcPassedQty" to qcPassedQty,
                        "packedQty" to packedQty,
                        "rejectedQty" to rejectedQty,
                        "dispatchedQty" to safeDispatchedQty,
                        "unit" to cleanUnit,
                        "inspectorName" to cleanInspector,
                        "packBatchNo" to cleanPackBatch,
                        "notes" to cleanNotes,
                        "rawMaterialLinks" to linkMaps,
                        "linkedRawMaterialIds" to linkedIds,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                writeBatch.commit().awaitWrite(OperationType.UPDATE, docPath, onDelayedFailure)
            }
            Result.success(synced)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (existingRecord == null) OperationType.CREATE else OperationType.UPDATE,
                docPath
            )
            Result.failure(e)
        }
    }

    suspend fun saveQcRecordBatch(
        userId: String,
        dateKey: String,
        items: List<QcBatchItemInput>,
        inspectorName: String,
        packBatchNo: String,
        notes: String,
        onDelayedFailure: ((Throwable) -> Unit)? = null
    ): Result<Boolean> {
        var docPath = "users/$userId/qcRecords"
        return try {
            val uid = requireMatchingUser(userId)
            val normalizedDateKey = validateDateKey(dateKey)
            require(items.isNotEmpty()) { "Add at least 1 QC item." }
            require(items.size <= 50) { "Maximum 50 QC items can be saved in one batch." }

            val cleanInspector = inspectorName.trim().take(60)
            val cleanPackBatch = packBatchNo.trim().take(60)
            val cleanNotes = notes.trim().take(300)

            data class SanitizedQcItem(
                val cleanCustomer: String,
                val cleanCustomerLower: String,
                val cleanItem: String,
                val cleanItemLower: String,
                val cleanSize: String,
                val cleanBrand: String,
                val qcPassedQty: Double,
                val packedQty: Double,
                val rejectedQty: Double,
                val cleanUnit: String,
                val rawMaterialLinks: List<RawMaterialLinkSpec>
            )

            val sanitized = items.mapIndexed { idx, raw ->
                val cleanBrand = ItemCatalogUtils.normalizeBrandType(raw.brandType)
                    .ifBlank { ItemCatalogUtils.BRANDED }
                require(
                    cleanBrand == ItemCatalogUtils.BRANDED || cleanBrand == ItemCatalogUtils.NON_BRANDED
                ) { "Item #${idx + 1}: Brand type must be Branded or Non Branded." }

                val cleanCustomer = DailyProductionPoolCalculator.normalizeCustomerName(raw.customerName)
                val cleanCustomerLower = DailyProductionPoolCalculator.normalizeCustomerKey(cleanCustomer)
                if (cleanBrand == ItemCatalogUtils.BRANDED) {
                    require(cleanCustomer.isNotEmpty()) {
                        "Item #${idx + 1}: Customer name is required for Branded QC entry."
                    }
                }

                val cleanItem = ItemCatalogUtils.normalizeItemName(raw.itemName)
                require(cleanItem.isNotEmpty()) { "Item #${idx + 1}: Item name is required." }
                require(raw.qcPassedQty > 0.0 && raw.qcPassedQty <= 1_000_000.0) {
                    "Item #${idx + 1}: QC passed quantity must be greater than 0."
                }
                require(raw.packedQty >= 0.0 && raw.packedQty <= 1_000_000.0) {
                    "Item #${idx + 1}: Packed quantity must be 0 or more."
                }
                require(raw.rejectedQty >= 0.0 && raw.rejectedQty <= 1_000_000.0) {
                    "Item #${idx + 1}: Rejected quantity must be 0 or more."
                }
                SanitizedQcItem(
                    cleanCustomer = cleanCustomer,
                    cleanCustomerLower = cleanCustomerLower,
                    cleanItem = cleanItem,
                    cleanItemLower = cleanItem.lowercase(),
                    cleanSize = ItemCatalogUtils.normalizeItemSize(raw.itemSize),
                    cleanBrand = cleanBrand,
                    qcPassedQty = raw.qcPassedQty,
                    packedQty = raw.packedQty,
                    rejectedQty = raw.rejectedQty,
                    cleanUnit = raw.unit.trim().ifBlank { "pcs" }.take(20),
                    rawMaterialLinks = raw.rawMaterialLinks
                )
            }

            val userDoc = db.collection("users").document(uid)
            val col = userDoc.collection("qcRecords")
            val writeBatch = db.batch()
            val hasAnyLinks = sanitized.any { it.rawMaterialLinks.isNotEmpty() }
            val balanceIndex = if (hasAnyLinks) loadRawMaterialBalanceIndex(userDoc) else emptyMap()

            for (entry in sanitized) {
                val docRef = col.document()
                docPath = docRef.path
                val usedForLabel = "QC: ${entry.cleanItem} (${DateKeyUtils.formatQty(entry.qcPassedQty)} ${entry.cleanUnit})"
                val (linkMaps, linkedIds) = syncLinkedRawMaterialOutEntriesInBatch(
                    uid = uid,
                    userDoc = userDoc,
                    writeBatch = writeBatch,
                    sourceType = RawMaterialSourceType.QC,
                    sourceId = docRef.id,
                    dateKey = normalizedDateKey,
                    usedForLabel = usedForLabel,
                    baseQty = entry.qcPassedQty,
                    expectedNature = RawMaterialNature.COUNTABLE,
                    links = entry.rawMaterialLinks,
                    previousLinkedIds = emptyList(),
                    balanceIndex = balanceIndex
                )
                writeBatch.set(
                    docRef,
                    mapOf(
                        "userId" to uid,
                        "dateKey" to normalizedDateKey,
                        "customerName" to entry.cleanCustomer,
                        "customerNameLower" to entry.cleanCustomerLower,
                        "itemName" to entry.cleanItem,
                        "itemNameLower" to entry.cleanItemLower,
                        "itemSize" to entry.cleanSize,
                        "brandType" to entry.cleanBrand,
                        "qcPassedQty" to entry.qcPassedQty,
                        "packedQty" to entry.packedQty,
                        "rejectedQty" to entry.rejectedQty,
                        "dispatchedQty" to 0.0,
                        "unit" to entry.cleanUnit,
                        "inspectorName" to cleanInspector,
                        "packBatchNo" to cleanPackBatch,
                        "notes" to cleanNotes,
                        "rawMaterialLinks" to linkMaps,
                        "linkedRawMaterialIds" to linkedIds,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            val synced = writeBatch.commit().awaitWrite(OperationType.CREATE, docPath, onDelayedFailure)
            Result.success(synced)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateQcDispatchedQty(
        userId: String,
        record: QcRecord,
        newDispatchedQty: Double,
        onDelayedFailure: ((Throwable) -> Unit)? = null
    ): Result<Boolean> {
        var docPath = "users/$userId/qcRecords/${record.id}"
        return try {
            val uid = requireMatchingUser(userId)
            require(record.id.isNotBlank()) { "QC record ID is required." }
            require(newDispatchedQty >= 0.0 && newDispatchedQty <= record.packedQty + 0.001) {
                "Dispatched qty cannot exceed packed qty (${DateKeyUtils.formatQty(record.packedQty)})."
            }
            val safeDispatched = newDispatchedQty.coerceIn(0.0, record.packedQty)
            val docRef = db.collection("users").document(uid).collection("qcRecords").document(record.id)
            docPath = docRef.path
            val synced = docRef.update(
                mapOf(
                    "dispatchedQty" to safeDispatched,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).awaitWrite(OperationType.UPDATE, docPath, onDelayedFailure)
            Result.success(synced)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteQcRecord(userId: String, recordId: String): Result<Unit> {
        var docPath = "users/$userId/qcRecords/$recordId"
        return try {
            val uid = requireMatchingUser(userId)
            require(recordId.isNotBlank()) { "QC record ID is required." }
            val userDoc = db.collection("users").document(uid)
            val docRef = userDoc.collection("qcRecords").document(recordId)
            docPath = docRef.path
            val existingQc = getDocumentSafe(docRef)?.toObject(QcRecord::class.java)
            val writeBatch = db.batch()
            val rawCol = userDoc.collection("rawMaterialEntries")
            val linkedIds = (
                existingQc?.linkedRawMaterialIds.orEmpty() +
                    existingQc?.rawMaterialLinks.orEmpty().mapNotNull { it.outEntryId.takeIf(String::isNotBlank) }
                ).filter { it.isNotBlank() }.toMutableSet()
            val queriedLinked = getQuerySafe(
                rawCol.whereEqualTo("sourceType", RawMaterialSourceType.QC.name)
                    .whereEqualTo("sourceId", recordId)
            )
            queriedLinked?.documents?.forEach { linkedIds.add(it.id) }
            linkedIds.forEach { outId -> writeBatch.delete(rawCol.document(outId)) }
            writeBatch.delete(docRef)
            writeBatch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Full Device & Google Drive Backup / Restore ---

    suspend fun exportFullBackupSnapshot(userId: String): Result<DailyOpsBackupSnapshot> {
        var currentPath = "users/$userId"
        return try {
            val uid = requireMatchingUser(userId)
            val userDoc = db.collection("users").document(uid)
            val collectionsMap = linkedMapOf<String, List<BackupDocRecord>>()

            for (colName in BackupSchema.USER_COLLECTIONS) {
                val colRef = userDoc.collection(colName)
                currentPath = colRef.path
                val snap = getQuerySafe(colRef)
                val records = snap?.documents.orEmpty().map { doc ->
                    BackupDocRecord(
                        id = doc.id,
                        fields = doc.data ?: emptyMap()
                    )
                }
                collectionsMap[colName] = records
            }

            val settingsRef = userDoc.collection("settings").document(BackupSchema.PROFIT_SETTINGS_DOC_ID)
            currentPath = settingsRef.path
            val settingsSnap = getDocumentSafe(settingsRef)
            val settingsRecord = if (settingsSnap != null && settingsSnap.exists()) {
                BackupDocRecord(
                    id = settingsSnap.id,
                    fields = settingsSnap.data ?: emptyMap()
                )
            } else {
                null
            }

            val nowMs = System.currentTimeMillis()
            val snapshot = DailyOpsBackupSnapshot(
                userId = uid,
                userEmail = auth.currentUser?.email.orEmpty(),
                createdAtIso = BackupSnapshotCodec.formatTimestampIso(nowMs),
                createdAtEpochMs = nowMs,
                collections = collectionsMap,
                profitSettings = settingsRecord
            )
            Result.success(snapshot)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, currentPath)
            Result.failure(e)
        }
    }

    suspend fun restoreFullBackupSnapshot(
        userId: String,
        snapshot: DailyOpsBackupSnapshot
    ): Result<Int> {
        var currentPath = "users/$userId"
        return try {
            val uid = requireMatchingUser(userId)
            val userDoc = db.collection("users").document(uid)
            var restoredCount = 0

            val pendingWrites = mutableListOf<Pair<DocumentReference, Map<String, Any?>>>()

            for (colName in BackupSchema.USER_COLLECTIONS) {
                val records = snapshot.collections[colName].orEmpty()
                if (records.isEmpty()) continue
                val colRef = userDoc.collection(colName)
                currentPath = colRef.path
                val existingSnap = getQuerySafe(colRef)
                val existingById = existingSnap?.documents.orEmpty().associateBy { it.id }

                for (record in records) {
                    val docId = record.id.trim()
                    if (docId.isBlank()) continue
                    val existingDoc = existingById[docId]
                    if (colName == "orders" && existingDoc?.getString("status") == "CANCELLED") {
                        // Cancelled orders are immutable under Firestore security rules
                        continue
                    }

                    val payload = linkedMapOf<String, Any?>()
                    payload.putAll(record.fields)
                    payload["userId"] = uid
                    val existingCreatedAt = existingDoc?.getTimestamp("createdAt")
                    if (existingCreatedAt != null) {
                        payload["createdAt"] = existingCreatedAt
                    } else if (payload["createdAt"] !is Timestamp) {
                        payload["createdAt"] = FieldValue.serverTimestamp()
                    }
                    payload["updatedAt"] = FieldValue.serverTimestamp()
                    pendingWrites.add(colRef.document(docId) to payload)
                }
            }

            snapshot.profitSettings?.let { settings ->
                val settingsRef = userDoc.collection("settings").document(BackupSchema.PROFIT_SETTINGS_DOC_ID)
                currentPath = settingsRef.path
                val existingSettings = getDocumentSafe(settingsRef)
                val payload = linkedMapOf<String, Any?>()
                payload.putAll(settings.fields)
                payload["userId"] = uid
                val existingCreatedAt = existingSettings?.getTimestamp("createdAt")
                if (existingCreatedAt != null) {
                    payload["createdAt"] = existingCreatedAt
                } else if (payload["createdAt"] !is Timestamp) {
                    payload["createdAt"] = FieldValue.serverTimestamp()
                }
                payload["updatedAt"] = FieldValue.serverTimestamp()
                pendingWrites.add(settingsRef to payload)
            }

            if (pendingWrites.isEmpty()) {
                return Result.success(0)
            }

            pendingWrites.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { (docRef, payload) ->
                    currentPath = docRef.path
                    batch.set(docRef, payload)
                    restoredCount++
                }
                batch.commit().await()
            }

            Result.success(restoredCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, currentPath)
            Result.failure(e)
        }
    }
}
