#!/usr/bin/env python3
"""Original geometry-first Hyderabad neighborhood artwork; no external texture sources."""
from pathlib import Path
import math
import sys

OUT=Path(sys.argv[1])
# Stable catalogue order remains the primary asset identity.
PROFILES=(
    ("gym","flat","#c78f5a","#476f63","#f0cf93","fitness",255),
    ("pharmacy","terrace","#e3c99d","#487568","#a2c58d","dispensary",236),
    ("hotel","tower","#d6ae77","#685b71","#f1d6a0","guest",350),
    ("cinema","marquee","#b47c65","#3b5c79","#edbc70","auditorium",269),
    ("shopping-mall","glass","#dcb991","#4d7d7a","#f5dba6","retail",302),
    ("hospital","wing","#f0dfa9","#597c8e","#83b9b0","clinic",318),
    ("factory","saw","#c68958","#575e66","#dec08d","industrial",246),
    ("it-company","tower","#c3c6a6","#3a727c","#adcfc0","workplace",353),
    ("bank","pediment","#dec39e","#5d7277","#e6bb6d","vault",267),
    ("pharma-lab","wing","#cabfac","#4e6486","#a1c5ca","laboratory",282),
    ("ev-manufacturing","shed","#b6b7a2","#3d776e","#bfcb84","assembly",244),
)
GX,GY=180,171
COLS=9

def shade(hexcol,multiplier):
    s=hexcol.lstrip("#")
    return "#"+"".join(f"{max(0,min(255,round(int(s[i:i+2],16)*multiplier))):02x}" for i in (0,2,4))

