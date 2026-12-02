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
const ADMIN_UID = "admin_789";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validDoctorPayload(ts, active = true) {
  return {
    name: "Dr. Sarah Mansour",
    specialty: "Cardiology",
    phone: "+216 71 000 111",
    bio: "Board-certified cardiologist with 12 years experience.",
    experienceYears: 12,
    avatarUrl: "",
    clinicAddress: "14 Avenue Habib Bourguiba, Tunis",
    active,
    slotDurationMin: 30,
    schedule: {
      mon: [{ start: "09:00", end: "12:00" }],
      tue: [{ start: "09:00", end: "12:00" }],
      wed: [{ start: "09:00", end: "12:00" }],
      thu: [{ start: "09:00", end: "12:00" }],
      fri: [{ start: "09:00", end: "12:00" }],
      sat: [{ start: "09:00", end: "12:00" }],
      sun: [],
    },
    daysOff: [],
    timezone: "Africa/Tunis",
    consultationFeeMinor: 80000,
    currency: "TND",
    createdAt: ts,
    updatedAt: ts,
  };
}

function validUserPayload(uid, name, email, role, ts) {
  return {
    userId: uid,
    name,
    email,
    role,
    online: true,
    lastLogin: ts,
    createdAt: ts,
    updatedAt: ts,
  };
}

async function seedAdmin(uid, email) {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context
      .firestore()
      .collection("admins")
      .doc(uid)
      .set({
        userId: uid,
        email,
        grantedBy: "console",
        createdAt: new Date(Date.now() - 5000),
      });
  });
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

test("Unauthenticated user: denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("doctors").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("appointments").get());
  await assertFails(unauthDb.collection("admins").doc(ADMIN_UID).get());
});

const SUPERVISOR_UID = "supervisor_benji";
const SUPERVISOR_EMAIL = "kenjirobenji@gmail.com";

test("Supervisor (kenjirobenji@gmail.com) manages /admins/{uid}; delegated admins and users cannot", async () => {
  await seedAdmin(ADMIN_UID, "admin@clinic.example");

  const supervisorDb = testEnv
    .authenticatedContext(SUPERVISOR_UID, {
      email: SUPERVISOR_EMAIL,
      email_verified: true,
    })
    .firestore();
  const spoofedUnverifiedDb = testEnv
    .authenticatedContext("spoof_uid", {
      email: SUPERVISOR_EMAIL,
      email_verified: false,
    })
    .firestore();
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, {
      email: "alice@example.com",
      email_verified: true,
    })
    .firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: "admin@clinic.example",
      email_verified: true,
    })
    .firestore();

  const ts = new Date(Date.now() - 1000);

  // Unverified spoof claiming kenjirobenji@gmail.com is rejected everywhere
  await assertFails(
    spoofedUnverifiedDb.collection("admins").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      grantedBy: "spoof_uid",
      createdAt: ts,
    })
  );
  await assertFails(spoofedUnverifiedDb.collection("admins").get());

  // Patient cannot write /admins/{uid}
  await assertFails(
    aliceDb.collection("admins").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      grantedBy: ALICE_UID,
      createdAt: ts,
    })
  );

  // Delegated admin cannot create, update, or delete /admins/{uid}
  await assertFails(
    adminDb.collection("admins").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      grantedBy: ADMIN_UID,
      createdAt: ts,
    })
  );
  await assertFails(adminDb.collection("admins").doc(ADMIN_UID).delete());

  // Supervisor (verified kenjirobenji@gmail.com) CAN read/list and grant/revoke admin without needing /admins/{supervisorUid}
  await assertSucceeds(supervisorDb.collection("admins").get());
  await assertSucceeds(
    supervisorDb.collection("admins").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      grantedBy: SUPERVISOR_UID,
      createdAt: ts,
    })
  );
  // Supervisor cannot update an admin doc in place (create or delete only)
  await assertFails(
    supervisorDb.collection("admins").doc(ALICE_UID).update({
      email: "changed@example.com",
    })
  );
  // Supervisor CAN revoke admin access
  await assertSucceeds(supervisorDb.collection("admins").doc(ALICE_UID).delete());

  // Delegated admin can read admins list; patient cannot
  await assertSucceeds(adminDb.collection("admins").get());
  await assertFails(aliceDb.collection("admins").get());
});

test("User profile isolation and anti-privilege-escalation (role & email locked)", async () => {
  const ts = new Date(Date.now() - 2000);
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, {
      email: "alice@example.com",
      email_verified: true,
    })
    .firestore();
  const bobDb = testEnv
    .authenticatedContext(BOB_UID, {
      email: "bob@example.com",
      email_verified: true,
    })
    .firestore();

  // Alice cannot self-assign admin role on create
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .set(validUserPayload(ALICE_UID, "Alice", "alice@example.com", "admin", ts))
  );

  // Alice can create her own user profile with role 'user'
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .set(validUserPayload(ALICE_UID, "Alice", "alice@example.com", "user", ts))
  );

  // Alice cannot inject ghost field or escalate role or change email on update
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .update({ online: false, isVerified: true, updatedAt: new Date(Date.now() - 500) })
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .update({ role: "admin", updatedAt: new Date(Date.now() - 500) })
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .update({ email: "spoof@example.com", updatedAt: new Date(Date.now() - 500) })
  );

  // Alice can update her own name, online status, lastLogin
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      name: "Alice M.",
      online: false,
      lastLogin: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob cannot read or list Alice's profile
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
});

