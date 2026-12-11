"""Offline route simulation/review for the Cyber Towers Hyderabad map. Not an Android build."""
import bisect, json, math, subprocess
from pathlib import Path
from PIL import Image, ImageColor, ImageDraw, ImageFont
P=Path(__file__).resolve().parent
W,H=1200,514
img=Image.open(P/'cyber_source.png').convert('RGBA').resize((W,H),Image.Resampling.LANCZOS)
hsv=img.convert("HSV")
lots=json.loads((P/'hyderabad_cyber_plot_anchors.json').read_text())["lots"]
def distance(a,b):return math.hypot(b[0]-a[0],b[1]-a[1])
def lerp(a,b,v):return tuple(a[i]+(b[i]-a[i])*v for i in (0,1))
def center(lot):return tuple(a*b for a,b in zip(lot['building_ground_anchor_uv'],(W,H)))
def poly(lot):return [(x*W,y*H) for x,y in lot['hit_polygon_uv']]
def in_plot(point,plot):
 x,y=point
 return all((b[0]-a[0])*(y-a[1])-(b[1]-a[1])*(x-a[0])>=0 for a,b in zip(plot,plot[1:]+plot[:1]))
class Path2:
 def __init__(self,pts):
  self.pts=pts
  self.length=[0.]
  for a,b in zip(pts,pts[1:]): self.length.append(self.length[-1]+distance(a,b))
  self.total=self.length[-1]
 def at(self,d):
  d=max(0.,min(self.total,d))
  i=max(0,min(len(self.pts)-2,bisect.bisect_right(self.length,d)-1))
  a,b=self.pts[i:i+2]
  return lerp(a,b,(d-self.length[i])/(self.length[i+1]-self.length[i])),(b[0]-a[0],b[1]-a[1])
def smooth(pts):
 # Quadratic smoothing preserves offscreen ends of the railway.
 for _ in range(2):
  pts=[pts[0]]+[p for a,b in zip(pts,pts[1:]) for p in (lerp(a,b,.25),lerp(a,b,.75))]+[pts[-1]]
 return pts
rail_points=[(-59,204),(0,174),(30,159),(60,144),(100,124),(140,103),(180,83),(200,72),(219,59),(236,44),(249,27),(256,12),(259,0),(261,-54)]
rail=Path2(smooth(rail_points))
road_raw=[
 [(1,299),(10,299),(75,266),(130,236),(190,207),(245,178),(295,157),(350,119)],
 [(490,445),(560,404),(635,365),(720,336)],
 [(120,361),(190,325),(256,293),(312,267),(365,237),(423,207)],
 [(548,149),(614,113),(657,94)]]
roads=[Path2(q) for q in road_raw]
def asphalt(x,y):
 if not (0<=x<W and 0<=y<H): return False
 _,s,v=hsv.getpixel((x,y))
 return (s<77 and 42<v<196) or (s<53 and v>=184)
counts=0
road_stats=[]
for route in roads:
 matches=total=0
 for n in range(math.ceil(route.total*2)):
  (x,y),_=route.at(n/2)
  matches+=any(asphalt(round(x),round(y)+dy) for dy in range(-2,3))
  total+=1
 assert matches/total>=.96
 road_stats.append([matches,total]);counts+=total
def fronts(lot):
 # Front lower-left curb plus path into the front half of the plot.
 ne,e,s,w=poly(lot); c=center(lot)
 dx,dy=s[0]-w[0],s[1]-w[1]; length=math.hypot(dx,dy)
 normal=(-dy/length,dx/length)
 curb=[tuple(v+7*normal[j] for j,v in enumerate(lerp(w,s,t))) for t in (.15,.52,.87)]
 edge=lerp(w,s,.52)
 door=lerp(edge,c,.72)
 return Path2([curb[0],curb[1],edge,door]),Path2(curb),door
