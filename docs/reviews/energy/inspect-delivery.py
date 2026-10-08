"""Inspect real test reports and the reobfuscated foundation artifact."""
import hashlib
import json
import pathlib
import struct
import xml.etree.ElementTree as ET
import zipfile

root = pathlib.Path(__file__).resolve().parents[3]
reports = sorted((root / "build/test-results/test").glob("TEST-*.xml"))
assert reports, "No actual JUnit XML reports"
totals = dict(tests=0, failures=0, errors=0, skipped=0)
suites = {}
for path in reports:
    suite = ET.parse(path).getroot()
    counts = {key: int(suite.attrib.get(key, 0)) for key in totals}
    assert counts["tests"] > 0, f"Empty test suite: {path}"
    assert not any(counts[key] for key in ("failures", "errors", "skipped")), counts
    suites[suite.attrib["name"]] = counts
    for key in totals:
        totals[key] += counts[key]
assert "vazkii.psi.ModContractTest" in suites, "Forge contract test did not run"

jar = root / "build/libs/psi-1.7.10-0.1.0-foundation.jar"
assert jar.is_file(), f"Missing runtime JAR: {jar}"
forbidden = (b"net/minecraft/client/", b"org/lwjgl/", b"com/gtnewhorizons/angelica/glsm/")
classes = {}
with zipfile.ZipFile(jar) as archive:
    for name in archive.namelist():
        if not name.startswith("vazkii/psi/") or not name.endswith(".class"):
            continue
        data = archive.read(name)
        assert data[:4] == b"\xca\xfe\xba\xbe", name
        major = struct.unpack(">H", data[6:8])[0]
        assert major == 52, f"Runtime base class is not Java 8: {name}: {major}"
        if name == "vazkii/psi/Psi.class" or name.startswith("vazkii/psi/common/"):
            assert not any(token in data for token in forbidden), f"Client link in {name}"
        classes[name] = major
    assert "vazkii/psi/Psi.class" in classes
    info = json.loads(archive.read("mcmod.info"))
    assert info["modListVersion"] == 2, info
    assert len(info["modList"]) == 1, info
    mod = info["modList"][0]
    assert mod["modid"] == "psi", mod
    assert mod["mcversion"] == "1.7.10", mod
    assert mod["version"] == "1.7.10-0.1.0-foundation", mod
result = {
    "tests": totals,
    "suites": suites,
    "runtime_base_classes": classes,
    "runtime_jar": str(jar),
    "sha256": hashlib.sha256(jar.read_bytes()).hexdigest(),
    "scope": "Build artifact and unit reports; no client or dedicated-server launch",
}
print(json.dumps(result, ensure_ascii=False, indent=2))
