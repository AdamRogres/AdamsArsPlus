"""Bake the books on the Archmage texel grid from the installed Ars Nouveau dependency."""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont
import io, zipfile,json
jar=next((Path.home()/'.gradle/caches/modules-2/files-2.1/com.hollingsworth.ars_nouveau/ars_nouveau-1.21.1/5.11.0.1267').glob('*/ars_nouveau-1.21.1-5.11.0.1267.jar'))
z=zipfile.ZipFile(jar)
def source(dye):
 return Image.open(io.BytesIO(z.read(f'assets/ars_nouveau/textures/item/spellbook_{dye}.png'))).convert('RGBA')

root = Path('src/main/resources/assets/adamsarsplus')
tex = root/'textures/item/spellbooks'
geo = root/'geo/spellbooks'
for path in (tex, geo):
    path.mkdir(parents=True, exist_ok=True)

# Keep the Tier 3 binding, page UVs and hinge positions in both poses.
def template(pose):
    data = json.loads(z.read(f'assets/ars_nouveau/geo/spellbook_{pose}.geo.json'))
    g = data['minecraft:geometry'][0]
    g['bones'] = g['bones'][:5]
    assert [b['name'] for b in g['bones']] == ['tier3','left_side','left_cover','right_side','right_cover']
    return data

def model(tier,pose):
    data = template(pose)
    g = data['minecraft:geometry'][0]
    g['description']['identifier'] = f'geometry.{tier}_{pose}'
    return data

# One character per texel, including the binding. Dots sample dye-specific leather.
marks = {
    'king': [
        'GYYHHHYYGG',
        'YG......YG',
        'G........G',
        '.........G',
        '....H....G',
        '.Y..Y..Y.G',
        '.GYGYGYG.G',
        '.GRYBYLG.G',
        '..GGGGG..G',
        '..SSSSS..G',
        '.........G',
        '.........G',
        'G........G',
        'YG......GY',
        'SGGGYYGGGS',
    ],
    'emperor': [
        'YGYYHHYYGY',
        'G.Y....Y.G',
        'YY......YY',
        '....Y....G',
        '.H..C..H.G',
        '.YH.H.HY.G',
        '..HYCYH..G',
        '.Y.BCB.Y.G',
        '..YGCGY..G',
        '...GHG...G',
        '....G....G',
        '.........G',
        'GY......YG',
        'G.G....G.G',
        'YGGGYYGGGY',
    ],
    'god': [
        'NNKKKKKKNN',
        'NK..K...KN',
        'K...K....K',
        '...KFK...K',
        '..KKRKK..K',
        '.KKRKRKK.K',
        'KKRKFKRKKK',
        'KRKKWKKRKK',
        'KKRKFKRKKK',
        '.KKRKRKK.K',
        '..KKRKK..K',
        '...KFK...K',
        'K...K....K',
        'NK..K...KN',
        'NNKKKKKKNN',
    ],
}
colors = dict(H='#fffed0',Y='#fffd9c',G='#e2d35e',S='#ae6d26',B='#57cfff',
              R='#df1741',L='#61d05b',C='#4de2e2',K='#090812',F='#ff4764',
              N='#262437',W='#ffe6eb')
# Use the purple atlas as a mask so yellow leather never gets mistaken for metal.
reference = source('purple')
black_metal = dict(zip(('ae6d26','c98c1c','dcc545','e2d35e','ede574','fffd9c','fffed0'),
                       ('05040a','090812','0d0b14','11101b','191724','242134','302c40')))
# Only pack the texture regions actually referenced by the five base bones.
def paint(original,tier):
    im = Image.new('RGBA',original.size)
    for b in base:
        for f in b['cubes'][0]['uv'].values():
            x,y = f['uv']
            w,h = f['uv_size']
            x,y = min(x,x+w),min(y,y+h)
            im.paste(original.crop((x,y,x+abs(w),y+abs(h))),(x,y))
    d = ImageDraw.Draw(im)
    if tier == 'god':
        for y in range(im.height):
            for x in range(im.width):
                if im.getpixel((x,y))[3]:
                    metal = black_metal.get(bytes(reference.getpixel((x,y))[:3]).hex())
                    if metal:
                        d.point((x,y),'#'+metal)
    for y,row in enumerate(marks[tier]):
        assert len(row)==10
        for x,c in enumerate(row):
            pixel = original.getpixel((20+x%5,y)) if c=='.' else colors[c]
            d.point((x,y),pixel)
            d.point((19-x,15+y),pixel)
    band = {'king':'YGG','emperor':'YCHCG','god':'KKRFRKK'}[tier]
    for y,c in enumerate(band,59-len(band)//2):
        d.line((44,y,45,y),colors[c])
    return im

base = template('closed')['minecraft:geometry'][0]['bones']
dyes = [Path(n).stem.removeprefix('spellbook_') for n in z.namelist() if '/textures/item/spellbook_' in n and n.endswith('.png')]
assert len(dyes)==16
for tier in marks:
    for pose in ('closed','open'):
        (geo/f'{tier}_{pose}.geo.json').write_text(json.dumps(model(tier,pose),indent=2)+'\n')
    for dye in dyes:
        paint(source(dye),tier).save(tex/f'{tier}_{dye}.png')

preview = Image.new('RGB',(1000,590),'#161521')
draw = ImageDraw.Draw(preview)
for i,tier in enumerate(['archmage',*marks]):
    x = 35+245*i
    draw.text((x,24),tier.upper(),font=ImageFont.truetype('C:/Windows/Fonts/georgiab.ttf',23),fill='#ffe7b3')
    for j,dye in enumerate(['purple','red','cyan','black']):
        im = source(dye) if not i else Image.open(tex/f'{tier}_{dye}.png')
        scale = 19 if not j else 6
        cover = im.crop((0,0,10,15)).resize((10*scale,15*scale),0)
        preview.paste(cover,(x,82) if not j else (x+(j-1)*65,400))
draw.text((35,535),'10 x 15   /   COVER TEXTURES     +     RED, CYAN, BLACK',font=ImageFont.truetype('C:/Windows/Fonts/consola.ttf',17),fill='#c6bad7')
Path('build').mkdir(exist_ok=True)
preview.save('build/spellbook-covers.png')
