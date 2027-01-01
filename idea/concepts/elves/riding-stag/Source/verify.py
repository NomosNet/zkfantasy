from preview import *
from pathlib import Path
assert base64.b64decode(d['textures'][0]['source'].split(',')[1])==Path('riding_stag.png').read_bytes()
ids=set()
def check(g):
 assert g['uuid'] not in ids
 ids.add(g['uuid'])
 for child in g['children']:
  if isinstance(child,dict):check(child)
  else:assert child in E
check(d['outliner'][0])
for el in E.values():
 for face in el['faces'].values():
  assert face['texture']==0 and all(0<=v<=limit for v,limit in zip(face['uv'],[256,128]*2))
for a in d['animations']:
 assert set(a['animators'])<=ids
 for bone in a['animators'].values():
  for ch in ['rotation','position','scale']:
   seq=[k for k in bone['keyframes'] if k['channel']==ch]
   if seq and a['loop']=='loop':
    assert seq[0]['data_points']==seq[-1]['data_points'],(a['name'],bone['name'],ch)
print('OK',len(ids),len(E),len(d['animations']))
