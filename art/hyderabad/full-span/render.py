"""Offline preview for the 12-car metro; uses the same painted map and rail."""
from pathlib import Path
import csv,hashlib,json,math,subprocess,sys
from PIL import Image,ImageDraw,ImageFont
P=Path(__file__).resolve().parent
sys.path.insert(0,str(P.parent))
import painted_metro as m
m.CAR_COUNT=12
m.COUPLER_PITCH=29.
m.HALF_BOGIE_PITCH=12.4
m.TRACK_SPEED=54.
m.HEAD_ART=('Hyderabad-metro-contrast-v3.png' if (P.parent/'Hyderabad-metro-contrast-v3.png').exists() else 'Hyderabad-metro-teal-review.webp')
m.BODY_ART='unused'
ART,MARKS=m.specs()[0]
# Slightly enlarge the profile perpendicular to the wheel baseline, keeping the
# wheel positions fixed. This is a render transform, not a change to the art.
WIDTH=1.12
def car(dst,rear,front,z):
    sx,sy=m.centre(rear,front);sx*=z;sy*=z
    ax,ay=m.centre(*MARKS)
    target=m.angle(rear,front); source=m.angle(*MARKS)
    scale=m.dist(*MARKS)/(z*m.dist(rear,front))
    ct,st=math.cos(target),math.sin(target)
    cs,ss=math.cos(source),math.sin(source)
    a,b=scale*(cs*ct+ss*st/WIDTH),scale*(cs*st-ss*ct/WIDTH)
    d,e=scale*(ss*ct-cs*st/WIDTH),scale*(ss*st+cs*ct/WIDTH)
    half=26*z
    x,y=int(sx)-half,int(sy)-half
    n=2*half+1
    for world,mark in zip((rear,front),MARKS):
        dx,dy=world[0]*z-sx,world[1]*z-sy
        assert math.hypot(a*dx+b*dy+ax-mark[0],d*dx+e*dy+ay-mark[1])<1e-8
    if x+n>0 and y+n>0 and x<dst.width and y<dst.height:
        dst.alpha_composite(ART.transform((n,n),Image.Transform.AFFINE,
          (a,b,ax+a*(x-sx)+b*(y-sy),d,e,ay+d*(x-sx)+e*(y-sy)),resample=Image.Resampling.BICUBIC),(x,y))

R=m.city.rail
PERIOD=R.total+11*29+40
EDGE=[]
for i in range(0,math.ceil(R.total*100)):
    x,y=R.at(i/100)[0]
    if x>=0 and y>=0: EDGE.append(i/100)
LEFT,TOP=EDGE[0],EDGE[-1]
KEY=(LEFT+TOP+11*29)/(2*m.TRACK_SPEED)
assert abs(KEY*m.TRACK_SPEED-TOP)<1.0
assert abs(KEY*m.TRACK_SPEED-11*29-LEFT)<1.0
assert KEY*m.TRACK_SPEED+12.4>TOP and KEY*m.TRACK_SPEED-11*29-12.4<LEFT
n,seen,minc,maxc,bend=0,0,30,0,0
with (P/'fixture.csv').open('w') as f:
    w=csv.writer(f)
    for i in range(2400):
        t=i*(PERIOD/54)/1200
        train=list(m.units_at(t)); on={k:(a,b) for k,s,a,b in train}
        if len(on)==12:seen+=1
        for (k,s,a,b),(k2,s2,_,_) in zip(train,train[1:]):
            assert k2==k+1 and abs(s-s2-29)<1e-7;n+=1
        for k,s,a,b in train:
            chord=m.dist(a,b);minc=min(minc,chord);maxc=max(maxc,chord)
            assert 21<chord<24.81
            mid=m.dist(m.centre(a,b),R.at(s)[0]);bend=max(bend,mid)
            assert mid<2.6;n+=2
        for k in range(12):
            if k in on:
                a,b=on[k];w.writerow([t,k,'true',*a,*b,m.angle(a,b)])
            else:w.writerow([t,k,'false'])
