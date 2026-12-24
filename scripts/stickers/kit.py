"""Drawing kit for the Fidel stickers: shapes, faces, lettering and the cut-out border.

Everything is drawn on a 512 x 512 page as SVG. Lettering is turned into
outlines, so the result does not depend on the fonts of the computer.
"""
import io
import itertools
import math
import os

import resvg_py
from fontTools.pens.svgPathPen import SVGPathPen
from fontTools.pens.transformPen import TransformPen
from fontTools.ttLib import TTFont
from PIL import Image, ImageChops, ImageFilter

INK = "#3B1A10"
GREEN, YELLOW, RED = "#0E8A4A", "#F9C62F", "#DD3A2E"
CREAM, WHITE = "#FFF4DE", "#FFFFFF"
GOLD, STRAW = "#F0B429", "#E9B44C"
SKY, NIGHT = "#66BDEB", "#2B3A67"
PINK, ROSE = "#F78FA7", "#E8476A"
ORANGE, LEAF = "#F28A2E", "#4FA64F"
BROWN, COFFEE = "#8A4B2A", "#5A2E17"

FONTS = os.environ.get("STICKER_FONTS", os.path.join(os.path.dirname(os.path.abspath(__file__)), "fonts"))
_ids = itertools.count()
_loaded = {}


def uid(prefix): return f"{prefix}{next(_ids)}"


# ---- Colour ---------------------------------------------------------------
def mix(a, b, t):
    pa, pb = (tuple(int(c[i:i + 2], 16) for i in (1, 3, 5)) for c in (a, b))
    return "#%02X%02X%02X" % tuple(round(x + (y - x) * t) for x, y in zip(pa, pb))


def dark(c, t=0.18): return mix(c, INK, t)
def light(c, t=0.3): return mix(c, WHITE, t)


# ---- Shapes ---------------------------------------------------------------
def path(d, fill="none", stroke=INK, w=9, extra=""):
    return (f'<path d="{d}" fill="{fill}" stroke="{stroke}" stroke-width="{w}" '
            f'stroke-linejoin="round" stroke-linecap="round" {extra}/>')


def plain(d, fill, extra=""): return f'<path d="{d}" fill="{fill}" {extra}/>'
def line(d, color=INK, w=9, extra=""): return path(d, "none", color, w, extra)


def ell(cx, cy, rx, ry=None):
    """An ellipse as a path, so it can be shaded and outlined like any shape."""
    ry = rx if ry is None else ry
    return f"M{cx - rx} {cy}a{rx} {ry} 0 1 0 {2 * rx} 0a{rx} {ry} 0 1 0 {-2 * rx} 0Z"


def box(x, y, w, h, r=0):
    r = min(r, w / 2, h / 2)
    return (f"M{x + r} {y}H{x + w - r}Q{x + w} {y} {x + w} {y + r}V{y + h - r}Q{x + w} {y + h} {x + w - r} {y + h}"
            f"H{x + r}Q{x} {y + h} {x} {y + h - r}V{y + r}Q{x} {y} {x + r} {y}Z")


def poly(*points): return "M" + "L".join(f"{x} {y}" for x, y in points) + "Z"


def shape(d, fill, shade=None, w=9, by=(-13, -15), shine=None, stroke=INK, inside=""):
    """A filled shape lit from the upper left: a darker edge below and right, then its outline.

    `inside` is drawn over the fill and cut to the shape; `shine` is an
    (x, y, rx, ry, angle) highlight.
    """
    i = uid("c")
    shade = dark(fill) if shade is None else shade
    out = [f'<clipPath id="{i}"><path d="{d}"/></clipPath><g clip-path="url(#{i})">',
           plain(d, shade), plain(d, fill, f'transform="translate({by[0]} {by[1]})"'), inside]
    if shine:
        x, y, rx, ry, angle = shine
        out.append(f'<ellipse cx="{x}" cy="{y}" rx="{rx}" ry="{ry}" fill="#fff" opacity=".38" transform="rotate({angle} {x} {y})"/>')
    out.append("</g>")
    if w:
        out.append(path(d, w=w, stroke=stroke))
    return "".join(out)