test("Admin doctor management and patient read-only directory", async () => {
  await seedAdmin(ADMIN_UID, "admin@clinic.example");
  const ts = new Date(Date.now() - 2000);
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: "admin@clinic.example",
      email_verified: true,
    })
    .firestore();
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, {
      email: "alice@example.com",
      email_verified: true,
    })
    .firestore();

  // Admin creates doctor
  await assertSucceeds(
    adminDb.collection("doctors").doc("doc_1").set(validDoctorPayload(ts))
  );

  // Patient cannot write or delete doctors
  await assertFails(
    aliceDb.collection("doctors").doc("doc_1").update({
      active: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(aliceDb.collection("doctors").doc("doc_1").delete());

  // Patient can read and list doctors
  await assertSucceeds(aliceDb.collection("doctors").doc("doc_1").get());
  await assertSucceeds(aliceDb.collection("doctors").get());
});

test("Booking validation: doctor cross-checks, future date, bidirectional locks & atomic creation", async () => {
  await seedAdmin(ADMIN_UID, "admin@clinic.example");
  const ts = new Date(Date.now() - 2000);
  const futureStart = new Date(Date.now() + 72 * 3600 * 1000);
  const futureEnd = new Date(futureStart.getTime() + 30 * 60000);
  const lockId = "202612050900";

  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: "admin@clinic.example",
      email_verified: true,
    })
    .firestore();
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, {
      email: "alice@example.com",
      email_verified: true,
    })
    .firestore();

  await assertSucceeds(
    adminDb.collection("doctors").doc("doc_active").set(validDoctorPayload(ts, true))
  );
  await assertSucceeds(
    adminDb.collection("doctors").doc("doc_inactive").set(validDoctorPayload(ts, false))
  );

  function buildAppt(overrides = {}) {
    return {
      userId: ALICE_UID,
      patientName: "Alice",
      patientEmail: "alice@example.com",
      doctorId: "doc_active",
      doctorName: "Dr. Sarah Mansour",
      specialty: "Cardiology",
      date: futureStart,
      durationMin: 30,
      endAt: futureEnd,
      status: "confirmed",
      reason: "Routine checkup",
      lockId,
      amountMinor: 80000,
      currency: "TND",
      createdAt: ts,
      updatedAt: ts,
      ...overrides,
    };
  }

  function buildLock(overrides = {}) {
    return {
      doctorId: "doc_active",
      userId: ALICE_UID,
      appointmentId: "appt_1",
      startAt: futureStart,
      createdAt: ts,
      ...overrides,
    };
  }

  // 1. Tampered fee or specialty fails doctor cross-check
  const badFeeBatch = aliceDb.batch();
  badFeeBatch.set(
    aliceDb.collection("doctors").doc("doc_active").collection("bookedSlots").doc(lockId),
    buildLock()
  );
  badFeeBatch.set(
    aliceDb.collection("appointments").doc("appt_1"),
    buildAppt({ amountMinor: 0 })
  );
  await assertFails(badFeeBatch.commit());

  // 2. Inactive doctor fails
  const inactiveBatch = aliceDb.batch();
  inactiveBatch.set(
    aliceDb.collection("doctors").doc("doc_inactive").collection("bookedSlots").doc(lockId),
    buildLock({ doctorId: "doc_inactive" })
  );
  inactiveBatch.set(
    aliceDb.collection("appointments").doc("appt_1"),
    buildAppt({ doctorId: "doc_inactive" })
  );
  await assertFails(inactiveBatch.commit());

  // 3. Past appointment date fails
  const pastStart = new Date(Date.now() - 3600 * 1000);
  const pastEnd = new Date(pastStart.getTime() + 30 * 60000);
  const pastBatch = aliceDb.batch();
  pastBatch.set(
    aliceDb.collection("doctors").doc("doc_active").collection("bookedSlots").doc(lockId),
    buildLock({ startAt: pastStart })
  );
  pastBatch.set(
    aliceDb.collection("appointments").doc("appt_1"),
    buildAppt({ date: pastStart, endAt: pastEnd })
  );
  await assertFails(pastBatch.commit());

  // 4. Mismatched lockId <-> slotId fails bidirectional check
  const mismatchBatch = aliceDb.batch();
  mismatchBatch.set(
    aliceDb.collection("doctors").doc("doc_active").collection("bookedSlots").doc("wrong_slot"),
    buildLock()
  );
  mismatchBatch.set(
    aliceDb.collection("appointments").doc("appt_1"),
    buildAppt({ lockId })
  );
  await assertFails(mismatchBatch.commit());

  // 5. Valid atomic batch booking succeeds
  const validBatch = aliceDb.batch();
  validBatch.set(
    aliceDb.collection("doctors").doc("doc_active").collection("bookedSlots").doc(lockId),
    buildLock()
  );
  validBatch.set(aliceDb.collection("appointments").doc("appt_1"), buildAppt());
  await assertSucceeds(validBatch.commit());
});

