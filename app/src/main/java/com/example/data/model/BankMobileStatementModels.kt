package com.example.data.model

import kotlin.math.abs
import kotlin.math.roundToLong

enum class BankMobileChannelType(val label: String) {
    BANK("Bank"),
    MOBILE_BANKING("Mobile Banking")
}

enum class StatementDirection(val label: String) {
    CREDIT("IN / Collected"),
    DEBIT("OUT / Expense")
}

enum class StatementSourceType(val label: String) {
    ORDER("Order Payment"),
    DELIVERY("Delivery Collection"),
    EXPENSE("Paid Expense")
}

data class BankMobileStatementEntry(
    val id: String,
    val dateKey: String,
    val channelType: BankMobileChannelType,
    val methodName: String,
    val direction: StatementDirection,
    val sourceType: StatementSourceType,
    val sourceId: String,
    val customerOrPayee: String,
    val particulars: String,
    val referenceNote: String,
    val collectedBy: String,
    val chequeNumber: String = "",
    val chequePersonName: String = "",
    val amount: Double,
    val runningBalance: Double = 0.0,
    val runningChannelBalance: Double = 0.0,
    val sortOrderHint: Int = 0
)

data class MethodBreakdownItem(
    val methodName: String,
    val channelType: BankMobileChannelType,
    val creditTotal: Double,
    val debitTotal: Double,
    val netTotal: Double,
    val txCount: Int
)

data class BankMobileStatementSummary(
    val totalBankCredit: Double = 0.0,
    val totalBankDebit: Double = 0.0,
    val totalBankNet: Double = 0.0,
    val bankTxCount: Int = 0,
    val totalMobileCredit: Double = 0.0,
    val totalMobileDebit: Double = 0.0,
    val totalMobileNet: Double = 0.0,
    val mobileTxCount: Int = 0,
    val combinedCredit: Double = 0.0,
    val combinedDebit: Double = 0.0,
    val combinedNet: Double = 0.0,
    val totalTxCount: Int = 0,
    val periodBankCredit: Double = 0.0,
    val periodMobileCredit: Double = 0.0,
    val periodCombinedCredit: Double = 0.0,
    val periodCombinedDebit: Double = 0.0,
    val methodBreakdowns: List<MethodBreakdownItem> = emptyList(),
    val entriesNewestFirst: List<BankMobileStatementEntry> = emptyList(),
    val entriesOldestFirst: List<BankMobileStatementEntry> = emptyList()
)

object BankMobileStatementCalculator {

    private data class DedupSignature(
        val orderId: String,
        val dateKey: String,
        val channelType: BankMobileChannelType,
        val amountCents: Long
    )

    private fun toChannelType(method: String): BankMobileChannelType? {
        return when (PaymentChannels.channelGroup(method)) {
            "Bank" -> BankMobileChannelType.BANK
            "Mobile Banking" -> BankMobileChannelType.MOBILE_BANKING
            else -> null
        }
    }

    private fun normalizeMethodLabel(method: String, channelType: BankMobileChannelType): String {
        val clean = method.trim()
        if (clean.isEmpty()) {
            return if (channelType == BankMobileChannelType.BANK) "Bank" else "Mobile Banking"
        }
        return when (clean.lowercase()) {
            "bkash" -> "bKash"
            "nagad" -> "Nagad"
            "rocket" -> "Rocket"
            "upay" -> "Upay"
            "mobile banking" -> "Mobile Banking"
            "bank" -> "Bank"
            "bank transfer" -> "Bank Transfer"
            "cheque" -> "Cheque"
            "card" -> "Card"
            else -> clean
        }
    }

