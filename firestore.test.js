const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const assert = require("node:assert/strict");
const fs = require("node:fs");
const serverTimestamp = () => new Date(Date.now() - 1000);

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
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

function validPostPayload(uid, overrides = {}) {
  return {
    authorId: uid,
    authorHandle: "alice_studio",
    authorName: "Alice",
    authorAvatarKey: "asset:coffee",
    caption: "Morning light in Milan",
    location: "Milan, Italy",
    mediaType: "photo",
    imageKey: "asset:coffee",
    visibility: "public",
    likesCount: 0,
    commentsCount: 0,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
    ...overrides,
  };
}

test("Unauthenticated user cannot read or list posts or users", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("posts").where("visibility", "==", "public").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("stories").where("visibility", "==", "public").get());
});

test("User profile is strictly isolated to owner", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "alice_studio",
      displayName: "Alice",
      bio: "Film & coffee",
      avatarKey: "asset:coffee",
      avatarCaption: "35mm morning portrait",
      email: "alice@example.com",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Alice can update her avatarKey and avatarCaption
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      avatarKey: "data:image/jpeg;base64,/9j/4AAQSkZJRg==",
      avatarCaption: "Golden hour studio headshot",
      updatedAt: serverTimestamp(),
    })
  );

  // Cross-user read & write must fail (PII isolation)
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({ displayName: "Hacked" })
  );
  // Shadow field injection must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "alice_studio",
      displayName: "Alice",
      isVerified: true,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );
});

test("Authenticated user can publish Short with Original Sound or Spotify Sound and manage imported_sounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("posts").doc("short_sound_1").set({
      ...validPostPayload(ALICE_UID),
      mediaType: "short",
      soundTitle: "Original sound - coastal_lens",
      soundAuthorHandle: "coastal_lens",
      soundSource: "original",
      soundExternalUrl: "",
      soundPreviewUrl: "",
      soundArtworkUrl: "asset:coast",
    })
  );

  await assertSucceeds(
    aliceDb.collection("posts").doc("short_spotify_1").set({
      ...validPostPayload(ALICE_UID),
      mediaType: "short",
      soundTitle: "Midnight City — M83",
      soundAuthorHandle: "M83",
      soundSource: "spotify",
      soundExternalUrl: "https://open.spotify.com/track/1eyzqe2QqGZUmfcPZtrIyt",
      soundPreviewUrl: "https://p.scdn.co/mp3-preview/sample",
      soundArtworkUrl: "https://i.scdn.co/image/sample",
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("imported_sounds").doc("sp_1eyzqe").set({
      soundId: "sp_1eyzqe",
      title: "Midnight City",
      artistName: "M83",
      source: "spotify",
      externalUrl: "https://open.spotify.com/track/1eyzqe2QqGZUmfcPZtrIyt",
      previewUrl: "https://p.scdn.co/mp3-preview/sample",
      artworkKey: "https://i.scdn.co/image/sample",
      durationMs: 243000,
      createdAt: serverTimestamp(),
    })
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("imported_sounds").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("imported_sounds").doc("sp_1eyzqe").delete()
  );

  // Video post & imported YouTube video persistence + isolation
  await assertSucceeds(
    aliceDb.collection("posts").doc("video_yt_1").set({
      ...validPostPayload(ALICE_UID),
      mediaType: "video",
      imageKey: "https://i.ytimg.com/vi/dQw4w9WgXcQ/hqdefault.jpg",
      videoUrl: "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
      externalSource: "youtube",
      externalUrl: "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
      externalVideoId: "dQw4w9WgXcQ",
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("imported_videos").doc("dQw4w9WgXcQ").set({
      videoId: "dQw4w9WgXcQ",
      title: "Sample YouTube Video",
      channelName: "Creator Channel",
      source: "youtube",
      watchUrl: "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
      thumbnailUrl: "https://i.ytimg.com/vi/dQw4w9WgXcQ/hqdefault.jpg",
      isShort: false,
      createdAt: serverTimestamp(),
    })
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("imported_videos").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("imported_videos").doc("dQw4w9WgXcQ").delete()
  );

  // Instagram, TikTok, and Facebook imported media + posts
  const socialCases = [
    {
      source: "instagram",
      id: "ig_C8AbCdEfGhI",
      title: "Golden hour reel",
      channel: "milan_lens",
      watchUrl: "https://www.instagram.com/reel/C8AbCdEfGhI/",
      thumb: "asset:coast",
      mediaType: "short",
    },
    {
      source: "tiktok",
      id: "tt_7359123456789012345",
      title: "Tokyo rain night walk",
      channel: "@tokyo_frames",
      watchUrl: "https://www.tiktok.com/@tokyo_frames/video/7359123456789012345",
      thumb: "asset:neon",
      mediaType: "short",
    },
    {
      source: "facebook",
      id: "fb_1029384756102938",
      title: "Studio architecture tour",
      channel: "Atelier Milan",
      watchUrl: "https://www.facebook.com/reel/1029384756102938",
      thumb: "asset:architecture",
      mediaType: "video",
    },
  ];

  for (const item of socialCases) {
    await assertSucceeds(
      aliceDb.collection("users").doc(ALICE_UID).collection("imported_videos").doc(item.id).set({
        videoId: item.id,
        title: item.title,
        channelName: item.channel,
        source: item.source,
        watchUrl: item.watchUrl,
        thumbnailUrl: item.thumb,
        isShort: item.mediaType === "short",
        createdAt: serverTimestamp(),
      })
    );
    await assertSucceeds(
      aliceDb.collection("posts").doc(`post_${item.id}`).set({
        ...validPostPayload(ALICE_UID),
        mediaType: item.mediaType,
        imageKey: item.thumb,
        videoUrl: item.watchUrl,
        externalSource: item.source,
        externalUrl: item.watchUrl,
        externalVideoId: item.id,
      })
    );
  }

  // Unsupported externalSource must fail
  await assertFails(
    aliceDb.collection("posts").doc("post_invalid_source").set({
      ...validPostPayload(ALICE_UID),
      mediaType: "video",
      externalSource: "unknown_app",
      externalUrl: "https://example.com/v/1",
      externalVideoId: "1",
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("imported_videos").doc("bad_src").set({
      videoId: "bad_src",
      title: "Bad Source",
      channelName: "Someone",
      source: "unknown_app",
      watchUrl: "https://example.com/v/1",
      thumbnailUrl: "asset:coffee",
      isShort: false,
      createdAt: serverTimestamp(),
    })
  );
});

test("Authenticated user can create, query public posts, and cannot spoof authorId", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("posts").doc("post_1").set(validPostPayload(ALICE_UID))
  );

  // Spoofing authorId fails
  await assertFails(
    bobDb.collection("posts").doc("post_spoof").set(validPostPayload(ALICE_UID))
  );

  // Unfiltered list fails (rules are not filters)
  await assertFails(bobDb.collection("posts").get());

  // Filtered public list succeeds
  await assertSucceeds(
    bobDb.collection("posts").where("visibility", "==", "public").get()
  );

  // Bob cannot delete Alice's post or edit Alice's caption
  await assertFails(bobDb.collection("posts").doc("post_1").delete());
  await assertFails(
    bobDb.collection("posts").doc("post_1").update({
      caption: "Hijacked",
      updatedAt: serverTimestamp(),
    })
  );

  // Bob can increment likesCount on a public post
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").update({
      likesCount: 1,
      updatedAt: serverTimestamp(),
    })
  );

  // Alice can edit her own caption
  await assertSucceeds(
    aliceDb.collection("posts").doc("post_1").update({
      caption: "Updated Milan morning",
      updatedAt: serverTimestamp(),
    })
  );
});

