const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const AUTHORIZED_EMAIL = "mamadibalaundry@gmail.com";
const OTHER_EMAIL = "intruder@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function ownerDb() {
  return testEnv.authenticatedContext("owner_uid", {
    email: AUTHORIZED_EMAIL,
    email_verified: true,
  }).firestore();
}

function unverifiedOwnerDb() {
  return testEnv.authenticatedContext("owner_spoof", {
    email: AUTHORIZED_EMAIL,
    email_verified: false,
  }).firestore();
}

function intruderDb() {
  return testEnv.authenticatedContext("intruder_uid", {
    email: OTHER_EMAIL,
    email_verified: true,
  }).firestore();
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated user denied on all collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("customers").get());
  await assertFails(unauth.collection("services").get());
  await assertFails(unauth.collection("transactions").get());
  await assertFails(unauth.collection("expenses").get());
  await assertFails(unauth.collection("settings").get());
  await assertFails(unauth.collection("counters").get());
});

test("Unauthorized Google account and unverified email spoof denied", async () => {
  const now = new Date(Date.now() - 1000);
  const intruder = intruderDb();
  const spoof = unverifiedOwnerDb();
  const payload = {
    customerId: "cust_001",
    name: "Budi",
    whatsapp: "08123456789",
    memberNumber: "MEM-001",
    address: "Panunggangan Utara",
    registeredAt: now,
    updatedAt: now,
  };
  await assertFails(intruder.collection("customers").doc("cust_001").set(payload));
  await assertFails(intruder.collection("customers").get());
  await assertFails(spoof.collection("customers").doc("cust_001").set(payload));
  await assertFails(spoof.collection("customers").get());
});

test("Authorized cashier can CRUD customers, services, and expenses with valid schema", async () => {
  const db = ownerDb();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(db.collection("customers").doc("cust_001").set({
    customerId: "cust_001",
    name: "Ibu Sari",
    whatsapp: "088224045550",
    memberNumber: "MDL-M001",
    address: "RT 7 RW 4 Panunggangan Utara",
    registeredAt: now,
    updatedAt: now,
  }));

  await assertSucceeds(db.collection("customers").doc("cust_001").update({
    address: "RT 7 RW 4 No. 12",
    updatedAt: new Date(Date.now() - 500),
  }));

  // Reject ghost field
  await assertFails(db.collection("customers").doc("cust_002").set({
    customerId: "cust_002",
    name: "Ghost",
    whatsapp: "08111",
    memberNumber: "MDL-M002",
    address: "Alamat",
    isAdmin: true,
    registeredAt: now,
    updatedAt: now,
  }));

  // Service create & update
  await assertSucceeds(db.collection("services").doc("L001").set({
    serviceId: "L001",
    name: "Cuci+Setrika Reguler",
    unit: "KG",
    price: 7000,
    active: true,
    createdAt: now,
    updatedAt: now,
  }));

  await assertSucceeds(db.collection("services").doc("L001").update({
    price: 7500,
    updatedAt: new Date(Date.now() - 500),
  }));

  // Expense create & update with optional category
  await assertSucceeds(db.collection("expenses").doc("exp_001").set({
    expenseId: "exp_001",
    date: "2026-12-28",
    itemName: "Deterjen Cair 5L",
    quantity: 2,
    unit: "Jerigen",
    totalPrice: 90000,
    category: "Deterjen",
    createdAt: now,
    updatedAt: now,
  }));

  await assertSucceeds(db.collection("expenses").doc("exp_001").update({
    totalPrice: 95000,
    category: "Pewangi",
    updatedAt: new Date(Date.now() - 500),
  }));

  // Reject future timestamp
  await assertFails(db.collection("expenses").doc("exp_future").set({
    expenseId: "exp_future",
    date: "2026-12-28",
    itemName: "Tampered",
    quantity: 1,
    unit: "PCS",
    totalPrice: 1000,
    createdAt: new Date(Date.now() + 60000),
    updatedAt: new Date(Date.now() + 60000),
  }));
});

test("Atomic counter increments strictly by +1 and prevents duplicate resets", async () => {
  const db = ownerDb();
  const now = new Date(Date.now() - 2000);
  await assertSucceeds(db.collection("counters").doc("261228").set({
    dateKey: "261228",
    lastSequence: 1,
    updatedAt: now,
  }));
  // Skipping sequence rejected
  await assertFails(db.collection("counters").doc("261228").update({
    lastSequence: 3,
    updatedAt: new Date(Date.now() - 500),
  }));
  // Valid +1 increment
  await assertSucceeds(db.collection("counters").doc("261228").update({
    lastSequence: 2,
    updatedAt: new Date(Date.now() - 500),
  }));
});

