package com.example

import com.example.data.model.CourierChargePayer
import com.example.data.model.CustomerIdentityUtils
import com.example.data.model.CustomerItemPreset
import com.example.data.model.CustomerOrder
import com.example.data.model.CustomerProfile
import com.example.data.model.CustomerSuggestionLookup
import com.example.data.model.DailyExpense
import com.example.data.model.DashboardCollectionCalculator
import com.example.data.model.DashboardProfitCalculator
import com.example.data.model.DeliveryRecord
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
import com.example.data.model.ProfitSettings
import com.example.data.model.ProfitSource
import com.example.data.model.RegularPriceItem
import com.example.data.model.SavedItem
import com.example.reports.ReportCustomerOption
import com.example.reports.ReportDataBuilder
import com.example.reports.ReportMode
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

    val result = DashboardCollectionCalculator.compute(
      allOrders = orders,
      selectedDateKey = "2026-12-20",
      todayDateKey = "2026-12-24"
    )

    assertEquals(8500.0, result.totalBilled, 0.001)
    assertEquals(6500.0, result.totalCollected, 0.001)
    assertEquals(2000.0, result.totalDue, 0.001)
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
        deliveryFee = 150.0,
        courierChargePayer = CourierChargePayer.COMPANY.name
      ),
      DeliveryRecord(
        id = "del_cust",
        dateKey = "2026-12-24",
        orderId = "ord_today",
        deliveryFee = 100.0,
        courierChargePayer = CourierChargePayer.CUSTOMER.name
      ),
      DeliveryRecord(
        id = "del_cancel",
        dateKey = "2026-12-24",
        orderId = "ord_cancel",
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
    assertEquals(3, profit.ordersCount)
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
      deliveryFee = 60.0,
      courierChargePayer = CourierChargePayer.COMPANY.name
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
      allDeliveries = listOf(deliv),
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
        allDeliveries = listOf(deliv),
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
}
