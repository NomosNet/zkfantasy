const fs=require('fs'),z=require('zlib')
function png(name,w,h,fn){
 const u=n=>{let b=Buffer.alloc(4);b.writeUInt32BE(n>>>0);return b}
 const chunk=(s,data)=>{const a=Buffer.concat([Buffer.from(s),data]);let c=-1;for(let v of a){c^=v;for(let k=0;k<8;k++)c=(c>>>1)^((c&1)?0xedb88320:0)}return Buffer.concat([u(data.length),a,u(~c)])}
 const raw=Buffer.alloc(h*(1+w*4))
 for(let y=0;y<h;y++)for(let x=0;x<w;x++){let v=fn(x,y);if(v)raw.writeUInt32BE(parseInt(v+'ff',16),y*(1+w*4)+1+x*4)}
 fs.writeFileSync(__dirname+'/'+name+'.png',Buffer.concat([Buffer.from('89504e470d0a1a0a','hex'),chunk('IHDR',Buffer.concat([u(w),u(h),Buffer.from([8,6,0,0,0])])),chunk('IDAT',z.deflateSync(raw)),chunk('IEND',Buffer.alloc(0))]))
}
const sets=['452877 8355d1 bd96ff e6ceff fffaff','103e62 177ca0 37d6d4 a0fff3 f5ffff','722b40 cc532f ff9c33 ffdf72 fffff1','803d37 ca743b ffbb4e ffe19d fffff4']
let m
function dot(x,y,c=5){m[y*21+x]=c}
function stroke(c,...p){for(let j=2;j<p.length;j+=2){
 let x=p[j-2],y=p[j-1],dx=p[j]-x,dy=p[j+1]-y,n=Math.max(Math.abs(dx),Math.abs(dy))
 for(let i=0;i<=n;i++)dot(Math.round(x+i*dx/n),Math.round(y+i*dy/n),c)
}}
function spark(x,y,r=2){for(let i=-r;i<=r;i++){
 let w=Math.max(0,Math.floor((r-Math.abs(i))*.5))
 for(let j=-w;j<=w;j++){dot(x+j,y+i,Math.abs(i)===r?3:4);dot(x+i,y+j,Math.abs(i)===r?3:4)}
}dot(x,y)}
function mirror(c,...p){stroke(c,...p);stroke(c,...p.map((a,i)=>i%2?a:20-a))}
function rotate(fn){for(let k=0;k<4;k++)fn((c,...p)=>{for(let j=0;j<k;j++)for(let i=0;i<p.length;i+=2)[p[i],p[i+1]]=[20-p[i+1],p[i]];stroke(c,...p)})}
const art=[
()=>{mirror(3,10,1,8,7,2,10,8,12,10,19);mirror(4,10,3,9,8,5,10,9,11,10,16);spark(10,10,3);mirror(3,4,4,5,5);mirror(3,4,16,5,15)},
()=>{spark(7,12,5);spark(14,5,3);spark(16,14,2);spark(5,4,1);dot(11,17,3);dot(2,8,3);dot(12,9,3)},
()=>{stroke(3,2,17,12,7,15,4);stroke(4,4,18,14,8);stroke(5,4,16,14,6);stroke(3,2,12,7,7);stroke(3,9,18,13,14);spark(15,5,4)},
()=>{stroke(3,2,15,2,12,6,7,13,4,17,4,18,5,18,8,14,13,7,16,3,16,2,15);stroke(5,2,14,2,12,5,9);stroke(4,10,15,14,13,18,8);spark(10,10,3);spark(16,5,2)},
()=>{stroke(3,2,11,9,4,13,2);stroke(4,3,10,5,8,10,7,18,1);stroke(5,6,12,15,3);stroke(3,10,16,15,11,18,5);stroke(4,9,14,14,9);stroke(3,2,13,5,10,9,10,11,12,11,16,8,19,4,19,2,17,2,13);spark(6,15,4);dot(17,12);dot(12,18)},
()=>{mirror(3,1,7,3,4,6,3,10,3);mirror(4,1,8,4,10,7,11,10,11);mirror(3,3,14,6,16,10,17);mirror(4,5,5,4,7,6,13,10,18);spark(10,8,3);dot(10,12,0);stroke(5,10,13,10,18);mirror(5,7,15,10,18)},
()=>{stroke(3,3,6,11,3,17,10,9,17,3,6);stroke(2,11,3,9,17);for(let [x,y] of [[3,6],[11,3],[17,10],[9,17]])spark(x,y,3);dot(16,16);dot(2,14)},
()=>{rotate(l=>{l(3,10,0,9,6,6,7,4,4,7,6,8,4);l(4,10,2,10,6,7,8);l(3,5,1,3,2,1,5);l(5,10,6,7,9)});spark(10,10,3);dot(10,10,1)},
()=>{mirror(4,10,3,5,3,2,6,2,12,5,15,8,15);stroke(4,8,15,6,19,12,15);stroke(5,6,8,14,8);stroke(4,6,11,11,11)},
()=>{rotate(l=>{l(3,10,1,10,4);l(4,3,3,5,5);l(4,10,6,14,10)});spark(10,10,3)},
()=>{mirror(3,10,18,5,16,2,12,2,6,6,10,7,12);mirror(4,3,10,5,13,10,16);mirror(5,10,17,10,9);spark(10,6,4);mirror(3,5,3,4,3)},
()=>{mirror(4,10,2,6,4,2,4,3,12,5,15,10,19);mirror(3,10,4,5,6,5,11,7,14,10,16);stroke(5,10,6,10,14);stroke(5,7,9,13,9)},
()=>{mirror(3,10,18,3,11,3,7,5,5,8,5,10,7);mirror(4,10,17,5,12);stroke(5,10,2,10,12);stroke(5,7,9,13,9);dot(10,14)},
()=>{mirror(4,10,16,5,14,2,10,2,6,7,10);mirror(3,3,10,7,13,10,14);mirror(3,3,15,6,17,10,18);spark(10,6,5)},
()=>{stroke(5,10,2,10,17);mirror(4,2,6,10,6);mirror(3,4,6,1,12,7,12,4,6);mirror(4,1,12,3,14,5,14,7,12);stroke(4,6,18,14,18);spark(10,4)},
()=>{mirror(3,10,2,5,2,2,4,5,6,10,6);mirror(4,10,18,5,14,2,9,6,11);mirror(5,6,18,10,16);spark(10,11,5);mirror(3,1,15,3,16)}
]
let icons=art.map((draw,i)=>{
 m=Array(441).fill(0);draw()
 let palette=['',...sets[i%8>=6?2:i%8>=4?1:i>=8?3:0].split(' ')]
 let pixels=m.map((v,k)=>palette[v||(m[k-21]?2:m[k+1]||m[k-1]||m[k+21]?1:0)])
 png((i<8?'elf':'human')+(i%8+1),21,21,(x,y)=>pixels[y*21+x])
 return pixels
})
png('preview',768,192,(x,y)=>x%96<6||x%96>=90||y%96<6||y%96>=90?"101426":icons[Math.floor(x/96)+8*Math.floor(y/96)][Math.floor((y%96-6)/4)*21+Math.floor((x%96-6)/4)]||'101426')

