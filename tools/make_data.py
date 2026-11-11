import re, json
S='/home/claude/src/'
DOCS={
 '01':(S+'Z_01_0669A001520107.pdf.txt','MasterCut 1.7 – Ch.01 Safety','01_/Z_01_0669A001520107.pdf'),
 '21':(S+'Z_21_0669A021520105.pdf.txt','MasterCut 1.7 – Ch.21 Machine operation','21_/Z_21_0669A021520105.pdf'),
 '27':(S+'27__Z_27_0669A027520206.pdf.txt','MasterCut 1.7 – Ch.27 Display (CUBE)','27_/Z_27_0669A027520206.pdf'),
 '55':(S+'Z_55_0669A055520110.pdf.txt','MasterCut 1.7 – Ch.55 Maintenance','55_/Z_55_0669A055520110.pdf'),
 'PR':(S+'04_PR_settings_091-091a_Action_in_case_of_a_scanning_errort.pdf.txt','Power Register settings','04_PR settings/091-091a Action in case of a scanning errort.pdf'),
 'BRJ':(S+'00_Peripheral_Equi_B_Breaker_Flat_Track_25_074-081_Jam_elimination_zone_1-3.pdf.txt','Breaker Flat Track – Ch.25 Machine operation','00_Peripheral Equi/B_Breaker Flat Track/25/074-081 Jam elimination zone 1-3.pdf'),
 'L27':(S+'00_Peripheral_Equi_A_Loader_AF_27__Z_27_ZNC_BSA0725B101_D27_052_C.pdf.txt','Loader AF – Ch.27 Display','00_Peripheral Equi/A_Loader AF/27_/Z_27_ZNC_BSA0725B101_D27_052_C.pdf'),
 'B27':(S+'00_Peripheral_Equi_B_Breaker_Flat_Track_27_Z_27_ZNC_BSA07214301_D27_052_-.pdf.txt','Breaker Flat Track – Ch.27 Display','00_Peripheral Equi/B_Breaker Flat Track/27/Z_27_ZNC_BSA07214301_D27_052_-.pdf'),
}
PAGES={k:open(v[0]).read().split('\f') for k,v in DOCS.items()}
# id: (doc, title, first printed page, last printed page)  — printed page n == pdf page n
SEC={
 's01_mcb':('01','Main circuit breaker',22,23),
 's01_keysel':('01','Key selector',24,24),
 's01_estop':('01','Emergency stop',25,26),
 's01_alarm':('01','Acoustic warning and alarm lamp',27,27),
 's01_feedpc':('01','Photocell at the feeder',29,29),
 's01_guards':('01','Movable guards',30,31),
 's01_lightc':('01','Light curtains at the delivery',32,32),
 's01_upperchase':('01','Upper chase locking',33,33),
 's01_lowerstops':('01','Stops – lower equipment',34,34),
 's01_gbchainlock':('01','Gripper bar chain locking device',35,35),
 's01_manualdrive':('01','Manual drive (safety)',36,36),
 's01_inside':('01','Conditions prior to any intervention INSIDE the machine',39,40),
 's21_startup':('21','Start-up of the machine',17,20),
 's21_ordstop':('21','Ordinary stop',21,21),
 's21_stopwithdraw':('21','Stop machine to withdraw a sheet',22,22),
 's21_progstop':('21','Programmed stop',23,23),
 's21_rate':('21','Hourly capacity / production rate',26,27),
 's21_cutforce':('21','Cutting force setting',28,29),
 's21_limiter':('21','Cutting force limiter',30,30),
 's21_autopress':('21','Automatic pressure ON and OFF',31,32),
 's21_manualdrive':('21','Manual drive',37,39),
 's21_blocked':('21','Machine blocked under pressure',40,40),
 's21_clutch':('21','Clutch of gripper bar chains',41,52),
 's21_suppro':('21','Intermediate support roller',64,64),
 's21_infeed':('21','Sheet infeed',66,70),
 's21_loading':('21','Loading of the feeder',76,76),
 's21_upperchase':('21','Upper chase',78,85),
 's21_lowereq':('21','Lower diecutting equipment',92,97),
 's21_strip':('21','Stripping station',98,104),
 's21_stripphoto':('21','Photocells at the stripping station outlet',105,107),
 's21_pinholder':('21','Pin holder frame – lower stripper',108,110),
 's21_delivery':('21','Delivery',111,111),
 's21_frontwaste':('21','Front waste separating tools',112,115),
 's21_ejector':('21','Sheet ejector',117,119),
 's27_fields':('27','HMI malfunction fields (RID / FIL / GEO / FUN / DEF)',20,21),
 's27_colors':('27','Malfunction icon colours',31,31),
 's27_find':('27','Finding a malfunction',51,52),
 's27_pr':('27','F2 Power Register (production)',62,76),
 's27_interrupt':('27','Interruption of sheet infeed',82,82),
 's27_prparams':('27','Parameter setting – F2 Power Register',87,93),
 's27_prlube':('27','Lubrication of the Power Register (indicator)',140,141),
 's_pr_scan':('PR','Action in case of a scanning error',1,1),
 's55_lube':('55','Lubrication (general)',16,17),
 's55_motor':('55','Electric motor maintenance',18,18),
 's55_scanning':('55','Daily – Scanning device of the Power Register',31,31),
 's55_oilres':('55','Weekly – Oil reservoirs',34,34),
 's55_hyd_w':('55','Weekly – Hydraulic unit',35,35),
 's55_gbclube':('55','Weekly – Central lubrication of gripper bar chains',36,36),
 's55_prlube':('55','Weekly – Power Register central lubrication',37,37),
 's55_airfilt':('55','Weekly – Air filters',39,43),
 's55_central_m':('55','Monthly – Central lubrication',47,50),
 's55_bleed':('55','Monthly – Bleeding of the compressed-air tank',57,57),
 's55_clutchdisp':('55','Half-yearly – Preventive displacement of clutch of gripper bar chains',59,64),
 's55_hyd_y':('55','Yearly – Hydraulic unit (incl. gripper bar chain tension bleeding)',82,88),
 's55_oilfilters':('55','Oil filters',110,111),
 's55_brake':('55','Brake and clutch',112,119),
 's55_gripperbars':('55','Gripper bars',120,121),
 's55_accum':('55','Piston-type accumulator',122,122),
 's55_cabinetac':('55','Cabinet air conditioners',123,123),
 'sbr_jam':('BRJ','Jam elimination zones 1–3',1,8),
}
def clean(t):
    out=[]
    for l in t.split('\n'):
        s=re.sub(r'\s{3,}','  ',l.strip())
        if not s: continue
        if re.match(r'^(MASTERCUT|LOADER|BREAKER|=>)',s) or '=>' in s: continue
        if re.search(r'Bobst Mex SA|^\d{4}[A-Z0-9]\d\s+\d{4}',s): continue
        if re.fullmatch(r'[\dA-Z]{1,6}(\s+[\dA-Z]{1,6})*',s) and not re.search(r'[a-z]',s) and len(s)<30: continue  # figure callouts
        if re.fullmatch(r'P\d{4,6}(\s+P\d{4,6})*',s): continue
        s=re.sub(r'^(m|❍|D)\s+','• ',s)
        out.append(s)
    # drop trailing footer section title line (repeats page title) if matches last line
    return out
