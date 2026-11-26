from iso import *
import math, random

W, H, OX, OY = 440, 400, 220, 160

def new():
    return Scene(W, H, OX, OY)

def slab(sc, n=4, glow=None):
    # soft ground shadow + stone plot with paving pattern and teal trim
    sc.add(poly([sc.P(-0.2, -0.2, 0), sc.P(n + 0.4, -0.2, 0), sc.P(n + 0.4, n + 0.4, 0), sc.P(-0.2, n + 0.4, 0)], "#000", 0.0))
    cid = f"clip{len(sc.defs)}"
    sc.defs.append(f'<clipPath id="{cid}"><polygon points="{pts([sc.P(0,0,.16), sc.P(n,0,.16), sc.P(n,n,.16), sc.P(0,n,.16)])}"/></clipPath>')
    sc.clip = cid
    sc.box(0, 0, 0, n, n, 0.16, C["stone_t"], C["stone_l"], C["stone_r"])
    sc.diamond(0.18, 0.18, n - 0.36, n - 0.36, 0.16, "#E6D6B4")
    # paving joints
    for i in range(1, n * 2):
        t = 0.18 + (n - 0.36) * i / (n * 2)
        a, b = sc.P(0.18, t, 0.16), sc.P(n - 0.18, t, 0.16)
        sc.add(f'<line x1="{a[0]:.1f}" y1="{a[1]:.1f}" x2="{b[0]:.1f}" y2="{b[1]:.1f}" stroke="#BFA97F" stroke-opacity=".45" stroke-width="1"/>')
        a, b = sc.P(t, 0.18, 0.16), sc.P(t, n - 0.18, 0.16)
        sc.add(f'<line x1="{a[0]:.1f}" y1="{a[1]:.1f}" x2="{b[0]:.1f}" y2="{b[1]:.1f}" stroke="#BFA97F" stroke-opacity=".45" stroke-width="1"/>')
    # teal trim ring
    sc.add(poly([sc.P(0.18, 0.18, 0.165), sc.P(n - 0.18, 0.18, 0.165), sc.P(n - 0.18, n - 0.18, 0.165), sc.P(0.18, n - 0.18, 0.165)], "none", stroke=C["teal_l"], sw=2.2))

def pole(sc, x, y, z, h, col="#6E452B", s=0.07):
    sc.box(x, y, z, s, s, h, col, col, "#4F301D")

def cup(sc, cx, cy, s=1.0, col="#FFFDF7"):
    sc.add(f'<g transform="translate({cx:.1f},{cy:.1f}) scale({s})"><path d="M-9,-6 L9,-6 L7,7 Q0,11 -7,7Z" fill="{col}"/><path d="M9,-3 Q15,-3 14,2 Q13,6 8,5" fill="none" stroke="{col}" stroke-width="2.2"/><path d="M-3,-10 Q-6,-14 -2,-17 M3,-10 Q0,-14 4,-17" fill="none" stroke="{col}" stroke-width="1.8" stroke-linecap="round" opacity=".8"/></g>')

def kettle(sc, x, y, z):
    cx, cy = sc.P(x, y, z)
    gid = f"k{len(sc.defs)}"
    sc.defs.append(f'<linearGradient id="{gid}" x1="0" x2="1"><stop offset="0" stop-color="#F4F0E8"/><stop offset=".6" stop-color="#C9C4BA"/><stop offset="1" stop-color="#8E897F"/></linearGradient>')
    sc.add(f'<ellipse cx="{cx+1:.1f}" cy="{cy+1:.1f}" rx="13" ry="5" fill="#000" opacity=".22"/>'
           f'<path d="M{cx-11:.1f},{cy:.1f} Q{cx-12:.1f},{cy-15:.1f} {cx:.1f},{cy-17:.1f} Q{cx+12:.1f},{cy-15:.1f} {cx+11:.1f},{cy:.1f} Q{cx:.1f},{cy+5:.1f} {cx-11:.1f},{cy:.1f}Z" fill="url(#{gid})"/>'
           f'<path d="M{cx+10:.1f},{cy-6:.1f} L{cx+19:.1f},{cy-13:.1f} L{cx+20:.1f},{cy-11:.1f} L{cx+11:.1f},{cy-2:.1f}Z" fill="#B7B2A8"/>'
           f'<path d="M{cx-9:.1f},{cy-14:.1f} Q{cx-2:.1f},{cy-27:.1f} {cx+8:.1f},{cy-16:.1f}" fill="none" stroke="#2B1D14" stroke-width="2.2"/>'
           f'<ellipse cx="{cx:.1f}" cy="{cy-17:.1f}" rx="5" ry="2" fill="#6F6A60"/>')
    # steam
    sc.add(f'<path d="M{cx+22:.1f},{cy-15:.1f} q-5,-8 1,-14 q6,-6 0,-13" fill="none" stroke="#fff" stroke-opacity=".75" stroke-width="3" stroke-linecap="round"/>')

