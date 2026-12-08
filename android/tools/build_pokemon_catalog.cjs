// node tools/build_pokemon_catalog.cjs <usrcheat.dat> <species.csv> <moves.csv> <abilities.csv>
// The compiled assets are sufficient for offline app builds; input ROMs are never needed.
const fs=require('node:fs'),path=require('node:path'),crypto=require('node:crypto'),zlib=require('node:zlib');
const {readPokemonDatabase}=require('./pokemon-usrcheat.cjs');
const root=path.resolve(__dirname,'..'),out=path.join(root,'app/src/main/assets/cheats/pokemon');
const [database,species,moves,abilities]=process.argv.slice(2);
const hash=crypto.createHash('sha256').update(fs.readFileSync(database)).digest('hex');
if(hash!=='c83b7bf40e6d8f8f483e4236b155a67236abe96de8e15ccd6468d2e46977b94a')throw Error('Expected creator database 2026-10-31 SHA-256');
const source='https://gbatemp.net/threads/deadskullzjrs-nds-i-cheat-databases.488711/',sourceVersion='2026-10-31';
const labels=require('./pokemon-cheat-labels.json'),dictionary=new Map();
function addNames(file){
    const rows=fs.readFileSync(file,'utf8').split(/\r?\n/).slice(1).map(l=>l.split(',')),ko=new Map(rows.filter(r=>r[1]==='3').map(r=>[r[0],r[2]]));
    for(const r of rows)if(r[1]==='9'&&ko.has(r[0]))dictionary.set(r[2].toLowerCase(),ko.get(r[0]));
}
for(const file of [species,moves,abilities])addNames(file);
const natureEn=['Hardy','Lonely','Brave','Adamant','Naughty','Bold','Docile','Relaxed','Impish','Lax','Timid','Hasty','Serious','Jolly','Naive','Modest','Mild','Quiet','Bashful','Rash','Calm','Gentle','Sassy','Careful','Quirky'];
const natureKo=['노력','외로움','용감','고집','개구쟁이','대담','온순','무사태평','장난꾸러기','촐랑','겁쟁이','성급','성실','명랑','천진난만','조심','의젓','냉정','수줍음','덜렁','차분','얌전','건방','신중','변덕'];
natureEn.forEach((s,i)=>dictionary.set(s.toLowerCase(),natureKo[i]));
Object.entries({Normal:'노말',Fire:'불꽃',Water:'물',Electric:'전기',Grass:'풀',Ice:'얼음',Fighting:'격투',Poison:'독',Ground:'땅',Flying:'비행',Psychic:'에스퍼',Bug:'벌레',Rock:'바위',Ghost:'고스트',Dragon:'드래곤',Dark:'악',Steel:'강철',Spring:'봄',Summer:'여름',Autumn:'가을',Winter:'겨울',Male:'수컷',Female:'암컷',Default:'기본',None:'없음',On:'켜기',Off:'끄기'}).forEach(([k,v])=>dictionary.set(k.toLowerCase(),v));
const phrases={
    'Anti-Piracy Bypass Code':'게임 보호 검사 우회 패치','WFCReplay HTTPS Bypass Code (v0.7)':'대체 Wi-Fi 연결 패치',
    'Walk Through Walls':'벽 통과','Wild Pokemon':'야생 포켓몬','Rare Candy':'이상한사탕','Master Ball':'마스터볼','Masterball':'마스터볼',
    '1 Hit Kill':'한 방에 쓰러뜨리기','1-Hit KO':'한 방에 쓰러뜨리기','100% Catch Rate':'포획 확률100%','100% Capture Ratio':'포획 확률100%',
    '100% Recruit Rate':'동료 영입 확률100%','All Items':'모든 도구','All Berries':'모든 나무열매','All Badges':'모든 배지',
    'National Pokedex':'전국도감','Complete Pokedex':'도감 완성','Shiny Pokemon':'이로치 포켓몬','Infinite Money':'소지금 무한',
    'Max Money':'소지금 최대','Infinite HP':'체력 무한','Infinite PP':'PP 무한','Infinite Belly':'배고픔 무한',
    'Infinite Energy':'에너지 무한','Quick Hatch':'알 빠르게 부화','Instant Hatch':'알 즉시 부화',
    'No Random Encounters':'야생 조우 없음','No Encounters':'조우 없음','No EXP':'경험치 획득 없음',
    'Pokemon Modifier':'포켓몬 선택','Move Modifier':'기술 선택','Level Modifier':'레벨 선택','Max IVs':'개체값 최대',
    'Experience Multiplier':'경험치 배율','EXP Multiplier':'경험치 배율','EV Multiplier':'노력치 배율',
    'Master Code':'마스터 코드 안내','Restore HP To Max HP':'체력 최대로 회복','Restore PP To Max PP':'PP 최대로 회복',
};
const phrasePairs=Object.entries(phrases).sort((a,b)=>b[0].length-a[0].length);
function translated(s){
    const direct=dictionary.get(s.toLowerCase());if(direct)return direct;
    let result=s;
    for(const [en,ko]of phrasePairs)result=result.replaceAll(en,ko);
    const words={'Infinite':'무한','Max':'최대','Money':'소지금','Pokemon':'포켓몬','Pokémon':'포켓몬','Shiny':'이로치','Items':'도구','Item':'도구','Berries':'나무열매','Berry':'나무열매','Nature':'성격','Ability':'특성','Abilities':'특성','Gender':'성별','Level':'레벨','Moves':'기술','Move':'기술','Experience':'경험치','Encounter':'조우','Encounters':'조우','Speed':'속도','Unlock':'해금','Multiplier':'배율','Modifier':'변경','Codes':'코드','Code':'코드','All':'전체','Always':'항상','Never':'금지','Remove':'제거','Restore':'회복','Health':'체력','HP':'HP','PP':'PP'};
    result=result.replace(/\b[A-Za-zé]+\b/g,w=>dictionary.get(w.toLowerCase())||words[w]||w);
    return result;
}
function groupName(s){
    if(labels[s])return labels[s];
    let m;
    if(m=s.match(/^Honey Tree - (.+) Codes$/))return '달콤한꿀 나무·'+m[1];
    if(m=s.match(/^Pokemon #(\d) Modifier Codes - Generation (\d)$/))return `파티${m[1]} 포켓몬 선택·${m[2]}세대`;
    if(m=s.match(/^Pokemon #(\d) Move #(\d) Modifier Codes$/))return `파티${m[1]} 기술${m[2]} 선택`;
    if(m=s.match(/^Starter Modifier - Generation (\d)$/))return `스타팅 포켓몬 선택·${m[1]}세대`;
    if(m=s.match(/^Wild Pokemon Modifier - Generation (\d)$/))return `야생 포켓몬 선택·${m[1]}세대`;
    throw Error('Missing group translation: '+s);
}
const families={UZP:'포켓몬 타이핑 어드벤처',IRB:'포켓몬스터 블랙',IRE:'포켓몬스터 블랙2',ADA:'포켓몬스터 DP 디아루가',NTR:'포켓몬스터 DP 복구 프로그램',IPK:'포켓몬스터 하트골드',APA:'포켓몬스터 DP 펄기아',CPU:'포켓몬스터 Pt 기라티나',IPG:'포켓몬스터 소울실버',IRA:'포켓몬스터 화이트',IRD:'포켓몬스터 화이트2',Y23:'포켓몬스터 DP 체험판',YFY:'포켓몬 불가사의 던전 어둠의 탐험대',APH:'포켓몬 불가사의 던전 파랑 구조대',YFT:'포켓몬 불가사의 던전 시간의 탐험대',VPY:'포켓몬 노부나가의 야망',APD:'포켓몬 대시',C2S:'포켓몬 불가사의 던전 하늘의 탐험대',APT:'포켓몬 트로제',A57:'포켓몬 불가사의 던전 파랑 구조대',Y6S:'포켓몬 불가사의 던전 하늘의 탐험대',Y4R:'포켓몬 불가사의 던전 탐험대 체험판',YP2:'포켓몬 레인저 바토나지',B3R:'포켓몬 레인저 빛의 궤적',ARG:'포켓몬 레인저',A79:'포켓몬 레인저',AAI:'최강 포켓몬 배포 프로그램'};
const regions={Korea:'한글판',Japan:'일본판',USA:'미국판',Europe:'유럽판',France:'프랑스판',Germany:'독일판',Italy:'이탈리아판',Spain:'스페인판',Australia:'호주판'};
function metadata(g){
    const prefix=g.gameCode.slice(0,3);
    const family=families[prefix]||(g.name.includes('HeartGold')?families.IPK:g.name.includes('Platinum')?families.CPU:null);
    if(!family)throw Error('Missing family '+g.name);
    const region=regions[g.name.match(/\(([^)]+)\)/)?.[1]]||'기타 지역';
    const suffix=g.name.slice(g.name.indexOf(')')+1).trim();
    return {family,region,title:family+' · '+region+(suffix?' · '+suffix:'')};
}
function issue(code){
    if(!code)return '실행 코드가 없는 원본 안내 항목입니다.';
    const w=code.split(/\s+/).map(x=>parseInt(x,16));
    if(w.length>32768)return '현재 실행기의 코드 길이 제한을 초과합니다. 원본 열람만 가능합니다.';
    for(let i=0;i<w.length;i+=2){
        const op=w[i]>>>24;
        if(op>=0xc0&&!(op===0xc0||op===0xc4||op===0xc5||op===0xc6||(op>=0xd0&&op<=0xdc)||op>=0xe0))return '현재 melonDS가 지원하지 않는 AR 명령이 포함되어 원본 열람만 가능합니다.';
        if((w[i]>>>28)===14){const n=Math.ceil(w[i+1]/8)*2;if(n>w.length-i-2)return '원본 E 블록 데이터 길이가 맞지 않아 실행을 차단했습니다.';i+=n;}
    }
    return null;
}
fs.mkdirSync(out,{recursive:true});
const games=readPokemonDatabase(database),grouped=new Map();
for(const g of games){const k=g.gameCode+'-'+g.checksum;const list=grouped.get(k)||[];list.push(g);grouped.set(k,list);}
const index=[],issues=[],collisions=[];let total=0;
const fingerprint=(group,c)=>[group.name,group.description,group.oneChoice,c.name,c.description,c.code].join('\0');
for(const [key,variants]of grouped){
    const g=variants[0],meta=metadata(g),seen=new Set();let n=0;
    const records=[];
    variants.forEach((v,vi)=>v.groups.forEach((group,gi)=>group.cheats.forEach(c=>{
        const f=fingerprint(group,c);if(vi===0||!seen.has(f))records.push({group,gi,c});seen.add(f);
    })));
    const entries=records.map(({group,gi,c})=>{
        const conflicts=variants.length>1&&variants.some(v=>!v.groups.some(og=>og.cheats.some(oc=>fingerprint(og,oc)===fingerprint(group,c))));
        const id='ar-'+String(++n).padStart(5,'0');
        const problem=conflicts?'동일 게임 ID를 공유하는 개조판·리비전 사이에서 코드가 달라 실행을 차단했습니다.':issue(c.code);
        const ko=translated(c.name),display=ko===c.name?c.name:ko+' / '+c.name;
        const groupKey=group.name+' #'+gi;
        const entry={id,group:groupName(group.name),groupKey,exclusive:group.oneChoice,name:display,originalName:c.name,description:[c.description,group.description].filter(Boolean).join('\n'),code:c.code};
        if(problem){entry.issue=problem;issues.push({key,id,name:c.name,issue:problem});}
        return entry;
    });
    // Preserve the previous SoulSilver IDs and all hand-built forms / saved selections.
    let catalog={gameCode:g.gameCode,checksum:g.checksum,sourceVersion,source,...meta,originalTitle:g.name,entries,pokemon:[],moves:[]};
    if(key==='IPGK-9DF0F2A8'){
        const previous=JSON.parse(fs.readFileSync(path.join(root,'app/src/main/assets/cheats/soulsilver_ko.json')));
        if(previous.entries.length!==entries.length||previous.entries.some((e,i)=>e.code!==entries[i].code))throw Error('SoulSilver source changed');
        catalog={...previous,...meta,originalTitle:g.name};
    }
    const preservedCodes=new Set(catalog.entries.map(e=>e.code));
    if(variants.some(v=>v.groups.some(group=>group.cheats.some(c=>!preservedCodes.has(c.code)))))throw Error('Lost source program: '+key);
    // Android's asset merger transparently expands *.gz and removes the suffix.
    // Use a custom suffix so the app can stream the original gzip bytes unchanged.
    const file=key+'.pcc',bytes=zlib.gzipSync(JSON.stringify(catalog),{level:9});fs.writeFileSync(path.join(out,file),bytes);
    const aliases=variants.slice(1).map(v=>v.name);
    if(aliases.length)collisions.push({key,titles:variants.map(v=>v.name),blocked:entries.filter(e=>e.issue?.startsWith('동일')).length});
    index.push({key,gameCode:g.gameCode,checksum:g.checksum,...meta,originalTitle:g.name,aliases,asset:'cheats/pokemon/'+file,count:entries.length,groupCount:new Set(catalog.entries.map(e=>e.groupKey)).size,blocked:entries.filter(e=>e.issue).length,sha256:crypto.createHash('sha256').update(bytes).digest('hex')});
    total+=entries.length;
}
index.sort((a,b)=>(a.region==='한글판'?0:1)-(b.region==='한글판'?0:1)||a.family.localeCompare(b.family,'ko')||a.title.localeCompare(b.title,'ko'));
const report={source,sourceVersion,sourceSha256:hash,sourceTitles:games.length,matchedGames:index.length,entries:total,sourceEntries:games.reduce((s,g)=>s+g.groups.reduce((n,x)=>n+x.cheats.length,0),0),families:new Set(index.map(x=>x.family)).size,koreanGames:index.filter(x=>x.region==='한글판').length,blockedEntries:issues.length,collisions,issues};
fs.writeFileSync(path.join(out,'index.json'),JSON.stringify({source,sourceVersion,sourceSha256:hash,games:index}));
fs.writeFileSync(path.join(root,'POKEMON_CATALOG_VERIFICATION.json'),JSON.stringify(report,null,2));
console.log(JSON.stringify({...report,issues:undefined,collisions:report.collisions.length},null,2));
