from math import *
from pathlib import Path
import json,io,base64,os,uuid,random
from PIL import Image,ImageDraw
os.chdir(Path(__file__).resolve().parents[1])
rng=random.Random(741)
def uid(): return str(uuid.UUID(int=rng.getrandbits(128),version=4))
G={}; E=[]; A=[]; tiles=[]
def group(n,p,x,y,z):
 g=G[n]=dict(name=n,uuid=uid(),origin=[x,y,z],rotation=[0]*3,children=[])
 if p:G[p]['children'].append(g)
 return n
pal='a65a2e b76b35 864321 63311d f4dfb6 d9b684 39251f 241a19 744127 48271b eba936 ffe387 164739 246048 416522 688e28 90b635 fff3d8 fffff1 231813 402920 c88549'.split()
def box(g,m,x,y,z,w,h,d,r=0,b=0,a=0,n=''):
 c=[x,y,z];dims=[w,h,d]
 e=dict(name=(n or g)+'_'+str(len(E)),uuid=uid(),type='cube',origin=c,rotation=[r,b,a],autouv=0,box_uv=False,faces={})
 for key,s in [('from',-1),('to',1)]:e[key]=[round(i+s*j/2,4) for i,j in zip(c,dims)]
 for f,(u,v) in zip('north east south west up down'.split(),[(w,h),(d,h)]*2+[(w,d)]*2):
  tiles.append((max(1,round(v)),max(1,round(u)),m,f,e))
 E.append(e);G[g]['children'].append(e['uuid'])
