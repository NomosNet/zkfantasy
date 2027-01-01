import numpy as np, json,base64,uuid,random,math
from PIL import Image
from pathlib import Path
from scipy.spatial.transform import Rotation
random.seed(77)
def uid():return str(uuid.uuid4())
G={};E=[];A=[];patch=[]
def bone(n,p,*o):
 g=G[n]=dict(name=n,uuid=uid(),origin=o,rotation=[0]*3,children=[],isOpen=False)
 if p:G[p]['children'].append(g)
def box(g,m,c,s,r=(0,0,0),name=None):
 f={}
 for face,(w,h) in zip('north south east west up down'.split(),[(s[0],s[1])]*2+[(s[2],s[1])]*2+[(s[0],s[2])]*2):
  f[face]=dict(texture=0)
  patch.append((max(1,round(w)),max(1,round(h)),m,f[face],face))
 e=dict(name=(name or m)+'_'+str(len(E)),type='cube',uuid=uid(),origin=c,rotation=r,faces=f,box_uv=False,autouv=0)
 for k,i in [('from',-1),('to',1)]:e[k]=[round(a+i*b/2,5) for a,b in zip(c,s)]
 E.append(e);G[g]['children'].append(e['uuid'])
bone('root',None,0,0,0)
def clip(n,d,loop='once'):
 global anim,D
 anim={};D=d;A.append(dict(name=n,uuid=uid(),snapping=20,length=d/20,loop=loop,override=False,animators=anim))
def key(g,t,v,ch='rotation'):
 if np.isscalar(v):v=[v,0,0]
 a=anim.setdefault(G[g]['uuid'],dict(name=g,type='bone',keyframes=[]))
 sign={'rotation':[-1,-1,1],'position':[-1,1,1],'scale':[1,1,1]}[ch]
 a['keyframes'].append(dict(channel=ch,time=t/20,uuid=uid(),color=-1,interpolation='linear',data_points=[dict(zip('xyz',[str(round(float(x),4)) for x in np.multiply(v,sign)]))]))
def pos(n,t,x=0,y=0,z=0):key(n,t,[x,y,z],'position')
from math import sin,cos,pi,atan2,acos,hypot,degrees
from pathlib import Path
import os
os.chdir(Path(__file__).resolve().parents[1])
B=box
sides=(-1,1)
bone('body','root',0,16,0)
bone('head','body',0,16,-7)
bone('shell','body',0,16,5)
B('body','black',(0,15,-4),(22,13,19))
B('shell','shell',(0,16,9),(30,18,30))
B('shell','dark',(0,16,9),(26,20,32))
B('head','dark',(0,16,-16),(23,14,17))
B('head','shell',(0,16,-16),(24,12,16))
B('head','copper',(0,23.2,-19),(9,1,11))
B('head','rust',(0,22,-24.8),(9,3,1))
bone('eyes','head',0,17,-24.6)
for s in sides:
 for x,y in [(8,18),(3,16)]:
  B('head','black',(x*s,y,-24.65),(3.8,3.8,.5))
  B('eyes','fire',(x*s,y,-25),(2.8,2.7,.7))
 f='fang'+str(s);bone(f,'head',5*s,12,-24)
 B(f,'bone',(5*s,10,-26),(3,5,3))
 B(f,'bone',(4.6*s,6.6,-26),(1.8,3,2),[0,0,-12*s])
 for z in [0,18]:
  B('shell','leather',(s*15.1,16,z),(1,18.3,3))
  B('shell','leather',(s*13,25.4,z),(5,1.3,3))
 g='rein'+str(s);bone(g,'root',s*3,23.5,-20)
 G[g]['rotation']=[-23,0,0]
 B(g,'leather',(s*3,23.5,-11.69),(.7,.65,16.62))
bone('deck','shell',0,26,8)
B('deck','wood',(0,26.8,8),(28.2,2,26.2))
for z in [-4,7,20]:
 for s in sides:
  B('deck','oak',(13*s,31,z),(2.07,8,2.07))
for s in sides:
 for y in [29,33]:B('deck','wood',(13*s,y,8),(1.6,1.7,24))
 B('deck','oak',(6.5*s,30,20),(11,4,1.5))
 B('deck','wood',(9*s,30,-4),(7,4,1.5))
 banner='flag'+str(s);bone(banner,'deck',15*s,34,8)
 B(banner,'red',(15*s,28,8),(.8,13,9))
