"""Small original 3D sigils. Standalone overlay and full Rezonans build share these files."""
from pathlib import Path
import json
import math
import struct
import zipfile
import zlib

PALETTES = {
    'pact_blood': ('281222', '761d37', 'e03948', 'ffa06e', 'fff1b1'),
    'pact_flux': ('170e35', '442181', 'ac56fa', 'e09aff', 'fcf4ff'),
    'duet_arc': ('231838', '45559e', '28c4ed', 'ffbd43', 'fffcbb'),
    'duet_vortex': ('2c0f27', 'a82c23', 'ff6628', 'ffc64a', 'fff7c8'),
    'duet_storm': ('1a1349', '663db1', '5376ff', '45dcff', 'c5ffff')
}


def texture(colors):
    def chunk(tag, data):
        return struct.pack('>I', len(data))+tag+data+struct.pack('>I', zlib.crc32(tag+data))
    pixels = bytearray()
    for frame in range(12):
        for y in range(16):
            pixels.append(0)
            for x in range(16):
                i = min(4, x//3)
                gain = .92 if i < 2 else .81+.19*math.cos(math.tau*(frame/12-y/16))
                pixels.extend(round(c*gain) for c in bytes.fromhex(colors[i]))
                pixels.append(255)
    header = struct.pack('>IIBBBBB', 16, 192, 8, 6, 0, 0, 0)
    return b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR', header)+chunk(b'IDAT', zlib.compress(pixels))+chunk(b'IEND', b'')


def geometry(name):
    parts = []

    def facet(x, y, width, height, ink, angle=0, z=0, depth=.8):
        x, y, z = x+8, y+8, z+8
        u = 3*ink+.25
        face = {'texture':'#seal', 'uv':[u, .25, u+2.5, 15.75]}
        element = {'from':[x-width/2, y-height/2, z-depth/2],
                   'to':[x+width/2, y+height/2, z+depth/2],
                   'light_emission':15 if ink >= 2 else 4,
                   'faces':dict.fromkeys(('north','south','east','west','up','down'), face)}
        if angle:
            element['rotation'] = {'origin':[x,y,z], 'axis':'z', 'angle':angle}
        parts.append(element)

    def jewel(x, y, size):
        for fraction, ink, depth in ((1,0,1.1),(.82,2,1.25),(.5,3,1.45),(.25,4,1.6)):
            facet(x,y,size*fraction,size*fraction,ink,45,depth=depth)

    if name == 'pact_blood':
        # Drop of ruby between two split, inward-facing horns.
        for sign in (-1,1):
            facet(4.6*sign,-1.7,1.35,6.1,1,-45*sign)
            facet(4.9*sign,-1.75,.48,6.2,3,-45*sign,depth=1)
            facet(5.89*sign,2.1,1.1,5,2,22.5*sign)
            facet(1.05*sign,2.6,1.2,5.25,2,22.5*sign)
        jewel(0,-.8,5.5)
        jewel(0,-6,1.75)
    elif name == 'pact_flux':
        # Fractured hourglass, with suspended sand.
        for sign in (-1,1):
            facet(0,5.45*sign,10.5,1.2,1)
            facet(0,5.45*sign,8.5,.4,4,depth=1)
            for side in (-1,1):
                facet(2.45*side,3.04*sign,.88,5.9,2,-45*side*sign)
                jewel(5.3*side,5.45*sign,1.6)
            facet(0,sign*4,4.7,.7,3)
            facet(0,sign*3.1,2.9,.61,4)
        jewel(0,0,2.5)
    elif name == 'duet_arc':
        for sign in (-1,1):
            for i in range(6):
                a = i*math.pi/8
                facet(5.9*sign*math.cos(a),5.9*sign*math.sin(a),1.2,1.2,2+i%2,45)
            facet(sign*1.1,sign*2.7,1.3,6.7,3,-22.5)
            facet(sign*1.1,sign*2.7,.54,6.2,4,-22.5,depth=1)
        facet(0,0,5.1,.95,4,22.5)
    else:
        arms = 3 if name=='duet_vortex' else 4
        for arm in range(arms):
            for i in range(11):
                a = math.tau*arm/arms+i*(.19 if arms==3 else -.14)
                r = 2+.48*i
                size = 1.66-.1*i
                facet(math.cos(a)*r,math.sin(a)*r,size,size,2+i%3,45,z=.24*math.sin(a))
        jewel(0,0,2.5)
    for part in parts:
        assert all(0 <= a < b <= 16 for a,b in zip(part['from'],part['to']))
    return parts


def install(put, ns):
    for name, colors in PALETTES.items():
        path = 'assets/'+ns
        key = ns+':item/'+name
        put(f'{path}/textures/item/{name}.png', texture(colors))
        put(f'{path}/textures/item/{name}.png.mcmeta', {'animation':{'frametime':2,'interpolate':True}})
        put(f'{path}/models/item/{name}.json', {'textures':{'seal':key,'particle':key},
            'elements':geometry(name),'gui_light':'front','display':{'gui':{'rotation':[0,9,0]}}})
        put(f'{path}/items/{name}.json', {'model':{'type':'minecraft:model','model':key}})


if __name__ == '__main__':
    dest = Path(__file__).resolve().parents[1]/'target/rezonans/Pieczecie-26.3.zip'
    dest.parent.mkdir(exist_ok=True,parents=True)
    with zipfile.ZipFile(dest,'w',zipfile.ZIP_DEFLATED) as archive:
        def write(path, value):
            info = zipfile.ZipInfo(path, date_time=(2026,1,1,0,0,0))
            info.create_system = 3
            info.external_attr = 0o100644 << 16
            archive.writestr(info, value if isinstance(value,bytes) else json.dumps(value,ensure_ascii=False),compress_type=zipfile.ZIP_DEFLATED)
        write('pack.mcmeta',{'pack':{'description':'Rezonans • Pieczęcie','min_format':[97,1],'max_format':[97,1]}})
        install(write,'laina_rezonans')
    print(dest)
