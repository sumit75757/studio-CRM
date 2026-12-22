const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_owner_123";
const ALICE_EMAIL = "alice@example.com";
const BOB_UID = "bob_team_456";
const BOB_EMAIL = "bob@example.com";
const EVE_UID = "eve_stranger_789";
const EVE_EMAIL = "eve@example.com";
const STUDIO_ID = "studio_alice_123";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

function makeStudio(overrides = {}) {
  const ts = pastDate(10000);
  return {
    name: "Apt Aura Studio",
    ownerId: ALICE_UID,
    memberUids: [ALICE_UID],
    memberEmails: [ALICE_EMAIL],
    pendingInviteEmails: [],
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function makeInquiry(uid, overrides = {}) {
  const ts = pastDate(10000);
  return {
    clientName: "Aarav & Meera",
    phone: "+91 98765 43210",
    eventType: "Wedding",
    eventDate: "2026-12-25",
    description: "2-day wedding coverage",
    requirement: "2 photographers, drone",
    estimatedBudget: 85000,
    source: "Instagram",
    status: "open",
    closedReason: "",
    linkedOrderId: "",
    createdBy: uid,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function makeOrder(uid, overrides = {}) {
  const ts = pastDate(10000);
  return {
    linkedInquiryId: "",
    clientName: "Riya Shah",
    eventType: "Pre-Wedding",
    eventDate: "2026-12-28",
    orderStatus: "confirmed",
    totalOrderAmount: 50000,
    amountReceived: 20000,
    balanceDue: 30000,
    totalExpenses: 12000,
    netProfit: 38000,
    expenses: [
      {
        category: "Photographer",
        label: "Lead Photographer",
        amount: 12000,
        paidTo: "Karan",
        paidBy: "Studio Owner",
        paymentStatus: "pending",
        notes: "",
      },
    ],
    notes: "Outdoor shoot",
    createdBy: uid,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function makeAccessory(uid, overrides = {}) {
  const ts = pastDate(10000);
  return {
    item: "Godox AD200 Pro",
    category: "Lighting",
    amount: 24500,
    vendor: "Foto Circle",
    purchaseDate: "2026-12-10",
    notes: "1 year warranty",
    createdBy: uid,
    createdAt: ts,
    updatedAt: ts,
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

test("Unauthenticated users cannot read or write studio or CRM collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("studios").doc(STUDIO_ID).get());
  await assertFails(unauth.collection("studios").doc(STUDIO_ID).set(makeStudio()));
  await assertFails(unauth.collection("studios").doc(STUDIO_ID).collection("inquiries").get());
  await assertFails(unauth.collection("studios").doc(STUDIO_ID).collection("orders").get());
  await assertFails(unauth.collection("studios").doc(STUDIO_ID).collection("accessories").get());
});

test("Owner can create studio, query memberUids, and reject unfiltered list query", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID, {
    email: ALICE_EMAIL,
    email_verified: true,
  }).firestore();

  await assertSucceeds(alice.collection("studios").doc(STUDIO_ID).set(makeStudio()));
  await assertSucceeds(alice.collection("studios").where("memberUids", "array-contains", ALICE_UID).get());
  await assertFails(alice.collection("studios").get());
});

test("Team invite full-permission flow: verified email join grants full CRUD, unverified/stranger blocked", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID, {
    email: ALICE_EMAIL,
    email_verified: true,
  }).firestore();
  const bobUnverified = testEnv.authenticatedContext(BOB_UID, {
    email: BOB_EMAIL,
    email_verified: false,
  }).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID, {
    email: BOB_EMAIL,
    email_verified: true,
  }).firestore();
  const eve = testEnv.authenticatedContext(EVE_UID, {
    email: EVE_EMAIL,
    email_verified: true,
  }).firestore();

  await assertSucceeds(alice.collection("studios").doc(STUDIO_ID).set(makeStudio()));

  // Alice invites Bob by email
  await assertSucceeds(
    alice.collection("studios").doc(STUDIO_ID).update({
      pendingInviteEmails: [BOB_EMAIL],
      updatedAt: pastDate(2000),
    })
  );

  // Stranger cannot read or join
  await assertFails(eve.collection("studios").doc(STUDIO_ID).get());
  await assertFails(
    eve.collection("studios").doc(STUDIO_ID).update({
      memberUids: [ALICE_UID, EVE_UID],
      memberEmails: [ALICE_EMAIL, EVE_EMAIL],
      pendingInviteEmails: [BOB_EMAIL],
      updatedAt: pastDate(1000),
    })
  );

  // Unverified email spoof cannot see or accept invite
  await assertFails(bobUnverified.collection("studios").doc(STUDIO_ID).get());
  await assertFails(
    bobUnverified.collection("studios").doc(STUDIO_ID).update({
      memberUids: [ALICE_UID, BOB_UID],
      memberEmails: [ALICE_EMAIL, BOB_EMAIL],
      pendingInviteEmails: [],
      updatedAt: pastDate(1000),
    })
  );

  // Verified Bob sees invite via query and accepts
  await assertSucceeds(
    bob.collection("studios").where("pendingInviteEmails", "array-contains", BOB_EMAIL).get()
  );
  await assertSucceeds(
    bob.collection("studios").doc(STUDIO_ID).update({
      memberUids: [ALICE_UID, BOB_UID],
      memberEmails: [ALICE_EMAIL, BOB_EMAIL],
      pendingInviteEmails: [],
      updatedAt: pastDate(1000),
    })
  );

  // Bob now has FULL permissions across inquiries, orders, accessories
  const bobInqRef = bob.collection("studios").doc(STUDIO_ID).collection("inquiries").doc("inq_1");
  await assertSucceeds(bobInqRef.set(makeInquiry(BOB_UID)));
  await assertSucceeds(bobInqRef.update({ status: "closed-won", updatedAt: pastDate(500) }));

  const bobOrdRef = bob.collection("studios").doc(STUDIO_ID).collection("orders").doc("ord_1");
  await assertSucceeds(bobOrdRef.set(makeOrder(BOB_UID)));
  await assertSucceeds(bobOrdRef.update({ orderStatus: "confirmed", updatedAt: pastDate(500) }));

  const bobAccRef = bob.collection("studios").doc(STUDIO_ID).collection("accessories").doc("acc_1");
  await assertSucceeds(bobAccRef.set(makeAccessory(BOB_UID)));
  await assertSucceeds(bobAccRef.update({ amount: 25000, updatedAt: pastDate(500) }));

  // Alice can also read and delete Bob's items
  await assertSucceeds(alice.collection("studios").doc(STUDIO_ID).collection("inquiries").get());
  await assertSucceeds(alice.collection("studios").doc(STUDIO_ID).collection("orders").get());
  await assertSucceeds(alice.collection("studios").doc(STUDIO_ID).collection("accessories").get());
  await assertSucceeds(bobInqRef.delete());

  // Bob CANNOT remove Alice (owner)
  await assertFails(
    bob.collection("studios").doc(STUDIO_ID).update({
      memberUids: [BOB_UID],
      memberEmails: [BOB_EMAIL],
      updatedAt: pastDate(400),
    })
  );

  // Alice CAN remove Bob, revoking access immediately
  await assertSucceeds(
    alice.collection("studios").doc(STUDIO_ID).update({
      memberUids: [ALICE_UID],
      memberEmails: [ALICE_EMAIL],
      updatedAt: pastDate(300),
    })
  );
  await assertFails(bob.collection("studios").doc(STUDIO_ID).collection("orders").get());
});

test("Schema validation blocks ghost fields, @DocumentId id key, future timestamps, and immutable createdAt changes", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID, {
    email: ALICE_EMAIL,
    email_verified: true,
  }).firestore();
  await assertSucceeds(alice.collection("studios").doc(STUDIO_ID).set(makeStudio()));

  const inqCol = alice.collection("studios").doc(STUDIO_ID).collection("inquiries");

  // Extra @DocumentId 'id' field rejected
  await assertFails(inqCol.doc("inq_bad1").set(makeInquiry(ALICE_UID, { id: "inq_bad1" })));

  // Ghost field rejected
  await assertFails(inqCol.doc("inq_bad2").set(makeInquiry(ALICE_UID, { isAdmin: true })));

  // Future timestamp rejected
  await assertFails(
    inqCol.doc("inq_bad3").set(makeInquiry(ALICE_UID, { createdAt: new Date(Date.now() + 60000) }))
  );

  // Valid create followed by immutable createdAt mutation rejected
  await assertSucceeds(inqCol.doc("inq_ok").set(makeInquiry(ALICE_UID)));
  await assertFails(
    inqCol.doc("inq_ok").update({ createdAt: pastDate(100), updatedAt: pastDate(100) })
  );
});
