"""Run beside the original asset via python Source/cavalry.py."""
import os,copy,uuid,random,base64,json
from math import hypot,atan2,degrees
from pathlib import Path
from PIL import Image,ImageDraw
import numpy as np
os.chdir(Path(__file__).resolve().parents[1])
import preview as p
out=Path('Cavalry')
out.mkdir(exist_ok=True)
original=p.d
d=copy.deepcopy(original)
d.update(name='Riding Stag Cavalry',model_identifier='riding_stag_cavalry',elements=[],resolution=dict(width=128,height=128))
groups={}
def collect(g):
 groups[g['name']]=g
 g['children']=[k for k in g['children'] if isinstance(k,dict)]
 for k in g['children']:collect(k)
collect(d['outliner'][0])
def uid(n):return str(uuid.uuid5(uuid.NAMESPACE_URL,'nomosiki/cavalry/'+n))
tiles=[]
def cube(g,n,c,size,col,r=(0,0,0)):
 e=dict(type='cube',name=n,uuid=uid(n),origin=c,rotation=r,faces={},autouv=0,box_uv=False)
 for key,s in [('from',-1),('to',1)]:e[key]=[round(x+s*y/2,4) for x,y in zip(c,size)]
 groups[g]['children'].append(e['uuid']);d['elements'].append(e)
 w,h,l=size
 for f,(a,b) in zip('north east south west up down'.split(),[(w,h),(l,h)]*2+[(w,l)]*2):
  factor=2 if n in ('face','muzzle') or g in ('eyes','star') or (n=='coat' and f in ['east','west']) else 1
  tiles.append((max(1,round(b*factor)),max(1,round(a*factor)),e,f,col))
cube('body','coat',[0,22,0],[12,12,27],'ad6031')
cube('neck','neck',[0,30,-13],[7.55,14,8],'a65a2e',[-30,0,0])
cube('tail','tail',[0,24.3,14.4],[3.8,6.6,3], 'ae6031',[-32,0,0])
cube('head','face',[0,35.6,-17.5],[8,7.4,8.5],'b56936')
cube('head','muzzle',[0,34.1,-23.5],[5.8,4.3,5.3],'edcf9f')
cube('bridle','noseband',[0,34.1,-22.95],[6,4.5,1],'532b1c')
cube('saddle','seat_leather',[0,29,1],[11,2,13],'67381f')
cube('saddle','cantle',[0,30.3,6.8],[10,3.3,1.7],'5b301f',[-18,0,0])
cube('star','star',[0,24.45,-16.55],[2.85,2.85,1.35],'ffc94d',[0,0,45])
for s,l in [(1,'_l'),(-1,'_r')]:
 cube('ear'+l,'ear'+l,[s*6,37.9,-14.5],[6.4,2.9,1.7],'71371f',[0,-s*18,s*22])
 cube('eyes','eye'+l,[s*3.47,36,-20.65],[1.35,1.83,2.5],'271910')
 for i,(x,y,z,w,h,b,r) in enumerate([(3.5,40.5,-16,1.65,5,1.7,[16,0,-s*35]),(8.2,43.25,-14.6,9,1.45,1.5,[0,-s*22,s*22]),(8,45,-14.7,1.3,4.6,1.3,[-9,0,-s*3])]):
  cube('antlers','beam'+str(i)+l,[x*s,y,z],[w,h,b],'fff0d0',r)
 cube('collar','leaves'+l,[s*3.23,25.62,-13.6],[7.9,3.8,3.3],'517a20',[8,-s*22,s*28])
 cube('saddle','cloth'+l,[s*6.19,23.05,1],[.65,10.45,15],'194c3b')
 cube('stirrup'+l,'step'+l,[s*6.75,16.75,0],[.7,5.2,2.7],'824724')
 for rear,z,off in [(True,9.8,2.2),(False,-9.6,.65)]:
  k=('hind' if rear else 'front')+l
  def leg(g,y1,z1,y2,z2,w,b,col):
   cube(g,g,[s*4.45,(y1+y2)/2,(z1+z2)/2],[w,hypot(y2-y1,z1-z2)+1.15,b],col,[degrees(atan2(z1-z2,y1-y2)),0,0])
  leg(k,22,z,12,z-off,4.05,4.85,'a35729')
  if rear:
   leg(k+'_shin',12,z-off,8,z+1.6,3.45,3.65,'ab5b2b')
   leg(k+'_hock',8,z+1.6,2.7,z,2.85,2.85,'f4dfb6')
  else:leg(k+'_shin',12,z-off,2.7,z,3,3.1,'f4dfb6')
  cube(k+'_hoof',k+'_hoof',[s*4.45,1.35,z-.35],[3.1,2.7,3.85],'42281d')
