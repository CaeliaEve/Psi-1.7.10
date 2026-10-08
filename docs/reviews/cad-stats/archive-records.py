"""Copy this plan's records byte-for-byte, without deleting the workspace."""
import hashlib
import json
import pathlib
import shutil
import subprocess
import sys

root = pathlib.Path(__file__).resolve().parents[3]
workspace = root / '.superpowers/sdd/2026-10-08-psi-legacy-cad-stats'
archive = root / 'docs/reviews/cad-stats'
mode = sys.argv[1]

def sha(data):
    return hashlib.sha256(data).hexdigest()

if mode == 'copy':
    archive.mkdir(parents=True, exist_ok=True)
    records = {}
    for source in sorted(workspace.rglob('*')):
        if not source.is_file() or '__pycache__' in source.parts:
            continue
        relative = source.relative_to(workspace)
        target = archive / relative
        target.parent.mkdir(parents=True, exist_ok=True)
        shutil.copyfile(source, target)
        original = source.read_bytes()
        assert target.read_bytes() == original, relative
        records[relative.as_posix()] = sha(original)
    (archive / '.gitattributes').write_bytes(b'* -text -whitespace\n')
    (archive / 'manifest.json').write_text(json.dumps(dict(
        source_workspace=str(workspace), record_count=len(records), records=records),
        ensure_ascii=False, indent=2) + '\n', encoding='utf-8')
    print(f'Archived {len(records)} original records; all copied bytes verified')
elif mode in ('index', 'HEAD'):
    manifest = json.loads((archive / 'manifest.json').read_text(encoding='utf-8'))
    for name, digest in manifest['records'].items():
        relative = (archive / name).relative_to(root).as_posix()
        ref = ':' + relative if mode == 'index' else 'HEAD:' + relative
        blob = subprocess.check_output(['git', 'show', ref], cwd=root)
        assert sha(blob) == digest, (mode, name)
    print(f"Verified {manifest['record_count']} actual {mode} Git blobs")
else:
    raise ValueError(mode)
