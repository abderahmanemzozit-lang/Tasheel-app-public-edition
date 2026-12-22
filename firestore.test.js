const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_user_001";
const BOB_UID = "bob_user_002";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfile(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    uid,
    username: "Amina",
    email: "amina@tasheel.app",
    authProvider: "google.com",
    onboardingCompleted: true,
    preferredLanguage: "ar",
    profileInitialized: true,
    createdAt: now,
    updatedAt: now,
    ...overrides,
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any user profile or subcollections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID)));
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("tasks").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("goals").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("notes").get());
});

test("Owner can create, read, update, and delete minimal UserProfile; no list allowed", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const profileRef = alice.collection("users").doc(ALICE_UID);

  await assertSucceeds(profileRef.set(validProfile(ALICE_UID, {
    discoverySource: "youtube",
    selectedInterests: ["tasks", "goals"],
    welcomeShown: false,
  })));
  await assertSucceeds(profileRef.get());
  await assertFails(alice.collection("users").get());

  // Partial update of mutable fields succeeds
  await assertSucceeds(profileRef.update({
    username: "Amina Benali",
    preferredLanguage: "en",
    welcomeShown: true,
    updatedAt: new Date(Date.now() - 500),
  }));

  // Immutable createdAt and uid mutations fail
  await assertFails(profileRef.update({
    createdAt: new Date(Date.now() - 100),
    updatedAt: new Date(Date.now() - 100),
  }));
  await assertFails(profileRef.update({
    uid: BOB_UID,
    updatedAt: new Date(Date.now() - 100),
  }));

  // Ghost field / password injection fails
  await assertFails(alice.collection("users").doc(ALICE_UID).update({
    password: "should_never_be_stored",
    updatedAt: new Date(Date.now() - 100),
  }));

  // Future timestamp fails
  await assertFails(alice.collection("users").doc(ALICE_UID).update({
    username: "Future",
    updatedAt: new Date(Date.now() + 120000),
  }));

  // Owner can delete own profile
  await assertSucceeds(profileRef.delete());
});

test("Cross-user isolation: Bob cannot read, update, or delete Alice's profile or data", async () => {
  const now = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID));
    await db.collection("users").doc(ALICE_UID).collection("tasks").doc("t1").set({
      title: "Alice Task",
      completed: false,
      priority: "high",
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("users").doc(ALICE_UID).collection("notes").doc("n1").set({
      title: "Private Note",
      body: "Confidential",
      createdAt: now,
      updatedAt: now,
    });
  });

  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(bob.collection("users").doc(ALICE_UID).update({ username: "Hacked", updatedAt: new Date(Date.now() - 100) }));
  await assertFails(bob.collection("users").doc(ALICE_UID).delete());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("tasks").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("tasks").doc("t1").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("notes").doc("n1").delete());
});

test("Tasks, goals, notes, and privacy_requests enforce Kotlin-aligned schemas and reject @DocumentId field", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 3000);

  // Tasks: valid create/list/update/delete
  const taskRef = alice.collection("users").doc(ALICE_UID).collection("tasks").doc("task_1");
  await assertSucceeds(taskRef.set({
    title: "Plan week",
    completed: false,
    priority: "medium",
    createdAt: now,
    updatedAt: now,
  }));
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("tasks").get());
  await assertSucceeds(taskRef.update({ completed: true, updatedAt: new Date(Date.now() - 500) }));
  await assertFails(alice.collection("users").doc(ALICE_UID).collection("tasks").doc("task_bad").set({
    id: "task_bad",
    title: "Should fail",
    completed: false,
    priority: "low",
    createdAt: now,
    updatedAt: now,
  }));
  await assertSucceeds(taskRef.delete());

  // Goals: bounds check 0..100
  const goalRef = alice.collection("users").doc(ALICE_UID).collection("goals").doc("goal_1");
  await assertSucceeds(goalRef.set({
    title: "Read 12 books",
    progressPercent: 25,
    completed: false,
    createdAt: now,
    updatedAt: now,
  }));
  await assertFails(goalRef.update({ progressPercent: 150, updatedAt: new Date(Date.now() - 500) }));
  await assertSucceeds(goalRef.update({ progressPercent: 100, completed: true, updatedAt: new Date(Date.now() - 500) }));

  // Notes: valid create & oversized body rejected
  const noteRef = alice.collection("users").doc(ALICE_UID).collection("notes").doc("note_1");
  await assertSucceeds(noteRef.set({
    title: "Meeting summary",
    body: "Key decisions...",
    createdAt: now,
    updatedAt: now,
  }));
  await assertFails(noteRef.update({ body: "x".repeat(4001), updatedAt: new Date(Date.now() - 500) }));

  // Privacy requests: client can create submitted request but cannot self-complete
  const reqRef = alice.collection("users").doc(ALICE_UID).collection("privacy_requests").doc("req_1");
  await assertSucceeds(reqRef.set({
    requestType: "access",
    summary: "Request copy of stored account data.",
    status: "submitted",
    createdAt: now,
    updatedAt: now,
  }));
  await assertFails(reqRef.update({ status: "completed", updatedAt: new Date(Date.now() - 500) }));
});

