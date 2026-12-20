"""Parametric cutout meshes for the two weapon schools. No borrowed textures."""
from math import cos,sin,atan2,hypot,pi,sqrt,tau
import struct,zlib

sun='0c0914 24132a 442038 8c3030 b75539 c25a22 ffb332 fff5a9 c11b27 f63015 ff720e ffbb26 fff98a fffff6 ff422b ffd36a'.split()
storm='080e25 181336 262055 46368a 956cfa 4169ae 77caee e4ffff 7218ef 9c46ff 225dff 47dcff a7ffff ffffff e289ff ddfaff'.split()

def install(put,ns):
    def tile(name,shape,size=128):
        def chunk(t,x):return struct.pack('>I',len(x))+t+x+struct.pack('>I',zlib.crc32(t+x))
        raw=bytearray()
        for row in range(size):
            raw.append(0)
            for col in range(size):
                x=(col+.5)*2/size-1
                y=1-(row+.5)*2/size
                c=shape(x,y)
                raw.extend(bytes.fromhex(c+'ff') if c else b'\0\0\0\0')
        img=b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('>IIBBBBB',size,size,8,6,0,0,0))+chunk(b'IDAT',zlib.compress(raw,9))+chunk(b'IEND',b'')
        path='assets/'+ns
        put(path+'/textures/item/'+name+'.png',img)
        tex=ns+':item/'+name
        face=dict(texture='#vfx',uv=[0,0,16,16],tintindex=0)
        el={'from':[0,0,7.99],'to':[16,16,8.01],'shade':False,'light_emission':15,
            'faces':{'north':face,'south':dict(face,uv=[16,0,0,16])}}
        put(path+'/models/item/'+name+'.json',{'textures':{'vfx':tex,'particle':tex},'elements':[el],'gui_light':'front'})
        put(path+'/items/'+name+'.json',{'model':{'type':'minecraft:model','model':tex,'tints':[{'type':'minecraft:constant','value':0xfbeff9-0x1000000}]}})
    def arc(x,y):
        if abs(x)>.987:return
        z=sqrt(1-x*x)
        u=(y-(.91*z-.57))
        t=(x+1)*.5
        w=.23*z*z*(.82+.24*sin(t*19)+.13*sin(t*53))
        if abs(u)<.025*z+.007:return 'fffde0'
        if 0<u<.07*z:return 'ffb427'
        if -w<u<0:return 'ffec71' if u>-.06 else 'ff7514' if u>-.135 else 'ff3720'
        if abs(u-.13*z)<.012 and sin(t*23)>.06:return 'ffdd8f'
        if abs(u+.34*z)<.014 and sin(t*11)<0:return 'ff4b11'
        if -.43*z<u<-.12 and sin(90*x+u*5)*sin(80*u+23*x)>.91:return 'ffae21'
    def seal(x,y,c,black):
        a=atan2(y,x);r=hypot(x,y)
        d=abs((a*12/tau+.5)%1-.5)
        if black and r<.52:return '110919' if r<.48 else '6b1222'
        if abs(r-.54)<.023:return c[13]
        if abs(r-.6-.028*sin(8*a+sin(a*15)))<.017:return c[11]
        if .57<r<.84 and d+abs(.72-r)*2<.24:return c[12] if d+abs(.72-r)*2>.16 else c[8]
        if abs(r-.81)<.008 or .832<r<.87 and sin(48*a)>.3:return c[10]
        if r>.58 and r<.98 and d<(.985-r)*.18:return c[7]
        if not black and abs(max(abs(x),abs(y))-.34)<.014:return c[11]
        if not black and abs(abs(x)+abs(y)-.46)<.018:return c[9]
    def bolt(x,y):
        k=y*3.2
        path=.15*sin(k*2.7)+.12*sin(k*5.7)+.048*sin(28*k)
        dx=abs(x-path)
        if dx<.058:return 'ffffff'
        if dx<.13:return '6ef6ff'
        if dx<.22:return '4735e8'
        if abs(dx-.36-.29*sin(8*y))<.035 and y>-.45:return 'bba4ff'
    def gravity(x,y):
        r=hypot(x,y)
        a=atan2(y,x)
        if r<.31:return '090316'
        if r<.36:return 'fff4dc'
        if r<.4:return 'ffab4b'
        if r<.97:
            wave=sin(a*4+r*14+sin(a*4+r*8)*.55)
            if wave>.94:return 'bdfff4'
            if wave>.68:return '3bdddb'
            if wave>r-.85:return '732cff'
            if r<.55:return '301261'
    def glyph(x,y):
        r=hypot(x,y)
        a=atan2(y,x)
        if .92<r<.945 and cos(16*a)>.1:return 'a589ff'
        if abs(r-.81-.075*cos(8*a))<.018:return '48ffdb'
        if abs(r-.71)<.013:return 'f9c054'
        if abs(r-.55-.12*sin(4*a))<.013:return 'b58afa'
        if abs(r-.84)+abs(sin(4*a))*.6<.11:return 'fff5b5'
    tile('rift_core',gravity)
    tile('rift_disc',glyph)
    tile('solar_arc',arc)
    tile('black_sun',lambda x,y:seal(x,y,sun,True))
    tile('gate',lambda x,y:seal(x,y,storm,False))
    tile('fork',bolt,96)

