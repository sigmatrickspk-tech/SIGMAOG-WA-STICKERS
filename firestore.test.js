const { test, before, after, beforeEach } = require('node:test');
const fs = require('node:fs');
const {
  initializeTestEnvironment,
  assertSucceeds,
  assertFails,
} = require('@firebase/rules-unit-testing');

const PROJECT_ID = 'demo-no-project';
const DATABASE_ID = 'ai-studio-android-sigmaogw-29c2df9d-c951-491a-a640-a5419ff652e7';
const ADMIN_EMAIL = 'flyerup11hannan1@gmail.com';

let testEnv;

function nowDate() {
  return new Date(Date.now() - 1000);
}

function validPackPayload(uid, overrides = {}) {
  const ts = nowDate();
  return {
    name: 'Real Desi Memes Vol 1',
    publisher: 'SigmaOG Official',
    category: 'Real Memes',
    description: 'Photorealistic viral memes with real SFX audio.',
    published: true,
    voiced: true,
    animated: true,
    trending: true,
    trendSource: 'Real Internet Memes',
    trendHeatScore: 98,
    stickerCount: 6,
    sampleCaption: 'KYA BOLTI PUBLIC!',
    soundEffectKey: 'AIRHORN_HYPE',
    createdBy: uid,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validBannerPayload(overrides = {}) {
  const ts = nowDate();
  return {
    title: 'SigmaOG Official Website',
    subtitle: 'Get direct APK downloads, new packs & updates.',
    ctaText: 'Visit Site',
    clickUrl: 'https://sigmaxgemini.xo.je',
    networkType: 'TEXT_PROMO',
    adUnitOrZoneId: '',
    accentColorHex: '#25D366',
    active: true,
    sortOrder: 0,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validTicketPayload(uid, overrides = {}) {
  const ts = nowDate();
  return {
    userId: uid,
    userName: 'Ali',
    userEmail: 'ali@example.com',
    category: 'Sticker Request',
    subject: 'Add more cricket memes',
    message: 'Please add live match celebration stickers with stadium crowd audio.',
    attachmentBase64: '/9j/4AAQSkZJRgABAQAAAQABAAD/',
    adminReply: '',
    status: 'OPEN',
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validFavoritePayload(uid, overrides = {}) {
  return {
    userId: uid,
    stickerId: 'stk_moye_1',
    packId: 'pack_real_desi_memes',
    captionTop: 'MOYE MOYE',
    category: 'Memes',
    createdAt: nowDate(),
    ...overrides,
  };
}

function validTrendingMemePayload(uid, overrides = {}) {
  const ts = nowDate();
  return {
    title: 'Distracted Boyfriend Desi Edition',
    imageUrl: 'https://i.imgflip.com/1ur9b0.jpg',
    source: 'Desi Reddit',
    animatedFormat: false,
    suggestedSfxKey: 'VINE_BOOM',
    suggestedVinglish: 'KYA SCENE HAI BRO!',
    syncedByUid: uid,
    heatScore: 95,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validUserInterestPayload(uid, overrides = {}) {
  return {
    userId: uid,
    selectedTopics: ['DESI_MEMES', 'ROAST_SIGMA', 'VOICED_SFX'],
    topicWeightsJson: '{"DESI_MEMES":14,"ROAST_SIGMA":9}',
    categoryWeightsJson: '{"Real Memes":12}',
    sfxWeightsJson: '{"VINE_BOOM":8}',
    updatedAt: nowDate(),
    ...overrides,
  };
}

function validStickerFolderPayload(uid, overrides = {}) {
  const ts = nowDate();
  return {
    userId: uid,
    name: 'Squad Roasts',
    colorHex: '#25D366',
    packIds: ['pack_real_desi_memes', 'pack_savage_roasts'],
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validUserProfilePayload(uid, overrides = {}) {
  const ts = nowDate();
  return {
    userId: uid,
    displayName: 'Hannan Sigma',
    email: 'user1@example.com',
    photoUrl: 'https://lh3.googleusercontent.com/a/example',
    whatsappExportsCount: 4,
    customStickersCount: 7,
    savedPacksCount: 5,
    createdAt: ts,
    lastLoginAt: ts,
    ...overrides,
  };
}

function validDailyDropPayload(uid, overrides = {}) {
  const ts = nowDate();
  return {
    packName: 'Daily Drop • Nov 28',
    publisher: 'SigmaOG Auto Studio',
    category: 'Daily Drop',
    description: 'Auto-curated real memes & custom stickers synced OTA.',
    dropDate: '2026-11-28',
    heatScore: 98,
    published: true,
    syncedByUid: uid,
    stickersJson: '[{"captionTop":"KYA SCENE","captionBottom":"FULL VIBES","imageUrl":"https://i.imgflip.com/1ur9b0.jpg","sfxKey":"VINE_BOOM","emojis":"🔥,😂","accentHex":"#25D366"}]',
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validAppReleaseConfigPayload(overrides = {}) {
  return {
    latestVersionCode: 2,
    latestVersionName: '2.0',
    releaseNotes: 'Auto daily stickers, photo sticker maker, and API failover added!',
    downloadUrl: 'https://sigmaog-wa-stickers.vercel.app/',
    forceUpdate: false,
    updatedAt: nowDate(),
    ...overrides,
  };
}

function validRecoveryVaultPayload(overrides = {}) {
  const ts = nowDate();
  return {
    email: 'member@example.com',
    username: 'SigmaMember',
    authProvider: 'Email',
    passwordHashMethod: 'PBKDF2-HMAC-SHA256',
    recoveryTokenHash: '',
    recoveryTokenExpiresAt: 0,
    resetCount: 0,
    recoveryStatus: 'ACTIVE',
    notes: 'Verified email user',
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

before(async () => {
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      host: '127.0.0.1',
      port: 8085,
      rules: fs.readFileSync('firestore.rules', 'utf8'),
    },
  });
});

beforeEach(async () => {
  await testEnv.clearFirestore();
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

test('1. Unauthenticated users cannot read or write any collection', async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore(DATABASE_ID);
  await assertFails(unauthDb.collection('sticker_packs').doc('pack_public').get());
  await assertFails(unauthDb.collection('sticker_packs').where('published', '==', true).get());
  await assertFails(unauthDb.collection('sticker_packs').doc('pack_hack').set(validPackPayload('anon')));
  await assertFails(unauthDb.collection('ad_banners').doc('bnr_1').get());
  await assertFails(unauthDb.collection('support_tickets').doc('tkt_1').get());
  await assertFails(unauthDb.collection('favorites').doc('user_1_stk_moye_1').get());
  await assertFails(unauthDb.collection('favorites').doc('user_1_stk_moye_1').set(validFavoritePayload('user_1')));
  await assertFails(unauthDb.collection('trending_memes').get());
  await assertFails(unauthDb.collection('trending_memes').doc('meme_1').set(validTrendingMemePayload('anon')));
  await assertFails(unauthDb.collection('user_interests').doc('user_1').get());
  await assertFails(unauthDb.collection('user_interests').doc('user_1').set(validUserInterestPayload('user_1')));
  await assertFails(unauthDb.collection('sticker_folders').doc('fld_123456').get());
  await assertFails(unauthDb.collection('sticker_folders').doc('fld_123456').set(validStickerFolderPayload('user_1')));
  await assertFails(unauthDb.collection('users').doc('user_1').get());
  await assertFails(unauthDb.collection('users').doc('user_1').set(validUserProfilePayload('user_1')));
  await assertFails(unauthDb.collection('daily_drops').doc('drop_2026_11_28').get());
  await assertFails(unauthDb.collection('daily_drops').where('published', '==', true).get());
  await assertFails(unauthDb.collection('daily_drops').doc('drop_2026_11_28').set(validDailyDropPayload('anon')));
  await assertFails(unauthDb.collection('app_config').doc('release').get());
  await assertFails(unauthDb.collection('app_config').doc('release').set(validAppReleaseConfigPayload()));
  await assertFails(unauthDb.collection('user_recovery_vault').doc('usr_abc123').get());
  await assertFails(unauthDb.collection('user_recovery_vault').doc('usr_abc123').set(validRecoveryVaultPayload()));
});

test('2. Verified bootstrap admin can create, list all, toggle live/hide, and delete sticker packs', async () => {
  const adminDb = testEnv.authenticatedContext('admin_uid', {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore(DATABASE_ID);

  const packRef = adminDb.collection('sticker_packs').doc('pack_real_memes_1');
  await assertSucceeds(packRef.set(validPackPayload('admin_uid', { published: false })));
  await assertSucceeds(packRef.get());
  await assertSucceeds(adminDb.collection('sticker_packs').get());

  await assertSucceeds(packRef.update({ published: true, updatedAt: nowDate() }));
  await assertSucceeds(packRef.update({ published: false, updatedAt: nowDate() }));
  await assertSucceeds(packRef.delete());
});

test('3. Unverified spoofed admin email is strictly rejected', async () => {
  const spoofDb = testEnv.authenticatedContext('attacker_uid', {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore(DATABASE_ID);

  await assertFails(spoofDb.collection('sticker_packs').doc('pack_spoof').set(validPackPayload('attacker_uid')));
  await assertFails(spoofDb.collection('ad_banners').doc('bnr_spoof').set(validBannerPayload()));
});

test('4. Regular signed-in user can read published packs & active banners, but NEVER hidden items or writes', async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore(DATABASE_ID);
    await db.collection('sticker_packs').doc('pack_live').set(validPackPayload('admin_uid', { published: true }));
    await db.collection('sticker_packs').doc('pack_hidden').set(validPackPayload('admin_uid', { published: false }));
    await db.collection('ad_banners').doc('bnr_live').set(validBannerPayload({ active: true }));
    await db.collection('ad_banners').doc('bnr_hidden').set(validBannerPayload({ active: false }));
  });

  const userDb = testEnv.authenticatedContext('user_1', {
    email: 'user1@example.com',
    email_verified: true,
  }).firestore(DATABASE_ID);

  await assertSucceeds(userDb.collection('sticker_packs').doc('pack_live').get());
  await assertSucceeds(userDb.collection('sticker_packs').where('published', '==', true).get());
  await assertSucceeds(userDb.collection('ad_banners').doc('bnr_live').get());
  await assertSucceeds(userDb.collection('ad_banners').where('active', '==', true).get());

  await assertFails(userDb.collection('sticker_packs').doc('pack_hidden').get());
  await assertFails(userDb.collection('sticker_packs').get());
  await assertFails(userDb.collection('ad_banners').doc('bnr_hidden').get());
  await assertFails(userDb.collection('ad_banners').get());
  await assertFails(userDb.collection('sticker_packs').doc('pack_user').set(validPackPayload('user_1')));
  await assertFails(userDb.collection('sticker_packs').doc('pack_live').update({ published: false, updatedAt: nowDate() }));
});

test('5. Schema hardening blocks ghost fields, immutable createdAt mutation, future timestamps, and unsafe URLs', async () => {
  const adminDb = testEnv.authenticatedContext('admin_uid', {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore(DATABASE_ID);

  await assertFails(adminDb.collection('sticker_packs').doc('pack_ghost').set(validPackPayload('admin_uid', { role: 'superadmin' })));
  const futureDate = new Date(Date.now() + 3_600_000);
  await assertFails(adminDb.collection('sticker_packs').doc('pack_future').set(validPackPayload('admin_uid', { createdAt: futureDate })));
  await assertFails(adminDb.collection('ad_banners').doc('bnr_js').set(validBannerPayload({ clickUrl: 'javascript:alert(1)' })));
  await assertFails(adminDb.collection('ad_banners').doc('bnr_http').set(validBannerPayload({ clickUrl: 'http://sigmaxgemini.xo.je' })));
  await assertSucceeds(adminDb.collection('ad_banners').doc('bnr_ok').set(validBannerPayload()));

  const packRef = adminDb.collection('sticker_packs').doc('pack_imm');
  await assertSucceeds(packRef.set(validPackPayload('admin_uid')));
  await assertFails(packRef.update({ createdAt: new Date(1000), updatedAt: nowDate() }));
});

test('6. Support tickets enforce strict cross-user isolation, screenshot/email validation, and admin-only lifecycle transitions', async () => {
  const user1Db = testEnv.authenticatedContext('user_1', { email: 'u1@example.com', email_verified: true }).firestore(DATABASE_ID);
  const user2Db = testEnv.authenticatedContext('user_2', { email: 'u2@example.com', email_verified: true }).firestore(DATABASE_ID);
  const adminDb = testEnv.authenticatedContext('admin_uid', { email: ADMIN_EMAIL, email_verified: true }).firestore(DATABASE_ID);

  const tktRef1 = user1Db.collection('support_tickets').doc('tkt_user1_1');
  await assertSucceeds(tktRef1.set(validTicketPayload('user_1')));
  await assertSucceeds(user1Db.collection('support_tickets').where('userId', '==', 'user_1').get());

  // Cross-user isolation & invalid user-set statuses fail
  await assertFails(user2Db.collection('support_tickets').doc('tkt_user1_1').get());
  await assertFails(user2Db.collection('support_tickets').doc('tkt_fake').set(validTicketPayload('user_1')));
  await assertFails(user1Db.collection('support_tickets').doc('tkt_resolved').set(validTicketPayload('user_1', { status: 'RESOLVED' })));
  await assertFails(user1Db.collection('support_tickets').doc('tkt_inprog').set(validTicketPayload('user_1', { status: 'IN_PROGRESS' })));
  await assertFails(user1Db.collection('support_tickets').doc('tkt_conf').set(validTicketPayload('user_1', { status: 'CONFIRMED' })));
  await assertFails(tktRef1.update({ adminReply: 'self reply', status: 'REPLIED', updatedAt: nowDate() }));

  // Oversized screenshot base64 (> 80000 chars) fails
  await assertFails(user1Db.collection('support_tickets').doc('tkt_huge').set(validTicketPayload('user_1', { attachmentBase64: 'A'.repeat(80001) })));

  // Admin can list tickets and transition through IN_PROGRESS -> REPLIED -> CONFIRMED / STOPPED / CANCELLED
  await assertSucceeds(adminDb.collection('support_tickets').get());
  const adminTktRef = adminDb.collection('support_tickets').doc('tkt_user1_1');
  await assertSucceeds(adminTktRef.update({
    adminReply: 'Reviewing your screenshot and checking pack details now.',
    status: 'IN_PROGRESS',
    updatedAt: nowDate(),
  }));
  await assertSucceeds(adminTktRef.update({
    adminReply: 'Added cricket meme pack with stadium crowd audio!',
    status: 'REPLIED',
    updatedAt: nowDate(),
  }));
  await assertSucceeds(adminTktRef.update({
    adminReply: 'Confirmed fixed and live.',
    status: 'CONFIRMED',
    updatedAt: nowDate(),
  }));
  await assertSucceeds(adminTktRef.update({
    adminReply: 'Paused pending follow-up.',
    status: 'STOPPED',
    updatedAt: nowDate(),
  }));
  await assertSucceeds(adminTktRef.update({
    adminReply: 'Cancelled duplicate ticket.',
    status: 'CANCELLED',
    updatedAt: nowDate(),
  }));

  // Admin CANNOT mutate user-authored fields (userEmail, attachmentBase64, subject, message)
  await assertFails(adminTktRef.update({
    userEmail: 'tampered@example.com',
    status: 'REPLIED',
    updatedAt: nowDate(),
  }));
  await assertFails(adminTktRef.update({
    attachmentBase64: 'tampered',
    status: 'REPLIED',
    updatedAt: nowDate(),
  }));
  await assertFails(adminTktRef.update({
    subject: 'Tampered subject',
    status: 'REPLIED',
    updatedAt: nowDate(),
  }));
});

test('7. Admin allowlist collection is read-only for self and strictly denies writes', async () => {
  const userDb = testEnv.authenticatedContext('user_1', { email: 'u1@example.com', email_verified: true }).firestore(DATABASE_ID);
  await assertSucceeds(userDb.collection('admins').doc('user_1').get());
  await assertFails(userDb.collection('admins').doc('user_1').set({ role: 'admin', createdAt: nowDate() }));
  await assertFails(userDb.collection('admins').doc('other_uid').get());
});

test('8. Favorites collection enforces per-user isolation, filtered queries, and strict schema validation', async () => {
  const user1Db = testEnv.authenticatedContext('user_1', { email: 'u1@example.com', email_verified: true }).firestore(DATABASE_ID);
  const user2Db = testEnv.authenticatedContext('user_2', { email: 'u2@example.com', email_verified: true }).firestore(DATABASE_ID);

  const favRef1 = user1Db.collection('favorites').doc('user_1_stk_moye_1');
  await assertSucceeds(favRef1.set(validFavoritePayload('user_1')));
  await assertSucceeds(favRef1.get());
  await assertSucceeds(user1Db.collection('favorites').where('userId', '==', 'user_1').get());

  // Unfiltered list query must fail
  await assertFails(user1Db.collection('favorites').get());

  // Cross-user access, impersonation, and deletion must fail
  await assertFails(user2Db.collection('favorites').doc('user_1_stk_moye_1').get());
  await assertFails(user2Db.collection('favorites').doc('user_1_stk_moye_1').delete());
  await assertFails(user2Db.collection('favorites').doc('user_2_spoof').set(validFavoritePayload('user_1')));

  // Updates, ghost fields, and future timestamps must fail
  await assertFails(favRef1.update({ category: 'Animated' }));
  await assertFails(user1Db.collection('favorites').doc('user_1_ghost').set(validFavoritePayload('user_1', { extraField: true })));
  await assertFails(user1Db.collection('favorites').doc('user_1_future').set(validFavoritePayload('user_1', { createdAt: new Date(Date.now() + 60_000) })));

  // Owner can delete (unfavorite) their own favorite
  await assertSucceeds(favRef1.delete());
});

test('9. Trending memes collection supports authenticated worker sync while blocking spoofing, unsafe URLs, and cross-user tampering', async () => {
  const user1Db = testEnv.authenticatedContext('user_1', { email: 'u1@example.com', email_verified: true }).firestore(DATABASE_ID);
  const user2Db = testEnv.authenticatedContext('user_2', { email: 'u2@example.com', email_verified: true }).firestore(DATABASE_ID);
  const adminDb = testEnv.authenticatedContext('admin_uid', { email: ADMIN_EMAIL, email_verified: true }).firestore(DATABASE_ID);

  const memeRef1 = user1Db.collection('trending_memes').doc('meme_reddit_101');
  await assertSucceeds(memeRef1.set(validTrendingMemePayload('user_1')));
  await assertSucceeds(user2Db.collection('trending_memes').get());
  await assertSucceeds(user2Db.collection('trending_memes').doc('meme_reddit_101').get());

  // Syncing worker owner can refresh heatScore & updatedAt
  await assertSucceeds(memeRef1.update({ heatScore: 99, updatedAt: nowDate() }));

  // Another non-admin user cannot tamper with or delete user_1's synced meme
  await assertFails(user2Db.collection('trending_memes').doc('meme_reddit_101').update({ heatScore: 10, updatedAt: nowDate() }));
  await assertFails(user2Db.collection('trending_memes').doc('meme_reddit_101').delete());

  // Spoofed syncedByUid, non-HTTPS URL, future timestamp, ghost field, and immutable createdAt mutation fail
  await assertFails(user2Db.collection('trending_memes').doc('meme_spoof').set(validTrendingMemePayload('user_1')));
  await assertFails(user1Db.collection('trending_memes').doc('meme_http').set(validTrendingMemePayload('user_1', { imageUrl: 'http://example.com/meme.jpg' })));
  await assertFails(user1Db.collection('trending_memes').doc('meme_future').set(validTrendingMemePayload('user_1', { createdAt: new Date(Date.now() + 60_000) })));
  await assertFails(user1Db.collection('trending_memes').doc('meme_ghost').set(validTrendingMemePayload('user_1', { id: 'meme_ghost' })));
  await assertFails(memeRef1.update({ createdAt: new Date(1000), updatedAt: nowDate() }));

  // Admin can moderate/update and delete any trending meme
  await assertSucceeds(adminDb.collection('trending_memes').doc('meme_reddit_101').update({ heatScore: 100, updatedAt: nowDate() }));
  await assertSucceeds(adminDb.collection('trending_memes').doc('meme_reddit_101').delete());
});

test('10. User interest profiles enforce strict owner-only access, deny collection listing, and validate schema', async () => {
  const user1Db = testEnv.authenticatedContext('user_1', { email: 'u1@example.com', email_verified: true }).firestore(DATABASE_ID);
  const user2Db = testEnv.authenticatedContext('user_2', { email: 'u2@example.com', email_verified: true }).firestore(DATABASE_ID);

  const profileRef1 = user1Db.collection('user_interests').doc('user_1');
  await assertSucceeds(profileRef1.set(validUserInterestPayload('user_1')));
  await assertSucceeds(profileRef1.get());
  await assertSucceeds(profileRef1.update({
    selectedTopics: ['DESI_MEMES', 'ANIMATED_POP'],
    topicWeightsJson: '{"DESI_MEMES":22}',
    updatedAt: nowDate(),
  }));

  // Collection listing and cross-user reads/writes must fail
  await assertFails(user1Db.collection('user_interests').get());
  await assertFails(user2Db.collection('user_interests').doc('user_1').get());
  await assertFails(user2Db.collection('user_interests').doc('user_1').set(validUserInterestPayload('user_1')));
  await assertFails(user2Db.collection('user_interests').doc('user_2').set(validUserInterestPayload('user_1')));

  // Ghost fields, oversized topics list, and future timestamps must fail
  await assertFails(profileRef1.set(validUserInterestPayload('user_1', { extra: 'nope' })));
  await assertFails(profileRef1.set(validUserInterestPayload('user_1', {
    selectedTopics: ['1', '2', '3', '4', '5', '6', '7', '8', '9', '10', '11'],
  })));
  await assertFails(profileRef1.set(validUserInterestPayload('user_1', {
    updatedAt: new Date(Date.now() + 60_000),
  })));

  await assertSucceeds(profileRef1.delete());
});

test('11. Sticker folders enforce strict owner-only CRUD, filtered queries, and schema validation', async () => {
  const user1Db = testEnv.authenticatedContext('user_1', { email: 'u1@example.com', email_verified: true }).firestore(DATABASE_ID);
  const user2Db = testEnv.authenticatedContext('user_2', { email: 'u2@example.com', email_verified: true }).firestore(DATABASE_ID);

  const folderRef1 = user1Db.collection('sticker_folders').doc('fld_squad_1');
  await assertSucceeds(folderRef1.set(validStickerFolderPayload('user_1')));
  await assertSucceeds(folderRef1.get());
  await assertSucceeds(user1Db.collection('sticker_folders').where('userId', '==', 'user_1').get());

  // Owner can rename, recolor, and update packIds while preserving createdAt
  await assertSucceeds(folderRef1.update({
    name: 'VIP Desi Packs',
    colorHex: '#00E5FF',
    packIds: ['pack_real_desi_memes'],
    updatedAt: nowDate(),
  }));

  // Unfiltered list query must fail
  await assertFails(user1Db.collection('sticker_folders').get());

  // Cross-user access, update, impersonation, and delete must fail
  await assertFails(user2Db.collection('sticker_folders').doc('fld_squad_1').get());
  await assertFails(user2Db.collection('sticker_folders').doc('fld_squad_1').update({ name: 'Hacked', updatedAt: nowDate() }));
  await assertFails(user2Db.collection('sticker_folders').doc('fld_squad_1').delete());
  await assertFails(user2Db.collection('sticker_folders').doc('fld_spoof').set(validStickerFolderPayload('user_1')));

  // Ghost fields, invalid color hex, oversized packIds (>50), and immutable createdAt mutation must fail
  await assertFails(user1Db.collection('sticker_folders').doc('fld_ghost').set(validStickerFolderPayload('user_1', { id: 'fld_ghost' })));
  await assertFails(user1Db.collection('sticker_folders').doc('fld_badcolor').set(validStickerFolderPayload('user_1', { colorHex: 'red' })));
  const tooManyPacks = Array.from({ length: 51 }, (_, i) => `pack_${i}`);
  await assertFails(user1Db.collection('sticker_folders').doc('fld_big').set(validStickerFolderPayload('user_1', { packIds: tooManyPacks })));
  await assertFails(folderRef1.update({ createdAt: new Date(1000), updatedAt: nowDate() }));

  // Owner can delete their own folder
  await assertSucceeds(folderRef1.delete());
});

test('12. Users collection enforces owner-only CRUD, admin listing, immutable createdAt, and blocks cross-user access', async () => {
  const user1Db = testEnv.authenticatedContext('user_1', { email: 'u1@example.com', email_verified: true }).firestore(DATABASE_ID);
  const user2Db = testEnv.authenticatedContext('user_2', { email: 'u2@example.com', email_verified: true }).firestore(DATABASE_ID);
  const adminDb = testEnv.authenticatedContext('admin_uid', { email: ADMIN_EMAIL, email_verified: true }).firestore(DATABASE_ID);

  const u1Ref = user1Db.collection('users').doc('user_1');
  await assertSucceeds(u1Ref.set(validUserProfilePayload('user_1')));
  await assertSucceeds(u1Ref.get());
  await assertSucceeds(u1Ref.update({
    whatsappExportsCount: 5,
    customStickersCount: 9,
    lastLoginAt: nowDate(),
  }));

  // Regular user cannot list all users or read/write another user's profile
  await assertFails(user1Db.collection('users').get());
  await assertFails(user2Db.collection('users').doc('user_1').get());
  await assertFails(user2Db.collection('users').doc('user_1').update({ whatsappExportsCount: 99, lastLoginAt: nowDate() }));
  await assertFails(user2Db.collection('users').doc('user_2').set(validUserProfilePayload('user_1')));

  // Immutable createdAt, ghost fields, and unsafe photoUrl fail
  await assertFails(u1Ref.update({ createdAt: new Date(1000), lastLoginAt: nowDate() }));
  await assertFails(user2Db.collection('users').doc('user_2').set(validUserProfilePayload('user_2', { photoUrl: 'http://insecure.example/a.png' })));
  await assertFails(user2Db.collection('users').doc('user_2').set(validUserProfilePayload('user_2', { isAdmin: true })));

  // Verified bootstrap admin can list & inspect registered user profiles
  await assertSucceeds(adminDb.collection('users').get());
  await assertSucceeds(adminDb.collection('users').doc('user_1').get());

  // Owner can delete their own profile
  await assertSucceeds(u1Ref.delete());
});

test('13. Daily drops collection delivers published OTA packs to all signed-in users while enforcing ownership & schema bounds', async () => {
  const user1Db = testEnv.authenticatedContext('user_1', { email: 'u1@example.com', email_verified: true }).firestore(DATABASE_ID);
  const user2Db = testEnv.authenticatedContext('user_2', { email: 'u2@example.com', email_verified: true }).firestore(DATABASE_ID);
  const adminDb = testEnv.authenticatedContext('admin_uid', { email: ADMIN_EMAIL, email_verified: true }).firestore(DATABASE_ID);

  const dropRef = user1Db.collection('daily_drops').doc('drop_2026_11_28_daily');
  await assertSucceeds(dropRef.set(validDailyDropPayload('user_1')));
  await assertSucceeds(user2Db.collection('daily_drops').doc('drop_2026_11_28_daily').get());
  await assertSucceeds(user2Db.collection('daily_drops').where('published', '==', true).get());

  // Owner can update their own drop; another non-admin user cannot tamper or delete
  await assertSucceeds(dropRef.update({ heatScore: 99, updatedAt: nowDate() }));
  await assertFails(user2Db.collection('daily_drops').doc('drop_2026_11_28_daily').update({ heatScore: 1, updatedAt: nowDate() }));
  await assertFails(user2Db.collection('daily_drops').doc('drop_2026_11_28_daily').delete());
  await assertFails(user2Db.collection('daily_drops').doc('drop_spoof').set(validDailyDropPayload('user_1')));
  await assertFails(user1Db.collection('daily_drops').doc('drop_ghost').set(validDailyDropPayload('user_1', { id: 'drop_ghost' })));
  await assertFails(dropRef.update({ createdAt: new Date(1000), updatedAt: nowDate() }));

  // Admin can list all drops (including unpublished), moderate, and delete
  await assertSucceeds(adminDb.collection('daily_drops').get());
  await assertSucceeds(adminDb.collection('daily_drops').doc('drop_2026_11_28_daily').update({ published: false, updatedAt: nowDate() }));
  await assertFails(user2Db.collection('daily_drops').doc('drop_2026_11_28_daily').get());
  await assertSucceeds(adminDb.collection('daily_drops').doc('drop_2026_11_28_daily').delete());
});

test('14. App release config allows signed-in users to check updates while restricting writes to verified admins', async () => {
  const userDb = testEnv.authenticatedContext('user_1', { email: 'u1@example.com', email_verified: true }).firestore(DATABASE_ID);
  const adminDb = testEnv.authenticatedContext('admin_uid', { email: ADMIN_EMAIL, email_verified: true }).firestore(DATABASE_ID);

  const releaseRef = adminDb.collection('app_config').doc('release');
  await assertSucceeds(releaseRef.set(validAppReleaseConfigPayload()));
  await assertSucceeds(userDb.collection('app_config').doc('release').get());

  // Regular users cannot list or modify app release config
  await assertFails(userDb.collection('app_config').get());
  await assertFails(userDb.collection('app_config').doc('release').set(validAppReleaseConfigPayload({ latestVersionCode: 99 })));
  await assertFails(userDb.collection('app_config').doc('release').update({ latestVersionCode: 99, updatedAt: nowDate() }));

  // Non-HTTPS download URL or ghost fields fail even for admin
  await assertFails(adminDb.collection('app_config').doc('release').set(validAppReleaseConfigPayload({ downloadUrl: 'http://evil.example/app.apk' })));
  await assertFails(adminDb.collection('app_config').doc('release').set(validAppReleaseConfigPayload({ extraField: 1 })));
});

test('15. Admin user_recovery_vault enforces admin-only access, hashed recovery schema, immutable email/createdAt, and blocks plaintext password fields', async () => {
  const userDb = testEnv.authenticatedContext('user_1', { email: 'u1@example.com', email_verified: true }).firestore(DATABASE_ID);
  const adminDb = testEnv.authenticatedContext('admin_uid', { email: ADMIN_EMAIL, email_verified: true }).firestore(DATABASE_ID);

  const vaultRef = adminDb.collection('user_recovery_vault').doc('usr_member01');
  await assertSucceeds(vaultRef.set(validRecoveryVaultPayload()));
  await assertSucceeds(vaultRef.get());
  await assertSucceeds(adminDb.collection('user_recovery_vault').get());

  // Regular signed-in users are strictly denied get, list, create, update, delete
  await assertFails(userDb.collection('user_recovery_vault').doc('usr_member01').get());
  await assertFails(userDb.collection('user_recovery_vault').get());
  await assertFails(userDb.collection('user_recovery_vault').doc('usr_hack').set(validRecoveryVaultPayload()));
  await assertFails(userDb.collection('user_recovery_vault').doc('usr_member01').update({ username: 'Hacked', updatedAt: nowDate() }));
  await assertFails(userDb.collection('user_recovery_vault').doc('usr_member01').delete());

  // Admin can update username and issue hashed recovery token (SHA-256 hash + expiry) and revoke it
  await assertSucceeds(vaultRef.update({
    username: 'SigmaMemberPro',
    recoveryTokenHash: 'a3b4c5d6e7f8091234567890abcdef1234567890abcdef1234567890abcdef12',
    recoveryTokenExpiresAt: Date.now() + 86_400_000,
    resetCount: 1,
    recoveryStatus: 'RESET_PENDING',
    updatedAt: nowDate(),
  }));
  await assertSucceeds(vaultRef.update({
    recoveryTokenHash: '',
    recoveryTokenExpiresAt: 0,
    recoveryStatus: 'REVOKED',
    updatedAt: nowDate(),
  }));

  // Plaintext password / ghost fields, immutable email mutation, and invalid status MUST fail even for admin
  await assertFails(adminDb.collection('user_recovery_vault').doc('usr_plain').set(validRecoveryVaultPayload({ password: 'secret123' })));
  await assertFails(vaultRef.update({ email: 'changed@example.com', updatedAt: nowDate() }));
  await assertFails(vaultRef.update({ createdAt: new Date(1000), updatedAt: nowDate() }));
  await assertFails(vaultRef.update({ recoveryStatus: 'UNKNOWN_STATUS', updatedAt: nowDate() }));

  await assertSucceeds(vaultRef.delete());
});




