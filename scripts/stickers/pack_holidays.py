"""Holidays, celebrations and greetings for them."""
from props import *
from mascots import buni, anbessa, hand, FUR
from people import *
from people import hand_dot
import animals

STICKERS = []
sticker = registry(STICKERS)


def candle(cx, base, h=150, w=34, fill="#FFF6E0"):
    return shape(box(cx - w / 2, base - h, w, h, 8), fill, w=8, by=(-6, -3)) + line(f"M{cx} {base - h}v-14", INK, 6) + shape(f"M{cx} {base - h - 76}Q{cx + 30} {base - h - 34} {cx} {base - h - 10}Q{cx - 30} {base - h - 34} {cx} {base - h - 76}Z", ORANGE, w=7, by=(-2, -3)) + plain(f"M{cx} {base - h - 48}Q{cx + 12} {base - h - 26} {cx} {base - h - 14}Q{cx - 12} {base - h - 26} {cx} {base - h - 48}Z", YELLOW)


def crescent(cx, cy, r, fill=YELLOW): return moon(cx, cy, r, fill) + star(cx + r * .62, cy - r * .2, r * .36, fill)


def lantern(cx, cy, s=1.0, c="#2E86C1", glow="#FFD866"):
    glass = plain("M-44 -40H44L56 30H-56Z", glow) + line("M0 -44V34M-26 -44L-32 34M26 -44L32 34", INK, 5)
    return group(line("M0 -128V-150", INK, 9) + path(ell(0, -160, 13), w=8) + shape("M-34 -92Q0 -156 34 -92Z", c, w=8, by=(-3, -4)) + shape(box(-46, -94, 92, 22, 6), YELLOW, w=8, by=(-3, -4)) + shape("M-40 -72H40L62 34H-62Z", c, w=9, by=(-5, -4), inside=glass) + shape(box(-66, 32, 132, 24, 7), YELLOW, w=8, by=(-3, -4)) + shape("M-44 56H44L30 84H-30Z", c, w=8, by=(-4, -4)), cx, cy, s, about=(0, 0))


@sticker("holiday_adereh", "holidays", "እንኳን አደረሳችሁ", "Happy holiday to you all", "በዓል,holiday,greeting,መልካም በዓል")
def _():
    frame = shape(box(10, 90, 492, 320, 34), CREAM, w=11, by=(0, -8)) + tibeb(32, 106, 448, 42) + tibeb(32, 346, 448, 42)
    return frame + words("እንኳን", 256, 236, 92, RED, w=10) + words("አደረሳችሁ!", 256, 326, fit("አደረሳችሁ!", 420, 92, 4), GREEN, w=10) + flower(40, 92, 58, turn=10) + flower(472, 92, 58, turn=-14) + flower(40, 412, 50, turn=24) + flower(472, 412, 50, turn=4)


@sticker("holiday_genna", "holidays", "መልካም ገና", "Merry Christmas (Genna)", "ገና,christmas,ልደት,በዓል,holiday,ታህሳስ")
def _():
    stick = line("M414 60L392 330Q384 392 330 384Q300 378 296 350", INK, 40) + line("M414 60L392 330Q384 392 330 384Q300 378 296 350", "#A8693A", 23)
    return star(92, 92, 56) + sparkle(168, 40, 24) + group(anbessa("joy", "wave"), -26, 0, .94) + group(stick, 34, 44) + shape(ell(438, 456, 32), "#D9763A", w=9, by=(-5, -5)) + hand(431, 336, FUR, 23) + ribbon("መልካም ገና", 520, RED, room=330)


@sticker("holiday_genna_night", "holidays", "ብርሃነ ልደቱ", "Christmas star", "ገና,christmas,ልደት,nativity,candle,ሻማ")
def _():
    i = uid("n")
    sky = f'<clipPath id="{i}"><circle cx="256" cy="256" r="226"/></clipPath><g clip-path="url(#{i})">' + plain(box(20, 20, 480, 480), NIGHT) + plain("M256 96L60 520H452Z", "#FFF3C4", 'opacity=".35"') + "".join(plain(ell(x, y, r), "#FFF3C4") for x, y, r in ((90, 170, 5), (130, 100, 4), (400, 150, 5), (430, 240, 4), (350, 80, 4), (80, 270, 4), (170, 200, 3), (340, 210, 3))) + plain("M20 420Q256 360 492 420V500H20Z", "#5B4B3A") + "</g>" + path(ell(256, 256, 226), w=24) + path(ell(256, 256, 226), stroke=GOLD, w=9)
    return sky + sparkle(256, 118, 78, YELLOW, 8) + candle(166, 432, 104) + candle(256, 442, 148) + candle(346, 432, 104)


