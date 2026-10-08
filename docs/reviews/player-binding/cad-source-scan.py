"""Read-only next-stage CAD inventory; does not alter the original project."""
import collections
import hashlib
import json
import pathlib

source = pathlib.Path('E:/codex/Psi-master/Xplat/src')
definitions = source / 'generated/resources/data/psi/psi/cad_component'
records = []
for path in sorted(definitions.glob('*.json')):
    record = json.loads(path.read_text(encoding='utf-8'))
    records.append({'id': 'psi:' + path.stem, **record,
                    'source': str(path), 'sha256': hashlib.sha256(path.read_bytes()).hexdigest()})
result = {'scope': 'Read-only next-stage input, no CAD implementation or acceptance',
          'generated_definition_count': len(records),
          'types': dict(collections.Counter(r['type'] for r in records)),
          'records': records}
assert len(records) == 36
destination = pathlib.Path(__file__).resolve().parent / 'evidence/cad-next-stage-definitions.json'
destination.write_text(json.dumps(result, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')
print(json.dumps({'generated_definition_count': result['generated_definition_count'],
                  'types': result['types']}, ensure_ascii=False))
