"""Windows equivalent of the SDD review-package shell script."""
import pathlib
import subprocess
import sys

root = pathlib.Path(__file__).resolve().parents[3]
base, head, filename = sys.argv[1:]

def git(*args):
    return subprocess.check_output(
        ["git", *args], cwd=root, encoding="utf-8", errors="strict"
    )

base = git("rev-parse", "--verify", base).strip()
head = git("rev-parse", "--verify", head).strip()
span = f"{base}..{head}"
out = pathlib.Path(__file__).parent / filename
assert out.parent == pathlib.Path(__file__).parent, "Output must stay in plan workspace"
out.write_text(
    f"# Review package: {span}\n\n## Commits\n"
    + git("log", "--oneline", span)
    + "\n## Files changed\n"
    + git("diff", "--stat", span)
    + "\n## Diff\n"
    + git("diff", "-U10", span),
    encoding="utf-8",
)
print(f"wrote {out}: {git('rev-list', '--count', span).strip()} commits, {out.stat().st_size} bytes")
