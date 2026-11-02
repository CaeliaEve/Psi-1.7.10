"""Audit original run records and the actual cast-selector runtime artifact."""
from collections import Counter
import hashlib
import json
from pathlib import Path
import struct
import subprocess
import sys
import xml.etree.ElementTree as ET
import zipfile

ROOT = Path("E:/codex/Psi-1.7.10")
SPACE = ROOT / ".superpowers/sdd/2026-10-30-psi-legacy-cast-selectors"
RECORDS = SPACE / "evidence/controller"


def sha(data):
    return hashlib.sha256(data).hexdigest()


def git(*arguments):
    return subprocess.check_output(["git", *arguments], cwd=ROOT)


def tests(folder):
    names = Counter()
    totals = dict(suites=0, tests=0, failures=0, errors=0, skipped=0)
    for file in sorted(folder.glob("TEST-*.xml")):
        suite = ET.parse(file).getroot()
        totals["suites"] += 1
        for key in ("tests", "failures", "errors", "skipped"):
            totals[key] += int(suite.get(key, "0"))
        for case in suite.findall("testcase"):
            names[(case.get("classname"), case.get("name"))] += 1
    return totals, [
        dict(classname=classname, name=name, count=count)
        for (classname, name), count in sorted(names.items())
    ]


def strings(data):
    assert data[:4] == b"\xca\xfe\xba\xbe"
    count = struct.unpack_from(">H", data, 8)[0]
    offset, index, values = 10, 1, []
    widths = {3: 4, 4: 4, 5: 8, 6: 8, 7: 2, 8: 2, 9: 4, 10: 4, 11: 4,
              12: 4, 15: 3, 16: 2, 17: 4, 18: 4, 19: 2, 20: 2}
    while index < count:
        tag = data[offset]
        offset += 1
        if tag == 1:
            length = struct.unpack_from(">H", data, offset)[0]
            offset += 2
            values.append(data[offset:offset + length].decode("utf-8", "replace"))
            offset += length
        else:
            offset += widths[tag]
        index += 2 if tag in (5, 6) else 1
    return values


