from PIL import Image
from math import *
import uuid,random,json,base64,io,os
from pathlib import Path
os.chdir(Path(__file__).resolve().parent.parent)
rng=random.Random(137)
def uid():return str(uuid.UUID(int=rng.getrandbits(128),version=4))
G={};E=[];A=[]
def group(n,p,x,y,z):
 g=G[n]=dict(name=n,uuid=uid(),origin=[x,y,z],rotation=[0]*3,children=[])
 if p:G[p]['children'].append(g)
 return n
pal='092633 0e3945 11505a 176362 247b71 349781 52b89b 83deac b6ffda ffc94d fff1a0 061925 90efbc d5ffe0 467232 739e37 a0ca48'.split()
atlas=Image.new('RGBA',(256,256))
U=V=H=0
def face(w,h,m,f):
 global U,V,H
 w,h=[max(1,round(a)) for a in (w,h)]
 if U+w>256:U=0;V+=H;H=0
 assert V+h<=256,(V,h)
 for j in range(h):
  for i in range(w):
   c=m
   if m=='leg': c=[2,2,3,4,5][min(4,int(j/h*5))]
   rgb=bytes.fromhex(pal[c])
   b=rng.choice([-6,-3,0,0,0,3,7]) if c not in (12,13) else 0
   if h>=3 and f not in ('up','down'):b+=10 if j==0 else -13 if j==h-1 else 0
   atlas.putpixel((U+i,V+j),tuple(max(0,min(255,q+b)) for q in rgb)+(255,))
 uv=[U,V,U+w,V+h];U+=w;H=max(H,h)
 if f=='up':uv=uv[2:]+uv[:2]
 if f=='down':uv=[uv[2],uv[1],uv[0],uv[3]]
 return dict(texture=0,uv=uv)
def box(g,m,x,y,z,w,h,d,r=0,b=0,a=0,n=''):
 faces={f:face(*size,m,f) for f,size in zip('north east south west up down'.split(),[(w,h),(d,h)]*2+[(w,d)]*2)}
 c=[x,y,z];s=[w,h,d]
 e=dict(name=n or ('gold' if m in (9,10) else 'light' if m in (12,13) else g)+'_'+str(len(E)),type='cube',uuid=uid(),origin=c,rotation=[r,b,a],autouv=0,box_uv=False,faces=faces)
 for k,t in [('from',-1),('to',1)]:e[k]=[round(i+t*j/2,4) for i,j in zip(c,s)]
 E.append(e);G[g]['children'].append(e['uuid'])

group('root',None,0,0,0)
box(group('body','root',0,21,0),1,0,21,0,9,9,22)
box('body',2,0,24,0,8.5,3.5,21)
box('body',3,0,17,-2,8,2,15,4)
box('body',2,0,21,-8,10,10,7)
box(group('neck','body',0,23,-9),3,0,27,-10.7,6,10,6,-23)
for i in range(4):
 box('neck',4+i%2,0,29-i*2,-8.5+i,5.6,3,3,35)
group('ruff','neck',0,30,-14)
for i in range(4):
 for s in (-1,1):
  box('ruff',5+i%3,s*(2.45-i*.55),28-i*2.7,-14+i*.34,3.2-i*.4,4,2,14,0,-s*19)
 box('ruff',6+i%2,0,27-i*2.7,-15+i*.34,3.8-i*.8,4,1.8,14)
box(group('head','neck',0,31,-12),2,0,31.2,-13,7,5.6,6.6)
box('head',3,0,30.3,-17,4.6,3.6,4)
box('head',0,0,31,-19,3.6,1.7,.65)
box('head',4,0,28.8,-17,4,1,3.9)
group('eyes','head',0,31.8,-15)
group('crown','head',0,34,-13)
group('star','body',0,22,-8)

