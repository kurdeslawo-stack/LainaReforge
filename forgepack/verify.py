from build import *
import re,moderngl as gl,numpy as np
from PIL import Image
# The charged model must be selected by the native component, even on legacy stacks.
def verify_crossbow():
    for key in ('kusza','kotwica','kusza_vi','kusza_vi_reaper'):
        root=json.loads(files[f'assets/{ns}/items/{key}.json'])['model']
        assert root['property']=='minecraft:charge_type'
        loaded=next(c['model'] for c in root['cases'] if c['when']=='arrow')
        use=root['fallback']
        assert use['property']=='minecraft:using_item'
        draw=use['on_true']
        assert draw['property']=='minecraft:crossbow/pull'
        stages=[use['on_false'],draw['fallback'],*(e['model'] for e in draw['entries']),loaded]
        names=[s['model'].split('/')[-1] for s in stages]
        assert len(set(names))==5 and all(n in models for n in names)
        assert len(models[names[-1]]['elements'])>len(models[names[0]]['elements'])
verify_crossbow()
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
def preview():
    f=ctx.simple_framebuffer((1400,640),components=3,samples=4)
    dst=ctx.simple_framebuffer(f.size,components=3)
    f.use();ctx.enable(gl.DEPTH_TEST)
    verts=[]
    for i,name in enumerate(('ostrze_rezonansu','przelamanie','kostur','kusza','kotwica')):
        for el in models[name]['elements']:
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
                        fac=.63 if i>=3 else .96
                        verts.append([x*fac*.978+zp*.21+[-29,-16,-2,12,26][i],y*fac-1.6,zp*.978-x*.21,*col,[4,6,2,7,8][i]])
    vao=ctx.simple_vertex_array(program,ctx.buffer(np.array(verts,'f4').tobytes()),'pos','ink','kind')
    frames=[]
    for k in range(32):
        f.clear(.027,.049,.107)
        program['seconds'].value=k/16.
        vao.render();ctx.copy_framebuffer(dst,f)
        frames.append(Image.frombytes('RGB',f.size,dst.read(components=3)).transpose(Image.Transpose.FLIP_TOP_BOTTOM))
    frames[0].save(dest/'Modele.png')
    frames[0].save(dest/'Rezonans.webp',save_all=True,append_images=frames[1:],duration=62,loop=0,quality=91)
    assert frames[0].tobytes()!=frames[10].tobytes()
preview()
