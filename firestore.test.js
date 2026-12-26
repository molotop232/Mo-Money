const { test, before, after, beforeEach } = require('node:test');
const fs = require('node:fs');
const {
  initializeTestEnvironment,
  assertSucceeds,
  assertFails
} = require('@firebase/rules-unit-testing');

const PROJECT_ID = 'gen-lang-client-0067364816';
const DB_ID = 'ai-studio-android-momoney-91bb90be-1d2c-491b-9dd7-2d00b20324cf';
const [HOST, PORT_STR] = (process.env.FIRESTORE_EMULATOR_HOST || '127.0.0.1:8085').split(':');
const PORT = Number(PORT_STR || 8085);

let testEnv;

const pastTime = () => new Date(Date.now() - 1500);
const futureTime = () => new Date(Date.now() + 3600 * 1000);

function validConfig(userId) {
  const ts = pastTime();
  return {
    userId,
    currency: 'PEN',
    exchangeRate: 3.49,
    displayName: 'Alex Rivera',
    email: 'alex@example.com',
    everyday: 2843.0,
    savings: 14390.0,
    invested: 26179.5,
    sankeyAhorro: 1100.0,
    sankeyInvested: 600.0,
    budgetLimits: { hogar: 1800, comida: 900, compras: 500, ocio: 400, transporte: 240, suscripciones: 100 },
    worthData: [40.2, 40.5, 43.4],
    whatIfFlightsMarch: false,
    whatIfTenLessDay: false,
    whatIfStopGym: false,
    whatIfNoStudioWork: false,
    debitFrozen: false,
    schemaVersion: 2,
    createdAt: ts,
    updatedAt: ts
  };
}

function validTx(userId) {
  const ts = pastTime();
  return {
    userId,
    txIdNum: 101,
    name: 'Café Lumen',
    cat: 'comida',
    dateISO: '2026-12-24',
    time: '08:52',
    amount: -24.5,
    account: 'Débito •• 4821',
    createdAt: ts,
    updatedAt: ts
  };
}

function validGoal(userId) {
  const ts = pastTime();
  return {
    userId,
    name: 'Viaje a Japón',
    current: 4190,
    target: 5500,
    icon: 'plane',
    colorHex: 0xFF2563EB,
    note: 'Abril 2027',
    customGoal: false,
    createdAt: ts,
    updatedAt: ts
  };
}

function validLoan(userId) {
  const ts = pastTime();
  return {
    userId,
    type: 'lent',
    person: 'Carlos Mendoza',
    amount: 350,
    paid: 100,
    dueDate: '2027-01-15',
    note: 'Reparación de auto',
    settled: false,
    createdAt: ts,
    updatedAt: ts
  };
}

function validCard(userId) {
  const ts = pastTime();
  return {
    userId,
    alias: 'Mo Platinum',
    bank: 'Mo Bank',
    network: 'Visa',
    last4: '9042',
    expiry: '11/28',
    limit: 6000,
    balance: 1420.5,
    cutoffDay: 18,
    dueDay: 5,
    frozen: false,
    paletteKey: 'indigo',
    createdAt: ts,
    updatedAt: ts
  };
}

before(async () => {
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      host: HOST,
      port: PORT,
      rules: fs.readFileSync('firestore.rules', 'utf8')
    }
  });
});

after(async () => {
  await testEnv?.cleanup();
});

beforeEach(async () => {
  await testEnv.clearFirestore();
});

test('owner can create, read, update, and delete UserConfig', async () => {
  const db = testEnv.authenticatedContext('alice').firestore(DB_ID);
  const ref = db.doc('users/alice');
  await assertSucceeds(ref.set(validConfig('alice')));
  await assertSucceeds(ref.get());
  await assertSucceeds(ref.update({ exchangeRate: 3.72, currency: 'USD', updatedAt: pastTime() }));
  await assertSucceeds(ref.delete());
});