def group(content, dx=0, dy=0, scale=1.0, angle=0, about=(256, 256), extra=""):
    x, y = about
    return (f'<g transform="translate({dx} {dy}) translate({x} {y}) rotate({angle}) scale({scale}) '
            f'translate({-x} {-y})" {extra}>{content}</g>')


def flip(content, x=256): return f'<g transform="translate({2 * x} 0) scale(-1 1)">{content}</g>'


# ---- Small things that carry a mood ----------------------------------------
def heart_d(cx, cy, s):
    return (f"M{cx} {cy + s * .9}C{cx - s * 1.5} {cy - s * .1} {cx - s * .85} {cy - s * 1.15} {cx} {cy - s * .35}"
            f"C{cx + s * .85} {cy - s * 1.15} {cx + s * 1.5} {cy - s * .1} {cx} {cy + s * .9}Z")


def heart(cx, cy, s, fill=ROSE, w=8):
    return shape(heart_d(cx, cy, s), fill, w=w, by=(-s * .1, -s * .1), shine=(cx - s * .45, cy - s * .35, s * .2, s * .13, -35))


def star_d(cx, cy, r, points=5, inner=0.48, turn=-90):
    out = []
    for k in range(points * 2):
        a, q = math.radians(turn + 180 / points * k), r if k % 2 == 0 else r * inner
        out.append((round(cx + q * math.cos(a), 2), round(cy + q * math.sin(a), 2)))
    return poly(*out)


def star(cx, cy, r, fill=YELLOW, w=7): return shape(star_d(cx, cy, r), fill, w=w, by=(-r * .1, -r * .12))


def sparkle(cx, cy, r, fill=YELLOW, w=0):
    d = f"M{cx} {cy - r}Q{cx + r * .16} {cy - r * .16} {cx + r} {cy}Q{cx + r * .16} {cy + r * .16} {cx} {cy + r}Q{cx - r * .16} {cy + r * .16} {cx - r} {cy}Q{cx - r * .16} {cy - r * .16} {cx} {cy - r}Z"
    return path(d, fill, INK, w) if w else plain(d, fill)


def drop(cx, cy, s, fill="#5CC3F2", w=6, angle=0):
    d = f"M{cx} {cy - s}C{cx + s * .25} {cy - s * .35} {cx + s * .72} {cy} {cx + s * .72} {cy + s * .36}A{s * .72} {s * .64} 0 1 1 {cx - s * .72} {cy + s * .36}C{cx - s * .72} {cy} {cx - s * .25} {cy - s * .35} {cx} {cy - s}Z"
    return f'<g transform="rotate({angle} {cx} {cy})">' + shape(d, fill, w=w, by=(-s * .16, -s * .12), shine=(cx - s * .26, cy + s * .3, s * .13, s * .24, 15)) + "</g>"


def steam(x, y, h=70, color="#C9B8A8", w=11):
    return line(f"M{x} {y}c-{h * .32} -{h * .3} {h * .32} -{h * .5} 0 -{h * .95}", color, w)


def note(x, y, s=1.0, color=INK):
    return group(f'<ellipse cx="0" cy="0" rx="17" ry="13" fill="{color}" transform="rotate(-20)"/>' + line("M15 -3V-62q26 6 26 32", color, 8), x, y, s, about=(0, 0))


def zzz(x, y, s=1.0, color="#5D7FD6"):
    one = lambda dx, dy, k: group(line("M0 0H34L0 40H34", WHITE, 24) + line("M0 0H34L0 40H34", color, 11), x + dx * s, y + dy * s, k * s, about=(0, 0))
    return one(0, 0, .75) + one(38, -52, 1.0) + one(88, -118, 1.3)


def confetti(seed=1, n=26, avoid=None):
    """Bits of paper around the edges. `avoid` is an (x, y, r) circle to keep clear."""
    import random
    rnd = random.Random(seed)
    out, tries = [], 0
    while len(out) < n and tries < 900:
        tries += 1
        x, y = rnd.uniform(34, 478), rnd.uniform(30, 420)
        if avoid and math.hypot(x - avoid[0], y - avoid[1]) < avoid[2]:
            continue
        c, a = rnd.choice([GREEN, YELLOW, RED, SKY, PINK]), rnd.uniform(0, 180)
        bit = [plain(box(-9, -5, 18, 10, 2), c), f'<circle r="7" fill="{c}"/>', line("M-12 0q6 -9 12 0t12 0", c, 5)][rnd.randrange(3)]
        out.append(f'<g transform="translate({x:.0f} {y:.0f}) rotate({a:.0f})">{bit}</g>')
    return "".join(out)


