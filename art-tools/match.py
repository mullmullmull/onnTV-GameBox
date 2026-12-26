import json,os,re,unicodedata,sys
ROM='../ROM'
REPO={'snes':'Nintendo_-_Super_Nintendo_Entertainment_System','nes':'Nintendo_-_Nintendo_Entertainment_System','md':'Sega_-_Mega_Drive_-_Genesis','pce':'NEC_-_PC_Engine_-_TurboGrafx_16'}
def norm(s):
    s=re.sub(r'\(.*?\)|\[.*?\]','',s)
    s=unicodedata.normalize('NFKD',s).encode('ascii','ignore').decode().lower()
    m=re.match(r'^(.*), (the|a|an)\b(.*)$',s)
    if m: s=m.group(2)+' '+m.group(1)+m.group(3)
    s=s.replace('&','and')
    s=re.sub(r'^(the|a|an) ','',s)
    return re.sub(r'[^a-z0-9]+','',s)
def rank(n):
    junk=len(re.findall(r'\(',n))-1+len(re.findall(r'\[',n))*3
    r=9
    for i,k in enumerate(['(USA)','(World)','(USA, Europe)','(Europe)','(Japan)','(USA','(World','(Europe','(Japan']):
        if k in n: r=i;break
    return (max(junk,0),r)
idx={}
for s,r in REPO.items():
    t=json.load(open(f'tree_{r}.json'))['tree']
    names=[x['path'][len('Named_Boxarts/'):-4] for x in t if x['path'].startswith('Named_Boxarts/') and x['path'].endswith('.png')]
    d={}
    for n in names: d.setdefault(norm(n),[]).append(n)
    idx[s]=(set(names),d)
OV={"Castlevania 2 - Simon's Quest (U).nes":"Castlevania II - Simon's Quest (USA)","Dragon Warrior 2 (U).nes":"Dragon Warrior II (USA)","Dragon Warrior 3 (U).nes":"Dragon Warrior III (USA)","Dragon Warrior 4 (U).nes":"Dragon Warrior IV (USA)","Zelda 2 - The Adventure of Link (U).nes":"Zelda II - The Adventure of Link (USA)","Toys (USA).md":"Toys - Let the Toy Wars begin! (USA)"}
out=[];miss=[]
for s in REPO:
    for f in sorted(os.listdir(f'{ROM}/{s}')):
        if f.startswith('.'):continue
        base=os.path.splitext(f)[0]
        names,d=idx[s]
        safe=re.sub(r'[&*/:`<>?\\|]','_',base)
        hit=safe if safe in names else None
        how='exact'
        if f in OV: hit=OV[f];how='manual'
        if not hit:
            c=d.get(norm(base))
            if c: hit=sorted(c,key=rank)[0]; how='fuzzy'
        out.append(dict(system=s,file=f,title=re.sub(r'\s*\(.*?\)','',base).strip(),art=hit,how=how if hit else None))
        if not hit: miss.append((s,f))
json.dump(out,open('match.json','w'),indent=1)
print(len(out),'roms',sum(1 for o in out if o['how']=='exact'),'exact',sum(1 for o in out if o['how']=='fuzzy'),'fuzzy',len(miss),'miss')
for m in miss: print(m)