def draw(idx,key,roof,wall,trim,accent,detail,height,stage,slot):
    anchor=(500,850)
    grow=(.60,.78,1)[stage]
    axis=380*grow
    h=height*(.70,.86,1)[stage]
    def P(x,y,z): return anchor[0]+axis*(y-x),anchor[1]-axis*.5*(x+y)-z
    def xy(q): return ",".join(f"{n:.2f}" for n in P(*q))
    out=[f'<g transform="translate({GX*(slot%COLS)},{GY*(slot//COLS)}) scale(.18)">']
    def poly(v,c,stroke="none",w=0):
        out.append(f'<polygon points="{" ".join(map(xy,v))}" fill="{c}" stroke="{stroke}" stroke-width="{w}" stroke-linejoin="round"/>')
    def line(v,c,w=1.4):
        out.append(f'<polyline points="{" ".join(map(xy,v))}" fill="none" stroke="{c}" stroke-width="{w}" stroke-linecap="round" stroke-linejoin="round"/>')
    def face(a,b,z,t,c,side=0,offset=0):
        f= (lambda u,v:(u,offset,v)) if side==0 else (lambda u,v:(offset,u,v))
        poly([f(a,z),f(b,z),f(b,t),f(a,t)],c)
    def box(x,y,z,L,W,H,top,c1,c2,edge="#61463a"):
        a=(x,y,z);b=(L,y,z);d=(x,W,z)
        A=(x,y,H);B=(L,y,H);C=(L,W,H);D=(x,W,H)
        poly([a,b,B,A],c1,edge,2);poly([a,d,D,A],c2,edge,2);poly([A,B,C,D],top,edge,2)
    box(0,0,0,1,1,22,shade(wall,1.08),"#b58a62","#93714f")
    box(.015,.015,22,.985,.985,h,shade(wall,1.09),wall,shade(wall,.79),shade(wall,.57))
    # Entrances and architectural fenestration belong to the walls, not the plot.
    for side in (0,1):
        offset=.0145
        face(.045,.955,25,37,shade(trim,.78),side,offset)
        face(.045,.955,h-24,h-12,shade(wall,1.13),side,offset)
        rows=2 if roof in ("tower","glass","wing") else 1
        for row in range(rows):
            z=65+row*(h-98)/max(2,rows)
            top=min(h-39,z+(54 if rows==2 else 83))
            for j in range(3 if side else 4):
                a=.12+j*(.27 if side else .20)
                b=a+(.135 if side else .135)
                face(a-.013,b+.013,z-5,top+7,shade(wall,.55),side,offset)
                face(a,b,z,top,shade(trim,.86 if side else 1.03),side,offset)
                face(a+.021,a+.044,z+6,top-4,shade(accent,.87),side,offset)
                if detail in ("industrial","assembly","vault","laboratory"):
                    for k in range(3):
                        hh=z+9+k*12
                        face(a+.015,b-.015,hh,hh+2.5,shade(trim,1.35),side,offset)
                face(a-.02,b+.02,z-8,z-3,shade(wall,1.19),side,offset)
    face(.38,.61,26,107,shade(trim,.70),0,.013)
    face(.405,.585,32,102,trim,0,.012)
    face(.483,.506,34,100,shade(wall,1.10),0,.011)
    face(.13,.87,h-34,h-17,accent,0,.011)
    x=(0,0,h);l=(1,0,h);r=(0,1,h);back=(1,1,h)
    if roof in ("flat","terrace","wing","tower","glass"):
        for side in (0,1):
            face(.014,.986,h-2,h+20,shade(trim,1.04 if side==0 else .78),side,.013)
            face(.014,.986,h+19,h+23,shade(accent,1.10),side,.012)
        if roof=="terrace" or roof=="wing":
            box(.58,.53,h,.86,.85,h+32,shade(wall,1.11),shade(wall,.94),shade(wall,.76))
            for i in range(4): line([(.62+i*.06,.60,h+33),(.62+i*.06,.80,h+33)],shade(trim,.8),2)
        elif roof=="tower":
            box(.24,.29,h,.74,.83,h+55,shade(trim,1.23),trim,shade(trim,.77))
            for i in range(5): line([(.28+i*.10,.288,h+5),(.28+i*.10,.288,h+47)],shade(accent,.97),3)
        elif roof=="glass":
            poly([(.21,.27,h+2),(.73,.27,h+2),(.73,.79,h+29),(.21,.79,h+29)],trim,shade(trim,.64),2)
            for i in range(4): line([(.24+i*.13,.30,h+4),(.24+i*.13,.76,h+28)],shade(accent,.88),2)
        else:
            for t in (.22,.35,.48,.61,.74): line([(.15,t,h+1),(.87,t,h+1)],shade(wall,.77))
    elif roof=="marquee":
        for j in range(7):
            a=.12+j*.115
            face(a,a+.052,h-43,h-22,shade(accent,1.15),0,.009)
        poly([(0,0,h),(1,0,h),(1,.28,h+34),(0,.28,h+34)],shade(trim,.89),shade(trim,.65),3)
        poly([(0,.28,h+34),(1,.28,h+34),(1,1,h),(0,1,h)],shade(trim,1.25),shade(trim,.62),2)
        line([l,x,r],accent,6)
    elif roof=="pediment":
        m=(.5,0,h+77); n=(.5,1,h+77)
        poly([x,l,m],shade(wall,1.22),shade(wall,.61),2)
        poly([x,m,n,r],shade(trim,1.18),shade(trim,.65),2)
        poly([m,l,back,n],trim,shade(trim,.65),2)
        for a in (.12,.28,.70,.85):
            face(a,a+.043,33,h-33,shade(wall,1.17),0,.009)
        line([x,m,l],shade(accent,1.08),6)
    elif roof=="saw":
        for j in range(3):
            y0=j/3;y1=(j+1)/3
            poly([(0,y0,h),(1,y0,h),(1,y1,h+45),(0,y1,h+45)],trim,shade(trim,.7),2)
            poly([(0,y1,h),(0,y1,h+45),(1,y1,h+45),(1,y1,h)],shade(accent,.88),shade(trim,.6),2)
            line([(0,y1,h+46),(1,y1,h+46)],shade(wall,1.05),2)
    else:
        poly([x,l,(1,1,h+59),(0,1,h+59)],shade(trim,1.21),shade(trim,.57),3)
        poly([r,(0,1,h+59),x],shade(trim,.74))
        for i in range(1,9):
            a=i/9
            line([(a,.01,h+1),(a,.99,h+58)],shade(trim,.67),2)
        for i in range(4):
            for j in range(3):
                xa=.14+i*.17;ya=.42+j*.13
                poly([(xa,ya,h+59*ya+2),(xa+.12,ya,h+59*ya+2),
                    (xa+.12,ya+.095,h+59*(ya+.095)+2),(xa,ya+.095,h+59*(ya+.095)+2)],"#335f77",accent,1.2)
    # Tiny service badges: no baked lettering, medical cross, or licensed logos.
    v= h-25
    if detail=="fitness":
        line([(.43,.004,v),(.57,.004,v)],shade(trim,.52),4)
        for a in (.43,.57): line([(a,.004,v-7),(a,.004,v+7)],shade(trim,.52),6)
    elif detail in ("dispensary","laboratory"):
        poly([(.45,.004,v+7),(.55,.004,v+7),(.54,.004,v-6),(.46,.004,v-6)],shade(trim,.54))
        line([(.49,.003,v-2),(.54,.003,v+11)],shade(wall,1.24),2.6)
    elif detail=="clinic":
        line([(.39,.004,v),(.45,.004,v),(.48,.004,v+8),(.52,.004,v-7),(.55,.004,v),(.61,.004,v)],shade(trim,.63),2.6)
    elif detail in ("guest","auditorium","retail"):
        for a in (.39,.46,.53,.60): line([(a,.004,v-3),(a,.004,v+5)],shade(trim,.62),4)
    else:
        for a in (.40,.48,.56): face(a,a+.046,v-5,v+7,shade(trim,.60),0,.004)
    out.append("</g>")
    return "\n".join(out)

def main():
    svg=[f'<svg xmlns="http://www.w3.org/2000/svg" width="{COLS*GX}" height="{6*GY}" viewBox="0 0 {COLS*GX} {6*GY}">']
    for idx,prof in enumerate(PROFILES,6):
        for stage in range(3):
            svg.append(draw(idx,*prof,stage,idx*3+stage))
    OUT.write_text("\n".join(svg+["</svg>"])+"\n",encoding="utf-8")
if __name__=="__main__": main()
