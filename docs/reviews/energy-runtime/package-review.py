"""Native Windows equivalent of the SDD review-package script."""
import pathlib
import subprocess
import sys

folder = pathlib.Path(__file__).resolve().parent
root = folder.parents[2]
base, head, name = sys.argv[1:]

def git(*args):
    return subprocess.check_output(['git', *args], cwd=root, encoding='utf-8')

base = git('rev-parse', '--verify', base).strip()
head = git('rev-parse', '--verify', head).strip()
span = f'{base}..{head}'
out = folder / name
assert out.parent == folder
out.write_text(f'# Review package {span}\n\n## Commits\n'
    + git('log', '--oneline', span) + '\n## Files\n' + git('diff', '--stat', span)
    + '\n## Diff\n' + git('diff', '-U10', span), encoding='utf-8')
print(out)