def glasses(sc, x, y, z, n=3):
    for i in range(n):
        cx, cy = sc.P(x + i * 0.18, y - i * 0.0, z)
        sc.add(f'<rect x="{cx-4:.1f}" y="{cy-11:.1f}" width="8" height="11" rx="1.5" fill="#FFF7E6" opacity=".95"/><rect x="{cx-4:.1f}" y="{cy-7:.1f}" width="8" height="7" rx="1.5" fill="#C77A2C"/>')

def stool(sc, x, y, z=0.16):
    pole(sc, x + 0.03, y + 0.03, z, 0.28)
    pole(sc, x + 0.34, y + 0.03, z, 0.28)
    pole(sc, x + 0.03, y + 0.34, z, 0.28)
    pole(sc, x + 0.34, y + 0.34, z, 0.28)
    sc.box(x, y, z + 0.26, 0.44, 0.44, 0.07, "#E3A25F", "#B97C3F", "#9A6330")

def plant(sc, x, y, z=0.16, s=1.0):
    cx, cy = sc.P(x, y, z)
    sc.add(f'<g transform="translate({cx:.1f},{cy:.1f}) scale({s})"><path d="M-8,-12 L8,-12 L6,0 L-6,0Z" fill="#C4623F"/><rect x="-9" y="-14" width="18" height="4" rx="1" fill="#D9754F"/>'
           '<path d="M0,-14 Q-14,-26 -10,-40 Q-2,-30 0,-14Z M0,-14 Q14,-28 12,-42 Q2,-30 0,-14Z M0,-14 Q-2,-32 0,-46 Q4,-30 0,-14Z" fill="#3E9B58"/></g>')

def bunting(sc, a, b, cols, sag=10, n=9):
    path = [a]
    for i in range(1, n):
        t = i / n
        x = a[0] + (b[0] - a[0]) * t
        y = a[1] + (b[1] - a[1]) * t + sag * math.sin(math.pi * t)
        path.append((x, y))
    path.append(b)
    sc.add(f'<polyline points="{pts(path)}" fill="none" stroke="#3a2a20" stroke-width="1.2"/>')
    for i in range(1, n):
        px, py = path[i]
        sc.add(f'<polygon points="{px-5:.1f},{py:.1f} {px+5:.1f},{py:.1f} {px:.1f},{py+10:.1f}" fill="{cols[i % len(cols)]}"/>')

def jaali_left(u0, u1, v0, v1, col="#146964", bg="#FFE9A8", n=5):
    """flat grill block in face-local coordinates"""
    s = f'<rect x="{u0}" y="{v0}" width="{u1-u0}" height="{v1-v0}" fill="{bg}"/>'
    for i in range(1, n):
        u = u0 + (u1 - u0) * i / n
        s += f'<rect x="{u-0.012:.3f}" y="{v0}" width="0.024" height="{v1-v0}" fill="{col}"/>'
    for j in range(1, n):
        v = v0 + (v1 - v0) * j / n
        s += f'<rect x="{u0}" y="{v-0.012:.3f}" width="{u1-u0}" height="0.024" fill="{col}"/>'
    return s

def arch(u0, u1, v0, vtop, fill):
    r = (u1 - u0) / 2
    return f'<path d="M{u0},{v0} L{u0},{vtop-r} A{r},{r} 0 0 0 {u1},{vtop-r} L{u1},{v0}Z" fill="{fill}"/>'

