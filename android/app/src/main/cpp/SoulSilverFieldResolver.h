#ifndef SOULSILVER_FIELD_RESOLVER_H
#define SOULSILVER_FIELD_RESOLVER_H

#include <stdint.h>

// Layout provenance: pret/pokeheartgold include/field_system.h,
// include/map_events_internal.h, include/wild_encounter.h, src/map_events.c.
// No heap distance relative to SaveData is assumed. All reads are bounded RAM
// reads. A single linked, active field table must be found before any write.
namespace SoulSilverField {
enum Status : uint32_t { NotFound = 0, Ready = 1, Ambiguous = 2, NoGrassData = 3 };
struct Location {
    uint32_t status = NotFound;
    uint32_t saveData = 0;
    uint32_t fieldSystem = 0;
    uint32_t mapEvents = 0;
    uint32_t table = 0;
};

struct Ram {
    const uint8_t* bytes;
    uint32_t size;
    bool contains(uint32_t address, uint32_t length) const {
        if ((size != 0x400000 && size != 0x1000000) || (address >> 24) != 2) return false;
        const uint32_t offset = address & (size - 1);
        return length <= size - offset;
    }
    uint32_t canonical(uint32_t address) const { return 0x02000000 | (address & (size - 1)); }
    uint32_t read8(uint32_t address) const { return bytes[address & (size - 1)]; }
    uint32_t read16(uint32_t address) const { return read8(address) | read8(address + 1) << 8; }
    uint32_t read32(uint32_t address) const { return read16(address) | read16(address + 2) << 16; }
    bool pointer(uint32_t address, uint32_t length) const { return !(address & 3) && contains(address, length); }
};

inline bool validEvents(const Ram& ram, uint32_t events) {
    if (!ram.pointer(events, 0x9E4)) return false;
    const uint32_t recordSizes[] = {20, 32, 12, 16};
    uint32_t cursor = events + 0x20;
    for (uint32_t i = 0; i < 4; i++) {
        const uint32_t count = ram.read32(events + i*4);
        if (count > 0x800 / recordSizes[i] || cursor + 4 > events + 0x820) return false;
        if (ram.read32(cursor) != count) return false;
        const uint32_t pointer = ram.read32(events + 0x10 + i*4);
        if (count == 0) {
            if (pointer != 0) return false;
        } else if (!ram.pointer(pointer, count * recordSizes[i]) || ram.canonical(pointer) != ram.canonical(cursor + 4)) return false;
        cursor += 4 + count * recordSizes[i];
        if (cursor > events + 0x820) return false;
    }
    return true;
}

inline bool validField(const Ram& ram, uint32_t field, uint32_t save, Location& result) {
    if (!ram.pointer(field, 0x128) || ram.read32(field + 0x0C) != save || ram.read32(field + 0x6C) != 1) return false;
    const uint32_t process = ram.read32(field);
    if (!ram.pointer(process, 0x10) || !ram.pointer(ram.read32(process), 4)) return false;
    // No in-game application (bag, party screen, etc.) may own the field.
    if (ram.read32(process + 4) != 0 || ram.read32(process + 8) > 1 || ram.read32(process + 12) != 0) return false;
    const uint32_t location = ram.read32(field + 0x20);
    if (!ram.pointer(location, 20)) return false;
    // Current Location is held in the same SaveData's dynamic region.
    const uint32_t loc = ram.canonical(location), saved = ram.canonical(save);
    if (loc < saved + 0x10 || loc > saved + 0x23010 - 20 || ram.read32(location) >= 4096 || ram.read32(location + 16) > 3) return false;
    const uint32_t events = ram.read32(field + 0x14);
    if (!validEvents(ram, events)) return false;
    result.saveData = save;
    result.fieldSystem = field;
    result.mapEvents = events;
    result.table = ram.canonical(events + 0x920);
    return true;
}

inline bool validGrass(const Ram& ram, uint32_t table) {
    if (!ram.pointer(table, 0xC4) || ram.read8(table) == 0) return false;
    for (uint32_t i = 0; i < 12; i++) {
        const uint32_t level = ram.read8(table + 8 + i);
        if (level < 1 || level > 100) return false;
    }
    for (uint32_t i = 0; i < 36; i++) {
        const uint32_t species = ram.read16(table + 0x14 + 2*i);
        if (species < 1 || species > 493) return false;
    }
    return true;
}

inline Location resolve(const Ram& ram) {
    Location found;
    // 0x0211226C is the main OverlayManager pointer, not SaveData.
    // The Korean retail ROM's actual SaveData pointer is at 0x02112280.
    if (!ram.pointer(0x02112280, 4)) return found;
    const uint32_t save = ram.read32(0x02112280);
    if (!ram.pointer(save, 0x2330C)) return found;
    // SaveData begins with three BOOLs. Do not accept an overlay template's
    // executable function pointers as a SaveData header again.
    if (ram.read32(save) > 1 || ram.read32(save + 4) > 1 || ram.read32(save + 8) > 1) return found;
    // Search for FieldSystem.saveData references, then verify the linked
    // process, current Location, parsed event headers and encounter structure.
    // This scan is performed only while applying/reading this selected cheat.
    for (uint32_t offset = 0x0C; offset + 4 <= ram.size; offset += 4) {
        const uint32_t address = 0x02000000 + offset;
        if (ram.read32(address) != save) continue;
        Location candidate;
        if (!validField(ram, address - 0x0C, save, candidate)) continue;
        if (found.table != 0 && found.table != candidate.table) {
            found.status = Ambiguous;
            return found;
        }
        found = candidate;
    }
    if (found.table != 0) found.status = validGrass(ram, found.table) ? Ready : NoGrassData;
    return found;
}
}
#endif
