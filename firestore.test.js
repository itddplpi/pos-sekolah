const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const SATPAM_UID = "satpam_alice";
const OUTSIDER_UID = "outsider_bob";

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

test("Unauthenticated user: denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(SATPAM_UID).get());
  await assertFails(unauthDb.collection("patrol_logs").get());
  await assertFails(unauthDb.collection("packages").get());
  await assertFails(unauthDb.collection("guest_logs").get());
  await assertFails(unauthDb.collection("employee_logs").get());
  await assertFails(unauthDb.collection("stakeholder_notifications").get());
});

test("UserProfile: owner can create and update role/GA email, outsider denied", async () => {
  const satpamDb = testEnv.authenticatedContext(SATPAM_UID).firestore();
  const outsiderDb = testEnv.authenticatedContext(OUTSIDER_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    satpamDb.collection("users").doc(SATPAM_UID).set({
      userId: SATPAM_UID,
      displayName: "Bapak Hendra (Satpam)",
      email: "hendra@sekolah.sch.id",
      whatsappNumber: "6281234567890",
      gaHeadEmail: "ga.kepala@sekolah.sch.id",
      waGroupInviteUrl: "https://chat.whatsapp.com/sekolah-smart",
      activeRole: "SATPAM",
      assignedLevels: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Update activeRole and whatsappNumber
  await assertSucceeds(
    satpamDb.collection("users").doc(SATPAM_UID).update({
      activeRole: "GENERAL_AFFAIR",
      whatsappNumber: "6281299988877",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Outsider cannot read or write user profile PII
  await assertFails(outsiderDb.collection("users").doc(SATPAM_UID).get());
  await assertFails(
    outsiderDb.collection("users").doc(SATPAM_UID).update({
      activeRole: "MANAJEMEN",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("PatrolLog: valid Aman Terkendali and Ada Catatan succeed; Ada Catatan without chronology fails", async () => {
  const satpamDb = testEnv.authenticatedContext(SATPAM_UID).firestore();
  const outsiderDb = testEnv.authenticatedContext(OUTSIDER_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    satpamDb.collection("patrol_logs").doc("patrol_1").set({
      createdByUid: SATPAM_UID,
      memberUids: [SATPAM_UID],
      checkpointCode: "QR-GERBANG-UTAMA",
      checkpointName: "Gerbang Utama",
      status: "AMAN_TERKENDALI",
      chronology: "",
      reporterName: "Bapak Hendra",
      reporterWa: "6281234567890",
      gaEmailTarget: "ga@sekolah.sch.id",
      emailDispatched: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Ada catatan requires chronology >= 3 chars
  await assertFails(
    satpamDb.collection("patrol_logs").doc("patrol_bad").set({
      createdByUid: SATPAM_UID,
      memberUids: [SATPAM_UID],
      checkpointCode: "QR-ASRAMA-PUTRA",
      checkpointName: "Asrama Putra",
      status: "ADA_CATATAN",
      chronology: "",
      reporterName: "Bapak Hendra",
      reporterWa: "6281234567890",
      gaEmailTarget: "ga@sekolah.sch.id",
      emailDispatched: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid Ada Catatan with photoBase64
  await assertSucceeds(
    satpamDb.collection("patrol_logs").doc("patrol_2").set({
      createdByUid: SATPAM_UID,
      memberUids: [SATPAM_UID],
      checkpointCode: "QR-ASRAMA-PUTRA",
      checkpointName: "Asrama Putra",
      status: "ADA_CATATAN",
      chronology: "Lampu koridor lantai 2 padam dan kunci pagar longgar.",
      photoBase64: "data:image/jpeg;base64,/9j/4AAQSkZJRg==",
      reporterName: "Bapak Hendra",
      reporterWa: "6281234567890",
      gaEmailTarget: "ga@sekolah.sch.id",
      emailDispatched: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Filtered query matches Kotlin repository
  await assertSucceeds(
    satpamDb.collection("patrol_logs").where("memberUids", "array-contains", SATPAM_UID).get()
  );
  // Unfiltered query must fail
  await assertFails(satpamDb.collection("patrol_logs").get());
  // Outsider query must fail
  await assertFails(
    outsiderDb.collection("patrol_logs").where("memberUids", "array-contains", SATPAM_UID).get()
  );
});

test("PackageRecord: lifecycle DI_POS_SATPAM -> SUDAH_DIAMBIL with terminal lock", async () => {
  const satpamDb = testEnv.authenticatedContext(SATPAM_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    satpamDb.collection("packages").doc("pkg_1").set({
      createdByUid: SATPAM_UID,
      memberUids: [SATPAM_UID],
      senderFrom: "JNE Express",
      recipientName: "Pembina Asrama Ahmad",
      recipientWa: "6281234567891",
      waNotificationMode: "OWNER_AND_GROUP",
      status: "DI_POS_SATPAM",
      pickedUpBy: "",
      recordedByRole: "SATPAM",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Handover to Pembina Asrama Rudi
  await assertSucceeds(
    satpamDb.collection("packages").doc("pkg_1").update({
      status: "SUDAH_DIAMBIL",
      pickedUpBy: "Pembina Asrama Rudi",
      handoverPhotoBase64: "data:image/jpeg;base64,/9j/4AAQSkZJRg==",
      pickedUpAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Terminal state locking: cannot modify once SUDAH_DIAMBIL
  await assertFails(
    satpamDb.collection("packages").doc("pkg_1").update({
      status: "DI_POS_SATPAM",
      pickedUpBy: "Reset",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("GuestLog & EmployeeLog & Notifications: valid writes, ghost field rejection, and acknowledgement", async () => {
  const satpamDb = testEnv.authenticatedContext(SATPAM_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    satpamDb.collection("guest_logs").doc("guest_1").set({
      createdByUid: SATPAM_UID,
      memberUids: [SATPAM_UID],
      guestName: "Ibu Ratna (Dinas Pendidikan)",
      vehicleInfo: "B 1234 XYZ",
      originFrom: "Dinas Pendidikan Provinsi",
      purposeCategory: "A_BOS",
      schoolLevels: ["SD", "SMP"],
      purposeDetail: "Monitoring dan verifikasi berkas dana BOS.",
      importantGuest: true,
      visitDateMillis: Date.now(),
      recordedByRole: "SATPAM",
      targetRoles: ["ADMIN_KEUANGAN", "KEPALA_SEKOLAH"],
      ccRoles: ["CUSTOMER_CARE", "MANAJEMEN"],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Ghost field rejection
  await assertFails(
    satpamDb.collection("guest_logs").doc("guest_ghost").set({
      createdByUid: SATPAM_UID,
      memberUids: [SATPAM_UID],
      guestName: "Tamu",
      vehicleInfo: "",
      originFrom: "Jakarta",
      purposeCategory: "E_MANAJEMEN_SMART",
      schoolLevels: [],
      purposeDetail: "Meeting",
      importantGuest: false,
      visitDateMillis: Date.now(),
      recordedByRole: "SATPAM",
      targetRoles: ["MANAJEMEN"],
      ccRoles: ["CUSTOMER_CARE"],
      isAdminOverride: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    satpamDb.collection("employee_logs").doc("emp_1").set({
      createdByUid: SATPAM_UID,
      memberUids: [SATPAM_UID],
      employeeName: "Pak Agus (Guru Matematika)",
      direction: "MASUK",
      eventTimeText: "07:05",
      eventTimeMillis: Date.now(),
      notes: "Masuk pagi tepat waktu",
      recordedByRole: "SATPAM",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    satpamDb.collection("stakeholder_notifications").doc("notif_1").set({
      createdByUid: SATPAM_UID,
      memberUids: [SATPAM_UID],
      sourceType: "EMPLOYEE",
      sourceId: "emp_1",
      targetRoles: ["HR", "MANAJEMEN"],
      ccRoles: [],
      targetLevels: [],
      channel: "IN_APP_ALERT",
      title: "Karyawan Masuk: Pak Agus",
      message: "Pak Agus tercatat MASUK pada 07:05",
      recipientContact: "",
      acknowledged: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    satpamDb.collection("stakeholder_notifications").doc("notif_1").update({
      acknowledged: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
