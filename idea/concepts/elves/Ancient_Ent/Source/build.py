import json,uuid,base64,random,math
from PIL import Image,ImageColor
from pathlib import Path
random.seed(77)
out=Path('Ancient_Ent/Source/rebuilt');out.mkdir(exist_ok=True)
uid=lambda:str(uuid.uuid4())
E=[];G={};A=[];patch=[]
def bone(n,p,o,r=0):
 g=G[n]=dict(name=n,uuid=uid(),origin=o,rotation=[0,0,r],children=[],visibility=True,export=True,isOpen=False,color=len(G)%8)
 if p:G[p]['children'].append(g)
 return n
def box(g,m,x,y,z,w,h,d,r=0):
 c=dict(name=m+'_'+str(len(E)),type='cube',uuid=uid(),origin=[x,y,z],rotation=[0,0,r] if type(r)!=list else r,autouv=0,box_uv=False,faces={})
 c['from']=[round(a-b/2-(len(E)+1)*.0002,5) for a,b in zip(c['origin'],(w,h,d))]
 c['to']=[round(a+b/2+(len(E)+1)*.0002,5) for a,b in zip(c['origin'],(w,h,d))]
 for i,(f,u,v) in enumerate(zip(['north','east','south','west','up','down'],[w,d,w,d,w,w],[h,h,h,h,d,d])):
  face=c['faces'][f]=dict(texture=0)
  patch.append((max(1,round(v)),max(1,round(u)),m,i,face))
 E.append(c);G[g]['children'].append(c['uuid'])
bone('root',None,[0,0,0])
b=bone('pelvis','root',[0,26,0]);box(b,'oak',0,26,0,18,8,12)
t=bone('trunk',b,[0,28,0])
box(t,'dark',0,39,1,18,24,12)
box(t,'oak',0,47,1,25,11,14)
box(t,'hole',0,36,-6,12,12,3)
k=bone('core',t,[0,36,-8])
for w,h,z,m in [(3,3,-8,'gold'),(1.5,7,-8.1,'gold'),(6,1.5,-8.2,'gold'),(1.6,1.6,-8.5,'light')]:box(k,m,0,36,z,w,h,1)
box(t,'wood',0,25,-7,3,12,3)
box(t,'moss',0,49,8,21,9,3)
for i in range(-3,4):
 h=random.randint(7,15);box(t,'leaf' if i%2 else 'moss',3*i,51-h/2,9.5,2.9,h,2)
head=bone('head',t,[0,49,-3])
box(head,'oak',0,53,-4,16,13,12)
box(head,'dark',0,54,-10,15,5,2)
eyes=bone('eyes',head,[0,54,-11])
box(head,'wood',0,51.7,-12,2.5,5,3)
box(head,'wood',0,46,-11,2.7,9,2)
cr=bone('crown',head,[0,59,-2])
box(cr,'oak',0,64,-1,7,13,7)
def leaves(n,p,x,y,z,w,d):
 l=bone(n,p,[x,y-2,z])
 box(l,'moss',x,y,z,w,4,d)
 box(l,'lime',x-1,y+2,z,w-4,2,d-2)
 for j in [-1,1]:
  box(l,'leaf',x+j*(w/2-1),y-.6,z-1,4,3,d-3)
  box(l,'leaf',x+j*2,y-1,z-d/2,3,3,2)
