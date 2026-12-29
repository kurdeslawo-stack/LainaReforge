"""Build the 26.3 overlay from the locally installed vanilla item pipeline."""
from pathlib import Path
import eclipse,egida,debt,icons,copy,seals
import math,json,zipfile,sys,struct,zlib,os
root=Path(__file__).resolve().parent
client=Path(os.environ['APPDATA'])/'.minecraft/versions/26.3/26.3.jar'
dest=root.parent/'target/rezonans'
dest.mkdir(exist_ok=True,parents=True)
files={}
ns='laina_rezonans'
def put(path,value):
    files[path]=value if isinstance(value,bytes) else (value if isinstance(value,str) else json.dumps(value,ensure_ascii=False,separators=(',',':'))).encode()
put('pack.mcmeta',dict(pack=dict(description='Rezonans   •   Odlewnia Ciszy   /   26.3',min_format=[97,1],max_format=[97,1])))
def patch():
    path='assets/minecraft/shaders/core/item.'
    with zipfile.ZipFile(client) as z:
        vert=z.read(path+'vsh').decode()
        frag=z.read(path+'fsh').decode()
        assert json.loads(z.read('version.json'))['pack_version']['resource_major']==97
    def sub(s,a,b):
        assert s.count(a)==1,a
        return s.replace(a,b)
    # Use a signed opaque constant tint for these faces only, before lighting.
    vert=sub(vert,'void main() {','''layout(location = 7) out vec4 resData;
void main() {
    ivec3 token = ivec3(round(Color.rgb*255.0));
    int kind = token.r == 251 && token.g == 239 && token.b >= 241 && token.b <= 249 ? token.b-240 : 0;
    resData = vec4(Position, float(kind));''')
    frag=sub(frag,'#ifdef GLINT\n#include <minecraft:globals.glsl>\n#endif','#include <minecraft:globals.glsl>\nlayout(location = 7) in vec4 resData;')
    frag=sub(frag,'vec4 calculateFinalColor(vec4 color) {',(root/'resonance.glsl').read_text()+'\nvec4 calculateFinalColor(vec4 color, vec3 albedo) {')
    frag=sub(frag,'color *= lightMapColor;','''color *= lightMapColor;
    if (resData.w > 0.5) {
        color.rgb = resonanceSurface(color.rgb,albedo,resData.w,resData.xyz,GameTime*1200.0);
    }''')
    frag=sub(frag,'color *= vertexColor * ColorModulator;', 'vec3 pigment = color.rgb;\n    color *= vertexColor * ColorModulator;')
    frag=sub(frag,'calculateFinalColor(color);','calculateFinalColor(color, pigment);')
    put(path+'vsh',vert);put(path+'fsh',frag)
patch()
palette=['121127','251d44','3d3261','675897','9486cd','af6832','f2af4b','ffe9a4','3819b4','6152ff','068eb7','18e7fa','b6fffb','f8ffff','fc4b29','ff9c43']
def png(palette=palette):
    def chunk(t,x):return struct.pack('>I',len(x))+t+x+struct.pack('>I',zlib.crc32(t+x))
    raw=bytearray()
    for f in range(16):
        for y in range(16):
            raw.append(0)
            for x in range(16):
                col=bytes.fromhex(palette[x])
                pulse=0.89+0.11*math.sin(math.tau*(f/16-y/16)) if 8<=x<=12 else 1
                raw.extend(int(k*pulse) for k in col)
                raw.append(255)
    return b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('>IIBBBBB',16,256,8,6,0,0,0))+chunk(b'IDAT',zlib.compress(raw,9))+chunk(b'IEND',b'')
put('assets/'+ns+'/textures/item/forge.png',png())
put('assets/'+ns+'/textures/item/forge.png.mcmeta',{'animation':{'frametime':2,'interpolate':True}})
for school,colors in [('sun',eclipse.sun),('storm',eclipse.storm)]:
    put(f'assets/{ns}/textures/item/{school}.png',png(colors))
    put(f'assets/{ns}/textures/item/{school}.png.mcmeta',{'animation':{'frametime':1,'interpolate':True}})
