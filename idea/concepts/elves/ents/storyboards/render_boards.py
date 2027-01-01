from pathlib import Path
import os,sys,copy
out=Path(__file__).resolve().parent
os.chdir(out.parents[1])
sys.path.insert(0,'Ancient_Ent/Source')
sys.dont_write_bytecode=True
import render as r
import numpy as np
from PIL import Image,ImageFont,ImageDraw,ImageColor
base=r.d
colors=lambda h: np.array(ImageColor.getrgb('#'+h))
types=[
('frost','Морозный','Снежная тайга','564438 906e54 1a4948 296058 e5faff 72daff'),
('swamp','Болотный','Мангровое болото','693525 a55c39 565d19 8b901e c47233 edff49'),
('cherry','Цветущий','Вишнёвая роща','492539 834457 b34e75 f787a9 ffc3d6 ffb995'),
('birch','Берёзовый','Берёзовый лес','b1a79a e9e4d7 a96412 ed9710 ffce47 ffc438'),
('jungle','Тропический','Джунгли','633620 9c5630 155634 348931 83bf3a 9eff48'),
('acacia','Акациевый','Саванна','5e5048 c56229 79722a 9b9428 cdba4f ff9733')]
frames=[('wake',4,28,8,'Сон'),('wake',20,28,8,'Пробуждение'),('idle',0,0,3,'Покой'),('walk',6,78,6,'Шаг'),
('sweep',8,20,10,'Замах'),('sweep',12,44,12,'Боковой удар'),('slam',15,24,6,'Подъём рук'),('slam',20,52,10,'Удар о землю'),
('root_cast',28,-27,15,'Призыв корней'),('hurt',2,27,6,'Получение урона'),('death',22,28,9,'На коленях'),('death',56,60,30,'Падение')]
def variant(i):
 slug,title,biome,pal=types[i]
 oak,wood,moss,leaf,lime,gold=map(colors,pal.split())
 mats=dict(oak=oak,wood=wood,dark=oak*.55,hole=colors('190f1b'),leaf=leaf,moss=moss,lime=lime,gold=gold,light=gold*.28+183,snow=colors('def3ff'),ice=colors('80cefa'),pink=colors('da46b1'),cream=colors('fff4cd'),vine=leaf*.85)
 r.d=copy.deepcopy(base)
 E=r.E={c['uuid']:c for c in r.d['elements']}
 groups={}
 def visit(g):
  groups[g['name']]=g
  for c in g['children']:
   if isinstance(c,dict):visit(c)
 visit(r.d['outliner'][0])
 def box(g,m,x,y,z,w,h,d,a=0):
  uid=str(len(E));p=np.array([x,y,z]);v=np.array([w,h,d])/2+.001
  E[uid]=dict(name=m+'_'+uid,origin=p,rotation=[0,0,a],**{'from':p-v,'to':p+v},faces={})
  groups[g]['children'].append(uid)
 def cap(g,x,y,w,d):
  box(g,'moss',x,y,0,w,3,d)
  box(g,'leaf',x,y+1,-1,w-3,2,d-1)
  box(g,'lime',x-1,y+2,0,w-6,1.3,d-3)
 if i in (0,2,5):
  for g in ['branchL','branchR','treetop']:
   for uid in groups[g]['children']:del E[uid]
   groups[g]['children']=[]
 if i==0:
  for y,w in [(67,38),(74,27),(81,16),(86,8)]:
   cap('crown',0,y,w,w*.62)
   box('crown','oak',0,y-3,0,4,7,4)
   for s in (-1,1):box('crown','snow',s*(w/2-3),y+1.6,-2,6,1.6,w*.55)
 if i==2:
  cap('treetop',-2,76,23,14)
  box('crown','oak',17,70,0,17,3,4,18)
  cap('branchR',23,74,21,13);cap('branchL',-14,69,18,12)
 if i==5:
  cap('treetop',0,76,30,14)
 for s,suf in [(1,'R'),(-1,'L')]:
  g='mantle'+suf; b='branch'+suf;f='elbow'+suf
  if i==0:
   box(g,'snow',16*s,54,0,15,2,15)
   for x,h in [(12,5),(18,8),(21,4)]:box(g,'ice',x*s,51-h/2,-8,1,h,1)
   box(f,'snow',s*16,34,0,11,2,12)
  if i==1:
   cap(b,s*17,69,18,12)
   for j,h in enumerate([8,15,10,19]):
    box(b,'vine',s*(13+j*3),68-h/2,-5,1.7,h,1.5)
   for group,x,y,z in [(g,18,56,-3),(f,21,30,-3),(f,20,24,-3)]:
    box(group,'cream',s*x,y,z,6,1.4,6);box(group,'lime',s*x,y+1,z,5,1.5,5)
  if i==2:
   for group,x,y,z in [(g,18,54,-5),(f,18,34,-5),(b,14,69,-6)]:
    for j in range(3):box(group,'lime' if j==1 else 'leaf',x*s+j*3-3,y+j%2*2,z,3.8,3,4)
  if i==3:
   box(b,'wood',s*12,74,0,3,12,3,-s*6);cap(b,s*13,80,11,10)
   box('treetop','oak',0,81,0,3,8,3);cap('treetop',0,85,12,10)
  if i==4:
   for j in range(3):
    box(b,'leaf',s*(12+j*4),71-j,-2,7,3,15,-s*j*12)
    box(b,'vine',s*(14+j*3),61-j*2,-6,1.6,17+j*3,2)
   for group,x,y,z in [(g,16,52,-10),(f,17,28,-7)]:
    for dx,dy in [(0,2),(0,-2),(2,0),(-2,0)]:box(group,'pink',x*s+dx,y+dy,z,2.4,2.4,1)
    box(group,'cream',x*s,y,z-1,2,2,1)
  if i==5:
   box('crown','wood',s*17,70,0,17,3,4,22*s);cap(b,s*24,74,22,12)
 rng=np.random.default_rng(42)
 r.tex=np.zeros((len(E)*32,32,3),np.uint8)
 for j,e in enumerate(E.values()):
  m=e['name'].split('_')[0]
  noise=rng.uniform(.78,1.19,(32,32))
  if m in ('oak','wood','dark'):
   noise=.35*noise+.65*np.repeat(rng.uniform(.7,1.24,(6,32)),6,axis=0)[:32]
   if i==3:
    for y in range(0,32,3):
     for x in range(1,32,6):
      k=x+rng.integers(3);noise[y,k:k+rng.integers(2,5)]=.22
  if m in ('light','gold'):noise[:]=1
  r.tex[j*32:j*32+32]=np.clip(noise[:,:,None]*mats[m],0,255)
  w,h,d=np.subtract(e['to'],e['from'])
  for face,u,v in zip(['north','east','south','west','up','down'],[w,d,w,d,w,w],[h,h,h,h,d,d]):
   e['faces'][face]={'uv':[0,j*32,min(31,round(u)),j*32+min(31,round(v))]}
 return slug,title,biome,tuple(gold.tolist())