test("Cancellation 48-hour enforcement & mandatory atomic lock deletion", async () => {
  await seedAdmin(ADMIN_UID, "admin@clinic.example");
  const ts = new Date(Date.now() - 2000);
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: "admin@clinic.example",
      email_verified: true,
    })
    .firestore();
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, {
      email: "alice@example.com",
      email_verified: true,
    })
    .firestore();

  await assertSucceeds(
    adminDb.collection("doctors").doc("doc_1").set(validDoctorPayload(ts, true))
  );

  // Appointment > 48h from now (eligible for patient cancellation)
  const farStart = new Date(Date.now() + 72 * 3600 * 1000);
  const farEnd = new Date(farStart.getTime() + 30 * 60000);
  const farLock = "202612050900";
  const farBatch = aliceDb.batch();
  farBatch.set(
    aliceDb.collection("doctors").doc("doc_1").collection("bookedSlots").doc(farLock),
    {
      doctorId: "doc_1",
      userId: ALICE_UID,
      appointmentId: "appt_far",
      startAt: farStart,
      createdAt: ts,
    }
  );
  farBatch.set(aliceDb.collection("appointments").doc("appt_far"), {
    userId: ALICE_UID,
    patientName: "Alice",
    patientEmail: "alice@example.com",
    doctorId: "doc_1",
    doctorName: "Dr. Sarah Mansour",
    specialty: "Cardiology",
    date: farStart,
    durationMin: 30,
    endAt: farEnd,
    status: "confirmed",
    reason: "",
    lockId: farLock,
    amountMinor: 80000,
    currency: "TND",
    createdAt: ts,
    updatedAt: ts,
  });
  await assertSucceeds(farBatch.commit());

  // Appointment < 48h from now (12h ahead: blocked from patient cancellation)
  const soonStart = new Date(Date.now() + 12 * 3600 * 1000);
  const soonEnd = new Date(soonStart.getTime() + 30 * 60000);
  const soonLock = "202612020900";
  const soonBatch = aliceDb.batch();
  soonBatch.set(
    aliceDb.collection("doctors").doc("doc_1").collection("bookedSlots").doc(soonLock),
    {
      doctorId: "doc_1",
      userId: ALICE_UID,
      appointmentId: "appt_soon",
      startAt: soonStart,
      createdAt: ts,
    }
  );
  soonBatch.set(aliceDb.collection("appointments").doc("appt_soon"), {
    userId: ALICE_UID,
    patientName: "Alice",
    patientEmail: "alice@example.com",
    doctorId: "doc_1",
    doctorName: "Dr. Sarah Mansour",
    specialty: "Cardiology",
    date: soonStart,
    durationMin: 30,
    endAt: soonEnd,
    status: "confirmed",
    reason: "",
    lockId: soonLock,
    amountMinor: 80000,
    currency: "TND",
    createdAt: ts,
    updatedAt: ts,
  });
  await assertSucceeds(soonBatch.commit());

  // Patient CANNOT delete lock standalone without cancelling appointment
  await assertFails(
    aliceDb.collection("doctors").doc("doc_1").collection("bookedSlots").doc(farLock).delete()
  );

  // Patient CANNOT cancel far appointment without deleting lock in same batch
  await assertFails(
    aliceDb.collection("appointments").doc("appt_far").update({
      status: "cancelled",
      cancelledBy: ALICE_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Patient CANNOT cancel soon (< 48h) appointment even if deleting lock
  const soonCancelBatch = aliceDb.batch();
  soonCancelBatch.update(aliceDb.collection("appointments").doc("appt_soon"), {
    status: "cancelled",
    cancelledBy: ALICE_UID,
    updatedAt: new Date(Date.now() - 500),
  });
  soonCancelBatch.delete(
    aliceDb.collection("doctors").doc("doc_1").collection("bookedSlots").doc(soonLock)
  );
  await assertFails(soonCancelBatch.commit());

  // Patient CAN cancel far (> 48h) appointment WITH atomic lock deletion
  const farCancelBatch = aliceDb.batch();
  farCancelBatch.update(aliceDb.collection("appointments").doc("appt_far"), {
    status: "cancelled",
    cancelledBy: ALICE_UID,
    updatedAt: new Date(Date.now() - 500),
  });
  farCancelBatch.delete(
    aliceDb.collection("doctors").doc("doc_1").collection("bookedSlots").doc(farLock)
  );
  await assertSucceeds(farCancelBatch.commit());

  // Admin CAN still cancel the < 48h appointment
  const adminCancelBatch = adminDb.batch();
  adminCancelBatch.update(adminDb.collection("appointments").doc("appt_soon"), {
    status: "cancelled",
    cancelledBy: ADMIN_UID,
    updatedAt: new Date(Date.now() - 500),
  });
  adminCancelBatch.delete(
    adminDb.collection("doctors").doc("doc_1").collection("bookedSlots").doc(soonLock)
  );
  await assertSucceeds(adminCancelBatch.commit());
});
