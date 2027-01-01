from preview import *
from collections import Counter
import math
for a in d['animations']:
 for u,v in a['animators'].items():
  keys=v['keyframes']
  assert len(keys)==len(set((p['channel'],p['time']) for p in keys))
  assert all(0<=p['time']<=a['length'] for p in keys)
  assert all(math.isfinite(float(x)) for p in keys for x in p['data_points'][0].values())
 report={};error=0
 for t in range(round(20*a['length'])+1):
  items=scene(a['name'],t)
  for q in [-1,1]:
   hand=next(c for n,c,b,e in items if n=='driver'+str(q) and e['name'].startswith('green'))
   end=next(c+b[:,2]/2 for n,c,b,e in items if n=='rein'+str(q))
   error=max(error,np.linalg.norm(hand-end))
  for n,c,b,e in items:
   low=c[1]-abs(b[1]).sum()/2
   if low<-.1:report[n]=min(report.get(n,0),round(float(low),2))
 print(a['name'],report,round(float(error),4));assert error<.12 and not report
assert len(E)==len(d['elements'])
assert all(0<=v<=256 for e in E.values() for f in e['faces'].values() for v in f['uv'])
assert open('silkstep_lite.png','rb').read()==base64.b64decode(d['textures'][0]['source'].split(',')[1])
