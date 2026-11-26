"""Isometric SVG toolkit for the Gully Tycoon Hyderabad visual direction.
Projection: 2:1 dimetric. Light from upper-left; shadows fall to lower-right.
Ground units are tiles; screen = ((x-y)*32, (x+y)*16 - z*34)."""
import math

HW, HH, HZ = 32.0, 16.0, 40.0

def P(x, y, z=0.0, o=(0, 0)):
    return ((x - y) * HW + o[0], (x + y) * HH - z * HZ + o[1])

def pts(ps):
    return " ".join(f"{a:.1f},{b:.1f}" for a, b in ps)

def poly(ps, fill, op=None, stroke=None, sw=1):
    s = f'<polygon points="{pts(ps)}" fill="{fill}"'
    if op is not None: s += f' fill-opacity="{op}"'
    if stroke: s += f' stroke="{stroke}" stroke-width="{sw}" stroke-linejoin="round"'
    return s + "/>"

class Scene:
    def __init__(self, w, h, ox, oy):
        self.w, self.h, self.o = w, h, (ox, oy)
        self.items = []
        self.defs = []
        self.t = (0.0, 0.0)
        self.clip = None
    def P(self, x, y, z=0): return P(x + self.t[0], y + self.t[1], z, self.o)
    def add(self, s): self.items.append(s)
    def svg(self, bg=None):
        d = "".join(self.defs)
        b = f'<rect width="{self.w}" height="{self.h}" fill="{bg}"/>' if bg else ""
        return (f'<svg xmlns="http://www.w3.org/2000/svg" width="{self.w}" height="{self.h}" '
                f'viewBox="0 0 {self.w} {self.h}"><defs>{d}</defs>{b}{"".join(self.items)}</svg>')

    # ---- primitives -------------------------------------------------
    def diamond(self, x, y, w, d, z, fill, op=None, stroke=None, sw=1):
        self.add(poly([self.P(x, y, z), self.P(x + w, y, z), self.P(x + w, y + d, z), self.P(x, y + d, z)], fill, op, stroke, sw))

    def shadow(self, x, y, w, d, h, k=0.9, op=0.20):
        """Cast shadow to +x (screen lower-right)."""
        s = h * k
        z0 = 0.16
        a = poly([self.P(x, y, z0), self.P(x + w + s, y, z0), self.P(x + w + s, y + d, z0), self.P(x, y + d, z0)], "#3A2A20", op)
        self.add(f'<g clip-path="url(#{self.clip})">{a}</g>' if self.clip else a)

    def box(self, x, y, z, w, d, h, top, left, right, edge=None, sw=0.8):
        P_ = self.P
        self.add(poly([P_(x, y + d, z), P_(x + w, y + d, z), P_(x + w, y + d, z + h), P_(x, y + d, z + h)], left, stroke=edge, sw=sw))
        self.add(poly([P_(x + w, y, z), P_(x + w, y + d, z), P_(x + w, y + d, z + h), P_(x + w, y, z + h)], right, stroke=edge, sw=sw))
        self.add(poly([P_(x, y, z + h), P_(x + w, y, z + h), P_(x + w, y + d, z + h), P_(x, y + d, z + h)], top, stroke=edge, sw=sw))

    # face-local drawing: u along face, v up. Left face = plane y+d (u along +x). Right face = plane x+w (u along +y).
    def face_left(self, x, y, d, z, inner):
        o = self.P(x, y + d, z)
        self.add(f'<g transform="matrix({HW},{HH},0,{-HZ},{o[0]:.1f},{o[1]:.1f})">{inner}</g>')
    def face_right(self, x, y, w, z, inner):
        o = self.P(x + w, y, z)
        self.add(f'<g transform="matrix({-HW},{HH},0,{-HZ},{o[0]:.1f},{o[1]:.1f})">{inner}</g>')

    def gable_roof(self, x, y, z, w, d, rh, front, gable, ridge=None, over=0.12):
        """Ridge runs along x. Front slope faces +y (left screen face)."""
        P_ = self.P
        x0, x1, y0, y1 = x - over, x + w + over, y - over, y + d + over
        ym = y + d / 2
        # right gable triangle
        self.add(poly([P_(x1, y0, z), P_(x1, y1, z), P_(x1, ym, z + rh)], gable))
        # front slope
        self.add(poly([P_(x0, y1, z), P_(x1, y1, z), P_(x1, ym, z + rh), P_(x0, ym, z + rh)], front))
        # tile rows on slope
        rows = 5
        for i in range(1, rows):
            t = i / rows
            a = P_(x0, y1 + (ym - y1) * t, z + rh * t)
            b = P_(x1, y1 + (ym - y1) * t, z + rh * t)
            self.add(f'<line x1="{a[0]:.1f}" y1="{a[1]:.1f}" x2="{b[0]:.1f}" y2="{b[1]:.1f}" stroke="#000" stroke-opacity=".13" stroke-width="1.2"/>')
        if ridge:
            a, b = P_(x0, ym, z + rh), P_(x1, ym, z + rh)
            self.add(f'<line x1="{a[0]:.1f}" y1="{a[1]:.1f}" x2="{b[0]:.1f}" y2="{b[1]:.1f}" stroke="{ridge}" stroke-width="3" stroke-linecap="round"/>')

    def dome(self, cx, cy, z, r, c1, c2, c3, finial="#F2C14E"):
        """Dome centred on ground (cx,cy) at height z; r in tiles."""
        sx, sy = self.P(cx, cy, z)
        R = r * HW
        gid = f"dm{len(self.defs)}"
        self.defs.append(f'<radialGradient id="{gid}" cx="35%" cy="28%" r="80%"><stop offset="0" stop-color="{c1}"/><stop offset=".55" stop-color="{c2}"/><stop offset="1" stop-color="{c3}"/></radialGradient>')
        self.add(f'<ellipse cx="{sx:.1f}" cy="{sy:.1f}" rx="{R:.1f}" ry="{R*.5:.1f}" fill="{c3}"/>')
        self.add(f'<path d="M{sx-R:.1f},{sy:.1f} C{sx-R:.1f},{sy-R*1.25:.1f} {sx+R:.1f},{sy-R*1.25:.1f} {sx+R:.1f},{sy:.1f} A{R:.1f},{R*.5:.1f} 0 0 1 {sx-R:.1f},{sy:.1f}Z" fill="url(#{gid})"/>')
        top = sy - R * 0.95
        self.add(f'<rect x="{sx-1.5:.1f}" y="{top-9:.1f}" width="3" height="10" fill="{finial}"/><circle cx="{sx:.1f}" cy="{top-11:.1f}" r="3" fill="{finial}"/>')

    def spire(self, x, y, z, w, h, body_l, body_r, cap):
        self.box(x, y, z, w, w, h, body_l, body_l, body_r)
        sx, sy = self.P(x + w / 2, y + w / 2, z + h)
        self.add(poly([(sx - w * HW, sy), (sx + w * HW, sy), (sx, sy - 22)], cap))

# ---- shared palette --------------------------------------------------
C = dict(
    cream_t="#FFF3DA", cream_l="#F2DDB5", cream_r="#D9B98A",
    peach_l="#F0C9A4", peach_r="#D3A47D",
    teal_t="#3FB5AC", teal_l="#1F8A84", teal_r="#146964", teal_d="#0E4C49",
    terra="#D2603F", terra_dk="#A84630", terra_ln="#E27B58",
    wood_t="#B98055", wood_l="#8E5C3B", wood_r="#6E452B",
    saffron="#F2A33A", saffron_l="#FFC768", saffron_d="#D78416",
    indigo="#1D2750", indigo_l="#34428A",
    stone_t="#D9C7A3", stone_l="#B6A07A", stone_r="#9A8663",
    road="#5E6068", road_l="#74767E",
    white="#FFFDF7", ink="#2B1D14", glass="#FFE9A8", glow="#FFD36B",
)