sections={}
for sid,(d,title,a,b) in SEC.items():
    P=PAGES[d]; lines=[]
    for n in range(a,b+1):
        lines+=clean(P[n-1])
    # remove footer chapter labels (e.g. "Safety", "Machine operation")
    foot={'Safety','Machine operation','Screen','Touch screen','Production chapter','Parameter setting','Information','Maintenance','Production stops','Technical troubles','Breaker','Machine Operation'}
    lines=[l for l in lines if l not in foot and not l.startswith('Maintenance - ')] if d!='55' else [l for l in lines if not re.fullmatch(r'Maintenance - \S+',l) and l not in foot]
    # join wrapped lines into paragraphs
    paras=[]
    for l in lines:
        if paras and not l.startswith('•') and not paras[-1].endswith(('.',':')) and l[:1].islower():
            paras[-1]+=' '+l
        else: paras.append(l)
    KEEP={'type','up','down','stop','free','time','ready','in','out','off','on','page','related'}
    def fix(p):
        p=re.sub(r'(\s{2,}[A-Z0-9]{1,6})+$','',p)
        p=re.sub(r'(\w)- (\w+)',lambda m: m.group(1)+('-' if m.group(2).lower() in KEEP else '')+m.group(2),p)
        p=p.replace('”','"').replace('“','"')
        return p
    paras=[fix(p) for p in paras]
    sections[sid]={'id':sid,'title':title,'manual':DOCS[d][1],'file':DOCS[d][2],'pages':f'{a}' if a==b else f'{a}–{b}','text':'\n'.join(paras)}