eclipse.install(put,ns)
seals.install(put,ns)
models={}
def block(x,y,w,h,d,m,z=0,rot=0):
    a=x+8;b=y+8;u=m
    face={'texture':'#forge','uv':[u+.18,.25,u+.82,15.75],'tintindex':0}
    el={'from':[a-w/2,b-h/2,8+z-d/2],'to':[a+w/2,b+h/2,8+z+d/2],
        'faces':{k:face for k in ('north','south','east','west','up','down')}}
    if rot:el['rotation']={'origin':[a,b,8+z],'axis':'z','angle':rot}
    els.append(el)
def gem(x,y,r,z=0):
    block(x,y,r,r,.85,0,z,45)
    block(x,y,r*.79,r*.79,1,6,z,45)
    block(x,y,r*.57,r*.57,1.14,9,z,45)
    block(x,y,r*.34,r*.34,1.28,12,z,45)
def grip(low,high):
    block(0,(high+low)/2,1.3,high-low,1.34,0)
    for i in range(low,high):
        block(0,i+.36,1.43,.42,1.45,3 if i%2 else 2,0,-22.5)
    for i in (low,high):block(0,i,1.85,.56,1.7,6)
    gem(0,low-1.05,1.65)
def staff():
    grip(-11,4)
    block(0,-3,.32,13.8,1.55,10)
    for i in range(5):
        block(0,-8+i*2.6,1.65,.27,1.68,6,0,22.5)
    for s in (-1,1):
        block(1.33*s,4.6,1.3,4.8,1.2,1,0,-45*s)
        block(1.33*s,4.6,.53,4.8,1.4,6,0,-45*s)
        block(4.5*s,8.4,1.25,5.6,1.1,1,0,-22.5*s)
        block(4.5*s,8.4,.48,5.6,1.3,6,0,-22.5*s)
        block(5.62*s,11.45,.42,2.5,.65,11,0,-22.5*s)
        gem(6.7*s,9.3,1.16)
        block(.74*s,-2,.25,7,.6,9,0,0)
    for i in range(16):
        t=i*math.tau/16
        block(3.55*math.cos(t),9.2+3.55*math.sin(t),1.49,.38,.55,7 if i%4==0 else 9,0,i*22.5%90-45)
    for i in range(4):
        t=i*math.pi/2
        block(2.58*math.cos(t),9.2+2.58*math.sin(t),.48,.48,.68,11,0,45)
    gem(0,4.6,2.25);gem(0,14.66,1.6)
    for width,depth,ink in [(3.1,1,6),(2.8,1.32,11),(2.35,1.55,0),(1.4,1.8,9),(.78,2,12)]:
        block(0,9.2,width,width,depth,ink,0,45)
