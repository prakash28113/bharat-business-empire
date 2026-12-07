#!/usr/bin/env python3
"""Original orthographic shape pilot. No edits to the illustrated source candidate."""
import json, sys
from pathlib import Path

OUT=Path(sys.argv[1]); OUT.mkdir(parents=True,exist_ok=True)
kind=sys.argv[2]
assert kind in ("restaurant","clothing","salon")
for level,scale,rise in ((1,.60,284),(5,.78,328),(10,1.,388)):
    height=rise + {"restaurant":-26,"clothing":-42,"salon":-56}[kind]
    items=['<svg xmlns="http://www.w3.org/2000/svg" width="1000" height="950" viewBox="0 0 1000 950">',"""<defs>
    <linearGradient id="cream" x2=".8" y2="1" gradientUnits="objectBoundingBox"><stop stop-color="#fff0ce"/><stop offset=".6" stop-color="#e6be8b"/><stop offset="1" stop-color="#c68c54"/></linearGradient>
    <linearGradient id="dark" x2="1" y2="1"><stop stop-color="#c69660"/><stop offset="1" stop-color="#9b603d"/></linearGradient>
    <linearGradient id="roof" x2=".8" y2="1"><stop stop-color="#e69965"/><stop offset=".50" stop-color="#c86442"/><stop offset="1" stop-color="#a5462b"/></linearGradient>
    <linearGradient id="roofShade" x2=".8" y2="1"><stop stop-color="#b96944"/><stop offset="1" stop-color="#913c2b"/></linearGradient>
    <linearGradient id="wood" x2="1" y2="1"><stop stop-color="#588c83"/><stop offset=".5" stop-color="#2f6c66"/><stop offset="1" stop-color="#174641"/></linearGradient>
    <linearGradient id="metal"><stop stop-color="#8d5528"/><stop offset=".32" stop-color="#df9d3e"/><stop offset=".51" stop-color="#ffde85"/><stop offset=".76" stop-color="#d18b34"/><stop offset="1" stop-color="#8d5528"/></linearGradient>
    </defs>"""]
    palettes={"restaurant":("#cb774c","#8f4736","#ffe0a1"),"clothing":("#9b5873","#644771","#e6bbe0"),"salon":("#628994","#3d6c72","#c9f2e4")}
    main,trim,cloth=palettes[kind]
    items[1]=items[1].replace("#c86442",main).replace("#2f6c66",trim)
    if kind=="salon":
        items[1]=items[1].replace("#fff0ce","#f5ecd1").replace("#e6be8b","#b7c1a5").replace("#c69660","#9bad9b")
    axis=380*scale
    def p(u,v,z): return (500+axis*(v-u),850-axis*.5*(u+v)-z)
    def fmt(points): return " ".join(f"{x:.2f},{y:.2f}" for x,y in points)
    def poly(a,color,stroke="none",sw=0):
        items.append(f'<polygon points="{fmt([p(*q) for q in a])}" fill="{color}" stroke="{stroke}" stroke-width="{sw}" stroke-linejoin="round"/>')
    def line(a,color,w=1,opacity=1):
        items.append(f'<polyline points="{fmt([p(*q) for q in a])}" fill="none" stroke="{color}" stroke-width="{w}" stroke-opacity="{opacity}" stroke-linecap="round" stroke-linejoin="round"/>')
    def face(u, v, z, width, height, color, side="front"):
        f=(lambda q,r:(u+q,v,z+r)) if side=="front" else (lambda q,r:(u,v+q,z+r))
        poly([f(0,0),f(width,0),f(width,height),f(0,height)],color)
    def arch(u,v,z,width,h,side,fill):
        fn=(lambda a,b:p(u+a,v,z+b)) if side=="front" else (lambda a,b:p(u,v+a,z+b))
        a,b,c,d,e,f=[fn(*x) for x in [(0,0),(width,0),(width,h*.74),(width,h*.95),(width/2,h*1.13),(0,h*.74)]]
        coords=lambda pt:f"{pt[0]:.2f},{pt[1]:.2f}"
        items.append(f'<path d="M {coords(a)} L {coords(b)} L {coords(c)} Q {coords(d)} {coords(e)} Q {coords(fn(0,h*.95))} {coords(f)} Z" fill="{fill}"/>')
    poly([(0,0,0),(1,0,0),(1,0,height),(0,0,height)],"url(#cream)","#824b33",3)
    poly([(0,0,0),(0,1,0),(0,1,height),(0,0,height)],"url(#dark)","#714631",3)
    for side in ("front","side"):
        face(0,0,3,1,18,"#9f704f",side)
        face(0,0,22,1,7,"#cd9a65",side)
        face(0,0,height-27,1,9,"#9d6343",side)
        for v in (.04,.92):
            face(v if side=="front" else 0,0 if side=="front" else v,25,.045,height-50,"url(#wood)",side)
    width=.79 if level<10 or kind=="restaurant" else .335
    openings=[.105] if level<10 or kind=="restaurant" else [.105,.53]
    for u in openings:
        z=86
        arch(u,0,z,width,height*.54,"front","#ad6e43")
        arch(u+.025,0,z+5,width-.05,height*.51,"front","#432b22")
        face(u+.045,0,z+7,width-.09,25,"#73503a")
        if kind=="restaurant":
            for i in range(4):
                sx,sy=p(u+width*(.22+.16*i),0,z+40+9*(i%2))
                items.append(f'<ellipse cx="{sx:.2f}" cy="{sy:.2f}" rx="{15*scale:.2f}" ry="{8*scale:.2f}" fill="#f6d892" stroke="#964d3b" stroke-width="2"/>')
                items.append(f'<ellipse cx="{sx:.2f}" cy="{sy:.2f}" rx="{8*scale:.2f}" ry="{3*scale:.2f}" fill="#ce8652"/>')
            face(u+.02,0,z-45,width-.04,46,"#7c4e37")
            face(u+.05,0,z-41,width-.1,6,"#d3a16e")
            for t in (.15,.32,.51,.68,.85):
                x=u+width*t
                poly([(x-.012,0,z-18),(x,0,z-5),(x+.012,0,z-18)],"#e1ba73")
        elif kind=="clothing":
            for j in range(5):
                x=u+.035+j*(width-.062)/5
                w=(width-.072)/6.6
                color=("#dca463","#b97291","#719c9b","#e0be84","#8c6faf")[j]
                poly([(x,0,z+118),(x+w,0,z+118),(x+w,0,z+25),(x,0,z+40)],color)
                line([(x+w*.16,0,z+114),(x+w*.16,0,z+45)],"#f5d9b8",1.3,.67)
            face(u+.03,0,z+4,width-.06,9,"#ad795e")
        else:
            arch(u+.022,0,z+3,width-.044,height*.48,"front","#719d9b")
            face(u+.06,0,z+10,width-.12,8,"#4d777b")
            for j in range(2):
                x=u+width*(.21+j*.22)
                line([(x,0,z+22),(x+width*.30,0,z+98)],"#d8efe3",3,.55)
            face(u+.065,0,z+4,.043,100,"#f2e2bd")
            for j in range(4):
                line([(u+.066,0,z+24+j*18),(u+.107,0,z+29+j*18)],"#ac6d67",4)
        face(u,0,z-6,width,14,"#985939")
        face(u,0,z+5,width,5,"#e4a36c")
        if level>=5 or kind=="clothing":
            n=7
            for i in range(n):
                x=u+width*i/n
                poly([(x,0,z+height*.52),(x+width/n,0,z+height*.52),
                      (x+width/n,0,z+height*.44),(x,0,z+height*.44)],
                     trim if i%2==0 else cloth)
    arch(0,.3,79,.45,height*.52,"side","#e9c798")
    arch(0,.325,87,.397,height*.48,"side","url(#wood)")
    for i in range(6):
        h=100+15*i
        line([(0,.34,h),(0,.70,h)],"#1e4c47",2,.85)
    if level>=5:
        start=height-60
        face(0,0,start,1,21,"#f3d39f")
        for u in (.12,.24,.36,.48,.60,.72,.84):
            poly([(u-.045,0,start+10),(u,0,start+19),(u+.045,0,start+10),(u,0,start+1)],"#387a70")
            poly([(u-.015,0,start+10),(u,0,start+14),(u+.015,0,start+10),(u,0,start+6)],"#e5ab6d")
    peak=height+({"restaurant":92,"clothing":67,"salon":52}[kind] if level==10 else 66)
    m=(.5,.5,peak)
    f=(0,0,height); l=(1,0,height); r=(0,1,height); b=(1,1,height)
    def lerp(a,b,t): return tuple(x+(y-x)*t for x,y in zip(a,b))
    if kind=="clothing":
        # A shallow single-slope market roof, not a recolored chai hip roof.
        r=(0,1,height+42);b=(1,1,height+42)
        poly([f,r,(0,1,height)],"#63734e","#4e5139",2)
        poly([f,l,b,r],"#9d7591","#66465c",4)
        for j in range(1,13):
            t=j/13
            line([lerp(f,l,t),lerp(r,b,t)],"#634961",2,.78)
            line([lerp(f,l,min(.99,t+.017)),lerp(r,b,min(.99,t+.017))],"#d5a9bb",1,.7)
        line([l,f,r],"#735466",6)
        face(.09,0,height-48,.82,15,"#b4b679")
        for j in range(7):
            x=.13+j*.113
            face(x,0,height-119,.052,38,"#f7e3a7")
    elif kind=="salon":
        # Flat limestone terrace, dark painted cornice and a small raised rear stock room.
        poly([f,l,b,r],"#d7ac78","#844b38",4)
        poly([(0,0,height),(1,0,height),(1,0,height+19),(0,0,height+19)],"#ae694d","#744736",3)
        poly([(0,0,height),(0,1,height),(0,1,height+19),(0,0,height+19)],"#8d533d","#6f4737",3)
        line([(1,0,height+20),(0,0,height+20),(0,1,height+20)],"#f4cd90",8)
        for j in range(1,6):
            t=j/6
            line([(t,.05,height+.5),(t,.94,height+.5)],"#996f50",1,.65)
            line([(.05,t,height+.5),(.94,t,height+.5)],"#996f50",1,.65)
        if level>=5:
            u,v=.56,.54;z=height+2;h=38 if level==5 else 56
            poly([(u,v,z),(u+.28,v,z),(u+.28,v,z+h),(u,v,z+h)],"#f0ce9a","#9b6851",2)
            poly([(u,v,z),(u,v+.31,z),(u,v+.31,z+h),(u,v,z+h)],"#aa7656","#885b46",2)
            poly([(u,v,z+h),(u+.28,v,z+h),(u+.28,v+.31,z+h),(u,v+.31,z+h)],"#e2b77f","#93604d",2)
        face(.16,0,height-80,.68,30,"#456c7b")
        for j in range(3):
            v=.31+j*.125
            face(v,0,height-72,.06,12,"#f2d292")
    else:
        poly([f,l,m],"url(#roof)","#8b412b",4)
        poly([f,r,m],"url(#roofShade)","#743a2a",4)
        poly([l,b,m],"url(#roof)","#8b412b",3)
        poly([r,b,m],"url(#roofShade)","#743a2a",3)
        for end in (l,r,b):
            for j in range(1,9):
                t=j/9
                line([lerp(f,m,t),lerp(end,m,t)],"#7c3829",2,.55) if end!=b else None
        for fa,fb in ((f,l),(f,r),(l,b),(r,b)):
            for i in range(1,13):
                t=i/13
                line([lerp(fa,fb,t),lerp(lerp(fa,fb,t),m,.85)],"#f1a377",2,.28)
        for corner in (f,l,r,b):
            line([corner,m],"#91432d",8)
            line([corner,m],"#dc8155",4)
        for a,b in zip((f,r,l),(r,b,f)):
            line([a,b],"#ae5535",5)
    items.append("</svg>")
    (OUT/f"{kind}_stage_{level}.svg").write_text("\n".join(items)+"\n")
    meta={"level":level,"canvas":[1000,950],"front_contact":[500,850],
          "ground":[p(0,0,0),p(1,0,0),p(1,1,0),p(0,1,0)],"ground_width_px":axis*2,
          "status":"original exact-geometry illustration pilot; visual/Android acceptance open"}
    (OUT/f"{kind}_stage_{level}.json").write_text(json.dumps(meta,indent=2)+"\n")
