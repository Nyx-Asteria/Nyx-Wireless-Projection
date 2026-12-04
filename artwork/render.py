#!/usr/bin/env python3
"""Approved NWP C icon, drawn from vector geometry, no generated imagery."""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont
root=Path(__file__).resolve().parent
S=1024/100
im=Image.new("RGBA",(1024,1024))
d=ImageDraw.Draw(im)
blue="#859de3"
purple="#b49af2"
def bounds(x,y,w,h):
    return tuple(round(v*S) for v in (x,y,x+w,y+h))
def rounded(x,y,w,h,r,fill=None,outline=None,width=1):
    d.rounded_rectangle(bounds(x,y,w,h),radius=round(r*S),fill=fill,outline=outline,width=round(width*S))
def curve(start,control,end,width):
    p=[((1-t)**2*start[0]+2*t*(1-t)*control[0]+t*t*end[0],(1-t)**2*start[1]+2*t*(1-t)*control[1]+t*t*end[1]) for t in [i/100 for i in range(101)]]
    q=[(round(x*S),round(y*S)) for x,y in p]
    d.line(q,fill=purple,width=round(width*S),joint="curve")
    for x,y in (p[0],p[-1]):
        d.ellipse(bounds(x-width/2,y-width/2,width,width),fill=purple)
rounded(13,8,45,84,10,outline=blue,width=4)
rounded(28,15,15,4,2,fill=blue)
for r in range(3):
    for c in range(2):
        rounded(24+c*14,31+r*14,9,9,2.5,fill=blue if (r+c)%2==0 else purple)
curve((66,29),(81,29),(94,42),4.5)
curve((66,42),(76,42),(85,51),4.5)
curve((66,55),(71,55),(76,60),4.5)
d.pieslice(bounds(62.5,66,7,7),270,90,fill=purple)
icon=im.resize((256,256),Image.Resampling.LANCZOS)
icon.save(root/"icon.png")
tile=Image.new("RGBA",(600,200),"#191b21")
tile.alpha_composite(icon.resize((176,176),Image.Resampling.LANCZOS),(12,12))
draw=ImageDraw.Draw(tile)
font=ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",47)
draw.text((196,76),"Nyx Wireless",font=font,anchor="lm",fill="#f2f2f2")
draw.text((196,130),"Projection",font=font,anchor="lm",fill="#f2f2f2")
tile.convert("RGB").save(root/"tile.png")
