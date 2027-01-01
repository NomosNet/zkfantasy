// Run with Node 24 from idea/concepts/orcs. Generate independent Blockbench variants from the original mesh UVs.
import fs from 'node:fs'
import {crc32,deflateSync} from 'node:zlib'
import {join,dirname} from 'node:path'

const colors = {
 skin:'18343f 26515a 397777 59a18d 91ccb0', deep:'142534 1e3c4a 2b5960 417e79 66ac92',
 sea:'1c3e48 306164 498984 70b49b a4d9ac', shadow:'0b111c 101e2b 172936 20454b 29565b',
 moss:'293416 485918 7a8e22 b4c637 d6dc58', rock:'211e30 373148 524e65 78728a a9a1ab',
 belt:'311923 502627 81442c b56938 e39e52', hide:'1d121d 301920 54272a 7a3931 9d5342',
 bronze:'54242a 923e24 ce732b ffac43 ffe18a', ivory:'79504a ae795c e6bb83 ffe2a8 fff4cf',
 red:'481424 7e1d26 b82e23 ef5225 ff9143', rust:'401421 6d2420 9f3921 cd5c28 f28d36',
 tongue:'451321 70182a 9f2b2a d64c36 ff7953', black:'090812 100e1a 171320 261c2d 37283a',
 amber:'c33209 f75c08 ff9211 ffb51c ffda38', light:'ff9012 ffb91a ffde41 fff18c fffbc2',
 lightspot:'fffde4', fire:'970d1c e6200c ff480b ff8212 ffda45',
 shell:'171222 2a2039 453551 675076 99728a',dark:'100e1c 1e192e 332942 503e5f 795776',
 copper:'562433 8b3828 c5612f f39848 ffce74', steel:'36283a 644955 997876 d8ab8b ffe2b5',
 wood:'291921 462626 67382a 925637 c88c56',oak:'382325 583126 875035 b57445 deaa68',
 gold:'9a3914 e5640b ffaa16 ffd542 fff099',leather:'36171e 612827 94432b ce7036 f09a4d',
 olive:'303018 535819 89942d bcc342 e6d861',green:'46401f 757223 a8af35 d1d857 efe885',
 hair:'170f1d 311822 50242a 773733 a85038', silk:'60839c 8cbbcc b9e3ea e3ffff ffffff',
 aqua:'08647a 13b4b1 37ffef 91ffff daffff'
}
colors.bone=colors.ivory
const pal=Object.fromEntries(Object.entries(colors).map(([m,s])=>[m,s.split(' ').map(c=>Buffer.from(c+'ff','hex'))]))
const {sin,cos,hypot,abs,min,max,floor}=Math
const curl=[
 '...###...',
 '.##...##.',
 '.#.....#.',
 '#..###..#',
 '#.#..#..#',
 '#.#.##..#',
 '.#.....#.',
 '.##...##.',
 '...###...'
]

function shade(m,x,y,w,h,side,id) {
 const a=(x+.5)/w,b=(y+.5)/h, edge=min(x,w-1-x)
 const wave=sin(a*7+id)*.075+cos(a*13)*.045
 const f=b+wave, top=side==='up', bottom=side==='down'
 if(m==='lightspot')return 0
 if(m==='light'&&w===6&&h===4&&y===0)return 1
 if(m==='belt'&&w>=10&&h===2&&(x===2||x===w-3))return pal.bronze[y?2:4]
 const shoulder=m==='skin'&&id===75&&['east','west','north'].includes(side)
 const banner=m==='red'&&w===11&&h===11
 if(shoulder||banner||m==='rock'&&min(w,h)>=14){
   const i=floor(a*9),j=floor(b*9)
   if(curl[j][i]==='#')return banner?pal.gold[j<5?3:2]:shoulder?1:0
   if(j&&curl[j-1][i]==='#')return banner?0:3
 }
 if(m==='black'||m==='shadow')return b<.72?1:2
 if(m==='light'||m==='amber'||m==='fire'||m==='aqua'||m==='silk')
   return w*h<=2?4:b>.8?1:b>.52?2:a<.6?4:3
 if(bottom)return 1
 if(m==='moss')return f<.27||top&&f<.5?4:f<.62||top?3:f<.9?2:1
 let v=f<.21?3:f<.71?2:f<.94?1:0
 if(m==='skin'||m==='sea'||m==='deep'||m==='green'||m==='olive') {
   // Rounded muscle planes, small broken ridges along the lit edge.
   let t=abs(a-.48+.09*sin(b*5+id))
   v=f<.18||t<.29&&f<.42?3:f<.76&&t<.45?2:1
   if(w>=7&&h>=6&&t>.28&&t<.43&&b>.45&&b<.58)v=3
   if(w>=8&&h>=7&&x===floor(w*.24)&&y===floor(h*.27))v=4
   if(top)v=f<.68?3:2
 } else if(m==='rock'||m==='shell'||m==='dark') {
   // Mirrored carapace plates and chipped stone.
   const u=abs(2*a-1),plate=m!=='rock'
   const t=plate?b-.32*u:b+.13*sin(8*a+id)+.06*cos(14*a)
   v=t<.09?3:t<.51?2:t<.79?1:0
   if(plate&&w>=10&&h>=8){
     const line=(t+1.2)%.4
     if(line<.063)v=0
     else if(line<.125)v=3
     if(u<.11&&b<.62)v=3
     if(abs(u-.56)<.09&&t>.06&&t<.33)return pal.rust[t<.16?4:2]
   }
   if(!plate&&min(w,h)>=5){
     const crack=x-floor(w*.36+sin(y*.57+id)*1.5+y*.19)
     if(b<.68&&crack===0)v=0
     if(b<.57&&crack===1)v=3
   }
   if(plate&&h<=6&&w>7&&x>1&&x<w-2&&y===1)v=3
 } else if(m==='wood'||m==='oak'){
   const [u,t]=w>h?[a,b]:[b,a]
   v=2+Math.round(.8*sin(t*16+1.3*sin(6*u+id)))
   if(min(w,h)>5){
     const r=hypot((u-.41)*1.6,t-.5)
     if(r<.34)v=r<.09?0:r<.19?3:r<.26?1:2
   }
 } else if(['bronze','steel','copper','gold'].includes(m)){
   v=b>.75?1:a+b*.54<.73?3:2
   if(abs(a+.48*b-.5)<.14||w*h<=2)v=4
 } else if(m==='bone'||m==='ivory'){
   v=b<.22?2:a<.55?4:3
 } else {
   const fold=a+.07*sin(6*b)
   v=fold<.2?1:fold<.43?3:2
   if(h>=4&&b>.77)v--
   if(w>h*1.6)v=b<.34?3:b>.74?1:2
 }
 if(h>=4&&y===0&&a<.74)v=min(4,v+1)
 if(w>=5&&edge===0&&b>.48)v=max(0,v-1)
 return v
}

