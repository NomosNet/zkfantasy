// All angles start at twelve o'clock. Only the ornaments move.
const seals={
 elf:['Звёздная карта','По наклонным орбитам идут звёзды с короткими хвостами.'],
 human:['Солнечный витраж','Свет переходит от лепестка к лепестку, как в окне собора.'],
 demon:['Пасть бездны','Рога сходятся к центру, между зубцами поднимаются угли.'],
 undead:['Врата склепа','Над костяной аркой плывут огни, по бокам качаются цепи.'],
 atlantean:['Прилив','Три гребня волн перекатываются навстречу друг другу.'],
 beastfolk:['Древо стаи','На ветвях рогов раскрываются листья. По корням бежит свет.'],
 orc:['Громовой узел','По ломаным граням печати перескакивают разряды.'],
 dwarf:['Часовой затвор','Зубчатые венцы вращаются навстречу друг другу, поршни двигаются в такт.']
}
function trace(points,c,close=false){
 for(let i=1;i<points.length;i++)line(...points[i-1],...points[i],c)
 if(close)line(...points.at(-1),...points[0],c)
}
function plate(points,edge,fill){
 if(fill){
  let ys=points.map(p=>p[1])
  for(let y=Math.ceil(Math.min(...ys));y<Math.max(...ys);y++){
   let xs=[]
   for(let i=0;i<points.length;i++){
    let [x1,y1]=points[i],[x2,y2]=points[(i+1)%points.length]
    if((y1>y)!==(y2>y))xs.push(x1+(x2-x1)*(y-y1)/(y2-y1))
   }
   xs.sort((a,b)=>a-b)
   for(let i=1;i<xs.length;i+=2)box(xs[i-1],y,Math.max(1,round(xs[i]-xs[i-1])),1,fill)
  }
 }
 trace(points,edge,true)
}
function polar(r,b,x=160,y=128){return [x+r*Math.sin(b),y-r*Math.cos(b)]}
function cycle(n,fn){for(let j=0;j<n;j++)fn(j*tau/n,j)}
function polygon(n,r,phase,c,x=160,y=128,fill){
 let pts=[];cycle(n,b=>pts.push(polar(r,b+phase,x,y)));plate(pts,c,fill)
}
function diamond(x,y,w,h,c,fill){plate([[x,y-h],[x+w,y],[x,y+h],[x-w,y]],c,fill)}
function seal(t,f,c){
 const key=race.key,dim=c+'72',bright='#fff8e4',pulse=Math.sin(t*2.7),v=t+f*1.6
 const band=k=>[...seq].some(n=>tier(n-1)===k)?bright:[c,'#67e7e1','#ffb64b'][k]
 const path=(b,...coords)=>coords.map(([r,d])=>polar(r,b+d))
 const sides=fn=>{for(let sign of [-1,1])fn((x,y)=>[160+x*sign,128+y],sign)}
 switch(key){
 case 'elf':
  ring(160,128,113,dim);ring(160,128,110,c)
  cycle(8,(b,i)=>{
   let r=i%2?124:108
   plate(path(b,[75,-.26],[r,0],[75,.26],[89,0]),c,'#35285e80')
   star(...polar(r,b),i%2?4:2,bright)
  })
  for(let k=0;k<3;k++){
   let tilt=k*tau/3+.16*Math.sin(v*.5),point=b=>{
    let x=101*Math.cos(b),y=40*Math.sin(b)
    return [160+x*Math.cos(tilt)-y*Math.sin(tilt),128+x*Math.sin(tilt)+y*Math.cos(tilt)]
   }
   trace(Array.from({length:145},(_,i)=>point(i*tau/144)),dim)
   for(let i=1;i<=6;i++)box(...point(v*.72+k-i*.055),1,1,c)
   star(...point(v*.72+k),3,bright)
   ring(160,128,[99,67,36][k],band(k)+'aa')
  }
  cycle(24,(b,i)=>star(...polar(106,b+v*.046),i%3?1:2,c))
  break
 case 'human':
  ring(160,128,100,c);ring(160,128,97,dim)
  cycle(16,(b,i)=>{
   let light=Math.pow(Math.max(0,Math.cos(b-v*.85)),4)
   let r=i%2?109:121
   plate(path(b,[80,-.18],[r,0],[80,.18],[66,0]),c,light>.55?'#af662e':'#542e25')
   plate(path(b,[39,0],[66,-.19],[88,0],[66,.19]),light>.4?bright:c,light>.55?'#884433':'#352139')
   line(...polar(76,b),...polar(r-5,b),light>.4?bright:'#ffac46')
   if(i%2)star(...polar(98,b),2,bright)
  })
  cycle(8,b=>{ring(...polar(34,b),19,band(1)+'99');star(...polar(53,b),2,c)})
  polygon(8,35,0,band(2));polygon(8,31,0,dim)
  break
 case 'demon':
  for(let k=0;k<3;k++){
   let r=[103,68,37][k]
   polygon(3,r+.5*pulse,Math.PI,band(k))
   polygon(3,r,0,c+'90')
  }
  sides((p,s)=>{
   let bite=4*pulse+10*f
   plate([p(41,81),p(107,46),p(131,-18),p(120,-80),p(85-bite,-117),p(100,-65),p(89,-18),p(61,26)],c,'#481428')
   trace([p(39,81),p(97,36),p(116,-24),p(108,-69)],'#ff5728')
   for(let j=0;j<4;j++){
    let y=j*28-56,x=93-Math.abs(j-1)*10
    plate([p(x,y),p(x+13,y+15),p(x-24-bite,y+30)],'#ff7743','#861e2a')
   }
   trace([p(0,-95),p(38,-74),p(67,-99),p(53,-46),p(0,87),p(92,109),p(69,62)],c)
   for(let j=0;j<14;j++){
    let h=(v*32+j*31)%190
    box(...p(93+20*Math.sin(j*3.1+s+h/25),93-h),2,2,j%2?'#ff6023':'#ffd171')
   }
  })
  break
 case 'undead':
  for(let k=0;k<3;k++){
   let r=[99,67,36][k]
   sides(p=>{
    trace([p(0,-r),p(r*.63,-r*.64),p(r*.86,-r*.23),p(r*.86,r*.72),p(0,r)],band(k))
    trace([p(0,-r+6),p(r*.63-5,-r*.64+4),p(r*.86-5,-r*.23+3),p(r*.86-5,r*.72-4),p(0,r-6)],dim)
   })
  }
  sides((p,s)=>{
   plate([p(82,88),p(82,-58),p(97,-90),p(111,-58),p(111,88)],c,'#142d35')
   for(let j of [-55,-48,54,60,78])line(...p(79,j),...p(114,j),c)
   for(let j=0;j<10;j++){
    let [x,y]=p(113+Math.sin(t*1.6+s)*j*1.2,-48+j*13)
    diamond(x,y,j%2?3:5,8,c)
   }
   for(let j=0;j<5;j++){
    let h=(t*20+j*41)%186
    let [x,y]=p(48+14*Math.sin(h*.07+j+s),86-h)
    diamond(x,y,3,6,'#3deba9','#226657');star(x,y+1,1,bright)
   }
   trace([p(0,-112),p(52,-87),p(84,-50)],c)
   for(let j=0;j<4;j++)diamond(...p(25+j*15,-98+j*9),4,7,c,'#102133')
  })
  break
 case 'atlantean':
  for(let k=0;k<3;k++){
   let r=[99,67,36][k],n=[8,6,4][k],phase=v*(k===1?-.31:.22)
   const wave=(b,d)=>polar(r+d+7*Math.sin(n*(b-phase))+3*Math.sin(n*2*(b-phase)),b)
   for(let d of [-4,0,3])trace(Array.from({length:241},(_,j)=>wave(j*tau/240,d)),d===0?band(k):dim)
   cycle(n,b=>{
    let a=b+phase+.95/n
    let pts=Array.from({length:36},(_,j)=>polar(r+12+(11-j*.28)*Math.cos(j*.19),a+(11-j*.28)*Math.sin(j*.19)/r))
    trace(pts,k===0?'#ceffff':band(k));ring(...pts.at(-1),2,c)
   })
  }
  cycle(18,(b,i)=>ring(...polar(116+6*Math.sin(t*1.5+i),b+t*.08),1+i%3,'#b3faff'))
  break
 case 'beastfolk':
  sides((p,s)=>{
   const wood=(points,w)=>{
    for(let i=-w;i<=w;i++)trace(points.map(([x,y])=>p(x+i,y)),Math.abs(i)===w?c:'#556534')
   }
   wood([[0,102],[46,70],[86,42],[113,-18],[117,-66],[99,-103]],3)
   wood([[0,65],[34,52],[64,12],[71,-54],[52,-81]],2)
   wood([[0,36],[32,13],[22,-23],[0,-36]],1)
   for(let j=0;j<4;j++){
    let x=[83,104,116,112][j],y=43-j*34
    wood([[x,y],[x+21,y-20],[x+27,y-49]],1)
    wood([[x,y],[x-17,y-18],[x-23,y-43]],1)
    for(let d of [-1,1]){
     let u=x+d*23,h=y-38+3*Math.sin(t*1.7+j*s),w=6+2*Math.sin(t+j)
     plate([p(u,h),p(u+d*w,h-8),p(u+d*10,h-19),p(u-d*2,h-12)],c,'#557527')
    }
   }
   trace([p(0,-97),p(28,-74),p(51,-63),p(67,-36)],c)
   for(let j=0;j<3;j++){
    let y=84+j*9
    trace([p(0,68+j*12),p(40,y),p(72+j*9,y-14),p(101+j*9,y-9)],band(1)+'aa')
   }
   let u=(v*.35)%1;star(...p(110*Math.sin(u*1.9),98-u*175),3,bright)
  })
  cycle(4,b=>diamond(...polar(36,b),4,6,band(2),'#344621'))
  break
 case 'orc':
  for(let k=0;k<3;k++){
   let r=[99,67,36][k],a=k===1?0:Math.PI/4
   polygon(4,r*1.14,a,band(k));polygon(4,r*1.07,a,c+'a0')
   cycle(4,b=>{
    let p=b+a
    plate(path(p,[r*.78,-.46],[r*1.25,0],[r*.9,.27],[r,.03]),c,'#364c96')
   })
  }
  cycle(4,(b,j)=>{
   let n=Math.floor(t*1.6+f),hot=(n%4)===j
   let points=path(b,[48,0],[88,-.39],[82,-.18],[124,-.56],[84,-.63],[93,-.82],[46,-.38])
   plate(points,hot?bright:c,hot?'#5288da':'#233770')
   if(hot)for(let k=0;k<2;k++){
    let a=b-.55+k*.24
    trace(Array.from({length:12},(_,i)=>polar(42+i*7,a+.085*Math.sin(2.4*i+n*24+t*18))),bright)
   }
  })
  break
 }
}
function workshop(t){
 g.drawImage(bg,0,0)
 let age=start?t-start:0,v=t*.00018+Math.sin(Math.PI*Math.min(age,1600)/1600)*.38
 for(let k=0;k<2;k++){
  let r=k?75:105,n=k?16:24,a=k?-v*1.5:v,pts=[]
  cycle(n,b=>{for(let [dr,d] of [[0,0],[10,.12],[10,.57],[0,.69]])pts.push(polar(r+dr,b+a+tau*d/n))})
  plate(pts,ink,k?'#653c28':'#412d2c')
  ring(160,128,r-9,'#ffd092')
  cycle(n/2,b=>{let [x,y]=polar(r-5,b+a);ring(x,y,3,'#211821');box(x-1,y-1,2,2,ink)})
 }
 polygon(12,61,Math.PI/12,ink,160,128,'#121826')
 for(let s of [-1,1]){
  let x=160+s*(117+8*Math.sin(v*16))
  box(x-6,99,13,58,'#aa6340');box(x-3,99,3,58,ink)
  for(let y of [86,154])for(let j=0;j<4;j++)box(x-10,y+j*4,21,3,ink)
 }
 let size=84+21*Math.sin(Math.PI*Math.min(1,age/1600))
 if(images[id].naturalWidth)g.drawImage(images[id],160-size/2,128-size/2,size,size)
 if(age>1600)reset()
}
