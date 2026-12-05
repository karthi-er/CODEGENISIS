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
const PROJ_ID = "proj_001";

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

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

function validProjectPayload(uid = ALICE_UID) {
  const now = pastDate();
  return {
    userId: uid,
    name: "Student Management System",
    description: "Full-stack FastAPI + React system",
    prompt: "Build a student management system with auth and attendance",
    techStack: "FastAPI, PostgreSQL, React, TypeScript",
    status: "RUNNING",
    currentStage: "Requirement Analyst",
    qualityScore: 0,
    testPassRate: 0,
    filesCount: 0,
    bugsFixedCount: 0,
    architectureSummary: "",
    requirementsSummary: "",
    documentationMarkdown: "",
    reviewSummary: "",
    createdAt: now,
    updatedAt: now,
  };
}

test("Unauthenticated user: cannot read or write any user or project data", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("projects").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("projects")
      .doc(PROJ_ID)
      .set(validProjectPayload(ALICE_UID))
  );
});

test("User profile & settings: owner CRUD succeeds, cross-user and ghost fields fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Dev",
      email: "alice@example.com",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastDate(1000),
    })
  );

  // Reject list on /users
  await assertFails(aliceDb.collection("users").get());

  // Cross-user read denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());

  // User settings
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("settings")
      .doc("preferences")
      .set({
        userId: ALICE_UID,
        preferredModel: "gemini-4-hydrogen",
        sandboxTimeoutSec: 30,
        sandboxMemoryMb: 512,
        requireApprovalGate: false,
        autoDebugEnabled: true,
        createdAt: ts,
        updatedAt: ts,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("settings")
      .doc("preferences")
      .update({
        preferredModel: "gemini-3.5-flash-lite",
        requireApprovalGate: true,
        updatedAt: pastDate(1000),
      })
  );

  // Invalid model name rejected
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("settings")
      .doc("preferences")
      .update({
        preferredModel: "gpt-invalid",
        updatedAt: pastDate(500),
      })
  );
});

test("Projects & subcollections: create, partial update, queries, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const projRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("projects")
    .doc(PROJ_ID);

  // Create project
  await assertSucceeds(projRef.set(validProjectPayload(ALICE_UID)));

  // Reject @DocumentId "id" injection in payload
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("projects")
      .doc("proj_bad")
      .set({ ...validProjectPayload(ALICE_UID), id: "proj_bad" })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("projects")
      .doc("proj_future")
      .set({
        ...validProjectPayload(ALICE_UID),
        createdAt: new Date(Date.now() + 60000),
      })
  );

  // Partial update on project
  await assertSucceeds(
    projRef.update({
      status: "COMPLETED",
      currentStage: "Documentation Agent",
      qualityScore: 94,
      testPassRate: 100,
      filesCount: 8,
      updatedAt: pastDate(1000),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    projRef.update({
      createdAt: pastDate(100),
      updatedAt: pastDate(100),
    })
  );

  // Query projects list
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("projects")
      .orderBy("updatedAt", "desc")
      .get()
  );

  // Bob cannot list or get Alice's projects
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("projects").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("projects")
      .doc(PROJ_ID)
      .get()
  );

  const ts = pastDate(2000);

  // Create file inside project
  await assertSucceeds(
    projRef.collection("files").doc("file_1").set({
      userId: ALICE_UID,
      projectId: PROJ_ID,
      path: "backend/main.py",
      name: "main.py",
      language: "python",
      content: "from fastapi import FastAPI\napp = FastAPI()\n",
      agentAuthor: "Code Generation Agent",
      sizeBytes: 45,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Orphan file without existing parent project must fail
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("projects")
      .doc("nonexistent_proj")
      .collection("files")
      .doc("file_x")
      .set({
        userId: ALICE_UID,
        projectId: "nonexistent_proj",
        path: "main.py",
        name: "main.py",
        language: "python",
        content: "print('hi')",
        agentAuthor: "Code Generation Agent",
        sizeBytes: 11,
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // Agent task create & update
  await assertSucceeds(
    projRef.collection("agentTasks").doc("agent_1").set({
      userId: ALICE_UID,
      projectId: PROJ_ID,
      agentId: "req_analyst",
      agentName: "Requirement Analyst",
      stageOrder: 1,
      status: "RUNNING",
      summary: "Extracting functional requirements",
      outputPreview: "",
      durationMs: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    projRef.collection("agentTasks").doc("agent_1").update({
      status: "COMPLETED",
      summary: "Extracted 6 requirements",
      outputPreview: "{\"functional\": 4}",
      durationMs: 1420,
      updatedAt: pastDate(500),
    })
  );

  // Requirement, agent log, execution log, debug record, test result, version
  await assertSucceeds(
    projRef.collection("requirements").doc("req_1").set({
      userId: ALICE_UID,
      projectId: PROJ_ID,
      category: "FUNCTIONAL",
      title: "Student Registration",
      description: "Allow admins to register new students.",
      priority: "HIGH",
      createdAt: ts,
    })
  );

  await assertSucceeds(
    projRef.collection("agentLogs").doc("log_1").set({
      userId: ALICE_UID,
      projectId: PROJ_ID,
      agentName: "Requirement Analyst",
      level: "SUCCESS",
      message: "Requirements specification validated.",
      createdAt: ts,
    })
  );

  await assertSucceeds(
    projRef.collection("executionLogs").doc("exec_1").set({
      userId: ALICE_UID,
      projectId: PROJ_ID,
      command: "python -m py_compile backend/main.py",
      stdout: "Syntax check passed.",
      stderr: "",
      exitCode: 0,
      durationMs: 180,
      memoryMb: 42,
      status: "PASSED",
      createdAt: ts,
    })
  );

  await assertSucceeds(
    projRef.collection("debugHistory").doc("dbg_1").set({
      userId: ALICE_UID,
      projectId: PROJ_ID,
      filePath: "backend/main.py",
      errorSummary: "Missing CORS middleware",
      rootCause: "Frontend origin blocked by browser policy",
      fixDescription: "Added CORSMiddleware to FastAPI app",
      resolved: true,
      createdAt: ts,
    })
  );

  await assertSucceeds(
    projRef.collection("testResults").doc("tst_1").set({
      userId: ALICE_UID,
      projectId: PROJ_ID,
      suiteName: "tests/test_api.py",
      testName: "test_create_student_201",
      status: "PASSED",
      durationMs: 45,
      details: "Assertion 201 == 201 passed",
      createdAt: ts,
    })
  );

  await assertSucceeds(
    projRef.collection("versions").doc("ver_1").set({
      userId: ALICE_UID,
      projectId: PROJ_ID,
      versionLabel: "v1.0.0",
      commitMessage: "Initial autonomous build",
      fileCount: 8,
      createdAt: ts,
    })
  );

  // List subcollections succeeds for owner
  await assertSucceeds(projRef.collection("files").get());
  await assertSucceeds(projRef.collection("agentTasks").get());
  await assertSucceeds(projRef.collection("requirements").get());
  await assertSucceeds(projRef.collection("agentLogs").get());
  await assertSucceeds(projRef.collection("executionLogs").get());
  await assertSucceeds(projRef.collection("debugHistory").get());
  await assertSucceeds(projRef.collection("testResults").get());
  await assertSucceeds(projRef.collection("versions").get());
});
