#!/usr/bin/env python3
"""Render a character-led Mumbai cinematic, without reusing the gameplay map."""
import argparse, math, subprocess, wave
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont

W,H,FPS,SECONDS=576,1024,24,6
INK=(31,32,32)
GOLD=(255,198,93)
IVORY=(255,241,205)

def clamp(x):return max(0.,min(1.,x))
def smooth(x):x=clamp(x);return x*x*(3.-2.*x)
def mix(a,b,x):return a+(b-a)*x

def audio(path):
    sr=48000; t=np.arange(sr*SECONDS,dtype=float)/sr
    y=np.zeros(t.shape);r=np.random.default_rng(5104)
    def note(at,f,amp,decay=5):
        x=t-at; q=np.maximum(x,0);e=np.clip(q/.01,0,1)*np.exp(-q*decay)*(x>=0)
        return amp*e*(np.sin(2*np.pi*f*q)+.33*np.sin(2*np.pi*f*2*q)+.09*np.sin(2*np.pi*f*3.01*q))
    def knock(at,amp):
        q=np.maximum(0,t-at)
        return amp*np.sin(2*np.pi*(105*q+1.2*(1-np.exp(-38*q))))*np.exp(-q*21)*np.clip(q/.008,0,1)
    for at,hz,amp in [(0.30,174.61,.055),(.67,220,.050),(1.12,261.63,.054),(1.63,329.63,.063),
                      (2.21,155.56,.058),(2.49,196,.068),(2.77,246.94,.070),(3.12,293.66,.076),
                      (3.5,392,.066),(4.10,392,.080),(4.16,493.88,.065),(4.22,587.33,.04),(5.02,783.99,.041)]:
        y+=note(at,hz,amp)
    for at,amp in [(0.3,.046),(1.54,.055),(2.23,.11),(2.83,.041),(3.22,.05),(3.5,.06),(4.11,.076),(5.03,.035)]:
        y+=knock(at,amp)
    # Satiny cup clink, rising kettle and a small horn on the reaction reveal.
    y+=note(.22,1397,.067,14)+note(.234,2056,.040,18)
    q=np.maximum(0,t-.91);e=np.sin(np.pi*np.clip(q/.54,0,1))**2
    y+=.037*e*np.sin(2*np.pi*(900*q+287*q*q))
    q=np.maximum(0,t-2.6);e=np.sin(np.pi*np.clip(q/.21,0,1))**2
    y+=.035*e*(np.sin(2*np.pi*293*q)+.44*np.sin(2*np.pi*441*q))
    q=np.maximum(0,t-2.10);s=np.sin(np.pi*np.clip(q/.26,0,1))**2
    y+=.12*s*np.convolve(r.normal(0,1.,len(t)),np.ones(13)/13,'same')
    y*=np.clip(t/.06,0,1)*np.clip((6.-t)/.34,0,1)
    y=np.clip(y*1.4,-.91,.91)
    with wave.open(str(path),"wb") as f:
        f.setparams((1,2,sr,0,"NONE","not compressed"));f.writeframes(np.int16(y*32767).tobytes())

def camera(art,cx,cy,wide):
    w=wide;h=w*H/W
    cx=max(w/2,min(art.width-w/2,cx))
    cy=max(h/2,min(art.height-h/2,cy))
    return art.transform((W,H),Image.Transform.AFFINE,(w/W,0,cx-w/2,0,h/H,cy-h/2),Image.Resampling.BICUBIC)

def gradient(floor):
    a=np.zeros((H,W,4),np.uint8)
    a[:,:,:3]=(24,24,23)
    q=np.arange(H)/(H-1)
    a[:,:,3]=(42*np.power(1-q,3)+floor*np.power(q,3.1))[:,None]
    return Image.fromarray(a,"RGBA")

def txt(im,words,at,font,alpha,color,stroke):
    ImageDraw.Draw(im).text((W/2,at),words,anchor="mm",font=font,fill=(*color,alpha),
                stroke_width=stroke,stroke_fill=(42,31,25,alpha))

