from render import *
from pathlib import Path
from PIL import ImageColor
import math
folder=Path('Ancient_Ent/Source/rebuilt');folder.mkdir(exist_ok=True)
src=(folder.parent/'build.py').read_text(encoding='utf-8-sig')
exec(next(l for l in src.splitlines() if l.startswith('pal=')))
old=tex.copy()
im=Image.new('RGBA',(256,256))
def shade(m,w,h,x,y,side,id):
 top=side=='up'
 if side=='down':return 0 if m in ('gold','light','lime') else 1
 if m=='light':return 1 if side=='south' else 3 if side=='north' else 2
 if m=='gold':return 3 if top else 2 if y<h*.65 else 1
 if m=='hole':return 3 if top else 2 if side=='east' else 0 if y<h*.75 else 1
 if m in ('leaf','lime','moss'):
  wave=math.sin(x*.68+id)*.15+.09*math.cos(x*1.22)
  f=(y+.5)/h+wave
  if top:return 3 if f<.38 else 2
  return 3 if f<.19 else 2 if f<.63 else 1 if f<.94 or h<5 else 0
 if top:
  if min(w,h)<4:return 2
  r=math.hypot((x+.5)/w-.45,(y+.5)/h-.52)
  return 1 if .23<r<.37 else 3 if r>.55 else 2
 if w>h*1.35:x,y,w,h=y,x,h,w
 a=(x+.5)/w;b=(y+.5)/h
 if w<5 or h<6:
  if w>2 and x==w-1:return 1
  if y==0 and h>3:return 3
  return 2 if b<.78 else 1
 t=id%5
 center=.44+.12*math.sin(id)+.12*math.sin(5*b+t)
 bend=a-center
 v=2 if -.34<bend<.31 else 1
 if b>.83+.09*math.cos(5*a):v=1
 if w>=7 and h>=8 and id%3!=0:
  u=(a-.49)*1.1;z=(b-.47-.08*math.sin(t))*1.48
  r=math.hypot(u,z)
  ang=math.atan2(z,u)
  phase=(r-.053*ang+.04*math.sin(ang*2))%.333
  if r<.385:
   v=1 if phase<.115 else 3 if phase>.27 else 2
   if r<.085:v=0
  elif abs(bend)<.35:v=2
  if .395<r<.49 and abs(u)>.26:v=1
 else:
  if -.16<bend<.015 and .12<b<.74:v=1
  if .02<bend<.19 and .18<b<.55:v=3
 if x==0 and b<.52:v=2
 if y==0 and x<w*.65:v=3
 if x==w-1 and b>.65:v=0
 return v
for id,e in enumerate(d['elements']):
 m=e['name'].split('_')[0]
 for side,f in e['faces'].items():
  l,t,r,b=f['uv'];w=abs(r-l);h=abs(b-t)
  for y in range(h):
   for x in range(w):
    im.putpixel((min(l,r)+x,min(t,b)+y),pal[m][shade(m,w,h,x,y,side,id)])
path=folder/'ancient_ent_clean.png'
im.save(path)
tex[:]=np.array(im)[:,:,:3]
d['textures'][0].update(name=path.name,source='data:image/png;base64,'+base64.b64encode(path.read_bytes()).decode())
model=folder/'Ancient_Ent_Clean.bbmodel'
model.write_text(json.dumps(d,separators=(',',':')))