# ---------------- L1: cart ----------------
def chai_l1(sc):
    slab(sc)
    sc.shadow(1.0, 1.1, 1.7, 1.1, 1.4, 0.8)
    for (px, py, ph) in [(1.0, 1.1, 1.75), (2.62, 1.1, 1.75)]:
        pole(sc, px, py, 0.16, ph - 0.16)
    sc.box(1.1, 1.2, 0.16, 1.5, 0.9, 0.6, C["wood_t"], C["wood_l"], C["wood_r"])
    # front panel details
    pan = '<rect x=".05" y=".06" width="1.4" height=".48" rx=".03" fill="#9C6742"/>' + "".join(f'<rect x="{.05+i*.28:.2f}" y=".06" width=".012" height=".48" fill="#6E452B" opacity=".6"/>' for i in range(1, 5))
    pan += '<rect x=".35" y=".14" width=".8" height=".3" rx=".04" fill="#1F8A84"/><rect x=".37" y=".16" width=".76" height=".26" rx=".03" fill="none" stroke="#F2A33A" stroke-width=".02"/>'
    sc.face_left(1.1, 1.2, 0.9, 0.16, f'<g transform="translate(0,0)">{pan}</g>')
    cx, cy = sc.P(1.1 + 0.75, 1.2 + 0.9, 0.16 + 0.3)
    cup(sc, cx, cy, 0.8)
    sc.box(1.0, 1.1, 0.76, 1.7, 1.1, 0.07, "#D7A070", "#B98055", "#8E5C3B")
    # wheels
    for wx in (1.25, 2.3):
        a = sc.P(wx, 2.12, 0.18)
        sc.add(f'<ellipse cx="{a[0]:.1f}" cy="{a[1]+3:.1f}" rx="9" ry="11" fill="#2B1D14"/><ellipse cx="{a[0]:.1f}" cy="{a[1]+3:.1f}" rx="4.5" ry="5.5" fill="#8C8173"/>')
    kettle(sc, 1.5, 1.55, 0.83)
    glasses(sc, 1.95, 1.5, 0.83)
    # awning stripes (saffron / cream), front edge lower
    n = 8; x0, x1 = 0.85, 2.95
    yb, zb, yf, zf = 0.95, 1.8, 2.5, 1.38
    for i in range(n):
        xa = x0 + (x1 - x0) * i / n; xb = x0 + (x1 - x0) * (i + 1) / n
        col = C["saffron"] if i % 2 == 0 else "#FFF3DA"
        sc.add(poly([sc.P(xa, yb, zb), sc.P(xb, yb, zb), sc.P(xb, yf, zf), sc.P(xa, yf, zf)], col))
        sc.add(poly([sc.P(xa, yf, zf), sc.P(xb, yf, zf), sc.P(xb, yf + 0.0, zf - 0.16), sc.P((xa + xb) / 2, yf, zf - 0.24), sc.P(xa, yf, zf - 0.16)], col))
    sc.add(f'<polyline points="{pts([sc.P(x0, yf, zf), sc.P(x1, yf, zf)])}" stroke="#00000022" stroke-width="1" fill="none"/>')
    for (px, py, ph) in [(0.95, 2.4, 1.38), (2.85, 2.4, 1.38)]:
        pole(sc, px, py, 0.16, ph - 0.16)
    stool(sc, 3.0, 1.9); stool(sc, 3.05, 2.65)
    plant(sc, 0.5, 2.7, 0.16, 1.0)
    # crate stack
    sc.box(0.4, 1.2, 0.16, 0.5, 0.5, 0.35, "#D9A15F", "#B27C3D", "#8D5E2A")
    sc.box(0.45, 1.25, 0.51, 0.4, 0.4, 0.3, "#E0AA68", "#BA8444", "#946330")

