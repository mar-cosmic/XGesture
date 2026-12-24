import xml.etree.ElementTree as ET, json, os, collections
base = r"C:\Users\marco\XGesture-pt"
manifest = json.load(open(os.path.join(base, "work", "manifest.json"), encoding="utf-8"))
outdir = os.path.join(base, "app", "src", "main", "res", "values-pt-rBR")
os.makedirs(outdir, exist_ok=True)
byfile = collections.defaultdict(list)
for m in manifest: byfile[m["source_file"]].append(m["chunk"])
for src, chunks in byfile.items():
    root = ET.Element("resources")
    seen = set()
    for c in sorted(chunks):
        t = ET.parse(os.path.join(base, "work", "chunks", c))
        for e in t.getroot():
            key = (e.tag, e.get("name"))
            if key in seen: continue
            seen.add(key); root.append(e)
    ET.ElementTree(root).write(os.path.join(outdir, src), encoding="utf-8", xml_declaration=True)
    print(src, len(root), "entradas")
print("OK ->", outdir)
