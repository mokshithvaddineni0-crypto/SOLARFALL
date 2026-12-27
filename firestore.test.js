const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_vanguard_01";
const BOB_UID = "bob_ghost_02";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: { rules, host: emulatorHost, port: emulatorPort },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

function buildProfilePayload(uid, now) {
  return {
    userId: uid,
    callsign: "VANGUARD_1",
    friendCode: "BV928410",
    xp: 0,
    level: 1,
    rankPoints: 1000,
    credits: 1200,
    gems: 150,
    equippedHeroId: "hero_kestrel",
    equippedWeaponId: "wpn_vx7_carbine",
    equippedSecondaryId: "wpn_pulse_9",
    selectedSkin: "OBS_TACTICAL",
    selectedScope: "HOLO_1X",
    graphicsQuality: "HIGH",
    sensitivity: 1.0,
    sfxVolume: 0.85,
    musicVolume: 0.5,
    autoFire: false,
    showFps: true,
    unlockedHeroIds: ["hero_kestrel", "hero_titan", "hero_zephyr", "hero_nova"],
    unlockedWeaponIds: ["wpn_vx7_carbine", "wpn_pulse_9", "wpn_krak_12", "wpn_viper_smg", "wpn_blade_mk4"],
    unlockedSkins: ["OBS_TACTICAL", "SOLAR_FLARE"],
    heroLevels: { hero_kestrel: 1 },
    battlePassXp: 0,
    claimedPassTiers: [],
    claimedMissions: [],
    dailyStreak: 0,
    lastDailyClaimDay: 0,
    kills: 0,
    deaths: 0,
    headshots: 0,
    wins: 0,
    matchesPlayed: 0,
    zombiesEliminated: 0,
    totalDamage: 0,
    createdAt: now,
    updatedAt: now,
  };
}

test("Unauthenticated users cannot read or write profiles, leaderboards, or rooms", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).set(buildProfilePayload(ALICE_UID, now)));
  await assertFails(unauth.collection("leaderboards").where("rankPoints", ">=", 0).get());
  await assertFails(unauth.collection("match_rooms").where("privateRoom", "==", false).get());
});

test("Owner can create, read, and partially update own profile while cross-user is denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(buildProfilePayload(ALICE_UID, created)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ credits: 99999, updatedAt: new Date(Date.now() - 1000) }));

  // Valid partial update preserving createdAt
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      xp: 450,
      credits: 1500,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field / immutable createdAt change / future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      credits: 2000,
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Owner can write leaderboard entry and query global rankings; cannot spoof others", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("leaderboards").doc(ALICE_UID).set({
      userId: ALICE_UID,
      callsign: "VANGUARD_1",
      level: 5,
      rankPoints: 1320,
      rankTier: "GOLD II",
      kills: 42,
      wins: 6,
      favoriteHeroId: "hero_kestrel",
      updatedAt: now,
    })
  );
  await assertFails(
    bobDb.collection("leaderboards").doc(ALICE_UID).set({
      userId: ALICE_UID,
      callsign: "SPOOFED",
      level: 99,
      rankPoints: 9999,
      rankTier: "APEX",
      kills: 999,
      wins: 999,
      updatedAt: now,
    })
  );
  await assertSucceeds(bobDb.collection("leaderboards").where("rankPoints", ">=", 0).get());
});

test("Match rooms support host create, public discovery, player join, and live state sync", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("match_rooms").doc("room_alpha").set({
      hostId: ALICE_UID,
      roomCode: "BV7741",
      roomName: "Desert Strike Lobby",
      mode: "MULTIPLAYER",
      subMode: "TDM",
      mapId: "map_desert",
      status: "WAITING",
      maxPlayers: 8,
      memberUids: [ALICE_UID],
      memberNames: { [ALICE_UID]: "VANGUARD_1" },
      privateRoom: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Matches Kotlin repository public room query
  await assertSucceeds(bobDb.collection("match_rooms").where("privateRoom", "==", false).get());
  await assertFails(bobDb.collection("match_rooms").get());

  // Bob joins room
  await assertSucceeds(
    bobDb.collection("match_rooms").doc("room_alpha").update({
      memberUids: [ALICE_UID, BOB_UID],
      memberNames: { [ALICE_UID]: "VANGUARD_1", [BOB_UID]: "GHOST_02" },
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob cannot flip status (host only)
  await assertFails(
    bobDb.collection("match_rooms").doc("room_alpha").update({
      status: "IN_PROGRESS",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Host starts match
  await assertSucceeds(
    aliceDb.collection("match_rooms").doc("room_alpha").update({
      status: "IN_PROGRESS",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Player telemetry sync
  await assertSucceeds(
    aliceDb.collection("match_rooms").doc("room_alpha").collection("players").doc(ALICE_UID).set({
      userId: ALICE_UID,
      callsign: "VANGUARD_1",
      heroId: "hero_kestrel",
      ready: true,
      posX: 0,
      posY: 1.7,
      posZ: 0,
      yaw: 0,
      hp: 100,
      kills: 0,
      deaths: 0,
      score: 0,
      team: "ALPHA",
      memberUids: [ALICE_UID, BOB_UID],
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertSucceeds(
    bobDb.collection("match_rooms").doc("room_alpha").collection("players")
      .where("memberUids", "array-contains", BOB_UID).get()
  );
});

test("User-scoped matches and friends isolate access strictly to owner", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("matches").doc("m_001").set({
      userId: ALICE_UID,
      mode: "BATTLE_ROYALE",
      mapName: "Tropical Survival Island",
      heroId: "hero_kestrel",
      weaponId: "wpn_vx7_carbine",
      victory: true,
      placement: 1,
      kills: 9,
      deaths: 0,
      headshots: 4,
      damage: 1450,
      xpEarned: 620,
      creditsEarned: 320,
      createdAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("matches").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("matches").get());
});
