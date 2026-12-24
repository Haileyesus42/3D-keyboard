"""Places, travel and culture."""
from props import *
from people import SOFT

STICKERS = []
sticker = registry(STICKERS)
ROCK = "#C1683F"
mini = lambda x, y, mood="happy", s=.62, ink=INK, cheeks=PINK: face(x, y, s, mood, ink, cheeks, 46)


def disc(sky="#BFE6F7", low="#8CCB7A", r=226, horizon=350, cx=256, cy=256, extra=""):
    """A round scene: sky above, land below; draw into it and close with `ring`."""
    i = uid("s")
    return i, f'<clipPath id="{i}"><circle cx="{cx}" cy="{cy}" r="{r}"/></clipPath><g clip-path="url(#{i})">' + plain(box(cx - r, cy - r, 2 * r, 2 * r), sky) + extra + plain(f"M{cx - r} {horizon}Q{cx} {horizon - 36} {cx + r} {horizon}V{cy + r}H{cx - r}Z", low)


def ring(color=GREEN, r=226, cx=256, cy=256): return "</g>" + path(ell(cx, cy, r), stroke=INK, w=24) + path(ell(cx, cy, r), stroke=color, w=9)


def mesob(mood=None):
    """The woven basket table with its pointed lid."""
    band = lambda y, h, c, d: "".join(plain(poly((x, y + h), (x + 19, y), (x + 38, y + h)), c if k % 2 else d) for k, x in enumerate(range(60, 460, 38)))
    lid = shape("M88 236Q120 96 236 62Q240 34 256 34Q272 34 276 62Q392 96 424 236Q256 280 88 236Z", STRAW, w=10, by=(-10, -8), inside=band(128, 34, GREEN, "#7A3DA0") + band(84, 26, RED, "#E0702B"))
    bowl = shape("M72 240Q256 290 440 240Q440 316 340 336H172Q72 316 72 240Z", STRAW, w=10, by=(-10, -8), inside=tibeb(60, 268, 400, 44, (RED, GREEN, "#7A3DA0"), "#FBE3A6"))
    foot = shape("M196 330H316L352 456Q256 486 160 456Z", STRAW, w=10, by=(-10, -8), inside=band(400, 44, GREEN, RED) + band(350, 28, "#7A3DA0", ORANGE))
    return foot + bowl + lid + (mini(256, 202, mood, .72) if mood else "")


@sticker("place_lalibela", "places", "ላሊበላ", "Lalibela", "ቤተ ጊዮርጊስ,church,ቤተክርስቲያን,ሀገር,country")
def _():
    cross = lambda s, dy=0: poly(*[(round(256 + x * s), round(208 + y * s * .62 + dy)) for x, y in ((-46, -150), (46, -150), (46, -46), (150, -46), (150, 46), (46, 46), (46, 150), (-46, 150), (-46, 46), (-150, 46), (-150, -46), (-46, -46))])
    pit = shape(poly((256, 40), (490, 226), (490, 330), (256, 500), (22, 330), (22, 226)), "#8E4A2C", w=10, by=(0, 0), inside=plain(poly((256, 66), (456, 232), (456, 336), (256, 476), (56, 336), (56, 232)), "#5B2A18"))
    depth = 118
    side = plain(cross(1.12, depth), dark(ROCK, .34)) + "".join(plain(poly(*pts), c) for pts, c in (
        (((88, 240), (204, 240), (204, 240 + depth), (88, 240 + depth)), dark(ROCK, .2)), (((308, 240), (424, 240), (424, 240 + depth), (308, 240 + depth)), dark(ROCK, .34)), (((204, 312), (308, 312), (308, 312 + depth), (204, 312 + depth)), ROCK)))
    windows = "".join(shape(f"M{x - 13} {y + 44}V{y + 14}Q{x - 13} {y} {x} {y}Q{x + 13} {y} {x + 13} {y + 14}V{y + 44}Z", "#3A1B12", w=5, by=(0, 0)) for x, y in ((146, 268), (366, 268), (236, 340), (276, 340)))
    edges = path(poly((88, 240), (204, 240), (204, 312), (308, 312), (308, 240), (424, 240), (424, 240 + depth), (308, 240 + depth), (308, 312 + depth), (204, 312 + depth), (204, 240 + depth), (88, 240 + depth)), w=9) + line(f"M204 312V{240 + depth}M308 312V{240 + depth}", INK, 8)
    top = shape(cross(1.12), "#E08A55", w=10, by=(-5, -6)) + path(cross(.84), stroke=dark(ROCK, .3), w=9) + path(cross(.55), stroke=dark(ROCK, .3), w=8)
    grass = "".join(line(f"M{x} {y}q-4 -16 -10 -20M{x} {y}q2 -18 8 -22", LEAF, 7) for x, y in ((60, 218), (452, 218), (126, 154), (390, 158)))
    return pit + side + windows + edges + top + grass + ribbon("ላሊበላ", 508, GREEN, room=260)