test("Comments require parent post existence and authorId match", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("posts").doc("post_2").set(validPostPayload(ALICE_UID))
  );

  await assertSucceeds(
    bobDb.collection("posts").doc("post_2").collection("comments").doc("c1").set({
      postId: "post_2",
      authorId: BOB_UID,
      authorHandle: "bob_lens",
      text: "Love the tones!",
      createdAt: serverTimestamp(),
    })
  );

  // GIF-only comment succeeds
  await assertSucceeds(
    bobDb.collection("posts").doc("post_2").collection("comments").doc("c_gif_only").set({
      postId: "post_2",
      authorId: BOB_UID,
      authorHandle: "bob_lens",
      text: "",
      gifKey: "gif:fire",
      gifLabel: "On Fire",
      createdAt: serverTimestamp(),
    })
  );

  // Text + GIF comment succeeds
  await assertSucceeds(
    aliceDb.collection("posts").doc("post_2").collection("comments").doc("c_text_gif").set({
      postId: "post_2",
      authorId: ALICE_UID,
      authorHandle: "alice_studio",
      text: "So good!",
      gifKey: "data:image/gif;base64,R0lGODlhAQABAIAAAAAAAP///yH5BAEAAAAALAAAAAABAAEAAAIBRAA7",
      gifLabel: "Custom GIF",
      createdAt: serverTimestamp(),
    })
  );

  // Editorial comment with GIF succeeds for owner
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("editorial_comments").doc("ec_gif").set({
      postId: "starter_post_coffee",
      authorId: ALICE_UID,
      authorHandle: "alice_studio",
      text: "",
      gifKey: "gif:coffee_time",
      gifLabel: "Coffee",
      createdAt: serverTimestamp(),
    })
  );

  // Empty text AND empty gifKey must fail
  await assertFails(
    bobDb.collection("posts").doc("post_2").collection("comments").doc("c_empty").set({
      postId: "post_2",
      authorId: BOB_UID,
      authorHandle: "bob_lens",
      text: "",
      gifKey: "",
      createdAt: serverTimestamp(),
    })
  );

  // Orphaned comment on non-existent post fails
  await assertFails(
    bobDb.collection("posts").doc("missing_post").collection("comments").doc("c2").set({
      postId: "missing_post",
      authorId: BOB_UID,
      authorHandle: "bob_lens",
      text: "Ghost comment",
      createdAt: serverTimestamp(),
    })
  );

  // Query aligned with postId filter succeeds
  await assertSucceeds(
    aliceDb.collection("posts").doc("post_2").collection("comments").where("postId", "==", "post_2").get()
  );
});