# ---------------- L5: shop ----------------
def chai_l5(sc):
    slab(sc)
    x, y, w, d, h = 0.55, 0.5, 2.8, 2.0, 1.35
    sc.shadow(x, y, w, d, 2.0, 0.85)
    sc.box(x, y, 0.16, w, d, h, C["cream_t"], C["cream_l"], C["cream_r"])
    # chimney
    sc.box(2.6, 0.7, 1.5, 0.28, 0.28, 0.7, "#B5654A", "#9A5139", "#7C3F2B")
    sc.gable_roof(x, y, 0.16 + h, w, d, 0.8, C["terra"], C["terra_dk"], ridge="#8F3B28")
    # left (front) face
    f = ''
    # base band
    f += f'<rect x="0" y="0" width="{w}" height=".14" fill="#1F8A84"/>'
    # arched door center-left
    f += arch(.28, .88, 0.0, .95, "#6E452B") + arch(.35, .81, 0.0, .88, "#F6C46B")
    f += '<rect x=".575" y="0" width=".012" height=".5" fill="#6E452B"/>'
    # serving hatch window with counter
    f += '<rect x="1.1" y=".36" width=".9" height=".46" rx=".02" fill="#4B2F1D"/><rect x="1.13" y=".4" width=".84" height=".4" fill="#FFD36B"/>'
    f += '<rect x="1.04" y=".3" width="1.02" height=".07" fill="#8E5C3B"/>'
    # jaali windows
    f += arch(2.2, 2.65, .3, 1.0, "#146964") + jaali_left(2.23, 2.62, .32, .78, n=4)
    # sign board
    f += '<rect x=".28" y="1.02" width="2.24" height=".26" rx=".03" fill="#146964"/><rect x=".3" y="1.04" width="2.2" height=".22" rx=".03" fill="none" stroke="#F2A33A" stroke-width=".025"/>'
    sc.face_left(x, y, d, 0.16, f)
    cx, cy = sc.P(x + 1.4, y + d, 0.16 + 1.15)
    cup(sc, cx, cy, 0.75)
    # awning over hatch
    sc.add(poly([sc.P(x + 1.0, y + d, 0.16 + 0.95), sc.P(x + 2.1, y + d, 0.16 + 0.95), sc.P(x + 2.1, y + d + 0.45, 0.16 + 0.72), sc.P(x + 1.0, y + d + 0.45, 0.16 + 0.72)], "#F2A33A"))
    for i in range(1, 6):
        xa = x + 1.0 + 1.1 * i / 6
        sc.add(poly([sc.P(xa - 0.09, y + d, 0.16 + 0.95), sc.P(xa, y + d, 0.16 + 0.95), sc.P(xa, y + d + 0.45, 0.16 + 0.72), sc.P(xa - 0.09, y + d + 0.45, 0.16 + 0.72)], "#FFF3DA"))
    # right face windows
    g = arch(.25, .75, .3, 1.0, "#146964") + jaali_left(.28, .72, .32, .78, n=4) + arch(1.2, 1.7, .3, 1.0, "#146964") + jaali_left(1.23, 1.67, .32, .78, n=4)
    sc.face_right(x, y, w, 0.16, g)
    stool(sc, 0.9, 3.25); stool(sc, 1.55, 3.3); stool(sc, 3.2, 3.2)
    plant(sc, 0.3, 2.75, 0.16, 1.1)

