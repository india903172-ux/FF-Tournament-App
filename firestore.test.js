const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_EMAIL = "india903172@gmail.com";
const ADMIN_UID = "admin_uid_1";
const ALICE_UID = "alice_uid_1";
const BOB_UID = "bob_uid_1";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function adminContext() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  });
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

test("Unauthenticated user: denied all reads and writes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("tournaments").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("app_config").doc("payment").get());
  await assertFails(
    unauthDb.collection("tournaments").doc("t1").set({
      title: "Fake",
    })
  );
});

test("Email spoofing: unverified admin email cannot perform admin actions", async () => {
  const spoofDb = testEnv
    .authenticatedContext("spoof_uid", {
      email: ADMIN_EMAIL,
      email_verified: false,
    })
    .firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(
    spoofDb.collection("app_config").doc("payment").set({
      upiId: "attacker@upi",
      merchantName: "Evil",
      qrSeed: "X",
      qrImageBase64: "",
      globalJoiningEnabled: true,
      updatedAt: now,
    })
  );
  await assertFails(spoofDb.collection("users").get());
});

test("Users: owner can create profile with 0 coins, cannot self-credit coins, cannot read other user", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Valid initial profile creation (matches Kotlin payload)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      phoneNumber: "9876543210",
      ffUid: "123456789",
      ffName: "AliceFF",
      walletCoins: 0,
      totalAddedCoins: 0,
      totalWinningsCoins: 0,
      profileCompleted: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject creating profile with pre-loaded coins
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      email: "bob@example.com",
      phoneNumber: "9999999999",
      ffUid: "987654321",
      ffName: "BobFF",
      walletCoins: 500,
      totalAddedCoins: 0,
      totalWinningsCoins: 0,
      profileCompleted: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject self-crediting coins on update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      walletCoins: 100,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Owner can read own profile and query own transactions even without email_verified claim
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertSucceeds(
    aliceDb.collection("wallet_transactions").where("userId", "==", ALICE_UID).get()
  );

  // Reject cross-user read and unfiltered user list by non-admin
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());

  // Admin can list all users
  await assertSucceeds(adminContext().firestore().collection("users").get());
});

