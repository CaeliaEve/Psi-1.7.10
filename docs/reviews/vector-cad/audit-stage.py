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
SPACE = ROOT / '.superpowers/sdd/2026-10-28-psi-legacy-vector-cad'
RECORDS = SPACE / 'evidence/controller'
RECORDS.mkdir(parents=True, exist_ok=True)

def sha(data):
    return hashlib.sha256(data).hexdigest()

def tests(folder):
    names = collections.Counter()
    totals = dict(suites=0, tests=0, failures=0, errors=0, skipped=0)
    for file in sorted(folder.glob('TEST-*.xml')):
        suite = ET.parse(file).getroot()
        totals['suites'] += 1
        for key in ('tests', 'failures', 'errors', 'skipped'):
            totals[key] += int(suite.get(key, '0'))
        for case in suite.findall('testcase'):
            names[(case.get('classname'), case.get('name'))] += 1
    return totals, [dict(classname=c, name=n, count=v) for (c, n), v in sorted(names.items())]

def pool(data):
    assert data[:4] == b'\xca\xfe\xba\xbe'
    count = struct.unpack_from('>H', data, 8)[0]
    offset, index, strings = 10, 1, []
    widths = {3:4,4:4,5:8,6:8,7:2,8:2,9:4,10:4,11:4,12:4,15:3,16:2,17:4,18:4,19:2,20:2}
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
        index += 2 if tag in (5,6) else 1
    return strings