# ---------------- L10: Irani cafe ----------------
def chai_l10(sc):
    slab(sc)
    x, y, w, d = 0.35, 0.3, 3.3, 2.4
    sc.shadow(x, y, w, d, 3.0, 0.9)
    sc.box(x, y, 0.16, w, d, 1.0, C["cream_t"], C["cream_l"], C["cream_r"])
    # ground floor left face
    f = f'<rect x="0" y="0" width="{w}" height=".12" fill="#146964"/>'
    for i, u in enumerate((0.25, 1.15, 2.05)):
        f += arch(u, u + .85, .0, 0.95, "#8E5C3B") + arch(u + .07, u + .78, .0, .89, C["glow"])
        f += f'<rect x="{u+.425-.008:.3f}" y="0" width=".016" height=".5" fill="#8E5C3B"/>'
        f += f'<rect x="{u+.07}" y=".45" width=".71" height=".02" fill="#8E5C3B"/>'
    f += '<rect x="3.0" y=".2" width=".22" height=".6" fill="#F2A33A" opacity=".0"/>'
    sc.face_left(x, y, d, 0.16, f)
    g = arch(.3, .85, .2, 0.95, "#146964") + jaali_left(.33, .82, .22, .8, n=4) + arch(1.2, 1.75, .2, .95, "#146964") + jaali_left(1.23, 1.72, .22, .8, n=4)
    sc.face_right(x, y, w, 0.16, g)
    # chhajja (overhang)
    sc.box(x - 0.15, y - 0.15, 1.16, w + 0.3, d + 0.3, 0.09, C["teal_t"], C["teal_l"], C["teal_r"])
    # upper floor
    ux, uy, uw, ud, uh = 0.6, 0.55, 2.8, 1.9, 0.95
    sc.box(ux, uy, 1.25, uw, ud, uh, C["cream_t"], "#F7E3BC", "#DDBE91")
    f = f'<rect x="0" y="0" width="{uw}" height=".1" fill="#F2A33A"/>'
    for u in (0.2, 1.0, 1.8):
        f += arch(u, u + .62, .22, .88, "#146964") + jaali_left(u + .03, u + .59, .24, .6, n=4)
    # balcony railing
    f += '<rect x="0.1" y=".1" width="2.6" height=".05" fill="#6E452B"/>'
    sc.face_left(ux, uy, ud, 1.25, f)
    g = arch(.3, .8, .22, .88, "#146964") + jaali_left(.33, .77, .24, .6, n=4) + arch(1.1, 1.6, .22, .88, "#146964") + jaali_left(1.13, 1.57, .24, .6, n=4)
    sc.face_right(ux, uy, uw, 1.25, g)
    # parapet + roof detail
    sc.box(ux - .05, uy - .05, 2.2, uw + .1, ud + .1, .12, "#F7E3BC", C["cream_l"], C["cream_r"])
    # corner minarets
    for (mx, my) in [(ux - .02, uy - .02), (ux + uw - .2, uy - .02), (ux - .02, uy + ud - .2)]:
        sc.spire(mx, my, 2.2, .22, .55, C["cream_l"], C["cream_r"], C["teal_l"])
        sc.dome(mx + .11, my + .11, 2.75, .17, "#6FD0C6", "#1F8A84", "#0F4F4C")
    # central chhatri: 4 pillars + dome
    cx0, cy0 = 1.6, 1.0
    for (px, py) in [(cx0, cy0), (cx0 + .7, cy0), (cx0, cy0 + .7), (cx0 + .7, cy0 + .7)]:
        sc.box(px, py, 2.32, .08, .08, .55, C["cream_l"], C["cream_l"], C["cream_r"])
    sc.box(cx0 - .1, cy0 - .1, 2.87, .98, .98, .07, C["cream_t"], C["cream_l"], C["cream_r"])
    sc.dome(cx0 + .39, cy0 + .39, 2.94, .56, "#FFD98A", "#F2A33A", "#B8660E", "#F2C14E")
    # sign band
    sc.add(f'<g/>')
    # terrace: tables with umbrellas
    for (tx, ty, col) in [(0.2, 3.35, C["saffron"]), (3.5, 3.25, C["terra"])]:
        sx, sy = sc.P(tx, ty, 0.16)
        sc.add(f'<ellipse cx="{sx:.1f}" cy="{sy+2:.1f}" rx="15" ry="7" fill="#000" opacity=".18"/><rect x="{sx-1:.1f}" y="{sy-36:.1f}" width="2" height="36" fill="#6E452B"/>'
               f'<path d="M{sx-25:.1f},{sy-34:.1f} Q{sx:.1f},{sy-62:.1f} {sx+25:.1f},{sy-34:.1f} Q{sx:.1f},{sy-30:.1f} {sx-25:.1f},{sy-34:.1f}Z" fill="{col}"/>'
               f'<path d="M{sx-25:.1f},{sy-34:.1f} Q{sx-10:.1f},{sy-55:.1f} {sx:.1f},{sy-34:.1f} Q{sx+10:.1f},{sy-55:.1f} {sx+25:.1f},{sy-34:.1f}" fill="none" stroke="#ffffff55" stroke-width="2"/>'
               f'<ellipse cx="{sx:.1f}" cy="{sy-14:.1f}" rx="12" ry="5" fill="#E7C28C"/><rect x="{sx-1.5:.1f}" y="{sy-14:.1f}" width="3" height="14" fill="#9A6330"/>')
    bunting(sc, sc.P(x - 0.1, y + d + 0.15, 1.2), sc.P(x + w + 0.1, y + d + 0.15, 1.2), [C["saffron"], "#FFFDF7", C["teal_l"], C["terra"]], 9, 14)
    plant(sc, 1.3, 3.45, 0.16, 1.1); plant(sc, 2.6, 3.45, 0.16, 1.1)
    # standing roof sign (board) on the parapet, front-facing
    sg = '<rect x=".55" y=".0" width="1.7" height=".5" rx=".05" fill="#0E4C49"/><rect x=".58" y=".03" width="1.64" height=".44" rx=".04" fill="none" stroke="#FFD36B" stroke-width=".03"/>'
    sc.face_left(ux + 0.2, uy, ud, 2.32, sg)
    sx, sy = sc.P(ux + 0.2 + 1.4, uy + ud, 2.32 + 0.25)
    cup(sc, sx, sy, 0.9, "#FFE08A")

