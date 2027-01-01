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
pal='201636 31215c 45317b 614399 9263ca c099ea b9a5c9 e2d3e2 fff2de f6b834 ffe787 180f2d e593ff fff3ff 734eb4'.split()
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
   if m=='wing':
    t=(i if f=='east' else w-1-i)/w if f in ('east','west') else (1 if f=='south' else 0)
    c=8 if t>=.8 else 4 if t>=.57 else 2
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
box(group('body','root',0,13,0),1,0,13,0,9,8,17)
box('body',2,0,10,0,7,3,13)
box(group('hips','body',0,13,6),1,0,13,6,9.4,8.2,7)
box(group('chest','body',0,13,-6),2,0,13.4,-6,10,9,7)
box(group('neck','chest',0,16,-7),6,0,18,-8,8,8,7,-20)
for j in range(3):
 box('neck',6+j%2,0,13+j*2.35,-10.7-j*.42,3+j*2.6,4,2.4,-15)
h=group('head','neck',0,20,-10)
box(h,2,0,21,-11,9,7.5,7.5)
box(h,1,0,20,-13,9.2,4,4)
box(h,7,0,18.95,-15.65,4.6,1.8,2.7)
box(h,11,0,19.65,-16.85,2.2,1.2,1)
box(group('jaw',h,0,18,-14),6,0,17.65,-15.4,4,1,2.8)
box('jaw',11,0,18.1,-15.55,3.8,.24,2.7)
group('mouth_fx',h,0,18,-18)
cr=group('crescent',h,0,23.5,-15)
box(cr,9,0,22.94,-15.06,2,.75,.7)
for s,l in [(1,'_l'),(-1,'_r')]:
 box(cr,9,s*1.14,23.37,-15,.72,.92,.72)
 box(cr,10,s*1.4,24,-15,.5,.65,.6)
 box(h,11,s*2.35,20.86,-15,3.15,1.93,.48,a=s*10)
 box(h,12,s*2.37,20.85,-15.28,2.12,1.24,.24,a=s*10)
 box(h,13,s*2.14,20.84,-15.45,.82,1.07,.15)
 box(h,3,s*2.74,22.07,-15.1,3.48,.65,.6,a=s*15)
 box(h,3,s*4.32,19.8,-11.9,1,2.5,4,a=s*12)
 ear=group('ear'+l,h,s*3,24,-10)
 for j in range(3):
  box(ear,1,s*(3+j*.51),25+j*1.9,-10,3.3-j*.9,2.2,2.4-j*.42)
  box(ear,7 if j==0 else 6,s*(2.9+j*.51),25+j*1.9,-11.25+j*.21,1.9-j*.7,1.85,.35)
 box(ear,8,s*4.45,30.48,-9.8,1.16,1.85,1.25,a=-s*17)
 for j in range(3):
  box('neck',7 if j!=1 else 6,s*(3.25+j*.67),15+j*2,-8.6,3.1,3.7,5,-25,0,-s*28)
  box('neck',8,s*(2.3+j*.95),14.9+j*2,-11.25,1.7,3.5,1.25,-20,0,-s*34)
 for front in (True,False):
  z=-6 if front else 6;x=s*3.65
  u,v,p=[k+l for k in (('shoulder','forearm','paw_front') if front else ('thigh','shin','paw_back'))]
  group(u,'body',x,12,z);group(v,u,x,7,z);group(p,v,x,2,z)
  box(u,2 if front else 1,x,10.15,z,4.15,6.85,4.6)
  box(v,2,x,4.65,z,3.28,5.75,3.26)
  box(v,3,x,3,z,3.4,2,3.38)
  box(p,2,x,1,z-.55,3.85,2,4.6)
  for j in [-1,0,1]:box(p,8,x+j*1.22,1,z-2.7,1.13,1.9,1.25)
  if front:
   for w,d in [(3.5,.72),(.72,3.5),(1.6,1.6)]:box(u,9,s*(5.83+w*.01),11.35,z,.32,w,d)
   box(u,10,s*6.04,11.35,z,.2,1,1)
 wing=group('wing'+l,'body',s*4.6,16.9,-4.75)
 mid=group('wing_mid'+l,wing,s*5.8,16.9,3.25)
 tip=group('wing_tip'+l,mid,s*5.8,16.9,10.25)
 box(wing,3,s*5.55,17,-1,2.6,2.4,9)
 box(wing,4,s*6.8,16.8,-4,1,2,2,a=s*12)
 for j in range(3):
  y=16.55-j*2.05;xx=s*(6.35-j*.28)
  box(wing,2,xx,y,-.55+j*.35,1.8,2.3,8.2-j*.65)
  box(mid,3,xx,y+.28,6.75,1.68,2.24,7.4,-5)
  feather=group('fan'+str(j)+l,tip,xx,y+.6,10.25)
  length=[6.7,7,4.9][j]
  box(feather,4,xx,y+.96,10.25+length*.35,1.54,2.22,length*.74,-8)
  box(feather,8,xx,y+1.4,10.25+length*.91,1.48,2,length*.44,-8)
  box(mid,4,s*(abs(xx)+.84),y+.72,8,.25,.82,4.7,-6)
  box(wing,3,s*(abs(xx)+.9),y+.27,1,.26,.78,4,-6)