test("Bookmarks, likes, and subscriptions are isolated per user", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("bookmarks").doc("post_1").set({
      postId: "post_1",
      authorHandle: "atelier_milan",
      authorName: "Atelier Milan",
      caption: "Sunlit cortado",
      imageKey: "asset:coffee",
      mediaType: "photo",
      createdAt: serverTimestamp(),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("subscriptions").doc("atelier_milan").set({
      creatorHandle: "atelier_milan",
      creatorName: "Atelier Milan",
      avatarKey: "asset:coffee",
      hasUnread: true,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("watch_later").doc("post_1").set({
      postId: "post_1",
      authorHandle: "atelier_milan",
      authorName: "Atelier Milan",
      caption: "Sunlit cortado",
      imageKey: "asset:coffee",
      mediaType: "photo",
      createdAt: serverTimestamp(),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("downloads").doc("post_1").set({
      postId: "post_1",
      authorHandle: "atelier_milan",
      authorName: "Atelier Milan",
      caption: "Sunlit cortado",
      imageKey: "asset:coffee",
      mediaType: "photo",
      createdAt: serverTimestamp(),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("watch_history").doc("post_1").set({
      postId: "post_1",
      authorHandle: "atelier_milan",
      authorName: "Atelier Milan",
      caption: "Sunlit cortado",
      imageKey: "asset:coffee",
      mediaType: "photo",
      createdAt: serverTimestamp(),
    })
  );

  // Re-watching updates the timestamp
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("watch_history").doc("post_1").update({
      createdAt: serverTimestamp(),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("search_history").doc("q_1").set({
      queryText: "tokyo rain",
      thumbnailKey: "asset:neon",
      createdAt: serverTimestamp(),
    })
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("bookmarks").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("watch_later").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("downloads").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("watch_history").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("search_history").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("subscriptions").get()
  );
});

test("Multi-select posts support mediaCount up to 100 and enforce PostMedia subcollection rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  // Invalid mediaCount (0 and 101) must fail
  await assertFails(
    aliceDb.collection("posts").doc("post_mc_0").set({
      ...validPostPayload(ALICE_UID),
      mediaCount: 0,
    })
  );
  await assertFails(
    aliceDb.collection("posts").doc("post_mc_101").set({
      ...validPostPayload(ALICE_UID),
      mediaCount: 101,
    })
  );

  // Valid 100-item public carousel post succeeds
  await assertSucceeds(
    aliceDb.collection("posts").doc("post_carousel_100").set({
      ...validPostPayload(ALICE_UID),
      mediaCount: 100,
    })
  );

  // Owner can add slides 0 and 99
  await assertSucceeds(
    aliceDb.collection("posts").doc("post_carousel_100").collection("media").doc("slide_000").set({
      postId: "post_carousel_100",
      authorId: ALICE_UID,
      orderIndex: 0,
      mediaKind: "photo",
      mediaKey: "asset:coffee",
      videoUrl: "",
      durationLabel: "",
      createdAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    aliceDb.collection("posts").doc("post_carousel_100").collection("media").doc("slide_099").set({
      postId: "post_carousel_100",
      authorId: ALICE_UID,
      orderIndex: 99,
      mediaKind: "video",
      mediaKey: "asset:neon",
      videoUrl: "content://media/external/video/media/99",
      durationLabel: "0:12",
      createdAt: serverTimestamp(),
    })
  );

  // Out-of-bounds orderIndex (-1 or 100) must fail
  await assertFails(
    aliceDb.collection("posts").doc("post_carousel_100").collection("media").doc("slide_neg").set({
      postId: "post_carousel_100",
      authorId: ALICE_UID,
      orderIndex: -1,
      mediaKind: "photo",
      mediaKey: "asset:coffee",
      videoUrl: "",
      durationLabel: "",
      createdAt: serverTimestamp(),
    })
  );
  await assertFails(
    aliceDb.collection("posts").doc("post_carousel_100").collection("media").doc("slide_100").set({
      postId: "post_carousel_100",
      authorId: ALICE_UID,
      orderIndex: 100,
      mediaKind: "photo",
      mediaKey: "asset:coffee",
      videoUrl: "",
      durationLabel: "",
      createdAt: serverTimestamp(),
    })
  );

  // Spoofed/non-owner write must fail; public read for authenticated user succeeds; unauthenticated read fails
  await assertFails(
    bobDb.collection("posts").doc("post_carousel_100").collection("media").doc("slide_hack").set({
      postId: "post_carousel_100",
      authorId: BOB_UID,
      orderIndex: 1,
      mediaKind: "photo",
      mediaKey: "asset:coast",
      videoUrl: "",
      durationLabel: "",
      createdAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    bobDb.collection("posts").doc("post_carousel_100").collection("media").get()
  );
  await assertFails(
    unauthDb.collection("posts").doc("post_carousel_100").collection("media").get()
  );

  // Private post slides are hidden from other users
  await assertSucceeds(
    aliceDb.collection("posts").doc("post_private_carousel").set({
      ...validPostPayload(ALICE_UID),
      visibility: "private",
      mediaCount: 2,
    })
  );
  await assertSucceeds(
    aliceDb.collection("posts").doc("post_private_carousel").collection("media").doc("slide_000").set({
      postId: "post_private_carousel",
      authorId: ALICE_UID,
      orderIndex: 0,
      mediaKind: "photo",
      mediaKey: "asset:coast",
      videoUrl: "",
      durationLabel: "",
      createdAt: serverTimestamp(),
    })
  );
  await assertFails(
    bobDb.collection("posts").doc("post_private_carousel").collection("media").get()
  );
});

test("User can toggle accountPrivacy between public/private and restrict own post visibility", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "alice_studio",
      displayName: "Alice",
      accountPrivacy: "public",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Valid switch to private succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      accountPrivacy: "private",
      updatedAt: serverTimestamp(),
    })
  );

  // Invalid privacy string fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      accountPrivacy: "friends_only",
      updatedAt: serverTimestamp(),
    })
  );

  // Owner can create private post, update it to public/private, and query own posts
  await assertSucceeds(
    aliceDb.collection("posts").doc("post_privacy_1").set({
      ...validPostPayload(ALICE_UID),
      visibility: "private",
    })
  );
  await assertSucceeds(
    aliceDb.collection("posts").where("authorId", "==", ALICE_UID).get()
  );
  await assertFails(
    bobDb.collection("posts").where("authorId", "==", ALICE_UID).get()
  );
  await assertFails(
    bobDb.collection("posts").doc("post_privacy_1").get()
  );
  await assertSucceeds(
    aliceDb.collection("posts").doc("post_privacy_1").update({
      visibility: "public",
      updatedAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    bobDb.collection("posts").doc("post_privacy_1").get()
  );
});

test("Authenticated user can publish image/video stories and manage story_highlights with cover images", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const created = serverTimestamp();

  // Video story & photo story
  await assertSucceeds(
    aliceDb.collection("stories").doc("story_vid_1").set({
      authorId: ALICE_UID,
      authorHandle: "alice_studio",
      authorAvatarKey: "asset:coffee",
      imageKey: "asset:neon",
      mediaKind: "video",
      videoUrl: "content://media/external/video/media/77",
      externalSource: "gallery",
      externalUrl: "",
      caption: "Midnight timelapse",
      visibility: "public",
      createdAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("stories").where("authorId", "==", ALICE_UID).get()
  );
  await assertSucceeds(
    bobDb.collection("stories").where("visibility", "==", "public").get()
  );

  // Create story highlight with cover image
  await assertSucceeds(
    aliceDb.collection("story_highlights").doc("hl_1").set({
      authorId: ALICE_UID,
      authorHandle: "alice_studio",
      title: "Tokyo Nights",
      coverImageKey: "asset:neon",
      visibility: "public",
      slidesCount: 1,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Add video slide to highlight
  await assertSucceeds(
    aliceDb.collection("story_highlights").doc("hl_1").collection("slides").doc("sl_1").set({
      highlightId: "hl_1",
      authorId: ALICE_UID,
      visibility: "public",
      storySlideId: "story_vid_1",
      orderIndex: 0,
      mediaKind: "video",
      imageKey: "asset:neon",
      videoUrl: "content://media/external/video/media/77",
      externalSource: "gallery",
      externalUrl: "",
      caption: "Midnight timelapse",
      timeLabel: "Just now",
      createdAt: created,
    })
  );

  // Update cover image and increment slidesCount
  await assertSucceeds(
    aliceDb.collection("story_highlights").doc("hl_1").update({
      coverImageKey: "data:image/jpeg;base64,/9j/4AAQSkZJRg==",
      slidesCount: 2,
      updatedAt: serverTimestamp(),
    })
  );

  // Bob can query public highlights and slides, but cannot mutate or spoof Alice's highlight
  await assertSucceeds(
    bobDb.collection("story_highlights").where("visibility", "==", "public").get()
  );
  await assertSucceeds(
    bobDb.collection("story_highlights").doc("hl_1").collection("slides")
      .where("highlightId", "==", "hl_1")
      .where("visibility", "==", "public")
      .get()
  );
  await assertFails(
    bobDb.collection("story_highlights").doc("hl_1").update({
      title: "Hijacked",
      updatedAt: serverTimestamp(),
    })
  );
  await assertFails(
    bobDb.collection("story_highlights").doc("hl_1").collection("slides").doc("sl_hack").set({
      highlightId: "hl_1",
      authorId: BOB_UID,
      visibility: "public",
      storySlideId: "x",
      orderIndex: 1,
      mediaKind: "photo",
      imageKey: "asset:coast",
      caption: "Hack",
      timeLabel: "Now",
      createdAt: created,
    })
  );
  await assertFails(
    unauthDb.collection("story_highlights").where("visibility", "==", "public").get()
  );
});

test("Story Music, Polls, Questions, GIFs, and HTTPS Links enforce security rules and atomic voting", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const created = serverTimestamp();

  // Invalid non-HTTPS link sticker fails
  await assertFails(
    aliceDb.collection("stories").doc("story_bad_link").set({
      authorId: ALICE_UID,
      authorHandle: "alice_studio",
      authorAvatarKey: "asset:coffee",
      imageKey: "asset:coast",
      mediaKind: "photo",
      caption: "Bad link",
      visibility: "public",
      linkUrl: "http://example.com",
      linkLabel: "Open",
      createdAt: created,
    })
  );

  // Create story with Music, Poll, Question, GIF, Link, Location, Mention, Mood stickers
  const storyRef = aliceDb.collection("stories").doc("story_stickers_1");
  await assertSucceeds(
    storyRef.set({
      authorId: ALICE_UID,
      authorHandle: "alice_studio",
      authorAvatarKey: "asset:coffee",
      imageKey: "asset:coast",
      mediaKind: "photo",
      videoUrl: "",
      externalSource: "",
      externalUrl: "",
      caption: "Golden hour cafe vibes",
      visibility: "public",
      musicTitle: "Midnight Horizon",
      musicArtist: "Lumina",
      musicSource: "spotify",
      musicExternalUrl: "https://open.spotify.com/track/4uLU6hMCjMI75M1A2tKUQC",
      musicPreviewUrl: "",
      musicArtworkKey: "asset:neon",
      pollQuestion: "Espresso or Matcha?",
      pollOptionA: "Espresso",
      pollOptionB: "Matcha",
      pollVotesA: 0,
      pollVotesB: 0,
      questionPrompt: "Where are you traveling next?",
      gifStickerKey: "gif:coffee_time",
      gifStickerLabel: "Coffee Time",
      linkUrl: "https://example.com/guide",
      linkLabel: "Read Guide",
      locationSticker: "Kyoto, Japan",
      mentionSticker: "@maya_lens",
      moodSticker: "Cozy",
      createdAt: created,
    })
  );

  // Standalone poll increment without a poll_votes doc fails
  await assertFails(
    bobDb.collection("stories").doc("story_stickers_1").update({
      pollVotesA: 1,
    })
  );

  // Atomic batch vote: poll_votes/{uid} + increment pollVotesA succeeds once, fails a second time
  const bobStoryRef = bobDb.collection("stories").doc("story_stickers_1");
  const bobVoteRef = bobStoryRef.collection("poll_votes").doc(BOB_UID);
  const voteBatch = bobDb.batch();
  voteBatch.set(bobVoteRef, {
    storyId: "story_stickers_1",
    voterId: BOB_UID,
    option: "A",
    createdAt: serverTimestamp(),
  });
  voteBatch.update(bobStoryRef, { pollVotesA: 1 });
  await assertSucceeds(voteBatch.commit());

  // Duplicate vote / vote tampering / caption hijack fails
  await assertFails(
    bobVoteRef.set({
      storyId: "story_stickers_1",
      voterId: BOB_UID,
      option: "B",
      createdAt: serverTimestamp(),
    })
  );
  await assertFails(
    bobStoryRef.update({
      caption: "Hacked caption",
      pollVotesB: 1,
    })
  );

  // Bob submits a Question sticker reply; Alice (owner) can list all replies; Bob lists only own reply
  await assertSucceeds(
    bobStoryRef.collection("question_answers").doc("ans_bob_1").set({
      storyId: "story_stickers_1",
      storyAuthorId: ALICE_UID,
      responderId: BOB_UID,
      responderHandle: "bob_frame",
      answerText: "Lisbon next month!",
      createdAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    aliceDb.collection("stories").doc("story_stickers_1").collection("question_answers")
      .where("storyId", "==", "story_stickers_1")
      .where("storyAuthorId", "==", ALICE_UID)
      .get()
  );
  await assertSucceeds(
    bobStoryRef.collection("question_answers")
      .where("storyId", "==", "story_stickers_1")
      .where("responderId", "==", BOB_UID)
      .get()
  );
  await assertFails(
    unauthDb.collection("stories").doc("story_stickers_1").collection("question_answers").get()
  );

  // Spoofed storyAuthorId on question answer fails
  await assertFails(
    bobStoryRef.collection("question_answers").doc("ans_spoof").set({
      storyId: "story_stickers_1",
      storyAuthorId: BOB_UID,
      responderId: BOB_UID,
      responderHandle: "bob_frame",
      answerText: "Spoof",
      createdAt: serverTimestamp(),
    })
  );

  // Highlight slide preserves Music + Stickers
  await assertSucceeds(
    aliceDb.collection("story_highlights").doc("hl_stickers").set({
      authorId: ALICE_UID,
      authorHandle: "alice_studio",
      title: "Stickers",
      coverImageKey: "asset:coast",
      visibility: "public",
      slidesCount: 1,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("story_highlights").doc("hl_stickers").collection("slides").doc("sl_s1").set({
      highlightId: "hl_stickers",
      authorId: ALICE_UID,
      visibility: "public",
      storySlideId: "story_stickers_1",
      orderIndex: 0,
      mediaKind: "photo",
      imageKey: "asset:coast",
      videoUrl: "",
      externalSource: "",
      externalUrl: "",
      caption: "Golden hour cafe vibes",
      timeLabel: "Just now",
      musicTitle: "Midnight Horizon",
      musicArtist: "Lumina",
      musicSource: "spotify",
      musicExternalUrl: "https://open.spotify.com/track/4uLU6hMCjMI75M1A2tKUQC",
      musicPreviewUrl: "",
      musicArtworkKey: "asset:neon",
      pollQuestion: "Espresso or Matcha?",
      pollOptionA: "Espresso",
      pollOptionB: "Matcha",
      pollVotesA: 1,
      pollVotesB: 0,
      questionPrompt: "Where are you traveling next?",
      gifStickerKey: "gif:coffee_time",
      gifStickerLabel: "Coffee Time",
      linkUrl: "https://example.com/guide",
      linkLabel: "Read Guide",
      locationSticker: "Kyoto, Japan",
      mentionSticker: "@maya_lens",
      moodSticker: "Cozy",
      createdAt: created,
    })
  );
});

test("Shorts support filters, effects, overlay text, stickers, and remix attribution within rules limits", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("posts").doc("short_creative_1").set({
      ...validPostPayload(ALICE_UID),
      mediaType: "short",
      soundTitle: "Original sound - coastal_lens",
      soundAuthorHandle: "coastal_lens",
      soundSource: "original",
      filterPreset: "WARM_SUNSET",
      effectPreset: "CINEMA_BARS",
      overlayText: "Golden hour walk",
      overlayTextStyle: "WHITE_PILL",
      overlaySticker: "✨ Golden",
      remixSourcePostId: "starter_short_coast",
      remixAuthorHandle: "coastal_lens",
    })
  );

  // Invalid filter preset fails
  await assertFails(
    aliceDb.collection("posts").doc("short_bad_filter").set({
      ...validPostPayload(ALICE_UID),
      mediaType: "short",
      filterPreset: "UNKNOWN_FILTER",
    })
  );

  // Invalid effect preset fails
  await assertFails(
    aliceDb.collection("posts").doc("short_bad_effect").set({
      ...validPostPayload(ALICE_UID),
      mediaType: "short",
      effectPreset: "GLITCH_UNKNOWN",
    })
  );
});

test("Private post owner can increment likes/comments and owner idempotent saves succeed on update", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("posts").doc("post_private_like").set({
      ...validPostPayload(ALICE_UID),
      visibility: "private",
    })
  );

  // Owner can like/comment update their own private post; Bob cannot
  await assertSucceeds(
    aliceDb.collection("posts").doc("post_private_like").update({
      likesCount: 1,
      commentsCount: 1,
      updatedAt: serverTimestamp(),
    })
  );
  await assertFails(
    bobDb.collection("posts").doc("post_private_like").update({
      likesCount: 2,
      updatedAt: serverTimestamp(),
    })
  );

  // Idempotent overwrites on bookmarks, watch_later, downloads, search_history, likes, and imported_videos succeed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("bookmarks").doc("post_1").set({
      postId: "post_1",
      authorHandle: "atelier_milan",
      authorName: "Atelier Milan",
      caption: "First save",
      imageKey: "asset:coffee",
      mediaType: "photo",
      createdAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("bookmarks").doc("post_1").set({
      postId: "post_1",
      authorHandle: "atelier_milan",
      authorName: "Atelier Milan",
      caption: "Updated save",
      imageKey: "asset:coffee",
      mediaType: "photo",
      createdAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("likes").doc("post_1").set({
      postId: "post_1",
      createdAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("likes").doc("post_1").set({
      postId: "post_1",
      createdAt: serverTimestamp(),
    })
  );
});

test("Legacy user profile missing userId or createdAt can backfill cleanly while existing fields stay immutable", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const adminDb = context.firestore();
    await adminDb.collection("users").doc(ALICE_UID).set({
      username: "alice_legacy",
      displayName: "Alice Legacy",
      bio: "Legacy bio",
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = serverTimestamp();

  // Owner can backfill userId & createdAt when switching privacy or saving profile
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      userId: ALICE_UID,
      createdAt: created,
      accountPrivacy: "private",
      updatedAt: serverTimestamp(),
    })
  );

  // Attempting to mutate userId or createdAt afterwards fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      userId: BOB_UID,
      updatedAt: serverTimestamp(),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );
});

test("User profile supports up to 31 social links and profile music within rules limits", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const makeLinks = (count) =>
    Array.from({ length: count }, (_, idx) => ({
      id: `lnk_${idx + 1}`,
      platform: idx % 2 === 0 ? "instagram" : "youtube",
      label: `Link ${idx + 1}`,
      url: `https://example.com/${idx + 1}`,
    }));

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "alice_studio",
      displayName: "Alice",
      profileLinks: makeLinks(31),
      profileMusicTitle: "Midnight Horizon",
      profileMusicArtist: "Lumina",
      profileMusicSource: "spotify",
      profileMusicExternalUrl: "https://open.spotify.com/track/4uLU6hMCjMI75M1A2tKUQC",
      profileMusicPreviewUrl: "https://p.scdn.co/mp3-preview/sample",
      profileMusicArtworkKey: "asset:neon",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // 32 profile links must be rejected by rules
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      profileLinks: makeLinks(32),
      updatedAt: serverTimestamp(),
    })
  );

  // Invalid profileMusicSource must be rejected by rules
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      profileMusicSource: "soundcloud",
      updatedAt: serverTimestamp(),
    })
  );
});

test("Authenticated users can repost photos, videos, posts, shorts, and stories with strict validation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Original public post by Alice
  await assertSucceeds(
    aliceDb.collection("posts").doc("orig_photo_1").set({
      ...validPostPayload(ALICE_UID),
      repostsCount: 0,
    })
  );

  // Bob reposts Alice's photo, video, post, short, and story
  const kinds = ["photo", "video", "post", "short", "story"];
  for (const kind of kinds) {
    const repostDocId = `repost_${kind}_1`;
    await assertSucceeds(
      bobDb.collection("posts").doc(repostDocId).set({
        ...validPostPayload(BOB_UID, { authorHandle: "bob_creator", authorName: "Bob" }),
        mediaType: kind === "short" ? "short" : kind === "video" ? "video" : "photo",
        repostsCount: 0,
        repostOfId: `src_${kind}_1`,
        repostOfAuthorHandle: "alice_studio",
        repostOfKind: kind,
      })
    );
    await assertSucceeds(
      bobDb.collection("users").doc(BOB_UID).collection("reposts").doc(`src_${kind}_1`).set({
        targetId: `src_${kind}_1`,
        targetKind: kind,
        repostPostId: repostDocId,
        createdAt: serverTimestamp(),
      })
    );
  }

  // Bob can increment repostsCount on Alice's public post
  await assertSucceeds(
    bobDb.collection("posts").doc("orig_photo_1").update({
      repostsCount: 1,
      updatedAt: serverTimestamp(),
    })
  );

  // Invalid repostOfKind must fail
  await assertFails(
    bobDb.collection("posts").doc("repost_bad_kind").set({
      ...validPostPayload(BOB_UID, { authorHandle: "bob_creator", authorName: "Bob" }),
      repostOfId: "src_1",
      repostOfAuthorHandle: "alice_studio",
      repostOfKind: "unknown",
    })
  );

  // Invalid targetKind on user reposts subcollection must fail
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).collection("reposts").doc("bad_target").set({
      targetId: "bad_target",
      targetKind: "unknown",
      repostPostId: "repost_photo_1",
      createdAt: serverTimestamp(),
    })
  );

  // Cross-user read/write on reposts subcollection must fail
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("reposts").doc("src_photo_1").get()
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("reposts").doc("injected").set({
      targetId: "injected",
      targetKind: "photo",
      repostPostId: "repost_photo_1",
      createdAt: serverTimestamp(),
    })
  );
});

