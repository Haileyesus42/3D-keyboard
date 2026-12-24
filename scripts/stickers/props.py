"""Things the characters wear, hold and stand in front of."""
from kit import *


def rays(cx=256, cy=256, inner=120, outer=300, n=16, color=YELLOW, turn=0):
    out = []
    for k in range(n):
        a, b = math.radians(turn + 360 / n * k), math.radians(turn + 360 / n * (k + .5))
        out.append(plain(poly((round(cx + inner * math.cos(a), 1), round(cy + inner * math.sin(a), 1)), (round(cx + outer * math.cos(a), 1), round(cy + outer * math.sin(a), 1)),
                              (round(cx + outer * math.cos(b), 1), round(cy + outer * math.sin(b), 1)), (round(cx + inner * math.cos(b), 1), round(cy + inner * math.sin(b), 1))), color))
    return "".join(out)


def sun(cx, cy, r, points=14, fill=YELLOW, w=9):
    return shape(star_d(cx, cy, r * 1.42, points, .76), ORANGE, w=w, by=(-4, -5)) + shape(ell(cx, cy, r), fill, w=0, by=(-r * .1, -r * .1), shine=(cx - r * .4, cy - r * .45, r * .12, r * .26, 45))


def moon(cx, cy, r, fill=YELLOW, w=9):
    return shape(f"M{cx + r * .35} {cy - r}A{r} {r} 0 1 0 {cx + r * .95} {cy + r * .42}A{r * .84} {r * .84} 0 0 1 {cx + r * .35} {cy - r}Z", fill, w=w, by=(-6, -8))


def cloud(cx, cy, s=1.0, fill=WHITE, w=9):
    return group(shape("M-70 34H62Q96 32 94 2Q92 -26 62 -26Q56 -66 14 -64Q-18 -64 -30 -34Q-66 -44 -82 -14Q-96 22 -70 34Z", fill, dark(fill, .1), w), cx, cy, s, about=(0, 0))


def puff(cx, cy, s=1.0, turn=0, fill="#F4F0EA"):
    return group(shape("M-34 10Q-44 -14 -18 -18Q-10 -40 12 -30Q36 -34 34 -8Q46 14 20 20Q2 34 -12 20Q-28 26 -34 10Z", fill, dark(fill, .12), 7), cx, cy, s, turn, (0, 0))


def party_hat(cx, base, s=1.0, turn=0, a=GREEN, b=YELLOW, c=RED):
    d = "M-52 0Q0 18 52 0L4 -120Q0 -128 -4 -120Z"
    stripes = "".join(line(f"M-70 {y}L70 {y - 44}", col, 17) for y, col in ((4, b), (-40, c), (-84, b)))
    return group(shape(d, a, w=9, by=(-5, -4), inside=stripes) + shape(star_d(0, -126, 26), YELLOW, w=7, by=(-2, -3)), cx, base, s, turn, (0, 0))


def crown(cx, base, s=1.0, turn=0):
    d = "M-66 0L-78 -70L-38 -40L0 -92L38 -40L78 -70L66 0Q0 16 -66 0Z"
    gems = "".join(shape(ell(x, y, r), c, w=5, by=(-2, -2)) for x, y, r, c in ((-78, -74, 9, RED), (0, -96, 11, GREEN), (78, -74, 9, RED)))
    return group(shape(d, YELLOW, "#E09A1F", 9, (-6, -7)) + shape(ell(0, -22, 13, 14), RED, w=6, by=(-2, -3)) + shape(ell(-38, -18, 8), "#3FA7DE", w=5, by=(-1, -2)) + shape(ell(38, -18, 8), "#3FA7DE", w=5, by=(-1, -2)) + gems, cx, base, s, turn, (0, 0))


def cap(cx, base, s=1.0, turn=0):
    """A graduation cap."""
    return group(shape("M-58 -30V14Q0 44 58 14V-30Z", "#2F3650", w=9) + shape(poly((0, -84), (118, -40), (0, 6), (-118, -40)), "#3E4870", w=9, by=(0, -7)) + line("M0 -40L84 -26V22", YELLOW, 8) + shape("M74 18h20l6 38h-32Z", YELLOW, w=6, by=(-2, -2)), cx, base, s, turn, (0, 0))


def nightcap(cx, base, s=1.0):
    return group(shape("M-62 4Q-70 -80 10 -104Q84 -116 118 -30Q92 -60 58 -52Q64 -22 62 4Z", "#5B7FD1", w=9, inside="".join(line(f"M{x} 30L{x + 70} -120", "#8FB0EE", 13) for x in (-90, -44, 2, 48))) + shape(box(-74, -14, 148, 34, 17), WHITE, w=9, by=(-2, -5)) + shape(ell(120, -20, 21), WHITE, w=8, by=(-3, -4)), cx, base, s, about=(0, 0))