for s,l in [(1,'_l'),(-1,'_r')]:
 ear=group('ear'+l,'head',s*3,32,-12)
 box(ear,3,s*5.4,32.6,-11.6,5,2.4,1.6,0,-s*10,s*14)
 box(ear,0,s*5.5,32.6,-12.4,3.6,1.2,.25,0,-s*10,s*14)
 box('eyes',13,s*2.45,31.8,-16.32,2,1,.25,0,0,15*s)
 box('eyes',13,s*3.51,32,-15.4,.22,1,1.8)
 box('head',1,s*2.4,32.65,-16.35,2.3,.65,.38,0,0,s*15)
 for i,(x,y,z,w,h,d) in enumerate([(2,35,-13,1.6,3,1.6),(5,36,-13,7,1.6,1.6),(8,38,-13,1.6,5,1.6),(11,37,-13,6,1.4,1.4),(14,39,-13,1.4,5,1.4),(16,40,-13,4,1.3,1.3),(17.5,41,-13,1.3,3,1.3),(8,40,-11,1.6,1.6,5),(8,45,-9,1.6,11,1.6),(6,43,-9,4,1.3,1.3),(4.5,44,-9,1.3,3,1.3),(10,46,-9,5,1.3,1.3),(12,47,-9,1.3,3,1.3),(6.5,49,-9,3.5,1.3,1.3),(5,50,-9,1.3,3,1.3),(11,38,-13,1.2,3,1.2)]):
  if i in (0,1,2,3,4,5,6,15):z-=max(0,(x-8)*.48)
  if i in (3,5):d+=2.6
  if i==7:z=-10;d=7.6
  if 8<=i<=14:z=-7
  box('crown',12 if i%3 else 8,s*x,y,z,w,h,d)
 for j in range(2):
  fern=group('fern%d'%j+l,'body',s*3,26,-6)
  for i in range(6):
   x=3+i*(.34 if j else .78);y=26+i*(.85 if j else -1);z=-6+i*(1.55 if j else .54)
   box(fern,14+i%3,s*x,y,z,1.25,1.45,2, -28 if j else 34,0,-s*36 if not j else 0)
   box(fern,15+i%2,s*(x+.48),y+.25,z+.6,1,1,3,-8 if j else 4,s*22)
 box('body',1,s*4.55,21.7,6,1.1,7,9)
 for j,(z,y) in enumerate([(5.35,24),(6.4,22.5),(8,22.5),(10,20),(10,18)]):
  box('body',13,s*6.21,y,z,.32,.68,.68)
  if j:
   box('body',6,s*6.16,(y+Y)/2,(z+Z)/2,.18,.22,hypot(y-Y,z-Z),degrees(atan2(Y-y,z-Z)))
  Z,Y=z,y
 for front in [True,False]:
  x=s*4;z=-8 if front else 8
  u=group(('front' if front else 'thigh')+l,'body',x,21,z)
  v=group(('carpus' if front else 'hock')+l,u,x,11.5,z)
  p=group(('forefoot' if front else 'hindfoot')+l,v,x,2,z)
  box('body',2,x,21,z,4.2,9,5.5 if front else 6)
  box(u,2,x,17,z,3.8,7.8,4.7)
  box(u,3,x,14.4,z,2.8,6.5,3)
  box(v,4,x,11.5,z,2.85,2.2,2.85)
  box(v,'leg',x,6.6,z,2.1,9.5,2.2)
  box(p,5,x,1.2,z-.22,2.85,2.4,3.2)
  box(group('glow_'+p,p,x,1,z-.25),12,x,1,z-.25,3,2,3.35)
 for w,h in [(3.3,.62),(.62,4),(1.5,1.5)]:
  box('star',9,s*6.28,22,-8,.18+w*.02,h,w)
 box('star',10,s*6.43,22,-8,.18,.9,.9)
box(group('tail','body',0,25,10),6,0,25,12,4,3,5,12)
box(group('tip','tail',0,24,14),7,0,23.5,15,3.5,2.7,4,32)
box('tip',8,0,22.3,16.5,2.5,1.8,2,32)
for i in range(12):
 box(group('spark%d'%i,'root',0,21,0),13,0,21,0,.62,.62,.62)
def key(g,ch,*vals):
 b=G[g];k=anim.setdefault(b['uuid'],dict(name=g,type='bone',keyframes=[]))
 k['keyframes'].append(dict(channel=ch,time=t/20,uuid=uid(),data_points=[dict(zip('xyz',[str(round(v,4)) for v in vals]))],color=-1,interpolation='linear'))