box(cr,'wood',-1,72,-1,4,6,4,-12)
leaves('treetop',cr,-1,77,-1,16,12)
for s,a in [(1,'R'),(-1,'L')]:
 def B(n,p,x,y,z,r=0):return bone(n+a,p,[s*x,y,z],s*r)
 def C(g,m,x,y,z,w,h,d,r=0):box(g,m,s*x,y,z,w,h,d,s*r)
 C(t,'oak',8,37,-5,4,18,6,-5)
 C(t,'wood',5,30,-8,2.5,9,2,-44)
 C(t,'wood',6.6,37,-8,2,10,2,-3)
 C(t,'wood',4,26,-7,2,8,2,-8)
 C(t,'moss',10,43,-5,3,12,4,4)
 C(eyes,'gold',3.6,54,-11.2,2.4,2,1)
 C(eyes,'light',3.4,54,-11.8,1,1,.4)
 C(head,'leaf',4.4,57,-10,9,3,5,7)
 C(head,'moss',8,55.8,-9,2,4,4)
 beard=B('beard',head,2,51,-11)
 C(beard,'wood',3.5,49.5,-12,6,2,2,-34)
 C(beard,'wood',6,45,-11,2,8,2,-6)
 C(beard,'oak',3.4,45,-10,2,10,2,3)
 C(cr,'oak',6,64,0,10,4,4,24)
 C(cr,'oak',10,67,0,4,6,4,-16)
 leaves('branch'+a,cr,12*s,69+s,0,11,9)
 m=B('mantle',t,14,50,0)
 C(m,'moss',16,51,0,14,5,15)
 C(m,'leaf',16,53,-.3,12,2,13)
 for j,h in enumerate([6,3,5,8]):
  C(m,'leaf' if j%2 else 'moss',11+j*3.3,52-h/2,-8,3,h,2)
 C(m,'leaf',22,49,1,3,6,8)
 if s==1:
  C(m,'wood',18,58,1,4,10,4,11);C(m,'wood',13.5,56,1,3,6,3,-6)
 u=B('arm',t,16,49,0,24)
 C(u,'dark',16,42,0,8,15,8)
 C(u,'oak',16,42,-3,6,12,3)
 f=B('elbow',u,16,35,0,-6)
 C(f,'oak',16,28,0,10,15,10)
 C(f,'wood',18,28,-5,3,14,2)
 for y in [33,25]:
  C(f,'moss',16,y,0,11,3,12)
  C(f,'leaf',18,y-1,-6,3,4,2)
 hand=B('hand',f,16,21,0,-18)
 C(hand,'wood',16,19,0,14,6,9)
 fingers=B('claws',hand,16,16,0)
 for j in [-1,0,1]:
  C(fingers,'wood',16+j*5,13,0,3.5,7,4,j*6)
  C(fingers,'oak',16+j*5.3,8.5,-1,3.2,4,4)
 q=B('hip',b,8,26,0)
 C(q,'oak',8.5,21,0,9,12,10)
 C(q,'moss',10,25,-1,8,5,11)
 C(q,'leaf',12,23,-6,3,6,2)
 j=B('knee',q,9,15,0)
 C(j,'dark',9,11,0,9,12,10)
 C(j,'oak',9,12,-4,7,10,4)
 foot=B('foot',j,9,5,0)
 C(foot,'oak',10,4,0,13,8,13)
 C(foot,'moss',10,8,-4,9,3,8)
 for i in [-1,0,1]:
  C(foot,'wood',11+i*5,2,-7+abs(i)*2,4.8,4,12)
  C(foot,'oak',11+i*5,4,-5+abs(i)*2,4,4,8)
 C(foot,'oak',16,2,3,6,4,10)
pal={k:[ImageColor.getrgb('#'+v) for v in vals.split()] for k,vals in dict(dark='22191c 302023 402927 54362d',oak='382325 503129 694331 875940',wood='583326 784934 9f6848 c28b60',moss='283415 415319 61751c 88962a',leaf='475918 6a801c 94a62a b7c536',lime='708421 93a52c b5c338 d6d954',hole='130e14 1b1115 22151a 311c18',gold='ff8911 ffb518 ffc523 ffe044',light='fff18c fff899 fffac0 ffffdd').items()}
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
im=Image.new('RGBA',(256,256));x=y=row=0
for h,w,m,i,face in sorted(patch,key=lambda p:-p[0]):
 if x+w>256:x=0;y+=row;row=0
 assert y+h<=256,(y,h)
 row=max(row,h)
 face['uv']=[x,y,x+w,y+h] if i<4 else ([x+w,y+h,x,y] if i==4 else [x+w,y,x,y+h])
 x+=w
