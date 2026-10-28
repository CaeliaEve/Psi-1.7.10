import json
from pathlib import Path
import subprocess

root=Path('E:/codex/Psi-1.7.10')
baseline='44f6621d374dc56e79eb42a52d4bfd84b46b4f06'
def parse(text):
    by_config={}
    for line in text.splitlines():
        if not line or line.startswith('#') or line.startswith('empty='):
            continue
        gav,configs=line.split('=',1)
        ga,version=gav.rsplit(':',1)
        for cfg in configs.split(','):
            by_config.setdefault(cfg,{})[ga]=version
    return by_config
old=parse(subprocess.check_output(['git','show',baseline+':gradle.lockfile'],cwd=root,text=True))
new=parse((root/'gradle.lockfile').read_text(encoding='utf-8'))
changes=[]
for cfg,modules in old.items():
    for ga,version in modules.items():
        assert new.get(cfg,{}).get(ga)==version,(cfg,ga,version,new.get(cfg,{}).get(ga))
for cfg,modules in new.items():
    for ga,version in modules.items():
        if ga not in old.get(cfg,{}):
            assert cfg=='annotationProcessor' or ga=='io.github.legacymoddingmc:unimixins',(cfg,ga,version)
            changes.append(dict(configuration=cfg,module=ga,version=version))
result=dict(baseline=baseline,all_previous_configuration_versions_preserved=True,additions=changes)
target=root/'.superpowers/sdd/2026-10-08-psi-legacy-damage-hook/evidence/controller/locks.json'
target.write_text(json.dumps(result,indent=2)+'\n',encoding='utf-8')
print(f'All prior configuration versions preserved; {len(changes)} exact configuration additions')
