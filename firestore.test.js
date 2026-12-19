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

test("Unauthenticated users cannot read or write any buddy collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("reminders").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("webhooks").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("reminders")
      .doc("rem_1")
      .set({
        userId: ALICE_UID,
        title: "Stretch shoulders",
        category: "BREAK",
        scheduledTimeText: "Every 45m",
        completed: false,
        intervalMinutes: 45,
        createdAt: now,
        updatedAt: now,
      })
  );
});

test("Owner can create, list, partially update, and delete reminders; invalid payloads fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const remRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("reminders")
    .doc("rem_1");

  await assertSucceeds(
    remRef.set({
      userId: ALICE_UID,
      title: "Drink water and rest eyes",
      category: "HYDRATE",
      scheduledTimeText: "Every 45m",
      completed: false,
      intervalMinutes: 45,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("reminders").get()
  );

  // Partial toggle completed update
  await assertSucceeds(
    remRef.update({
      completed: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    remRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field / @DocumentId id key
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("reminders")
      .doc("rem_ghost")
      .set({
        id: "rem_ghost",
        userId: ALICE_UID,
        title: "Ghost field test",
        category: "BREAK",
        scheduledTimeText: "10:00",
        completed: false,
        intervalMinutes: 0,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("reminders")
      .doc("rem_future")
      .set({
        userId: ALICE_UID,
        title: "Future test",
        category: "FOCUS",
        scheduledTimeText: "10:00",
        completed: false,
        intervalMinutes: 25,
        createdAt: new Date(Date.now() + 60000),
        updatedAt: new Date(Date.now() + 60000),
      })
  );

  await assertSucceeds(remRef.delete());
});

test("Owner can create, acknowledge, and delete webhook events; cross-user access denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 4000);
  const whRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("webhooks")
    .doc("wh_1");

  await assertSucceeds(
    whRef.set({
      userId: ALICE_UID,
      source: "GitHub Actions",
      message: "Build #42 passed! Ready for a quick coffee break?",
      mode: "BREAK",
      acknowledged: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    whRef.update({
      acknowledged: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject mutating webhook message
  await assertFails(
    whRef.update({
      message: "Tampered",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user isolation
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("webhooks")
      .doc("wh_1")
      .get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("webhooks").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("webhooks")
      .doc("wh_1")
      .update({ acknowledged: true, updatedAt: new Date(Date.now() - 500) })
  );
});

test("Owner can create and update desk_config settings within strict bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 3000);
  const settingsRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("settings")
    .doc("desk_config");

  await assertSucceeds(
    settingsRef.set({
      userId: ALICE_UID,
      buddyName: "Android Buddy",
      activeMode: "CODING",
      autoDetectMedia: true,
      keepScreenAwake: true,
      breakIntervalMinutes: 45,
      focusDurationMinutes: 25,
      webhookPort: 8765,
      webhookSecret: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    settingsRef.update({
      activeMode: "MUSIC",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject invalid port out of bounds
  await assertFails(
    settingsRef.update({
      webhookPort: 80,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