// Preserve the Lite crew's painted features on their dedicated 16px tiles.
const tiles=[
 ['olive','green 2 9 13 12','olive 5 9 10 12','black 2 6 4 8','black 11 6 13 8','hair 1 4 4 5','hair 4 5 6 6','hair 11 4 14 5','hair 9 5 11 6','black 3 12 12 13','bone 3 10 4 12','bone 11 10 12 12'],
 ['fire','red 0 13 15 15','light 2 2 6 6'],
 ['hide','leather 0 10 15 13','gold 6 10 9 13','wood 7 11 8 12'],
 ['dark','rust 2 1 13 14','copper 3 2 12 13','steel 4 6 5 9','steel 10 6 11 9'],
 ['shell','rust 0 0 15 3'],['oak','steel 0 0 15 2','steel 5 5 10 6','steel 5 12 10 13'],
 ['red','gold 3 6 5 9','gold 5 4 10 7','gold 10 6 12 9','rust 0 14 15 15'],
 ['red','bone 0 3 15 5','bone 0 10 15 12'],['olive','steel 0 0 5 15','leather 11 0 13 15'],['hair','red 0 10 15 12']
]
function tileMaterial(i,x,y){
 const [base,...rects]=tiles[i]
 let m=base
 for(const rect of rects){
   const [color,l,t,r,b]=rect.split(' ')
   if(x>=l&&x<=r&&y>=t&&y<=b)m=color
 }
 return m
}

function png(data){
 function word(n){const buf=Buffer.alloc(4);buf.writeUInt32BE(n);return buf}
 function chunk(name,bytes){
   const body=Buffer.concat([Buffer.from(name),bytes])
   return Buffer.concat([word(bytes.length),body,word(crc32(body))])
 }
 return Buffer.concat([Buffer.from('89504e470d0a1a0a','hex'),
   chunk('IHDR',Buffer.concat([word(256),word(256),Buffer.from([8,6,0,0,0])])),
   chunk('IDAT',deflateSync(data)),chunk('IEND',Buffer.alloc(0))])
}

for(const file of ['cyclops/Moss_Thunder','goblin-spider/Silkstep','goblin-spider/Lite/Silkstep_Lite']){
 const src=join(import.meta.dirname,file),model=JSON.parse(fs.readFileSync(src+'.bbmodel'))
 const spider=file.includes('Silkstep'),lite=file.endsWith('Lite')
 const base=Buffer.alloc(1025*256),glow=Buffer.alloc(base.length),seen=new Set()
 for(const e of model.elements){
   const [material,index]=e.name.split('_')
   for(const [side,face] of Object.entries(e.faces)){
     const [a,b,c,d]=face.uv,l=min(a,c),t=min(b,d),w=abs(c-a),h=abs(d-b)
     const key=[l,t,w,h].join()
     if(seen.has(key))continue
     seen.add(key)
     for(let y=0;y<h;y++)for(let x=0;x<w;x++){
       const m=lite&&t>=64?tileMaterial(l/16,x,y):material
       const v=shade(m,x,y,w,h,spider?'shared':side,+index)
       const color=Buffer.isBuffer(v)?v:pal[m][v]
       const offset=(t+y)*1025+1+4*(l+x)
       color.copy(base,offset)
       if(['light','lightspot','amber','fire','aqua'].includes(m))color.copy(glow,offset)
     }
   }
 }
 const tex=model.textures[0],name=tex.name.replace('.png','_painted'),data=png(base)
 tex.name=name+'.png'
 tex.source='data:image/png;base64,'+data.toString('base64')
 fs.writeFileSync(join(dirname(src),tex.name),data)
 fs.writeFileSync(join(dirname(src),name+'_e.png'),png(glow))
 fs.writeFileSync(src+'_Painted.bbmodel',JSON.stringify(model))
}
