#!/usr/bin/env python3
"""Approved NWP filled sapphire phone and mint Wi-Fi; vector geometry only."""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont
root=Path(__file__).resolve().parent
S=4
def draw_icon(size):
    im=Image.new("RGBA",(size*S,size*S))
    d=ImageDraw.Draw(im)
    s=size*S/100
    def bounds(x,y,w,h):
        return tuple(round(v*s) for v in (x,y,x+w,y+h))
    def rounded(x,y,w,h,r,fill=None,outline=None,width=1):
        d.rounded_rectangle(bounds(x,y,w,h),radius=round(r*s),fill=fill,outline=outline,width=round(width*s))
    def curve(start,control,end,width):
        p=[((1-t)**2*start[0]+2*t*(1-t)*control[0]+t*t*end[0],(1-t)**2*start[1]+2*t*(1-t)*control[1]+t*t*end[1]) for t in [i/100 for i in range(101)]]
        d.line([(round(x*s),round(y*s)) for x,y in p],fill="#85E2D5",width=round(width*s),joint="curve")
        for x,y in (p[0],p[-1]):
            d.ellipse(bounds(x-width/2,y-width/2,width,width),fill="#85E2D5")
    # Pillow strokes are inset; compensate to match the centered SVG outline.
    rounded(11,6,49,88,12,fill="#102B65",outline="#3975E2",width=4)
    rounded(28,15,15,4,2,fill="#B0D4FF")
    for r in range(3):
        for c in range(2):
            rounded(24+c*14,31+r*14,9,9,2.5,fill="#B0D4FF")
    curve((66,29),(81,29),(94,42),5)
    curve((66,42),(76,42),(85,51),5)
    curve((66,55),(71,55),(76,60),5)
    d.ellipse(bounds(62.5,66.5,7,7),fill="#85E2D5")
    return im
draw_icon(256).resize((256,256),Image.Resampling.LANCZOS).save(root/"icon.png")
tile=Image.new("RGBA",(600*S,200*S),"#202549")
tile.alpha_composite(draw_icon(176),(18*S,12*S))
layer=Image.new("RGBA",tile.size)
d=ImageDraw.Draw(layer)
for label,y,color,fontfile in [
    ("Nyx Wireless",76,"#E9EEFF","DejaVuSans-Bold.ttf"),
    ("Projection",124,"#85E2D5","DejaVuSans.ttf")
]:
    font=ImageFont.truetype("/usr/share/fonts/truetype/dejavu/"+fontfile,46*S)
    d.text((218*S,y*S),label,font=font,anchor="lm",fill=color)
b=layer.getbbox()
tile.alpha_composite(layer.crop(b),(b[0],(tile.height-(b[3]-b[1]))//2))
tile.resize((600,200),Image.Resampling.LANCZOS).convert("RGB").save(root/"tile.png")
