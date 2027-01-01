from preview import *
pic=Image.new('RGB',(1200,690))
for i,(n,t,y) in enumerate([('idle',0,-20),('throw',5,55),('throw',8,55),('dance',20,0),('dance',40,-20),('dance',66,-35),('web',12,-65),('run',3,-35),('death',32,-35)]):
 pic.paste(render(n,t,y,-9,400,230,8,(0,34,0)),(i%3*400,i//3*230))
pic.save('crew.png')
render('idle',0,-32,-14,1200,800,12.5,(0,20,0)).save('preview.png')
