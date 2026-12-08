#!/usr/bin/env python3
"""Render the offline portrait intro using existing Gully Tycoon artwork and original synthesis."""
from pathlib import Path
import argparse, math, subprocess, sys, wave
import numpy as np
from PIL import Image, ImageDraw, ImageFont, ImageFilter

W,H,FPS,SECONDS = 576,1024,24,6
REF=(900,386)
SEA=(19,69,66)
CREAM=(255,244,213)
GOLD=(255,202,107)

def clamp(x): return max(0.,min(1.,x))
def ease(x): x=clamp(x);return x*x*(3-2*x)
def mix(x,y,t): return x+(y-x)*t

def atlas(path,tag):
    return Image.open(path/(tag+'.webp')).convert('RGBA')

def sprite(image, width):
    image=image.crop(image.getbbox())
    return image.resize((width,round(image.height*width/image.width)),Image.Resampling.LANCZOS)

def place(im, layer, x, ground, anchor=.5):
    im.alpha_composite(layer,(round(x-layer.width*anchor),round(ground-layer.height)))

def fade_mask(top_alpha,bottom_alpha,power=1.8):
    arr=np.zeros((H,W,4),np.uint8)
    arr[:,:,:3]=(13,43,39)
    aa=(1-np.arange(H)/(H-1))**power*top_alpha+(np.arange(H)/(H-1))**power*bottom_alpha
    arr[:,:,3]=aa[:,None]
    return Image.fromarray(arr,"RGBA")

