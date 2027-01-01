from preview import *
from PIL import ImageFont
import subprocess,multiprocessing as mp
font=lambda n: ImageFont.truetype('C:/Windows/Fonts/arialbd.ttf',n)
big,small=font(25),font(15)
def frame(arg):
 i,n,t,duration=arg
 high=n=='siege_throw';yaw=-42
 if n=='idle':yaw=-32+24*np.sin(2*np.pi*t/64)
 if n in ['swipe','stun','alert']:yaw=-12
 z=-17 if n=='death' else -9 if n in ['slam','siege_throw','sleep_loop','sleep_in','wake_up'] else -2
 sc=6.4 if high else 9.5
 pic=render(n,t,yaw,-7,800,600,sc,(0,34 if high else 22,z))
 p=ImageDraw.Draw(pic)
 p.text((25,19),'MOSS THUNDER    /    %02d    /    %s'%(i,n.upper()),fill='#22444a',font=big)
 p.text((774,24),'%0.2f s'%(duration/20),fill='#89462d',font=small,anchor='ra')
 p.rectangle((26,566,774,570),fill='#d5bc99')
 p.rectangle((26,566,26+748*t/duration,570),fill='#974d30')
 return pic.tobytes()
if __name__=='__main__':
 args=[]
 for i,a in enumerate(d['animations'],1):
  n=a['name'];dur=round(a['length']*20)
  for rep in range({'walk':2,'chase':3}.get(n,1)):
   args.extend((i,n,t,dur) for t in range(dur))
  args.extend([(i,n,dur,dur)]*(1 if n.startswith('sleep') else 8))
 with mp.Pool(4) as pool:
  proc=subprocess.Popen(['ffmpeg','-loglevel','error','-y','-f','rawvideo','-pix_fmt','rgb24','-s','800x600','-r','20','-i','-','-c:v','libx264','-crf','16','-pix_fmt','yuv420p','-movflags','+faststart','Moss_Thunder.mp4'],stdin=subprocess.PIPE)
  for data in pool.imap(frame,args):proc.stdin.write(data)
  proc.stdin.close();assert proc.wait()==0
 print(len(args))
