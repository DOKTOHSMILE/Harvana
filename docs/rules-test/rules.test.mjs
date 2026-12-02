import { initializeTestEnvironment, assertSucceeds, assertFails } from '@firebase/rules-unit-testing';
import { readFileSync } from 'node:fs';
import { doc, getDoc, setDoc, addDoc, collection, getDocs, collectionGroup, query, where } from 'firebase/firestore';

const env = await initializeTestEnvironment({ projectId: 'harvana-rules', firestore: { rules: readFileSync('../firestore.rules', 'utf8'), host: '127.0.0.1', port: 8085 } });
await env.withSecurityRulesDisabled(async c => {
  const db = c.firestore();
  await setDoc(doc(db, 'MODERATORS/mod1'), { active: true, name: 'Mod' });
  await setDoc(doc(db, 'MODERATORS_PRIVATE/mod1'), { email: 'm@x' });
  await setDoc(doc(db, 'GROUPS/priv'), { groupName: 'P', creatorId: 'owner', groupType: 'X', visibility: 'Private' });
  await setDoc(doc(db, 'GROUPS/pub'), { groupName: 'Q', creatorId: 'owner', groupType: 'X', visibility: 'Public' });
  await setDoc(doc(db, 'GROUPS/priv/members/alice'), { memberUid: 'alice', status: 'ACTIVE', role: 'MEMBER' });
  await setDoc(doc(db, 'GROUPS/pub/members/alice'), { memberUid: 'alice', status: 'ACTIVE', role: 'MEMBER' });
  await setDoc(doc(db, 'GROUPS/priv/joinRequests/bob'), { requesterUid: 'bob', status: 'PENDING' });
  await setDoc(doc(db, 'P2P_PAYMENT_DETAILS/L1'), { listingId: 'L1', sellerUid: 'seller', paymentMethods: [], accountName: 'A', createdAtMs: 1 });
  await setDoc(doc(db, 'MEMBER_REPORTS/r1'), { reporterUid: 'alice', status: 'PENDING' });
});
const as = uid => (uid ? env.authenticatedContext(uid) : env.unauthenticatedContext()).firestore();
const crash = extra => ({ app: 'wallet', kind: 'CRASH', severity: 'CRITICAL', status: 'OPEN', fixed: false, timestamp: 1, message: 'm', stack: 's', ...extra });
let n = 0;
const ok = async (name, p) => { await assertSucceeds(p); n++; console.log('ok   ', name); };
const no = async (name, p) => { await assertFails(p); n++; console.log('deny ', name); };

// F-04 CRASH_LOGS
await no('crash log without sign-in', addDoc(collection(as(null), 'CRASH_LOGS'), crash()));
await ok('crash log signed in', addDoc(collection(as('alice'), 'CRASH_LOGS'), crash()));
await ok('startup check severity OK with lists', addDoc(collection(as('alice'), 'CRASH_LOGS'), crash({ kind: 'STARTUP_CHECK', severity: 'OK', passed: ['a'], warnings: [], failed: [] })));
await no('crash log with an unknown field', addDoc(collection(as('alice'), 'CRASH_LOGS'), crash({ junk: 'x' })));
await no('crash log stack over 8000', addDoc(collection(as('alice'), 'CRASH_LOGS'), crash({ stack: 'x'.repeat(8001) })));
await no('crash log with another uid', addDoc(collection(as('alice'), 'CRASH_LOGS'), crash({ uid: 'bob' })));
await no('crash log read by a user', getDoc(doc(as('alice'), 'CRASH_LOGS/x')));
// F-05 members / joinRequests
await no('stranger lists a private group\'s members', getDocs(collection(as('eve'), 'GROUPS/priv/members')));
await ok('stranger lists a public group\'s members', getDocs(collection(as('eve'), 'GROUPS/pub/members')));
await ok('member lists own private group', getDocs(collection(as('alice'), 'GROUPS/priv/members')));
await ok('creator lists members', getDocs(collection(as('owner'), 'GROUPS/priv/members')));
await no('stranger reads join requests', getDocs(collection(as('eve'), 'GROUPS/priv/joinRequests')));
await ok('requester reads own join request', getDoc(doc(as('bob'), 'GROUPS/priv/joinRequests/bob')));
await ok('member reads join requests (votes)', getDocs(collection(as('alice'), 'GROUPS/priv/joinRequests')));
await ok('my memberships (collection group)', getDocs(query(collectionGroup(as('alice'), 'members'), where('memberUid', '==', 'alice'))));
await no('someone else\'s memberships (collection group)', getDocs(query(collectionGroup(as('eve'), 'members'), where('memberUid', '==', 'alice'))));
await ok('my join requests (collection group)', getDocs(query(collectionGroup(as('bob'), 'joinRequests'), where('requesterUid', '==', 'bob'))));
// F-01 authorizedBuyers
await no('buyer self-authorizes', setDoc(doc(as('eve'), 'P2P_PAYMENT_DETAILS/L1/authorizedBuyers/eve'), { orderId: 'o', claimedAtMs: 1 }));
await no('stranger reads payment details', getDoc(doc(as('eve'), 'P2P_PAYMENT_DETAILS/L1')));
await ok('seller reads payment details', getDoc(doc(as('seller'), 'P2P_PAYMENT_DETAILS/L1')));
// F-02 reports
await ok('reporter reads own report', getDoc(doc(as('alice'), 'MEMBER_REPORTS/r1')));
await no('stranger reads a report', getDoc(doc(as('eve'), 'MEMBER_REPORTS/r1')));
await ok('moderator reads a report', getDoc(doc(as('mod1'), 'MEMBER_REPORTS/r1')));
// F-03 moderator emails
await no('user reads a moderator email', getDoc(doc(as('eve'), 'MODERATORS_PRIVATE/mod1')));
await ok('moderator reads own email', getDoc(doc(as('mod1'), 'MODERATORS_PRIVATE/mod1')));
await no('client writes MODERATORS_PRIVATE', setDoc(doc(as('mod1'), 'MODERATORS_PRIVATE/mod1'), { email: 'y' }));

await env.cleanup();
console.log(`ALL ${n} PASSED`);