@sticker("place_fasil", "places", "ጎንደር", "Fasil Ghebbi, Gondar", "ፋሲለደስ,castle,ግንብ,ሀገር,country")
def _():
    stone, d = "#D8A66A", dark("#D8A66A", .25)
    bricks = "".join(line(f"M{x} {y}h26", d, 5) for x, y in ((130, 330), (210, 300), (300, 340), (350, 300), (170, 390), (330, 400), (120, 280), (380, 370)))
    battlement = lambda x, y, n, w=30: "".join(shape(box(x + k * (w + 13), y, w, 34, 3), stone, w=8, by=(-3, -3)) for k in range(n))
    tower = lambda x, y, h, w=84: shape(box(x, y, w, h, 4), stone, w=10, by=(-8, 0), inside=bricks) + shape(f"M{x - 8} {y + 6}Q{x + w / 2} {y - 88} {x + w + 8} {y + 6}Z", "#C98B4C", w=9, by=(-7, -5)) + line(f"M{x + w / 2} {y - 44}v-24", INK, 10) + shape(f"M{x + w / 2 - 14} {y + 74}v-26q14 -20 28 0v26Z", "#4A2A1A", w=6, by=(0, 0))
    keep = battlement(174, 118, 4) + shape(box(172, 146, 168, 130, 2), stone, w=10, by=(-8, 0), inside=bricks) + shape("M236 226v-34q20 -26 40 0v34Z", "#4A2A1A", w=6, by=(0, 0))
    return sun(408, 78, 44, 12) + keep + battlement(120, 228, 7, 28) + shape(box(118, 258, 278, 190, 2), stone, w=10, by=(-8, 0), inside=bricks) + tower(52, 206, 242) + tower(376, 206, 242) + shape("M210 448v-82q46 -62 92 0v82Z", "#6B3D22", w=9, by=(-5, -4), inside=line("M256 330V450", "#4A2A1A", 7)) + "".join(shape(f"M{x - 13} 330v-24q13 -18 26 0v24Z", "#4A2A1A", w=6, by=(0, 0)) for x in (172, 340)) + ribbon("ጎንደር", 484, RED, room=250)


@sticker("place_axum", "places", "አክሱም", "Axum obelisk", "ሐውልት,obelisk,stele,ኣኽሱም,ሀገር,country,ትግራይ")
def _():
    i, scene = disc("#FCE3B4", "#D9A55B", horizon=382, extra=sun(140, 160, 44, 12) + plain(poly((-10, 400), (110, 268), (210, 400)), "#C78B55") + plain(poly((290, 400), (420, 250), (540, 400)), "#B97B4A"))
    windows = "".join(shape(box(226, y, 60, 26, 3), "#6F675F", w=5, by=(0, 0)) + line(f"M236 {y + 13}H276", "#A79F96", 5) for y in range(120, 370, 44)) + "".join(line(f"M212 {y}H300", "#7F776F", 5) for y in range(110, 380, 44))
    stele = shape("M196 446L212 66Q214 20 256 18Q298 20 300 66L316 446Z", "#B3AAA0", w=10, by=(-9, -4), inside=windows + shape("M240 74q16 -26 32 0v18h-32Z", "#6F675F", w=5, by=(0, 0)))
    return scene + ring(ORANGE) + stele + shape(box(232, 392, 48, 54, 4), "#6F675F", w=7, by=(-3, -3)) + shape(box(150, 442, 212, 30, 6), "#9A9187", w=9, by=(-5, -6)) + ribbon("አክሱም", 496, GREEN, room=250)


