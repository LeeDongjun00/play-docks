"""Check the packaged ARM64 libraries, their ELF segments and core JNI exports."""
import argparse
import struct
from zipfile import ZipFile

REQUIRED = {
    "libmelonDS-android-frontend.so": b"Java_me_magnum_melonds_",
    "libplaydock_gameboy.so": b"Java_me_magnum_melonds_playdock_GameBoyNative_open",
    "libplaydock_mgba.so": b"retro_load_game",
    "libppsspp_jni.so": b"Java_org_ppsspp_ppsspp_NativeApp_init",
    "libyuzu-android.so": b"Java_org_yuzu_yuzu_1emu_NativeLibrary_run",
}
CORE_LIBRARIES = {
    "nds": {"libmelonDS-android-frontend.so"},
    "gameboy": {"libplaydock_gameboy.so", "libplaydock_mgba.so"},
    "psp": {"libppsspp_jni.so"},
    "switch": {"libyuzu-android.so", "libfile_redirect_hook.so", "libgsl_alloc_hook.so",
               "libhook_impl.so", "libmain_hook.so"},
}
ANDROID_LIBRARIES = {
    "libaaudio.so", "libandroid.so", "libcamera2ndk.so", "libc.so", "libdl.so",
    "libEGL.so", "libGLESv2.so", "libGLESv3.so", "libjnigraphics.so", "liblog.so",
    "libm.so", "libmediandk.so", "libOpenSLES.so", "libvulkan.so", "libz.so",
}


def verify_library(name, data):
    if data[:6] != b"\x7fELF\x02\x01" or struct.unpack_from("<H", data, 18)[0] != 183:
        raise ValueError(f"{name} is not little-endian ELF64 AArch64")
    offset = struct.unpack_from("<Q", data, 32)[0]
    entry_size, count = struct.unpack_from("<HH", data, 54)
    segments = []
    for index in range(count):
        segment = struct.unpack_from("<II6Q", data, offset + index * entry_size)
        segments.append(segment)
        kind, _, file_offset, virtual, _, _, _, alignment = segment
        if kind == 1 and (alignment < 16384 or file_offset % 16384 != virtual % 16384):
            raise ValueError(f"{name} has a PT_LOAD segment without 16 KiB alignment")
    marker = REQUIRED.get(name)
    if marker is not None and marker + (b"" if name.startswith("libmelonDS") else b"\0") not in data:
        raise ValueError(f"{name} is missing {marker.decode('ascii')}")
    dynamic = next(part for part in segments if part[0] == 2)
    tags = []
    for index in range(dynamic[2], dynamic[2] + dynamic[5], 16):
        tag, value = struct.unpack_from("<qQ", data, index)
        if tag == 0:
            break
        tags.append((tag, value))
    strings = next(value for tag, value in tags if tag == 5)
    base = next(part for part in segments if part[0] == 1 and part[3] <= strings < part[3] + part[5])
    table_offset = base[2] + strings - base[3]
    dependencies = set()
    for tag, value in tags:
        if tag == 1:
            start = table_offset + value
            dependencies.add(data[start:data.index(b"\0", start)].decode("ascii"))
    return dependencies


def main():
    cli = argparse.ArgumentParser(description=__doc__)
    cli.add_argument("apk")
    cli.add_argument("--core", choices=("all", *CORE_LIBRARIES), default="all")
    args = cli.parse_args()
    with ZipFile(args.apk) as apk:
        libraries = {name.split("/")[-1]: name for name in apk.namelist()
                     if name.startswith("lib/") and name.endswith(".so")}
        core_libraries = set.union(*CORE_LIBRARIES.values())
        expected = core_libraries if args.core == "all" else CORE_LIBRARIES[args.core]
        missing_cores = expected - libraries.keys()
        unexpected_cores = (core_libraries - expected) & libraries.keys()
        if missing_cores or unexpected_cores:
            raise ValueError(f"Wrong libraries for {args.core}: missing {sorted(missing_cores)}, "
                             f"unexpected {sorted(unexpected_cores)}")
        for name, member in sorted(libraries.items()):
            if not member.startswith("lib/arm64-v8a/"):
                raise ValueError(f"Unexpected ABI: {member}")
            dependencies = verify_library(name, apk.read(member))
            missing = dependencies - (libraries.keys() | ANDROID_LIBRARIES)
            if missing:
                raise ValueError(f"{name} has unresolved dependencies: {sorted(missing)}")
            print(f"{name}: ELF64 AArch64, 16 KiB PT_LOAD alignment, {len(dependencies)} dependencies")


if __name__ == "__main__":
    main()
