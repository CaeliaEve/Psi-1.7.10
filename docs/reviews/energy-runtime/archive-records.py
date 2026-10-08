"""Archive this stage's text evidence without deleting its local heap dump."""
import hashlib
import json
import pathlib
import shutil
import subprocess
import sys

root = pathlib.Path(__file__).resolve().parents[3]
workspace = root / '.superpowers/sdd/2026-10-08-psi-legacy-energy-runtime'
archive = root / 'docs/reviews/energy-runtime'
mode = sys.argv[1]

def sha(data):
    return hashlib.sha256(data).hexdigest()

if mode == 'copy':
    archive.mkdir(parents=True, exist_ok=True)
    records = {}
    excluded = []
    for source in sorted(workspace.rglob('*')):
        if not source.is_file() or '__pycache__' in source.parts:
            continue
        relative = source.relative_to(workspace)
        # Gradle binary results and heap dumps are not the textual evidence archive.
        if source.suffix.lower() in ('.hprof', '.bin', '.class', '.jar', '.pyc'):
            excluded.append(dict(path=relative.as_posix(), size=source.stat().st_size,
                sha256=sha(source.read_bytes()), retained_locally=True))
            continue
        target = archive / relative
        target.parent.mkdir(parents=True, exist_ok=True)
        shutil.copyfile(source, target)
        original = source.read_bytes()
        assert target.read_bytes() == original, relative
        records[relative.as_posix()] = sha(original)
    (archive / '.gitattributes').write_bytes(b'* -text -whitespace\n')
    (archive / 'manifest.json').write_text(json.dumps(dict(
        source_workspace=str(workspace), record_count=len(records), records=records,
        excluded_binary_records=excluded), ensure_ascii=False, indent=2) + '\n', encoding='utf-8')
    print(f'Archived {len(records)} original text records; all copied bytes verified; {len(excluded)} binaries retained locally')
elif mode in ('index', 'HEAD'):
    manifest = json.loads((archive / 'manifest.json').read_text(encoding='utf-8'))
    refs = []
    for name, digest in manifest['records'].items():
        relative = (archive / name).relative_to(root).as_posix()
        refs.append(':' + relative if mode == 'index' else 'HEAD:' + relative)
    output = subprocess.check_output(['git', 'cat-file', '--batch'], cwd=root,
        input=('\n'.join(refs) + '\n').encode('utf-8'))
    offset = 0
    for name, digest in manifest['records'].items():
        end = output.index(b'\n', offset)
        header = output[offset:end].split()
        assert len(header) == 3 and header[1] == b'blob', (mode, name, header)
        size = int(header[2])
        offset = end + 1
        blob = output[offset:offset + size]
        assert len(blob) == size and output[offset + size:offset + size + 1] == b'\n', name
        assert sha(blob) == digest, (mode, name)
        offset += size + 1
    assert offset == len(output)
    print(f"Verified {manifest['record_count']} actual {mode} Git blobs")
else:
    raise ValueError(mode)
