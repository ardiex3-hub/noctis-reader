const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_reader_1";
const BOB_UID = "bob_reader_2";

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

function validBookPayload(ts) {
  return {
    title: "Filosofi Malam",
    author: "A. Kartawidjaja",
    format: "CLASSIC",
    category: "Filsafat",
    coverKey: "midnight",
    fileSizeBytes: 42000,
    totalPages: 12,
    currentPage: 0,
    progressPercent: 0,
    currentChapter: 0,
    favorite: false,
    bundledKey: "filosofi_malam",
    readingStatus: "WANT_TO_READ",
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated users cannot read or write any user collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 2000);
  await assertFails(unauth.collection(`users/${ALICE_UID}/books`).get());
  await assertFails(
    unauth.doc(`users/${ALICE_UID}/books/book_1`).set(validBookPayload(ts))
  );
  await assertFails(
    unauth.doc(`users/${ALICE_UID}/preferences/reader`).get()
  );
});

test("Owner can create, list, partially update, and delete books; rejects invalid fields and cross-user access", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/books/book_1`).set(validBookPayload(ts))
  );
  await assertSucceeds(alice.collection(`users/${ALICE_UID}/books`).get());

  // Cross-user isolation
  await assertFails(bob.doc(`users/${ALICE_UID}/books/book_1`).get());
  await assertFails(bob.collection(`users/${ALICE_UID}/books`).get());
  await assertFails(
    bob.doc(`users/${ALICE_UID}/books/book_1`).update({
      currentPage: 3,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Valid partial progress sync update
  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/books/book_1`).update({
      currentPage: 4,
      progressPercent: 33.3,
      currentChapter: 1,
      chapterTitle: "Bab II: Keheningan",
      readingStatus: "READING",
      lastDevice: "Pixel 9 Pro",
      lastReadAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject createdAt overwrite
  await assertFails(
    alice.doc(`users/${ALICE_UID}/books/book_1`).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject extra @DocumentId 'id' field on create
  await assertFails(
    alice.doc(`users/${ALICE_UID}/books/book_2`).set({
      ...validBookPayload(ts),
      id: "book_2",
    })
  );

  // Reject future timestamp
  await assertFails(
    alice.doc(`users/${ALICE_UID}/books/book_3`).set({
      ...validBookPayload(new Date(Date.now() + 60000)),
    })
  );

  await assertSucceeds(alice.doc(`users/${ALICE_UID}/books/book_1`).delete());
});

test("Owner can manage annotations, reading sessions, folders, and reader preferences", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 3000);

  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/annotations/ann_1`).set({
      bookId: "book_1",
      bookTitle: "Filosofi Malam",
      chapterTitle: "Bab I",
      pageNumber: 2,
      excerpt: "Malam adalah cermin kejujuran batin manusia.",
      note: "Metafora kontemplatif tentang kesunyian sebagai ruang refleksi.",
      category: "AI_INSIGHT",
      highlightColor: "GOLD",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/readingSessions/sess_1`).set({
      bookId: "book_1",
      bookTitle: "Filosofi Malam",
      category: "Filsafat",
      dateKey: "2027-01-01",
      durationSeconds: 900,
      pagesRead: 8,
      wordsRead: 2100,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject invalid dateKey format
  await assertFails(
    alice.doc(`users/${ALICE_UID}/readingSessions/sess_bad`).set({
      bookId: "book_1",
      bookTitle: "Filosofi Malam",
      category: "Filsafat",
      dateKey: "01-01-2027",
      durationSeconds: 60,
      pagesRead: 1,
      wordsRead: 250,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/folders/fld_1`).set({
      displayName: "Ebooks",
      treeUri: "content://com.android.externalstorage.documents/tree/primary%3AEbooks",
      bookCount: 4,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/preferences/reader`).set({
      themeMode: "OBSIDIAN",
      fontFamily: "LORA",
      fontSizeSp: 18.0,
      lineHeightMultiplier: 1.65,
      marginDp: 24.0,
      warmthLevel: 0.18,
      brightness: 0.9,
      dailyGoalMinutes: 30,
      ttsRate: 1.0,
      ttsPitch: 1.0,
      keepScreenOn: true,
      pdfNightInvert: true,
      updatedAt: ts,
    })
  );

  // Reject wrong pref doc ID
  await assertFails(
    alice.doc(`users/${ALICE_UID}/preferences/other`).set({
      themeMode: "OBSIDIAN",
      fontFamily: "LORA",
      fontSizeSp: 18.0,
      lineHeightMultiplier: 1.65,
      marginDp: 24.0,
      warmthLevel: 0.18,
      brightness: 0.9,
      dailyGoalMinutes: 30,
      ttsRate: 1.0,
      ttsPitch: 1.0,
      keepScreenOn: true,
      pdfNightInvert: true,
      updatedAt: ts,
    })
  );
});
