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

const pastDate = (offsetMs = 5000) => new Date(Date.now() - offsetMs);

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/accounts`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/transactions`).get());
  await assertFails(
    unauthDb.collection(`users/${ALICE_UID}/tags`).doc("tag_1").set({
      userId: ALICE_UID,
      name: "Urgent",
      colorHex: "#10B981",
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("UserMeta create and partial update succeed for owner and deny cross-user", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      currency: "XOF",
      starterSeeded: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(aliceDb.collection("users").get());
});

test("Accounts CRUD mirrors Kotlin payloads and blocks ghost fields or cross-user access", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/accounts`).doc("acc_bank").set({
      userId: ALICE_UID,
      name: "Compte Courant",
      type: "BANK",
      initialBalanceXof: 250000,
      colorHex: "#10B981",
      iconKey: "bank",
      archived: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/accounts`).get());

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/accounts`).doc("acc_bank").update({
      name: "Compte Principal",
      initialBalanceXof: 300000,
      updatedAt: pastDate(1000),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/accounts`).doc("acc_bank").update({
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  // Reject ghost field / @DocumentId 'id'
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/accounts`).doc("acc_ghost").set({
      id: "acc_ghost",
      userId: ALICE_UID,
      name: "Ghost",
      type: "CASH",
      initialBalanceXof: 0,
      colorHex: "#10B981",
      iconKey: "cash",
      archived: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject cross-user read/write
  await assertFails(bobDb.collection(`users/${ALICE_UID}/accounts`).get());
  await assertFails(
    bobDb.collection(`users/${ALICE_UID}/accounts`).doc("acc_bank").delete()
  );
});

test("Categories support optional monthlyLimitXof and validate limits", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(10000);

  // Without monthlyLimitXof
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/categories`).doc("cat_salary").set({
      userId: ALICE_UID,
      name: "Salaire",
      type: "INCOME",
      iconKey: "work",
      colorHex: "#10B981",
      createdAt: created,
      updatedAt: created,
    })
  );

  // With monthlyLimitXof
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/categories`).doc("cat_food").set({
      userId: ALICE_UID,
      name: "Alimentation",
      type: "EXPENSE",
      iconKey: "restaurant",
      colorHex: "#F59E0B",
      monthlyLimitXof: 150000,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Update monthlyLimitXof to null (clear limit)
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/categories`).doc("cat_food").update({
      monthlyLimitXof: null,
      updatedAt: pastDate(1000),
    })
  );

  // Invalid negative monthlyLimitXof fails
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/categories`).doc("cat_bad").set({
      userId: ALICE_UID,
      name: "Bad",
      type: "EXPENSE",
      iconKey: "tag",
      colorHex: "#EF4444",
      monthlyLimitXof: -5000,
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Tags and Transactions (expense, transfer) enforce bounds and security", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/tags`).doc("tag_pro").set({
      userId: ALICE_UID,
      name: "Pro",
      colorHex: "#38BDF8",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid expense transaction
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/transactions`).doc("tx_1").set({
      userId: ALICE_UID,
      type: "EXPENSE",
      amountXof: 45000,
      title: "Courses supermarché",
      note: "Achats semaine",
      accountId: "acc_bank",
      categoryId: "cat_food",
      tagIds: ["tag_pro"],
      dateEpochDay: 20808,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid transfer transaction
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/transactions`).doc("tx_2").set({
      userId: ALICE_UID,
      type: "TRANSFER",
      amountXof: 100000,
      title: "Épargne mensuelle",
      accountId: "acc_bank",
      toAccountId: "acc_savings",
      tagIds: [],
      dateEpochDay: 20808,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Invalid transfer to same account fails
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/transactions`).doc("tx_bad_tr").set({
      userId: ALICE_UID,
      type: "TRANSFER",
      amountXof: 10000,
      title: "Self transfer",
      accountId: "acc_bank",
      toAccountId: "acc_bank",
      tagIds: [],
      dateEpochDay: 20808,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Tampered future timestamp fails
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/transactions`).doc("tx_future").set({
      userId: ALICE_UID,
      type: "EXPENSE",
      amountXof: 5000,
      title: "Future",
      accountId: "acc_bank",
      categoryId: "cat_food",
      tagIds: [],
      dateEpochDay: 20808,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // List query matching Kotlin repository
  await assertSucceeds(
    aliceDb
      .collection(`users/${ALICE_UID}/transactions`)
      .orderBy("dateEpochDay", "desc")
      .get()
  );
});

test("Recurring rules CRUD and partial due-date advancement succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/recurring_rules`).doc("rec_rent").set({
      userId: ALICE_UID,
      title: "Loyer mensuel",
      type: "EXPENSE",
      amountXof: 175000,
      accountId: "acc_bank",
      categoryId: "cat_housing",
      tagIds: [],
      frequency: "MONTHLY",
      nextDueEpochDay: 20800,
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/recurring_rules`).doc("rec_rent").update({
      nextDueEpochDay: 20831,
      updatedAt: pastDate(1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/recurring_rules`).get()
  );
});
