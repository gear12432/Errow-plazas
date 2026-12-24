const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_user_1";
const BOB_UID = "bob_user_2";
const ADMIN_UID = "admin_owner_1";
const ADMIN_TOKEN = { email: "skjiyaul842@gmail.com", email_verified: true };
const SECOND_ADMIN_TOKEN = { email: "ggg@gmail.com", email_verified: true };
const SPOOF_ADMIN_TOKEN = { email: "ggg@gmail.com", email_verified: false };

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validNewUser(uid, email = "alice@example.com") {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    email,
    displayName: "Alice Player",
    coinBalance: 0,
    totalCoinsEarned: 0,
    totalCoinsSpent: 0,
    totalWithdrawnRupees: 0,
    currentLevel: 1,
    bestLevel: 1,
    freeHints: 3,
    bestCombo: 0,
    accountStatus: "ACTIVE",
    completedLevelIds: [],
    claimedLevelIds: [],
    pendingRewardLevel: 0,
    createdAt: now,
    updatedAt: now,
  };
}

function validAdMobConfig() {
  return {
    adsEnabled: true,
    appId: "ca-app-pub-3940256099942544~3347511713",
    appOpenUnitId: "ca-app-pub-3940256099942544/9257395921",
    anchoredAdaptiveBannerUnitId: "ca-app-pub-3940256099942544/9214589741",
    fixedSizeBannerUnitId: "ca-app-pub-3940256099942544/6300978111",
    rewardedUnitId: "ca-app-pub-3940256099942544/5224354917",
    interstitialUnitId: "ca-app-pub-3940256099942544/1033173712",
    rewardedInterstitialUnitId: "ca-app-pub-3940256099942544/5354046379",
    nativeUnitId: "ca-app-pub-3940256099942544/2247696110",
    supportEmail: "support@gkerrowplaza.com",
    updatedAt: new Date(Date.now() - 1000),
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
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validNewUser(ALICE_UID)));
  await assertFails(unauthDb.collection("withdrawals").get());
  await assertFails(unauthDb.collection("app_config").doc("admob").get());
});

test("Owner creates own ACTIVE profile and cannot escalate status or mint coins on create", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validNewUser(ALICE_UID)));

  // Reject minting starting coins or extra ghost field
  const forged = { ...validNewUser(BOB_UID), coinBalance: 50000 };
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(BOB_UID).set(forged));

  const ghost = { ...validNewUser(BOB_UID), isAdmin: true };
  await assertFails(bobDb.collection("users").doc(BOB_UID).set(ghost));

  // Alice cannot change her own accountStatus or read Bob
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      accountStatus: "BLOCKED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
});

