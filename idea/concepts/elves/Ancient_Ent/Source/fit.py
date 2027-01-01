from render import *
d.clear();d.update(json.load(open('Ancient_Ent/Source/rebuilt/Ancient_Ent_Clean.bbmodel')));E.clear();E.update({e['uuid']:e for e in d['elements']})
for a in d['animations']:
 name=a['name'];tr=next(b['keyframes'] for b in a['animators'].values() if b['name']=='pelvis')
 import uuid
 old=json.loads(json.dumps(tr)); lows=[min(c[1]-abs(b[1]).sum()/2 for n,c,b,e in scene(name,j)) for j in range(round(20*a["length"])+1)]
 for i in range(round(20*a['length'])+1):
  low=lows[i]
  if name!='walk' and name!='death' or low<0:
   p={axis:str(round(float(np.interp(i,[k['time']*20 for k in old],[float(k['data_points'][0][axis]) for k in old]))-(low if axis=='y' else 0),4)) for axis in 'xyz'}
   for k in tr:
    if k['time']==i/20:k['data_points']=[p];break
   else:tr.append(dict(channel='position',time=i/20,uuid=str(uuid.uuid4()),data_points=[p],interpolation='linear',color=-1))
   tr.sort(key=lambda k:k['time'])
 if name=='death':
  tr=next(b['keyframes'] for b in a['animators'].values() if b['name']=='trunk')
  for i,y in [(0,0),(39,0),(41,-2.85),(56,-2.85)]:
   tr.append(dict(channel='position',time=i/20,uuid=str(uuid.uuid4()),data_points=[dict(x='0',y=str(y),z='0')],interpolation='linear',color=-1))
open('Ancient_Ent/Source/rebuilt/Ancient_Ent_Clean.bbmodel','w').write(json.dumps(d,separators=(',',':')))




