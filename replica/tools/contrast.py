#!/usr/bin/env python3
"""Contrast check for replica-design tokens. Standard library only."""
import argparse, json, re, sys
HEX = re.compile(r"^#?([0-9a-fA-F]{3}|[0-9a-fA-F]{6})$")
NEEDS = {"normal": (4.5, 7.0), "large": (3.0, 4.5), "ui": (3.0, 3.0)}
def parse_hex(value):
    m = HEX.match(value.strip())
    if not m: raise ValueError("not a hex colour: %r" % value)
    h = m.group(1)
    if len(h) == 3: h = "".join(c*2 for c in h)
    return tuple(int(h[i:i+2],16) for i in (0,2,4))
def luminance(rgb):
    def chan(c):
        c=c/255.0
        return c/12.92 if c<=0.04045 else ((c+0.055)/1.055)**2.4
    r,g,b=(chan(c) for c in rgb); return 0.2126*r+0.7152*g+0.0722*b
def ratio(fg,bg):
    la,lb=luminance(parse_hex(fg)),luminance(parse_hex(bg))
    hi,lo=max(la,lb),min(la,lb); return (hi+0.05)/(lo+0.05)
def flatten(obj,prefix=""):
    out={}
    if isinstance(obj,dict):
        for k,v in obj.items():
            if k.startswith("$") or k.startswith("_"): continue
            key="%s-%s"%(prefix,k) if prefix else k
            out.update(flatten(v,key))
    elif isinstance(obj,str) and HEX.match(obj.strip()):
        out[prefix]=obj.strip()
    return out
def colours(t):
    src=t.get("color",t.get("colors",{})); return {k:v for k,v in flatten(src).items() if HEX.match(v)}
def check(cols,pairs):
    rows=[]
    for p in pairs:
        if len(p)<2: continue
        fg,bg=p[0],p[1]; size=p[2] if len(p)>2 else "normal"
        if size not in NEEDS: size="normal"
        if fg not in cols or bg not in cols:
            rows.append({"fg":fg,"bg":bg,"size":size,"error":"unknown token"}); continue
        r=ratio(cols[fg],cols[bg]); aa,aaa=NEEDS[size]
        rows.append({"fg":fg,"bg":bg,"size":size,"ratio":round(r,2),"aa":r>=aa,"aaa":r>=aaa})
    return rows
def render(rows):
    out=[]
    for r in rows:
        if "error" in r: out.append("  ??    %-18s on %-14s %s"%(r["fg"],r["bg"],r["error"])); continue
        grade=("PASS" if r["aa"] else "FAIL") if r["size"]=="ui" else ("AAA" if r["aaa"] else ("AA" if r["aa"] else "FAIL"))
        out.append("  %-5s %5.2f:1  %-18s on %-14s %s"%(grade,r["ratio"],r["fg"],r["bg"],"" if r["size"]=="normal" else r["size"]))
    fails=sum(1 for r in rows if "error" in r or not r["aa"])
    out.append(""); out.append("  %d pairs, %d failing AA"%(len(rows),fails)); return "\n".join(out)
def main(argv=None):
    ap=argparse.ArgumentParser(); ap.add_argument("args",nargs="+"); ap.add_argument("--json",action="store_true")
    a=ap.parse_args(argv)
    with open(a.args[0],encoding="utf-8") as fh: tokens=json.load(fh)
    cols=colours(tokens); pairs=tokens.get("pairs") or []
    rows=check(cols,pairs); print(json.dumps(rows,indent=2) if a.json else render(rows))
    return 1 if any("error" in r or not r["aa"] for r in rows) else 0
if __name__=="__main__": sys.exit(main())
