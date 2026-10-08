"""Native Windows equivalent of SDD workspace/task-brief."""
import pathlib
import re

folder = pathlib.Path(__file__).resolve().parent
root = folder.parents[2]
plan = root / 'docs/superpowers/plans/2026-10-08-psi-legacy-cad-stats.md'
content = plan.read_text(encoding='utf-8')
matches = list(re.finditer(r'^## 任务 ([12])：', content, re.M))
assert len(matches) == 2
shared = content[:matches[0].start()]
end = content.index('## 计划验收与后续接口')
for i, match in enumerate(matches):
    stop = matches[i + 1].start() if i + 1 < len(matches) else end
    out = folder / f'task-{match.group(1)}-brief.md'
    out.write_text(shared + content[match.start():stop], encoding='utf-8')
    print(out)