def tibeb(x, y, w, h, colors=(GREEN, YELLOW, RED), ground=CREAM):
    """A woven border: diamonds between two stripes."""
    i, step, out = uid("t"), h * .92, []
    out.append(f'<clipPath id="{i}"><rect x="{x}" y="{y}" width="{w}" height="{h}"/></clipPath><g clip-path="url(#{i})">')
    out.append(f'<rect x="{x}" y="{y}" width="{w}" height="{h}" fill="{ground}"/>')
    n = int(w / step) + 2
    left = x + (w - (n - 1) * step) / 2
    for k in range(n):
        cx, cy, r = left + k * step, y + h / 2, h * .3
        out.append(plain(poly((cx, cy - r), (cx + r, cy), (cx, cy + r), (cx - r, cy)), colors[k % len(colors)]))
        out.append(f'<circle cx="{cx}" cy="{cy}" r="{h * .075}" fill="{ground}"/>')
        out.append(f'<circle cx="{cx + step / 2}" cy="{cy}" r="{h * .07}" fill="{colors[(k + 1) % len(colors)]}"/>')
    out.append(f'<rect x="{x}" y="{y}" width="{w}" height="{h * .13}" fill="{colors[0]}"/><rect x="{x}" y="{y + h * .87}" width="{w}" height="{h * .13}" fill="{colors[-1]}"/></g>')
    return "".join(out)


