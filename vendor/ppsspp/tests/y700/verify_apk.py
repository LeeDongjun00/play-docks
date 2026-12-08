"""Offline checks of the shipped APK; does not claim device/game compatibility."""
import configparser
import hashlib
from pathlib import Path
import struct
import sys
import zipfile

apk = Path(sys.argv[1])
game_ids = (
    "ULUS10466", "ULES01376", "ULJS00224", "NPUH10047",
    "ULAS42214", "ULJS19054", "NPJH50184",
)
with zipfile.ZipFile(apk) as archive:
    names = archive.namelist()
    assert "classes.dex" in names, "Missing Android code"
    libraries = [name for name in names if name.startswith("lib/") and name.endswith(".so")]
    assert libraries, "Missing native emulator"
    assert all(name.startswith("lib/arm64-v8a/") for name in libraries), libraries
    assert "lib/arm64-v8a/libppsspp_jni.so" in libraries, libraries
    for name in libraries:
        data = archive.read(name)
        assert data[:6] == b"\x7fELF\x02\x01", f"Not ELF64 little endian: {name}"
        assert struct.unpack_from("<H", data, 18)[0] == 183, f"Not AArch64: {name}"
        phoff = struct.unpack_from("<Q", data, 32)[0]
        phentsize, phnum = struct.unpack_from("<HH", data, 54)
        loads = 0
        for index in range(phnum):
            entry = phoff + index * phentsize
            if struct.unpack_from("<I", data, entry)[0] != 1:
                continue
            loads += 1
            offset, address = struct.unpack_from("<QQ", data, entry + 8)
            alignment = struct.unpack_from("<Q", data, entry + 48)[0]
            assert alignment >= 16384, f"ELF segment is not 16KB aligned: {name}"
            assert (address - offset) % 16384 == 0, f"Invalid 16KB mapping: {name}"
        assert loads, f"Missing ELF load segments: {name}"
    compat = configparser.ConfigParser(strict=False, inline_comment_prefixes=("#", ";"))
    compat.read_string(archive.read("assets/compat.ini").decode("utf-8-sig"))
    for section in ("RequireDefaultCPUClock", "ForceMax60FPS", "MoreAccurateVMMUL"):
        for game_id in game_ids:
            assert compat.getboolean(section, game_id), f"Missing Tekken 6 fix: {section}/{game_id}"
    assert "assets/lang/ko_KR.ini" in names, "Korean UI translation is missing"
print(f"PASS: ARM64 emulator, {len(libraries)} ELF libraries with 16KB support, Korean UI, 21 Tekken 6 compatibility entries")
print(f"SHA256: {hashlib.sha256(apk.read_bytes()).hexdigest()}")
