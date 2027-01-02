"""Build the editable Blockbench 5 projects. Run with Python 3 and Pillow."""
from pathlib import Path
import base64, io, json, random, uuid
from PIL import Image, ImageDraw, ImageColor

HERE = Path(__file__).resolve().parent
ASSETS = HERE.parents[2]/'mods/ZKMagic/src/main/resources/assets/zkmagic/textures'
# Cover, spine, emblem, pole, head, rune asset prefix, pixel emblem
styles = {
'humans': ('f5e9c9','65412c','e7a626','724125','ffc631','human','00011000/00011000/11111111/11111111/00011000/00011000/00011000/00011000'),
'elves': ('553884','352547','8fffd4','473126','75deb2','elf','0001000/0001000/0011100/1111111/0011100/0001000/0001000'),
'demons': ('911e23','4f1120','ff8009','292334','b71c20','demon','0001000/0001100/0011100/1011110/1111111/1111111/0111110'),
'dwarves': ('474953','292b33','e6a535','86838a','c58b32','dwarf','11111111/10000001/10111101/10100101/10101101/10100001/10111111/10000000'),
'undead': ('182849','101a31','f4e3bf','222434','f5e5bf','undead','1111111/1111111/1001001/1001001/1111111/0100010'),
'atlanteans': ('087b80','065354','ebfff7','0e555d','23bbb8','atlantean','00001110/00011011/00111001/01111000/01111100/11111111'),
'beastfolk': ('cb8332','66391e','552b18','764223','ab5d2f','beastfolk','0010100/1010101/1000001/0001000/0011100/0111110/0110110'),
'orcs': ('26252b','17161c','ffdb15','704127','37353a','orc','000000001/000000011/000000110/000001110/000011100/000111100/001111000/011111111/111111110/000111100/000111000/001111000/001110000/011100000/011000000/110000000/100000000')
}

def color(c,delta=0):
    return tuple(max(0,min(255,v+delta)) for v in ImageColor.getrgb('#'+c))

def tile(w,h,c):
    im=Image.new('RGBA',(w,h))
    for y in range(h):
        for x in range(w):
            im.putpixel((x,y),color(c,rng.choice([-8,-4,0,0,3,6])+(10 if y==0 else -12 if y==h-1 else 0)))
    return im

def emblem(scale):
    rows=pattern.split('/')
    im=Image.new('RGBA',(max(map(len,rows)),len(rows)))
    for y,row in enumerate(rows):
        for x,v in enumerate(row):
            if v=='1': im.putpixel((x,y),color(mark,8 if x+y<7 else 0))
    return im.resize((im.width*scale,im.height*scale),Image.Resampling.NEAREST)