assert seen>100
manual=[(0,174),(30,159),(60,144),(90,129),(120,114),(150,98),(180,83),(210,66),(230,49),(246,32),(255,15),(259,0)]
err=max(m.rail_error_from_mark(k) for k in manual)
assert err<.8
source=Image.open(P.parent/'cyber_source.png').convert('RGBA')
def scene(z,w,h,t):
    # Keep the reviewed 1200x514 coordinate system as the common transform.
    dest=source.transform((w*z,h*z),Image.Transform.AFFINE,(source.width/(1200*z),0,0,0,source.height/(514*z),0),Image.Resampling.BICUBIC)
    for i,_,a,b in reversed(list(m.units_at(t))):car(dest,a,b,z)
    return dest
fonts='/usr/share/fonts/truetype/dejavu/'
def txt(draw,pos,s,size,b=False,color='#e6ebd8'):
    draw.text(pos,s,font=ImageFont.truetype(fonts+('DejaVuSans-Bold.ttf' if b else 'DejaVuSans.ttf'),size),fill=color)
def cover(t):
    out=Image.new('RGB',(1450,1210),'#162b25')
    dr=ImageDraw.Draw(out)
    txt(dr,(35,23),'HYDERABAD METRO',49,True,'#ffdf9f')
    txt(dr,(37,86),'12 painted cars  /  left edge to top edge',25)
    crop=scene(3,348,198,t).resize((1044,594),Image.Resampling.LANCZOS)
    out.paste(crop,(36,140))
    txt(dr,(1110,170),'FULL SPAN',27,True,'#ffdf9f')
    txt(dr,(1110,220),'5 → 12 cars',32,True)
    txt(dr,(1110,281),'Wider teal profile,',21)
    txt(dr,(1110,315),'same track and map.',21)
    txt(dr,(36,760),'FULL CITY VIEW',23,True,'#ffdf9f')
    out.paste(scene(1,1200,514,t).resize((940,403),Image.Resampling.LANCZOS),(36,799))
    return out
cover(KEY).crop((0,0,1450,1210)).save(P/'Gully-Tycoon-Hyderabad-Metro-Full-Track.jpg',quality=94,subsampling=0)
# Three frame checks are saved locally for inspection; the preview plays an uninterrupted pass.
proc=subprocess.Popen(['ffmpeg','-hide_banner','-loglevel','error','-y','-f','rawvideo','-pix_fmt','rgb24','-s','1080x720','-r','24','-i','-','-c:v','libx264','-crf','19','-pix_fmt','yuv420p','-movflags','+faststart',
    str(P/'Gully-Tycoon-Hyderabad-Metro-Full-Track.mp4')],stdin=subprocess.PIPE)
for i in range(24*14):
    t=i/24
    frame=Image.new('RGB',(1080,720),'#162b25')
    dr=ImageDraw.Draw(frame)
    txt(dr,(30,9),'HYDERABAD METRO',36,True,'#ffdf9f')
    txt(dr,(32,57),'12 cars  /  continuous entry, curve and exit',21)
    frame.paste(scene(3,360,205,t),(0,105))
    if i in (72,round(KEY*24),270):frame.resize((720,480)).save(P/f'frame-{i}.jpg',quality=89)
    proc.stdin.write(frame.tobytes())
proc.stdin.close();assert proc.wait()==0
report=dict(cars=12,car_pitch=29,half_bogie_pitch=12.4,track_visible_length=round(TOP-LEFT,3),formation_between_end_bogies=343.8,span_key_seconds=KEY,validation_checks=n,full_formation_samples=seen,max_manual_track_error=round(err,4),max_bogie_midpoint_drift=round(bend,4),crosswise_profile_scale=WIDTH,android_integrated=False,map_sha256=hashlib.sha256((P.parent/'cyber_source.png').read_bytes()).hexdigest())
(P/'full-span-qa.json').write_text(json.dumps(report,indent=2)+'\n')
print(report)