parent='hips'
for j in range(8):
 z=9+j*3
 parent=group('tail_%02d'%(j+1),parent,0,12,z)
 box(parent,2 if j%2==0 else 5,0,12,z+1.5,2.14-j*.06,2.14-j*.06,3.24)
sn=group('snake_head',parent,0,12,33)
box(sn,2,0,12,34.65,3.7,2.8,4.4)
box(sn,7,0,11.34,36.35,3.4,1.17,2)
for s in [-1,1]:
 box(sn,11,s*1.8,12.4,35,.27,1.26,1.9)
 box(sn,12,s*1.97,12.4,35.22,.15,.78,1.16)
box(group('tongue',sn,0,11,37),12,0,11,37.83,.4,.34,1.8)
for s in [-1,1]:box('tongue',12,s*.22,11,39,.26,.26,.94,b=s*25)

for j,r in enumerate([32,6,-15,-24,-17,-10,5,20]):
 G['tail_%02d'%(j+1)]['rotation'][0]=r
G[sn]['rotation'][0]=3
G['tongue']['rotation'][0]=32
halo=group('last_moon','root',0,13,0)
box(halo,9,0,13,0,2,.75,.7)
for side in [-1,1]:
 box(halo,9,side*1.14,13.43,0,.72,.92,.72)
 box(halo,10,side*1.4,14.06,0,.5,.65,.6)