def text_center(d,s,y,font,fill,opacity=255,stroke=0,dark=(22,47,43)):
    if opacity<=0:return
    d.text((W//2,y),s,anchor="mm",font=font,fill=(*fill,opacity),
           stroke_width=stroke,stroke_fill=(*dark,opacity))

def audio(path):
    sr=48000
    t=np.arange(sr*SECONDS,dtype=float)/sr
    rng=np.random.default_rng(707)
    a=np.zeros_like(t)
    def pluck(at, hz, level, release=4.2):
        x=np.maximum(0,t-at)
        env=np.minimum(x/.025,1)*np.exp(-x*release)*(t>=at)
        return level*env*(np.sin(2*np.pi*hz*x)+.20*np.sin(2*np.pi*2*hz*x)+.11*np.sin(2*np.pi*3*hz*x))
    # Original light melody, not an existing recording or borrowed song.
    for at,hz,amp in [(0.12,174.61,.055),(0.64,261.63,.049),(1.45,293.66,.055),
                       (1.83,349.23,.061),(2.28,440.,.050),(2.8,392.,.042),
                       (3.46,349.23,.056),(3.91,293.66,.048),(4.58,349.23,.070),
                       (4.63,440.,.040),(4.69,523.25,.046),(5.04,698.46,.030)]:
        a+=pluck(at,hz,amp)
    for at in (.25,1.62,2.34,3.66,4.6):
        x=np.maximum(0,t-at)
        a+=.035*np.sin(2*np.pi*(110*x+1.25*(1-np.exp(-45*x))))*np.exp(-x*32)*np.minimum(x/.006,1)*(t>=at)
    # A short kettle whistle with a breathy onset, then a distant two-tone auto horn.
    x=np.maximum(0,t-.92)
    env=np.sin(np.pi*np.clip(x/.5,0,1))**1.6
    a+=.040*env*np.sin(2*np.pi*(880*x+340*x*x)+.10*np.sin(2*np.pi*8*x))
    for at in (2.53,2.68):
        x=np.maximum(0,t-at)
        a+=.027*np.sin(np.pi*np.clip(x/.130,0,1))**2*(np.sin(2*np.pi*371*x)+.52*np.sin(2*np.pi*522*x))
    room=np.convolve(rng.normal(0.,.009,len(t)),np.ones(23)/23,"same")
    a+=room*np.minimum(t/.10,1)
    a*=np.minimum((SECONDS-t)/.38,1)
    out=np.int16(np.clip(a*1.45,-.95,.95)*32767)
    with wave.open(str(path),"wb") as f:f.setparams((1,2,sr,0,"NONE","not compressed"));f.writeframes(out.tobytes())

def main():
    p=argparse.ArgumentParser()
    p.add_argument("source",type=Path);p.add_argument("output",type=Path)
    a=p.parse_args()
    src=a.source/"app/src/main"; art=src/"res/drawable-nodpi";fonts=src/"assets/fonts"
    map_art=atlas(art,"city_map_mumbai").resize(REF,Image.Resampling.LANCZOS)
    chai=sprite(atlas(art,"city_b00_s1"),97)
    kirana=sprite(atlas(art,"city_b01_s1"),79)
    auto=sprite(atlas(art,"mumbai_veh_auto_rear"),19)
    vendor=sprite(atlas(art,"mumbai_npc_vendor"),12)
    ft=ImageFont.truetype(str(fonts/"Khand_700Bold.ttf"),85)
    sub=ImageFont.truetype(str(fonts/"Mukta_700Bold.ttf"),27)
    tiny=ImageFont.truetype(str(fonts/"Mukta_700Bold.ttf"),22)
    strong=fade_mask(133,208); malt=fade_mask(112,151)
    a.output.parent.mkdir(parents=True,exist_ok=True)
    pcm=a.output.with_suffix(".tmp.wav");audio(pcm)
    ff=subprocess.Popen(["ffmpeg","-v","error","-y","-f","rawvideo","-vcodec","rawvideo","-pix_fmt","rgb24",
       "-s",f"{W}x{H}","-r",str(FPS),"-i","pipe:0","-i",str(pcm),"-t","6.0",
       "-map","0:v:0","-map","1:a:0","-c:v","libx264","-preset","fast","-crf","26",
       "-maxrate","1050k","-bufsize","1700k","-profile:v","baseline","-level","3.1",
       "-pix_fmt","yuv420p","-c:a","aac","-b:a","72k","-movflags","+faststart",str(a.output)],
       stdin=subprocess.PIPE)
    for frame in range(FPS*SECONDS):
        t=frame/FPS
        zoom=ease((t-.66)/3.16)
        world=map_art.copy()
        # Cast small ground shadows, then place exact game sprites on two plots.
        shadows=Image.new("RGBA",REF);sd=ImageDraw.Draw(shadows)
        sd.ellipse((166,184,249,210),fill=(38,35,22,105));sd.ellipse((240,225,307,246),fill=(38,35,22,92))
        world=Image.alpha_composite(world,shadows.filter(ImageFilter.GaussianBlur(4)))
        place(world,chai,201,202);place(world,kirana,272,239)
        place(world,vendor,182+7*ease((t-.6)/.65),201)
        vehicle=clamp((t-1.80)/1.89)
        if vehicle>0 and vehicle<1:
            # Painted auto heading up the lane toward the fountain.
            x=mix(282,378,vehicle); y=mix(281,233,vehicle)
            place(world,auto,x,y)
        FX=Image.new("RGBA",REF);fx=ImageDraw.Draw(FX)
        # Steam at the chai counter and a warm window from the next shop.
        for k in range(3):
            cycle=(t*1.32-.24*k)%1
            y=177-19*cycle;x=181+7*cycle+1.8*math.sin(t*6+k)
            r=1.45+1.3*cycle
            fx.ellipse((x-r,y-r,x+r,y+r),fill=(255,238,194,int(112*(1-cycle))))
        if t>2.23:
            g=ease((t-2.23)/.5)
            fx.ellipse((244,209,270,226),fill=(255,196,89,int(97*g)))
        world=Image.alpha_composite(world,FX.filter(ImageFilter.GaussianBlur(2.6)))
        # One continuous camera pullback, using the same map art as Home.
        scale=mix(4.30,2.60,zoom)
        cx=mix(201,306,zoom);cy=mix(169,192,zoom)
        target=world.transform((W,H),Image.Transform.AFFINE,
              (1/scale,0,cx-W/2/scale,0,1/scale,cy-H/2/scale),
              resample=Image.Resampling.BICUBIC,fillcolor=(*SEA,255))
        target=Image.alpha_composite(target,malt if t<3.7 else strong)
        letters=Image.new("RGBA",(W,H)); d=ImageDraw.Draw(letters)
        open_alpha=int(255*ease(t/.26)*(1-ease((t-1.55)/.42)))
        if open_alpha:
            text_center(d,"M U M B A I   •   M O R N I N G",131,tiny,CREAM,open_alpha,1)
        end_alpha=int(ease((t-3.74)/.54)*255)
        if end_alpha:
            # Paint the lower key art over a diffused rail; top of frame stays clear for native Skip.
            text_center(d,"GULLY TYCOON",790,ft,GOLD,end_alpha,3)
            text_center(d,"Every empire starts with one shop.",866,sub,CREAM,end_alpha,1)
            line=ImageDraw.Draw(letters);line.rounded_rectangle((262,910,314,913),radius=2,fill=(*GOLD,end_alpha))
            text_center(d,"FROM CHAI TO CRORES",949,tiny,CREAM,end_alpha,1)
        target=Image.alpha_composite(target,letters)
        if t<.16:
            target=Image.blend(Image.new("RGBA",(W,H),(*SEA,255)),target,ease(t/.16))
        if t>5.68:
            target=Image.blend(target,Image.new("RGBA",(W,H),(255,246,223,255)),.93*ease((t-5.68)/.32))
        ff.stdin.write(target.convert("RGB").tobytes())
    ff.stdin.close()
    rc=ff.wait()
    pcm.unlink(missing_ok=True)
    raise SystemExit(rc)
if __name__=="__main__":main()
