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

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validSettingsPayload(ts) {
  return {
    themeMode: "DARK",
    accentId: "emerald",
    fontScale: 1.0,
    animationLevel: "FULL",
    hapticsEnabled: true,
    soundEnabled: true,
    voiceProvider: "GEMINI",
    voiceGender: "MALE",
    selectedVoiceId: "Charon",
    elevenLabsVoiceId: "21m00Tcm4TlvDq8ikWAM",
    elevenLabsModelId: "eleven_multilingual_v2",
    grokVoiceName: "Ara",
    hudPreset: "spider_core",
    hudBgHex: "#060e0c",
    hudGlowHex: "#2dd4bf",
    hudGlow2Hex: "#8b5cf6",
    hudRingHex: "#c8d2d7",
    hudVoiceHex: "#34d399",
    hudParticlesHex: "#5eead4",
    hudTextHex: "#fbbf24",
    hudSizeDp: 52.0,
    hudOpacity: 1.0,
    hudGlowIntensity: 0.45,
    hudSpeed: 1.0,
    hudShowStatusRing: true,
    hudShowBorder: false,
    hudShowOrbitalRings: false,
    hudRingCount: 2,
    hudRingThickness: 1.0,
    hudParticleDensity: 7,
    hudParticleBrightness: 0.6,
    updatedAt: ts,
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

test("Unauthenticated user cannot read or write any Spider AI data", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 2000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      assistantName: "Spider AI",
      onboardingComplete: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("messages").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("settings").doc("preferences").get());
});

test("Owner can create and partially update UserProfile; blocks spoofing and immutable edits", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      assistantName: "Spider AI",
      onboardingComplete: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update allowed fields
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice Stark",
      assistantName: "JARVIS",
      onboardingComplete: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Future",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Immutable createdAt mutation rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Ghost field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user read/write rejected
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ displayName: "Bob" }));
});

test("Owner can save and update UserSettings with valid bounds; rejects invalid theme/hex/bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 3000);
  const prefsRef = aliceDb.collection("users").doc(ALICE_UID).collection("settings").doc("preferences");

  await assertSucceeds(prefsRef.set(validSettingsPayload(ts)));
  await assertSucceeds(
    prefsRef.update({
      themeMode: "LIGHT",
      accentId: "violet",
      hudSizeDp: 64.0,
      hudShowOrbitalRings: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Invalid hex color rejected
  await assertFails(
    prefsRef.update({
      hudGlowHex: "not-a-hex",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Out-of-bounds fontScale rejected
  await assertFails(
    prefsRef.update({
      fontScale: 2.5,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Owner can create, list, hide, and delete ChatMessages; blocks extra id field and cross-user access", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);
  const messagesCol = aliceDb.collection("users").doc(ALICE_UID).collection("messages");

  // Empty list query succeeds (no resource.data reference in subcollection allow list)
  await assertSucceeds(messagesCol.orderBy("createdAt", "asc").get());

  // Valid create matching Kotlin Map payload (no @DocumentId id field, no null errorCode)
  await assertSucceeds(
    messagesCol.doc("msg_1").set({
      userId: ALICE_UID,
      role: "USER",
      content: "Hello Spider AI",
      provenance: "LOCAL",
      codeMode: false,
      draftMode: false,
      hiddenFlag: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Create with optional errorCode string succeeds
  await assertSucceeds(
    messagesCol.doc("msg_err").set({
      userId: ALICE_UID,
      role: "ASSISTANT",
      content: "Quota exceeded. Please retry.",
      provenance: "GEMINI",
      codeMode: false,
      draftMode: false,
      hiddenFlag: false,
      errorCode: "HTTP_429",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject unexpected @DocumentId `id` field
  await assertFails(
    messagesCol.doc("msg_bad_id").set({
      id: "msg_bad_id",
      userId: ALICE_UID,
      role: "USER",
      content: "Bad",
      provenance: "LOCAL",
      codeMode: false,
      draftMode: false,
      hiddenFlag: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Partial update to toggle hiddenFlag succeeds
  await assertSucceeds(
    messagesCol.doc("msg_1").update({
      hiddenFlag: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Immutable role change fails
  await assertFails(
    messagesCol.doc("msg_1").update({
      role: "ASSISTANT",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user list/read/delete denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("messages").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("messages").doc("msg_1").delete());

  // Owner delete succeeds
  await assertSucceeds(messagesCol.doc("msg_1").delete());
});
