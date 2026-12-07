#!/usr/bin/env python3
"""Validate the packaged candidate assets; does not certify visual or physical-device acceptance."""
from pathlib import Path
from PIL import Image
import hashlib,io,json,sys,zipfile

root=Path(__file__).resolve().parents[2]
assets=root/"app/src/qa/assets/phase3/hyderabad"
dst=44/760
detail={}
with zipfile.ZipFile(sys.argv[1]) as apk:
    paths=set(apk.namelist())
    for b in ("chai","vegetable","kirana"):
        previous=0
        for stage,growth in ((1,.60),(5,.78),(10,1.)):
            n=f"{b}_stage_{stage}.png"
            blob=(assets/n).read_bytes()
            path=f"assets/phase3/hyderabad/{n}"
            assert apk.read(path)==blob,path
            with Image.open(io.BytesIO(blob)) as im:
                assert im.mode=="RGBA" and im.size==(340,323)
                x0,y0,x1,y1=im.getchannel("A").getbbox()
                assert 0<x0<x1<340 and 0<y0<y1<323
                ground=(y1/323*950-850)*dst
                assert abs(ground)<1.0,"bottom edge differs from contact"
                opaque_width=(x1-x0)/340*1000*dst
                assert (44*growth-1)<=opaque_width<=(44*growth+1.25)
                assert opaque_width>previous
                assert 37+18+(y0/323*950-850)*dst>5,"top-row roof clipped"
                previous=opaque_width
                # Source footprints are square in x/z; 2:1 projection plus fixed front point.
                half=22*growth
                corners=((0,18),(-half,18-half/2),(0,18-half),(half,18-half/2))
                contact=max(abs(x)/40+abs(y)/20 for x,y in corners)
                assert contact<=.901,"ground contact crosses the inner 90% diamond"
                detail[n]={"sha256":hashlib.sha256(blob).hexdigest(),"alpha_bbox":[x0,y0,x1,y1],"logical_width":round(opaque_width,3),"ground_contact_mask_max":round(contact,3)}
    n="terrain.png";blob=(assets/n).read_bytes()
    assert apk.read(f"assets/phase3/hyderabad/{n}")==blob
    with Image.open(io.BytesIO(blob)) as im:
        assert im.size==(900,530)
    assert "assets/phase3/hyderabad_old_city.webp" in paths
    detail[n]={"sha256":hashlib.sha256(blob).hexdigest(),"dimensions":[900,530]}
print(json.dumps({"passed":len(detail),"qa_assets":detail},indent=2))