group('root',None,0,0,0)
B=group('body','root',0,22,0)
box(B,0,0,22,0,11.8,11.8,25.8)
box(B,1,0,22.3,9,12.4,11.4,8.5)
box(B,0,0,22,-9.6,12.2,11.6,7.8)
box(B,5,0,16.3,-1,10.6,1.3,18)
box(B,4,0,21,-13.1,7,9,2,9)
box(B,17,0,20,-14,4.5,6,1,10)
T=group('tail',B,0,26.8,13)
box(T,1,0,24.8,14.4,3.8,6,3,-32)
box(T,4,0,23.5,14.4,3.9,5,2.4,-32)
N=group('neck',B,0,25,-10)
box(N,0,0,30,-13,7.9,14,8,-30)
box(N,4,0,29,-16.3,5.6,10,2.8,-30)
for i in range(3):box(N,17,0,31-i*2,-18.3+i*.93,4.3-i*.8,3,1.5,-18)
H=group('head',N,0,35,-16)
box(H,1,0,35.6,-17.5,8,7.4,8.5)
box(H,0,0,34.4,-22.3,5.8,4.3,4.6)
box(H,4,0,33.8,-24.4,5.5,3.6,3)
box(H,5,0,32.45,-22.3,5.1,1,6.6)
box(H,6,0,35,-25.9,3.7,1.65,.85)
box(H,3,0,33.05,-25.94,3.9,.27,.15)
eyes=group('eyes',H,0,36,-20)
R=group('antlers',H,0,39,-16)
D=group('bridle',H,0,35,-17)
box(D,9,0,34.3,-23,6,4.8,1)
box(D,8,0,35.5,-16.7,8.25,7.8,1)
C=group('collar',B,0,25,-12)
S=group('saddle',B,0,28,1)
group('seat',S,0,30,1)
P=group('blanket',S,0,28,1)
box(P,12,0,27.8,1,12.8,1,15)
box(S,9,0,28.9,1,10,1.8,12)
box(S,8,0,29.8,1,9,.4,10)
box(S,9,0,30,-4.7,10.4,3,1.5,12)
box(S,8,0,30.3,6.7,10.4,3.6,1.6,-18)
box(S,9,0,15.7,0,12.5,1.2,2)
for s,l in [(1,'_l'),(-1,'_r')]:
 ear=group('ear'+l,H,s*3.5,37,-15)
 box(ear,2,s*5.9,37.8,-14.5,5.8,2.9,1.7,0,-s*18,s*22)
 box(ear,5,s*6,37.8,-15.27,4.3,1.65,.45,0,-s*18,s*22)
 box(ear,2,s*8.6,39,-13.5,1.1,1.8,1.4,0,-s*18,s*22)
 for x,y,z,w,h,d,r,b,a in [(3.5,40.5,-16,1.65,5,1.7,16,0,-35),(8.2,43.25,-14.6,9,1.45,1.5,0,-22,22),(8,45,-14.7,1.3,4.6,1.3,-9,0,-3),(11.8,45.2,-13,1.2,2.5,1.3,8,0,-18)]:
  box(R,17,s*x,y,z,w,h,d,r,b*s,a*s)
 box(eyes,19,s*4,36,-20,.28,1.9,2.35)
 box(eyes,18,s*4.16,36.4,-20.56,.12,.8,.8)
 box(eyes,19,s*3.33,36,-21.76,1.3,1.6,.18)
 box(H,17,s*3.2,37.3,-21.82,1.8,.55,.3,0,0,16*s)
 box(H,2,s*4,37.25,-20,.45,.6,3,-12)
 box(H,7,s*1.17,34.94,-26.35,.76,.62,.2)
 box(D,9,s*4.08,34.8,-19.2,.35,.85,5.6)
 box(D,8,s*3.57,34.8,-22.15,.42,.86,2.6,0,s*36)
 box(D,10,s*4.25,34.9,-16.75,.4,1.95,2)
 box(D,9,s*4.47,34.9,-16.75,.2,1.12,1.12)
 for i in range(4):
  x=1.1+i*1.64
  box(C,14+i%2,s*x,23.7+i*.89,-14.7+i*.98,3,4.1,2.25,14,s*-27,s*31)
  box(C,15+i%2,s*x,25+i*.87,-15.1+i*.97,2.55,3.2,2.1,14,s*-26,s*41)
 box(C,14,s*5.5,27.4,-10,2.6,2.8,5,-12,0,s*36)
 box(P,12,s*6.28,23.1,1,.65,10.3,14.8,n='brocade')
 box(S,9,s*6.58,21.8,0,.54,12.6,1.9)
 for z in (-3.9,5.9):
  box(S,8,s*6.68,27.5,z,.6,4,1.6)
  box(S,10,s*7,26.5,z,.3,1.8,2.2)
  box(S,9,s*7.18,26.6,z,.16,1,1.3)
 st=group('stirrup'+l,S,s*7,26,0)
 box(st,8,s*7,21.8,0,.45,9,1)
 for z in (-1.22,1.22):box(st,10,s*7,16.35,z,.6,3.3,.52,(17 if z<0 else -17))
 box(st,10,s*7,14.8,0,1.45,.5,3.8)
 for j,(z,y) in enumerate([(8.65,26.8),(9.9,25.6),(11.4,25.6),(12.48,23.8),(12.22,22)]):
  box(B,18,s*6.28,y,z,.22,.68,.68)
  if j:box(B,17,s*6.24,(y+Y)/2,(z+Z)/2,.12,.17,hypot(z-Z,y-Y),degrees(atan2(Y-y,z-Z)))
  Z,Y=z,y
 for y,z in [(26.8,11.6),(23,9.3),(21.7,10.35)]:box(B,4,s*6.25,y,z,.16,.52,.52)
