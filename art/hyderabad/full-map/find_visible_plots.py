import sys
from pathlib import Path
from PIL import Image,ImageDraw
from scipy.ndimage import binary_opening,binary_closing,label,find_objects
import numpy as np
a=Image.open(sys.argv[1]).convert("RGB")
arr=np.asarray(a).astype("int16")
R,G,B=arr[:,:,0],arr[:,:,1],arr[:,:,2]
g=(G>=124)&(R>=63)&(B<=122)&(G-R>=23)&(R-B>=15)
# Dense turf is much larger and less textured than trees.
p=binary_closing(binary_opening(g,iterations=2),iterations=5)
L,n=label(p)
objects=find_objects(L)
picks=[]
for i,obj in enumerate(objects,1):
 if obj is None: continue
 t,b,l,r=obj[0].start,obj[0].stop,obj[1].start,obj[1].stop
 m=L[obj]==i
 area=int(m.sum())
 if area<a.width*a.height*.0035 or r-l<a.width*.047 or b-t<a.height*.05: continue
 if area/((r-l)*(b-t))<.28: continue
 yy,xx=np.where(m)
 picks.append((round(l+xx.mean()),round(t+yy.mean()),[l,t,r,b],area))
groups=[]
for p in sorted(picks,key=lambda x:x[1]):
 if not groups or abs(p[1]-np.mean([x[1] for x in groups[-1]]))>a.height*.069:
  groups.append([])
 groups[-1].append(p)
for row in groups: row.sort()
path=Path(sys.argv[2]);b=a.copy();draw=ImageDraw.Draw(b)
out=[]
for row in groups:
 for x,y,rect,area in row:
  i=len(out)+1
  out.append(dict(art_order=i,center_xy=[x,y],visible_turf_bounds=rect,detected_turf_pixels=area))
  draw.ellipse((x-13,y-13,x+13,y+13),fill="#174541",outline="#f9edcc",width=2)
  draw.text((x,y),str(i),anchor="mm",fill="#fff7da",font_size=17)
b.save(path.with_suffix(".jpg"),quality=90)
import json
path.with_suffix(".json").write_text(json.dumps(dict(image_size=list(a.size),num_detected=len(out),row_groups=[len(r) for r in groups],plots=out),indent=2)+"\n")
print(len(out),[len(r) for r in groups],[n["center_xy"] for n in out])
