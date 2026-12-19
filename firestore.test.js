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

function validOrderPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    dateKey: "2026-12-18",
    customerName: "Rahim Traders",
    customerPhone: "01711000111",
    itemName: "Artisan Bakery Box",
    quantity: 25,
    unit: "box",
    unitPrice: 120,
    totalAmount: 3000,
    deliveryAddress: "House 12, Road 4, Banani",
    notes: "Morning batch",
    status: "PENDING",
    paymentStatus: "UNPAID",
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
    productName: "Artisan Bakery Box",
    batchCode: "B-2026-01",
    targetQty: 50,
    producedQty: 20,
    unit: "box",
    shiftOrLine: "Morning Line A",
    supervisor: "Karim",
    rawMaterialNotes: "Flour & butter checked",
    status: "IN_PROGRESS",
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
    customerName: "Rahim Traders",
    customerPhone: "01711000111",
    deliveryAddress: "House 12, Road 4, Banani",
    itemsSummary: "25 box Artisan Bakery Box",
    driverName: "Sajid",
    vehicleNote: "Van #03",
    codAmount: 3000,
    deliveryFee: 150,
    notes: "Call before arrival",
    status: "PENDING",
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

test("Unauthenticated access is denied across orders, productions, and deliveries", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/orders`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/productions`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/deliveries`).get());
  await assertFails(
    unauthDb.doc(`users/${ALICE_UID}/orders/order_1`).set(validOrderPayload(ALICE_UID))
  );
});

test("Cross-user isolation: Bob cannot read or write Alice's orders, productions, or deliveries", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.doc(`users/${ALICE_UID}/orders/o1`).set(validOrderPayload(ALICE_UID));
    await db.doc(`users/${ALICE_UID}/productions/p1`).set(validProductionPayload(ALICE_UID));
    await db.doc(`users/${ALICE_UID}/deliveries/d1`).set(validDeliveryPayload(ALICE_UID));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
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

test("Owner order CRUD: valid Kotlin-aligned payloads succeed; ghost fields, bad dates, and cancelled edits fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const orderRef = aliceDb.doc(`users/${ALICE_UID}/orders/order_1`);

  // Create succeeds
  await assertSucceeds(orderRef.set(validOrderPayload(ALICE_UID)));

  // List query matching repository: orderBy dateKey / createdAt
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/orders`).where("dateKey", "==", "2026-12-18").get()
  );

  // Quick status update succeeds
  await assertSucceeds(
    orderRef.update({
      status: "READY",
      paymentStatus: "PARTIAL",
      updatedAt: new Date(Date.now() - 500),
    })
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

  // Invalid dateKey format rejected
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/orders/order_4`).set(
      validOrderPayload(ALICE_UID, { dateKey: "18-12-2026" })
    )
  );

  // Immutable createdAt mutation rejected
  await assertFails(
    orderRef.update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Cancel order, then verify terminal lock blocks further updates
  await assertSucceeds(
    orderRef.update({
      status: "CANCELLED",
      paymentStatus: "UNPAID",
      updatedAt: new Date(Date.now() - 300),
    })
  );
  await assertFails(
    orderRef.update({
      status: "PENDING",
      paymentStatus: "PAID",
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Owner production & delivery CRUD: valid payloads and partial updates succeed; invalid bounds fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const prodRef = aliceDb.doc(`users/${ALICE_UID}/productions/prod_1`);
  const delivRef = aliceDb.doc(`users/${ALICE_UID}/deliveries/deliv_1`);

  await assertSucceeds(prodRef.set(validProductionPayload(ALICE_UID)));
  await assertSucceeds(
    prodRef.update({
      producedQty: 50,
      status: "COMPLETED",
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
    delivRef.update({
      status: "DELIVERED",
      notes: "Signed by manager",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/deliveries/deliv_bad`).set(
      validDeliveryPayload(ALICE_UID, { deliveryAddress: "" })
    )
  );
});
