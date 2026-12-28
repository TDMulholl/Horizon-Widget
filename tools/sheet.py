# Lays rendered pictures on the wallpapers. Usage: sheet.py out.png cover-wallpaper.png inner-wallpaper.png columns name... (as in /tmp/out, without .png)
import sys
from PIL import Image, ImageDraw, ImageFont
out,cover,inner,cols,names=sys.argv[1],sys.argv[2],sys.argv[3],int(sys.argv[4]),sys.argv[5:]
G={'C':Image.open(cover).convert('RGBA'),'I':Image.open(inner).convert('RGBA')}
F=ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf',20)
T=['Classic','Synthwave','Minimalist','Pixel art']
ims=[(n,Image.open(f'/tmp/out/{n}.png').convert('RGBA')) for n in names]
W=max(i.width for _,i in ims)+24; H=max(i.height for _,i in ims)+44; rows=-(-len(ims)//cols)
S=Image.new('RGB',(W*cols,H*rows),(18,18,22)); d=ImageDraw.Draw(S)
for k,(n,i) in enumerate(ims):
    x,y=k%cols*W+12,k//cols*H+36
    g=G[n[1]].resize(i.size); g.alpha_composite(i); S.paste(g.convert('RGB'),(x,y))
    d.text((x,y-28),T[int(n[0])]+': '+n[3:].replace('_',' '),font=F,fill='white')
S.save(out)