front={lot['lot']:fronts(lot) for lot in lots}
for lot in lots:
 i=lot["lot"]; path,walk,door=front[i]
 assert in_plot(door,poly(lot))
 assert not in_plot(walk.at(walk.total/2)[0],poly(lot))
 for step in range(65):
  pt,_=path.at(path.total*step/64)
  assert not any(in_plot(pt,poly(other)) for other in lots if other["lot"]!=i)
  counts+=1
# Customers are cosmetic. Empty, closed or constructing businesses provide no route.
def customers(open_lots,t):
 for lot in sorted(open_lots & set(front)):
  path,_,_=front[lot]
  for visitor in range(2):
   u=(t+visitor*4.8+lot*.43)%12
   if u>10.5:continue
   d=min(1,u/4,(10.5-u)/4)*path.total
   pt,heading=path.at(d)
   yield lot,pt,heading if u<6.5 else (-heading[0],-heading[1]),visitor
for i in range(120):
 t=i/10
 assert all(lot==13 for lot,*_ in customers({13},t))
 assert not list(customers(set(),t))
 counts+=2
open_lots={13}
fontroot='/usr/share/fonts/truetype/dejavu/'
f=ImageFont.truetype(fontroot+'DejaVuSans-Bold.ttf',20)
small=ImageFont.truetype(fontroot+'DejaVuSans.ttf',14)
# Fixed assets and stages; only angle-cleared stage 1 shown on the map.
shop=Image.open(P/'irani-chai-stage-1-cyber-fit.png').convert('RGBA')
k=1/3.5
shop=shop.resize(tuple(round(v*k) for v in shop.size),Image.Resampling.LANCZOS)
store_pos=center(lots[12])
def capsule(d,point,heading,L,B,color,kind,opacity=255):
 def ink(value):return ImageColor.getrgb(value)+(opacity,)
 x,y=point; vx,vy=heading; norm=math.hypot(vx,vy); ux,uy=vx/norm,vy/norm; nx,ny=-uy,ux
 def p(u,v,a=0):return (x+u*ux+v*nx,y+u*uy+v*ny-a)
 d.polygon([p(-L,-B),p(L,-B),p(L,B),p(-L,B)],fill=ink('#243631'))
 d.polygon([p(-L,-B,3),p(L,-B,3),p(L,B,3),p(-L,B,3)],fill=ink(color),outline=ink('#1e3937'))
 d.polygon([p(-L*.64,-B*.69,3),p(L*.64,-B*.69,3),p(L*.64,B*.69,3),p(-L*.64,B*.69,3)],fill=ink('#e7eee9' if kind=='metro' else '#254d58'))
 if kind=='metro':
  d.line([p(-L*.91,B*.9,1),p(L*.91,B*.9,1)],fill=ink('#078d8a'),width=2)
  for v in [-.56,-.2,.2,.56]:
   d.line([p(v*L,-B*.68,3),p(v*L,B*.68,3)],fill=ink('#9fb6ad'),width=1)
def person(d,pt,index,t):
 x,y=pt; c=['#b22f3d','#177b78','#9c631b','#49328b','#2e6e42'][index%5]
 b=math.sin(t*13+index)
 d.ellipse((x-3,y-1,x+3,y+1),fill='#535743')
 d.line((x-1,y-5,x-1+b*1.5,y),fill='#35332a',width=1)
 d.line((x+1,y-5,x+1-b*1.5,y),fill='#35332a',width=1)
 d.rounded_rectangle((x-2.6,y-10,x+2.6,y-4),radius=2,fill=c,outline='#232c25')
 d.ellipse((x-2,y-13,x+2,y-9),fill='#eaba86',outline='#553626')
