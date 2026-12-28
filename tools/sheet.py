# Lays the rendered pictures on a plain wallpaper gradient. Usage: sheet.py out.png cover|inner columns name...
import sys
from PIL import Image, ImageDraw, ImageFont
out,kind,cols,names=sys.argv[1],sys.argv[2],int(sys.argv[3]),sys.argv[4:]
F=ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf',20)
def ground(n,w,h):
    a,b=((14,20,44),(38,48,86)) if 'night' in n or n.startswith('dusk') else ((235,240,245),(205,218,230)) if 'bright' in n else ((38,66,112),(98,134,176))
    g=Image.new('RGBA',(1,h))
    for y in range(h): g.putpixel((0,y),tuple(int(a[i]+(b[i]-a[i])*y/h) for i in range(3))+(255,))
    return g.resize((w,h))
ims=[(n,Image.open(f'/tmp/out/{n}_{kind}.png' if kind!='-' else f'/tmp/out/{n}.png').convert('RGBA')) for n in names]
W=max(i.width for _,i in ims)+24; H=max(i.height for _,i in ims)+60; rows=-(-len(ims)//cols)
S=Image.new('RGB',(W*cols,H*rows),(18,18,22)); d=ImageDraw.Draw(S)
for k,(n,i) in enumerate(ims):
    x,y=k%cols*W+12,k//cols*H+40
    g=ground(n,i.width,i.height); g.alpha_composite(i); S.paste(g.convert('RGB'),(x,y)); d.text((x,y-30),n.replace('_',' '),font=F,fill='white')
S.save(out)
