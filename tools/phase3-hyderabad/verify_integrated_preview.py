#!/usr/bin/env python3
"""Check and optionally compose QA board previews; uses exact checked-in sprites."""
import argparse,itertools,re
from pathlib import Path
from PIL import Image,ImageDraw,ImageChops

root=Path(__file__).resolve().parents[2]
assets=root/"app/src/qa/assets/phase3"
java=(root/"app/src/main/java/in/bharatempire/game/HyderabadPreviewArt.java").read_text()
def load(path):
    return Image.open(assets/path).convert("RGBA")
terrain=load("hyderabad/terrain.png")
lake=load("hyderabad/terrain_lakeshore.webp")
oldcity=load("hyderabad_old_city.webp")
chai=load("hyderabad/irani_chai_stage_one.png")
props=re.findall(r'new Prop\("([^"]+)",([^\n)]+)\)',java)
assert len(props)==3
sprites=[load(path) for path,_ in props]
assert terrain.size==(900,530) and lake.size==(162,106) and chai.size==(340,323)
assert chai.getchannel("A").getbbox()==(92,108,249,290)
def paint_board(w):
    q=w/450
    r=lambda x:round(x*q)
    h=r(265)
    board=terrain.resize((w,h),Image.Resampling.LANCZOS)
    def place(im, x,y,rgt,btm):
        dest=(r(x),r(y),r(rgt),r(btm))
        im=im.resize((dest[2]-dest[0],dest[3]-dest[1]),Image.Resampling.LANCZOS)
        board.alpha_composite(im,dest[:2])
        return dest,im
    place(lake,116,203,197,256)
    s=min(322/oldcity.width,61/oldcity.height)
    sceneW,sceneH=oldcity.width*s,oldcity.height*s
    scene_rect,scene_sprite=place(oldcity,277-sceneW/2,257-sceneH,277+sceneW/2,257)
    scene_img=Image.new("RGBA",board.size)
    scene_img.alpha_composite(scene_sprite,scene_rect[:2])
    boxes=[]
    geometry={}
    for (name,num),img in zip(props,sprites,strict=True):
        bw,bh,l,t,rgt,btm,ax,ay,x,y,pw,sx,sy=(float(v.rstrip('f')) for v in num.split(','))
        assert img.size==(bw,bh)
        assert img.getchannel("A").getbbox()==(l,t,rgt,btm)
        scale=pw/(rgt-l)
        box=(x+(l-ax)*scale,y+(t-ay)*scale,x+(rgt-ax)*scale,y+(btm-ay)*scale)
        boxes.append(box)
        geometry[name]=box
        # Whole props and their shadows cannot enter any of the 17 plot diamonds.
        test_boxes=[box,(x-sx,y-sy,x+sx,y+sy)]
        for tst in test_boxes:
            for i in range(17):
                cx=56+(i%4)*98+((i//4)%2)*19; cy=37+(i//4)*44
                d=max(tst[0]-cx,0,cx-tst[2])/40+max(tst[1]-cy,0,cy-tst[3])/20
                assert d>1.00001,(name,i,d)
        assert 116<=box[0]<box[2]<=438 and 196<=box[1]<box[3]<=257
        # Keep props clear of the five existing trees in the lower right.
        for tx,ty in ((394,246),(409,239),(421,248),(435,234),(439,252)):
            tr=(tx-3.6,ty-7.6,tx+4.7,ty+2.7)
            assert (box[2]<=tr[0] or tr[2]<=box[0] or box[3]<=tr[1] or tr[3]<=box[1]),(name,box,tr)
        sh=Image.new("RGBA",board.size)
        ImageDraw.Draw(sh).ellipse((r(x-sx),r(y-sy),r(x+sx),r(y+sy)),fill=(76,68,47,53))
        board.alpha_composite(sh)
        pos,pic=place(img.crop((int(l),int(t),int(rgt),int(btm))),*box)
        prev=scene_img.getchannel("A").crop(pos).point(lambda n:255 if n>=104 else 0)
        now=pic.getchannel("A").point(lambda n:255 if n>=104 else 0)
        assert ImageChops.multiply(prev,now).getbbox() is None,name
    for a,b in itertools.combinations(boxes,2):
        assert a[2]<=b[0] or b[2]<=a[0] or a[3]<=b[1] or b[3]<=a[1]
    d=44/760
    # Active default Stage 1 pad tint is part of the in-game stage view.
    tint=Image.new("RGBA",board.size)
    ImageDraw.Draw(tint).polygon([(r(56),r(17)),(r(96),r(37)),(r(56),r(57)),(r(16),r(37))],fill=(72,101,50,72))
    board.alpha_composite(tint)
    x=56-500*d;y=37+20-2-850*d
    place(chai,x,y,x+1000*d,y+950*d)
    return board,geometry
def main():
    cli=argparse.ArgumentParser()
    cli.add_argument("--output",type=Path,help="Optional output directory for JPEG previews")
    args=cli.parse_args()
    if args.output:
        args.output.mkdir(parents=True,exist_ok=True)
    for width in (320,648,900):
        image, geometry=paint_board(width)
        print(width, image.size, geometry)
        if args.output:
            image.convert("RGB").save(args.output/f"hyd-integrated-{width}.jpg","JPEG",quality=86)

if __name__=="__main__":
    main()