B('deck','red',(0,26.4,22),(11,1,7))
B('deck','red',(0,21,25.5),(11,11,1))
B('deck','red',(0,14,25.5),(7,3,1))
# Linked legs, local X points away from the animal
legs=[]
def segment(g,m,a,b,w):
 x,y=a;u,v=b
 B(g,m,((x+u)/2,(y+v)/2,0),(hypot(u-x,v-y)+.5,w,w),[0,0,degrees(atan2(v-y,u-x))])
for s in sides:
 for j,z in enumerate([-13,-6,2,10]):
  n=('L' if s==1 else 'R')+str(j+1)
  yaw=[52,20,-18,-49][j]
  x=s*[10,11,14,14][j]
  bone(n,'body',x,15,z)
  G[n]['rotation'][1]=yaw if s==1 else 180-yaw
  def limb(part,parent,u,v):
   g=n+part;bone(g,parent,x+u,v,z);return g
  def piece(g,m,u,v,l,h,w,r=0):
   B(g,m,(x+u,v,z),(l,h,w),[0,0,r])
  a=limb('_rise',n,0,15);b=limb('_knee',a,12,22);c=limb('_tip',b,21,12)
  piece(a,'dark',6,18.5,15,5,5,30.26)
  piece(a,'shell',12,22,6,6,6)
  piece(b,'dark',16.5,17,14,5,5,-48)
  piece(c,'shell',23.5,6.55,12.2,4,4,-65.38)
  legs.append((n,s,j,yaw))
riders=[]
for s in [0,-1,1]:
 n={0:'driver',1:'left',-1:'right'}[s];x=s*6.6;z=13 if s else -1
 riders.append((n,s,x,z))
 bone(n,'deck',x,29,z)
 def part(g,m,u,y,v,w,h,d,r=(0,0,0)):
  B(g,m,(x+u,y,z+v),(w,h,d),r)
 part(n,'hide',0,31,0,5,5,3.4)
 h=n+'_head';bone(h,n,x,33,z)
 part(h,'olive',0,35.8,0,6,5.4,5.3)
 part(h,'green',0,35,-2.9,1.2,1.4,1.2)
 if s:
  part(h,'hair',0,38.5,.2,6.4,1.3,5.8)
  part(h,'hair',0,36,2.6,6.3,4.6,1.2)
  braid=n+'_braid';bone(braid,h,x,37,z+3)
  part(braid,'hair',0,34.5,3.8,1.6,5.6,1.6)
 else:part(h,'red',0,38,0,6.15,.85,5.5)
 for q in sides:
  part(h,'olive',q*4.25,36,0,3.3,1.6,1,(0,0,17*q))
  part('deck','wood',q*1.4,28.9,-1.7,2,2,4)
  part('deck','hide',q*1.4,28.1,-4,2,2.5,2)
  a=n+str(q);bone(a,n,x+q*3,32.5,z)
  part(a,'olive',q*3,31.25,-1.85,1.9,2,4.6,(-34,0,0))
  part(a,'green',q*3,30,-3.7,2,2,2)
  if s==q:
   g=n+'_dart';bone(g,a,x+3*q,30,z-3.7)
   part(g,'oak',q*3,33,-3.7,.65,17,.65)
   part(g,'steel',q*3,42,-3.7,1.5,2,1.5)
   G[g]['rotation']=[-20,0,-q*12]
# Effect geometry rests inside the animal at 1/100 scale
def fx(g):
 bone(g,'root',0,16,0)
def pixel(g,m,x,y,z,w,h,d,r=0):
 B(g,m,(x*.01,16+y*.01,z*.01),(w*.01,h*.01,d*.01),[0,0,r])
def show(g,t,x=0,y=16,z=0,size=0):
 pos(g,t,x,y-16,z);key(g,t,[max(.001,100*size)]*3,'scale')
fx('webshot')
for i in range(6):
 r=i*pi/3
 pixel('webshot','silk',4*cos(r),4*sin(r),0,8,.6,.6,i*60)
 for radius in [6]:
  a=r+pi/6
  pixel('webshot','silk',radius*cos(a),radius*sin(a),.2,radius*1.06,.55,.55,120+i*60)
for s in sides:
 g='rocket'+str(s);fx(g)
 pixel(g,'oak',0,-2,0,.4,6,.4)
 pixel(g,'red',0,1.5,0,2,4,2)
 pixel(g,'red',0,4,0,3,1,3)
 pixel(g,'red',0,5,0,1.6,1,1.6)
 pixel(g,'gold',0,-5,0,.8,2,.8)
 for j in range(10):
  g='spark'+str(s)+'_'+str(j);fx(g)
  pixel(g,'light' if j%5==0 else ('gold' if s==1 else 'aqua'),0,0,0,1.6,1.6,1.6)