@sticker("holiday_timket", "holidays", "መልካም ጥምቀት", "Happy Timket (Epiphany)", "ጥምቀት,epiphany,ጥር,በዓል,holiday,water")
def _():
    canopy = "M54 214Q70 78 256 66Q442 78 458 214Q424 190 390 214Q356 190 323 214Q290 190 256 214Q222 190 189 214Q156 190 122 214Q88 190 54 214Z"
    fringe = "".join(line(f"M{x} 210v26", YELLOW, 9) + plain(ell(x, 244, 8), YELLOW) for x in range(56, 470, 33))
    panels = plain("M122 230Q130 110 256 60Q190 120 189 230Z", GREEN) + plain("M390 230Q382 110 256 60Q322 120 323 230Z", GREEN) + plain(box(40, 176, 440, 13), YELLOW)
    water = shape("M40 420Q90 380 140 412T240 412T340 412T472 420Q480 486 256 492Q32 486 40 420Z", "#5BB8EA", w=10, by=(-4, -10)) + line("M100 446q24 -14 48 0t48 0M290 452q24 -14 48 0t48 0", "#D6F1FC", 8)
    return line("M256 60V410", INK, 28) + line("M256 60V410", GOLD, 13) + fringe + shape(canopy, "#C5283D", w=10, by=(-9, -8), inside=panels) + shape("M248 66V44H232V28H248V10H264V28H280V44H264V66Z", GOLD, w=7, by=(-2, -3)) + line("M189 214Q196 110 256 68M323 214Q316 110 256 68", INK, 6) + water + drop(96, 330, 26, angle=-14) + drop(420, 326, 28, angle=14) + drop(164, 352, 18, angle=-8) + drop(352, 350, 18, angle=10) + ribbon("መልካም ጥምቀት", 540, "#2E6FB5", room=370)


@sticker("holiday_meskel", "holidays", "መልካም መስቀል", "Happy Meskel", "ደመራ,demera,መስቀል,መስከረም,በዓል,holiday,fire")
def _():
    sticks = "".join(line(f"M{256 + k * 34} 450L{256 + k * 7} 214", INK, 27) + line(f"M{256 + k * 34} 450L{256 + k * 7} 214", BROWN if k % 2 else "#A8693A", 13) for k in (-4, 4, -3, 3, -2, 2, -1, 1, 0))
    return flames(256, 260, 1.32) + flames(170, 400, .82) + flames(342, 400, .82) + sticks + flames(256, 456, .74) + "".join(flower(x, y, 40, turn=t, w=6) for x, y, t in ((256, 214, 0), (206, 246, 20), (306, 246, -20), (92, 440, 8), (420, 440, -8))) + ribbon("መልካም መስቀል", 522, GREEN, room=360)


@sticker("holiday_enkutatash", "holidays", "መልካም አዲስ ዓመት", "Happy New Year", "እንቁጣጣሽ,enkutatash,new year,አዲስ ዓመት,መስከረም,በዓል,አደይ አበባ")
def _():
    return sun(256, 170, 112, 18) + "".join(stem(256 + dx * .3, 440, x, y, b) for x, y, dx, b in ((110, 236, -140, -30), (402, 236, 140, 30), (180, 300, -70, -14), (332, 300, 70, 14), (256, 262, 0, 0))) + leaf(170, 420, 1.0, -56) + leaf(342, 420, 1.0, 56) + "".join(flower(x, y, r, turn=t) for x, y, r, t in ((110, 228, 70, 8), (402, 228, 70, -8), (180, 316, 62, 20), (332, 316, 62, 30), (256, 268, 82, 0))) + face(256, 270, .3, "joy", WHITE, ORANGE, 40) + ribbon("መልካም አዲስ ዓመት", 478, GREEN, room=400)


