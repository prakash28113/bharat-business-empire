from iso import *
import chai, math, random, subprocess, os
random.seed(7)

W, H, OX, OY = 1180, 860, 590, 250
sc = Scene(W, H, OX, OY)
LX, LY = 11.2, 16.0   # ground extents (tiles)

def tpoly(pp, fill, op=None, stroke=None, sw=1):
    sc.add(poly([sc.P(*p) for p in pp], fill, op, stroke, sw))

def pointed(u0, u1, v0, vtop, fill):
    r = (u1 - u0)
    uc = (u0 + u1) / 2
    vs = vtop - r * 0.866
    return f'<path d="M{u0},{v0} L{u0},{vs:.3f} A{r},{r} 0 0 0 {uc},{vtop} A{r},{r} 0 0 0 {u1},{vs:.3f} L{u1},{v0}Z" fill="{fill}"/>'

def charminar(sc):
    chai.slab(sc)
    st, stl, str_ = "#EBD6AE", "#D4B98C", "#B69A6C"
    sc.shadow(0.5, 0.5, 3.0, 3.0, 2.8, 0.55, 0.2)
    sc.box(0.35, 0.35, 0.16, 3.3, 3.3, 0.3, "#F2E1BC", "#DCC598", "#BFA574")
    x, y, s, z0, h = 0.62, 0.62, 2.76, 0.46, 1.55
    sc.box(x, y, z0, s, s, h, st, stl, str_)
    # big pointed arches on both visible faces
    f = ''
    for u0 in (0.35, 1.55):
        f += pointed(u0, u0 + 0.85, 0, 1.25, "#9C7C52") + pointed(u0 + .09, u0 + .76, 0, 1.15, "#5E4630")
    f += f'<rect x="0.1" y="1.32" width="{s-.2}" height=".12" fill="#C8AC7E"/>'
    sc.face_left(x, y, s, z0, f)
    g = ''
    for u0 in (0.35, 1.55):
        g += pointed(u0, u0 + 0.85, 0, 1.25, "#7E6040") + pointed(u0 + .09, u0 + .76, 0, 1.15, "#4A3626")
    g += f'<rect x="0.1" y="1.32" width="{s-.2}" height=".12" fill="#B79C6E"/>'
    sc.face_right(x, y, s, z0, g)
    # gallery band with mini arches
    gz = z0 + h
    sc.box(x - 0.05, y - 0.05, gz, s + 0.1, s + 0.1, 0.22, "#F2E1BC", "#E0CA9C", "#C2A877")
    gf = "".join(pointed(.1 + .27 * i, .1 + .27 * i + .2, .02, .2, "#8B6B45") for i in range(10))
    sc.face_left(x - .05, y - .05, s + .1, gz, f'<g transform="scale(1,1)">{gf}</g>')
    # upper pavilion + domes
    sc.box(1.15, 1.15, gz + 0.22, 1.7, 1.7, 0.35, st, stl, str_)
    for (dx, dy) in [(1.25, 1.25), (2.35, 1.25), (1.25, 2.35), (2.35, 2.35)]:
        sc.dome(dx + 0.2, dy + 0.2, gz + 0.57, 0.28, "#FFF3DA", "#E8D2A6", "#BFA574", "#F2C14E")
    sc.dome(2.0, 2.0, gz + 0.57, 0.5, "#FFF3DA", "#E8D2A6", "#BFA574", "#F2C14E")
    # four tall minarets at corners (draw back->front)
    for (mx, my) in [(0.5, 0.5), (3.0, 0.5), (0.5, 3.0), (3.0, 3.0)]:
        mw = 0.5
        sc.box(mx, my, z0, mw, mw, 2.2, st, stl, str_)
        for zz in (1.35, 1.85):
            sc.box(mx - .06, my - .06, z0 + zz, mw + .12, mw + .12, 0.07, "#F7E8C5", "#DCC598", "#BFA574")
        for zz in (0.85,):
            sc.box(mx - .04, my - .04, z0 + zz, mw + .08, mw + .08, 0.08, "#F7E8C5", "#DCC598", "#BFA574")
        sc.box(mx + .1, my + .1, z0 + 2.2, mw - .2, mw - .2, 0.3, "#F7E8C5", "#E3CDA0", "#C4A978")
        sc.dome(mx + mw / 2, my + mw / 2, z0 + 2.5, 0.32, "#FFF3DA", "#E8D2A6", "#BFA574", "#F2C14E")
    # saffron flags
    sx, sy = sc.P(2.0, 2.0, gz + 1.5)
    sc.add(f'<rect x="{sx-1:.1f}" y="{sy-8:.1f}" width="2" height="26" fill="#6E452B"/><polygon points="{sx+1:.1f},{sy-8:.1f} {sx+17:.1f},{sy-3:.1f} {sx+1:.1f},{sy+2:.1f}" fill="#F2A33A"/>')

