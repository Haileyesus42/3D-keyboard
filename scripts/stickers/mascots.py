"""The two mascots: Buni the jebena (coffee pot) and Anbessa the lion cub."""
from kit import *

CLAY = "#B5653A"


def arm(d, color, w=25): return line(d, INK, w + 17) + line(d, color, w)
def hand(x, y, color, r=18): return shape(ell(x, y, r), color, by=(-3, -4), w=8)


def thumb(x, y, color, s=1.0):
    d = "M-22 -8Q-24 24 4 26H16Q30 26 28 12Q36 4 29 -5Q33 -15 22 -18H6Q14 -42 0 -48Q-12 -50 -11 -34Q-12 -20 -22 -8Z"
    return group(shape(d, color, by=(-4, -5), w=8), x, y, s, about=(0, 0))


def buni(mood="happy", arms="rest", hat=None, back="", front="", ring=True):
    """A round clay coffee pot with a straw stopper, on its woven ring."""
    c, a = CLAY, dark(CLAY, .1)
    o = [back]
    o.append(line("M284 150C362 132 414 196 384 292", INK, 44) + line("M284 150C362 132 414 196 384 292", c, 26) + line("M292 143C352 134 394 172 396 222", light(c, .28), 6))
    o.append(shape("M156 262C126 250 108 222 98 186L66 200C72 250 100 306 144 324Z", c))
    if ring: o.append(shape(box(160, 432, 192, 38, 19), STRAW, w=9, inside="".join(line(f"M{x} 428l22 46", dark(STRAW, .3), 5) for x in range(150, 352, 22))))
    poses = {
        "rest": ["M140 352Q104 372 110 408", "M372 352Q408 372 402 408"],
        "wave": ["M140 352Q104 372 110 408", "M370 344Q424 324 436 268"],
        "up": ["M142 340Q88 316 78 262", "M370 340Q424 316 434 262"],
        "hips": ["M138 348Q80 356 118 400", "M374 348Q432 356 394 400"],
        "cheeks": [], "hug": [], "none": [], "chin": ["M140 352Q104 372 110 408"], "thumb": ["M140 352Q104 372 110 408", "M370 350Q412 352 428 330"],
    }[arms]
    o += [arm(d, a) for d in poses]
    body = "M212 226C236 200 233 160 230 120H282C279 160 276 200 300 226C362 242 396 286 396 334C396 404 332 448 256 448C180 448 116 404 116 334C116 286 150 242 212 226Z"
    collar = tibeb(100, 226, 312, 30)
    o.append(shape(body, c, w=10, by=(-17, -13), shine=(168, 292, 15, 34, 28), inside=f'<g opacity=".96">{collar}</g>'))
    o.append(shape("M222 122Q216 92 240 88Q236 62 256 60Q276 62 272 88Q296 92 290 122Z", STRAW, w=9, by=(-7, -6), inside="".join(line(f"M{x} 56l-26 72M{x - 40} 56l26 72", dark(STRAW, .28), 4) for x in range(232, 312, 18))))
    o.append(face(256, 338, 1.05, mood))
    if arms == "wave": o.append(hand(438, 262, a, 19) + line("M470 232q14 14 14 34M462 210q30 20 34 58", INK, 7))
    if arms == "up": o.append(hand(76, 256, a) + hand(436, 256, a))
    if arms == "cheeks": o.append(hand(162, 392, a, 20) + hand(350, 392, a, 20))
    if arms == "chin": o.append(hand(300, 402, a, 20))
    if arms == "thumb": o.append(thumb(440, 316, a, 1.15))
    if arms == "hug": o.append(arm("M130 372Q176 432 236 410", a) + arm("M382 372Q336 432 276 410", a))
    if hat: o.append(hat)
    return "".join(o) + front


MANE, FUR = "#C8672B", "#F9BB55"