def stance(t,h=0,front=(0,0),roll=0,gait=0,dead=0):
 pos('body',t,0,h,0)
 for n,s,j,yaw in legs:
  phase=2*pi*t/D+pi*((j+(s==1))%2)
  stride=gait*2/pi*math.asin(cos(phase))
  lift=max(0,sin(phase))*gait*.7
  a=math.radians(yaw)
  u=26*cos(a);v=26*sin(a)+stride
  ang=degrees(atan2(v,u))-yaw
  if j==0 and A[-1]['name']=='dance':ang-=front[int(s==1)]*.25
  key(n,t,[0,s*ang,0])
  # solve from hip to ankle, keep distal segment vertical relative to ground
  X=hypot(u,v)-5;Y=-3-h+lift
  p=math.sqrt(193);q=math.sqrt(181)
  beta=-acos(np.clip((X*X+Y*Y-p*p-q*q)/(2*p*q),-1,1))
  alpha=atan2(Y,X)-atan2(q*sin(beta),p+q*cos(beta))
  rise=degrees(alpha)-degrees(atan2(7,12))
  bend=degrees(beta)+degrees(atan2(10,9))+degrees(atan2(7,12))
  end=-rise-bend
  if dead:
   rise,bend,end=[a*(1-dead)+b*dead for a,b in zip([rise,bend,end],[-20,24,64])]
  if j==0:
   extra=front[int(s==1)]
   if A[-1]['name']=='dance':rise+=extra*.45;bend+=extra*1.12;end+=extra*.16
   else:rise+=extra;bend+=extra*.28;end-=extra*.65
  for k,r in zip(['_rise','_knee','_tip'],[rise,bend,end]):key(n+k,t,[0,0,r])
def world(point,chain,t):
 point=np.array(point,dtype=float)
 for group in chain:
  o=np.array(G[group]['origin'])
  frames=anim.get(G[group]['uuid'],{}).get('keyframes',[])
  for channel,sign in [('rotation',[-1,-1,1]),('position',[-1,1,1])]:
   keys=[k for k in frames if k['channel']==channel]
   if not keys:continue
   v=np.array([np.interp(t,[20*k['time'] for k in keys],[float(k['data_points'][0][ax]) for k in keys]) for ax in 'xyz'])*sign
   if channel=='rotation':point=o+Rotation.from_euler('xyz',v,degrees=True).apply(point-o)
   else:point+=v
 return point
def grip(n,q,x,z,t):
 return world([x+3*q,30,z-3.7],[n+str(q),n,'shell','body'],t)
def pose(n,s,t,pitch=0,turn=0,roll=0,nod=0,look=0,outer=0,inner=0,spread=0):
 key(n,t,[pitch,turn,roll])
 key(n+'_head',t,[nod,look,-roll*.45])
 for q in sides:
  angle=outer if q==s else inner
  key(n+str(q),t,[angle,0,-q*spread if angle>65 else q*spread*.3])
 if s:key(n+'_braid',t,-pitch*.48-abs(roll)*.3)

def act(t,h=0,pitch=0,roll=0,lean=0,front=(0,0),arms=0,dead=0):
 stance(t,h,front,roll,dead=dead)
 key('head',t,[pitch,0,roll]);key('shell',t,[pitch*.3,0,roll*.66])
 for n,s,x,z in riders:
  if s:key('flag'+str(s),t,[0,0,s*abs(roll)])
  if A[-1]['name']=='dance':continue
  p=lean*(1 if not s else .75+.1*s)
  pose(n,s,t,p,roll*s*.6,-roll*.7,(-23*dead if dead else -p*.45),roll*.4,-p*.8,-p*.65)
clip('idle',48,'loop')
for t in range(0,49,4):
 r=t*pi/24
 stance(t,.38*(1-cos(r)),(4*max(0,sin(r))**6,3*max(0,-sin(r))**6))
 key('shell',t,2*sin(r));key('head',t,[2*cos(r),6*sin(r),0])
 for n,s,x,z in riders:pose(n,s,t,2*sin(r+s),nod=4*sin(r+s),look=19*sin(r+2*s),outer=4*cos(r+s))
