from pathlib import Path
import struct, zipfile, hashlib, xml.etree.ElementTree as ET
root = Path.cwd()
for jar in sorted((root / 'build/libs').glob('*.jar')):
    if jar.name.endswith(('-sources.jar', '-dev.jar', '-predowngrade.jar')):
        continue
    count = checked = versions = 0
    with zipfile.ZipFile(jar) as archive:
        for name in archive.namelist():
            if not name.endswith('.class'): continue
            data = archive.read(name)
            if name.startswith('META-INF/versions/'):
                versions += 1
                continue
            magic, minor, major = struct.unpack_from('>IHH', data)
            assert magic == 0xcafebabe and major == 52, (name, major)
            count += 1
            if not (name.startswith(('vazkii/psi/common/', 'vazkii/psi/api/')) or name == 'vazkii/psi/Psi.class'):
                continue
            checked += 1
            size = struct.unpack_from('>H', data, 8)[0]
            pos, index = 10, 1
            while index < size:
                tag = data[pos]; pos += 1
                if tag == 1:
                    length = struct.unpack_from('>H', data, pos)[0]; pos += 2
                    symbol = data[pos:pos+length]; pos += length
                    assert not any(prefix in symbol for prefix in (b'net/minecraft/client/', b'org/lwjgl/', b'com/gtnewhorizons/angelica/glsm/')), (name, symbol)
                elif tag in (3,4,9,10,11,12,17,18): pos += 4
                elif tag in (5,6): pos += 8; index += 1
                elif tag in (7,8,16,19,20): pos += 2
                elif tag == 15: pos += 3
                else: raise AssertionError((name, tag))
                index += 1
    assert count > 0 and checked > 0
    print(f'JAR={jar.name} base_classes={count} all_base_major=52 common_api_entry_scanned={checked} forbidden_client_symbols=0 versioned_classes={versions} sha256={hashlib.sha256(jar.read_bytes()).hexdigest()}')
suites = sorted((root / 'build/test-results/test').glob('TEST-*.xml'))
tests = failures = errors = skipped = 0
baseline = root / '.superpowers/sdd/2026-10-08-psi-legacy-energy-runtime/workspace/evidence/task-3/red-initial/xml'
old_names = {}
for file in baseline.glob('TEST-*.xml'):
    suite = ET.parse(file).getroot()
    old_names[suite.attrib['name']] = set(case.attrib['name'] for case in suite.findall('testcase'))
for file in suites:
    suite = ET.parse(file).getroot()
    tests += int(suite.attrib['tests']); failures += int(suite.attrib['failures']); errors += int(suite.attrib['errors']); skipped += int(suite.attrib['skipped'])
    name = suite.attrib['name']
    cases = set(case.attrib['name'] for case in suite.findall('testcase'))
    if name in old_names:
        assert old_names[name] <= cases, ('baseline missing cases', name, old_names[name] - cases)
        del old_names[name]
    print(f'SUITE {name} tests={suite.attrib["tests"]} failures={suite.attrib["failures"]} errors={suite.attrib["errors"]}')
assert not old_names, ('baseline suites missing', old_names)
assert failures == errors == skipped == 0
print(f'XML_SUMMARY suites={len(suites)} tests={tests} failures={failures} errors={errors} skipped={skipped}; baseline19/164 names retained')