test("Owner can update game progress & create valid withdrawal (Rs 10-100 = 10000-100000 coins)", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validNewUser(ALICE_UID)));

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coinBalance: 15000,
      totalCoinsEarned: 15000,
      currentLevel: 2,
      bestLevel: 2,
      completedLevelIds: ["level_1"],
      claimedLevelIds: ["level_1"],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Valid withdrawal: Rs 10 = 10,000 coins
  const now = new Date(Date.now() - 500);
  await assertSucceeds(
    aliceDb.collection("withdrawals").doc("wd_1").set({
      userId: ALICE_UID,
      userEmail: "alice@example.com",
      userName: "Alice Player",
      coinsDeducted: 10000,
      amountRupees: 10,
      payoutMethod: "UPI",
      payoutDetails: "alice@upi",
      status: "PENDING",
      adminNote: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject below min (Rs 5) or mismatched coins
  await assertFails(
    aliceDb.collection("withdrawals").doc("wd_bad_min").set({
      userId: ALICE_UID,
      userEmail: "alice@example.com",
      userName: "Alice Player",
      coinsDeducted: 5000,
      amountRupees: 5,
      payoutMethod: "UPI",
      payoutDetails: "alice@upi",
      status: "PENDING",
      adminNote: "",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("withdrawals").doc("wd_bad_ratio").set({
      userId: ALICE_UID,
      userEmail: "alice@example.com",
      userName: "Alice Player",
      coinsDeducted: 1000,
      amountRupees: 10,
      payoutMethod: "UPI",
      payoutDetails: "alice@upi",
      status: "PENDING",
      adminNote: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Filtered query succeeds; unfiltered query fails for regular user
  await assertSucceeds(aliceDb.collection("withdrawals").where("userId", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("withdrawals").get());
});

test("Verified admin manages users, withdrawals, and AdMob config; spoofed unverified admin fails", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set(validNewUser(ALICE_UID));
    const now = new Date(Date.now() - 2000);
    await db.collection("withdrawals").doc("wd_1").set({
      userId: ALICE_UID,
      userEmail: "alice@example.com",
      userName: "Alice Player",
      coinsDeducted: 10000,
      amountRupees: 10,
      payoutMethod: "UPI",
      payoutDetails: "alice@upi",
      status: "PENDING",
      adminNote: "",
      createdAt: now,
      updatedAt: now,
    });
  });

  const adminDb = testEnv.authenticatedContext(ADMIN_UID, ADMIN_TOKEN).firestore();
  const secondAdminDb = testEnv.authenticatedContext("admin_2", SECOND_ADMIN_TOKEN).firestore();
  const spoofDb = testEnv.authenticatedContext("spoof_1", SPOOF_ADMIN_TOKEN).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Spoofed unverified admin email is rejected
  await assertFails(spoofDb.collection("users").get());
  await assertFails(spoofDb.collection("app_config").doc("admob").set(validAdMobConfig()));

  // Verified admins can write AdMob config, list users, block user, update balance, and update withdrawal
  await assertSucceeds(adminDb.collection("app_config").doc("admob").set(validAdMobConfig()));
  await assertSucceeds(secondAdminDb.collection("users").get());
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      accountStatus: "BLOCKED",
      coinBalance: 2500,
      totalCoinsEarned: 2500,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    adminDb.collection("withdrawals").doc("wd_1").update({
      status: "SUCCESS",
      adminNote: "Paid via UPI",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Blocked Alice can no longer mutate her own profile
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      currentLevel: 2,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Signed-in Alice can read AdMob config but cannot modify it
  await assertSucceeds(aliceDb.collection("app_config").doc("admob").get());
  await assertFails(aliceDb.collection("app_config").doc("admob").set(validAdMobConfig()));
});

test("User manages own bank_accounts and Admin AppSettings dynamically updates withdrawal rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, ADMIN_TOKEN).firestore();

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validNewUser(ALICE_UID)));

  const now = new Date(Date.now() - 1000);
  const bankDoc = {
    userId: ALICE_UID,
    holderName: "Alice Sharma",
    accountNumber: "123456789012",
    ifscCode: "SBIN0001234",
    bankName: "State Bank of India",
    createdAt: now,
    updatedAt: now,
  };

  // Owner creates and reads own bank account; Bob cannot read/write Alice's bank account
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("bank_accounts").doc("bank_1").set(bankDoc)
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("bank_accounts").doc("bank_1").get()
  );
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).collection("bank_accounts").get()
  );

  // Admin saves custom AppSettings: 500 coins = Rs 1, Min Rs 20, Max Rs 500
  const settingsDoc = {
    appName: "GK Errow Pro",
    appLogoPreset: "DEFAULT",
    appLogoUrl: "",
    coinsPerRupee: 500,
    minWithdrawalRupees: 20,
    maxWithdrawalRupees: 500,
    updatedAt: now,
  };
  await assertFails(aliceDb.collection("app_config").doc("settings").set(settingsDoc));
  await assertSucceeds(adminDb.collection("app_config").doc("settings").set(settingsDoc));
  await assertSucceeds(aliceDb.collection("app_config").doc("settings").get());

  // Now Rs 10 is rejected (below new min Rs 20), and Rs 20 with 10000 coins (20*500) succeeds!
  await assertFails(
    aliceDb.collection("withdrawals").doc("wd_below_new_min").set({
      userId: ALICE_UID,
      userEmail: "alice@example.com",
      userName: "Alice Player",
      coinsDeducted: 5000,
      amountRupees: 10,
      payoutMethod: "BANK",
      payoutDetails: "Alice Sharma | A/C: 123456789012 | IFSC: SBIN0001234 | State Bank of India",
      bankHolderName: "Alice Sharma",
      bankAccountNumber: "123456789012",
      bankIfscCode: "SBIN0001234",
      bankName: "State Bank of India",
      status: "PENDING",
      adminNote: "",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("withdrawals").doc("wd_bank_valid").set({
      userId: ALICE_UID,
      userEmail: "alice@example.com",
      userName: "Alice Player",
      coinsDeducted: 10000,
      amountRupees: 20,
      payoutMethod: "BANK",
      payoutDetails: "Alice Sharma | A/C: 123456789012 | IFSC: SBIN0001234 | State Bank of India",
      bankHolderName: "Alice Sharma",
      bankAccountNumber: "123456789012",
      bankIfscCode: "SBIN0001234",
      bankName: "State Bank of India",
      status: "PENDING",
      adminNote: "",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Single-device signup guard binds deviceId to first user and blocks second user on same device", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, ADMIN_TOKEN).firestore();
  const deviceId = "dev_pixel9_unique_12345";
  const now = new Date(Date.now() - 1000);

  // Alice claims deviceId and creates her user profile with that deviceId
  await assertSucceeds(
    aliceDb.collection("device_registrations").doc(deviceId).set({
      deviceId,
      ownerUid: ALICE_UID,
      createdAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...validNewUser(ALICE_UID),
      deviceId,
    })
  );

  // Bob CANNOT overwrite device_registrations/{deviceId} AND CANNOT create a new user with Alice's deviceId!
  await assertFails(
    bobDb.collection("device_registrations").doc(deviceId).set({
      deviceId,
      ownerUid: BOB_UID,
      createdAt: now,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      ...validNewUser(BOB_UID, "bob@example.com"),
      deviceId,
    })
  );

  // Regular users cannot list all devices, only admins can list or release a device registration
  await assertFails(bobDb.collection("device_registrations").get());
  await assertSucceeds(adminDb.collection("device_registrations").get());
  await assertFails(aliceDb.collection("device_registrations").doc(deviceId).delete());
  await assertSucceeds(adminDb.collection("device_registrations").doc(deviceId).delete());
});

test("User and Admin exchange text & image messages in support_chats while blocking other users", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, ADMIN_TOKEN).firestore();
  const now = new Date(Date.now() - 1000);

  const chatDoc = {
    userId: ALICE_UID,
    userName: "Alice Player",
    userEmail: "alice@example.com",
    lastMessageText: "Hello Admin, please check my withdrawal",
    lastSenderRole: "USER",
    unreadByAdmin: 1,
    unreadByUser: 0,
    createdAt: now,
    updatedAt: now,
  };

  // Alice opens her chat and sends a text + image message
  await assertSucceeds(aliceDb.collection("support_chats").doc(ALICE_UID).set(chatDoc));
  await assertSucceeds(
    aliceDb.collection("support_chats").doc(ALICE_UID).collection("messages").doc("msg_1").set({
      userId: ALICE_UID,
      senderUid: ALICE_UID,
      senderRole: "USER",
      senderName: "Alice Player",
      text: "Hello Admin",
      imageBase64: "iVBORw0KGgoAAAANSUhEUgAAAAEAAAAB",
      createdAt: now,
    })
  );

  // Alice cannot spoof senderRole as ADMIN
  await assertFails(
    aliceDb.collection("support_chats").doc(ALICE_UID).collection("messages").doc("msg_spoof").set({
      userId: ALICE_UID,
      senderUid: ALICE_UID,
      senderRole: "ADMIN",
      senderName: "Fake Admin",
      text: "Spoof",
      imageBase64: "",
      createdAt: now,
    })
  );

  // Bob cannot read or write Alice's support chat
  await assertFails(bobDb.collection("support_chats").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("support_chats").doc(ALICE_UID).collection("messages").get());

  // Admin can list all chats, read Alice's messages, and reply with an image
  await assertSucceeds(adminDb.collection("support_chats").get());
  await assertSucceeds(
    adminDb.collection("support_chats").doc(ALICE_UID).collection("messages").doc("msg_2").set({
      userId: ALICE_UID,
      senderUid: ADMIN_UID,
      senderRole: "ADMIN",
      senderName: "Admin Support",
      text: "Checked and approved!",
      imageBase64: "",
      createdAt: now,
    })
  );
  await assertSucceeds(
    adminDb.collection("support_chats").doc(ALICE_UID).update({
      lastMessageText: "Checked and approved!",
      lastSenderRole: "ADMIN",
      unreadByAdmin: 0,
      unreadByUser: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Alice can also save BOT text auto-replies in her own chat (but NOT BOT with images)
  await assertSucceeds(
    aliceDb.collection("support_chats").doc(ALICE_UID).collection("messages").doc("msg_bot_1").set({
      userId: ALICE_UID,
      senderUid: ALICE_UID,
      senderRole: "BOT",
      senderName: "Support Assistant",
      text: "Send your Transaction ID",
      imageBase64: "",
      createdAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("support_chats").doc(ALICE_UID).collection("messages").doc("msg_bot_bad").set({
      userId: ALICE_UID,
      senderUid: ALICE_UID,
      senderRole: "BOT",
      senderName: "Support Assistant",
      text: "Bad",
      imageBase64: "abc",
      createdAt: now,
    })
  );
});

test("Referral system registers unique code, blocks self-referral, awards 200 coins once, and lets referrer claim", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({ ...validNewUser(ALICE_UID), referralCode: "GKALICE1" })
  );
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).set({ ...validNewUser(BOB_UID, "bob@example.com"), referralCode: "GKBOB222" })
  );

  // Alice registers her unique referral code
  await assertSucceeds(
    aliceDb.collection("referral_codes").doc("GKALICE1").set({
      code: "GKALICE1",
      ownerUid: ALICE_UID,
      ownerName: "Alice Player",
      createdAt: now,
    })
  );

  // Alice CANNOT refer herself
  await assertFails(
    aliceDb.collection("referrals").doc(ALICE_UID).set({
      claimedByUid: ALICE_UID,
      claimedByName: "Alice Player",
      referrerUid: ALICE_UID,
      referralCode: "GKALICE1",
      rewardCoins: 200,
      referrerRewardCredited: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob CANNOT forge 9999 coins
  await assertFails(
    bobDb.collection("referrals").doc(BOB_UID).set({
      claimedByUid: BOB_UID,
      claimedByName: "Bob Player",
      referrerUid: ALICE_UID,
      referralCode: "GKALICE1",
      rewardCoins: 9999,
      referrerRewardCredited: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob validly claims Alice's referral code for 200 coins
  await assertSucceeds(
    bobDb.collection("referrals").doc(BOB_UID).set({
      claimedByUid: BOB_UID,
      claimedByName: "Bob Player",
      referrerUid: ALICE_UID,
      referralCode: "GKALICE1",
      rewardCoins: 200,
      referrerRewardCredited: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).update({
      coinBalance: 200,
      totalCoinsEarned: 200,
      referredBy: ALICE_UID,
      referredByCode: "GKALICE1",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob CANNOT change referredBy after it has been set
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).update({
      referredBy: "other_user",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Alice sees her pending referral and marks referrerRewardCredited = true once
  await assertSucceeds(aliceDb.collection("referrals").where("referrerUid", "==", ALICE_UID).get());
  await assertSucceeds(
    aliceDb.collection("referrals").doc(BOB_UID).update({
      referrerRewardCredited: true,
      updatedAt: new Date(Date.now() - 400),
    })
  );
  // Second update to flip it back or re-credit fails
  await assertFails(
    aliceDb.collection("referrals").doc(BOB_UID).update({
      referrerRewardCredited: false,
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Admin custom referralBonusCoins & referralShareUrl apply live, and 30+ day history auto-delete is enforced", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, ADMIN_TOKEN).firestore();
  const now = new Date(Date.now() - 1000);
  const old35DaysAgo = new Date(Date.now() - 35 * 24 * 60 * 60 * 1000);

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validNewUser(ALICE_UID)));
  await assertSucceeds(bobDb.collection("users").doc(BOB_UID).set(validNewUser(BOB_UID, "bob@example.com")));

  // Admin configures custom 500-coin referral bonus and Share URL
  await assertSucceeds(
    adminDb.collection("app_config").doc("settings").set({
      appName: "GK Errow plaza",
      appLogoPreset: "DEFAULT",
      appLogoUrl: "",
      coinsPerRupee: 1000,
      minWithdrawalRupees: 10,
      maxWithdrawalRupees: 100,
      referralBonusCoins: 500,
      referralShareUrl: "https://play.google.com/store/apps/details?id=com.gkerrowplaza.plaza",
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("referral_codes").doc("GKALICE5").set({
      code: "GKALICE5",
      ownerUid: ALICE_UID,
      ownerName: "Alice Player",
      createdAt: now,
    })
  );

  // Old 200-coin amount now fails when Admin set 500; exact 500 succeeds!
  await assertFails(
    bobDb.collection("referrals").doc(BOB_UID).set({
      claimedByUid: BOB_UID,
      claimedByName: "Bob Player",
      referrerUid: ALICE_UID,
      referralCode: "GKALICE5",
      rewardCoins: 200,
      referrerRewardCredited: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("referrals").doc(BOB_UID).set({
      claimedByUid: BOB_UID,
      claimedByName: "Bob Player",
      referrerUid: ALICE_UID,
      referralCode: "GKALICE5",
      rewardCoins: 500,
      referrerRewardCredited: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Seed one recent transaction and one 35-day-old transaction + resolved/pending old withdrawals
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).collection("transactions").doc("txn_recent").set({
      userId: ALICE_UID,
      transactionType: "LEVEL_REWARD",
      title: "Level 1 Reward",
      levelNumber: 1,
      coinAmount: 10,
      status: "COMPLETED",
      createdAt: now,
    });
    await db.collection("users").doc(ALICE_UID).collection("transactions").doc("txn_old_35d").set({
      userId: ALICE_UID,
      transactionType: "LEVEL_REWARD",
      title: "Old Level Reward",
      levelNumber: 1,
      coinAmount: 10,
      status: "COMPLETED",
      createdAt: old35DaysAgo,
    });
    await db.collection("withdrawals").doc("wd_old_success").set({
      userId: ALICE_UID,
      userEmail: "alice@example.com",
      userName: "Alice Player",
      coinsDeducted: 10000,
      amountRupees: 10,
      payoutMethod: "BANK",
      payoutDetails: "Alice | 123456 | SBIN0001 | SBI",
      status: "SUCCESS",
      adminNote: "Paid",
      createdAt: old35DaysAgo,
      updatedAt: old35DaysAgo,
    });
    await db.collection("withdrawals").doc("wd_old_pending").set({
      userId: ALICE_UID,
      userEmail: "alice@example.com",
      userName: "Alice Player",
      coinsDeducted: 10000,
      amountRupees: 10,
      payoutMethod: "BANK",
      payoutDetails: "Alice | 123456 | SBIN0001 | SBI",
      status: "PENDING",
      adminNote: "",
      createdAt: old35DaysAgo,
      updatedAt: old35DaysAgo,
    });
  });

  // Owner CANNOT delete recent transaction or PENDING withdrawal, CAN auto-delete >30d transaction & SUCCESS withdrawal
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("txn_recent").delete());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("txn_old_35d").delete());
  await assertFails(aliceDb.collection("withdrawals").doc("wd_old_pending").delete());
  await assertSucceeds(aliceDb.collection("withdrawals").doc("wd_old_success").delete());
});

test("Admin updates latestVersionCode & apkDownloadUrl while user claims Spin, Scratch & Daily Reward", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, ADMIN_TOKEN).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validNewUser(ALICE_UID)));

  // Non-admin user cannot update app_config/settings version/APK URL
  const draftUpdateSettings = {
    appName: "GK Errow plaza",
    appLogoPreset: "DEFAULT",
    appLogoUrl: "",
    coinsPerRupee: 1000,
    minWithdrawalRupees: 10,
    maxWithdrawalRupees: 100,
    referralBonusCoins: 200,
    referralShareUrl: "https://example.com/share",
    latestVersionCode: 3,
    latestVersionName: "3.0",
    apkDownloadUrl: "https://example.com/gkerrow-v3.apk",
    updateMessage: "Bug fixes and faster gameplay!",
    forceUpdate: true,
    isUpdatePublished: false,
    updatedAt: now,
  };
  await assertFails(aliceDb.collection("app_config").doc("settings").set(draftUpdateSettings));

  // Admin can save an unpublished draft first
  await assertSucceeds(adminDb.collection("app_config").doc("settings").set(draftUpdateSettings));
  const draftSnap = await assertSucceeds(aliceDb.collection("app_config").doc("settings").get());
  if (draftSnap.data().isUpdatePublished !== false) {
    throw new Error("Expected isUpdatePublished == false for draft");
  }

  // Admin publishes update (v3, forceUpdate: true, isUpdatePublished: true)
  const publishedUpdateSettings = {
    ...draftUpdateSettings,
    isUpdatePublished: true,
    updatedAt: new Date(Date.now() - 500),
  };
  await assertSucceeds(adminDb.collection("app_config").doc("settings").set(publishedUpdateSettings));
  const settingsSnap = await assertSucceeds(aliceDb.collection("app_config").doc("settings").get());
  if (
    settingsSnap.data().latestVersionCode !== 3 ||
    settingsSnap.data().latestVersionName !== "3.0" ||
    settingsSnap.data().forceUpdate !== true ||
    settingsSnap.data().isUpdatePublished !== true
  ) {
    throw new Error("Expected published v3 app update fields");
  }

  // Invalid latestVersionCode (0) or invalid forceUpdate type fails rules validation
  await assertFails(
    adminDb.collection("app_config").doc("settings").set({
      ...publishedUpdateSettings,
      latestVersionCode: 0,
    })
  );
  await assertFails(
    adminDb.collection("app_config").doc("settings").set({
      ...publishedUpdateSettings,
      forceUpdate: "yes",
    })
  );

  // User claims Spin, Scratch Card & Daily Reward updates and writes matching transaction types
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coinBalance: 145,
      totalCoinsEarned: 145,
      spinDayKey: "2026-12-18",
      spinsUsedToday: 1,
      scratchDayKey: "2026-12-18",
      scratchesUsedToday: 1,
      lastDailyClaimDay: "2026-12-18",
      dailyStreakCount: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("txn_spin_1").set({
      userId: ALICE_UID,
      transactionType: "SPIN_REWARD",
      title: "Spin Wheel Win",
      levelNumber: 0,
      coinAmount: 50,
      status: "COMPLETED",
      createdAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("txn_scratch_1").set({
      userId: ALICE_UID,
      transactionType: "SCRATCH_REWARD",
      title: "Scratch Card Win",
      levelNumber: 0,
      coinAmount: 70,
      status: "COMPLETED",
      createdAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("txn_daily_1").set({
      userId: ALICE_UID,
      transactionType: "DAILY_REWARD",
      title: "Daily Check-In Bonus (Day 1)",
      levelNumber: 0,
      coinAmount: 25,
      status: "COMPLETED",
      createdAt: now,
    })
  );

  // Reject invalid transactionType not in allowlist
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("txn_fake").set({
      userId: ALICE_UID,
      transactionType: "FREE_HACK",
      title: "Invalid",
      levelNumber: 0,
      coinAmount: 1000,
      status: "COMPLETED",
      createdAt: now,
    })
  );
});

test("Admin publishes /app_config/app_update with exact fields and User App reads while writes remain admin-only", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, ADMIN_TOKEN).firestore();
  const now = new Date(Date.now() - 1000);

  const validUpdateDoc = {
    published: true,
    versionName: "3.1",
    versionCode: 4,
    apkUrl: "https://example.com/gkerrow-v3.1.apk",
    updateMessage: "Bug fixes and faster gameplay!",
    forceUpdate: true,
    targetPackage: "com.gkerrowplaza.plaza",
    publishedAt: now,
    updatedAt: now,
  };

  // Non-admin or unauthenticated user cannot write app_update
  await assertFails(unauthDb.collection("app_config").doc("app_update").set(validUpdateDoc));
  await assertFails(aliceDb.collection("app_config").doc("app_update").set(validUpdateDoc));

  // Admin publishes update
  await assertSucceeds(adminDb.collection("app_config").doc("app_update").set(validUpdateDoc));

  // Both signed-in users and pre-login startup checks can read app_update, but cannot list /app_config
  const snapSignedIn = await assertSucceeds(aliceDb.collection("app_config").doc("app_update").get());
  const snapUnauth = await assertSucceeds(unauthDb.collection("app_config").doc("app_update").get());
  await assertFails(unauthDb.collection("app_config").get());
  await assertFails(aliceDb.collection("app_config").get());

  if (
    snapSignedIn.data().published !== true ||
    snapSignedIn.data().versionCode !== 4 ||
    snapSignedIn.data().versionName !== "3.1" ||
    snapSignedIn.data().forceUpdate !== true ||
    snapUnauth.data().versionCode !== 4
  ) {
    throw new Error("Expected exact published fields on app_config/app_update");
  }

  // Wrong package name or invalid versionCode is rejected even for Admin
  await assertFails(
    adminDb.collection("app_config").doc("app_update").set({
      ...validUpdateDoc,
      targetPackage: "com.wrong.pkg",
    })
  );
  await assertFails(
    adminDb.collection("app_config").doc("app_update").set({
      ...validUpdateDoc,
      versionCode: 0,
    })
  );
});

test("Leaderboard enforces zero-PII & score parity; announcements & notifications enforce ownership and publish flag", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, ADMIN_TOKEN).firestore();
  const now = new Date(Date.now() - 1000);

  // Create Alice user doc with real stats
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validNewUser(ALICE_UID)));
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coinBalance: 500,
      totalCoinsEarned: 750,
      bestLevel: 4,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Alice syncs her exact stats to /leaderboard/{ALICE_UID}
  const validLeaderboard = {
    userId: ALICE_UID,
    displayName: "Alice Player",
    photoUrl: "https://example.com/alice.jpg",
    totalCoinsEarned: 750,
    coinBalance: 500,
    bestLevel: 4,
    updatedAt: now,
  };
  await assertSucceeds(aliceDb.collection("leaderboard").doc(ALICE_UID).set(validLeaderboard));

  // Alice CANNOT spoof a higher leaderboard score or include email PII
  await assertFails(
    aliceDb.collection("leaderboard").doc(ALICE_UID).set({
      ...validLeaderboard,
      totalCoinsEarned: 999999,
    })
  );
  await assertFails(
    aliceDb.collection("leaderboard").doc(ALICE_UID).set({
      ...validLeaderboard,
      email: "alice@example.com",
    })
  );

  // Bob can read/list /leaderboard but cannot overwrite Alice or unauthenticated read
  await assertFails(unauthDb.collection("leaderboard").get());
  await assertSucceeds(bobDb.collection("leaderboard").get());
  await assertFails(bobDb.collection("leaderboard").doc(ALICE_UID).set(validLeaderboard));

  // Announcements: Admin creates one draft and one published
  const publishedNews = {
    title: "Weekend Double Coins!",
    summary: "Earn extra rewards across all puzzle levels.",
    body: "Play levels this weekend to unlock bonus rewards and leaderboard ranks.",
    published: true,
    authorName: "Errow Plaza Team",
    createdAt: now,
    updatedAt: now,
  };
  const draftNews = {
    ...publishedNews,
    title: "Secret Draft",
    published: false,
  };
  await assertFails(aliceDb.collection("announcements").doc("news_1").set(publishedNews));
  await assertSucceeds(adminDb.collection("announcements").doc("news_1").set(publishedNews));
  await assertSucceeds(adminDb.collection("announcements").doc("news_draft").set(draftNews));

  // Signed-in user can query published == true, cannot read draft or unfiltered list
  await assertSucceeds(aliceDb.collection("announcements").where("published", "==", true).get());
  await assertFails(aliceDb.collection("announcements").get());
  await assertFails(aliceDb.collection("announcements").doc("news_draft").get());
  await assertSucceeds(adminDb.collection("announcements").get());

  // Notifications: Admin & owner create/read/mark-read; Bob blocked from Alice's notifications
  const notifDoc = {
    userId: ALICE_UID,
    title: "Withdrawal Paid",
    message: "Your Rs 10 withdrawal was approved.",
    notificationType: "WITHDRAWAL",
    read: false,
    createdAt: now,
  };
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).collection("notifications").doc("n_1").set(notifDoc)
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("notifications").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notifications").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notifications").doc("n_1").update({
      read: true,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("notifications").doc("n_1").update({
      title: "Tampered",
      read: true,
    })
  );
});

test("Player profile avatar, stats, and achievements optional fields validate cleanly", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validNewUser(ALICE_UID)));

  // Valid profile identity + stats + achievements update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Arrow Hero",
      avatarPreset: "CROWN",
      avatarBase64: "iVBORw0KGgoAAAANSUhEUgAAAAEAAAAB",
      totalArrowsCompleted: 150,
      totalGamesPlayed: 3,
      totalGamesWon: 1,
      totalPlayTimeSeconds: 245,
      unlockedAchievements: ["first_level"],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Oversized avatarBase64 (>45000 chars) fails validation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      avatarBase64: "a".repeat(45005),
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Negative stats or another user updating Alice's profile fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      totalArrowsCompleted: -10,
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Admin manages /app_config/rewards for dynamic Spin Wheel & Scratch Card; users can only read", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, ADMIN_TOKEN).firestore();
  const now = new Date(Date.now() - 1000);

  const validRewardsDoc = {
    spinDailyLimit: 5,
    spinValues: [10, 25, 50, 100],
    spinColors: ["#0E74E7", "#F59E0B", "#10B981", "#EF4444"],
    scratchDailyLimit: 4,
    scratchRewards: [20, 40, 80, 120],
    dailyRewards: [30, 50, 70, 90, 120, 160, 250],
    updatedAt: now,
  };

  // Unauthenticated cannot read or write; regular user cannot write
  await assertFails(unauthDb.collection("app_config").doc("rewards").get());
  await assertFails(unauthDb.collection("app_config").doc("rewards").set(validRewardsDoc));
  await assertFails(aliceDb.collection("app_config").doc("rewards").set(validRewardsDoc));

  // Admin writes valid config; signed-in user reads exact values
  await assertSucceeds(adminDb.collection("app_config").doc("rewards").set(validRewardsDoc));
  const snap = await assertSucceeds(aliceDb.collection("app_config").doc("rewards").get());
  if (
    snap.data().spinDailyLimit !== 5 ||
    snap.data().scratchDailyLimit !== 4 ||
    snap.data().spinValues.length !== 4 ||
    snap.data().spinColors[0] !== "#0E74E7" ||
    snap.data().scratchRewards[3] !== 120 ||
    snap.data().dailyRewards.length !== 7 ||
    snap.data().dailyRewards[6] !== 250
  ) {
    throw new Error("Expected exact saved rewards config fields on app_config/rewards");
  }

  // Invalid color hex, mismatched lengths, <2 spin slices, or dailyRewards length != 7 fail even for Admin
  await assertFails(
    adminDb.collection("app_config").doc("rewards").set({
      ...validRewardsDoc,
      spinColors: ["blue", "#F59E0B", "#10B981", "#EF4444"],
    })
  );
  await assertFails(
    adminDb.collection("app_config").doc("rewards").set({
      ...validRewardsDoc,
      spinValues: [10],
      spinColors: ["#0E74E7"],
    })
  );
  await assertFails(
    adminDb.collection("app_config").doc("rewards").set({
      ...validRewardsDoc,
      spinColors: ["#0E74E7", "#F59E0B"],
    })
  );
  await assertFails(
    adminDb.collection("app_config").doc("rewards").set({
      ...validRewardsDoc,
      spinDailyLimit: 101,
    })
  );
  await assertFails(
    adminDb.collection("app_config").doc("rewards").set({
      ...validRewardsDoc,
      dailyRewards: [10, 20, 30],
    })
  );
});

test("Admin manages /gameSettings/{spin,scratch,dailyReward}; regular users read-only; unauth denied; delete denied", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, ADMIN_TOKEN).firestore();
  const now = new Date(Date.now() - 1000);

  const validSpin = {
    rewards: [
      { coins: 10, colorHex: "#0E74E7", enabled: true },
      { coins: 25, colorHex: "#F59E0B", enabled: false },
      { coins: 50, colorHex: "#10B981", enabled: true },
    ],
    dailyFreeSpins: 4,
    isEnabled: true,
    updatedAt: now,
  };
  const validScratch = {
    rewards: [
      { coins: 15, enabled: true },
      { coins: 50, enabled: false },
      { coins: 100, enabled: true },
    ],
    dailyFreeScratch: 5,
    isEnabled: true,
    updatedAt: now,
  };
  const validDaily = {
    day1: 25,
    day2: 40,
    day3: 60,
    day4: 80,
    day5: 100,
    day6: 130,
    day7: 250,
    isEnabled: true,
    updatedAt: now,
  };

  // Unauthenticated denied
  await assertFails(unauthDb.collection("gameSettings").doc("spin").get());
  await assertFails(unauthDb.collection("gameSettings").doc("spin").set(validSpin));

  // Regular user cannot write
  await assertFails(aliceDb.collection("gameSettings").doc("spin").set(validSpin));
  await assertFails(aliceDb.collection("gameSettings").doc("scratch").set(validScratch));
  await assertFails(aliceDb.collection("gameSettings").doc("dailyReward").set(validDaily));

  // Admin writes valid configs
  await assertSucceeds(adminDb.collection("gameSettings").doc("spin").set(validSpin));
  await assertSucceeds(adminDb.collection("gameSettings").doc("scratch").set(validScratch));
  await assertSucceeds(adminDb.collection("gameSettings").doc("dailyReward").set(validDaily));

  // Signed-in user can read all three
  const spinSnap = await assertSucceeds(aliceDb.collection("gameSettings").doc("spin").get());
  const scratchSnap = await assertSucceeds(aliceDb.collection("gameSettings").doc("scratch").get());
  const dailySnap = await assertSucceeds(aliceDb.collection("gameSettings").doc("dailyReward").get());
  if (
    spinSnap.data().dailyFreeSpins !== 4 ||
    scratchSnap.data().dailyFreeScratch !== 5 ||
    dailySnap.data().day7 !== 250
  ) {
    throw new Error("Expected exact saved values in /gameSettings/*");
  }

  // Delete denied even for Admin; unknown settingId denied; invalid payloads denied
  await assertFails(adminDb.collection("gameSettings").doc("spin").delete());
  await assertFails(adminDb.collection("gameSettings").doc("unknown").set(validSpin));
  await assertFails(
    adminDb.collection("gameSettings").doc("spin").set({ ...validSpin, dailyFreeSpins: 101 })
  );
  await assertFails(
    adminDb.collection("gameSettings").doc("dailyReward").set({ ...validDaily, day7: 0 })
  );
});

test("/gameClaims enforces active user, uniqueClaimId match, immutability, replay block, and owner/admin read privacy", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, ADMIN_TOKEN).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validNewUser(ALICE_UID)));

  const claimId = "spin_abc123def456";
  const claimDoc = {
    userId: ALICE_UID,
    gameType: "SPIN",
    rewardCoins: 50,
    claimDate: "2026-12-23",
    claimTimestamp: now,
    status: "COMPLETED",
    uniqueClaimId: claimId,
  };

  // Active owner creates claim receipt
  await assertSucceeds(aliceDb.collection("gameClaims").doc(claimId).set(claimDoc));

  // Replay/overwrite, update, and delete are all strictly denied
  await assertFails(aliceDb.collection("gameClaims").doc(claimId).set(claimDoc));
  await assertFails(aliceDb.collection("gameClaims").doc(claimId).update({ rewardCoins: 100 }));
  await assertFails(aliceDb.collection("gameClaims").doc(claimId).delete());
  await assertFails(adminDb.collection("gameClaims").doc(claimId).delete());

  // Mismatched uniqueClaimId or spoofed userId denied
  await assertFails(
    aliceDb.collection("gameClaims").doc("spin_mismatch").set({
      ...claimDoc,
      uniqueClaimId: "spin_other",
    })
  );
  await assertFails(
    bobDb.collection("gameClaims").doc("spin_bob_spoof").set({
      ...claimDoc,
      uniqueClaimId: "spin_bob_spoof",
    })
  );

  // Bob cannot read Alice's claim; Alice and Admin can
  await assertFails(bobDb.collection("gameClaims").doc(claimId).get());
  await assertSucceeds(aliceDb.collection("gameClaims").doc(claimId).get());
  await assertSucceeds(adminDb.collection("gameClaims").doc(claimId).get());

  // Blocked user cannot create new claims
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      accountStatus: "BLOCKED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("gameClaims").doc("daily_alice_2026-12-23").set({
      ...claimDoc,
      gameType: "DAILY_REWARD",
      uniqueClaimId: "daily_alice_2026-12-23",
    })
  );
});

