#!/usr/bin/env python3
"""Original vector terrain; all business contacts use the code-defined plot centers."""
from pathlib import Path
import sys,random
r=random.Random(498)
out=['''<svg xmlns="http://www.w3.org/2000/svg" width="450" height="265" viewBox="0 0 450 265"><defs>
<linearGradient id="land" x1="0" y1="0" x2="1" y2="1"><stop stop-color="#dece95"/><stop offset=".48" stop-color="#b5bd79"/><stop offset="1" stop-color="#e2c58c"/></linearGradient>
<linearGradient id="lake" x2=".9" y2="1"><stop stop-color="#6ac0b2"/><stop offset="1" stop-color="#377a8b"/></linearGradient>
</defs><rect width="450" height="265" fill="url(#land)"/>''']
def path(d,color,stroke="none",w=0,extra=""):
    out.append(f'<path d="{d}" fill="{color}" stroke="{stroke}" stroke-width="{w}" {extra}/>')
def ell(x,y,w,h,color,opacity=1):
    out.append(f'<ellipse cx="{x}" cy="{y}" rx="{w}" ry="{h}" fill="{color}" opacity="{opacity}"/>')
for i in range(700):
 x=r.uniform(3,447); y=r.uniform(4,260)
 ell(round(x,2),round(y,2),round(r.uniform(.25,.85),2),.35,r.choice(("#f8e3a6","#6b8652","#a58556")),r.uniform(.12,.28))
for y in (15,59,103,147,191,235):
 end=107 if y==235 else 442
 path(f"M8,{y} H{end}","none","#e4c394",7,'stroke-linecap="round"')
 path(f"M8,{y} H{end}","none","#a98665",4,'stroke-linecap="round"')
 path(f"M9,{y} H{end-1}","none","#d1a675",.55,'stroke-dasharray="4 5"')
for i in range(3):
 x=105+i*98
 d="M"+f"{x},15 "+" ".join(f"L{(x if j%2==0 else x+19)},{37+j*44}" for j in range(4))+f" L{x},191"
 path(d,"none","#e4c394",9,'stroke-linejoin="round"')
 path(d,"none","#a98665",6,'stroke-linejoin="round"')
 path(d,"none","#c9a579",.55,'stroke-dasharray="4 5"')
for i in range(17):
 x=56+i%4*98+i//4%2*19;y=37+i//4*44
 path(f"M{x},{y-19} L{x+38},{y} L{x},{y+19} L{x-38},{y} Z","#d3ba82","#ab9260",.6)
 path(f"M{x},{y-15} L{x+30},{y} L{x},{y+15} L{x-30},{y} Z","#e4ca96")
 path(f"M{x-30},{y} L{x},{y+15} L{x+30},{y}","none","#b49a68",.75)
 ell(x,y+1.4,11,2.1,"#b09763",.21)
# Stylized bounded lake foreground, not a surveyed map or a copied photo.
path("M121,230 Q123,211 147,207 Q160,205 177,214 Q194,219 194,237 Q191,250 167,252 Q143,252 126,246 Z","url(#lake)","#eac998",3)
path("M128,232 Q141,227 151,230 M173,240 Q180,238 186,235 M136,243 Q145,243 151,241","none","#b2dbcd",.75)
ell(160,237,8,2.9,"#55776d",.5)
path("M154,235 L159,232 L165,234 L165,237 L157,238 Z","#b4a589","#887d69",.65)
path("M160,217 Q161,217 161.5,219 L161.5,221 Q163.8,222 163.7,225 L162,227 L162,233 L158,233 L158.5,225 L157,226 L156.5,222 L159,221 L159,219 Z","#ede0c9","#99876b",.55)
# Low planted details kept outside footprints and the foreground silhouette clearance.
for x,y in [(10,47),(12,95),(12,139),(12,182),(11,246),(106,249),(116,253),(394,246),(409,239),(421,248),(435,234),(439,252),(437,170),(439,123),(438,74)]:
 ell(x+1,y+1.1,3.7,1.6,"#576c4a",.36)
 path(f"M{x},{y-6} V{y+1}","none","#806448",.8)
 ell(x,y-4.3,2.8,3.3,"#648656")
 ell(x-1,y-5.1,1.4,1.6,"#89a467")
out.append('</svg>')
Path(sys.argv[1]).write_text('\n'.join(out)+'\n')
