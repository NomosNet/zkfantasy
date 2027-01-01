// Render the same drawing functions on a small in-memory pixel surface.
const fs=require('fs'),vm=require('vm'),assert=require('assert')
const read=name=>fs.readFileSync(__dirname+'/'+name,'utf8')
const {png,icons,races}=vm.runInNewContext(read('generate.cjs').split("png('preview'")[0]+';({png,icons,races})',{require,Buffer,__dirname})
const pixels=new Uint32Array(320*256),frames=[]
function element(){return {getContext:()=>ctx,style:{setProperty(){}},classList:{toggle(){}},scrollIntoView(){},children:[],setAttribute(){},prepend(){},replaceChildren(...args){this.children=args},append(b){this.children.push(b)}}}
const ctx={
 createImageData:(w,h)=>({data:new Uint8ClampedArray(w*h*4)}),putImageData(){},globalAlpha:1,fillText(n,x,y){
  const rows=['','26227','61647','61616','55711','74616','34752','71122','25252'][n]
  for(let j=0;j<5;j++)for(let i=0;i<3;i++)if(rows[j]&(4>>i))this.fillRect(x+i+1,y+j-6,1,1)
 },
 fillRect(x,y,w,h){
  const c=this.fillStyle
  if(c.startsWith('hsl'))return
  const rgb=c==='white'?0xffffff:parseInt(c.slice(1,7),16)
  const a=this.globalAlpha*(c.length===9?parseInt(c.slice(7),16)/255:1)
  for(let j=y;j<y+h&&j<256;j++)for(let i=x;i<x+w&&i<320;i++)if(i>=0&&j>=0){
   const k=i+j*320,old=pixels[k]
   pixels[k]=a===1?rgb:[0,8,16].reduce((v,b)=>v|(Math.round((rgb>>b&255)*a+(old>>b&255)*(1-a))<<b),0)
  }
 },
 drawImage(img,x,y,w=21,h=21){
  if(!img.sprite){pixels.fill(0x101426);return}
  for(let j=0;j<h;j++)for(let i=0;i<w;i++){
   let c=img.sprite[Math.floor(j*21/h)*21+Math.floor(i*21/w)]
   if(c){this.fillStyle='#'+c;this.fillRect(Math.round(x+i),Math.round(y+j),1,1)}
  }
 }
}
const elements={}
const env={
 document:{querySelector:s=>elements[s]??=element(),body:element(),createElement:element},
 Image:class{set src(s){const [,key,n]=s.match(/([a-z]+)(\d+)\.png$/);this.sprite=icons[8*races.indexOf(key)+Number(n)-1];this.naturalWidth=21;assert(this.sprite)}},
 Option:class{},requestAnimationFrame(){},performance:{now:()=>1000},assert,
 snapshot:()=>frames.push(pixels.slice())
}
vm.runInNewContext(read('models.js')+'\n'+read('catalog.js')+read('seals.js')+'\n'+read('../magic-study.html').split('<script>')[1].split('</script>')[0]+`
for(let j=0;j<8;j++){
 tabs[j].onclick();view(false);draw(2150);snapshot();draw(3100);snapshot()
 for(let i=0;i<10;i++){
  $('#models').children[i].onclick();assert(inspect);draw(1000);$('#time').oninput({target:{value:700}});draw(1200);assert(paused&&phase===.7);view(false);select(i)
  if(!device){for(let n of spells[i][0])$('#atlas').children[n-1].onclick();assert(start);reset()}
  $('#play').onclick();while(auto)draw(auto+1);assert(start)
  draw(start+300);draw(start+3300);draw(start+12000);assert(!start)
 }
}`,env)
for(let i=0;i<16;i+=2)assert(!frames[i].every((v,k)=>v===frames[i+1][k]))
png('seals',1280,512,(x,y)=>frames[2*(Math.floor(x/320)+4*Math.floor(y/256))][x%320+y%256*320].toString(16).padStart(6,'0'))
console.log('8 animated seals, 70 recipes and 10 devices OK')
