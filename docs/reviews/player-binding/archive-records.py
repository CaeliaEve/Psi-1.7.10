"""Archive raw player-binding records; verify actual staged or committed blobs."""
import hashlib
import json
import pathlib
import shutil
import subprocess
import sys

workspace = pathlib.Path(__file__).resolve().parent
root = workspace.parents[2]
destination = root / 'docs/reviews/player-binding'
mode = sys.argv[1]
if mode == 'copy':
    code_commit, reviewed_head = sys.argv[2:]
    assert not destination.exists(), 'Existing archive must not be overwritten'
    files = []
    for source in sorted(workspace.rglob('*')):
        if not source.is_file() or '__pycache__' in source.parts:
            continue
        relative = source.relative_to(workspace)
        target = destination / relative
        target.parent.mkdir(parents=True, exist_ok=True)
        shutil.copyfile(source, target)
        digest = hashlib.sha256(source.read_bytes()).hexdigest()
        assert hashlib.sha256(target.read_bytes()).hexdigest() == digest, relative
        files.append({'path': relative.as_posix(), 'sha256': digest})
    (destination / '.gitattributes').write_text(
        '# Preserve original diagnostic bytes, including whitespace.\n* -text -whitespace\n',
        encoding='utf-8')
    (destination / 'manifest.json').write_text(json.dumps({
        'scope': 'Real engine-class fixture/unit/build/artifact checks; no game launch',
        'code_commit': code_commit, 'reviewed_head': reviewed_head, 'files': files
    }, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')
    print(f'Copied and verified {len(files)} raw records')
elif mode in ('verify-staged', 'verify-head'):
    manifest = json.loads((destination / 'manifest.json').read_text(encoding='utf-8'))
    for record in manifest['files']:
        path = (destination / record['path']).relative_to(root).as_posix()
        revision = ':' + path if mode == 'verify-staged' else 'HEAD:' + path
        blob = subprocess.check_output(['git', 'show', revision], cwd=root)
        assert hashlib.sha256(blob).hexdigest() == record['sha256'], path
    print(f'Verified {len(manifest["files"])} actual {mode} blobs')
else:
    raise SystemExit('Use copy CODE_COMMIT REVIEWED_HEAD, verify-staged or verify-head')