def rot(g,x=0,y=0,z=0):key(g,'rotation',-x,-y,z)
def pos(g,y=0,z=0,x=0):key(g,'position',-x,y,z)
def size(g,f):key(g,'scale',*[max(.001,f)]*3)
def curve(*pts):return interp(t,pts)
def interp(q,pts):
 for (a,b),(c,d) in zip(pts,pts[1:]):
  if q<=c:return b+(d-b)*max(0,(q-a)/(c-a))
 return pts[-1][1]

for name,N in zip('idle alert walk gallop antler_strike hurt death sleep_in sleep sleep_out'.split(),[60,10,20,10,24,8,40,48,100,32]):
 anim={};loop=name in ('idle','walk','gallop','sleep')
 A.append(dict(name=name,length=N/20,uuid=uid(),snapping=20,loop='loop' if loop else 'hold' if name in ('death','alert') else 'once',override=False,animators=anim))
 for t in range(N+1):
  q=2*pi*t/N
  dy=dz=pitch=neck=head=turn=ear=tail=strike=fall=blink=fold=0
  if name=='idle':
   neck=2*sin(q);head=-neck*.6;turn=6*sin(q);tail=6*sin(2*q)
   blink=curve((0,0),(33,0),(34,1),(36,0))
   pos('ruff',.24*(1-cos(q)))
  if name=='alert':
   ear=-23*min(1,t/4);neck=curve((0,0),(5,14),(10,10));head=-6*min(t/5,1);tail=-15*min(1,t/6)
  if name=='walk':
   dy=-1.24+.24*cos(2*q);neck=3*sin(2*q);head=-neck*.45;tail=7*sin(q)
  if name=='gallop':
   dy=curve((0,-2),(2,-3),(4,1),(6,-2),(8,-3),(10,-2))
   pitch=6*sin(q);neck=-17-pitch+5*sin(q);head=13;tail=-21+8*cos(q);ear=32
  if name=='antler_strike':
   strike=curve((0,0),(8,.7),(10,.7),(12,1),(14,.93),(18,.45),(24,0))
   dz=curve((0,0),(8,2),(10,2),(12,-4),(14,-3),(24,0))
   dy=-4.15*strike;pitch=-7*strike;neck=-48*strike;head=-10*strike;ear=46*strike;tail=-20*strike
   key('star','scale',1,*([1+curve((0,0),(7,0),(9,.52),(12,0))]*2))
  if name=='hurt':
   a=curve((0,0),(2,1),(5,.35),(8,0))
   dy=-1*a;dz=2*a;neck=16*a;head=-10*a;turn=14*a;ear=45*a;blink=a
  if name=='death':
   fall=min(1,t/10);fold=min(1,max(0,(t-10)/12))
   dy=-7.45*(fall+fold);pitch=-24*(fall-fold)
   neck=curve((0,0),(10,-18),(22,-37),(28,-78),(40,-78));head=curve((0,0),(10,16),(22,18),(28,40),(40,40))
   ear=44*fall;tail=23*fold;blink=min(1,max(0,(t-25)/3))
   size('crown',(38-t)/6 if t>=32 else 1);size('star',min(1,(40-t)/3))
  rest=name.startswith('sleep')
  breath=0
  if rest:
   def phase(a,b,c,d):
    f=(t-a)/(b-a) if name=='sleep_in' else (d-t)/(d-c) if name=='sleep_out' else 1
    f=max(0,min(1,f))
    return f*f*(3-2*f)
   fall=phase(4,26,15,32)
   fold=phase(12,33,10,26)
   settle=phase(22,48,2,16)
   blink=phase(32,42,0,4)
   if name=='sleep':breath=(1-cos(q))*.5
   dy=-7.45*(fall+fold)+.38*breath
   pitch=-18*(fall-fold)
   neck=-14*fall-49*settle+.8*breath
   head=10*fall+36*settle-1.6*breath
   turn=14*settle
   ear=25*fall+4*breath
   tail=28*fold-3*breath
  pos('body',dy,dz);rot('body',pitch)
  rot('neck',neck);rot('head',head,turn)
  rot('ruff',-neck*.45+tail*.22-70*fall)
  if name=='death' or rest:size('ruff',1-.64*fall)
  rot('tail',tail);rot('tip',tail*.5,8*sin(q) if loop and not rest else 0)
  key('eyes','scale',1,1-.999*blink,1)
  for s,l in [(1,'_l'),(-1,'_r')]:
   twitch=curve((0,0),(42,0),(45,20),(48,0)) if name=='idle' and s==1 else 0
   if name=='sleep' and s<0:twitch=curve((0,0),(59,0),(63,16),(70,0))
   rot('ear'+l,0,-s*ear,s*twitch)
   for j in range(2):rot('fern%d'%j+l,tail*.48+4*sin(2*q+j)*sin(q)*int(loop and not rest),0,s*tail*.3)
   for front in (True,False):
    u,v,p=[k+l for k in (('front','carpus','forefoot') if front else ('thigh','hock','hindfoot'))]
    z=-8 if front else 8
    lift=offset=0
    if name=='walk':
     h=(t-(5 if front else 0)-(10 if s<0 else 0))%20
     offset=-4+h*8/12 if h<=12 else 4*cos(pi*(h-12)/8)
     lift=0 if h<=12 else 2.8*sin(pi*(h-12)/8)
    if name=='gallop':
     h=(t-(5 if front else 0)-(1 if s<0 else 0))%10
     offset=interp(h,[(0,-6),(3,10),(4,14),(5,13),(7,0),(8,-12),(9,-14),(10,-6)])
     lift=interp(h,[(0,0),(3,3),(4,7),(5,8),(7,8),(8,7),(9,7),(10,0)])
    if name=='death' or rest:offset=(-.18*fall if front else .18*fold)
    if name=='antler_strike' and front:offset=-6*strike
    D=19+dy-z*sin(radians(pitch))-lift
    F=dz+z*(cos(radians(pitch))-1)-offset
    mid=degrees(atan2(F,D));bend=degrees(acos(min(1,hypot(D,F)/19)))*(1 if front else -1)
    rot(u,mid+bend-pitch);rot(v,-2*bend);rot(p,bend-mid-lift*2)
    if name=='death':size('glow_'+p,min(1,(32-t)/4))
  for i in range(12):
   k='spark%d'%i
   a=(t-28-i%5)/8
   if name=='death' and 0<a<1:
    pos(k,-12+i%4+9*a,-26+i%3*3,(-1)**i*(2+i*.68+a*2));size(k,sin(pi*a))
   else:size(k,0);pos(k,dy,dz)
