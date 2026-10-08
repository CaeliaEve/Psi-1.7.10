"""Inspect actual reports, Java8 runtime base entries and copied CAD resources."""
import hashlib
import json
import pathlib
import struct
import xml.etree.ElementTree as ET
import zipfile

root = pathlib.Path(__file__).resolve().parents[3]
totals = dict(tests=0, failures=0, errors=0, skipped=0)
suites = {}
for path in sorted((root / 'build/test-results/test').glob('TEST-*.xml')):
    suite = ET.parse(path).getroot()
    counts = {key: int(suite.attrib.get(key, 0)) for key in totals}
    assert counts['tests'] > 0, path
    assert not any(counts[key] for key in ('failures', 'errors', 'skipped')), (path, counts)
    suites[suite.attrib['name']] = counts
    for key in totals:
        totals[key] += counts[key]
assert 'vazkii.psi.ModContractTest' in suites
assert totals['tests'] >= 145
jar = root / 'build/libs/psi-1.7.10-0.1.0-foundation.jar'
forbidden = (b'net/minecraft/client/', b'org/lwjgl/', b'com/gtnewhorizons/angelica/glsm/')
classes = {}
definitions = {}
inventory = json.loads((root / 'docs/reviews/player-binding/evidence/cad-next-stage-definitions.json').read_text(encoding='utf-8'))
with zipfile.ZipFile(jar) as archive:
    for name in archive.namelist():
        if name.startswith('vazkii/psi/') and name.endswith('.class'):
            data = archive.read(name)
            assert data[:4] == b'\xca\xfe\xba\xbe', name
            major = struct.unpack('>H', data[6:8])[0]
            assert major == 52, (name, major)
            assert not any(token in data for token in forbidden), name
            classes[name] = major
    assert 'vazkii/psi/Psi.class' in classes
    for entry in inventory['records']:
        path = 'data/psi/psi/cad_component/' + entry['id'].split(':')[1] + '.json'
        digest = hashlib.sha256(archive.read(path)).hexdigest()
        assert digest == entry['sha256'], (path, digest)
        disk = root / 'src/main/resources' / path
        assert hashlib.sha256(disk.read_bytes()).hexdigest() == digest, disk
        definitions[path] = digest
assert len(definitions) == 36
print(json.dumps(dict(tests=totals, suites=suites, runtime_base_classes=classes,
    static_definitions=definitions, runtime_jar=str(jar),
    jar_sha256=hashlib.sha256(jar.read_bytes()).hexdigest(),
    scope='Actual unit reports and runtime artifact; no client/server/multiplayer/render acceptance'),
    ensure_ascii=False, indent=2))