# ---- Faces ------------------------------------------------------------------
def face(cx, cy, s=1.0, mood="happy", ink=INK, cheeks=PINK, gap=52, mouth=0):
    """Eyes, brows, mouth and cheeks. The mood changes all of them together.

    `mouth` moves the mouth down, below a snout; None leaves it out.
    """
    L, R, o = -gap, gap, []
    blush = lambda y=30, a=.75, dx=26: "".join(f'<ellipse cx="{x}" cy="{y}" rx="20" ry="12.5" fill="{cheeks}" opacity="{a}"/>' for x in (L - dx, R + dx))
    eye = lambda x, y=0, r=1.0, look=(0, 0): (
        f'<ellipse cx="{x}" cy="{y}" rx="{15 * r}" ry="{19 * r}" fill="{ink}"/>'
        f'<circle cx="{x - 5 * r + look[0]}" cy="{y - 7 * r + look[1]}" r="{6 * r}" fill="#fff"/><circle cx="{x + 5 * r + look[0]}" cy="{y + 7 * r + look[1]}" r="{2.8 * r}" fill="#fff"/>')
    arc = lambda x, up=True, k=1.0: line(f"M{x - 18 * k} {6 if up else -4}q{18 * k} {(-24 if up else 22) * k} {36 * k} 0", ink, 9)
    brow = lambda x, tilt, y=-36: line(f"M{x - 15} {y + tilt}L{x + 15} {y - tilt}", ink, 8)
    m = lambda *parts: "" if mouth is None else f'<g transform="translate(0 {mouth})">{"".join(parts)}</g>' if mouth else "".join(parts)
    smile = lambda k=1.0, y=22: m(line(f"M{-20 * k} {y}q{20 * k} {24 * k} {40 * k} 0", ink, 8))

    def grin(k=1.0, y=16):
        i = uid("m")
        d = f"M{-32 * k} {y}Q0 {y + 12 * k} {32 * k} {y}Q{30 * k} {y + 48 * k} 0 {y + 48 * k}Q{-30 * k} {y + 48 * k} {-32 * k} {y}Z"
        return m(f'<clipPath id="{i}"><path d="{d}"/></clipPath>' + plain(d, "#7A1F1F") +
                f'<g clip-path="url(#{i})"><rect x="{-40 * k}" y="{y}" width="{80 * k}" height="{15 * k}" fill="#fff"/>'
                f'<ellipse cx="0" cy="{y + 46 * k}" rx="{20 * k}" ry="{16 * k}" fill="#F2727F"/></g>' + path(d, stroke=ink, w=7))

    if mood == "happy": o += [blush(), eye(L), eye(R), smile()]
    elif mood == "joy": o += [blush(), arc(L), arc(R), grin()]
    elif mood == "laugh":
        o += [blush(34), line(f"M{L - 17} -14L{L + 13} 0L{L - 17} 14", ink, 9), line(f"M{R + 17} -14L{R - 13} 0L{R + 17} 14", ink, 9), grin(1.22, 16),
              drop(L - 42, 20, 17, angle=28), drop(R + 42, 20, 17, angle=-28)]
    elif mood == "love": o += [blush(36), heart(L, -2, 25, w=6), heart(R, -2, 25, w=6), grin(.9, 22)]
    elif mood == "kiss":
        o += [blush(), eye(L), line(f"M{R - 18} 2q18 -16 36 0", ink, 9), m(plain("M-2 18q20 2 6 12q16 6 -4 16q4 -8 -4 -13q8 -5 2 -15Z", "#C9304F"))]
    elif mood == "wink": o += [blush(), eye(L), arc(R), m(line("M-20 22q22 26 40 -2", ink, 8))]
    elif mood == "cry":
        o += [blush(38, .6), brow(L, 7), brow(R, -7), eye(L, 0, 1.05), eye(R, 0, 1.05), m(line("M-18 40q18 -20 36 0", ink, 8))]
        o += [plain(f"M{x - 9} 18h18v62q-9 13 -18 0Z", "#6CC9F5") for x in (L, R)]
    elif mood == "sad": o += [blush(34, .55), brow(L, 7), brow(R, -7), eye(L), eye(R), m(line("M-17 38q17 -17 34 0", ink, 8)), drop(R + 24, 34, 13, w=5)]
    elif mood == "angry":
        o += [brow(L, -10, -26), brow(R, 10, -26), eye(L, 4, .92), eye(R, 4, .92), m(line("M-22 40q22 -20 44 0", ink, 9)), blush(32, .9)]
    elif mood == "wow":
        o += [blush(34), brow(L, 3, -48), brow(R, -3, -48)] + [f'<circle cx="{x}" cy="-2" r="25" fill="#fff" stroke="{ink}" stroke-width="7"/><circle cx="{x}" cy="-2" r="9.5" fill="{ink}"/>' for x in (L, R)]
        o += [m(path(ell(0, 44, 15, 19), "#7A1F1F", ink, 7))]
    elif mood == "sleep": o += [blush(), arc(L, False), arc(R, False), m(path(ell(2, 32, 10, 8), "#7A1F1F", ink, 6))]
    elif mood == "calm": o += [blush(), arc(L, False), arc(R, False), smile(.9)]
    elif mood == "think": o += [blush(34, .5), eye(L, 0, .95, (4, -3)), eye(R, 0, .95, (4, -3)), brow(L, 0, -40), brow(R, -8, -44), m(line("M-14 32q14 -6 30 2", ink, 8))]
    elif mood == "shy": o += [blush(32, 1, 20), arc(L, False, .9), arc(R, False, .9), m(line("M-15 28q8 10 15 0q7 10 15 0", ink, 7))]
    elif mood == "cool":
        o += [blush(38), line(f"M{L - 46} -14H{R + 46}", ink, 9)]
        o += [shape(f"M{x - 38} -18H{x + 38}Q{x + 38} 26 {x} 26Q{x - 38} 26 {x - 38} -18Z", "#2C2A38", "#17151F", 7, (-6, -6), (x - 16, -4, 14, 5, -30)) for x in (L, R)]
        o += [m(line("M-18 42q24 18 40 -6", ink, 8))]
    elif mood == "sick": o += [line(f"M{L - 15} -10l30 20m0 -20l-30 20", ink, 8), line(f"M{R - 15} -10l30 20m0 -20l-30 20", ink, 8), m(line("M-24 36q8 -12 16 0t16 0t16 0", ink, 7))]
    elif mood == "tongue": o += [blush(), eye(L), arc(R), m(shape("M-13 30h28v16q0 16 -14 16t-14 -16Z", "#F2727F", w=6, by=(-4, -4)), line("M-26 24q26 14 52 0", ink, 8))]
    elif mood == "plead":
        o += [blush(36), brow(L, 6, -40), brow(R, -6, -40), eye(L, 2, 1.32), eye(R, 2, 1.32), m(line("M-12 42q12 -10 24 0", ink, 7))]
    elif mood == "meh": o += [f'<ellipse cx="{x}" cy="4" rx="14" ry="12" fill="{ink}"/>' + line(f"M{x - 20} -6H{x + 20}", ink, 8) for x in (L, R)] + [m(line("M-18 34H18", ink, 8))]
    elif mood == "roar":
        i = uid("m")
        d = "M-46 12Q0 -6 46 12Q54 78 0 82Q-54 78 -46 12Z"
        o += [blush(24, .6, 34), brow(L, -9, -30), brow(R, 9, -30), eye(L, -4, .9), eye(R, -4, .9), f'<clipPath id="{i}"><path d="{d}"/></clipPath>', plain(d, "#7A1F1F"),
              f'<g clip-path="url(#{i})"><ellipse cx="0" cy="80" rx="30" ry="24" fill="#F2727F"/>' + "".join(plain(f"M{x} -4h22l-11 34Z", WHITE) for x in (-38, 16)) + "".join(plain(f"M{x} 88h16l-8 -22Z", WHITE) for x in (-36, 20)) + "</g>", path(d, stroke=ink, w=8)]
    elif mood == "aah": o += [blush(34), arc(L), arc(R), m(path(ell(0, 38, 22, 24), "#7A1F1F", ink, 7), plain(ell(0, 52, 13, 8), "#F2727F"))]
    elif mood == "yum": o += [blush(), arc(L), arc(R), m(line("M-24 20q24 26 48 0", ink, 8), shape("M4 32q24 2 24 -10q8 20 -8 24q-14 2 -16 -14Z", "#F2727F", w=6, by=(-3, -3)))]
    elif mood == "sweat": o += [blush(34, .6), eye(L), eye(R), brow(L, 5), brow(R, -5), m(line("M-22 34q11 -12 22 0t22 0", ink, 8)), drop(R + 36, -34, 18, w=6)]
    else: raise ValueError(mood)
    return f'<g transform="translate({cx} {cy}) scale({s})">{"".join(o)}</g>'


