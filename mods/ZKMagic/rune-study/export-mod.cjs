// Run node rune-study/export-mod.cjs after changing the preview geometry or artwork.
const fs=require('node:fs'),vm=require('node:vm'),z=require('node:zlib'),path=require('node:path')
const read=file=>fs.readFileSync(path.join(__dirname,file),'utf8')
const root=path.join(__dirname,'../src/main/resources/assets/zkmagic')
for(const dir of ['animations','textures/seal'])fs.mkdirSync(path.join(root,dir),{recursive:true})
const {catalog,spellStage}=vm.runInNewContext(read('catalog.js')+'\n'+read('models.js')+'\n;({catalog,spellStage})')
const u32=n=>{const b=Buffer.alloc(4);b.writeUInt32BE(n>>>0);return b}
function png(file,w,h,body){
 function chunk(key,bytes){
  const data=Buffer.concat([Buffer.from(key),bytes])
  let crc=-1
  for(const n of data){crc^=n;for(let i=0;i<8;i++)crc=(crc>>>1)^((crc&1)?0xedb88320:0)}
  return Buffer.concat([u32(bytes.length),data,u32(~crc)])
 }
 fs.writeFileSync(root+'/textures/'+file+'.png',Buffer.concat([
  Buffer.from('89504e470d0a1a0a','hex'),chunk('IHDR',Buffer.concat([u32(w),u32(h),Buffer.from([8,6,0,0,0])])),
  chunk('IDAT',z.deflateSync(body)),chunk('IEND',Buffer.alloc(0))]))
}
png('seal/white',1,1,Buffer.from([0,255,255,255,255]))
// The generator emits a single IDAT chunk with filter 0. Triple each pixel
// and leave a transparent edge so item sprites don't disable atlas mipmaps.
function deviceIcon(source,id){
 const src=fs.readFileSync(source)
 const raw=z.inflateSync(src.subarray(41,41+src.readUInt32BE(33)))
 if(raw.length!==21*85)throw Error(source)
 const out=Buffer.alloc(64*257)
 for(let y=0;y<63;y++)for(let x=0;x<63;x++){
  const offset=Math.floor(y/3)*85+Math.floor(x/3)*4+1
  out.writeUInt32BE(raw.readUInt32BE(offset),y*257+x*4+1)
 }
 png('item/'+id,64,64,out)
}
// Geometry is stored as big-endian, signed fixed-point vertices (1/512), then indexed quads.
function bake(id,index){
 const chunks=[Buffer.from('ZKM1'),u32(32)]
 for(let frame=0;frame<32;frame++){
  const vertices=new Map(),xyz=[],quads=[]
  function vertex(p){
   let q=p.map(n=>Math.round(n*512)),key=q.join(',')
   if(!vertices.has(key)){vertices.set(key,vertices.size);xyz.push(...q)}
   return vertices.get(key)
  }
  spellStage.mesh(id,index,frame/32,(rgba,points)=>{
   const ids=points.map(vertex)
   for(let j=1;j+1<ids.length;j+=2){
    let quad=[ids[0],ids[j],ids[j+1],ids[j+2]??ids[0]]
    if(new Set(quad).size>=3)quads.push([rgba,...quad])
   }
  })
  if(!quads.length||vertices.size>65535||quads.length>65535)throw Error(id)
  let data=Buffer.alloc(4+xyz.length*2+quads.length*11)
  let k=data.writeUInt16BE(vertices.size);k=data.writeUInt16BE(quads.length,k)
  for(const n of xyz)k=data.writeInt16BE(n,k)
  for(const [color,...quad] of quads){
   k=data.writeUIntLE(color&0xffffff,k,3)
   for(const i of quad)k=data.writeUInt16BE(i,k)
  }
  chunks.push(data)
 }
 fs.writeFileSync(root+'/animations/'+id+'.zkm',z.gzipSync(Buffer.concat(chunks)))
}
function atlas(race){
 const w=320*4,h=256*4,stride=w*4+1,body=Buffer.alloc(stride*h)
 let frame=0
 function box(x,y,a,b,c){
  const color=c==='white'?0xffffffff:parseInt(c.slice(1)+(c.length===7?'ff':''),16)
  x=Math.round(x);y=Math.round(y)
  for(let j=y;j<y+b;j++)for(let i=x;i<x+a;i++)if(i>=0&&i<320&&j>=0&&j<256)
   body.writeUInt32BE(color,1+(j+(frame>>2)*256)*stride+(i+(frame%4)*320)*4)
 }
 const html=read('../magic-study.html')
 const helpers=html.slice(html.indexOf('function line('),html.indexOf('const bg='))
 const env={bg:null,box,race,ink:race.ink,seq:'',tau:Math.PI*2,round:Math.round,g:{drawImage(){}},images:[{naturalWidth:0}],id:0,start:0}
 const render=vm.runInNewContext(helpers+'\n'+read('seals.js')+'\n;(t=>race.key==="dwarf"?workshop(t*1000):seal(t,0,ink))',env)
 for(;frame<16;frame++)render(frame*.125)
 png('seal/'+race.key,w,h,body)
}
catalog.forEach((race,i)=>{
 atlas(race)
 race.spells.forEach(([,,,id],j)=>{
  bake(id,i)
  const file=race.key+(j+1)+'.png',source=path.join(__dirname,file)
  if(i===7)deviceIcon(source,id)
  else if(j<8)fs.copyFileSync(source,root+'/textures/rune/'+file)
 })
 console.log(race.key)
})