M={  # MasterCut code -> sections
 'B0100018':['s21_ordstop','s21_startup'],'B0100138':['s01_estop'],'B0100448':['s01_estop','s21_startup'],
 'B0201178':['s21_loading','s21_infeed'],'B0302008':['s01_guards'],'B0303188':['s01_keysel'],
 'B0303778':['s01_lightc','s01_feedpc'],
 'B0304018':['s21_stripphoto','s21_ejector'],'B0401088':['s21_stripphoto','s21_ordstop'],
 'B0401378':['s21_loading','s27_interrupt'],'B0401808':['s21_startup'],
 'B0300618':['s21_manualdrive','s01_manualdrive'],'B0301548':['s01_gbchainlock','s21_clutch'],
 'B0301728':['s21_clutch','s55_clutchdisp'],'B0301818':['s21_upperchase','s01_upperchase'],
 'B0301828':['s21_lowereq','s01_lowerstops'],'B0301948':['s21_strip'],'B0302038':['s55_motor'],
 'B0302148':['s21_delivery'],'B0302898':['s21_frontwaste'],'B0302908':['s21_frontwaste'],
 'B0302918':['s21_suppro'],'B0303298':['s55_prlube','s27_prlube'],
 'B0304348':['s21_cutforce','s21_limiter'],'B0304838':['s21_strip'],
 'B0304998':['s21_clutch','s55_gripperbars'],'B0305058':['s55_gripperbars','s21_clutch'],
 'B0305928':['s21_pinholder'],'B0307598':['s21_ejector'],
 'B0300338':['s55_hyd_y'],'B0300358':['s55_lube','s55_central_m','s55_oilres'],'B0300798':['s55_brake'],
 'B0300908':['s55_oilfilters'],'B0300958':['s55_gbclube','s55_central_m'],
 'B0301838':['s21_rate'],'B0301918':['s55_cabinetac'],'B0304078':['s55_airfilt','s55_bleed'],
 'B0307238':['s55_airfilt'],'B0400098':['s55_hyd_w','s55_accum'],
 'B0400188':['s01_mcb'],'B0402268':['s01_mcb'],
 'B0400428':['s21_limiter','s21_cutforce','s21_blocked'],'B0400448':['s55_motor'],
 'B0400968':['s21_stopwithdraw','s21_manualdrive'],'B0401098':['s55_hyd_w','s55_hyd_y'],
}
REG=['B0303918','B0303948','B0303988','B0304368','B0304378','B0304418','B0304428','B0304448','B0307498',
     'B0303878','B0303938','B0304388','B0303328','B0303888','B0303898','B0303908','B0304408','B0304438','B0304458']