# ---- Lettering -----------------------------------------------------------------
def _font(name):
    if name not in _loaded:
        font = TTFont(os.path.join(FONTS, name))
        _loaded[name] = (font, font.getGlyphSet(), font.getBestCmap(), font["head"].unitsPerEm)
    return _loaded[name]


def _for(text): return "Ethiopic-Black.ttf" if any("\u1200" <= c <= "\u137f" for c in text) else "Nunito-Black.ttf"


def width(text, size, track=0):
    _, glyphs, cmap, em = _font(_for(text))
    return sum(glyphs[cmap[ord(c)]].width * size / em + track for c in text) - track


def outline(text, cx, y, size, track=0, bend=0):
    """Text as one path, centred on cx with its baseline at y. `bend` arches it, in pixels at the middle."""
    _, glyphs, cmap, em = _font(_for(text))
    k, total = size / em, width(text, size, track)
    x, parts = cx - total / 2, []
    for c in text:
        glyph = glyphs[cmap[ord(c)]]
        w = glyph.width * k
        t = ((x + w / 2) - cx) / (total / 2 or 1)
        dy, a = bend * (t * t), math.atan2(2 * bend * t, total / 2 or 1) if bend else 0
        pen = SVGPathPen(glyphs, lambda v: f"{v:.1f}")
        ca, sa = math.cos(a) * k, math.sin(a) * k
        mx, my = x + w / 2, y + dy
        ox, oy = mx - (w / 2) * math.cos(a), my - (w / 2) * math.sin(a)
        glyph.draw(TransformPen(pen, (ca, sa, sa, -ca, ox, oy)))
        parts.append(pen.getCommands())
        x += w + track
    return "".join(parts)


