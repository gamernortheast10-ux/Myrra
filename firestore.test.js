const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_vibelink_1";
const BOB_UID = "bob_vibelink_2";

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

test("Unauthenticated guests can browse public feeds only and fail on private collections and all writes", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const unauth = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("moments").doc("pub_1").set({
      userId: ALICE_UID,
      authorName: "Alice",
      authorVerified: true,
      caption: "Public showcase moment",
      seedTag: "#TechSeeds",
      visibility: "PUBLIC",
      likesCount: 2,
      commentsCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("moments").doc("priv_1").set({
      userId: ALICE_UID,
      authorName: "Alice",
      authorVerified: true,
      caption: "Private draft moment",
      seedTag: "#TechSeeds",
      visibility: "PRIVATE",
      likesCount: 0,
      commentsCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Guest read-only public feed succeeds; unfiltered or private reads fail
  await assertSucceeds(unauth.collection("moments").where("visibility", "==", "PUBLIC").get());
  await assertFails(unauth.collection("moments").doc("priv_1").get());
  await assertFails(unauth.collection("moments").get());

  // Private user collections strictly fail for guests
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("orders").where("buyerUserId", "==", ALICE_UID).get());
  await assertFails(unauth.collection("chat_threads").where("participantUids", "array-contains", ALICE_UID).get());

  // All guest writes (likes, posts, orders) strictly fail
  await assertFails(
    unauth.collection("moments").doc("pub_1").update({
      likesCount: 3,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    unauth.collection("moments").doc("guest_post").set({
      userId: "guest",
      authorName: "Guest",
      caption: "Blocked",
      seedTag: "#DailyMoment",
      visibility: "PUBLIC",
      likesCount: 0,
      commentsCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("UserProfile and PrivateContact enforce strict owner isolation and partial update parity", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      preferredLanguage: "English",
      darkModeEnabled: true,
      verifiedAdult: false,
      publicKeyFingerprint: "VL-KEY-992A",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cross-user read & write rejected
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      verifiedAdult: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Ghost field & createdAt mutation rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Valid partial update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredLanguage: "Bengali",
      verifiedAdult: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Private PII contact isolated to owner
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("private_contacts").doc("default").set({
      userId: ALICE_UID,
      fullName: "Alice Sen",
      phone: "+919876543210",
      street: "22 Park Street",
      city: "Kolkata",
      postalCode: "700016",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("private_contacts").get());
});

test("Moments, Live Streams, Reels, Products enforce filtered queries and valid payloads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("moments").doc("m_1").set({
      userId: ALICE_UID,
      authorName: "Alice",
      authorVerified: true,
      caption: "Hello from VibeLink!",
      seedTag: "#TechSeeds",
      visibility: "PUBLIC",
      likesCount: 0,
      commentsCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Unfiltered list must fail; filtered list succeeds
  await assertFails(bobDb.collection("moments").get());
  await assertSucceeds(bobDb.collection("moments").where("visibility", "==", "PUBLIC").get());

  // Bob can like public moment but cannot edit caption
  await assertSucceeds(
    bobDb.collection("moments").doc("m_1").update({
      likesCount: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    bobDb.collection("moments").doc("m_1").update({
      caption: "Hacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Live stream and translated comment
  await assertSucceeds(
    aliceDb.collection("live_streams").doc("live_1").set({
      hostUserId: ALICE_UID,
      hostName: "Alice Live",
      title: "Neon Audio Drop",
      category: "Tech",
      status: "LIVE",
      viewerCount: 12,
      gmvTotal: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("live_streams").doc("live_1").collection("comments").doc("c_1").set({
      authorId: BOB_UID,
      authorName: "Bob",
      streamStatus: "LIVE",
      originalText: "Love these headphones!",
      translatedText: "এই হেডফোনগুলো দারুণ!",
      sourceLang: "English",
      targetLang: "Bengali",
      createdAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    bobDb.collection("live_streams").doc("live_1").collection("comments").where("streamStatus", "==", "LIVE").get()
  );
});

test("Buddy Listings, 18+ Bookings, Orders, and E2EE Translated Chat enforce isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("buddy_listings").doc("b_1").set({
      ownerUserId: ALICE_UID,
      displayName: "Aria Duo",
      category: "GAMING",
      personaRole: "Valorant / BGMI Squad Buddy",
      hourlyRate: 12.0,
      verifiedAdult: true,
      status: "ACTIVE",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob books Alice's buddy listing
  await assertSucceeds(
    bobDb.collection("buddy_bookings").doc("bk_1").set({
      bookerUserId: BOB_UID,
      buddyOwnerId: ALICE_UID,
      buddyListingId: "b_1",
      buddyName: "Aria Duo",
      personaRole: "Valorant / BGMI Squad Buddy",
      hours: 2,
      totalAmount: 24.0,
      paymentMethod: "UPI Demo",
      status: "CONFIRMED",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(bobDb.collection("buddy_bookings").where("bookerUserId", "==", BOB_UID).get());
  await assertFails(bobDb.collection("buddy_bookings").get());

  // Orders PII isolated to buyer
  await assertSucceeds(
    bobDb.collection("orders").doc("ord_1").set({
      buyerUserId: BOB_UID,
      recipientName: "Bob Roy",
      phone: "+919900112233",
      deliveryAddress: "14 Salt Lake, Kolkata 700091",
      itemsSummary: "VibeANC Pro x1",
      totalAmount: 149.0,
      paymentMethod: "Card Demo",
      status: "PAID",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(aliceDb.collection("orders").doc("ord_1").get());
  await assertSucceeds(bobDb.collection("orders").where("buyerUserId", "==", BOB_UID).get());

  // E2EE + Translated chat thread scoped to participants
  await assertSucceeds(
    aliceDb.collection("chat_threads").doc("t_1").set({
      title: "Alice & Bob",
      participantUids: [ALICE_UID, BOB_UID],
      targetLanguage: "Bengali",
      lastMessagePreview: "হ্যালো!",
      e2eeFingerprint: "AES256-GCM-8F1C",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("chat_threads").doc("t_1").collection("messages").doc("msg_1").set({
      senderId: ALICE_UID,
      senderName: "Alice",
      participantUids: [ALICE_UID, BOB_UID],
      originalText: "Hello my friend!",
      translatedText: "হ্যালো আমার বন্ধু!",
      sourceLang: "English",
      targetLang: "Bengali",
      encryptedPayload: "cipher_base64_payload",
      ivBase64: "iv_base64_here",
      createdAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    bobDb.collection("chat_threads").doc("t_1").collection("messages").where("participantUids", "array-contains", BOB_UID).get()
  );
});

test("Wallet transactions, Level/XP top-ups, and Live PK Wars enforce owner ledger & live voting rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauth = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      preferredLanguage: "English",
      darkModeEnabled: false,
      verifiedAdult: true,
      coinsBalance: 250,
      diamondsBalance: 40,
      xp: 120,
      level: 2,
      totalGiftsSent: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice logs a Top-Up ledger entry and updates wallet/XP/level
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("wallet_transactions").doc("tx_1").set({
      userId: ALICE_UID,
      type: "TOP_UP",
      title: "650 Coins Pack",
      coinsDelta: 650,
      xpGained: 450,
      paymentMethod: "UPI Demo",
      createdAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coinsBalance: 900,
      xp: 570,
      level: 4,
      updatedAt: new Date(Date.now() - 300),
    })
  );
  // Bob cannot read or write Alice's wallet transactions
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("wallet_transactions").get());

  // Live PK Battle creation, guest view-only browse, and signed-in gift voting
  await assertSucceeds(
    aliceDb.collection("pk_battles").doc("pk_1").set({
      creatorUserId: ALICE_UID,
      title: "Acoustic Pop vs Lo-Fi Beats PK",
      category: "Music",
      status: "LIVE",
      leftHostName: "Aarav",
      leftLevel: 12,
      leftScore: 1200,
      leftStreak: 2,
      rightHostName: "Riya",
      rightLevel: 14,
      rightScore: 1180,
      rightStreak: 3,
      durationSeconds: 180,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(unauth.collection("pk_battles").where("status", "==", "LIVE").get());
  await assertFails(
    unauth.collection("pk_battles").doc("pk_1").update({
      leftScore: 1300,
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertSucceeds(
    bobDb.collection("pk_battles").doc("pk_1").update({
      rightScore: 1270,
      lastGiftLabel: "Prism Heart x1",
      lastSenderName: "Bob",
      lastSenderLevel: 3,
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

