"""Munna - the Gully Tycoon mascot: a cheeky teenage chai-wala from the old city of Hyderabad."""
import subprocess

SKIN, SKIN_D, SKIN_L = "#C98A5B", "#B2733F", "#E3A978"
KURTA, KURTA_D, KURTA_L = "#1F8A84", "#146964", "#3FB5AC"
CREAM, CREAM_D = "#FBF3E2", "#E3D3B2"
SAF, SAF_D = "#F2A33A", "#D78416"

def grad(i, a, b, v=True):
    return f'<linearGradient id="{i}" x1="0" y1="0" x2="{0 if v else 1}" y2="{1 if v else 0}"><stop offset="0" stop-color="{a}"/><stop offset="1" stop-color="{b}"/></linearGradient>'

def kettle(x, y, s=1.0, rot=0):
    return (f'<g transform="translate({x},{y}) rotate({rot}) scale({s})">'
            '<path d="M-26,0 Q-30,-38 0,-42 Q30,-38 26,0 Q0,12 -26,0Z" fill="url(#steel)"/>'
            '<path d="M22,-14 L50,-34 L54,-28 L28,-4Z" fill="#B7B2A8"/><path d="M-20,-34 Q0,-62 22,-34" fill="none" stroke="#2B1D14" stroke-width="5"/>'
            '<ellipse cx="0" cy="-42" rx="12" ry="5" fill="#6F6A60"/><path d="M-22,-12 Q0,-4 22,-12" fill="none" stroke="#fff" stroke-opacity=".5" stroke-width="3"/></g>')

def glass(x, y, s=1.0):
    return (f'<g transform="translate({x},{y}) scale({s})"><path d="M-10,-26 L10,-26 L8,0 L-8,0Z" fill="#FFF7E6" fill-opacity=".9"/><path d="M-9,-16 L9,-16 L8,0 L-8,0Z" fill="#C77A2C"/><path d="M-6,-24 L-5,-3" stroke="#fff" stroke-opacity=".6" stroke-width="2"/></g>')