for name,d,speed in [('walk',16,4),('run',10,7)]:
 clip(name,d,'loop')
 for t in range(d+1):
  r=2*pi*t/d;h=-.5*speed/4*cos(2*r)
  stance(t,h,gait=speed)
  key('shell',t,[2*sin(2*r),0,3*sin(r)]);key('head',t,[2*cos(2*r),3*sin(r),0])
  for n,s,x,z in riders:
   bounce=sin(2*r-.5*s)
   pose(n,s,t,-(speed-4)*3+4*bounce,0,-2.5*sin(r),-3*sin(2*r-.6-.5*s),2*sin(r),-4*bounce,3*bounce)
   if s:
    key('flag'+str(s),t,[0,0,s*(10+8*sin(2*r))])
clip('web',24)
for t,h,p,l,f in [(0,0,0,0,0),(6,-1,-5,12,0),(12,2,26,20,45),(14,0,-8,-24,18),(18,-1,-4,-10,0),(24,0,0,0,0)]:
 act(t,h,p,0,l,(f,f))
 for s in sides:key('fang'+str(s),t,[0,0,s*f*.5])
for t,z,r in [(0,-27,0),(13.9,-27,0),(14,-27,.33),(18,-43,1),(23,-63,1.4),(24,-67,0)]:show('webshot',t,0,12,z,r)
clip('throw',24)
for n,s,x,z in riders:
 if not s:
  for t,r in [(0,0),(4,-8),(7,-23),(11,-12),(15,-23),(19,-9),(24,0)]:pose(n,s,t,r,nod=-r*.48,inner=-r*.65)
  continue
 off=0 if s==1 else 8
 for t,tilt,twist,arm,wrist in [(0,0,0,0,0),(2,5,7,48,-68),(5,13,16,136,-175),(6,9,10,128,-178),(8,-12,0,74,-132),(10,-19,-6,32,-100),(13,-7,0,6,-25),(16,0,0,0,0)]:
  pose(n,s,t+off,tilt,s*twist,-s*abs(tilt)*.24,-tilt*.6,-s*twist,arm,-tilt*.4,abs(twist)*.65)
  key(n+'_dart',t+off,[wrist,0,s*12*min(t/8,(16-t)/8)])
 g=n+'_dart'
 for t,r in [(0,1),(7.98,1),(8,.001),(13,.001),(16,1)]:key(g,t+off,[r]*3,'scale')
 m=n+'_flight';fx(m)
 pixel(m,'oak',0,0,0,.7,.7,17)
 pixel(m,'steel',0,0,-9,1.5,1.5,2)
 X,Y,Z=grip(n,s,x,z,off+8)
 for t,r in [(0,0),(7.98,0),(8,1),(10,1),(13,1),(15.8,1),(16,0)]:
  dt=max(0,t-8)
  show(m,t+off,X,Y+2*sin(dt*pi/8),Z-3-8*dt,r)
clip('hurt',8)
for t,h,r,l in [(0,0,0,0),(2,1,13,16),(4,-1,6,-22),(6,0,-5,-9),(8,0,0,0)]:act(t,h,0,r,l)
clip('death',32,'hold')
for t,h,p,l,d in [(0,0,0,0,0),(4,1,12,12,0),(10,-2,-4,-15,.15),(16,-4,1,-29,.5),(22,-5,5,-45,.9),(24,-5.3,6,-50,1),(28,-5.3,6,-65,1),(32,-5.3,6,-61,1)]:
 act(t,h,p,0,l,dead=d)
for t,r in [(0,1),(21,1),(24,.001)]:key('eyes',t,[r]*3,'scale')
clip('dance',80)
for t,r,h in [(0,0,0),(5,0,.7),(8,0,-1),(12,0,.7),(15,0,-1),(20,1,2),(25,0,0),(30,-1,2),(35,0,0),(40,1,2),(45,0,0),(50,-1,2),(55,0,0),(59,0,1),(64,0,-2),(72,0,-2),(77,0,.6),(80,0,0)]:
 bow=64<=t<=72
 act(t,h,-5 if bow else 6*abs(r),r*15,-148 if bow else -r*10,(max(0,-r)*52+abs(r)*9,max(0,r)*52+abs(r)*9),117 if 15<=t<=72 else 0)
 for n,s,x,z in riders:
  if s:
   launch=40 if s==1 else 46
   beats=[0,5,12,15,20,25,30,35,launch-2,launch,launch+4,55,59,64,72,77,80]
   arm=np.interp(t,beats,[0,20,48,74,107,82,110,85,110,125,55,46,99,123,108,32,0])
   lean=np.interp(t,[0,15,launch-5,launch,launch+5,59,72,80],[0,-5,2,12,-10,8,5,0])
   cheer=np.interp(t,[0,15,25,35,50,59,64,72,80],[0,12,42,18,22,92,128,105,0])
   pose(n,s,t,lean,6*r,-r*8, -lean*.4+(14 if 55<=t<=72 else 0),s*r*9,arm,cheer,abs(arm)*.19)
  else:
   tilt=np.interp(t,[0,5,8,12,15,20,55,59,64,72,77,80],[0,6,-9,5,-11,0,0,12,-83,-78,9,0])
   pose(n,s,t,tilt,4*r,-r*8,-26 if bow else -tilt*.4,8*r,inner=-tilt*.8)
