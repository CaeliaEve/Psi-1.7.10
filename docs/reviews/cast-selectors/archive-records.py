"""Archive this stage's original text evidence and verify actual Git blobs."""
import hashlib
import json
from pathlib import Path
import shutil
import subprocess
import sys

root = Path('E:/codex/Psi-1.7.10')
workspace = root / '.superpowers/sdd/2026-10-30-psi-legacy-cast-selectors'
archive = root / 'docs/reviews/cast-selectors'

def sha(data):
    return hashlib.sha256(data).hexdigest()

mode = sys.argv[1]
if mode == 'copy':
    archive.mkdir(parents=True, exist_ok=True)
    records = {}
    excluded = []
    for source in sorted(workspace.rglob('*')):
        if not source.is_file() or '__pycache__' in source.parts:
            continue
        relative = source.relative_to(workspace)
        if source.suffix.lower() in ('.class', '.jar', '.hprof', '.bin', '.pyc', '.zip', '.png'):
            excluded.append(dict(path=relative.as_posix(), size=source.stat().st_size,
                sha256=sha(source.read_bytes()), retained_locally=True))
            continue
        target = archive / relative
        target.parent.mkdir(parents=True, exist_ok=True)
        shutil.copyfile(source, target)
        data = source.read_bytes()
        assert target.read_bytes() == data, relative
        records[relative.as_posix()] = sha(data)
    (archive / '.gitattributes').write_bytes(b'* -text -whitespace\n')
    (archive / 'manifest.json').write_text(json.dumps(dict(
        source_workspace=str(workspace), record_count=len(records), records=records,
        excluded_binary_records=excluded), ensure_ascii=False, indent=2)+'\n', encoding='utf-8')
    print(f'Archived {len(records)} original text records; copied bytes verified; {len(excluded)} binaries retained locally')
elif mode in ('index', 'HEAD'):
    manifest = json.loads((archive / 'manifest.json').read_text(encoding='utf-8'))
    refs = [(':' if mode == 'index' else 'HEAD:') + (archive / name).relative_to(root).as_posix() for name in manifest['records']]
    data = subprocess.check_output(['git','cat-file','--batch'],cwd=root,input=('\n'.join(refs)+'\n').encode('utf-8'))
    offset = 0
    for name, expected in manifest['records'].items():
        end = data.index(b'\n',offset)
        header = data[offset:end].split()
        assert len(header) == 3 and header[1] == b'blob', (mode,name,header)
        size = int(header[2])
        offset = end + 1
        blob = data[offset:offset+size]
        assert len(blob) == size and data[offset+size:offset+size+1] == b'\n',name
        assert sha(blob) == expected,(mode,name)
        offset += size + 1
    assert offset == len(data)
    print(f"Verified {manifest['record_count']} actual {mode} Git blobs")
else:
    raise ValueError(mode)
