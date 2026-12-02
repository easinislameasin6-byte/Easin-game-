const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_yasin_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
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

test("Unauthenticated user cannot read or write user profiles or town saves", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "Hacker",
      email: "hack@example.com",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("town_saves").doc("primary").get()
  );
});

test("Authenticated owner can create, partial-update, list, and read profile and town save", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "ইয়াসিন ইসলাম",
      email: "yasin@example.com",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "ইয়াসিন আহমেদ",
      email: "yasin@example.com",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("town_saves").doc("primary").set({
      userId: ALICE_UID,
      payloadJson: "{\"portfolio\":{\"cash\":50000}}",
      cash: 50000,
      day: 1,
      population: 10,
      structuresCount: 22,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("town_saves").doc("primary").update({
      payloadJson: "{\"portfolio\":{\"cash\":65000}}",
      cash: 65000,
      day: 2,
      population: 11,
      structuresCount: 23,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("town_saves").get()
  );
});

test("Authenticated user cannot read or overwrite another user's profile or town save", async () => {
  const created = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const adminDb = context.firestore();
    await adminDb.collection("users").doc(BOB_UID).set({
      uid: BOB_UID,
      displayName: "Bob",
      email: "bob@example.com",
      createdAt: created,
      updatedAt: created,
    });
    await adminDb.collection("users").doc(BOB_UID).collection("town_saves").doc("primary").set({
      userId: BOB_UID,
      payloadJson: "{\"portfolio\":{\"cash\":90000}}",
      cash: 90000,
      day: 5,
      population: 14,
      structuresCount: 25,
      createdAt: created,
      updatedAt: created,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("town_saves").doc("primary").get()
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("town_saves").doc("primary").update({
      cash: 0,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Rejects immutable createdAt mutation, extra id field, negative cash, and future timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("town_saves").doc("primary").set({
      userId: ALICE_UID,
      payloadJson: "{\"ok\":true}",
      cash: 50000,
      day: 1,
      population: 10,
      structuresCount: 22,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Immutable createdAt mutation must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("town_saves").doc("primary").update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Extra @DocumentId 'id' field must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("town_saves").doc("slot_2").set({
      id: "slot_2",
      userId: ALICE_UID,
      payloadJson: "{\"ok\":true}",
      cash: 50000,
      day: 1,
      population: 10,
      structuresCount: 22,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Negative cash must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("town_saves").doc("slot_3").set({
      userId: ALICE_UID,
      payloadJson: "{\"ok\":true}",
      cash: -50,
      day: 1,
      population: 10,
      structuresCount: 22,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Future timestamp must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("town_saves").doc("slot_4").set({
      userId: ALICE_UID,
      payloadJson: "{\"ok\":true}",
      cash: 100,
      day: 1,
      population: 10,
      structuresCount: 22,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});
