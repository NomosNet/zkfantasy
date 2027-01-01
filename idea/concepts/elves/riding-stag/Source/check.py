from preview import *
sheet=Image.new('RGB',(1260,1080))
for i,(name,tick) in enumerate([('idle',0),('walk',6),('trot',5),('gallop',4),('gallop',9),('jump',8),('attack_antlers',9),('attack_antlers',12),('graze',20),('death',6),('death',11),('death',20)]):
 sheet.paste(render(name,tick,-68,-8,420,270,5,(0,23,-7)),(i%3*420,i//3*270))
sheet.save('Source/check.png')
for a in d['animations']:
 result={}
 for i in range(round(20*a['length'])+1):
  for n,c,b,e in scene(a['name'],i):
   h=c[1]-abs(b[1]).sum()/2
   if h<-.2:result[n]=min(result.get(n,0),round(float(h),1))
 print(a['name'],result)
