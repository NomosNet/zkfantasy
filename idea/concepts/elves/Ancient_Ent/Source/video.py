from render import *
from PIL import ImageFont
import subprocess
render('',0,22,-6,960,960,10.6,(0,40,0)).save('Ancient_Ent/Preview_Clean.png')
v=subprocess.Popen(['ffmpeg','-loglevel','error','-y','-f','rawvideo','-pix_fmt','rgb24','-s','800x720','-r','20','-i','-','-c:v','libx264','-preset','veryfast','-crf','16','-pix_fmt','yuv420p','-movflags','+faststart','Ancient_Ent/Motions.mp4'],stdin=subprocess.PIPE)
font=ImageFont.truetype('C:/Windows/Fonts/consolab.ttf',22)
for j,(name,yaw,scale) in enumerate([('wake',15,7),('idle',15,7),('walk',50,7),('sweep',12,6.6),('slam',24,6.5),('hurt',24,6.5),('root_cast',24,6.5),('death',35,6.5)]):
 L=round(next(a['length'] for a in d['animations'] if a['name']==name)*20)
 for i in range(L*(2 if name=='walk' else 1)):
  f=max(0,min(1,(i-26)/16)) if name=='death' else 0
  im=render(name,i%L,yaw,-8-17*f,800,720,scale,(0,40-27*f,-6-21*f))
  dr=ImageDraw.Draw(im);dr.text((24,20),'ANCIENT ENT',font=font,fill='#d1e499');dr.text((776,20),f'{j+1:02}   {name.upper()}',font=font,fill='#ffc854',anchor='ra')
  dr.rectangle((24,696,24+752*((i%L)+1)/L,699),fill='#95ac49')
  v.stdin.write(im.tobytes())
for _ in range(18):v.stdin.write(im.tobytes())
v.stdin.close();assert v.wait()==0


