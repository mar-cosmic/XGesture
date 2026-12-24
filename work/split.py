import xml.etree.ElementTree as ET, os, glob, json
src_dir = r"C:\Users\marco\XGesture-pt\app\src\main\res\values"
out_dir = r"C:\Users\marco\XGesture-pt\work\chunks"
os.makedirs(out_dir, exist_ok=True)
manifest = []
CH = 900
for f in sorted(glob.glob(os.path.join(src_dir, "strings*.xml"))):
    tree = ET.parse(f); root = tree.getroot()
    elems = [e for e in root if e.tag in ("string", "plurals")]
    base = os.path.splitext(os.path.basename(f))[0]
    for i in range(0, len(elems), CH):
        part = elems[i:i+CH]
        newroot = ET.Element("resources")
        for e in part: newroot.append(e)
        name = f"{base}__{i//CH:02d}.xml"
        ET.ElementTree(newroot).write(os.path.join(out_dir, name), encoding="utf-8", xml_declaration=True)
        manifest.append({"chunk": name, "source_file": os.path.basename(f), "count": len(part)})
json.dump(manifest, open(os.path.join(out_dir, "..", "manifest.json"), "w"), indent=1, ensure_ascii=False)
print(len(manifest), "chunks")
for m in manifest: print(m)
