"""Animals, and the small dramas of daily life."""
from props import *
from people import SOFT
import animals as a

STICKERS = []
sticker = registry(STICKERS)


def under(text, y=530, fill=YELLOW, rim=RED, most=100, room=440): return words(text, 256, y, fit(text, room, most, 4), fill, rim=rim)


@sticker("animal_gelada", "animals", "ጭላዳ", "Gelada", "ዝንጀሮ,monkey,laugh,ሳቅ,እንስሳ,ሰሜን")
def _(): return a.gelada("laugh")


@sticker("animal_walia", "animals", "ዋልያ", "Walia ibex", "walia,ibex,እንስሳ,ብሔራዊ ቡድን,football")
def _(): return a.walia("cool")


@sticker("animal_wolf", "animals", "ቀይ ቀበሮ", "Ethiopian wolf", "ቀበሮ,fox,wolf,እንስሳ,ባሌ")
def _(): return a.wolf("wink")


@sticker("animal_hyena", "animals", "ጅብ", "Hyena", "hyena,laugh,እንስሳ,ሐረር,ሌሊት")
def _(): return a.hyena("laugh")


@sticker("animal_donkey", "animals", "አህያ", "Donkey", "donkey,እንስሳ,tired,ሥራ,ሸክም")
def _(): return a.donkey("meh")


@sticker("animal_sheep", "animals", "በግ", "Sheep", "sheep,እንስሳ,በዓል")
def _(): return a.sheep("happy")


@sticker("animal_rooster", "animals", "ዶሮ", "Rooster", "ዶሮ,chicken,rooster,እንስሳ,ጠዋት")
def _(): return a.rooster("angry")


@sticker("animal_ox", "animals", "በሬ", "Ox", "በሬ,bull,cow,ላም,እንስሳ,strong")
def _(): return a.ox("angry")


@sticker("animal_camel", "animals", "ግመል", "Camel", "camel,እንስሳ,አፋር,ሶማሌ,desert")
def _(): return a.camel("calm")


@sticker("animal_cat", "animals", "ድመት", "Cat", "cat,kitty,እንስሳ,cute,ውሮ")
def _(): return a.cat("plead")


@sticker("animal_dog", "animals", "ውሻ", "Dog", "dog,puppy,እንስሳ,cute,ቡቺ")
def _(): return a.dog("tongue")


@sticker("animal_cat_love", "animals", "ውሮ ወደደ", "Cat in love", "ድመት,cat,love,ፍቅር,heart,cute")
def _(): return a.cat("love") + heart(66, 66, 30) + heart(446, 52, 38)


@sticker("animal_dog_sad", "animals", "ውሻ አዘነ", "Sad puppy", "ውሻ,dog,sad,cry,አዘንኩ")
def _(): return a.dog("cry")


@sticker("life_light", "life", "መብራት ጠፋ!", "The power is out!", "መብራት,power,electricity,ጨለማ,dark,funny")
def _():
    bulb = shape("M256 36Q394 40 398 178Q396 254 330 300Q318 314 318 344H194Q194 314 182 300Q116 254 114 178Q118 40 256 36Z", "#8D93A6", "#6E7386", 11, (-13, -11), (178, 110, 13, 34, 42)) + "".join(shape(box(196, y, 120, 26, 11), "#C9CED6", w=8, by=(-4, -4)) for y in (340, 366)) + shape("M222 392H290Q284 420 256 420Q228 420 222 392Z", "#4A4F60", w=8)
    return bulb + face(256, 186, 1.1, "sick", INK, "#B7A0B0") + line("M70 90l-34 -20M54 180H14M442 90l34 -20M458 180h40", "#6E7386", 11) + under("መብራት ጠፋ!", 520, YELLOW, NIGHT)


