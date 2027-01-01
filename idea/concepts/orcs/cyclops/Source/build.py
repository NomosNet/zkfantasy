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
bone('pelvis','root',0,19,0)
bone('chest','pelvis',0,21,0)
bone('head','chest',0,38,-6)
box('pelvis','deep',(0,18,0),(17,6,11))
for y,w,d,h,m in [(19,19,13,4,'hide'),(19,19.3,13.3,2.7,'belt'),(19,6,14,4.7,'bronze')]:
 box('pelvis',m,(0,y,0 if m!='bronze' else -6.9),(w,h,d if m!='bronze' else 1.4))
box('pelvis','hide',(0,19,-7.7),(3.8,2.5,.4))
box('pelvis','bronze',(-1.3,19,-8),(2,.6,.4))
for sign,n in [(-1,'front'),(1,'back')]:
 g='cloth_'+n;bone(g,'pelvis',0,17,6*sign)
 for i,h in enumerate([4,7,9,6,5]):
  box(g,'red' if i%2==0 else 'rust',((i-2)*2.5,17-h/2,sign*(6.2+h*.065)),(2.55,h,.85),(-sign*7,0,0))
for y,w,h,d,m in [(25,16,10,11,'deep'),(30,20,10,13,'skin'),(35,23,11,15,'skin'),(39,17,6,12,'skin')]:
 box('chest',m,(0,y,0),(w,h,d))
for i in [-1,1]:
 box('chest','sea',(5.6*i,34,-6.9),(10.9,7,2.8),(0,0,i*5))
for z in [-1,1]:
 for j in range(3):
  box('chest','belt',(-4.3+6*j,24+6*j,z*[6.4,8.35,8.8][j]),(4.4,9,1.3),(0,0,-45))
  if j:box('chest','bronze',(-4.3+6*j,24+6*j,z*(9.25+.45*(j-1))),(1.6,1.6,.65),(0,0,-45))
box('chest','bronze',(-3,25.3,-7.3),(1.6,1.6,.65),(0,0,-45))
box('chest','belt',(9.7,40.5,0),(4,1.2,17))
box('head','skin',(0,42,-10),(11.8,12,10))
box('head','shadow',(0,42.9,-15.1),(9.4,6,.6))
for m,w,h,z in [('amber',8,4.8,-15.5),('light',6.3,4,-15.7)]:
 box('head',m,(0,43,z),(w,h,.45))
bone('pupil','head',0,43,-16)
box('pupil','black',(0,43.6,-16),(2.6,3.3,.28))
box('pupil','lightspot',(.8,44.5,-16.2),(.85,.85,.25))
bone('eyelid','head',0,45,-16.45)
box('eyelid','deep',(0,44.952,-16.45),(9.6,.1,.3))
box('eyelid','shadow',(0,44.906,-16.52),(9.6,.01,.32))
bone('brow','head',0,46,-15)
box('brow','deep',(0,46.25,-15.8),(12.3,3.2,2.8))
box('brow','shadow',(0,44.9,-16.5),(11.9,.52,1.7))
box('head','black',(0,38.2,-15.2),(8.2,1.75,.65))
bone('jaw','head',0,37,-10)
box('jaw','tongue',(0,37.7,-15.55),(5,.7,.5))
box('jaw','sea',(0,36.5,-13),(11.8,1.9,6.6))
for s,t in [(1,'R'),(-1,'L')]:
 box('jaw','ivory',(s*4,38.35,-16),(1.55,2.35,1.4),(0,0,-s*5))
 leg='thigh_'+t;shin='shin_'+t;foot='foot_'+t
 x=6*s
 bone(leg,'pelvis',x,18,0);bone(shin,leg,x,10,0);bone(foot,shin,x,3,0)
 box(leg,'skin',(x,13.8,0),(8.5,9.3,10))
 box(shin,'deep',(x,7.25,.4),(8.1,7.7,8.7))
 box(shin,'skin',(x,9.4,-3.6),(7,4.8,3))
 box(foot,'skin',(x,1.8,-1.7),(9,3.6,12))
 for j in [-1,0,1]:
  box(foot,'ivory',(x+j*2.9,1.2,-7.8),(2.35,2.4,1.6))
 x=15*s;sh='shoulder_'+t;arm='upper_arm_'+t;el='forearm_'+t;f='fist_'+t
 bone(sh,'chest',x,37,0);bone(arm,sh,x,37,0);bone(el,arm,x,26,0);bone(f,el,x,15,0)
 box(arm,'skin',(x,36,0),(9.6,9,11),(0,0,-10*s))
 box(arm,'skin',(x,30.5,0),(8,11,8.6))
 box(el,'sea',(x,21.5,0),(9.4,11.3,10))
 for y in (16.5,19):
  box(el,'hide',(x,y,0),(10,2.55,10.6))
  box(el,'belt',(x,y,0),(10.3,1.82,10.9))
 box(f,'skin',(x,12.6,0),(9,6,9))
 bone('fingers_'+t,f,x,12,-3)
 for j in [-1,0,1]:box('fingers_'+t,'deep' if j==0 else 'skin',(x+j*2.85,10,-2.3),(2.75,4.7,5))
 bone('thumb_'+t,f,x-s*3,14,-3)
 box('thumb_'+t,'sea',(x-s*3.7,12.5,-4),(3.1,4,3.4),(0,0,15*s))
