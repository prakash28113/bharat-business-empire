#!/usr/bin/env python3
"""Verify packaged Hyderabad art, footprint and all legal staged pair envelopes."""
from pathlib import Path
from PIL import Image, ImageChops
import hashlib,io,itertools,json,sys,zipfile

root=Path(__file__).resolve().parents[2]
assets=root/"app/src/qa/assets/phase3/hyderabad"
dst=44/760
stages=((1,.60),(5,.78),(10,1.))
scale=3
detail={}
boxes={}
def center(plot):
    return 56+(plot%4)*98+((plot//4)%2)*19,37+(plot//4)*44

def inspect(im,plot,stage,growth):
    assert im.mode=="RGBA"
    w,h=im.size
    a=im.getchannel("A")
    x0,y0,x1,y1=a.getbbox()
    assert 0<x0<x1<w and 0<y0<y1<h
    assert abs((y1/h*950-850)*dst)<1.3,"bottom edge differs from contact"
    opaque_width=(x1-x0)/w*1000*dst
    assert 44*growth-1.0<=opaque_width<=44*growth+1.3,opaque_width
    x,y=center(plot)
    assert y+18+(y0/h*950-850)*dst>5,"roof clipped"
    half=22*growth
    contact=max(abs(xx)/40+abs(yy)/20 for xx,yy in ((0,18),(-half,18-half/2),(0,18-half),(half,18-half/2)))
    assert contact<=.901,"ground contact crosses the inner 90% diamond"
    # Test sampled alpha masks at the real projection and common draw scale. No editing of the source.
    resized=a.resize((round(1000*dst*scale),round(950*dst*scale)),Image.Resampling.BILINEAR)
    mask=resized.point(lambda n:255 if n>=104 else 0)
    b=mask.getbbox()
    L=round((x-500*dst)*scale)+b[0];T=round((y+18-850*dst)*scale)+b[1]
    boxes[plot,stage]=(L,T,L+b[2]-b[0],T+b[3]-b[1],mask.crop(b))
    return {"alpha_bbox":[x0,y0,x1,y1],"logical_width":round(opaque_width,3),"ground_contact_mask_max":round(contact,3)}
with zipfile.ZipFile(sys.argv[1]) as apk:
    def read(n):
        blob=(assets/n).read_bytes()
        assert apk.read(f"assets/phase3/hyderabad/{n}")==blob,n
        return blob
    for plot,b in enumerate(("chai","vegetable","kirana","restaurant","clothing","salon")):
        previous=0
        for stage,growth in stages:
            n=f"{b}_stage_{stage}.png";blob=read(n)
            with Image.open(io.BytesIO(blob)) as im:
                assert im.size==(340,323)
                info=inspect(im,plot,stage,growth)
                assert info["logical_width"]>previous
                previous=info["logical_width"]
            detail[n]={"sha256":hashlib.sha256(blob).hexdigest(),**info}
    n="district_stages.png";blob=read(n)
    atlas_info={}
    with Image.open(io.BytesIO(blob)) as im:
        assert im.mode=="RGBA" and im.size==(1620,1026)
        for plot in range(17):
            previous=0
            for ord_,(stage,growth) in enumerate(stages):
                slot=plot*3+ord_;x=slot%9*180;y=slot//9*171
                cell=im.crop((x,y,x+180,y+171))
                if plot<6:
                    assert cell.getchannel("A").getbbox() is None
                    continue
                info=inspect(cell,plot,stage,growth)
                assert info["logical_width"]>previous
                previous=info["logical_width"]
                atlas_info[f"{plot}:{stage}"]=info
    detail[n]={"sha256":hashlib.sha256(blob).hexdigest(),"dimensions":[1620,1026],"stages":atlas_info}
    n="terrain.png";blob=read(n)
    with Image.open(io.BytesIO(blob)) as im:
        assert im.size==(900,530)
    assert "assets/phase3/hyderabad_old_city.webp" in apk.namelist()
    detail[n]={"sha256":hashlib.sha256(blob).hexdigest(),"dimensions":[900,530]}
tested=0
intersections=[]
for p,q in itertools.combinations(range(17),2):
    for (i,_),(j,_) in itertools.product(stages,repeat=2):
        tested+=1
        l1,t1,r1,b1,m1=boxes[p,i];l2,t2,r2,b2,m2=boxes[q,j]
        L,T,R,B=max(l1,l2),max(t1,t2),min(r1,r2),min(b1,b2)
        if L>=R or T>=B:continue
        m=ImageChops.multiply(m1.crop((L-l1,T-t1,R-l1,B-t1)),m2.crop((L-l2,T-t2,R-l2,B-t2)))
        px=m.histogram()[255]
        if px: intersections.append({"plots":[p,q],"stages":[i,j],"opaque_pixels":px})
print(json.dumps({"checked_assets":len(detail),"nonvacant_stages":len(boxes),"sampled_pair_count":tested,
                 "opaque_pair_intersections":intersections,"qa_assets":detail},indent=2))
assert len(boxes)==51
assert not intersections,intersections