print(len(E),len(G),y+row)
for id,e in enumerate(d['elements']):
 m=e['name'].split('_')[0]
 for side,f in e['faces'].items():
  l,t,r,b=f['uv'];w=abs(r-l);h=abs(b-t)
  for y in range(h):
   for x in range(w):
    im.putpixel((min(l,r)+x,min(t,b)+y),pal[m][shade(m,w,h,x,y,side,id)])
tex=out/'ancient_ent_clean.png';im.save(tex)

def anim(name,length,loop='once'):
 global a
 a=dict(name=name,length=length/20,uuid=uid(),snapping=20,loop=loop,override=False,animators={})
 A.append(a)
def key(n,time,v,ch='rotation'):
 tr=a['animators'].setdefault(G[n]['uuid'],dict(name=n,type='bone',keyframes=[]))
 if type(v)!=list:v=[v]*3 if ch=='scale' else [v,0,0]
 vals=[str(round(j*(-1 if (ch=='rotation' and i<2 or ch=='position' and i==0) else 1),4)) for i,j in enumerate(v)]
 tr['keyframes'].append(dict(channel=ch,time=time/20,uuid=uid(),data_points=[dict(zip('xyz',vals))],color=-1,interpolation='linear'))
def pose(time,dy=0,tilt=0,nod=0,arm=0,el=0,wrist=0,spread=0,twist=0,glow=1,sway=0,dz=0,legs=None,curl=0,inward=0,dx=0):
 key('pelvis',time,[dx,dy,dz],'position')
 key('trunk',time,[tilt,twist,0]);key('head',time,[nod,-twist*.45,0]);key('core',time,glow,'scale')
 key('crown',time,sway)
 for s,n in [(1,'R'),(-1,'L')]:
  def val(x):return x[0 if s==1 else 1] if isinstance(x,tuple) else x
  key('arm'+n,time,[val(arm),s*val(inward),s*val(spread)])
  key('elbow'+n,time,val(el));key('hand'+n,time,val(wrist));key('claws'+n,time,curl)
  key('beard'+n,time, (-tilt*.38+sway*.5) if tilt>-60 else -9)
  key('branch'+n,time,[sway*.6,0,s*sway*.8])
  if legs is None:
   ang=math.degrees(math.acos(max(0,min(1,(21+dy)/21))))
   leg=[ang,-2*ang,ang]
  else:leg=val(legs)
  for part,r in zip(['hip','knee','foot'],leg):key(part+n,time,r)
anim('idle',80,'loop')
for i in range(9):
 p=math.pi*i/4;c=(1-math.cos(p))/2
 pose(i*10,-.28*c,-2*c,3*c,2*c,4*c,-3*c,2*c,2*math.sin(p),.93+.18*c,2*math.sin(p))
anim('walk',32,'loop')
def step(i):
 # ankle height, forward reach and toe angle
 z,h,r=[(8,1.3,6),(6,0,0),(4,0,0),(2,0,0),(0,0,0),(-2,0,0),(-4,0,0),(-6,0,0),(-8,1.6,-8),(-8,3,-14),(-6,4,-15),(-3,5,-12),(0,5,-5),(3,4,0),(6,3,6),(8,2,8)][i%16]
 D=21+drop-h
 angle=math.degrees(math.atan2(z,D))
 bend=math.degrees(math.acos(min(1,math.hypot(D,z)/21)))
 return [angle+bend,-2*bend,bend-angle+r]
for i in range(17):
 p=i*math.pi/8;drop=-.25-1.05*(.5+.5*math.sin(2*p))
 v=24*math.cos(p)
 pose(i*2,drop,-5+math.cos(2*p),4,(-v,v),9,-4,0,-7*math.cos(p),1,3*math.sin(2*p),legs=(step(i),step(i+8)),dx=1.2*math.sin(p))
anim('wake',36)
for i,f in [(0,0),(5,0),(12,.2),(20,.75),(28,1.06),(36,1)]:
 v=1-f;pose(i,-4*v,-19*v,-19*v,12*v,8*v,0,-7*v,0, max(.01,min(1,i/12)),6*v)
 key('eyes',i,max(.01,min(1,(i-5)/7)),'scale')