g='pauldron_R';bone(g,'shoulder_R',15,37,0)
for x,y,w,h,d,a in [(17,34,11,4,13,-15),(16,38,13,6,15,-16),(15,41,11,5,13,-16),(14,43,8,3,10,-10)]:
 box(g,'rock',(x,y,0),(w,h,d),(0,0,a))
for x,y,z,w,h,d in [(14,44.4,-1,6,1.7,9),(16,43,-5.7,4,3,1.5),(17.4,41,-7,1.6,3,1.6),(12,39,-7.7,4,1.7,1.3),(11,37,-8,1.4,3,1),(20,38,2,4,2,10),(16,41,6.6,6,2,1.5)]:
 box(g,'moss',(x,y,z),(w,h,d),(0,0,-12))
for x,y,z,w,h,d in [(18,40,-7.7,4.2,1.8,1.2),(19,38.2,-7.9,1.7,2.4,1),(14,43,-5.7,5,1.6,1.7),(19,42,1,3,2,8),(20,38,7,3,2,1.9)]:
 box(g,'moss',(x,y,z),(w,h,d),(0,0,-13))
bone('boulder','pelvis',0,19,0)
for m,x,y,z,w,h,d,r in [('rock',0,0,0,23,14,18,0),('rock',0,0,0,17,20,16,0),('rock',0,.1,0,18,15,22,12),('moss',3,9.7,2,8,1,7,0),('moss',6,7,-8,5,3,2,8)]:
 box('boulder',m,(x/10,19+y/10,z/10),(w/10,h/10,d/10),(0,0,r))
 for i in range(-6,0):
  a,b,*rest=patch[i];patch[i]=(round([w,w,d,d,w,w][i]),round([h,h,h,h,d,d][i]),*rest)

