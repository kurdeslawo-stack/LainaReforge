"""GPU turntable of the in-pack cuboids and 32 actual animated ring frames."""
from build import models,ivory,dest,debt
from PIL import Image
import moderngl as gl,numpy as np,math,io
ctx=gl.create_standalone_context(require=330)
buf=ctx.simple_framebuffer((640,640),components=3,samples=4)
dst=ctx.simple_framebuffer(buf.size,components=3)
buf.use();ctx.enable(gl.DEPTH_TEST)
shader=ctx.program(vertex_shader="""#version 330
in vec3 point,ink;
out vec3 rgb;
out vec2 uv;
uniform float angle;
void main(){
 float s=sin(angle),c=cos(angle);
 float x=point.x*c+point.z*s,z=point.z*c-point.x*s;
 gl_Position=vec4(x/9.3,(point.y+0.18)/9.3,-z/25.,1.);
 uv=vec2(point.x/16.+.5,.5-point.y/16.);
 rgb=ink;
}
""",fragment_shader="""#version 330
in vec3 rgb;
in vec2 uv;
uniform sampler2D rings;
out vec4 color;
void main(){
 if(rgb.r<0.){color=texture(rings,uv);if(color.a<.5)discard;}
 else color=vec4(rgb,1.);
}
""")
v=[]
for el in models["dlug_smierci"]["elements"]:
    a,b=np.array(el["from"])-8,np.array(el["to"])-8
    ring=el['faces']['north']['texture']=='#orbit'
    col=np.array([-1.,0,0]) if ring else np.array(list(bytes.fromhex(ivory[int(el["faces"]["north"]["uv"][0])])))/255.
    theta=math.radians(el.get('rotation',{}).get('angle',0))
    c,s=math.cos(theta),math.sin(theta)
    for axis in range(3):
        for sign in (-1,1):
            for x,y in [(0,0),(1,0),(1,1),(0,0),(1,1),(0,1)]:
                p=np.roll([sign*.5,x-.5,y-.5],axis)*(b-a)
                v.append([*(p@np.array([[c,s,0],[-s,c,0],[0,0,1]])+(a+b)*.5),*(col*[.67,.8,1.][axis])])
vao=ctx.simple_vertex_array(shader,ctx.buffer(np.array(v,'f4').tobytes()),'point','ink')
sheet=Image.open(io.BytesIO(debt.orbit()))
tex=ctx.texture((128,128),4);tex.filter=gl.NEAREST,gl.NEAREST;tex.use()
frames=[]
for i in range(32):
    tex.write(sheet.crop((0,i*128,128,i*128+128)).tobytes())
    buf.clear(.055,.027,.105)
    shader['angle'].value=.34*math.sin(math.tau*i/32)
    vao.render();ctx.copy_framebuffer(dst,buf)
    frames.append(Image.frombytes('RGB',dst.size,dst.read()).transpose(Image.Transpose.FLIP_TOP_BOTTOM))
frames[1].save(dest/'Dlug.png')
frames[0].save(dest/'Dlug.webp',save_all=True,append_images=frames[1:],duration=50,loop=0,quality=95)

