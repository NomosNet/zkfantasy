from preview import *
from PIL import ImageFont
import subprocess
W,H=960,640
p=subprocess.Popen(['ffmpeg','-loglevel','error','-y','-f','rawvideo','-pix_fmt','rgb24','-s','960x640','-r','20','-i','-','-c:v','libx264','-preset','fast','-crf','16','-pix_fmt','yuv420p','-movflags','+faststart','Motions.mp4'],stdin=subprocess.PIPE)
y,x=np.ogrid[:H,:W]
bg=np.clip((1-((x-480)/680)**2-((y-280)/530)**2),0,1)
bg=np.array([19,22,44])+bg[:,:,None]*[47,52,66]
bg*=1-.47*np.exp(-((x-455)/200)**2-((y-526)/24)**2)[:,:,None]
font=ImageFont.truetype('C:/Windows/Fonts/arialbd.ttf',21)
for i,a in enumerate(d['animations']):
 n=a['name'];N=round(a['length']*20)
 for j in range(N*[1,2,3,1,3,1,2,2,3,1,1,1,1][i]+(10 if i==9 else 0)):
  t=j%N if i!=9 else min(j,N)
  yaw=[-43-j*.54,-65,-70,-35,-35,-35,-54,-64,-45,-66,-44,-44,-44][i]
  pic=np.asarray(render(n,t,yaw,-12,W,H,14,(0,14,2)) if i>=10 else render(n,t,yaw,-9,W,H,13,(0,15,5)))
  out=Image.fromarray(np.where(np.all(pic==[26,39,55],axis=2)[:,:,None],bg,pic).astype('uint8'))
  if i==0 and j==12:out.save('Preview.png')
  if n=='sleep' and j==50:out.save('Sleep.png')
  dr=ImageDraw.Draw(out)
  dr.text((36,32),'LUNAR CHIMERA',font=font,fill='#e8ca85')
  dr.text((924,32),f'{i+1:02}   /   '+n.upper(),font=font,fill='#e6dffb',anchor='ra')
  dr.rectangle((36,603,924,605),fill='#494a69')
  dr.rectangle((36,603,36+888*t/N,605),fill='#cf9eff')
  p.stdin.write(out.tobytes())
p.stdin.close()
assert p.wait()==0
