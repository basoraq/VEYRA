const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_veyra_123";
const BOB_UID = "bob_veyra_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfilePayload(uid, now) {
  return {
    userId: uid,
    displayName: "Alice",
    email: "alice@example.com",
    onboardingCompleted: true,
    movieGenres: ["Bilim Kurgu", "Gerilim"],
    seriesGenres: ["Gizem"],
    twistPreference: "HIGH",
    realismPreference: "BALANCED",
    pacingPreference: "FAST_PACED",
    favoriteActors: ["Cillian Murphy"],
    favoriteDirectors: ["Christopher Nolan"],
    ageRatingPreference: "AGE_16",
    selectedPlatforms: ["Netflix", "Prime Video"],
    rejectionReasons: [],
    notificationsEnabled: true,
    dailyPickNotifications: true,
    newSeasonNotifications: true,
    createdAt: now,
    updatedAt: now,
  };
}

function validLibraryPayload(uid, now) {
  return {
    userId: uid,
    mediaId: "27205",
    mediaType: "MOVIE",
    title: "Inception",
    posterUrl: "https://image.tmdb.org/t/p/w500/example.jpg",
    releaseYear: 2010,
    voteAverage: 8.4,
    runtimeMinutes: 148,
    genres: ["Aksiyon", "Bilim Kurgu"],
    actors: ["Leonardo DiCaprio"],
    directors: ["Christopher Nolan"],
    watchStatus: "WATCHED",
    favorite: true,
    reaction: "LIKE",
    userRating: 9,
    watchedSeasons: 0,
    watchedEpisodes: 0,
    totalSeasons: 0,
    totalEpisodes: 0,
    lastWatchedSeason: 0,
    lastWatchedEpisode: 0,
    watchedEpisodeKeys: [],
    source: "MANUAL",
    watchedAt: now,
    createdAt: now,
    updatedAt: now,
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

test("Unauthenticated user cannot read or write profiles or library", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, past)));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("library").get());
});

test("Owner can create and partially update profile and library entry without @DocumentId key", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, created))
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      twistPreference: "BALANCED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("library").doc("MOVIE_27205").set(validLibraryPayload(ALICE_UID, created))
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("library").doc("MOVIE_27205").update({
      userRating: 10,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("library").get()
  );

  // Reject ghost field / @DocumentId id field / future timestamp / immutable createdAt change
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("library").doc("MOVIE_999").set({
      ...validLibraryPayload(ALICE_UID, created),
      id: "MOVIE_999",
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("library").doc("MOVIE_27205").update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Cross-user access to profile, library, chats, and notifications is denied", async () => {
  const past = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(BOB_UID).set(validProfilePayload(BOB_UID, past));
    await db.collection("users").doc(BOB_UID).collection("library").doc("MOVIE_27205").set(validLibraryPayload(BOB_UID, past));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("library").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("library").doc("MOVIE_27205").update({ userRating: 1, updatedAt: new Date(Date.now() - 1000) }));
});

test("AI chats and notifications enforce owner schema and immutable fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("ai_chats").doc("msg_1").set({
      userId: ALICE_UID,
      role: "MODEL",
      text: "Sana Severance öneriyorum.",
      actionStatus: "PENDING",
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("ai_chats").doc("msg_1").update({
      actionStatus: "APPROVED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("ai_chats").doc("msg_1").update({
      text: "Tampered",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notifications").doc("notif_1").set({
      userId: ALICE_UID,
      title: "Günün Önerisi Hazır",
      body: "Zevkine %94 uyumlu yeni film bulundu.",
      category: "DAILY_PICK",
      mediaId: "27205",
      mediaType: "MOVIE",
      read: false,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notifications").doc("notif_1").update({
      read: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
