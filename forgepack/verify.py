from build import *
import re,moderngl as gl,numpy as np
from PIL import Image
from io import BytesIO


def verify_weapons():
    sheet=Image.new('RGB',(180,18*len(icons.TIERS)),'#303039')
    unique=set()
    for row,tier in enumerate(icons.TIERS):
        for col,state in enumerate(icons.STATES):
            key=state+tier
            root=json.loads(files[f'assets/{ns}/items/{key}.json'])['model']
            assert root['property']=='minecraft:display_context' and root['cases'][0]['when']=='gui'
            for prefix,node in [('',root['fallback']),('gui/',root['cases'][0]['model'])]:
                if state in ('kusza','kotwica'):
                    assert node['property']=='minecraft:charge_type'
                    ammo={c['when']:c['model'] for c in node['cases']}
                    use=node['fallback']
                    assert use['property']=='minecraft:using_item'
                    draw=use['on_true']
                    assert draw['property']=='minecraft:crossbow/pull'
                    stages=[use['on_false'],draw['fallback'],*(e['model'] for e in draw['entries']),
                            ammo['arrow'],ammo['rocket']]
                    assert [s['model'] for s in stages]==[f'{ns}:item/{prefix}{k}{tier}' for k in icons.BOWS]
                else:
                    assert node['model']==f'{ns}:item/{prefix}{key}'
                assert f'assets/{ns}/models/item/{prefix}{key}.json' in files
            model=json.loads(files[f'assets/{ns}/models/item/gui/{key}.json'])
            assert model['textures']['layer0']==f'{ns}:item/gui/{key}'
            image=Image.open(BytesIO(files[f'assets/{ns}/textures/item/gui/{key}.png']))
            assert image.size==(16,16) and image.getchannel('A').getextrema()==(0,255)
            unique.add(image.tobytes())
            sheet.paste(image,(18*col+1,18*row+1),image)
    # README comparison uses the exact generated GUI textures, enlarged without filtering.
    gallery=Image.new('RGB',(22*6,22*5),'#101824')
    for row,tier in enumerate(('_l1','', '_vi','_vi_reaper','_vi_m_full')):
        for col,state in enumerate(('ostrze_rezonansu','przelamanie','kostur','kusza','kotwica','rakieta')):
            tile=Image.open(BytesIO(files[f'assets/{ns}/textures/item/gui/{state+tier}.png']))
            x,y=22*col,22*row
            gallery.paste('#1d2b3c',(x+1,y+1,x+21,y+21))
            gallery.paste(tile,(x+3,y+3),tile)
    gallery.resize((792,660),Image.Resampling.NEAREST).save(dest/'Porownanie.png')
    assert len(unique)==len(icons.TIERS)*len(icons.STATES),len(unique)
    sheet.resize((1080,108*len(icons.TIERS)),Image.Resampling.NEAREST).save(dest/'Ikony.png')


verify_weapons()
ctx=gl.create_standalone_context(require=330)
print(ctx.info['GL_RENDERER'])
with zipfile.ZipFile(client) as z:
    def source(path,mods):
        def include(m):return source('include/'+m[1],[])
        name='assets/minecraft/shaders/'+path
        s=(files[name] if name in files else z.read(name)).decode()
        s=re.sub(r'#include <minecraft:([^>]+)>',include,s)
        return s.replace('#version 330','#version 330\n'+''.join('#define '+i+'\n' for i in mods))
    for mods in [[],['GLINT','ALPHA_CUTOUT 0.1'],['GLINT','GLINT_SPECIAL'],['OIT','OIT_COEFF_COUNT 8','OIT_COEFF_ATTACHMENT_COUNT 2','OIT_WAVELET_RANK 3','OIT_ALPHA_ONLY','OIT_DEPTH_BOUNDS'],['OIT','OIT_COEFF_COUNT 8','OIT_COEFF_ATTACHMENT_COUNT 2','OIT_WAVELET_RANK 3','OIT_ALPHA_ONLY','OIT_TRANSMITTANCE'],['OIT','OIT_COEFF_COUNT 8','OIT_COEFF_ATTACHMENT_COUNT 2','OIT_WAVELET_RANK 3','OIT_ACCUMULATE']]:
        ctx.program(vertex_shader=source('core/item.vsh',mods),fragment_shader=source('core/item.fsh',mods))
        print('shader OK',mods)
program=ctx.program(vertex_shader='''#version 330
in vec3 pos; in vec3 ink; in float kind;
out vec3 p; out vec3 shade; out float material;
void main(){p=pos;material=kind;shade=ink;gl_Position=vec4(pos.x/35.,pos.y/16.0,pos.z*0.06,1.0);}
''',fragment_shader='''#version 330
uniform float seconds;in vec3 p;in vec3 shade;in float material;
out vec4 color;
'''+(root/'resonance.glsl').read_text()+'''
void main(){color=vec4(resonanceSurface(shade*.79,shade,material,p*.066,seconds),1.0);}
''')
STAFF=palette
def preview(tier='',filename='Modele'):
    f=ctx.simple_framebuffer((1400,640),components=3,samples=4)
    dst=ctx.simple_framebuffer(f.size,components=3)
    f.use();ctx.enable(gl.DEPTH_TEST)
    verts=[]
    for i,name in enumerate(('ostrze_rezonansu','przelamanie','kostur','kusza','kotwica')):
        for el in models[name+tier]['elements']:
            a,b=np.array(el['from'])-8,np.array(el['to'])-8
            palette=eclipse.sun if i<2 else STAFF if i==2 else eclipse.storm
            col=np.array(list(bytes.fromhex(palette[int(el['faces']['north']['uv'][0])]))) / 255.
            r=math.radians(el.get('rotation',{}).get('angle',0))
            c,s=math.cos(r),math.sin(r)
            for axis in range(3):
                for v in (0,1):
                    for j,k in [(0,0),(0,1),(1,1),(0,0),(1,1),(1,0)]:
                        bits=np.roll([v,j,k],axis)
                        x,y,zp=((b-a)*(bits-.5))@np.array([[c,s,0],[-s,c,0],[0,0,1]])+(b+a)/2
                        fac=(.51 if i>=3 else .75) if tier else (.63 if i>=3 else .96)
                        verts.append([x*fac*.978+zp*.21+([-28,-15,-1,13,26] if tier else [-29,-16,-2,12,26])[i],y*fac-1.6,zp*.978-x*.21,*col,[4,6,2,7,8][i]])
    vao=ctx.simple_vertex_array(program,ctx.buffer(np.array(verts,'f4').tobytes()),'pos','ink','kind')
    frames=[]
    for k in range(32 if not tier else 1):
        f.clear(.027,.049,.107)
        program['seconds'].value=k/16.
        vao.render();ctx.copy_framebuffer(dst,f)
        frames.append(Image.frombytes('RGB',f.size,dst.read(components=3)).transpose(Image.Transpose.FLIP_TOP_BOTTOM))
    frames[0].save(dest/(filename+'.png'))
    if tier:return
    frames[0].save(dest/'Rezonans.webp',save_all=True,append_images=frames[1:],duration=62,loop=0,quality=91)
    assert frames[0].tobytes()!=frames[10].tobytes()
preview()
preview('_vi_m_full','Mistrzowie')
preview('_l1','Uspione')
