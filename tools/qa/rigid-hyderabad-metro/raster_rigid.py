from pathlib import Path
from collections import defaultdict
import csv,math,json
from PIL import Image,ImageDraw
import numpy as np
from scipy.ndimage import label
D=Path(__file__).resolve().parent
E=3
atlas=Image.open(D.parent/'exact-metro/cyber_metro_car.webp').convert('RGBA')
skins=[atlas.crop((0,i*320,548,(i+1)*320)) for i in range(3)]
frames=defaultdict(list)
for a in csv.reader(open(D/'frames.csv')):
 frames[int(a[0])].append((int(a[1]),*map(float,a[2:])))
mapfile=D.parent/'native-cyber/cyber_metro_map.webp'
back=Image.open(mapfile).convert('RGBA').resize((1200*E,514*E))
plots=json.loads((D.parent/'hyderabad_cyber_plot_anchors.json').read_text())['lots']
src=D.parent/'ev-upgrades'
rows=json.loads((src/'cyber-buildings-audit.json').read_text())['placements']
mask=Image.new('RGBA',(300*E,230*E))
for row in rows:
 u,v=plots[row['shop']]['building_ground_anchor_uv']
 dx,dy=row['offset'];px,py=row['pixel_pivot'];f=row['scale']
 im=Image.open(src/'assets'/row['asset']).convert('RGBA')
 mask.alpha_composite(im.resize((round(im.width*f*E),round(im.height*f*E)),Image.Resampling.BILINEAR),
 (round((u*1200+dx-px*f)*E),round((v*514+dy-py*f)*E)))
occ=np.asarray(mask.getchannel('A'))>=16
edge=Image.new('L',mask.size)
rim=[0,185,30,170,60,154,100,133,140,111,180,90,200,79,227,60,246,44,260,27,265,12,266,0]
ImageDraw.Draw(edge).polygon([(0,0)]+[(rim[i]*E,rim[i+1]*E) for i in range(0,len(rim),2)],fill=255)
edge_arr=np.asarray(edge)>0
hidden=0
def render(rows):
 frame=Image.new('RGBA',mask.size)
 pen=ImageDraw.Draw(frame)
 for r,n in zip(rows,rows[1:]):
  idx,ax,ay,bx,by,*_=r; j,cx,cy,dx,dy,*_=n
  if j!=idx+1:continue
  h=math.hypot(bx-ax,by-ay); ux,uy=(bx-ax)/h,(by-ay)/h
  g=math.hypot(dx-cx,dy-cy); vx,vy=(dx-cx)/g,(dy-cy)/g
  ts=math.hypot(ux+vx,uy+vy)
  p=(E*((ax+bx)/2+19.7*ux+4*uy),E*((ay+by)/2+19.7*uy-4*ux))
  j=(E*(bx+4*(uy+vy)/ts),E*(by-4*(ux+vx)/ts))
  q=(E*((cx+dx)/2-19.7*vx+4*vy),E*((cy+dy)/2-19.7*vy-4*vx))
  pen.line([p,j,q],fill='#344456',width=round(3.2*E),joint='curve')
  for x1,y1 in (p,j,q):pen.ellipse((x1-1.6*E,y1-1.6*E,x1+1.6*E,y1+1.6*E),fill='#344456')
 for idx,x,y,a,b,m0,m1,m2,m3,m4,m5 in reversed(rows):
  h=math.hypot(a-x,b-y);m2+=(b-y)/h;m5-=(a-x)/h
  i0,i1,i2,i3=m4/(m0*m4-m1*m3),-m1/(m0*m4-m1*m3),-m3/(m0*m4-m1*m3),m0/(m0*m4-m1*m3)
  uu,vv=round(E*(x+a)*.5)-150,round(E*(y+b)*.5)-150
  tr=(i0/E,i1/E,i0*(uu/E-m2)+i1*(vv/E-m5),i2/E,i3/E,i2*(uu/E-m2)+i3*(vv/E-m5))
  im=skins[idx].transform((301,301),Image.Transform.AFFINE,tr,resample=Image.Resampling.BILINEAR)
  frame.alpha_composite(im,(uu,vv))
 global hidden
 alpha=np.asarray(frame.getchannel('A')).copy()
 hidden+=int(np.sum((alpha>=48)&~edge_arr))
 alpha[~edge_arr]=0
 frame.putalpha(Image.fromarray(alpha))
 return frame
shots={};scores=[];n=bad=0
for f,group in frames.items():
 frame=render(group); z=np.asarray(frame.getchannel('A'))>=48
 assert not (z&occ).any(),f
 # Drop tiny speckles; the carriage group must be one component whenever all three are safely on the map.
 cool=len(group)==3 and all(18<a<285 and 18<b<217 for _,x,y,a,b,*_ in group) and all(18<x<285 and 18<y<217 for _,x,y,*_ in group)
 if cool:
  n+=1; ll,_=label(z,structure=np.ones((3,3)))
  counts=np.bincount(ll.ravel())[1:]
  if sum(counts>=80)!=1:bad+=1
  if f<1100: scores.append((f,frame,group))
assert n>80 and bad==0,(n,bad)
for key,x in [('bend',71),('straight',137)]:
 f,frame,group=min(scores,key=lambda z:abs(z[2][1][2]-x))
 shots[key]=(f,Image.alpha_composite(back.crop((0,0,*frame.size)),frame))
out=Image.new('RGB',(1800,727),'#183332');d=ImageDraw.Draw(out)
for i,key in enumerate(('bend','straight')):
 f,im=shots[key];out.paste(im,(i*900,37));d.text((18+i*900,11),key.upper()+'  |  ONE CONNECTED THREE-CAR METRO',fill='white')
out.save(D/'Hyderabad-Short-Metro-Preview.jpg',quality=94)
print(json.dumps({'sampled_frames':len(frames),'all_on_bridge':n,'separated':bad,'business_overlaps':0,'foreground_occluded_samples':hidden},indent=2))