class Model:
    def __init__(self,kind):
        self.name=race+'_'+kind
        self.atlas=Image.new('RGBA',(128,128))
        self.cur=self.page_x=0
        self.row=self.bottom=65 if kind=='book' else 0
        self.groups=[]
        self.cubes=[]
        self.clips=[]
        self.root=self.group('root',[0,0,0],90 if kind=='book' else 0)
    def uid(self,name):
        return str(uuid.uuid5(uuid.NAMESPACE_URL,'zkfantasy/'+self.name+'/'+name))
    def group(self,name,origin,y=0):
        uid=self.uid(name)
        self.groups.append(dict(uuid=uid,name=name,origin=origin,rotation=[0,y,0]))
        node=dict(uuid=uid,isOpen=True,children=[])
        if name!='root': self.root['children'].append(node)
        return node
    def uv(self,im):
        w,h=im.size
        if (w,h)==(48,64):
            x=self.page_x
            self.page_x+=49
            self.atlas.paste(im,(x,0))
            return [x,0,x+w,h]
        if self.cur+w>128: self.row,self.cur=self.bottom,0
        x,y=self.cur,self.row
        assert y+h<=128
        self.atlas.paste(im,(x,y))
        self.cur+=w+1
        self.bottom=max(self.bottom,y+h+1)
        return [x,y,x+w,y+h]
    def cube(self,name,a,b,c,group=None,art=None):
        uid=self.uid(name)
        (group or self.root)['children'].append(uid)
        dims=[max(1,round((j-i)*2)) for i,j in zip(a,b)]
        faces={}
        for pair,i,j in [('north south',0,1),('east west',2,1),('up down',0,2)]:
            uv=self.uv(tile(dims[i],dims[j],c))
            for side in pair.split():
                coords=self.uv(art[side]) if art and side in art else uv
                faces[side]=dict(uv=coords,texture=0)
        self.cubes.append(dict(type='cube',uuid=uid,name=name,origin=a,rotation=[0,0,0],faces=faces,
                               autouv=0,box_uv=False,**{'from':a,'to':b}))
    def clip(self,name,frames,mode):
        tracks={}
        for group,angle in zip(self.groups,[-90,-83,83]):
            keys=[]
            for channel in (['rotation','position'] if group['name']=='root' else ['rotation']):
                for t,k in frames:
                    value=round(k*(angle if channel=='rotation' else 1.25),4)
                    keys.append(dict(channel=channel,time=t,uuid=self.uid(f"{name}/{group['name']}/{channel}/{t}"),
                                     data_points=[dict(x='0',y=str(value),z='0')],interpolation='linear',color=-1))
            tracks[group['uuid']]=dict(name=group['name'],type='bone',keyframes=keys)
        self.clips.append(dict(name=name,uuid=self.uid(name),length=frames[-1][0],loop=mode,snapping=20,
                               override=False,animators=tracks))
    def save(self):
        buf=io.BytesIO()
        self.atlas.save(buf,'PNG')
        texture=dict(name=self.name+'.png',id='0',uuid=self.uid('skin'),width=128,height=128,uv_width=128,
                     uv_height=128,internal=True,visible=True,source='data:image/png;base64,'+base64.b64encode(buf.getvalue()).decode())
        data=dict(meta=dict(format_version='5.0',model_format='free',box_uv=False),name=self.name,
                  resolution=dict(width=128,height=128),elements=self.cubes,groups=self.groups,
                  outliner=[self.root],textures=[texture],animations=self.clips)
        folder=HERE/'models'/race
        folder.mkdir(parents=True,exist_ok=True)
        (folder/(self.name+'.bbmodel')).write_text(json.dumps(data,separators=(',',':')),encoding='utf8')

