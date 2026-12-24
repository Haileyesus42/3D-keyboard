"""Food and drink."""
from props import *
from people import SOFT

STICKERS = []
sticker = registry(STICKERS)
CLAYPOT = "#5B3A2E"
mini = lambda x, y, mood="happy", s=.62, ink=INK, cheeks=PINK: face(x, y, s, mood, ink, cheeks, 46)


def steams(cx, y, n=3, gap=54, h=64, color="#D9CBBE"): return "".join(steam(cx + (k - (n - 1) / 2) * gap, y, h, color, 12) for k in range(n))


def dish(cx, cy, rx, ry, deep, fill, food, w=10):
    """An open bowl seen from slightly above."""
    body = f"M{cx - rx} {cy}Q{cx - rx * .86} {cy + deep} {cx - rx * .42} {cy + deep}H{cx + rx * .42}Q{cx + rx * .86} {cy + deep} {cx + rx} {cy}Z"
    return shape(body, fill, w=w, by=(-12, -6)) + shape(ell(cx, cy, rx, ry), light(fill, .16), w=w, by=(0, -5)) + shape(ell(cx, cy + 3, rx * .86, ry * .76), food, w=7, by=(-6, -5))


def egg(x, y, s=1.0, turn=0): return group(shape("M0 -34Q26 -30 26 4Q24 32 0 32Q-24 32 -26 4Q-26 -30 0 -34Z", "#FFF9EE", "#E7D9C3", 7, (-4, -5)), x, y, s, turn, (0, 0))


def drumstick(x, y, s=1.0, turn=0):
    return group(line("M30 30L62 62", INK, 27) + line("M30 30L62 62", "#FFF3DF", 12) + shape(ell(66, 56, 11), "#FFF3DF", w=7) + shape(ell(56, 68, 11), "#FFF3DF", w=7) + shape("M-44 -40Q-8 -66 26 -28Q50 4 36 34Q8 48 -22 26Q-58 -4 -44 -40Z", "#B5432E", w=8, by=(-6, -7), shine=(-16, -24, 8, 18, 50)), x, y, s, turn, (0, 0))


def pores(cx, cy, rx, ry, seed=2, n=70, color="#B08D68"):
    import random
    rnd, out = random.Random(seed), []
    while len(out) < n:
        a, q = rnd.uniform(0, 6.283), math.sqrt(rnd.random()) * .93
        out.append(f'<ellipse cx="{cx + rx * q * math.cos(a):.0f}" cy="{cy + ry * q * math.sin(a):.0f}" rx="{rnd.uniform(2.5, 5):.1f}" ry="{rnd.uniform(2, 3.6):.1f}" fill="{color}"/>')
    return "".join(out)