star=group('star',C,0,24,-16.8)
box(star,10,0,24,-16.75,1,4.35,.7)
box(star,10,0,24,-16.78,4,.9,.72)
box(star,11,0,24,-17.2,1.97,1.97,.6,0,0,45)
box(star,18,0,24,-17.57,.82,.82,.25,0,0,45)
legs=[]
for i,(kind,s,z) in enumerate([('hind',1,9.8),('front',1,-9.6),('hind',-1,9.8),('front',-1,-9.6)]):
 x=s*4.45; rear=kind=='hind'
 k=kind+('_l' if s==1 else '_r')
 group(k,B,x,21,z)
 off=2.2 if rear else .65
 def link(g,m,y1,z1,y2,z2,w,d,extra=.6):
  box(g,m,x,(y1+y2)/2,(z1+z2)/2,w,hypot(y2-y1,z2-z1)+extra,d,degrees(atan2(z1-z2,y1-y2)))
 link(k,0,22,z,12,z-off,3.8,4.2)
 box(k,1,x,20,z,4.25,7,5.6)
 shin=group(k+'_shin',k,x,12,z-off)
 if rear:
  link(shin,0,12,z-off,8,z+1.6,3.3,3.5)
  low=group(k+'_hock',shin,x,8,z+1.6)
  link(low,4,8,z+1.6,3,z,2.7,2.7)
 else:
  link(shin,0,12,z-off,8.5,z-.4,3.1,3.2)
  link(shin,4,8.5,z-.4,3,z,2.75,2.85)
 box(shin,1,x,12,z-off,3.4,2.5,3.5)
 foot=group(k+'_hoof',low if rear else shin,x,3,z)
 box(foot,5,x,2.9,z,2.85,1.35,2.9)
 box(foot,6,x,1.25,z-.38,3.05,2.5,3.8)
 box(foot,7,x,.38,z-.4,3.12,.76,3.85)
 legs.append((k,z,off))
atlas=Image.new('RGBA',(256,128)); mask=Image.new('RGBA',atlas.size)
u=v=row=0
for h,w,m,f,e in sorted(tiles,key=lambda q:-q[0]):
 if u+w>256:u=0;v+=row;row=0
 assert v+h<=128
 tile=Image.new('RGBA',(w,h))
 for j in range(h):
  for i in range(w):
   shade=rng.choice([-10,-6,-3,0,0,2,4,8,11]) if m!=18 else 0
   if h>=4 and f not in ('up','down'):shade+=round(9-18*j/h)+(6 if j==0 else -6 if j==h-1 else 0)
   tile.putpixel((i,j),tuple(min(255,max(0,q+shade)) for q in bytes.fromhex(pal[m]))+(255,))
 if e['name'].startswith('brocade') and f in ['east','west']:
  draw=ImageDraw.Draw(tile)
  draw.rectangle((0,0,w-1,h-1),outline='#be8b39')
  for X in (2,12):
   t=1 if X==2 else -1
   for a,b in [(0,4),(1,5),(2,6),(3,7),(4,7),(2,4),(3,3),(0,7)]:
    draw.point((X+a*t,b),fill='#e8b94f')
 atlas.paste(tile,(u,v))
 if e['name'].startswith('star'):mask.paste(tile,(u,v))
 uv=[u,v,u+w,v+h]
 if f=='up':uv=uv[2:]+uv[:2]
 if f=='down':uv=[uv[2],uv[1],uv[0],uv[3]]
 e['faces'][f]=dict(texture=0,uv=uv)
 u+=w;row=max(row,h)
atlas.save('riding_stag.png');mask.save('riding_stag_emissive.png')
print(len(E),len(G),v+row)
def export():
 tex=dict(name='riding_stag.png',id='0',uuid=uid(),width=256,height=128,uv_width=256,uv_height=128,internal=True,visible=True,source='data:image/png;base64,'+base64.b64encode(Path('riding_stag.png').read_bytes()).decode())
 d=dict(meta=dict(format_version='4.10',model_format='free',box_uv=False),name='Riding Stag',model_identifier='riding_stag',resolution=dict(width=256,height=128),elements=E,outliner=[G['root']],animations=A,textures=[tex])
 Path('Riding_Stag.bbmodel').write_text(json.dumps(d,separators=(',',':')),encoding='utf8')
def key(g,ch,vals):
 bone=G[g]
 a=anim.setdefault(bone['uuid'],dict(name=g,type='bone',keyframes=[]))
 a['keyframes'].append(dict(channel=ch,time=t/20,uuid=uid(),data_points=[dict(zip('xyz',[str(round(v,4) or 0) for v in vals]))],color=-1,interpolation='linear'))
def rot(g,x=0,y=0,z=0):key(g,'rotation',(-x,-y,z))
def pos(g,y=0,z=0,x=0):key(g,'position',(-x,y,z))
def interp(*points):
 for (a,x),(b,y) in zip(points,points[1:]):
  if t<=b:return x+(y-x)*(t-a)/(b-a)
 return points[-1][1]