for j in range(16):
 group('spark_'+str(j),'root',0,13,0)
 box('spark_'+str(j),[12,5,13,4][j%4],0,13,0,.8,.8,.8)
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
for name,N in zip('idle walk run takeoff fly land moon_shot bite hurt death'.split(),[60,20,12,14,16,12,26,14,6,20]):
 anim={};loop=name in ('idle','walk','run','fly')
 A.append(dict(name=name,length=N/20,uuid=uid(),snapping=20,loop='loop' if loop else 'hold' if name=='death' else 'once',override=False,animators=anim))
 for t in range(0,N+1,2 if N==60 else 1):
  q=2*pi*t/N
  dy=dz=pitch=nod=jaw=ear=spread=flap=tuck=reach=lift=fall=0
  freq=1;wag=5
  if name=='idle':
   lift=.25*(1-cos(q));nod=2*sin(q)
   pos('chest',lift);rot('tongue',curve((0,0),(44,0),(48,-42),(52,0)))
  elif name=='walk':
   dy=-.58+.29*cos(2*q);nod=2*sin(2*q);wag=7
  elif name=='run':
   dy=curve((0,-1.3),(3,-.25),(5,1.35),(8,-1.55),(10,-.9),(12,-1.3))
   pitch=6*sin(q);ear=32;nod=-pitch*.65;wag=3
  elif name=='fly':
   spread=tuck=1;flap=curve((0,55),(6,-30),(10,-4),(16,55));dy=3.5-1.1*cos(q);pitch=4;nod=-4+3*sin(q);ear=22
  elif name=='takeoff':
   spread=curve((0,0),(6,1));flap=curve((0,0),(6,60),(10,-30),(14,55))
   dy=curve((0,0),(5,-3),(8,1),(11,4),(14,2.4));tuck=curve((0,0),(8,0),(14,1));pitch=curve((0,0),(5,-5),(8,12),(14,4));nod=-pitch;ear=22*tuck
  elif name=='land':
   spread=curve((0,1),(5,1),(12,0));flap=curve((0,55),(4,68),(8,15),(12,0))
   dy=curve((0,2.4),(4,-1.2),(7,-2.8),(12,0));pitch=curve((0,4),(4,-9),(8,-3),(12,0));tuck=curve((0,1),(5,0));nod=-pitch;ear=22*tuck
  elif name=='moon_shot':
   dy=curve((0,0),(8,-2.9),(11,-2.9),(14,3.8),(16,4),(20,-2),(26,0))
   pitch=curve((0,0),(8,-9),(11,-9),(14,5),(16,9),(20,-8),(26,0))
   reach=curve((0,0),(11,0),(14,1),(16,1),(20,0));ear=curve((0,0),(8,52),(16,52),(26,0))
   spread=curve((0,0),(10,.09),(14,1),(16,1),(22,0));flap=curve((0,0),(14,52),(16,34),(20,0))
   jaw=curve((0,0),(9,9),(12,14),(14,35),(16,25),(19,0));nod=-pitch+curve((0,0),(9,8),(14,0),(16,15),(21,0))
   size(cr,curve((0,1),(11,1.32),(15,1)))
  elif name=='bite':
   f=curve((0,0),(4,-.4),(7,1),(9,.8),(14,0))
   dy=-2*abs(f);pitch=-14*f;dz=-2*f;nod=-12*f
   jaw=curve((0,0),(5,38),(6,34),(7,0));ear=40*abs(f)
  elif name=='hurt':
   f=curve((0,0),(2,1),(6,0))
   rot('neck',18*f,12*f,9*f);rot(h,-6*f,0,-12*f)
   for l in ['_l','_r']:rot('ear'+l,54*f)
   continue
  elif name=='death':
   fall=curve((0,0),(5,.5),(10,1));dy=-8.05*fall
   pitch=curve((0,0),(5,-22),(10,-2));nod=8*fall;ear=58*fall
   rot('neck',-34*fall);wag=2*(1-fall)
   vanish=curve((0,1),(16,1),(19,.001))
   size('body',vanish)
   size(halo,curve((0,0),(15,0),(17,1),(19,1),(20,0)))
   pos(halo,curve((0,-7),(15,-7),(20,0))+4.9*(1-vanish),-13)
   rot(halo,0,-38)
   pos('root',-4.9*(1-vanish))
  pos('body',dy,dz);rot('body',pitch);rot(h,nod,0,fall*24);rot('jaw',jaw)
  for s,l in [(1,'_l'),(-1,'_r')]:
   twitch=curve((0,0),(36,0),(40,22),(46,0)) if name=='idle' and s==1 else 0
   rot('ear'+l,ear+twitch,s*twitch,0)
   rot('wing'+l,0,s*82*spread,s*(flap*.83+lift*3))
   rot('wing_mid'+l,-3*spread,s*9*spread,s*(-9*spread))
   rot('wing_tip'+l,0,-s*4*spread,s*(-10*spread-8*spread*sin(q)))
   for j in range(3):rot('fan'+str(j)+l,(j-1)*16*spread)
   for front in (True,False):
    u,v,p=[k+l for k in (('shoulder','forearm','paw_front') if front else ('thigh','shin','paw_back'))]
    z=-6 if front else 6
    D=10+dy-z*sin(radians(pitch));Z=-dz;roll=0
    if name=='walk':
     step=(t-({(1,True):0,(-1,True):10,(1,False):15,(-1,False):5}[s,front]))%20
     Z=-4.5+.75*step if step<=12 else 4.5*cos(pi*(step-12)/8)
     if step>12:D-=2.2*sin(pi*(step-12)/8);roll=-18*sin(pi*(step-12)/8)
    if name=='run':
     phase=(t-(7 if front else 0)-(s<0))%12
     Z=interp(phase,[(0,-5),(4,5),(6,6),(10,-5),(12,-5)])
     if phase>4:D-=3.5*sin(pi*(phase-4)/8)
    if fall:Z=(-1 if front else 1)*min(10,fall*19)
    L=max(1,hypot(D,Z));ang=degrees(atan2(-Z,D));bend=degrees(acos(min(1,L/10)))*(-1 if front else 1)
    a=ang+bend-pitch;b=-2*bend;c=roll-a-b-pitch
    # Extend the limb slightly at full stride.
    extra=max(0,L-10) if name=='walk' else 0
    if name=='walk':pos(v,-extra/2);pos(p,-extra/2)
    for mix,angles in [(tuck,(-35,72,-65) if front else (10,-80,18)),(reach,(53,22,-35) if front else (-16,-49,14))]:
     a,b,c=[r*(1-mix)+k*mix for r,k in zip((a,b,c),angles)]
    if name in ('land','moon_shot') and 0<t<N:pos(p,.45*min(1,t/3,(N-t)/3))
    rot(u,a);rot(v,b);rot(p,c)
  for j in range(8):
   g='tail_%02d'%(j+1)
   wave=sin(q-j*.54)
   rx=wave*2.2 if name!='idle' else wave*1.35
   if not loop:rx*=sin(pi*t/N)
   if name=='death':rx=fall*([20,0,-20,0,0,0,0,0][j]-G[g]['rotation'][0])
   else:rx+=(-pitch-dy*2 if j==0 else dy*2 if j==4 else 0)
   rot(g,rx,wag*wave*(1 if loop else sin(pi*t/N)))
  rot(sn,-3*fall,14*sin(q),-6*sin(q))
  if name in ('moon_shot','death'):
   for j in range(16):
    g='spark_'+str(j);a=j*2.4
    if name=='death':
     f=min(1,max(0,(t-12-j%4)/5))
     pos(g,-9+f*(10+j%5)+4.9*(1-vanish),13-j*1.75,6*sin(a)*f)
     size(g,sin(pi*f)*1.3)
    else:
     f=min(1,max(0,(t-4)/10));radius=(1-f)*7+1.3
     pos(g,4+radius*sin(a+f*3)+dy,-19-max(0,t-14)*3.3,radius*cos(a+f*3))
     size(g,curve((0,0),(4,0),(12,.8),(14,1.5),(19,0)))
    rot(g,t*12,j*25,t*18)
