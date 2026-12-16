#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
MONOREPO_SDK="$(cd "$ROOT/../phorify-sdk/src/main/kotlin" && pwd)"
DEST="$ROOT/android/src/main/kotlin"

rm -rf "$DEST/com/phorify/sdk"
mkdir -p "$DEST"
cp -R "$MONOREPO_SDK/." "$DEST/"

python3 - <<'PY' "$DEST/com/phorify/sdk"
import pathlib, re, sys
root = pathlib.Path(sys.argv[1])

def strip_comments(src: str) -> str:
    out = []
    i, n = 0, len(src)
    in_line = in_block = in_str = in_char = False
    escape = False
    while i < n:
        c = src[i]
        nxt = src[i + 1] if i + 1 < n else ""
        if in_line:
            if c == "\n":
                in_line = False
                out.append(c)
            i += 1
            continue
        if in_block:
            if c == "*" and nxt == "/":
                in_block = False
                i += 2
            else:
                
                if c == "\n":
                    out.append(c)
                i += 1
            continue
        if in_str:
            out.append(c)
            if escape:
                escape = False
            elif c == "\\":
                escape = True
            elif c == '"':
                in_str = False
            i += 1
            continue
        if in_char:
            out.append(c)
            if escape:
                escape = False
            elif c == "\\":
                escape = True
            elif c == "'":
                in_char = False
            i += 1
            continue
        if c == "/" and nxt == "/":
            in_line = True
            i += 2
            continue
        if c == "/" and nxt == "*":
            in_block = True
            i += 2
            continue
        if c == '"':
            in_str = True
            out.append(c)
            i += 1
            continue
        if c == "'":
            in_char = True
            out.append(c)
            i += 1
            continue
        out.append(c)
        i += 1
    text = "".join(out)
    
    text = re.sub(r"\n{3,}", "\n\n", text)
    return text

for path in root.rglob("*.kt"):
    path.write_text(strip_comments(path.read_text()), encoding="utf-8")
print(f"Synced + comment-stripped → {root}")
PY
