"""Independently check Task 2's original evidence and packaged classes."""
import importlib.util
import json
from pathlib import Path
import struct
import xml.etree.ElementTree as ET
import zipfile

space = Path(__file__).resolve().parent
spec = importlib.util.spec_from_file_location("stage", space / "audit-stage.py")
stage = importlib.util.module_from_spec(spec)
spec.loader.exec_module(stage)
baseline = json.loads((stage.RECORDS / "baseline.json").read_text())
full = space / "evidence/task-2-full"
assert (full / "exit.txt").read_text(encoding="utf-8-sig").strip() == "exit=0"
totals, cases = stage.tests(full / "xml")
assert totals == dict(suites=29, tests=213, failures=0, errors=0, skipped=0), totals
current = {(row["classname"], row["name"]): row["count"] for row in cases}
for rows in (baseline["tests"], stage.tests(space / "evidence/task-1-full/xml")[1]):
    for row in rows:
        assert current.get((row["classname"], row["name"])) == row["count"], row

runtime = "src/test/java/vazkii/psi/common/legacy/player/LegacyForgeFixtureRuntime.java"
preserved = 0
for row in baseline["previous_test_sources"]:
    if row["path"] != runtime:
        assert stage.sha((stage.ROOT / row["path"]).read_bytes()) == row["sha256"], row
        assert stage.git("rev-parse", "HEAD:" + row["path"]).decode().strip() == row["blob"], row
        preserved += 1
diff = stage.git("diff", "-U0", baseline["stage_baseline"], "HEAD", "--", runtime).decode()
assert not [line for line in diff.splitlines() if line.startswith("-") and not line.startswith("---")]
snapshots = []
for file in sorted((full / "snapshot").rglob("*")):
    if not file.is_file():
        continue
    relative = file.relative_to(full / "snapshot").as_posix()
    assert file.read_bytes() == (stage.ROOT / relative).read_bytes(), relative
    clean = stage.git("hash-object", "--path=" + relative, str(stage.ROOT / relative)).decode().strip()
    assert clean == stage.git("rev-parse", "HEAD:" + relative).decode().strip(), relative
    snapshots.append(relative)
assert len(snapshots) == 11, snapshots

failures = {}
for name, expected in (
    ("task-2-red-assertion", 5),
    ("task-2-mutation-sneak", 1),
    ("task-2-mutation-battery", 1),
    ("task-2-mutation-time-no-cad", 1),
):
    run = space / "evidence" / name
    assert (run / "exit.txt").read_text(encoding="utf-8-sig").strip() == "exit=1"
    suite = ET.parse(run / "xml/TEST-vazkii.psi.common.legacy.player.PsiCastSelectorsTest.xml").getroot()
    assert int(suite.get("tests")) == int(suite.get("failures")) == expected
    assert int(suite.get("errors")) == int(suite.get("skipped")) == 0
    rows = []
    for case in suite.findall("testcase"):
        for failure in case.findall("failure"):
            assert failure.get("type") == "org.opentest4j.AssertionFailedError"
            rows.append(dict(test=case.get("name"), message=failure.get("message")))
    assert len(rows) == expected
    failures[name] = rows

jar_path = stage.ROOT / "build/libs/psi-1.7.10-0.1.0-foundation.jar"
assert jar_path.read_bytes() == (full / jar_path.name).read_bytes()
classes, common_safe = 0, 0
with zipfile.ZipFile(jar_path) as jar:
    for name in jar.namelist():
        if not name.startswith("vazkii/psi/") or not name.endswith(".class"):
            continue
        data = jar.read(name)
        assert struct.unpack_from(">H", data, 6)[0] == 52, name
        classes += 1
        if not name.startswith("vazkii/psi/client/"):
            assert not [value for value in stage.strings(data) if any(
                prefix in value for prefix in (
                    "net/minecraft/client", "org/lwjgl",
                    "com/gtnewhorizons/angelica/glsm/GLStateManager"))], name
            common_safe += 1
    for row in baseline["resources"]:
        assert stage.sha(jar.read(row["path"])) == row["sha256"], row
stage.write_record("task-2-audit.json", dict(
    head=stage.git("rev-parse", "HEAD").decode().strip(),
    totals=totals, preserved_baseline_tests=204, preserved_task1_tests=208,
    previous_test_sources_preserved=preserved, runtime_diff=diff,
    snapshots=snapshots, assertion_failures=failures, base_classes=classes,
    common_safe=common_safe, resources_preserved=len(baseline["resources"]),
    jar_sha256=stage.sha(jar_path.read_bytes())))
print(f"Task 2: {totals}; original 204 and Task 1's 208 tests retained")
print(f"{preserved} prior test sources byte-identical; runtime only adds its route")
print(f"{len(snapshots)} full-run source snapshots match checkout and HEAD")
print(f"Valid assertion RED and three mutations; {classes} major52 base classes, {common_safe} common safe")