for n,s,x,z in riders:
 if not s:continue
 for t,r in [(0,1),(1,.001),(77,.001),(80,1)]:key(n+'_dart',t,[r]*3,'scale')
 launch=40 if s==1 else 46
 g='rocket'+str(s)
 for t in range(launch+1):
  hand=grip(n,s,x,z,t)
  show(g,t,*hand,min(1,t/3));key(g,t,[0,0,-s*27])
 for t,y,dist,r in [(launch+15,70,30,1),(launch+16,72,31,0)]:
  show(g,t,dist*s,y,11,r);key(g,t,[0,0,-s*27])
 for j in range(10):
  g='spark'+str(s)+'_'+str(j);a=j*pi/5
  for t,d,r in [(0,0,0),(15,0,0),(16,1,1.5),(19,10,1.2),(25,17,.95),(32,21,0)]:
   k=d*(1 if j%2 else .65)
   show(g,launch+t,31*s+k*cos(a),72+k*sin(a)-max(0,t-19)**2*.048,11+sin(3*a)*k*.45,r)

for clipdata in A:
 anim=clipdata['animators']
 for q in sides:
  name='rein'+str(q)
  for t in range(round(20*clipdata['length'])+1):
   start=world([3*q,23.5,-20],['head','body'],t)
   end=grip('driver',q,0,-1,t)
   dx,dy,dz=end-start
   pos(name,t,*(start-G[name]['origin']))
   key(name,t,[23-degrees(atan2(dy,hypot(dx,dz))),degrees(atan2(dx,dz)),0])
   key(name,t,[1,1,np.linalg.norm(end-start)/16.62],'scale')
# Remove redundant samples, keeping changes within a fraction of a pixel.
def simplify(keys,tolerance):
 if len(keys)<=2:return keys
 t=np.array([k['time'] for k in keys])
 v=np.array([[float(k['data_points'][0][axis]) for axis in 'xyz'] for k in keys])
 err=np.abs(v-v[0]-(v[-1]-v[0])*((t-t[0])/(t[-1]-t[0]))[:,None]).max(axis=1)
 i=err.argmax()
 if err[i]<=tolerance:return [keys[0],keys[-1]]
 return simplify(keys[:i+1],tolerance)[:-1]+simplify(keys[i:],tolerance)
for a in A:
 for track in a['animators'].values():
  out=[]
  for ch,eps in [('position',.025),('rotation',.12),('scale',.001)]:
   keys=[k for k in track['keyframes'] if k['channel']==ch]
   if not keys:continue
   if all(k['data_points']==keys[0]['data_points'] for k in keys):out.extend(keys[:1])
   else:out.extend(simplify(keys,eps))
  track['keyframes']=sorted(out,key=lambda k:k['time'])
