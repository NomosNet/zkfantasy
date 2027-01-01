"""Build the Red Reef model with Python 3 and Pillow."""
from pathlib import Path
from PIL import Image, ImageColor
from math import *
import base64, json, random, uuid
out=Path(__file__).parent
rng=random.Random(510)
uid=lambda:str(uuid.UUID(int=rng.getrandbits(128),version=4))
zero=[0,0,0]
bones={}
elements=[]
clips=[]
def bone(name,parent=None,p=zero):
    b=dict(name=name,uuid=uid(),origin=p,rotation=zero,children=[],isOpen=False)
    bones[name]=b
    if parent: bones[parent]['children'].append(b)
    return name

# Pack individual face islands. Opposite limbs share matching materials.
atlas=Image.new('RGBA',(128,128))
palette={
'reef':'76182a 921e28 a62827 b63224 c64221',
'rim':'aa2519 cb3916 e45317 ff8025',
'wine':'411321 5e1724 751927 881f24',
'joint':'200f1c 30131f 421925','face':'21121f 2b1624 371928',
'socket':'0d101c 101625','light':'13dfc4 23ffdc 68ffea',
'ivory':'ba8967 e0b58a f3d2a4 ffe8c4',
'green':'075136 087444 119652 36b859',
'olive':'445415 637919 87a224 b6c63c',
'root':'153d24 235326 397126'}
tiles={}
u=v=row=0
def tile(mat,w,h):
    global u,v,row
    k=(mat,w,h)
    if k in tiles:return tiles[k]
    if u+w>128:u=0;v+=row;row=0
    assert v+h<=128,(v,h)
    colors=[ImageColor.getrgb('#'+c) for c in palette[mat].split()]
    for y in range(h):
        for x in range(w):
            i=rng.choice([0,1,1,1,2,2,len(colors)-1])
            if mat=='reef' and min(x,y,w-x-1,h-y-1)==0:i=rng.choice([2,3,4])
            if mat=='ivory' and y==0:i=len(colors)-1
            atlas.putpixel((u+x,v+y),colors[min(i,len(colors)-1)])
    tiles[k]=[u,v,u+w,v+h]
    row=max(row,h);u+=w
    return tiles[k]

def box(b,mat,c,size,r=zero,p=None):
    a,d,h=[max(1,round(n)) for n in size]
    faces={}
    for f,w,t in [('north',a,d),('south',a,d),('east',h,d),('west',h,d),('up',a,h),('down',a,h)]:
        uv=tile(mat,w,t)
        if f=='up':uv=uv[2:]+uv[:2]
        faces[f]=dict(uv=uv,texture=0)
    e=dict(name=mat+'_'+str(len(elements)),uuid=uid(),type='cube',origin=p or c,rotation=r,autouv=0,box_uv=False,faces=faces,to=[round(x+s/2,5) for x,s in zip(c,size)])
    e['from']=[round(x-s/2,5) for x,s in zip(c,size)]
    elements.append(e);bones[b]['children'].append(e['uuid'])

root=bone('root')
body=bone('carapace',root,[0,12,0])
eye=bone('eyes',body,[0,11,-8.7])
box(body,'joint',[0,8.5,0],[17,3,14])
box(body,'face',[0,11,0],[21,5,17])
box(body,'wine',[0,14.25,0],[24,2.5,18])
box(body,'rim',[0,15.85,0],[24.05,.7,18.05])
box(body,'reef',[0,16.58,0],[23.9,.8,17.9])
box(body,'reef',[0,14.9,-9.03],[23.8,2,0.2])
def strand(parent,name,p,steps,mat):
    b=bone(name,parent,p)
    for i,delta in enumerate(steps):
        if i==2:b=bone(name+'_tip',b,p)
        q=[a+d for a,d in zip(p,delta)]
        dims=[abs(x)+.32 for x in delta]
        dims[2 if not delta[2] else 0]=1.05
        box(b,mat,[(a+c)/2 for a,c in zip(p,q)],dims)
        p=q