test("/walletTransactions enforces immutable global ledger, allowed types, and owner/admin privacy", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, ADMIN_TOKEN).firestore();
  const now = new Date(Date.now() - 1000);

  const txnId = "txn_spin_global_1";
  const txnDoc = {
    userId: ALICE_UID,
    transactionType: "SPIN_REWARD",
    amount: 50,
    description: "Spin Wheel Win (+50 Coins)",
    gameType: "SPIN",
    transactionId: txnId,
    timestamp: now,
    status: "COMPLETED",
  };

  // Owner creates valid SPIN_REWARD entry
  await assertSucceeds(aliceDb.collection("walletTransactions").doc(txnId).set(txnDoc));

  // Duplicate overwrite, update, delete all fail
  await assertFails(aliceDb.collection("walletTransactions").doc(txnId).set(txnDoc));
  await assertFails(aliceDb.collection("walletTransactions").doc(txnId).update({ amount: 9999 }));
  await assertFails(adminDb.collection("walletTransactions").doc(txnId).delete());

  // Regular user cannot forge ADMIN_CREDIT or mismatched transactionId
  await assertFails(
    aliceDb.collection("walletTransactions").doc("txn_admin_spoof").set({
      ...txnDoc,
      transactionId: "txn_admin_spoof",
      transactionType: "ADMIN_CREDIT",
    })
  );
  await assertFails(
    aliceDb.collection("walletTransactions").doc("txn_id_mismatch").set({
      ...txnDoc,
      transactionId: "wrong_id",
    })
  );

  // Privacy: Bob denied, Alice & Admin allowed
  await assertFails(bobDb.collection("walletTransactions").doc(txnId).get());
  await assertSucceeds(aliceDb.collection("walletTransactions").doc(txnId).get());
  await assertSucceeds(adminDb.collection("walletTransactions").doc(txnId).get());
});

