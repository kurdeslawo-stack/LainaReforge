"""Parametric equipment, sculpted relics and nine-slice tooltip art."""
from PIL import Image,ImageDraw
from io import BytesIO

def encode(im):
    stream=BytesIO()
    im.save(stream,format="PNG")
    return stream.getvalue()

def atlas(legs=False):
    im=Image.new("RGBA",(128,64))
    ink=ImageDraw.Draw(im)
    dark="#100e22"; gold="#edab4f"; light="#ffebae"; aqua="#45f6f7"; glow="#c7ffff"
    def plate(u,v,w,h,kind):
        def rect(x,y,r,b,c):ink.rectangle((u+x,v+y,u+r,v+b),fill=c)
        def path(points,c):ink.line([(u+x,v+y) for x,y in points],fill=c)
        def jewel(x,y,r):
            for i,c in enumerate([dark,gold,"#0874a5",aqua,glow][:r+1]):
                s=r-i
                ink.polygon([(u+x,v+y-s),(u+x+s,v+y),(u+x,v+y+s),(u+x-s,v+y)],fill=c)
        top={"boot":11,"belt":18}.get(kind,0)
        end={"arm":12,"belt":23}.get(kind,h-1)
        for y in range(top,end+1):
            for x in range(w):
                k=min(x,w-1-x)
                col=["#141326","#514378","#352d5a","#24213e","#201936"] [min(k,4)]
                rect(x,y,x,y,col if (y+k//3)%6 else dark)
        for y,c in [(top,gold),(top+1,"#965329"),(end-1,gold),(end,dark)]:
            rect(0,y,w-1,y,c)
        if kind=="helm":
            rect(3,6,12,15,(0,0,0,0))
            for s in (1,-1):
                def wing(x):return x if s==1 else 15-x
                path([(wing(0),2),(wing(6),6),(wing(7),6)],light)
                path([(wing(2),7),(wing(5),8)],aqua)
                path([(wing(2),8),(wing(2),14),(wing(4),15)],gold)
            jewel(7,3,3)
        if kind in ("chest","back"):
            for y in (1,5,11,15):
                path([(0,y),(7,y+5),(8,y+5),(15,y)],gold if y in (1,11) else "#7765aa")
                path([(1,y+1),(7,y+6),(8,y+6),(14,y+1)],dark)
            rect(7,3,8,17,"#157e99")
            jewel(7,9,5);jewel(8,9,4)
            rect(7,8,8,10,glow)
        if kind in ("arm","boot","leg"):
            y={"arm":5,"boot":16,"leg":10}[kind]
            path([(0,y),(3,y+4),(4,y+4),(7,y)],gold)
            jewel(3,y,3)
            if kind=="arm":rect(0,10,7,10,aqua)
        if kind=="belt":rect(0,20,w-1,20,"#79423a");jewel(w//2,20,2)
    for x,w in [(0,8),(8,8),(16,8),(24,8)]:
        plate(x,40,w,24,"leg" if legs else "boot")
    for x,w in [(32,8),(40,16),(56,8),(64,16)]:
        plate(x,40,w,24,"belt" if legs else "chest" if x==40 else "back" if x==64 else "side")
    if not legs:
        for x in range(0,64,16):plate(x,16,16,16,"helm" if x==16 else "side")
        for x in range(80,112,8):plate(x,40,8,24,"arm")
        for box in [(16,0,31,15),(40,32,55,39),(88,32,95,39),(8,32,23,39)]:
            ink.rectangle(box,fill="#30284d",outline="#d79248")
        ink.line([(16,7),(31,7)],fill=aqua)
    return im

def tip(style,frame):
    col={"sun":"#ff973e","storm":"#4eeaff","void":"#be93ff","forge":"#f2ca78"}[style]
    im=Image.new("RGBA",(100,100))
    draw=ImageDraw.Draw(im)
    if not frame:
        draw.rounded_rectangle((5,5,94,94),4,fill=(10,9,24,248))
        for y in range(9,91):
            t=(91-y)/82
            draw.line((7,y,92,y),fill=tuple(9+int(int(col[i:i+2],16)*.11*t) for i in [1,3,5])+(249,))
    else:
        draw.rounded_rectangle((5,5,94,94),4,outline=col)
        draw.rounded_rectangle((6,6,93,93),3,outline="#50385a")
        for a in (5,94):
            for b in (5,94):
                draw.polygon([(a,b-4),(a+4,b),(a,b+4),(a-4,b)],fill="#231833",outline=col)
                draw.point((a,b),fill="#fffada")
    return im

def wings(flash=False):
    # ElytraModel uses a mirrored 10 x 20 x 2 cuboid at UV (22, 0).
    sheet=Image.new("RGBA",(256,128))
    face=Image.new("RGBA",(40,80))
    d=ImageDraw.Draw(face)
    rim="#fff6bb" if flash else "#f2ae4b"
    core="#ffffff" if flash else "#54f4ff"
    stone="#128dbb" if flash else "#382d68"
    for i in range(3):
        x=1+i*10
        y=52+i*13
        d.polygon([(x,7),(x+8,2),(x+17,y-13),(x+12,y),(x+5,y-11)],fill="#110f29",outline=rim,width=2)
        d.line([(x+5,9),(x+11,y-13)],fill=stone,width=5)
        d.line([(x+5,9),(x+11,y-10)],fill=core,width=2)
    d.polygon([(0,14),(7,1),(24,0),(39,10),(36,23),(24,17),(14,27)],fill="#201637",outline=rim,width=2)
    for radius,color in [(12,rim),(10,stone),(7,core),(3,"#ffffff")]:
        d.polygon([(15,13-radius),(15+radius,13),(15,13+radius),(15-radius,13)],fill=color)
    sheet.paste(face,(96,8))
    sheet.paste(face.transpose(Image.Transpose.FLIP_LEFT_RIGHT),(144,8))
    edge=ImageDraw.Draw(sheet)
    edge.rectangle((103,2,122,7),fill=rim)
    edge.rectangle((136,47,143,69),fill=stone,outline=rim)
    return sheet

def install(put,ns):
    layers={}
    for layer in ("humanoid","humanoid_leggings"):
        layers[layer]=[{"texture":ns+":egida"}]
        put(f"assets/{ns}/textures/entity/equipment/{layer}/egida.png",encode(atlas(layer.endswith("leggings"))))
    put(f"assets/{ns}/equipment/egida.json",{"layers":layers})
    for name in ("egida_set","egida_flash"):
        put(f"assets/{ns}/textures/entity/equipment/wings/{name}.png",encode(wings(name=="egida_flash")))
        put(f"assets/{ns}/equipment/{name}.json",{"layers":{**layers,"wings":[{"texture":ns+":"+name}]}})
    black=wings()
    px=black.load()
    for x in range(black.width):
        for y in range(black.height):
            r,g,b,a=px[x,y]
            if a:px[x,y]=(177,65,255,a) if g>220 else (54,18,83,a) if r>155 else (12,6,24,a)
    put(f"assets/{ns}/textures/entity/equipment/wings/egida_debt.png",encode(black))
    put(f"assets/{ns}/equipment/egida_debt.json",{"layers":{**layers,"wings":[{"texture":ns+":egida_debt"}]}})
    for style in ("sun","storm","void","forge"):
        for part in ("frame","background"):
            path=f"assets/{ns}/textures/gui/sprites/tooltip/{style}_{part}.png"
            put(path,encode(tip(style,part=="frame")))
            put(path+".mcmeta",{"gui":{"scaling":{"type":"nine_slice","width":100,"height":100,"border":9}}})

def sculpt(name,b,g):
    if name=="wings":
        for s in (-1,1):
            for i in range(3):
                x=s*(10-i*1.35);y=3-i*4
                b(x,y,3,13-i*2,1.3,0,i,-45*s)
                b(x,y,2.4,12-i*2,1.5,6,i,-45*s)
                b(x,y,1.9,11-i*2,1.65,2,i,-45*s)
                b(x,y,.6,10-i*2,1.85,11 if i==0 else 9,i,-45*s)
                g(s*(16-i*2),y+5-i,1.55,i)
            g(s*5,0,3,0)
        g(0,0,4)
    elif name=="helm":
        b(0,3,13,7,10,2);b(0,0,13,1,11,6)
        for s in (-1,1):
            b(5*s,-3,3,7,10,1);b(5*s,-6,3,1,11,6)
            b(6*s,5,2,8,2,6,4,-22.5*s)
        g(0,2,3,5)
    elif name=="pancerz":
        b(0,-1,11,14,7,2)
        for s in (-1,1):
            b(6*s,4,5,6,8,1);b(s*6,6,5,1,9,6)
            for y in (-4,1):b(s*3,y,7,1,8,6,0,s*22.5)
        g(0,1,4,4)
    else:
        if name=="nogi":b(0,6,13,4,6,6);g(0,6,2,3)
        for s in (-1,1):
            x=s*3.6
            b(x,-1,5.7,13 if name=="nogi" else 10,6,2)
            if name=="buty":b(x,-5,6,4,9,1,1)
            b(x,-6,6,1,10,6);g(x,-1,2.6,3)

