from pathlib import Path
from PIL import Image, ImageDraw
import csv, json, math
p=Path(__file__).resolve().parent
im=Image.open(p.parent/'native-cyber/cyber_metro_map.webp').convert('RGB')
rows=list(csv.DictReader((p/'junction-samples.csv').open()))
for r in rows:
 for k in r.keys()-{'gesture','mode'}: r[k]=float(r[k])
def pts(k): return [(r[k+'x'],r[k+'y']) for r in rows]
# Pixel checks exclude visible painted white markings and shadowed asphalt.
hsv=im.convert('HSV')
def asphalt(x,y):
 _,s,v=hsv.getpixel((round(x),round(y)))
 return (s<86 and 35<v<213) or (s<65 and v>=190)
def sidewalk(x,y):
 h,s,v=hsv.getpixel((round(x),round(y)))
 return (h<31 or h>232) and 35<s<200 and v>93
visible=[r for r in rows if r['opacity']>=.5]
vehicle_ground=[]
for r in visible:
 # 14x5 projected ground-footprint with 3x3 supports.
 for u in (-6,0,6):
  for v in (-2,0,2):
   q=(r['cx']+u*-.872+v*.49,r['cy']+u*.49+v*.872)
   vehicle_ground.append((q,asphalt(*q)))
for k in ('a','b'):
 print(k,sum(sidewalk(*q) for q in pts(k)),[(q,hsv.getpixel(tuple(map(round,q)))) for q in pts(k)[::150]])
print('constable',sidewalk(194,461),hsv.getpixel((194,461)))
print('vehicle supports',sum(v for _,v in vehicle_ground),len(vehicle_ground))
# Review map and support points rather than presenting proof of character artwork.
roi=(150,411,285,490)
z=6
chart=im.crop(roi).resize(((roi[2]-roi[0])*z,(roi[3]-roi[1])*z))
d=ImageDraw.Draw(chart)
def screen(q):return ((q[0]-roi[0])*z,(q[1]-roi[1])*z)
def dot(q,color,s=2):
 a,b=screen(q);d.ellipse((a-s,b-s,a+s,b+s),fill=color)
for q,ok in vehicle_ground[::9]: dot(q,'#49d9ee' if ok else 'red')
for k,col in (('a','#f9d85c'),('b','#e084fd')):
 d.line([screen(q) for q in pts(k)],fill=col,width=3)
 for r in rows[::100]:
  q=(r[k+'x'],r[k+'y']); target=(q[0]+3*r[k+'fx'],q[1]+3*r[k+'fy'])
  d.line((screen(q),screen(target)),fill=col,width=2)
  dot(q,col,3)
dot((194,461),'#62ff87',5)
stop=next(r for r in rows if r['t']==5)
dot((stop['cx'],stop['cy']),'#ff4134',7)
chart.save(p/'Junction-Geometry.png')

# In the flattened map, lamps and cast shadows may cover asphalt in projection.
# The only rejected support pixels must be on the marked foreground lamp head,
# which would require an image-layer occluder if painted cars were composited.
lamp=(252.0,431.0,267.0,441.0)
for q,ok in vehicle_ground:
 if not ok:
  assert lamp[0]<=q[0]<=lamp[2] and lamp[1]<=q[1]<=lamp[3], q
assert len(rows)==1601
assert len(visible)>900
assert all(sidewalk(*q) for k in ('a','b') for q in pts(k))
assert sidewalk(194,461)
assert rows[-1]['gesture']=='RELAXED' and rows[-1]['opacity']==0 # final seam
assert all(rows[0][k]==rows[-1][k] for k in rows[0] if k!='t')
for r,s in zip(rows[:-2],rows[1:-1]):
 assert s['d']-r['d']>=-1e-7 and s['d']-r['d']<=.16001
 assert math.dist((r['ax'],r['ay']),(s['ax'],s['ay']))<.1
 assert math.dist((r['bx'],r['by']),(s['bx'],s['by']))<.1
 if r['mode']=='TALK':
  dx,dy=r['bx']-r['ax'],r['by']-r['ay']
  assert dx*r['afx']+dy*r['afy']>6 and dx*r['bfx']+dy*r['bfy']<-6
 if r['mode']=='LOOK_IN':
  for k in ('a','b'):
   dx,dy=143-r[k+'x'],481-r[k+'y']
   assert (dx*r[k+'fx']+dy*r[k+'fy']) / math.hypot(dx,dy) > .999
 if 4.3<=r['t']<6.5:
  assert r['gesture']=='HOLD_PALM' and r['d']==41 and r['speed']==0
 if 1<=r['t']<6.5:
  assert r['d']<=41
 if 6.5<r['t']<7.75:
  assert r['gesture']=='WAVE_THROUGH' and r['d']>41 and r['speed']>0
def dist(x,y,q): return math.hypot(x-q[0],y-q[1])
assert all(dist(r['ax'],r['ay'],(r['bx'],r['by']))>6 for r in rows)
ground_gap=min(dist(r['cx'],r['cy'],(r[k+'x'],r[k+'y'])) for r in visible for k in ('a','b'))
assert ground_gap>9
o=dict(sample_frames=len(rows), time_step_seconds=.01, vehicle_ground_supports=len(vehicle_ground),
       asphalt_or_marking_supports=sum(v for _,v in vehicle_ground),
       foreground_lamp_head_supports=sum(not v for _,v in vehicle_ground),
       sidewalk_pedestrian_samples=len(rows)*2, car_to_pedestrian_minimum_px=ground_gap,
       start_state=rows[0], stopped_state=stop, release_state=rows[655], seam_state=rows[-1],
       native_or_android_visual_validation=False, map_art='existing native QA map only')
(p/'junction-evidence.json').write_text(json.dumps(o,indent=2)+'\n')
print('PASS',o)
