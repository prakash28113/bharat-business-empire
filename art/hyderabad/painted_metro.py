"""Painted five-car metro compositing and rail geometry validation on the Hyderabad artwork."""
from __future__ import annotations
from pathlib import Path
import json,math,subprocess
from PIL import Image,ImageDraw,ImageFont
import city_life_qa as city
P=Path(__file__).resolve().parent
CAR_COUNT=5
COUPLER_PITCH=27.0
HALF_BOGIE_PITCH=11.5
TRACK_SPEED=49.0
HEAD_BOGIES=((198.,793.),(1554.,405.))
HEAD_ART='Hyderabad-metro-painted-v2.png'
BODY_ART='Hyderabad-metro-middle-painted-v2.png'
CASE_LOG=[]
def bogies(s):
 return city.rail.at(s-HALF_BOGIE_PITCH)[0],city.rail.at(s+HALF_BOGIE_PITCH)[0]
def centre(a,b):return ((a[0]+b[0])/2,(a[1]+b[1])/2)
def angle(a,b):return math.atan2(b[1]-a[1],b[0]-a[0])
def dist(a,b):return math.hypot(a[0]-b[0],a[1]-b[1])
def rail_error_from_mark(q,measure=1600):
 return min(dist(q,city.rail.at(city.rail.total*i/measure)[0]) for i in range(measure+1))
def units_at(t):
 cycle=city.rail.total+(CAR_COUNT-1)*COUPLER_PITCH+40
 lead=t*TRACK_SPEED%cycle
 for index in range(CAR_COUNT):
  s=lead-index*COUPLER_PITCH
  if HALF_BOGIE_PITCH<=s<=city.rail.total-HALF_BOGIE_PITCH:
   rear,front=bogies(s)
   yield index,s,rear,front
def specs():
 result=[]
 for kind,file,marks in [('cab',HEAD_ART,HEAD_BOGIES),('body',BODY_ART,HEAD_BOGIES)]:
  file=P/file
  if not file.exists():
   if kind=='body':continue
   raise FileNotFoundError(file)
  sprite=Image.open(file).convert('RGBA')
  if sprite.size!=(1774,887):
   # Transform marked support points into the matching normalized source frame.
   marks=tuple((x*sprite.width/1774,y*sprite.height/887) for x,y in marks)
  # Opaque color in the corners would paint over the rails and map.
  if any(sprite.getpixel((int(x*(sprite.width-1)),int(y*(sprite.height-1))))[3]>10 for x,y in ((.01,.01),(.99,.01),(.01,.86),(.99,.99))):
   if kind=='body':continue
   raise ValueError('Unclean transparent carriage master')
  # Prefilter where the projected sprite is only 80px across to avoid
  # aliasing high-frequency window detail through the affine sampler.
  size=(236,round(sprite.height*236/sprite.width))
  marks=tuple((x*size[0]/sprite.width,y*size[1]/sprite.height) for x,y in marks)
  sprite=sprite.resize(size,Image.Resampling.LANCZOS)
  result.append((sprite,marks))
 return result
def project(dst,art,marks,rear,front,zoom=1):
 rear=tuple(q*zoom for q in rear);front=tuple(q*zoom for q in front)
 rs,fs=marks
 ax,ay=centre(rs,fs); sx,sy=centre(rear,front)
 theta=angle(rs,fs)-angle(rear,front)
 scale=dist(rs,fs)/dist(rear,front)
 u=math.cos(theta)*scale;v=math.sin(theta)*scale
 half=23*zoom; size=2*half+1
 x0=int(math.floor(sx))-half;y0=int(math.floor(sy))-half
 dx,dy=x0-sx,y0-sy
 # Map output pixels backwards into the published transparent original. The two
 # contact marks land on the sampled rail; roof pixels sit above them.
 tmp=art.transform((size,size),Image.Transform.AFFINE,
     (u,-v,ax+u*dx-v*dy,v,u,ay+v*dx+u*dy),
     resample=Image.Resampling.BICUBIC)
 if x0+size>0 and y0+size>0 and x0<dst.width and y0<dst.height:
  dst.alpha_composite(tmp,(x0,y0))
