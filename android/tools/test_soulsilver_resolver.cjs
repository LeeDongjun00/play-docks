// Execute the production resolver and unchanged melonDS AR interpreter in a
// freestanding WebAssembly harness backed by synthetic DS RAM. No ROM needed.
const fs=require('node:fs'),path=require('node:path'),cp=require('node:child_process'),assert=require('node:assert/strict'),crypto=require('node:crypto');
const root=path.resolve(__dirname,'..'),work=path.resolve(root,'../build-tools/field-resolver-tests');
fs.mkdirSync(work,{recursive:true});
const ndk=path.resolve(root,'../build-tools/android-sdk/ndk/28.0.13004108/toolchains/llvm/prebuilt/windows-x86_64/bin');
const cpp=path.join(root,'app/src/main/cpp'),core=path.join(root,'melonDS-android-lib/src/AREngine.cpp');
fs.copyFileSync(core,path.join(work,'AREngine.cpp'));
for(const file of ['stdio.h','string.h','DSi.h'])fs.writeFileSync(path.join(work,file),'#pragma once\n');
fs.writeFileSync(path.join(work,'NDS.h'),`#pragma once
#include <stdint.h>
namespace melonDS {
using u8=uint8_t;using u16=uint16_t;using u32=uint32_t;using s32=int32_t;
inline u32 ROR(u32 value,u32 shift){shift&=31;return shift?(value>>shift)|(value<<(32-shift)):value;}
class NDS { public: u8* ram;u32 size;u32 faults=0;NDS(u8* r,u32 s):ram(r),size(s){}
bool valid(u32 a,u32 n){return (a>>24)==2 && n<=size-(a&(size-1));}
u8 ARM7Read8(u32 a){return valid(a,1)?ram[a&(size-1)]:0;}
u16 ARM7Read16(u32 a){return ARM7Read8(a)|(u16(ARM7Read8(a+1))<<8);}
u32 ARM7Read32(u32 a){return ARM7Read16(a)|(u32(ARM7Read16(a+2))<<16);}
void ARM7Write8(u32 a,u8 v){if(valid(a,1))ram[a&(size-1)]=v;else faults++;}
void ARM7Write16(u32 a,u16 v){ARM7Write8(a,v);ARM7Write8(a+1,v>>8);}
void ARM7Write32(u32 a,u32 v){ARM7Write16(a,v);ARM7Write16(a+2,v>>16);}
};}
`);
fs.writeFileSync(path.join(work,'AREngine.h'),`#pragma once
#include "NDS.h"
namespace melonDS {
struct Words{const u32* ptr;u32 count;const u32& operator[](u32 i)const{return ptr[i];}u32 size()const{return count;}};
struct ARCode{bool Enabled;Words Code;};
struct EmptyCodes{bool empty()const{return true;}const ARCode* begin()const{return nullptr;}const ARCode* end()const{return nullptr;}};
class AREngine { public: AREngine(melonDS::NDS&);void RunCheat(const ARCode&);void RunCheats();melonDS::NDS& NDS;EmptyCodes Cheats;};
}
`);
fs.writeFileSync(path.join(work,'Platform.h'),`#pragma once
namespace melonDS {namespace Platform {enum class LogLevel{Error,Warn};inline void Log(LogLevel,const char*,...){} }}
`);
fs.writeFileSync(path.join(work,'harness.cpp'),`#include "SoulSilverFieldResolver.h"
#include "AREngine.h"
static uint8_t ram[0x1000000];static uint32_t words[128];static SoulSilverField::Location result;
extern "C" {
uint32_t ram_ptr(){return (uint32_t)(uintptr_t)ram;}
uint32_t words_ptr(){return (uint32_t)(uintptr_t)words;}
uint32_t resolve_ram(uint32_t size){result=SoulSilverField::resolve({ram,size});return result.status;}
uint32_t resolved_table(){return result.table;}
uint32_t resolved_field(){return result.fieldSystem;}
uint32_t run_ar(uint32_t count,uint32_t size){melonDS::NDS nds(ram,size);melonDS::AREngine engine(nds);melonDS::ARCode code{true,{words,count}};engine.RunCheat(code);return nds.faults;}
}
`);
const wasm=path.join(work,'resolver.wasm');
const build=cp.spawnSync(path.join(ndk,'clang++.exe'),['--target=wasm32','-std=c++17','-O2','-ffreestanding','-nostdlib','-fno-exceptions','-fno-rtti','-I'+work,'-I'+cpp,path.join(work,'harness.cpp'),path.join(work,'AREngine.cpp'),'-Wl,--no-entry','-Wl,--export-all','-Wl,--initial-memory=33554432','-o',wasm],{encoding:'utf8',env:{...process.env,TMP:work,TEMP:work}});
if(build.status!==0)throw Error(build.stdout+'\n'+build.stderr);
(async()=>{
    const {instance}=await WebAssembly.instantiate(fs.readFileSync(wasm)),e=instance.exports;
    const tests=[];let size=0x400000;
    const ram=()=>new Uint8Array(e.memory.buffer,e.ram_ptr(),size);
    const view=()=>new DataView(e.memory.buffer,e.ram_ptr(),size);
    const off=a=>a&(size-1),w8=(a,v)=>view().setUint8(off(a),v),w16=(a,v)=>view().setUint16(off(a),v,true),w32=(a,v)=>view().setUint32(off(a),v,true);
    const r8=a=>view().getUint8(off(a)),r16=a=>view().getUint16(off(a),true);
    function field({field=0x02150000,events=0x02180000,save=0x02010000,counts=[0,0,0,0]}={}){
        const process=field+0x200,overlay=field+0x280,location=save+0x100,table=(events+0x920)&(size-1)|0x02000000;
        const manager=0x02050000;
        w32(0x0211226C,manager);w32(manager,0x0203E125);w32(manager+4,0x0203E14D);w32(manager+8,0x0203E165);w32(manager+12,0xffffffff);
        w32(0x02112280,save);w32(save,1);w32(save+4,0);w32(save+8,1);
        w32(field,process);w32(field+0x0c,save);w32(field+0x14,events);w32(field+0x20,location);w32(field+0x6c,1);
        w32(process,overlay);w32(location,29);w32(location+16,0);
        let cursor=events+0x20;
        counts.forEach((n,i)=>{w32(events+4*i,n);w32(cursor,n);w32(events+0x10+4*i,n?cursor+4:0);cursor+=4+n*[20,32,12,16][i];});
        w8(table,25);for(let i=0;i<12;i++)w8(table+8+i,3);for(let i=0;i<36;i++)w16(table+0x14+2*i,19);
        return {field,events,save,process,location,table};
    }
    function reset(newSize=0x400000){size=newSize;ram().fill(0);}
    function test(name,fn){reset();fn();tests.push({name,passed:true});}
    function resolve(){return e.resolve_ram(size);}
    function runCode(code){const words=code.trim().split(/\s+/).map(x=>parseInt(x,16));assert(words.length<=128);new Uint32Array(e.memory.buffer,e.words_ptr(),words.length).set(words);assert.equal(e.run_ar(words.length,size),0);}
    test('find active grass table at a relocated heap address',()=>{const f=field();assert.equal(resolve(),1);assert.equal(e.resolved_table(),f.table);assert.notEqual(f.table,f.save+0x32A34);});
    test('follow a second heap layout with the same SaveData',()=>{const f=field({field:0x02250000,events:0x02330000});assert.equal(resolve(),1);assert.equal(e.resolved_table(),f.table);});
    test('parse populated NARC event headers and typed records',()=>{const f=field({counts:[1,2,1,1]});assert.equal(resolve(),1);assert.equal(e.resolved_table(),f.table);});
    test('no arbitrary unlinked encounter-shaped RAM is accepted',()=>{const f=field();w32(f.field+0x0c,0);assert.equal(resolve(),0);});
    test('inactive field is rejected',()=>{const f=field();w32(f.field+0x6c,0);assert.equal(resolve(),0);});
    test('an in-game application owning the field is rejected',()=>{const f=field();w32(f.process+4,0x02123400);assert.equal(resolve(),0);});
    test('two distinct active tables are ambiguous and rejected',()=>{field();field({field:0x02250000,events:0x02330000});assert.equal(resolve(),2);});
    test('a map without walking encounters is identified',()=>{const f=field();w8(f.table,0);assert.equal(resolve(),3);});
    test('zero encounter species cannot pass readiness',()=>{const f=field();w16(f.table+0x14,0);assert.equal(resolve(),3);});
    test('invalid level cannot pass readiness',()=>{const f=field();w8(f.table+8,101);assert.equal(resolve(),3);});
    test('an out of bounds events pointer is rejected without a read fault',()=>{const f=field();w32(f.field+0x14,0x023ffff0);assert.equal(resolve(),0);});
    test('IO addresses cannot be treated as pointers',()=>{const f=field();w32(f.field+0x14,0x04000130);assert.equal(resolve(),0);});
    test('a location outside the matching SaveData is rejected',()=>{const f=field();w32(f.field+0x20,0x02100000);assert.equal(resolve(),0);});
    test('corrupt event counts are rejected',()=>{const f=field();w32(f.events,0xffffffff);assert.equal(resolve(),0);});
    test('corrupt parsed event-array pointers are rejected',()=>{const f=field({counts:[1,0,0,0]});w32(f.events+0x10,f.events+0x100);assert.equal(resolve(),0);});
    test('DS mirrored pointer values resolve to canonical RAM',()=>{const f=field({save:0x02410000,events:0x02580000});assert.equal(resolve(),1);assert.equal(e.resolved_table(),f.table);});
    test('DSi 16 MB RAM with a relocated high field heap is supported',()=>{reset(0x1000000);const f=field({field:0x02A50000,events:0x02B00000});assert.equal(resolve(),1);assert.equal(e.resolved_table(),f.table);});
    test('OverlayManager and SaveData are distinct and only the actual SaveData pointer is followed',()=>{const f=field();assert.equal(resolve(),1);w32(0x02112280,0x02050000);assert.equal(resolve(),0);assert.notEqual(f.save,0x02050000);});
    test('invalid SaveData BOOL headers are rejected',()=>{const f=field();w32(f.save,0x0203E125);assert.equal(resolve(),0);});
    const fixtures=JSON.parse(fs.readFileSync(path.join(root,'app/build/test-artifacts/soulsilver-encounters.json'),'utf8'));
    assert.equal(fixtures.length,18);
    test('unchanged real AR interpreter reproduces legacy fixed-offset failure on relocated data',()=>{
        const f=field();runCode(fixtures[0].legacyCode);
        assert.equal(r16(f.table+0x14),19);assert.equal(r8(f.table+8),3);
        assert.equal(r16(0x02050000+0x32A48),fixtures[0].pokemon);
    });
    for(const program of fixtures)test(`real Kotlin program + actual AR interpreter: table ${program.table.toString(16)}, species ${program.pokemon}, level ${program.level}`,()=>{
        const f=field({events:program.table-0x920});assert.equal(resolve(),1);assert.equal(e.resolved_table(),program.table);
        const expected=Buffer.from(ram());
        for(let i=0;i<40;i++)expected.writeUInt16LE(program.pokemon,off(f.table+0x14+2*i));
        for(let i=0;i<12;i++)expected.writeUInt8(program.level,off(f.table+8+i));
        runCode(program.code);
        assert.deepEqual(Buffer.from(ram()),expected,'writes must be confined to the resolved table, preserving bags, saves and every other RAM byte');
        assert.equal(resolve(),1);assert.equal(e.resolved_table(),f.table);
    });
    let deviceRamTest=null;
    const deviceArg=process.argv.indexOf('--device-ram');
    if(deviceArg>=0){
        const captured=fs.readFileSync(process.argv[deviceArg+1]);assert.equal(captured.length,0x400000);
        let realTable=0,realField=0,realSave=0,realManager=0;
        test('captured Y700 RAM resolves using the actual SaveData pointer',()=>{
            ram().set(captured);assert.equal(resolve(),1);realTable=e.resolved_table();realField=e.resolved_field();
            realSave=view().getUint32(0x112280,true);realManager=view().getUint32(0x11226c,true);
            assert.notEqual(realManager,realSave);assert.equal(realTable,0x022A268C);assert.equal(realField,0x022A0C20);
        });
        test('captured Y700 OverlayManager cannot be mistaken for SaveData',()=>{
            ram().set(captured);w32(0x02112280,realManager);assert.equal(resolve(),0);
        });
        test('actual Kotlin AR program updates captured Y700 table without touching any other RAM bytes',()=>{
            ram().set(captured);const program=fixtures.find(p=>p.pokemon===249&&p.level===50);
            const bound=program.code.replaceAll(program.table.toString(16).toUpperCase().padStart(8,'0'),realTable.toString(16).toUpperCase().padStart(8,'0'));
            const expected=Buffer.from(captured);for(let i=0;i<40;i++)expected.writeUInt16LE(249,off(realTable+0x14+2*i));
            for(let i=0;i<12;i++)expected.writeUInt8(50,off(realTable+8+i));
            runCode(bound);assert.deepEqual(Buffer.from(ram()),expected);assert.equal(resolve(),1);
        });
        deviceRamTest={source_sha256:crypto.createHash('sha256').update(captured).digest('hex'),main_manager:realManager,save_data:realSave,field:realField,table:realTable,
            replay_verified:true,other_RAM_unchanged:true,method:'Offline replay on a read-only capture from authorized Y700; live gameplay confirmation tracked separately'};
    }
    const report={passed:true,total:tests.length,method:'Production C++ resolver and byte-identical melonDS AREngine.cpp compiled to WASM; generated Kotlin AR programs; synthetic DS/DSi RAM',deviceRamTest,
        core_sha256:crypto.createHash('sha256').update(fs.readFileSync(core)).digest('hex'),resolver_sha256:crypto.createHash('sha256').update(fs.readFileSync(path.join(cpp,'SoulSilverFieldResolver.h'))).digest('hex'),
        on_device_tested:false,tests};
    fs.writeFileSync(path.join(root,'ENCOUNTER_RESOLVER_VERIFICATION.json'),JSON.stringify(report,null,2));
    console.log(JSON.stringify({passed:true,native_tests:tests.length,legacy_failure_reproduced:true,generated_programs:fixtures.length,other_RAM_unchanged:true},null,2));
})().catch(e=>{console.error(e);process.exitCode=1;});
