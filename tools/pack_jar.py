import os, zipfile
stage = r"D:\Apps\mcport\orcasword\stage"
out = r"D:\Apps\mcport\orcasword\dist\orcasword-1.21.1-1.0.0.jar"
if os.path.exists(out):
    os.remove(out)
names = []
manifest = (
    "Manifest-Version: 1.0\r\n"
    "Implementation-Title: Orca Devouring Blade\r\n"
    "Implementation-Version: 1.0.0\r\n"
    "\r\n"
).encode("utf-8")
with zipfile.ZipFile(out, "w", zipfile.ZIP_DEFLATED, compresslevel=9) as z:
    z.writestr("META-INF/MANIFEST.MF", manifest)
    names.append("META-INF/MANIFEST.MF")
    for root, dirs, files in os.walk(stage):
        dirs.sort()
        for f in sorted(files):
            full = os.path.join(root, f)
            rel = os.path.relpath(full, stage).replace("\\", "/")
            z.write(full, rel)
            names.append(rel)
print("entries:", len(names))
print("size:", os.path.getsize(out))
for n in names:
    if not n.endswith(".class"):
        print("  ", n)
print("classes:", sum(1 for n in names if n.endswith(".class")))