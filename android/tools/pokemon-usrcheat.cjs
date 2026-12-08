// Lossless reader for the Pokemon records in the creator's usrcheat.dat.
const fs = require('node:fs');
function readPokemonDatabase(file) {
    const b = fs.readFileSync(file);
    if (b.toString('ascii', 0, 12) !== 'R4 CheatCode') throw Error('Invalid usrcheat header');
    const addresses = [];
    for (let i = 0x100; i + 16 <= b.length; i += 16) {
        const offset = Number(b.readBigUInt64LE(i + 8));
        if (!offset) break;
        if (offset >= b.length) throw Error('Invalid record offset');
        addresses.push({gameCode:b.toString('ascii',i,i+4), checksum:b.readUInt32LE(i+4).toString(16).padStart(8,'0').toUpperCase(), offset});
    }
    const games = [];
    for (const address of addresses) {
        let p = address.offset;
        const str = () => { const e=b.indexOf(0,p); if(e<0)throw Error('Unterminated string'); const s=b.toString('utf8',p,e); p=e+1; return s; };
        const align = () => { p=(p+3)&~3; };
        const u32 = () => { const n=b.readUInt32LE(p); p+=4; return n; };
        const name = str();
        if (!/pok[eé]mon|pocket monsters/i.test(name)) continue;
        align(); const count=u32()&0xffff; p+=32;
        const groups=[], general={name:'General',description:'',oneChoice:false,cheats:[]}; groups.push(general);
        const pair=()=>{const name=str(),description=str();align();return {name,description};};
        function cheat() {
            const c=pair(), words=u32(), lines=[];
            if (words%2) throw Error('Invalid word count: '+name+'/'+c.name);
            for (let w=0;w<words;w+=2) lines.push(u32().toString(16).padStart(8,'0').toUpperCase()+' '+u32().toString(16).padStart(8,'0').toUpperCase());
            return {...c,code:lines.join('\n')};
        }
        for(let done=0;done<count;done++) {
            const header=u32(),flags=header>>>16,n=header&0xffff;
            if(flags===0x1000||flags===0x1100) {
                const group={...pair(),oneChoice:flags===0x1100,cheats:[]};
                for(let j=0;j<n;j++){u32();group.cheats.push(cheat());done++;}
                groups.push(group);
            } else general.cheats.push(cheat());
        }
        games.push({name,gameCode:address.gameCode,checksum:address.checksum,groups:groups.filter(g=>g.cheats.length)});
    }
    return games;
}
module.exports = {readPokemonDatabase};
if(require.main===module) {
    const games=readPokemonDatabase(process.argv[2]);
    const groups=[...new Set(games.flatMap(g=>g.groups.map(x=>x.name)))].sort();
    const names=[...new Set(games.flatMap(g=>g.groups.flatMap(x=>x.cheats.map(c=>c.name))))].sort();
    fs.mkdirSync(process.argv[3],{recursive:true});
    fs.writeFileSync(process.argv[3]+'/raw.json',JSON.stringify(games));
    fs.writeFileSync(process.argv[3]+'/groups.txt',groups.join('\n'));
    fs.writeFileSync(process.argv[3]+'/names.txt',names.join('\n'));
    console.log(JSON.stringify({games:games.length,cheats:games.reduce((s,g)=>s+g.groups.reduce((a,x)=>a+x.cheats.length,0),0),uniqueGroups:groups.length,uniqueNames:names.length}));
}