def export(name,stage,kind):
    transforms={}
    for hand,sign in [('right',1),('left',-1)]:
        for view,k,ang,dy in [('first',.59,-19,2.3),('third',.81,10,5.6)]:
            if kind=='bow':
                a=[-77,0,0];dy=2.14;k=.47 if view=="first" else .73
            else:a=[0,-90*sign,ang*sign]
            if view=='first' and kind in ('sword','staff'):
                k=.465 if kind=='sword' else .43
                a[2]=-11*sign
            transforms[view+'person_'+hand+'hand']=dict(rotation=a,translation=[-1.1*sign if view=="first" and kind in ("bow","sword","staff") else .5,dy,0],scale=[k]*3)
    transforms['gui']=dict(rotation=[0,12,-35 if kind!='bow' else -24],scale=[.665 if kind!='bow' else .74]*3,translation=[-.6,-.75,0])
    if kind=='armor':transforms['gui']=dict(rotation=[8,-16,0],scale=[.78]*3)
    transforms['ground']=dict(scale=[.36]*3,translation=[0,3,0])
    transforms['fixed']=dict(scale=[.58]*3,rotation=[0,180,0])
    model={'textures':{'forge':ns+':item/forge','particle':ns+':item/forge'},'elements':els,'display':transforms,'gui_light':'front'}
    if kind=='debt':
        model['textures'].update(forge=ns+':item/debt',particle=ns+':item/debt',orbit=ns+':item/debt_orbit')
        transforms['gui']=dict(rotation=[0,5,0],translation=[0,.18,0],scale=[1.01]*3)
        transforms['ground']=dict(scale=[.66]*3,translation=[0,5,0])
        transforms['fixed']=dict(scale=[.94]*3,rotation=[0,180,0])
        for hand,sign in [('right',1),('left',-1)]:
            transforms['firstperson_'+hand+'hand']=dict(rotation=[0,-14*sign,0],scale=[.66]*3,translation=[.7*sign,1.1,0])
            transforms['thirdperson_'+hand+'hand']=dict(rotation=[0,0,0],scale=[.86]*3,translation=[0,3,0])
    if kind in ('sword','bow'):
        texture='sun' if kind=='sword' else 'storm'
        model['textures']={'forge':ns+':item/'+texture,'particle':ns+':item/'+texture}
        stage+=3 if kind=='sword' else 6
    if name.endswith('_reaper'):
        model['textures']={'forge':ns+':item/reaper','particle':ns+':item/reaper'}
    if kind=='heart':
        transforms['gui']=dict(rotation=[0,8,0],scale=[.96]*3)
        for hand,sign in [('right',1),('left',-1)]:
            transforms['firstperson_'+hand+'hand']=dict(rotation=[0,-14*sign,0],scale=[.61]*3,translation=[.7*sign,1.3,0])
            transforms['thirdperson_'+hand+'hand']=dict(rotation=[0,0,0],scale=[.76]*3,translation=[0,3,0])
    models[name]=model
    put('assets/'+ns+'/models/item/'+name+'.json',model)
    put('assets/'+ns+'/items/'+name+'.json',{'hand_animation_on_swap':False,'model':{'type':'minecraft:model','model':ns+':item/'+name,'tints':[{'type':'minecraft:constant','value':0xfbeff1+stage-0x1000000}]}})
for stage,name in enumerate(['ostrze_rezonansu','ostrze_rezonansu_naladowane','przelamanie']):
    els=[];eclipse.sword(block,gem,grip,stage);export(name,stage,'sword')
els=[];staff();export('kostur',1,'staff')
# Match the client's own charge states, including native handling of stored ammunition.
def bow_part(name,draw):
    global els
    els=[]
    loaded=draw==1
    eclipse.bow(block,gem,grip,loaded,draw,rocket=name=="rakieta")
    export(name,int(loaded),'bow')
    return json.loads(files[f'assets/{ns}/items/{name}.json'])['model']
idle=bow_part('kusza',0)
pull=[bow_part('naciag_'+str(i),v) for i,v in enumerate((.18,.52,.82))]
loaded=bow_part('kotwica',1)
rocket=bow_part('rakieta',1)
charge={'type':'minecraft:range_dispatch','property':'minecraft:crossbow/pull',
        'fallback':pull[0],'entries':[{'threshold':.45,'model':pull[1]},{'threshold':.8,'model':pull[2]}]}
selector={'type':'minecraft:select','property':'minecraft:charge_type','cases':[{'when':'arrow','model':loaded},{'when':'rocket','model':rocket}],
          'fallback':{'type':'minecraft:condition','property':'minecraft:using_item','on_true':charge,'on_false':idle}}
for name in ('kusza','kotwica'):
    put(f'assets/{ns}/items/{name}.json',{'hand_animation_on_swap':False,'model':selector})