test("Transaction and TransactionDetail require atomic parent existence", async () => {
  const db = ownerDb();
  const now = new Date(Date.now() - 2000);

  // Orphan detail rejected
  await assertFails(db.collection("transactionDetails").doc("det_orphan").set({
    detailId: "det_orphan",
    transactionId: "tx_missing",
    serviceId: "L001",
    serviceName: "Cuci+Setrika Reguler",
    quantity: 3,
    unit: "KG",
    unitPrice: 7000,
    subtotal: 21000,
    createdAt: now,
  }));

  // Atomic batch write succeeds
  const batch = db.batch();
  batch.set(db.collection("transactions").doc("tx_001"), {
    transactionId: "tx_001",
    orderNumber: "MDL-261228-001",
    transactionDate: "2026-12-28",
    transactionTime: "09:15",
    customerId: "cust_001",
    customerName: "Ibu Sari",
    customerWhatsapp: "088224045550",
    subtotal: 21000,
    total: 21000,
    amountPaid: 21000,
    paymentMethod: "TUNAI",
    paymentStatus: "LUNAS",
    deliveryDate: "2026-12-30",
    notes: "Pisah pakaian putih",
    pieceCount: 10,
    discount: 1000,
    deliveryFee: 5000,
    expressFee: 2000,
    createdAt: now,
    updatedAt: now,
  });
  batch.set(db.collection("transactionDetails").doc("det_001"), {
    detailId: "det_001",
    transactionId: "tx_001",
    serviceId: "L001",
    serviceName: "Cuci+Setrika Reguler",
    quantity: 3,
    unit: "KG",
    unitPrice: 7000,
    subtotal: 21000,
    createdAt: now,
  });
  await assertSucceeds(batch.commit());

  // Updating payment status, totals, optional fields, and completed flag allowed; mutating orderNumber denied
  await assertSucceeds(db.collection("transactions").doc("tx_001").update({
    subtotal: 28000,
    total: 28000,
    paymentMethod: "QRIS",
    paymentStatus: "LUNAS",
    amountPaid: 28000,
    deliveryDate: "2026-12-31",
    notes: "Selesai sore",
    pieceCount: 12,
    discount: 0,
    deliveryFee: 0,
    expressFee: 0,
    completed: true,
    updatedAt: new Date(Date.now() - 500),
  }));
  await assertFails(db.collection("transactions").doc("tx_001").update({
    orderNumber: "MDL-261228-999",
    updatedAt: new Date(Date.now() - 500),
  }));
});

test("Settings documents enforce strict per-document schema", async () => {
  const db = ownerDb();
  const now = new Date(Date.now() - 2000);
  await assertSucceeds(db.collection("settings").doc("fontSettings").set({
    settingKey: "fontSettings",
    fontSize: "NORMAL",
    updatedAt: now,
  }));
  await assertFails(db.collection("settings").doc("fontSettings").update({
    fontSize: "GIGANTIC",
    updatedAt: new Date(Date.now() - 500),
  }));
  await assertSucceeds(db.collection("settings").doc("notificationSettings").set({
    settingKey: "notificationSettings",
    newOrder: true,
    toProcess: true,
    dueToday: true,
    late: true,
    paymentReceived: true,
    newExpense: false,
    dataSync: true,
    updatedAt: now,
  }));
  await assertSucceeds(db.collection("settings").doc("appSettings").set({
    settingKey: "appSettings",
    defaultDeliveryDays: 2,
    showChartByDefault: true,
    lastBackupAt: "",
    googleSheetUrl: "https://docs.google.com/spreadsheets/d/abc123/edit",
    enableOrderNotesAndPieces: true,
    enableQuickWaMessages: true,
    enableFullOrderEdit: true,
    enableReceivablesAndDp: true,
    enableDiscountDeliveryExpress: false,
    enableExpenseCategories: true,
    enableSyncIndicatorAndRefresh: true,
    enableSixSheetExport: true,
    enableThermalPrinter: true,
    enableDuplicateGuard: true,
    printerWidthMm: 80,
    updatedAt: now,
  }));
  await assertFails(db.collection("settings").doc("appSettings").update({
    printerWidthMm: 42,
    updatedAt: new Date(Date.now() - 500),
  }));
});