@sticker("life_network", "life", "ኔትወርክ የለም", "No network", "network,internet,ኢንተርኔት,wifi,signal,funny")
def _():
    bars = "".join(shape(box(150 + k * 58, 236 - k * 46, 40, 62 + k * 46, 8), GREEN if k == 0 else "#C9CED6", w=8, by=(-4, -4)) for k in range(4))
    return shape(box(104, 20, 304, 400, 40), "#3A3F55", w=11, by=(-8, -8)) + plain(box(128, 54, 256, 318, 14), "#EAF5FC") + bars + face(256, 336, .62, "cry", INK, PINK, 48) + line("M330 80L396 146M396 80L330 146", INK, 32) + line("M330 80L396 146M396 80L330 146", RED, 16) + under("ኔትወርክ የለም", 520, WHITE, RED)


@sticker("life_traffic", "life", "ትራፊክ ይዞኛል", "Stuck in traffic", "ትራፊክ ላይ ነኝ,traffic,መንገድ,car,መኪና,late,አረፈድኩ")
def _():
    car = lambda x, y, s, c, m: group(shape("M-120 20Q-116 -34 -72 -40L-46 -96Q-40 -108 -24 -108H44Q60 -108 68 -96L94 -40Q124 -34 126 20V52H-120Z", c, w=10, by=(-7, -7), inside=plain("M-46 -44L-26 -92H46L70 -44Z", "#CDEBFB")) + "".join(shape(ell(p, 54, 28), "#2F2B33", w=8) + plain(ell(p, 54, 11), "#C9CED6") for p in (-66, 72)) + face(6, 4, .62, m, INK, PINK, 44), x, y, s, about=(0, 0))
    light_ = shape(box(404, 16, 76, 176, 18), "#3A3F55", w=9, by=(-5, -5)) + "".join(shape(ell(442, y, 21), c, w=6, by=(-2, -3)) for y, c in ((52, RED), (104, "#5E6275"), (156, "#5E6275"))) + line("M442 196V330", INK, 21)
    return light_ + car(118, 150, .78, "#7CC7F2", "sleep") + car(300, 218, .92, YELLOW, "angry") + car(170, 334, 1.12, RED, "meh") + puff(24, 390, .9) + under("ትራፊክ ይዞኛል", 500, YELLOW, RED)


@sticker("life_broke", "life", "ብር የለኝም", "I'm broke", "ብር,money,ገንዘብ,broke,ድሃ,funny")
def _():
    wallet = shape("M60 150Q60 112 98 112H404Q446 112 446 154V370Q446 412 404 412H102Q60 412 60 370Z", "#A8693A", w=11, by=(-11, -11), inside=line("M82 150V382Q82 392 94 392H412Q424 392 424 382V154Q424 136 410 136H96Q82 136 82 150Z", "#F0C68E", 5, 'stroke-dasharray="14 12"')) + shape("M348 222H470V304H348Q316 300 316 263Q316 226 348 222Z", "#8A5232", w=10, by=(-6, -6)) + shape(ell(362, 263, 15), YELLOW, w=7, by=(-2, -3))
    moth = group(shape("M0 0Q-54 -52 -62 -8Q-60 24 0 6ZM0 0Q54 -52 62 -8Q60 24 0 6Z", "#E7D9C3", w=7, by=(-3, -3)) + shape(ell(0, 2, 8, 22), BROWN, w=6), 420, 46, .9, 14, (0, 0)) + line("M382 82Q340 96 330 60Q320 36 296 54", INK, 6, 'stroke-dasharray="2 14"')
    return wallet + moth + face(196, 262, .96, "cry") + under("ብር የለኝም", 520, WHITE, GREEN)


@sticker("life_news", "life", "ሰበር ዜና", "Breaking news", "ዜና,news,breaking,ወሬ,gossip,tv")
def _():
    tv = line("M196 92L140 20M316 92L372 20", INK, 13) + shape(ell(138, 18, 12), RED, w=6) + shape(ell(374, 18, 12), RED, w=6) + shape(box(36, 88, 440, 304, 40), "#3A3F55", w=11, by=(-8, -9)) + shape(box(64, 116, 384, 248, 22), RED, w=8, by=(0, 0), inside="".join(plain(poly((x, 380), (x + 40, 380), (x + 130, 100), (x + 90, 100)), "#EE5A4E") for x in range(-60, 460, 90)))
    return tv + shape(box(128, 390, 50, 34, 8), "#3A3F55", w=9) + shape(box(334, 390, 50, 34, 8), "#3A3F55", w=9) + words("ሰበር", 256, 222, 100, YELLOW, w=11) + shape(box(48, 254, 416, 96, 10), WHITE, w=10, by=(0, -7)) + plain(outline("ዜና!", 256, 330, 88, 4), RED) + line("M8 180l-34 -14M4 240h-40M504 180l34 -14M508 240h40", RED, 12)


