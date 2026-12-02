# Firebase rules test

Runs `../firestore.rules`, `../storage.rules` and `../database.rules.json` in the Firebase emulators
(needs Node 18+ and Java 11+):

    cd docs/rules-test && npm install && npm test

Run it before publishing any of the three. It ends with `ALL <n> PASSED`, `STORAGE <n> PASSED` and
`DATABASE <n> PASSED`. Publish each from the Firebase console: Firestore → Rules, Storage → Rules,
Realtime Database → Rules.
