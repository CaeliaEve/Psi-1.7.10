"""Native Python equivalent of SDD task-brief, retaining shared contracts."""
import pathlib
import re

root = pathlib.Path(__file__).resolve().parents[3]
plan = root / 'docs/superpowers/plans/2026-10-08-psi-legacy-player-binding.md'
text = plan.read_text(encoding='utf-8')
matches = list(re.finditer(r'^## 任务 ([12])：', text, re.M))
assert len(matches) == 2
shared = text[:matches[0].start()]
end = text.index('## 后续闭环与验收')
for index, match in enumerate(matches):
    stop = matches[index + 1].start() if index + 1 < len(matches) else end
    brief = shared + text[match.start():stop]
    path = pathlib.Path(__file__).resolve().parent / f'task-{match.group(1)}-brief.md'
    path.write_text(brief, encoding='utf-8')
    print(path)
