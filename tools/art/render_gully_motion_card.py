#!/usr/bin/env python3
"""Render one continuously animated intro card, with no camera motion or cuts."""
import argparse
import math
import subprocess
from pathlib import Path
from PIL import Image, ImageDraw, ImageFilter, ImageFont, ImageOps

W, H, FPS, SECONDS = 720, 1280, 24, 6
LABEL = "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"

def center(draw, y, line, font, color, stroke=0, stroke_fill=None):
    draw.text((W/2,y),line,anchor="mt",font=font,fill=color,
              stroke_width=stroke,stroke_fill=stroke_fill)

def fixed_image(src, wordmark):
    card = ImageOps.fit(Image.open(src).convert("RGB"),(W,H),Image.Resampling.LANCZOS).convert("RGBA")
    title = Image.new("RGBA",(W,H))
    art = Image.open(wordmark)
    if art.mode != "RGBA":
        raise ValueError("The custom illustrated wordmark must have genuine alpha")
    alpha = art.getchannel("A")
    visible = alpha.point(lambda n: 255 if n>=28 else 0).getbbox()
    if visible is None or visible[0] < 2 or visible[1] < 2 or visible[2] > art.width-2 or visible[3] > art.height-2:
        raise ValueError("Missing or clipped lettering")
    # Preserve the hand-lettered shapes. Crop only transparent safety padding.
    art = art.crop((visible[0]-2,visible[1]-2,visible[2]+2,visible[3]+2))
    art.thumbnail((616,252),Image.Resampling.LANCZOS)
    title.alpha_composite(art,((W-art.width)//2,196-art.height//2))
    d = ImageDraw.Draw(title)
    small = ImageFont.truetype(LABEL,25)
    center(d,345,"Start with chai. Build an empire.",small,(255,230,210,248),1,(62,41,69,255))
    return Image.alpha_composite(card,title)

def wisp(layer,x,y,rise,span,phase,strength,wind):
    # Each strand grows visibly from its source, then dissipates continuously.
    d = ImageDraw.Draw(layer)
    pts=[]
    for i in range(37):
        z=i/36
        yy=y-rise*z
        xx=x+wind*z + span*z*math.sin(2*math.pi*(phase-z*.86))
        pts.append((xx,yy))
    for i in range(1,len(pts)):
        z=(i-.5)/36
        opacity=round(strength*math.sin(math.pi*z)**1.23)
        d.line([pts[i-1],pts[i]],fill=(244,229,204,opacity),width=round(2+6*z))

def animation(base, frame):
    t=frame/FPS
    p=t/SECONDS
    out=base.copy()
    # Small steady lamp shimmer; no strobing or image-wide fade.
    lamps=Image.new("RGBA",(W,H))
    d=ImageDraw.Draw(lamps)
    for x,y in [(163,664),(342,698)]:
        a=round(11+5*math.sin(2*math.pi*(p*2+x/1000)))
        d.ellipse((x-15,y-15,x+15,y+15),fill=(255,185,76,a))
    out=Image.alpha_composite(out,lamps.filter(ImageFilter.GaussianBlur(12)))
    steam=Image.new("RGBA",(W,H))
    wisp(steam,468,841,132,14,p*3+.18,117,4)
    wisp(steam,468,842,111,18,p*3+.6,82,-6)
    wisp(steam,300,780,83,13,p*3+.28,103,5)
    out=Image.alpha_composite(out,steam.filter(ImageFilter.GaussianBlur(2.2)))
    return out.convert("RGB")

def render(source, wordmark, output):
    assert Image.open(source).size==(941,1672), "Unreviewed art dimensions"
    base=fixed_image(source,wordmark)
    ffmpeg=subprocess.Popen(["ffmpeg","-hide_banner","-loglevel","error","-y",
        "-f","rawvideo","-pix_fmt","rgb24","-s",f"{W}x{H}","-r",str(FPS),"-i","pipe:0",
        "-an","-c:v","libx264","-preset","fast","-crf","19","-pix_fmt","yuv420p",
        "-profile:v","main","-level","3.1","-g","48","-movflags","+faststart",str(output)],
        stdin=subprocess.PIPE)
    try:
        for number in range(SECONDS*FPS):
            ffmpeg.stdin.write(animation(base,number).tobytes())
        ffmpeg.stdin.close()
        if ffmpeg.wait()!=0: raise RuntimeError("intro video encoding failed")
    except BaseException:
        ffmpeg.kill()
        ffmpeg.wait()
        raise

if __name__=="__main__":
    cli=argparse.ArgumentParser(description=__doc__)
    cli.add_argument("source",type=Path)
    cli.add_argument("wordmark",type=Path)
    cli.add_argument("output",type=Path)
    render(**vars(cli.parse_args()))