@sticker("food_beyaynetu", "food", "በያይነቱ", "Injera platter", "እንጀራ,injera,ምግብ,food,ጾም,fasting")
def _():
    o = [shape(ell(256, 330, 232, 128), RED, w=10, by=(0, -16), inside="".join(plain(poly((256, 330), *[(round(256 + 300 * math.cos(math.radians(a))), round(330 + 170 * math.sin(math.radians(a)))) for a in (k, k + 9)]), (YELLOW, GREEN)[k // 20 % 2]) for k in range(0, 360, 20)))]
    o.append(shape(ell(256, 310, 200, 104), "#DDC3A1", "#C6A67F", 9, (-6, -8), inside=pores(256, 310, 200, 104)))
    for x, y, rx, ry, c in ((256, 296, 48, 27, "#B23A22"), (160, 286, 42, 23, "#F2B632"), (352, 286, 42, 23, "#4E9A46"), (190, 346, 44, 24, "#8E4A24"), (322, 346, 44, 24, "#E8872B"), (256, 240, 40, 20, "#C2476F"), (256, 372, 38, 20, "#FBF4E4")):
        o.append(shape(f"M{x - rx} {y + 4}Q{x - rx * .9} {y - ry * 1.5} {x - rx * .2} {y - ry * 1.35}Q{x + rx * .5} {y - ry * 1.8} {x + rx} {y + 4}Q{x + rx * .5} {y + ry} {x} {y + ry}Q{x - rx * .6} {y + ry} {x - rx} {y + 4}Z", c, w=7, by=(-5, -5)))
    o += [group(shape(box(-62, -17, 124, 34, 17), "#DDC3A1", "#C6A67F", 8, (-4, -5), inside=pores(0, 0, 60, 15, 5, 14)) + line("M46 -4q8 4 0 10", dark("#DDC3A1", .4), 5), x, y, 1, a, (0, 0)) for x, y, a in ((84, 420, 24), (428, 420, -24))]
    return "".join(o) + steams(256, 176, 3, 80, 66)


@sticker("food_dorowot", "food", "ዶሮ ወጥ", "Doro wot", "ምግብ,food,chicken,egg,በዓል")
def _(): return dish(256, 270, 206, 74, 172, CLAYPOT, "#B5311D") + drumstick(196, 236, 1.24, -8) + egg(306, 246, 1.25, 14) + egg(362, 262, 1.0, 30) + steams(256, 136) + mini(256, 372, "joy", .78, "#1E0D08", SOFT)


@sticker("food_kitfo", "food", "ክትፎ", "Kitfo", "ምግብ,food,ሥጋ,meat,ጉራጌ,gurage")
def _():
    mound = lambda x, y, rx, h, c: shape(f"M{x - rx} {y}Q{x - rx * .86} {y - h} {x - rx * .2} {y - h * .94}Q{x + rx * .6} {y - h * 1.12} {x + rx} {y}Q{x} {y + h * .42} {x - rx} {y}Z", c, w=8, by=(-7, -6))
    bits = "".join(plain(ell(x, y, 6, 4), "#8F2C1D") for x, y in ((214, 212), (244, 196), (274, 214), (230, 236), (300, 232), (260, 240)))
    return shape(ell(256, 330, 222, 96), "#A8693A", w=10, by=(0, -18)) + shape(ell(256, 304, 190, 74), "#C48A55", w=8, by=(0, -5)) + mound(256, 290, 96, 100, "#C0432C") + bits + mound(142, 312, 58, 56, "#FBF6E9") + mound(370, 312, 58, 56, "#4E9A46") + group(shape(poly((-60, 0), (0, -26), (60, 0), (0, 26)), "#EFE0BE", w=8, by=(-4, -5)), 256, 348, 1, 0, (0, 0)) + steams(256, 158, 2, 70)


@sticker("food_tibs", "food", "ጥብስ", "Sizzling tibs", "ምግብ,food,ሥጋ,meat,ሸክላ")
def _():
    fire = flames(188, 440, .52) + flames(256, 446, .62) + flames(324, 440, .52)
    stove = shape("M118 336H394L362 470H150Z", "#A5502F", w=10, inside=shape("M186 470Q186 392 256 392Q326 392 326 470Z", "#3A1B12", w=0))
    cubes = "".join(group(shape(box(-25, -20, 50, 40, 9), "#8E3B22", w=7, by=(-5, -6)), x, y, 1, a, (0, 0)) for x, y, a in ((170, 270, -14), (226, 252, 12), (286, 262, -8), (342, 274, 18), (204, 304, 8), (262, 306, -12), (318, 312, 10)))
    greens = shape("M204 236Q236 206 262 226Q240 250 204 236Z", GREEN, w=6) + shape("M300 230Q336 214 350 240Q322 254 300 230Z", GREEN, w=6) + line("M150 300q18 12 34 0M330 296q14 14 34 4", "#F3E3EE", 9)
    return stove + fire + dish(256, 284, 190, 62, 74, CLAYPOT, "#6B2C1B") + cubes + greens + steams(256, 172, 4, 62, 70)


@sticker("food_shiro", "food", "ሽሮ", "Bubbling shiro", "ምግብ,food,ጾም,fasting,hot")
def _():
    bubbles = "".join(shape(ell(x, y, r, r * .8), "#F2A23C", w=6, by=(-3, -4), shine=(x - r * .3, y - r * .3, r * .2, r * .3, 40)) for x, y, r in ((190, 250, 24), (252, 236, 30), (318, 252, 22), (286, 272, 14), (222, 274, 13)))
    ears = "".join(line(f"M{x} 300q{b} 10 0 56", INK, 32) + line(f"M{x} 300q{b} 10 0 56", CLAYPOT, 15) for x, b in ((66, -44), (446, 44)))
    return ears + dish(256, 262, 200, 66, 190, CLAYPOT, "#E08A24") + bubbles + steams(256, 158) + mini(256, 372, "yum", .84, "#1E0D08", SOFT)


@sticker("food_buna", "food", "ቡና", "Coffee", "coffee,buna,ሲኒ,cup,morning")
def _():
    hot = shape(heart_d(256, 78, 34), "#D9A57E", w=0, by=(0, 0)) + steam(196, 172, 84) + steam(316, 172, 84)
    cup = "M112 196H400Q396 372 316 412H196Q116 372 112 196Z"
    return hot + shape(ell(256, 424, 208, 42), WHITE, w=10, by=(0, -12)) + shape(cup, WHITE, "#DCE3E6", 11, (-15, -7), inside=tibeb(90, 222, 330, 40)) + shape(ell(256, 196, 144, 36), COFFEE, "#3A1B0C", 10, (0, 7)) + mini(256, 312, "joy", .9)


@sticker("food_macchiato", "food", "ማኪያቶ", "Macchiato", "coffee,ቡና,milk,ወተት,café")
def _():
    glass = "M150 150H362L336 420Q332 440 310 440H202Q180 440 176 420Z"
    layers = plain(box(130, 140, 260, 90), "#FFF6E6") + plain(box(130, 226, 260, 74), "#D9A46C") + plain(box(130, 296, 260, 160), "#8A4F2B") + line("M140 228q30 -16 58 0t58 0t58 0t58 0", "#FFF6E6", 14)
    return line("M352 214Q430 206 420 290Q412 344 344 344", INK, 34) + line("M352 214Q430 206 420 290Q412 344 344 344", "#DDEBF0", 16) + shape(ell(256, 456, 170, 30), WHITE, w=9, by=(0, -9)) + shape(glass, "#D9A46C", w=10, by=(0, 0), inside=layers + plain("M170 140L190 440H206L190 140Z", WHITE, 'opacity=".4"')) + shape(ell(256, 150, 106, 26), "#FFF6E6", "#E7D5BB", 9, (0, -6)) + plain(heart_d(256, 150, 15), "#A8683A") + steams(256, 104, 2, 70, 58) + mini(256, 340, "wink", .8, "#2A120A", SOFT)


@sticker("food_tej", "food", "ጠጅ", "Tej", "honey wine,ብርሌ,drink,መጠጥ,cheers,ጤናችን")
def _():
    flask = "M222 60H290Q296 60 294 74L284 206Q396 238 396 344Q396 456 256 456Q116 456 116 344Q116 238 228 206L218 74Q216 60 222 60Z"
    honey = plain("M90 262Q170 246 256 262T422 262V470H90Z", "#F6B21B") + "".join(plain(ell(x, y, r), "#FFD876") for x, y, r in ((170, 300, 9), (330, 290, 7), (352, 330, 10), (150, 372, 8), (214, 280, 6), (300, 420, 8)))
    return shape(flask, "#E9F3F5", "#D2E3E8", 10, (-10, -8), inside=honey, shine=(150, 304, 11, 40, 22)) + shape(ell(256, 60, 38, 11), "#DDEBF0", w=8, by=(0, -4)) + mini(256, 352, "joy", .95) + sparkle(424, 180, 30) + sparkle(84, 206, 22)


@sticker("food_spris", "food", "ስፕሪስ", "Layered juice", "ጁስ,juice,ጭማቂ,fruit,አቮካዶ,ማንጎ")
def _():
    glass = "M158 128H354L324 446Q322 462 304 462H208Q190 462 188 446Z"
    wave = lambda y, c: plain(f"M120 {y}q34 -16 68 0t68 0t68 0t68 0V480H120Z", c)
    lime = shape(ell(352, 128, 46), "#8CC63F", w=8, by=(-3, -4)) + plain(ell(352, 128, 34), "#DDF0A8") + line("M352 100V156M326 114L378 142M326 142L378 114", "#8CC63F", 5)
    return line("M232 200L196 20L150 32", INK, 27) + line("M232 200L196 20L150 32", RED, 12) + shape(glass, "#E9F3F5", w=10, by=(0, 0), inside=wave(168, "#F2708A") + wave(262, "#FBB03B") + wave(352, "#8DBF4B") + plain("M176 120L204 470H222L198 120Z", WHITE, 'opacity=".4"')) + path(ell(256, 128, 98, 20), w=9, fill="#F7FBFC") + lime + mini(260, 306, "love", .82)


@sticker("food_sambusa", "food", "ሳምቡሳ", "Sambusa", "ምግብ,food,snack,ረመዳን")
def _(): return shape("M256 78Q280 78 296 106L452 390Q470 432 424 434H88Q42 432 60 390L216 106Q232 78 256 78Z", "#E8A33D", "#C27A22", 11, (-16, -13), (184, 214, 14, 48, 30), inside=line("M92 408q20 -18 40 0t40 0t40 0t40 0t40 0t40 0t40 0t40 0", "#C27A22", 9)) + mini(256, 318, "happy", 1.1) + "".join(plain(ell(x, y, 5), "#B96E1C") for x, y in ((230, 164), (276, 192), (250, 220), (180, 372), (344, 368), (380, 390)))


@sticker("food_fendisha", "food", "ፈንዲሻ", "Popcorn", "popcorn,ቡና,ceremony,snack,movie")
def _():
    import random
    rnd = random.Random(7)
    pop = lambda x, y, s, a: group("".join(plain(ell(px, py, 21), INK) for px, py in ((-15, -8), (15, -10), (0, 13), (0, -20))) + "".join(plain(ell(px, py, 15), "#FFFBEF") for px, py in ((-15, -8), (15, -10), (0, 13), (0, -20), (0, -5))) + plain(ell(3, -2, 7), "#F6CE6B"), x, y, s, a, (0, 0))
    heap = [pop(x, y, 1.12, rnd.randrange(360)) for x, y in ((120, 244), (170, 206), (222, 184), (280, 180), (334, 200), (390, 240), (196, 244), (252, 226), (312, 240), (152, 268), (356, 270), (232, 274), (290, 276))]
    return "".join(heap) + pop(96, 110, .9, 20) + pop(410, 126, .8, 80) + pop(268, 88, .85, 50) + shape("M74 274H438Q430 448 256 452Q82 448 74 274Z", STRAW, w=10, inside=tibeb(60, 318, 400, 58) + "".join(line(f"M{x} 270L{x + 20} 460", dark(STRAW, .2), 4) for x in range(70, 450, 24)))


@sticker("food_dabo", "food", "ድፎ ዳቦ", "Holiday bread", "ዳቦ,bread,በዓል,holiday")
def _(): return shape(ell(256, 372, 214, 66), "#8FBF5A", w=10, by=(0, -12)) + shape("M66 330Q60 176 256 172Q452 176 446 330Q440 396 256 398Q72 396 66 330Z", "#D98E43", "#B0662A", 11, (-14, -16), (140, 244, 14, 34, 50), inside=line("M256 160V410M60 296Q256 250 452 296M130 200Q196 300 160 400M382 200Q316 300 352 400", "#B0662A", 9)) + mini(256, 334, "calm", .95) + steams(256, 142, 3, 80, 66)


@sticker("food_himbasha", "food", "ሕምባሻ", "Himbasha", "ኣምባሻ,bread,ዳቦ,ትግራይ,ኤርትራ,ሕብስቲ")
def _():
    marks = "".join(line(f"M{256 + 60 * math.cos(math.radians(a)):.0f} {256 + 60 * math.sin(math.radians(a)):.0f}L{256 + 196 * math.cos(math.radians(a)):.0f} {256 + 196 * math.sin(math.radians(a)):.0f}", "#A9682E", 8) for a in range(0, 360, 30))
    dots = "".join(plain(ell(round(256 + 150 * math.cos(math.radians(a)), 1), round(256 + 150 * math.sin(math.radians(a)), 1), 10), "#A9682E") for a in range(15, 375, 30))
    return shape(ell(256, 256, 206), "#DDA057", "#B9773A", 11, (-13, -14), inside=marks + dots + path(ell(256, 256, 178), stroke="#A9682E", w=7)) + shape(ell(256, 256, 88), "#E6B069", w=0, by=(-4, -5)) + path(ell(256, 256, 88), stroke="#A9682E", w=7) + mini(256, 252, "joy", .8)


@sticker("food_kolo", "food", "ቆሎ", "Kolo", "snack,መክሰስ,barley,ገብስ")
def _():
    import random
    rnd = random.Random(3)
    grain = lambda x, y, a, c: group(shape(ell(0, 0, 18, 11), c, w=6, by=(-2, -3)) + line("M-9 0H9", dark(c, .4), 3), x, y, 1, a, (0, 0))
    seeds = "".join(grain(x, y, rnd.randrange(180), rnd.choice(["#C98A45", "#E0AC62", "#A8662E"])) for x, y in ((150, 176), (186, 150), (226, 136), (268, 134), (310, 142), (350, 164), (176, 184), (216, 170), (258, 164), (300, 174), (336, 192), (240, 196), (282, 200), (200, 206), (322, 214)))
    lines = "".join(line(f"M{150 + k * 9} {250 + k * 26}H{362 - k * 13}", "#B7A98F", 6) for k in range(7))
    return seeds + shape("M112 196Q256 250 400 196L282 460Q256 486 230 460Z", "#F3EAD6", "#D8C9AB", 10, (-10, -8), inside=lines) + shape("M112 196Q256 250 400 196L386 226Q256 276 126 226Z", "#FFF8E8", w=9, by=(0, -4)) + grain(80, 128, 30, "#E0AC62") + grain(424, 110, 120, "#C98A45")


@sticker("food_bekolo", "food", "በቆሎ እሸት", "Roasted corn", "corn,በቆሎ,ክረምት,rainy season")
def _():
    kern = "".join(shape(box(196 + c * 32 + (r % 2) * 6, 74 + r * 30, 28, 26, 9), "#F9C62F" if (r * 3 + c) % 7 else "#8A4B1E", w=0, by=(-3, -4)) for r in range(11) for c in range(-1, 5))
    cob = "M256 44Q340 66 344 220Q346 340 304 396H208Q166 340 168 220Q172 66 256 44Z"
    husk = shape("M256 470Q120 440 104 262Q150 300 176 330Q196 400 256 470Z", LEAF, w=10, by=(-6, -6)) + shape("M256 470Q392 440 408 262Q362 300 336 330Q316 400 256 470Z", LEAF, w=10, by=(-6, -6)) + shape("M196 470Q190 396 256 372Q322 396 316 470Q256 500 196 470Z", "#6DB85F", w=10, by=(-6, -6))
    return group(shape(cob, "#E9A820", w=10, inside=kern) + husk + mini(256, 246, "yum", .92) + steams(256, 26, 2, 70, 58), angle=8)


@sticker("food_beles", "food", "በለስ", "Prickly pear", "fruit,ፍሬ,በለስ ትግራይ,cactus")
def _():
    prick = lambda x, y: line(f"M{x - 7} {y - 7}L{x + 7} {y + 7}M{x + 7} {y - 7}L{x - 7} {y + 7}", "#7A3A1C", 5)
    fruit = lambda c, m: shape("M178 126Q196 96 256 98Q316 96 334 126Q392 214 372 326Q344 432 256 434Q168 432 140 326Q120 214 178 126Z", c, w=10, by=(-13, -11), shine=(176, 206, 13, 38, 18)) + shape(ell(256, 122, 74, 24), dark(c, .12), w=8, by=(0, -5)) + "".join(prick(x, y) for x, y in ((182, 184), (330, 184), (160, 260), (352, 262), (184, 380), (328, 380), (256, 176), (256, 408))) + mini(256, 292, m, .98)
    return group(fruit("#7DB44A", "happy"), 98, 26, .74, 12) + group(fruit("#E8743A", "joy"), -76, 22, .86, -7)


@sticker("food_mango", "food", "ማንጎ", "Mango", "fruit,ፍራፍሬ,sweet,ጣፋጭ")
def _(): return line("M286 96Q290 60 318 40", INK, 22) + line("M286 96Q290 60 318 40", BROWN, 9) + leaf(300, 78, 1.35, -64) + shape("M288 92Q420 96 440 244Q444 398 296 440Q142 466 82 340Q46 222 160 160Q222 98 288 92Z", "#FDBA32", "#EF7E2C", 11, (-20, -18), (170, 226, 16, 44, 42)) + mini(262, 288, "wink", 1.15)


@sticker("food_mar", "food", "ማር", "Honey", "honey,ማር,sweet,ጣፋጭ,የኔ ማር")
def _():
    drip = "M100 170H412V236Q398 262 382 236Q374 300 350 296Q330 292 330 240Q304 262 288 238Q282 330 256 330Q230 330 226 240Q206 262 190 240Q184 286 162 284Q140 280 138 236Q116 256 100 236Z"
    return shape("M92 168H420Q456 300 404 424Q388 454 356 454H156Q124 454 108 424Q56 300 92 168Z", "#C9824A", "#9F5E2F", 11, (-14, -8)) + shape(drip, "#FBB92A", "#E8951C", 8, (-6, -6)) + shape(box(82, 122, 348, 58, 26), "#D99255", w=10, by=(-4, -8)) + mini(256, 384, "love", .9, "#1E0D08", SOFT) + group(shape(ell(0, 0, 30, 21), YELLOW, w=7, inside=line("M-6 -24V24M10 -24V24", INK, 8)) + shape(ell(-4, -26, 18, 13), "#DDF1FA", w=6) + shape(ell(16, -24, 15, 11), "#DDF1FA", w=6), 430, 74, 1.1, -14, (0, 0)) + line("M388 96q-22 14 -44 0", INK, 5, 'stroke-dasharray="2 14"')


@sticker("food_berbere", "food", "ያቃጥላል!", "So spicy!", "በርበሬ,spicy,hot,ቃሪያ,pepper,ሚጥሚጣ")
def _(): return flames(256, 210, 1.16) + flames(150, 250, .7) + flames(362, 250, .7) + shape("M150 178Q188 144 256 154Q330 144 364 184Q386 300 306 390Q240 460 128 474Q212 414 194 340Q136 262 150 178Z", RED, "#A81F1B", 11, (-13, -9), (186, 226, 12, 34, 10)) + shape("M146 182Q176 132 246 138Q240 100 262 74L286 88Q272 112 278 140Q344 138 368 188Q330 172 306 196Q282 168 256 192Q230 166 206 194Q178 168 146 182Z", GREEN, w=9, by=(-4, -5)) + face(264, 268, .95, "sweat", INK, "#FF9A8A", 46) + drop(420, 300, 24) + drop(96, 330, 20)


@sticker("food_burger", "food", "በርገር", "Burger", "burger,fast food,ምግብ,food")
def _():
    seeds = "".join(group(plain(ell(0, 0, 9, 6), "#FFF1D0"), x, y, 1, a, (0, 0)) for x, y, a in ((170, 150, -20), (222, 122, 10), (284, 124, -14), (340, 150, 24), (256, 156, 0)))
    return shape("M84 236Q86 76 256 76Q426 76 428 236Z", "#E8A04C", "#C2752E", 11, (-13, -11), (140, 146, 14, 34, 44)) + seeds + shape("M70 246Q94 226 118 246T166 246T214 246T262 246T310 246T358 246T406 246T446 250Q452 284 420 282H92Q60 282 70 246Z", "#7CC152", w=9, by=(-3, -5)) + shape(box(78, 270, 356, 34, 14), RED, w=8, by=(-4, -6)) + shape(box(76, 318, 360, 62, 24), "#7A3E22", w=10, by=(-6, -9)) + shape("M76 298H436L404 336L356 304L300 350L246 304L196 334L150 304L106 330Z", "#FBC93A", w=8, by=(-3, -3)) + shape("M88 374H424Q428 444 380 446H132Q84 444 88 374Z", "#E8A04C", "#C2752E", 11, (-8, -10)) + mini(256, 190, "joy", .78)


@sticker("food_enbla", "food", "እንብላ!", "Let's eat!", "ብላ,ብዪ,eat,food,ምግብ,ምሳ,lunch,እራት,dinner,መሶብ")
def _():
    from pack_places import mesob
    return group(mesob("joy"), 0, -34, .96) + words("እንብላ!", 256, 556, 104, YELLOW, rim=RED)