def render(t):
 im=img.copy()
 phase=t%12
 for r,route in enumerate(roads):
  layer=Image.new('RGBA',im.size)
  dr=ImageDraw.Draw(layer)
  population=(4,3,3,2)[r]
  for car in range(population):
   d=((t*(18+r*3)+car*route.total/population+r*17)%route.total)
   x,h=route.at(d)
   capsule(dr,x,h,5.4 if car%3 else 7.8,3.2,['#e2a738','#b95b39','#e6dbc3','#439890','#6686a4'][((car+r)%5)],'car',round(255*min(1,d/20,(route.total-d)/20)))
  im.alpha_composite(layer)
 # Street NPCs follow curb routes; queue has its own protected frontage lane.
 pedestrians=[]
 for n,i in enumerate([1,2,4,5,7,8,9,10,11,12,14,15,16,17]):
  _,walk,_=front[i]
  u=((t*(7+(n%3))+n*6)% (walk.total*2))/walk.total
  pt,_=walk.at(min(u,2-u)*walk.total)
  pedestrians.append((pt,n))
 for i,pt,h,v in customers(open_lots,t):pedestrians.append((pt,v+19))
 dr=ImageDraw.Draw(im)
 for pt,n in sorted(pedestrians,key=lambda z:z[0][1]):
  if pt[1]<store_pos[1]+9:person(dr,pt,n,t)
 im.alpha_composite(shop,(round(store_pos[0]-208*k),round(store_pos[1]-360*k)))
 dr=ImageDraw.Draw(im)
 for pt,n in sorted(pedestrians,key=lambda z:z[0][1]):
  if pt[1]>=store_pos[1]+9:person(dr,pt,n,t)
 # Three coupled car bodies follow the same continuous rail at fixed headway.
 lead=(t*47)%(rail.total+135)
 for car in range(3):
  d=lead-26*car
  if 0<d<rail.total:
   x,h=rail.at(d)
   capsule(dr,x,h,12,5,'#fcf0cc','metro')
 # Vector bird silhouettes are QA stand-ins, not final production bird art.
 for j in range(5):
  bx=282+(t*25+j*19)%133; by=28+7*math.sin(t+j)+j*5
  b=math.sin(t*9+j)*3
  dr.line([(bx-6,by-3-b),(bx-2,by-2),(bx,by+2),(bx+2,by-2),(bx+6,by-3-b)],fill='#fbefd9',width=2)
 out=Image.new('RGB',(W,H+66),'#192921')
 out.paste(im,(0,66),im)
 o=ImageDraw.Draw(out)
 o.text((25,10),'HYDERABAD  /  LIVING CITY STUDY',font=f,fill='#fff0c8')
 o.text((26,38),'Moving metro  •  Road traffic  •  Sidewalk NPCs  •  Chai customers  •  Birds',font=small,fill='#e3ddc9')
 o.text((1015,14),'QA VISUAL PREVIEW',font=small,fill='#b9d5c9')
 return out
if __name__=="__main__":
 checks={'status':'offline QA motion study, not Android integration','sample_assertions':counts,'road_asphalt_pixel_proximity':road_stats,'roads':road_raw,'rail_sample_points':rail_points,'customer_plot_routes':len(front),'preview_open_lots':sorted(open_lots),'rail_cars':3,'road_vehicles':12,'pedestrians':14,'birds':5}
 (P/'hyderabad-city-life-qa.json').write_text(json.dumps(checks,indent=2)+'\n')
 render(4.0).save(P/'Hyderabad-Living-City-Preview.jpg',quality=94,subsampling=0)
 cmd=['ffmpeg','-loglevel','error','-y','-f','rawvideo','-pix_fmt','rgb24','-s','1200x580','-r','15','-i','-','-c:v','libx264','-crf','19','-pix_fmt','yuv420p','-movflags','+faststart',str(P/'Hyderabad-Living-City-Preview.mp4')]
 process=subprocess.Popen(cmd,stdin=subprocess.PIPE)
 for index in range(15*12):process.stdin.write(render(index/15).tobytes())
 process.stdin.close()
 assert process.wait()==0
 print(checks)
