from preview import *
from PIL import ImageFont
import subprocess
W,H=960,640
p=subprocess.Popen(['ffmpeg','-loglevel','error','-y','-f','rawvideo','-pix_fmt','rgb24','-s','960x640','-r','20','-i','-','-c:v','libx264','-preset','fast','-crf','16','-pix_fmt','yuv420p','-movflags','+faststart','Motions.mp4'],stdin=subprocess.PIPE)
y,x=np.ogrid[:H,:W]
bg=np.clip((1-((x-480)/680)**2-((y-280)/530)**2),0,1)
bg=np.array([19,22,44])+bg[:,:,None]*[47,52,66]
bg*=1-.47*np.exp(-((x-501)/200)**2-((y-560)/24)**2)[:,:,None]
font=ImageFont.truetype('C:/Windows/Fonts/arialbd.ttf',21)
for i,a in enumerate(d['animations']):
 n=a['name'];N=round(a['length']*20)

 repeats=[1,1,3,5,2,2,1,1,1,1][i]
 for j in range(N*repeats+(12 if i in (1,6) else 0)):
  t=min(j,N) if i in (1,6) else j%N
  yaw=[-15-j*.85,-66,-63,-74,-61,-45,-65,-55,-55,-55][i]
  pic=np.asarray(render(n,t,yaw,-8,W,H,9.6,(0,25,-7 if i>=3 else -3)))
  out=Image.fromarray(np.where(np.all(pic==[26,39,55],axis=2)[:,:,None],bg,pic).astype('uint8'))
  if i==0 and j==28:out.save('Preview.png')
  if i==8 and j==50:out.save("Sleep.png")
  dr=ImageDraw.Draw(out)
  dr.text((36,32),'GREAT HUNT',font=font,fill='#ffdf86')
  dr.text((924,32),f'{i+1:02}   /   '+n.upper(),font=font,fill='#c0ffde',anchor='ra')
  dr.rectangle((36,603,924,605),fill='#494a69')
  dr.rectangle((36,603,36+888*t/N,605),fill='#9effce')
  p.stdin.write(out.tobytes())
p.stdin.close()
assert p.wait()==0