@sticker("place_gojo", "places", "ጎጆ ቤት", "Home, a tukul", "ቤት,home,house,ሀገር ቤት,village,ገጠር")
def _():
    straw = "".join(line(f"M256 66L{x} 262", dark(STRAW, .28), 6) for x in range(70, 460, 34))
    tree = shape(box(420, 260, 26, 150, 8), BROWN, w=9) + shape("M360 270Q330 200 392 180Q400 126 452 140Q510 130 508 192Q540 240 492 268Q430 292 360 270Z", LEAF, w=10, by=(-8, -9))
    return group(tree, -28, -34, 1.12, 0, (440, 400)) + shape(ell(250, 446, 232, 38), "#8CCB7A", w=10, by=(0, -10)) + shape("M118 250H394V430Q256 462 118 430Z", "#C98A59", w=10, by=(-12, -4), inside="".join(line(f"M{x} 240V460", "#A86C41", 6) for x in range(130, 400, 26))) + shape("M212 446V336Q212 298 256 298Q300 298 300 336V446Q256 454 212 446Z", "#6B3D22", w=9, by=(-5, -5)) + shape("M256 50Q276 56 290 84L468 254Q476 278 446 278Q256 306 66 278Q36 278 44 254L222 84Q236 56 256 50Z", STRAW, "#C68A2C", 11, (-13, -9), inside=straw) + shape(ell(256, 60, 26, 20), "#C68A2C", w=8, by=(-3, -4)) + shape(ell(166, 356, 21), "#6B3D22", w=7, by=(0, 0)) + shape(ell(346, 356, 21), "#6B3D22", w=7, by=(0, 0)) + puff(300, -4, .9) + puff(340, -46, .66)


@sticker("place_nile", "places", "ጢስ አባይ", "Blue Nile Falls", "አባይ,Abay,waterfall,ፏፏቴ,ሀገር,country,ባሕር ዳር")
def _():
    i, scene = disc("#C8ECFA", "#5DB865", horizon=420, extra="".join(line(f"M{-20 + k * 13} 420A{276 - k * 13} {276 - k * 13} 0 0 1 {532 - k * 13} 420", c, 14) for k, c in enumerate((RED, ORANGE, YELLOW, GREEN, "#3C8DCB"))))
    cliff = plain("M20 218Q120 196 256 210T492 218V400H20Z", "#7A5A3E") + plain("M20 218Q120 196 256 210T492 218V240Q370 226 256 232T20 240Z", "#6CC06A")
    falls = "".join(plain(f"M{x} 220h{w}v178h-{w}Z", c) for x, w, c in ((92, 84, "#EAF8FD"), (196, 132, "#FFFFFF"), (350, 74, "#EAF8FD"))) + "".join(line(f"M{x} 236V{y}", "#8CD0EE", 7) for x, y in ((112, 372), (138, 340), (160, 380), (218, 360), (244, 384), (270, 340), (298, 372), (370, 350), (398, 380)))
    mist = "".join(plain(ell(x, y, r), "#F6FCFE") for x, y, r in ((70, 408, 34), (124, 396, 32), (180, 404, 36), (236, 392, 36), (296, 402, 38), (352, 396, 32), (410, 402, 36), (456, 410, 28)))
    return scene + cliff + falls + mist + plain("M20 416H492V500H20Z", "#4FA9D8") + line("M80 446h50M190 460h70M330 444h60", "#BDE6F7", 8) + ring("#3C8DCB") + ribbon("ጢስ አባይ", 494, "#2E86C1", room=280)


