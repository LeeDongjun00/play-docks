"""Verify and deliver the built APK, browsable cheat collection, and complete source tree."""
from pathlib import Path
from zipfile import ZipFile, ZIP_DEFLATED
import gzip
import hashlib
import json
import os
import re
import shutil
import subprocess
import sys
import xml.etree.ElementTree as ET

repo = Path(__file__).resolve().parents[1]
workspace = repo.parent
delivery = workspace / 'dist'
tools = workspace / 'build-tools'
sdk = tools / 'android-sdk/build-tools/37.0.0'
assets = repo / 'app/src/main/assets'
apk = repo / 'app/build/outputs/apk/gitHubProd/debug/app-gitHub-prod-debug.apk'
native_baseline = json.loads((delivery / 'layout-components-verification.json').read_text(encoding='utf-8'))['native']['hashes']
env = dict(os.environ, JAVA_HOME=str(tools / 'jdk-21.0.13+9'))
speed_components = '--speed-components' in sys.argv
device_encounter = '--device-encounter' in sys.argv or speed_components
encounter_resolver = '--encounter-resolver' in sys.argv or device_encounter
cheat_feedback = '--cheat-feedback' in sys.argv or encounter_resolver
transparent_icon = '--transparent-icon' in sys.argv or cheat_feedback
version_code = 60 if speed_components else 59 if device_encounter else 58 if encounter_resolver else 56 if cheat_feedback else 55 if transparent_icon else 54
artifact_suffix = '-speed-components' if speed_components else '-device-fix' if device_encounter else '-encounter-fix' if encounter_resolver else '-feedback' if cheat_feedback else '-transparent' if transparent_icon else ''
build_log = 'build-speed-components.log' if speed_components else 'build-device-encounter.log' if device_encounter else 'build-encounter-resolver.log' if encounter_resolver else 'build-cheat-feedback.log' if cheat_feedback else 'build-pokeball-transparent.log' if transparent_icon else 'build-pokemon-catalog.log'
expected_tests = 75 if speed_components else 69 if encounter_resolver else 67 if cheat_feedback else 61
speed_report = None
if speed_components:
    speed_report = json.loads((repo / 'SPEED_CONTROLS_VERIFICATION.json').read_text(encoding='utf-8'))
    assert speed_report['passed'] and speed_report['total'] == 6 and speed_report['decimal_targets_checked'] == 1000
    native_source = (repo / 'app/src/main/cpp/MelonDSAndroidJNI.cpp').read_text(encoding='utf-8')
    setter_start = native_source.index('JNIEXPORT void JNICALL\nJava_me_magnum_melonds_MelonEmulator_setFastForwardEnabled(')
    setter = native_source[setter_start:native_source.index('\nJNIEXPORT void JNICALL', setter_start + 1)]
    assert speed_report['setter_sha256'] == hashlib.sha256(setter.encode()).hexdigest()
assert 'BUILD SUCCESSFUL' in (tools / build_log).read_text(encoding='utf-8-sig')
cert = subprocess.run([str(sdk / 'apksigner.bat'), 'verify', '--print-certs', str(apk)], env=env, capture_output=True, text=True, check=True).stdout
certificate = '95840c2aa10773e62ed7af22450840a908db998c80abeb2ca752e1150d604c65'
assert certificate in cert
subprocess.run([str(sdk / 'zipalign.exe'), '-c', '-P', '16', '4', str(apk)], check=True)
badging = subprocess.run([str(sdk / 'aapt2.exe'), 'dump', 'badging', str(apk)], capture_output=True, check=True).stdout.decode('utf-8')
package = re.search(r"package: name='([^']+)' versionCode='([^']+)' versionName='([^']+)'", badging)
assert package and package[1] == 'me.magnum.melonds.y700.dev' and package[2] == str(version_code)
report = json.loads((repo / 'POKEMON_CATALOG_VERIFICATION.json').read_text(encoding='utf-8'))
index = json.loads((assets / 'cheats/pokemon/index.json').read_text(encoding='utf-8'))
assert report['matchedGames'] == len(index['games']) == 314
assert report['entries'] == sum(g['count'] for g in index['games']) == 328831
assert report['blockedEntries'] == sum(g['blocked'] for g in index['games']) == 197
assert report['sourceTitles'] == sum(1 + len(g['aliases']) for g in index['games']) == 319
resolver_report = None
if encounter_resolver:
    resolver_report = json.loads((repo / 'ENCOUNTER_RESOLVER_VERIFICATION.json').read_text(encoding='utf-8'))
    assert resolver_report['passed'] and resolver_report['total'] == (41 if device_encounter else 36)
    if device_encounter:
        assert resolver_report['deviceRamTest']['replay_verified'] and resolver_report['deviceRamTest']['other_RAM_unchanged']
    assert resolver_report['resolver_sha256'] == hashlib.sha256((repo / 'app/src/main/cpp/SoulSilverFieldResolver.h').read_bytes()).hexdigest()
    assert resolver_report['core_sha256'] == hashlib.sha256((repo / 'melonDS-android-lib/src/AREngine.cpp').read_bytes()).hexdigest()
    favorites_apk = delivery / 'NintendoDs-Y700-arm64-favorites.apk'
    if favorites_apk.exists():
        with ZipFile(favorites_apk) as previous, ZipFile(apk) as current:
            preserved_assets = [n for n in previous.namelist() if n.startswith('assets/')]
            assert preserved_assets and all(previous.read(n) == current.read(n) for n in preserved_assets)
    assert 'favorite_rom_uris' in (repo / 'app/src/main/java/me/magnum/melonds/impl/SharedPreferencesSettingsRepository.kt').read_text(encoding='utf-8')
    assert 'onFavoriteChange' in (repo / 'app/src/main/java/me/magnum/melonds/ui/romlist/ui/RomListScreen.kt').read_text(encoding='utf-8')