test('unauthenticated and cross-user access is denied', async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore(DB_ID);
    await adminDb.doc('users/alice').set(validConfig('alice'));
    await adminDb.doc('users/alice/transactions/tx-101').set(validTx('alice'));
  });

  const unauthDb = testEnv.unauthenticatedContext().firestore(DB_ID);
  await assertFails(unauthDb.doc('users/alice').get());
  await assertFails(unauthDb.collection('users/alice/transactions').get());
  await assertFails(unauthDb.doc('users/alice/transactions/tx-102').set(validTx('alice')));

  const bobDb = testEnv.authenticatedContext('bob').firestore(DB_ID);
  await assertFails(bobDb.doc('users/alice').get());
  await assertFails(bobDb.doc('users/alice').update({ exchangeRate: 3.9, updatedAt: pastTime() }));
  await assertFails(bobDb.collection('users/alice/transactions').get());
  await assertFails(bobDb.doc('users/alice/transactions/tx-102').set(validTx('alice')));
});

test('owner can list and mutate all subcollections (transactions, goals, loans, creditCards)', async () => {
  const db = testEnv.authenticatedContext('alice').firestore(DB_ID);
  await assertSucceeds(db.doc('users/alice/transactions/tx-101').set(validTx('alice')));
  await assertSucceeds(db.collection('users/alice/transactions').get());
  await assertSucceeds(db.doc('users/alice/transactions/tx-101').update({ name: 'Café Editado', updatedAt: pastTime() }));

  await assertSucceeds(db.doc('users/alice/goals/japan').set(validGoal('alice')));
  await assertSucceeds(db.collection('users/alice/goals').get());

  await assertSucceeds(db.doc('users/alice/loans/ln-1').set(validLoan('alice')));
  await assertSucceeds(db.collection('users/alice/loans').get());

  await assertSucceeds(db.doc('users/alice/creditCards/cc-1').set(validCard('alice')));
  await assertSucceeds(db.collection('users/alice/creditCards').get());
});

test('rejects invalid payloads, extra fields, future timestamps, and immutable field tampering', async () => {
  const db = testEnv.authenticatedContext('alice').firestore(DB_ID);
  await assertFails(db.doc('users/alice').set({ ...validConfig('alice'), admin: true }));
  await assertFails(db.doc('users/alice/transactions/tx-fut').set({ ...validTx('alice'), createdAt: futureTime() }));
  await assertFails(db.doc('users/alice').set({ ...validConfig('alice'), currency: 'EUR' }));
  await assertFails(db.doc('users/alice').set({ ...validConfig('alice'), schemaVersion: 0 }));
  await assertFails(db.doc('users/alice/creditCards/cc-bad').set({ ...validCard('alice'), cvv: '418' }));
  await assertSucceeds(db.doc('users/alice/transactions/tx-1').set(validTx('alice')));
  await assertFails(db.doc('users/alice/transactions/tx-1').update({ createdAt: new Date(0), updatedAt: pastTime() }));
  await assertFails(db.doc('public_notes/n1').set({ text: 'nope' }));
});

test('owner can sync valid userProfile and invalid userProfile payloads are rejected', async () => {
  const db = testEnv.authenticatedContext('alice').firestore(DB_ID);
  const ref = db.doc('users/alice');
  await assertSucceeds(ref.set({
    ...validConfig('alice'),
    schemaVersion: 4,
    userProfile: {
      nickname: 'Alex',
      avatarIcon: 'rocket',
      showCents: true,
      alertLoansDue: true,
      alertSubscriptionsDue: true,
      alertBudgetNearLimit: true,
      alertCreditCardsDue: true,
      budgetAlertThresholdPct: 85,
      discreetMode: false,
      biometricLockEnabled: true
    }
  }));
  await assertSucceeds(ref.update({
    'userProfile.alertCreditCardsDue': false,
    'userProfile.discreetMode': true,
    updatedAt: pastTime()
  }));
  await assertFails(ref.update({
    userProfile: { budgetAlertThresholdPct: 10 },
    updatedAt: pastTime()
  }));
  await assertFails(ref.update({
    userProfile: { nickname: 'Alex', discreetMode: 'yes' },
    updatedAt: pastTime()
  }));
  await assertFails(ref.update({
    userProfile: { nickname: 'Alex', adminOverride: true },
    updatedAt: pastTime()
  }));
});