@sticker("place_simien", "places", "ሰሜን ተራሮች", "Simien Mountains", "ራስ ዳሽን,mountain,ተራራ,hiking,ሀገር,country")
def _():
    i, scene = disc("#FAD9C0", "#5F9E57", horizon=400, extra=sun(256, 170, 54, 14))
    peaks = shape(poly((-20, 420), (90, 190), (150, 270), (190, 230), (290, 420)), "#8E7FB8", w=8, by=(-14, 0)) + shape(poly((190, 420), (330, 160), (390, 250), (420, 220), (540, 420)), "#7566A5", w=8, by=(-14, 0)) + shape(poly((90, 430), (230, 236), (278, 300), (310, 270), (410, 430)), "#5C8F6B", w=8, by=(-14, 0))
    snow = plain(poly((330, 166), (306, 214), (326, 206), (338, 222), (352, 204), (362, 212)), WHITE) + plain(poly((90, 196), (70, 238), (88, 230), (100, 240), (116, 226)), WHITE)
    trees = "".join(shape(f"M{x} {y}l-22 46h44Z", GREEN, w=6, by=(-3, -3)) for x, y in ((100, 390), (150, 404), (390, 396), (342, 408), (430, 412)))
    return scene.replace("</clipPath><g", "</clipPath><g") + peaks + snow + plain("M20 418Q256 384 492 418V500H20Z", "#5F9E57") + trees + ring(GREEN) + ribbon("ሰሜን ተራሮች", 494, "#6A5AA0", room=330)


@sticker("place_erta", "places", "ኤርታ አሌ", "Erta Ale volcano", "ዳሎል,volcano,እሳተ ገሞራ,lava,hot,አፋር,ሀገር")
def _():
    lava = line("M206 232Q190 300 214 340Q226 380 196 440M306 232Q328 290 304 340Q300 380 330 440M256 236V330", "#FF9A2E", 20) + line("M206 232Q190 300 214 340Q226 380 196 440M306 232Q328 290 304 340Q300 380 330 440M256 236V330", "#FFD84A", 8)
    return flames(256, 214, 1.25) + "".join(shape(ell(x, y, r), ORANGE, w=6, by=(-2, -3)) for x, y, r in ((130, 96, 13), (384, 84, 15), (102, 176, 10), (420, 170, 11))) + shape("M178 206Q256 236 334 206Q378 350 474 452Q256 486 38 452Q134 350 178 206Z", "#5B4642", "#3E2E2C", 11, (-16, -6), inside=lava) + shape(ell(256, 210, 78, 22), "#FF9A2E", RED, 8, (0, -6)) + mini(256, 372, "roar", .82, "#1A0D0A", SOFT)


@sticker("place_taxi", "places", "ቦሌ ቦሌ!", "Minibus taxi", "ታክሲ,taxi,minibus,መንገድ,ሜክሲኮ,ፒያሳ,ride")
def _():
    blue = "#2D7FC1"
    body = "M58 150Q64 108 110 106H372Q414 108 432 150L470 262Q480 276 480 300V372Q480 392 458 392H54Q34 392 34 372V240Z"
    wins = "".join(shape(box(x, 140, w, 88, 12), "#CDEBFB", "#A8D8F0", 8, (-5, -5)) for x, w in ((76, 84), (174, 84), (272, 74))) + shape("M362 140H392Q404 140 410 154L438 228H362Z", "#CDEBFB", "#A8D8F0", 8, (-5, -5))
    wheel = lambda x: shape(ell(x, 392, 52), "#2F2B33", w=9, by=(-4, -4)) + shape(ell(x, 392, 25), "#C9CED6", w=7, by=(-3, -3))
    crew = group(line("M96 214L40 176", INK, 38) + line("M96 214L40 176", YELLOW, 21) + shape(ell(36, 172, 20), "#8A5232", w=8) + shape(ell(118, 176, 42, 40), "#8A5232", w=9, by=(-5, -5)) + face(116, 184, .42, "joy", "#260F08", SOFT, 48) + shape("M76 168Q78 130 118 130Q158 130 160 168Q118 150 76 168Z", RED, w=8, by=(-3, -3)), 0, 0)
    return shape(body, blue, w=11, by=(0, -8), inside=plain(box(20, 262, 480, 60), WHITE) + plain(box(20, 330, 480, 80), dark(blue, .12))) + wins + crew + shape(box(210, 82, 96, 30, 8), YELLOW, w=8, by=(-3, -4)) + plain(outline("ታክሲ", 258, 105, 24), INK) + shape(ell(452, 290, 17, 21), "#FFF2B0", w=7) + wheel(134) + wheel(384) + shape(box(24, 340, 40, 26, 8), RED, w=7) + words("ቦሌ ቦሌ!", 256, 528, 104, YELLOW, rim=RED)