test("User profile supports bannerImageKey up to 200000 chars and enforces owner-only updates", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "alice_studio",
      displayName: "Alice",
      bannerImageKey: "asset:mar10_banner",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Clear banner to empty string succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      bannerImageKey: "",
      updatedAt: serverTimestamp(),
    })
  );

  // Oversized bannerImageKey (> 200000 chars) fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      bannerImageKey: "x".repeat(200001),
      updatedAt: serverTimestamp(),
    })
  );

  // Cross-user banner update fails
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      bannerImageKey: "asset:mar10_banner",
      updatedAt: serverTimestamp(),
    })
  );
});

test("Authenticated users can create, update, read, and delete Notes with Music, GIF, Emoji, Photo, and Video", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const created = serverTimestamp();

  // Empty note with no text, emoji, music, gif, or media must fail
  await assertFails(
    aliceDb.collection("notes").doc("note_empty").set({
      authorId: ALICE_UID,
      authorHandle: "alice_studio",
      authorName: "Alice",
      authorAvatarKey: "asset:coffee",
      text: "",
      emoji: "",
      musicTitle: "",
      gifKey: "",
      mediaKind: "",
      mediaKey: "",
      videoUrl: "",
      visibility: "public",
      createdAt: created,
      updatedAt: created,
    })
  );

  // First-time get() on own deterministic note before it exists must succeed (upsertNote pre-check),
  // while probing another user's missing note ID must fail
  const noteRef = aliceDb.collection("notes").doc(`note_${ALICE_UID}`);
  const preReadSnap = await assertSucceeds(noteRef.get());
  assert.equal(preReadSnap.exists, false);
  await assertFails(bobDb.collection("notes").doc(`note_${ALICE_UID}`).get());

  // Valid Note with Emoji, Music, GIF, and Photo succeeds
  await assertSucceeds(
    noteRef.set({
      authorId: ALICE_UID,
      authorHandle: "alice_studio",
      authorName: "Alice",
      authorAvatarKey: "asset:coffee",
      text: "MAR10 Day Arcade vibes!",
      emoji: "🎮",
      musicTitle: "MAR10 Retro Chiptune Beat (8-Bit)",
      musicArtist: "arcade_remix",
      musicSource: "original",
      musicExternalUrl: "",
      musicPreviewUrl: "",
      musicArtworkKey: "asset:mar10_banner",
      gifKey: "gif:mar10_coin",
      gifLabel: "MAR10 Coin",
      mediaKind: "photo",
      mediaKey: "asset:mar10_banner",
      videoUrl: "",
      visibility: "public",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Signed-in Bob can read public note; unauthenticated cannot
  await assertSucceeds(bobDb.collection("notes").where("visibility", "==", "public").get());
  await assertFails(unauthDb.collection("notes").where("visibility", "==", "public").get());

  // Alice can update note with Video attachment
  await assertSucceeds(
    noteRef.update({
      authorHandle: "alice_studio",
      authorName: "Alice",
      authorAvatarKey: "asset:coffee",
      text: "Updated note clip",
      emoji: "🎬",
      musicTitle: "",
      musicArtist: "",
      musicSource: "",
      musicExternalUrl: "",
      musicPreviewUrl: "",
      musicArtworkKey: "",
      gifKey: "",
      gifLabel: "",
      mediaKind: "video",
      mediaKey: "asset:neon",
      videoUrl: "content://media/external/video/media/10",
      visibility: "private",
      updatedAt: serverTimestamp(),
    })
  );

  // Private note cannot be read by Bob, and Bob cannot update or delete Alice's note
  await assertFails(bobDb.collection("notes").doc(`note_${ALICE_UID}`).get());
  await assertFails(
    bobDb.collection("notes").doc(`note_${ALICE_UID}`).update({
      text: "Hijacked note",
      updatedAt: serverTimestamp(),
    })
  );
  await assertFails(bobDb.collection("notes").doc(`note_${ALICE_UID}`).delete());

  // Owner can delete own note and subsequent pre-check get() still succeeds
  await assertSucceeds(noteRef.delete());
  const afterDeleteSnap = await assertSucceeds(noteRef.get());
  assert.equal(afterDeleteSnap.exists, false);
});

test("Signed-in reads on missing posts, stories, and highlights return non-existent instead of PERMISSION_DENIED while private docs stay denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = serverTimestamp();

  const missingPost = await assertSucceeds(bobDb.collection("posts").doc("missing_post_1").get());
  assert.equal(missingPost.exists, false);
  const missingStory = await assertSucceeds(bobDb.collection("stories").doc("missing_story_1").get());
  assert.equal(missingStory.exists, false);
  const missingHighlight = await assertSucceeds(
    bobDb.collection("story_highlights").doc("missing_hl_1").get()
  );
  assert.equal(missingHighlight.exists, false);

  // Existing private story and highlight must remain denied to other users
  await assertSucceeds(
    aliceDb.collection("stories").doc("private_story_1").set({
      authorId: ALICE_UID,
      authorHandle: "alice_studio",
      authorAvatarKey: "asset:coffee",
      imageKey: "asset:neon",
      mediaKind: "photo",
      caption: "Private moment",
      visibility: "private",
      createdAt: created,
    })
  );
  await assertFails(bobDb.collection("stories").doc("private_story_1").get());
  await assertSucceeds(aliceDb.collection("stories").doc("private_story_1").get());

  await assertSucceeds(
    aliceDb.collection("story_highlights").doc("private_hl_1").set({
      authorId: ALICE_UID,
      authorHandle: "alice_studio",
      title: "Private Album",
      coverImageKey: "asset:coffee",
      visibility: "private",
      slidesCount: 1,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(bobDb.collection("story_highlights").doc("private_hl_1").get());
  await assertSucceeds(aliceDb.collection("story_highlights").doc("private_hl_1").get());
});
