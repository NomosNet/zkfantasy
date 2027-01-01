from preview import *
from PIL import ImageFont
import subprocess
W,H=960,640
p=subprocess.Popen(['ffmpeg','-loglevel','error','-y','-f','rawvideo','-pix_fmt','rgb24','-s','960x640','-r','20','-i','-','-c:v','libx264','-preset','fast','-crf','16','-pix_fmt','yuv420p','-movflags','+faststart','Motions.mp4'],stdin=subprocess.PIPE)
y,x=np.ogrid[:H,:W]
bg=np.clip(1-((x-480)/690)**2-((y-280)/530)**2,0,1)
bg=np.array([17,28,44])+bg[:,:,None]*[36,51,61]
font=ImageFont.truetype('C:/Windows/Fonts/arialbd.ttf',21)
for i,a in enumerate(d['animations']):
 n=a['name'];N=round(a['length']*20)
 repeats=[1,3,4,5,2,2,2,3,1,1][i]
 for j in range(N*repeats+(22 if n=='death' else 0)):
  t=min(j,N) if n=='death' else j%N
  yaw=[-10-j*1.35,-68,-53,-75,-69,-62,-75,-35,-67,-55][i]
  lift=10*max(0,1-((t-9)/5)**2) if n=='jump' else 0
  pic=np.asarray(render(n,t,yaw,-7,W,H,10,(0,24-lift,-6)))
  shadow=1-.5*np.exp(-((x-520)/176)**2-((y-564)/22)**2)/(1+lift*.2)
  out=Image.fromarray(np.where(np.all(pic==[26,39,55],axis=2)[:,:,None],bg*shadow[:,:,None],pic).astype('uint8'))
  if i==0 and j==30:out.save('Preview.png')
  dr=ImageDraw.Draw(out)
  dr.text((36,30),'ЗВЕЗДОРОГ',font=font,fill='#ffdc8a')
  dr.text((924,30),f'{i+1:02}   /   '+n.upper(),font=font,fill='#caf2df',anchor='ra')
  dr.rectangle((36,603,924,605),fill='#495669')
  dr.rectangle((36,603,36+888*t/N,605),fill='#a0e8bc')
  p.stdin.write(out.tobytes())
p.stdin.close()
assert p.wait()==0

