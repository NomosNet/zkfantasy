from preview import *
from pathlib import Path
assert base64.b64decode(d['textures'][0]['source'].split(',')[1])==Path('great_hunt.png').read_bytes()
groups=set()
def visit(g):
 groups.add(g['uuid'])
 for child in g['children']:
  if isinstance(child,dict):visit(child)
visit(d['outliner'][0])
assert len(E)==len(d['elements'])==len(set(e['uuid'] for n,c,b,e in scene()))
for e in E.values():
 for f in e['faces'].values():
  assert all(0<=v<=bound for v,bound in zip(f['uv'],[256,128]*2))
for a in d['animations']:
 assert set(a['animators'])<=groups
 n=a['name'];N=round(a['length']*20)
 if a['loop']=='loop':
  for (_,p,b,_),(_,q,c,_) in zip(scene(n,0),scene(n,N)):
   assert np.allclose(p,q) and np.allclose(b,c),n
 print(n, min(round(float(c[1]-abs(b[1]).sum()/2),3) for t in range(N+1) for _,c,b,_ in scene(n,t)))
for a,b in [('sleep_in','sleep'),('sleep','sleep_out'),('sleep_out','idle'),('idle','sleep_in')]:
 end=next(round(20*x['length']) for x in d['animations'] if x['name']==a)
 for (g,p,B,_),(_,r,C,_) in zip(scene(a,end),scene(b,0)):
  assert np.allclose(p,r) and np.allclose(B,C),(a,b,g)
 print(a,b,'OK')
