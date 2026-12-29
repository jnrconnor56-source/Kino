const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_kino_1";
const BOB_UID = "bob_kino_2";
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated user cannot read or write profiles or posts", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("posts").where("visibility", "==", "PUBLIC").get());
  await assertFails(db.collection("users").doc(ALICE_UID).get());
});

test("Owner creates and updates public profile, cannot self-verify or read another user's private PII", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "alice_creates",
      displayName: "Alice",
      bio: "Filmmaker",
      website: "",
      location: "Accra",
      avatarUrl: "",
      coverUrl: "",
      verified: false,
      accountPrivate: false,
      followersCount: 0,
      followingCount: 0,
      likesCount: 0,
      videosCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Self-verification rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      verified: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Private PII isolated
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("private").doc("settings").set({
      email: "alice@example.com",
      allowMessages: true,
      allowComments: true,
      allowDuets: true,
      allowStitches: true,
      notifyLikes: true,
      notifyComments: true,
      notifyFollows: true,
      notifyMessages: true,
      personalizedFeed: true,
      hiddenCategories: [],
      updatedAt: ts,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("private").doc("settings").get()
  );
});

test("Public post creation, filtered query, comment, and cross-user delete denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("posts").doc("post_1").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorUsername: "alice_creates",
      authorAvatarUrl: "",
      authorVerified: false,
      caption: "Sunset in Accra",
      category: "Lifestyle",
      hashtags: ["accra", "kino"],
      soundTitle: "",
      soundArtist: "",
      mediaUrl: "",
      mediaType: "IMAGE",
      thumbnailUrl: "",
      location: "Accra",
      visibility: "PUBLIC",
      allowComments: true,
      allowDownloads: true,
      allowDuet: true,
      allowStitch: true,
      repostOfId: "",
      repostAuthorName: "",
      filterName: "Cinema",
      overlayText: "",
      aiGeneratedCaption: false,
      likesCount: 0,
      commentsCount: 0,
      sharesCount: 0,
      bookmarksCount: 0,
      viewsCount: 0,
      durationMs: 15000,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Aligned filtered query succeeds; unfiltered query fails
  await assertSucceeds(bobDb.collection("posts").where("visibility", "==", "PUBLIC").get());
  await assertFails(bobDb.collection("posts").get());

  // Cross-user delete fails
  await assertFails(bobDb.collection("posts").doc("post_1").delete());

  // Valid comment create
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").collection("comments").doc("c1").set({
      postId: "post_1",
      postAuthorId: ALICE_UID,
      postVisibility: "PUBLIC",
      authorId: BOB_UID,
      authorName: "Bob",
      authorAvatarUrl: "",
      text: "Great shot!",
      replyToId: "",
      pinned: false,
      likesCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Conversation member isolation enforces flat memberUids check", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext("charlie_3").firestore();
  const ts = new Date(Date.now() - 4000);

  await assertSucceeds(
    aliceDb.collection("conversations").doc("conv_1").set({
      memberUids: [ALICE_UID, BOB_UID],
      title: "Alice & Bob",
      groupChat: false,
      lastMessage: "Hi!",
      lastSenderId: ALICE_UID,
      requestPending: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    bobDb.collection("conversations").where("memberUids", "array-contains", BOB_UID).get()
  );
  await assertFails(charlieDb.collection("conversations").doc("conv_1").get());
});
