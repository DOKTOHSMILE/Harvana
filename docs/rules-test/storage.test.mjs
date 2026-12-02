import { initializeTestEnvironment, assertSucceeds, assertFails } from '@firebase/rules-unit-testing';
import { readFileSync } from 'node:fs';
import { doc, setDoc } from 'firebase/firestore';
import { ref, uploadBytes, getMetadata, listAll } from 'firebase/storage';

const env = await initializeTestEnvironment({
  projectId: 'harvana-rules',
  storage: { rules: readFileSync('storage.rules', 'utf8'), host: '127.0.0.1', port: 9199 },
  firestore: { rules: readFileSync('firestore.rules', 'utf8'), host: '127.0.0.1', port: 8085 },
});
await env.withSecurityRulesDisabled(async c => {
  await setDoc(doc(c.firestore(), 'GROUPS/g1'), { groupName: 'G', creatorId: 'owner', groupType: 'X' });
  await uploadBytes(ref(c.storage(), 'p2p_proofs/o1/a.jpg'), new Uint8Array([1, 2, 3]), { contentType: 'image/jpeg' });
});
const st = uid => (uid ? env.authenticatedContext(uid) : env.unauthenticatedContext()).storage();
const jpg = (n = 10) => new Uint8Array(n);
const img = { contentType: 'image/jpeg' };
let n = 0;
const ok = async (name, p) => { await assertSucceeds(p); n++; console.log('ok   ', name); };
const no = async (name, p) => { await assertFails(p); n++; console.log('deny ', name); };

await ok('own profile icon', uploadBytes(ref(st('alice'), 'profile_icons/alice/current.jpg'), jpg(), img));
await no('someone else\'s profile icon', uploadBytes(ref(st('eve'), 'profile_icons/alice/current.jpg'), jpg(), img));
await no('profile icon that is not a picture', uploadBytes(ref(st('alice'), 'profile_icons/alice/x.jpg'), jpg(), { contentType: 'text/html' }));
await no('profile icon over 5 MB', uploadBytes(ref(st('alice'), 'profile_icons/alice/big.jpg'), jpg(5 * 1024 * 1024 + 1), img));
await no('upload without sign-in', uploadBytes(ref(st(null), 'learn_hub/x/a.jpg'), jpg(), img));
await ok('creator sets the group picture', uploadBytes(ref(st('owner'), 'group_photos/g1/current.jpg'), jpg(), img));
await no('a member sets the group picture', uploadBytes(ref(st('alice'), 'group_photos/g1/current.jpg'), jpg(), img));
await ok('trade proof picture', uploadBytes(ref(st('alice'), 'p2p_proofs/o2/1.jpg'), jpg(), img));
await no('trade proof replaced', uploadBytes(ref(st('eve'), 'p2p_proofs/o1/a.jpg'), jpg(), img));
await ok('trade chat PDF', uploadBytes(ref(st('alice'), 'p2p_chat/o2/1.pdf'), jpg(), { contentType: 'application/pdf' }));
await no('trade chat HTML', uploadBytes(ref(st('alice'), 'p2p_chat/o2/1.html'), jpg(), { contentType: 'text/html' }));
await ok('signed-in user fetches a trade proof', getMetadata(ref(st('bob'), 'p2p_proofs/o1/a.jpg')));
await no('nobody lists trade proofs', listAll(ref(st('bob'), 'p2p_proofs/o1')));
await no('unknown folder', uploadBytes(ref(st('alice'), 'anything/else.jpg'), jpg(), img));

await env.cleanup();
console.log(`STORAGE ${n} PASSED`);
