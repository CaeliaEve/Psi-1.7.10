"""Inspect saved XML, predecessor cases, runtime bytecode, resources and source hashes."""
import collections
import hashlib
import json
import pathlib
import struct
import subprocess
import sys
import xml.etree.ElementTree as ET
import zipfile

root = pathlib.Path(__file__).resolve().parents[3]
workspace = root / '.superpowers/sdd/2026-10-08-psi-legacy-energy-runtime'
reports = pathlib.Path(sys.argv[1]) if len(sys.argv) > 1 else root / 'build/test-results/test'
baseline = workspace / 'evidence/task-2-recovery-full'

def suites_at(folder):
    result = {}
    for path in sorted(folder.rglob('TEST-*.xml')):
        suite = ET.parse(path).getroot()
        counts = {key: int(suite.attrib.get(key, 0)) for key in ('tests', 'failures', 'errors', 'skipped')}
        assert counts['tests'] > 0, path
        assert not any(counts[key] for key in ('failures', 'errors', 'skipped')), (path, counts)
        name = suite.attrib['name']
        assert name not in result, (folder, name)
        cases = collections.Counter((case.attrib.get('classname'), case.attrib['name']) for case in suite.findall('testcase'))
        assert sum(cases.values()) == counts['tests'], path
        result[name] = (counts, cases)
    assert result, folder
    return result

suites = suites_at(reports)
prior = suites_at(baseline)
assert len(prior) == 19 and sum(s[0]['tests'] for s in prior.values()) == 164
for name, (counts, cases) in prior.items():
    assert name in suites, name
    assert suites[name][0]['tests'] >= counts['tests'], name
    assert not (cases - suites[name][1]), (name, cases - suites[name][1])
totals = {key: sum(s[0][key] for s in suites.values()) for key in ('tests', 'failures', 'errors', 'skipped')}
assert 'vazkii.psi.common.legacy.player.PsiEnergyNetworkTest' in suites

jar = root / 'build/libs/psi-1.7.10-0.1.0-foundation.jar'
forbidden = (b'net/minecraft/client/', b'org/lwjgl/', b'com/gtnewhorizons/angelica/glsm/', b'vazkii/psi/client/')
classes = {}
side_checked = []
definitions = {}
inventory = json.loads((root / 'docs/reviews/player-binding/evidence/cad-next-stage-definitions.json').read_text(encoding='utf-8'))
with zipfile.ZipFile(jar) as archive:
    for name in archive.namelist():
        if name.startswith('vazkii/psi/') and name.endswith('.class'):
            data = archive.read(name)
            assert data[:4] == b'\xca\xfe\xba\xbe', name
            major = struct.unpack('>H', data[6:8])[0]
            assert major == 52, (name, major)
            if not name.startswith('vazkii/psi/client/'):
                assert not any(token in data for token in forbidden), name
                side_checked.append(name)
            classes[name] = major
    assert 'vazkii/psi/Psi.class' in classes
    metadata = json.loads(archive.read('mcmod.info'))['modList'][0]
    assert metadata['description'] == 'Independent Forge 1.7.10 backport of Psi. Partial implementation with CAD components and synchronized player energy; full gameplay port in progress.'
    assert metadata['modid'] == 'psi' and metadata['mcversion'] == '1.7.10'
    assert set(metadata['requiredMods']) == {'angelica', 'gtnhlib'}
    for entry in inventory['records']:
        path = 'data/psi/psi/cad_component/' + entry['id'].split(':')[1] + '.json'
        digest = hashlib.sha256(archive.read(path)).hexdigest()
        assert digest == entry['sha256'], (path, digest)
        disk = root / 'src/main/resources' / path
        assert hashlib.sha256(disk.read_bytes()).hexdigest() == digest, disk
        committed = subprocess.check_output(['git', 'show', 'HEAD:' + disk.relative_to(root).as_posix()], cwd=root)
        assert hashlib.sha256(committed).hexdigest() == digest, disk
        definitions[path] = digest
assert len(definitions) == 36
source_hashes = json.loads((workspace / 'evidence/source-hashes.json').read_text(encoding='utf-8'))
for entry in source_hashes:
    data = pathlib.Path(entry['source']).read_bytes()
    assert len(data) == entry['size'] and hashlib.sha256(data).hexdigest() == entry['sha256'], entry
dependency_paths = ['dependencies.gradle', 'dependencies.gradle.kts', 'settings.gradle', 'settings.gradle.kts',
    'gradle.properties', 'gradle.lockfile', 'gradle/verification-metadata.xml', 'gradle/dependency-locks']
dependency_diff = subprocess.check_output(['git', 'diff', '--name-only',
    '43c5e43fcc8dbeddcecf30e7652a20ee661911be', 'HEAD', '--', *dependency_paths], cwd=root, encoding='utf-8')
assert not dependency_diff.strip(), dependency_diff
production_hashes = {}
for path in sorted((root / 'src/main').rglob('*')):
    if not path.is_file():
        continue
    relative = path.relative_to(root).as_posix()
    disk = path.read_bytes()
    committed = subprocess.check_output(['git', 'show', 'HEAD:' + relative], cwd=root)
    clean_blob = subprocess.check_output(['git', 'hash-object', '--path', relative, str(path)], cwd=root, encoding='utf-8').strip()
    head_blob = subprocess.check_output(['git', 'rev-parse', 'HEAD:' + relative], cwd=root, encoding='utf-8').strip()
    assert clean_blob == head_blob, relative
    production_hashes[relative] = dict(checkout_sha256=hashlib.sha256(disk).hexdigest(),
        HEAD_blob_sha256=hashlib.sha256(committed).hexdigest(), git_blob_id=head_blob,
        clean_filter_matches_HEAD=True, checkout_bytes_equal_HEAD_blob=committed == disk)
implementation_head = subprocess.check_output(['git', 'rev-parse', 'HEAD'], cwd=root, encoding='utf-8').strip()
print(json.dumps(dict(tests=totals, suite_count=len(suites), suites={k:v[0] for k,v in suites.items()},
    predecessor_suite_count=len(prior), predecessor_test_count=164, predecessor_testcase_names_retained=True,
    runtime_base_classes=classes, common_side_checked=side_checked, processed_metadata=metadata,
    static_definitions=definitions, source_hashes_verified=source_hashes, dependency_baseline_retained=True,
    implementation_head=implementation_head, production_hashes_verified_against_HEAD=production_hashes,
    runtime_jar=str(jar), jar_sha256=hashlib.sha256(jar.read_bytes()).hexdigest(),
    scope='Saved unit reports and actual runtime artifact; no client/server/multiplayer/render acceptance'),
    ensure_ascii=False, indent=2))