# ---------------- construction ----------------
def site(sc, progress=0.45):
    slab(sc)
    # excavation pit / foundation
    sc.diamond(0.7, 0.7, 2.6, 2.0, 0.165, "#9C8661")
    sc.diamond(0.85, 0.85, 2.3, 1.7, 0.17, "#B49E76")
    # rising walls
    x, y, w, d = 0.8, 0.8, 2.4, 1.8
    h = 0.15 + 1.0 * progress
    sc.shadow(x, y, w, d, h + 0.8, .8, .16)
    sc.box(x, y, 0.17, w, d, h, "#D8B38A", "#C07A55", "#9C5E3D")
    # brick courses
    f = "".join(f'<rect x="0" y="{.12*i:.2f}" width="{w}" height=".012" fill="#000" opacity=".12"/>' for i in range(1, int(h / .12) + 1))
    sc.face_left(x, y, d, 0.17, f)
    # rebar columns sticking out
    for (px, py) in [(x, y), (x + w - .06, y), (x, y + d - .06), (x + w - .06, y + d - .06), (x + w / 2, y)]:
        sc.box(px, py, .17 + h, .06, .06, .6, "#7A4A2C", "#7A4A2C", "#53321D")
    # bamboo scaffolding
    for (px, py) in [(0.55, 0.55), (3.3, 0.55), (0.55, 2.8), (3.3, 2.8)]:
        sc.box(px, py, 0.17, .07, .07, 1.9, "#C9A055", "#A68038", "#7E5E24")
    for z in (0.75, 1.35, 1.95):
        for (a, b) in [((0.55, 2.8), (3.3, 2.8)), ((3.3, 0.55), (3.3, 2.8))]:
            A, B = sc.P(a[0] + .035, a[1] + .035, z), sc.P(b[0] + .035, b[1] + .035, z)
            sc.add(f'<line x1="{A[0]:.1f}" y1="{A[1]:.1f}" x2="{B[0]:.1f}" y2="{B[1]:.1f}" stroke="#C9A055" stroke-width="3.2" stroke-linecap="round"/>')
    # diagonal brace
    A, B = sc.P(0.58, 2.83, 0.2), sc.P(3.32, 2.83, 1.95)
    sc.add(f'<line x1="{A[0]:.1f}" y1="{A[1]:.1f}" x2="{B[0]:.1f}" y2="{B[1]:.1f}" stroke="#A68038" stroke-width="2.4"/>')
    # green mesh sheet on scaffold front
    sc.add(poly([sc.P(0.58, 2.84, 0.8), sc.P(3.3, 2.84, 0.8), sc.P(3.3, 2.84, 1.9), sc.P(0.58, 2.84, 1.9)], "#2F8F5B", 0.28))
    # sand / bricks pile, cones, bucket
    sc.box(3.35, 3.2, 0.17, 0.5, 0.4, 0.26, "#E9D9AA", "#CDB784", "#A8935F")
    for i in range(3):
        sc.box(0.2 + i * 0.2, 3.3, 0.17, 0.17, 0.3, 0.14 + i * 0.01, "#C86A45", "#A5502F", "#843C22")
    for (cx, cy) in [(0.25, 0.5), (3.7, 1.0)]:
        sx, sy = sc.P(cx, cy, 0.17)
        sc.add(f'<polygon points="{sx-7:.1f},{sy:.1f} {sx+7:.1f},{sy:.1f} {sx:.1f},{sy-18:.1f}" fill="#F26B2E"/><rect x="{sx-4:.1f}" y="{sy-10:.1f}" width="8" height="3" fill="#fff"/>')
    # hanging progress banner
    sx, sy = sc.P(2.0, 3.05, 1.9)
    sc.add(f'<rect x="{sx-34:.1f}" y="{sy-9:.1f}" width="68" height="18" rx="9" fill="#1D2750"/><rect x="{sx-30:.1f}" y="{sy-5:.1f}" width="{60*progress:.1f}" height="10" rx="5" fill="#F2A33A"/>')

