"""Two orthographic views of the equipment on a standard mannequin."""
from build import models,palette,dest,egida
import moderngl as gl
import numpy as np
from PIL import Image
import math

ctx=gl.create_standalone_context(require=330)
buf=ctx.simple_framebuffer((1200,700),components=3,samples=4)
dst=ctx.simple_framebuffer(buf.size,components=3)
buf.use()
ctx.enable(gl.DEPTH_TEST)
buf.clear(.042,.038,.102)
program=ctx.program(vertex_shader="""#version 330
in vec3 point,ink;
out vec3 rgb;
uniform float angle,center;
void main(){
 float s=sin(angle),c=cos(angle);
 float x=point.x*c+point.z*s,z=point.z*c-point.x*s;
 gl_Position=vec4(center+x/38.,(point.y-16.-z*.125)/22.,-z/60.,1.);
 rgb=ink;
}
""",fragment_shader="""#version 330
in vec3 rgb;
out vec4 color;
void main(){color=vec4(rgb,1.);}
""")
verts=[]
def box(center,size,uv=None,color='18142b',angle=0):
    c,s=math.cos(angle),math.sin(angle)
    for axis in range(3):
        for sign in (-1,1):
            hor,ver=[(2,1),(0,2),(0,1)][axis]
            tex=None
            if uv:
                im,u,v,w,h,d=uv
                a,b,r,t=[[(u,v+d,d,h),(u+d+w,v+d,d,h)],[(u+d+w,v,w,d),(u+d,v,w,d)],[(u+2*d+w,v+d,w,h),(u+d,v+d,w,h)]][axis][sign>0]
                tex=im.crop((a,b,a+r,b+t))
            else:r=t=1
            for i in range(r):
                for j in range(t):
                    px=tex.getpixel((i,j)) if tex else (*bytes.fromhex(color),255)
                    if not px[3]:continue
                    rgb=np.array(px[:3])/255*[.76,.86,1][axis]
                    for du,dv in [(0,0),(1,0),(1,1),(0,0),(1,1),(0,1)]:
                        p=[0.,0.,0.]
                        p[axis]=sign*.5
                        p[hor]=(i+du)/r-.5
                        p[ver]=.5-(j+dv)/t
                        x,y,z=np.multiply(p,size)
                        verts.append([*np.add(center,(c*x-s*y,c*y+s*x,z)),*rgb])
plate,legs=egida.atlas(),egida.atlas(True)
box((0,28,0),(8,8,8))
box((0,27,4.1),(5,.5,.1),color='30fbff')
box((0,28,0),(10,10,10),(plate,0,0,16,16,16))
box((0,18,0),(10,14,6),(plate,32,32,16,24,8))
for side in [-1,1]:
    box((6*side,18,0),(4,12,4),color='251e3e')
    box((6*side,18,0),(6,14,6),(plate,80,32,8,24,8))
    box((2*side,6,0),(5,13,5),(legs,0,32,8,24,8))
    box((2*side,6,0),(6,14,6),(plate,0,32,8,24,8))
for side in [-1,1]:
    face=egida.wings().crop((96,8,136,88))
    if side<0:face=face.transpose(Image.Transpose.FLIP_LEFT_RIGHT)
    uv=Image.new("RGBA",(84,81))
    uv.paste(face,(1,1));uv.paste(face,(42,1))
    first=len(verts)
    box((0,0,0),(12,22,2),(uv,0,0,40,80,1))
    c,s=math.cos(math.pi/12),math.sin(math.pi/12)
    for vertex in verts[first:]:
        x,y,z=vertex[:3]
        y-=10
        y,z=c*y-s*z,s*y+c*z
        vertex[:3]=[side*5+c*x-side*s*y,24+c*y+side*s*x,z-4]
vao=ctx.simple_vertex_array(program,ctx.buffer(np.array(verts,'f4').tobytes()),'point','ink')
for angle,center in [(.33,-.5),(3.48,.5)]:
    program['angle'].value=angle
    program['center'].value=center
    vao.render()
ctx.copy_framebuffer(dst,buf)
Image.frombytes("RGB",dst.size,dst.read()).transpose(Image.Transpose.FLIP_TOP_BOTTOM).save(dest/'Egida.png')