for s,L in [(-1,'L'),(1,'R')]:
    def B(b,m,x,y,z,w,h,d,rz=0):
        box(b,m,[s*x,y,z],[w,h,d],[0,0,s*rz])
    B(body,'socket',5.3,11.3,-8.6,3.8,3.35,.4)
    B(eye,'light',5.3,11.3,-8.94,1.9,1.95,.36)
    B(body,'ivory',2.2,9,-9.2,1.25,4,1.4)
    for x,z,h in [(8,-6,1.3),(8,-4,2),(9,-2.6,1.25),(7.7,1,2.4),(9,2,1.6),(8,5,2)]:
        B(body,'ivory',x,17+h/2,z,1.55,h,1.6)
    B(body,'root',9,17.2,3.6,3,.6,3)
    strand(body,'kelp_'+L,[s*8.6,17.4,3.6],[(0,2,0),(-s*1.2,0,0),(0,3.4,0),(s*1.9,0,0),(0,2.3,0),(s,0,0)],'green')
    strand(body,'kelp_back_'+L,[s*9.5,17.4,4.7],[(0,1.5,0),(s*1.5,0,0),(0,2,0),(s*1.3,0,0),(0,1,0)],'olive')
    strand(body,'drape_'+L,[s*9.6,17.3,.3],[(s*3,0,0),(0,-2,0),(s*1.4,0,0),(0,-2,0),(s*1.3,0,0)],'green')
    strand(body,'vine_'+L,[s*9,17.3,-3],[(0,2.3,0),(s*1.7,0,0),(0,1.4,0),(s,0,0)],'olive')
    arm=bone('arm_'+L,body,[s*9,10,-6])
    B(arm,'joint',10,9,-9,4,4,7)
    B(arm,'wine',10.7,9,-11,5,4.5,3)
    claw=bone('claw_'+L,arm,[s*11,8,-12])
    B(claw,'reef',11,7.5,-15,8,6,6.2)
    B(claw,'wine',11,5.1,-15,7.95,1.6,6.25)
    B(claw,'reef',13.5,7.5,-21,3,5,6)
    B(claw,'rim',13.5,9.85,-21,3.04,.5,6.04)
    B(claw,'rim',13.5,7.5,-24,3,4.9,.4)
    finger=bone('finger_'+L,claw,[s*9,7,-17.5])
    B(finger,'reef',9,7,-20.5,2.6,3.5,6.6)
    B(finger,'rim',9,8.8,-20.6,2.65,.4,6.45)
    for x,z,h in [(12,-14,1.8),(13,-15,1.2),(12,-16.3,1)]:
        B(claw,'ivory',x,10.5+h/2,z,1.4,h,1.3)
    strand(claw,'sprout_'+L,[s*10.4,10.5,-15],[(0,1.5,0),(-s,0,0),(0,1.1,0)],'green')
    B(claw,'olive',10.9,11.4,-16,.6,2,.8,-28)
    for j,z in enumerate([-5,1,7],1):
        tag=L+str(j)
        hip=bone('leg_'+tag,root,[s*10,10,z])
        knee=bone('knee_'+tag,hip,[s*16,7,z])
        foot=bone('foot_'+tag,knee,[s*18,1.5,z])
        B(hip,'wine',11.9,10,z,4.6,3,3.6)
        B(hip,'reef',14.6,8.6,z,3.1,5,3.35,40)
        B(hip,'ivory',15.8,9.7,z,1.3,1.55,1.6,40)
        B(knee,'joint',16,7,z,3.22,2.8,3.25,20)
        B(knee,'reef',17.2,3.7,z,2.85,5.4,3,20)
        B(knee,'ivory',18.5,4.6,z,1,1.4,1.45,20)
        B(foot,'wine',18,1,z,2.8,2,3)