mode = sys.argv[1]
if mode == 'baseline':
    totals, cases = tests(ROOT / 'docs/reviews/damage-hook/evidence/controller/full/xml')
    assert totals == dict(suites=22,tests=174,failures=0,errors=0,skipped=0),totals
    previous = json.loads((ROOT / 'docs/reviews/damage-hook/evidence/controller/baseline.json').read_text(encoding='utf-8'))
    references = {str(Path(row['source'])):row for row in previous['references']}
    for row in references.values():
        data = Path(row['source']).read_bytes()
        assert len(data) == row['size'] and sha(data) == row['sha256'],row
    modern = Path('E:/codex/Psi-master/Xplat/src/main/java/vazkii/psi')
    relative = [
        'api/internal/Vector3.java','api/internal/Quat.java',
        'api/cad/ICAD.java','api/cad/ICADData.java',
        'api/spell/SpellRuntimeException.java','api/spell/SpellPiece.java',
        'api/spell/SpellParam.java','api/spell/piece/PieceOperator.java',
        'api/spell/param/ParamVector.java','api/spell/param/ParamSpecific.java',
        'common/core/handler/capability/CADData.java','common/item/data/CADDataValue.java',
        'common/item/ItemCAD.java','common/core/handler/PlayerDataHandler.java',
        'common/lib/LibPieceNames.java','common/spell/base/ModSpellPieces.java',
    ]
    files = [modern / name for name in relative]
    files += sorted((modern / 'common/spell/operator/vector').glob('*.java'))
    for file in files:
        data = file.read_bytes()
        references[str(file)] = dict(source=str(file),size=len(data),sha256=sha(data))
    for row in references.values():
        data = Path(row['source']).read_bytes()
        assert sha(data) == row['sha256'] and len(data) == row['size'],row
    resources = previous['resources']
    for row in resources:
        assert sha((ROOT/'src/main/resources'/row['path']).read_bytes()) == row['sha256'],row
    record = dict(stage_baseline='1131a406987aa13743c43546a8f9d6e56d572ee8',
        totals=totals,tests=cases,resources=resources,references=list(references.values()))
    (RECORDS/'baseline.json').write_text(json.dumps(record,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
    print(f"Baseline: {totals}; {len(references)} reference files; {len(resources)} CAD resources")
elif mode == 'final':
    baseline = json.loads((RECORDS/'baseline.json').read_text(encoding='utf-8'))
    totals, cases = tests(ROOT/'build/test-results/test')
    assert totals['tests'] >= 174 and totals['failures'] == totals['errors'] == totals['skipped'] == 0,totals
    current = {(r['classname'],r['name']):r['count'] for r in cases}
    for row in baseline['tests']:
        assert current.get((row['classname'],row['name'])) == row['count'],row
    accepted_task_runs = []
    for number in (1,2,3):
        matching = []
        for run in sorted((SPACE/f'evidence/task-{number}').glob('*')):
            exit_file = run/'exit.txt'
            if 'full' not in run.name or not exit_file.is_file():
                continue
            if exit_file.read_text(encoding='utf-8-sig').strip() not in ('exit=0','0'):
                continue
            run_totals, run_cases = tests(run/'xml')
            assert run_totals['tests'] >= 174, (run,run_totals)
            assert run_totals['failures'] == run_totals['errors'] == run_totals['skipped'] == 0,(run,run_totals)
            for row in run_cases:
                assert current.get((row['classname'],row['name'])) == row['count'],(run,row)
            matching.append(dict(path=str(run.relative_to(SPACE)),totals=run_totals))
        assert matching, ('no successful full evidence for task',number)
        accepted_task_runs += matching
    for row in baseline['references']:
        data = Path(row['source']).read_bytes()
        assert len(data) == row['size'] and sha(data) == row['sha256'],row
    jar_path = ROOT/'build/libs/psi-1.7.10-0.1.0-foundation.jar'
    classes, safe, metadata = [], 0, {}
    with zipfile.ZipFile(jar_path) as jar:
        for name in sorted(jar.namelist()):
            if name.startswith('vazkii/psi/') and name.endswith('.class'):
                data = jar.read(name)
                major = struct.unpack_from('>H',data,6)[0]
                assert major == 52,(name,major)
                if not name.startswith('vazkii/psi/client/'):
                    forbidden = [s for s in pool(data) if any(t in s for t in ('net/minecraft/client','org/lwjgl','com/gtnewhorizons/angelica/glsm/GLStateManager'))]
                    assert not forbidden,(name,forbidden)
                    safe += 1
                classes.append(dict(path=name,major=major,sha256=sha(data)))
        for row in baseline['resources']:
            file = ROOT/'src/main/resources'/row['path']
            head = subprocess.check_output(['git','show','HEAD:'+file.relative_to(ROOT).as_posix()],cwd=ROOT)
            for data in (file.read_bytes(),Path(row['source']).read_bytes(),jar.read(row['path']),head):
                assert len(data) == row['size'] and sha(data) == row['sha256'],row
        for name in ('META-INF/MANIFEST.MF','mixins.psi.json','mixins.psi.refmap.json'):
            metadata[name] = jar.read(name).decode('utf-8')
    identity = []
    files = subprocess.check_output(['git','ls-files','src/main','gradle.properties','build.gradle.kts','gradle.lockfile','gradle/verification-metadata.xml'],cwd=ROOT,text=True).splitlines()
    for name in files:
        file = ROOT/name
        clean = subprocess.check_output(['git','hash-object','--path='+name,str(file)],cwd=ROOT,text=True).strip()
        head = subprocess.check_output(['git','rev-parse','HEAD:'+name],cwd=ROOT,text=True).strip()
        assert clean == head,name
        identity.append(dict(path=name,clean_blob_oid=clean,checkout_sha256=sha(file.read_bytes())))
    for name in ('gradle.lockfile','gradle/verification-metadata.xml','gradle.properties','dependencies.gradle','settings.gradle.kts','build.gradle.kts'):
        file = ROOT/name
        if file.is_file():
            old = subprocess.check_output(['git','show',baseline['stage_baseline']+':'+name],cwd=ROOT)
            now = subprocess.check_output(['git','show','HEAD:'+name],cwd=ROOT)
            assert old == now,('platform/build changed',name)
    result = dict(head=subprocess.check_output(['git','rev-parse','HEAD'],cwd=ROOT,text=True).strip(),
        totals=totals,tests=cases,predecessor_tests_preserved=174,classes=classes,common_safe=safe,
        accepted_task_runs_preserved=accepted_task_runs,
        resources_preserved=36,reference_files_preserved=len(baseline['references']),
        production_identity=identity,metadata=metadata,jar_sha256=sha(jar_path.read_bytes()))
    record_name = sys.argv[2] if len(sys.argv) > 2 else 'final-artifact.json'
    assert Path(record_name).name == record_name and record_name.endswith('.json'),record_name
    record_path = RECORDS / record_name
    assert not record_path.exists(), ('preserve previous audit', record_path)
    record_path.write_text(json.dumps(result,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
    print(f"Final: {totals}; {len(classes)} major52 base classes; {safe} common safe; all174 old tests retained")
    print('Jar SHA256 '+result['jar_sha256'])
else:
    raise ValueError(mode)