@sticker("place_bajaj", "places", "ባጃጅ", "Bajaj", "tuk tuk,taxi,ride,መንገድ,ታክሲ")
def _():
    blue = "#2FA0C9"
    wheel = lambda x, r=46: shape(ell(x, 404, r), "#2F2B33", w=9, by=(-4, -4)) + shape(ell(x, 404, r * .45), "#C9CED6", w=7, by=(-3, -3))
    return wheel(148) + shape("M66 240V372Q66 396 92 396H414Q450 392 444 350Q436 300 398 282L372 150Q364 112 322 108H128Q80 112 72 160Z", blue, w=11, by=(-7, -8), inside=plain("M90 184H270V330H90Z", "#2A3A4A") + plain("M290 160H350L374 282H290Z", "#CDEBFB")) + shape("M56 168Q60 84 140 84H316Q378 86 390 168Q230 142 56 168Z", YELLOW, w=10, by=(-5, -7)) + shape(ell(200, 214, 44, 42), "#A9693F", w=9, by=(-5, -5)) + face(202, 222, .44, "cool", "#260F08", SOFT, 48) + shape(box(154, 262, 92, 72, 20), RED, w=9, by=(-5, -5)) + line("M236 290L316 262", INK, 30) + line("M236 290L316 262", RED, 14) + wheel(392) + shape(ell(430, 306, 18), "#FFF2B0", w=7) + line("M20 230H-24M24 290H-40M20 350H-16", INK, 10) + puff(16, 410, .8)


@sticker("place_flag", "places", "የኢትዮጵያ ሰንደቅ ዓላማ", "Ethiopian flag", "ኢትዮጵያ,Ethiopia,flag,ሰንደቅ,ባንዲራ,ሀገሬ")
def _():
    i = uid("f")
    d = "M92 92Q170 50 256 88T452 84V320Q360 356 270 322T92 328Z"
    rays5 = "".join(line(f"M{256 + 34 * math.cos(math.radians(a)):.1f} {208 + 34 * math.sin(math.radians(a)):.1f}L{256 + 52 * math.cos(math.radians(a)):.1f} {208 + 52 * math.sin(math.radians(a)):.1f}", YELLOW, 5) for a in range(-54, 306, 72))
    pent = path(star_d(256, 208, 44, 5, .382), stroke=YELLOW, w=6)
    waves = lambda y, c: plain(f"M60 {y}Q170 {y - 42} 256 {y - 4}T480 {y - 8}V500H60Z", c)
    return line("M84 60V478", INK, 27) + line("M84 60V478", BROWN, 12) + shape(ell(84, 52, 20), YELLOW, w=8, by=(-3, -4)) + f'<clipPath id="{i}"><path d="{d}"/></clipPath><g clip-path="url(#{i})">' + plain(box(60, 20, 440, 400), "#078930") + waves(170, "#FCDD09") + waves(250, "#DA121A") + plain("M170 40Q210 200 176 380H210Q240 200 200 40Z", INK, 'opacity=".07"') + plain("M340 40Q380 200 340 380H374Q410 200 370 40Z", INK, 'opacity=".07"') + "</g>" + path(d, w=11) + plain(ell(256, 208, 62), "#0F47AF") + pent + rays5


@sticker("place_fidel", "places", "ሀ ሁ ሂ ሃ", "The Fidel alphabet", "ፊደል,fidel,alphabet,letters,school,ትምህርት,ግዕዝ")
def _():
    rows = "".join(plain(outline(t, 256, y, 74, 12), c) for t, y, c in (("ሀሁሂሃ", 196, WHITE), ("ለሉሊላ", 282, YELLOW), ("ሐሑሒሓ", 368, "#9BE3B4")))
    return shape(box(52, 96, 408, 312, 18), "#A8693A", w=11, by=(-6, -7)) + shape(box(78, 122, 356, 260, 8), "#2D5D4B", w=8, by=(-5, -5)) + rows + line("M130 410L92 486M382 410L420 486", INK, 27) + line("M130 410L92 486M382 410L420 486", "#A8693A", 12) + shape(box(196, 402, 120, 20, 6), "#A8693A", w=7) + plain(box(214, 394, 40, 11, 4), WHITE) + sparkle(456, 76, 32) + sparkle(56, 72, 24)


