// Rebuild the bundled catalog from the researched, validated source files.
const fs = require('node:fs'), path = require('node:path');
const root = path.resolve(__dirname, '..'), research = path.resolve(root, '../soulsilver-cheats');
const game = JSON.parse(fs.readFileSync(research + '/soulsilver-korea.json'))[0];
const guide = fs.readFileSync(research + '/정리본/01_소울실버_592개_전체코드.md', 'utf8');
const groups = [...guide.matchAll(/^## (.+) \((\d+)\)$/gm)].map(x => x[1]);
const headings = [...guide.matchAll(/^### C\d+ (.+)$/gm)].map(x => x[1]);
function names(file, limit) {
    const data = {};
    for (const line of fs.readFileSync(file, 'utf8').split(/\r?\n/).slice(1)) {
        const [id, lang, name] = line.split(',');
        if (+id <= limit && +lang === 3 && name) data[id] = name;
    }
    return Object.entries(data).map(([id, name]) => ({value: +id, label: String(id).padStart(3, '0') + ' · ' + name}));
}
const nature = ['노력','외로움','용감','고집','개구쟁이','대담','온순','무사태평','장난꾸러기','촐랑','겁쟁이','성급','성실','명랑','천진난만','조심','의젓','냉정','수줍음','덜렁','차분','얌전','건방','신중','변덕'];
const labels = {
    'Anti-Piracy Bypass Code':'게임 보호 검사 우회 패치', 'Overlay Check Patch':'오버레이 검사 패치',
    'WFCReplay HTTPS Bypass Code (v0.7)':'대체 Wi-Fi 서비스 연결 패치',
    'Alternate Forms in Union Room':'유니언룸에서 특수 폼 유지', 'Show Trainer Instead of Name for Trainer Card':'트레이너카드 이름 대신 트레이너 표시',
    'Dual-Slot Mode Modifier Code':'더블슬롯 GBA 게임 선택', 'Update Pokemon Experience in Day Care':'맡기미집 포켓몬 경험치 변경',
    'Money = Exp Gain in Day Care (1st Pokemon)':'소지금만큼 맡기미집 첫 포켓몬 경험치',
    'Send Status/Stat/HP (Gain/Loss) to Enemy':'상태·능력치·HP 변화 상대에게 전달',
    'Restore PP To Max PP':'PP 최대로 회복', 'Restore HP To Max HP':'HP 최대로 회복',
    'Change Type in Battle (Ghost/Dark)':'배틀 타입을 고스트·악으로 변경',
    'Disable 3D Edge Marking and Enable 3D Anti-Aliasing':'3D 윤곽선 제거·안티앨리어싱',
    'Max/Infinite Pokewalker Steps':'포켓워커 걸음 수 최대', 'Max/Infinite Pokewalker Watts':'포켓워커 와트 최대',
    'Unlock All Pokewalker Courses':'포켓워커 모든 코스 해금',
    '3D Normal':'기본3D 시점', '2D':'평면2D 시점', 'Low':'낮은 시점', "Bird's-Eye View":'조감 시점', 'Top Down':'수직 위 시점', 'Zoom':'화면 확대·축소',
    'All Frontier Stickers On Battle Recorder':'배틀레코더 프런티어 씰 완성', 'Unlock Battle Frontier Bag':'배틀프런티어 가방 해금',
    '000:00:00':'플레이 시간0으로', '999:59:59':'플레이 시간999:59:59', 'Level Modifier Code':'볼 개수로 야생 레벨 지정',
    'Articuno, Moltres, and Mewtwo':'프리져·파이어·뮤츠 재대결', 'Dialga, Palkia, and Giratina':'디아루가·펄기아·기라티나 이벤트 반복',
    'Entei and Raikou':'앤테이·라이코 재대결', 'Red Gyarados':'빨간 갸라도스 재대결', 'Latios (Enigma Stone)':'라티오스 재대결 수수께끼의돌',
    '1st Pokemon No Status Abnormality':'첫 포켓몬 상태이상 해제', '2nd Pokemon No Status Abnormality':'두 번째 포켓몬 상태이상 해제',
    '-':'특성 없음', '41 Points in Disk Catch':'캐치소서41점', '100 Points in Disk Catch':'캐치소서100점',
    'RSE Legends':'호연 전설 포켓몬 음악', 'Frontier Brains':'프런티어 브레인 음악', 'Johto Wild':'성도 야생 배틀 음악',
    'Johto Gym and E4':'성도 체육관·사천왕 음악', 'Kanto Wild':'관동 야생 배틀 음악', 'Kanto Trainer':'관동 트레이너 음악',
    'Kanto Gym':'관동 체육관 음악', 'Rocket':'로켓단 음악', 'Rival':'라이벌 음악', 'Lance and Red':'목호·레드 음악', 'Johto Trainer':'성도 트레이너 음악',
    'Snow / Building':'눈밭·건물 배경', 'Building / Cave BG':'건물·동굴 배경',
    'Elite 4 #1 - Will':'사천왕 일목 배경', 'Elite 4 #2 - Koga':'사천왕 독수 배경', 'Elite 4 #3 - Bruno':'사천왕 시바 배경',
    'Elite 4 #4 - Karen':'사천왕 카렌 배경', 'Elite 4 Champion - Lance':'챔피언 목호 배경', 'Distortion World':'깨어진세계 배경',
    'Yellow':'노란색 배경', 'Blue':'파란색 배경', 'Purple':'보라색 배경', 'Green':'초록색 배경', 'White':'흰색 배경',
};
function displayName(c, heading, groupKey, index) {
    if (/Nature Modifier Codes/.test(groupKey)) return nature[index] + ' / ' + c.name;
    if (labels[c.name]) return labels[c.name] + ' / ' + c.name;
    if (groupKey === 'Calling Name Modifier Codes') return 'NPC 호칭: ' + c.name;
    if (groupKey === 'Cute Charm Glitch Codes') return c.name.replace('Male Lead (Any Female Target)', '수컷 선두·암컷 대상').replace(/Female Lead \((.+) Male Target\)/, '암컷 선두·수컷 비율$1 대상').replace('Shiny Group', '이로치 그룹');
    if (groupKey === 'Wi-Fi Arena Background Modifier Codes') return c.name.replace('Land with Water puddles / Forest','물웅덩이·숲').replace('Cave / Snow','동굴·눈밭').replace('Land','땅').replace('Beach','해변').replace('Grass','풀밭').replace('Moutain','산').replace('Water','물').replace('Lighting','조명');
    if (groupKey === 'Rebattle Codes' && !heading.includes('재대결') && !heading.includes('이벤트')) return heading + ' 재대결';
    return heading;
}
let i = 0;
const entries = game.groups.flatMap((g, groupIndex) => g.cheats.map((c, index) => {
    const heading = headings[i];
    const section = guide.split(/^### C\d+ /m)[i + 1]?.split('```')[0] || '';
    const koreanNote = section.split(/\r?\n/).slice(1).filter(l => l.trim() && !l.startsWith('원본 조작')).join('\n');
    return { id: 'ss-' + String(++i).padStart(3, '0'), group: groups[groupIndex], groupKey: g.name,
        exclusive: g.oneChoice || /Wild Pokemon Level|Wild Pokemon Nature|Experience Multiplier|Movement Speed|Weather Codes/.test(g.name),
        name: displayName(c, heading, g.name, index),
        description: [koreanNote, c.description, g.description].filter(Boolean).join('\n'), code: c.code };
}));
if (entries.length !== 592 || groups.length !== 48) throw Error('Unexpected catalog size');
const data = {gameCode: game.gameCode, checksum: game.crc, sourceVersion:'2026-10-31', entries,
    pokemon: names(path.resolve(research, '../pokemon-species-names.csv'),493),
    moves: names(research + '/move-names.csv',467),
    source:'https://gbatemp.net/threads/deadskullzjrs-nds-i-cheat-databases.488711/'};
const asset = root + '/app/src/main/assets/cheats'; fs.mkdirSync(asset,{recursive:true});
fs.writeFileSync(asset + '/soulsilver_ko.json', JSON.stringify(data));
console.log('Bundled', entries.length, 'cheats,', data.pokemon.length, 'Pokemon,', data.moves.length,'moves');
