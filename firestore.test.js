const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_owner_123";
const BOB_UID = "bob_other_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validCustomerPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    name: "Rahim Traders",
    businessType: "Wholesale",
    phone: "01711000111",
    address: "House 12, Road 4, Banani",
    notes: "Wholesale client",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validSavedItemPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    name: "Artisan Bakery Box",
    nameLower: "artisan bakery box",
    defaultSize: "12x12",
    defaultBrandType: "Branded",
    unit: "box",
    unitPrice: 120,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validCustomerItemPresetPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    customerKey: "ph:01711000111",
    customerName: "Rahim Traders",
    itemName: "Artisan Bakery Box",
    itemNameLower: "artisan bakery box",
    itemSize: "12x12",
    brandType: "Branded",
    unit: "box",
    unitPrice: 125,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validRegularPricePayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    brandType: "Branded",
    itemName: "Artisan Bakery Box",
    itemNameLower: "artisan bakery box",
    itemSize: "12x12",
    itemColor: "White",
    unit: "box",
    unitPrice: 130,
    notes: "Standard matte print",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validOrderPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    dateKey: "2026-12-18",
    customerId: "cust_1",
    customerName: "Rahim Traders",
    customerPhone: "01711000111",
    itemName: "Artisan Bakery Box (+1 more)",
    items: [
      {
        itemName: "Artisan Bakery Box",
        itemSize: "12x12",
        brandType: "Branded",
        quantity: 20,
        unit: "box",
        unitPrice: 120,
        lineTotal: 2400,
      },
      {
        itemName: "Butter Loaf",
        itemSize: "500g",
        brandType: "Non Branded",
        quantity: 5,
        unit: "pcs",
        unitPrice: 120,
        lineTotal: 600,
      },
    ],
    quantity: 25,
    unit: "box",
    unitPrice: 120,
    subtotalAmount: 3000,
    vatPercent: 0,
    vatAmount: 0,
    taxPercent: 0,
    taxAmount: 0,
    totalAmount: 3000,
    paidAmount: 1000,
    deliveryAddress: "House 12, Road 4, Banani",
    estimatedDeliveryDate: "2026-12-22",
    urgentDelivery: true,
    deliveryWithinDays: 4,
    notes: "Morning batch",
    status: "PENDING",
    paymentStatus: "PARTIAL",
    lastPaidDate: "2026-12-18",
    lastPaymentMethod: "Cash",
    lastCollectedBy: "Owner",
    paymentHistory: [
      {
        amount: 1000,
        paidDate: "2026-12-18",
        paymentMethod: "Cash",
        collectedBy: "Owner",
        referenceNote: "Advance payment",
      },
    ],
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validProductionPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    dateKey: "2026-12-18",
    orderId: "order_1",
    customerName: "Rahim Traders",
    customerPhone: "01711000111",
    deliveryAddress: "House 12, Road 4, Banani",
    estimatedDeliveryDate: "2026-12-22",
    urgentDelivery: true,
    deliveryWithinDays: 4,
    codAmount: 2000,
    unitPrice: 120,
    orderTotalAmount: 3000,
    orderPaidAmount: 1000,
    deliveryId: "",
    productName: "Artisan Bakery Box (+1 more)",
    items: [
      {
        itemName: "Artisan Bakery Box",
        itemSize: "12x12",
        brandType: "Branded",
        targetQty: 20,
        producedQty: 0,
        unit: "box",
        unitPrice: 120,
      },
      {
        itemName: "Butter Loaf",
        itemSize: "500g",
        brandType: "Non Branded",
        targetQty: 5,
        producedQty: 0,
        unit: "pcs",
        unitPrice: 120,
      },
    ],
    batchCode: "ORD-01",
    targetQty: 25,
    producedQty: 0,
    unit: "box",
    shiftOrLine: "",
    supervisor: "",
    rawMaterialNotes: "Morning batch",
    status: "PLANNED",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validDeliveryPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    dateKey: "2026-12-18",
    orderId: "order_1",
    productionId: "prod_1",
    customerName: "Rahim Traders",
    customerPhone: "01711000111",
    deliveryAddress: "House 12, Road 4, Banani",
    itemsSummary: "20 box Artisan Bakery Box, 5 pcs Butter Loaf",
    deliveryMedia: "COURIER",
    driverName: "",
    vehicleNote: "",
    courierName: "Sundarban Courier",
    courierBranch: "Banani Branch",
    courierSlipNo: "CN-99201",
    companyChallanNo: "CH-2026-001",
    conditionEnabled: true,
    conditionAmount: 1400,
    conditionReceived: false,
    conditionReceivedDate: "",
    deliveryAmount: 2400,
    codAmount: 1400,
    deliveryFee: 150,
    courierChargePayer: "COMPANY",
    notes: "Call before arrival",
    status: "PENDING",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validDailyProductionPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    dateKey: "2026-12-23",
    customerName: "Rahim Traders",
    customerNameLower: "rahim traders",
    itemName: "Artisan Bakery Box",
    itemNameLower: "artisan bakery box",
    itemSize: "12x12",
    brandType: "Branded",
    producedQty: 100,
    usedQty: 0,
    unit: "box",
    shiftOrLine: "Line A",
    supervisor: "Kamal",
    notes: "First lot",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validExpensePayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    dateKey: "2026-12-24",
    category: "Raw Material",
    title: "Kraft Paper Purchase",
    amount: 4500,
    paymentMethod: "Cash",
    notes: "100 kg roll",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated access is denied across customers, items, customerItemPrices, orders, productions, and deliveries", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/customers`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/items`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/customerItemPrices`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/regularPrices`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/orders`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/productions`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/dailyProductions`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/deliveries`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/expenses`).get());
  await assertFails(
    unauthDb.doc(`users/${ALICE_UID}/customers/cust_1`).set(validCustomerPayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.doc(`users/${ALICE_UID}/items/item_1`).set(validSavedItemPayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.doc(`users/${ALICE_UID}/customerItemPrices/cip_1`).set(validCustomerItemPresetPayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.doc(`users/${ALICE_UID}/regularPrices/rp_1`).set(validRegularPricePayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.doc(`users/${ALICE_UID}/orders/order_1`).set(validOrderPayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.doc(`users/${ALICE_UID}/expenses/exp_1`).set(validExpensePayload(ALICE_UID))
  );
});

test("Cross-user isolation: Bob cannot read or write Alice's customers, items, customerItemPrices, regularPrices, orders, productions, or deliveries", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.doc(`users/${ALICE_UID}/customers/c1`).set(validCustomerPayload(ALICE_UID));
    await db.doc(`users/${ALICE_UID}/items/item_1`).set(validSavedItemPayload(ALICE_UID));
    await db.doc(`users/${ALICE_UID}/customerItemPrices/cip_1`).set(validCustomerItemPresetPayload(ALICE_UID));
    await db.doc(`users/${ALICE_UID}/regularPrices/rp_1`).set(validRegularPricePayload(ALICE_UID));
    await db.doc(`users/${ALICE_UID}/orders/o1`).set(validOrderPayload(ALICE_UID));
    await db.doc(`users/${ALICE_UID}/productions/p1`).set(validProductionPayload(ALICE_UID));
    await db.doc(`users/${ALICE_UID}/deliveries/d1`).set(validDeliveryPayload(ALICE_UID));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection(`users/${ALICE_UID}/customers`).get());
  await assertFails(bobDb.doc(`users/${ALICE_UID}/customers/c1`).get());
  await assertFails(
    bobDb.doc(`users/${ALICE_UID}/customers/c1`).set(validCustomerPayload(BOB_UID))
  );
  await assertFails(bobDb.collection(`users/${ALICE_UID}/items`).get());
  await assertFails(bobDb.doc(`users/${ALICE_UID}/items/item_1`).get());
  await assertFails(
    bobDb.doc(`users/${ALICE_UID}/items/item_1`).update({ unitPrice: 99, updatedAt: new Date(Date.now() - 500) })
  );
  await assertFails(bobDb.collection(`users/${ALICE_UID}/customerItemPrices`).get());
  await assertFails(bobDb.doc(`users/${ALICE_UID}/customerItemPrices/cip_1`).get());
  await assertFails(
    bobDb.doc(`users/${ALICE_UID}/customerItemPrices/cip_1`).update({ unitPrice: 99, updatedAt: new Date(Date.now() - 500) })
  );
  await assertFails(bobDb.collection(`users/${ALICE_UID}/regularPrices`).get());
  await assertFails(bobDb.doc(`users/${ALICE_UID}/regularPrices/rp_1`).get());
  await assertFails(
    bobDb.doc(`users/${ALICE_UID}/regularPrices/rp_1`).update({ unitPrice: 99, updatedAt: new Date(Date.now() - 500) })
  );
  await assertFails(bobDb.collection(`users/${ALICE_UID}/orders`).get());
  await assertFails(bobDb.doc(`users/${ALICE_UID}/orders/o1`).get());
  await assertFails(
    bobDb.doc(`users/${ALICE_UID}/orders/o1`).update({ status: "CANCELLED", updatedAt: new Date(Date.now() - 500) })
  );
  await assertFails(bobDb.doc(`users/${ALICE_UID}/productions/p1`).get());
  await assertFails(bobDb.doc(`users/${ALICE_UID}/deliveries/d1`).get());
  await assertFails(
    bobDb.doc(`users/${ALICE_UID}/deliveries/d2`).set(validDeliveryPayload(BOB_UID))
  );
});

test("Owner customer & multi-item order CRUD: valid Kotlin-aligned payloads succeed; ghost fields fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const custRef = aliceDb.doc(`users/${ALICE_UID}/customers/cust_1`);
  const orderRef = aliceDb.doc(`users/${ALICE_UID}/orders/order_1`);

  await assertSucceeds(custRef.set(validCustomerPayload(ALICE_UID)));
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/customers`).get());
  await assertSucceeds(
    custRef.update({
      businessType: "Factory",
      phone: "01811223344",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/customers/cust_bad`).set(validCustomerPayload(ALICE_UID, { name: "" }))
  );

  // Saved item catalog create, update, list & invalid rejection
  const itemRef = aliceDb.doc(`users/${ALICE_UID}/items/item_artisan_1`);
  await assertSucceeds(itemRef.set(validSavedItemPayload(ALICE_UID)));
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/items`).get());
  await assertSucceeds(
    itemRef.update({
      name: "Artisan Bakery Box",
      nameLower: "artisan bakery box",
      defaultSize: "14x14",
      defaultBrandType: "Non Branded",
      unit: "pcs",
      unitPrice: 135,
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/items/item_bad`).set(
      validSavedItemPayload(ALICE_UID, { name: "", unitPrice: -5 })
    )
  );

  // Per-customer item size, brandType & price preset create, update, list & invalid rejection
  const cipRef = aliceDb.doc(`users/${ALICE_UID}/customerItemPrices/cip_rahim_1`);
  await assertSucceeds(cipRef.set(validCustomerItemPresetPayload(ALICE_UID)));
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/customerItemPrices`).get());
  await assertSucceeds(
    cipRef.update({
      customerKey: "ph:01711000111",
      customerName: "Rahim Traders",
      itemName: "Artisan Bakery Box",
      itemNameLower: "artisan bakery box",
      itemSize: "16x16",
      brandType: "Non Branded",
      unit: "box",
      unitPrice: 145,
      updatedAt: new Date(Date.now() - 350),
    })
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/customerItemPrices/cip_bad`).set(
      validCustomerItemPresetPayload(ALICE_UID, { itemName: "", unitPrice: -10 })
    )
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/customerItemPrices/cip_bad_brand`).set(
      validCustomerItemPresetPayload(ALICE_UID, { brandType: "CustomBrand" })
    )
  );

  // Regular Price list (Branded + Non Branded parts) create, update, delete & validation
  const rpBrandedRef = aliceDb.doc(`users/${ALICE_UID}/regularPrices/rp_branded_1`);
  const rpNonBrandedRef = aliceDb.doc(`users/${ALICE_UID}/regularPrices/rp_nonbranded_1`);
  await assertSucceeds(rpBrandedRef.set(validRegularPricePayload(ALICE_UID, { brandType: "Branded" })));
  await assertSucceeds(
    rpNonBrandedRef.set(
      validRegularPricePayload(ALICE_UID, {
        brandType: "Non Branded",
        itemSize: "10x10",
        itemColor: "Kraft",
        unitPrice: 95,
      })
    )
  );
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/regularPrices`).get());
  await assertSucceeds(
    rpBrandedRef.update({
      brandType: "Branded",
      itemName: "Artisan Bakery Box",
      itemNameLower: "artisan bakery box",
      itemSize: "14x14",
      itemColor: "Black",
      unit: "box",
      unitPrice: 140,
      notes: "Foil finish",
      updatedAt: new Date(Date.now() - 320),
    })
  );
  await assertSucceeds(rpNonBrandedRef.delete());
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/regularPrices/rp_bad_brand`).set(
      validRegularPricePayload(ALICE_UID, { brandType: "Wholesale" })
    )
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/regularPrices/rp_bad_empty`).set(
      validRegularPricePayload(ALICE_UID, { itemName: "", unitPrice: -1 })
    )
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/regularPrices/rp_ghost_id`).set(
      validRegularPricePayload(ALICE_UID, { id: "rp_ghost_id" })
    )
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/orders/order_bad_brand`).set(
      validOrderPayload(ALICE_UID, {
        items: [
          {
            itemName: "Artisan Bakery Box",
            itemSize: "12x12",
            brandType: "UnknownBrand",
            quantity: 10,
            unit: "box",
            unitPrice: 120,
            lineTotal: 1200,
          },
        ],
      })
    )
  );

  // Create multi-item partial-paid order + auto-linked production in batch
  const batch = aliceDb.batch();
  batch.set(orderRef, validOrderPayload(ALICE_UID));
  batch.set(aliceDb.doc(`users/${ALICE_UID}/productions/prod_auto_1`), validProductionPayload(ALICE_UID));
  await assertSucceeds(batch.commit());

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/orders`).where("dateKey", "==", "2026-12-18").get()
  );

  // Quick status/payment transition succeeds
  await assertSucceeds(
    orderRef.update({
      status: "READY",
      paymentStatus: "PARTIAL",
      paidAmount: 1500,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Due list payment collection update with status, paidDate, paymentMethod, collectedBy, paymentHistory succeeds
  await assertSucceeds(
    orderRef.update({
      status: "READY",
      paymentStatus: "PAID",
      paidAmount: 3000,
      lastPaidDate: "2026-12-20",
      lastPaymentMethod: "bKash",
      lastCollectedBy: "Rahim (Rider)",
      paymentHistory: [
        {
          amount: 1500,
          paidDate: "2026-12-18",
          paymentMethod: "Cash",
          collectedBy: "Owner",
          referenceNote: "Advance",
        },
        {
          amount: 1500,
          paidDate: "2026-12-20",
          paymentMethod: "bKash",
          collectedBy: "Rahim (Rider)",
          referenceNote: "TrxID 9X88AA",
        },
      ],
      updatedAt: new Date(Date.now() - 450),
    })
  );

  // Oversized lastCollectedBy (> 80 chars) is rejected
  await assertFails(
    orderRef.update({
      paymentStatus: "PARTIAL",
      paidAmount: 2000,
      lastPaidDate: "2026-12-20",
      lastPaymentMethod: "Cash",
      lastCollectedBy: "X".repeat(85),
      paymentHistory: [
        {
          amount: 2000,
          paidDate: "2026-12-20",
          paymentMethod: "Cash",
          collectedBy: "X".repeat(85),
          referenceNote: "",
        },
      ],
      updatedAt: new Date(Date.now() - 430),
    })
  );

  // Invalid paidDate format on payment collection is rejected
  await assertFails(
    orderRef.update({
      paymentStatus: "PARTIAL",
      paidAmount: 2000,
      lastPaidDate: "20-12-2026",
      lastPaymentMethod: "Cash",
      lastCollectedBy: "Owner",
      paymentHistory: [
        {
          amount: 2000,
          paidDate: "20-12-2026",
          paymentMethod: "Cash",
          collectedBy: "Owner",
          referenceNote: "",
        },
      ],
      updatedAt: new Date(Date.now() - 420),
    })
  );

  // Empty estimatedDeliveryDate is allowed; invalid format is rejected
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/orders/order_no_est`).set(
      validOrderPayload(ALICE_UID, { estimatedDeliveryDate: "" })
    )
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/orders/order_bad_est`).set(
      validOrderPayload(ALICE_UID, { estimatedDeliveryDate: "2026/12/22" })
    )
  );

  // Invalid deliveryWithinDays bounds rejected
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/orders/order_bad_days_neg`).set(
      validOrderPayload(ALICE_UID, { deliveryWithinDays: -1 })
    )
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/orders/order_bad_days_high`).set(
      validOrderPayload(ALICE_UID, { deliveryWithinDays: 4000 })
    )
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/productions/prod_bad_days`).set(
      validProductionPayload(ALICE_UID, { deliveryWithinDays: -2 })
    )
  );

  // Full order update with VAT, Tax, estimatedDeliveryDate, urgentDelivery, and deliveryWithinDays succeeds
  await assertSucceeds(
    orderRef.update({
      dateKey: "2026-12-18",
      customerId: "cust_1",
      customerName: "Rahim Traders",
      customerPhone: "01711000111",
      itemName: "Artisan Bakery Box (+1 more)",
      items: validOrderPayload(ALICE_UID).items,
      quantity: 25,
      unit: "box",
      unitPrice: 120,
      subtotalAmount: 3000,
      vatPercent: 15,
      vatAmount: 450,
      taxPercent: 5,
      taxAmount: 150,
      totalAmount: 3600,
      paidAmount: 1500,
      deliveryAddress: "House 12, Road 4, Banani",
      estimatedDeliveryDate: "2026-12-25",
      urgentDelivery: false,
      deliveryWithinDays: 7,
      notes: "Morning batch",
      status: "READY",
      paymentStatus: "PARTIAL",
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Invalid VAT / Tax bounds rejected
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/orders/order_bad_vat`).set(
      validOrderPayload(ALICE_UID, { vatPercent: 150 })
    )
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/orders/order_bad_tax`).set(
      validOrderPayload(ALICE_UID, { taxAmount: -25 })
    )
  );

  // Ghost field / @DocumentId `id` field rejected
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/orders/order_2`).set(
      validOrderPayload(ALICE_UID, { id: "order_2" })
    )
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/orders/order_3`).set(
      validOrderPayload(ALICE_UID, { createdAt: new Date(Date.now() + 60000) })
    )
  );

  // Cancel order, then verify terminal lock blocks further updates
  await assertSucceeds(
    orderRef.update({
      status: "CANCELLED",
      paymentStatus: "UNPAID",
      paidAmount: 0,
      updatedAt: new Date(Date.now() - 300),
    })
  );
  await assertFails(
    orderRef.update({
      status: "PENDING",
      paymentStatus: "PAID",
      paidAmount: 3000,
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Owner production-to-delivery CRUD with Rider/Courier/Condition succeeds; invalid bounds fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const prodRef = aliceDb.doc(`users/${ALICE_UID}/productions/prod_1`);
  const delivRef = aliceDb.doc(`users/${ALICE_UID}/deliveries/deliv_1`);

  await assertSucceeds(prodRef.set(validProductionPayload(ALICE_UID)));
  await assertSucceeds(
    prodRef.update({
      dateKey: "2026-12-18",
      productName: "Artisan Bakery Box (+1 more)",
      batchCode: "ORD-01",
      targetQty: 25,
      unit: "box",
      unitPrice: 120,
      shiftOrLine: "Line A",
      supervisor: "Kamal",
      rawMaterialNotes: "Batch checked",
      producedQty: 25,
      status: "COMPLETED",
      deliveryId: "deliv_1",
      customerName: "Rahim Traders",
      customerPhone: "01711000111",
      deliveryAddress: "House 12, Road 4, Banani",
      items: [
        { itemName: "Artisan Bakery Box", targetQty: 20, producedQty: 20, unit: "box", unitPrice: 120 },
        { itemName: "Butter Loaf", targetQty: 5, producedQty: 5, unit: "pcs", unitPrice: 120 },
      ],
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/productions/prod_bad`).set(
      validProductionPayload(ALICE_UID, { targetQty: 0 })
    )
  );

  await assertSucceeds(delivRef.set(validDeliveryPayload(ALICE_UID)));
  await assertSucceeds(
    prodRef.update({
      orderPaidAmount: 3000,
      codAmount: 0,
      updatedAt: new Date(Date.now() - 520),
    })
  );
  await assertSucceeds(
    delivRef.update({
      codAmount: 0,
      updatedAt: new Date(Date.now() - 510),
    })
  );
  await assertSucceeds(
    delivRef.update({
      conditionReceived: true,
      conditionReceivedDate: "2026-12-22",
      codAmount: 0,
      updatedAt: new Date(Date.now() - 505),
    })
  );
  await assertFails(
    delivRef.update({
      conditionReceived: true,
      conditionReceivedDate: "22-12-2026",
      codAmount: 0,
      updatedAt: new Date(Date.now() - 502),
    })
  );
  await assertSucceeds(
    delivRef.update({
      deliveryMedia: "RIDER",
      driverName: "Sajid",
      vehicleNote: "Van #03",
      courierName: "",
      courierBranch: "",
      courierSlipNo: "",
      companyChallanNo: "CH-2026-002",
      conditionEnabled: false,
      conditionAmount: 0,
      conditionReceived: false,
      conditionReceivedDate: "",
      courierChargePayer: "CUSTOMER",
      status: "DELIVERED",
      notes: "Signed by manager",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/deliveries/deliv_bad_challan`).set(
      validDeliveryPayload(ALICE_UID, { companyChallanNo: "C".repeat(65) })
    )
  );
  await assertFails(
    delivRef.update({
      companyChallanNo: "C".repeat(65),
      updatedAt: new Date(Date.now() - 480),
    })
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/deliveries/deliv_bad`).set(
      validDeliveryPayload(ALICE_UID, { deliveryMedia: "DRONE" })
    )
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/deliveries/deliv_bad_payer`).set(
      validDeliveryPayload(ALICE_UID, { courierChargePayer: "THIRD_PARTY" })
    )
  );
});

test("Multiple production runs and multiple partial deliveries per item succeed and reject invalid bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const prodRef = aliceDb.doc(`users/${ALICE_UID}/productions/prod_multi`);
  const deliv1Ref = aliceDb.doc(`users/${ALICE_UID}/deliveries/deliv_round_1`);
  const deliv2Ref = aliceDb.doc(`users/${ALICE_UID}/deliveries/deliv_round_2`);

  await assertSucceeds(prodRef.set(validProductionPayload(ALICE_UID, {
    targetQty: 100,
    producedQty: 0,
    deliveredQty: 0,
    deliveryIds: [],
    productionRuns: [],
    items: [
      {
        itemName: "Artisan Bakery Box",
        itemSize: "12x12",
        brandType: "Branded",
        targetQty: 100,
        producedQty: 0,
        deliveredQty: 0,
        unit: "box",
        unitPrice: 120,
      },
    ],
  })));

  // Log production run #1 (40 box) and dispatch #1 (40 box)
  await assertSucceeds(
    prodRef.update({
      producedQty: 40,
      deliveredQty: 40,
      status: "IN_PROGRESS",
      deliveryId: "deliv_round_1",
      deliveryIds: ["deliv_round_1"],
      items: [
        {
          itemName: "Artisan Bakery Box",
          itemSize: "12x12",
          brandType: "Branded",
          targetQty: 100,
          producedQty: 40,
          deliveredQty: 40,
          unit: "box",
          unitPrice: 120,
        },
      ],
      productionRuns: [
        {
          runDate: "2026-12-20",
          itemName: "Artisan Bakery Box",
          itemSize: "12x12",
          brandType: "Branded",
          qty: 40,
          unit: "box",
          shiftOrLine: "Morning",
          supervisor: "Kamal",
          notes: "Round 1",
        },
      ],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(
    deliv1Ref.set(
      validDeliveryPayload(ALICE_UID, {
        dateKey: "2026-12-20",
        productionId: "prod_multi",
        dispatchNumber: 1,
        totalDispatchedQty: 40,
        items: [
          {
            itemName: "Artisan Bakery Box",
            itemSize: "12x12",
            brandType: "Branded",
            qty: 40,
            unit: "box",
            unitPrice: 120,
          },
        ],
        itemsSummary: "40 box Artisan Bakery Box",
        deliveryAmount: 4800,
        status: "DELIVERED",
      })
    )
  );

  // Log production run #2 (35 box) and dispatch #2 (35 box)
  await assertSucceeds(
    prodRef.update({
      producedQty: 75,
      deliveredQty: 75,
      status: "IN_PROGRESS",
      deliveryId: "deliv_round_2",
      deliveryIds: ["deliv_round_1", "deliv_round_2"],
      items: [
        {
          itemName: "Artisan Bakery Box",
          itemSize: "12x12",
          brandType: "Branded",
          targetQty: 100,
          producedQty: 75,
          deliveredQty: 75,
          unit: "box",
          unitPrice: 120,
        },
      ],
      productionRuns: [
        {
          runDate: "2026-12-20",
          itemName: "Artisan Bakery Box",
          itemSize: "12x12",
          brandType: "Branded",
          qty: 40,
          unit: "box",
          shiftOrLine: "Morning",
          supervisor: "Kamal",
          notes: "Round 1",
        },
        {
          runDate: "2026-12-22",
          itemName: "Artisan Bakery Box",
          itemSize: "12x12",
          brandType: "Branded",
          qty: 35,
          unit: "box",
          shiftOrLine: "Evening",
          supervisor: "Rahim",
          notes: "Round 2",
        },
      ],
      updatedAt: new Date(Date.now() - 300),
    })
  );

  await assertSucceeds(
    deliv2Ref.set(
      validDeliveryPayload(ALICE_UID, {
        dateKey: "2026-12-22",
        productionId: "prod_multi",
        dispatchNumber: 2,
        totalDispatchedQty: 35,
        items: [
          {
            itemName: "Artisan Bakery Box",
            itemSize: "12x12",
            brandType: "Branded",
            qty: 35,
            unit: "box",
            unitPrice: 120,
          },
        ],
        itemsSummary: "35 box Artisan Bakery Box",
        deliveryAmount: 4200,
        status: "OUT_FOR_DELIVERY",
      })
    )
  );

  // Invalid dispatchNumber (< 1) and invalid runDate format must fail
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/deliveries/deliv_bad_dispatch`).set(
      validDeliveryPayload(ALICE_UID, { dispatchNumber: 0 })
    )
  );
  await assertFails(
    prodRef.update({
      productionRuns: [
        {
          runDate: "22-12-2026",
          itemName: "Artisan Bakery Box",
          qty: 10,
        },
      ],
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Daily Production: Branded requires customerName, Non Branded allows pool entry, and consumption enforces usedQty <= producedQty", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const brandedRef = aliceDb.doc(`users/${ALICE_UID}/dailyProductions/dp_1`);
  const nonBrandedRef = aliceDb.doc(`users/${ALICE_UID}/dailyProductions/dp_2`);

  await assertSucceeds(brandedRef.set(validDailyProductionPayload(ALICE_UID)));
  await assertSucceeds(
    nonBrandedRef.set(
      validDailyProductionPayload(ALICE_UID, {
        brandType: "Non Branded",
        customerName: "",
        customerNameLower: "",
        itemName: "Butter Loaf",
        itemNameLower: "butter loaf",
        producedQty: 250,
        unit: "pcs",
      })
    )
  );
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/dailyProductions`).get());

  // Consuming stock updates usedQty within bounds
  await assertSucceeds(
    brandedRef.update({
      usedQty: 40,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Over-consuming (usedQty > producedQty) must be rejected
  await assertFails(
    brandedRef.update({
      usedQty: 120,
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Branded log without customerName must fail
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/dailyProductions/dp_bad_branded`).set(
      validDailyProductionPayload(ALICE_UID, {
        brandType: "Branded",
        customerName: "",
        customerNameLower: "",
      })
    )
  );

  // Cross-user read/write blocked
  await assertFails(bobDb.collection(`users/${ALICE_UID}/dailyProductions`).get());
  await assertFails(bobDb.doc(`users/${ALICE_UID}/dailyProductions/dp_1`).get());
  await assertFails(
    bobDb.doc(`users/${ALICE_UID}/dailyProductions/dp_1`).update({
      usedQty: 50,
      updatedAt: new Date(Date.now() - 300),
    })
  );

  await assertSucceeds(nonBrandedRef.delete());
});

test("DailyExpense CRUD, cross-user isolation, and Cost Price fields on items, presets, regularPrices, and orders", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Expense create, list, update, delete
  const expRef = aliceDb.doc(`users/${ALICE_UID}/expenses/exp_1`);
  await assertSucceeds(expRef.set(validExpensePayload(ALICE_UID)));
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/expenses`).get());
  await assertSucceeds(
    expRef.update({
      dateKey: "2026-12-25",
      category: "Transport",
      title: "Van Fuel & Toll",
      amount: 1200,
      paymentMethod: "bKash",
      notes: "Night delivery",
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Negative/zero expense amount & bad dateKey & missing title rejected
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/expenses/exp_zero`).set(validExpensePayload(ALICE_UID, { amount: 0 }))
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/expenses/exp_neg`).set(validExpensePayload(ALICE_UID, { amount: -100 }))
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/expenses/exp_bad_date`).set(validExpensePayload(ALICE_UID, { dateKey: "24-12-2026" }))
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/expenses/exp_no_title`).set(validExpensePayload(ALICE_UID, { title: "" }))
  );

  // Cross-user isolation on expenses
  await assertFails(bobDb.collection(`users/${ALICE_UID}/expenses`).get());
  await assertFails(bobDb.doc(`users/${ALICE_UID}/expenses/exp_1`).get());
  await assertFails(
    bobDb.doc(`users/${ALICE_UID}/expenses/exp_1`).update({ amount: 10, updatedAt: new Date(Date.now() - 200) })
  );
  await assertFails(bobDb.doc(`users/${ALICE_UID}/expenses/exp_1`).delete());
  await assertSucceeds(expRef.delete());

  // Cost price fields on SavedItem, CustomerItemPreset, RegularPriceItem, and CustomerOrder
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/items/item_cost_1`).set(validSavedItemPayload(ALICE_UID, { defaultCostPrice: 80 }))
  );
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/customerItemPrices/cip_cost_1`).set(validCustomerItemPresetPayload(ALICE_UID, { costPrice: 82 }))
  );
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/regularPrices/rp_cost_1`).set(validRegularPricePayload(ALICE_UID, { costPrice: 85 }))
  );
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/orders/order_cost_1`).set(
      validOrderPayload(ALICE_UID, {
        totalCostAmount: 1950,
        items: [
          {
            itemName: "Artisan Bakery Box",
            itemSize: "12x12",
            brandType: "Branded",
            quantity: 20,
            unit: "box",
            unitPrice: 120,
            costPrice: 80,
            lineTotal: 2400,
          },
          {
            itemName: "Butter Loaf",
            itemSize: "500g",
            brandType: "Non Branded",
            quantity: 5,
            unit: "pcs",
            unitPrice: 120,
            costPrice: 70,
            lineTotal: 600,
          },
        ],
      })
    )
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/orders/order_bad_cost`).set(validOrderPayload(ALICE_UID, { totalCostAmount: -50 }))
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/regularPrices/rp_bad_cost`).set(validRegularPricePayload(ALICE_UID, { costPrice: -1 }))
  );
});

