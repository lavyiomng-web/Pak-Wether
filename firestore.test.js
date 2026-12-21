const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_user_123";
const BOB_UID = "bob_user_456";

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

test("Unauthenticated user cannot read or write preferences or pinned cities", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      selectedCityId: "islamabad",
      temperatureUnit: "CELSIUS",
      windUnit: "KMH",
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("pinnedCities").get());
});

test("Owner can create, read, and partially update preferences while immutable fields stay locked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Ayesha",
      selectedCityId: "islamabad",
      temperatureUnit: "CELSIUS",
      windUnit: "KMH",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      selectedCityId: "lahore",
      temperatureUnit: "FAHRENHEIT",
      updatedAt: updated,
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: updated,
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: updated,
      updatedAt: updated,
    })
  );

  // Reject invalid enum
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      temperatureUnit: "KELVIN",
      updatedAt: updated,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      selectedCityId: "karachi",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Owner can create, list, update, and delete pinned cities without storing id field", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // List empty subcollection succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("pinnedCities").get()
  );

  // Valid Kotlin create payload (no @DocumentId id field)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("pinnedCities").doc("skardu").set({
      userId: ALICE_UID,
      cityName: "Skardu",
      urduName: "سکردو",
      province: "GB & AJK",
      latitude: 35.2971,
      longitude: 75.6333,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject unexpected id key
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("pinnedCities").doc("murree").set({
      id: "murree",
      userId: ALICE_UID,
      cityName: "Murree",
      province: "Punjab",
      latitude: 33.907,
      longitude: 73.3943,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject out-of-range latitude
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("pinnedCities").doc("bad_city").set({
      userId: ALICE_UID,
      cityName: "Invalid",
      province: "Punjab",
      latitude: 120.0,
      longitude: 73.0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Delete succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("pinnedCities").doc("skardu").delete()
  );
});

test("Cross-user isolation blocks reading or mutating another user's data", async () => {
  const created = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      selectedCityId: "karachi",
      temperatureUnit: "CELSIUS",
      windUnit: "KMH",
      createdAt: created,
      updatedAt: created,
    });
    await db.collection("users").doc(BOB_UID).collection("pinnedCities").doc("gwadar").set({
      userId: BOB_UID,
      cityName: "Gwadar",
      province: "Balochistan",
      latitude: 25.1264,
      longitude: 62.3225,
      createdAt: created,
      updatedAt: created,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).update({ selectedCityId: "lahore" }));
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("pinnedCities").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("pinnedCities").doc("gwadar").delete());
});