# Remove constant interior samples.
for a in A:
 for bone in a['animators'].values():
  keys=bone['keyframes'];out=[]
  for ch in ('position','rotation','scale'):
   seq=[k for k in keys if k['channel']==ch]
   for i,k in enumerate(seq):
    if 0<i<len(seq)-1 and seq[i-1]['data_points']==k['data_points']==seq[i+1]['data_points']:continue
    out.append(k)
  bone['keyframes']=out
assert V+H<=128
im=io.BytesIO();atlas=atlas.crop((0,0,256,128));atlas.save(im,'PNG')
Path('great_hunt.png').write_bytes(im.getvalue())
tex=dict(name='great_hunt.png',id='0',uuid=uid(),width=256,height=128,uv_width=256,uv_height=128,internal=True,visible=True,source='data:image/png;base64,'+base64.b64encode(im.getvalue()).decode())
d=dict(meta=dict(format_version='4.10',model_format='free',box_uv=False),name='Great Hunt',model_identifier='great_hunt',resolution=dict(width=256,height=128),elements=E,outliner=[G['root']],animations=A,textures=[tex])
Path('Great_Hunt.bbmodel').write_text(json.dumps(d,separators=(',',':')),encoding='utf8')
print(len(E),len(G),V+H)


mask=Image.new('RGBA',atlas.size)
for e in E:
 if e['name'].startswith(('light','gold','crown')):
  for f in e['faces'].values():
   l,t,r,b=f['uv'];rect=(min(l,r),min(t,b),max(l,r),max(t,b))
   mask.paste(atlas.crop(rect),rect)
mask.save('great_hunt_emissive.png')


