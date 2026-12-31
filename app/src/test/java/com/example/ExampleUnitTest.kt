package com.example

import com.example.data.backup.BackupDocRecord
import com.example.data.backup.BackupSnapshotCodec
import com.example.data.backup.DailyOpsBackupSnapshot
import com.example.data.model.BankMobileChannelType
import com.example.data.model.BankMobileStatementCalculator
import com.example.data.model.CourierChargePayer
import com.example.data.model.CustomerIdentityUtils
import com.example.data.model.CustomerItemPreset
import com.example.data.model.CustomerOrder
import com.example.data.model.CustomerProfile
import com.example.data.model.CustomerSuggestionLookup
import com.example.data.model.DailyExpense
import com.example.data.model.DailyProductionLedgerCalculator
import com.example.data.model.DailyProductionLog
import com.example.data.model.DailyProductionPoolCalculator
import com.example.data.model.DashboardCollectionCalculator
import com.example.data.model.DashboardOrderRange
import com.example.data.model.DashboardOrderSummaryCalculator
import com.example.data.model.DashboardProfitCalculator
import com.example.data.model.DashboardSearchSection
import com.example.data.model.DashboardUniversalSearch
import com.example.data.model.Dec2026ProductionRawMaterialSync
import com.example.data.model.DeliveryLineItem
import com.example.data.model.DeliveryMedia
import com.example.data.model.DeliveryRecord
import com.example.data.model.DeliveryStatus
import com.example.data.model.ExcessProductionCarryoverCalculator
import com.example.data.model.ExpenseCategory
import com.example.data.model.ItemCatalogUtils
import com.example.data.model.OrderDuplicateLookup
import com.example.data.model.OrderLineItem
import com.example.data.model.OrderPricingCalculator
import com.example.data.model.OrderProfitResolver
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentEntry
import com.example.data.model.PaymentStatus
import com.example.data.model.ProductionBatch
import com.example.data.model.ProductionLineItem
import com.example.data.model.ProductionPriceCalculator
import com.example.data.model.ProductionQcSyncHelper
import com.example.data.model.ProductionRunEntry
import com.example.data.model.DeliveryPaymentTerm
import com.example.data.model.PaymentChannels
import com.example.data.model.ProfitSettings
import com.example.data.model.ProfitSource
import com.example.data.model.QcLedgerCalculator
import com.example.data.model.QcRecord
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
import com.example.data.model.StatementDirection
import com.example.reports.ReportCustomerOption
import com.example.reports.ReportDataBuilder
import com.example.reports.ReportMode
import com.example.ui.components.ErpEnterpriseMetrics
import com.example.ui.sheets.DraftMaterialLinkRow
import com.example.ui.sheets.draftLinksToSpecs
import com.example.ui.viewmodel.DailyOpsDashboardUi
import com.google.firebase.Timestamp
import org.junit.Assert.*
import org.junit.Test

/**
 * Example local unit test, which will execute on the development machine (host).
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */
class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun customerSuggestionLookup_filtersByFirstLetterAndPrefix() {
    val customers = listOf(
      CustomerProfile(id = "1", name = "Rahim Traders", phone = "01711000111"),
      CustomerProfile(id = "2", name = "Rana Enterprise", phone = "01811000222"),
      CustomerProfile(id = "3", name = "Anis Store", phone = "01911000333"),
      CustomerProfile(id = "4", name = "Md. Rashed", phone = "01611000444")
    )

    val underR = CustomerSuggestionLookup.filterByNamePrefix(customers, "r")
    assertEquals(listOf("Rahim Traders", "Rana Enterprise"), underR.map { it.name })

    val underA = CustomerSuggestionLookup.filterByNamePrefix(customers, "A")
    assertEquals(listOf("Anis Store"), underA.map { it.name })

