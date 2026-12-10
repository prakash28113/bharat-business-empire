#!/usr/bin/env python3
"""Pack one source PNG and compare its footprint to all neighboring trial stages."""
import argparse
import hashlib
import json
from pathlib import Path

import numpy as np
from PIL import Image
from scipy.ndimage import label

SCALE = 44 / 760
FAMILIES = ("chai", "vegetable", "kirana", "restaurant", "clothing", "salon")
STAGES = (1, 5, 10)


def geometry(im, threshold=104):
    alpha = np.asarray(im.getchannel("A"))
    labels, n = label(alpha >= threshold)
    counts = np.bincount(labels.ravel(), minlength=n+1)
    counts[0] = 0
    if n == 0:
        raise ValueError("Missing opaque ground shape.")
    core = labels == counts.argmax()
    y, x = np.where(core)
    box = tuple(map(int, (x.min(), y.min(), x.max()+1, y.max()+1)))
    width = box[2] - box[0]
    edge = [(i, int(np.flatnonzero(core[:, i])[-1]))
            for i in range(box[0], box[2]) if np.any(core[:, i])]
    center = float(np.median([i for i, j in edge if j >= box[3] - max(2, round(width*.007))]))
    lines = []
    for side in (-1, 1):
        points = [(i, j) for i,j in edge if .12*width < side*(i-center) < .40*width]
        (xx, yy) = zip(*points)
        m, b = np.polyfit(xx, yy, 1)
        lines.append((m, b))
    mx = float((lines[1][1]-lines[0][1])/(lines[0][0]-lines[1][0]))
    return box, mx, [round(float(m), 5) for m, _ in lines]


def ground_mask(im, plot):
    # Match PR #26 verify_pack.py's canonical logical board at 3x.
    resized = im.getchannel("A").resize(
        (round(1000*SCALE*3), round(950*SCALE*3)), Image.Resampling.BILINEAR)
    z = np.asarray(resized) >= 104
    x = 56 + plot%4*98 + (plot//4)%2*19
    y = 37 + plot//4*44
    return z, round((x-500*SCALE)*3), round((y+18-850*SCALE)*3)


def intersection(a, b):
    m,x,y = a
    n,u,v = b
    l,t = max(x,u),max(y,v)
    r,d = min(x+m.shape[1],u+n.shape[1]),min(y+m.shape[0],v+n.shape[0])
    if l >= r or t >= d:
        return 0
    return int((m[t-y:d-y,l-x:r-x] & n[t-v:d-v,l-u:r-u]).sum())


def main():
    parser=argparse.ArgumentParser()
    parser.add_argument("source",type=Path)
    parser.add_argument("reference",type=Path)
    parser.add_argument("fit",type=Path)
    parser.add_argument("report",type=Path)
    args=parser.parse_args()
    im=Image.open(args.source)
    assert im.mode == "RGBA" and im.getchannel("A").getextrema() == (0,255), "True cutout alpha expected."
    raw, pivot, raw_slopes = geometry(im)
    assert all(abs(abs(s)-.5) <= .035 for s in raw_slopes), raw_slopes
    crop = (raw[0]-2,raw[1]-2,raw[2]+2,raw[3]+2)
    scale = 156/(raw[2]-raw[0])
    tile = im.crop(crop)
    tile = tile.resize(tuple(round(v*scale) for v in tile.size),Image.Resampling.LANCZOS)
    place = (round(170-(pivot-crop[0])*scale),290-tile.getchannel("A").getbbox()[3])
    canvas = Image.new("RGBA",(340,323))
    canvas.alpha_composite(tile,place)
    _, foot, packed_slopes = geometry(canvas)
    box = canvas.getchannel("A").getbbox()
    assert 0 < box[0] < box[2] < 340 and 0 < box[1] < box[3] == 290 and abs(foot-170)<2, (foot,box)
    assert all(abs(abs(s)-.5)<=.045 for s in packed_slopes), packed_slopes
    width = (box[2]-box[0])/340*1000*SCALE
    assert 44*.6-1 <= width <= 44*.6+1.3, width
    assert 37+18+(box[1]/323*950-850)*SCALE>5, "Roof clipped."
    pairs = 0
    overlaps = []
    atlas = Image.open(args.reference/"district_stages.png").convert("RGBA")
    base = ground_mask(canvas,2)
    for plot in range(17):
        if plot==2:
            continue
        for ordinal,stage in enumerate(STAGES):
            if plot<len(FAMILIES):
                other=Image.open(args.reference/f"{FAMILIES[plot]}_stage_{stage}.png").convert("RGBA")
            else:
                slot=plot*3+ordinal
                x=slot%9*180
                y=slot//9*171
                other=atlas.crop((x,y,x+180,y+171))
            pixels=intersection(base,ground_mask(other,plot))
            if pixels:
                overlaps.append((plot,stage,pixels))
            pairs+=1
    assert pairs==48 and not overlaps,overlaps
    canvas.save(args.fit,format="PNG",optimize=True)
    record=dict(raw_size=im.size,raw_sha256=hashlib.sha256(args.source.read_bytes()).hexdigest(),
                raw_opaque_bbox=raw,raw_ground_slopes=raw_slopes,alpha_range=im.getchannel("A").getextrema(),
                packed_size=canvas.size,packed_sha256=hashlib.sha256(args.fit.read_bytes()).hexdigest(),
                packed_alpha_bbox=box,packed_ground_slopes=packed_slopes,packed_ground_front_px=[round(foot,3),290],
                logical_width=round(width,3),other_plot_stage_pairs=pairs,opaque_pair_intersections=overlaps)
    args.report.write_text(json.dumps(record,indent=2)+"\n")
    print(json.dumps(record))


if __name__ == "__main__":
    main()
