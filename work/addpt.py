for p in [r"app\src\main\res\values\strings.xml", r"app\src\main\res\values-pt-rBR\strings.xml"]:
    lines = open(p, encoding="utf-8").read().split("\n")
    if any("settings_app_language_label_pt" in l for l in lines):
        continue
    out = []
    for l in lines:
        out.append(l)
        if 'name="settings_app_language_label_es"' in l:
            indent = l[:len(l)-len(l.lstrip())]
            out.append(f'{indent}<string name="settings_app_language_label_pt">Português (Brasil)</string>')
    open(p, "w", encoding="utf-8", newline="\n").write("\n".join(out))
    print("updated", p)