anim('slam',40)
for row in [(0,),(6,-3,-9,5,-16,28,5,12,0,1.14,5),(12,-1,10,-10,94,34,2,14,0,1.22,-8),(14,0,15,-18,127,23,-12,-45,0,1.3,-4),(16,0,15,-18,127,23,-12,-45,0,1.3,0),(18,-2,-10,0,100,16,-14,1,0,1.25,9),(20,-6,-40,21,49,1,6,-6,0,1.38,11),(23,-6.5,-41,21,48,3,8,-6,0,1,-6),(26,-6,-40,21,49,1,6,-6,0,.78,0),(32,-4,-27,15,34,2,2,-4,0,.88,4),(40,)]:
 pose(*row,curl=55 if row[0]==23 else 51 if 20<=row[0]<=26 else 16 if row[0]==32 else 0)
anim('sweep',24)
for i,v,turn,lift,reach in [(0,0,0,0,0),(5,.6,-22,44,-30),(8,1,-40,75,-40),(10,1,-17,90,-18),(12,1,16,92,16),(16,.85,42,72,48),(20,.4,21,26,18),(24,0,0,0,0)]:
 pose(i,-2*v,-9*v,5*v,(lift,-15*v),(12*v,6*v),(-10*v,0),(-20*v,6*v),turn,1+.16*v,turn*.15,inward=(reach,0))
anim('hurt',8)
for i,v in [(0,0),(2,1),(5,-.3),(8,0)]:pose(i,-abs(v),8*v,-5*v,-10*v,14*v,0,6*v,-11*v,1+.2*v,-6*v)
anim('root_cast',48)
for i,v,tw,sc in [(0,0,0,1),(6,.4,-8,1.2),(12,1,0,.84),(16,1,0,1.16),(23,1,0,.92),(28,1,0,1.36),(32,1,0,.82),(38,.73,5,.88),(48,0,0,1)]:
 pose(i,-6*v,-40*v,26*v,49*v,2*v,6*v,4*v,tw,sc,tw/2,curl=40.5*v)
anim('death',56,'hold')
for i,dy,tilt,nod,arm,el,spread,inw,gl,dz,leg,sway in [
(0,0,0,0,0,0,0,0,1,0,[0,0,0],0),
(8,-1,12,-14,7,92,-20,32,1.36,0,[18,-36,18],-7),
(15,-8,-6,-10,20,48,-18,18,1,0,([45,-110,65],[54,-96,42]),6),
(22,-13.8,-16,-19,39,21,0,0,.72,-3,[57,-147,90],5),
(30,-13.8,-16,-22,39,21,0,0,.01,-3,[57,-147,90],0),
(35,-12.8,-44,-6,101,12,5,0,.01,-5,[50,-140,90],9),
(39,-11,-79,1,147,8,-58,0,.01,-8,[39,-129,90],6),
(41,-11,-90,2,161,5,-74,0,.01,-9,[36,-126,90],0),
(46,-11,-90,2,161,5,-74,0,.01,-9,[36,-126,90],-3),
(51,-11,-90,2,161,5,-74,0,.01,-9,[36,-126,90],1),
(56,-11,-90,2,161,5,-74,0,.01,-9,[36,-126,90],0)]:
 pose(i,dy,tilt,nod,arm,el,0,spread,0,gl,sway,dz,leg,inward=inw)
 key('eyes',i,1 if i<=35 else .01,'scale')
D=dict(meta=dict(format_version='4.10',model_format='free',box_uv=False),name='Ancient Ent',model_identifier='ancient_ent',resolution=dict(width=256,height=256),elements=E,outliner=[G['root']],animations=A,textures=[dict(name=tex.name,id='0',uuid=uid(),width=256,height=256,uv_width=256,uv_height=256,internal=True,visible=True,source='data:image/png;base64,'+base64.b64encode(tex.read_bytes()).decode())])
(out/'Ancient_Ent_Clean.bbmodel').write_text(json.dumps(D,separators=(',',':')))




