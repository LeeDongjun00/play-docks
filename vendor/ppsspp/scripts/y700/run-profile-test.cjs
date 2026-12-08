const fs = require('node:fs');
(async () => {
  const { instance } = await WebAssembly.instantiate(fs.readFileSync(process.argv[2]));
  const line = instance.exports.RunY700ProfileTests();
  if (line !== 0) throw new Error(`Y700 profile regression at profile_test.cpp:${line}`);
  console.log('PASS: fresh defaults, saved choices, partial INI, idempotence');
})().catch(error => { console.error(error); process.exitCode = 1; });