test("Extended rebuild collections (focus_sessions, inbox, ai_action_logs, rich notes/tasks) enforce owner-only validation", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Rich task
  const taskRef = alice.collection("users").doc(ALICE_UID).collection("tasks").doc("rich_task_1");
  await assertSucceeds(taskRef.set({
    title: "Ship Tasheel rebuild",
    description: "Offline-first Room + Firestore",
    completed: false,
    priority: "high",
    status: "in_progress",
    category: "work",
    estimatedMinutes: 45,
    dailyPriority: true,
    recurrenceRule: "none",
    archived: false,
    subtasksJson: "[]",
    clientUpdatedAtMs: Date.now() - 2000,
    createdAt: now,
    updatedAt: now,
  }));

  // Rich note with native block JSON
  const noteRef = alice.collection("users").doc(ALICE_UID).collection("notes").doc("rich_note_1");
  await assertSucceeds(noteRef.set({
    title: "Quarterly Plan",
    body: "Q1 targets",
    previewText: "Q1 targets",
    category: "work",
    pinned: true,
    archived: false,
    usesPlusFeatures: true,
    blocksJson: JSON.stringify([{ id: "b1", type: "heading", content: "Q1" }]),
    clientUpdatedAtMs: Date.now() - 2000,
    createdAt: now,
    updatedAt: now,
  }));

  // Focus session (immutable once created)
  const focusRef = alice.collection("users").doc(ALICE_UID).collection("focus_sessions").doc("fs_1");
  await assertSucceeds(focusRef.set({
    mode: "focus",
    plannedSeconds: 1500,
    actualSeconds: 1500,
    completed: true,
    startedAtMs: Date.now() - 1600000,
    endedAtMs: Date.now() - 100000,
    createdAt: now,
    updatedAt: now,
  }));
  await assertFails(focusRef.update({ completed: false, updatedAt: new Date(Date.now() - 500) }));
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("focus_sessions").get());

  // Inbox item
  const inboxRef = alice.collection("users").doc(ALICE_UID).collection("inbox").doc("in_1");
  await assertSucceeds(inboxRef.set({
    content: "Read CNDP Law 09-08 summary",
    processed: false,
    createdAt: now,
    updatedAt: now,
  }));
  await assertSucceeds(inboxRef.update({ processed: true, convertedType: "task", updatedAt: new Date(Date.now() - 500) }));
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("inbox").doc("in_1").get());

  // AI action log rejects API key injection
  const logRef = alice.collection("users").doc(ALICE_UID).collection("ai_action_logs").doc("log_1");
  await assertSucceeds(logRef.set({
    actionName: "create_task",
    targetType: "task",
    targetId: "rich_task_1",
    summary: "Created task via AI assistant",
    status: "executed",
    createdAt: now,
  }));
  await assertFails(alice.collection("users").doc(ALICE_UID).collection("ai_action_logs").doc("log_bad").set({
    actionName: "create_task",
    targetType: "task",
    summary: "Should fail",
    status: "executed",
    apiKey: "secret",
    createdAt: now,
  }));
});

