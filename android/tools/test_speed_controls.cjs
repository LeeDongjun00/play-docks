// Compile the actual JNI speed setter with a recording performance-hint adapter.
const fs = require('node:fs'), path = require('node:path'), cp = require('node:child_process');
const assert = require('node:assert/strict'), crypto = require('node:crypto');
const root = path.resolve(__dirname, '..');
const work = path.resolve(root, '../build-tools/speed-control-tests');
fs.mkdirSync(work, {recursive: true});
const source = fs.readFileSync(path.join(root, 'app/src/main/cpp/MelonDSAndroidJNI.cpp'), 'utf8').replace(/\r\n/g, '\n');
const start = source.indexOf('JNIEXPORT void JNICALL\nJava_me_magnum_melonds_MelonEmulator_setFastForwardEnabled(');
assert(start >= 0);
const setter = source.slice(start, source.indexOf('\nJNIEXPORT void JNICALL', start + 1));
fs.writeFileSync(path.join(work, 'harness.cpp'), `
#include <stdint.h>
#define JNIEXPORT extern "C"
#define JNICALL
using JNIEnv = void; using jobject = void*; using jboolean = bool; using jfloat = float;
constexpr int64_t FRAME_DURATION_60FPS_NS = 1000000000 / 60;
constexpr int64_t FRAME_DURATION_1000FPS_NS = 1000000;
struct Hint { int64_t duration = 0; void updateTargetWorkDuration(int64_t value) { duration = value; } };
Hint hint; Hint* performanceHintSession = &hint;
bool isFastForwardEnabled = false, limitFps = true;
int targetFps = 60;
float fastForwardSpeedMultiplier = -1, fastForwardMultiplierOverride = 0;
${setter}
extern "C" {
void apply(int enabled, float multiplier) { Java_me_magnum_melonds_MelonEmulator_setFastForwardEnabled(nullptr, nullptr, enabled, multiplier); }
void configure(float multiplier) { fastForwardSpeedMultiplier = multiplier; apply(isFastForwardEnabled, fastForwardMultiplierOverride); }
int target() { return targetFps; }
int limited() { return limitFps; }
double hint_ns() { return hint.duration; }
}
`);
const compiler = path.resolve(root, '../build-tools/android-sdk/ndk/28.0.13004108/toolchains/llvm/prebuilt/windows-x86_64/bin/clang++.exe');
const wasm = path.join(work, 'speed.wasm');
const build = cp.spawnSync(compiler, ['--target=wasm32', '-std=c++17', '-O2', '-ffreestanding', '-nostdlib', '-fno-exceptions', '-fno-rtti', path.join(work, 'harness.cpp'), '-Wl,--no-entry', '-Wl,--export-all', '-o', wasm], {encoding: 'utf8', env: {...process.env, TMP: work, TEMP: work}});
assert.equal(build.status, 0, build.stdout + build.stderr);
(async () => {
    const {instance} = await WebAssembly.instantiate(fs.readFileSync(wasm));
    const e = instance.exports, results = [];
    const test = (name, fn) => { fn(); results.push({name, passed: true}); };
    test('all 0.1 steps from 0.1 to 100.0 produce exact integer FPS targets', () => {
        for (let tenth = 1; tenth <= 1000; tenth++) {
            e.configure(tenth / 10); e.apply(1, 0);
            assert.equal(e.target(), tenth * 6);
            assert.equal(e.limited(), 1);
        }
    });
    test('fixed 2x through 5x bypass the saved 2.5x default', () => {
        e.configure(2.5);
        for (let preset = 2; preset <= 5; preset++) {
            e.apply(1, preset); assert.equal(e.target(), preset * 60);
        }
    });
    test('configuration updates retain an active fixed speed', () => {
        e.apply(1, 4); e.configure(1.7); assert.equal(e.target(), 240);
    });
    test('default button restores decimal saved speed after a preset', () => {
        e.apply(1, 0); assert.equal(e.target(), 102);
    });
    test('disabling restores 60FPS and normal performance-hint deadline', () => {
        e.apply(0, 0); assert.equal(e.target(), 60); assert.equal(e.limited(), 1);
        assert.equal(e.hint_ns(), 16666666);
    });
    test('unlimited default and a fixed preset keep separate limiter modes', () => {
        e.configure(-1); e.apply(1, 0); assert.equal(e.limited(), 0);
        assert.equal(e.hint_ns(), 1000000);
        e.apply(1, 3); assert.equal(e.limited(), 1); assert.equal(e.target(), 180);
        assert(Math.abs(e.hint_ns() - 5555555) <= 1);
        e.apply(1, 0); assert.equal(e.limited(), 0);
    });
    const report = {passed: true, total: results.length, decimal_targets_checked: 1000,
        setter_sha256: crypto.createHash('sha256').update(setter).digest('hex'), results,
        adapter: 'Actual JNI setter compiled to WebAssembly with recording hint session; configuration replay follows production call',
        device_tested: false};
    fs.writeFileSync(path.join(root, 'SPEED_CONTROLS_VERIFICATION.json'), JSON.stringify(report, null, 2) + '\n');
    console.log(JSON.stringify({passed: true, tests: results.length, decimal_targets_checked: 1000}));
})().catch(error => { console.error(error); process.exitCode = 1; });