@sticker("life_battery", "life", "ባትሪዬ ሊያልቅ ነው", "My battery is dying", "ባትሪ,battery,ቻርጅ,charge,phone,ስልክ")
def _(): return shape(box(172, 16, 168, 44, 12), "#C9CED6", w=10, by=(-5, -5)) + shape(box(110, 52, 292, 370, 42), WHITE, "#DCE3E6", 12, (-11, -10), inside=plain(box(110, 340, 292, 90), RED) + plain(box(110, 340, 292, 12), "#EE5A4E")) + face(256, 216, 1.2, "sweat") + under("ባትሪዬ ሊያልቅ ነው", 520, YELLOW, RED, 88)


@sticker("life_monday", "life", "ሰኞ ነው...", "It's Monday...", "ሰኞ,monday,work,ሥራ,tired,ጠዋት")
def _():
    bell = lambda s: shape(ell(256 + s * 98, 74, 62, 50), "#C9CED6", w=10, by=(-6, -7))
    return bell(-1) + bell(1) + line("M256 66V30", INK, 24) + line("M160 382L116 436M352 382L396 436", INK, 34) + line("M160 382L116 436M352 382L396 436", "#C9CED6", 15) + shape(ell(256, 240, 176), RED, w=11, by=(-13, -13)) + shape(ell(256, 240, 136), WHITE, w=9, by=(-7, -8)) + "".join(line(f"M{256 + 112 * math.cos(math.radians(k)):.0f} {240 + 112 * math.sin(math.radians(k)):.0f}L{256 + 124 * math.cos(math.radians(k)):.0f} {240 + 124 * math.sin(math.radians(k)):.0f}", INK, 9) for k in range(0, 360, 30)) + face(256, 244, .98, "meh", gap=48) + line("M40 150q-26 30 -18 70M472 150q26 30 18 70", INK, 12) + under("ሰኞ ነው...", 536, SKY, NIGHT)


@sticker("life_friday", "life", "አርብ ነው!", "It's Friday!", "አርብ,friday,weekend,ቅዳሜ,party,ደስታ")
def _():
    from mascots import buni
    return confetti(51, 28, (256, 270, 205)) + group(buni("laugh", "up", hat=party_hat(256, 78, .92)), 0, -10, .94) + under("አርብ ነው!", 520, YELLOW, "#7A3DA0", 116)


@sticker("life_work", "life", "ሥራ ላይ ነኝ", "I'm at work", "ሥራ,work,busy,ስብሰባ,meeting,office,laptop")
def _(): return shape(box(76, 60, 360, 260, 26), "#3A3F55", w=11, by=(-8, -8)) + plain(box(100, 84, 312, 212, 10), "#CDEBFB") + face(256, 186, 1.16, "think") + shape("M30 330H482L502 382Q504 404 480 404H32Q8 404 10 382Z", "#C9CED6", w=11, by=(-7, -7)) + shape(box(206, 332, 100, 22, 8), "#9AA3B0", w=6, by=(0, 0)) + sini(456, 290, .56) + steam(456, 240, 42) + under("ሥራ ላይ ነኝ", 506, YELLOW, "#2E6FB5")


