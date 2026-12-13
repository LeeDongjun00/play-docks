"""Package and byte-verify the play-dock corresponding source tree."""
import hashlib
import os
from pathlib import Path
from tempfile import NamedTemporaryFile
from zipfile import ZipFile, ZIP_DEFLATED

ROOT = Path(__file__).resolve().parents[1]
ROOT_ENTRIES = (".gitignore", "AGENTS.md", "README.md", "android", "docs", "scripts", "vendor", "windows")
GENERATED = {".git", ".gradle", ".kotlin", ".cxx", "__pycache__", "node_modules"}
EXCLUDED_SUFFIXES = {".apk", ".apks", ".keystore", ".jks", ".p12", ".pfx", ".pem", ".key", ".nsp", ".xci"}


def include(path):
    return path.suffix.lower() not in EXCLUDED_SUFFIXES and path.name.lower() not in {"local.properties", ".git"}


def source_paths():
    for name in ROOT_ENTRIES:
        start = ROOT / name
        if start.is_file():
            yield start
            continue
        for base, dirs, names in os.walk(start):
            parent = Path(base)
            prefix = parent.relative_to(ROOT).parts
            dirs[:] = sorted(d for d in dirs if d not in GENERATED and
                             not (d == "build" and prefix[0] == "android" and len(prefix) <= 2))
            for candidate in sorted(names):
                path = parent / candidate
                if include(path):
                    yield path


def sha256(stream):
    result = hashlib.sha256()
    for chunk in iter(lambda: stream.read(256 * 1024), b""):
        result.update(chunk)
    return result.hexdigest()


def main():
    dist = ROOT / "dist"
    dist.mkdir(exist_ok=True)
    with ZipFile(ROOT / "vendor/Eden-Y700-Source.zip") as eden:
        for name in eden.namelist():
            if not include(Path(name)):
                raise ValueError(f"Excluded material in Eden source archive: {name}")

    paths = {path.relative_to(ROOT).as_posix(): path for path in source_paths()}
    destination = dist / "play-dock-source.zip"
    with NamedTemporaryFile(prefix="source-", suffix=".zip", dir=dist, delete=False) as pending:
        temp = Path(pending.name)
    try:
        with ZipFile(temp, "w", ZIP_DEFLATED, compresslevel=5) as archive:
            for name, path in paths.items():
                archive.write(path, name)
        with ZipFile(temp) as archive:
            if set(archive.namelist()) != paths.keys():
                raise ValueError("Archive file list does not match the workspace")
            for name, path in paths.items():
                with archive.open(name) as packed, path.open("rb") as original:
                    if sha256(packed) != sha256(original):
                        raise ValueError(f"Archive and workspace differ: {name}")
        temp.replace(destination)
    finally:
        temp.unlink(missing_ok=True)
    with destination.open("rb") as archive:
        digest = sha256(archive)
    print(f"{len(paths)} files verified. SHA-256 {digest}")
    print(destination)


if __name__ == "__main__":
    main()
