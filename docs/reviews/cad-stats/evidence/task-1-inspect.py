from pathlib import Path
import hashlib,json,zipfile,struct,xml.etree.ElementTree as ET,shutil,subprocess
workspace=Path(__file__).parent
root=Path.cwd()
records=json.loads(Path('docs/reviews/player-binding/evidence/cad-next-stage-definitions.json').read_text())['records']
def sha(b):return hashlib.sha256(b).hexdigest()
revision=subprocess.check_output(['git','rev-parse','HEAD']).decode().strip()
artifacts={p.name:{'sha256':sha(p.read_bytes()),'bytes':p.stat().st_size} for p in Path('build/libs').glob('*.jar')}
resources=[]
for r in records:
 name=r['id'].split(':')[1]+'.json'; target=Path('src/main/resources/data/psi/psi/cad_component')/name
 original=Path(r['source']).read_bytes();copied=target.read_bytes();assert original==copied
 blob=subprocess.check_output(['git','show','HEAD:'+target.as_posix()]);assert blob==original
 checks={}
 for jar in ['psi-1.7.10-0.1.0-foundation.jar','psi-1.7.10-0.1.0-foundation-dev.jar','psi-1.7.10-0.1.0-foundation-sources.jar']:
  with zipfile.ZipFile(Path('build/libs')/jar) as z:
   content=z.read('data/psi/psi/cad_component/'+name);assert content==original;checks[jar]=sha(content)
 resources.append({'id':r['id'],'source_sha256':sha(original),'copied_sha256':sha(copied),'committed_blob_sha256':sha(blob),'artifact_sha256':checks})
class_versions={}
for jar in ['psi-1.7.10-0.1.0-foundation.jar','psi-1.7.10-0.1.0-foundation-dev.jar']:
 with zipfile.ZipFile(Path('build/libs')/jar) as z:
  classes={n:z.read(n) for n in z.namelist() if n.endswith('.class') and not n.startswith('META-INF/versions/')}
  versions={n:struct.unpack('>H',data[6:8])[0] for n,data in classes.items()}
  assert versions and set(versions.values())=={52},(jar,set(versions.values()))
  assert 'vazkii/psi/api/cad/CADComponentDefinition.class' in versions
  direct_client=[n for n,data in classes.items() if n.startswith('vazkii/psi/common/') and b'net/minecraft/client/' in data];assert not direct_client
  manifest=z.read('data/psi/psi/cad_component/builtin.txt').decode().splitlines();assert len(manifest)==36
  class_versions[jar]={'base_class_count':len(versions),'majors':sorted(set(versions.values())),'classes':versions,'static_manifest_entries':len(manifest),'common_direct_client_references':direct_client}
with zipfile.ZipFile('build/libs/psi-1.7.10-0.1.0-foundation-sources.jar') as z:
 for p in Path('src/main/java').rglob('*.java'):assert z.read(p.relative_to('src/main/java').as_posix())==p.read_bytes()
tests=[]
xml_dir=workspace/'task-1-full-final-xml';xml_dir.mkdir(exist_ok=True)
for p in Path('build/test-results/test').glob('TEST-*.xml'):
 e=ET.parse(p).getroot();tests.append({'suite':e.get('name'),'tests':int(e.get('tests')),'failures':int(e.get('failures')),'errors':int(e.get('errors')),'skipped':int(e.get('skipped'))});shutil.copyfile(p,xml_dir/p.name)
summary={k:sum(t[k] for t in tests) for k in ['tests','failures','errors','skipped']}
assert summary['failures']==summary['errors']==summary['skipped']==0
result={'head':revision,'resources':resources,'artifacts':artifacts,'class_versions':class_versions,'test_summary':summary,'test_suites':tests}
(workspace/'task-1-artifact-source-check.json').write_text(json.dumps(result,indent=2)+'\n')
print(json.dumps({'head':revision,'resource_and_blob_matches':len(resources),'class_versions':{k:{'base_class_count':v['base_class_count'],'majors':v['majors']} for k,v in class_versions.items()},'test_summary':summary,'artifact_sha256':artifacts},indent=2))