# Sleep clips are appended after the original animations to retain every existing UUID.
for parent,bone,indices,pivot in [
 ('head','eyes',[17,18,19,75,76,77],(0,20.85,-15)),
 ('snake_head','snake_eyes',[141,142,143,144],(0,12.4,35))]:
 group(bone,parent,*pivot)
 for idx in indices:
  child=E[idx]['uuid']
  G[parent]['children'].remove(child)
  G[bone]['children'].append(child)
def smooth(x):
 x=min(1,max(0,x))
 return x*x*(3-2*x)
for name,N in [('sleep_in',48),('sleep',100),('sleep_out',32)]:
 anim={}
 A.append(dict(name=name,length=N/20,uuid=uid(),snapping=20,loop='loop' if name=='sleep' else 'once',override=False,animators=anim))
 for t in range(0,N+1,2 if name=='sleep' else 1):
  asleep=name=='sleep'
  rising=name=='sleep_out'
  q=2*pi*t/N if asleep else 0
  breath=(1-cos(q))*.5
  def phase(start,end,wake_start,wake_end):
   if asleep:return 1
   return 1-smooth((t-wake_start)/(wake_end-wake_start)) if rising else smooth((t-start)/(end-start))
  down=phase(6,33,8,29)
  lean=phase(4,20,16,29)-phase(20,33,8,16)
  pitch=-8*lean
  rest=phase(22,46,3,14)
  curl=phase(13,44,4,22)
  eyes=phase(32,43,0,4)
  snake=phase(39,48,1,6)
  perk=sin(pi*t/12) if rising and t<=12 else 0
  twitch=curve((0,0),(59,0),(63,1),(70,0)) if asleep else 0
  if not asleep or t in (0,N):
   for fx in [halo]+['spark_'+str(k) for k in range(16)]:
    pos(fx,-7.65*down)
  pos('body',-7.65*down)
  rot('body',pitch)
  pos('chest',.42*breath)
  rot('neck',-46*rest+6*perk)
  rot('head',38*rest-3*perk,9*rest,6*rest)
  pos('head',-2.65*rest-.22*breath,-2.5*rest)
  for bone,f in [('eyes',eyes),('snake_eyes',snake)]:
   key(bone,'scale',1-.06*f if bone=='snake_eyes' else 1,1-.83*f,1-.94*f if bone=='eyes' else 1)
  pos('eyes',-.35*eyes,-.15*eyes)
  key('snake_eyes','position',0,-.17*snake,0)
  key('tongue','scale',1,1,1-.998*phase(18,27,12,19))
  for s,l in [(1,'_l'),(-1,'_r')]:
   rot('ear'+l,24*rest-13*perk+(14*twitch if s<0 else 0),s*11*rest,s*9*rest)
   pos('wing'+l,.3*breath)
   rot('wing'+l,5*down-.9*breath,0,s*(6*lean+2*breath))
   rot('wing_tip'+l,4*down+breath)
   for front in (True,False):
    u,v,p=[k+l for k in (('shoulder','forearm','paw_front') if front else ('thigh','shin','paw_back'))]
    z=-6 if front else 6
    D=10-7.65*down-z*sin(radians(pitch))
    angle=degrees(acos(max(0,min(1,D/10))))*(1 if front else -1)
    rot(u,angle-pitch);rot(v);rot(p,-angle)
  for j in range(8):
   bone='tail_%02d'%(j+1)
   base=G[bone]['rotation'][0]
   rx=-base+phase(31,46,3,10)*[10,2,-1,1,7,7,5,-4][j]
   rx+=base*(1-phase(0,15,20,32))
   rot(bone,rx,[-27,-31,-33,-32,-29,-24,-13,4][j]*curl+(2*sin(q) if j==6 else 0))
  rot('snake_head',-3*curl+2*sin(q),-7*curl,3*curl)


im=io.BytesIO();atlas=atlas.crop((0,0,256,128));atlas.save(im,'PNG')
Path('lunar_chimera.png').write_bytes(im.getvalue())
tex=dict(name='lunar_chimera.png',id='0',uuid=uid(),width=256,height=128,uv_width=256,uv_height=128,internal=True,visible=True,source='data:image/png;base64,'+base64.b64encode(im.getvalue()).decode())
d=dict(meta=dict(format_version='4.10',model_format='free',box_uv=False),name='Lunar Chimera',model_identifier='lunar_chimera',resolution=dict(width=256,height=128),elements=E,outliner=[G['root']],animations=A,textures=[tex])
Path('Lunar_Chimera.bbmodel').write_text(json.dumps(d,separators=(',',':')),encoding='utf8')
print(len(E),len(G),V+H)