test("pinConfig and active devices enforce auth, strict schema, and immutable createdAt", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const intruder = intruderDb();
  const db = ownerDb();
  const now = new Date(Date.now() - 2000);

  await assertFails(unauth.collection("devices").get());
  await assertFails(intruder.collection("devices").get());
  await assertFails(unauth.collection("settings").doc("pinConfig").get());
  await assertFails(intruder.collection("settings").doc("pinConfig").set({
    settingKey: "pinConfig",
    enabled: true,
    salt: "c2FsdA==",
    hash: "aGFzaA==",
    updatedAt: now,
  }));

  await assertSucceeds(db.collection("settings").doc("pinConfig").set({
    settingKey: "pinConfig",
    enabled: true,
    salt: "c2FsdA==",
    hash: "aGFzaA==",
    updatedAt: now,
  }));
  await assertFails(db.collection("settings").doc("pinConfig").set({
    settingKey: "pinConfig",
    enabled: true,
    salt: "c2FsdA==",
    hash: "aGFzaA==",
    plaintextPin: "1234",
    updatedAt: now,
  }));

  await assertSucceeds(db.collection("devices").doc("dev_001").set({
    deviceId: "dev_001",
    label: "HP Mama (Redmi 9C)",
    model: "Xiaomi Redmi 9C",
    androidVersion: "Android 10",
    appVersion: "1.0",
    createdAt: now,
    lastActiveAt: now,
  }));
  await assertSucceeds(db.collection("devices").doc("dev_001").update({
    label: "HP Kasir Utama",
    lastActiveAt: new Date(Date.now() - 500),
  }));
  await assertFails(db.collection("devices").doc("dev_001").update({
    createdAt: new Date(Date.now() - 500),
    lastActiveAt: new Date(Date.now() - 500),
  }));
  await assertSucceeds(db.collection("devices").doc("dev_001").delete());
});

test("accessControl allows approved family/school emails while keeping admin edits owner-only", async () => {
  const owner = ownerDb();
  const child = testEnv.authenticatedContext("child_uid", {
    email: "Anak@Sekolah.sch.id",
    email_verified: true,
  }).firestore();
  const childUnverified = testEnv.authenticatedContext("child_spoof", {
    email: "anak@sekolah.sch.id",
    email_verified: false,
  }).firestore();
  const now = new Date(Date.now() - 2000);

  // Before allowlist, child is denied
  await assertFails(child.collection("customers").get());

  // Owner adds child email (stored lowercase)
  await assertSucceeds(owner.collection("settings").doc("accessControl").set({
    settingKey: "accessControl",
    allowedEmails: ["anak@sekolah.sch.id"],
    updatedAt: now,
  }));

  // Verified child email can now read/write cashier data and read accessControl
  await assertSucceeds(child.collection("settings").doc("accessControl").get());
  await assertSucceeds(child.collection("customers").get());
  await assertSucceeds(child.collection("devices").doc("dev_child").set({
    deviceId: "dev_child",
    label: "HP Anak",
    model: "Samsung A15",
    androidVersion: "Android 14",
    appVersion: "1.0",
    createdAt: now,
    lastActiveAt: now,
  }));

  // Child CANNOT edit allowedEmails list (owner-only!)
  await assertFails(child.collection("settings").doc("accessControl").update({
    allowedEmails: ["anak@sekolah.sch.id", "stranger@gmail.com"],
    updatedAt: new Date(Date.now() - 500),
  }));

  // Unverified spoof of child email is DENIED
  await assertFails(childUnverified.collection("customers").get());
});

test("accessRequests lets new verified user request access, hides list from non-owners, and lets owner approve/reject", async () => {
  const owner = ownerDb();
  const child = testEnv.authenticatedContext("child_uid_2", {
    email: "anak2@sekolah.sch.id",
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 2000);

  // Child submits PENDING request for own uid
  await assertSucceeds(child.collection("accessRequests").doc("child_uid_2").set({
    uid: "child_uid_2",
    email: "anak2@sekolah.sch.id",
    deviceModel: "Xiaomi Redmi Note",
    androidVersion: "Android 12",
    status: "PENDING",
    requestedAt: now,
    updatedAt: now,
  }));

  // Child CANNOT self-approve or list other requests
  await assertFails(child.collection("accessRequests").doc("child_uid_2").update({
    status: "APPROVED",
    updatedAt: new Date(Date.now() - 500),
  }));
  await assertFails(child.collection("accessRequests").get());

  // Child CAN watch own request status
  await assertSucceeds(child.collection("accessRequests").doc("child_uid_2").get());

  // Owner CAN list and approve request
  await assertSucceeds(owner.collection("accessRequests").get());
  await assertSucceeds(owner.collection("accessRequests").doc("child_uid_2").update({
    status: "APPROVED",
    updatedAt: new Date(Date.now() - 500),
  }));
});