palette=dict(black='161220',dark='302b40',shell='433c55',copper='bb6941',rust='8e472d',steel='938989',bone='ffe1b0',leather='925136',wood='583325',oak='86553c',red='bb3033',gold='ffbe39',olive='939737',green='b6bb50',hair='361f29',hide='643331',fire='fe2b21',light='fff599',silk='e4faff',aqua='37ffef')
atlas=Image.new('RGB',(256,256),'#191525')
cache={};x=y=row=0
for w,h,m,f,face in sorted(patch,key=lambda p:-p[1]):
 k=(m,w,h)
 if k not in cache:
  if x+w>256:x=0;y+=row;row=0
  assert y+h<=256,(y,h)
  cache[k]=[x,y,x+w,y+h]
  color=np.array(list(bytes.fromhex(palette[m])))
  for i in range(w):
   for j in range(h):
    value=random.choice([0,0,0,7,-6,-12,11])
    if w>=4 and h>=4:
     if j==0:value+=19
     if j==h-1 or i==0:value-=15
     if m in ['wood','oak'] and j%4==3:value-=17
     if m in ['dark','shell'] and (i//3+j//3)%3==0:value+=5
    atlas.putpixel((x+i,y+j),tuple(np.clip(color+value,0,255)))
  x+=w;row=max(row,h)
 f['uv']=cache[k][2:]+cache[k][:2] if face in ('up','down') else cache[k]
from PIL import ImageDraw
# Shared pixel art overlays for details formerly built from cubes.
tiles={}
def tile(name,base,rects):
 if name in tiles:return tiles[name]
 i=len(tiles);x=16*(i%16);y=64+16*(i//16)
 im=Image.new('RGB',(16,16),'#'+palette[base]);draw=ImageDraw.Draw(im)
 for color,area in rects:draw.rectangle(area,fill='#'+palette[color])
 for a in range(16):
  for b in range(16):
   v=random.choice([-5,0,0,5])
   im.putpixel((a,b),tuple(min(255,max(0,c+v)) for c in im.getpixel((a,b))))
 atlas.paste(im,(x,y));tiles[name]=[x,y,x+16,y+16];return tiles[name]
face=tile('face','olive',[('green',(2,9,13,12)),('olive',(5,9,10,12)),('black',(2,6,4,8)),('black',(11,6,13,8)),('hair',(1,4,4,5)),('hair',(4,5,6,6)),('hair',(11,4,14,5)),('hair',(9,5,11,6)),('black',(3,12,12,13)),('bone',(3,10,4,12)),('bone',(11,10,12,12))])
eye=tile('eye','fire',[('red',(0,13,15,15)),('light',(2,2,6,6))])
belt=tile('belt','hide',[('leather',(0,10,15,13)),('gold',(6,10,9,13)),('wood',(7,11,8,12))])
knee=tile('knee','dark',[('rust',(2,1,13,14)),('copper',(3,2,12,13)),('steel',(4,6,5,9)),('steel',(10,6,11,9))])
cap=tile('cap','shell',[('rust',(0,0,15,3))])
post=tile('post','oak',[('steel',(0,0,15,2)),('steel',(5,5,10,6)),('steel',(5,12,10,13))])
flag=tile('flag','red',[('gold',(3,6,5,9)),('gold',(5,4,10,7)),('gold',(10,6,12,9)),('rust',(0,14,15,15))])
rocket=tile('rocket','red',[('bone',(0,3,15,5)),('bone',(0,10,15,12))])
arm=tile('arm','olive',[('steel',(0,0,5,15)),('leather',(11,0,13,15))])
braid=tile('braid','hair',[('red',(0,10,15,12))])
for name,group in G.items():
 for e in E:
  if e['uuid'] not in group['children']:continue
  mat=e['name'].split('_')[0]
  for side,info in e['faces'].items():
   uv=None
   if name.endswith('_head') and mat=='olive' and side=='north' and e['to'][0]-e['from'][0]>5:uv=face
   if name=='eyes' and side=='north':uv=eye
   if name in ['driver','left','right'] and mat=='hide' and side=='north':uv=belt
   if name.endswith('_rise') and mat=='shell':uv=knee if side=='up' else cap
   if name.endswith('_knee') and side=='up':uv=knee
   if name=='deck' and mat=='oak' and e['to'][1]>34:uv=post
   if name.startswith('flag'):uv=flag
   if name.startswith('rocket') and mat=='red' and e['to'][1]-e['from'][1]>.03:uv=rocket
   if name.endswith('_braid'):uv=braid
   if mat=='olive' and not name.endswith('_head') and side in ('east','west'):uv=arm
   if uv:info['uv']=uv
atlas.save('silkstep_lite.png')
tex=dict(name='silkstep_lite.png',id='0',uuid=uid(),width=256,height=256,uv_width=256,uv_height=256,internal=True,visible=True,source='data:image/png;base64,'+base64.b64encode(Path('silkstep_lite.png').read_bytes()).decode())
model=dict(meta=dict(format_version='4.10',model_format='free',box_uv=False),name='Silkstep_Lite',model_identifier='zkfantasy:silkstep_lite',resolution=dict(width=256,height=256),elements=E,outliner=[G['root']],animations=A,textures=[tex])
Path('Silkstep_Lite.bbmodel').write_text(json.dumps(model,separators=(',',':'),default=float))
print(len(E),len(G),len(A),y+row)