rng=random.Random(327)
atlas=Image.new('RGBA',(128,128));mask=Image.new('RGBA',atlas.size)
u=v=row=0
for h,w,e,f,col in sorted(tiles,key=lambda item:-item[0]):
 if u+w>128:u=0;v+=row;row=0
 assert v+h<=128
 n=e['name'];side=f in ('east','west')
 tile=Image.new('RGB',(w,h),'#'+col);dr=ImageDraw.Draw(tile)
 gold='#edb648';cream='#ffe7bc';brown='#512918'
 if n=='coat':
  if side:
   dr.rectangle((0,h-2,w,h),fill='#d39c65')
   dr.line([(43,3),(46,6),(49,6),(51,10),(50,14)],fill=cream)
   for x,y in [(43,3),(46,6),(49,6),(51,10),(50,14),(44,12),(47,16),(50,2)]:dr.rectangle((x,y,x+1,y+1),fill='#fff5dd')
   for j in range(13):dr.line((0,j,11-j//2,j),fill=['#34571b','#577d22','#7b9d25'][j//3%3])
   dr.rectangle((0,12,2,21),fill=cream)
  elif f=='north':
   for j in range(11):dr.line((min(j//2,5),j,11-min(j//2,5),j),fill=cream)
   dr.rectangle((0,0,w,3),fill='#466b20')
  elif f=='down':dr.rectangle((0,0,w,h),fill='#dcac73')
 if n=='neck':
  if f=='north':dr.rectangle((1,0,6,h),fill=cream)
  if side:dr.rectangle((0,0,1,h),fill=cream)
 if n=='tail':dr.rectangle((0,3,w,h),fill=cream)
 if n=='face':
  if side:
   dr.rectangle((9,0,10,h),fill=brown);dr.rectangle((0,8,10,9),fill=brown)
   dr.rectangle((8,7,11,10),outline=gold)
   dr.line((0,3,6,4),fill='#7c3919')
  if f=='north':
   for x in [0,12]:dr.line((x,3,x+3,3),fill=cream,width=2)
 if n=='muzzle':
  if f=='north':
   dr.rectangle((2,0,9,3),fill='#43271d')
   for x in (3,8):dr.point((x,2),fill='#160f0c')
   dr.line((2,6,9,6),fill=brown)
  if side:dr.rectangle((5,0,w,h),fill='#a5582a')
 if n.startswith('ear') and f=='north':dr.line((1,1,w-2,1),fill='#f1c393')
 if n.startswith('eye') and side:dr.rectangle((1,0,2,1),fill='white')
 if n.startswith('leaves'):
  for x in range(w):
   for j in range(h):dr.point((x,j),fill=['#334f19','#658b20','#95b632','#466b18'][(x//2+j//2)%4])
 if n.startswith('cloth') and side:
  dr.rectangle((0,0,14,9),outline='#be8b39')
  for X in (2,12):
   t=1 if X==2 else -1
   for a,b in [(0,4),(1,5),(2,6),(3,7),(4,7),(2,4),(3,3),(0,7)]:dr.point((X+a*t,b),fill=gold)
   dr.rectangle((X-1,0,X+1,2),fill=brown,outline=gold)
  dr.rectangle((5,0,6,9),fill=brown)
 if n.startswith('step') and side:dr.rectangle((0,2,w-1,h-1),outline=gold,fill='#42271b')
 if n.startswith('front') and n.endswith('shin'):dr.rectangle((0,0,w,3),fill='#a95d31')
 if n.endswith('hoof'):dr.line((0,h-1,w,h-1),fill='#241916')
 if n=='star' and min(w,h)>3:dr.rectangle((1,1,w-2,h-2),fill='#ffeb8b')
 for j in range(h):
  for i in range(w):
   delta=rng.randint(-9,9)+int(10-20*j/h)
   tile.putpixel((i,j),tuple(min(255,max(0,a+delta)) for a in tile.getpixel((i,j))))
 if f=='east':tile=tile.transpose(Image.Transpose.FLIP_LEFT_RIGHT)
 atlas.paste(tile,(u,v))
 if n=='star':mask.paste(tile,(u,v))
 uv=[u,v,u+w,v+h]
 if f=='up':uv=uv[2:]+uv[:2]
 if f=='down':uv=[uv[2],uv[1],uv[0],uv[3]]
 e['faces'][f]=dict(texture=0,uv=uv)
 u+=w;row=max(row,h)
print(len(d['elements']),v+row)
atlas.save(out/'stag_cavalry.png');mask.save(out/'stag_cavalry_emissive.png')
d['textures'][0].update(name='stag_cavalry.png',width=128,height=128,uv_width=128,uv_height=128,uuid=uid('atlas'),source='data:image/png;base64,'+base64.b64encode((out/'stag_cavalry.png').read_bytes()).decode())
groups['saddle']['children'].remove(groups['blanket'])
p.d=d;p.E={e['uuid']:e for e in d['elements']};p.tex=np.asarray(atlas)[:,:,:3]
def views():
 return [p.render(name,t,-48 if not name else -75,-7,460,410,7.7,(0,24,-5)) for name,t in [('',0),('gallop',4)]]
for a in d['animations']:
 for b in a['animators'].values():
  # Drop redundant linear keys without shifting the remaining poses.
  keys=[]
  for ch in ['rotation','position','scale']:
   seq=[k for k in b['keyframes'] if k['channel']==ch]
   def reduce(seq):
    if len(seq)<3:return seq
    x,y=seq[0],seq[-1]
    def err(k):
     ratio=(k['time']-x['time'])/(y['time']-x['time'])
 
     return max(abs(float(k['data_points'][0][axis])-float(x['data_points'][0][axis])*(1-ratio)-float(y['data_points'][0][axis])*ratio) for axis in 'xyz')
    worst,j=max((err(k),i) for i,k in enumerate(seq[1:-1],1))
    if worst<=.00011:return [x,y]
    return reduce(seq[:j+1])[:-1]+reduce(seq[j:])
   keys.extend(reduce(seq))
  b['keyframes']=keys
fall=next(a for a in d['animations'] if a['name']=='death')
keys=fall['animators'][groups['root']['uuid']]['keyframes']
for key in keys:
 t=round(key['time']*20)
 y=min(c[1]-abs(b[1]).sum()/2 for _,c,b,_ in p.scene('death',t))
 point=key['data_points'][0]
 point['y']=str(round(float(point['y'])-float(y),5))
path=out/'Riding_Stag_Cavalry.bbmodel'
path.write_text(json.dumps(d,separators=(',',':')),encoding='utf8')
p.d=json.loads(path.read_text())
p.E={e['uuid']:e for e in p.d['elements']}
small=views()
p.d=original;p.E={e['uuid']:e for e in original['elements']}
p.tex=np.asarray(Image.open('riding_stag.png'))[:,:,:3]
large=views()
sheet=Image.new('RGB',(920,850),'#152332')
from PIL import ImageFont
font=ImageFont.truetype('arialbd.ttf',17)
for j,items in enumerate([large,small]):
 for i,pic in enumerate(items):sheet.paste(pic,(460*j,30+410*i))
 ImageDraw.Draw(sheet).text((230+460*j,16),['163 куба','%s кубов'%len(d['elements'])][j],font=font,anchor='mm',fill='#f6d893')
sheet.save(out/'Comparison.png')


p.d=json.loads(path.read_text())
p.E={e['uuid']:e for e in p.d['elements']}
assert len(p.E)==39 and len(d['animations'])==10
assert all(0<=v<=128 for e in p.E.values() for f in e['faces'].values() for v in f['uv'])
assert base64.b64decode(p.d['textures'][0]['source'].split(',')[1])==(out/'stag_cavalry.png').read_bytes()
for a in p.d['animations']:
 assert set(a['animators'])<={g['uuid'] for g in groups.values() if g['name']!='blanket'}
 low=min(c[1]-abs(b[1]).sum()/2 for t in range(round(20*a['length'])+1) for _,c,b,_ in p.scene(a['name'],t))
 print(a['name'],round(float(low),3))