def verify():
 # Independent ruler marks on the visible rail from a tripled map crop.
 rail_marks=[(0,174),(30,159),(60,144),(90,129),(120,114),(150,98),(180,83),(210,66),(230,49),(246,32),(255,15),(259,0)]
 errors=[rail_error_from_mark(p) for p in rail_marks]
 assert max(errors)<3.5,errors
 full=0
 tests=0
 angle_delta=[]
 for i in range(600):
  t=i/40
  train=list(units_at(t))
  if len(train)==CAR_COUNT:full+=1
  for a,b in zip(train,train[1:]):
   assert abs(a[1]-b[1]-COUPLER_PITCH)<.00001
   tests+=1
  for _,s,rear,front in train:
   assert 20.0<dist(rear,front)<23.01
   middle=city.rail.at(s)[0]
   assert dist(centre(rear,front),middle)<=2.2
   headings=[angle(*bogies(s+d)) for d in (-.25,.25)]
   angle_delta.append(abs(headings[1]-headings[0]))
   tests+=2
 assert full>100
 assert max(angle_delta)<.09
 return {'cars':CAR_COUNT,'rendered_formation_arc_length':(CAR_COUNT-1)*COUPLER_PITCH+2*HALF_BOGIE_PITCH,
    'checked_frames':600,'fully_present_samples':full,'sampled_assertions':tests,
    'manual_track_ruler_marks':rail_marks,'max_manual_mark_error_1200px':round(max(errors),3),'max_bogie_angle_change_half_pixel_deg':round(math.degrees(max(angle_delta)),3),
    'uses_native_runtime':False,'city_map_sha256':json.loads((P/'hyderabad_cyber_plot_anchors.json').read_text())['image_sha256']}
full=Image.open(P/'cyber_source.png').convert('RGBA')
crop=full.crop((0,0,round(360*full.width/1200),round(205*full.height/514)))
ZOOM_BACKGROUND=crop.resize((1080,615),Image.Resampling.LANCZOS)
def frame(t,art):
 im=ZOOM_BACKGROUND.copy()
 for index,s,rear,front in reversed(list(units_at(t))):
  sprite,marks=art[0 if index==0 else len(art)-1]
  project(im,sprite,marks,rear,front,3)
 return im
def clip():
 art=specs()
 report=verify()
 report['middle_car_art_available']=len(art)==2
 report['prefiltered_car_pixel_buffers']=[list(a[0].size) for a in art]
 (P/'Hyderabad-Painted-Metro-Track-QA.json').write_text(json.dumps(report,indent=2)+'\n')
 out=str(P/'Hyderabad-Painted-Metro-Track-Preview.mp4')
 process=subprocess.Popen(['ffmpeg','-loglevel','error','-y','-f','rawvideo','-pix_fmt','rgb24','-s','1080x720','-r','20','-i','-','-c:v','libx264','-crf','18','-pix_fmt','yuv420p','-movflags','+faststart',out],stdin=subprocess.PIPE)
 root='/usr/share/fonts/truetype/dejavu/'
 h=ImageFont.truetype(root+'DejaVuSans-Bold.ttf',37); sm=ImageFont.truetype(root+'DejaVuSans.ttf',20)
 for n in range(240):
  t=n/20
  scene=frame(t,art)
  canvas=Image.new('RGB',(1080,720),'#192921')
  top=ImageDraw.Draw(canvas)
  top.text((27,15),'HYDERABAD  /  PAINTED METRO',font=h,fill='#f3dcae')
  top.text((29,65),'Five coupled cars  •  wheels aligned through the bend',font=sm,fill='#ede5d0')
  closeup=scene.convert('RGB')
  canvas.paste(closeup,(0,105))
  if n in (101,138):canvas.save(P/f'Hyderabad-Painted-Metro-Frame-{n}.jpg',quality=94)
  process.stdin.write(canvas.tobytes())
 process.stdin.close()
 assert process.wait()==0
 print(report)
if __name__=='__main__':clip()
