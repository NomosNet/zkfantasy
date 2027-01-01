from PIL import Image,ImageDraw
import json,numpy as np,base64,io
from scipy.spatial.transform import Rotation
d=json.load(open('Moss_Thunder.bbmodel'))
tex=np.array(Image.open(io.BytesIO(base64.b64decode(d['textures'][0]['source'].split(',')[1]))))[:,:,:3]
E={c['uuid']:c for c in d['elements']}
def rot(r):return Rotation.from_euler('xyz',r,degrees=True).as_matrix()
def scene(name='',tick=0):
 a=next((x['animators'] for x in d['animations'] if x['name']==name),{})
 items=[]
 def go(g,M,T):
  o=np.array(g['origin']);k=a.get(g['uuid'],{}).get('keyframes',[])
  def get(ch,sign):
   l=[p for p in k if p['channel']==ch]
   if l and l[0]['interpolation']=='step':return np.array([float([p for p in l if p['time']*20<=tick][-1]['data_points'][0][ax]) for ax in 'xyz'])
   return np.array([np.interp(tick,[p['time']*20 for p in l],[float(p['data_points'][0][ax]) for p in l])*s for ax,s in zip('xyz',sign)]) if l else np.zeros(3)+int(ch=='scale')
  R=M@rot(g['rotation']+get('rotation',[-1,-1,1]))@np.diag(get('scale',[1]*3))
  U=T+M@(o+get('position',[-1,1,1]))-R@o
  for c in g['children']:
   if type(c)==dict:go(c,R,U);continue
   e=E[c];center=R@e['origin']+U;axes=R@rot(e['rotation'])@np.diag(np.subtract(e['to'],e['from']))
   items.append((g['name'],center,axes,e))
 go(d['outliner'][0],np.eye(3),np.zeros(3))
 assert len(items)==len(E)
 return items
def render(name='',tick=0,yaw=0,pitch=0,W=380,H=380,scale=4,center=(0,40,0)):
 V=rot([pitch,0,0])@rot([0,yaw,0])
 zbuf=np.full((H,W),1e5)
 pic=np.zeros((H,W,3),np.uint8);pic[:]=[242,229,202]
 for n,c,B,e in scene(name,tick):
  C=V@(c-center);C[:2]-=[W/2/scale,H/2/scale];L=V@B
  for f,i,s,j,u,k,v in [('north',2,-1,0,-1,1,-1),('south',2,1,0,1,1,-1),('east',0,1,2,-1,1,-1),('west',0,-1,2,1,1,-1),('up',1,1,0,-1,2,-1),('down',1,-1,0,-1,2,1)]:
   if L[2,i]*s>=-1e-6:continue
   P=C+L[:,i]*s/2;A=L[:,j]*u;B2=L[:,k]*v
   side=(abs(A[:2])+abs(B2[:2]))/2
   x,y=np.maximum(0,np.floor((-P[:2]-side)*scale).astype(int));X,Y=np.minimum([W,H],np.ceil((-P[:2]+side)*scale).astype(int))
   if X<=x or Y<=y:continue
   yy,xx=np.ogrid[y:Y,x:X];dx=-(xx+.5)/scale-P[0];dy=-(yy+.5)/scale-P[1]
   det=A[0]*B2[1]-B2[0]*A[1]
   a=(dx*B2[1]-dy*B2[0])/det;b=(dy*A[0]-dx*A[1])/det
   z=P[2]+a*A[2]+b*B2[2];zb=zbuf[y:Y,x:X];ok=(abs(a)<=.5)&(abs(b)<=.5)&(z<zb)
   zb[ok]=z[ok]
   l,t,r,bt=e['faces'][f]['uv']
   col=tex[(t+(b[ok]+.5)*(bt-t)).astype(int),(l+(a[ok]+.5)*(r-l)).astype(int)]
   light=1.22 if e['name'].startswith(('light','gold')) else .77+.36*np.dot(L[:,i]*s/np.linalg.norm(L[:,i]),[.45,.75,-.6])
   pic[y:Y,x:X][ok]=np.clip(col*light,0,255)
 return Image.fromarray(pic)


if __name__=='__main__':
 sheet=Image.new('RGB',(1260,1080))
 for i,(name,tick,yaw) in enumerate([('idle',0,0),('idle',0,-35),('idle',0,150),('walk',0,-48),('swipe',9,-20),('slam',19,-60),('siege_throw',12,-65),('siege_throw',32,-40),('siege_throw',45,-68),('sleep_loop',0,-40),('death',44,-60),('stun',12,-17)]):
  high=name=='siege_throw' and tick>20
  sheet.paste(render(name,tick,yaw,-8,315,360,4 if high else 6,(0,36 if high else 23,-12 if name in ['death','slam','siege_throw'] else 0)),(i%4*315,i//4*360))
 sheet.save('Source/check.png')
 for a in d['animations']:
  result={}
  for i in range(round(20*a['length'])+1):
   for n,c,b,e in scene(a['name'],i):
    h=c[1]-abs(b[1]).sum()/2
    if h<-.2:result[n]=min(result.get(n,0),round(float(h),1))
  print(a['name'],result)

