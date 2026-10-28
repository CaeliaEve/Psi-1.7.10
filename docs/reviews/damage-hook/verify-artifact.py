import collections
import hashlib
import json
from pathlib import Path
import struct
import subprocess
import sys
import xml.etree.ElementTree as ET
import zipfile

ROOT = Path('E:/codex/Psi-1.7.10')
WORKSPACE = ROOT / '.superpowers/sdd/2026-10-08-psi-legacy-damage-hook'
EVIDENCE = WORKSPACE / 'evidence/controller'
EVIDENCE.mkdir(parents=True, exist_ok=True)

def digest(data):
    return hashlib.sha256(data).hexdigest()

def tests(folder):
    rows = collections.Counter()
    counts = dict(suites=0, tests=0, failures=0, errors=0, skipped=0)
    for file in sorted(folder.glob('TEST-*.xml')):
        root = ET.parse(file).getroot()
        counts['suites'] += 1
        for key in ('tests', 'failures', 'errors', 'skipped'):
            counts[key] += int(root.get(key, '0'))
        for case in root.findall('testcase'):
            rows[(case.get('classname'), case.get('name'))] += 1
    return counts, [dict(classname=c, name=n, count=v) for (c, n), v in sorted(rows.items())]

def utf8_pool(data):
    assert data[:4] == b'\xca\xfe\xba\xbe'
    count = struct.unpack_from('>H', data, 8)[0]
    offset = 10
    index = 1
    strings = []
    widths = {3:4, 4:4, 5:8, 6:8, 7:2, 8:2, 9:4, 10:4, 11:4, 12:4, 15:3, 16:2, 17:4, 18:4, 19:2, 20:2}
    while index < count:
        tag = data[offset]
        offset += 1
        if tag == 1:
            length = struct.unpack_from('>H', data, offset)[0]
            offset += 2
            strings.append(data[offset:offset+length].decode('utf-8', 'replace'))
            offset += length
        else:
            offset += widths[tag]
        index += 2 if tag in (5, 6) else 1
    return strings

mode = sys.argv[1]
if mode == 'baseline':
    counts, names = tests(ROOT / 'docs/reviews/energy-runtime/workspace/evidence/task-3/final-full/xml')
    assert counts == dict(suites=20, tests=172, failures=0, errors=0, skipped=0), counts
    reference_rows = json.loads((ROOT / 'docs/reviews/energy-runtime/evidence/source-hashes.json').read_text(encoding='utf-8'))
    for file in [
        Path('E:/codex/Psi-master/Fabric/src/main/java/vazkii/psi/fabric/mixin/MixinLivingEntityDamage.java'),
        Path('E:/codex/Psi-master/NeoForge/src/main/java/vazkii/psi/neoforge/NeoForgePsiGameplayEvents.java'),
        Path('E:/codex/ae2/GTNH/Angelica-master/gradle.properties'),
        Path('E:/codex/ae2/GTNH/Angelica-master/src/main/java/com/gtnewhorizons/angelica/loading/AngelicaClientTweaker.java'),
    ]:
        data = file.read_bytes()
        if not any(Path(row['source']) == file for row in reference_rows):
            reference_rows.append(dict(source=str(file), size=len(data), sha256=digest(data)))
    for row in reference_rows:
        data = Path(row['source']).read_bytes()
        assert digest(data) == row['sha256'] and len(data) == row['size'], row
    resources = []
    for file in sorted((ROOT / 'src/main/resources/data/psi/psi/cad_component').glob('*.json')):
        modern = Path('E:/codex/Psi-master/Xplat/src/main/resources/data/psi/psi/cad_component') / file.name
        if not modern.is_file():
            modern = Path('E:/codex/Psi-master/Xplat/src/generated/resources/data/psi/psi/cad_component') / file.name
        data = file.read_bytes()
        assert modern.read_bytes() == data, file
        resources.append(dict(path=file.relative_to(ROOT / 'src/main/resources').as_posix(), source=str(modern), size=len(data), sha256=digest(data)))
    assert len(resources) == 36, len(resources)
    record = dict(stage_baseline='1262e8476138af2e3c1a527c766e24bab5f07ae9', counts=counts, tests=names, references=reference_rows, resources=resources)
    (EVIDENCE / 'baseline.json').write_text(json.dumps(record, ensure_ascii=False, indent=2)+'\n', encoding='utf-8')
    print(f'Baseline: {counts}; {len(reference_rows)} reference hashes; 36 resource hashes')