def workshop(name):
    if name=='nozyce':
        for s in (-1,1):
            gem(2.6*s,-4.9,3.8)
            block(s*1.52,-2.16,1.56,6.6,1.35,5,s*.16,s*45)
            block(s*1.65,4.2,1.8,9.85,1.2,2,s*.26,-s*22.5)
            block(s*1.43,4.3,.77,10.66,1.38,11,s*.26,-s*22.5)
            block(s*3.59,9.08,.54,2.1,1.3,12,s*.26,-s*22.5)
        for z in (-1,1):gem(0,.35,2.33,z)
        return
    grip(-9,6)
    block(0,0,.39,10,1.46,10)
    if name=='kilof':
        for sign in (-1,1):
            for i in range(6):
                x=sign*(1.1+1.32*i);y=6.9-.164*i*i
                block(x,y,1.85,3.36-.33*i,1.62,1)
                block(x,y+.21,1.77,2.26-.2*i,1.68,6 if i==0 else 3)
                block(x,y+.62,1.55,.65,1.73,11)
            block(8.13*sign,1.89,.67,2.94,1.15,12,0,-sign*22.5)
    elif name=='siekiera':
        for i in range(5):
            block(-1.13-1.17*i,5.6,1.48,3.59+1.28*i,1.85,2)
            block(-1.13-1.17*i,5.6,1.53,2.58+1.28*i,1.96,9 if i==4 else 3)
            block(-1.13-1.17*i,5.6,1.55,1.32+.54*i,2.04,6 if i<4 else 11)
        block(-6.54,5.6,.64,9.46,1.61,12)
        block(2.1,6,3.96,2.65,1.78,5);block(4.4,6,.83,3.18,1.94,7)
    elif name=='lopata':
        for y,w in [(5,4.9),(6.75,6.6),(8.5,6.6),(10.25,5.2),(12,3.75),(13.75,1.56)]:
            block(0,y,w,1.75,1.9,11);block(0,y,w*.76,1.75,2,2)
            block(0,y,w*.35,1.75,2.13,4)
        block(0,9,.52,8.8,2.25,7)
    elif name=='motyka':
        for i in range(7):
            x=-.94-1.15*i;y=6.8-.13*i*i
            block(x,y,1.48,2.92-.24*i,1.7,2)
            block(x,y-.33,1.46,1.1,1.79,11)
        gem(2.15,6.5,1.95)
    elif name=='wedka':
        block(0,9.9,.82,8.1,.98,5);block(0,10,.39,8.56,1.04,11)
        block(2.48,12.88,.18,5.94,.26,7,0,45)
        block(4.54,6.4,.15,9,.3,11)
        gem(4.54,1.51,1.84)
        gem(1.37,-2.21,2.59)
    for z in (-1.24,1.24):gem(0,6,2.67,z)
for tool in ('kilof','siekiera','lopata','motyka','nozyce','wedka'):
    els=[];workshop(tool);export(tool,0,'tool')
egida.install(put,ns)
ivory=palette.copy()
ivory[4]='cb69ff';ivory[8]='5811ba';ivory[9]='b145ff'
put(f'assets/{ns}/textures/item/debt.png',png(ivory))
put(f'assets/{ns}/textures/item/debt.png.mcmeta',{'animation':{'frametime':1,'interpolate':True}})
put(f'assets/{ns}/textures/item/debt_orbit.png',debt.orbit())
put(f'assets/{ns}/textures/item/debt_orbit.png.mcmeta',{'animation':{'frametime':1}})
els=[];debt.sculpt(block,gem)
els.append({'from':[0,0,7.99],'to':[16,16,8.01],'faces':{f:{'texture':'#orbit','uv':[0,0,16,16]} for f in ('north','south')}})
export('dlug_smierci',1,'debt')
for sprite in ('debt_clock','debt_hand'):
    els=[];debt.dial(block,gem,sprite=='debt_hand');export(sprite,1,'armor')
for piece in ('helm','pancerz','nogi','buty','wings'):
    els=[];egida.sculpt(piece,block,gem);export('egida_'+piece,1,'armor')