# ---------------- upgrade-ready ----------------
def upgrade_glow(sc):
    sc.defs.append('<radialGradient id="ug" cx="50%" cy="50%" r="50%"><stop offset="0" stop-color="#FFE08A" stop-opacity=".95"/><stop offset=".6" stop-color="#FFC24A" stop-opacity=".45"/><stop offset="1" stop-color="#FFC24A" stop-opacity="0"/></radialGradient>')
    sx, sy = sc.P(2, 2, 0.1)
    sc.add(f'<ellipse cx="{sx:.1f}" cy="{sy+14:.1f}" rx="170" ry="86" fill="url(#ug)"/>')
    sc.add(f'<ellipse cx="{sx:.1f}" cy="{sy+14:.1f}" rx="132" ry="66" fill="none" stroke="#FFD36B" stroke-width="3" stroke-dasharray="10 8" opacity=".9"/>')

def upgrade_badge(sc, x, y):
    sx, sy = sc.P(x, y, 2.3)
    sc.add(f'<g transform="translate({sx:.1f},{sy:.1f})"><ellipse cx="0" cy="34" rx="22" ry="7" fill="#000" opacity=".2"/><circle r="24" fill="#2EB872"/><circle r="24" fill="none" stroke="#fff" stroke-width="3.5"/><path d="M0,-12 L13,2 L5,2 L5,13 L-5,13 L-5,2 L-13,2Z" fill="#fff"/>'
           '<path d="M-30,-22 l4,-8 l4,8 l8,4 l-8,4 l-4,8 l-4,-8 l-8,-4Z" fill="#FFE08A" transform="translate(-6,-10) scale(.55)"/></g>')

BUILD = {"l1": chai_l1, "l5": chai_l5, "l10": chai_l10}

if __name__ == "__main__":
    import subprocess, os
    out = os.path.join(os.path.dirname(__file__), "svg")
    for k, fn in BUILD.items():
        sc = new(); fn(sc)
        open(f"{out}/chai_{k}.svg", "w").write(sc.svg())
    sc = new(); site(sc); open(f"{out}/chai_construction.svg", "w").write(sc.svg())
    sc = new(); upgrade_glow(sc); chai_l5(sc); upgrade_badge(sc, 2.0, 1.5); open(f"{out}/chai_upgrade.svg", "w").write(sc.svg())
    for f in os.listdir(out):
        if f.startswith("chai_") and f.endswith(".svg"):
            subprocess.run(["rsvg-convert", "-w", "880", f"{out}/{f}", "-o", f"/tmp/art/{f[:-4]}.png"], check=True)
    # contact sheet
    subprocess.run("cd /tmp/art && convert chai_l1.png chai_l5.png chai_l10.png +append row1.png && convert chai_construction.png chai_upgrade.png +append row2.png && convert row1.png row2.png -append -resize 2000x /tmp/art/sheet.png", shell=True, check=True)
    print("done")
