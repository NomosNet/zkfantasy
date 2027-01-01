// Pixel renderer: orthographic projection and per-pixel depth, no external dependencies.
const spellStage=(()=>{
const {sin,cos,PI,sqrt,abs,floor,min,max}=Math,T=2*PI
const add=(a,b)=>a.map((v,i)=>v+b[i]),sub=(a,b)=>a.map((v,i)=>v-b[i]),mul=(a,m)=>a.map(v=>v*m)
const cross=([x,y,z],[i,j,k])=>[y*k-z*j,z*i-x*k,x*j-y*i],unit=a=>mul(a,1/(Math.hypot(...a)||1))
const at=(x,y,z=0)=>[x,y,z],up=at(0,1),side=at(1,0),front=at(0,0,1),O=at(0,0)
const around=(r,a,y=0)=>[r*cos(a),y,r*sin(a)]
const each=(n,fn)=>{for(let i=0;i<n;i++)fn(i,T*i/n)}
const clamp=x=>max(0,min(1,x)),ease=x=>clamp(x)**2*(3-2*clamp(x))
let W=320,H=256,Z=new Float32Array(W*H),pixels=new Uint32Array(W*H),yaw,pitch,scale
function project([x,y,z]){
 const a=x*cos(yaw)-z*sin(yaw),b=x*sin(yaw)+z*cos(yaw)
 return [160+scale*a,128-scale*(y*cos(pitch)-b*sin(pitch)),b*cos(pitch)+y*sin(pitch)]
}
function shade(c,h){
 return (255<<24)|min(255,roundColor((c>>16)*h))|(min(255,roundColor(((c>>8)&255)*h))<<8)|(min(255,roundColor((c&255)*h))<<16)
}
const roundColor=v=>(v+.5)|0
function tri(a,b,c,col){
 let x=b[0]-a[0],y=b[1]-a[1],u=c[0]-a[0],v=c[1]-a[1],d=x*v-y*u
 if(abs(d)<.001)return
 const x0=max(0,Math.ceil(min(a[0],b[0],c[0]))),x1=min(W-1,floor(max(a[0],b[0],c[0])))
 const y0=max(0,Math.ceil(min(a[1],b[1],c[1]))),y1=min(H-1,floor(max(a[1],b[1],c[1])))
 for(let j=y0;j<=y1;j++)for(let i=x0;i<=x1;i++){
  const p=((i-a[0])*v-(j-a[1])*u)/d,q=((j-a[1])*x-(i-a[0])*y)/d
  if(p<-.00001||q<-.00001||p+q>1.00001)continue
  const depth=a[2]+p*(b[2]-a[2])+q*(c[2]-a[2]),k=j*W+i
  if(depth>Z[k]){Z[k]=depth;pixels[k]=col}
 }
}
let exporter,wearable=false
function face(c,...pts){
 const n=unit(cross(sub(pts[1],pts[0]),sub(pts[2],pts[0])))
 const h=c===white?1:.62+.5*abs(n[1])+.13*n[0]-.07*n[2]
 const color=shade(c,h)
 if(exporter){exporter(color,pts);return}
 const p=pts.map(project)
 for(let i=2;i<p.length;i++)tri(p[0],p[i-1],p[i],color)
}
function basis(axis){
 const w=unit(axis),a=unit(cross(w,abs(w[1])>.95?front:up))
 return [a,cross(w,a)]
}
function rod(a,b,r,c,end=r,n=6){
 if(Math.hypot(...sub(b,a))<.001)return
 const [u,v]=basis(sub(b,a)),base=[],cap=[]
 each(n,(i,t)=>{let d=add(mul(u,cos(t)),mul(v,sin(t)))
  base.push(add(a,mul(d,r)));cap.push(add(b,mul(d,end)))})
 if(r)face(c,...base);if(end)face(c,...cap.reverse())
 cap.reverse()
 each(n,i=>{let j=(i+1)%n
  if(!end)face(c,base[i],base[j],b)
  else if(!r)face(c,cap[i],cap[j],a)
  else face(c,base[i],base[j],cap[j],cap[i])})
}
function cube(p,w,h,d,c,a=0){
 const u=around(w/2,a),v=around(d/2,a+PI/2),y=mul(up,h/2)
 const corner=(i,j,k)=>add(p,add(mul(u,i),add(mul(v,j),mul(y,k))))
 for(let s of [-1,1]){
  face(c,corner(s,1,1),corner(s,-1,1),corner(s,-1,-1),corner(s,1,-1))
  face(c,corner(1,s,1),corner(-1,s,1),corner(-1,s,-1),corner(1,s,-1))
  face(c,corner(1,1,s),corner(-1,1,s),corner(-1,-1,s),corner(1,-1,s))
 }
}
function gem(p,r,c,h=r*1.35,axis=up){
 for(let s of [-1,1])rod(p,add(p,mul(axis,s*h)),r,c,0,5)
}
function loop(p,r,c,w=.065,axis=up,n=20,offset=0,part=1){
 const [a,b]=basis(axis),point=t=>add(p,add(mul(a,r*cos(t)),mul(b,r*sin(t))))
 let q=point(offset)
 for(let i=1;i<=n;i++){let e=point(offset+T*i*part/n);rod(q,e,w,c,w,4);q=e}
}
function spark(p,r,c){
 gem(p,r*.35,c,r);gem(p,r*.26,c,r*.76,side);gem(p,r*.23,white,r*.65,front)
}
function trail(a,b,r,c,k=0){
 let q=a
 each(9,(i,t)=>{let p=add(a,mul(sub(b,a),(i+1)/9))
 if(i<8)p=add(p,[sin(t*3+k)*.27,cos(t*4+k)*.24,sin(t*2-k)*.28])
 rod(q,p,r,c);q=p})
}
const white=0xfffbea,gold=0xffbb46,iron=0x9caec9,dark=0x35354a,bone=0xffe6ba,red=0xff3429,fire=0xff831e,green=0x69ffc2,wood=0x9d5435,blue=0x39ccff
const colors=[0xbf8aff,0xffcf56,0xff442a,green,blue,0xa7de46,0x709bff,0xd78b50]
function shield(p,c,r=1){
 cube(p,1.7*r,1.9*r,.32*r,c)
 for(let s of [-1,1]){
  cube(add(p,at(s*.82*r,0)),.15*r,2*r,.42*r,gold)
  rod(add(p,at(s*.82*r,-.93*r)),add(p,at(0,-1.34*r)),.12*r,gold)
 }
 cube(add(p,at(0,.92*r)),1.8*r,.15*r,.42*r,gold)
 gem(add(p,at(0,0,.26*r)),.35*r,white,.6*r)
}
function skull(p,r=1){
 cube(p,1.45*r,1.25*r,r,bone)
 for(let s of [-1,1])cube(add(p,at(.34*s*r,0,.51*r)),.36*r,.33*r,.1*r,dark)
 each(3,i=>cube(add(p,at((i-1)*r*.35,-.73*r,.23*r)),r*.27,r*.42,r*.46,bone))
}
function person(p,c,h=1,ghost=false){
 if(wearable)return
 const q=(x,y,z=0)=>add(p,mul(at(x,y,z),h))
 cube(q(0,0),h,1.45*h,.63*h,c)
 if(ghost)skull(q(0,1.21),.64*h)
 else cube(q(0,1.22),h*.91,h*.91,h*.91,c)
 for(let s of [-1,1]){
  cube(q(s*.29,-1.16),.41*h,h,.52*h,c)
  cube(q(s*.7,.04),.32*h,h*1.24,.52*h,c)
  if(!ghost)cube(q(s*.2,1.24,.47),.13*h,.14*h,.06*h,white)
 }
}
function wing(p,s,r,a,c){
 each(6,i=>{
 const d=at(s*(.55+i*.28)*r,(1.9-i*.39+a)*r,-.22*i*r)
 const b=add(p,d)
 rod(add(p,at(.17*i*s*r,0)),b,r*.24,c,.05,4)
 rod(b,add(b,at(s*.43*r,.42*r)),.12*r,gold,0)
 })
}
function paw(p,r,c,a=0){
 cube(p,r*.82,.21*r,.75*r,c,a)
 each(4,(i)=>cube(add(p,around(.57*r,a+.72+i*.55)),.22*r,.19*r,.33*r,c,a))
}
function flame(p,h,t,c=fire){
 const q=add(p,at(.13*sin(t),h*.5))
 rod(p,q,.32,c,.24,5);rod(q,add(p,at(.23*cos(t),h)),.26,gold,0,4)
}
function model(key,p,C){
 const t=p*T,S=sin(t),B=sin(PI*p),a=2*p-1,ground=at(0,-1.9),u=ease(p*1.6),X=at(a*3,0)
 const burst=(q,r,c,n=12)=>each(n,(i,b)=>gem(add(q,around(r,b,.35*sin(i*7+t))),.11+i%3*.045,c))
 const cone=(q,r,h,c)=>rod(q,add(q,at(0,h)),r,c,0)
 const mark=(q,r,c)=>{loop(q,r,c,.085,front,3,t);gem(q,r*.35,c)}
 const shard=(q,b,r,c)=>rod(q,add(q,around(r,b,r*.44)),.21,c,0)
 switch(key){
// Эльфы
case 'polar':{
 const q=at(0,0,2-4*u);spark(q,1.8-.9*u,C);loop(q,.86,C,.065,front,8,t)
 rod(at(0,0,3.8),q,.09,white);burst(q,1.6*B,C,8);break}
case 'dust':
 each(38,(i,b)=>{let h=(p+i*.371)%1;spark(around(.4+i%6*.54,b+t*.14,3-5*h),.12+i%4*.09,i%2?C:white)})
 each(6,i=>paw(at(i-2.5,-2,sin(i)),.54,C));break
case 'orbit':
 person(O,0x8879b9,.9)
 each(2,(i,b)=>{let q=around(2.55,t*2+b,.6*cos(t*2+b))
 gem(q,.55,C);loop(q,.73,white,.05,unit(at(1,S,.6)),8)
 each(8,j=>gem(around(2.55,t*2+b-.1*j,.6*cos(t*2+b-.1*j)),.14-j*.015,C))});break
case 'comet':
 spark(at(-3,-.4),.53,white);gem(X,.84,C,1.2,side)
 each(7,(i,b)=>rod(add(X,[0,.58*sin(b),.58*cos(b)]),at(-3,0),.16,i%2?C:white,0));break
case 'twins':
 for(let s of [-1,1]){let q=at(2.65*s,S*s*.48);spark(q,1,C);loop(q,.8,gold,.06,side,6,t)}
 each(14,i=>{let q=at((i-7)*.38,(i-7)*S*.068,.2*sin(t*3+i));if(p<.74||abs(i-7)>(p-.74)*26)gem(q,.22,white,.28,side)});break
case 'redshift':
 gem(O,.94-.79*p,red);loop(O,3.5*p,red,.16)
 each(6,(i,b)=>{let q=around(1+2.35*u,b);rod(q,add(q,around(.7,b)),.32,fire,0)});break
case 'parallax':
 for(let s of [-1,1]){let q=at(s*1.55+.45*S,.35*abs(S));person(q,s<0?C:blue)
 loop(add(q,at(0,-1.72)),1.1,C,.08,up,6,t)}
 each(7,i=>spark(at(i*.45-1.4,S*.4,.65),.14,white));break
case 'falling':{
 let y=3-4.9*ease((p-.32)*2)
 loop(ground,1+p*1.8,C);spark(at(0,y),1.2,gold)
 each(5,(i,b)=>rod(around(.49,b+t,y),around(.19,b+t,min(3.7,y+2.7)),.18,C,0))
 if(p>.78)burst(ground,(p-.78)*15,gold);break}
case 'guide':
 rod(ground,at(0,.6),.32,gold,.13);spark(at(0,1.35),1.35,white)
 each(3,i=>loop(at(0,1.35),1.1+i*.36,C,.065,unit(around(1,t+i,1)),12))
 each(6,(i,b)=>gem(around(2,b,-1.68+((p*2+i/6)%1)*2),.15,C));break
case 'hunter':{
 const q=at(.65*sin(floor(p*3)*2),-1.3),b=p*3%1
 each(3,(i,d)=>{let v=around(3.3,d,-1.3);gem(v,.47,C);rod(v,around(3.3,d+T/3,-1.3),.08,C)})
 loop(q,.4+b,white,.085);if(b>.48)rod(q,add(q,at(0,4.7)),.35*(1-b),white)
 spark(add(q,at(0,3)),.8,gold);break}
// Люди
case 'word':
 each(2,i=>{let q=at(i*2.7-1.35,i*.5-.3);shield(q,C,.91)
 loop(q,1.3+.36*sin(t-i),white,.065,front,12)})
 each(5,i=>gem(at(i*.46-1,1.88+.3*sin(t+i)),.14,C));break
case 'hands':
 for(let s of [-1,1]){
 let q=at(s*(1.9-B),-1+B*.45)
 cube(q,.6,1.5,1.48,C)
 each(4,i=>rod(add(q,at(0,.5,i*.33-.5)),add(q,at(-s*.36,1.6+.24*sin(i),i*.33-.5)),.15,bone))}
 cube(at(0,1.9),.29,1.34,.32,white);cube(at(0,2),1.1,.29,.32,white)
 loop(O,2.38,C,.06,up,16,t);break
case 'vow':
 for(let s of [-1,1])shield(at(s*2,.4*s*S),s<0?iron:C)
 each(8,i=>loop(at((i-3.5)*.49,(i-3.5)*S*.1),.31,gold,.075,i%2?front:up,8));break
case 'incense':{
 const q=at(S*1.36,-1+.3*abs(S))
 rod(q,add(q,up),.53,gold,1);cone(add(q,up),1,.59,C)
 each(3,(i,b)=>rod(add(q,around(.86,b,1)),at(0,2.9),.055,iron))
 each(14,i=>{let d=(p+i/14)%1;gem(at(q[0]+sin(t+7*d)*d,.48+2.75*d,cos(i)*.45),.09+.18*d,bone)});break}
case 'judgment':
 person(at(0,-.55),iron)
 loop(at(0,1.8+.24*S),1.26,C,.18)
 each(6,(i,b)=>cone(around(1.25,b+t,1.8+.24*S),.18,.66,gold))
 if(p>.68)rod(at(0,3),O,.13,fire);break
case 'bell':{
 let q=at(.69*S,.19);rod(q,at(0,1.83),1.36,gold,.6,12)
 loop(q,1.31,C,.21);gem(at(-S*.5,-.4),.41,wood)
 loop(at(0,2.1),.36,gold,.11,front)
 each(3,i=>loop(at(0,-.7-i*.47),1+2.3*((p*2+i/3)%1),C,.08));break}
case 'threshold':
 for(let s of [-1,1]){cube(at(2.9*s,0),.53,4,.58,gold);spark(at(2.9*s,2.3),.56,white)}
 rod(at(-3,-1.7),at(3,-1.7),.2,C)
 each(11,i=>cone(at(i*.49-2.45,-1.6),.13,.42+2.1*B*B,C));break
case 'pilgrimage':
 each(9,i=>{let b=(p+i/9)%1,q=at(i%2?.54:-.54,-1.3+2*b,3.6-7.2*b)
 cube(q,.53,.12,.87,gold);cube(add(q,at(0,0,.63)),.43,.12,.29,C);spark(add(q,at(0,b*.66)),.18,white)});break
case 'confession':
 person(at(-2,0),iron,.76);person(at(2,0),C,.86)
 each(9,i=>{let d=clamp(p*1.7-i*.06);gem(at(4*d-2,1+1.66*sin(d*PI),sin(i)*.38),.25,d>.9?gold:0x9b3bea)})
 loop(at(2,0),1.64,C,.08,front);break
case 'liturgy':
 person(at(0,-.5),bone,.82);loop(at(0,1.53),1,C,.12)
 for(let s of [-1,1])wing(at(.49*s,0),s,1.29,.62*S,white)
 each(8,(i,b)=>gem(around(2.65,b+t*.3,-1.6+.44*sin(t+i)),.18,gold));break
// Демоны
case 'ember':
 gem(at(3-6*u,0),.82,dark);each(7,(i,b)=>flame(add(at(3-6*u,0),around(.55,b)),.55+.33*sin(t+i),t+i))
 mark(at(-2.7,0),.9,red);break
case 'collect':
 each(12,i=>loop(at(-3+i*(.51-.27*u),.47*sin(i*.36+t)),.29,i%2?red:iron,.085,i%2?front:up,7))
 mark(at(3-3*u,0),1.2,C);break
case 'signature':
 cube(at(0,-1),3.7,.16,2.4,bone)
 each(9,i=>gem(at(i*.35-1.42,-.8,.56*sin(i*2)),.13,red))
 for(let s of [-1,1])gem(at(2.4*s*ease(2*p-1),-.48+3*p),.43,red,.87);break
case 'sulfur':
 each(23,(i,b)=>gem(around(1.2+.65*sin(i*5),b+t*.2,((p+i*.382)%1)*4-2),.73,i%3?0x745050:0xc7872b))
 mark(at(0,.15,2.15),1.11,fire);break
case 'infernal':
 person(at(3*a,2.83*B-1),0xaa4835,.69)
 each(12,i=>{if(i<=12*p)flame(at(i*.52-3,-2,i%2?.42:-.42),1.14+.66*sin(i+t*2),i+t)});break
case 'fineprint':
 cube(ground,3.8,.16,3.4,bone)
 each(6,i=>cube(at(0,-1.77,i*.43-1.1),2.6-i%3*.45,.09,.1,red))
 loop(at(0,-1.69),1.44,C,.09,up,3,t)
 each(9,(i,b)=>flame(around(1.3,b,-1.67),.36+4*ease(4*p-2.7),t+i));break
case 'loan':
 each(12,(i,b)=>{let h=(p*2+i/12)%1;let q=around(2.7*(p<.5?1-h:h),b+t,2.5*h-1)
 rod(q,add(q,at(0,.17)),.39,p<.5?gold:red,.39,8)})
 gem(O,.71,red);loop(O,1.16,gold,.12,front,10);break
case 'ash':
 person(O,0x563934)
 each(12,(i,b)=>{let q=around(1.58+.6*B,b+t*.33,(i%3-1)*.84)
 cube(q,.31,1,1.01,i%3?dark:fire,b+t*.33);flame(q,.6+.49*B,t+i)});break
case 'breach':
 each(3,(i,b)=>{let q=around(2.3,b,.38*sin(b))
 mark(q,max(.15,1-p),C);each(6,(j,d)=>gem(add(q,around(1.6*p,d,sin(j)*p)),.22,fire))});break
case 'furnace':
 each(19,(i,b)=>{let r=3.45-2.86*p;flame(around(r,b,-1.54),1.8+sin(t*3+i*7)+p,i+t*4,i%2?red:fire)})
 loop(at(0,-1.51),3.45-2.86*p,red,.14);break
// Нежить
case 'chill':
 gem(X,.72,C,1.42,side)
 each(6,(i,b)=>rod(X,add(X,at(-1.5,cos(b+t)*1.1,sin(b+t)*1.1)),.24,white,0));break
case 'shell':
 cube(O,.42,3,.43,bone)
 each(5,i=>{let y=1.22-i*.58;loop(at(0,y),1.2+.4*B-i*.08,bone,.135,up,12,PI*.65,.83)})
 for(let s of [-1,1])gem(at(s*1.52,1.11),.64,C,.94);break
case 'hand':{
 let y=-2+2.5*B;rod(ground,at(0,y),.42,bone);cube(at(0,y),2.39,1.46,.63,bone)
 each(5,i=>{let q=at((i-2)*.49,y+.58),h=add(q,at((i-2)*.13,1.03-abs(i-2)*.12,.3))
 rod(q,h,.16,bone);rod(h,add(h,at(0,.85-1.15*B,.85*B)),.14,bone);gem(h,.19,green)})
 loop(ground,1.7,C);break}
case 'wisp':
 each(12,i=>{let d=p-i*.032;gem(at(d*5-2,.66*sin(d*10),cos(d*7)),.62-i*.046,i?C:white)})
 skull(at(2,-1.4),.84);break
case 'shroud':
 person(at(0,-.3),dark,.8)
 each(16,(i,b)=>rod(around(.57,b,1.5),around(1.74+.28*sin(t+i),b,-1.8+.35*cos(i*4+t)),.14,i%3?0x265967:C,.34,4))
 loop(at(0,1.5),.64,C);break
case 'exchange':
 for(let s of [-1,1]){let q=at(s*2,0);loop(add(q,ground),1.34,C,.1,up,8,t);skull(add(q,at(0,-1.28)),.53)}
 person(at(2*a,1.2*B),C,.8,true);burst(O,1+B,C,9);break
case 'knell':
 skull(at(0,1.15),1.02)
 rod(at(0,-1.46),O,1.41,dark,.72,8);loop(at(0,-1.44),1.45,C,.14)
 gem(at(S,-1.94),.41,C);loop(O,2+p,C,.06,front);break
case 'fence':
 each(3,i=>{let x=(i-1)*2.12,h=3*ease(p*3-i*.55)
 each(3,j=>{let q=at(x+(j-1)*.54,-2);rod(q,add(q,at(0,h)),.2,bone);cone(add(q,at(0,h)),.21,j===1?.92:.57,C)})
 cube(at(x,-1+h*.49),1.95,.28,.59,dark)});break
case 'order':
 person(at(0,.29*S),C,1,true)
 rod(at(1,-1.7),at(1,1.6),.105,wood);cone(at(1,1.6),.31,1,bone)
 loop(ground,2.37,C,.1,up,7,t);break
case 'watch':
 each(3,i=>{let q=at((i-1)*2.27,-1.45+1.6*ease(p*4-i*.64));person(q,C,.83,true)
 shield(add(q,at(0,-.33,.68)),0x316865,.97)})
 rod(at(-3,0,1.12),at(3,0,1.12),.042,C);break
// Атланты
case 'harpoon':{
 let q=at(-3+5*B,0)
 rod(at(-3.7,-.7),q,.063,bone);rod(q,add(q,at(1.35,0)),.18,iron,0)
 for(let s of [-1,1])rod(add(q,at(.68,0)),add(q,at(-.23,.7*s)),.19,blue,0);break}
case 'mist':
 each(32,(i,b)=>{let q=around(1.92+.84*cos(i),b+t*.17,.74*sin(t+i*11))
 gem(q,.56+.32*sin(i*8),i%3?0x80b6c8:0xc3eeff,.44)})
 each(3,i=>loop(at(0,-1+i*.84),2.48+.38*cos(t+i),C,.06,up,15,t+i,.63));break
case 'pearl':
 gem(at(0,.28+.36*S),1,white,1)
 each(9,i=>rod(at(0,-1.45,.8),at((i-4)*.64,-.42+.86*sin(i*.4),-1.37),.19,C,.42))
 each(6,(i,b)=>loop(around(1.88,b+t,1.23*sin(t+i)),.23,blue,.047,front,8));break
case 'crest':
 each(15,i=>{let d=i/14,q=at(3*a-d*3,1.47*sin(d*PI)-1)
 rod(add(q,at(0,-1,-1)),add(q,front),.32,C,.24);gem(add(q,front),.22,white)})
 spark(at(3*a,.49),.79,white);break
case 'salt':
 person(O,0x287a98)
 each(13,(i,b)=>{let q=around(1.1,b,i%2?.56:-.47)
 cube(q,.58,.23+.95*ease(2*p-i*.07),.51,i%3?white:C,b+t*.09)});break
case 'depth':
 each(3,i=>loop(O,.31+3.1*((p+i/3)%1),C,.088,side))
 each(3,i=>{let q=at(i*2-2,0);gem(q,.42,blue,.9,side);cone(q,.23,.77,white)});break
case 'bubble':{
 const q=at(0,a*1.6);person(q,bone,.64)
 each(5,i=>loop(q,1.62,C,.046,unit(around(1,t*.26+i,.26))))
 each(7,(i,b)=>gem(add(q,around(1.57,b,.4*cos(t+i))),.14,white));break}
case 'ebb':
 each(8,i=>{let x=(i-3.5)*.8,z=3-6*((p+i*.19)%1)
 rod(at(x,0,z),at(x,0,z-1.5),.28,C,.04);gem(at(x,0,z),.31,white)})
 rod(at(-3,-.48,-3),at(3,-.48,-3),.25,bone);break
case 'whirlpool':
 each(51,i=>{let d=i/51,r=.23+3*d
 rod(around(r,t*2+i*.43,3*d-1.8),around(r,t*2+(i+1)*.43,3*d-1.73),.16,i%6?blue:white)})
 gem(around(2,-t*2,.24),.4,gold);break
case 'wave':
 each(13,i=>{let x=(i-6)*.49,y=1.3+.38*sin(i+t*2)
 rod(at(x,-1.7,a*2),at(x,y,a*2-.5),.43,0x237cd9,.29)
 rod(at(x,y,a*2-.5),at(x,y-.23,a*2+.65),.37,C)
 gem(at(x,y-.28,a*2+.72),.36,white)})
 break
// Зверолюди
case 'hunt':
 person(O,wood,.75)
 each(4,(i,b)=>{let q=at(cos(b+t)*2.1,sin(b+t)*2.1);rod(q,mul(q,.62),.24,C,0)})
 loop(O,2.38,C,.06,front);break
case 'lynx':
 for(let s of [-1,1]){let q=at(a*2.35,2.6*B-1.18,s*.9)
 paw(q,1.53,C,PI*1.5)
 each(3,i=>rod(add(q,at(.45,0,(i-1)*.34)),add(q,at(1.47,-.6,(i-1)*.44)),.14,bone,0))}
 break
case 'scent':
 each(9,i=>{let q=at(i*.73-3,-1+sin(i)*.45,(i%2-.5)*1.44)
 paw(q,.93,i<=9*p?C:wood,-PI/2);gem(add(q,at(0,((p+i/9)%1)*2)),.11,C)});break
case 'bear':
 cube(O,2.83,2.55,2.08,wood);cube(at(0,-.45,1.21),1.69,1.08,.88,bone)
 cube(at(0,-.11,1.68),.7,.45,.32,dark)
 for(let s of [-1,1]){gem(at(s*1.21,1.26),.58,wood);cube(at(s*.68,.4,1.08),.29,.21,.17,C)}
 loop(at(0,0,1.74),2.13+.28*B,C,.1,front,9);break
case 'falcon':
 for(let s of [-1,1])wing(at(0,1-a),s,1,.45*S,C)
 gem(at(0,1-a),.62,bone,.72,front)
 rod(at(0,1-a,.5),at(0,.57-a,1.18),.25,gold,0)
 for(let s of [-1,1])rod(at(0,1-a),at(s,.8-2*p),.19,C)
 each(3,i=>{let q=at(i-1,.8-2*p);rod(q,add(q,at(0,-1,.4)),.26,gold);rod(add(q,at(0,-1,.4)),add(q,at(0,-1.45,1.23)),.25,bone,0)})
 break
case 'fox':
 each(5,i=>{for(let s of [-1,1])paw(at(s*.66*i,-.88,.97*i-2.23),.74,s>0?fire:C,-s*.6)})
 each(9,i=>gem(at(2*a+.25*i,1+.63*sin(t+i*.43)),.47,i>6?white:fire));break
case 'viper':
 each(22,i=>gem(around(1.5-i*.036,i*.45+t, .11*i-1.7),.38,C,.38))
 {let q=around(.77,9.45+t,.76);cube(q,1.24,.75,1.59,0x569b38)
 for(let s of [-1,1]){cone(add(q,at(.39*s,-.2,.65)),.16,-.76,bone);gem(add(q,at(.57*s,.21,.41)),.17,gold)}}
 break
case 'shoulder':
 person(at(1.36,0),bone,.81);person(at(-3+3*u,0),C,.92)
 shield(at(1.9+u,0,1.17),C,.92);burst(at(1,0),B*2.2,gold,7);break
case 'howl':
 cube(O,1.97,1.63,1.57,iron);cube(at(0,.35,1.21),1.12,.8,1.47,bone)
 for(let s of [-1,1]){cone(at(s*.68,.7),.43,1.16,iron);gem(at(s*.55,.27,.87),.16,C)}
 each(3,i=>{let d=(p*2+i/3)%1;loop(at(0,.54+d,2+d*1.64),.44+1.6*d,C,.08,front)})
 break
case 'ancestor':{
 let y=abs(sin(t))*1.56-.7
 cube(at(0,y),3.7,1.51,1.48,wood);cube(at(1.83,y+.65),1.69,1.69,1.65,wood)
 for(let s of [-1,1]){
  rod(at(1.66,y+1,s*.6),at(1.14,y+2.17,s*1.12),.22,bone,.05)
  gem(at(2.24,y+.86,s*.82),.19,C)
  for(let k of [-1,1])rod(at(k*1.22,y,s*.49),at(k*1.46+s*.6*S,y-1.67,s*.68),.36,wood,.24)
 }
 rod(at(-1.6,y),at(-3.33,y+.78+S*.57),.47,C,.1);break}
// Орки
case 'crack':
 trail(at(-3,0),at(3,0),.14,C,t*3);spark(at(3,0),.75,white)
 each(3,i=>trail(at(i-1,0),at(i+.45,(i%2?1:-1)*1.18),.052,white,t));break
case 'step':
 person(X,0x455b9e,.84);each(4,i=>{let q=at(3*a-i*.58,-1.43);trail(q,add(q,at(-1.53,.39,i%2?1:-1)),.09,C,t)})
 loop(add(X,ground),1.3*B,blue,.12);break
case 'flash':
 spark(O,1.42+1.33*B,white)
 each(14,(i,b)=>{let q=at(cos(b),sin(b),sin(3*b)*.65)
 rod(mul(q,.67),mul(q,1.69+1.43*B),.16,i%2?C:white,0)});break
case 'iron':
 shield(O,iron,1.73);loop(at(0,0,.54),1.37,C,.105,front,8,t)
 each(4,(i,b)=>trail(at(0,0,.61),at(1.36*cos(b+t),1.36*sin(b+t),.6),.061,blue,t));break
case 'wind':
 each(5,i=>{let q=at(2.45*a,(i-2)*.75,1.1*sin(t+i))
 loop(q,.55+i*.11,C,.08,front,13,t+i,.83)
 rod(q,add(q,at(-1.53,0)),.073,white)})
 rod(at(2*a,0,S),at(2*a+1,.5,S),.085,wood);break
case 'rumble':
 each(7,i=>{let h=max(0,1-abs(i-6*p))
 cube(at(i-3,h*1.33-1.45),.92,1,2.68,h?C:iron)
 if(h)loop(at(i-3,h-.9),1+h,C,.09)})
 break
case 'fork':
 trail(at(0,2.8),O,.16,white,t);gem(O,.5,C)
 for(let s of [-1,1]){let q=at(2.85*s,-1.1,-.7)
 trail(O,mul(q,ease(p*2)),.11,C,t*2+s);gem(q,.43,gold)}break
case 'rhythm':{
 let d=p*3%1
 rod(at(0,-1.36),at(0,.48),1.64,wood,1.64,12)
 for(let y of [-1.34,.49])loop(at(0,y),1.62,gold,.12)
 each(12,(i,b)=>rod(around(1.66,b,-1.35),around(1.66,b+.47,.49),.052,bone))
 for(let s of [-1,1]){let q=at(.62*s,.66+abs(sin(d*PI)),0);rod(q,at(2*s,2.23),.1,wood);gem(q,.29,bone)}
 loop(at(0,.51),1.67+d*1.64,C);break}
case 'conductor':
 person(at(0,-.45),iron,.76)
 rod(at(0,1),at(0,2.56),.14,gold);spark(at(0,2.23),.74,blue)
 each(6,(i,b)=>trail(at(0,2.4),around(2.52,b+t*.33,-1.67),.06,C,t*3));break
case 'wedge':
 each(3,i=>{let q=at(2.32*(i-1),-1.65,(i-1)*.78)
 loop(q,.89,C,.066,up,3,PI/2)
 if(i===floor(p*3)%3){trail(q,add(q,at(.25,4.82)),.22,white,t*2)
 each(5,(j,b)=>shard(q,b,1.68,C))}});break
// Дворфы
case 'rivet':
 shield(O,iron,1.34)
 for(let s of [-1,1]){
 cube(at(s*(1.1+.68*B),0),1.33,2.32,.28,C)
 rod(at(s,0),at(2.45*s,-1.88,-1.4*B),.16,dark)
 for(let k of [-1,1])gem(at(s*(1.24+.69*B),k*.86,.23),.17,gold)}
 break
case 'hook':{
 let q=at(a*2.27,a*1.23);rod(at(-3,-2),q,.09,wood)
 each(4,(i,b)=>{let tip=add(q,around(1.38,b+t,-.86));rod(q,tip,.14,iron);rod(tip,add(tip,at(0,1.25)),.19,iron,0)})
 loop(add(q,up),.51,gold,.13,front);break}
case 'smoke':
 rod(ground,at(0,-.39),.74,wood,1.12,8);cone(at(0,-.39),1.11,.7,iron)
 loop(at(0,-.39),1.09,C,.14)
 each(16,(i,b)=>{let h=(p+i/16)%1;cube(around(h*1.42,b+t,h*3.1),h+.24,h+.24,h+.24,i%2?iron:dark,b+t)});break
case 'rod':
 rod(ground,at(0,2-B),.25,C,.15);each(4,i=>loop(at(0,i*.47-.84),.61,iron,.12))
 trail(at(2,3),at(0,2-B),.134,blue,t*3)
 each(7,(i,b)=>cone(around(1,b,-1.96),.31,.3+B,fire));break
case 'trap':
 loop(ground,2.1,iron,.18)
 for(let s of [-1,1])each(10,i=>{let b=i*PI/9,q=at(2*cos(b),-1.69+2*B*sin(b),s*2*(1-B)*sin(b))
 cube(q,.58,.34,.47,dark);rod(q,add(q,at(0,.72*(1-B),-s*.71*B)),.21,iron,0,4)})
 rod(ground,at(0,-1.52),.82,C);break
case 'hammer':{
 let q=at(2.13*S,1.68-2.31*B)
 rod(at(-2,-1),q,.17,wood);cube(q,2.1,1,1.12,iron,t*.27);cube(q,.58,1.17,1.26,gold,t*.27)
 cube(at(0,-1.86),4.3,.82,2.72,dark);loop(ground,3.35*B,C,.09);break}
case 'scatter':
 for(let i of [-1,0,1])rod(at(-2.44,0,i*.61),at(0,0,i*.61),.3,iron)
 cube(at(-2.8,-.52),.88,1.75,2,wood)
 each(17,(i,b)=>gem(at(p*3.61,p*1.9*sin(b),p*2*cos(b)+i%3*.34),.16,gold));break
case 'wire':
 for(let s of [-1,1]){rod(at(2.8*s,-2),at(2.8*s,1.17),.16,wood);gem(at(2.8*s,1.24),.32,C)
 rod(at(2.8*s,0),at(0,S*.34),.042,iron)}
 {let q=at(0,-1.2+4*p);cube(q,.41,1,.41,red);cone(add(q,at(0,.53)),.36,.62,bone);flame(add(q,at(0,-1.41)),.77,t)}break
case 'breech':
 rod(at(0,0,-1.66),at(0,0,.43),1.39,dark,1.46,8)
 loop(at(0,0,.5),1.39,C,.17,front,8)
 each(6,(i,b)=>{let q=at(cos(b+t),sin(b+t),.63);cube(mul(q,1+.71*B),.64,.64,.41,gold)})
 spark(at(0,0,3.65*p),.92,green);break
case 'bastion':
 cube(at(0,-1.34),4.75,.58,1.74,wood)
 for(let s of [-1,1]){
 let x=s*(.76+1.24*B);cube(at(x,.34),1.61,3.52,.47,iron);cube(at(x,1.58),1.78,.41,.62,C)
 for(let z of [-1,1]){let q=at(1.86*s,-1.7,z)
 loop(q,.68,dark,.21,front,10,t);each(5,(i,b)=>rod(q,add(q,at(.68*cos(t+b),.68*sin(t+b))),.09,C))}}
 shield(at(0,.28,.44),C,1.46);break
default:throw Error(key)
 }
}
// Two stepped bands keep the halo on the same pixel grid as the mesh.
const border=new Uint32Array(W*H)
function illuminate(color){
 border.set(pixels)
 const rim=shade(color,.74),halo=shade(color,.47)
 for(let j=2;j<H-2;j++)for(let i=2;i<W-2;i++){
  const k=j*W+i,v=pixels[k]
  if(!v || (pixels[k-1]&&pixels[k+1]&&pixels[k-W]&&pixels[k+W]))continue
  const bright=max(v&255,(v>>8)&255,(v>>16)&255)>182
  for(let d of [-1,1,-W,W]){
   if(pixels[k+d])continue
   border[k+d]=(rim&0xffffff)|((bright?185:95)<<24)
   if(bright&&!border[k+2*d])border[k+2*d]=(halo&0xffffff)|(92<<24)
  }
 }
 return border
}
function render(key,index,progress,angle=.42,tilt=.32,zoom=1){
 yaw=angle;pitch=tilt;scale=28*zoom;Z.fill(-Infinity);pixels.fill(0)
 model(key,progress,colors[index])
 return illuminate(colors[index])
}
let buffer,ctx,img
function draw(g,...args){
 if(!buffer){buffer=document.createElement('canvas');buffer.width=W;buffer.height=H;ctx=buffer.getContext('2d');img=ctx.createImageData(W,H)}
 new Uint32Array(img.data.buffer).set(render(...args));ctx.putImageData(img,0,0);g.drawImage(buffer,0,0)
}
function mesh(key,index,phase,emit){
 exporter=emit
 wearable=['orbit','judgment','liturgy','ash','shroud','salt','bubble','hunt','conductor'].includes(key)
 try{model(key,phase,colors[index])}finally{exporter=null;wearable=false}
}
return {render,draw,mesh}
})()
