import re, json
SRC = {
 "MasterCut 1.7": ("27__Z_27_0669A027520206.pdf.txt", "27_/Z_27_0669A027520206.pdf (Chapter 27 – Display & touch screen)"),
 "Loader AF": ("00_Peripheral_Equi_A_Loader_AF_27__Z_27_ZNC_BSA0725B101_D27_052_C.pdf.txt", "00_Peripheral Equi/A_Loader AF/27_/Z_27_ZNC_BSA0725B101_D27_052_C.pdf"),
 "Breaker (Flat Track)": ("00_Peripheral_Equi_B_Breaker_Flat_Track_27_Z_27_ZNC_BSA07214301_D27_052_-.pdf.txt", "00_Peripheral Equi/B_Breaker Flat Track/27/Z_27_ZNC_BSA07214301_D27_052_-.pdf"),
}
CATS = ["Production stops","Mechanical elements not in position","Technical troubles"]
CODE = re.compile(r'^\s*(B0\d{6})\s*-\s*(.+?)\s*$')
out=[]
for mach,(fn,ref) in SRC.items():
    pages=open(fn).read().split('\f')
    for pi,p in enumerate(pages):
        lines=[l for l in p.split('\n')]
        foot=' '.join(lines[-6:])
        cat=next((c for c in CATS if c.lower() in foot.lower() or c.lower() in p[-800:].lower()),None)
        if not cat or '. . .' in p: continue
        m=re.search(r'(\d+)\s*$', p.strip()); pgno=int(m.group(1)) if m else pi+1
        cur=None
        body=[l.strip() for l in lines]
        # drop header/footer
        for i,l in enumerate(body):
            if not l or l.startswith('MASTERCUT') or '=>' in l or 'Bobst Mex' in l or l in CATS or l.startswith('In this chapter') or l.startswith('number.') or l.startswith('icon number') or re.match(r'^\d{4}[A-Z]\d',l) or 'Bobst' in l and 'SA' in l:
                continue
            mm=CODE.match(l)
            if mm:
                cur={"machine":mach,"category":cat,"code":mm.group(1),"title":mm.group(2).replace('”','"'),"causes":[],"page":pgno,"source":ref}
                out.append(cur); cur['_t']=True; continue
            if cur:
                if cur.get('_t') and not l.endswith('.') and not cur['causes']:
                    cur['title']+=' '+l; cur['_t']=False; continue
                cur['_t']=False
                cur['causes'].append(l)
for o in out: o.pop('_t',None)
json.dump(out,open('/home/claude/codes_raw.json','w'),indent=1,ensure_ascii=False)
print(len(out))
from collections import Counter
print(Counter((o['machine'],o['category']) for o in out))
for o in out:
    if not o['causes'] or any(len(c)>70 for c in o['causes']): print('CHECK',o)
