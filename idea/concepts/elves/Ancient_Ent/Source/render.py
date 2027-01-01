from PIL import Image,ImageDraw
import json,numpy as np,base64,io
from scipy.spatial.transform import Rotation
d=json.load(open('Ancient_Ent/Ancient_Ent_Clean.bbmodel'))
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
 pic=np.zeros((H,W,3),np.uint8);pic[:]=[26,39,55]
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
   light=1.1 if e['name'].startswith(('light','gold')) else .77+.36*np.dot(L[:,i]*s/np.linalg.norm(L[:,i]),[.45,.75,-.6])
   pic[y:Y,x:X][ok]=np.clip(col*light,0,255)
 return Image.fromarray(pic)
if __name__=='__main__':
 sheet=Image.new('RGB',(1140,1140))
 for i,(name,tick,yaw,pitch) in enumerate([('',0,0,0),('',0,30,8),('walk',6,70,6),('slam',15,10,5),('slam',20,30,8),('sweep',12,10,10),('death',8,20,5),('death',22,25,5),('death',56,60,25)]):
  sheet.paste(render(name,tick,yaw,pitch,scale=3.7,center=(0,18,-28) if i==8 else (0,40,-5)),(i%3*380,i//3*380))
 sheet.save('check_clean.png')
 for a in d['animations']:
  result={}
  for i in range(round(20*a['length'])+1):
   for n,c,b,e in scene(a['name'],i):
    h=c[1]-abs(b[1]).sum()/2
    if h<-.2:result[n]=min(result.get(n,0),round(float(h),1))
  print(a['name'],result)