def tree(sc, x, y, s=1.0):
    cx, cy = sc.P(x, y, 0.16)
    sc.add(f'<ellipse cx="{cx+2:.1f}" cy="{cy+2:.1f}" rx="{16*s:.1f}" ry="{7*s:.1f}" fill="#000" opacity=".16"/><rect x="{cx-3*s:.1f}" y="{cy-26*s:.1f}" width="{6*s:.1f}" height="{26*s:.1f}" fill="#7A4A2C"/>'
           f'<circle cx="{cx-10*s:.1f}" cy="{cy-34*s:.1f}" r="{15*s:.1f}" fill="#2F8F5B"/><circle cx="{cx+9*s:.1f}" cy="{cy-36*s:.1f}" r="{16*s:.1f}" fill="#3EA76C"/><circle cx="{cx:.1f}" cy="{cy-48*s:.1f}" r="{16*s:.1f}" fill="#4CB97A"/><circle cx="{cx-5*s:.1f}" cy="{cy-50*s:.1f}" r="{7*s:.1f}" fill="#8FE0A8" opacity=".6"/>')

def lamp(sc, x, y):
    cx, cy = sc.P(x, y, 0.16)
    sc.add(f'<rect x="{cx-1.5:.1f}" y="{cy-52:.1f}" width="3" height="52" fill="#2E3A55"/><circle cx="{cx:.1f}" cy="{cy-54:.1f}" r="6" fill="#FFE08A"/><circle cx="{cx:.1f}" cy="{cy-54:.1f}" r="11" fill="#FFE08A" opacity=".28"/>')

def person(sc, x, y, col, hair="#2B1D14", s=1.0):
    cx, cy = sc.P(x, y, 0.16)
    sc.add(f'<ellipse cx="{cx+1:.1f}" cy="{cy+1:.1f}" rx="7" ry="3" fill="#000" opacity=".2"/><rect x="{cx-4.5*s:.1f}" y="{cy-17*s:.1f}" width="{9*s:.1f}" height="{14*s:.1f}" rx="4" fill="{col}"/><circle cx="{cx:.1f}" cy="{cy-22*s:.1f}" r="{5*s:.1f}" fill="#C98A5B"/><path d="M{cx-5*s:.1f},{cy-23*s:.1f} a{5*s:.1f},{5*s:.1f} 0 0 1 {10*s:.1f},0 z" fill="{hair}"/>')

def auto(sc, x, y, flip=False):
    """auto-rickshaw travelling along +y (screen down-left) or +x"""
    cx, cy = sc.P(x, y, 0.16)
    sc.add(f'<ellipse cx="{cx+3:.1f}" cy="{cy+3:.1f}" rx="26" ry="9" fill="#000" opacity=".2"/>')
    sc.add(f'<g transform="translate({cx:.1f},{cy:.1f})">'
           '<path d="M-24,-4 L22,-4 L22,-14 L-24,-14Z" fill="#2F8F5B"/>'
           '<path d="M-22,-14 L-14,-30 L12,-30 L20,-14Z" fill="#F2C531"/>'
           '<path d="M-14,-30 L12,-30 L12,-27 L-14,-27Z" fill="#B98C12"/>'
           '<rect x="-12" y="-26" width="22" height="9" rx="2" fill="#9ED8EE"/>'
           '<path d="M-24,-14 L22,-14 L22,-18 L-24,-18Z" fill="#F2C531"/>'
           '<circle cx="-14" cy="-3" r="6" fill="#2B1D14"/><circle cx="14" cy="-3" r="6" fill="#2B1D14"/><circle cx="-14" cy="-3" r="2.5" fill="#8C8173"/><circle cx="14" cy="-3" r="2.5" fill="#8C8173"/></g>')