def munna(pose="idle"):
    cel = pose == "cheer"
    d = '<defs>' + grad("steel", "#F4F0E8", "#8E897F", False) + grad("kurta", KURTA_L, KURTA_D) + grad("skin", SKIN_L, SKIN) + grad("pj", "#FFFFFF", CREAM_D) + '</defs>'
    o = [d]
    o.append('<ellipse cx="180" cy="492" rx="92" ry="14" fill="#000" opacity=".16"/>')
    # legs
    o.append(f'<path d="M142,372 L216,372 L222,470 L186,470 L180,410 L174,470 L138,470Z" fill="url(#pj)"/>')
    o.append(f'<path d="M180,372 L180,412" stroke="{CREAM_D}" stroke-width="3"/>')
    o.append('<rect x="136" y="464" width="52" height="16" rx="8" fill="#7A4A2C"/><rect x="172" y="464" width="52" height="16" rx="8" fill="#7A4A2C"/>')
    o.append(f'<path d="M140,470 h46 v10 h-46z M174,470 h46 v10 h-46z" fill="{SKIN_D}" opacity=".0"/>')
    # back arm (viewer-left)
    if cel:
        o.append(f'<path d="M122,262 Q82,236 70,170 L96,162 Q104,214 140,238Z" fill="{KURTA_D}"/><rect x="64" y="148" width="40" height="30" rx="14" fill="{SKIN}" transform="rotate(-18 84 163)"/>')
    else:
        o.append(f'<path d="M122,262 Q88,310 96,360 L124,356 Q122,316 146,282Z" fill="{KURTA_D}"/><circle cx="108" cy="366" r="17" fill="{SKIN}"/>')
        o.append(glass(108, 352, 1.0))
        o.append(f'<circle cx="108" cy="366" r="17" fill="none"/>')
    # torso
    o.append('<path d="M122,246 Q180,226 238,246 L246,392 Q180,408 114,392Z" fill="url(#kurta)"/>')
    o.append(f'<path d="M170,240 L180,300 L190,240Z" fill="{KURTA_D}"/><circle cx="180" cy="318" r="4" fill="{SAF}"/><circle cx="180" cy="344" r="4" fill="{SAF}"/><circle cx="180" cy="370" r="4" fill="{SAF}"/>')
    o.append(f'<path d="M114,384 Q180,402 246,384 L248,396 Q180,414 112,396Z" fill="{SAF}"/>')
    # gamchha (checked towel) over shoulder
    o.append(f'<path d="M126,246 L168,236 L186,330 L150,344Z" fill="{SAF}"/>')
    g = ''.join(f'<path d="M{128+i*9},{246-i*1.6:.1f} L{150+i*9},{340+i*1.5:.1f}" stroke="#C0392B" stroke-width="2.4" opacity=".7"/>' for i in range(0, 5))
    g += ''.join(f'<path d="M{128+ (j*3):.0f},{262+j*18} L{172+(j*5):.0f},{254+j*18}" stroke="#C0392B" stroke-width="2.4" opacity=".7"/>' for j in range(0, 5))
    o.append(f'<clipPath id="gc"><path d="M126,246 L168,236 L186,330 L150,344Z"/></clipPath><g clip-path="url(#gc)">{g}</g>')
    # front arm (viewer-right)
    if cel:
        o.append(f'<path d="M238,262 Q278,236 290,170 L264,162 Q256,214 220,238Z" fill="{KURTA}"/><rect x="256" y="148" width="40" height="30" rx="14" fill="{SKIN}" transform="rotate(18 276 163)"/>')
        o.append(kettle(300, 126, .7, 24))
    else:
        o.append(f'<path d="M238,262 Q282,288 288,318 L262,334 Q250,300 224,284Z" fill="{KURTA}"/><path d="M262,334 L288,318 L294,344 L268,352Z" fill="{SAF}"/><circle cx="282" cy="360" r="17" fill="{SKIN}"/>')
        o.append(kettle(284, 384, .74, -8))
        o.append(f'<circle cx="286" cy="364" r="12" fill="{SKIN}"/>')
    # neck + head
    o.append(f'<rect x="162" y="214" width="36" height="40" rx="14" fill="{SKIN_D}"/>')
    o.append(f'<ellipse cx="100" cy="176" rx="14" ry="20" fill="{SKIN_D}"/><ellipse cx="260" cy="176" rx="14" ry="20" fill="{SKIN_D}"/>')
    o.append('<circle cx="180" cy="168" r="82" fill="url(#skin)"/>')
    # hair
    o.append('<path d="M96,160 Q92,84 160,74 Q214,66 252,100 Q272,128 264,160 Q250,128 226,120 Q196,132 170,118 Q132,120 110,150Z" fill="#241711"/>')
    o.append('<path d="M150,76 Q168,48 200,66 Q184,70 176,86Z" fill="#241711"/><path d="M110,100 Q128,90 150,94" fill="none" stroke="#4A3226" stroke-width="3" opacity=".7"/>')
    # brows
    o.append('<path d="M126,138 Q146,124 166,136" fill="none" stroke="#241711" stroke-width="8" stroke-linecap="round"/><path d="M194,136 Q214,124 234,138" fill="none" stroke="#241711" stroke-width="8" stroke-linecap="round"/>')
    # eyes
    if cel:
        o.append('<path d="M130,162 Q146,146 162,162" fill="none" stroke="#241711" stroke-width="7" stroke-linecap="round"/><path d="M198,162 Q214,146 230,162" fill="none" stroke="#241711" stroke-width="7" stroke-linecap="round"/>')
    else:
        for cx in (146, 214):
            o.append(f'<ellipse cx="{cx}" cy="164" rx="15" ry="18" fill="#fff"/><circle cx="{cx+2}" cy="166" r="10" fill="#4A2A18"/><circle cx="{cx+2}" cy="166" r="5.5" fill="#150C07"/><circle cx="{cx+6}" cy="160" r="3.6" fill="#fff"/>')
    # nose, cheeks
    o.append(f'<path d="M176,176 Q180,194 190,192" fill="none" stroke="{SKIN_D}" stroke-width="4" stroke-linecap="round"/>')
    o.append('<circle cx="124" cy="196" r="13" fill="#E26A5A" opacity=".35"/><circle cx="236" cy="196" r="13" fill="#E26A5A" opacity=".35"/>')
    # mouth
    if cel:
        o.append('<path d="M146,204 Q180,254 214,204Z" fill="#6B1F18"/><path d="M152,206 Q180,214 208,206 L204,214 Q180,222 156,214Z" fill="#fff"/><path d="M162,234 Q180,224 198,234 Q180,248 162,234Z" fill="#E8776A"/>')
    else:
        o.append('<path d="M148,208 Q180,238 218,206" fill="#6B1F18"/><path d="M154,210 Q182,218 212,208 L208,216 Q182,226 158,218Z" fill="#fff"/>')
        o.append('<path d="M222,206 Q230,204 232,198" fill="none" stroke="#6B1F18" stroke-width="3" stroke-linecap="round"/>')
    # tiny stubble moustache fuzz
    o.append('<path d="M158,198 Q180,190 202,198 Q180,194 158,198Z" fill="#3A2418" opacity=".55"/>')
    body = "".join(o)
    extra = ''
    if cel:
        for (x, y, r) in [(60, 90, 16), (310, 60, 20), (30, 230, 12), (340, 230, 14)]:
            extra += f'<g transform="translate({x},{y})"><circle r="{r}" fill="#F2C14E"/><circle r="{r}" fill="none" stroke="#B8860B" stroke-width="2.5"/><text x="0" y="{r*.35:.0f}" font-size="{r*1.2:.0f}" font-family="sans-serif" font-weight="700" text-anchor="middle" fill="#8A5A0B">₹</text></g>'
        extra += '<path d="M40,40 l6,-14 l6,14 l14,6 l-14,6 l-6,14 l-6,-14 l-14,-6z" fill="#FFE08A"/>'
    return f'<svg xmlns="http://www.w3.org/2000/svg" width="360" height="520" viewBox="0 0 360 520">{body}{extra}</svg>'

if __name__ == "__main__":
    for p in ("idle", "cheer"):
        open(f"svg/munna_{p}.svg", "w").write(munna(p))
        subprocess.run(["rsvg-convert", "-w", "540", f"svg/munna_{p}.svg", "-o", f"/tmp/art/munna_{p}.png"], check=True)
    subprocess.run("cd /tmp/art && convert munna_idle.png munna_cheer.png +append -background white -flatten munna_sheet.png", shell=True, check=True)
    print("ok")