elif mode == 'final':
    baseline = json.loads((EVIDENCE / 'baseline.json').read_text(encoding='utf-8'))
    counts, names = tests(ROOT / 'build/test-results/test')
    assert counts['tests'] >= 172 and counts['failures'] == counts['errors'] == counts['skipped'] == 0, counts
    rows = {(row['classname'], row['name']):row['count'] for row in names}
    for row in baseline['tests']:
        assert rows.get((row['classname'], row['name'])) == row['count'], row
    for row in baseline['references']:
        data = Path(row['source']).read_bytes()
        assert digest(data) == row['sha256'] and len(data) == row['size'], row
    jar_path = ROOT / 'build/libs/psi-1.7.10-0.1.0-foundation.jar'
    class_rows = []
    safe_count = 0
    metadata = {}
    with zipfile.ZipFile(jar_path) as jar:
        for name in sorted(jar.namelist()):
            if name.startswith('vazkii/psi/') and name.endswith('.class'):
                data = jar.read(name)
                major = struct.unpack_from('>H', data, 6)[0]
                assert major == 52, (name, major)
                if not name.startswith('vazkii/psi/client/'):
                    forbidden = [s for s in utf8_pool(data) if any(token in s for token in ('net/minecraft/client', 'org/lwjgl', 'com/gtnewhorizons/angelica/glsm/GLStateManager'))]
                    assert not forbidden, (name, forbidden)
                    safe_count += 1
                class_rows.append(dict(path=name, major=major, sha256=digest(data)))
        for row in baseline['resources']:
            file = ROOT / 'src/main/resources' / row['path']
            git_path = file.relative_to(ROOT).as_posix()
            git_data = subprocess.check_output(['git','show','HEAD:'+git_path], cwd=ROOT)
            for data in (file.read_bytes(), Path(row['source']).read_bytes(), jar.read(row['path']), git_data):
                assert digest(data) == row['sha256'] and len(data) == row['size'], row
        for name in ('META-INF/MANIFEST.MF', 'mixins.psi.json', 'mixins.psi.refmap.json'):
            metadata[name] = jar.read(name).decode('utf-8')
    production_identity = []
    files = subprocess.check_output(['git','ls-files','src/main','gradle.properties','build.gradle.kts','gradle.lockfile','gradle/verification-metadata.xml'], cwd=ROOT, text=True).splitlines()
    for name in files:
        file = ROOT / name
        head = subprocess.check_output(['git','show','HEAD:'+name], cwd=ROOT)
        filtered = subprocess.check_output(['git','hash-object','--path='+name,str(file)], cwd=ROOT, text=True).strip()
        head_oid = subprocess.check_output(['git','rev-parse','HEAD:'+name], cwd=ROOT, text=True).strip()
        assert filtered == head_oid, name
        production_identity.append(dict(path=name, checkout_sha256=digest(file.read_bytes()), head_sha256=digest(head), clean_blob_oid=filtered))
    result = dict(head=subprocess.check_output(['git','rev-parse','HEAD'],cwd=ROOT,text=True).strip(), counts=counts, tests=names, predecessor_tests_preserved=172, runtime_classes=class_rows, common_side_safe_count=safe_count, reference_count=len(baseline['references']), cad_resources_preserved=36, jar_sha256=digest(jar_path.read_bytes()), metadata=metadata, production_identity=production_identity)
    (EVIDENCE / 'final-artifact.json').write_text(json.dumps(result, ensure_ascii=False, indent=2)+'\n', encoding='utf-8')
    print(f'Final: {counts}; {len(class_rows)} major52 classes; {safe_count} common-side safe classes; 172 baseline tests preserved')
    print('Jar SHA-256: '+result['jar_sha256'])
else:
    raise ValueError(mode)
