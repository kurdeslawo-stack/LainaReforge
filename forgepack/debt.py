"""Death Debt: ivory reliquary, moving gilded orbits and countdown dial."""
from PIL import Image,ImageDraw
from math import sin,cos,tau
from egida import encode

def orbit():
    sheet=Image.new("RGBA",(128,128*32))
    for f in range(32):
        frame=Image.new("RGBA",(128,128))
        d=ImageDraw.Draw(frame)
        t=tau*f/32
        for n in range(3):
            a=t*(1 if n!=1 else -1)+n*tau/3
            def pos(b):
                x=(59-4*n)*cos(b)
                y=(28+11*sin(t*2+n))*sin(b)
                return (64+x*cos(a)-y*sin(a),64+x*sin(a)+y*cos(a))
            for w,col in [(5,"#482049"),(3,"#da8129"),(1,"#fff4a8")]:
                d.line([pos(tau*i/96) for i in range(97)],fill=col,width=w)
            for k in range(4):
                x,y=pos(t*2+k*tau/4)
                d.polygon([(x,y-5),(x+4,y),(x,y+5),(x-4,y)],fill="#efc263",outline="#3a1841")
                d.rectangle((x-1,y-1,x+1,y+1),fill="#fffbd8")
        sheet.paste(frame,(0,128*f))
    return encode(sheet)

def sculpt(b,g):
    b(0,1.1,8.4,6,5.1,5)
    b(0,1.4,8,5.8,5.5,7)
    b(0,4.35,6.6,1,4,7)
    b(0,-2.5,5.6,2.1,4,5)
    for side in (-1,1):
        for z in (-1,1):
            b(side*2,1.1,3.2,2.6,.38,0,2.82*z)
            b(side*2,1.05,2.1,1.8,.47,8,2.95*z)
            b(side*2,.95,1.25,1.15,.59,4,3.05*z)
            b(side*2,.91,.55,.72,.72,13,3.15*z)
            b(side*2.7,2.25,.48,2.5,.4,9,3.2*z,-22.5*side)
            b(side*2.1,2.68,3.7,.58,.52,5,3*z,22.5*side)
            b(0,-.8,1,1,.41,0,2.8*z,45)
            for i in range(3):
                b(side*(.45+i*.89),-2.55,.7,1.5-i*.25,.82,7,2.2*z)
        b(side*4.2,3.6,.9,3.1,1.9,6,0,-22.5*side)
        b(side*4.85,5.6,.58,1.9,1,7)
        b(side*3,-3.6,.58,2,1,6,0,-22.5*side)
        # Gold-edged feathers sweep outward behind the cheekbones.
        for i in range(3):
            x=side*(6.12-i*.53)
            y=2.67-i*2.41
            h=3.82-i*.46
            for w,dy,z,ink in [(1.37,0,1.56,0),(1.15,.06,1.74,6),(.78,.1,1.86,9),(.32,.14,2,13)]:
                b(x+side*dy,y+dy,w,h-(1.37-w)*.61,z,ink,0,-45*side)
            b(side*(4.98-.36*i),y-1.23,.9,.9,2.1,7,0,45)
    for z in (-3,3):
        g(0,4.42,2.13,z)
        b(0,6.12,.65,2.15,.85,6,z)
        b(0,6.67,.43,1.64,.92,13,z)
    g(0,-5,2)
    b(0,-6.7,.55,2,.56,6)

def dial(b,g,hand):
    if hand:
        b(0,2.9,.45,6,.45,7,1.4)
        b(0,5.4,1.2,1.2,.6,12,1.55,45)
        g(0,0,1.6,1.5)
        return
    for i in range(32):
        t=tau*i/32
        b(7*cos(t),7*sin(t),1.48,1.48,.65,6 if i%2 else 7)
        if i%2==0:
            b(5.85*cos(t),5.85*sin(t),.7,.7,.64,9 if i%4 else 12,.2,45)
    for s in (-1,1):
        for x,y in [(s*7,0),(0,s*7)]:g(x,y,1.7)

