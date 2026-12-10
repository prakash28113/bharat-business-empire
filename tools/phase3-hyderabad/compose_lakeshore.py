#!/usr/bin/env python3
"""Build and verify a QA-only Hussain Sagar tile; no plot or path moves."""
import argparse
import io
from pathlib import Path
import re
import subprocess
import sys
from PIL import Image, ImageChops

root = Path(__file__).resolve().parents[2]
tools = Path(__file__).resolve().parent
art = root / "app/src/qa/assets/phase3/hyderabad"
box = (232, 406, 394, 512)
logical = tuple(n / 2 for n in box)

def open_rgba(data):
    return Image.open(io.BytesIO(data)).convert("RGBA")

def neutral_terrain():
    text = (tools / "render_terrain.py").read_text()
    # Remove only the old schematic water, island, reflections and statue.
    text, removed = re.subn(
        r"# Stylized bounded lake foreground,[\s\S]*?(?=# Low planted)", "", text
    )
    assert removed == 1
    text, redirected = re.subn(
        r"Path\(sys\.argv\[1\]\)\.write_text\(.*\)",
        lambda _: "print('\\n'.join(out))", text
    )
    assert redirected == 1
    svg = subprocess.run([sys.executable, "-c", text], check=True, capture_output=True)
    png = subprocess.run(
        ["inkscape", "--pipe", "--export-type=png", "--export-filename=-", "--export-width=900"],
        input=svg.stdout, check=True, capture_output=True
    )
    return open_rgba(png.stdout)

def pack():
    original = Image.open(art / "terrain.png").convert("RGBA")
    flat = neutral_terrain()
    assert original.size == flat.size == (900, 530)
    patch = flat.crop(box)
    lake = Image.open(tools / "art/hussain_sagar_source.webp").convert("RGBA")
    assert lake.getchannel("A").getextrema() == (0, 255)
    lake.thumbnail((156, 94), Image.Resampling.LANCZOS)
    assert lake.size == (156, 80)
    x = (patch.width - lake.width) // 2
    y = (patch.height - lake.height) // 2
    patch.alpha_composite(lake, (x,y))
    out = io.BytesIO()
    patch.convert("RGB").save(out, "WEBP", lossless=True, quality=100, method=6)
    return out.getvalue(), original

def check(data, original):
    patch = open_rgba(data)
    assert patch.size == (162, 106)
    assert patch.getchannel("A").getextrema() == (255,255)
    old = original.crop(box)
    w,h = patch.size
    edges = [(0,0,w,2), (0,h-2,w,h), (0,0,2,h), (w-2,0,w,h)]
    for edge in edges:
        assert ImageChops.difference(patch.crop(edge).convert("RGB"), old.crop(edge).convert("RGB")).getbbox() is None, edge
    assert ImageChops.difference(patch.convert("RGB"), old.convert("RGB")).getbbox() is not None
    # Minimum diamond-distance from each plot center to any point on the tile.
    # A norm above 1 proves the rectangular tile entirely avoids the diamond
    # without relying on a sparse set of samples or on any viewport width.
    for plot in range(17):
        cx = 56 + (plot % 4)*98 + (plot//4%2)*19
        cy = 37 + (plot//4)*44
        dis = max(logical[0]-cx, 0, cx-logical[2])/40 + max(logical[1]-cy, 0, cy-logical[3])/20
        assert dis > 1.00001, (plot, dis)
    assert logical[0] >= 116 and logical[1] >= 196
    assert logical[2] <= 438 and logical[3] <= 257
    print("HYDERABAD_LAKESHORE: fixed 162x106 tile, four exact blend edges, 17 disjoint plot diamonds")

def main():
    p = argparse.ArgumentParser()
    p.add_argument("--write", action="store_true", help="regenerate QA tile")
    args = p.parse_args()
    path = art / "terrain_lakeshore.webp"
    if args.write:
        tile, source = pack()
        check(tile, source)
        path.write_bytes(tile)
    else:
        source = Image.open(art / "terrain.png").convert("RGBA")
        check(path.read_bytes(), source)

if __name__ == "__main__":
    main()