def anbessa(mood="happy", arms="rest", back="", front="", hold="", tail=True):
    """A lion cub: a big head, a scalloped mane and a small seated body."""
    o = [back]
    if tail: o.append(line("M330 430Q424 446 420 372", INK, 32) + line("M330 430Q424 446 420 372", FUR, 15) + shape(ell(420, 356, 23, 27), MANE, w=8, by=(-5, -5)))
    o.append(shape("M178 470Q158 372 214 344H298Q354 372 334 470Z", FUR, w=10))
    o.append(plain(ell(256, 424, 44, 48), CREAM))
    o += [shape(ell(x, 468, 36, 22), FUR, w=9, by=(-4, -6)) for x in (200, 312)]
    poses = {
        "rest": ["M196 386Q170 410 182 440", "M316 386Q342 410 330 440"], "wave": ["M196 386Q170 410 182 440", "M318 382Q386 382 408 318"],
        "up": ["M196 382Q126 380 104 316", "M316 382Q386 380 408 316"], "hold": [], "none": [], "cheeks": [], "chin": ["M196 386Q170 410 182 440"],
        "thumb": ["M196 386Q170 410 182 440", "M318 388Q366 396 392 372"],
        "strong": ["M200 384Q150 412 106 390Q84 372 100 326", "M312 384Q362 412 406 390Q428 372 412 326"], "palm": ["M196 386Q170 410 182 440"],
    }[arms]
    o += [arm(d, FUR, 27) for d in poses]
    bumps = "".join(plain(ell(round(256 + 142 * math.cos(math.radians(k)), 1), round(204 + 134 * math.sin(math.radians(k)), 1), 41), INK) for k in range(0, 360, 24))
    bumps += "".join(plain(ell(round(256 + 142 * math.cos(math.radians(k)), 1), round(204 + 134 * math.sin(math.radians(k)), 1), 32), MANE if k % 48 else light(MANE, .12)) for k in range(0, 360, 24))
    o.append(bumps + plain(ell(256, 204, 142, 134), MANE))
    o += [shape(ell(x, 96, 33), FUR, w=9, by=(-5, -5)) + plain(ell(x, 100, 16), PINK) for x in (156, 356)]
    o.append(shape(ell(256, 214, 124, 114), FUR, w=9, by=(-14, -12), shine=(186, 150, 14, 30, 38)))
    o.append(plain(ell(256, 262, 50, 34), CREAM))
    o.append(face(256, 218, 1.0, mood, gap=56))
    o.append(shape("M240 232Q256 224 272 232Q270 248 256 252Q242 248 240 232Z", "#7A3B22", w=0, by=(-2, -3)))
    if arms == "wave": o.append(hand(410, 308, FUR, 23) + line("M446 276q14 16 12 38M440 252q32 24 30 66", INK, 7))
    if arms == "up": o.append(hand(102, 306, FUR, 23) + hand(410, 306, FUR, 23))
    if arms == "cheeks": o.append(hand(160, 300, FUR, 24) + hand(352, 300, FUR, 24))
    if arms == "chin": o.append(arm("M318 392Q340 352 306 326", FUR, 27) + hand(300, 322, FUR, 22))
    if arms == "thumb": o.append(thumb(406, 352, FUR, 1.2))
    if arms == "strong": o.append("".join(plain(ell(x, 380, 24, 17), FUR) + line(f"M{x - 18} 366q18 -18 36 0", INK, 8) for x in (134, 378)) + hand(104, 316, FUR, 25) + hand(408, 316, FUR, 25))
    if arms == "palm": o.append(arm("M318 392Q396 330 344 226", FUR, 29) + shape("M352 246Q300 260 276 226Q268 208 284 202Q276 182 296 178Q298 160 318 168Q338 158 350 176Q376 190 372 220Q368 242 352 246Z", FUR, w=9, by=(-5, -6)) + line("M286 204q18 6 28 2M298 180q16 10 28 6", INK, 6))
    if arms == "hold": o.append(hold + hand(196, 408, FUR, 23) + hand(316, 408, FUR, 23))
    return "".join(o) + front