def sini(cx, cy, s=1.0, full=True, band=True):
    """The small coffee cup without a handle, on its saucer."""
    cup = "M-62 -42H62Q58 34 26 44H-26Q-58 34 -62 -42Z"
    rim = shape(ell(0, -42, 62, 17), COFFEE if full else CREAM, "#3A1B0C" if full else None, 8, (0, 5))
    pattern = tibeb(-80, -12, 160, 24) if band else ""
    return group(shape(ell(0, 48, 88, 19), WHITE, w=9, by=(0, -7)) + shape(cup, WHITE, "#DCE3E6", 9, (-9, -4), inside=pattern) + rim, cx, cy, s, about=(0, 0))


def mug(cx, cy, s=1.0, fill=RED):
    return group(line("M56 -22Q104 -30 98 10Q92 40 46 36", INK, 30) + line("M56 -22Q104 -30 98 10Q92 40 46 36", fill, 13) + shape("M-64 -50H64V40Q64 66 38 66H-38Q-64 66 -64 40Z", fill, w=9, by=(-9, -5)) + shape(ell(0, -50, 64, 17), COFFEE, "#3A1B0C", 8, (0, 5)), cx, cy, s, about=(0, 0))


def gift(cx, cy, s=1.0, fill=RED, tie=YELLOW):
    return group(shape(box(-78, -40, 156, 118, 12), fill, w=9, by=(-9, -8), inside=plain(box(-15, -60, 30, 160), tie)) + shape(box(-90, -64, 180, 44, 10), light(fill, .12), w=9, by=(-6, -7), inside=plain(box(-15, -70, 30, 60), light(tie, .2))) +
                 shape("M0 -66Q-60 -70 -62 -104Q-56 -136 -24 -118Q-4 -104 0 -66Z", tie, w=8, by=(-4, -4)) + shape("M0 -66Q60 -70 62 -104Q56 -136 24 -118Q4 -104 0 -66Z", tie, w=8, by=(-4, -4)) + shape(ell(0, -68, 15, 13), tie, w=7, by=(-2, -3)), cx, cy, s, about=(0, 0))


def ball(cx, cy, r, turn=0):
    """A football with one centre patch and five around it."""
    i, out = uid("b"), []
    ring = lambda q, a: (round(q * math.cos(math.radians(a)), 2), round(q * math.sin(math.radians(a)), 2))
    out.append(plain(poly(*[ring(.36, -90 + 72 * k) for k in range(5)]), INK))
    for k in range(5):
        a = -90 + 72 * k
        out.append(plain(poly(ring(.72, a), ring(.86, a - 21), ring(1.2, a - 18), ring(1.2, a + 18), ring(.86, a + 21)), INK))
        (x1, y1), (x2, y2) = ring(.36, a), ring(.72, a)
        out.append(line(f"M{x1} {y1}L{x2} {y2}", INK, .07))
        (x1, y1), (x2, y2) = ring(.86, a + 21), ring(.86, a + 51)
        out.append(line(f"M{x1} {y1}L{x2} {y2}", INK, .07))
    return (f'<clipPath id="{i}"><circle cx="{cx}" cy="{cy}" r="{r}"/></clipPath>' + shape(ell(cx, cy, r), WHITE, "#D5DADF", 0, (-r * .12, -r * .13)) +
            f'<g clip-path="url(#{i})"><g transform="translate({cx} {cy}) rotate({turn}) scale({r})">{"".join(out)}</g></g>' + path(ell(cx, cy, r), w=max(7, r * .1)))


def flower(cx, cy, r, petals=8, fill=YELLOW, core=BROWN, w=7, turn=0):
    """The Meskel daisy, unless given other colours."""
    leaf = f"M0 0Q{-r * .42} {-r * .5} 0 {-r}Q{r * .42} {-r * .5} 0 0Z"
    out = "".join(f'<g transform="translate({cx} {cy}) rotate({turn + 360 / petals * k})">' + shape(leaf, fill, w=w, by=(-r * .06, -r * .05)) + "</g>" for k in range(petals))
    return out + shape(ell(cx, cy, r * .28), core, w=w, by=(-r * .05, -r * .05))


def stem(x1, y1, x2, y2, bend=0, w=9, color=LEAF):
    mx, my = (x1 + x2) / 2 + bend, (y1 + y2) / 2
    return line(f"M{x1} {y1}Q{mx} {my} {x2} {y2}", INK, w + 13) + line(f"M{x1} {y1}Q{mx} {my} {x2} {y2}", color, w)


def leaf(x, y, s=1.0, turn=0, fill=LEAF):
    return group(shape("M0 0Q-26 -34 0 -78Q30 -36 0 0Z", fill, w=7, by=(-4, -4)) + line("M0 -10V-52", dark(fill, .3), 5), x, y, s, turn, (0, 0))


