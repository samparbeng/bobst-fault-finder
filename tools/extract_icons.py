import re, json, subprocess, os, sys
from PIL import Image, ImageOps
R='/mnt/user-data/uploads/MasterCut 1.7 Operator Training July 13-17 2026/'
PDF={'MasterCut 1.7':R+'27_/Z_27_0669A027520206.pdf',
     'Loader AF':R+'00_Peripheral Equi/A_Loader AF/27_/Z_27_ZNC_BSA0725B101_D27_052_C.pdf',
     'Breaker (Flat Track)':R+'00_Peripheral Equi/B_Breaker Flat Track/27/Z_27_ZNC_BSA07214301_D27_052_-.pdf'}
SLUG={'MasterCut 1.7':'mc','Loader AF':'la','Breaker (Flat Track)':'br'}
CAT={'Production stops':'p','Mechanical elements not in position':'m','Technical troubles':'t'}
OUT='/home/claude/build/icons'; DPI=200; S=DPI/72
raw=json.load(open('/home/claude/codes_raw.json'))
def lines(pdf,page):
    h=subprocess.run(['pdftotext','-f',str(page),'-l',str(page),'-bbox-layout',pdf,'-'],capture_output=True,text=True).stdout
    out=[]
    for m in re.finditer(r'<line xMin="([\d.]+)" yMin="([\d.]+)" xMax="([\d.]+)" yMax="([\d.]+)">(.*?)</line>',h,re.S):
        out.append((float(m.group(2)),' '.join(re.findall(r'>([^<]+)</word>',m.group(5)))))
    return out
cache={}
def render(pdf,page):
    k=(pdf,page)
    if k not in cache:
        base=f'/tmp/r_{abs(hash(pdf))}_{page}'
        subprocess.run(['pdftoppm','-r',str(DPI),'-gray','-png','-singlefile','-f',str(page),'-l',str(page),pdf,base],check=True)
        cache[k]=Image.open(base+'.png').convert('L')
    return cache[k]
def crop(img,x0,y0,x1,y1,pad=4):
    c=img.crop((int(x0*S),int(y0*S),int(x1*S),int(y1*S)))
    inv=ImageOps.invert(c).point(lambda v:255 if v>60 else 0)
    bb=inv.getbbox()
    if not bb or (bb[2]-bb[0])<8 or (bb[3]-bb[1])<8: return None
    c=c.crop((max(bb[0]-pad,0),max(bb[1]-pad,0),min(bb[2]+pad,c.width),min(bb[3]+pad,c.height)))
    return c
res={}; miss=[]
for f in raw:
    pdf=PDF[f['machine']]; L=lines(pdf,f['page'])
    idx=[i for i,(y,t) in enumerate(L) if t.startswith(f['code'])]
    if not idx: miss.append(f['code']); continue
    i=idx[0]; y=L[i][0]
    img=render(pdf,f['page'])
    key=f"{SLUG[f['machine']]}_{CAT[f['category']]}_{f['code']}"
    main=crop(img,92,y-6,174,y+46)
    entry={'icon':None,'causeIcons':[]}
    if main:
        main.save(f'{OUT}/{key}.png',optimize=True); entry['icon']=f'icons/{key}.png'
    # cause lines: following lines matching cause texts in order
    j=i+1
    for ci,c in enumerate(f['causes']):
        while j<len(L) and not L[j][1].startswith(c[:12]): j+=1
        if j>=len(L): entry['causeIcons'].append(None); continue
        cy=L[j][0]; j+=1
        ic=crop(img,175,cy-5,200,cy+20,pad=2)
        if ic:
            ic.save(f'{OUT}/{key}_c{ci}.png',optimize=True); entry['causeIcons'].append(f'icons/{key}_c{ci}.png')
        else: entry['causeIcons'].append(None)
    res[f['machine']+'|'+f['category']+'|'+f['code']]=entry
json.dump(res,open('/home/claude/build/icons.json','w'),indent=0)
n=sum(1 for e in res.values() if e['icon']); nc=sum(1 for e in res.values() for c in e['causeIcons'] if c); tc=sum(len(e['causeIcons']) for e in res.values())
print('main',n,'/',len(raw),'cause',nc,'/',tc,'miss',miss)