def sword(block,gem,grip,stage):
    grip(-10,-4)
    for i in range(7):
        block(0,-9.6+i*.8,1.52,.23,1.54,8+i%2,0,22.5)
    # Back spine, inset obsidian bevel, hot cutting edge and a channel of moving fire.
    for i,(lo,hi,x,w) in enumerate([(-3,1,0,4.35),(1,4,0,4.8),(4,7,.25,4.4),(7,10,.5,3.98),
                                      (10,12,.95,3.36),(12,13.4,1.4,2.7),(13.4,14.7,1.96,1.82),(14.7,15.8,2.48,.93)]):
        y=(lo+hi)/2
        for frac,offset,d,c in [(1,0,1.1,0),(.93,-.016,1.23,9),(.84,.018,1.33,2),(.68,.049,1.44,0),
                                (.34,-.06,1.5,8),(.2,-.08,1.57,10+int(stage>0)),(.057,-.09,1.63,13)]:
            block(x+w*offset,y,w*frac,hi-lo,d,c)
        if i<6:block(x-w*.473,y,.135,hi-lo,1.38,12)
        if i in (0,2,4):block(x+w*.38,y,.26,1.18,1.66,6,0,-22.5)
    for s in (-1,1):
        for i in range(4):
            x=s*(1.72+i*.91);y=-3.45+i*.79+.12*i*i
            block(x,y,1.7,2.88,1.88,0,0,-s*45)
            block(x,y,1.18,2.65,2.02,5,0,-s*45)
            block(x,y+.13,.69,2.2,2.11,7 if i==3 else 2,0,-s*45)
        for i in range(3):
            block(s*(2.94+.9*i),-3.42+.5*i,.62,2.34,1.1,8+i,0,-s*45)
        block(s*3.1,-4.72,.89,2.72,1.09,5,0,s*45)
        block(s*3.1,-4.72,.43,2.93,1.21,11,0,s*45)
        for i in range(stage+1):
            x=s*(3.25+.55*stage-.12*i)+(.1*i if s>0 else 0)
            y=2.85+3.1*i
            block(x,y,1.05,2.26,1,8,0,-22.5*s)
            block(x,y+.32,.53,2.25,1.12,11,0,-22.5*s)
            block(x+.61*s,y+1.89,.38,.38,.58,7,0,45)
    for z in (-1.32,1.32):
        for i in range(16):
            a=i*tau/16
            block(1.81*cos(a),-2.85+1.81*sin(a),.73,.73,.68,6 if i%2 else 12,z,45)
        block(0,-2.85,2.43,2.43,.79,0,z,45)
        block(0,-2.85,1.17,1.17,.92,9,z,45)
        block(0,-2.85,.44,2.3,1.07,13,z)
    for i in range(3):
        x=.55+i*.2;y=.54+i*2.88
        block(x,y,.99,.99,1.67,5,0,45)
        block(x,y,.7,.7,1.73,12 if i<=stage else 1,0,45)

def bow(block,gem,grip,armed):
    grip(-7,6)
    for i in range(3):block(0,.66,3.05-i*.81,12-i*.18,1.78+.12*i,[0,3,11][i])
    for s in (-1,1):
        for i in range(7):
            x=s*(1.5+1.29*i);y=2.4+2.18*sin(i*.78)
            block(x,y,1.76,3.18,1.8,0)
            block(x,y,1.82,2.06,1.93,3)
            block(x,y+.14,1.83,.77,2.01,10+i%3)
        for i in range(4):
            x=s*(3.01+1.93*i+int(armed)*.6);y=5.1-.86*i+int(armed)*.9
            h=6.9-.94*i
            for w,d,c in [(1.84,1.15,0),(1.6,1.22,8),(1.03,1.3,10),(.45,1.4,12)]:
                block(x,y,w,h,d,c,0,-s*22.5)
            if armed:block(x+1.71*s,y+h*.51+.95,.68,.68,1.13,13,0,45)
        gem(10*s,.48,1.68)
        block(5*s,-1.62,10.8,.21,.23,11,-1.3,22.5*s)
        block(1.48*s,7.3,.51,3.2,1.2,12,0,-22.5*s)
    for z in (-1.42,1.42):gem(0,2.54,3.36,z)
    if armed:
        block(0,5,.36,13,1.26,13,2.1)
        gem(0,11.46,1.93,2.1)
