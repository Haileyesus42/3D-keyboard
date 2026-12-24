"""Love and friendship."""
from props import *
from mascots import buni, anbessa
from people import *

STICKERS = []
sticker = registry(STICKERS)


def heart_card(lines, fill=ROSE, ink=WHITE, size=78):
    """Words on a big heart."""
    n = len(lines)
    text = "".join(words(t, 256, 236 + (k - (n - 1) / 2) * 84 + 18, fit(t, 330 if k == 0 or n == 1 else 250, size, 4), ink, w=9, shade=False) for k, t in enumerate(lines))
    return shape(heart_d(256, 252, 206), fill, w=12, by=(-17, -17), shine=(128, 158, 20, 46, 42)) + text


@sticker("love_you_f", "love", "እወድሻለሁ", "I love you (to her)", "ፍቅር,love,ልብ,heart")
def _(): return heart_card(["እወድሻለሁ"]) + heart(66, 400, 30, PINK) + heart(444, 402, 38, PINK) + sparkle(452, 60, 28)


@sticker("love_you_m", "love", "እወድሃለሁ", "I love you (to him)", "ፍቅር,love,ልብ,heart")
def _(): return heart_card(["እወድሃለሁ"], RED) + heart(66, 400, 30, YELLOW) + heart(444, 402, 38, YELLOW) + sparkle(60, 60, 28)


@sticker("love_miss_f", "love", "ናፍቀሽኛል", "I miss you (to her)", "ናፍቆት,miss,ፍቅር,love")
def _(): return cloud(256, 200, 2.7, "#EAF5FC", 5) + face(256, 176, 1.05, "plead") + drop(110, 350, 26) + heart(256, 340, 24) + drop(402, 350, 26) + words("ናፍቀሽኛል", 256, 474, 96, WHITE, rim=ROSE)


@sticker("love_miss_m", "love", "ናፍቀኸኛል", "I miss you (to him)", "ናፍቆት,miss,ፍቅር,love")
def _(): return group(buni("plead", "hug"), 0, -20, .94) + heart(424, 130, 34) + ell_dots() + words("ናፍቀኸኛል", 256, 540, 96, WHITE, rim="#3C8DCB")


def ell_dots(): return shape(ell(388, 196, 12), ROSE, w=7) + shape(ell(366, 224, 8), ROSE, w=6)


@sticker("love_wude", "love", "ውዴ", "My dear", "ፍቅር,love,rose,አበባ,ጽጌረዳ")
def _():
    rose = shape("M256 48Q352 40 374 128Q388 236 256 262Q124 236 138 128Q160 40 256 48Z", RED, "#A81F1B", 11, (-13, -11)) + line("M190 98Q256 60 318 104Q352 158 290 190Q222 200 214 150Q222 112 266 122Q290 140 264 158", "#8F1717", 10) + line("M150 170Q190 236 256 246M362 170Q322 236 256 246", "#8F1717", 9)
    return stem(256, 460, 256, 236, 26, 13) + leaf(262, 380, 1.3, 58) + leaf(258, 420, 1.2, -58) + rose + shape("M190 250Q256 300 322 250Q300 296 256 298Q212 296 190 250Z", LEAF, w=9, by=(-3, -4)) + words("ውዴ", 256, 560, 118, ROSE, rim=WHITE)


@sticker("love_fikre", "love", "ፍቅሬ", "My love", "ፍቅር,love,letter,ደብዳቤ")
def _(): return heart(256, 92, 58) + heart(140, 70, 26, PINK) + heart(378, 74, 30, PINK) + shape(box(52, 160, 408, 262, 20), "#FFF1F4", "#F3D3DB", 11, (-9, -8)) + line("M60 408L214 292M452 408L298 292", INK, 9) + shape("M56 172Q256 392 456 172Q456 160 440 160H72Q56 160 56 172Z", "#FFD9E2", w=10, by=(0, -8)) + heart(256, 296, 40) + words("ፍቅሬ", 256, 532, 116, ROSE, rim=WHITE)


@sticker("love_cups", "love", "ሁለት ቡና", "Coffee for two", "ቡና,coffee,couple,ፍቅር,love,date")
def _():
    big = lambda x, a, m: group(line("M56 -20Q104 -28 98 14Q92 44 44 40", INK, 30) + line("M56 -20Q104 -28 98 14Q92 44 44 40", WHITE, 13) + shape("M-78 -58H78V44Q76 84 40 84H-40Q-76 84 -78 44Z", WHITE, "#DCE3E6", 10, (-10, -5), inside=tibeb(-100, 48, 200, 26)) + shape(ell(0, -58, 78, 20), COFFEE, "#3A1B0C", 9, (0, 5)) + face(0, 2, .66, m, INK, PINK, 48), x, 320, 1.16, a, (0, 0))
    return heart(256, 116, 62) + line("M140 224C120 180 176 176 168 134M372 224C392 180 336 176 344 134", "#D8A9A9", 13) + flip(big(376, -6, "shy")) + big(376, -6, "kiss") + shape(box(60, 420, 392, 26, 12), BROWN, w=9, by=(-3, -5))


