"""Derive the lightweight Ember Reef from the original Red Reef rig (Pillow)."""
from pathlib import Path
from PIL import Image, ImageDraw
from math import sin
import base64, json, uuid
out=Path(__file__).parent
d=json.loads((out/'Red_Reef.bbmodel').read_text('utf8'))
groups={}
def collect(g):
    groups[g['name']]=g
    g['children']=[k for k in g['children'] if isinstance(k,dict)]
    for k in g['children']:collect(k)
collect(d['outliner'][0])
def uid(key):return str(uuid.uuid5(uuid.NAMESPACE_URL,'ember-reef/'+key))
def colors(s):return ['#'+v for v in s.split()]
red=colors('320e18 50131c 72191b 8b201a a52b17 b93916 ce4b17 df601d ee7929 f19444')
dark=colors('130e14 22191c 302023 402927 503129 694331 875940 9f6848 c28b60 f6cea1')
bone=colors('302023 503129 694331 875940 9f6848 c28b60 dca477 ebc18d ffdfa6 fff1cf')
leaf=colors('151e12 283415 415319 61751c 708421 88962a 94a62a b7c536 d6d954')
def paint(m,w,h,side):
    im=Image.new('RGBA',(w,h))
    dr=ImageDraw.Draw(im)
    if m=='kelp':
        # Branch silhouettes, paired front and back faces with an alpha cutout.
        for k in [-1,1,0]:
            start=w//2
            end=0 if not k else h//3+(k==1)*2
            for y in range(h-1,end-1,-1):
                f=(h-1-y)/h
                x=round(start+k*w*f*.55+sin(f*8+k)*w*.11)
                for dx in [-2,-1,0,1]:
                    if 0<=x+dx<w:
                        im.putpixel((x+dx,y),tuple(bytes.fromhex(leaf[min(8,[1,4,6,2][dx+2]+int(f*3))][1:]))+(255,))
        return im
    if m=='eye':
        dr.rectangle((0,0,w-1,h-1),'#028f89')
        dr.rectangle((0,0,w-1,max(0,h-2)),'#25eac6')
        dr.rectangle((0,0,1,1),'#cbffef')
        return im
    pal=bone if m in ('shell','fang') else dark if m in ('arm','face','belly','toe') else red
    top=side=='up'
    for y in range(h):
        for x in range(w):
            # Broad patches in adjacent shades, with broken highlights only.
            a=x//3
            b=(y+(a%3))//2
            patch=(a*37+b*17+a*b*13+w*7+h*3)%23
            grain=(x*17+y*31+x*y*3)%37
            tone=(patch<5)-(patch>18)+(grain==1)-(grain==5)
            depth=y/max(1,h-1)
            i=4+tone
            if top:
                i+=1
                if m=='cap':
                    dx=abs(2*x/(w-1)-1)
                    dy=abs(2*y/(h-1)-1)
                    i-=int(dx**2+dy**2+tone*.12>.88)
                    i+=int(dx**2+dy**2<.35 and patch<13)
            elif side=='down':
                i-=2
            else:
                i+=int(depth<.18)-int(depth>.58)-int(depth>.88)
                if m=='cap' and y==0 and patch<14:i+=1
            if m in ('shell','fang'):
                i=7+int(top)-int(depth*2.5)*(not top)+int(grain<6)
            if m in ('face','belly','toe'):i-=2
            im.putpixel((x,y),tuple(bytes.fromhex(pal[max(0,min(i,9))][1:]))+(255,))
    if m=='face' and side=='north':
        for cx in (10,31):
            dr.rectangle((cx-3,1,cx+3,7),dark[0])
    if m=='cap' and top:
        for x,y in [(5,7),(8,12),(4,24),(7,28),(4,30)]:
            for px in (x,w-1-x):
                dr.line((px-1,y,px+1,y),leaf[2])
                dr.point((px,y-1),leaf[4])
    if m=='shell' and top:
        dr.point((w//2,h//2),bone[5])
    return im

atlas=Image.new('RGBA',(256,256))
tiles={}
u=v=row=0
def uv(m,w,h,f):
    global u,v,row
    side=f if f in ('up','down') or m=='face' else 'side'
    key=m,w,h,side
    if key not in tiles:
        if u+w>256:u=0;v+=row+1;row=0
        assert v+h<=256
        atlas.paste(paint(m,w,h,side),(u,v))
        tiles[key]=[u,v,u+w,v+h]
        u+=w+1;row=max(row,h)
    a,b,c,e=tiles[key]
    if f=='up':return [c,e,a,b]
    if m=='kelp' and f in ('south','east'):return [c,b,a,e]
    return tiles[key]
d['elements']=[]
def cube(g,m,c,size,rot=(0,0,0)):
    name=g+'_'+m+'_'+str(len(d['elements']))
    a,b,z=[max(1,round(n*2)) for n in size]
    faces={}
    for f,w,h in [('north',a,b),('south',a,b),('east',z,b),('west',z,b),('up',a,z),('down',a,z)]:
        if m=='kelp' and w*h<a*b*z: # thin ribbons have one dimension of one texel
            faces[f]=dict(texture=None,uv=[0,0,0,0])
        else:faces[f]=dict(texture=0,uv=uv(m,w,h,f))
    el=dict(name=name,type='cube',uuid=uid(name),origin=c,rotation=rot,faces=faces,autouv=0,box_uv=False)
    for sign,key in [(-1,'from'),(1,'to')]:
        el[key]=[round(x+sign*s/2,4) for x,s in zip(c,size)]
    d['elements'].append(el)
    groups[g]['children'].append(el['uuid'])
body='carapace'
cube(body,'cap',[0,15,0],[24,4,18])
cube(body,'face',[0,10.75,0],[21,4.7,17])
cube(body,'belly',[0,8.1,0],[17,2.2,14])
for s,L in [(-1,'L'),(1,'R')]:
    def add(g,m,x,y,z,w,h,t,angle=0):
        cube(g,m,[s*x,y,z],[w,h,t],[0,0,s*angle])
    add('eyes','eye',5.3,11.3,-8.65,2,2,.4)
    add(body,'fang',2.2,9,-9.1,1.5,4,1.65)
    add(body,'shell',8,18,-5,2.4,2,2.6)
    add(body,'shell',8.7,18.3,2,2.6,2.6,2.4)
    add('kelp_'+L,'kelp',8.6,21,3.6,7,8.4,.08)
    add('kelp_back_'+L,'kelp',9.5,19.9,4.7,.08,6.2,6.5)
    add('vine_'+L,'kelp',9,19,-3,5,4.6,.08)
    add('drape_'+L,'kelp',12.22,15,.3,.08,4.4,6,180)
    add('arm_'+L,'arm',10,9,-9,4.6,4.6,7.2)
    claw='claw_'+L
    add(claw,'palm',11,7.4,-15,8,6.2,6.2)
    add(claw,'jaw',13.5,7.5,-21,3,5,6.2)
    add('finger_'+L,'digit',9,7,-20.5,2.6,3.6,6.6)
    add(claw,'shell',12.3,11.3,-15,2,1.7,2.2)
    add('sprout_'+L,'kelp',10.4,12.1,-15,4,3.6,.08)
    for j,z in enumerate([-5,1,7],1):
        tag=L+str(j)
        add('leg_'+tag,'leg',13,8.5,z,3.6,7.5,3.6,63.435)
        add('knee_'+tag,'shin',17,4.25,z,3.15,6.9,3.2,20)
        add('foot_'+tag,'toe',18,1,z,2.95,2,3.15)
# Keep all original limb tracks. Merge each kelp tip's delayed sway into its base.
for g in groups.values():
    g['children']=[c for c in g['children'] if isinstance(c,str) or not c['name'].endswith('_tip')]
for clip in d['animations']:
    tracks=clip['animators']
    for k,t in list(tracks.items()):
        if t['name'].endswith('_tip'):
            parent=tracks[groups[t['name'][:-4]]['uuid']]
            for a,b in zip(parent['keyframes'],t['keyframes'],strict=True):
                assert a['time']==b['time']
                p=a['data_points'][0]
                for axis in 'xyz':
                    p[axis]=str(round(float(p[axis])*.65+float(b['data_points'][0][axis])*.55,4))
            del tracks[k]
    # Remove redundant linear keys without changing motion.
    for track in tracks.values():
        frames=track['keyframes']
        keep=[]
        for ch in sorted({k['channel'] for k in frames}):
            keys=[k for k in frames if k['channel']==ch]
            keep.append(keys[0])
            for a,b,c in zip(keys,keys[1:],keys[2:]):
                f=(b['time']-a['time'])/(c['time']-a['time'])
                p,q,r=[k['data_points'][0] for k in [a,b,c]]
                if any(abs(float(p[x])*(1-f)+float(r[x])*f-float(q[x]))>1e-7 for x in 'xyz'):
                    keep.append(b)
            keep.append(keys[-1])
        track['keyframes']=keep
def crab_rave():
    from math import pi, cos, radians, degrees, atan2, acos, hypot
    tracks={}
    def key(name,t,xyz,channel='rotation'):
        track=tracks.setdefault(groups[name]['uuid'],dict(name=name,type='bone',keyframes=[]))
        signs=(-1,-1,1) if channel=='rotation' else (-1,1,1)
        point={axis:str(round(k*x,4) or 0) for axis,k,x in zip('xyz',signs,xyz)}
        track['keyframes'].append(dict(channel=channel,time=t/20,color=-1,interpolation='linear',
            uuid=uid(f'rave/{name}/{channel}/{t}'),data_points=[point]))
    def sway(t):
        return 2.8*sin(pi*t/20)
    for t in range(0,81,2):
        beat=pi*(t%80)/10
        pulse=(1-cos(2*beat))/2
        accent=t%40>=30
        jump=3.1*pulse if accent else 0
        height=-2.3+1.6*pulse
        roll=6*sin(beat)
        pitch=3*cos(2*beat)
        key('root',t,[sway(t),jump,0],'position')
        key(body,t,[0,height,0],'position')
        key(body,t,[pitch,0,roll])
        for s,L in [(-1,'L'),(1,'R')]:
            wave=s*sin(beat)
            lift=40+24*wave+5*pulse
            if accent:lift+=pulse*(74-lift)
            key('arm_'+L,t,[lift,-s*(26+8*pulse),s*10*sin(beat)])
            key('claw_'+L,t,[9+14*sin(2*beat-.6),s*6*wave,s*(18+13*wave)])
            key('finger_'+L,t,[0,s*(32*pulse-12),0])
            for i,prefix in enumerate(['kelp_','kelp_back_','vine_','drape_','sprout_']):
                lag=beat-.55-.15*i
                key(prefix+L,t,[12*sin(2*lag),0,16*sin(lag)+s*5*cos(2*lag)])
            for j,z in enumerate([-5,1,7],1):
                tag=L+str(j)
                dy=height+s*10*sin(radians(roll))-z*sin(radians(pitch))
                # Alternate tripods. Plant each foot at the midpoint of its support phase.
                phase=(t+10*((j==2)==(s<0)))%20
                start=t-phase
                f=(1-cos(pi*min(phase,10)/10))/2
                target=(1-f)*sway(start-5)+f*sway(start+15)
                toe=2.7*sin(pi*phase/10) if phase<10 else 0
                dx=8+s*(target-sway(t))
                dy2=toe-8.5-dy
                a,b=hypot(6,3),hypot(2,5.5)
                beta=-acos(max(-1,min(1,(dx*dx+dy2*dy2-a*a-b*b)/(2*a*b))))
                alpha=atan2(dy2,dx)-atan2(b*sin(beta),a+b*cos(beta))
                A=s*degrees(alpha-atan2(-3,6))
                B=s*degrees(alpha+beta-atan2(-5.5,2))
                key('leg_'+tag,t,[0,dy,0],'position')
                key('leg_'+tag,t,[0,0,A])
                key('knee_'+tag,t,[0,0,B-A])
                key('foot_'+tag,t,[0,0,-B])
    return dict(name='crab_rave',length=4,loop='loop',snapping=20,override=False,
                uuid=uid('crab_rave'),animators=tracks)

d['animations'].append(crab_rave())
tex=out/'ember_reef.png'
atlas.save(tex)
d.update(name='Ember Reef',model_identifier='ember_reef',resolution=dict(width=256,height=256))
d['textures'][0].update(uuid=uid('texture'),name=tex.name,width=256,height=256,uv_width=256,uv_height=256,source='data:image/png;base64,'+base64.b64encode(tex.read_bytes()).decode())
(out/'Ember_Reef.bbmodel').write_text(json.dumps(d,separators=(',',':')),encoding='utf8')
print(len(d['elements']),len(groups)-10,v+row)