@sticker("place_sunshine", "places", "የ13 ወር ፀጋ", "13 months of sunshine", "ኢትዮጵያ,Ethiopia,sun,ፀሐይ,calendar,ሀገሬ")
def _(): return sun(256, 220, 150, 18) + face(256, 232, 1.5, "joy") + ribbon("የ13 ወር ፀጋ", 478, GREEN, room=340)


@sticker("culture_mesob", "places", "መሶብ", "Mesob", "ምግብ,food,ባህል,culture,basket")
def _(): return mesob("happy")


@sticker("culture_kemis", "places", "የሀበሻ ቀሚስ", "Habesha kemis", "ቀሚስ,dress,ባህል,culture,ልብስ,clothes")
def _():
    hanger = line("M256 92V70Q256 44 280 44M256 92L150 146M256 92L362 146", INK, 22) + line("M256 92V70Q256 44 280 44M256 92L150 146M256 92L362 146", "#C9CED6", 8)
    d = "M196 110Q256 150 316 110L392 150L430 266L374 286L352 232L404 456Q256 492 108 456L160 232L138 286L82 266L120 150Z"
    return hanger + shape(d, "#FFFDF6", "#E3D8C4", 11, (-13, -6), inside=f'<g transform="rotate(90 256 290)">{tibeb(110, 262, 340, 56)}</g>' + tibeb(90, 404, 340, 46)) + tibeb_edge() + sparkle(442, 96, 30) + sparkle(70, 120, 24)


def tibeb_edge(): return line("M196 112Q256 152 316 112", RED, 9)


@sticker("culture_krar", "places", "ክራር", "Krar", "ሙዚቃ,music,instrument,ባህል,culture,ዘፈን")
def _():
    strings = "".join(line(f"M{256 + k * 9} 330L{256 + k * 30} 92", "#F6E7B8", 5) for k in range(-3, 4))
    return line("M176 330L134 78M336 330L378 78", INK, 38) + line("M176 330L134 78M336 330L378 78", BROWN, 21) + line("M92 88H420", INK, 40) + line("M92 88H420", "#A8693A", 23) + "".join(shape(box(256 + k * 40 - 9, 66, 18, 44, 6), YELLOW, w=6) for k in range(-3, 4)) + shape(ell(256, 356, 142, 112), "#A8693A", w=11, by=(-12, -11), inside=tibeb(100, 414, 320, 34)) + shape(ell(256, 346, 100, 74), "#EBCB98", w=8, by=(-6, -6)) + strings + mini(256, 356, "joy", .74) + note(452, 200, 1.3, RED) + note(56, 240, 1.1, GREEN)


@sticker("culture_masinqo", "places", "መሰንቆ", "Masinqo", "ሙዚቃ,music,instrument,azmari,አዝማሪ,ባህል")
def _():
    bow = line("M300 452Q470 330 404 150", INK, 24) + line("M300 452Q470 330 404 150", BROWN, 10) + line("M300 452L404 150", "#F0E6D2", 6)
    return group(line("M256 300V30", INK, 40) + line("M256 300V30", "#A8693A", 23) + line("M222 62H296", INK, 28) + line("M222 62H296", BROWN, 12) + shape(poly((256, 214), (376, 334), (256, 454), (136, 334)), "#C98A4F", w=11, by=(-12, -10), inside=path(poly((256, 246), (344, 334), (256, 422), (168, 334)), stroke="#8A5232", w=7)) + line("M256 420V60", "#FFF6E0", 6) + mini(256, 334, "joy", .72), angle=-10) + group(bow, 24, 0) + note(84, 150, 1.3, RED) + note(56, 330, 1.0, GREEN)


