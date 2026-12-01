const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const CHIDI_UID = "chidi_verified";
const AMINA_UID = "amina_verified";
const MALLORY_UID = "mallory_unverified";

const HASH_CHIDI = "a".repeat(64);
const HASH_AMINA = "b".repeat(64);

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msOffset = 2000) {
  return new Date(Date.now() - msOffset);
}

function futureDate(msOffset = 60000) {
  return new Date(Date.now() + msOffset);
}

function authedVerifiedCtx(uid, email = `${uid}@example.com`) {
  return testEnv.authenticatedContext(uid, { email, email_verified: true });
}

async function seedAdmin(uid = "admin_mod_1") {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("admins").doc(uid).set({ role: "moderator" });
  });
}

async function seedVerifiedUser(uid, licenseHash = HASH_CHIDI) {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const ts = pastDate(10000);
    await db.collection("public_profiles").doc(uid).set({
      userId: uid,
      displayName: uid,
      kycStatus: "verified",
      accountStatus: "active",
      licenseHash,
      hostRating: 4.9,
      totalTrips: 4,
      superhost: false,
      verifiedAt: ts,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("identity_hashes").doc(licenseHash).set({
      ownerUid: uid,
      status: "active",
      createdAt: ts,
    });
    await db.collection("users").doc(uid).collection("private").doc("profile").set({
      userId: uid,
      email: `${uid}@example.com`,
      phone: "+2348031234567",
      legalName: "Chidi Okafor",
      dobIso: "1994-05-12",
      countryCode: "NG",
      currencyCode: "NGN",
      preferredRole: "renter",
      licenseLast4: "4821",
      licenseExpiryIso: "2029-12-31",
      licenseHash,
      frontIdUri: "file://front.jpg",
      backIdUri: "file://back.jpg",
      selfieUri: "file://selfie.jpg",
      kycCompleted: true,
      createdAt: ts,
      updatedAt: ts,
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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("vehicles").where("listingStatus", "==", "approved").get());
  await assertFails(unauthDb.collection("public_profiles").doc(CHIDI_UID).get());
  await assertFails(unauthDb.collection("bookings").where("participantUids", "array-contains", CHIDI_UID).get());
});

test("Unverified user is blocked from messaging, booking, listing vehicles, and reporting", async () => {
  await seedVerifiedUser(CHIDI_UID, HASH_CHIDI);
  const ts = pastDate(5000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("public_profiles").doc(MALLORY_UID).set({
      userId: MALLORY_UID,
      displayName: "Mallory",
      kycStatus: "unverified",
      hostRating: 5.0,
      totalTrips: 0,
      superhost: false,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("bookings").doc("bk_test_1").set({
      renterId: MALLORY_UID,
      renterName: "Mallory",
      ownerId: CHIDI_UID,
      ownerName: "Chidi",
      participantUids: [MALLORY_UID, CHIDI_UID],
      vehicleId: "veh_gle",
      vehicleTitle: "2024 Mercedes-Benz GLE 450",
      vehicleCategory: "SUV",
      vehicleCity: "Lagos",
      vehiclePhotoRef: "car_range_rover",
      startDateIso: "2026-12-01",
      endDateIso: "2026-12-04",
      totalDays: 3,
      dailyPriceNgn: 185000,
      protectionPlan: "standard",
      protectionFeeNgn: 75000,
      platformFeeNgn: 66600,
      taxesNgn: 41625,
      securityDepositNgn: 150000,
      totalAmountNgn: 888225,
      displayCurrency: "NGN",
      paymentLast4: "4242",
      paymentStatus: "escrow_hold",
      status: "confirmed",
      unlockCode: "8492-MB",
      releasePin: "482910",
      renterVerified: false,
      ownerVerified: false,
      renterChecklistDone: false,
      ownerChecklistDone: false,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const malloryDb = authedVerifiedCtx(MALLORY_UID).firestore();

  // 1. Blocked from sending chat message
  await assertFails(
    malloryDb.collection("bookings").doc("bk_test_1").collection("messages").doc("msg_1").set({
      bookingId: "bk_test_1",
      participantUids: [MALLORY_UID, CHIDI_UID],
      senderId: MALLORY_UID,
      senderName: "Mallory",
      body: "Hey send me your WhatsApp or OPay",
      redactedPii: false,
      createdAt: pastDate(1000),
    })
  );

  // 2. Blocked from creating a booking
  await assertFails(
    malloryDb.collection("bookings").doc("bk_test_2").set({
      renterId: MALLORY_UID,
      renterName: "Mallory",
      ownerId: CHIDI_UID,
      ownerName: "Chidi",
      participantUids: [MALLORY_UID, CHIDI_UID],
      vehicleId: "veh_gle",
      vehicleTitle: "2024 Mercedes-Benz GLE 450",
      vehicleCategory: "SUV",
      vehicleCity: "Lagos",
      vehiclePhotoRef: "car_range_rover",
      startDateIso: "2026-12-01",
      endDateIso: "2026-12-04",
      totalDays: 3,
      dailyPriceNgn: 185000,
      protectionPlan: "standard",
      protectionFeeNgn: 75000,
      platformFeeNgn: 66600,
      taxesNgn: 41625,
      securityDepositNgn: 150000,
      totalAmountNgn: 888225,
      displayCurrency: "NGN",
      paymentLast4: "4242",
      paymentStatus: "escrow_hold",
      status: "confirmed",
      unlockCode: "8492-MB",
      releasePin: "482910",
      renterVerified: false,
      ownerVerified: false,
      renterChecklistDone: false,
      ownerChecklistDone: false,
      createdAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );

  // 3. Blocked from creating a vehicle listing
  await assertFails(
    malloryDb.collection("vehicles").doc("veh_fake").set({
      ownerId: MALLORY_UID,
      ownerName: "Mallory",
      ownerRating: 5.0,
      superhost: false,
      ownerVerified: true,
      make: "Toyota",
      model: "Land Cruiser Prado",
      year: 2024,
      category: "SUV",
      transmission: "Automatic",
      seats: 7,
      fuelType: "Petrol",
      dailyPriceNgn: 160000,
      city: "Lagos",
      country: "Nigeria",
      latitude: 6.5244,
      longitude: 3.3792,
      description: "Clean SUV available for pickup in Lekki Phase 1.",
      features: ["Bluetooth Audio"],
      photoRefs: ["car_range_rover"],
      instantBook: true,
      listingStatus: "approved",
      rating: 5.0,
      tripCount: 0,
      createdAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );

  // 4. Blocked from submitting incident report
  await assertFails(
    malloryDb.collection("reports").doc("rep_1").set({
      reporterId: MALLORY_UID,
      targetUserId: CHIDI_UID,
      category: "Safety",
      description: "Attempted report while unverified.",
      createdAt: pastDate(1000),
    })
  );

  // 5. Blocked from flipping public_profiles.kycStatus to verified without atomic batch
  await assertFails(
    malloryDb.collection("public_profiles").doc(MALLORY_UID).update({
      kycStatus: "verified",
      updatedAt: pastDate(1000),
    })
  );
});

test("Manual Admin KYC workflow: user can submit pending KYC with unique Nigeria license, cannot self-verify, admin approves & can ban with anti-evasion lock", async () => {
  const ADMIN_UID = "admin_mod_1";
  await seedAdmin(ADMIN_UID);

  const ts = pastDate(5000);
  const chidiDb = authedVerifiedCtx(CHIDI_UID).firestore();
  const adminDb = authedVerifiedCtx(ADMIN_UID, "laoluoyelude@gmail.com").firestore();

  await assertSucceeds(
    chidiDb.collection("public_profiles").doc(CHIDI_UID).set({
      userId: CHIDI_UID,
      displayName: "Chidi Okafor",
      kycStatus: "unverified",
      accountStatus: "active",
      hostRating: 5.0,
      totalTrips: 0,
      superhost: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // User creates private profile (must be kycCompleted: false)
  await assertSucceeds(
    chidiDb.collection("users").doc(CHIDI_UID).collection("private").doc("profile").set({
      userId: CHIDI_UID,
      email: "chidi@example.com",
      countryCode: "NG",
      currencyCode: "NGN",
      preferredRole: "renter",
      kycCompleted: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // User CANNOT self-approve kycStatus: "verified"
  const selfVerifyBatch = chidiDb.batch();
  selfVerifyBatch.set(chidiDb.collection("identity_hashes").doc(HASH_CHIDI), {
    ownerUid: CHIDI_UID,
    status: "active",
    createdAt: pastDate(1000),
  });
  selfVerifyBatch.update(chidiDb.collection("users").doc(CHIDI_UID).collection("private").doc("profile"), {
    legalName: "Chidi Okafor",
    dobIso: "1995-03-10",
    phone: "+2348031234567",
    licenseLast4: "4821",
    licenseExpiryIso: "2029-10-01",
    licenseHash: HASH_CHIDI,
    frontIdUri: "file://front.jpg",
    backIdUri: "file://back.jpg",
    selfieUri: "file://selfie.jpg",
    kycCompleted: true,
    updatedAt: pastDate(1000),
  });
  selfVerifyBatch.update(chidiDb.collection("public_profiles").doc(CHIDI_UID), {
    kycStatus: "verified",
    licenseHash: HASH_CHIDI,
    verifiedAt: pastDate(1000),
    updatedAt: pastDate(1000),
  });
  await assertFails(selfVerifyBatch.commit());

  // User submits KYC into "pending" status for manual admin review
  const submitPendingBatch = chidiDb.batch();
  submitPendingBatch.set(chidiDb.collection("identity_hashes").doc(HASH_CHIDI), {
    ownerUid: CHIDI_UID,
    status: "active",
    createdAt: pastDate(1000),
  });
  submitPendingBatch.update(chidiDb.collection("users").doc(CHIDI_UID).collection("private").doc("profile"), {
    legalName: "Chidi Okafor",
    dobIso: "1995-03-10",
    phone: "+2348031234567",
    licenseLast4: "4821",
    licenseExpiryIso: "2029-10-01",
    licenseHash: HASH_CHIDI,
    frontIdUri: "file://front.jpg",
    backIdUri: "file://back.jpg",
    selfieUri: "file://selfie.jpg",
    frontIdDataUrl: "data:image/jpeg;base64,/9j/4AAQ",
    backIdDataUrl: "data:image/jpeg;base64,/9j/4AAQ",
    selfieDataUrl: "data:image/jpeg;base64,/9j/4AAQ",
    kycCompleted: false,
    updatedAt: pastDate(1000),
  });
  submitPendingBatch.update(chidiDb.collection("public_profiles").doc(CHIDI_UID), {
    kycStatus: "pending",
    licenseHash: HASH_CHIDI,
    updatedAt: pastDate(1000),
  });
  await assertSucceeds(submitPendingBatch.commit());

  // While KYC is pending, Chidi CANNOT list a vehicle
  await assertFails(
    chidiDb.collection("vehicles").doc("veh_pending_blocked").set({
      ownerId: CHIDI_UID,
      ownerName: "Chidi Okafor",
      ownerRating: 5.0,
      superhost: false,
      ownerVerified: true,
      make: "Toyota",
      model: "Camry",
      year: 2024,
      category: "Sedan",
      transmission: "Automatic",
      seats: 5,
      fuelType: "Petrol",
      dailyPriceNgn: 95000,
      city: "Lagos",
      country: "Nigeria",
      latitude: 6.5244,
      longitude: 3.3792,
      description: "Clean Toyota Camry in Lagos while pending KYC.",
      features: ["Bluetooth"],
      photoRefs: ["car_taycan"],
      instantBook: true,
      listingStatus: "approved",
      rating: 5.0,
      tripCount: 0,
      createdAt: pastDate(800),
      updatedAt: pastDate(800),
    })
  );

  // Non-admin user cannot approve Chidi's KYC or promote themselves to /admins
  const aminaDb = authedVerifiedCtx(AMINA_UID).firestore();
  await assertFails(aminaDb.collection("admins").doc(AMINA_UID).set({ role: "moderator" }));
  await assertFails(
    aminaDb.collection("public_profiles").doc(CHIDI_UID).update({
      kycStatus: "verified",
      verifiedAt: pastDate(700),
      reviewedBy: AMINA_UID,
      updatedAt: pastDate(700),
    })
  );

  // Admin reviews private profile photos & approves Chidi
  await assertSucceeds(adminDb.collection("users").doc(CHIDI_UID).collection("private").doc("profile").get());
  await assertSucceeds(
    adminDb.collection("public_profiles").doc(CHIDI_UID).update({
      kycStatus: "verified",
      verifiedAt: pastDate(600),
      reviewedBy: ADMIN_UID,
      updatedAt: pastDate(600),
    })
  );
  await assertSucceeds(
    adminDb.collection("users").doc(CHIDI_UID).collection("private").doc("profile").update({
      kycCompleted: true,
      updatedAt: pastDate(600),
    })
  );

  // Duplicate scam account (Amina) attempting to claim Chidi's license hash must fail
  await assertSucceeds(
    aminaDb.collection("public_profiles").doc(AMINA_UID).set({
      userId: AMINA_UID,
      displayName: "Amina",
      kycStatus: "unverified",
      accountStatus: "active",
      hostRating: 5.0,
      totalTrips: 0,
      superhost: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  const dupBatch = aminaDb.batch();
  dupBatch.set(aminaDb.collection("identity_hashes").doc(HASH_CHIDI), {
    ownerUid: AMINA_UID,
    status: "active",
    createdAt: pastDate(500),
  });
  dupBatch.set(aminaDb.collection("users").doc(AMINA_UID).collection("private").doc("profile"), {
    userId: AMINA_UID,
    email: "amina@example.com",
    phone: "+2348099999999",
    legalName: "Amina Clone",
    dobIso: "1992-01-01",
    countryCode: "NG",
    currencyCode: "NGN",
    preferredRole: "renter",
    licenseLast4: "4821",
    licenseExpiryIso: "2029-10-01",
    licenseHash: HASH_CHIDI,
    frontIdUri: "file://front.jpg",
    backIdUri: "file://back.jpg",
    selfieUri: "file://selfie.jpg",
    kycCompleted: false,
    createdAt: pastDate(500),
    updatedAt: pastDate(500),
  });
  dupBatch.update(aminaDb.collection("public_profiles").doc(AMINA_UID), {
    kycStatus: "pending",
    licenseHash: HASH_CHIDI,
    updatedAt: pastDate(500),
  });
  await assertFails(dupBatch.commit());

  // Admin bans Chidi & locks his license hash; Chidi is immediately blocked from listing/reporting
  await assertSucceeds(
    adminDb.collection("public_profiles").doc(CHIDI_UID).update({
      accountStatus: "banned",
      banReason: "Repeated off-platform payment solicitation.",
      bannedAt: pastDate(400),
      reviewedBy: ADMIN_UID,
      updatedAt: pastDate(400),
    })
  );
  await assertSucceeds(
    adminDb.collection("identity_hashes").doc(HASH_CHIDI).update({
      status: "banned",
      updatedAt: pastDate(400),
    })
  );
  await assertFails(
    chidiDb.collection("reports").doc("rep_banned").set({
      reporterId: CHIDI_UID,
      targetUserId: AMINA_UID,
      category: "Safety",
      description: "Banned user must be blocked from all sensitive writes.",
      status: "open",
      createdAt: pastDate(200),
    })
  );
});

test("Verified Nigerian participants can list vehicles in Nigeria, book in NGN, exchange messages, update escrow, and non-Nigeria writes fail", async () => {
  await seedVerifiedUser(CHIDI_UID, HASH_CHIDI);
  await seedVerifiedUser(AMINA_UID, HASH_AMINA);

  const chidiDb = authedVerifiedCtx(CHIDI_UID).firestore();
  const aminaDb = authedVerifiedCtx(AMINA_UID).firestore();
  const ts = pastDate(2000);

  // Cross-user PII read must fail
  await assertFails(aminaDb.collection("users").doc(CHIDI_UID).collection("private").doc("profile").get());

  // Non-Nigeria listing must be rejected
  await assertFails(
    chidiDb.collection("vehicles").doc("veh_foreign").set({
      ownerId: CHIDI_UID,
      ownerName: "Chidi Okafor",
      ownerRating: 4.95,
      superhost: true,
      ownerVerified: true,
      make: "Porsche",
      model: "Taycan",
      year: 2024,
      category: "Electric",
      transmission: "Automatic",
      seats: 4,
      fuelType: "Electric",
      dailyPriceNgn: 200000,
      city: "Abuja",
      country: "Ghana",
      latitude: 9.0765,
      longitude: 7.3986,
      description: "Foreign listing that must be rejected by Nigeria-only rules.",
      features: ["Bluetooth"],
      photoRefs: ["car_taycan"],
      instantBook: true,
      listingStatus: "approved",
      rating: 4.95,
      tripCount: 1,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Chidi lists a Nigerian vehicle
  await assertSucceeds(
    chidiDb.collection("vehicles").doc("veh_1").set({
      ownerId: CHIDI_UID,
      ownerName: "Chidi Okafor",
      ownerRating: 4.95,
      superhost: true,
      ownerVerified: true,
      make: "Mercedes-Benz",
      model: "GLE 450",
      year: 2024,
      category: "SUV",
      transmission: "Automatic",
      seats: 5,
      fuelType: "Petrol",
      dailyPriceNgn: 185000,
      city: "Lagos",
      country: "Nigeria",
      latitude: 6.5244,
      longitude: 3.3792,
      description: "Executive SUV in Victoria Island with full AC and airport pickup.",
      features: ["Apple CarPlay", "360 Camera"],
      photoRefs: ["car_range_rover"],
      instantBook: true,
      listingStatus: "approved",
      rating: 4.95,
      tripCount: 12,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Query alignment test
  await assertSucceeds(chidiDb.collection("vehicles").where("listingStatus", "==", "approved").get());
  await assertFails(chidiDb.collection("vehicles").get());

  // Amina books Chidi's vehicle in NGN
  await assertSucceeds(
    aminaDb.collection("bookings").doc("bk_1").set({
      renterId: AMINA_UID,
      renterName: "Amina Bello",
      ownerId: CHIDI_UID,
      ownerName: "Chidi Okafor",
      participantUids: [AMINA_UID, CHIDI_UID],
      vehicleId: "veh_1",
      vehicleTitle: "2024 Mercedes-Benz GLE 450",
      vehicleCategory: "SUV",
      vehicleCity: "Lagos",
      vehiclePhotoRef: "car_range_rover",
      startDateIso: "2026-12-01",
      endDateIso: "2026-12-04",
      totalDays: 3,
      dailyPriceNgn: 185000,
      protectionPlan: "standard",
      protectionFeeNgn: 75000,
      platformFeeNgn: 66600,
      taxesNgn: 41625,
      securityDepositNgn: 150000,
      totalAmountNgn: 888225,
      displayCurrency: "NGN",
      paymentLast4: "4242",
      paymentStatus: "escrow_hold",
      status: "confirmed",
      unlockCode: "8492-MB",
      releasePin: "482910",
      renterVerified: false,
      ownerVerified: false,
      renterChecklistDone: false,
      ownerChecklistDone: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(aminaDb.collection("bookings").where("participantUids", "array-contains", AMINA_UID).get());
  await assertFails(aminaDb.collection("bookings").get());

  // Verified participants can message inside the booking
  await assertSucceeds(
    aminaDb.collection("bookings").doc("bk_1").collection("messages").doc("msg_1").set({
      bookingId: "bk_1",
      participantUids: [AMINA_UID, CHIDI_UID],
      senderId: AMINA_UID,
      senderName: "Amina Bello",
      body: "Arriving at 10 AM at Victoria Island pickup bay.",
      redactedPii: false,
      createdAt: pastDate(1000),
    })
  );

  // Outsider Mallory cannot inject messages
  await seedVerifiedUser(MALLORY_UID, "c".repeat(64));
  const malloryVerifiedDb = authedVerifiedCtx(MALLORY_UID).firestore();
  await assertFails(
    malloryVerifiedDb.collection("bookings").doc("bk_1").collection("messages").doc("msg_hijack").set({
      bookingId: "bk_1",
      participantUids: [AMINA_UID, CHIDI_UID],
      senderId: MALLORY_UID,
      senderName: "Mallory",
      body: "Hijack attempt",
      redactedPii: false,
      createdAt: pastDate(1000),
    })
  );

  // Dual signoff handover updates succeed; tampered future timestamp fails
  await assertSucceeds(
    aminaDb.collection("bookings").doc("bk_1").update({
      renterVerified: true,
      renterChecklistDone: true,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    aminaDb.collection("bookings").doc("bk_1").update({
      renterVerified: true,
      updatedAt: futureDate(60000),
    })
  );
  await assertSucceeds(
    chidiDb.collection("bookings").doc("bk_1").update({
      ownerVerified: true,
      ownerChecklistDone: true,
      status: "completed",
      paymentStatus: "released",
      updatedAt: pastDate(200),
    })
  );

  // Terminal state lock
  await assertFails(
    aminaDb.collection("bookings").doc("bk_1").update({
      paymentStatus: "refunded",
      updatedAt: pastDate(100),
    })
  );
});

test("Only verified participants of a completed booking can submit one immutable user-to-user review per direction", async () => {
  await seedVerifiedUser(CHIDI_UID, HASH_CHIDI);
  await seedVerifiedUser(AMINA_UID, HASH_AMINA);

  const ts = pastDate(5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("public_profiles").doc(MALLORY_UID).set({
      userId: MALLORY_UID,
      displayName: "Mallory",
      kycStatus: "unverified",
      hostRating: 5.0,
      totalTrips: 0,
      superhost: false,
      createdAt: ts,
      updatedAt: ts,
    });
    // Completed booking between Amina (renter) and Chidi (owner)
    await db.collection("bookings").doc("bk_done").set({
      renterId: AMINA_UID,
      renterName: "Amina Bello",
      ownerId: CHIDI_UID,
      ownerName: "Chidi Okafor",
      participantUids: [AMINA_UID, CHIDI_UID],
      vehicleId: "veh_1",
      vehicleTitle: "2024 Mercedes-Benz GLE 450",
      vehicleCategory: "SUV",
      vehicleCity: "Lagos",
      vehiclePhotoRef: "car_range_rover",
      startDateIso: "2026-11-20",
      endDateIso: "2026-11-23",
      totalDays: 3,
      dailyPriceNgn: 185000,
      protectionPlan: "standard",
      protectionFeeNgn: 75000,
      platformFeeNgn: 66600,
      taxesNgn: 41625,
      securityDepositNgn: 150000,
      totalAmountNgn: 888225,
      displayCurrency: "NGN",
      paymentLast4: "4242",
      paymentStatus: "released",
      status: "completed",
      unlockCode: "8492-MB",
      releasePin: "482910",
      renterVerified: true,
      ownerVerified: true,
      renterChecklistDone: true,
      ownerChecklistDone: true,
      createdAt: ts,
      updatedAt: ts,
    });
    // Confirmed but NOT yet completed booking
    await db.collection("bookings").doc("bk_active").set({
      renterId: AMINA_UID,
      renterName: "Amina Bello",
      ownerId: CHIDI_UID,
      ownerName: "Chidi Okafor",
      participantUids: [AMINA_UID, CHIDI_UID],
      vehicleId: "veh_1",
      vehicleTitle: "2024 Mercedes-Benz GLE 450",
      vehicleCategory: "SUV",
      vehicleCity: "Lagos",
      vehiclePhotoRef: "car_range_rover",
      startDateIso: "2026-12-05",
      endDateIso: "2026-12-08",
      totalDays: 3,
      dailyPriceNgn: 185000,
      protectionPlan: "standard",
      protectionFeeNgn: 75000,
      platformFeeNgn: 66600,
      taxesNgn: 41625,
      securityDepositNgn: 150000,
      totalAmountNgn: 888225,
      displayCurrency: "NGN",
      paymentLast4: "4242",
      paymentStatus: "escrow_hold",
      status: "confirmed",
      unlockCode: "8492-MB",
      releasePin: "482910",
      renterVerified: false,
      ownerVerified: false,
      renterChecklistDone: false,
      ownerChecklistDone: false,
      createdAt: ts,
      updatedAt: ts,
    });
    // Completed booking involving unverified Mallory
    await db.collection("bookings").doc("bk_unverified_renter").set({
      renterId: MALLORY_UID,
      renterName: "Mallory",
      ownerId: CHIDI_UID,
      ownerName: "Chidi Okafor",
      participantUids: [MALLORY_UID, CHIDI_UID],
      vehicleId: "veh_1",
      vehicleTitle: "2024 Mercedes-Benz GLE 450",
      vehicleCategory: "SUV",
      vehicleCity: "Lagos",
      vehiclePhotoRef: "car_range_rover",
      startDateIso: "2026-11-10",
      endDateIso: "2026-11-12",
      totalDays: 2,
      dailyPriceNgn: 185000,
      protectionPlan: "standard",
      protectionFeeNgn: 50000,
      platformFeeNgn: 44400,
      taxesNgn: 27750,
      securityDepositNgn: 150000,
      totalAmountNgn: 642150,
      displayCurrency: "NGN",
      paymentLast4: "4242",
      paymentStatus: "released",
      status: "completed",
      unlockCode: "1122-MB",
      releasePin: "112233",
      renterVerified: true,
      ownerVerified: true,
      renterChecklistDone: true,
      ownerChecklistDone: true,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const aminaDb = authedVerifiedCtx(AMINA_UID).firestore();
  const chidiDb = authedVerifiedCtx(CHIDI_UID).firestore();
  const malloryUnverifiedDb = authedVerifiedCtx(MALLORY_UID).firestore();

  // 1. Unverified user cannot leave feedback even on a completed booking
  await assertFails(
    malloryUnverifiedDb.collection("reviews").doc(`bk_unverified_renter_${MALLORY_UID}`).set({
      bookingId: "bk_unverified_renter",
      vehicleId: "veh_1",
      vehicleTitle: "2024 Mercedes-Benz GLE 450",
      reviewerId: MALLORY_UID,
      reviewerName: "Mallory",
      reviewerRole: "renter",
      targetUserId: CHIDI_UID,
      targetUserName: "Chidi Okafor",
      rating: 5,
      comment: "Attempting review without KYC verification.",
      createdAt: pastDate(1000),
    })
  );

  // 2. Verified user cannot review an active/confirmed (incomplete) booking
  await assertFails(
    aminaDb.collection("reviews").doc(`bk_active_${AMINA_UID}`).set({
      bookingId: "bk_active",
      vehicleId: "veh_1",
      vehicleTitle: "2024 Mercedes-Benz GLE 450",
      reviewerId: AMINA_UID,
      reviewerName: "Amina Bello",
      reviewerRole: "renter",
      targetUserId: CHIDI_UID,
      targetUserName: "Chidi Okafor",
      rating: 5,
      comment: "Trip has not been completed yet!",
      createdAt: pastDate(1000),
    })
  );

  // 3. Verified outsider cannot review someone else's completed booking
  await seedVerifiedUser("outsider_verified", "d".repeat(64));
  const outsiderDb = authedVerifiedCtx("outsider_verified").firestore();
  await assertFails(
    outsiderDb.collection("reviews").doc("bk_done_outsider_verified").set({
      bookingId: "bk_done",
      vehicleId: "veh_1",
      vehicleTitle: "2024 Mercedes-Benz GLE 450",
      reviewerId: "outsider_verified",
      reviewerName: "Outsider",
      reviewerRole: "renter",
      targetUserId: CHIDI_UID,
      targetUserName: "Chidi Okafor",
      rating: 1,
      comment: "Fake 1-star review from non-participant.",
      createdAt: pastDate(1000),
    })
  );

  // 4. Verified renter Amina reviews host Chidi on completed booking
  await assertSucceeds(
    aminaDb.collection("reviews").doc(`bk_done_${AMINA_UID}`).set({
      bookingId: "bk_done",
      vehicleId: "veh_1",
      vehicleTitle: "2024 Mercedes-Benz GLE 450",
      reviewerId: AMINA_UID,
      reviewerName: "Amina Bello",
      reviewerRole: "renter",
      targetUserId: CHIDI_UID,
      targetUserName: "Chidi Okafor",
      rating: 5,
      comment: "Smooth Victoria Island pickup and spotless GLE 450.",
      createdAt: pastDate(1000),
    })
  );

  // 5. Verified owner Chidi reviews renter Amina on the same completed booking
  await assertSucceeds(
    chidiDb.collection("reviews").doc(`bk_done_${CHIDI_UID}`).set({
      bookingId: "bk_done",
      vehicleId: "veh_1",
      vehicleTitle: "2024 Mercedes-Benz GLE 450",
      reviewerId: CHIDI_UID,
      reviewerName: "Chidi Okafor",
      reviewerRole: "owner",
      targetUserId: AMINA_UID,
      targetUserName: "Amina Bello",
      rating: 5,
      comment: "Amina returned the vehicle on time and in pristine shape.",
      createdAt: pastDate(900),
    })
  );

  // 6. Duplicate/tamper attempts fail (immutable)
  await assertFails(
    aminaDb.collection("reviews").doc(`bk_done_${AMINA_UID}`).update({
      rating: 2,
    })
  );
  await assertFails(
    aminaDb.collection("reviews").doc(`bk_done_${AMINA_UID}`).delete()
  );
});

test("Email/Password users must verify email before submitting KYC for review (email_verified: false is denied, true succeeds)", async () => {
  const ts = pastDate(4000);
  const unverifiedUid = "unverified_email_user";
  const emailHash = "e".repeat(64);
  const unverifiedDb = testEnv.authenticatedContext(unverifiedUid, {
    email: "driver@example.com",
    email_verified: false,
  }).firestore();

  await assertSucceeds(
    unverifiedDb.collection("public_profiles").doc(unverifiedUid).set({
      userId: unverifiedUid,
      displayName: "Tunde Adeyemi",
      kycStatus: "unverified",
      accountStatus: "active",
      hostRating: 5.0,
      totalTrips: 0,
      superhost: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  const blockedBatch = unverifiedDb.batch();
  blockedBatch.set(unverifiedDb.collection("identity_hashes").doc(emailHash), {
    ownerUid: unverifiedUid,
    status: "active",
    createdAt: pastDate(1000),
  });
  blockedBatch.set(unverifiedDb.collection("users").doc(unverifiedUid).collection("private").doc("profile"), {
    userId: unverifiedUid,
    email: "driver@example.com",
    phone: "+2348035550199",
    legalName: "Tunde Adeyemi",
    dobIso: "1991-08-22",
    countryCode: "NG",
    currencyCode: "NGN",
    preferredRole: "renter",
    licenseLast4: "9012",
    licenseExpiryIso: "2030-05-01",
    licenseHash: emailHash,
    frontIdUri: "file://front.jpg",
    backIdUri: "file://back.jpg",
    selfieUri: "file://selfie.jpg",
    kycCompleted: false,
    createdAt: pastDate(1000),
    updatedAt: pastDate(1000),
  });
  blockedBatch.update(unverifiedDb.collection("public_profiles").doc(unverifiedUid), {
    kycStatus: "pending",
    licenseHash: emailHash,
    updatedAt: pastDate(1000),
  });
  await assertFails(blockedBatch.commit());

  // Once the user verifies their email link (email_verified: true), pending KYC submission succeeds
  const verifiedEmailDb = testEnv.authenticatedContext(unverifiedUid, {
    email: "driver@example.com",
    email_verified: true,
  }).firestore();

  const allowedBatch = verifiedEmailDb.batch();
  allowedBatch.set(verifiedEmailDb.collection("identity_hashes").doc(emailHash), {
    ownerUid: unverifiedUid,
    status: "active",
    createdAt: pastDate(500),
  });
  allowedBatch.set(verifiedEmailDb.collection("users").doc(unverifiedUid).collection("private").doc("profile"), {
    userId: unverifiedUid,
    email: "driver@example.com",
    phone: "+2348035550199",
    legalName: "Tunde Adeyemi",
    dobIso: "1991-08-22",
    countryCode: "NG",
    currencyCode: "NGN",
    preferredRole: "renter",
    licenseLast4: "9012",
    licenseExpiryIso: "2030-05-01",
    licenseHash: emailHash,
    frontIdUri: "file://front.jpg",
    backIdUri: "file://back.jpg",
    selfieUri: "file://selfie.jpg",
    kycCompleted: false,
    createdAt: pastDate(500),
    updatedAt: pastDate(500),
  });
  allowedBatch.update(verifiedEmailDb.collection("public_profiles").doc(unverifiedUid), {
    kycStatus: "pending",
    licenseHash: emailHash,
    updatedAt: pastDate(500),
  });
  await assertSucceeds(allowedBatch.commit());
});