def write_record(name, record):
    destination = RECORDS / name
    assert destination.name == name and name.endswith(".json"), name
    assert not destination.exists(), ("preserve original audit", destination)
    destination.write_text(json.dumps(record, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


def audit_final():
    baseline = json.loads((RECORDS / "baseline.json").read_text())
    expected_source_paths = {
        "src/main/java/vazkii/psi/common/spell/SpellCastContext.java",
        "src/main/java/vazkii/psi/common/spell/PieceBehavior.java",
        "src/main/java/vazkii/psi/common/spell/SpellExecutionContext.java",
        "src/main/java/vazkii/psi/common/spell/CompiledSpell.java",
        "src/main/java/vazkii/psi/common/spell/SpellRuntimeException.java",
        "src/main/java/vazkii/psi/common/spell/base/BasicSpellPieces.java",
        "src/main/java/vazkii/psi/common/spell/base/ContextSpellPieces.java",
        "src/test/java/vazkii/psi/common/spell/SpellCastContextTest.java",
        "src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureRuntime.java",
        "src/test/java/vazkii/psi/common/legacy/player/LegacyCastSelectorScenarios.java",
        "src/test/java/vazkii/psi/common/legacy/player/PsiCastSelectorsTest.java",
    }
    changed_source_paths = set(git(
        "diff", "--name-only", baseline["stage_baseline"], "HEAD", "--", "src").decode().splitlines())
    assert changed_source_paths == expected_source_paths, (
        "unexpected source scope", changed_source_paths ^ expected_source_paths)
    run = SPACE / "evidence/controller-full"
    assert (run / "exit.txt").read_text(encoding="utf-8-sig").strip() == "exit=0"
    totals, cases = tests(run / "xml")
    assert totals["tests"] > 204 and totals["failures"] == totals["errors"] == totals["skipped"] == 0, totals
    current = {(row["classname"], row["name"]): row["count"] for row in cases}
    accepted = []
    successful_task_runs = []
    for number in (1, 2):
        matches = []
        for folder in sorted((SPACE / "evidence").glob(f"task-{number}-full*")):
            exit_file = folder / "exit.txt"
            if exit_file.is_file() and exit_file.read_text(encoding="utf-8-sig").strip() == "exit=0":
                matches.append((folder.name, tests(folder / "xml")[1]))
        assert matches, ("no successful full run", number)
        successful_task_runs.extend(matches)
    for name, expected in [("baseline", baseline["tests"])] + successful_task_runs:
        assert expected, ("missing test evidence", name)
        if name != "baseline":
            task = SPACE / "evidence" / name
            assert (task / "exit.txt").read_text(encoding="utf-8-sig").strip() == "exit=0"
            task_totals, _ = tests(task / "xml")
            assert task_totals["failures"] == task_totals["errors"] == task_totals["skipped"] == 0
        for row in expected:
            assert current.get((row["classname"], row["name"])) == row["count"], (name, row)
        accepted.append(dict(run=name, preserved=len(expected)))

    for row in baseline["references"]:
        data = Path(row["source"]).read_bytes()
        assert len(data) == row["size"] and sha(data) == row["sha256"], row
    for row in baseline["protected"]:
        assert sha((ROOT / row["path"]).read_bytes()) == row["sha256"], row
        assert git("rev-parse", "HEAD:" + row["path"]).decode().strip() == row["blob"], row
    runtime = "src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureRuntime.java"
    for row in baseline["previous_test_sources"]:
        if row["path"] != runtime:
            assert git("rev-parse", "HEAD:" + row["path"]).decode().strip() == row["blob"], row
            assert sha((ROOT / row["path"]).read_bytes()) == row["sha256"], row
    runtime_diff = git("diff", "-U0", baseline["stage_baseline"], "HEAD", "--", runtime).decode()
    assert not [line for line in runtime_diff.splitlines()
                if line.startswith("-") and not line.startswith("---")], runtime_diff

    jar_path = ROOT / "build/libs/psi-1.7.10-0.1.0-foundation.jar"
    assert jar_path.read_bytes() == (run / jar_path.name).read_bytes()
    classes, common_safe = [], 0
    with zipfile.ZipFile(jar_path) as jar:
        for name in sorted(jar.namelist()):
            if name.startswith("vazkii/psi/") and name.endswith(".class"):
                data = jar.read(name)
                major = struct.unpack_from(">H", data, 6)[0]
                assert major == 52, (name, major)
                if not name.startswith("vazkii/psi/client/"):
                    forbidden = [
                        value for value in strings(data)
                        if any(prefix in value for prefix in (
                            "net/minecraft/client", "org/lwjgl",
                            "com/gtnewhorizons/angelica/glsm/GLStateManager"))
                    ]
                    assert not forbidden, (name, forbidden)
                    common_safe += 1
                classes.append(dict(path=name, major=major, sha256=sha(data)))
        for row in baseline["resources"]:
            file = ROOT / "src/main/resources" / row["path"]
            for data in (file.read_bytes(), Path(row["source"]).read_bytes(),
                         jar.read(row["path"]), git("show", "HEAD:" + file.relative_to(ROOT).as_posix())):
                assert len(data) == row["size"] and sha(data) == row["sha256"], row
        metadata = {name: jar.read(name).decode() for name in (
            "META-INF/MANIFEST.MF", "mixins.psi.json", "mixins.psi.refmap.json")}
    assert any(row["path"].endswith("/SpellCastContext.class") for row in classes)
    assert any(row["path"].endswith("/ContextSpellPieces.class") for row in classes)

    snapshots = {}
    for name in ("controller-clean", "controller-full"):
        snapshots[name] = []
        for snapshot in sorted((SPACE / "evidence" / name / "snapshot").rglob("*")):
            if snapshot.is_file():
                relative = snapshot.relative_to(SPACE / "evidence" / name / "snapshot").as_posix()
                assert snapshot.read_bytes() == (ROOT / relative).read_bytes(), (name, relative)
                clean_blob = git("hash-object", "--path=" + relative, str(ROOT / relative)).decode().strip()
                head_blob = git("rev-parse", "HEAD:" + relative).decode().strip()
                assert clean_blob == head_blob, (name, relative)
                snapshots[name].append(dict(path=relative, sha256=sha(snapshot.read_bytes()), head_blob=head_blob))
        assert snapshots[name], ("missing source snapshots", name)
    identity = []
    for path in git("ls-files", "src/main", *[r["path"] for r in baseline["protected"]]).decode().splitlines():
        clean_blob = git("hash-object", "--path=" + path, str(ROOT / path)).decode().strip()
        head_blob = git("rev-parse", "HEAD:" + path).decode().strip()
        assert clean_blob == head_blob, path
        identity.append(dict(path=path, head_blob=head_blob, sha256=sha((ROOT / path).read_bytes())))
    write_record("final-artifact.json", dict(
        head=git("rev-parse", "HEAD").decode().strip(), totals=totals, tests=cases,
        accepted_runs_preserved=accepted,
        predecessor_test_sources_preserved=len(baseline["previous_test_sources"]) - 1,
        predecessor_runtime_additions=runtime_diff, classes=classes, common_safe=common_safe,
        changed_source_paths=sorted(changed_source_paths),
        cad_and_network_sources_unchanged=True,
        resources_preserved=len(baseline["resources"]), references_preserved=len(baseline["references"]),
        protected_files_preserved=len(baseline["protected"]), production_identity=identity,
        snapshots=snapshots, metadata=metadata, jar_sha256=sha(jar_path.read_bytes())))
    print("Final XML:", totals)
    print(f"All 204 baseline tests retained; {len(classes)} major52 classes; {common_safe} common safe")
    print(f"{len(baseline['resources'])} resources and {len(baseline['references'])} references preserved")
    print("Source scope matches all 11 planned paths; CAD and network source trees unchanged")
    print("Runtime and retained JAR SHA256:", sha(jar_path.read_bytes()))


if __name__ == "__main__":
    if sys.argv[1] == "final":
        audit_final()
    elif sys.argv[1] == "runs":
        for folder in sorted((SPACE / "evidence").iterdir()):
            if not folder.is_dir() or not (folder / "exit.txt").exists():
                continue
            totals, _ = tests(folder / "xml")
            command = (folder / "command-environment.txt").read_text(encoding="utf-8-sig")
            assert "command=./gradlew.bat " in command
            assert (folder / "runner.ps1").is_file()
            assert (folder / "output.txt").is_file()
            print(folder.name, (folder / "exit.txt").read_text(encoding="utf-8-sig").strip(), totals)
    else:
        raise ValueError(sys.argv[1])
