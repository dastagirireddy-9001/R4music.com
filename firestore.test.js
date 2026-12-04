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
const ADMIN_UID = "admin_789";
const ADMIN_EMAIL = "dastagirireddyr8@gmail.com";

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

function validUserPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    displayName: "Alice Listener",
    email: "alice@example.com",
    plan: "FREE",
    skipsRemaining: 6,
    likedSongIds: ["s1"],
    followedArtistIds: ["art1"],
    downloadedSongIds: [],
    recentlyPlayedIds: ["s1"],
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validPlaylistPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    title: "Late Night Telugu Lo-Fi",
    description: "Warm acoustic tracks for rainy nights",
    coverUrl: "https://images.unsplash.com/photo-1511671782779-c97d3d27a1d4?w=600",
    songIds: ["s1", "s2"],
    aiGenerated: true,
    moodTag: "Chill",
    shareCode: "tuneai-rainy-01",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validSongPayload(createdBy, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    title: "Nuvvunte Chaley",
    artistId: "art_sid",
    artistName: "Sid Sriram",
    albumId: "alb_monsoon",
    albumName: "Monsoon Echoes",
    language: "Telugu",
    genre: "Melody",
    mood: "Romantic",
    releaseYear: 2025,
    durationSec: 215,
    coverUrl: "https://images.unsplash.com/photo-1493225457124-a3eb161ffa5f?w=600",
    audioUrl: "tuneai://synth/telugu_romantic",
    playCount: 100,
    published: true,
    createdBy,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID)));
  await assertFails(unauth.collection("songs").where("published", "==", true).get());
  await assertFails(unauth.collection("reports").where("userId", "==", ALICE_UID).get());
});

test("User profile isolation: owner can create/update/read; cross-user denied; ghost field denied", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();

  await assertSucceeds(alice.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID)));
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).get());
  await assertSucceeds(alice.collection("users").where("userId", "==", ALICE_UID).get());

  // Upgrade plan + update likes
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      plan: "PREMIUM",
      skipsRemaining: 999,
      likedSongIds: ["s1", "s3"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Ghost field / privilege escalation rejected
  await assertFails(
    alice.collection("users").doc(BOB_UID).set(validUserPayload(BOB_UID, { isAdmin: true }))
  );

  // Immutable createdAt rejected
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user access denied
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(bob.collection("users").doc(ALICE_UID).update({ plan: "FREE", updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(bob.collection("users").get());
});

test("User playlists subcollection: owner CRUD succeeds; empty list succeeds; cross-user fails", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();

  // Empty list query succeeds without undefined property error
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("playlists").get());

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("playlists").doc("pl_1").set(validPlaylistPayload(ALICE_UID))
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("playlists").doc("pl_1").update({
      title: "Midnight Rain Mix",
      songIds: ["s1", "s2", "s4"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Injecting @DocumentId 'id' fails rules
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("playlists").doc("pl_2").set(
      validPlaylistPayload(ALICE_UID, { id: "pl_2" })
    )
  );

  // Cross-user read/write fails
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("playlists").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("playlists").doc("pl_1").delete());
});

test("Songs catalog: admin can publish; listener can read published and increment playCount by 1 only", async () => {
  const admin = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const spoofAdmin = testEnv.authenticatedContext(BOB_UID, { email: ADMIN_EMAIL, email_verified: false }).firestore();
  const alice = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();

  // Spoofed unverified admin email rejected
  await assertFails(spoofAdmin.collection("songs").doc("song_1").set(validSongPayload(BOB_UID)));

  // Real admin creates published song
  await assertSucceeds(admin.collection("songs").doc("song_1").set(validSongPayload(ADMIN_UID)));

  // Listener filtered list succeeds; unfiltered list fails
  await assertSucceeds(alice.collection("songs").where("published", "==", true).get());
  await assertFails(alice.collection("songs").get());

  // Listener can increment playCount by exactly +1
  await assertSucceeds(
    alice.collection("songs").doc("song_1").update({
      playCount: 101,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Listener cannot jump playCount or tamper with title
  await assertFails(
    alice.collection("songs").doc("song_1").update({
      playCount: 9999,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    alice.collection("songs").doc("song_1").update({
      title: "Hacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Reports: listener creates OPEN report; only admin can resolve; cross-user blocked", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const admin = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();

  const now = new Date(Date.now() - 2000);
  await assertSucceeds(
    alice.collection("reports").doc("rep_1").set({
      userId: ALICE_UID,
      songId: "song_1",
      songTitle: "Nuvvunte Chaley",
      reason: "Audio clipping at 1:12",
      status: "OPEN",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Filtered owner query succeeds; unfiltered query for non-admin fails
  await assertSucceeds(alice.collection("reports").where("userId", "==", ALICE_UID).get());
  await assertFails(bob.collection("reports").get());
  await assertFails(bob.collection("reports").doc("rep_1").get());

  // Non-admin cannot resolve report
  await assertFails(
    alice.collection("reports").doc("rep_1").update({ status: "RESOLVED", updatedAt: new Date(Date.now() - 1000) })
  );

  // Admin can resolve and list all reports
  await assertSucceeds(admin.collection("reports").get());
  await assertSucceeds(
    admin.collection("reports").doc("rep_1").update({ status: "RESOLVED", updatedAt: new Date(Date.now() - 1000) })
  );
});
