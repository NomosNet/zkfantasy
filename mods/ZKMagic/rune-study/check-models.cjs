const fs=require('fs'),assert=require('assert'),vm=require('vm')
const read=f=>fs.readFileSync(__dirname+'/'+f,'utf8')
const {png}=vm.runInNewContext(read('generate.cjs').split('const sets=')[0]+';({png})',{require,Buffer,__dirname})
const {catalog,spellStage}=Function(read('catalog.js')+read('models.js')+';return {catalog,spellStage}')()
const all=[],unique=new Set()
catalog.forEach((race,i)=>race.spells.forEach(([,,,key])=>{
 let shots=[.13,.53,.82].map(p=>spellStage.render(key,i,p).slice())
 for(let img of shots)assert(img.some(Boolean),key)
 assert(!shots[0].every((v,k)=>v===shots[1][k]),key)
 const snap=shots[1];unique.add(Buffer.from(snap.buffer).toString('base64'));all.push(snap)
}))
assert.equal(unique.size,80)
png('models',1600,1024,(x,y)=>{
 const col=all[Math.floor(x/160)+10*Math.floor(y/128)][y%128*640+x%160*2]
 const bg=(Math.floor(x/160)+Math.floor(y/128))%2?0x161c30:0x0d1020
 const alpha=(col>>>24)/255
 return [0,8,16].map(k=>Math.round(((col>>k)&255)*alpha+((bg>>(16-k))&255)*(1-alpha)).toString(16).padStart(2,'0')).join('')
})
console.log('80 distinct animated scenes')