def book():
    m=Model('book')
    m.cube('spine',[-.8,0,0],[.8,8,.28],binding)
    for left in [True,False]:
        side='left' if left else 'right'
        s=1 if left else -1
        group=m.group(side,[s*.8,4,0],s*90)
        cover=tile(24,32,cloth)
        if left:
            glyph=emblem(1 if race=='orcs' else 2)
            cover.alpha_composite(glyph,((24-glyph.width)//2,(32-glyph.height)//2))
        x1,x2=sorted([s*.8,s*6.8])
        m.cube(side+'_cover',[x1,0,0],[x2,8,.28],cloth,group,{'south':cover})
        page=tile(48,64,'f7e9c9')
        pen=ImageDraw.Draw(page)
        for i in range(4):
            x,y=4+22*(i%2),10+28*(i//2)
            if left and i<2:
                if race=='dwarves':
                    pen.rectangle((x+1,y+1,x+14,y+14),fill='#b77a21',outline='#754620',width=2)
                    pen.rectangle((x+5,y+5,x+10,y+10),fill=['#ffd456','#70edef'][i])
                else:
                    rune=Image.open(ASSETS/'rune'/f'{prefix}{i+1}.png').convert('RGBA')
                    page.alpha_composite(rune,(x-2,y-2))
            else:
                pen.rectangle((x+2,y+2,x+13,y+13),fill='#b4a893',outline='#a29784')
        x1,x2=sorted([s*.83,s*6.57])
        m.cube(side+'_pages',[x1,.22,-.78],[x2,7.78,0],'e1cba5',group,{'north':page})
    opening=[(0,0),(.05,.08),(.10,.34),(.15,.66),(.20,.92),(.25,1)]
    closing=[(0,1),(.05,.85),(.10,.5),(.15,.15),(.20,0)]
    m.clip('cast_open',opening,'hold')
    m.clip('cast_hold',[(0,1),(1,1)],'loop')
    m.clip('cast_close',closing,'once')
    m.clip('cast_preview',opening+[(round(t+1.25,2),k) for t,k in closing]+[(1.9,0)],'loop')
    m.save()

def staff():
    m=Model('staff')
    def part(name,x,y,w,h,d,c,art=None):
        m.cube(name,[x-w/2,y,-d/2],[x+w/2,y+h,d/2],c,art=art)
    height=[24,24,24,25,24,23,24,21][list(styles).index(race)]
    part('shaft',0,0,1.7,height,1.7,wood)
    if race=='humans':
        part('grip_band',0,18,1.85,1.3,1.85,metal)
        for i in [24,29]:
            part('halo_'+str(i),0,i,6,1,1.4,metal)
        for s in [-1,1]: part('ray'+str(s),s*2.5,25,1,4,1.4,metal)
        part('light',0,26,2,2,2,'fffcef')
    if race in ['elves','demons','atlanteans']:
        part('bridge',0,height,6,1.2,1.6,metal)
        for s in [-1,1]:
            part('prong'+str(s),s*2.45,height+1.2,1.1,3.8,1.5,metal)
            if race=='elves': part('bud'+str(s),s*1.95,height+5,1.5,1,1.5,'adffe1')
        if race=='atlanteans':
            part('tine',0,24.2,1.1,4.6,1.3,metal)
            part('pearl',0,28.8,1.8,1.8,1.8,'efffff')
        else:
            part('focus',0,26.2,2.1,2.1,2.1,'d69bff' if race=='elves' else mark)
    if race=='dwarves':
        face=tile(12,8,metal)
        ImageDraw.Draw(face).rectangle((4,2,7,5),fill='#4de6e8')
        part('hammer',0,25,6,4,3,metal,dict(north=face,south=face))
        for s in [-1,1]: part('iron'+str(s),s*3.6,25,1.2,4,3,'474852')
    if race in ['undead','beastfolk']:
        skull=race=='undead'
        face=tile(10,8,metal)
        pen=ImageDraw.Draw(face)
        for s in [-1,1]:
            u=1 if s==-1 else 7
            pen.rectangle((u,3,u+1,4),fill='#08abb5' if skull else '#ffcf44')
            if not skull:
                pen.rectangle((u,2,u+1,2),fill='#402113')
                part('ear'+str(s),s*1.8,29,1.4,1.4,2,metal)
            part('fang'+str(s),s*1.55,24,1,1,1.5,'f4e3bf')
        if skull: part('soul',0,29,1.7,1.7,1.7,'4bfcff')
        else: pen.rectangle((4,5,5,6),fill='#391e14')
        part('mask',0,25,5,4,3,metal,dict(north=face,south=face))
        part('neck',0,24,1.7,1,1.7,wood)
    if race=='orcs':
        part('band',0,11,2,1.1,2,'945545')
        part('socket',0,21,3.2,1.5,2.4,metal)
        bolt=emblem(1)
        m.cube('lightning',[-3.2,19,-1.23],[3.2,31,-1.23],mark,art={'north':bolt,'south':bolt.transpose(Image.Transpose.FLIP_LEFT_RIGHT)})
        for side in ['up','down','east','west']: m.cubes[-1]['faces'][side]['texture']=None
    assert len(m.cubes)<=10
    m.save()

if __name__=='__main__':
    for race,(cloth,binding,mark,wood,metal,prefix,pattern) in styles.items():
        rng=random.Random(race)
        book()
        staff()

