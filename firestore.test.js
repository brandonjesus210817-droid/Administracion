const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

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

function validProfilePayload(userId, overrides = {}) {
  const now = new Date(Date.now() - 1000);
  return {
    userId,
    shopName: "Taller CelFix Centro",
    phone: "555-1234",
    currency: "$",
    defaultWarrantyDays: 30,
    nextOrderNumber: 1,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validCustomerPayload(userId, overrides = {}) {
  const now = new Date(Date.now() - 1000);
  return {
    userId,
    name: "Carlos Mendoza",
    phone: "555-0192",
    email: "carlos@ejemplo.com",
    notes: "Cliente frecuente",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validOrderPayload(userId, overrides = {}) {
  const now = new Date(Date.now() - 1000);
  return {
    userId,
    folio: "ORD-0001",
    customerName: "Carlos Mendoza",
    customerPhone: "555-0192",
    brand: "Samsung",
    model: "Galaxy A54",
    color: "Negro",
    imei: "356938035643809",
    issue: "Pantalla rota sin imagen",
    status: "RECIBIDO",
    priority: "URGENTE",
    laborCost: 30.0,
    partsCost: 65.0,
    totalCost: 95.0,
    deposit: 25.0,
    warrantyDays: 30,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validPartPayload(userId, overrides = {}) {
  const now = new Date(Date.now() - 1000);
  return {
    userId,
    name: "Pantalla OLED Galaxy A54",
    category: "PANTALLAS",
    sku: "PAN-SAM-A54",
    compatibleModels: "SM-A546E, SM-A546B",
    quantity: 4,
    minStock: 2,
    costPrice: 42.5,
    salePrice: 75.0,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

test("Unauthenticated users cannot read or write any workshop collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID)));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("orders").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("customers").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("parts").get());
});

test("Cross-user isolation blocks Bob from reading or modifying Alice's workshop", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID));
    await db.collection("users").doc(ALICE_UID).collection("orders").doc("ord_1").set(validOrderPayload(ALICE_UID));
    await db.collection("users").doc(ALICE_UID).collection("customers").doc("cust_1").set(validCustomerPayload(ALICE_UID));
    await db.collection("users").doc(ALICE_UID).collection("parts").doc("part_1").set(validPartPayload(ALICE_UID));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("orders").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("orders").doc("ord_1").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("orders").doc("ord_1").update({ status: "CANCELADO" }));
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("customers").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("parts").doc("part_1").delete());
});

test("Workshop profile create, partial update, list denial, and immutable guards", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const profileRef = aliceDb.collection("users").doc(ALICE_UID);

  await assertFails(aliceDb.collection("users").get());
  await assertSucceeds(profileRef.set(validProfilePayload(ALICE_UID)));
  await assertSucceeds(profileRef.get());
  await assertSucceeds(
    profileRef.update({
      shopName: "CelFix Express",
      nextOrderNumber: 2,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cannot mutate createdAt or delete profile
  await assertFails(
    profileRef.update({
      createdAt: new Date(Date.now() - 200),
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(
    profileRef.update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(profileRef.delete());
});

test("Repair orders: create, list, status update, terminal lock, and validation bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ordersCol = aliceDb.collection("users").doc(ALICE_UID).collection("orders");

  // Empty list succeeds (no resource.data reference inside allow list)
  await assertSucceeds(ordersCol.get());

  // Valid create (no @DocumentId `id` field)
  await assertSucceeds(ordersCol.doc("ord_1").set(validOrderPayload(ALICE_UID)));

  // Reject ghost field `id`
  await assertFails(
    ordersCol.doc("ord_bad_id").set(validOrderPayload(ALICE_UID, { id: "ord_bad_id" }))
  );

  // Reject deposit > totalCost
  await assertFails(
    ordersCol.doc("ord_overpay").set(validOrderPayload(ALICE_UID, { deposit: 150.0, totalCost: 95.0 }))
  );

  // Reject future timestamp
  await assertFails(
    ordersCol.doc("ord_future").set(validOrderPayload(ALICE_UID, { updatedAt: new Date(Date.now() + 120000) }))
  );

  // Partial status update succeeds
  await assertSucceeds(
    ordersCol.doc("ord_1").update({
      status: "EN_REPARACION",
      diagnosis: "Flex OLED dañado",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cannot mutate immutable folio
  await assertFails(
    ordersCol.doc("ord_1").update({
      folio: "ORD-9999",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Transition to terminal ENTREGADO succeeds
  await assertSucceeds(
    ordersCol.doc("ord_1").update({
      status: "ENTREGADO",
      deposit: 95.0,
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // Once ENTREGADO, subsequent update is blocked by terminal state lock
  await assertFails(
    ordersCol.doc("ord_1").update({
      status: "EN_REPARACION",
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Owner may still delete if cleaning up records
  await assertSucceeds(ordersCol.doc("ord_1").delete());
});

test("Repair orders: frontPhoto and rearPhoto validation and update limits", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ordersCol = aliceDb.collection("users").doc(ALICE_UID).collection("orders");

  // Create with valid compressed Base64-like strings succeeds
  await assertSucceeds(
    ordersCol.doc("ord_photos").set(
      validOrderPayload(ALICE_UID, {
        frontPhoto: "/9j/4AAQSkZJRgABAQAAAQABAAD/",
        rearPhoto: "/9j/4AAQSkZJRgABAQAAAQABAAD/",
      })
    )
  );

  // Update photos succeeds while order is active
  await assertSucceeds(
    ordersCol.doc("ord_photos").update({
      frontPhoto: "/9j/updatedFront",
      rearPhoto: "",
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Oversized frontPhoto (> 200000 chars) rejected
  await assertFails(
    ordersCol.doc("ord_big_front").set(
      validOrderPayload(ALICE_UID, { frontPhoto: "A".repeat(200001) })
    )
  );

  // Oversized rearPhoto (> 200000 chars) rejected on update
  await assertFails(
    ordersCol.doc("ord_photos").update({
      rearPhoto: "B".repeat(200001),
      updatedAt: new Date(Date.now() - 300),
    })
  );
});

test("Customers & spare parts CRUD, validation, and stock updates", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const custCol = aliceDb.collection("users").doc(ALICE_UID).collection("customers");
  const partsCol = aliceDb.collection("users").doc(ALICE_UID).collection("parts");

  await assertSucceeds(custCol.get());
  await assertSucceeds(custCol.doc("cust_1").set(validCustomerPayload(ALICE_UID)));
  await assertSucceeds(
    custCol.doc("cust_1").update({
      phone: "555-9999",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(custCol.doc("cust_1").update({ userId: BOB_UID }));
  await assertSucceeds(custCol.doc("cust_1").delete());

  await assertSucceeds(partsCol.get());
  await assertSucceeds(partsCol.doc("part_1").set(validPartPayload(ALICE_UID)));
  await assertSucceeds(
    partsCol.doc("part_1").update({
      quantity: 3,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Negative quantity rejected
  await assertFails(
    partsCol.doc("part_1").update({
      quantity: -1,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Invalid category rejected
  await assertFails(
    partsCol.doc("part_bad").set(validPartPayload(ALICE_UID, { category: "INVALIDA" }))
  );
  // Valid subcategory create and update succeeds
  await assertSucceeds(
    partsCol.doc("part_sim").set(
      validPartPayload(ALICE_UID, {
        name: "Chip SIM Prepago",
        category: "ACCESORIOS",
        subcategory: "SIM",
      })
    )
  );
  await assertSucceeds(
    partsCol.doc("part_sim").update({
      subcategory: "CABLES",
      updatedAt: new Date(Date.now() - 300),
    })
  );
  await assertSucceeds(partsCol.doc("part_sim").delete());
  await assertSucceeds(partsCol.doc("part_1").delete());
});

test("POS sales: create, list, immutable update denial, cross-user isolation, and validation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const salesCol = aliceDb.collection("users").doc(ALICE_UID).collection("sales");
  const now = new Date(Date.now() - 500);

  const validSale = {
    userId: ALICE_UID,
    folio: "VTA-0001",
    items: [
      {
        partId: "part_sim",
        name: "Chip SIM Prepago",
        category: "ACCESORIOS",
        subcategory: "SIM",
        quantity: 2,
        unitPrice: 5.0,
        subtotal: 10.0,
      },
    ],
    itemCount: 2,
    totalAmount: 10.0,
    paymentMethod: "EFECTIVO",
    cashReceived: 20.0,
    changeDue: 10.0,
    customerName: "Mostrador",
    createdAt: now,
    updatedAt: now,
  };

  await assertSucceeds(salesCol.get());
  await assertSucceeds(salesCol.doc("sale_1").set(validSale));

  // Cross-user read/delete blocked
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("sales").doc("sale_1").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("sales").doc("sale_1").delete());

  // Sales ledger is immutable on update
  await assertFails(salesCol.doc("sale_1").update({ totalAmount: 1.0, updatedAt: new Date() }));

  // Invalid payment method rejected
  await assertFails(salesCol.doc("sale_bad_pm").set({ ...validSale, paymentMethod: "CRIPTO" }));

  // Empty items rejected
  await assertFails(salesCol.doc("sale_empty").set({ ...validSale, items: [] }));

  // Owner may delete record
  await assertSucceeds(salesCol.doc("sale_1").delete());
});

test("Suppliers CRUD, validation, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const suppliersCol = aliceDb.collection("users").doc(ALICE_UID).collection("suppliers");
  const now = new Date(Date.now() - 500);

  const validSupplier = {
    userId: ALICE_UID,
    name: "Distribuidora MovilPro",
    contactName: "Luis Hernández",
    phone: "555-8800",
    specialty: "Pantallas y cables",
    notes: "Entrega el mismo día",
    createdAt: now,
    updatedAt: now,
  };

  await assertSucceeds(suppliersCol.get());
  await assertSucceeds(suppliersCol.doc("sup_1").set(validSupplier));
  await assertSucceeds(
    suppliersCol.doc("sup_1").update({
      phone: "555-8811",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Cross-user access denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("suppliers").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("suppliers").doc("sup_1").delete());

  // Missing required name rejected
  await assertFails(
    suppliersCol.doc("sup_bad").set({ ...validSupplier, name: "" })
  );

  // Owner delete succeeds
  await assertSucceeds(suppliersCol.doc("sup_1").delete());
});
