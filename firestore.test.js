const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE = "alice_123";
const BOB = "bob_456";
const ADMIN_UID = "admin_789";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function nowPast(offsetMs = 1000) {
  return new Date(Date.now() - offsetMs);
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("publicProfiles").where("discoverable", "==", true).get());
  await assertFails(db.collection("rooms").where("visibility", "==", "PUBLIC").get());
  await assertFails(db.collection("users").doc(ALICE).get());
  await assertFails(db.collection("reports").get());
});

test("PublicProfile: owner create/update, no role self-escalation, PII isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const ts = nowPast(5000);

  await assertSucceeds(
    aliceDb.collection("publicProfiles").doc(ALICE).set({
      userId: ALICE,
      displayName: "Ayşe Yılmaz",
      initials: "AY",
      avatarStyle: "sunset",
      online: true,
      discoverable: true,
      role: "USER",
      banned: false,
      watchMinutes: 0,
      roomsCreated: 0,
      messagesSent: 0,
      pollVotes: 0,
      sceneNotes: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject self-assigned admin role
  await assertFails(
    bobDb.collection("publicProfiles").doc(BOB).set({
      userId: BOB,
      displayName: "Evil Bob",
      initials: "EB",
      avatarStyle: "ocean",
      online: true,
      discoverable: true,
      role: "ADMIN",
      banned: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject owner promoting self
  await assertFails(
    aliceDb.collection("publicProfiles").doc(ALICE).update({
      role: "ADMIN",
      updatedAt: nowPast(1000),
    })
  );

  // Filtered discoverable list succeeds; unfiltered fails
  await assertSucceeds(
    bobDb.collection("publicProfiles").where("discoverable", "==", true).get()
  );
  await assertFails(bobDb.collection("publicProfiles").get());

  // Cross-user private PII read denied
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).set({
      userId: ALICE,
      email: "ayse@example.com",
      themeId: "forest",
      accentId: "sky",
      avatarStyle: "sunset",
      autoQuality: true,
      notificationsEnabled: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE).get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE).get());
});

test("Rooms: create, public query, controller transfer, viewerCount update", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const ts = nowPast(5000);

  await assertSucceeds(
    aliceDb.collection("rooms").doc("room_1").set({
      hostUid: ALICE,
      hostName: "Ayşe",
      controllerUid: ALICE,
      controllerName: "Ayşe",
      title: "Film Gecesi",
      description: "Birlikte izleyelim",
      videoUrl: "https://example.com/videos/movie.mp4",
      thumbnailUrl: "",
      sourceType: "DIRECT_MP4",
      visibility: "PUBLIC",
      inviteCode: "WN-ABCD12",
      status: "ACTIVE",
      playing: false,
      positionMs: 0,
      durationMs: 888000,
      playbackRate: 1.0,
      viewerCount: 1,
      qualityLabel: "Auto",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("inviteCodes").doc("WN-ABCD12").set({
      roomId: "room_1",
      hostUid: ALICE,
      visibility: "PUBLIC",
      createdAt: ts,
    })
  );

  // Public query succeeds; unfiltered query fails
  await assertSucceeds(bobDb.collection("rooms").where("visibility", "==", "PUBLIC").get());
  await assertFails(bobDb.collection("rooms").get());

  // Bob (not controller) cannot pause/play
  await assertFails(
    bobDb.collection("rooms").doc("room_1").update({
      playing: true,
      positionMs: 5000,
      updatedAt: nowPast(1000),
    })
  );

  // Bob can update viewerCount
  await assertSucceeds(
    bobDb.collection("rooms").doc("room_1").update({
      viewerCount: 2,
      updatedAt: nowPast(1000),
    })
  );

  // Host transfers control to Bob
  await assertSucceeds(
    aliceDb.collection("rooms").doc("room_1").update({
      controllerUid: BOB,
      controllerName: "Bob",
      updatedAt: nowPast(500),
    })
  );

  // Now Bob can control playback
  await assertSucceeds(
    bobDb.collection("rooms").doc("room_1").update({
      playing: true,
      positionMs: 12000,
      updatedAt: nowPast(200),
    })
  );

  // Bob cannot close room (host only)
  await assertFails(
    bobDb.collection("rooms").doc("room_1").update({
      status: "CLOSED",
      updatedAt: nowPast(100),
    })
  );
});

test("Bootstrapped Admin vs spoofed email_verified=false", async () => {
  const realAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "190906785az@gmail.com",
    email_verified: true,
  }).firestore();
  const spoofedAdminDb = testEnv.authenticatedContext("spoof_1", {
    email: "190906785az@gmail.com",
    email_verified: false,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const ts = nowPast(3000);

  // Alice files a report
  await assertSucceeds(
    aliceDb.collection("reports").doc("rep_1").set({
      reporterUid: ALICE,
      reporterName: "Ayşe",
      targetType: "ROOM",
      targetId: "room_1",
      targetTitle: "Test Room",
      reason: "Uygunsuz içerik bildirimi",
      status: "OPEN",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Regular user & spoofed unverified email cannot list/update reports
  await assertFails(aliceDb.collection("reports").get());
  await assertFails(spoofedAdminDb.collection("reports").get());

  // Verified admin can list and resolve reports and update systemConfig
  await assertSucceeds(realAdminDb.collection("reports").get());
  await assertSucceeds(
    realAdminDb.collection("reports").doc("rep_1").update({
      status: "RESOLVED",
      updatedAt: nowPast(500),
    })
  );
  await assertSucceeds(
    realAdminDb.collection("systemConfig").doc("global").set({
      allowGuestView: false,
      drmEnforcement: true,
      uploadsEnabled: true,
      registrationsEnabled: true,
      maxUploadMb: 2048,
      maintenanceMessage: "",
      updatedAt: nowPast(500),
    })
  );
  // Verified second bootstrapped admin (qurss991@gmail.com) including uppercase casing
  const qurssAdminDb = testEnv.authenticatedContext("qurss_admin", {
    email: "qurss991@gmail.com",
    email_verified: true,
  }).firestore();
  const qurssUpperDb = testEnv.authenticatedContext("qurss_upper", {
    email: "Qurss991@gmail.com",
    email_verified: true,
  }).firestore();
  const qurssSpoofDb = testEnv.authenticatedContext("qurss_spoof", {
    email: "qurss991@gmail.com",
    email_verified: false,
  }).firestore();

  await assertFails(qurssSpoofDb.collection("reports").get());
  await assertSucceeds(qurssAdminDb.collection("reports").get());
  await assertSucceeds(qurssUpperDb.collection("reports").get());
  await assertSucceeds(
    qurssAdminDb.collection("systemConfig").doc("global").set({
      allowGuestView: false,
      drmEnforcement: true,
      uploadsEnabled: true,
      registrationsEnabled: true,
      maxUploadMb: 2048,
      maintenanceMessage: "",
      updatedAt: nowPast(400),
    })
  );
  // Verified qurss991@gmail.com can self-create ADMIN publicProfile and promote existing profile
  await assertSucceeds(
    qurssAdminDb.collection("publicProfiles").doc("qurss_admin").set({
      userId: "qurss_admin",
      displayName: "Yönetici",
      initials: "YN",
      avatarStyle: "sunset",
      online: true,
      discoverable: true,
      role: "ADMIN",
      banned: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Chat messages, notes, polls, videos, and future timestamp rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const ts = nowPast(4000);

  await assertSucceeds(
    aliceDb.collection("rooms").doc("room_2").collection("messages").doc("msg_1").set({
      roomId: "room_2",
      senderUid: ALICE,
      senderName: "Ayşe",
      senderAvatarStyle: "sunset",
      text: "Selam millet!",
      kind: "CHAT",
      emoji: "",
      createdAt: ts,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("rooms").doc("room_2").collection("messages").doc("msg_bad").set({
      roomId: "room_2",
      senderUid: ALICE,
      senderName: "Ayşe",
      text: "Future message",
      kind: "CHAT",
      createdAt: new Date(Date.now() + 60000),
    })
  );

  // Valid scene note & poll
  await assertSucceeds(
    aliceDb.collection("rooms").doc("room_2").collection("notes").doc("note_1").set({
      roomId: "room_2",
      authorUid: ALICE,
      authorName: "Ayşe",
      timestampMs: 42000,
      text: "Harika sahne!",
      createdAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("rooms").doc("room_2").collection("polls").doc("poll_1").set({
      roomId: "room_2",
      creatorUid: ALICE,
      question: "Sonraki film ne olsun?",
      options: ["Seçenek A", "Seçenek B"],
      counts: [0, 0],
      voterUids: [],
      closed: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("videos").doc("vid_1").set({
      ownerUid: ALICE,
      ownerName: "Ayşe",
      title: "Tatil Videosu",
      sourceUrl: "content://media/video/123",
      thumbnailUrl: "",
      sourceType: "LOCAL_URI",
      mimeType: "video/mp4",
      fileSizeBytes: 10485760,
      chunkCount: 5,
      uploadedChunks: 5,
      uploadStatus: "READY",
      visibility: "PRIVATE",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(aliceDb.collection("videos").where("ownerUid", "==", ALICE).get());
  await assertFails(aliceDb.collection("videos").get());
});

test("Enhanced rooms, PIN, queue, chat pin/voice/spoiler, and scheduled events", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const ts = nowPast(4000);

  // Create PIN-protected room
  await assertSucceeds(
    aliceDb.collection("rooms").doc("room_pin").set({
      hostUid: ALICE,
      hostName: "Ayşe",
      controllerUid: ALICE,
      controllerName: "Ayşe",
      title: "Gizli Film Gecesi",
      description: "",
      videoUrl: "https://example.com/movie.mp4",
      thumbnailUrl: "",
      sourceType: "DIRECT_MP4",
      visibility: "PUBLIC",
      inviteCode: "WN-PIN123",
      status: "ACTIVE",
      playing: false,
      positionMs: 0,
      durationMs: 0,
      playbackRate: 1.0,
      viewerCount: 1,
      qualityLabel: "Otomatik",
      pinProtected: true,
      pinHash: "abcdef0123456789$0123456789abcdef0123456789abcdef0123456789abcdef",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Voice + spoiler + reply message
  await assertSucceeds(
    bobDb.collection("rooms").doc("room_pin").collection("messages").doc("msg_v").set({
      roomId: "room_pin",
      senderUid: BOB,
      senderName: "Bob",
      senderAvatarStyle: "sky",
      text: "Sesli mesaj",
      kind: "VOICE",
      emoji: "",
      replyToId: "",
      replyToSender: "",
      replyToText: "",
      pinned: false,
      spoiler: true,
      voiceClipBase64: "AAAAFGZ0eXBNNEEg",
      voiceDurationMs: 2400,
      createdAt: ts,
    })
  );

  // Non-host Bob cannot pin a message
  await assertFails(
    bobDb.collection("rooms").doc("room_pin").collection("messages").doc("msg_v").update({
      pinned: true,
    })
  );

  // Host Alice can pin a message
  await assertSucceeds(
    aliceDb.collection("rooms").doc("room_pin").collection("messages").doc("msg_v").update({
      pinned: true,
    })
  );

  // Queue item create, read, delete rules
  await assertSucceeds(
    bobDb.collection("rooms").doc("room_pin").collection("queue").doc("q_1").set({
      roomId: "room_pin",
      addedByUid: BOB,
      addedByName: "Bob",
      title: "İkinci Video",
      videoUrl: "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
      sourceType: "YOUTUBE_EMBED",
      orderIndex: 1,
      createdAt: ts,
    })
  );
  await assertSucceeds(aliceDb.collection("rooms").doc("room_pin").collection("queue").get());
  await assertSucceeds(aliceDb.collection("rooms").doc("room_pin").collection("queue").doc("q_1").delete());

  // Scheduled events: create, list PUBLIC, RSVP update, non-host cannot edit title
  await assertSucceeds(
    aliceDb.collection("scheduledEvents").doc("ev_1").set({
      hostUid: ALICE,
      hostName: "Ayşe",
      title: "Cumartesi Film Gecesi",
      description: "Bilim kurgu maratonu",
      videoUrl: "https://example.com/scifi.mp4",
      sourceType: "DIRECT_MP4",
      scheduledAtMs: Date.now() + 3600000,
      visibility: "PUBLIC",
      inviteCode: "WN-SAT123",
      rsvpUids: [ALICE],
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(bobDb.collection("scheduledEvents").where("visibility", "==", "PUBLIC").get());
  await assertFails(bobDb.collection("scheduledEvents").get());
  await assertSucceeds(
    bobDb.collection("scheduledEvents").doc("ev_1").update({
      rsvpUids: [ALICE, BOB],
      updatedAt: nowPast(500),
    })
  );
  await assertFails(
    bobDb.collection("scheduledEvents").doc("ev_1").update({
      title: "Hacked title",
      updatedAt: nowPast(500),
    })
  );
  await assertSucceeds(aliceDb.collection("scheduledEvents").doc("ev_1").delete());
});

