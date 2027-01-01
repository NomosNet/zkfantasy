from preview import *
from PIL import ImageFont
import subprocess,multiprocessing as mp
font=ImageFont.truetype('C:/Windows/Fonts/arialbd.ttf',21)
labels=['Покой','Шаг','Бег','Паутина','Дротики','Попадание','Гибель','Танец и салют']
def frame(args):
 i,t,total=args
 n=d['animations'][i]['name']
 zoom=np.clip((t-36)/18,0,1) if i==7 else 0
 yaw=[-35+30*np.sin(t*np.pi/24),-46,-65,-43,48,-15,-30,-7][i]
 z=-20 if i in (3,4) else 0
 sc=(7.1 if i in (3,4) else 8.3)-zoom*3.1
 pic=render(n,t,yaw,-11,800,600,sc,(0,21+zoom*21,z))
 p=ImageDraw.Draw(pic)
 p.text((26,20),'SILKSTEP LITE    /    0%d    %s'%(i+1,labels[i]),fill='#ffcb86',font=font)
 p.text((774,20),n,fill='#98e8e0',font=font,anchor='ra')
 p.rectangle((26,566,774,570),fill='#384568')
 p.rectangle((26,566,26+748*t/total,570),fill='#ffbc67')
 return pic.tobytes()
if __name__=='__main__':
 args=[]
 for i,a in enumerate(d['animations']):
  dur=round(20*a['length'])
  for _ in range({1:3,2:4,5:2}.get(i,1)):args.extend((i,t,dur) for t in range(dur))
  args.extend([(i,dur,dur)]*(16 if i==6 else 5))
 with mp.Pool(4) as pool:
  proc=subprocess.Popen(['ffmpeg','-loglevel','error','-y','-f','rawvideo','-pix_fmt','rgb24','-s','800x600','-r','20','-i','-','-c:v','libx264','-crf','16','-pix_fmt','yuv420p','-movflags','+faststart','Silkstep_Lite.mp4'],stdin=subprocess.PIPE)
  for data in pool.imap(frame,args):proc.stdin.write(data)
  proc.stdin.close();assert proc.wait()==0
 print(len(args))