def bouquet(cx, cy, s=1.0, paper=CREAM, colors=(YELLOW, YELLOW, YELLOW), core=BROWN):
    spots = [(-52, -66, 38), (52, -66, 38), (0, -104, 44), (-24, -40, 32), (28, -38, 32)]
    out = [leaf(-60, -8, .9, -48), leaf(60, -8, .9, 48), leaf(-84, -56, .7, -62), leaf(84, -56, .7, 62)]
    out += [flower(x, y, r, 8, colors[k % len(colors)], core, 6, k * 17) for k, (x, y, r) in enumerate(spots)]
    out += [shape("M-66 -22Q0 24 66 -22L26 100H-26Z", paper, w=9, inside=line("M-20 6L-4 110M24 4L6 110", dark(paper, .2), 6)), shape("M-32 52Q0 66 32 52L28 76Q0 88 -28 76Z", RED, w=7, by=(-2, -4))]
    return group("".join(out), cx, cy, s, about=(0, 0))


def phone(cx, cy, s=1.0, turn=0, screen="#7FD0F5", content=""):
    return group(shape(box(-46, -86, 92, 172, 18), "#3A3F55", w=8, by=(-4, -4)) + plain(box(-35, -68, 70, 128, 6), screen) + content + f'<circle cx="0" cy="72" r="6" fill="#8990A8"/>', cx, cy, s, turn, (0, 0))


def umbrella(cx, top, s=1.0, a=RED, b=YELLOW):
    d = "M-190 96Q-176 -22 0 -30Q176 -22 190 96Q160 66 126 96Q94 66 62 96Q32 66 0 96Q-32 66 -62 96Q-94 66 -126 96Q-160 66 -190 96Z"
    stripes = plain("M-126 110Q-100 -10 0 -34Q-50 10 -62 110Z", b) + plain("M126 110Q100 -10 0 -34Q50 10 62 110Z", b)
    ribs = line("M-126 96Q-106 0 0 -30M-62 96Q-52 10 0 -30M0 96V-30M62 96Q52 10 0 -30M126 96Q106 0 0 -30", INK, 6)
    return group(line("M0 -30V-54", INK, 14) + shape(d, a, w=10, by=(-6, -8), inside=stripes) + ribs + path(d, w=10), cx, top, s, about=(0, 0))


def birr(cx, cy, s=1.0, turn=0, fill="#7CC58A", mark="ብር"):
    return group(shape(box(-92, -50, 184, 100, 12), fill, w=8, by=(-6, -6)) + path(box(-76, -36, 152, 72, 8), w=5, stroke=dark(fill, .3)) + shape(ell(0, 0, 29), light(fill, .45), w=5, stroke=dark(fill, .3)) + plain(outline(mark, 0, 12, 34, 0), dark(fill, .55)) + "".join(f'<circle cx="{x}" cy="{y}" r="7" fill="{dark(fill, .3)}"/>' for x, y in ((-58, -20), (58, 20))), cx, cy, s, turn, (0, 0))


def book(cx, cy, s=1.0, fill="#3FA7DE"):
    lines = "".join(line(f"M{x} {y}h52", "#B9A58C", 6) for x in (-76, 24) for y in (-30, -10, 10))
    return group(shape("M-104 -52Q-50 -66 0 -44Q50 -66 104 -52V52Q50 38 0 58Q-50 38 -104 52Z", fill, w=9, by=(0, -6)) + shape("M-92 -60Q-44 -72 0 -50V44Q-44 26 -92 38Z", CREAM, w=7, by=(-3, -3)) + shape("M92 -60Q44 -72 0 -50V44Q44 26 92 38Z", CREAM, w=7, by=(-3, -3)) + lines, cx, cy, s, about=(0, 0))


def trophy(cx, cy, s=1.0):
    handles = line("M-58 -70Q-116 -74 -100 -24Q-88 10 -44 12M58 -70Q116 -74 100 -24Q88 10 44 12", INK, 30) + line("M-58 -70Q-116 -74 -100 -24Q-88 10 -44 12M58 -70Q116 -74 100 -24Q88 10 44 12", GOLD, 13)
    return group(handles + shape("M-16 36h32v34h-32Z", GOLD, w=9) + shape(box(-54, 66, 108, 38, 8), BROWN, w=9) + shape("M-66 -96H66Q70 38 0 46Q-70 38 -66 -96Z", YELLOW, "#E09A1F", 9, (-10, -4), (-36, -50, 9, 30, 6)) + star(0, -34, 28, "#FFF1B8", 6), cx, cy, s, about=(0, 0))


def flames(cx, base, s=1.0):
    return group(shape("M-64 0Q-104 -60 -52 -116Q-48 -84 -30 -76Q-36 -150 18 -190Q14 -140 48 -110Q60 -124 58 -146Q108 -80 62 0Z", ORANGE, "#DB5A1E", 9, (-6, -8)) + plain("M-34 -2Q-54 -46 -18 -78Q-14 -54 4 -48Q8 -84 28 -100Q30 -70 42 -54Q54 -26 34 -2Z", YELLOW), cx, base, s, about=(0, 0))


def bang(x, y, s=1.0, color=RED, mark="!"): return words(mark, x, y, 120 * s, color, rim=WHITE)