def ground(sc):
    # earth cliff (diorama edge)
    d = 1.3
    for (a, b, c_, col) in [((0, LY), (LX, LY), 0, "#B98A5E"), ]:
        pass
    # left cliff (plane y=LY), right cliff (plane x=LX)
    sc.add(poly([sc.P(0, LY, 0), sc.P(LX, LY, 0), sc.P(LX, LY, -d), sc.P(0, LY, -d)], "#B98A5E"))
    sc.add(poly([sc.P(LX, 0, 0), sc.P(LX, LY, 0), sc.P(LX, LY, -d), sc.P(LX, 0, -d)], "#98693F"))
    for k in (0.25, 0.55, 0.85):
        a, b = sc.P(0, LY, -d * k), sc.P(LX, LY, -d * k)
        sc.add(f'<line x1="{a[0]:.1f}" y1="{a[1]:.1f}" x2="{b[0]:.1f}" y2="{b[1]:.1f}" stroke="#8A5C36" stroke-opacity=".5" stroke-width="2"/>')
        a, b = sc.P(LX, 0, -d * k), sc.P(LX, LY, -d * k)
        sc.add(f'<line x1="{a[0]:.1f}" y1="{a[1]:.1f}" x2="{b[0]:.1f}" y2="{b[1]:.1f}" stroke="#6E4528" stroke-opacity=".5" stroke-width="2"/>')
    # top surface (paved old-city)
    tpoly([(0, 0, 0), (LX, 0, 0), (LX, LY, 0), (0, LY, 0)], "#EAD9B4")
    # light checker
    for i in range(int(LX)):
        for j in range(int(LY)):
            if (i + j) % 2 == 0:
                tpoly([(i, j, 0), (i + 1, j, 0), (i + 1, j + 1, 0), (i, j + 1, 0)], "#E2CFA6", 0.55)

PITCH = 5.2
def plot_origin(col, row):
    return (1.0 + col * PITCH, 1.0 + row * PITCH)

def roads(sc):
    # roads in the 1.2-wide gaps: one along y (between cols), two along x (between rows), plus perimeter walk
    rw = 1.2
    def road_rect(x0, y0, x1, y1):
        tpoly([(x0, y0, 0.02), (x1, y0, 0.02), (x1, y1, 0.02), (x0, y1, 0.02)], C["road"])
        tpoly([(x0, y0, 0.02), (x1, y0, 0.02), (x1, y0 + .08, 0.02), (x0, y0 + .08, 0.02)], "#8E9099") if False else None
    # vertical gap (along y) between col0 and col1
    gx0 = 1.0 + 4.0
    road_rect(gx0, 0.0, gx0 + rw, LY)
    for r in (0, 1):
        gy0 = 1.0 + 4.0 + r * PITCH
        road_rect(0.0, gy0, LX, gy0 + rw)
    # centre dashes
    for i in range(int(LY * 2)):
        y = 0.4 + i * 0.5
        if y < LY - 0.3:
            tpoly([(gx0 + .54, y, .03), (gx0 + .66, y, .03), (gx0 + .66, y + .26, .03), (gx0 + .54, y + .26, .03)], "#FFE9A8")
    for r in (0, 1):
        gy0 = 1.0 + 4.0 + r * PITCH
        for i in range(int(LX * 2)):
            x = 0.3 + i * 0.5
            if x < LX - 0.3 and not (gx0 - 0.1 < x < gx0 + rw + 0.1):
                tpoly([(x, gy0 + .54, .03), (x + .26, gy0 + .54, .03), (x + .26, gy0 + .66, .03), (x, gy0 + .66, .03)], "#FFE9A8")
    # zebra crossings
    for k in range(5):
        tpoly([(gx0 + .12 + k * .22, 1.0 + 4.0 + 0.0 - 0.0, .03)] + [(gx0 + .12 + k * .22 + .12, 1.0 + 4.0, .03), (gx0 + .12 + k * .22 + .12, 1.0 + 4.0 + rw, .03), (gx0 + .12 + k * .22, 1.0 + 4.0 + rw, .03)], "#FFFDF7", 0.85)
    return gx0

def draw_plot(col, row, kind):
    sc.t = plot_origin(col, row)
    if kind == "charminar": charminar(sc)
    elif kind == "l10": chai.chai_l10(sc)
    elif kind == "l5":
        chai.chai_l5(sc); chai.upgrade_badge(sc, 2.0, 1.5)
    elif kind == "site": chai.site(sc, 0.5)
    elif kind == "l1": chai.chai_l1(sc)
    elif kind == "empty":
        chai.slab(sc)
        sc.diamond(0.5, 0.5, 3.0, 3.0, 0.17, "#FFE08A", 0.55)
        sc.add(poly([sc.P(.5, .5, .18), sc.P(3.5, .5, .18), sc.P(3.5, 3.5, .18), sc.P(.5, 3.5, .18)], "none", stroke="#F2A33A", sw=3))
        sx, sy = sc.P(2.0, 2.0, 0.9)
        sc.add(f'<g transform="translate({sx:.1f},{sy:.1f})"><ellipse cx="0" cy="38" rx="22" ry="8" fill="#000" opacity=".15"/><circle r="26" fill="#F2A33A"/><circle r="26" fill="none" stroke="#fff" stroke-width="4"/><path d="M-12,0H12M0,-12V12" stroke="#fff" stroke-width="7" stroke-linecap="round"/></g>')
    sc.t = (0, 0)