def clip(name,n,mode='once'):
    anim={}
    clips.append(dict(name=name,length=n/20,uuid=uid(),snapping=20,loop=mode,override=False,animators=anim))
    def keys(b,values,ch='rotation'):
        if not any(any(v) for v in values.values()):return
        track=anim.setdefault(bones[b]['uuid'],dict(name=b,type='bone',keyframes=[]))
        for t,xyz in values.items():
            sign={'position':[-1,1,1],'rotation':[-1,-1,1]}[ch]
            point={axis:str(round(k*x,4)) for axis,k,x in zip('xyz',sign,xyz)}
            track['keyframes'].append(dict(channel=ch,time=t/20,uuid=uid(),data_points=[point],color=-1,interpolation='linear'))
    def curve(t,pts):
        for (a,x),(b,y) in zip(pts,pts[1:]):
            if a<=t<=b:return x+(y-x)*(t-a)/(b-a)
        return pts[0][1] if t<pts[0][0] else pts[-1][1]
    loop=mode=='loop'
    times=list(range(0,n+1,3 if loop else 1))
    # height, pitch, roll, arm elevation, spread, wrist, finger, kelp bend
    def pose(t):
        a=2*pi*t/n
        if name=='idle':return [.25*(1-cos(a*2)),0,0,2*sin(a),0,0,0,5*sin(a)]
        if name=='walk':return [.24*(1-cos(a*2)),0,2*sin(a),0,0,0,0,5*sin(a)]
        frames={
        'crush':{0:[0]*8,4:[-1.6,0,0,-3,10,0,-8,-10],9:[1.1,5,0,58,32,10,-27,18],
            10:[1.1,5,0,58,32,10,-27,12],12:[-1.7,-6,0,-4,-28,1,14,-20],
            14:[-1.7,-6,0,-4,-28,1,14,-10],17:[-.5,0,0,6,-6,2,1,8],20:[0]*8},
        'hurt':{0:[0]*8,2:[.4,6,9,7,5,-4,8,17],5:[-.3,0,-3,-1,1,0,0,-9],8:[0]*8},
        'death':{0:[0]*8,6:[-.9,4,-3,4,8,0,-9,12],14:[-7,0,0,23,9,-23,-19,-25],
            16:[-6.55,0,0,22,9,-22,-22,4],19:[-7,0,0,23,9,-23,-26,-13],
            24:[-7,0,0,23,9,-23,-31,-8],32:[-7,0,0,23,9,-23,-31,-8]}}[name]
        return [curve(t,[(k,v[i]) for k,v in frames.items()]) for i in range(8)]
    def track(b,fn,ch='rotation',ts=times):
        keys(b,{t:fn(t,pose(t)) for t in ts},ch)
    track(body,lambda t,p:[0,p[0],0],'position')
    track(body,lambda t,p:[p[1],0,p[2]])
    if name=='death':keys(eye,{0:zero,18:zero,23:[0,0,1.3],32:[0,0,1.3]},'position')
    for s,L in [(-1,'L'),(1,'R')]:
        track('arm_'+L,lambda t,p:[p[3]+(s*5*sin(t*pi/12) if name=='walk' else 0)+(curve(t,[(0,0),(2,26),(5,0)]) if name=='hurt' and s==1 else 0),-s*p[4],0])
        track('claw_'+L,lambda t,p:[p[5],0,0])
        track('finger_'+L,lambda t,p:[0,-s*(p[6]+(curve(t,[(0,0),(38,-10),(40,14),(42,10),(44,0)]) if name=='idle' and s<0 else 0)),0],ts=sorted(set(times+[38,40,44])) if name=='idle' else times)
        for i,prefix in enumerate(['kelp_','kelp_back_','vine_','drape_','sprout_']):
            for tip in [0,1]:
                def wave(t,p):
                    delay=2*tip+i%2
                    q=pose((t-delay)%n if loop else max(0,t-delay))[7]
                    return [q*(.65 if tip else .85),0,s*q*(.5 if i%2 else -.35)]
                track(prefix+L+('_tip' if tip else ''),wave)
        for j,z in enumerate([-5,1,7],1):
            tag=L+str(j)
            shifts={};upper={};lower={};feet={}
            for t in times:
                height,pitch,roll=pose(t)[:3]
                dy=height+s*10*sin(radians(roll))-z*sin(radians(pitch))
                x=lift=0
                if name=='walk':
                    phase=(t+(12 if (j==2)==(s<0) else 0))%24
                    x=1.15*(1-abs(phase-12)/6)
                    lift=2.2*sin(pi*phase/12) if phase<12 else 0
                if name=='death':x=s*curve(t,[(0,0),(6,1),(14,4),(32,4)])
                # Solve two links in the lateral plane, toe remains horizontal.
                dx=8+s*x;dy2=lift-8.5-dy
                a,b=hypot(6,3),hypot(2,5.5)
                beta=-acos(max(-1,min(1,(dx*dx+dy2*dy2-a*a-b*b)/(2*a*b))))
                alpha=atan2(dy2,dx)-atan2(b*sin(beta),a+b*cos(beta))
                A=s*degrees(alpha-atan2(-3,6))
                B=s*degrees(alpha+beta-atan2(-5.5,2))
                shifts[t]=[0,dy,0];upper[t]=[0,0,A];lower[t]=[0,0,B-A];feet[t]=[0,0,-B]
            keys('leg_'+tag,shifts,'position')
            keys('leg_'+tag,upper);keys('knee_'+tag,lower);keys('foot_'+tag,feet)

for args in [('idle',60,'loop'),('walk',24,'loop'),('crush',20),('hurt',8),('death',32,'hold')]:
    clip(*args)
tex=out/'red_reef.png'
atlas.save(tex)
texture=dict(name=tex.name,id='0',uuid=uid(),width=128,height=128,uv_width=128,uv_height=128,internal=True,visible=True,source='data:image/png;base64,'+base64.b64encode(tex.read_bytes()).decode())
model=dict(meta=dict(format_version='4.10',model_format='free',box_uv=False),name='Red Reef',model_identifier='red_reef',resolution=dict(width=128,height=128),elements=elements,outliner=[bones[root]],animations=clips,textures=[texture])
(out/'Red_Reef.bbmodel').write_text(json.dumps(model,separators=(',',':')),encoding='utf8')
print(len(elements),len(bones),len(clips))


