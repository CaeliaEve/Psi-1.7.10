import hashlib
import json
from pathlib import Path
import struct
import zipfile
import xml.etree.ElementTree as ET

root = Path(__file__).resolve().parents[4]
jars = [p for p in (root / 'build/libs').glob('*.jar') if not any(s in p.name for s in ('sources', 'dev', 'predowngrade'))]
assert len(jars) == 1, jars
jar = jars[0]
with zipfile.ZipFile(jar) as archive:
    classes = [n for n in archive.namelist() if n.endswith('.class') and not n.startswith('META-INF/versions/')]
    versions = {n: struct.unpack('>H', archive.read(n)[6:8])[0] for n in classes}
    assert all(v == 52 for v in versions.values()), {n: v for n, v in versions.items() if v != 52}
    selected = [n for n in classes if n.startswith(('vazkii/psi/api/cad/', 'vazkii/psi/common/item/')) or n == 'vazkii/psi/Psi.class']
    assert all(b'net/minecraft/client/' not in archive.read(n) for n in selected)
    resources = list((root / 'src/main/resources/data/psi/psi/cad_component').glob('*.json'))
    assert len(resources) == 36, len(resources)
    for resource in resources:
        assert archive.read(resource.relative_to(root / 'src/main/resources').as_posix()) == resource.read_bytes()
        original = Path('E:/codex/Psi-master/Xplat/src/generated/resources/data/psi/psi/cad_component') / resource.name
        assert original.read_bytes() == resource.read_bytes()
    event_major = versions['vazkii/psi/api/cad/CADStatEvent.class']
tests = failures = errors = skipped = 0
for path in (root / 'build/test-results/test').glob('TEST-*.xml'):
    suite = ET.parse(path).getroot()
    tests += int(suite.get('tests', 0)); failures += int(suite.get('failures', 0))
    errors += int(suite.get('errors', 0)); skipped += int(suite.get('skipped', 0))
assert failures == errors == skipped == 0
assert tests >= 148
print(json.dumps({'artifact': str(jar), 'sha256': hashlib.sha256(jar.read_bytes()).hexdigest(),
    'base_classes': len(classes), 'all_base_major': 52, 'CADStatEvent_major': event_major,
    'common_CAD_classes_without_client_references': len(selected), 'original_JSONs_byte_identical': len(resources),
    'tests': tests, 'failures': failures, 'errors': errors, 'skipped': skipped}, indent=2))
