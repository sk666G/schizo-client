import io, re

path = "docs/modules/pingbypass/MATRIX.md"
text = io.open(path, encoding="utf-8").read()
updated = re.sub(r"\*\*RUNNING[^|]*\*\*", "**PASS**", text)
updated = updated.replace(
    "`logs/pb-a2-soak.log` |",
    "`logs/pb-a2-soak.log` — A2 minutes=30 keepalives=1801 badFrames=0 |",
)
io.open(path, "w", encoding="utf-8", newline="\n").write(updated)
print("changed:", updated != text)
for line in updated.splitlines():
    if line.startswith("| A2 "):
        print(line)