@sticker("love_marry", "love", "ታገቢኛለሽ?", "Will you marry me?", "ቀለበት,ring,marry,ጋብቻ,propose,ፍቅር")
def _():
    gem = shape(poly((176, 96), (212, 50), (300, 50), (336, 96), (256, 190)), "#9ADCF7", "#5CB8E6", 9, (-9, -7), inside=line("M176 96H336M226 96L256 190L286 96M226 96L212 50M286 96L300 50", WHITE, 6))
    return rays(256, 110, 110, 190, 14, "#FCE3A0") + path(ell(256, 296, 112), stroke=INK, w=50) + path(ell(256, 296, 112), stroke=GOLD, w=31) + path(ell(250, 290, 114), stroke="#FFE08A", w=7) + gem + words("ታገቢኛለሽ?", 256, 530, 90, WHITE, rim=ROSE)


@sticker("love_broken", "love", "ልቤ ተሰበረ", "Broken heart", "heartbreak,sad,አዘንኩ,ፍቅር")
def _():
    left, right = "M250 118Q190 28 108 76Q28 140 82 254Q142 356 240 424L214 344L268 290L206 226L266 176Z", "M282 112Q352 30 424 86Q494 160 432 268Q372 358 268 424L252 348L306 292L244 228L304 178Z"
    plaster = group(shape(box(-80, -21, 160, 42, 20), "#F2C79A", w=8, by=(-4, -5)) + plain(box(-26, -20, 52, 40), "#E0A56E") + "".join(plain(ell(x, y, 3.4), INK) for x in (-12, 0, 12) for y in (-7, 7)), 256, 330, 1, -14, (0, 0))
    return group(shape(left, ROSE, w=11, by=(-11, -11)), -10, 0, 1, -5) + group(shape(right, ROSE, w=11, by=(-11, -11)), 10, 0, 1, 5) + face(158, 200, .66, "cry", INK, PINK, 34) + plaster + ribbon("ልቤ ተሰበረ", 492, "#5B6B8C", room=320)


@sticker("love_beautiful", "love", "የኔ ቆንጆ", "My beautiful", "ቆንጆ,beautiful,ፍቅር,love,ውብ")
def _(): return "".join(flower(256 + round(170 * math.cos(math.radians(a))), 210 + round(150 * math.sin(math.radians(a))), 52, 7, c, YELLOW, 7, a) for a, c in zip(range(0, 360, 40), [PINK, ROSE, "#FFB3C4"] * 3)) + shape(ell(256, 210, 138, 120), "#FFF1F4", "#F3D3DB", 10, (-8, -8)) + words("የኔ", 256, 200, 84, ROSE, w=9) + words("ቆንጆ", 256, 282, 84, ROSE, w=9) + sparkle(456, 400, 28) + sparkle(56, 402, 22)


@sticker("love_hug", "love", "እቅፍ", "Hug", "hug,ፍቅር,love,friends,ጓደኛ")
def _():
    lion, pot = group(anbessa("calm", "rest"), -86, 0, .9), group(buni("calm", "none"), 106, 22, .84)
    around = line("M196 372Q286 430 372 384", INK, 42) + line("M196 372Q286 430 372 384", "#F9BB55", 25) + shape(ell(380, 380, 21), "#F9BB55", w=8, by=(-3, -4))
    return pot + lion + around + heart(268, 70, 44) + heart(206, 30, 20, PINK) + heart(338, 26, 24, PINK)


@sticker("love_hero", "love", "የኔ ጀግና", "My hero", "ጀግና,hero,ፍቅር,love,medal")
def _():
    tails = shape("M196 300L150 470L206 440L240 482L266 310Z", GREEN, w=10, by=(-5, 0)) + shape("M316 300L362 470L306 440L272 482L246 310Z", RED, w=10, by=(-5, 0))
    return tails + shape(star_d(256, 206, 190, 16, .86), YELLOW, "#E09A1F", 11, (-10, -11)) + shape(ell(256, 206, 132), "#FFF3C4", w=8, by=(-7, -8)) + words("የኔ", 256, 194, 78, RED, w=9) + words("ጀግና", 256, 272, 78, GREEN, w=9)


@sticker("love_ti_f", "love", "የፍቅረኪ እየ", "I love you (Tigrinya, to her)", "ትግርኛ,tigrinya,ፍቕሪ,love,heart")
def _(): return heart_card(["የፍቅረኪ", "እየ"], "#C2476F") + sparkle(448, 70, 30) + sparkle(74, 414, 22)


@sticker("love_ti_m", "love", "የፍቅረካ እየ", "I love you (Tigrinya, to him)", "ትግርኛ,tigrinya,ፍቕሪ,love,heart")
def _(): return heart_card(["የፍቅረካ", "እየ"], "#3C78C2") + sparkle(66, 70, 30) + sparkle(440, 414, 22)


@sticker("love_om", "love", "Sin jaalladha", "I love you (Oromo)", "oromo,ኦሮምኛ,jaalala,love,heart")
def _(): return heart_card(["Sin", "jaalladha"], GREEN, size=88) + heart(66, 404, 28, YELLOW) + heart(446, 404, 34, RED)