def words(text, cx, y, size, fill=RED, ink=INK, rim=None, w=None, track=4, bend=0, shade=True):
    """Bold lettering with an outline, a thicker coloured rim behind it and a lit top half."""
    w = size * .12 if w is None else w
    d = outline(text, cx, y, size, track, bend)
    out = []
    if rim: out.append(path(d, rim, rim, w * 2.6))
    out.append(path(d, ink, ink, w))
    out.append(plain(d, ink, f'transform="translate(0 {size * .055})"') + path(d, ink, ink, w, f'transform="translate(0 {size * .055})"'))
    if shade:
        i = uid("w")
        out.append(f'<linearGradient id="{i}" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="{light(fill, .3)}"/><stop offset=".52" stop-color="{fill}"/><stop offset="1" stop-color="{dark(fill, .16)}"/></linearGradient>')
        fill = f"url(#{i})"
    out.append(plain(d, fill))
    return "".join(out)


def fit(text, room, size, track=2):
    """The largest size up to `size` at which the text fits in `room`."""
    return min(size, size * room / max(1, width(text, size, track)))


def ribbon(text, cy=440, fill=RED, ink=CREAM, room=350, size=62, w=9):
    """A banner with folded ends across the sticker."""
    size = fit(text, room, size)
    half, h = max(120, width(text, size, 2) / 2 + 34), size * 1.42
    top, bottom = cy - h / 2, cy + h / 2
    fold = dark(fill, .38)
    ends = "".join(shape(poly((256 + s * (half - 22), top + 20), (256 + s * (half + 50), top + 20), (256 + s * (half + 26), cy + 20), (256 + s * (half + 50), bottom + 20), (256 + s * (half - 22), bottom + 20)), dark(fill, .16), w=w) +
                   plain(poly((256 + s * (half - 22), bottom), (256 + s * half, bottom), (256 + s * (half - 22), bottom + 20)), fold) for s in (-1, 1))
    return ends + shape(box(256 - half, top, half * 2, h, 12), fill, w=w, by=(0, -9)) + plain(outline(text, 256, cy + size * .29, size, 2), ink)


def bubble(d, fill=WHITE, w=9): return shape(d, fill, dark(fill, .08), w)


# ---- From drawing to sticker --------------------------------------------------
def render(content, size=512, border=11, shadow=True):
    """Draws at twice the size, centres it, and adds the white cut-out border and a soft shadow."""
    big = size * 2
    svg = f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="-128 -128 768 768">{content}</svg>'
    art = Image.open(io.BytesIO(bytes(resvg_py.svg_to_bytes(svg_string=svg, width=big * 3 // 2)))).convert("RGBA")
    art = art.crop(art.getchannel("A").getbbox())
    room = big - 2 * (border * 2 + 14)
    k = min(room / art.width, room / art.height)
    art = art.resize((max(1, round(art.width * k)), max(1, round(art.height * k))), Image.LANCZOS)
    page = Image.new("RGBA", (big, big))
    page.paste(art, ((big - art.width) // 2, (big - art.height) // 2 - 4))
    # The border follows the drawing: blur its silhouette, keep all that is close enough.
    solid = page.getchannel("A").point(lambda a: 255 if a > 60 else 0)
    r = border * 2
    grown = solid.filter(ImageFilter.GaussianBlur(r * .72)).point(lambda a: 255 if a > 14 else 0)
    grown = grown.filter(ImageFilter.GaussianBlur(5)).point(lambda a: max(0, min(255, (a - 96) * 4)))
    out = Image.new("RGBA", (big, big))
    if shadow:
        soft = ImageChops.offset(grown, 0, 7).filter(ImageFilter.GaussianBlur(7)).point(lambda a: int(a * .28))
        out.paste(Image.new("RGBA", (big, big), (40, 20, 10, 255)), (0, 0), soft)
        out.putalpha(soft)
    white = Image.new("RGBA", (big, big), (255, 255, 255, 255))
    white.putalpha(grown)
    out = Image.alpha_composite(Image.alpha_composite(out, white), page)
    return out.resize((size, size), Image.LANCZOS)


def registry(stickers):
    """A decorator that adds a drawing to `stickers`: file name, group, Amharic and English names, extra search words."""
    def sticker(file, group_, am, en, more=""):
        def add(draw):
            stickers.append((file, group_, am, en, more, draw))
            return draw
        return add
    return sticker