@sticker("holiday_fasika", "holidays", "መልካም ፋሲካ", "Happy Easter (Fasika)", "ፋሲካ,easter,ትንሣኤ,በዓል,holiday,ሚያዝያ")
def _():
    basket = shape("M108 330H404Q396 448 340 456H172Q116 448 108 330Z", STRAW, w=10, by=(-10, -7), inside=tibeb(80, 366, 360, 46))
    eggs = "".join(group(shape("M0 -54Q42 -46 42 8Q38 50 0 50Q-38 50 -42 8Q-42 -46 0 -54Z", c, w=9, by=(-7, -8), inside=plain(box(-60, -8, 120, 14), d) + "".join(plain(ell(x, 24, 5), d) for x in (-24, 0, 24))), x, y, 1, a, (0, 0)) for x, y, a, c, d in ((172, 316, -16, "#FF9DB0", WHITE), (340, 316, 16, "#7CC7F2", WHITE), (256, 306, 0, YELLOW, GREEN)))
    return rays(256, 210, 130, 280, 18, "#FCE3A0") + candle(116, 300, 150, 32) + candle(396, 300, 150, 32) + shape("M236 208V150H196V114H236V62H276V114H316V150H276V208Z", GOLD, "#C98518", 9, (-5, -6)) + eggs + basket + ribbon("መልካም ፋሲካ", 510, "#7A3DA0", room=350)


@sticker("holiday_rooster", "holidays", "በዓል ደረሰ!", "The holiday is coming!", "ዶሮ,chicken,funny,ቀልድ,በዓል,holiday")
def _(): return animals.rooster("wow") + drop(66, 200, 26, angle=16) + drop(446, 190, 26, angle=-16) + drop(56, 290, 18, angle=20) + words("በዓል ደረሰ!", 256, 552, 86, YELLOW, rim=RED)


@sticker("holiday_eid", "holidays", "ኢድ ሙባረክ", "Eid Mubarak", "ኢድ,eid,ዒድ,ሸዋል,በዓል,holiday,ረመዳን")
def _(): return moon(238, 196, 170) + star(330, 172, 58) + sparkle(420, 70, 28) + sparkle(64, 60, 24) + lantern(420, 330, .78, "#16806E") + line("M420 60V200", INK, 5) + ribbon("ኢድ ሙባረክ", 440, "#16806E", room=340)


@sticker("holiday_ramadan", "holidays", "ረመዳን ከሪም", "Ramadan Kareem", "ረመዳን,ramadan,ጾም,fasting,ኢፍጣር,iftar,ተምር")
def _():
    dates = "".join(shape(ell(x, y, 25, 17), "#7A3E22", w=7, by=(-4, -4), shine=(x - 8, y - 5, 4, 8, 60)) for x, y in ((180, 414), (232, 424), (286, 424), (336, 414), (206, 392), (258, 398), (312, 392)))
    return crescent(110, 110, 78) + lantern(256, 222, 1.35, "#7A3DA0") + shape("M130 420H384Q366 474 256 476Q148 474 130 420Z", "#2E86C1", w=10, by=(-8, -6)) + dates + sparkle(408, 84, 30) + sparkle(436, 220, 20) + ribbon("ረመዳን ከሪም", 520, "#7A3DA0", room=360)


@sticker("holiday_arefa", "holidays", "መልካም አረፋ", "Happy Eid al-Adha (Arefa)", "አረፋ,eid al adha,ኢድ አል አድሃ,በግ,sheep,በዓል")
def _(): return crescent(82, 74, 62) + sparkle(438, 66, 26) + animals.sheep("joy") + ribbon("መልካም አረፋ", 486, "#16806E", room=340)


@sticker("holiday_mewlid", "holidays", "መልካም መውሊድ", "Happy Mawlid", "መውሊድ,mawlid,በዓል,holiday,መስጊድ,mosque")
def _():
    tower = lambda x: shape(box(x - 21, 170, 42, 250, 5), CREAM, w=9, by=(-6, 0)) + shape(box(x - 31, 214, 62, 20, 5), GOLD, w=8, by=(-2, -3)) + shape(f"M{x - 28} 172Q{x - 26} 120 {x} 92Q{x + 26} 120 {x + 28} 172Z", GREEN, w=9, by=(-5, -4)) + line(f"M{x} 92v-22", INK, 8)
    return crescent(256, 58, 34) + tower(92) + tower(420) + shape("M130 268Q124 150 256 112Q388 150 382 268Z", GREEN, w=10, by=(-13, -9), shine=(196, 194, 10, 32, 36)) + shape(box(128, 262, 256, 160, 5), CREAM, w=10, by=(-9, 0)) + "".join(shape(f"M{x - r} 422V{y}Q{x - r} {y - r * 1.4} {x} {y - r * 1.8}Q{x + r} {y - r * 1.4} {x + r} {y}V422Z", "#2C6E58", w=7, by=(-3, -3)) for x, y, r in ((256, 350, 34), (172, 366, 20), (340, 366, 20))) + ribbon("መልካም መውሊድ", 466, "#16806E", room=370)