G["eyelid"]["origin"]=(0,45,-16.45)
def paint():
 palette=dict(skin='407477',deep='31585e',sea='508486',red='a13e25',rust='813222',hide='361f1b',belt='643b29',bronze='cf8b40',moss='99ad32',rock='585362',ivory='ebd4a2',black='1d1318',tongue='832f27',shadow='162f34',amber='ff9314',light='ffda39',lightspot='fffddd')
 im=Image.new('RGBA',(256,256));x=y=row=0
 for w,h,m,f,side in sorted(patch,key=lambda p:-p[1]):
  if x+w>256:x=0;y+=row;row=0
  assert y+h<=256
  f['uv']=[x,y,x+w,y+h] if side not in ('up','down') else [x+w,y+h,x,y]
  base=bytes.fromhex(palette[m]);noise={}
  for v in range(h):
   for u in range(w):
    a=noise.setdefault((u//2,v//2),random.choice([-12,-6,-2,0,4,9,13]))+random.randrange(-5,6)
    if m in ('rock','moss'):a*=1.7
    a+= (13 if v==0 else -14 if v==h-1 else 0)+(5 if u==0 else -6 if u==w-1 else 0)
    if m in ('rock','skin','deep','sea') and v>h*.7:a-=7
    if m in ('light','black','lightspot'):a=0
    im.putpixel((x+u,y+v),tuple(max(0,min(255,round(k+a))) for k in base)+(255,))
  x+=w;row=max(row,h)
 print('atlas rows',y+row);im.save('moss_thunder.png')
paint()
def clip(n,d,loop='once'):
 global anim,D
 anim={};D=d;A.append(dict(name=n,uuid=uid(),snapping=20,length=d/20,loop=loop,override=False,animators=anim))
def key(g,t,v,ch='rotation'):
 if np.isscalar(v):v=[v,0,0]
 a=anim.setdefault(G[g]['uuid'],dict(name=g,type='bone',keyframes=[]))
 sign={'rotation':[-1,-1,1],'position':[-1,1,1],'scale':[1,1,1]}[ch]
 a['keyframes'].append(dict(channel=ch,time=t/20,uuid=uid(),color=-1,interpolation='linear',data_points=[dict(zip('xyz',[str(round(float(x),4)) for x in np.multiply(v,sign)]))]))
def pos(n,t,x=0,y=0,z=0):key(n,t,[x,y,z],'position')
def lid(t,b):key('eyelid',t,[1,1+50*b,1],'scale')
def face(t,b=0,j=0):
 lid(t,b);key('jaw',t,-j);pos('brow',t,0,-b*.3,0)
def sides():return [(1,'R'),(-1,'L')]
def body(t,h=0,c=0,head=0,a=0,e=0,out=0,k=0,bend=0,turn=0,lean=0,z=0,cloth=0):
 pos('pelvis',t,0,h,z);key('chest',t,[c,turn,lean]);key('head',t,head)
 key('cloth_front',t,cloth);key('cloth_back',t,-cloth*.97)
 key('pauldron_R',t,[0,0,max(0,a-65)*.13])
 for s,l in sides():
  key('upper_arm_'+l,t,[a,0,s*out]);key('forearm_'+l,t,e)
  key('thigh_'+l,t,k);key('shin_'+l,t,-bend);key('foot_'+l,t,bend-k)
def grip(t,v):
 for s,l in sides():
  key('fingers_'+l,t,45*v);key('thumb_'+l,t,[0,s*26*v,0])
clip('idle',64,'loop')
for t,b in [(0,0),(12,.35),(28,1),(36,.9),(50,.3),(64,0)]:
 pos('chest',t,0,b*.75);key('head',t,[b*3,-b*4,0]);key('jaw',t,-4*b)
 for s,l in sides():key('upper_arm_'+l,t,[0,0,s*b*4]);key('forearm_'+l,t,b*5)
for t,b in [(0,0),(40,0),(42,1),(44,0),(64,0)]:lid(t,b)
for t,x in [(0,0),(15,0),(18,1.3),(29,1.3),(33,-1),(46,-1),(50,0),(64,0)]:pos('pupil',t,x)
clip('alert',16)
for t,v in [(0,0),(3,-.25),(8,.7),(12,1),(16,0)]:
 body(t,0,6*v,[10*v,8*v,0],-18*v,26*v,19*v);face(t,0,29*abs(v));pos('pupil',t,1 if t==3 else 0)
for n,d,L in [('walk',24,9.6),('chase',16,12.8)]:
 clip(n,d,'loop');fast=n=='chase'
 for t in range(d+1):
  p=t/d;w=2*math.pi*p;bob=(1-math.cos(2*w))*.5
  h=(11.5 if fast else 12.5)+bob*(2 if fast else 1.8)
  pos('pelvis',t,.7*math.sin(w),h-15);key('chest',t,[-18 if fast else -7,10*math.cos(w),3*math.sin(w)]);key('head',t,[12 if fast else 5,-8*math.cos(w),-2*math.sin(w)])
  key('cloth_front',t,28+12*(1-bob))
  for s,l in sides():
   u=(p+(0 if s==1 else .5))%1;v=(u-.5)*2
   z=L*(4*u-1) if u<.5 else L*math.cos(math.pi*v)
   lift=0 if u<.5 else (6 if fast else 4)*math.sin(math.pi*v)
   # clamp reach at heel contact
   dz=math.copysign(min(abs(z),math.sqrt(max(0,225-(h-lift)**2))),z)
   r=math.hypot(h-lift,dz);q=math.acos(min(1,(r*r-113)/112))
   thigh=math.atan2(-dz,h-lift)+math.atan2(7*math.sin(q),8+7*math.cos(q))
   key('thigh_'+l,t,math.degrees(thigh));key('shin_'+l,t,-math.degrees(q));key('foot_'+l,t,math.degrees(q-thigh))
   key('upper_arm_'+l,t,[-s*(41 if fast else 27)*math.cos(w)-10,0,s*8]);key('forearm_'+l,t,(32 if fast else 16)-s*10*math.cos(w-.4))
clip('swipe',18)
for t,y,x,z,e in [(0,0,0,0,0),(4,22,25,-36,25),(6,34,56,-48,32),(8,-5,83,-12,16),(9,-25,88,18,8),(11,-39,78,35,15),(14,-18,41,12,23),(18,0,0,0,0)]:
 key('chest',t,[-abs(y)*.23,y,0]);key('head',t,[0,-y*.6,0]);key('upper_arm_L',t,[x,-z,0]);key('forearm_L',t,e);key('upper_arm_R',t,[-x*.3,0,x*.18])
clip('slam',36)
for t,h,c,a,e,o,k in [(0,0,0,0,0,0,0),(4,-2,-12,32,28,21,30),(10,0,15,149,25,3,0),(14,0,15,151,23,3,0),(17,-2,-14,105,14,0,30),(19,-5,-44,40,30,-11,53),(22,-5,-44,40,30,-11,53),(25,-5,-41,39,30,-10,53),(30,-3,-26,19,15,3,37),(36,0,0,0,0,0,0)]:
 body(t,h,c,-c*.6,a,e,o,k,k*2,cloth=k*.8);face(t,0,max(0,a*.15))
clip('hurt',8)
for t,v in [(0,0),(2,1),(4,.6),(8,0)]:
 key('chest',t,[11*v,-9*v,5*v]);key('head',t,[14*v,10*v,6*v]);face(t,.8*v,12*v)
clip('stun',40)
for t,v in [(0,0),(6,1),(12,1),(23,1),(30,1),(35,.5),(40,0)]:
 key("chest",t,[-9*v,0,v*7*math.sin(t/4)]);key("upper_arm_L",t,[70*v,-20*v,0]);key("forearm_L",t,[70*v,-55*v,0]);face(t,v,12*v)

clip('siege_throw',60)
for t,h,c,a,e,k in [(0,0,0,0,0,0),(6,-3,-18,24,16,37),(12,-5,-33,57,27,53),(16,-5,-33,57,27,53),(21,-4,-20,53,49,43),(26,-1,-5,74,55,21),(29,0,4,109,47,0),(32,0,12,145,30,0),(40,0,15,151,28,0),(43,0,5,142,24,0),(45,-1,-8,131,12,21),(46,-1,-14,123,8,21),(50,-2,-23,91,5,30),(55,-1,-11,32,12,21),(60,0,0,0,0,0)]:
 body(t,h,c,-c*.55,a,e,0,k,k*2,cloth=k*.9);grip(t,min(1,t/10,(60-t)/7));face(t,0,20 if 32<=t<=46 else 0)
 def yz(deg):return np.array([math.cos(math.radians(deg)),math.sin(math.radians(deg))])
 y,z=2+16*yz(c)-11*yz(c+a)-16*yz(c+a+e)
 if t==12:floor_z=z
 if t>=12:pos('boulder',t,0,max(10-19-h,y) if t<=46 else 0,z if t<=46 else 0)
for name in ['thigh_L','shin_L','foot_L']:
 for k in anim[G[name]['uuid']]['keyframes']:
  t=round(k['time']*20)
  if t in [43,45,46,50,55]:
   step={43:(32,55),45:(24,22),46:(21,20),50:(30,37),55:(28,50)}[t]
   k['data_points'][0]['x']=str(-{'thigh_L':step[0],'shin_L':-step[1],'foot_L':step[1]-step[0]}[name])
for t in (0,6):pos('boulder',t,0,-9 if t==0 else -6,floor_z)
for t,sc in [(0,10),(46,0),(60,0)]:key('boulder',t,[sc]*3,'scale')
for k in anim[G['boulder']['uuid']]['keyframes']:
 if k['channel']=='scale' and k['time']<2.3:k['interpolation']='step'
for a in anim.values():a['keyframes'].sort(key=lambda k:k['time'])
def sitting(t,v,b=0,yawn=0,wake=0):
 body(t,-13*v,(-14+3*b)*v,(-12+4*b+33*wake)*v,25*v,26*v,7*v,109*v+17*math.sin(math.pi*v),47*v+72*math.sin(math.pi*v),cloth=80*v)
 face(t,v*(1-wake),yawn*32+v*(4+b*3+12*wake))
 for s,l in sides():
  key('fist_'+l,t,-14*v)
  for n,x in [('upper_arm_',32*v-96*wake-88*yawn if s==1 else 32*v-96*wake+32*yawn),('forearm_',67*v-10*wake+(-6 if s==1 else 34)*yawn)]:
   k=anim[G[n+l]['uuid']]['keyframes'][-1];k['data_points'][0]['x']=str(-x)
clip('sleep_in',36,'hold')
for t,v,b,y,w in [(0,0,0,0,0),(8,.24,0,0,.7),(12,.6,0,0,.6),(18,1,0,.45,.32),(23,1,.4,1,.18),(28,1,.2,.6,.1),(33,1,0,.1,0),(36,1,0,0,0)]:sitting(t,v,b,y,w)
clip('sleep_loop',80,'loop')
for t,b in [(0,0),(10,.12),(26,.87),(34,1),(39,.94),(42,.77),(45,.86),(64,.22),(74,.03),(80,0)]:sitting(t,1,b)
clip('wake_up',24)
for t,v,w in [(0,1,0),(2,1,.7),(5,1,1),(8,1,.78),(12,.74,.5),(18,.34,.3),(22,.05,.06),(24,0,0)]:sitting(t,v,0,0,w)
clip('death',44,'hold')
for t,h,c,a,e,k,b,v in [(0,0,0,0,0,0,0,0),(6,-1,22,-24,8,21,42,.1),(10,-4,5,-12,12,28,83,.25),(14,-5,-15,35,27,0,90,.5),(18,-5,-30,41,25,0,90,.7),(22,-5,-35,47,27,0,90,1),(26,-6,-57,97,17,-32,58,1),(30,-10,-69,134,4,-90,0,1),(32,-9,-67,132,4,-87,3,1),(35,-10,-69,134,4,-90,0,1),(44,-10,-69,134,4,-90,0,1)]:
 body(t,h,c,[max(0,-c-40)*.73,v*33,0],a,e,v*12,k,b,z=min(0,c+35)*.27,cloth=max(0,-k)*.9);face(t,v,16*(1-v))
tex=dict(name='moss_thunder.png',id='0',uuid=uid(),width=256,height=256,uv_width=256,uv_height=256,internal=True,visible=True,source='data:image/png;base64,'+base64.b64encode(Path('moss_thunder.png').read_bytes()).decode())
m=dict(meta=dict(format_version='4.10',model_format='free',box_uv=False),name='Moss Thunder',model_identifier='moss_thunder',resolution=dict(width=256,height=256),elements=E,outliner=[G['root']],animations=A,textures=[tex])
Path('Moss_Thunder.bbmodel').write_text(json.dumps(m,separators=(',',':')))
print(len(E),len(G),len(A))
# Correct small floor intersections at the original 20 Hz sample rate.
import preview
preview.d=m;preview.E={c['uuid']:c for c in E}
for a in A:
 n=a['name'];anim=a['animators']
 if n not in ['sleep_in','wake_up','death','siege_throw','slam']:continue
 offsets={}
 for t in range(int(a['length']*20)+1):
  items=preview.scene(n,t)
  def floor(names):return min(c[1]-abs(b[1]).sum()/2 for g,c,b,e in items if g in names)
  for _,l in sides():
   foot=floor(['foot_'+l,'shin_'+l])
   arm=floor([x+l for x in ('fingers_','fist_','thumb_')])
   offsets.setdefault('thigh_'+l,[]).append(max(0,-foot))
   offsets.setdefault('shoulder_'+l,[]).append(max(0,-arm))
 for g,vals in offsets.items():
  if max(vals)<.01:continue
  for t,v in enumerate(vals):
   if v<.001 and t and t<len(vals)-1 and max(vals[t-1:t+2])<.001:continue
   pos(g,t,0,v)
for a in A:
 for track in a['animators'].values():
  track['keyframes'].sort(key=lambda k:k['time'])
Path('Moss_Thunder.bbmodel').write_text(json.dumps(m,separators=(',',':')))
