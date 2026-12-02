import { initializeTestEnvironment, assertSucceeds, assertFails } from '@firebase/rules-unit-testing';
import { readFileSync } from 'node:fs';
import { ref, set, get } from 'firebase/database';

const env = await initializeTestEnvironment({
  projectId: 'harvana-rules',
  database: { rules: readFileSync('database.rules.json', 'utf8'), host: '127.0.0.1', port: 9000 },
});
const db = uid => (uid ? env.authenticatedContext(uid) : env.unauthenticatedContext()).database();
let n = 0;
const ok = async (name, p) => { await assertSucceeds(p); n++; console.log('ok   ', name); };
const no = async (name, p) => { await assertFails(p); n++; console.log('deny ', name); };

await ok('own userdb write', set(ref(db('alice'), 'userdb/alice/walletAddress'), 'HV0x' + '1'.repeat(40)));
await ok('own userdb read', get(ref(db('alice'), 'userdb/alice')));
await no('someone else\'s userdb read', get(ref(db('eve'), 'userdb/alice')));
await no('someone else\'s userdb write', set(ref(db('eve'), 'userdb/alice/walletAddress'), 'x'));
await no('read without sign-in', get(ref(db(null), 'userdb/alice')));
await no('anything outside userdb', set(ref(db('alice'), 'other/x'), 1));
await no('read the whole database', get(ref(db('alice'), '/')));

await env.cleanup();
console.log(`DATABASE ${n} PASSED`);