test("ProfitSettings (profitConfig) & percentage-based profit fields across customers, items, presets, regularPrices, and orders", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 2000);

  const settingsRef = aliceDb.doc(`users/${ALICE_UID}/settings/profitConfig`);
  await assertSucceeds(
    settingsRef.set({
      userId: ALICE_UID,
      defaultSellProfitPercent: 18.5,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(settingsRef.get());
  await assertSucceeds(
    settingsRef.update({
      defaultSellProfitPercent: 22,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Invalid settings ID, out-of-range %, cross-user, and unauthenticated rejected
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/settings/otherConfig`).set({
      userId: ALICE_UID,
      defaultSellProfitPercent: 20,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    settingsRef.update({
      defaultSellProfitPercent: 120,
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertFails(
    settingsRef.update({
      defaultSellProfitPercent: -5,
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertFails(bobDb.doc(`users/${ALICE_UID}/settings/profitConfig`).get());
  await assertFails(
    bobDb.doc(`users/${ALICE_UID}/settings/profitConfig`).update({
      defaultSellProfitPercent: 10,
      updatedAt: new Date(Date.now() - 300),
    })
  );
  await assertFails(unauthDb.doc(`users/${ALICE_UID}/settings/profitConfig`).get());

  // Valid customer, item, preset, regularPrice, and order percentage profit fields succeed
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/customers/cust_pct_1`).set(
      validCustomerPayload(ALICE_UID, { defaultProfitPercent: 15 })
    )
  );
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/items/item_pct_1`).set(
      validSavedItemPayload(ALICE_UID, { defaultProfitPercent: 25 })
    )
  );
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/customerItemPrices/cip_pct_1`).set(
      validCustomerItemPresetPayload(ALICE_UID, { profitPercent: 12.5 })
    )
  );
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/regularPrices/rp_pct_1`).set(
      validRegularPricePayload(ALICE_UID, { profitPercent: 30 })
    )
  );
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/orders/order_pct_1`).set(
      validOrderPayload(ALICE_UID, {
        profitPercent: 20,
        items: [
          {
            itemName: "Artisan Bakery Box",
            itemSize: "12x12",
            brandType: "Branded",
            quantity: 10,
            unit: "box",
            unitPrice: 120,
            costPrice: 0,
            profitPercent: 25,
            lineTotal: 1200,
          },
        ],
      })
    )
  );

  // Out-of-bounds percentage (>100 or <0) rejected across entities
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/customers/cust_pct_bad`).set(
      validCustomerPayload(ALICE_UID, { defaultProfitPercent: 105 })
    )
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/orders/order_pct_bad`).set(
      validOrderPayload(ALICE_UID, { profitPercent: -1 })
    )
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/orders/order_line_pct_bad`).set(
      validOrderPayload(ALICE_UID, {
        items: [
          {
            itemName: "Artisan Bakery Box",
            itemSize: "12x12",
            brandType: "Branded",
            quantity: 10,
            unit: "box",
            unitPrice: 120,
            profitPercent: 150,
            lineTotal: 1200,
          },
        ],
      })
    )
  );
});

test("dailyProductions multi-item batch write allows mixed Branded and Non Branded and rejects invalid Branded atomically", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  const validBatch = aliceDb.batch();
  validBatch.set(
    aliceDb.doc(`users/${ALICE_UID}/dailyProductions/dp_batch_1`),
    validDailyProductionPayload(ALICE_UID, {
      brandType: "Branded",
      customerName: "Rahim Traders",
      customerNameLower: "rahim traders",
      itemName: "Artisan Bakery Box",
      itemNameLower: "artisan bakery box",
      producedQty: 80,
    })
  );
  validBatch.set(
    aliceDb.doc(`users/${ALICE_UID}/dailyProductions/dp_batch_2`),
    validDailyProductionPayload(ALICE_UID, {
      brandType: "Non Branded",
      customerName: "",
      customerNameLower: "",
      itemName: "Plain Kraft Bag",
      itemNameLower: "plain kraft bag",
      producedQty: 120,
      unit: "pcs",
    })
  );
  await assertSucceeds(validBatch.commit());

  const invalidBatch = aliceDb.batch();
  invalidBatch.set(
    aliceDb.doc(`users/${ALICE_UID}/dailyProductions/dp_batch_3`),
    validDailyProductionPayload(ALICE_UID, {
      brandType: "Non Branded",
      customerName: "",
      customerNameLower: "",
      itemName: "Stock Roll",
      itemNameLower: "stock roll",
      producedQty: 50,
    })
  );
  invalidBatch.set(
    aliceDb.doc(`users/${ALICE_UID}/dailyProductions/dp_batch_4`),
    validDailyProductionPayload(ALICE_UID, {
      brandType: "Branded",
      customerName: "",
      customerNameLower: "",
      itemName: "Broken Branded Box",
      itemNameLower: "broken branded box",
      producedQty: 30,
    })
  );
  await assertFails(invalidBatch.commit());
});

test("rawMaterialEntries IN/OUT ledger CRUD, bounds, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  const inRef = aliceDb.doc(`users/${ALICE_UID}/rawMaterialEntries/rm_in_1`);
  await assertSucceeds(
    inRef.set({
      userId: ALICE_UID,
      dateKey: "2026-12-26",
      entryType: "IN",
      materialName: "Kraft Paper Roll",
      materialNameLower: "kraft paper roll",
      materialCategory: "Paper",
      materialSize: "120 GSM",
      quantity: 500,
      unit: "kg",
      unitCost: 110,
      totalCost: 55000,
      paidAmount: 40000,
      supplierName: "Meghna Paper Mills",
      referenceNo: "BILL-101",
      usedFor: "",
      notes: "Morning stock",
      createdAt: now,
      updatedAt: now,
    })
  );

  const outRef = aliceDb.doc(`users/${ALICE_UID}/rawMaterialEntries/rm_out_1`);
  await assertSucceeds(
    outRef.set({
      userId: ALICE_UID,
      dateKey: "2026-12-26",
      entryType: "OUT",
      materialName: "Kraft Paper Roll",
      materialNameLower: "kraft paper roll",
      materialCategory: "Paper",
      materialSize: "120 GSM",
      quantity: 120,
      unit: "kg",
      unitCost: 110,
      totalCost: 13200,
      paidAmount: 0,
      supplierName: "",
      referenceNo: "ISSUE-05",
      usedFor: "Cake Box Line A",
      notes: "Issued to floor",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    inRef.update({
      paidAmount: 55000,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Invalid entryType, zero qty, cross-user & unauth rejected
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/rawMaterialEntries/rm_bad_type`).set({
      userId: ALICE_UID,
      dateKey: "2026-12-26",
      entryType: "ADJUST",
      materialName: "Ink",
      materialNameLower: "ink",
      quantity: 10,
      unit: "L",
      unitCost: 100,
      totalCost: 1000,
      paidAmount: 1000,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/rawMaterialEntries/rm_bad_qty`).set({
      userId: ALICE_UID,
      dateKey: "2026-12-26",
      entryType: "IN",
      materialName: "Ink",
      materialNameLower: "ink",
      quantity: 0,
      unit: "L",
      unitCost: 100,
      totalCost: 0,
      paidAmount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(bobDb.doc(`users/${ALICE_UID}/rawMaterialEntries/rm_in_1`).get());
  await assertFails(unauthDb.doc(`users/${ALICE_UID}/rawMaterialEntries/rm_in_1`).get());
  await assertSucceeds(outRef.delete());
});

test("qcRecords daily QC & Pack CRUD, batch write, ready dispatch bounds, and isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  const qcBatch = aliceDb.batch();
  const ref1 = aliceDb.doc(`users/${ALICE_UID}/qcRecords/qc_1`);
  const ref2 = aliceDb.doc(`users/${ALICE_UID}/qcRecords/qc_2`);
  qcBatch.set(ref1, {
    userId: ALICE_UID,
    dateKey: "2026-12-26",
    customerName: "Rahim Traders",
    customerNameLower: "rahim traders",
    itemName: "Printed Cake Box",
    itemNameLower: "printed cake box",
    itemSize: "10x10",
    brandType: "Branded",
    qcPassedQty: 150,
    packedQty: 140,
    rejectedQty: 5,
    dispatchedQty: 0,
    unit: "pcs",
    inspectorName: "Sadia",
    packBatchNo: "PK-01",
    notes: "Passed drop test",
    createdAt: now,
    updatedAt: now,
  });
  qcBatch.set(ref2, {
    userId: ALICE_UID,
    dateKey: "2026-12-26",
    customerName: "",
    customerNameLower: "",
    itemName: "Kraft Bag",
    itemNameLower: "kraft bag",
    itemSize: "8x10",
    brandType: "Non Branded",
    qcPassedQty: 200,
    packedQty: 200,
    rejectedQty: 0,
    dispatchedQty: 40,
    unit: "pcs",
    inspectorName: "Sadia",
    packBatchNo: "PK-02",
    notes: "",
    createdAt: now,
    updatedAt: now,
  });
  await assertSucceeds(qcBatch.commit());

  await assertSucceeds(
    ref1.update({
      dispatchedQty: 60,
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Reject dispatchedQty > packedQty
  await assertFails(
    ref1.update({
      dispatchedQty: 145,
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // Reject Branded without customerName
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/qcRecords/qc_bad_branded`).set({
      userId: ALICE_UID,
      dateKey: "2026-12-26",
      customerName: "",
      customerNameLower: "",
      itemName: "Logo Box",
      itemNameLower: "logo box",
      brandType: "Branded",
      qcPassedQty: 50,
      packedQty: 50,
      rejectedQty: 0,
      dispatchedQty: 0,
      unit: "pcs",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(bobDb.doc(`users/${ALICE_UID}/qcRecords/qc_1`).get());
  await assertSucceeds(ref2.delete());
});

test("rawMaterialEntries + dailyProductions (UNCOUNTABLE only) + qcRecords (COUNTABLE only) linked deduction separation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 1000);

  // 1. Create Uncountable (White Sugar) & Countable (Paper Cup) raw material entries
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/rawMaterialEntries/rm_sugar_in`).set({
      userId: ALICE_UID,
      dateKey: "2026-12-26",
      entryType: "IN",
      materialName: "White Sugar",
      materialNameLower: "white sugar",
      materialCategory: "Sugar & Sweetener",
      materialSize: "",
      materialNature: "UNCOUNTABLE",
      lowStockThreshold: 10,
      sourceType: "MANUAL",
      sourceId: "",
      quantity: 50,
      unit: "kg",
      unitCost: 130,
      totalCost: 6500,
      paidAmount: 6500,
      createdAt: now,
      updatedAt: now,
    })
  );

  // 2. Daily Production allows linking UNCOUNTABLE raw materials (5g * 10000 = 50 kg OUT)
  const dpBatch = aliceDb.batch();
  dpBatch.set(
    aliceDb.doc(`users/${ALICE_UID}/dailyProductions/dp_sugar_1`),
    validDailyProductionPayload(ALICE_UID, {
      brandType: "Non Branded",
      customerName: "",
      customerNameLower: "",
      itemName: "White Sugar Sachet",
      itemNameLower: "white sugar sachet",
      producedQty: 10000,
      unit: "pcs",
      rawMaterialLinks: [
        {
          materialName: "White Sugar",
          materialUnit: "kg",
          materialNature: "UNCOUNTABLE",
          qtyPerPiece: 5,
          inputUnit: "g",
          deductedQty: 50,
          outEntryId: "rm_auto_dp_sugar_1",
        },
      ],
      linkedRawMaterialIds: ["rm_auto_dp_sugar_1"],
    })
  );
  dpBatch.set(aliceDb.doc(`users/${ALICE_UID}/rawMaterialEntries/rm_auto_dp_sugar_1`), {
    userId: ALICE_UID,
    dateKey: "2026-12-26",
    entryType: "OUT",
    materialName: "White Sugar",
    materialNameLower: "white sugar",
    materialNature: "UNCOUNTABLE",
    sourceType: "DAILY_PRODUCTION",
    sourceId: "dp_sugar_1",
    quantity: 50,
    unit: "kg",
    unitCost: 130,
    totalCost: 6500,
    paidAmount: 0,
    usedFor: "White Sugar Sachet (10000 pcs)",
    createdAt: now,
    updatedAt: now,
  });
  await assertSucceeds(dpBatch.commit());

  // 3. Daily Production REJECTS linking COUNTABLE raw materials
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/dailyProductions/dp_bad_countable`).set(
      validDailyProductionPayload(ALICE_UID, {
        itemName: "Coffee Cup Pack",
        itemNameLower: "coffee cup pack",
        rawMaterialLinks: [
          {
            materialName: "Paper Cup",
            materialUnit: "pcs",
            materialNature: "COUNTABLE",
            qtyPerPiece: 1,
            inputUnit: "pcs",
            deductedQty: 100,
            outEntryId: "rm_out_bad_dp",
          },
        ],
      })
    )
  );

  // 4. QC Record allows linking COUNTABLE raw materials (1 pc straw per passed piece)
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/qcRecords/qc_cup_1`).set({
      userId: ALICE_UID,
      dateKey: "2026-12-26",
      customerName: "",
      customerNameLower: "",
      itemName: "Paper Cup Set",
      itemNameLower: "paper cup set",
      brandType: "Non Branded",
      qcPassedQty: 500,
      packedQty: 500,
      rejectedQty: 0,
      dispatchedQty: 0,
      unit: "pcs",
      rawMaterialLinks: [
        {
          materialName: "Straw",
          materialUnit: "pcs",
          materialNature: "COUNTABLE",
          qtyPerPiece: 1,
          inputUnit: "pcs",
          deductedQty: 500,
          outEntryId: "rm_auto_qc_cup_1",
        },
      ],
      linkedRawMaterialIds: ["rm_auto_qc_cup_1"],
      createdAt: now,
      updatedAt: now,
    })
  );

  // 5. QC Record REJECTS linking UNCOUNTABLE raw materials
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/qcRecords/qc_bad_uncountable`).set({
      userId: ALICE_UID,
      dateKey: "2026-12-26",
      customerName: "",
      customerNameLower: "",
      itemName: "Sugar Pack",
      itemNameLower: "sugar pack",
      brandType: "Non Branded",
      qcPassedQty: 100,
      packedQty: 100,
      rejectedQty: 0,
      dispatchedQty: 0,
      unit: "pcs",
      rawMaterialLinks: [
        {
          materialName: "White Sugar",
          materialUnit: "kg",
          materialNature: "UNCOUNTABLE",
          qtyPerPiece: 5,
          inputUnit: "g",
          deductedQty: 0.5,
          outEntryId: "rm_auto_qc_bad",
        },
      ],
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("deliveries support non-COD DUE/PARTIAL/PAID payment terms and multi-channel payment history", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 1000);
  const delivRef = aliceDb.doc(`users/${ALICE_UID}/deliveries/deliv_due_1`);

  await assertSucceeds(
    delivRef.set({
      userId: ALICE_UID,
      dateKey: "2026-12-26",
      orderId: "",
      productionId: "prod_1",
      dispatchNumber: 1,
      totalDispatchedQty: 100,
      customerName: "Dhaka Cafe",
      customerPhone: "01711223344",
      deliveryAddress: "Dhanmondi 27",
      itemsSummary: "100 pcs Sugar Tube",
      deliveryMedia: "RIDER",
      driverName: "Karim",
      vehicleNote: "Van",
      companyChallanNo: "CH-55",
      deliveryAmount: 5000,
      paymentTerm: "DUE",
      paidAmount: 0,
      dueAmount: 5000,
      codAmount: 0,
      deliveryFee: 100,
      notes: "Baki delivery",
      status: "DELIVERED",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Partial payment via Bank Transfer
  await assertSucceeds(
    delivRef.update({
      paymentTerm: "PARTIAL",
      paidAmount: 2000,
      dueAmount: 3000,
      codAmount: 0,
      lastPaidDate: "2026-12-27",
      lastPaymentMethod: "Bank Transfer",
      lastCollectedBy: "Owner",
      paymentHistory: [
        {
          amount: 2000,
          paidDate: "2026-12-27",
          paymentMethod: "Bank Transfer",
          collectedBy: "Owner",
          referenceNote: "City Bank TXN-881",
        },
      ],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Settle remaining via Mobile Banking (bKash)
  await assertSucceeds(
    delivRef.update({
      paymentTerm: "PAID",
      paidAmount: 5000,
      dueAmount: 0,
      codAmount: 0,
      lastPaidDate: "2026-12-28",
      lastPaymentMethod: "bKash (Mobile Banking)",
      lastCollectedBy: "Manager",
      paymentHistory: [
        {
          amount: 2000,
          paidDate: "2026-12-27",
          paymentMethod: "Bank Transfer",
          collectedBy: "Owner",
          referenceNote: "City Bank TXN-881",
        },
        {
          amount: 3000,
          paidDate: "2026-12-28",
          paymentMethod: "bKash (Mobile Banking)",
          collectedBy: "Manager",
          referenceNote: "TrxID BK-992",
        },
      ],
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Full delivery edit (branch 3) succeeds
  await assertSucceeds(
    delivRef.update({
      customerPhone: "01811223344",
      deliveryAddress: "Banani 11",
      companyChallanNo: "CH-55-REV",
      notes: "Updated full record",
      updatedAt: new Date(Date.now() - 150),
    })
  );

  // Invalid paymentTerm rejected
  await assertFails(
    delivRef.update({
      paymentTerm: "CREDIT_UNKNOWN",
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Orders, productions, and deliveries validate gift boolean cleanly", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const orderRef = aliceDb.doc(`users/${ALICE_UID}/orders/order_gift_valid`);
  await assertSucceeds(
    orderRef.set(
      validOrderPayload(ALICE_UID, {
        items: [
          {
            itemName: "Gift Spoon",
            itemSize: "",
            brandType: "Non Branded",
            quantity: 10,
            unit: "pcs",
            unitPrice: 0,
            lineTotal: 0,
            gift: true,
          },
        ],
        subtotalAmount: 0,
        totalAmount: 0,
        paidAmount: 0,
        paymentStatus: "UNPAID",
        lastPaidDate: "",
        lastPaymentMethod: "",
        lastCollectedBy: "",
        paymentHistory: [],
      })
    )
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/orders/order_gift_invalid`).set(
      validOrderPayload(ALICE_UID, {
        items: [
          {
            itemName: "Gift Spoon",
            itemSize: "",
            brandType: "Non Branded",
            quantity: 10,
            unit: "pcs",
            unitPrice: 0,
            lineTotal: 0,
            gift: "yes",
          },
        ],
      })
    )
  );

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/productions/prod_gift_valid`).set(
      validProductionPayload(ALICE_UID, {
        dateKey: "2026-12-27",
        productName: "Gift Spoon",
        items: [
          {
            itemName: "Gift Spoon",
            targetQty: 10,
            producedQty: 10,
            deliveredQty: 0,
            unit: "pcs",
            unitPrice: 0,
            gift: true,
          },
        ],
        targetQty: 10,
        producedQty: 10,
        deliveredQty: 0,
        unit: "pcs",
        status: "COMPLETED",
      })
    )
  );

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/deliveries/deliv_gift_valid`).set(
      validDeliveryPayload(ALICE_UID, {
        dateKey: "2026-12-27",
        customerName: "Rahim Traders",
        itemsSummary: "Gift Spoon (10 pcs • Gift)",
        items: [
          {
            itemName: "Gift Spoon",
            qty: 10,
            unit: "pcs",
            unitPrice: 0,
            gift: true,
          },
        ],
        codAmount: 0,
        deliveryFee: 0,
        status: "OUT_FOR_DELIVERY",
      })
    )
  );
});

test("Cheque number and person name fields validate cleanly on expenses, orders, and deliveries", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 1000);

  // 1. Cheque Expense create & update succeed; oversized chequeNumber (> 60) or chequePersonName (> 80) fail
  const expChequeRef = aliceDb.doc(`users/${ALICE_UID}/expenses/exp_cheque_1`);
  await assertSucceeds(
    expChequeRef.set(
      validExpensePayload(ALICE_UID, {
        paymentMethod: "Cheque",
        chequeNumber: "CHQ-884120",
        chequePersonName: "Tariqul Islam",
        notes: "Paper mill supplier cheque",
      })
    )
  );
  await assertSucceeds(
    expChequeRef.update({
      dateKey: "2026-12-28",
      category: "Raw Material",
      title: "Kraft Paper Purchase",
      amount: 5500,
      paymentMethod: "Cheque",
      chequeNumber: "CHQ-884121",
      chequePersonName: "Kamrul Hasan",
      notes: "Corrected cheque",
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/expenses/exp_cheque_bad_num`).set(
      validExpensePayload(ALICE_UID, {
        paymentMethod: "Cheque",
        chequeNumber: "C".repeat(65),
        chequePersonName: "Tariqul Islam",
      })
    )
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/expenses/exp_cheque_bad_person`).set(
      validExpensePayload(ALICE_UID, {
        paymentMethod: "Cheque",
        chequeNumber: "CHQ-101",
        chequePersonName: "P".repeat(85),
      })
    )
  );

  // 2. Cheque Order create & due collection update succeed; oversized fields fail
  const orderChequeRef = aliceDb.doc(`users/${ALICE_UID}/orders/order_cheque_1`);
  await assertSucceeds(
    orderChequeRef.set(
      validOrderPayload(ALICE_UID, {
        lastPaymentMethod: "Cheque",
        lastCollectedBy: "Owner",
        lastChequeNumber: "CHQ-5001",
        lastChequePersonName: "Naimur Rahman",
        paymentHistory: [
          {
            amount: 1000,
            paidDate: "2026-12-18",
            paymentMethod: "Cheque",
            collectedBy: "Owner",
            referenceNote: "Cheque #CHQ-5001 • Advance payment",
            chequeNumber: "CHQ-5001",
            chequePersonName: "Naimur Rahman",
          },
        ],
      })
    )
  );
  await assertSucceeds(
    orderChequeRef.update({
      paymentStatus: "PAID",
      paidAmount: 3000,
      lastPaidDate: "2026-12-28",
      lastPaymentMethod: "Cheque",
      lastCollectedBy: "Accounts",
      lastChequeNumber: "CHQ-5002",
      lastChequePersonName: "Sajid Ahmed",
      paymentHistory: [
        {
          amount: 1000,
          paidDate: "2026-12-18",
          paymentMethod: "Cheque",
          collectedBy: "Owner",
          referenceNote: "Cheque #CHQ-5001 • Advance payment",
          chequeNumber: "CHQ-5001",
          chequePersonName: "Naimur Rahman",
        },
        {
          amount: 2000,
          paidDate: "2026-12-28",
          paymentMethod: "Cheque",
          collectedBy: "Accounts",
          referenceNote: "Cheque #CHQ-5002 • Final balance",
          chequeNumber: "CHQ-5002",
          chequePersonName: "Sajid Ahmed",
        },
      ],
      updatedAt: new Date(Date.now() - 300),
    })
  );
  await assertFails(
    orderChequeRef.update({
      paymentStatus: "PAID",
      paidAmount: 3000,
      lastPaidDate: "2026-12-28",
      lastPaymentMethod: "Cheque",
      lastCollectedBy: "Accounts",
      lastChequeNumber: "C".repeat(65),
      lastChequePersonName: "Sajid Ahmed",
      paymentHistory: [
        {
          amount: 3000,
          paidDate: "2026-12-28",
          paymentMethod: "Cheque",
          collectedBy: "Accounts",
          referenceNote: "Cheque",
          chequeNumber: "C".repeat(65),
          chequePersonName: "Sajid Ahmed",
        },
      ],
      updatedAt: new Date(Date.now() - 250),
    })
  );

  // 3. Cheque Delivery create & due collection update succeed; oversized lastChequePersonName fails
  const delivChequeRef = aliceDb.doc(`users/${ALICE_UID}/deliveries/deliv_cheque_1`);
  await assertSucceeds(
    delivChequeRef.set(
      validDeliveryPayload(ALICE_UID, {
        orderId: "",
        paymentTerm: "PARTIAL",
        paidAmount: 1000,
        dueAmount: 1400,
        codAmount: 0,
        lastPaidDate: "2026-12-27",
        lastPaymentMethod: "Cheque",
        lastCollectedBy: "Rafiq",
        lastChequeNumber: "CHQ-9001",
        lastChequePersonName: "Jamal Uddin",
        paymentHistory: [
          {
            amount: 1000,
            paidDate: "2026-12-27",
            paymentMethod: "Cheque",
            collectedBy: "Rafiq",
            referenceNote: "Cheque #CHQ-9001 • Paid at dispatch",
            chequeNumber: "CHQ-9001",
            chequePersonName: "Jamal Uddin",
          },
        ],
      })
    )
  );
  await assertSucceeds(
    delivChequeRef.update({
      paymentTerm: "PAID",
      paidAmount: 2400,
      dueAmount: 0,
      codAmount: 0,
      lastPaidDate: "2026-12-28",
      lastPaymentMethod: "Cheque",
      lastCollectedBy: "Mehedi",
      lastChequeNumber: "CHQ-9002",
      lastChequePersonName: "Faruk Hossain",
      paymentHistory: [
        {
          amount: 1000,
          paidDate: "2026-12-27",
          paymentMethod: "Cheque",
          collectedBy: "Rafiq",
          referenceNote: "Cheque #CHQ-9001 • Paid at dispatch",
          chequeNumber: "CHQ-9001",
          chequePersonName: "Jamal Uddin",
        },
        {
          amount: 1400,
          paidDate: "2026-12-28",
          paymentMethod: "Cheque",
          collectedBy: "Mehedi",
          referenceNote: "Cheque #CHQ-9002 • Final due",
          chequeNumber: "CHQ-9002",
          chequePersonName: "Faruk Hossain",
        },
      ],
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(
    delivChequeRef.update({
      paymentTerm: "PAID",
      paidAmount: 2400,
      dueAmount: 0,
      codAmount: 0,
      lastPaidDate: "2026-12-28",
      lastPaymentMethod: "Cheque",
      lastCollectedBy: "Mehedi",
      lastChequeNumber: "CHQ-9003",
      lastChequePersonName: "F".repeat(85),
      paymentHistory: [
        {
          amount: 2400,
          paidDate: "2026-12-28",
          paymentMethod: "Cheque",
          collectedBy: "Mehedi",
          referenceNote: "Cheque #CHQ-9003",
          chequeNumber: "CHQ-9003",
          chequePersonName: "F".repeat(85),
        },
      ],
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Dec 2026 rawMaterialLinks and linkedRawMaterialIds validate cleanly across items, orders, productions, and AUTO-DEC26 OUT entries", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 1000);
  const sampleLinks = [
    {
      materialName: "White Sugar",
      materialUnit: "kg",
      materialNature: "UNCOUNTABLE",
      qtyPerPiece: 5,
      inputUnit: "g",
    },
    {
      materialName: "Paper Cup",
      materialUnit: "pcs",
      materialNature: "COUNTABLE",
      qtyPerPiece: 1,
      inputUnit: "pcs",
    },
  ];

  // 1. SavedItem accepts optional rawMaterialLinks on create & update
  const itemRef = aliceDb.doc(`users/${ALICE_UID}/items/item_dec26_1`);
  await assertSucceeds(
    itemRef.set(validSavedItemPayload(ALICE_UID, { rawMaterialLinks: sampleLinks }))
  );
  await assertSucceeds(
    itemRef.update({
      rawMaterialLinks: sampleLinks.slice(0, 1),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject invalid materialNature in SavedItem rawMaterialLinks
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/items/item_dec26_bad`).set(
      validSavedItemPayload(ALICE_UID, {
        rawMaterialLinks: [
          {
            materialName: "White Sugar",
            materialUnit: "kg",
            materialNature: "INVALID_NATURE",
            qtyPerPiece: 5,
            inputUnit: "g",
          },
        ],
      })
    )
  );

  // 2. Order & Production accept mixed UNCOUNTABLE + COUNTABLE rawMaterialLinks + linkedRawMaterialIds
  const orderRef = aliceDb.doc(`users/${ALICE_UID}/orders/order_dec26_1`);
  await assertSucceeds(
    orderRef.set(
      validOrderPayload(ALICE_UID, {
        dateKey: "2026-12-15",
        items: [
          {
            itemName: "Sugar Cup",
            itemSize: "Standard",
            brandType: "Non Branded",
            quantity: 100,
            unit: "pcs",
            unitPrice: 10,
            lineTotal: 1000,
            rawMaterialLinks: sampleLinks,
          },
        ],
      })
    )
  );

  const prodRef = aliceDb.doc(`users/${ALICE_UID}/productions/prod_dec26_1`);
  await assertSucceeds(
    prodRef.set(
      validProductionPayload(ALICE_UID, {
        dateKey: "2026-12-15",
        orderId: "order_dec26_1",
        productName: "Sugar Cup",
        targetQty: 100,
        producedQty: 50,
        unit: "pcs",
        rawMaterialLinks: sampleLinks,
        linkedRawMaterialIds: [
          "auto_dec26_prod_dec26_1_1111aaaa",
          "auto_dec26_prod_dec26_1_2222bbbb",
        ],
        items: [
          {
            itemName: "Sugar Cup",
            itemSize: "Standard",
            brandType: "Non Branded",
            targetQty: 100,
            producedQty: 50,
            deliveredQty: 0,
            unit: "pcs",
            unitPrice: 10,
            rawMaterialLinks: sampleLinks,
          },
        ],
      })
    )
  );

  // Update linkedRawMaterialIds and rawMaterialEntries AUTO-DEC26 OUT batch together
  const batch = aliceDb.batch();
  batch.set(
    aliceDb.doc(`users/${ALICE_UID}/rawMaterialEntries/auto_dec26_prod_dec26_1_1111aaaa`),
    {
      userId: ALICE_UID,
      dateKey: "2026-12-15",
      entryType: "OUT",
      materialName: "White Sugar",
      materialNameLower: "white sugar",
      materialCategory: "",
      materialSize: "",
      materialNature: "UNCOUNTABLE",
      sourceType: "DAILY_PRODUCTION",
      sourceId: "prod_dec26_1",
      quantity: 0.25,
      unit: "kg",
      unitCost: 120,
      totalCost: 30,
      paidAmount: 0,
      supplierName: "",
      referenceNo: "AUTO-DEC26",
      usedFor: "Dec26 Prod: Sugar Cup (50 pcs)",
      notes: "Sugar Cup: 5 g/pcs × 50",
      createdAt: now,
      updatedAt: now,
    }
  );
  batch.update(prodRef, {
    producedQty: 80,
    linkedRawMaterialIds: ["auto_dec26_prod_dec26_1_1111aaaa"],
    updatedAt: new Date(Date.now() - 300),
  });
  await assertSucceeds(batch.commit());
});