def rad(a):return radians(a)
def solve(k,z,off,dz,lift,toe):
 # Two-link sagittal IK. Adjust shoulder travel at the limits of extension.
 alpha=rad(pitch)
 hy=22+dy-cos(alpha)-z*sin(alpha)
 hz=shift-sin(alpha)+z*cos(alpha)
 y=hy-3-lift; q=hz-z-dz
 L=hypot(9,off); dist=hypot(y,q)
 extra=max(0,dist-2*L)
 theta=atan2(q,y)
 dd=acos(min(1,dist/(2*L)))-atan2(off,9)
 pos(k,-extra*cos(theta-alpha),-extra*sin(theta-alpha))
 upper=degrees(theta+dd); lower=degrees(theta-dd)
 rot(k,upper-pitch)
 rot(k+'_shin',lower-upper)
 if k.startswith('hind'):
  # Hock flexion with a matching correction to the ankle position.
  flex=-min(22,lift*3)
  rot(k+'_hock',flex)
  a=rad(flex)
  pos(k+'_hock',-5+5*cos(a)-1.6*sin(a),-1.6+5*sin(a)+1.6*cos(a))
  lower+=flex
 rot(k+'_hoof',toe-lower)
for name,length,mode in [('idle',60,'loop'),('walk',24,'loop'),('trot',16,'loop'),('gallop',12,'loop'),('jump',18,'once'),('attack_antlers',18,'once'),('attack_mounted',18,'once'),('hurt',6,'once'),('graze',80,'loop'),('death',20,'hold')]:
 anim={}
 A.append(dict(name=name,length=length/20,uuid=uid(),snapping=20,loop=mode,override=False,animators=anim))
 for t in range(length+1):
  p=t/length; wave=sin(tau*p)
  dy=shift=pitch=roll=neck=head=yaw=tail=ear=swing=0
  feet=[[0,0,0] for i in legs]
  if name=='idle':
   neck=2*wave; head=-wave; yaw=4*wave
   ear=interp((0,0),(39,0),(42,28),(45,-8),(48,0))
   tail=interp((0,0),(14,0),(17,24),(21,-6),(25,0))
   pos('collar',.23*(1-cos(tau*p)))
  if name in ('walk','trot','gallop'):
   j=['walk','trot','gallop'].index(name)
   duty=[.63,.43,.32][j]; stride=[6.7,8.5,8.4][j]
   phases=[[0,.25,.5,.75],[0,.5,.5,0],[0,6/12,1/12,7/12]][j]
   dy=[-.48+.22*cos(4*pi*p),-.25-.64*sin(4*pi*p),.1-1.12*cos(tau*(p-.89))][j]
   pitch=[.8*wave,1.3*wave,5.5*sin(tau*(p+.08))][j]
   neck=[3,4,7][j]*sin(tau*p*(2 if j<2 else 1))-[0,4,12][j]
   head=-neck*.65;tail=6+5*wave+6*j;ear=-9*j;swing=5*wave*(j+1)
   for i,phase in enumerate(phases):
    u=(p-phase)%1
    if u<duty:feet[i]=[stride*(2*u/duty-1),0,0]
    else:
     a=(u-duty)/(1-duty);h=sin(pi*a)
     dz=stride*cos(pi*a)
     if j==2:dz+=4*sin(2*pi*a)**2*cos(pi*a)
     feet[i]=[dz,[2.8,4.4,6.4][j]*h,-[24,38,53][j]*h*(1.2-a)]
  if name=='jump':
   dy=interp((0,0),(3,-2.5),(6,0),(12,0),(15,-2.6),(18,0))
   pitch=interp((0,0),(3,-4),(6,12),(9,2),(12,-11),(15,-5),(18,0))
   neck=-pitch*.65-7*sin(pi*p);tail=28*sin(pi*p)
   for i in range(4):
    a=interp((0,0),(4,0),(7,1),(10,1),(13,0)) if i%2 else interp((0,0),(6,0),(10,1),(12,1),(15,0))
    feet[i]=[a*(4 if i%2 else 7),a*(9 if i%2 else 6),-55*a]
  if name.startswith('attack_'):
   neck=interp((0,0),(4,10),(8,-65),(9,-67),(12,13),(14,10),(18,0))
   head=interp((0,0),(4,4),(8,-19),(10,-20),(12,3),(18,0))
   pitch=interp((0,0),(4,3),(8,-9),(10,-7),(12,6),(18,0))
   shift=interp((0,0),(4,1.2),(9,-2.1),(13,-.7),(18,0))
   dy=interp((0,0),(4,-1),(8,-2.2),(12,-.6),(18,0))
   ear=-32*sin(pi*p);tail=18*sin(pi*p)
   for i in [1,3]:
    a=interp((0,0),(10,0),(12,1),(15,0))
    feet[i]=[-a*2,a*3.4,-a*22]
   if name=='attack_mounted':
    neck=min(2,neck);head=min(0,head);pitch=min(0,pitch)*.52;dy*=.65
    feet=[[0,0,0] for i in legs]
  if name=='hurt':
   a=interp((0,0),(2,1),(4,.4),(6,0))
   neck=12*a;head=-8*a;yaw=16*a;ear=-44*a;shift=1.1*a;dy=-.8*a
  if name=='graze':
   a=interp((0,0),(5,.1),(16,1),(64,1),(75,.1),(80,0))
   neck=-108*a;head=38*a+2*sin(8*pi*p)*a;pitch=-10*a;dy=-2.55*a
   yaw=4*wave*a;tail=9*wave;ear=12*sin(6*pi*p)
   for i in [1,3]:feet[i]=[(-4 if i==1 else 3)*a,2*sin(pi*a),0]
  if name=='death':
   front=interp((0,0),(2,.18),(6,1));back=interp((0,0),(5,.08),(11,1))
   dy=-7*(front+back); pitch=-27*(front-back)
   roll=-interp((0,0),(9,0),(13,24),(17,76),(20,72))
   neck=interp((0,0),(3,-16),(6,6),(11,-35),(17,-57),(20,-61))
   head=interp((0,0),(6,12),(12,-4),(20,10))
   ear=-40*front;tail=-12*back
   for i in range(4):
    a=front if i%2 else back
    feet[i]=[a*(2 if i%2 else -3),a*.8,-72*a]
   yaw=roll*.31
   for i in range(4):
    a=abs(roll)/76
    feet[i][0]+=(1 if i%2==0 else -1)*a*5
    feet[i][1]-=a*(9 if i<2 else 11)
    feet[i][2]+=a*53
   rot('head',head,0,-roll*.92)
  if name in ('idle','death','hurt','graze'):
   closed=interp((0,0),(8,0),(11,1)) if name=='death' else max(0,1-abs(t-(2 if name=='hurt' else 26))/2)
   key(eyes,'scale',(1,1-.94*closed,1))
  pos(B,dy,shift);rot(B,pitch,0,roll);rot(N,neck,yaw)
  if name!='death':rot(H,head)
  rot(T,tail,0,wave*8)
  for s,l in [(1,'_l'),(-1,'_r')]:
   rot('ear'+l,0,s*ear*(.45 if s<0 and name=='idle' else 1),s*ear*.35)
   rot('stirrup'+l,swing*s)
  for leg,foot in zip(legs,feet):solve(*leg,*foot)
 for id,bone in list(anim.items()):
  out=[]
  for ch in ('position','rotation','scale'):
   seq=[k for k in bone['keyframes'] if k['channel']==ch]
   if all(all(float(v)==0 for v in k['data_points'][0].values()) for k in seq):continue
   for i,k in enumerate(seq):
    if 0<i<len(seq)-1 and seq[i-1]['data_points']==k['data_points']==seq[i+1]['data_points']:continue
    out.append(k)
  if out:bone['keyframes']=out
  else:del anim[id]
export()

# Bake ground contact into the fall after evaluating the full skeleton.
from preview import scene
anim=A[-1]['animators']
for t in range(21):
 floor=min(c[1]-abs(b[1]).sum()/2 for _,c,b,_ in scene('death',t))
 pos('root',-floor)
export()