for c in REG: M.setdefault(c,[]); M[c]=M[c]+['s27_pr','s27_prparams','s_pr_scan','s55_scanning']
TIPS={ # cause phrase -> operator tip (practical, not from manual)
 'mechanical unit not in place':'Check the named unit is fully pushed in / engaged and its locking lever or catch is closed. The sensor must see it in its end position.',
 'tighten the element':'The clamping of the named element is not confirmed – re-tighten / re-clamp it, then reset.',
 'lock the element':'The locking device of the named element is not confirmed – engage the lock, then reset.',
 'reference data incorrect':'The axis/element has lost its reference position – re-initialise it from the CUBE (or call maintenance if it keeps returning).',
 'malfunctioning of an element':'Component / electrical fault. Write down RID, FIL, GEO and FUN shown under the icon and give them to maintenance – they point to the exact device on the wiring diagram.',
 'upper limit reached':'A value or travel has reached its maximum limit – check settings and mechanical end positions.',
 'lower limit reached':'A value or travel is below its minimum – check supply / setting.',
 'filter clogged':'Replace or clean the filter (see maintenance section below).',
 'weak oil flow':'Check oil level in the reservoir and the lubrication circuit.',
 'incorrect pressure':'Check pressure / oil level of the hydraulic circuit.',
 'no mark or not conform':'Check the triangular register mark is printed, in the right place and clean; check photocell lens and contrast setting.',
 'parameter settings incorrect':'Re-check the Power Register parameters (contrast / detection) on the CUBE.',
 'jam':'Stop the machine, clear the jammed sheet(s) at the location indicated by GEO, then reset.',
 'batch not removed':'Remove the batch from the delivery, then reset.',
 'no material':'Pile / batch empty – reload material.',
 'give an impulse on the push-button':'Press the indicated push-button once (e.g. "Machine ready").',
 'light curtain interrupted':'Something is breaking the light curtain beam – remove it and reset.',
 'movable guard open':'Close the guard completely.',
 'pulse generator fault':'Encoder / pulse generator problem – note RID/FIL and call maintenance.',
 'exceeding the time':'An operation did not finish in time (timeout) – reset and retry; if repeated, call maintenance.',
 'circuit-breaker tripped':'A circuit breaker has tripped – maintenance must find the cause before resetting.',
 'upper temperature limit':'Overheating – let it cool, check ventilation/cooler; call maintenance if repeated.',
 'element to be lubricated':'Lubrication is due – perform the lubrication (see section below).',
}
SEV={'Production stops':'stop','Mechanical elements not in position':'mechanical','Technical troubles':'technical'}
raw=json.load(open('/home/claude/codes_raw.json'))
ICONS=json.load(open('/home/claude/build/icons.json'))
faults=[]
for o in raw:
    secs=['s27_fields','s27_colors']
    if o['machine']=='MasterCut 1.7':
        secs=M.get(o['code'],[])+(['s01_inside'] if o['category']!='Production stops' else [])+secs
    if o['machine'].startswith('Breaker') and o['code'] in ('B0402788','B0303758','B0308238'): secs=['sbr_jam']+secs
    tips=[]
    for c in o['causes']:
        for k,v in TIPS.items():
            if k in c.lower() and v not in tips: tips.append(v)
    faults.append({'code':o['code'],'title':o['title'],'machine':o['machine'],'category':o['category'],'kind':SEV[o['category']],
                   'causes':o['causes'],'tips':tips,'icon':ICONS[o['machine']+'|'+o['category']+'|'+o['code']]['icon'],'causeIcons':ICONS[o['machine']+'|'+o['category']+'|'+o['code']]['causeIcons'],'sections':list(dict.fromkeys(secs)),
                   'source':{'manual':DOCS[{'MasterCut 1.7':'27','Loader AF':'L27','Breaker (Flat Track)':'B27'}[o['machine']]][1],
                             'file':o['source'].split(' (')[0],'page':o['page']}})
unused=[s for s in sections if not any(s in f['sections'] for f in faults)]
for s in unused: del sections[s]
missing=[f['code'] for f in faults if f['machine']=='MasterCut 1.7' and len(f['sections'])==1]
print('MC codes w/o procedure:',missing)
data={'version':1,'generated':'2026-11-11','root':'MasterCut 1.7 Operator Training July 13-17 2026','faults':faults,'sections':sections}
json.dump(data,open('/home/claude/build/faults.json','w'),ensure_ascii=False,indent=0)
import os;print(len(faults),len(sections),os.path.getsize('/home/claude/build/faults.json'))