# Floating series of articulated plates, crowned helm, fluted shoulders and ember core.
els=[]
block(0,0,9,7,5,0)
block(0,6,5.6,5.8,5,1)
for side in (-1,1):
    for i in range(3):
        block(side*(6.4+.46*i),1.2+1.4*i,4.9,1.8,5.6,2+i%2,0,-22.5*side)
        block(side*(6.4+.46*i),1.7+1.4*i,5,.32,5.86,6,0,-22.5*side)
        block(side*(1.55+i*.23),-2+1.34*i,4.3,1.1,5.5,3+i,0,side*22.5)
        block(side*(2+i*1.35),-5.3-i*.76,1.18,5+i,2,8+i,0,-22.5*side)
    block(side*6,-2,3,5,3.8,1,1)
    block(side*5.7,-3.6,3.4,2.7,4.3,5,1)
    block(side*3.1,8.5,1.15,5.7,1.8,6,0,-22.5*side)
    block(side*4.6,11.3,.52,3.2,.9,12,0,-22.5*side)
    for z in (-2.62,2.62):
        block(side*1.38,6.1,2.72,.46,.55,13,z,side*22.5)
        block(side*1.85,4.4,1.45,3.24,.62,4,z,side*22.5)
        block(side*1.35,7.4,3.1,1.14,.86,6,z,side*22.5)
for z in (-3,3):
    gem(0,.1,3.4,z)
    block(0,6.7,.48,5,1,11,z)
    gem(0,8.8,1.5,z)
export("sun_knight",1,"sword")
els=[]
block(0,0,8,7,6,1)
block(0,1.7,8.3,.79,6.2,9,0,22.5)
block(1,-1.7,6,.45,6.3,11,0,-22.5)
export("rift_shard",1,"armor")
# Awakened variants keep the native charge selector and shader material of each base state.
def crest(kind):
    for side in (-1,1):
        if kind=='sword':
            for i in range(3):
                x=side*(5.2+.63*i);y=-2.1+1.23*i
                block(x,y,1.05,3.8,1.1,1,0,-45*side)
                block(x,y,.58,3.55,1.32,10+i,0,-45*side)
                gem(x+side*1.52,y+1.52,.83)
            gem(side*5.9,4.6,1.18)
        elif kind=='bow':
            for i in (0,2,4):
                x=side*(4.4+i*1.61);y=5.45+i*.79
                block(x,y,1.54,3.3,1.45,1,0,-45*side)
                block(x,y,.85,3.12,1.68,9+i%4,0,-45*side)
                block(x,y,.32,2.95,1.82,13,0,-45*side)
            gem(12.88*side,10.45,1.64)
        else:
            for i in (1,3,5):
                a=math.pi*(i+1)/8
                x=side*7.9*math.sin(a);y=9.1+7.9*math.cos(a)
                gem(x,y,1.34+.42*(i%2))
                block(x,y,2.58,.22,.38,11,0,45*side)
            block(1.48*side,16.3,.52,3.94,1.08,11,0,-22.5*side)
    if kind=='staff':gem(0,17.4,1.95)
for stage,name in enumerate(('ostrze_rezonansu','ostrze_rezonansu_naladowane','przelamanie')):
    els=list(models[name]['elements']);crest('sword');export(name+'_vi',stage,'sword')
els=list(models['kostur']['elements']);crest('staff');export('kostur_vi',1,'staff')
def awakened(node):
    if isinstance(node,list):return [awakened(x) for x in node]
    if isinstance(node,dict):
        if node.get('type')=='minecraft:model':
            return dict(node,model=node['model']+'_vi')
        return {k:awakened(v) for k,v in node.items()}
    return node
for name in icons.BOWS:
    els=list(models[name]['elements']);crest('bow');export(name+'_vi',int(name in ('kotwica','rakieta')),'bow')
for key in ('kusza','kotwica'):
    put(f'assets/{ns}/items/{key}_vi.json',{'hand_animation_on_swap':False,'model':awakened(selector)})