test("Transactional get() on non-existent gameClaims/walletTransactions succeeds and Spin/Scratch/Daily claims commit cleanly", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, ADMIN_TOKEN).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validNewUser(ALICE_UID)));
  await assertSucceeds(
    adminDb.collection("gameSettings").doc("spin").set({
      rewards: [
        { coins: 10, colorHex: "#0E74E7", enabled: true },
        { coins: 50, colorHex: "#10B981", enabled: true },
      ],
      dailyFreeSpins: 5,
      isEnabled: true,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    adminDb.collection("gameSettings").doc("scratch").set({
      rewards: [
        { coins: 15, enabled: true },
        { coins: 65, enabled: true },
      ],
      dailyFreeScratch: 5,
      isEnabled: true,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    adminDb.collection("gameSettings").doc("dailyReward").set({
      day1: 25,
      day2: 40,
      day3: 60,
      day4: 80,
      day5: 100,
      day6: 130,
      day7: 200,
      isEnabled: true,
      updatedAt: now,
    })
  );

  // Reading non-existent claim / global transaction receipts MUST succeed (exists == false)
  const spinClaimId = "spin_tx_check_001";
  const scratchClaimId = "scratch_tx_check_001";
  const dailyClaimId = `daily_${ALICE_UID}_2026-12-24`;

  const preSpin = await assertSucceeds(aliceDb.collection("gameClaims").doc(spinClaimId).get());
  const preScratch = await assertSucceeds(aliceDb.collection("gameClaims").doc(scratchClaimId).get());
  const preDaily = await assertSucceeds(aliceDb.collection("gameClaims").doc(dailyClaimId).get());
  const preTxn = await assertSucceeds(aliceDb.collection("walletTransactions").doc(`txn_${spinClaimId}`).get());
  if (preSpin.exists || preScratch.exists || preDaily.exists || preTxn.exists) {
    throw new Error("Expected pre-claim docs to not exist");
  }

  // Exact multi-document transaction for Spin, Scratch, and Daily Reward
  async function commitClaim(claimId, gameType, txnType, coins, userFields) {
    const userRef = aliceDb.collection("users").doc(ALICE_UID);
    const claimRef = aliceDb.collection("gameClaims").doc(claimId);
    const txnId = `txn_${claimId}`;
    const userTxnRef = userRef.collection("transactions").doc(txnId);
    const globalTxnRef = aliceDb.collection("walletTransactions").doc(txnId);
    const ts = new Date(Date.now() - 500);

    await assertSucceeds(
      aliceDb.runTransaction(async (tx) => {
        await tx.get(userRef);
        const claimSnap = await tx.get(claimRef);
        if (claimSnap.exists) throw new Error("Already claimed");
        tx.update(userRef, { ...userFields, updatedAt: ts });
        tx.set(claimRef, {
          userId: ALICE_UID,
          gameType,
          rewardCoins: coins,
          claimDate: "2026-12-24",
          claimTimestamp: ts,
          status: "COMPLETED",
          uniqueClaimId: claimId,
        });
        tx.set(userTxnRef, {
          userId: ALICE_UID,
          transactionType: txnType,
          title: `${gameType} Win (+${coins} Coins)`,
          levelNumber: 0,
          coinAmount: coins,
          status: "COMPLETED",
          createdAt: ts,
        });
        tx.set(globalTxnRef, {
          userId: ALICE_UID,
          transactionType: txnType,
          amount: coins,
          description: `${gameType} Win (+${coins} Coins)`,
          gameType,
          transactionId: txnId,
          timestamp: ts,
          status: "COMPLETED",
        });
      })
    );
  }

  await commitClaim(spinClaimId, "SPIN", "SPIN_REWARD", 50, {
    coinBalance: 50,
    totalCoinsEarned: 50,
    spinDayKey: "2026-12-24",
    spinsUsedToday: 1,
  });
  await commitClaim(scratchClaimId, "SCRATCH", "SCRATCH_REWARD", 65, {
    coinBalance: 115,
    totalCoinsEarned: 115,
    scratchDayKey: "2026-12-24",
    scratchesUsedToday: 1,
  });
  await commitClaim(dailyClaimId, "DAILY_REWARD", "DAILY_REWARD", 25, {
    coinBalance: 140,
    totalCoinsEarned: 140,
    lastDailyClaimDay: "2026-12-24",
    dailyStreakCount: 1,
  });

  // After creation, Bob still CANNOT read Alice's claim or walletTransaction
  await assertFails(bobDb.collection("gameClaims").doc(spinClaimId).get());
  await assertFails(bobDb.collection("walletTransactions").doc(`txn_${spinClaimId}`).get());
});