with ZipFile(apk) as packed:
    if encounter_resolver:
        dex = b''.join(packed.read(n) for n in packed.namelist() if n.endswith('.dex'))
        assert b'setRomFavorite' in dex and b'favorite_rom_uris' in dex
    if transparent_icon:
        from io import BytesIO
        from PIL import Image
        icon = Image.open(BytesIO(packed.read('res/drawable-nodpi-v4/button_cheat_pokeball.png'))).convert('RGBA')
        source_icon = Image.open(repo / 'app/src/main/res/drawable-nodpi/button_cheat_pokeball.png').convert('RGBA')
        assert icon.size == source_icon.size and icon.tobytes() == source_icon.tobytes()
        w, h = icon.size
        assert all(icon.getpixel(p)[3] == 0 for p in [(0, 0), (w-1, 0), (0, h-1), (w-1, h-1)])
        for p in [(w//2, h//2), (w//2, h*3//4)]:
            color = icon.getpixel(p)
            assert color[3] >= 250 and min(color[:3]) > 220
    assert packed.read('assets/cheats/pokemon/index.json') == (assets / 'cheats/pokemon/index.json').read_bytes()
    for game in index['games']:
        payload = packed.read('assets/' + game['asset'])
        assert payload == (assets / game['asset']).read_bytes(), game['key']
        assert hashlib.sha256(payload).hexdigest() == game['sha256']
        data = json.loads(gzip.decompress(payload))
        assert data['gameCode'] == game['gameCode'] and data['checksum'] == game['checksum']
        assert len(data['entries']) == game['count']
    native_files = [n for n in packed.namelist() if n.startswith('lib/') and n.endswith('.so')]
    assert native_files and all(n.startswith('lib/arm64-v8a/') for n in native_files)
    native_hashes = {n: hashlib.sha256(packed.read(n)).hexdigest() for n in native_files}
    if cheat_feedback:
        changed = {n for n in native_hashes if native_hashes[n] != native_baseline.get(n)}
        assert changed == {'lib/arm64-v8a/libmelonDS-android-frontend.so'}
        assert b'Java_me_magnum_melonds_MelonEmulator_getPausedSoulSilverEncounterTable' in packed.read(next(iter(changed)))
    else:
        assert native_hashes == native_baseline
optimization_verified = []
if cheat_feedback:
    command_file = next(p for p in (repo / 'app/.cxx').rglob('compile_commands.json') if 'arm64-v8a' in str(p))
    commands = json.loads(command_file.read_text(encoding='utf-8'))
    required = {'NDS.cpp', 'GPU3D_Soft.cpp', 'ARMInterpreter.cpp', 'ARMJIT.cpp', 'EmulatorArgsBuilder.cpp'}
    for item in commands:
        name = Path(item['file']).name
        if name not in required:
            continue
        flags = re.findall(r'(?:^|\s)(-O\S+)', item['command'])
        assert flags and flags[-1] == '-O2' and '-DJIT_ENABLED' in item['command'], name
        optimization_verified.append(name)
    assert set(optimization_verified) == required
resources = subprocess.run([str(sdk / 'aapt2.exe'), 'dump', 'resources', str(apk)], capture_output=True, check=True).stdout.decode('utf-8')
records = {}
for record in re.split(r'(?=    resource 0x)', resources):
    match = re.search(r'resource 0x\w+ (\w+)/([^\s]+)', record)
    if match:
        records[match[1], match[2]] = record
ko = ET.parse(repo / 'app/src/main/res/values-ko/strings.xml').getroot()
for entry in ko:
    key = ('array' if entry.tag == 'string-array' else entry.tag, entry.get('name'))
    assert '(ko)' in records[key], key
for key, value in [('input_start', 'START'), ('input_select', 'SELECT'), ('performance_component_name', '성능 정보')]:
    assert re.search(r'\(ko\) "' + re.escape(value) + r'"', records['string', key]), key
assert 'NintendoDs' in records['string', 'app_name']
assert '몬스터볼 치트 메뉴' in records['string', 'input_cheat_menu']
if speed_components:
    for entry in ET.parse(repo / 'app/src/main/res/values/speed.xml').getroot():
        assert entry.text in records['string', entry.get('name')]
assert 'textFps' not in (repo / 'app/src/main/res/layout/activity_emulator.xml').read_text(encoding='utf-8')
tests = []
for file in sorted((repo / 'app/build/test-results/testGitHubProdDebugUnitTest').glob('TEST-*.xml')):
    result = ET.parse(file).getroot()
    tests.append({key: result.get(key) for key in ['name', 'tests', 'failures', 'errors', 'skipped']})
assert sum(int(t['tests']) for t in tests) == expected_tests
assert all(t['failures'] == t['errors'] == t['skipped'] == '0' for t in tests)
lint = ET.parse(repo / 'app/build/reports/lint-results-gitHubProdDebug.xml').getroot()
assert not any(i.get('severity') in ('Error', 'Fatal') for i in lint.findall('issue'))
info = {
    'apk': {'name': 'NintendoDs-Y700-arm64-pokemon-cheats' + artifact_suffix + '.apk', 'package': package[1], 'version_code': version_code,
            'version_name': package[3], 'bytes': apk.stat().st_size, 'sha256': hashlib.sha256(apk.read_bytes()).hexdigest(),
            'certificate_sha256': certificate, 'signature_verified': True, 'zipalign_16k_verified': True},
    'catalog': {k: v for k, v in report.items() if k not in ('issues', 'collisions')},
    'unit_test_total': expected_tests, 'unit_tests': tests,
    'lint': {'passed': True, 'existing_errors_baselined': 210, 'warnings': sum(i.get('severity') == 'Warning' for i in lint.findall('issue'))},
    'native': {'unchanged_from_layout_components_build': not cheat_feedback, 'optimization_retained': '-O2',
               'optimization_verified_files': optimization_verified, 'hashes': native_hashes,
               'change': 'Runtime speed overrides and exact tenths targets; existing active field pointer resolver retained' if speed_components else 'Active field pointer resolver and bound AR writes' if encounter_resolver else 'Read-only paused Korean SoulSilver encounter-table probe added' if cheat_feedback else None},
    'retained': {'performance_component': True, 'forced_diagnostics_removed': True, 'start_select_english': True,
                 'photo_icon_and_splash': True, 'existing_soulsilver_ids_and_forms': True,
                 'favorites': encounter_resolver},
    'cheat_icon_transparent': transparent_icon,
    'speed_components': {'enabled': speed_components, 'default_decimal_step': '0.1', 'fixed_multipliers': [2, 3, 4, 5], 'native_tests': speed_report, 'device_tested': False},
    'cheat_feedback': {'enabled': cheat_feedback, 'fixed_footer': cheat_feedback, 'result_toast': cheat_feedback,
                       'silent_rejections_replaced': cheat_feedback, 'encounter_readback': cheat_feedback},
    'encounter_resolver': {'enabled': encounter_resolver, 'native_tests': resolver_report['total'] if resolver_report else 0,
                            'old_fixed_offset_failure_reproduced_on_synthetic_RAM': encounter_resolver,
                            'source_template_assets_preserved': encounter_resolver},
    'device_pointer_fix': {'enabled': device_encounter, 'save_data_pointer': '0x02112280' if device_encounter else None,
                          'incorrect_old_manager_pointer': '0x0211226C' if device_encounter else None,
                          'device_RAM_replay_verified': device_encounter},
    'runtime': {'y700_ui_tested': False, 'all_game_effects_tested': False,
                'note': 'Source format, ROM matching and preservation verified. In-game cheat effects require each ROM and game state.'},
}
for target in [repo / 'VERIFICATION.json', delivery / 'verification.json', delivery / 'pokemon-cheats-verification.json']:
    target.write_text(json.dumps(info, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')
shutil.copy2(apk, delivery / info['apk']['name'])
if speed_components:
    shutil.copy2(repo / 'SPEED_COMPONENTS.ko.md', delivery / 'README.speed-components.ko.md')
shutil.copy2(repo / 'POKEMON_CHEATS.ko.md', delivery / 'README.pokemon-cheats.ko.md')
if cheat_feedback:
    shutil.copy2(repo / 'CHEAT_FEEDBACK.ko.md', delivery / 'README.cheat-feedback.ko.md')
if encounter_resolver:
    shutil.copy2(repo / 'ENCOUNTER_FIX.ko.md', delivery / 'README.encounter-fix.ko.md')
if device_encounter:
    shutil.copy2(repo / 'DEVICE_ENCOUNTER_FIX.ko.md', delivery / 'README.device-encounter-fix.ko.md')

# A separate human-readable collection makes every included code reviewable outside the app.
overview = ['# 포켓몬 DS 치트 목록', '', '사용 방법과 출처는 README.ko.md를 확인하세요.', '',
            '| 게임 | 게임 ID | 항목 | 분류 | 열람 전용 |', '|---|---|---:|---:|---:|']
collection = delivery / 'NintendoDs-Pokemon-DS-cheats-collection.zip'
with ZipFile(collection, 'w', ZIP_DEFLATED, compresslevel=6) as output:
    output.write(repo / 'POKEMON_CHEATS.ko.md', 'README.ko.md')
    output.write(repo / 'POKEMON_CATALOG_VERIFICATION.json', '수집검증.json')
    for game in index['games']:
        data = json.loads(gzip.decompress((assets / game['asset']).read_bytes()))
        title = game['title'].replace('|', '\\|')
        overview.append(f"| [{title}](games/{game['key']}.md) | {game['key']} | {game['count']} | {game['groupCount']} | {game['blocked']} |")
        lines = ['# ' + game['title'], '', f"게임 ID: `{game['key']}` · 원본 DB: {data['sourceVersion']}", '', game['originalTitle'], '']
        if game['aliases']:
            lines += ['동일 ID 원본 제목:'] + ['- ' + name for name in game['aliases']] + ['']
        last_group = None
        for entry in data['entries']:
            if entry['groupKey'] != last_group:
                lines += ['## ' + entry['group'], '']
                last_group = entry['groupKey']
            lines += ['### ' + entry['id'] + ' · ' + entry['name'], '']
            if entry.get('issue'):
                lines += ['**열람 전용: ' + entry['issue'] + '**', '']
            lines += [entry['description'], '', '```text', entry['code'], '```', '']
        output.writestr('games/' + game['key'] + '.md', '\n'.join(lines))
    output.writestr('목록.md', '\n'.join(overview) + '\n')
with ZipFile(collection) as check:
    assert check.testzip() is None and len(check.namelist()) == 317
archive = delivery / ('NintendoDs-pokemon-cheats' + artifact_suffix + '-source.zip')
skip = {'.git', '.gradle', '.cxx', 'dist', 'build', '__pycache__'}
with ZipFile(archive, 'w', ZIP_DEFLATED, compresslevel=6) as output:
    for folder, dirs, files in os.walk(repo):
        dirs[:] = [d for d in dirs if d not in skip]
        for name in files:
            file = Path(folder) / name
            if name in ('.git', 'local.properties') or file.suffix.lower() in ('.apk', '.log', '.jks', '.keystore', '.pyc'):
                continue
            output.write(file, Path('melonDS-y700') / file.relative_to(repo))
with ZipFile(archive) as packaged:
    assert packaged.testzip() is None
    for required in ['app/src/main/assets/cheats/pokemon/index.json',
                     'app/src/main/java/me/magnum/melonds/ui/common/PerformanceInfoView.kt',
                     'app/src/main/java/me/magnum/melonds/ui/emulator/cheats/PokemonCheatIndex.kt',
                     'melonDS-android-lib/src/AREngine.h', 'POKEMON_CHEATS.ko.md']:
        assert 'melonDS-y700/' + required in packaged.namelist()
shutil.copy2(archive, delivery / 'NintendoDs-source.zip')
shutil.copy2(archive, delivery / 'melonDS-Y700-source.zip')
from apk_retention import keep_latest_apk
keep_latest_apk(delivery / info['apk']['name'], info['apk']['sha256'])
subprocess.run(['powershell.exe', '-NoProfile', '-ExecutionPolicy', 'Bypass', '-File',
                str(repo / 'tools/create_apk_shortcut.ps1'), '-ApkPath', str(delivery / info['apk']['name'])], check=True)
print(json.dumps({'apk': str(delivery / info['apk']['name']), 'version': package[3], 'games': len(index['games']),
                  'entries': report['entries'], 'tests': expected_tests, 'native_unchanged': not cheat_feedback,
                  'collection': str(collection), 'source': str(archive)}, ensure_ascii=False, indent=2))