    val wordPrefixRa = CustomerSuggestionLookup.filterByNamePrefix(customers, "Ra")
    assertEquals(listOf("Rahim Traders", "Rana Enterprise", "Md. Rashed"), wordPrefixRa.map { it.name })
  }

  @Test
  fun orderDuplicateLookup_detectsSameDateDuplicateAndIgnoresCancelledOrDifferentDate() {
    val orders = listOf(
      CustomerOrder(
        id = "ord_1",
        dateKey = "2026-12-24",
        customerId = "cust_1",
        customerName = "Rahim Traders",
        customerPhone = "01711000111",
        status = OrderStatus.PENDING.name
      ),
      CustomerOrder(
        id = "ord_2",
        dateKey = "2026-12-23",
        customerId = "cust_1",
        customerName = "Rahim Traders",
        customerPhone = "01711000111",
        status = OrderStatus.PENDING.name
      ),
      CustomerOrder(
        id = "ord_3",
        dateKey = "2026-12-24",
        customerId = "cust_2",
        customerName = "Karim Store",
        customerPhone = "01811000999",
        status = OrderStatus.CANCELLED.name
      )
    )

    val sameDateByName = OrderDuplicateLookup.findSameDateCustomerOrders(
      existingOrders = orders,
      dateKey = "2026-12-24",
      customerId = "",
      customerName = "  rahim   traders ",
      customerPhone = ""
    )
    assertEquals(listOf("ord_1"), sameDateByName.map { it.id })

    val excludedSelf = OrderDuplicateLookup.findSameDateCustomerOrders(
      existingOrders = orders,
      dateKey = "2026-12-24",
      customerId = "cust_1",
      customerName = "Rahim Traders",
      customerPhone = "01711000111",
      excludeOrderId = "ord_1"
    )
    assertTrue(excludedSelf.isEmpty())

    val cancelledSameDate = OrderDuplicateLookup.findSameDateCustomerOrders(
      existingOrders = orders,
      dateKey = "2026-12-24",
      customerId = "cust_2",
      customerName = "Karim Store",
      customerPhone = "01811000999"
    )
    assertTrue(cancelledSameDate.isEmpty())
  }

  @Test
  fun excessProductionCarryoverCalculator_computesExcessAndRespectsDeliveredAndBrandRules() {
    val entries = ExcessProductionCarryoverCalculator.calculateEntries(
      batchId = "batch_abc",
      productName = "Box & Bag",
      customerName = "  Rahim   Traders ",
      targetQty = 200.0,
      producedQty = 240.0,
      deliveredQty = 110.0,
      unit = "pcs",
      items = listOf(
        ProductionLineItem(
          itemName = "Printed Box",
          brandType = ItemCatalogUtils.BRANDED,
          targetQty = 100.0,
          producedQty = 125.0,
          deliveredQty = 100.0,
          unit = "pcs"
        ),
        ProductionLineItem(
          itemName = "Kraft Bag",
          brandType = ItemCatalogUtils.NON_BRANDED,
          targetQty = 100.0,
          producedQty = 125.0,
          deliveredQty = 110.0,
          unit = "pcs"
        ),
        ProductionLineItem(
          itemName = "Exact Sticker",
          brandType = ItemCatalogUtils.BRANDED,
          targetQty = 50.0,
          producedQty = 50.0,
          deliveredQty = 50.0,
          unit = "pcs"
        )
      )
    )

    assertEquals(2, entries.size)
    val box = entries[0]
    assertEquals("Printed Box", box.itemName)
    assertEquals(25.0, box.excessQty, 0.001)
    assertEquals(ItemCatalogUtils.BRANDED, box.brandType)
    assertEquals("Rahim Traders", box.customerName)
    assertTrue(box.docId.matches(Regex("^exprod_[a-f0-9]{24}$")))

    val bag = entries[1]
    assertEquals("Kraft Bag", bag.itemName)
    assertEquals(15.0, bag.excessQty, 0.001)
    assertEquals(ItemCatalogUtils.NON_BRANDED, bag.brandType)
    assertEquals("", bag.customerName)

    val noExcessWhenAllDelivered = ExcessProductionCarryoverCalculator.calculateEntries(
      batchId = "batch_xyz",
      productName = "Poly Bag",
      customerName = "",
      targetQty = 100.0,
      producedQty = 120.0,
      deliveredQty = 120.0,
      unit = "pcs",
      items = emptyList()
    )
    assertTrue(noExcessWhenAllDelivered.isEmpty())
  }

  @Test
  fun orderPricingCalculator_computesVatAndTaxPercentagesAndFixedAmounts() {
    val pctResult = OrderPricingCalculator.calculate(
      itemsSubtotal = 2000.0,
      vatPercent = 15.0,
      taxPercent = 5.0
    )
    assertEquals(2000.0, pctResult.subtotalAmount, 0.001)
    assertEquals(15.0, pctResult.vatPercent, 0.001)
    assertEquals(300.0, pctResult.vatAmount, 0.001)
    assertEquals(5.0, pctResult.taxPercent, 0.001)
    assertEquals(100.0, pctResult.taxAmount, 0.001)
    assertEquals(2400.0, pctResult.grandTotal, 0.001)

    val fixedResult = OrderPricingCalculator.calculateFromAmounts(
      itemsSubtotal = 1000.0,
      vatAmount = 150.0,
      taxAmount = 50.0
    )
    assertEquals(1000.0, fixedResult.subtotalAmount, 0.001)
    assertEquals(15.0, fixedResult.vatPercent, 0.001)
    assertEquals(150.0, fixedResult.vatAmount, 0.001)
    assertEquals(5.0, fixedResult.taxPercent, 0.001)
    assertEquals(50.0, fixedResult.taxAmount, 0.001)
    assertEquals(1200.0, fixedResult.grandTotal, 0.001)

    val legacyOrder = CustomerOrder(
      totalAmount = 1500.0,
      vatPercent = 0.0,
      vatAmount = 0.0,
      taxPercent = 0.0,
      taxAmount = 0.0
    )
    assertFalse(legacyOrder.hasVatOrTax)
    assertEquals(1500.0, legacyOrder.effectiveSubtotalAmount, 0.001)

    val taxedOrder = CustomerOrder(
      subtotalAmount = 2000.0,
      vatPercent = 15.0,
      vatAmount = 300.0,
      taxPercent = 5.0,
      taxAmount = 100.0,
      totalAmount = 2400.0
    )
    assertTrue(taxedOrder.hasVatOrTax)
    assertEquals(2000.0, taxedOrder.effectiveSubtotalAmount, 0.001)
  }

  @Test
  fun dashboardCollectionCalculator_aggregatesTotalTodaySelectedMonthAndRecentCollections() {
    val orders = listOf(
      CustomerOrder(
        id = "o1",
        dateKey = "2026-12-20",
        customerName = "Rahim Traders",
        totalAmount = 5000.0,
        paidAmount = 3000.0,
        status = OrderStatus.READY.name,
        paymentStatus = PaymentStatus.PARTIAL.name,
        lastPaidDate = "2026-12-24",
        lastPaymentMethod = "bKash",
        lastCollectedBy = "Kamal",
        paymentHistory = listOf(
          PaymentEntry(amount = 1000.0, paidDate = "2026-12-20", paymentMethod = "Cash", collectedBy = "Owner"),
          PaymentEntry(amount = 2000.0, paidDate = "2026-12-24", paymentMethod = "bKash", collectedBy = "Kamal")
        )
      ),
      CustomerOrder(
        id = "o2",
        dateKey = "2026-12-24",
        customerName = "Karim Enterprise",
        totalAmount = 2000.0,
        paidAmount = 2000.0,
        status = OrderStatus.PENDING.name,
        paymentStatus = PaymentStatus.PAID.name,
        lastPaidDate = "2026-12-24",
        lastPaymentMethod = "Cash",
        lastCollectedBy = "Owner"
      ),
      CustomerOrder(
        id = "o3",
        dateKey = "2026-11-15",
        customerName = "Older Month Client",
        totalAmount = 1500.0,
        paidAmount = 1500.0,
        status = OrderStatus.READY.name,
        paymentStatus = PaymentStatus.PAID.name,
        lastPaidDate = "2026-11-15"
      ),
      CustomerOrder(
        id = "o4",
        dateKey = "2026-12-24",
        customerName = "Cancelled Order",
        totalAmount = 9000.0,
        paidAmount = 9000.0,
        status = OrderStatus.CANCELLED.name,
        paymentStatus = PaymentStatus.PAID.name
      )
    )

    val deliveries = listOf(
      DeliveryRecord(
        id = "d1",
        dateKey = "2026-12-20",
        orderId = "o1",
        customerName = "Rahim Traders",
        deliveryAmount = 5000.0,
        paymentTerm = DeliveryPaymentTerm.PARTIAL.name,
        paidAmount = 3000.0,
        dueAmount = 2000.0,
        status = DeliveryStatus.DELIVERED.name
      ),
      DeliveryRecord(
        id = "d2",
        dateKey = "2026-12-24",
        orderId = "o2",
        customerName = "Karim Enterprise",
        deliveryAmount = 2000.0,
        paymentTerm = DeliveryPaymentTerm.PAID.name,
        paidAmount = 2000.0,
        dueAmount = 0.0,
        status = DeliveryStatus.DELIVERED.name
      ),
      DeliveryRecord(
        id = "d3",
        dateKey = "2026-11-15",
        orderId = "o3",
        customerName = "Older Month Client",
        deliveryAmount = 1500.0,
        paymentTerm = DeliveryPaymentTerm.PAID.name,
        paidAmount = 1500.0,
        dueAmount = 0.0,
        status = DeliveryStatus.DELIVERED.name
      )
    )

    val result = DashboardCollectionCalculator.compute(
      allOrders = orders,
      selectedDateKey = "2026-12-20",
      todayDateKey = "2026-12-24",
      allDeliveries = deliveries
    )

    assertEquals(8500.0, result.totalBilled, 0.001)
    assertEquals(6500.0, result.totalCollected, 0.001)
    assertEquals(2000.0, result.totalDue, 0.001)
    assertEquals(1, result.dueDeliveriesCount)
    assertEquals(4000.0, result.todayCollected, 0.001)
    assertEquals(1000.0, result.selectedDateCollected, 0.001)
    assertEquals(5000.0, result.monthCollected, 0.001)
    assertEquals(2, result.fullPaidOrdersCount)
    assertEquals(1, result.partialPaidOrdersCount)
    assertEquals(4, result.recentCollections.size)
    assertEquals("2026-12-24", result.recentCollections.first().paidDate)
  }

  @Test
  fun reportDataBuilder_consolidatesAllCustomerItemsIntoSingleViewAcrossCustomerAndDailyModes() {
    val order1 = CustomerOrder(
      id = "ord_a1",
      dateKey = "2026-12-24",
      customerId = "c1",
      customerName = "Rahim Traders",
      customerPhone = "01711000111",
      subtotalAmount = 3000.0,
      vatPercent = 10.0,
      vatAmount = 300.0,
      totalAmount = 3300.0,
      paidAmount = 2000.0,
      status = OrderStatus.IN_PRODUCTION.name,
      paymentStatus = PaymentStatus.PARTIAL.name,
      lastPaidDate = "2026-12-24",
      lastPaymentMethod = "bKash",
      lastCollectedBy = "Kamal",
      items = listOf(
        OrderLineItem(
          itemName = "Printed Box",
          itemSize = "10x12",
          brandType = ItemCatalogUtils.BRANDED,
          quantity = 100.0,
          unit = "pcs",
          unitPrice = 20.0,
          lineTotal = 2000.0
        ),
        OrderLineItem(
          itemName = "Kraft Bag",
          itemSize = "8x10",
          brandType = ItemCatalogUtils.NON_BRANDED,
          quantity = 50.0,
          unit = "pcs",
          unitPrice = 20.0,
          lineTotal = 1000.0
        )
      )
    )
    val order2 = CustomerOrder(
      id = "ord_a2",
      dateKey = "2026-12-22",
      customerId = "c1",
      customerName = "Rahim Traders",
      customerPhone = "01711000111",
      totalAmount = 1000.0,
      paidAmount = 1000.0,
      status = OrderStatus.READY.name,
      paymentStatus = PaymentStatus.PAID.name,
      lastPaidDate = "2026-12-22",
      lastPaymentMethod = "Cash",
      items = listOf(
        OrderLineItem(
          itemName = "Hang Tag",
          brandType = ItemCatalogUtils.BRANDED,
          quantity = 200.0,
          unit = "pcs",
          unitPrice = 5.0,
          lineTotal = 1000.0
        )
      )
    )
    val batch1 = ProductionBatch(
      id = "b_a1",
      orderId = "ord_a1",
      dateKey = "2026-12-24",
      customerName = "Rahim Traders",
      customerPhone = "01711000111",
      productName = "Printed Box, Kraft Bag",
      targetQty = 150.0,
      producedQty = 100.0,
      unit = "pcs",
      items = listOf(
        ProductionLineItem(itemName = "Printed Box", targetQty = 100.0, producedQty = 75.0, deliveredQty = 50.0, unit = "pcs"),
        ProductionLineItem(itemName = "Kraft Bag", targetQty = 50.0, producedQty = 25.0, deliveredQty = 0.0, unit = "pcs")
      )
    )

    // Customer Wise (All Customers): 1 row for Rahim Traders containing all 3 items across 2 orders
    val custAllDoc = ReportDataBuilder.build(
      mode = ReportMode.CUSTOMER_WISE,
      selectedDateKey = "2026-12-24",
      startDateKey = "2026-12-01",
      endDateKey = "2026-12-24",
      filterQuery = "",
      allOrders = listOf(order1, order2),
      allProductions = listOf(batch1),
      allDeliveries = emptyList()
    )
    assertEquals(1, custAllDoc.rows.size)
    val row = custAllDoc.rows.first()
    assertTrue(row.cells[0].contains("Rahim Traders"))
    assertTrue(row.cells[0].contains("2 ord"))
    assertTrue(row.cells[0].contains("3 item(s)"))
    assertTrue(row.cells[1].contains("Printed Box"))
    assertTrue(row.cells[1].contains("Kraft Bag"))
    assertTrue(row.cells[1].contains("Hang Tag"))
    assertTrue(row.cells[1].contains("VAT"))
    assertTrue(row.cells[6].contains("Printed Box"))
    assertTrue(row.cells[6].contains("Kraft Bag"))
    assertTrue(row.cells[6].contains("Hang Tag"))

    // Single Customer Report: also consolidated into 1 unified view with all 3 items together
    val custKey = com.example.data.model.CustomerIdentityUtils.normalizeKey("Rahim Traders", "01711000111")
    val singleCustDoc = ReportDataBuilder.build(
      mode = ReportMode.CUSTOMER_WISE,
      selectedDateKey = "2026-12-24",
      startDateKey = "2026-12-01",
      endDateKey = "2026-12-24",
      filterQuery = "",
      allOrders = listOf(order1, order2),
      allProductions = listOf(batch1),
      allDeliveries = emptyList(),
      selectedCustomerKey = custKey,
      selectedCustomerOption = ReportCustomerOption(
        key = custKey,
        name = "Rahim Traders",
        phone = "01711000111",
        businessType = "Garments",
        address = "Dhaka",
        ordersCount = 2,
        totalAmount = 4300.0,
        dueAmount = 1300.0
      )
    )
    assertEquals(1, singleCustDoc.rows.size)
    assertTrue(singleCustDoc.rows.first().cells[1].contains("Printed Box"))
    assertTrue(singleCustDoc.rows.first().cells[1].contains("Kraft Bag"))
    assertTrue(singleCustDoc.rows.first().cells[1].contains("Hang Tag"))

    // Daily Wise: 1 row for Rahim Traders on 2026-12-24 containing both items from order1
    val dailyDoc = ReportDataBuilder.build(
      mode = ReportMode.DAILY_WISE,
      selectedDateKey = "2026-12-24",
      startDateKey = "2026-12-24",
      endDateKey = "2026-12-24",
      filterQuery = "",
      allOrders = listOf(order1, order2),
      allProductions = listOf(batch1),
      allDeliveries = emptyList()
    )
    assertEquals(1, dailyDoc.rows.size)
    assertTrue(dailyDoc.rows.first().cells[1].contains("Printed Box"))
    assertTrue(dailyDoc.rows.first().cells[1].contains("Kraft Bag"))
  }

  @Test
  fun dashboardProfitCalculator_excludesVatTaxAndComputesGrossAndNetProfitAcrossPeriods() {
    val activeTodayOrder = CustomerOrder(
      id = "ord_today",
      dateKey = "2026-12-24",
      customerName = "Rahim Traders",
      subtotalAmount = 2000.0,
      vatPercent = 10.0,
      vatAmount = 200.0,
      taxPercent = 5.0,
      taxAmount = 100.0,
      totalAmount = 2300.0,
      totalCostAmount = 1200.0,
      status = OrderStatus.READY.name
    )
    val selectedDateOrder = CustomerOrder(
      id = "ord_sel",
      dateKey = "2026-12-20",
      customerName = "Karim Store",
      subtotalAmount = 1000.0,
      totalAmount = 1000.0,
      status = OrderStatus.PENDING.name,
      items = listOf(
        OrderLineItem(itemName = "Kraft Bag", quantity = 50.0, unit = "pcs", unitPrice = 20.0, lineTotal = 1000.0, costPrice = 12.0)
      )
    )
    val priorMonthOrder = CustomerOrder(
      id = "ord_nov",
      dateKey = "2026-11-10",
      customerName = "Old Client",
      subtotalAmount = 500.0,
      totalAmount = 500.0,
      totalCostAmount = 300.0,
      status = OrderStatus.READY.name
    )
    val cancelledOrder = CustomerOrder(
      id = "ord_cancel",
      dateKey = "2026-12-24",
      customerName = "Cancelled Co",
      subtotalAmount = 5000.0,
      totalAmount = 5000.0,
      totalCostAmount = 2000.0,
      status = OrderStatus.CANCELLED.name
    )

    val deliveries = listOf(
      DeliveryRecord(
        id = "del_1",
        dateKey = "2026-12-24",
        orderId = "ord_today",
        deliveryAmount = 2300.0,
        deliveryFee = 150.0,
        courierChargePayer = CourierChargePayer.COMPANY.name
      ),
      DeliveryRecord(
        id = "del_cust",
        dateKey = "2026-12-24",
        orderId = "ord_today",
        deliveryAmount = 0.0,
        deliveryFee = 100.0,
        courierChargePayer = CourierChargePayer.CUSTOMER.name
      ),
      DeliveryRecord(
        id = "del_sel",
        dateKey = "2026-12-20",
        orderId = "ord_sel",
        deliveryAmount = 1000.0,
        items = listOf(
          DeliveryLineItem(itemName = "Kraft Bag", qty = 50.0, unit = "pcs", unitPrice = 20.0)
        )
      ),
      DeliveryRecord(
        id = "del_nov",
        dateKey = "2026-11-10",
        orderId = "ord_nov",
        deliveryAmount = 500.0
      ),
      DeliveryRecord(
        id = "del_cancel",
        dateKey = "2026-12-24",
        orderId = "ord_cancel",
        deliveryAmount = 5000.0,
        deliveryFee = 500.0,
        courierChargePayer = CourierChargePayer.COMPANY.name
      )
    )

    val expenses = listOf(
      DailyExpense(
        id = "exp_today",
        dateKey = "2026-12-24",
        category = ExpenseCategory.TRANSPORT.label,
        title = "Van Fare",
        amount = 200.0
      ),
      DailyExpense(
        id = "exp_sel",
        dateKey = "2026-12-20",
        category = ExpenseCategory.SALARY_LABOR.label,
        title = "Helper Wage",
        amount = 300.0
      ),
      DailyExpense(
        id = "exp_nov",
        dateKey = "2026-11-10",
        category = ExpenseCategory.RENT_UTILITY.label,
        title = "Electric Bill",
        amount = 100.0
      )
    )

    val profit = DashboardProfitCalculator.compute(
      allOrders = listOf(activeTodayOrder, selectedDateOrder, priorMonthOrder, cancelledOrder),
      allDeliveries = deliveries,
      allExpenses = expenses,
      selectedDateKey = "2026-12-20",
      todayDateKey = "2026-12-24"
    )

    // Today: Rev(excl VAT/Tax)=2000, Cost=1200, Gross=800, OwnCourier=150, DailyExp=200 => Net=450
    assertEquals(2000.0, profit.today.revenueExclTax, 0.001)
    assertEquals(1200.0, profit.today.itemCost, 0.001)
    assertEquals(800.0, profit.today.grossProfit, 0.001)
    assertEquals(150.0, profit.today.ownCourierExpense, 0.001)
    assertEquals(200.0, profit.today.dailyExpenses, 0.001)
    assertEquals(450.0, profit.today.netProfit, 0.001)

    // Selected date (2026-12-20): Rev=1000, Cost=50*12=600, Gross=400, Courier=0, Exp=300 => Net=100
    assertEquals(1000.0, profit.selectedDate.revenueExclTax, 0.001)
    assertEquals(600.0, profit.selectedDate.itemCost, 0.001)
    assertEquals(400.0, profit.selectedDate.grossProfit, 0.001)
    assertEquals(300.0, profit.selectedDate.dailyExpenses, 0.001)
    assertEquals(100.0, profit.selectedDate.netProfit, 0.001)

    // Month (2026-12): Rev=3000, Cost=1800, Gross=1200, Courier=150, Exp=500 => Net=550
    assertEquals(3000.0, profit.month.revenueExclTax, 0.001)
    assertEquals(1800.0, profit.month.itemCost, 0.001)
    assertEquals(1200.0, profit.month.grossProfit, 0.001)
    assertEquals(550.0, profit.month.netProfit, 0.001)

    // All Time: Rev=3500, Cost=2100, Gross=1400, Courier=150, Exp=600 => Net=650
    assertEquals(3500.0, profit.allTime.revenueExclTax, 0.001)
    assertEquals(2100.0, profit.allTime.itemCost, 0.001)
    assertEquals(1400.0, profit.allTime.grossProfit, 0.001)
    assertEquals(150.0, profit.allTime.ownCourierExpense, 0.001)
    assertEquals(600.0, profit.allTime.dailyExpenses, 0.001)
    assertEquals(650.0, profit.allTime.netProfit, 0.001)
    assertEquals(4, profit.ordersCount)
    assertEquals(3, profit.ordersWithCostCount)
    assertEquals(3, profit.expensesCount)
    assertEquals(40, profit.grossMarginPercent)
    assertEquals("exp_today", profit.recentExpenses.first().id)
  }

  @Test
  fun reportDataBuilder_includesItemCostAndDailyExpensesInProfitReports() {
    val order = CustomerOrder(
      id = "ord_p1",
      dateKey = "2026-12-24",
      customerName = "Rahim Traders",
      subtotalAmount = 2000.0,
      vatAmount = 300.0,
      totalAmount = 2300.0,
      totalCostAmount = 1200.0,
      paidAmount = 2300.0,
      status = OrderStatus.READY.name,
      paymentStatus = PaymentStatus.PAID.name,
      items = listOf(
        OrderLineItem(
          itemName = "Printed Box",
          quantity = 100.0,
          unit = "pcs",
          unitPrice = 20.0,
          lineTotal = 2000.0,
          costPrice = 12.0
        )
      )
    )
    val deliv = DeliveryRecord(
      id = "d_p1",
      dateKey = "2026-12-24",
      orderId = "ord_p1",
      totalDispatchedQty = 100.0,
      deliveryAmount = 2300.0,
      deliveryFee = 100.0,
      courierChargePayer = CourierChargePayer.COMPANY.name
    )
    val expense = DailyExpense(
      id = "e_p1",
      dateKey = "2026-12-24",
      category = ExpenseCategory.PACKAGING.label,
      title = "Tape & Poly",
      amount = 150.0
    )

    val itemOptions = ReportDataBuilder.collectItemOptions(
      allOrders = listOf(order),
      allProductions = emptyList(),
      allDeliveries = listOf(deliv)
    )
    assertEquals(1, itemOptions.size)
    assertEquals(1200.0, itemOptions.first().totalCostAmount, 0.001)
    assertEquals(800.0, itemOptions.first().grossProfitAmount, 0.001)
    assertEquals(700.0, itemOptions.first().netProfitAfterCourier, 0.001)

    val dailyDoc = ReportDataBuilder.build(
      mode = ReportMode.DAILY_WISE,
      selectedDateKey = "2026-12-24",
      startDateKey = "2026-12-24",
      endDateKey = "2026-12-24",
      filterQuery = "",
      allOrders = listOf(order),
      allProductions = emptyList(),
      allDeliveries = listOf(deliv),
      allExpenses = listOf(expense)
    )
    assertEquals("৳800", dailyDoc.kpis.first { it.label == "Gross Profit" }.value)
    assertEquals("৳150", dailyDoc.kpis.first { it.label == "Daily Exp" }.value)
    assertEquals("৳550", dailyDoc.kpis.first { it.label == "Net Profit" }.value)
    assertTrue(dailyDoc.textSummary.contains("Tape & Poly"))

    val dateWiseDoc = ReportDataBuilder.build(
      mode = ReportMode.DATE_WISE,
      selectedDateKey = "2026-12-24",
      startDateKey = "2026-12-24",
      endDateKey = "2026-12-24",
      filterQuery = "",
      allOrders = listOf(order),
      allProductions = emptyList(),
      allDeliveries = listOf(deliv),
      allExpenses = listOf(expense)
    )
    assertEquals("৳550", dateWiseDoc.kpis.first { it.label == "Net Profit" }.value)
  }

  @Test
  fun orderProfitResolver_enforcesPrecedenceAndExcludesVatTax() {
    val custWithPct = CustomerProfile(
      id = "cust_pct",
      name = "VIP Traders",
      phone = "01711111111",
      defaultProfitPercent = 18.0
    )
    val custKeyVip = CustomerIdentityUtils.normalizeKey(custWithPct.name, custWithPct.phone)
    val custPreset = CustomerItemPreset(
      id = "pre_1",
      customerKey = custKeyVip,
      customerName = custWithPct.name,
      itemName = "Catalog Preset Box",
      unit = "pcs",
      unitPrice = 100.0,
      profitPercent = 25.0
    )
    val regItem = RegularPriceItem(
      id = "reg_1",
      itemName = "Regular Tag",
      unit = "pcs",
      unitPrice = 10.0,
      profitPercent = 30.0
    )
    val savedItem = SavedItem(
      id = "sav_1",
      name = "Saved Label",
      unit = "pcs",
      unitPrice = 50.0,
      defaultProfitPercent = 12.0
    )
    val settings = ProfitSettings(defaultSellProfitPercent = 10.0)
    val index = OrderProfitResolver.LookupIndex(
      allCustomers = listOf(custWithPct),
      savedItems = listOf(savedItem),
      regularPrices = listOf(regItem),
      customerItemPresets = listOf(custPreset),
      profitSettings = settings
    )

    // Order with 15% VAT on subtotal 5000 (totalAmount = 5750), testing line-level precedence:
    // Line 0: line.profitPercent=40 (wins over line.costPrice=500 & order.profitPercent=22) -> 400
    // Line 1: line.costPrice=60 (wins over order.profitPercent=22) -> 1000 - 600 = 400
    // Line 2: no line % or cost, order.profitPercent=22 -> 220
    // Line 3 (on another order with order.profitPercent=0 & VIP customer=18%): customer % beats catalog %
    val orderWithOrderPct = CustomerOrder(
      id = "ord_prec_1",
      customerId = "cust_pct",
      customerName = custWithPct.name,
      customerPhone = custWithPct.phone,
      subtotalAmount = 3000.0,
      vatAmount = 450.0,
      totalAmount = 3450.0,
      profitPercent = 22.0,
      items = listOf(
        OrderLineItem(itemName = "Item A", quantity = 10.0, unitPrice = 100.0, lineTotal = 1000.0, costPrice = 50.0, profitPercent = 40.0),
        OrderLineItem(itemName = "Item B", quantity = 10.0, unitPrice = 100.0, lineTotal = 1000.0, costPrice = 60.0, profitPercent = 0.0),
        OrderLineItem(itemName = "Item C", quantity = 10.0, unitPrice = 100.0, lineTotal = 1000.0, costPrice = 0.0, profitPercent = 0.0)
      )
    )
    val res1 = OrderProfitResolver.resolveOrderWithIndex(orderWithOrderPct, index)
    assertEquals(3000.0, res1.revenueExclTax, 0.001)
    assertEquals(600.0, res1.explicitCostAmount, 0.001)
    assertEquals(1020.0, res1.grossProfitAmount, 0.001) // 400 + 400 + 220 (VAT 450 excluded!)
    assertEquals(ProfitSource.LINE_PERCENT, res1.lines[0].source)
    assertEquals(ProfitSource.LINE_COST, res1.lines[1].source)
    assertEquals(ProfitSource.ORDER_PERCENT, res1.lines[2].source)
    assertEquals(ProfitSource.MIXED, res1.primarySource)

    // Walk-in customer (no customer %), testing catalog item % -> RegularPrice -> SavedItem -> Global %
    val walkInOrder = CustomerOrder(
      id = "ord_prec_2",
      customerName = "Walk In Client",
      subtotalAmount = 3000.0,
      totalAmount = 3000.0,
      items = listOf(
        OrderLineItem(itemName = "Regular Tag", quantity = 100.0, unitPrice = 10.0, lineTotal = 1000.0),
        OrderLineItem(itemName = "Saved Label", quantity = 20.0, unitPrice = 50.0, lineTotal = 1000.0),
        OrderLineItem(itemName = "Generic Sticker", quantity = 10.0, unitPrice = 100.0, lineTotal = 1000.0)
      )
    )
    val res2 = OrderProfitResolver.resolveOrderWithIndex(walkInOrder, index)
    assertEquals(ProfitSource.ITEM_CATALOG_PERCENT, res2.lines[0].source)
    assertEquals(300.0, res2.lines[0].grossProfitAmount, 0.001)
    assertEquals(ProfitSource.ITEM_CATALOG_PERCENT, res2.lines[1].source)
    assertEquals(120.0, res2.lines[1].grossProfitAmount, 0.001)
    assertEquals(ProfitSource.GLOBAL_PERCENT, res2.lines[2].source)
    assertEquals(100.0, res2.lines[2].grossProfitAmount, 0.001)
    assertEquals(520.0, res2.grossProfitAmount, 0.001)

    // VIP Customer (no order %) -> customer defaultProfitPercent (18%) overrides item catalog %
    val vipFallbackOrder = CustomerOrder(
      id = "ord_prec_3",
      customerId = "cust_pct",
      customerName = custWithPct.name,
      customerPhone = custWithPct.phone,
      subtotalAmount = 1000.0,
      totalAmount = 1000.0,
      items = listOf(OrderLineItem(itemName = "Regular Tag", quantity = 100.0, unitPrice = 10.0, lineTotal = 1000.0))
    )
    val res3 = OrderProfitResolver.resolveOrderWithIndex(vipFallbackOrder, index)
    assertEquals(ProfitSource.CUSTOMER_PERCENT, res3.primarySource)
    assertEquals(180.0, res3.grossProfitAmount, 0.001)
  }

  @Test
  fun dashboardAndReports_computeHybridCostAndPercentageProfitCorrectly() {
    val vipCustomer = CustomerProfile(
      id = "c_vip",
      name = "Star Fashion",
      phone = "01800000000",
      defaultProfitPercent = 20.0
    )
    val regSticker = RegularPriceItem(
      id = "r_st",
      itemName = "Woven Label",
      unit = "pcs",
      unitPrice = 10.0,
      profitPercent = 25.0
    )
    val profitSettings = ProfitSettings(defaultSellProfitPercent = 10.0)

    // Order 1: Explicit cost (2000 rev - 1200 cost = 800 cost-based profit)
    val o1 = CustomerOrder(
      id = "o1",
      dateKey = "2026-12-25",
      customerName = "Cost Client",
      subtotalAmount = 2000.0,
      totalAmount = 2000.0,
      totalCostAmount = 1200.0,
      status = OrderStatus.READY.name,
      items = listOf(OrderLineItem(itemName = "Poly Bag", quantity = 100.0, unit = "pcs", unitPrice = 20.0, lineTotal = 2000.0, costPrice = 12.0))
    )
    // Order 2: VIP customer 20% on 1000 subtotal (VAT 150 excluded) = 200 %-based profit
    val o2 = CustomerOrder(
      id = "o2",
      dateKey = "2026-12-25",
      customerId = "c_vip",
      customerName = "Star Fashion",
      customerPhone = "01800000000",
      subtotalAmount = 1000.0,
      vatAmount = 150.0,
      totalAmount = 1150.0,
      status = OrderStatus.READY.name,
      items = listOf(OrderLineItem(itemName = "Hang Tag", quantity = 100.0, unit = "pcs", unitPrice = 10.0, lineTotal = 1000.0))
    )
    // Order 3: Regular item 25% on 400 + Generic item Global 10% on 600 = 100 + 60 = 160 %-based profit
    val o3 = CustomerOrder(
      id = "o3",
      dateKey = "2026-12-25",
      customerName = "Walk In",
      subtotalAmount = 1000.0,
      totalAmount = 1000.0,
      status = OrderStatus.READY.name,
      items = listOf(
        OrderLineItem(itemName = "Woven Label", quantity = 40.0, unit = "pcs", unitPrice = 10.0, lineTotal = 400.0),
        OrderLineItem(itemName = "Carton Box", quantity = 10.0, unit = "pcs", unitPrice = 60.0, lineTotal = 600.0)
      )
    )

    val deliv = DeliveryRecord(
      id = "d_mix",
      dateKey = "2026-12-25",
      orderId = "o1",
      deliveryAmount = 2000.0,
      deliveryFee = 60.0,
      courierChargePayer = CourierChargePayer.COMPANY.name,
      items = listOf(DeliveryLineItem(itemName = "Poly Bag", qty = 100.0, unit = "pcs", unitPrice = 20.0))
    )
    val deliv2 = DeliveryRecord(
      id = "d_mix_2",
      dateKey = "2026-12-25",
      orderId = "o2",
      customerName = "Star Fashion",
      customerPhone = "01800000000",
      deliveryAmount = 1150.0,
      items = listOf(DeliveryLineItem(itemName = "Hang Tag", qty = 100.0, unit = "pcs", unitPrice = 10.0))
    )
    val deliv3 = DeliveryRecord(
      id = "d_mix_3",
      dateKey = "2026-12-25",
      orderId = "o3",
      customerName = "Walk In",
      deliveryAmount = 1000.0,
      items = listOf(
        DeliveryLineItem(itemName = "Woven Label", qty = 40.0, unit = "pcs", unitPrice = 10.0),
        DeliveryLineItem(itemName = "Carton Box", qty = 10.0, unit = "pcs", unitPrice = 60.0)
      )
    )
    val exp = DailyExpense(
      id = "e_mix",
      dateKey = "2026-12-25",
      category = ExpenseCategory.PACKAGING.label,
      title = "Overtime",
      amount = 100.0
    )

    val summary = DashboardProfitCalculator.compute(
      allOrders = listOf(o1, o2, o3),
      allDeliveries = listOf(deliv, deliv2, deliv3),
      allExpenses = listOf(exp),
      selectedDateKey = "2026-12-25",
      todayDateKey = "2026-12-25",
      allCustomers = listOf(vipCustomer),
      regularPrices = listOf(regSticker),
      profitSettings = profitSettings
    )

    // Rev = 4000, Explicit Cost = 1200, Gross = 800 + 200 + 160 = 1160, Courier = 60, Exp = 100 => Net = 1000
    assertEquals(4000.0, summary.allTime.revenueExclTax, 0.001)
    assertEquals(1200.0, summary.allTime.explicitItemCost, 0.001)
    assertEquals(800.0, summary.allTime.costBasedGrossProfit, 0.001)
    assertEquals(360.0, summary.allTime.percentBasedGrossProfit, 0.001)
    assertEquals(1160.0, summary.allTime.grossProfit, 0.001)
    assertEquals(1000.0, summary.allTime.netProfit, 0.001)
    assertEquals(10.0, summary.globalDefaultProfitPercent, 0.001)
    assertEquals(1, summary.ordersWithCostCount)
    assertEquals(2, summary.ordersWithPercentProfitCount)

    val itemOptions = ReportDataBuilder.collectItemOptions(
      allOrders = listOf(o1, o2, o3),
      allProductions = emptyList(),
      allDeliveries = listOf(deliv),
      allCustomers = listOf(vipCustomer),
      allRegularPrices = listOf(regSticker),
      profitSettings = profitSettings
    )
    val wovenOpt = itemOptions.first { it.itemName == "Woven Label" }
    assertTrue(wovenOpt.hasProfitData)
    assertEquals(100.0, wovenOpt.grossProfitAmount, 0.001)
    assertEquals(100.0, wovenOpt.percentBasedGrossProfit, 0.001)

    val cartonOpt = itemOptions.first { it.itemName == "Carton Box" }
    assertTrue(cartonOpt.hasProfitData)
    assertEquals(60.0, cartonOpt.grossProfitAmount, 0.001)

    listOf(
      ReportMode.DAILY_WISE,
      ReportMode.DATE_WISE,
      ReportMode.CUSTOMER_WISE,
      ReportMode.PRODUCT_WISE
    ).forEach { mode ->
      val doc = ReportDataBuilder.build(
        mode = mode,
        selectedDateKey = "2026-12-25",
        startDateKey = "2026-12-25",
        endDateKey = "2026-12-25",
        filterQuery = "",
        allOrders = listOf(o1, o2, o3),
        allProductions = emptyList(),
        allDeliveries = listOf(deliv, deliv2, deliv3),
        allExpenses = listOf(exp),
        allCustomers = listOf(vipCustomer),
        allRegularPrices = listOf(regSticker),
        profitSettings = profitSettings
      )
      assertEquals("Mode $mode Gross Profit mismatch", "৳1,160", doc.kpis.first { it.label == "Gross Profit" }.value)
      val expectedNet = if (mode == ReportMode.DAILY_WISE || mode == ReportMode.DATE_WISE) "৳1,000" else "৳1,100"
      assertEquals("Mode $mode Net Profit mismatch", expectedNet, doc.kpis.first { it.label == "Net Profit" }.value)
    }
  }

  @Test
  fun dashboardProfitCalculator_ignoresUndeliveredOrdersAndComputesExtraDeliveryProfit() {
    val largeOrder = CustomerOrder(
      id = "ord_undelivered_big",
      dateKey = "2026-12-27",
      customerName = "Pending Enterprise",
      subtotalAmount = 50000.0,
      vatAmount = 7500.0,
      totalAmount = 57500.0,
      status = OrderStatus.IN_PRODUCTION.name,
      items = listOf(
        OrderLineItem(itemName = "Printed Box", quantity = 1000.0, unit = "pcs", unitPrice = 50.0, lineTotal = 50000.0)
      )
    )
    val settings = ProfitSettings(defaultSellProfitPercent = 20.0)

    // 1. No deliveries yet -> Net Profit & Expenses Total Sell & Sell Profit MUST be 0
    val zeroSummary = DashboardProfitCalculator.compute(
      allOrders = listOf(largeOrder),
      allDeliveries = emptyList(),
      allExpenses = emptyList(),
      selectedDateKey = "2026-12-27",
      todayDateKey = "2026-12-27",
      profitSettings = settings
    )
    assertEquals(0.0, zeroSummary.allTime.revenueExclTax, 0.001)
    assertEquals(0.0, zeroSummary.allTime.percentBasedGrossProfit, 0.001)
    assertEquals(0.0, zeroSummary.allTime.grossProfit, 0.001)
    assertEquals(0.0, zeroSummary.allTime.netProfit, 0.001)
    assertEquals(0, zeroSummary.ordersCount)

    // 2. Partial delivery (100 pcs @ 50 = 5000) + Extra item from Production (20 pcs @ 40 = 800) + Gift (10 pcs)
    // Production dispatch sets deliveryAmount = 5800 (already Excl. VAT/Tax!)
    val partialWithExtraDelivery = DeliveryRecord(
      id = "del_partial_extra",
      dateKey = "2026-12-27",
      orderId = "ord_undelivered_big",
      customerName = "Pending Enterprise",
      deliveryAmount = 5800.0,
      items = listOf(
        DeliveryLineItem(itemName = "Printed Box", qty = 100.0, unit = "pcs", unitPrice = 50.0),
        DeliveryLineItem(itemName = "Extra Tape Roll", qty = 20.0, unit = "pcs", unitPrice = 40.0),
        DeliveryLineItem(itemName = "Sample Bag", qty = 10.0, unit = "pcs", unitPrice = 0.0, gift = true)
      )
    )
    val afterDelivSummary = DashboardProfitCalculator.compute(
      allOrders = listOf(largeOrder),
      allDeliveries = listOf(partialWithExtraDelivery),
      allExpenses = listOf(
        DailyExpense(id = "e1", dateKey = "2026-12-27", category = "Fuel", title = "Fuel", amount = 160.0)
      ),
      selectedDateKey = "2026-12-27",
      todayDateKey = "2026-12-27",
      profitSettings = settings
    )
    // Excl-VAT Delivered Sales = 5800, 20% Sell Profit = 1160, Expense = 160 -> Net Profit = 1000
    assertEquals(5800.0, afterDelivSummary.allTime.revenueExclTax, 0.001)
    assertEquals(1160.0, afterDelivSummary.allTime.percentBasedGrossProfit, 0.001)
    assertEquals(1160.0, afterDelivSummary.allTime.grossProfit, 0.001)
    assertEquals(1000.0, afterDelivSummary.allTime.netProfit, 0.001)
    assertEquals(1, afterDelivSummary.ordersCount)
    assertEquals(1, afterDelivSummary.ordersWithPercentProfitCount)
  }

  @Test
  fun delivery_companyChallanNo_surfacesInSummaryAndReports() {
    val riderDeliv = DeliveryRecord(
      id = "del_rider_challan",
      dateKey = "2026-12-25",
      orderId = "ord_ch_1",
      productionId = "prod_ch_1",
      dispatchNumber = 1,
      totalDispatchedQty = 20.0,
      customerName = "Delta Mart",
      deliveryMedia = DeliveryMedia.RIDER.name,
      driverName = "Rafiq",
      vehicleNote = "Pickup-02",
      companyChallanNo = "CH-9081",
      deliveryAmount = 4000.0,
      codAmount = 4000.0,
      status = DeliveryStatus.OUT_FOR_DELIVERY.name
    )
    val courierDeliv = DeliveryRecord(
      id = "del_courier_challan",
      dateKey = "2026-12-25",
      orderId = "ord_ch_2",
      productionId = "prod_ch_2",
      dispatchNumber = 1,
      totalDispatchedQty = 10.0,
      customerName = "Omega Store",
      deliveryMedia = DeliveryMedia.COURIER.name,
      courierName = "Sundarban",
      courierSlipNo = "CN-554",
      companyChallanNo = "CH-9082",
      deliveryAmount = 2000.0,
      codAmount = 2000.0,
      status = DeliveryStatus.PENDING.name
    )

    assertFalse(riderDeliv.hasCourierDetails)
    assertTrue(courierDeliv.hasCourierDetails)
    assertTrue(courierDeliv.conditionCourierSummary.contains("Co. Challan: CH-9082"))

    val orders = listOf(
      CustomerOrder(
        id = "ord_ch_1",
        dateKey = "2026-12-25",
        customerName = "Delta Mart",
        itemName = "Carton Box",
        quantity = 20.0,
        unit = "pcs",
        unitPrice = 200.0,
        subtotalAmount = 4000.0,
        totalAmount = 4000.0
      ),
      CustomerOrder(
        id = "ord_ch_2",
        dateKey = "2026-12-25",
        customerName = "Omega Store",
        itemName = "Paper Bag",
        quantity = 10.0,
        unit = "pcs",
        unitPrice = 200.0,
        subtotalAmount = 2000.0,
        totalAmount = 2000.0
      )
    )

    val allReport = ReportDataBuilder.build(
      mode = ReportMode.DAILY_WISE,
      selectedDateKey = "2026-12-25",
      startDateKey = "2026-12-25",
      endDateKey = "2026-12-25",
      filterQuery = "",
      allOrders = orders,
      allProductions = emptyList(),
      allDeliveries = listOf(riderDeliv, courierDeliv)
    )
    assertEquals(2, allReport.rows.size)
    assertTrue(allReport.rows.any { row -> row.cells.any { it.contains("Co. Challan: CH-9081") } })
    assertTrue(allReport.rows.any { row -> row.cells.any { it.contains("Co. Challan: CH-9082") } })

    val filteredReport = ReportDataBuilder.build(
      mode = ReportMode.DAILY_WISE,
      selectedDateKey = "2026-12-25",
      startDateKey = "2026-12-25",
      endDateKey = "2026-12-25",
      filterQuery = "ch-9081",
      allOrders = orders,
      allProductions = emptyList(),
      allDeliveries = listOf(riderDeliv, courierDeliv)
    )
    assertEquals(1, filteredReport.rows.size)
    assertTrue(filteredReport.rows.first().cells.any { it.contains("Delta Mart") })
  }

  @Test
  fun dailyProductionLedger_aggregatesMixedBrandedAndNonBrandedAndStaysSeparateFromProductAndOrderMetrics() {
    val periodDailyLogs = listOf(
      DailyProductionLog(
        id = "dp_1",
        dateKey = "2026-12-25",
        customerName = "Rahim Traders",
        customerNameLower = "rahim traders",
        itemName = "Printed Cake Box",
        itemNameLower = "printed cake box",
        itemSize = "10x10",
        brandType = ItemCatalogUtils.BRANDED,
        producedQty = 120.0,
        usedQty = 20.0,
        unit = "pcs"
      ),
      DailyProductionLog(
        id = "dp_2",
        dateKey = "2026-12-25",
        customerName = "",
        customerNameLower = "",
        itemName = "Kraft Carry Bag",
        itemNameLower = "kraft carry bag",
        itemSize = "8x10",
        brandType = ItemCatalogUtils.NON_BRANDED,
        producedQty = 80.0,
        usedQty = 10.0,
        unit = "pcs"
      )
    )
    val olderDailyLog = DailyProductionLog(
      id = "dp_0",
      dateKey = "2026-12-24",
      customerName = "Karim Enterprise",
      customerNameLower = "karim enterprise",
      itemName = "Foil Sticker",
      itemNameLower = "foil sticker",
      brandType = ItemCatalogUtils.BRANDED,
      producedQty = 50.0,
      usedQty = 50.0,
      unit = "pcs"
    )
    val allDailyLogs = periodDailyLogs + olderDailyLog
    val pools = DailyProductionPoolCalculator.buildPools(allDailyLogs)

    val ledger = DailyProductionLedgerCalculator.compute(
      periodLogs = periodDailyLogs,
      allLogs = allDailyLogs,
      pools = pools
    )

    assertEquals(2, ledger.periodEntriesCount)
    assertEquals(200.0, ledger.periodProducedQty, 0.001)
    assertEquals(30.0, ledger.periodUsedQty, 0.001)
    assertEquals(170.0, ledger.periodRemainingQty, 0.001)
    assertEquals(1, ledger.periodBrandedEntriesCount)
    assertEquals(120.0, ledger.periodBrandedProducedQty, 0.001)
    assertEquals(1, ledger.periodNonBrandedEntriesCount)
    assertEquals(80.0, ledger.periodNonBrandedProducedQty, 0.001)
    assertEquals(3, ledger.allTimeEntriesCount)
    assertEquals(250.0, ledger.allTimeProducedQty, 0.001)
    assertEquals(80.0, ledger.allTimeUsedQty, 0.001)
    assertEquals(170.0, ledger.allTimeRemainingQty, 0.001)
    assertEquals(170.0, ledger.allTimeBrandedProducedQty, 0.001)
    assertEquals(80.0, ledger.allTimeNonBrandedProducedQty, 0.001)
    assertEquals(2, ledger.activePoolsCount)

    val baseOrder = CustomerOrder(
      id = "ord_sep_1",
      dateKey = "2026-12-25",
      customerName = "Alpha Bakery",
      itemName = "Standard Box",
      quantity = 40.0,
      unit = "pcs",
      unitPrice = 50.0,
      subtotalAmount = 2000.0,
      totalAmount = 2000.0,
      paidAmount = 1500.0
    )
    val baseProd = ProductionBatch(
      id = "prod_sep_1",
      dateKey = "2026-12-25",
      orderId = "ord_sep_1",
      customerName = "Alpha Bakery",
      productName = "Standard Box",
      targetQty = 40.0,
      producedQty = 25.0,
      unit = "pcs"
    )
    val savedItemOnlyInDaily = SavedItem(
      id = "item_only_daily",
      name = "Printed Cake Box",
      nameLower = "printed cake box"
    )

    val dashboardWithoutDaily = DailyOpsDashboardUi(
      selectedDateKey = "2026-12-25",
      allOrders = listOf(baseOrder),
      allProductions = listOf(baseProd),
      savedItems = listOf(savedItemOnlyInDaily)
    )
    val dashboardWithDaily = dashboardWithoutDaily.copy(
      dailyProductions = periodDailyLogs,
      allDailyProductions = allDailyLogs,
      dailyProductionPools = pools
    )

    val metricsWithoutDaily = ErpEnterpriseMetrics.fromDashboard(dashboardWithoutDaily)
    val metricsWithDaily = ErpEnterpriseMetrics.fromDashboard(dashboardWithDaily)

    // Product / Order / Profit metrics stay 100% isolated from Daily Production logs
    assertEquals(metricsWithoutDaily.allOrderValue, metricsWithDaily.allOrderValue, 0.001)
    assertEquals(metricsWithoutDaily.allPaidValue, metricsWithDaily.allPaidValue, 0.001)
    assertEquals(metricsWithoutDaily.allTargetQty, metricsWithDaily.allTargetQty, 0.001)
    assertEquals(metricsWithoutDaily.allProducedQty, metricsWithDaily.allProducedQty, 0.001)
    assertEquals(metricsWithoutDaily.trackedItemsCount, metricsWithDaily.trackedItemsCount)
    assertEquals(metricsWithoutDaily.totalItemsOrderedQty, metricsWithDaily.totalItemsOrderedQty, 0.001)
    assertEquals(metricsWithoutDaily.totalItemsProducedQty, metricsWithDaily.totalItemsProducedQty, 0.001)
    assertEquals(metricsWithoutDaily.profitMetrics.allTime.grossProfit, metricsWithDaily.profitMetrics.allTime.grossProfit, 0.001)
    assertEquals(metricsWithoutDaily.profitMetrics.allTime.netProfit, metricsWithDaily.profitMetrics.allTime.netProfit, 0.001)
    assertEquals(1, metricsWithDaily.trackedItemsCount)
    assertEquals(25.0, metricsWithDaily.totalItemsProducedQty, 0.001)

    // Meanwhile Daily Production summary on Dashboard reflects only DailyProductionLog data
    assertEquals(0.0, metricsWithoutDaily.dailyProductionSummary.allTimeProducedQty, 0.001)
    assertEquals(200.0, metricsWithDaily.dailyProductionSummary.periodProducedQty, 0.001)
    assertEquals(250.0, metricsWithDaily.dailyProductionSummary.allTimeProducedQty, 0.001)
    assertEquals(170.0, metricsWithDaily.dailyProductionSummary.allTimeRemainingQty, 0.001)

    val itemOptionsWithDaily = ReportDataBuilder.collectItemOptions(
      allOrders = listOf(baseOrder),
      allProductions = listOf(baseProd),
      allDeliveries = emptyList(),
      savedItems = listOf(savedItemOnlyInDaily)
    )
    assertEquals(1, itemOptionsWithDaily.size)
    assertEquals("Standard Box", itemOptionsWithDaily.first().itemName)
  }

  @Test
  fun rawMaterialLedgerCalculator_tracksInOutBalanceAndSupplierDueAccurately() {
    val artBoardIn1 = RawMaterialEntry(
      id = "rm_1",
      dateKey = "2026-12-24",
      entryType = RawMaterialEntryType.IN.name,
      materialName = "Art Card 300gsm",
      materialCategory = "Paper & Board",
      materialSize = "22x28",
      quantity = 500.0,
      unit = "kg",
      unitCost = 120.0,
      totalCost = 60000.0,
      paidAmount = 40000.0,
      supplierName = "Bashundhara Paper",
      referenceNo = "INV-101"
    )
    val artBoardIn2 = RawMaterialEntry(
      id = "rm_2",
      dateKey = "2026-12-25",
      entryType = RawMaterialEntryType.IN.name,
      materialName = "Art Card 300gsm",
      materialCategory = "Paper & Board",
      quantity = 300.0,
      unit = "kg",
      unitCost = 100.0,
      totalCost = 30000.0,
      paidAmount = 30000.0,
      supplierName = "Bashundhara Paper"
    )
    val artBoardOut = RawMaterialEntry(
      id = "rm_3",
      dateKey = "2026-12-25",
      entryType = RawMaterialEntryType.OUT.name,
      materialName = "Art Card 300gsm",
      materialCategory = "Paper & Board",
      quantity = 200.0,
      unit = "kg",
      usedFor = "Cake Box Shift A"
    )
    val inkIn = RawMaterialEntry(
      id = "rm_4",
      dateKey = "2026-12-25",
      entryType = RawMaterialEntryType.IN.name,
      materialName = "Cyan Offset Ink",
      materialCategory = "Ink & Chemical",
      quantity = 20.0,
      unit = "kg",
      unitCost = 500.0,
      totalCost = 10000.0,
      paidAmount = 6000.0,
      supplierName = "ColorLab"
    )
    val inkOutAll = RawMaterialEntry(
      id = "rm_5",
      dateKey = "2026-12-25",
      entryType = RawMaterialEntryType.OUT.name,
      materialName = "Cyan Offset Ink",
      materialCategory = "Ink & Chemical",
      quantity = 20.0,
      unit = "kg",
      usedFor = "Offset Run"
    )

    val allEntries = listOf(artBoardIn1, artBoardIn2, artBoardOut, inkIn, inkOutAll)
    val periodEntries = listOf(artBoardIn2, artBoardOut, inkIn, inkOutAll)
    val summary = RawMaterialLedgerCalculator.compute(
      periodEntries = periodEntries,
      allEntries = allEntries
    )

    // Period: IN = 300 + 20 = 320, OUT = 200 + 20 = 220, Cost = 40,000, Paid = 36,000, Due = 4,000
    assertEquals(4, summary.periodEntriesCount)
    assertEquals(320.0, summary.periodInQty, 0.001)
    assertEquals(220.0, summary.periodOutQty, 0.001)
    assertEquals(40000.0, summary.periodPurchaseCost, 0.001)
    assertEquals(36000.0, summary.periodPaidAmount, 0.001)
    assertEquals(4000.0, summary.periodDueAmount, 0.001)

    // All-time totals across 2 materials: IN=820, OUT=220, Balance=600, Bought=100,000, Paid=76,000, Due=24,000
    assertEquals(2, summary.totalMaterialsCount)
    assertEquals(820.0, summary.allTimeInQty, 0.001)
    assertEquals(220.0, summary.allTimeOutQty, 0.001)
    assertEquals(600.0, summary.allTimeBalanceQty, 0.001)
    assertEquals(100000.0, summary.allTimePurchaseCost, 0.001)
    assertEquals(76000.0, summary.allTimePaidAmount, 0.001)
    assertEquals(24000.0, summary.allTimeSupplierDue, 0.001)
    assertEquals(1, summary.lowOrOutCount)

    // Art Card weighted avg cost = 90,000 / 800 = 112.5; remaining balance 600kg => stock value 67,500
    val artBal = summary.balances.first { it.materialName == "Art Card 300gsm" }
    assertEquals(600.0, artBal.balanceQty, 0.001)
    assertEquals(112.5, artBal.avgUnitCost, 0.001)
    assertEquals(67500.0, artBal.estimatedStockValue, 0.001)
    assertEquals(20000.0, artBal.supplierDueAmount, 0.001)
    assertEquals("22x28", artBal.materialSize)
    assertEquals(67500.0, summary.allTimeStockValue, 0.001)
  }

  @Test
  fun qcLedgerCalculator_tracksDailyQcPackAndItemWiseReadyBalances() {
    val brandedDay1 = QcRecord(
      id = "qc_1",
      dateKey = "2026-12-24",
      customerName = "Rahim Traders",
      customerNameLower = "rahim traders",
      itemName = "Cake Box",
      itemNameLower = "cake box",
      itemSize = "10x10",
      brandType = ItemCatalogUtils.BRANDED,
      qcPassedQty = 100.0,
      packedQty = 90.0,
      rejectedQty = 5.0,
      dispatchedQty = 40.0,
      unit = "pcs"
    )
    val brandedDay2 = QcRecord(
      id = "qc_2",
      dateKey = "2026-12-25",
      customerName = "Rahim Traders",
      customerNameLower = "rahim traders",
      itemName = "Cake Box",
      itemNameLower = "cake box",
      itemSize = "10x10",
      brandType = ItemCatalogUtils.BRANDED,
      qcPassedQty = 80.0,
      packedQty = 80.0,
      rejectedQty = 2.0,
      dispatchedQty = 0.0,
      unit = "pcs"
    )
    val nonBrandedDay2 = QcRecord(
      id = "qc_3",
      dateKey = "2026-12-25",
      customerName = "",
      customerNameLower = "",
      itemName = "Cake Box",
      itemNameLower = "cake box",
      itemSize = "8x8",
      brandType = ItemCatalogUtils.NON_BRANDED,
      qcPassedQty = 60.0,
      packedQty = 50.0,
      rejectedQty = 4.0,
      dispatchedQty = 50.0,
      unit = "pcs"
    )

    val allRecords = listOf(brandedDay1, brandedDay2, nonBrandedDay2)
    val periodRecords = listOf(brandedDay2, nonBrandedDay2)
    val summary = QcLedgerCalculator.compute(
      periodRecords = periodRecords,
      allRecords = allRecords
    )

    // Period (Dec 25): QC = 140, Packed = 130, Rejected = 6, ReadyAvail = 80 + 0 = 80
    assertEquals(2, summary.periodEntriesCount)
    assertEquals(140.0, summary.periodQcPassedQty, 0.001)
    assertEquals(130.0, summary.periodPackedQty, 0.001)
    assertEquals(6.0, summary.periodRejectedQty, 0.001)
    assertEquals(80.0, summary.periodReadyAvailableQty, 0.001)
    assertEquals(80.0, summary.periodBrandedPackedQty, 0.001)
    assertEquals(50.0, summary.periodNonBrandedPackedQty, 0.001)

    // All-time totals: QC = 240, Packed = 220, Rejected = 11, Dispatched = 90, Ready = 130, PendingPack = 20
    assertEquals(240.0, summary.allTimeQcPassedQty, 0.001)
    assertEquals(220.0, summary.allTimePackedQty, 0.001)
    assertEquals(11.0, summary.allTimeRejectedQty, 0.001)
    assertEquals(90.0, summary.allTimeDispatchedQty, 0.001)
    assertEquals(130.0, summary.allTimeReadyAvailableQty, 0.001)
    assertEquals(20.0, summary.allTimePendingPackQty, 0.001)
    assertEquals(1, summary.readyItemsCount)
    assertEquals(2, summary.itemSummaries.size)

    // Branded Rahim Traders Cake Box: Packed 170 - Dispatched 40 = 130 ready, Pending Pack = 180 - 170 = 10
    val brandedSummary = summary.itemSummaries.first { !it.isNonBranded }
    assertEquals("Rahim Traders", brandedSummary.customerName)
    assertEquals(130.0, brandedSummary.readyAvailableQty, 0.001)
    assertEquals(10.0, brandedSummary.pendingPackQty, 0.001)

    // Non-Branded Cake Box kept separate: Packed 50 - Dispatched 50 = 0 ready, Pending Pack = 10
    val nonBrandedSummary = summary.itemSummaries.first { it.isNonBranded }
    assertEquals(0.0, nonBrandedSummary.readyAvailableQty, 0.001)
    assertEquals(10.0, nonBrandedSummary.pendingPackQty, 0.001)
  }

  @Test
  fun rawMaterialUnitConverter_whiteSugar5gFor10000PcsDeducts50KgAndSupportsDozenVolume() {
    val sugarDeductedKg = RawMaterialUnitConverter.calculateDeductedQty(
      producedOrPassedQty = 10_000.0,
      qtyPerPiece = 5.0,
      inputUnit = "g",
      materialUnit = "kg"
    )
    assertEquals(50.0, sugarDeductedKg, 0.0001)

    val milkDeductedLiters = RawMaterialUnitConverter.calculateDeductedQty(
      producedOrPassedQty = 1_000.0,
      qtyPerPiece = 250.0,
      inputUnit = "ml",
      materialUnit = "L"
    )
    assertEquals(250.0, milkDeductedLiters, 0.0001)

    val spoonsInPcs = RawMaterialUnitConverter.calculateDeductedQty(
      producedOrPassedQty = 20.0,
      qtyPerPiece = 1.0,
      inputUnit = "dozen",
      materialUnit = "pcs"
    )
    assertEquals(240.0, spoonsInPcs, 0.0001)
  }

  @Test
  fun rawMaterialClassificationHelper_separatesUncountableAndCountableItems() {
    val uncountableSamples = listOf(
      "White Sugar" to "kg",
      "হোয়াইট সুগার" to "kg",
      "Brown Sugar" to "kg",
      "Coffee" to "kg",
      "Creamer" to "kg",
      "Milk" to "L"
    )
    uncountableSamples.forEach { (name, unit) ->
      assertEquals(
        "Expected $name to be UNCOUNTABLE",
        RawMaterialNature.UNCOUNTABLE,
        RawMaterialClassificationHelper.inferNature(name = name, unit = unit)
      )
    }

    val countableSamples = listOf(
      "Straw" to "pcs",
      "Paper Cup" to "pcs",
      "Plastic Cup" to "pcs",
      "Wooden Spoon" to "pcs",
      "Coffee Stirrer" to "pcs",
      "Wooden Fork" to "pcs",
      "Wooden Knife" to "pcs",
      "স্ট্র" to "pcs",
      "পেপার কাপ" to "pcs"
    )
    countableSamples.forEach { (name, unit) ->
      assertEquals(
        "Expected $name to be COUNTABLE",
        RawMaterialNature.COUNTABLE,
        RawMaterialClassificationHelper.inferNature(name = name, unit = unit)
      )
    }
  }

  @Test
  fun rawMaterialLedgerCalculator_triggersLowAndOutOfStockWarningsFromAutoOut() {
    val sugarIn = RawMaterialEntry(
      id = "rm_sugar_in",
      dateKey = "2026-12-25",
      entryType = RawMaterialEntryType.IN.name,
      materialName = "White Sugar",
      materialNameLower = "white sugar",
      materialNature = RawMaterialNature.UNCOUNTABLE.name,
      lowStockThreshold = 5.0,
      quantity = 50.0,
      unit = "kg",
      unitCost = 130.0,
      totalCost = 6500.0
    )
    val sugarAutoOut = RawMaterialEntry(
      id = "rm_sugar_out",
      dateKey = "2026-12-26",
      entryType = RawMaterialEntryType.OUT.name,
      materialName = "White Sugar",
      materialNameLower = "white sugar",
      materialNature = RawMaterialNature.UNCOUNTABLE.name,
      sourceType = RawMaterialSourceType.DAILY_PRODUCTION.name,
      sourceId = "prod_1",
      quantity = 50.0,
      unit = "kg"
    )
    val strawIn = RawMaterialEntry(
      id = "rm_straw_in",
      dateKey = "2026-12-25",
      entryType = RawMaterialEntryType.IN.name,
      materialName = "Straw",
      materialNameLower = "straw",
      materialNature = RawMaterialNature.COUNTABLE.name,
      lowStockThreshold = 250.0,
      quantity = 1000.0,
      unit = "pcs",
      unitCost = 0.5,
      totalCost = 500.0
    )
    val strawAutoOut = RawMaterialEntry(
      id = "rm_straw_out",
      dateKey = "2026-12-26",
      entryType = RawMaterialEntryType.OUT.name,
      materialName = "Straw",
      materialNameLower = "straw",
      materialNature = RawMaterialNature.COUNTABLE.name,
      sourceType = RawMaterialSourceType.QC.name,
      sourceId = "qc_1",
      quantity = 800.0,
      unit = "pcs"
    )

    val allEntries = listOf(sugarIn, sugarAutoOut, strawIn, strawAutoOut)
    val summary = RawMaterialLedgerCalculator.compute(
      periodEntries = listOf(sugarAutoOut, strawAutoOut),
      allEntries = allEntries
    )

    assertEquals(2, summary.totalMaterialsCount)
    assertEquals(1, summary.uncountableCount)
    assertEquals(1, summary.countableCount)
    assertEquals(2, summary.lowOrOutCount)
    assertEquals(2, summary.warningBalances.size)

    val sugarBal = summary.balances.first { it.materialName == "White Sugar" }
    assertEquals(0.0, sugarBal.balanceQty, 0.001)
    assertTrue(sugarBal.isOutOfStock)
    assertFalse(sugarBal.isLowStock)
    assertTrue(sugarBal.hasStockWarning)
    assertEquals(RawMaterialNature.UNCOUNTABLE, sugarBal.materialNature)

    val strawBal = summary.balances.first { it.materialName == "Straw" }
    assertEquals(200.0, strawBal.balanceQty, 0.001)
    assertFalse(strawBal.isOutOfStock)
    assertTrue(strawBal.isLowStock)
    assertTrue(strawBal.hasStockWarning)
    assertEquals(RawMaterialNature.COUNTABLE, strawBal.materialNature)
  }

  @Test
  fun deliveryRecord_supportsDeferredDuePartialPaidAndMultiChannelCollection() {
    val dueDelivery = DeliveryRecord(
      id = "del_due",
      customerName = "Metro Cafe",
      deliveryAmount = 15000.0,
      paymentTerm = DeliveryPaymentTerm.DUE.name,
      paidAmount = 0.0,
      dueAmount = 15000.0,
      codAmount = 0.0
    )
    assertEquals(DeliveryPaymentTerm.DUE, dueDelivery.paymentTermType)
    assertEquals(15000.0, dueDelivery.effectiveDeliveryAmount, 0.001)
    assertEquals(15000.0, dueDelivery.effectiveDueAmount, 0.001)
    assertTrue(dueDelivery.hasRemainingDue)
    assertTrue(dueDelivery.isDeferredDueOrPartial)

    val partialDelivery = DeliveryRecord(
      id = "del_partial",
      customerName = "Metro Cafe",
      deliveryAmount = 15000.0,
      paymentTerm = DeliveryPaymentTerm.PARTIAL.name,
      paidAmount = 6000.0,
      dueAmount = 9000.0,
      lastPaymentMethod = "bKash",
      paymentHistory = listOf(
        PaymentEntry(amount = 6000.0, paidDate = "2026-12-26", paymentMethod = "bKash")
      )
    )
    assertEquals(DeliveryPaymentTerm.PARTIAL, partialDelivery.paymentTermType)
    assertEquals(6000.0, partialDelivery.effectivePaidAmount, 0.001)
    assertEquals(9000.0, partialDelivery.effectiveDueAmount, 0.001)
    assertTrue(partialDelivery.hasRemainingDue)

    val settledDelivery = DeliveryRecord(
      id = "del_paid",
      customerName = "Metro Cafe",
      deliveryAmount = 15000.0,
      paymentTerm = DeliveryPaymentTerm.PAID.name,
      paidAmount = 15000.0,
      dueAmount = 0.0,
      lastPaymentMethod = "Bank Transfer"
    )
    assertEquals(DeliveryPaymentTerm.PAID, settledDelivery.paymentTermType)
    assertEquals(0.0, settledDelivery.effectiveDueAmount, 0.001)
    assertFalse(settledDelivery.hasRemainingDue)

    assertEquals("Cash", PaymentChannels.channelGroup("Cash"))
    assertEquals("Bank", PaymentChannels.channelGroup("Bank"))
    assertEquals("Bank", PaymentChannels.channelGroup("Bank Transfer"))
    assertEquals("Bank", PaymentChannels.channelGroup("Cheque"))
    assertEquals("Bank", PaymentChannels.channelGroup("Card"))
    assertEquals("Mobile Banking", PaymentChannels.channelGroup("Mobile Banking"))
    assertEquals("Mobile Banking", PaymentChannels.channelGroup("bKash"))
    assertEquals("Mobile Banking", PaymentChannels.channelGroup("Nagad"))
    assertEquals("Mobile Banking", PaymentChannels.channelGroup("Rocket"))
  }

  @Test
  fun bankMobileStatementCalculator_buildsRunningStatementAndDeduplicatesSyncedDeliveries() {
    val ord1 = CustomerOrder(
      id = "ord_1",
      dateKey = "2026-12-24",
      customerName = "Alpha Cafe",
      itemName = "Sugar Sachets",
      totalAmount = 20_000.0,
      paidAmount = 12_000.0,
      status = OrderStatus.READY.name,
      paymentStatus = PaymentStatus.PARTIAL.name,
      lastPaidDate = "2026-12-25",
      lastPaymentMethod = "bKash",
      paymentHistory = listOf(
        PaymentEntry(amount = 5_000.0, paidDate = "2026-12-24", paymentMethod = "Cash"), // ignored
        PaymentEntry(amount = 7_000.0, paidDate = "2026-12-25", paymentMethod = "bKash", referenceNote = "TRX-101")
      )
    )
    // Linked delivery synced the exact same 7,000 bKash entry on 2026-12-25 -> must NOT double count!
    val delivSynced = DeliveryRecord(
      id = "del_1",
      dateKey = "2026-12-25",
      orderId = "ord_1",
      dispatchNumber = 1,
      customerName = "Alpha Cafe",
      deliveryAmount = 20_000.0,
      paymentTerm = DeliveryPaymentTerm.PARTIAL.name,
      paidAmount = 7_000.0,
      dueAmount = 8_000.0,
      lastPaidDate = "2026-12-25",
      lastPaymentMethod = "bKash",
      paymentHistory = listOf(
        PaymentEntry(amount = 7_000.0, paidDate = "2026-12-25", paymentMethod = "bKash", referenceNote = "TRX-101")
      )
    )
    // Standalone delivery paid at dispatch via Bank Transfer -> MUST be included!
    val delivBank = DeliveryRecord(
      id = "del_2",
      dateKey = "2026-12-26",
      orderId = "",
      dispatchNumber = 2,
      customerName = "Beta Foods",
      itemsSummary = "Paper Cups",
      deliveryAmount = 15_000.0,
      paymentTerm = DeliveryPaymentTerm.PAID.name,
      paidAmount = 15_000.0,
      dueAmount = 0.0,
      lastPaidDate = "2026-12-26",
      lastPaymentMethod = "Bank Transfer",
      companyChallanNo = "CH-88",
      paymentHistory = listOf(
        PaymentEntry(amount = 15_000.0, paidDate = "2026-12-26", paymentMethod = "Bank Transfer")
      )
    )
    val expenseNagad = DailyExpense(
      id = "exp_1",
      dateKey = "2026-12-26",
      category = ExpenseCategory.TRANSPORT.label,
      title = "Van Fuel",
      amount = 2_000.0,
      paymentMethod = "Nagad"
    )
    val expenseCash = DailyExpense(
      id = "exp_cash",
      dateKey = "2026-12-26",
      category = ExpenseCategory.OTHER.label,
      title = "Tea",
      amount = 500.0,
      paymentMethod = "Cash" // ignored
    )

    val stmt = BankMobileStatementCalculator.compute(
      allOrders = listOf(ord1),
      allDeliveries = listOf(delivSynced, delivBank),
      allExpenses = listOf(expenseNagad, expenseCash),
      selectedDateKey = "2026-12-26",
      showAllDates = false
    )

    assertEquals(3, stmt.totalTxCount) // 7000 bKash + 15000 Bank Transfer - 2000 Nagad
    assertEquals(15_000.0, stmt.totalBankCredit, 0.001)
    assertEquals(0.0, stmt.totalBankDebit, 0.001)
    assertEquals(15_000.0, stmt.totalBankNet, 0.001)

    assertEquals(7_000.0, stmt.totalMobileCredit, 0.001)
    assertEquals(2_000.0, stmt.totalMobileDebit, 0.001)
    assertEquals(5_000.0, stmt.totalMobileNet, 0.001)

    assertEquals(22_000.0, stmt.combinedCredit, 0.001)
    assertEquals(2_000.0, stmt.combinedDebit, 0.001)
    assertEquals(20_000.0, stmt.combinedNet, 0.001)
    assertEquals(15_000.0, stmt.periodBankCredit, 0.001)
    assertEquals(0.0, stmt.periodMobileCredit, 0.001)

    // Verify chronological running balances: 7,000 -> 22,000 -> 20,000
    assertEquals(3, stmt.entriesOldestFirst.size)
    assertEquals(7_000.0, stmt.entriesOldestFirst[0].runningBalance, 0.001)
    assertEquals(22_000.0, stmt.entriesOldestFirst[1].runningBalance, 0.001)
    assertEquals(20_000.0, stmt.entriesOldestFirst[2].runningBalance, 0.001)
    assertEquals(StatementDirection.DEBIT, stmt.entriesOldestFirst[2].direction)
    assertEquals(BankMobileChannelType.MOBILE_BANKING, stmt.entriesOldestFirst[2].channelType)

    // Newest first reverses properly
    assertEquals("exp_1", stmt.entriesNewestFirst[0].sourceId)
    assertTrue(stmt.methodBreakdowns.any { it.methodName == "bKash" && it.creditTotal == 7_000.0 })
    assertTrue(stmt.methodBreakdowns.any { it.methodName == "Bank Transfer" && it.creditTotal == 15_000.0 })
    assertTrue(stmt.methodBreakdowns.any { it.methodName == "Nagad" && it.debitTotal == 2_000.0 })
  }

  @Test
  fun giftLineItems_billZero_ignorePercentages_and_trackGiftCost() {
    val mixedOrder = CustomerOrder(
      id = "ord_gift_mix",
      dateKey = "2026-12-27",
      customerName = "Rahim Traders",
      customerPhone = "01711000111",
      subtotalAmount = 1_000.0,
      totalAmount = 1_000.0,
      profitPercent = 20.0,
      items = listOf(
        OrderLineItem(
          itemName = "Paper Cup",
          quantity = 10.0,
          unit = "pcs",
          unitPrice = 100.0,
          lineTotal = 1_000.0,
          profitPercent = 15.0,
          gift = false
        ),
        OrderLineItem(
          itemName = "Wooden Spoon",
          quantity = 5.0,
          unit = "pcs",
          unitPrice = 0.0,
          lineTotal = 0.0,
          costPrice = 20.0,
          profitPercent = 25.0,
          gift = true
        )
      )
    )
    val index = OrderProfitResolver.LookupIndex(
      profitSettings = ProfitSettings(defaultSellProfitPercent = 10.0)
    )
    val mixedRes = OrderProfitResolver.resolveOrderWithIndex(mixedOrder, index)

    assertEquals(2, mixedRes.lines.size)
    // Paid item keeps full revenue and 15% profit
    assertEquals(1_000.0, mixedRes.lines[0].revenueExclTax, 0.001)
    assertEquals(150.0, mixedRes.lines[0].grossProfitAmount, 0.001)
    assertEquals(ProfitSource.LINE_PERCENT, mixedRes.lines[0].source)

    // Gift item has 0 revenue, ignores all percentages, and deducts its cost
    assertEquals(0.0, mixedRes.lines[1].revenueExclTax, 0.001)
    assertEquals(100.0, mixedRes.lines[1].explicitCostAmount, 0.001)
    assertEquals(-100.0, mixedRes.lines[1].grossProfitAmount, 0.001)
    assertEquals(ProfitSource.LINE_COST, mixedRes.lines[1].source)

    assertEquals(50.0, mixedRes.grossProfitAmount, 0.001)
    assertEquals(150.0, mixedRes.percentBasedGrossProfit, 0.001)
    assertTrue(mixedOrder.hasGiftItem)
    assertEquals(1, mixedOrder.giftItemsCount)

    // Pure 100% gift order with internal cost
    val pureGiftOrder = CustomerOrder(
      id = "ord_pure_gift",
      dateKey = "2026-12-27",
      customerName = "Alpha Cafe",
      subtotalAmount = 0.0,
      totalAmount = 0.0,
      items = listOf(
        OrderLineItem(
          itemName = "Sample Straw",
          quantity = 4.0,
          unit = "pcs",
          unitPrice = 0.0,
          lineTotal = 0.0,
          costPrice = 15.0,
          gift = true
        )
      )
    )
    val pureRes = OrderProfitResolver.resolveOrderWithIndex(pureGiftOrder, index)
    assertEquals(0.0, pureRes.lines[0].revenueExclTax, 0.001)
    assertEquals(60.0, pureRes.explicitCostAmount, 0.001)
    assertEquals(-60.0, pureRes.grossProfitAmount, 0.001)
    assertEquals(0.0, pureRes.percentBasedGrossProfit, 0.001)
  }

  @Test
  fun giftItems_inProductionPriceCalculator_and_dispatchCalculator() {
    val items = listOf(
      ProductionLineItem(
        itemName = "Coffee Cup",
        targetQty = 10.0,
        producedQty = 10.0,
        unit = "pcs",
        unitPrice = 50.0,
        gift = false
      ),
      ProductionLineItem(
        itemName = "Free Lid",
        targetQty = 5.0,
        producedQty = 5.0,
        unit = "pcs",
        unitPrice = 200.0,
        gift = true
      )
    )
    val batch = ProductionBatch(
      id = "prod_gift",
      targetQty = 15.0,
      producedQty = 15.0,
      items = items
    )

    val prodPrice = ProductionPriceCalculator.calculate(batch, 15.0, items)
    assertEquals(500.0, prodPrice.producedValue, 0.001)

    val allGiftItems = items.map { it.copy(gift = true) }
    val allGiftPrice = ProductionPriceCalculator.calculate(batch, 15.0, allGiftItems)
    assertEquals(0.0, allGiftPrice.producedValue, 0.001)

    val dispatchLines = listOf(
      DeliveryLineItem(itemName = "Coffee Cup", qty = 6.0, unit = "pcs", unitPrice = 50.0, gift = false),
      DeliveryLineItem(itemName = "Free Lid", qty = 5.0, unit = "pcs", unitPrice = 200.0, gift = true)
    )
    val dispatchPrice = ProductionPriceCalculator.calculateDispatch(batch, 11.0, dispatchLines)
    assertEquals(300.0, dispatchPrice.producedValue, 0.001)

    val giftOnlyDispatch = listOf(
      DeliveryLineItem(itemName = "Free Lid", qty = 5.0, unit = "pcs", unitPrice = 200.0, gift = true)
    )
    val giftOnlyPrice = ProductionPriceCalculator.calculateDispatch(batch, 5.0, giftOnlyDispatch)
    assertEquals(0.0, giftOnlyPrice.producedValue, 0.001)
  }

  @Test
  fun giftItems_inReportDataBuilder_doNotDilutePaidRevenueAndLabelGift() {
    val order = CustomerOrder(
      id = "ord_rep_gift",
      dateKey = "2026-12-27",
      customerName = "Cafe Noor",
      customerPhone = "01811000222",
      subtotalAmount = 1_000.0,
      vatPercent = 10.0,
      vatAmount = 100.0,
      totalAmount = 1_100.0,
      paidAmount = 1_000.0,
      paymentStatus = PaymentStatus.PARTIAL.name,
      items = listOf(
        OrderLineItem(
          itemName = "Paper Cup",
          quantity = 10.0,
          unit = "pcs",
          unitPrice = 100.0,
          lineTotal = 1_000.0,
          gift = false
        ),
        OrderLineItem(
          itemName = "Napkin",
          quantity = 5.0,
          unit = "pcs",
          unitPrice = 0.0,
          lineTotal = 0.0,
          costPrice = 10.0,
          gift = true
        )
      )
    )

    val productDoc = ReportDataBuilder.build(
      mode = ReportMode.PRODUCT_WISE,
      selectedDateKey = "2026-12-27",
      startDateKey = "2026-12-27",
      endDateKey = "2026-12-27",
      filterQuery = "",
      allOrders = listOf(order),
      allProductions = emptyList(),
      allDeliveries = emptyList()
    )
    val cupRow = productDoc.rows.first { it.cells[0].contains("Paper Cup") }
    val napkinRow = productDoc.rows.first { it.cells[0].contains("Napkin") }
    assertTrue(cupRow.cells[3].contains("Deliv Sell: ৳0"))
    assertTrue(cupRow.cells[3].contains("Ord: ৳1,100"))
    assertTrue(cupRow.cells[3].contains("Coll: ৳1,000"))
    assertTrue(napkinRow.cells[3].contains("Deliv Sell: ৳0"))
    assertTrue(napkinRow.cells[3].contains("Coll: ৳0"))
    assertTrue(napkinRow.cells[3].contains("Cost: ৳50"))

    val deliveredDispatch = DeliveryRecord(
      id = "deliv_rep_gift",
      dateKey = "2026-12-27",
      orderId = "ord_rep_gift",
      customerName = "Cafe Noor",
      deliveryAmount = 1_100.0,
      paymentTerm = DeliveryPaymentTerm.PARTIAL.name,
      paidAmount = 1_000.0,
      dueAmount = 100.0,
      status = DeliveryStatus.DELIVERED.name,
      items = listOf(
        DeliveryLineItem(itemName = "Paper Cup", qty = 10.0, unit = "pcs", unitPrice = 100.0, gift = false),
        DeliveryLineItem(itemName = "Napkin", qty = 5.0, unit = "pcs", unitPrice = 0.0, gift = true)
      )
    )
    val deliveredProductDoc = ReportDataBuilder.build(
      mode = ReportMode.PRODUCT_WISE,
      selectedDateKey = "2026-12-27",
      startDateKey = "2026-12-27",
      endDateKey = "2026-12-27",
      filterQuery = "",
      allOrders = listOf(order),
      allProductions = emptyList(),
      allDeliveries = listOf(deliveredDispatch)
    )
    val deliveredCupRow = deliveredProductDoc.rows.first { it.cells[0].contains("Paper Cup") }
    val deliveredNapkinRow = deliveredProductDoc.rows.first { it.cells[0].contains("Napkin") }
    assertTrue(deliveredCupRow.cells[3].contains("Deliv Sell: ৳1,100"))
    assertTrue(deliveredNapkinRow.cells[3].contains("Deliv Sell: ৳0"))

    val customerDoc = ReportDataBuilder.build(
      mode = ReportMode.CUSTOMER_WISE,
      selectedDateKey = "2026-12-27",
      startDateKey = "2026-12-27",
      endDateKey = "2026-12-27",
      filterQuery = "",
      allOrders = listOf(order),
      allProductions = emptyList(),
      allDeliveries = emptyList()
    )
    assertEquals(1, customerDoc.rows.size)
    assertTrue(customerDoc.rows[0].cells[1].contains("GIFT • Free"))
    assertTrue(customerDoc.rows[0].cells[1].contains("Free Gift (৳0)"))
  }

  @Test
  fun deliveryOnlySalesAndDue_ignoresUndeliveredOrdersAndCountsDeliveredDispatches() {
    val undeliveredOrder = CustomerOrder(
      id = "ord_only",
      dateKey = "2026-12-27",
      customerName = "Pending Client",
      totalAmount = 12_000.0,
      paidAmount = 2_000.0,
      status = OrderStatus.IN_PRODUCTION.name,
      paymentStatus = PaymentStatus.PARTIAL.name,
      lastPaidDate = "2026-12-27",
      lastPaymentMethod = "Cash"
    )

    val noDeliveryMetrics = DashboardCollectionCalculator.compute(
      allOrders = listOf(undeliveredOrder),
      selectedDateKey = "2026-12-27",
      todayDateKey = "2026-12-27",
      allDeliveries = emptyList()
    )
    assertEquals(0.0, noDeliveryMetrics.totalBilled, 0.001)
    assertEquals(0.0, noDeliveryMetrics.totalDue, 0.001)
    assertEquals(0, noDeliveryMetrics.dueDeliveriesCount)
    assertEquals(2_000.0, noDeliveryMetrics.totalCollected, 0.001)

    val deliveredDispatch = DeliveryRecord(
      id = "deliv_1",
      dateKey = "2026-12-27",
      orderId = "ord_only",
      customerName = "Pending Client",
      deliveryAmount = 7_500.0,
      paymentTerm = DeliveryPaymentTerm.PARTIAL.name,
      paidAmount = 4_500.0,
      dueAmount = 3_000.0,
      status = DeliveryStatus.DELIVERED.name
    )

    val withDeliveryMetrics = DashboardCollectionCalculator.compute(
      allOrders = listOf(undeliveredOrder),
      selectedDateKey = "2026-12-27",
      todayDateKey = "2026-12-27",
      allDeliveries = listOf(deliveredDispatch)
    )
    assertEquals(7_500.0, withDeliveryMetrics.totalBilled, 0.001)
    assertEquals(3_000.0, withDeliveryMetrics.totalDue, 0.001)
    assertEquals(1, withDeliveryMetrics.dueDeliveriesCount)

    val dashboardUi = DailyOpsDashboardUi(
      selectedDateKey = "2026-12-27",
      allOrders = listOf(undeliveredOrder),
      allDeliveries = listOf(deliveredDispatch),
      deliveries = listOf(deliveredDispatch)
    )
    val erp = ErpEnterpriseMetrics.fromDashboard(dashboardUi)
    assertEquals(7_500.0, erp.allDeliverySalesValue, 0.001)
    assertEquals(12_000.0, erp.allOrderValue, 0.001)
    assertEquals(3_000.0, erp.allDueValue, 0.001)
  }

  @Test
  fun extraProductionProducts_flowIntoDeliveryTotalCalculation() {
    val batch = ProductionBatch(
      id = "prod_extra",
      orderId = "ord_extra",
      productName = "Burger Box",
      targetQty = 100.0,
      producedQty = 100.0,
      unit = "pcs",
      orderTotalAmount = 2_000.0,
      orderPaidAmount = 500.0,
      items = listOf(
        ProductionLineItem(
          itemName = "Burger Box",
          targetQty = 100.0,
          producedQty = 100.0,
          unit = "pcs",
          unitPrice = 20.0
        )
      )
    )

    val dispatchWithExtra = listOf(
      DeliveryLineItem(itemName = "Burger Box", qty = 100.0, unit = "pcs", unitPrice = 20.0, gift = false),
      DeliveryLineItem(itemName = "Wooden Fork", qty = 50.0, unit = "pcs", unitPrice = 10.0, gift = false),
      DeliveryLineItem(itemName = "Tissue", qty = 20.0, unit = "pcs", unitPrice = 5.0, gift = true)
    )

    val breakdown = ProductionPriceCalculator.calculateDispatch(
      batch = batch,
      dispatchQty = 170.0,
      dispatchItems = dispatchWithExtra
    )
    // 100 * 20 (2000) + 50 * 10 (500) + 0 (gift) = 2500
    assertEquals(2_500.0, breakdown.producedValue, 0.001)
  }

  @Test
  fun backupSnapshotCodec_roundTripsCollectionsSettingsAndTimestamps() {
    val ts = Timestamp(1735300000L, 123456000)
    val snapshot = DailyOpsBackupSnapshot(
      userId = "user_abc",
      userEmail = "owner@eurobangla.com",
      createdAtIso = "2026-12-27T12:00:00Z",
      createdAtEpochMs = 1735300000000L,
      collections = mapOf(
        "orders" to listOf(
          BackupDocRecord(
            id = "ord_1",
            fields = mapOf(
              "customerName" to "Euro Cafe",
              "totalAmount" to 5500.0,
              "urgentDelivery" to true,
              "deliveryWithinDays" to 3L,
              "createdAt" to ts,
              "tags" to listOf("branded", "urgent")
            )
          )
        ),
        "rawMaterialEntries" to emptyList()
      ),
      profitSettings = BackupDocRecord(
        id = "profitConfig",
        fields = mapOf(
          "defaultSellProfitPercent" to 22.5,
          "updatedAt" to ts
        )
      )
    )

    val encoded = BackupSnapshotCodec.encode(snapshot)
    val decoded = BackupSnapshotCodec.decode(encoded)

    assertEquals("user_abc", decoded.userId)
    assertEquals("owner@eurobangla.com", decoded.userEmail)
    assertEquals(2, decoded.totalDocumentsCount)
    val ord = decoded.collections["orders"]?.first()
    assertNotNull(ord)
    assertEquals("Euro Cafe", ord?.fields?.get("customerName"))
    assertEquals(5500.0, ord?.fields?.get("totalAmount") as Double, 0.001)
    assertEquals(true, ord.fields["urgentDelivery"])
    assertEquals(3L, ord.fields["deliveryWithinDays"])
    assertEquals(ts, ord.fields["createdAt"])
    assertNotNull(decoded.profitSettings)
    assertEquals(22.5, decoded.profitSettings!!.fields["defaultSellProfitPercent"] as Double, 0.001)
    assertEquals(ts, decoded.profitSettings!!.fields["updatedAt"])
  }

  @Test
  fun dashboardOrderSummaryCalculator_computesTodayMonthDateToDateAndStartToTill() {
    val orders = listOf(
      CustomerOrder(
        id = "o_nov",
        dateKey = "2026-11-15",
        customerName = "Early Client",
        subtotalAmount = 1000.0,
        totalAmount = 1000.0,
        quantity = 100.0,
        status = OrderStatus.READY.name
      ),
      CustomerOrder(
        id = "o_dec_10",
        dateKey = "2026-12-10",
        customerName = "Mid Month Client",
        subtotalAmount = 2000.0,
        vatAmount = 300.0,
        totalAmount = 2300.0,
        quantity = 200.0,
        status = OrderStatus.IN_PRODUCTION.name
      ),
      CustomerOrder(
        id = "o_today",
        dateKey = "2026-12-28",
        customerName = "Today Client",
        subtotalAmount = 4000.0,
        totalAmount = 4000.0,
        quantity = 50.0,
        status = OrderStatus.PENDING.name
      ),
      CustomerOrder(
        id = "o_cancelled",
        dateKey = "2026-12-28",
        customerName = "Cancelled Client",
        subtotalAmount = 9000.0,
        totalAmount = 9000.0,
        quantity = 90.0,
        status = OrderStatus.CANCELLED.name
      )
    )

    val todaySum = DashboardOrderSummaryCalculator.compute(
      allOrders = orders,
      range = DashboardOrderRange.TODAY,
      todayDateKey = "2026-12-28"
    )
    assertEquals(1, todaySum.ordersCount)
    assertEquals(4000.0, todaySum.totalOrderAmount, 0.001)
    assertEquals(1, todaySum.pendingOrdersCount)
    assertEquals(1, todaySum.cancelledOrdersCount)

    val monthSum = DashboardOrderSummaryCalculator.compute(
      allOrders = orders,
      range = DashboardOrderRange.MONTH,
      todayDateKey = "2026-12-28"
    )
    assertEquals(2, monthSum.ordersCount)
    assertEquals(6300.0, monthSum.totalOrderAmount, 0.001)
    assertEquals(6000.0, monthSum.subtotalExclVatAmount, 0.001)
    assertEquals(250.0, monthSum.totalQuantity, 0.001)

    // Date to Date also normalizes swapped start/end inputs
    val customRangeSum = DashboardOrderSummaryCalculator.compute(
      allOrders = orders,
      range = DashboardOrderRange.DATE_TO_DATE,
      todayDateKey = "2026-12-28",
      customStartDateKey = "2026-12-15",
      customEndDateKey = "2026-11-01"
    )
    assertEquals(2, customRangeSum.ordersCount)
    assertEquals(3300.0, customRangeSum.totalOrderAmount, 0.001)
    assertEquals("2026-11-01 to 2026-12-15", customRangeSum.rangeLabel)

    val startToTillSum = DashboardOrderSummaryCalculator.compute(
      allOrders = orders,
      range = DashboardOrderRange.START_TO_TILL,
      todayDateKey = "2026-12-28"
    )
    assertEquals(3, startToTillSum.ordersCount)
    assertEquals(7300.0, startToTillSum.totalOrderAmount, 0.001)
    assertEquals(350.0, startToTillSum.totalQuantity, 0.001)
    assertEquals("2026-11-15 to 2026-12-28", startToTillSum.rangeLabel)
  }

  @Test
  fun qcLedgerCalculator_matchingRecordsForSummary_andDraftLinksPreserveOutEntryId() {
    val rec1 = QcRecord(
      id = "qc_1",
      dateKey = "2026-12-20",
      customerName = "Alpha Cafe",
      customerNameLower = "alpha cafe",
      itemName = "Paper Cup",
      itemNameLower = "paper cup",
      brandType = ItemCatalogUtils.BRANDED,
      qcPassedQty = 500.0,
      packedQty = 500.0,
      unit = "pcs"
    )
    val rec2 = QcRecord(
      id = "qc_2",
      dateKey = "2026-12-27",
      customerName = "alpha cafe",
      customerNameLower = "alpha cafe",
      itemName = "Paper Cup",
      itemNameLower = "paper cup",
      brandType = ItemCatalogUtils.BRANDED,
      qcPassedQty = 300.0,
      packedQty = 300.0,
      unit = "pcs"
    )
    val recNonBranded = QcRecord(
      id = "qc_3",
      dateKey = "2026-12-26",
      itemName = "Paper Cup",
      itemNameLower = "paper cup",
      brandType = ItemCatalogUtils.NON_BRANDED,
      qcPassedQty = 200.0,
      packedQty = 200.0,
      unit = "pcs"
    )
    val all = listOf(rec1, rec2, recNonBranded)
    val summaries = QcLedgerCalculator.buildItemSummaries(all)
    val brandedSummary = summaries.first { !it.isNonBranded }
    val matching = QcLedgerCalculator.matchingRecordsForSummary(brandedSummary, all)
    assertEquals(listOf("qc_2", "qc_1"), matching.map { it.id })

    val specs = draftLinksToSpecs(
      links = listOf(
        DraftMaterialLinkRow(
          linkId = 1L,
          materialName = "Paper Straw",
          materialUnit = "pcs",
          materialNature = RawMaterialNature.COUNTABLE,
          qtyPerPieceText = "2",
          inputUnit = "pcs",
          outEntryId = "out_existing_99"
        )
      ),
      baseQty = 400.0,
      expectedNature = RawMaterialNature.COUNTABLE
    )
    assertEquals(1, specs.size)
    assertEquals("out_existing_99", specs.first().outEntryId)
    assertEquals(800.0, specs.first().deductedQty, 0.001)
  }

  @Test
  fun chequeDetails_propagateToBankMobileStatementAndDashboardCollections() {
    assertTrue(PaymentChannels.isChequeMethod("Cheque"))
    assertTrue(PaymentChannels.isChequeMethod("Bank Cheque"))
    assertFalse(PaymentChannels.isChequeMethod("bKash"))
    assertEquals(
      "Cheque #CHQ-771 • Advance payment",
      PaymentChannels.formatChequeReference("CHQ-771", "Advance payment")
    )
    assertEquals(
      "Cheque #CHQ-771 • Advance payment",
      PaymentChannels.formatChequeReference("CHQ-771", "Cheque #CHQ-771 • Advance payment")
    )

    val chequeOrder = CustomerOrder(
      id = "ord_chq_1",
      dateKey = "2026-12-28",
      customerName = "Bengal Foods",
      itemName = "Carton Box",
      totalAmount = 10_000.0,
      paidAmount = 4_000.0,
      status = OrderStatus.IN_PRODUCTION.name,
      paymentStatus = PaymentStatus.PARTIAL.name,
      lastPaidDate = "2026-12-28",
      lastPaymentMethod = "Cheque",
      lastCollectedBy = "Accounts",
      lastChequeNumber = "CHQ-1001",
      lastChequePersonName = "Rafiqul Islam",
      paymentHistory = listOf(
        PaymentEntry(
          amount = 4_000.0,
          paidDate = "2026-12-28",
          paymentMethod = "Cheque",
          collectedBy = "Accounts",
          referenceNote = "Advance",
          chequeNumber = "CHQ-1001",
          chequePersonName = "Rafiqul Islam"
        )
      )
    )

    val chequeDeliv = DeliveryRecord(
      id = "del_chq_1",
      dateKey = "2026-12-28",
      orderId = "",
      customerName = "Dhaka Sweets",
      itemsSummary = "500 pcs Cup",
      deliveryAmount = 6_000.0,
      paymentTerm = DeliveryPaymentTerm.PAID.name,
      paidAmount = 6_000.0,
      dueAmount = 0.0,
      lastPaidDate = "2026-12-28",
      lastPaymentMethod = "Cheque",
      lastCollectedBy = "Kamal",
      lastChequeNumber = "CHQ-2002",
      lastChequePersonName = "Jamal Uddin",
      paymentHistory = listOf(
        PaymentEntry(
          amount = 6_000.0,
          paidDate = "2026-12-28",
          paymentMethod = "Cheque",
          collectedBy = "Kamal",
          referenceNote = "Paid at dispatch",
          chequeNumber = "CHQ-2002",
          chequePersonName = "Jamal Uddin"
        )
      ),
      status = DeliveryStatus.DELIVERED.name
    )

    val chequeExpense = DailyExpense(
      id = "exp_chq_1",
      dateKey = "2026-12-28",
      category = ExpenseCategory.RAW_MATERIAL.label,
      title = "Duplex Board Bill",
      amount = 3_500.0,
      paymentMethod = "Cheque",
      chequeNumber = "CHQ-9009",
      chequePersonName = "Sajib Mia",
      notes = "Paper supplier"
    )

    val stmt = BankMobileStatementCalculator.compute(
      allOrders = listOf(chequeOrder),
      allDeliveries = listOf(chequeDeliv),
      allExpenses = listOf(chequeExpense),
      selectedDateKey = "2026-12-28",
      showAllDates = true
    )

    assertEquals(3, stmt.totalTxCount)
    assertEquals(10_000.0, stmt.totalBankCredit, 0.001)
    assertEquals(3_500.0, stmt.totalBankDebit, 0.001)
    assertEquals(6_500.0, stmt.combinedNet, 0.001)

    val ordEntry = stmt.entriesNewestFirst.first { it.sourceId == "ord_chq_1" }
    assertEquals(BankMobileChannelType.BANK, ordEntry.channelType)
    assertEquals(StatementDirection.CREDIT, ordEntry.direction)
    assertEquals("CHQ-1001", ordEntry.chequeNumber)
    assertEquals("Rafiqul Islam", ordEntry.chequePersonName)
    assertEquals("Cheque #CHQ-1001 • Advance", ordEntry.referenceNote)

    val delEntry = stmt.entriesNewestFirst.first { it.sourceId == "del_chq_1" }
    assertEquals(StatementDirection.CREDIT, delEntry.direction)
    assertEquals("CHQ-2002", delEntry.chequeNumber)
    assertEquals("Jamal Uddin", delEntry.chequePersonName)
    assertTrue(delEntry.referenceNote.contains("Cheque #CHQ-2002"))

    val expEntry = stmt.entriesNewestFirst.first { it.sourceId == "exp_chq_1" }
    assertEquals(BankMobileChannelType.BANK, expEntry.channelType)
    assertEquals(StatementDirection.DEBIT, expEntry.direction)
    assertEquals("CHQ-9009", expEntry.chequeNumber)
    assertEquals("Sajib Mia", expEntry.chequePersonName)
    assertEquals("Cheque #CHQ-9009 • Paper supplier", expEntry.referenceNote)

    val collections = DashboardCollectionCalculator.compute(
      allOrders = listOf(chequeOrder),
      selectedDateKey = "2026-12-28",
      todayDateKey = "2026-12-28",
      allDeliveries = listOf(chequeDeliv)
    )
    assertEquals(2, collections.recentCollections.size)
    val recentOrd = collections.recentCollections.first { it.customerName == "Bengal Foods" }
    assertEquals("CHQ-1001", recentOrd.chequeNumber)
    assertEquals("Rafiqul Islam", recentOrd.chequePersonName)
    val recentDel = collections.recentCollections.first { it.customerName == "Dhaka Sweets" }
    assertEquals("CHQ-2002", recentDel.chequeNumber)
    assertEquals("Jamal Uddin", recentDel.chequePersonName)
  }

  @Test
  fun backdatedEntry_crossDateOrderAndDelivery_reportsAndDashboardMatchByDeliveryDate() {
    val backdatedOrder = CustomerOrder(
      id = "ord_back_1",
      dateKey = "2025-01-10",
      customerName = "Historic Packaging",
      subtotalAmount = 10_000.0,
      totalAmount = 10_000.0,
      totalCostAmount = 6_000.0,
      paidAmount = 5_000.0,
      status = OrderStatus.READY.name,
      paymentStatus = PaymentStatus.PARTIAL.name,
      lastPaidDate = "2025-01-15",
      paymentHistory = listOf(
        PaymentEntry(amount = 2_000.0, paidDate = "2025-01-10", paymentMethod = "Cash", collectedBy = "Owner"),
        PaymentEntry(amount = 3_000.0, paidDate = "2025-01-15", paymentMethod = "Bank", collectedBy = "Accounts")
      ),
      items = listOf(
        OrderLineItem(
          itemName = "Master Carton",
          quantity = 100.0,
          unit = "pcs",
          unitPrice = 100.0,
          lineTotal = 10_000.0,
          costPrice = 60.0
        )
      )
    )
    val laterDelivery = DeliveryRecord(
      id = "del_back_1",
      dateKey = "2025-01-15",
      orderId = "ord_back_1",
      customerName = "Historic Packaging",
      deliveryAmount = 10_000.0,
      deliveryFee = 200.0,
      courierChargePayer = CourierChargePayer.COMPANY.name,
      paymentTerm = DeliveryPaymentTerm.PARTIAL.name,
      paidAmount = 5_000.0,
      dueAmount = 5_000.0,
      items = listOf(
        DeliveryLineItem(itemName = "Master Carton", qty = 100.0, unit = "pcs", unitPrice = 100.0)
      ),
      status = DeliveryStatus.DELIVERED.name
    )
    val unlinkedPastDelivWithLaterPay = DeliveryRecord(
      id = "del_unlinked_back",
      dateKey = "2025-01-08",
      orderId = "",
      customerName = "Cash Counter Walkin",
      deliveryAmount = 1_500.0,
      paymentTerm = DeliveryPaymentTerm.PAID.name,
      paidAmount = 1_500.0,
      dueAmount = 0.0,
      lastPaidDate = "2025-01-15",
      lastPaymentMethod = "Cash",
      paymentHistory = listOf(
        PaymentEntry(amount = 1_500.0, paidDate = "2025-01-15", paymentMethod = "Cash", collectedBy = "Owner")
      ),
      status = DeliveryStatus.DELIVERED.name
    )
    val expOnDelivDay = DailyExpense(
      id = "exp_back_15",
      dateKey = "2025-01-15",
      category = ExpenseCategory.TRANSPORT.label,
      title = "Truck Rent",
      amount = 300.0
    )

    // Check 2025-01-10 (Order date, before delivery): revenue & profit must be 0, collected = 2000
    val orderDayDailyReport = ReportDataBuilder.build(
      mode = ReportMode.DAILY_WISE,
      selectedDateKey = "2025-01-10",
      startDateKey = "2025-01-10",
      endDateKey = "2025-01-10",
      filterQuery = "",
      allOrders = listOf(backdatedOrder),
      allProductions = emptyList(),
      allDeliveries = listOf(laterDelivery, unlinkedPastDelivWithLaterPay),
      allExpenses = listOf(expOnDelivDay)
    )
    assertEquals("৳0", orderDayDailyReport.kpis.first { it.label == "Deliv Sell" }.value)
    assertEquals("৳0", orderDayDailyReport.kpis.first { it.label == "Gross Profit" }.value)
    assertEquals("৳2,000", orderDayDailyReport.kpis.first { it.label == "Collected (2025-01-10)" }.value)

    // Check 2025-01-15 (Delivery + collection date): matches DashboardProfitCalculator & includes unlinked collection
    val delivDayDailyReport = ReportDataBuilder.build(
      mode = ReportMode.DAILY_WISE,
      selectedDateKey = "2025-01-15",
      startDateKey = "2025-01-15",
      endDateKey = "2025-01-15",
      filterQuery = "",
      allOrders = listOf(backdatedOrder),
      allProductions = emptyList(),
      allDeliveries = listOf(laterDelivery, unlinkedPastDelivWithLaterPay),
      allExpenses = listOf(expOnDelivDay)
    )
    assertEquals("৳10,000", delivDayDailyReport.kpis.first { it.label == "Deliv Sell" }.value)
    assertEquals("৳6,000", delivDayDailyReport.kpis.first { it.label == "Item Cost" }.value)
    assertEquals("৳4,000", delivDayDailyReport.kpis.first { it.label == "Gross Profit" }.value)
    assertEquals("৳3,500", delivDayDailyReport.kpis.first { it.label == "Net Profit" }.value)
    assertEquals("৳4,500", delivDayDailyReport.kpis.first { it.label == "Collected (2025-01-15)" }.value)

    val dashProfitOnDelivDay = DashboardProfitCalculator.compute(
      allOrders = listOf(backdatedOrder),
      allDeliveries = listOf(laterDelivery),
      allExpenses = listOf(expOnDelivDay),
      selectedDateKey = "2025-01-15",
      todayDateKey = "2025-01-15"
    )
    assertEquals(10_000.0, dashProfitOnDelivDay.selectedDate.revenueExclTax, 0.001)
    assertEquals(6_000.0, dashProfitOnDelivDay.selectedDate.itemCost, 0.001)
    assertEquals(3_500.0, dashProfitOnDelivDay.selectedDate.netProfit, 0.001)

    // Date-wise report spanning 2025-01-01 to 2025-01-20: row 2025-01-10 has profit 0, row 2025-01-15 has Net Profit 3500
    val dateWise = ReportDataBuilder.build(
      mode = ReportMode.DATE_WISE,
      selectedDateKey = "2025-01-15",
      startDateKey = "2025-01-01",
      endDateKey = "2025-01-20",
      filterQuery = "",
      allOrders = listOf(backdatedOrder),
      allProductions = emptyList(),
      allDeliveries = listOf(laterDelivery, unlinkedPastDelivWithLaterPay),
      allExpenses = listOf(expOnDelivDay)
    )
    val rowJan10 = dateWise.rows.first { it.cells[0] == "2025-01-10" }
    assertFalse(rowJan10.cells[2].contains("Net Profit"))
    val rowJan15 = dateWise.rows.first { it.cells[0] == "2025-01-15" }
    assertTrue(rowJan15.cells[2].contains("Net Profit ৳3,500"))
    assertEquals("৳3,500", dateWise.kpis.first { it.label == "Net Profit" }.value)
    assertEquals("৳6,500", dateWise.kpis.first { it.label == "Collected" }.value)
  }

  @Test
  fun backdatedOutOfOrderEntries_bankMobileAndStockLedgersComputeChronologicalBalancesCorrectly() {
    // Entries inserted in newest-first/mixed order with backdated historical dates
    val laterOrder = CustomerOrder(
      id = "o_mar",
      dateKey = "2025-03-05",
      customerName = "March Buyer",
      totalAmount = 5_000.0,
      paidAmount = 5_000.0,
      paymentStatus = PaymentStatus.PAID.name,
      lastPaidDate = "2025-03-05",
      lastPaymentMethod = "Bank"
    )
    val backdatedOrder = CustomerOrder(
      id = "o_jan",
      dateKey = "2025-01-10",
      customerName = "Jan Buyer",
      totalAmount = 10_000.0,
      paidAmount = 10_000.0,
      paymentStatus = PaymentStatus.PAID.name,
      lastPaidDate = "2025-01-10",
      lastPaymentMethod = "bKash"
    )
    val backdatedExpense = DailyExpense(
      id = "e_feb",
      dateKey = "2025-02-01",
      category = ExpenseCategory.TRANSPORT.label,
      title = "Courier Deposit",
      amount = 2_000.0,
      paymentMethod = "Bank"
    )

    val stmt = BankMobileStatementCalculator.compute(
      allOrders = listOf(laterOrder, backdatedOrder),
      allDeliveries = emptyList(),
      allExpenses = listOf(backdatedExpense),
      selectedDateKey = "2025-02-01",
      showAllDates = true
    )
    assertEquals(10_000.0, stmt.totalMobileCredit, 0.001)
    assertEquals(5_000.0, stmt.totalBankCredit, 0.001)
    assertEquals(2_000.0, stmt.totalBankDebit, 0.001)
    assertEquals(13_000.0, stmt.combinedNet, 0.001)
    // Chronological order: 2025-01-10 -> 2025-02-01 -> 2025-03-05 (newestFirst first entry is 2025-03-05)
    assertEquals("2025-03-05", stmt.entriesNewestFirst.first().dateKey)
    assertEquals(13_000.0, stmt.entriesNewestFirst.first().runningBalance, 0.001)
    assertEquals("2025-01-10", stmt.entriesNewestFirst.last().dateKey)
    assertEquals(10_000.0, stmt.entriesNewestFirst.last().runningBalance, 0.001)

    // Backdated raw material + daily production + QC balances entered out of order
    val rawOutToday = RawMaterialEntry(
      id = "rm_out",
      dateKey = "2026-12-20",
      entryType = RawMaterialEntryType.OUT.name,
      materialName = "Duplex Board",
      materialCategory = "Paper & Board",
      materialNature = RawMaterialNature.COUNTABLE.name,
      quantity = 40.0,
      unit = "kg"
    )
    val rawInBackdated = RawMaterialEntry(
      id = "rm_in",
      dateKey = "2024-11-15",
      entryType = RawMaterialEntryType.IN.name,
      materialName = "Duplex Board",
      materialCategory = "Paper & Board",
      materialNature = RawMaterialNature.COUNTABLE.name,
      quantity = 150.0,
      unit = "kg",
      totalCost = 15_000.0
    )
    val rawLedger = RawMaterialLedgerCalculator.compute(
      periodEntries = listOf(rawInBackdated),
      allEntries = listOf(rawOutToday, rawInBackdated)
    )
    assertEquals(110.0, rawLedger.balances.first().balanceQty, 0.001)

    val qcOld = QcRecord(
      id = "qc_1",
      dateKey = "2024-11-15",
      customerName = "Historic Packaging",
      itemName = "Master Carton",
      brandType = ItemCatalogUtils.BRANDED,
      qcPassedQty = 200.0,
      packedQty = 180.0,
      rejectedQty = 20.0,
      dispatchedQty = 50.0,
      unit = "pcs"
    )
    val qcLedger = QcLedgerCalculator.compute(periodRecords = listOf(qcOld), allRecords = listOf(qcOld))
    assertEquals(130.0, qcLedger.allTimeReadyAvailableQty, 0.001)

    val dpOld = DailyProductionLog(
      id = "dp_back",
      dateKey = "2024-11-15",
      customerName = "",
      itemName = "Kraft Bag",
      brandType = ItemCatalogUtils.NON_BRANDED,
      producedQty = 300.0,
      usedQty = 120.0,
      unit = "pcs"
    )
    val pools = DailyProductionPoolCalculator.buildPools(listOf(dpOld))
    assertEquals(180.0, pools.first().totalAvailableQty, 0.001)
  }

  @Test
  fun dailyReport_showAllDates_aggregatesAllDatesAndTotals() {
    val orderJan10 = CustomerOrder(
      id = "ord_all_1",
      dateKey = "2025-01-10",
      customerName = "Alpha Mart",
      itemName = "Carton Box",
      quantity = 100.0,
      unit = "pcs",
      unitPrice = 50.0,
      subtotalAmount = 5_000.0,
      totalAmount = 5_000.0,
      totalCostAmount = 3_000.0,
      paymentStatus = PaymentStatus.PAID.name,
      paidAmount = 5_000.0,
      lastPaidDate = "2025-01-10",
      items = listOf(
        OrderLineItem(
          itemName = "Carton Box",
          quantity = 100.0,
          unit = "pcs",
          unitPrice = 50.0,
          lineTotal = 5_000.0,
          costPrice = 30.0
        )
      )
    )
    val orderJan15 = CustomerOrder(
      id = "ord_all_2",
      dateKey = "2025-01-15",
      customerName = "Beta Foods",
      itemName = "Paper Bag",
      quantity = 200.0,
      unit = "pcs",
      unitPrice = 20.0,
      subtotalAmount = 4_000.0,
      totalAmount = 4_000.0,
      totalCostAmount = 2_400.0,
      paymentStatus = PaymentStatus.PARTIAL.name,
      paidAmount = 1_500.0,
      lastPaidDate = "2025-01-15",
      items = listOf(
        OrderLineItem(
          itemName = "Paper Bag",
          quantity = 200.0,
          unit = "pcs",
          unitPrice = 20.0,
          lineTotal = 4_000.0,
          costPrice = 12.0
        )
      )
    )
    val delivJan10 = DeliveryRecord(
      id = "deliv_all_1",
      dateKey = "2025-01-10",
      orderId = "ord_all_1",
      customerName = "Alpha Mart",
      deliveryAmount = 5_000.0,
      deliveryFee = 200.0,
      courierChargePayer = CourierChargePayer.COMPANY.name,
      paymentTerm = DeliveryPaymentTerm.PAID.name,
      paidAmount = 5_000.0,
      dueAmount = 0.0,
      items = listOf(DeliveryLineItem(itemName = "Carton Box", qty = 100.0, unit = "pcs", unitPrice = 50.0)),
      status = DeliveryStatus.DELIVERED.name
    )
    val delivJan15 = DeliveryRecord(
      id = "deliv_all_2",
      dateKey = "2025-01-15",
      orderId = "ord_all_2",
      customerName = "Beta Foods",
      deliveryAmount = 4_000.0,
      deliveryFee = 100.0,
      courierChargePayer = CourierChargePayer.COMPANY.name,
      paymentTerm = DeliveryPaymentTerm.PARTIAL.name,
      paidAmount = 1_500.0,
      dueAmount = 2_500.0,
      items = listOf(DeliveryLineItem(itemName = "Paper Bag", qty = 200.0, unit = "pcs", unitPrice = 20.0)),
      status = DeliveryStatus.DELIVERED.name
    )
    val prodJan10 = ProductionBatch(
      id = "prod_all_1",
      dateKey = "2025-01-10",
      orderId = "ord_all_1",
      customerName = "Alpha Mart",
      productName = "Carton Box",
      targetQty = 100.0,
      producedQty = 100.0
    )
    val prodJan15 = ProductionBatch(
      id = "prod_all_2",
      dateKey = "2025-01-15",
      orderId = "ord_all_2",
      customerName = "Beta Foods",
      productName = "Paper Bag",
      targetQty = 200.0,
      producedQty = 200.0
    )
    val expJan10 = DailyExpense(
      id = "exp_all_1",
      dateKey = "2025-01-10",
      title = "Glue",
      category = ExpenseCategory.OTHER.label,
      amount = 400.0
    )
    val expJan15 = DailyExpense(
      id = "exp_all_2",
      dateKey = "2025-01-15",
      title = "Diesel",
      category = ExpenseCategory.TRANSPORT.label,
      amount = 600.0
    )

    val allDatesDoc = ReportDataBuilder.build(
      mode = ReportMode.DAILY_WISE,
      selectedDateKey = "2025-01-15",
      showAllDates = true,
      startDateKey = "2025-01-10",
      endDateKey = "2025-01-15",
      filterQuery = "",
      allOrders = listOf(orderJan10, orderJan15),
      allProductions = listOf(prodJan10, prodJan15),
      allDeliveries = listOf(delivJan10, delivJan15),
      allExpenses = listOf(expJan10, expJan15)
    )

    assertEquals("All-Dates Operations Report", allDatesDoc.title)
    assertEquals("All Dates (Complete Ledger)", allDatesDoc.scopeLabel)
    assertTrue(allDatesDoc.fileBaseName.startsWith("DailyOps_AllDates_"))
    assertEquals(2, allDatesDoc.rows.size)
    assertEquals("2", allDatesDoc.kpis.first { it.label == "Orders" }.value)
    assertEquals("৳9,000", allDatesDoc.kpis.first { it.label == "Deliv Sell" }.value)
    assertEquals("৳3,600", allDatesDoc.kpis.first { it.label == "Gross Profit" }.value)
    assertEquals("৳1,000", allDatesDoc.kpis.first { it.label == "Total Exp" }.value)
    // Net profit = 3600 gross - 300 own courier - 1000 expenses = 2300
    assertEquals("৳2,300", allDatesDoc.kpis.first { it.label == "Net Profit" }.value)
    assertEquals("৳6,500", allDatesDoc.kpis.first { it.label == "Collected (All Dates)" }.value)
    assertEquals("300", allDatesDoc.kpis.first { it.label == "Total Prod" }.value)
  }

  @Test
  fun dec2026ProductionSync_resolvesMixedRecipes_preventsDailyProdDoubleDeduction_andStopsAtJan2027() {
    assertTrue(Dec2026ProductionRawMaterialSync.isDecember2026DateKey("2026-12-01"))
    assertTrue(Dec2026ProductionRawMaterialSync.isDecember2026DateKey("2026-12-31"))
    assertFalse(Dec2026ProductionRawMaterialSync.isDecember2026DateKey("2026-11-30"))
    assertFalse(Dec2026ProductionRawMaterialSync.isDecember2026DateKey("2027-01-01"))
    assertFalse(Dec2026ProductionRawMaterialSync.isDecember2026DateKey("2027-02-15"))

    val sugarSpec = RawMaterialLinkSpec(
      materialName = "White Sugar",
      materialUnit = "kg",
      materialNature = RawMaterialNature.UNCOUNTABLE.name,
      qtyPerPiece = 10.0,
      inputUnit = "g"
    )
    val cupSpec = RawMaterialLinkSpec(
      materialName = "Paper Cup",
      materialUnit = "pcs",
      materialNature = RawMaterialNature.COUNTABLE.name,
      qtyPerPiece = 1.0,
      inputUnit = "pcs"
    )

    val decOrder = CustomerOrder(
      id = "ord_dec_1",
      dateKey = "2026-12-12",
      customerName = "Cafe Aroma",
      status = OrderStatus.IN_PRODUCTION.name,
      items = listOf(
        OrderLineItem(
          itemName = "3in1 Coffee",
          quantity = 1000.0,
          unit = "pcs",
          unitPrice = 25.0,
          lineTotal = 25_000.0,
          rawMaterialLinks = listOf(sugarSpec, cupSpec)
        )
      )
    )

    // Batch with 500 produced: 200 applied from Daily Production + 300 produced manually
    val decBatch = ProductionBatch(
      id = "batch_dec_1",
      orderId = "ord_dec_1",
      dateKey = "2026-12-15",
      customerName = "Cafe Aroma",
      productName = "3in1 Coffee",
      targetQty = 1000.0,
      producedQty = 500.0,
      unit = "pcs",
      items = listOf(
        ProductionLineItem(
          itemName = "3in1 Coffee",
          targetQty = 1000.0,
          producedQty = 500.0,
          unit = "pcs"
        )
      ),
      productionRuns = listOf(
        ProductionRunEntry(
          runDate = "2026-12-15",
          itemName = "3in1 Coffee",
          qty = 200.0,
          unit = "pcs",
          notes = "Applied from Daily Production pool"
        ),
        ProductionRunEntry(
          runDate = "2026-12-18",
          itemName = "3in1 Coffee",
          qty = 300.0,
          unit = "pcs",
          notes = "Manual shift"
        )
      )
    )

    val deductions = Dec2026ProductionRawMaterialSync.computeBatchDeductions(
      batch = decBatch,
      linkedOrder = decOrder
    )
    assertEquals(2, deductions.size)
    val sugarDed = deductions.first { it.materialName == "White Sugar" }
    val cupDed = deductions.first { it.materialName == "Paper Cup" }
    // UNCOUNTABLE skips the 200 already deducted via Daily Production: 300 * 10g = 3.0 kg
    assertEquals(3.0, sugarDed.deductedQty, 0.0001)
    assertEquals("2026-12-18", sugarDed.dateKey)
    assertTrue(sugarDed.docId.startsWith("auto_dec26_batch_dec_1_"))
    // COUNTABLE applies to full 500 produced: 500 * 1 pcs = 500.0 pcs
    assertEquals(500.0, cupDed.deductedQty, 0.0001)

    // Same batch in Jan 2027 must stay manual (zero auto deductions)
    val jan2027Batch = decBatch.copy(
      id = "batch_jan_2027",
      dateKey = "2027-01-01"
    )
    val janDeductions = Dec2026ProductionRawMaterialSync.computeBatchDeductions(
      batch = jan2027Batch,
      linkedOrder = decOrder
    )
    assertTrue(janDeductions.isEmpty())

    // Cancelled order in Dec 2026 must also produce zero auto deductions
    val cancelledOrder = decOrder.copy(status = OrderStatus.CANCELLED.name)
    assertTrue(
      Dec2026ProductionRawMaterialSync.computeBatchDeductions(
        batch = decBatch,
        linkedOrder = cancelledOrder
      ).isEmpty()
    )
  }

  @Test
  fun dec2026ProductionSync_buildOverview_andMixedDraftLinksToSpecs() {
    val mixedSpecs = draftLinksToSpecs(
      links = listOf(
        DraftMaterialLinkRow(
          linkId = 1L,
          materialName = "Coffee Powder",
          materialUnit = "kg",
          materialNature = RawMaterialNature.UNCOUNTABLE,
          qtyPerPieceText = "2.5",
          inputUnit = "g"
        ),
        DraftMaterialLinkRow(
          linkId = 2L,
          materialName = "Wooden Stirrer",
          materialUnit = "pcs",
          materialNature = RawMaterialNature.COUNTABLE,
          qtyPerPieceText = "1",
          inputUnit = "pcs"
        )
      ),
      baseQty = 400.0,
      expectedNature = null
    )
    assertEquals(2, mixedSpecs.size)
    assertEquals(RawMaterialNature.UNCOUNTABLE, mixedSpecs[0].nature)
    assertEquals(1.0, mixedSpecs[0].deductedQty, 0.0001) // 400 * 2.5g = 1.0kg
    assertEquals(RawMaterialNature.COUNTABLE, mixedSpecs[1].nature)
    assertEquals(400.0, mixedSpecs[1].deductedQty, 0.0001)

    val savedCatalog = listOf(
      SavedItem(
        id = "item_latte",
        name = "Latte Sachet",
        unit = "pcs",
        rawMaterialLinks = mixedSpecs
      )
    )
    val orderSynced = CustomerOrder(
      id = "ord_d1",
      dateKey = "2026-12-05",
      customerName = "Metro Bean",
      status = OrderStatus.IN_PRODUCTION.name,
      items = listOf(OrderLineItem(itemName = "Latte Sachet", quantity = 400.0, unit = "pcs"))
    )
    val orderMissing = CustomerOrder(
      id = "ord_d2",
      dateKey = "2026-12-06",
      customerName = "Metro Bean",
      status = OrderStatus.IN_PRODUCTION.name,
      items = listOf(OrderLineItem(itemName = "Promo Box", quantity = 100.0, unit = "pcs"))
    )
    val janOrderIgnored = CustomerOrder(
      id = "ord_jan27",
      dateKey = "2027-01-02",
      customerName = "Metro Bean",
      status = OrderStatus.IN_PRODUCTION.name,
      items = listOf(OrderLineItem(itemName = "Promo Box", quantity = 999.0, unit = "pcs"))
    )
    val batchSynced = ProductionBatch(
      id = "prod_d1",
      orderId = "ord_d1",
      dateKey = "2026-12-05",
      productName = "Latte Sachet",
      targetQty = 400.0,
      producedQty = 400.0,
      unit = "pcs"
    )
    val batchMissing = ProductionBatch(
      id = "prod_d2",
      orderId = "ord_d2",
      dateKey = "2026-12-06",
      productName = "Promo Box",
      targetQty = 100.0,
      producedQty = 50.0,
      unit = "pcs"
    )
    val janBatchIgnored = ProductionBatch(
      id = "prod_jan27",
      orderId = "ord_jan27",
      dateKey = "2027-01-02",
      productName = "Promo Box",
      targetQty = 999.0,
      producedQty = 500.0,
      unit = "pcs"
    )

    val expectedDeductions = Dec2026ProductionRawMaterialSync.computeBatchDeductions(
      batch = batchSynced,
      linkedOrder = orderSynced,
      savedItemsByLower = mapOf("latte sachet" to savedCatalog.first())
    )
    val existingAutoOutEntries = expectedDeductions.map { ded ->
      RawMaterialEntry(
        id = ded.docId,
        dateKey = ded.dateKey,
        entryType = RawMaterialEntryType.OUT.name,
        materialName = ded.materialName,
        materialNature = ded.materialNature.name,
        quantity = ded.deductedQty,
        unit = ded.materialUnit,
        sourceType = RawMaterialSourceType.DAILY_PRODUCTION.name,
        referenceNo = Dec2026ProductionRawMaterialSync.AUTO_DEC26_REF
      )
    }

    val overview = Dec2026ProductionRawMaterialSync.buildOverview(
      orders = listOf(orderSynced, orderMissing, janOrderIgnored),
      productions = listOf(batchSynced, batchMissing, janBatchIgnored),
      savedItems = savedCatalog,
      dailyProductions = emptyList(),
      qcRecords = emptyList(),
      rawMaterialEntries = existingAutoOutEntries
    )

    assertEquals(2, overview.dec26OrdersCount)
    assertEquals(2, overview.dec26BatchesCount)
    assertEquals(2, overview.producedBatchesCount)
    assertEquals(1, overview.syncedBatchesCount)
    assertEquals(0, overview.pendingSyncBatchesCount)
    assertEquals(1, overview.missingRecipeBatchesCount)
    val missingItem = overview.itemStatuses.first { it.itemName == "Promo Box" }
    assertTrue(missingItem.needsRecipe)
    assertEquals(100.0, missingItem.totalOrderedQty, 0.001)
    assertEquals(50.0, missingItem.totalProducedQty, 0.001)
  }

  @Test
  fun productionQcSyncHelper_buildsDeterministicIdsAndExtractsLineIndexAndAggregatesQcQty() {
    val batchId = "batch-2026/01"
    val docId0 = ProductionQcSyncHelper.buildDeterministicQcDocId(batchId, 0)
    val docId1 = ProductionQcSyncHelper.buildDeterministicQcDocId(batchId, 1)
    assertEquals("prodqc_batch-202601_0", docId0)
    assertEquals("prodqc_batch-202601_1", docId1)
    assertTrue(ProductionQcSyncHelper.isLinkedToBatch(QcRecord(id = docId0), batchId))
    assertFalse(ProductionQcSyncHelper.isLinkedToBatch(QcRecord(id = "qc_manual_1"), batchId))
    assertEquals(0, ProductionQcSyncHelper.extractLineIndex(docId0, batchId))
    assertEquals(1, ProductionQcSyncHelper.extractLineIndex(docId1, batchId))

    // QC quantity can equal, be less than, or exceed produced quantity
    val qcRecords = listOf(
      QcRecord(id = docId0, itemName = "Box A", qcPassedQty = 120.0), // > produced (100)
      QcRecord(id = docId1, itemName = "Cup B", qcPassedQty = 80.0),  // < produced (100)
      QcRecord(id = "qc_manual_9", itemName = "Other", qcPassedQty = 50.0)
    )
    val qtyMap = ProductionQcSyncHelper.buildQcQtyByBatchId(qcRecords)
    assertEquals(200.0, qtyMap["batch-202601"] ?: 0.0, 0.001)
    assertNull(qtyMap["qc_manual_9"])
  }

  @Test
  fun productionQcSyncHelper_buildsCombinedCustomerDirectoryAndFiltersByFirstLetter() {
    val combined = ProductionQcSyncHelper.buildCombinedCustomerProfiles(
      savedCustomers = listOf(
        CustomerProfile(id = "c1", name = "Rahim Traders", phone = "01711111111")
      ),
      allOrders = listOf(
        CustomerOrder(customerName = "Rana Enterprise", customerPhone = "01822222222"),
        CustomerOrder(customerName = "rahim traders", customerPhone = "01711111111")
      ),
      allProductions = listOf(
        ProductionBatch(customerName = "Karim Dairy", customerPhone = "01933333333")
      ),
      allDailyProductions = listOf(
        DailyProductionLog(customerName = "Rashed Foods"),
        DailyProductionLog(customerName = "Non Branded")
      )
    )

    val names = combined.map { it.name }
    assertTrue(names.contains("Rahim Traders"))
    assertTrue(names.contains("Rana Enterprise"))
    assertTrue(names.contains("Karim Dairy"))
    assertTrue(names.contains("Rashed Foods"))
    assertFalse(names.any { it.equals("Non Branded", ignoreCase = true) })
    assertEquals(4, names.size)

    val startsWithR = ProductionQcSyncHelper.filterCustomersByFirstLetterOrPrefix(combined, "r")
    assertEquals(listOf("Rahim Traders", "Rana Enterprise", "Rashed Foods"), startsWithR.map { it.name })

    val startsWithRa = ProductionQcSyncHelper.filterCustomersByFirstLetterOrPrefix(combined, "Ra")
    assertEquals(listOf("Rahim Traders", "Rana Enterprise", "Rashed Foods"), startsWithRa.map { it.name })

    val startsWithK = ProductionQcSyncHelper.filterCustomersByFirstLetterOrPrefix(combined, "k")
    assertEquals(listOf("Karim Dairy"), startsWithK.map { it.name })
  }

  @Test
  fun dec2026ProductionRawMaterialSync_skipsCountableHandledByInlineQcToPreventDoubleDeduction() {
    val coffeeSpec = RawMaterialLinkSpec(
      materialName = "Coffee Powder",
      materialUnit = "kg",
      materialNature = RawMaterialNature.UNCOUNTABLE.name,
      qtyPerPiece = 0.0025,
      deductedQty = 1.0
    )
    val strawSpec = RawMaterialLinkSpec(
      materialName = "Straw",
      materialUnit = "pcs",
      materialNature = RawMaterialNature.COUNTABLE.name,
      qtyPerPiece = 1.0,
      deductedQty = 400.0
    )
    val batch = ProductionBatch(
      id = "prod_dec_qc",
      dateKey = "2026-12-10",
      productName = "Cold Coffee Box",
      targetQty = 400.0,
      producedQty = 400.0,
      unit = "pcs",
      rawMaterialLinks = listOf(coffeeSpec, strawSpec)
    )

    val deductionsWithoutQc = Dec2026ProductionRawMaterialSync.computeBatchDeductions(
      batch = batch,
      linkedOrder = null,
      savedItemsByLower = emptyMap()
    )
    assertEquals(2, deductionsWithoutQc.size)

    val deductionsWithInlineQc = Dec2026ProductionRawMaterialSync.computeBatchDeductions(
      batch = batch,
      linkedOrder = null,
      savedItemsByLower = emptyMap(),
      qcHandledCountableItemsLower = setOf("cold coffee box")
    )
    assertEquals(1, deductionsWithInlineQc.size)
    assertEquals("Coffee Powder", deductionsWithInlineQc.first().materialName)
    assertEquals(RawMaterialNature.UNCOUNTABLE, deductionsWithInlineQc.first().materialNature)
  }

  @Test
  fun dashboardUniversalSearch_matchesAcrossSectionsAndSupportsNaturalBanglishQueries() {
    val dashboard = DailyOpsDashboardUi(
      allOrders = listOf(
        CustomerOrder(
          id = "ord_1",
          dateKey = "2026-12-15",
          customerName = "Rahim Traders",
          itemName = "Printed Box",
          totalAmount = 5000.0,
          paidAmount = 2000.0
        )
      ),
      allProductions = listOf(
        ProductionBatch(
          id = "prod_1",
          dateKey = "2026-12-15",
          customerName = "Rahim Traders",
          productName = "Printed Box",
          targetQty = 500.0,
          producedQty = 350.0,
          unit = "pcs"
        )
      ),
      allQcRecords = listOf(
        QcRecord(
          id = "qc_1",
          dateKey = "2026-12-15",
          customerName = "Rahim Traders",
          itemName = "Printed Box",
          qcPassedQty = 340.0,
          packedQty = 340.0,
          unit = "pcs"
        )
      ),
      allRawMaterialEntries = listOf(
        RawMaterialEntry(
          id = "rm_1",
          dateKey = "2026-12-14",
          entryType = RawMaterialEntryType.IN.name,
          materialName = "Kraft Paper",
          materialSize = "8 inch",
          quantity = 120.0,
          unit = "kg"
        )
      ),
      allExpenses = listOf(
        DailyExpense(
          id = "exp_1",
          dateKey = "2026-12-15",
          title = "Ink Purchase",
          category = ExpenseCategory.RAW_MATERIAL.label,
          amount = 1800.0,
          paymentMethod = "Bank - DBBL"
        )
      ),
      allCustomers = listOf(
        CustomerProfile(id = "c1", name = "Rahim Traders", phone = "01711000111")
      )
    )

    val banglishDueQuery = DashboardUniversalSearch.search(
      query = "Rahim er sob due report table akare dekhao",
      dashboard = dashboard
    )
    assertEquals(listOf("rahim", "due"), banglishDueQuery.effectiveTokens)
    assertTrue(banglishDueQuery.totalMatchedCount >= 4)
    assertTrue(banglishDueQuery.sectionCounts.containsKey(DashboardSearchSection.ORDER))
    assertTrue(banglishDueQuery.sectionCounts.containsKey(DashboardSearchSection.PRODUCTION))
    assertTrue(banglishDueQuery.sectionCounts.containsKey(DashboardSearchSection.DAILY_PROD))
    assertTrue(banglishDueQuery.sectionCounts.containsKey(DashboardSearchSection.CUSTOMER))

    val rawQuery = DashboardUniversalSearch.search(
      query = "Kraft Paper 8 inch",
      dashboard = dashboard
    )
    assertTrue(rawQuery.results.any { it.section == DashboardSearchSection.RAW_MATERIAL })

    val hiddenWhenBlank = DashboardUniversalSearch.search(
      query = "",
      dashboard = dashboard,
      showAllWhenBlank = false
    )
    assertEquals(0, hiddenWhenBlank.totalMatchedCount)

    val browseTableOnOpen = DashboardUniversalSearch.search(
      query = "",
      dashboard = dashboard,
      showAllWhenBlank = true
    )
    assertTrue(browseTableOnOpen.totalMatchedCount >= 6)
    assertTrue(browseTableOnOpen.sectionCounts.containsKey(DashboardSearchSection.EXPENSE))

    val explicitAllQuery = DashboardUniversalSearch.search(
      query = "All",
      dashboard = dashboard
    )
    assertEquals(browseTableOnOpen.totalMatchedCount, explicitAllQuery.totalMatchedCount)
  }

  @Test
  fun dailyProductionInlineQcHelpers_linkAndRouteCorrectly() {
    val logId = "dprod_abc123"
    val qcDocId = ProductionQcSyncHelper.buildDeterministicDailyProdQcDocId(logId)
    assertEquals("dprodqc_dprod_abc123", qcDocId)
    assertEquals(logId, ProductionQcSyncHelper.extractDailyLogIdFromQcDoc(qcDocId))
    assertNull(ProductionQcSyncHelper.extractDailyLogIdFromQcDoc("prodqc_batch1_0"))
    assertEquals("batch1", ProductionQcSyncHelper.extractBatchIdFromQcDoc("prodqc_batch1_0"))

    val linkedDailyQc = QcRecord(
      id = qcDocId,
      dateKey = "2026-12-20",
      customerName = "Rahim Traders",
      itemName = "Printed Box",
      qcPassedQty = 180.0,
      packedQty = 160.0
    )
    val linkedProdQc = QcRecord(
      id = "prodqc_batch1_0",
      dateKey = "2026-12-20",
      customerName = "Rahim Traders",
      itemName = "Cup Sleeve",
      qcPassedQty = 100.0
    )
    val legacyStandaloneQc = QcRecord(
      id = "legacy_qc_99",
      dateKey = "2026-12-19",
      customerName = "Karim Store",
      itemName = "Lid",
      qcPassedQty = 50.0
    )

    assertTrue(ProductionQcSyncHelper.isLinkedToDailyProdLog(linkedDailyQc, logId))
    assertFalse(ProductionQcSyncHelper.isLinkedToDailyProdLog(linkedProdQc, logId))

    val allRecords = listOf(linkedDailyQc, linkedProdQc, legacyStandaloneQc)
    assertEquals(
      linkedDailyQc,
      ProductionQcSyncHelper.findLinkedQcRecordForDailyLog(logId, allRecords)
    )
    val byLogMap = ProductionQcSyncHelper.buildQcRecordByDailyLogId(allRecords)
    assertEquals(1, byLogMap.size)
    assertEquals(linkedDailyQc, byLogMap[logId])

    assertFalse(ProductionQcSyncHelper.isStandaloneLegacyQcRecord(linkedDailyQc))
    assertFalse(ProductionQcSyncHelper.isStandaloneLegacyQcRecord(linkedProdQc))
    assertTrue(ProductionQcSyncHelper.isStandaloneLegacyQcRecord(legacyStandaloneQc))
  }
}