def font(size,b=False):return ImageFont.truetype('C:/Windows/Fonts/segoeui'+('b' if b else '')+'.ttf',size)
def board(i):
 slug,title,biome,tone=variant(i)
 page=Image.new('RGB',(2040,1900),'#0e1926');draw=ImageDraw.Draw(page)
 draw.text((34,14),title+' энт',font=font(52,True),fill='white')
 draw.text((2004,38),biome.upper()+'    /    NOMOSIKI     0'+str(i+1),font=font(24,True),fill=tone,anchor='ra')
 for j,(clip,t,yaw,pitch,label) in enumerate(frames):
  x=24+j%4*501;y=106+j//4*594
  V=r.rot([pitch,0,0])@r.rot([0,yaw,0])
  bounds=np.array([V@c+s*abs(V@B).sum(axis=1)/2 for n,c,B,e in r.scene(clip,t) for s in [-1,1]])
  lo=bounds.min(0);hi=bounds.max(0)
  scale=min(5,455/(hi[0]-lo[0]),447/(hi[1]-lo[1]))
  center=(lo+hi)/2;center[1]=lo[1]+221/scale
  page.paste(r.render(clip,t,yaw,pitch,490,480,scale,V.T@center),(x,y))
  draw.rectangle((x,y+480,x+489,y+576),fill='#1a2737')
  draw.rectangle((x+18,y+480,x+470,y+481),fill='#3a4b60')
  draw.text((x+18,y+489),f'{j+1:02}',font=font(25,True),fill=tone)
  draw.text((x+75,y+489),label,font=font(25,True),fill='white')
  draw.text((x+76,y+530),clip+'   /   '+f'{t/20:.2f}'.replace('.',',')+' с',font=font(20),fill='#bbccdf')
 page.save(out/(slug+'.png'))
 print(slug,flush=True)
for i in range(6):board(i)
overview=Image.new('RGB',(1260,1000),'#0e1926')
pen=ImageDraw.Draw(overview)
for i in range(6):
 slug,title,_,tone=variant(i)
 x=i%3*420;y=i//3*500
 overview.paste(r.render('idle',0,24,7,410,438,4.6,(0,43,0)),(x+5,y+5))
 pen.text((x+210,y+448),title,font=font(24,True),fill=tone,anchor='ma')
overview.save(out/'overview.png')