@sticker("holiday_irreecha", "holidays", "Baga Irreechaan isin gahe", "Happy Irreecha", "ኢሬቻ,irreecha,oromo,ኦሮሞ,በዓል,holiday,thanksgiving")
def _():
    grass = "".join(line(f"M{x} 440Q{x + b * .4} 330 {x + b} {y}", INK, 21) + line(f"M{x} 440Q{x + b * .4} 330 {x + b} {y}", c, 9) for x, b, y, c in ((226, -110, 140, LEAF), (240, -54, 96, "#7CC152"), (256, 0, 70, LEAF), (272, 54, 96, "#7CC152"), (286, 110, 140, LEAF), (232, -150, 214, "#7CC152"), (280, 150, 214, LEAF)))
    water = shape("M36 430Q86 392 136 422T236 422T336 422T476 430Q484 492 256 496Q28 492 36 430Z", "#5BB8EA", w=10, by=(-4, -10))
    flowers = "".join(flower(x, y, 44, turn=t, w=6) for x, y, t in ((150, 150, 0), (256, 92, 18), (362, 150, 8), (200, 230, 30), (312, 230, -10)))
    return grass + flowers + water + shape("M196 380Q256 356 316 380L306 430Q256 446 206 430Z", RED, w=9, by=(-5, -6), inside=plain(box(180, 396, 160, 12), WHITE)) + ribbon("Baga Irreechaan", 524, INK, room=360) + words("isin gahe!", 256, 606, 64, YELLOW, rim=RED)


@sticker("holiday_adwa", "holidays", "ዓድዋ 1888", "Victory of Adwa", "አድዋ,adwa,የካቲት 23,victory,ድል,ኢትዮጵያ,ጀግና")
def _():
    spear = lambda s: line(f"M{256 - s * 180} 446L{256 + s * 160} 88", INK, 27) + line(f"M{256 - s * 180} 446L{256 + s * 160} 88", BROWN, 12) + group(shape("M0 -84Q28 -34 0 14Q-28 -34 0 -84Z", "#D5DADF", "#A9B2BC", 8, (-4, 0)), 256 + s * 168, 82, 1, s * 43, (0, 0))
    rosettes = "".join(shape(ell(round(256 + 92 * math.cos(math.radians(a)), 1), round(262 + 92 * math.sin(math.radians(a)), 1), 14), GOLD, w=6, by=(-2, -3)) for a in range(0, 360, 45))
    return spear(-1) + spear(1) + shape(ell(256, 262, 156), "#8A4B2A", w=11, by=(-12, -12)) + path(ell(256, 262, 126), stroke=GREEN, w=13) + path(ell(256, 262, 112), stroke=YELLOW, w=13) + path(ell(256, 262, 98), stroke=RED, w=13) + rosettes + shape(ell(256, 262, 50), GOLD, "#C98518", 9, (-6, -7), (238, 244, 8, 16, 40)) + ribbon("ዓድዋ 1888", 470, GREEN, room=310)


@sticker("holiday_birthday", "holidays", "መልካም ልደት", "Happy birthday", "ልደት,birthday,cake,ኬክ,party")
def _():
    icing = "M96 268H416V316Q398 346 378 316Q358 360 334 316Q312 350 290 316Q268 366 244 316Q222 350 200 316Q178 358 154 316Q130 344 96 316Z"
    return confetti(31, 24, (256, 300, 220)) + "".join(candle(x, 210, 58, 22, c) for x, c in ((206, SKY), (256, PINK), (306, "#9AD07E"))) + shape("M156 202H356V282H156Z", "#FFD9E2", w=10, by=(-9, 0)) + shape("M156 200H356V232Q342 256 322 232Q306 262 288 232Q270 256 254 232Q236 262 218 232Q202 254 184 232Q168 252 156 232Z", ROSE, w=8, by=(-4, -5)) + shape(box(96, 270, 320, 170, 12), "#FFE9C9", w=10, by=(-10, -4)) + shape(icing, ROSE, w=8, by=(-4, -5)) + face(256, 388, .74, "joy") + shape(ell(256, 446, 206, 24), WHITE, w=9, by=(0, -7)) + ribbon("መልካም ልደት", 502, "#7A3DA0", room=350)