def build():
    ground(sc)
    roads(sc)
    draws = []
    layout = [(0, 0, "charminar"), (1, 0, "l10"), (0, 1, "l5"), (1, 1, "site"), (0, 2, "l1"), (1, 2, "empty")]
    for col, row, kind in layout:
        ox, oy = plot_origin(col, row)
        draws.append((ox + oy + 4.0, lambda c=col, r=row, k=kind: draw_plot(c, r, k)))
    for (x, y) in [(5.6, 3.2), (5.7, 12.0)]:
        draws.append((x + y, lambda x=x, y=y: auto(sc, x, y)))
    for (x, y, c) in [(5.3, 9.1, "#D2603F"), (4.7, 9.6, "#1F8A84"), (6.4, 4.8, "#F2A33A"), (3.2, 5.4, "#34428A"), (8.5, 5.5, "#2EB872")]:
        draws.append((x + y, lambda x=x, y=y, c=c: person(sc, x, y, c)))
    for (x, y) in [(0.45, 3.2), (0.45, 8.4), (0.45, 13.6), (10.75, 3.2), (10.75, 8.4), (10.75, 13.6)]:
        draws.append((x + y, lambda x=x, y=y: tree(sc, x, y, 1.0)))
    for (x, y) in [(5.0, 5.1), (6.3, 10.4), (5.0, 15.2), (6.3, 0.5)]:
        draws.append((x + y, lambda x=x, y=y: lamp(sc, x, y)))
    for _, fn in sorted(draws, key=lambda t: t[0]):
        fn()

def background():
    bg = ('<linearGradient id="sky" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#FFD9A0"/><stop offset=".55" stop-color="#FFE9C8"/><stop offset="1" stop-color="#FFF6E6"/></linearGradient>'
          '<radialGradient id="sun" cx="50%" cy="50%" r="50%"><stop offset="0" stop-color="#FFFFFF" stop-opacity=".95"/><stop offset="1" stop-color="#FFE7B0" stop-opacity="0"/></radialGradient>')
    sc.defs.append(bg)
    sc.add(f'<rect width="{W}" height="{H}" fill="url(#sky)"/>')
    sc.add(f'<circle cx="190" cy="150" r="170" fill="url(#sun)"/>')
    # hazy skyline silhouettes (domes/minarets of old city), two depth layers
    random.seed(3)
    for layer, (col, op, base) in enumerate([("#E7B98A", .55, 330), ("#D9A57A", .45, 372)]):
        x = -20
        while x < W + 40:
            wd = random.randint(40, 100); hh = random.randint(36, 90)
            sc.add(f'<rect x="{x}" y="{base-hh}" width="{wd}" height="{hh+620}" fill="{col}" opacity="{op}"/>')
            if random.random() < .5:
                sc.add(f'<path d="M{x+wd*.2:.0f},{base-hh} a{wd*.3:.0f},{wd*.3:.0f} 0 0 1 {wd*.6:.0f},0z" fill="{col}" opacity="{op}"/>')
            if random.random() < .4:
                sc.add(f'<rect x="{x+wd*.45:.0f}" y="{base-hh-40}" width="6" height="42" fill="{col}" opacity="{op}"/><circle cx="{x+wd*.45+3:.0f}" cy="{base-hh-42}" r="5" fill="{col}" opacity="{op}"/>')
            x += wd + random.randint(-8, 14)
    sc.defs.append('<linearGradient id="fadeb" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#FFF6E6" stop-opacity="0"/><stop offset="1" stop-color="#FFF6E6"/></linearGradient>')
    sc.add(f'<rect x="0" y="430" width="{W}" height="{H-430}" fill="url(#fadeb)"/>')
    # clouds
    for (cx, cy, s) in [(880, 120, 1.2), (320, 70, .9), (1040, 210, .8)]:
        sc.add(f'<g opacity=".85" transform="translate({cx},{cy}) scale({s})"><ellipse cx="0" cy="0" rx="60" ry="16" fill="#fff"/><ellipse cx="-25" cy="-10" rx="30" ry="16" fill="#fff"/><ellipse cx="22" cy="-14" rx="34" ry="19" fill="#fff"/></g>')

if __name__ == "__main__":
    background()
    build()
    out = "svg/hyderabad_master.svg"
    open(out, "w").write(sc.svg())
    subprocess.run(["rsvg-convert", "-w", "1180", out, "-o", "/tmp/art/master.png"], check=True)
    print("ok", os.path.getsize(out))
