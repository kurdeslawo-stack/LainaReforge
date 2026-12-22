"""Original 16 px inventory sprites. Hand models keep their own animated materials."""
import struct
import zlib

SWORDS = ('ostrze_rezonansu', 'ostrze_rezonansu_naladowane', 'przelamanie')
BOWS = ('kusza', 'naciag_0', 'naciag_1', 'naciag_2', 'kotwica', 'rakieta')
STATES = SWORDS + ('kostur',) + BOWS
BASE = ('', '_vi', '_vi_reaper')
TIERS = ('_l1','_l2','_l3','_l4') + BASE + ('_vi_m','_vi_reaper_m','_full','_vi_full','_vi_reaper_full','_vi_m_full','_vi_reaper_m_full')


def sprite(state, tier):
    # Ink, shadow, metal, reflection, energy, highlight, binding, brass.
    if '_reaper' in tier:
        ramp = '200e20 411635 772454 ac346f ef5298 ffd6da 612344 dd7090'
    elif state in SWORDS:
        ramp = '26151b 51252a 963630 d9542b ff932d ffe584 673328 e59946'
    elif state == 'kostur':
        ramp = '191629 352949 564473 9578bf 54d5df e1ffff 845438 e6ae52'
    else:
        ramp = '0e172c 1a2848 28457b 3866a5 58bdde dbf9ff 483371 a38bd9'
    colors = [bytes.fromhex(c+'ff') for c in
              (ramp+' 655f5d c3934b f8edcf c63938').split()]
    pixels = {}

    def dot(x, y, color):
        assert 0 <= x < 16 and 0 <= y < 16
        pixels[x, y] = color

    def shaft():
        for i in range(1, 12):
            dot(i, 15-i, 2 if i%3 else 3)
            dot(i, 16-i, 1)

    if state in SWORDS:
        stage = SWORDS.index(state)
        shaft()
        for i in range(5, 15):
            dot(i, 15-i, 3 + int(stage > 0))
            dot(i, 14-i, 4 + int(stage == 2 or i in (9, 13)))
            dot(i, 16-i, 2 + int(stage == 2))
        for i in range(-3, 4):
            dot(5+i, 10+i, 7 if abs(i) == 2 else 6)
            dot(5+i, 11+i, 1)
        for x,y in [(2,6),(9,13)]:
            dot(x,y,7)
            if tier.startswith('_vi'):
                dot(x+1,y-1,4)
                dot(x+1,y,2)
        dot(5,10,5 if stage else 4)
        dot(1,14,7)
        if stage:
            dot(8,4,4)
        if stage == 2:
            dot(12,6,5)
            dot(6,5,4)
    elif state == 'kostur':
        shaft()
        for i in (2,7,9):
            dot(i,15-i,7)
            dot(i,16-i,6)
        for x in range(-3,4):
            dy = 3-abs(x)
            dot(11+x,4-dy,3 if x <= 0 else 2)
            dot(11+x,4+dy,7 if abs(x)==1 else 2)
        for x,y in [(11,3),(10,4),(12,4),(11,5),(11,4)]:
            dot(x,y,5 if x+y <= 15 else 4)
        if tier.startswith('_vi'):
            for x,y in [(7,4),(11,8)]:
                dot(x,y,7)
                dot(x,y-1,4)
                dot(x+1,y,4)
            dot(14,1,5)
    else:
        # Mirror limbs across the stock. Pull the string back with the nock.
        draw = min(4, BOWS.index(state))
        for i in range(2,14):
            j = round(13 + (7+draw-13)*(i-2)/(5+draw))
            if i <= 7+draw:
                dot(i,j,8)
                dot(j,i,8)
        for i in range(4,15):
            dot(i-1,i,1)
            dot(i,i,3 if i%4 else 2)
            dot(i,i-1,2)
        for x,y in [(4,4),(5,3),(6,3),(7,2),(8,2),(9,2),(10,2),(11,2),(12,2),(13,2)]:
            for a,b in [(x,y),(y,x)]:
                dot(a,b,3 if x%3 else 4)
                dot(a+1,b+1,1 if x>7 else 2)
                if tier.startswith("_vi") and x in (7,10):
                    dot(a-1,b-1,7)
        dot(5,5,5)
        dot(6,6,4)
        if state in ('kotwica','rakieta'):
            for i in range(2,12):
                dot(i,i,9)
                dot(i,i+1,6)
            for x,y in [(1,1),(2,1),(1,2),(2,2)]:
                dot(x,y,10 if x==1 else 8)
            if state == 'rakieta':
                for i in range(1,6):
                    for d in (-1,0,1):
                        dot(i+max(d,0),i-min(d,0),11 if i in (1,2,4) else 10)

    if tier.startswith('_l'):
        # Temper cold metal into saturated metal at rank V.
        t=int(tier[2])/5
        colors=[bytes(int(sum(c[:3])/3*.62*(1-t)+v*t) for v in c[:3])+bytes([255]) for c in colors]
    if '_m' in tier:
        colors.append(bytes.fromhex('ffc559ff'))
        for x,y in ([(12,14),(14,12),(13,13)] if state in BOWS else [(1,12),(3,14),(2,13)]):
            dot(x,y,12)
    if tier.endswith('_full'):
        for x,y in ([(5,2),(2,5),(11,1),(1,11)] if state in BOWS else [(7,2),(6,3),(12,8),(13,7)]):
            dot(x,y,5)
    for x,y in list(pixels):
        for p in ((x+1,y),(x-1,y),(x,y+1),(x,y-1)):
            pixels.setdefault(p,0)
    raw = b''.join(bytes(1)+b''.join(colors[pixels[x,y]] if (x,y) in pixels else bytes(4)
                                    for x in range(16)) for y in range(16))

    def chunk(tag, data):
        return struct.pack('>I',len(data))+tag+data+struct.pack('>I',zlib.crc32(tag+data))

    return (bytes.fromhex('89504e470d0a1a0a')+
            chunk(b'IHDR',struct.pack('>IIBBBBB',16,16,8,6,0,0,0))+
            chunk(b'IDAT',zlib.compress(raw,9))+chunk(b'IEND',b''))


def gui_tree(node):
    if isinstance(node, list):
        return [gui_tree(v) for v in node]
    if isinstance(node, dict):
        if node.get('type') == 'minecraft:model':
            return dict(type='minecraft:model', model=node['model'].replace(':item/', ':item/gui/'))
        return {k:gui_tree(v) for k,v in node.items()}
    return node