@sticker("holiday_buhe", "holidays", "ሆያ ሆዬ!", "Hoya hoye (Buhe)", "ቡሄ,buhe,ሙልሙል,ነሐሴ,በዓል,holiday,ዘፈን")
def _():
    stick = line("M424 520V60", INK, 29) + line("M424 520V60", BROWN, 13)
    loaf = shape("M40 398Q40 340 100 340Q160 340 160 398Q160 430 100 430Q40 430 40 398Z", "#D98E43", w=9, by=(-7, -7), inside=line("M70 350l12 70M100 344v80M130 350l-12 70", "#B0662A", 6))
    return stick + group(person(DEEP, "short", "shirt", "aah", "wave", "#F0803C"), 10) + hand_dot(424, 216, DEEP) + loaf + note(84, 190, 1.2, GREEN) + words("ሆያ ሆዬ!", 256, 572, 98, YELLOW, rim=GREEN)


@sticker("holiday_ashenda", "holidays", "ኣሸንዳ", "Ashenda", "አሸንድዬ,ሻደይ,ashenda,ትግራይ,ኤርትራ,በዓል,holiday,girls")
def _():
    skirt = "".join(line(f"M{x} 366Q{256 + (x - 256) * 1.5} 420 {256 + (x - 256) * 1.75} 474", INK, 21) + line(f"M{x} 366Q{256 + (x - 256) * 1.5} 420 {256 + (x - 256) * 1.75} 474", c, 10) for x, c in zip(range(176, 345, 14), [LEAF, "#7CC152"] * 7))
    return note(64, 140, 1.2, GREEN) + note(454, 150, 1.1, RED) + person(TONE, "braids", "kemis", "laugh", "up", earrings=True, front=skirt + shape(box(162, 350, 188, 24, 10), GREEN, w=8, by=(-3, -4))) + words("ኣሸንዳ", 256, 572, 104, YELLOW, rim=GREEN)


@sticker("holiday_newborn", "holidays", "እንኳን ማርያም ማረችሽ", "Congratulations on your baby", "ልጅ,baby,newborn,እናት,mother,ወለደች")
def _():
    crib = shape("M70 300H442Q436 420 340 432H172Q76 420 70 300Z", "#8FC4EE", w=11, by=(-11, -8), inside=tibeb(50, 340, 420, 40)) + shape("M92 452Q256 500 420 452L408 430Q256 470 104 430Z", BROWN, w=9, by=(-3, -5))
    baby = shape(ell(256, 238, 84, 78), TAN, w=10, by=(-9, -9)) + face(256, 250, .78, "sleep", "#260F08", SOFT, 48) + line("M244 164q-10 -30 16 -34q18 2 10 18", INK, 9)
    blanket = shape("M110 306Q136 262 196 286Q256 316 316 286Q376 262 402 306V330H110Z", "#FFF3C4", w=9, by=(-5, -6))
    return baby + blanket + crib + heart(412, 158, 32) + heart(104, 170, 24) + zzz(352, 118, .5) + ribbon("እንኳን ማርያም ማረችሽ", 524, ROSE, room=430)


@sticker("holiday_fireworks", "holidays", "መልካም በዓል", "Happy holiday", "በዓል,holiday,fireworks,ርችት,party,celebration")
def _():
    def burst(x, y, r, c, n=12): return "".join(line(f"M{x + r * .34 * math.cos(math.radians(a)):.0f} {y + r * .34 * math.sin(math.radians(a)):.0f}L{x + r * math.cos(math.radians(a)):.0f} {y + r * math.sin(math.radians(a)):.0f}", c, 11) + plain(ell(round(x + r * 1.18 * math.cos(math.radians(a)), 1), round(y + r * 1.18 * math.sin(math.radians(a)), 1), 6), c) for a in range(0, 360, 360 // n))
    i = uid("n")
    return f'<clipPath id="{i}"><circle cx="256" cy="246" r="226"/></clipPath><g clip-path="url(#{i})">' + plain(box(20, 10, 480, 480), NIGHT) + burst(256, 176, 98, YELLOW) + burst(122, 300, 66, "#6FD08C") + burst(392, 300, 66, "#FF8A7A") + burst(396, 116, 40, SKY, 10) + burst(112, 126, 40, PINK, 10) + "</g>" + path(ell(256, 246, 226), w=24) + path(ell(256, 246, 226), stroke=YELLOW, w=9) + ribbon("መልካም በዓል", 474, RED, room=340)
