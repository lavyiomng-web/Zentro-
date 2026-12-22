import { test, before, after } from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import {
  initializeTestEnvironment,
  assertSucceeds,
  assertFails,
} from "@firebase/rules-unit-testing";

const DATABASE_ID = "ai-studio-android-zentro-0f35ad56-d2d3-4ae6-b03a-41039d4bcff9";
const PROJECT_ID = "gen-lang-client-0362762004";

let testEnv;

before(async () => {
  const rules = fs.readFileSync("firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: "127.0.0.1",
      port: 8085,
      databaseId: DATABASE_ID,
    },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

test("denies unauthenticated access to user profile and docs", async () => {
  const db = testEnv.unauthenticatedContext().firestore(DATABASE_ID);
  await assertFails(db.doc("users/alice").get());
  await assertFails(db.collection("users/alice/docs").get());
});

test("owner can create and read own profile, docs, notes, and events", async () => {
  const aliceDb = testEnv.authenticatedContext("alice").firestore(DATABASE_ID);
  const past = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.doc("users/alice").set({
      uid: "alice",
      displayName: "Alice",
      googleEmail: "alice@gmail.com",
      zentroEmail: "alice@zentro.mail",
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users/alice/docs").add({
      userId: "alice",
      title: "Project Plan",
      content: "Launch Zentro workspace",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users/alice/notes").add({
      userId: "alice",
      title: "Quick Note",
      body: "Try Zentro Play",
      colorKey: "default",
      pinned: true,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users/alice/events").add({
      userId: "alice",
      title: "Team Sync",
      dateIso: "2026-12-22",
      timeLabel: "10:00 AM",
      location: "Zentro Meet",
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("blocks cross-user reads and writes", async () => {
  const bobDb = testEnv.authenticatedContext("bob").firestore(DATABASE_ID);
  const past = new Date(Date.now() - 1000);
  await assertFails(bobDb.doc("users/alice").get());
  await assertFails(
    bobDb.collection("users/alice/docs").add({
      userId: "bob",
      title: "Tamper",
      content: "Should fail",
      createdAt: past,
      updatedAt: past,
    })
  );
});