# Obsidian reliquary, nested diamond and a split crown around a molten heart.
els=[]
for side in [-1,1]:
    for y,width in enumerate([1,2,3,4,5,5,4,3]):
        x=side*width*.86
        block(x,-3.3+y*.88,1.56,1.52,2.1,0)
        block(x,-3.3+y*.88,1.1,1,2.4,5+y%3)
        block(x-side*.62,-3.3+y*.88,.35,.92,2.55,14)
    block(2*side,2.6,2.3,1.4,2.4,6,0,side*22.5)
    for i in range(3):
        block(side*(5+i*.62),1+i*1.6,1.14,2.1,1.3,1,0,-side*22.5)
        block(side*(5+i*.62),1+i*1.6,.38,1.95,1.52,10+i,0,-side*22.5)
    gem(5.4*side,-2.5,1.45)
    gem(2*side,5,1.65)
for z in [-1,1]:
    for size,ink,depth in [(4.6,0,.4),(3.8,14,.62),(2.8,15,.8),(1.6,7,1.1),(.85,13,1.4)]:
        block(0,-.22,size,size,depth,ink,z*1.1,45)
gem(0,5.9,2.4)
gem(0,-5.7,1.75)
export('serce_odlewnika',1,'heart')
colors=['11091f','210d32','44184e','682383','b34fc2','581735','ed3287','ffbbdc','400561','9f1dff','cc0877','ff4e97','ff9efc','fff4fe','b00b54','ff274c']
put(f'assets/{ns}/textures/item/reaper.png',png(colors))
put(f'assets/{ns}/textures/item/reaper.png.mcmeta',{'animation':{'frametime':1,'interpolate':True}})
for original in list(models):
    if not original.endswith('_vi'):continue
    sword=original.startswith(('ostrze','przelamanie'))
    kind='sword' if sword else 'staff' if original=='kostur_vi' else 'bow'
    els=list(models[original]['elements'])
    for side in (-1,1):
        for i in range(4):
            x=side*((5.8 if kind=='bow' else 2.5)+i*.83)
            y=(7 if kind!='sword' else -1)-i*.65-.23*i*i
            block(x,y,1.32-.2*i,2.65,.91,1,0,side*22.5)
            block(x,y,.62-.09*i,2.45,1.05,9+i,0,side*22.5)
    export(original+'_reaper',0,kind)
for key in ('kusza','kotwica'):
    put(f'assets/{ns}/items/{key}_vi_reaper.json',files[f'assets/{ns}/items/{key}_vi.json'].replace(b'_vi"',b'_vi_reaper"'))

def retarget(node, suffix):
    if isinstance(node,list):return [retarget(x,suffix) for x in node]
    if not isinstance(node,dict):return node
    if node.get("type")=="minecraft:model":return dict(node,model=node["model"]+suffix)
    return {k:retarget(v,suffix) for k,v in node.items()}

def shift(el,axis,distance):
    for point in (el['from'],el['to'],el.get('rotation',{}).get('origin')):
        if point is not None:point[axis]+=distance