test("Admin: add/edit/delete tournaments, edit UPI & QR, toggle joining, send broadcast notification", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 3000);

  // Admin sets live payment UPI & QR config
  await assertSucceeds(
    adminDb.collection("app_config").doc("payment").set({
      upiId: "owner.arena@okaxis",
      merchantName: "Free Fire Tournament",
      qrSeed: "TIGER-ARENA-QR-001",
      qrImageBase64: "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJ",
      globalJoiningEnabled: true,
      updatedAt: now,
    })
  );

  // Non-admin can read payment config to see UPI & QR, but cannot edit
  await assertSucceeds(aliceDb.collection("app_config").doc("payment").get());
  await assertFails(
    aliceDb.collection("app_config").doc("payment").update({
      upiId: "hacker@upi",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Admin creates tournament
  await assertSucceeds(
    adminDb.collection("tournaments").doc("tour_1").set({
      category: "BATTLE_ROYALE",
      title: "Bermuda Pro Solo",
      mapName: "Bermuda",
      entryCoins: 20,
      perKillCoins: 10,
      booyahCoins: 100,
      maxPlayers: 30,
      joinedCount: 0,
      scheduleText: "Today 8:00 PM",
      status: "UPCOMING",
      joiningEnabled: true,
      roomId: "",
      roomPassword: "",
      sortOrder: 1,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Non-admin cannot create, edit, or delete tournaments
  await assertFails(
    aliceDb.collection("tournaments").doc("tour_2").set({
      category: "LONE_WOLF",
      title: "Fake Match",
      mapName: "Iron Cage",
      entryCoins: 10,
      perKillCoins: 0,
      booyahCoins: 15,
      maxPlayers: 30,
      joinedCount: 0,
      scheduleText: "8 PM",
      status: "UPCOMING",
      joiningEnabled: true,
      roomId: "",
      roomPassword: "",
      sortOrder: 2,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(aliceDb.collection("tournaments").doc("tour_1").delete());

  // Admin edits tournament and toggles joining off/on
  await assertSucceeds(
    adminDb.collection("tournaments").doc("tour_1").update({
      title: "Bermuda Pro Solo Updated",
      mapName: "Purgatory",
      entryCoins: 25,
      joiningEnabled: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Admin sends broadcast push notification
  await assertSucceeds(
    adminDb.collection("notifications").doc("notif_1").set({
      title: "Match Update",
      message: "Bermuda Pro Solo starts at 8 PM!",
      roomId: "",
      roomPassword: "",
      broadcast: true,
      createdAt: now,
    })
  );

  // Non-admin can read broadcast notifications with filtered query, cannot write notifications
  await assertSucceeds(
    aliceDb.collection("notifications").where("broadcast", "==", true).get()
  );
  await assertFails(
    aliceDb.collection("notifications").doc("notif_2").set({
      title: "Spam",
      message: "Fake",
      roomId: "",
      roomPassword: "",
      broadcast: true,
      createdAt: now,
    })
  );

  // Admin deletes tournament
  await assertSucceeds(adminDb.collection("tournaments").doc("tour_1").delete());
});

test("Player joining: atomic registration + wallet debit + joinedCount increment, blocked when joining OFF", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("app_config").doc("payment").set({
      upiId: "owner@okaxis",
      merchantName: "Free Fire Tournament",
      qrSeed: "QR1",
      qrImageBase64: "",
      globalJoiningEnabled: false,
      updatedAt: now,
    });
    await db.collection("tournaments").doc("br_1").set({
      category: "BATTLE_ROYALE",
      title: "BR Solo #1",
      mapName: "Bermuda",
      entryCoins: 10,
      perKillCoins: 5,
      booyahCoins: 50,
      maxPlayers: 30,
      joinedCount: 0,
      scheduleText: "8 PM",
      status: "UPCOMING",
      joiningEnabled: true,
      roomId: "",
      roomPassword: "",
      sortOrder: 1,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      phoneNumber: "9876543210",
      ffUid: "111222333",
      ffName: "Alice",
      walletCoins: 50,
      totalAddedCoins: 50,
      totalWinningsCoins: 0,
      profileCompleted: true,
      createdAt: now,
      updatedAt: now,
    });
  });

  // Blocked while globalJoiningEnabled == false
  const regRef = aliceDb.collection("registrations").doc(`br_1_${ALICE_UID}`);
  await assertFails(
    regRef.set({
      tournamentId: "br_1",
      userId: ALICE_UID,
      playerName: "Alice",
      playerFfUid: "111222333",
      playerPhone: "9876543210",
      paymentMethod: "WALLET",
      utrRef: "",
      joinedAt: new Date(Date.now() - 1000),
    })
  );

  // Admin turns global joining ON
  await assertSucceeds(
    adminDb.collection("app_config").doc("payment").update({
      globalJoiningEnabled: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Atomic batch: debit wallet + create registration + increment joinedCount + log ENTRY_FEE tx
  const batch = aliceDb.batch();
  const ts = new Date(Date.now() - 500);
  batch.update(aliceDb.collection("users").doc(ALICE_UID), {
    walletCoins: 40,
    updatedAt: ts,
  });
  batch.set(regRef, {
    tournamentId: "br_1",
    userId: ALICE_UID,
    playerName: "Alice",
    playerFfUid: "111222333",
    playerPhone: "9876543210",
    paymentMethod: "WALLET",
    utrRef: "",
    joinedAt: ts,
  });
  batch.update(aliceDb.collection("tournaments").doc("br_1"), {
    joinedCount: 1,
    updatedAt: ts,
  });
  batch.set(aliceDb.collection("wallet_transactions").doc("tx_join_1"), {
    userId: ALICE_UID,
    userPhone: "9876543210",
    userName: "Alice",
    type: "ENTRY_FEE",
    amountCoins: 10,
    status: "COMPLETED",
    method: "Battle Royale",
    details: "Joined BR Solo #1",
    adminNote: "",
    tournamentId: "br_1",
    createdAt: ts,
    updatedAt: ts,
  });
  await assertSucceeds(batch.commit());

  // Filtered query succeeds, unfiltered fails for non-admin
  await assertSucceeds(
    aliceDb.collection("registrations").where("userId", "==", ALICE_UID).get()
  );
  await assertFails(aliceDb.collection("registrations").get());
  await assertSucceeds(
    aliceDb.collection("wallet_transactions").where("userId", "==", ALICE_UID).get()
  );
  await assertFails(aliceDb.collection("wallet_transactions").get());
});
