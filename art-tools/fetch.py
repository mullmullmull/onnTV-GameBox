import json,os,urllib.parse,urllib.request,io
from concurrent.futures import ThreadPoolExecutor
from PIL import Image
REPO={'snes':'Nintendo_-_Super_Nintendo_Entertainment_System','nes':'Nintendo_-_Nintendo_Entertainment_System','md':'Sega_-_Mega_Drive_-_Genesis','pce':'NEC_-_PC_Engine_-_TurboGrafx_16','arcade':'FBNeo_-_Arcade_Games'}
ARC={'breakers':('Breakers','Breakers'),'breakrev':('Breakers Revenge','Breakers Revenge'),'bstars':('Baseball Stars Professional (NGM-002)','Baseball Stars Professional'),'bstars2':('Baseball Stars 2','Baseball Stars 2'),'fatfury1':('Fatal Fury - King of Fighters _ Garou Densetsu - Shukumei no Tatakai (NGM-033 ~ NGH-033)','Fatal Fury'),'fatfury2':('Fatal Fury 2 _ Garou Densetsu 2 - Arata-naru Tatakai (NGM-047 ~ NGH-047)','Fatal Fury 2'),'fatfury3':('Fatal Fury 3 - Road to the Final Victory _ Garou Densetsu 3 - Haruka-naru Tatakai (NGM-069 ~ NGH-069)','Fatal Fury 3'),'kof98':("The King of Fighters '98 - The Slugfest _ King of Fighters '98 - Dream Match Never Ends (NGM-2420)","The King of Fighters '98"),'mslug':('Metal Slug - Super Vehicle-001','Metal Slug'),'mslug2':('Metal Slug 2 - Super Vehicle-001_II (NGM-2410 ~ NGH-2410)','Metal Slug 2'),'mslug3':('Metal Slug 3 (NGM-2560)','Metal Slug 3'),'mslugx':('Metal Slug X - Super Vehicle-001 (NGM-2500 ~ NGH-2500)','Metal Slug X'),'nam1975':('NAM-1975 (NGM-001 ~ NGH-001)','NAM-1975'),'neobombe':('Neo Bomberman','Neo Bomberman'),'sengoku':('Sengoku _ Sengoku Denshou (NGM-017 ~ NGH-017)','Sengoku'),'sengoku2':('Sengoku 2 _ Sengoku Denshou 2','Sengoku 2'),'sengoku3':('Sengoku 3 _ Sengoku Densho 2001 (set 1)','Sengoku 3'),'turfmast':('Neo Turf Masters _ Big Tournament Golf','Neo Turf Masters'),'sfa':("Street Fighter Alpha - warriors' dreams (950727 Euro)","Street Fighter Alpha"),'sfa2':('Street Fighter Alpha 2 (USA 960306)','Street Fighter Alpha 2'),'sfa3':('Street Fighter Alpha 3 (980904 USA)','Street Fighter Alpha 3'),'pzloop2':('Puzz Loop 2 (010302 Euro)','Puzz Loop 2')}
CORE={'snes':'snes9x','nes':'fceumm','md':'genesis_plus_gx','pce':'mednafen_pce','neogeo':'fbneo','cps2':'fbneo'}
games=[]
for o in json.load(open('match.json')):
    games.append(dict(system=o['system'],file=o['file'],title=o['title'],art=o['art'],repo=REPO[o['system']]))
for s in ('neogeo','cps2'):
    for f in sorted(os.listdir(f'../ROM/{s}')):
        if f.startswith('.'):continue
        k=os.path.splitext(f)[0]
        a,t=ARC[k]
        games.append(dict(system=s,file=f,title=t,art=a,repo=REPO['arcade']))
os.makedirs('art',exist_ok=True)
def get(g):
    key=os.path.splitext(g['file'])[0]
    safe=''.join(c if c.isalnum() or c in ' -_.' else '_' for c in key)
    g['artfile']=f"{g['system']}_{safe}.jpg"
    out='art/'+g['artfile']
    if os.path.exists(out): return g
    cands=[g['art']]
    for c in cands:
        u=f"https://raw.githubusercontent.com/libretro-thumbnails/{g['repo']}/master/Named_Boxarts/{urllib.parse.quote(c.replace('&','_'))}.png"
        try:
            d=urllib.request.urlopen(u,timeout=40).read()
            if len(d)<300 and not d.startswith(b'\x89PNG'):
                t=d.decode().strip()
                u=f"https://raw.githubusercontent.com/libretro-thumbnails/{g['repo']}/master/Named_Boxarts/{urllib.parse.quote(t)}"
                d=urllib.request.urlopen(u,timeout=40).read()
            im=Image.open(io.BytesIO(d)).convert('RGB'); im.thumbnail((360,360)); im.save(out,quality=85); return g
        except Exception as e: g['err']=str(e)
    g['artfile']=None; return g
with ThreadPoolExecutor(8) as ex: res=list(ex.map(get,games))
bad=[g for g in res if not g['artfile']]
print(len(res),'games',len(bad),'failed'); [print(g['file'],g.get('err')) for g in bad]
for g in res: g['core']=CORE[g['system']]
json.dump(res,open('games_full.json','w'),indent=1)