@sticker("life_driving", "life", "እየነዳሁ ነው", "I'm driving", "መኪና,drive,car,busy,መንገድ,later")
def _():
    wheel = path(ell(256, 220, 158), stroke=INK, w=66) + path(ell(256, 220, 158), stroke="#4A4F66", w=45) + path(ell(250, 212, 160), stroke="#6B7290", w=8) + line("M110 220H402M256 220V366", INK, 58) + line("M110 220H402M256 220V366", "#4A4F66", 38) + shape(ell(256, 220, 76), RED, w=10, by=(-7, -8)) + face(256, 220, .72, "cool", INK, PINK, 42)
    hands = "".join(shape(ell(x, 176, 36, 42), "#A9693F", w=10, by=(-5, -6)) + line(f"M{x - 20} 160h38M{x - 22} 178h40M{x - 20} 196h36", dark("#A9693F", .4), 6) for x in (104, 408))
    return wheel + hands + under("እየነዳሁ ነው", 510, YELLOW, GREEN)


@sticker("life_trophy", "life", "ዋንጫው የኛ ነው!", "The cup is ours!", "ዋንጫ,trophy,win,አሸነፍን,football,ኳስ,champion")
def _(): return confetti(61, 26, (256, 230, 200)) + trophy(256, 236, 1.7) + face(256, 176, .8, "joy", gap=40) + under("ዋንጫው የኛ ነው!", 526, YELLOW, GREEN, 96)


@sticker("life_lost", "life", "ተሸነፍን", "We lost", "ኳስ,football,sad,lose,አዘንኩ")
def _(): return shape(ell(256, 420, 178, 26), "#8AD3F7", w=9, by=(0, -7)) + shape(ell(256, 226, 186), WHITE, "#D5DADF", 0, (-18, -18)) + ball(256, 226, 186, 0) + shape(ell(256, 236, 118, 96), WHITE, w=0, by=(0, 0)) + face(256, 226, 1.1, "cry") + under("ተሸነፍን", 530, SKY, NIGHT, 116)


@sticker("life_hundred", "life", "መቶ በመቶ!", "One hundred percent!", "100,percent,perfect,ትክክል,true")
def _(): return group(words("100", 256, 280, 250, RED, rim=YELLOW, w=20), angle=-8) + line("M110 330Q256 284 420 306M150 372Q270 336 390 350", INK, 27) + line("M110 330Q256 284 420 306M150 372Q270 336 390 350", RED, 13) + under("መቶ በመቶ!", 492, YELLOW, RED)


@sticker("life_topup", "life", "ካርድ ሙላልኝ", "Top up my phone", "ካርድ,airtime,credit,phone,ስልክ,ብር")
def _():
    card = group(shape(box(-190, -112, 380, 224, 22), GREEN, w=11, by=(-8, -9), inside=plain(box(-200, 30, 400, 100), YELLOW)) + plain(outline("100 ብር", -82, -32, 60, 2), WHITE) + shape(box(-160, 52, 230, 38, 8), "#C9CED6", w=6, by=(0, 0), inside="".join(line(f"M{x} 46l-18 50", "#AAB1BC", 7) for x in range(-150, 100, 18))), 256, 176, 1, -9, (0, 0))
    return card + group(face(366, 156, .82, "plead", INK, PINK, 38), 0, 0) + under("ካርድ ሙላልኝ", 430, WHITE, RED) + sparkle(56, 330, 24) + sparkle(470, 316, 30)


@sticker("life_exam", "life", "ፈተና አለብኝ", "I have an exam", "ፈተና,exam,study,ጥናት,stress,school,ተማሪ")
def _():
    stack = "".join(shape(box(x, y, w, 50, 10), c, w=10, by=(-6, -7)) + plain(box(x + w - 60, y + 9, 46, 32, 4), CREAM) for x, y, w, c in ((84, 366, 344, RED), (104, 316, 312, GREEN), (92, 266, 330, "#2E6FB5")))
    return stack + group(shape(box(146, 34, 220, 240, 14), WHITE, "#DCE3E6", 10, (-8, -8)) + face(256, 138, .98, "sweat", gap=46) + "".join(line(f"M176 {y}H{e}", "#C4CBD2", 7) for y, e in ((214, 336), (238, 300))) + words("F", 350, 76, 74, RED, w=9), angle=6) + under("ፈተና አለብኝ", 520, YELLOW, INK)