for tier in icons.TIERS:
    if tier in icons.BASE:continue
    base=next(t for t in reversed(icons.BASE) if tier.startswith(t))
    for state in icons.STATES:
        key=state+tier
        model=copy.deepcopy(models[state+base])
        els=model['elements']
        if tier.startswith('_l'):
            rank=int(tier[2])
            for transform in model['display'].values():
                transform['scale']=[s*(.7+.06*rank) for s in transform['scale']]
            for el in els:
                ink=int(el['faces']['north']['uv'][0])
                if ink<8 or ink==13 and rank>=3:continue
                shade=min(ink,rank+1) if ink<13-rank else ink
                for face in el['faces'].values():
                    face['uv']=[shade+.18,.25,shade+.82,15.75]
                    if rank<3:face.pop('tintindex',None)
        if '_m' in tier:
            # Three faceted teeth distinguish a master even without shaders.
            for s in (-1,1):
                for i in range(3):
                    x,y=((3.5+i*.88,-6+i*.74) if state in icons.SWORDS else
                         (6+i*.96,6+i*1.35) if state=='kostur' else (8+i*1.58,-.8+i*.55))
                    block(x*s,y,1.12,2.65,1.22,0,0,-s*45)
                    block(x*s,y,.61,2.34,1.41,6,0,-s*45)
                    gem((x+.85)*s,y+.85,.75)
        if tier.endswith('_full'):
            if state in icons.SWORDS:
                # Fork the edge into twin rails around a suspended molten spine.
                for el in list(els):
                    y=(el['from'][1]+el['to'][1])/2-8
                    if y<0 or abs((el['from'][0]+el['to'][0])/2-8)>3:continue
                    if el['to'][2]-el['from'][2]>1.68:continue
                    els.remove(el)
                    for s in (-1,1):
                        half=copy.deepcopy(el)
                        for pt in [half['from'],half['to']]:
                            pt[0]=8+s*(1.15+.56*(pt[0]-8)+.055*y)
                        if s<0:half['from'][0],half['to'][0]=half['to'][0],half['from'][0]
                        half.pop('rotation',None)
                        els.append(half)
                block(0,6.8,.66,16,.91,12)
                for i in range(4):gem(0,1.4+i*3.6,1.35)
            elif state=='kostur':
                for el in els:
                    x=(el['from'][0]+el['to'][0])/2-8
                    y=(el['from'][1]+el['to'][1])/2-8
                    if abs(x)<.01 and abs(y-9.2)<.01:
                        for pt in [el['from'],el['to']]:
                            pt[0]=8+(pt[0]-8)*1.58
                            pt[1]=17.2+(pt[1]-17.2)*1.58
                for s in (-1,1):
                    block(7*s,10,.5,6,.73,11,0,-s*22.5)
                    gem(8.35*s,13.4,1.65)
            else:
                for s in (-1,1):
                    for i in range(5):
                        block(s*(1.35+i*1.94),1.25+(i%2)*.72,2.22,.19,.22,12,2.05,s*(1 if i%2==0 else -1)*22.5)
                    gem(10*s,1.4,1.36,2)
        models[key]=model
        put(f'assets/{ns}/models/item/{key}.json',model)
        source=json.loads(files[f'assets/{ns}/items/{state+base}.json'])
        put(f'assets/{ns}/items/{key}.json',retarget(source,tier[len(base):]))

for tier in icons.TIERS:
    for state in icons.STATES:
        key=state+tier
        put(f'assets/{ns}/textures/item/gui/{key}.png',icons.sprite(state,tier))
        put(f'assets/{ns}/models/item/gui/{key}.json',{
            'parent':'minecraft:item/generated','textures':{'layer0':f'{ns}:item/gui/{key}'}})
        path=f'assets/{ns}/items/{key}.json'
        item=json.loads(files[path])
        original=item['model']
        item['model']={'type':'minecraft:select','property':'minecraft:display_context',
                       'cases':[{'when':'gui','model':icons.gui_tree(original)}],'fallback':original}
        put(path,item)

for model in models.values():
    for el in model['elements']:
        assert all(-16<=a<b<=32 for a,b in zip(el['from'],el['to']))
if __name__=='__main__':
    with zipfile.ZipFile(dest/'Rezonans-26.3.zip','w',zipfile.ZIP_DEFLATED) as z:
        for k,v in files.items():z.writestr(k,v)
    if len(sys.argv)>1:
        with zipfile.ZipFile(sys.argv[1]) as base, zipfile.ZipFile(dest/'Laina-Pluginy-26.3.zip','w',zipfile.ZIP_DEFLATED) as z:
            for k in base.namelist():
                if k not in files or k=='pack.mcmeta':z.writestr(k,base.read(k))
                elif not k.startswith('assets/laina_rezonans/'):
                    assert k.endswith(('item.fsh','item.vsh')) and b'resData' in base.read(k),k
            for k,v in files.items():
                if k!='pack.mcmeta':z.writestr(k,v)
    print({k:len(v['elements']) for k,v in models.items()})

