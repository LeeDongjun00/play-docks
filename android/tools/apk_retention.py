"""Keep the verified deliverable and explicitly retained tests; remove app APK duplicates."""
from pathlib import Path
import argparse
import hashlib
import json


def keep_latest_apk(keep_apk, expected_sha256=None, preserve=()):
    workspace = Path(__file__).resolve().parents[2]
    delivery = (workspace / 'dist').resolve()
    keep = Path(keep_apk).resolve(strict=True)
    if keep.parent != delivery or keep.suffix.lower() != '.apk':
        raise ValueError('The verified deliverable must be an APK directly inside workspace/dist.')
    actual_hash = hashlib.sha256(keep.read_bytes()).hexdigest()
    if expected_sha256 and actual_hash.lower() != expected_sha256.lower():
        raise ValueError('Latest APK checksum mismatch; no files deleted.')
    retained = {keep, *(Path(p).resolve(strict=True) for p in preserve)}
    scopes = [delivery, workspace / 'melonDS-y700/dist',
              workspace / 'melonDS-y700/app/build/outputs/apk',
              workspace / 'performance-optimized/melonDS-y700/dist',
              workspace / 'performance-optimized/melonDS-y700/app/build/outputs/apk']
    candidates = set()
    for scope in scopes:
        scope = scope.resolve()
        if not scope.is_relative_to(workspace):
            raise ValueError('Cleanup folder is outside the workspace.')
        if scope.exists():
            for file in scope.rglob('*.apk'):
                resolved = file.resolve(strict=True)
                if file.is_symlink() or not resolved.is_relative_to(scope) or not resolved.is_file():
                    raise ValueError('Unexpected APK path; no cleanup performed.')
                if resolved not in retained:
                    candidates.add(resolved)
    removed = []
    for file in sorted(candidates):
        size = file.stat().st_size
        file.unlink()
        removed.append({'path': str(file), 'bytes': size})
    assert keep.is_file() and hashlib.sha256(keep.read_bytes()).hexdigest() == actual_hash
    report = {'kept': str(keep), 'sha256': actual_hash, 'preserved_tests': [str(p) for p in retained if p != keep],
              'removed_count': len(removed), 'removed_bytes': sum(f['bytes'] for f in removed), 'removed': removed}
    (delivery / 'apk-cleanup.json').write_text(json.dumps(report, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')
    return report


if __name__ == '__main__':
    parser = argparse.ArgumentParser()
    parser.add_argument('keep_apk')
    parser.add_argument('--sha256')
    parser.add_argument('--preserve', action='append', default=[])
    args = parser.parse_args()
    print(json.dumps(keep_latest_apk(args.keep_apk, args.sha256, args.preserve), ensure_ascii=False, indent=2))
