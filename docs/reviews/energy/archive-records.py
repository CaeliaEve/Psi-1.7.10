"""Archive this plan's raw records and verify their actual staged Git blobs."""
import hashlib
import json
import pathlib
import shutil
import subprocess
import sys

workspace = pathlib.Path(__file__).resolve().parent
root = workspace.parents[2]
destination = root / "docs/reviews/energy"

if sys.argv[1] == "copy":
    code_commit, reviewed_head = sys.argv[2:]
    assert not destination.exists(), "Existing review archive must not be overwritten"
    files = []
    for source in sorted(workspace.rglob("*")):
        if not source.is_file() or "__pycache__" in source.parts:
            continue
        relative = source.relative_to(workspace)
        target = destination / relative
        target.parent.mkdir(parents=True, exist_ok=True)
        shutil.copyfile(source, target)
        original = hashlib.sha256(source.read_bytes()).hexdigest()
        assert hashlib.sha256(target.read_bytes()).hexdigest() == original, relative
        files.append({"path": relative.as_posix(), "sha256": original})
    (destination / ".gitattributes").write_text(
        "# Preserve original record bytes and diagnostic whitespace.\n"
        "* -text whitespace=blank-at-eol,blank-at-eof,space-before-tab,cr-at-eol\n"
        "evidence/** -whitespace\n",
        encoding="utf-8",
    )
    (destination / "manifest.json").write_text(
        json.dumps({
            "scope": "Raw energy plan records; unit/build/artifact checks only, no game launch.",
            "code_commit": code_commit,
            "reviewed_head": reviewed_head,
            "files": files,
        }, ensure_ascii=False, indent=2) + "\n",
        encoding="utf-8",
    )
    print(f"Copied and SHA-256 verified {len(files)} original records")
elif sys.argv[1] == "verify-staged":
    manifest = json.loads((destination / "manifest.json").read_text(encoding="utf-8"))
    for record in manifest["files"]:
        path = (destination / record["path"]).relative_to(root).as_posix()
        blob = subprocess.check_output(["git", "show", f":{path}"], cwd=root)
        assert hashlib.sha256(blob).hexdigest() == record["sha256"], path
    print(f"Verified {len(manifest['files'])} actual staged Git blobs against raw SHA-256 manifest")
else:
    raise SystemExit("Use copy CODE_COMMIT REVIEWED_HEAD or verify-staged")
