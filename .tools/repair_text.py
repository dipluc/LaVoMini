import glob, os, re, io

LAY="app/src/main/res/layout"
PREFIXES=("<","android:","app:","tools:","xmlns","style","/>",">","</","?")
ENT=re.compile(r'&(?!amp;|lt;|gt;|quot;|apos;|#\d+;|#x[0-9A-Fa-f]+;)')

def repair(path, apply):
    lines=io.open(path,encoding="utf-8").read().split("\n")
    out=[]; in_comment=False; fixed=0
    for ln in lines:
        st=ln.strip()
        if not in_comment and "<!--" in ln and "-->" not in ln:
            in_comment=True; out.append(ln); continue
        if in_comment:
            out.append(ln)
            if "-->" in ln: in_comment=False
            continue
        if st and not st.startswith(PREFIXES):
            indent=ln[:len(ln)-len(ln.lstrip())]
            content=ENT.sub("&amp;", st)
            out.append(f'{indent}android:text="{content}"')
            fixed+=1
        else:
            out.append(ln)
    if apply and fixed:
        io.open(path,"w",encoding="utf-8").write("\n".join(out))
    return fixed

files=sorted(glob.glob(os.path.join(LAY,"activity_*.xml")))
import sys
apply = len(sys.argv)>1 and sys.argv[1]=="apply"
total=0; nf=0
for p in files:
    n=repair(p, apply)
    if n: nf+=1; total+=n
print(("APPLIED" if apply else "DRYRUN"), "lines:",total,"files:",nf)
