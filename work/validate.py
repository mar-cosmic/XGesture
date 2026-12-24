import xml.etree.ElementTree as ET, glob, os, re
en_dir = r"C:\Users\marco\XGesture-pt\app\src\main\res\values"
pt_dir = r"C:\Users\marco\XGesture-pt\app\src\main\res\values-pt-rBR"
ph = lambda s: re.findall(r"%\d*\$?[sd]", s or "")
total=miss=phbad=same=0
for f in sorted(glob.glob(os.path.join(en_dir,"strings*.xml"))):
    name=os.path.basename(f); pt=os.path.join(pt_dir,name)
    if not os.path.exists(pt): print("FALTANDO",name); miss+=1; continue
    en={e.get("name"):"".join(e.itertext()) for e in ET.parse(f).getroot()}
    pf={e.get("name"):"".join(e.itertext()) for e in ET.parse(pt).getroot()}
    for k,v in en.items():
        total+=1
        if k not in pf: miss+=1; print("SEM CHAVE",name,k)
        elif ph(v)!=ph(pf[k]): phbad+=1; print("PLACEHOLDER",name,k,ph(v),ph(pf[k]))
        elif v.strip() and v==pf[k]: same+=1
print(f"total={total} faltando={miss} placeholder_errado={phbad} identicos_en={same}")
