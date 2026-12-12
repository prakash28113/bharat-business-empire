"""Verify every compiled customer route against the current painted map and 48 sprite masks."""
from pathlib import Path
import re
import numpy as np
from PIL import Image

root=Path(__file__).resolve().parent.parent
src=root/'app/src/main'
java=src/'java/in/bharatempire/game'
res=src/'res/drawable-nodpi'
FLOAT=r'(-?(?:\d+\.\d+|\d+))f'
matrix=lambda s,n,sh:np.array([float(x) for x in re.findall(FLOAT,s.split(n+' = {',1)[1].split('};',1)[0])]).reshape(sh)
placement=(java/'CityPlacement.java').read_text()
pins=matrix(placement,'PIN',(12,4,3))
places=matrix(placement,'PLACE',(12,4,19,4))
roads=(java/'MumbaiShopVisits.java').read_text().split('short[][] PATHS = {',1)[1].split('};',1)[0]
routes=np.array([tuple(map(int,row.split(', '))) for row in re.findall(r'{([\d, ]+)}',roads)]).reshape(12,4,19,3,2)
m=np.asarray(Image.open(res/'city_map_mumbai.webp').convert('RGB'),dtype=np.int16)
w,h=1915,821
assert m.shape==(1296,3024,3)
band=np.array([[-2,-1],[-2,1],[0,0],[2,-1],[2,1]])
inside=np.array([[-1,0],[1,0],[0,0],[0,1],[0,-1]])
def rgb(coords):
    i=np.rint(coords*np.array([3024/w,1296/h])).astype(int)
    return np.moveaxis(m[i[...,1],i[...,0]],-1,0)
def paving(points):
    r,g,b=rgb(points)
    return (((r>=140)&(r-g>=10)&(g-b>=10))|((r>=224)&(g>=205)&(b>=162)&(r>=g-9)&(b<=r+6)))
def alpha(im,coords,pin,place):
    gain=place[2]*place[3]/pin[2]
    xy=np.rint((coords-place[:2])/gain+pin[:2]).astype(int)
    ok=(xy[...,0]>=0)&(xy[...,1]>=0)&(xy[...,0]<im.shape[1])&(xy[...,1]<im.shape[0])
    out=np.zeros(xy.shape[:-1],dtype=np.uint8)
    out[ok]=im[xy[...,1][ok],xy[...,0][ok]]
    return out
masks=[[np.asarray(Image.open(res/f'city_b{j:02}_s{k+1}.webp').convert('RGBA'))[:,:,3] for k in range(4)] for j in range(12)]
paths=0; samples=0; adjacent=0
# A compact occupancy union for the 48 possible sprites of each other plot;
# validate the walking ground never enters any adjacent building silhouette.
grid=np.moveaxis(np.indices((h,w),dtype=np.float32),0,-1)[...,::-1]
nearby=[]
for p in range(19):
    block=np.zeros((h,w),bool)
    if p:
        gx,gy=places[0,0,p,:2]
        x0=max(0,int(gx)-130); x1=min(w,int(gx)+131)
        y0=max(0,int(gy)-160); y1=min(h,int(gy)+80)
        coords=grid[y0:y1,x0:x1]
        for j in range(12):
            for k in range(4):
                block[y0:y1,x0:x1]|=alpha(masks[j][k],coords,pins[j,k],places[j,k,p])>=144
    nearby.append(block)
bad=[]
for j in range(12):
    for k in range(4):
        for p,line in enumerate(routes[j,k]):
            if p==0:
                assert not np.any(line)
                continue
            a,b,c=line
            assert np.linalg.norm(a-b)>=9 and np.linalg.norm(b-c)>=3,(j,k,p,line)
            walk=np.linspace(a,b,101)
            assert paving(walk[:,None,:]+band).all(),(j,k,p,'sidewalk')
            spur=np.linspace(b,c,101)
            samples+=walk.shape[0]*band.shape[0]
            pts=np.r_[walk,spur][:,None,:]+inside
            assert np.max(alpha(masks[j][k],pts,pins[j,k],places[j,k,p]))<144,(j,k,p,'own silhouette')
            xy=np.rint(pts).astype(int)
            for d,bits in enumerate(nearby):
                if d==p or d==0: continue
                if bits[xy[...,1],xy[...,0]].any():bad.append((j,k,p,d))
                adjacent+=xy.shape[0]*xy.shape[1]
            paths+=1
assert not bad,bad[:30]
assert paths==864
print(f'Mumbai: {paths} entrance routes; {samples:,} pavement samples; {adjacent:,} adjacent-silhouette samples passed.')
