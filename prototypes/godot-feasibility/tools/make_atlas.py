"""Generates a placeholder sprite atlas (PNG + JSON) for the feasibility prototype. No third-party art: flat shapes only.
Iso tile is 128x64. Sprites are anchored by their base point (origin = bottom centre of the footprint diamond's front corner)."""
import json, os
from PIL import Image, ImageDraw
OUT = os.path.join(os.path.dirname(__file__), "..", "assets")
W, H = 1024, 1024
im = Image.new("RGBA", (W, H), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
rects = {}
def diamond(x, y, w, h, fill, outline=None):
    d.polygon([(x + w // 2, y), (x + w, y + h // 2), (x + w // 2, y + h), (x, y + h // 2)], fill=fill, outline=outline)
def tile(name, x, y, col):
    diamond(x, y, 128, 64, col, (0, 0, 0, 60)); rects[name] = dict(x=x, y=y, w=128, h=64, ox=64, oy=64)   # origin = front corner (bottom of diamond)
tile("grass", 0, 0, (74, 130, 70, 255)); tile("road", 128, 0, (70, 72, 80, 255)); tile("plaza", 256, 0, (190, 165, 120, 255))
def box(name, x, y, fw, fh, col):
    """iso block, footprint fw x fh tiles (1 or 2), height fh px. Left face darker, right face mid, top light."""
    tw = 64 * (fw + fh)               # image width of a fw x fh footprint
    th = 32 * (fw + fh) + fh_h[name]
    top = tuple(min(255, c + 40) for c in col) + (255,); left = tuple(int(c * 0.65) for c in col) + (255,); right = tuple(int(c * 0.82) for c in col) + (255,)
    bx = x; by = y + fh_h[name]       # diamond for the top face starts fh_h above the base diamond
    bw = tw; bh = 32 * (fw + fh)
    # base diamond corners
    L = (bx, by + bh // 2); T = (bx + fh * 64, by); R = (bx + tw, by + bh // 2); B = (bx + fw * 64, by + bh)
    # recompute for rectangular footprints: left corner, back corner, right corner, front corner
    L = (bx + 0, by + fw * 32); T = (bx + fw * 64, by + 0); R = (bx + (fw + fh) * 64, by + fh * 32); B = (bx + fh * 64, by + (fw + fh) * 32)
    hh = fh_h[name]
    d.polygon([L, B, (B[0], B[1] - hh), (L[0], L[1] - hh)], fill=left)
    d.polygon([B, R, (R[0], R[1] - hh), (B[0], B[1] - hh)], fill=right)
    d.polygon([(L[0], L[1] - hh), (B[0], B[1] - hh), (R[0], R[1] - hh), (T[0], T[1] - hh)], fill=top, outline=(0, 0, 0, 80))
    rects[name] = dict(x=x, y=y, w=tw, h=th, ox=B[0] - x, oy=B[1] - y, fw=fw, fh=fh)
fh_h = {"chai_l1": 44, "shop": 80, "house": 96, "tower": 200, "mall": 120, "factory": 90}
box("chai_l1", 0, 100, 1, 1, (210, 150, 60)); box("shop", 140, 100, 1, 1, (190, 90, 90)); box("house", 280, 100, 1, 1, (120, 160, 200))
box("tower", 420, 100, 1, 1, (150, 150, 170)); box("mall", 0, 380, 2, 2, (200, 120, 160)); box("factory", 300, 380, 2, 2, (140, 140, 100))
# cars: 4 directions (NE, SE, SW, NW), 36x24
for i, col in enumerate(((220, 60, 60), (60, 120, 220), (240, 200, 60), (240, 240, 240))):
    for k in range(4):
        x, y = 700 + k * 40, 100 + i * 30
        d.rounded_rectangle([x + 2, y + 6, x + 34, y + 20], radius=5, fill=col + (255,)); d.rectangle([x + 10, y + 2, x + 26, y + 10], fill=(30, 30, 40, 255))
        rects[f"car{i}_{k}"] = dict(x=x, y=y, w=36, h=24, ox=18, oy=22)
# pedestrians: 2 frames, 14x28
for i, col in enumerate(((230, 120, 40), (60, 160, 120), (150, 90, 200))):
    for fr in range(2):
        x, y = 700 + fr * 24, 300 + i * 40
        d.ellipse([x + 3, y, x + 11, y + 8], fill=(240, 200, 160, 255)); d.rectangle([x + 3, y + 8, x + 11, y + 20], fill=col + (255,))
        d.rectangle([x + 3 + (2 if fr else -0), y + 20, x + 6 + (2 if fr else -0), y + 27], fill=(40, 40, 60, 255)); d.rectangle([x + 8 - (2 if fr else 0), y + 20, x + 11 - (2 if fr else 0), y + 27], fill=(40, 40, 60, 255))
        rects[f"ped{i}_{fr}"] = dict(x=x, y=y, w=14, h=28, ox=7, oy=27)
im.save(os.path.join(OUT, "atlas.png")); json.dump(rects, open(os.path.join(OUT, "atlas.json"), "w"), indent=1)
print(len(rects), "sprites", os.path.getsize(os.path.join(OUT, "atlas.png")), "bytes")