    fun compute(
        allOrders: List<CustomerOrder>,
        allDeliveries: List<DeliveryRecord>,
        allExpenses: List<DailyExpense> = emptyList(),
        selectedDateKey: String? = null,
        showAllDates: Boolean = true
    ): BankMobileStatementSummary {
        val rawRows = mutableListOf<BankMobileStatementEntry>()
        val orderDedupKeys = mutableListOf<DedupSignature>()
        val cancelledOrderIds = allOrders
            .filter { it.orderStatus == OrderStatus.CANCELLED }
            .map { it.id }
            .toSet()

        var sequenceCounter = 0

        // 1. Credits from Customer Orders (excluding Cancelled)
        allOrders
            .filter { it.orderStatus != OrderStatus.CANCELLED }
            .forEach { order ->
                val effectivePaid = order.effectivePaidAmount
                if (effectivePaid <= 0.009) return@forEach

                val particulars = buildString {
                    append(order.itemName.ifBlank { "Order" })
                    if (order.dateKey.isNotBlank()) {
                        append(" • Ord ${order.dateKey}")
                    }
                }

                if (order.paymentHistory.isEmpty()) {
                    val methodRaw = order.lastPaymentMethod.ifBlank { "Cash" }
                    val channelType = toChannelType(methodRaw)
                    if (channelType != null) {
                        val pDate = DateKeyUtils.normalizeDateKey(order.lastPaidDate.ifBlank { order.dateKey })
                            ?: order.dateKey
                        val chequeNum = if (PaymentChannels.isChequeMethod(methodRaw)) order.lastChequeNumber.trim() else ""
                        val chequePerson = if (PaymentChannels.isChequeMethod(methodRaw)) {
                            order.lastChequePersonName.trim().ifBlank { order.lastCollectedBy.trim() }
                        } else ""
                        rawRows.add(
                            BankMobileStatementEntry(
                                id = "ord_${order.id}_single",
                                dateKey = pDate,
                                channelType = channelType,
                                methodName = normalizeMethodLabel(methodRaw, channelType),
                                direction = StatementDirection.CREDIT,
                                sourceType = StatementSourceType.ORDER,
                                sourceId = order.id,
                                customerOrPayee = order.customerName.ifBlank { "Customer" },
                                particulars = particulars,
                                referenceNote = PaymentChannels.formatChequeReference(chequeNum, ""),
                                collectedBy = order.lastCollectedBy.trim().ifBlank { chequePerson },
                                chequeNumber = chequeNum,
                                chequePersonName = chequePerson,
                                amount = effectivePaid,
                                sortOrderHint = sequenceCounter++
                            )
                        )
                        orderDedupKeys.add(
                            DedupSignature(
                                orderId = order.id,
                                dateKey = pDate,
                                channelType = channelType,
                                amountCents = (effectivePaid * 100.0).roundToLong()
                            )
                        )
                    }
                } else {
                    var historySum = 0.0
                    order.paymentHistory.forEachIndexed { idx, hist ->
                        val amt = hist.amount.coerceAtLeast(0.0)
                        if (amt <= 0.009) return@forEachIndexed
                        historySum += amt
                        val methodRaw = hist.paymentMethod.ifBlank { order.lastPaymentMethod.ifBlank { "Cash" } }
                        val channelType = toChannelType(methodRaw) ?: return@forEachIndexed
                        val pDate = DateKeyUtils.normalizeDateKey(hist.paidDate.ifBlank { order.dateKey })
                            ?: order.dateKey
                        val chequeNum = hist.chequeNumber.trim().ifBlank {
                            if (PaymentChannels.isChequeMethod(methodRaw) && order.paymentHistory.size == 1) {
                                order.lastChequeNumber.trim()
                            } else ""
                        }
                        val chequePerson = hist.chequePersonName.trim().ifBlank {
                            if (PaymentChannels.isChequeMethod(methodRaw)) {
                                hist.collectedBy.trim().ifBlank { order.lastChequePersonName.trim() }
                            } else ""
                        }
                        rawRows.add(
                            BankMobileStatementEntry(
                                id = "ord_${order.id}_$idx",
                                dateKey = pDate,
                                channelType = channelType,
                                methodName = normalizeMethodLabel(methodRaw, channelType),
                                direction = StatementDirection.CREDIT,
                                sourceType = StatementSourceType.ORDER,
                                sourceId = order.id,
                                customerOrPayee = order.customerName.ifBlank { "Customer" },
                                particulars = particulars,
                                referenceNote = PaymentChannels.formatChequeReference(chequeNum, hist.referenceNote),
                                collectedBy = hist.collectedBy.trim().ifBlank { chequePerson },
                                chequeNumber = chequeNum,
                                chequePersonName = chequePerson,
                                amount = amt,
                                sortOrderHint = sequenceCounter++
                            )
                        )
                        orderDedupKeys.add(
                            DedupSignature(
                                orderId = order.id,
                                dateKey = pDate,
                                channelType = channelType,
                                amountCents = (amt * 100.0).roundToLong()
                            )
                        )
                    }
                    val unrecordedDelta = (effectivePaid - historySum).coerceAtLeast(0.0)
                    if (unrecordedDelta > 0.009) {
                        val methodRaw = order.lastPaymentMethod.ifBlank { "Cash" }
                        val channelType = toChannelType(methodRaw)
                        if (channelType != null) {
                            val pDate = DateKeyUtils.normalizeDateKey(order.lastPaidDate.ifBlank { order.dateKey })
                                ?: order.dateKey
                            val chequeNum = if (PaymentChannels.isChequeMethod(methodRaw)) order.lastChequeNumber.trim() else ""
                            val chequePerson = if (PaymentChannels.isChequeMethod(methodRaw)) {
                                order.lastChequePersonName.trim().ifBlank { order.lastCollectedBy.trim() }
                            } else ""
                            rawRows.add(
                                BankMobileStatementEntry(
                                    id = "ord_${order.id}_delta",
                                    dateKey = pDate,
                                    channelType = channelType,
                                    methodName = normalizeMethodLabel(methodRaw, channelType),
                                    direction = StatementDirection.CREDIT,
                                    sourceType = StatementSourceType.ORDER,
                                    sourceId = order.id,
                                    customerOrPayee = order.customerName.ifBlank { "Customer" },
                                    particulars = particulars,
                                    referenceNote = PaymentChannels.formatChequeReference(chequeNum, "Balance adjustment"),
                                    collectedBy = order.lastCollectedBy.trim().ifBlank { chequePerson },
                                    chequeNumber = chequeNum,
                                    chequePersonName = chequePerson,
                                    amount = unrecordedDelta,
                                    sortOrderHint = sequenceCounter++
                                )
                            )
                        }
                    }
                }
            }

        // 2. Credits from Delivery Collections (deduplicated against linked Orders)
        val remainingOrderSignatures = orderDedupKeys.toMutableList()
        fun consumeMatchingOrderSignature(
            orderId: String,
            dateKey: String,
            channelType: BankMobileChannelType,
            amount: Double
        ): Boolean {
            if (orderId.isBlank()) return false
            val cents = (amount * 100.0).roundToLong()
            val matchIdx = remainingOrderSignatures.indexOfFirst { sig ->
                sig.orderId == orderId &&
                    sig.dateKey == dateKey &&
                    sig.channelType == channelType &&
                    abs(sig.amountCents - cents) <= 5L
            }
            return if (matchIdx >= 0) {
                remainingOrderSignatures.removeAt(matchIdx)
                true
            } else {
                false
            }
        }

        allDeliveries
            .filter { it.orderId !in cancelledOrderIds }
            .forEach { deliv ->
                val effectivePaid = deliv.effectivePaidAmount
                if (effectivePaid <= 0.009) return@forEach

                val delivParticulars = buildString {
                    append("Dispatch #${deliv.dispatchNumber}")
                    if (deliv.itemsSummary.isNotBlank()) {
                        append(" • ${deliv.itemsSummary}")
                    }
                }
                val challanTag = deliv.companyChallanNo.trim().takeIf { it.isNotBlank() }?.let { "Co. Challan #$it" }.orEmpty()

                if (deliv.paymentHistory.isEmpty()) {
                    if (deliv.paymentTermType != DeliveryPaymentTerm.COD) {
                        val methodRaw = deliv.lastPaymentMethod
                        val channelType = toChannelType(methodRaw)
                        if (channelType != null) {
                            val pDate = DateKeyUtils.normalizeDateKey(deliv.lastPaidDate.ifBlank { deliv.dateKey })
                                ?: deliv.dateKey
                            val alreadyCountedOnOrder = consumeMatchingOrderSignature(
                                orderId = deliv.orderId,
                                dateKey = pDate,
                                channelType = channelType,
                                amount = effectivePaid
                            )
                            if (!alreadyCountedOnOrder) {
                                val chequeNum = if (PaymentChannels.isChequeMethod(methodRaw)) deliv.lastChequeNumber.trim() else ""
                                val chequePerson = if (PaymentChannels.isChequeMethod(methodRaw)) {
                                    deliv.lastChequePersonName.trim().ifBlank { deliv.lastCollectedBy.trim() }
                                } else ""
                                rawRows.add(
                                    BankMobileStatementEntry(
                                        id = "del_${deliv.id}_single",
                                        dateKey = pDate,
                                        channelType = channelType,
                                        methodName = normalizeMethodLabel(methodRaw, channelType),
                                        direction = StatementDirection.CREDIT,
                                        sourceType = StatementSourceType.DELIVERY,
                                        sourceId = deliv.id,
                                        customerOrPayee = deliv.customerName.ifBlank { "Customer" },
                                        particulars = delivParticulars,
                                        referenceNote = PaymentChannels.formatChequeReference(chequeNum, challanTag),
                                        collectedBy = deliv.lastCollectedBy.ifBlank { chequePerson.ifBlank { deliv.driverName } }.trim(),
                                        chequeNumber = chequeNum,
                                        chequePersonName = chequePerson,
                                        amount = effectivePaid,
                                        sortOrderHint = sequenceCounter++
                                    )
                                )
                            }
                        }
                    }
                } else {
                    deliv.paymentHistory.forEachIndexed { idx, hist ->
                        val amt = hist.amount.coerceAtLeast(0.0)
                        if (amt <= 0.009) return@forEachIndexed
                        val methodRaw = hist.paymentMethod.ifBlank { deliv.lastPaymentMethod }
                        val channelType = toChannelType(methodRaw) ?: return@forEachIndexed
                        val pDate = DateKeyUtils.normalizeDateKey(hist.paidDate.ifBlank { deliv.dateKey })
                            ?: deliv.dateKey
                        val alreadyCountedOnOrder = consumeMatchingOrderSignature(
                            orderId = deliv.orderId,
                            dateKey = pDate,
                            channelType = channelType,
                            amount = amt
                        )
                        if (!alreadyCountedOnOrder) {
                            val chequeNum = hist.chequeNumber.trim().ifBlank {
                                if (PaymentChannels.isChequeMethod(methodRaw) && deliv.paymentHistory.size == 1) {
                                    deliv.lastChequeNumber.trim()
                                } else ""
                            }
                            val chequePerson = hist.chequePersonName.trim().ifBlank {
                                if (PaymentChannels.isChequeMethod(methodRaw)) {
                                    hist.collectedBy.trim().ifBlank { deliv.lastChequePersonName.trim() }
                                } else ""
                            }
                            val combinedBaseRef = listOfNotNull(
                                hist.referenceNote.trim().takeIf { it.isNotBlank() },
                                challanTag.takeIf { it.isNotBlank() && !hist.referenceNote.contains(deliv.companyChallanNo) }
                            ).joinToString(" • ")
                            rawRows.add(
                                BankMobileStatementEntry(
                                    id = "del_${deliv.id}_$idx",
                                    dateKey = pDate,
                                    channelType = channelType,
                                    methodName = normalizeMethodLabel(methodRaw, channelType),
                                    direction = StatementDirection.CREDIT,
                                    sourceType = StatementSourceType.DELIVERY,
                                    sourceId = deliv.id,
                                    customerOrPayee = deliv.customerName.ifBlank { "Customer" },
                                    particulars = delivParticulars,
                                    referenceNote = PaymentChannels.formatChequeReference(chequeNum, combinedBaseRef),
                                    collectedBy = hist.collectedBy.trim().ifBlank { chequePerson },
                                    chequeNumber = chequeNum,
                                    chequePersonName = chequePerson,
                                    amount = amt,
                                    sortOrderHint = sequenceCounter++
                                )
                            )
                        }
                    }
                }
            }

        // 3. Debits from Daily Expenses paid via Bank, Cheque, or Mobile Banking
        allExpenses.forEach { expense ->
            val amt = expense.amount.coerceAtLeast(0.0)
            if (amt <= 0.009) return@forEach
            val channelType = toChannelType(expense.paymentMethod) ?: return@forEach
            val eDate = DateKeyUtils.normalizeDateKey(expense.dateKey) ?: expense.dateKey
            val chequeNum = if (PaymentChannels.isChequeMethod(expense.paymentMethod)) expense.chequeNumber.trim() else ""
            val chequePerson = if (PaymentChannels.isChequeMethod(expense.paymentMethod)) expense.chequePersonName.trim() else ""
            rawRows.add(
                BankMobileStatementEntry(
                    id = "exp_${expense.id}",
                    dateKey = eDate,
                    channelType = channelType,
                    methodName = normalizeMethodLabel(expense.paymentMethod, channelType),
                    direction = StatementDirection.DEBIT,
                    sourceType = StatementSourceType.EXPENSE,
                    sourceId = expense.id,
                    customerOrPayee = expense.title.ifBlank { expense.category },
                    particulars = "${expense.category} Expense",
                    referenceNote = PaymentChannels.formatChequeReference(chequeNum, expense.notes),
                    collectedBy = chequePerson,
                    chequeNumber = chequeNum,
                    chequePersonName = chequePerson,
                    amount = amt,
                    sortOrderHint = sequenceCounter++
                )
            )
        }

        // 4. Sort chronologically (oldest -> newest) to compute accurate running balances
        val sortedAsc = rawRows.sortedWith(
            compareBy<BankMobileStatementEntry> { it.dateKey }
                .thenBy { it.sortOrderHint }
                .thenBy { it.id }
        )

        var runningCombined = 0.0
        var runningBank = 0.0
        var runningMobile = 0.0

        val entriesWithBalanceAsc = sortedAsc.map { entry ->
            val signed = if (entry.direction == StatementDirection.CREDIT) entry.amount else -entry.amount
            runningCombined += signed
            val channelBalance = when (entry.channelType) {
                BankMobileChannelType.BANK -> {
                    runningBank += signed
                    runningBank
                }
                BankMobileChannelType.MOBILE_BANKING -> {
                    runningMobile += signed
                    runningMobile
                }
            }
            entry.copy(
                runningBalance = runningCombined,
                runningChannelBalance = channelBalance
            )
        }

        val entriesNewestFirst = entriesWithBalanceAsc.asReversed()

        val bankEntries = entriesWithBalanceAsc.filter { it.channelType == BankMobileChannelType.BANK }
        val mobileEntries = entriesWithBalanceAsc.filter { it.channelType == BankMobileChannelType.MOBILE_BANKING }

        val totalBankCredit = bankEntries.filter { it.direction == StatementDirection.CREDIT }.sumOf { it.amount }
        val totalBankDebit = bankEntries.filter { it.direction == StatementDirection.DEBIT }.sumOf { it.amount }
        val totalMobileCredit = mobileEntries.filter { it.direction == StatementDirection.CREDIT }.sumOf { it.amount }
        val totalMobileDebit = mobileEntries.filter { it.direction == StatementDirection.DEBIT }.sumOf { it.amount }

        val normalizedSelected = selectedDateKey?.let { DateKeyUtils.normalizeDateKey(it) ?: it }
        val periodEntries = if (showAllDates || normalizedSelected.isNullOrBlank()) {
            entriesWithBalanceAsc
        } else {
            entriesWithBalanceAsc.filter { it.dateKey == normalizedSelected }
        }
        val periodBankCredit = periodEntries
            .filter { it.channelType == BankMobileChannelType.BANK && it.direction == StatementDirection.CREDIT }
            .sumOf { it.amount }
        val periodMobileCredit = periodEntries
            .filter { it.channelType == BankMobileChannelType.MOBILE_BANKING && it.direction == StatementDirection.CREDIT }
            .sumOf { it.amount }
        val periodDebit = periodEntries
            .filter { it.direction == StatementDirection.DEBIT }
            .sumOf { it.amount }

        val methodBreakdowns = entriesWithBalanceAsc
            .groupBy { "${it.channelType.name}::${it.methodName}" }
            .values
            .map { group ->
                val rep = group.first()
                val cr = group.filter { it.direction == StatementDirection.CREDIT }.sumOf { it.amount }
                val dr = group.filter { it.direction == StatementDirection.DEBIT }.sumOf { it.amount }
                MethodBreakdownItem(
                    methodName = rep.methodName,
                    channelType = rep.channelType,
                    creditTotal = cr,
                    debitTotal = dr,
                    netTotal = cr - dr,
                    txCount = group.size
                )
            }
            .sortedByDescending { it.creditTotal + it.debitTotal }

        return BankMobileStatementSummary(
            totalBankCredit = totalBankCredit,
            totalBankDebit = totalBankDebit,
            totalBankNet = totalBankCredit - totalBankDebit,
            bankTxCount = bankEntries.size,
            totalMobileCredit = totalMobileCredit,
            totalMobileDebit = totalMobileDebit,
            totalMobileNet = totalMobileCredit - totalMobileDebit,
            mobileTxCount = mobileEntries.size,
            combinedCredit = totalBankCredit + totalMobileCredit,
            combinedDebit = totalBankDebit + totalMobileDebit,
            combinedNet = (totalBankCredit + totalMobileCredit) - (totalBankDebit + totalMobileDebit),
            totalTxCount = entriesWithBalanceAsc.size,
            periodBankCredit = periodBankCredit,
            periodMobileCredit = periodMobileCredit,
            periodCombinedCredit = periodBankCredit + periodMobileCredit,
            periodCombinedDebit = periodDebit,
            methodBreakdowns = methodBreakdowns,
            entriesNewestFirst = entriesNewestFirst,
            entriesOldestFirst = entriesWithBalanceAsc
        )
    }
}