@sticker("culture_kebero", "places", "ከበሮ", "Kebero drum", "ሙዚቃ,music,drum,ባህል,ቤተክርስቲያን")
def _():
    lace = "".join(line(f"M{118 + k * 46} 170L{141 + k * 46} 398L{164 + k * 46} 170", "#F4E3BC", 7) for k in range(6))
    return line("M88 210Q-10 300 118 404", INK, 25) + line("M88 210Q-10 300 118 404", RED, 11) + shape("M86 160Q256 206 426 160L372 408Q256 440 140 408Z", RED, w=11, by=(-13, -5), inside=lace + plain(box(80, 330, 360, 14), YELLOW) + plain(box(80, 344, 360, 14), GREEN)) + shape(ell(256, 152, 172, 50), "#F1DDB4", w=11, by=(0, -9)) + path(ell(256, 150, 128, 32), stroke="#CDB283", w=6) + line("M150 74L132 40M256 62V22M362 74L380 40", INK, 10) + mini(256, 270, "laugh", .92, "#260F08", "#FFB3A0")


@sticker("culture_cherries", "places", "የቡና ፍሬ", "Coffee cherries", "ቡና,coffee,buna,ከፋ,farm,ጅማ")
def _():
    big = lambda x, y, s, a: group(shape("M0 0Q-86 -60 -40 -190Q-10 -230 0 -240Q10 -230 40 -190Q86 -60 0 0Z", LEAF, w=10, by=(-8, -7)) + line("M0 -14V-206M0 -60l-34 -28M0 -60l34 -28M0 -112l-34 -28M0 -112l34 -28", dark(LEAF, .34), 6), x, y, s, a, (0, 0))
    cherry = lambda x, y, r, c, m=None: shape(ell(x, y, r), c, w=9, by=(-r * .14, -r * .14), shine=(x - r * .42, y - r * .46, r * .12, r * .24, 40)) + (mini(x, y + 6, m, r / 78) if m else "")
    return big(256, 300, 1.05, -58) + big(256, 300, 1.05, 58) + big(256, 280, 1.0, 0) + cherry(166, 330, 58, "#C8262B", "happy") + cherry(346, 330, 58, "#E0492E", "joy") + cherry(256, 392, 66, RED, "love") + cherry(256, 276, 40, "#7DB44A")


@sticker("culture_acacia", "places", "ግራር", "Acacia at sunset", "sunset,ዛፍ,tree,ምሽት,evening,safari")
def _():
    i, scene = disc("#F9A65A", "#7A4326", horizon=404, extra=plain(ell(256, 256, 226), "#F9A65A") + plain(box(20, 20, 480, 150), "#F2785C") + plain(ell(300, 300, 96), "#FFE08A"))
    tree = line("M236 420Q250 330 226 270M232 330Q268 286 312 256M230 300Q190 270 168 250", INK, 21) + plain("M74 246Q88 196 160 198Q190 158 262 168Q330 150 372 190Q438 190 446 236Q400 262 330 250Q260 268 200 252Q130 270 74 246Z", INK)
    birds = line("M118 130q14 -14 26 0q14 -14 26 0M360 108q11 -11 21 0q11 -11 21 0", INK, 7)
    return scene + tree + birds + ring(ORANGE)


@sticker("culture_cross", "places", "የላሊበላ መስቀል", "Ethiopian cross", "መስቀል,cross,faith,እምነት,ኦርቶዶክስ,church")
def _():
    arm_ = "M256 250L214 178Q168 168 176 120Q216 126 226 96Q226 58 256 34Q286 58 286 96Q296 126 336 120Q344 168 298 178Z"
    cross = "".join(f'<g transform="rotate({a} 256 230)">' + shape(arm_, GOLD, "#C98518", 9, (-5, -5)) + shape(ell(256, 110, 13), "#7A4A12", w=5, by=(0, 0)) + shape(poly((256, 134), (270, 154), (256, 174), (242, 154)), "#7A4A12", w=5, by=(0, 0)) + "</g>" for a in (0, 90, 270, 180))
    return rays(256, 230, 170, 300, 20, "#FCE3A0") + shape("M238 380h36v92q-18 14 -36 0Z", GOLD, "#C98518", 9, (-5, 0)) + shape(box(222, 396, 68, 22, 8), GOLD, "#C98518", 8) + cross + shape(ell(256, 230, 48), GOLD, "#C98518", 9, (-6, -6)) + path(poly((256, 200), (286, 230), (256, 260), (226, 230)), fill=RED, w=7)