def main():
    p=argparse.ArgumentParser();p.add_argument("source",type=Path);p.add_argument("output",type=Path)
    a=p.parse_args();src=a.source;output=a.output
    sheet=Image.open(src/"tools/art/intro/mumbai_cinematic_storyboard.jpg").convert("RGB")
    mid=sheet.width//2
    left=sheet.crop((0,0,mid-5,sheet.height));right=sheet.crop((mid+5,0,sheet.width,sheet.height))
    f=src/"app/src/main/assets/fonts"
    label=ImageFont.truetype(str(f/"Mukta_700Bold.ttf"),27)
    title=ImageFont.truetype(str(f/"Khand_700Bold.ttf"),86)
    sub=ImageFont.truetype(str(f/"Mukta_700Bold.ttf"),27)
    tag=ImageFont.truetype(str(f/"Mukta_700Bold.ttf"),19)
    mild=gradient(119);heavy=gradient(235)
    media=output.with_suffix(".tmp.wav");audio(media)
    ff=subprocess.Popen(["ffmpeg","-v","error","-y","-f","rawvideo","-pix_fmt","rgb24",
      "-s",f"{W}x{H}","-r",str(FPS),"-i","pipe:0","-i",str(media),"-t","6",
      "-map","0:v:0","-map","1:a:0","-c:v","libx264","-preset","fast","-crf","26",
      "-maxrate","1130k","-bufsize","1800k","-profile:v","baseline","-level","3.1",
      "-pix_fmt","yuv420p","-c:a","aac","-b:a","72k","-movflags","+faststart",str(output)],stdin=subprocess.PIPE)
    for i in range(FPS*SECONDS):
        t=i/FPS
        u=smooth(t/2.0)
        A=camera(left,mix(249,252,u),mix(546,581,u),mix(438,505,u))
        v=smooth((t-2.26)/1.58)
        B=camera(right,mix(264,246,v),mix(659,714,v),mix(459,504,v))
        if 2.08<=t<=2.34:
            k=smooth((t-2.08)/.26)
            im=Image.blend(A,B,k).filter(ImageFilter.GaussianBlur(8*math.sin(math.pi*k)))
            im=Image.blend(im,Image.new("RGB",(W,H),(253,199,132)),.13*math.sin(math.pi*k))
        else:im=A if t<2.08 else B
        im=Image.alpha_composite(im.convert("RGBA"),mild)
        reveal=smooth((t-3.64)/.68)
        if reveal: im=Image.alpha_composite(im,Image.blend(Image.new("RGBA",(W,H)),heavy,reveal*.83))
        layer=Image.new("RGBA",(W,H))
        if t<2.1:
            alpha=int(255*smooth((t-.17)/.34)*(1-smooth((t-1.76)/.30)))
            txt(layer,"ONE LAST CHAI.",907,label,alpha,IVORY,2)
        if 2.34<t<3.85:
            alpha=int(255*smooth((t-2.36)/.24)*(1-smooth((t-3.28)/.44)))
            txt(layer,"THE WHOLE GULLY SHOWED UP.",904,label,alpha,IVORY,2)
        word=smooth((t-3.77)/.46)
        if word:
            lift=round((1-word)*26-3*math.sin(math.pi*word))
            txt(layer,"GULLY TYCOON",806+lift,title,int(word*255),GOLD,3)
            line=smooth((t-4.20)/.40)
            txt(layer,"Every empire starts with one shop.",885,sub,int(line*255),IVORY,1)
            txt(layer,"FROM CHAI TO CRORES",942,tag,int(line*230),GOLD,1)
        im=Image.alpha_composite(im,layer)
        if t<.16:im=Image.blend(Image.new("RGBA",(W,H),(*INK,255)),im,smooth(t/.16))
        if t>5.72:im=Image.blend(im,Image.new("RGBA",(W,H),(255,246,223,255)),smooth((t-5.72)/.28)*.90)
        ff.stdin.write(im.convert("RGB").tobytes())
    ff.stdin.close();status=ff.wait();media.unlink(missing_ok=True);raise SystemExit(status)
if __name__=="__main__": main()
