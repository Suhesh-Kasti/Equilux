#!/usr/bin/env bash
# Fails if emoji or pictographs appear in project sources, resources, docs or scripts.
set -euo pipefail
python3 - <<'PYEOF'
import os, re, sys
roots = ["app", "core", "benchmark", "docs", "server", "scripts", "README.md", "AGENTS.md"]
exts = {".md", ".kt", ".kts", ".xml", ".json", ".sh", ".js", ".yml", ".yaml", ".toml", ".properties", ".txt", ".example"}
pat = re.compile("[\U0001F000-\U0001FAFF\u2600-\u27BF\u2B50\u2B55\uFE0F\u200D]")
bad = 0
def scan(path):
    global bad
    try:
        text = open(path, encoding="utf-8").read()
    except Exception:
        return
    for n, line in enumerate(text.splitlines(), 1):
        if pat.search(line):
            print(f"{path}:{n}: emoji or pictograph found")
            bad += 1
for r in roots:
    if os.path.isfile(r):
        scan(r); continue
    for dp, dn, fn in os.walk(r):
        dn[:] = [d for d in dn if d not in {"build", ".gradle", "node_modules", "reference", "pb_data"}]
        for f in fn:
            if os.path.splitext(f)[1] in exts or f.endswith(".env.example"):
                scan(os.path.join(dp, f))
if bad:
    print(f"{bad} problem(s). Use icons, not emoji.")
    sys.exit(1)
print("emoji scan clean")
PYEOF
