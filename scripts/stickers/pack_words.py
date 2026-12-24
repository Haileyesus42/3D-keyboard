"""Everyday words in Amharic, Tigrinya and Afaan Oromo."""
from props import *
from mascots import buni, anbessa, hand, CLAY, FUR

STICKERS = []
sticker = registry(STICKERS)


def size_for(text, room, most): return fit(text, room, most, 4)


def bubble(text, fill=WHITE, ink=INK, tail=-1, mood=None, most=112):
    """A speech bubble; with a mood it gets a small face under the words."""
    d = f"M96 96H416Q476 96 476 156V292Q476 352 416 352H{256 + tail * -10}Q{256 + tail * 60} 440 {256 + tail * 150} 452Q{256 + tail * 112} 404 {256 + tail * 110} 352H96Q36 352 36 292V156Q36 96 96 96Z" if tail < 0 else f"M96 96H416Q476 96 476 156V292Q476 352 416 352H366Q368 404 406 452Q316 440 266 352H96Q36 352 36 292V156Q36 96 96 96Z"
    size = size_for(text, 380, most)
    y = 224 + size * (.3 if not mood else .02)
    return shape(d, fill, w=12, by=(-9, -11)) + plain(outline(text, 256, y, size, 4), ink) + (face(256, y + 62, .74, mood) if mood else "")


def burst(text, fill=YELLOW, letters=WHITE, points=14, most=150, turn=-6):
    size = size_for(text, 372, most)
    return group(shape(star_d(256, 256, 250, points, .78, turn), fill, w=13, by=(-12, -13)) + path(star_d(256, 256, 214, points, .8, turn), stroke=light(fill, .45), w=6) + words(text, 256, 256 + size * .3, size, letters), angle=turn)


def stamp(text, color=GREEN, mark="", most=100):
    size = size_for(text, 350, most)
    half = max(150, width(text, size, 4) / 2 + 44)
    return group(shape(box(256 - half, 176, 2 * half, 160, 26), color, w=12, by=(-7, -9)) + path(box(256 - half + 17, 193, 2 * half - 34, 126, 16), stroke=light(color, .55), w=6) + plain(outline(text, 256, 256 + size * .31, size, 4), WHITE) + mark, angle=-7)


def plate(lines, fill=GREEN, letters=YELLOW, extra="", most=92, ground=CREAM):
    """Words between two woven bands."""
    n = len(lines)
    h = 74 + 92 * n + 60
    top = 256 - h / 2
    text = "".join(words(t, 256, top + 72 + 88 * (k + .5) + size_for(t, 400, most) * .3, size_for(t, 400, most), letters, w=9) for k, t in enumerate(lines))
    return shape(box(14, top, 484, h, 32), ground, w=11, by=(0, -8)) + tibeb(34, top + 15, 444, 40) + tibeb(34, top + h - 55, 444, 40) + text + extra


def arch(text, fill=YELLOW, rim=RED, under="", most=130, bend=46):
    size = size_for(text, 430, most)
    return words(text, 256, 300, size, fill, rim=rim, bend=bend) + under


def over(kind, mood, text, fill=YELLOW, rim=RED, most=116):
    i, size = uid("k"), size_for(text, 440, most)
    art, color = (buni(mood, "none", ring=False), dark(CLAY, .1)) if kind == "buni" else (anbessa(mood, "none", tail=False), FUR)
    cut = 420 if kind == "buni" else 344
    clipped = f'<clipPath id="{i}"><rect x="-128" y="-128" width="768" height="{cut + 128}"/></clipPath><g clip-path="url(#{i})">{art}</g>'
    y = cut + 22 + size * .74
    return clipped + words(text, 256, y, size, fill, rim=rim) + hand(150, cut + 2, color, 23) + hand(362, cut + 2, color, 23)


def pin(text, fill=RED, letters=WHITE):
    return shape(ell(256, 420, 92, 22), "#8FD3A5", w=9, by=(0, -5)) + shape("M256 418Q128 270 128 168Q132 44 256 40Q380 44 384 168Q384 270 256 418Z", fill, w=11, by=(-12, -12), shine=(176, 116, 13, 30, 42)) + shape(ell(256, 166, 84), WHITE, w=9, by=(-6, -7)) + face(256, 160, .86, "think") + words(text, 256, 534, size_for(text, 420, 104), letters, rim=fill)


def hand_stop(text):
    palm = "M150 300V150Q152 126 172 126Q192 128 192 150V96Q194 72 216 72Q238 74 238 96V78Q240 54 262 54Q284 56 284 78V102Q286 82 306 82Q328 84 328 106V226L352 186Q368 168 386 178Q400 190 390 210L336 330Q312 390 246 390Q160 388 150 300Z"
    return shape(palm, "#B97749", w=11, by=(-10, -9)) + line("M192 150V236M238 96V232M284 102V234", INK, 8) + words(text, 256, 500, size_for(text, 420, 124), RED, rim=WHITE) + line("M96 110L60 80M84 170H40M420 90L450 58M436 146L482 134", RED, 12)


# ---- Amharic ------------------------------------------------------------------
@sticker("word_awo", "words", "አዎ!", "Yes!", "አዎን,yes,yeah")
def _(): return burst("አዎ!", GREEN, YELLOW)


@sticker("word_ayhonim", "words", "አይሆንም!", "No way!", "አይ,no,never")
def _(): return burst("አይሆንም!", RED, WHITE, 16)


@sticker("word_betam_tiru", "words", "በጣም ጥሩ!", "Very good!", "ጥሩ,good,great,nice")
def _(): return over("anbessa", "joy", "በጣም ጥሩ!", YELLOW, GREEN)


@sticker("word_lik", "words", "ልክ ነው", "That's right", "ትክክል,right,correct,true")
def _(): return stamp("ልክ ነው", GREEN, line("M392 130L424 172L500 78", INK, 40) + line("M392 130L424 172L500 78", YELLOW, 21), 112)


@sticker("word_endet", "words", "እንዴት ነው?", "How is it going?", "ሰላምታ,how are you,hello")
def _(): return bubble("እንዴት ነው?", YELLOW, INK, -1, "happy")


@sticker("word_dehna", "words", "ደህና ነኝ", "I'm fine", "ደህና,fine,good,ሰላም ነኝ")
def _(): return bubble("ደህና ነኝ", "#BFE8CB", INK, 1, "joy")


@sticker("word_min_addis", "words", "ምን አዲስ?", "What's new?", "ሰላምታ,news,what's up")
def _(): return over("buni", "wink", "ምን አዲስ?", YELLOW, RED)


@sticker("word_minim", "words", "ምንም አይደል", "You're welcome", "ችግር የለም,no problem,welcome")
def _(): return bubble("ምንም አይደል", "#CDEBFB", INK, 1, "wink")


@sticker("word_chigir_yelem", "words", "ችግር የለም", "No problem", "ምንም አይደል,ok,relax,no worries")
def _(): return over("anbessa", "cool", "ችግር የለም", SKY, WHITE)


@sticker("word_where_m", "words", "የት ነህ?", "Where are you? (to him)", "where,location,ቦታ,map")
def _(): return pin("የት ነህ?", "#2E86C1")


@sticker("word_where_f", "words", "የት ነሽ?", "Where are you? (to her)", "where,location,ቦታ,map")
def _(): return pin("የት ነሽ?", ROSE)


@sticker("word_koy", "words", "ቆይ!", "Wait!", "ጠብቅ,wait,stop,ቆዪ")
def _(): return hand_stop("ቆይ ቆይ!")


@sticker("word_kum", "words", "ቁም!", "Stop!", "stop,ተው,sign")
def _(): return line("M256 400V500", INK, 34) + line("M256 400V500", "#C9CED6", 17) + shape(poly(*[(round(256 + 200 * math.cos(math.radians(a))), round(226 + 200 * math.sin(math.radians(a)))) for a in range(22, 382, 45)]), RED, w=12, by=(-9, -10)) + path(poly(*[(round(256 + 172 * math.cos(math.radians(a))), round(226 + 172 * math.sin(math.radians(a)))) for a in range(22, 382, 45)]), stroke=WHITE, w=10) + plain(outline("ቁም!", 256, 272, 142, 4), WHITE)


@sticker("word_ayzon", "words", "አይዞን!", "Hang in there!", "አይዞህ,አይዞሽ,courage,support,በርታ")
def _(): return arch("አይዞን!", WHITE, ROSE, heart(256, 392, 58) + flower(120, 380, 48, turn=8) + flower(392, 380, 48, turn=-8), 140)


@sticker("word_ere", "words", "ኧረ!", "Come on!", "እረ,hey,what,really")
def _(): return burst("ኧረ!", ORANGE, WHITE, 11)


@sticker("word_enhid", "words", "እንሂድ!", "Let's go!", "go,ሂድ,ጉዞ,travel,ኑ")
def _(): return group(shape("M40 176H300V104L484 256L300 408V336H40Q66 256 40 176Z", GREEN, w=12, by=(-9, -11)) + words("እንሂድ!", 240, 286, size_for("እንሂድ!", 330, 104), YELLOW), angle=-5) + line("M10 420H120M30 460H170", GREEN, 13)


@sticker("word_melkam_ken", "words", "መልካም ቀን", "Have a good day", "ቀን,day,good morning,ጠዋት")
def _(): return sun(256, 176, 122, 16) + face(256, 176, 1.2, "joy") + cloud(108, 300, 1.15) + cloud(404, 300, 1.15) + words("መልካም ቀን", 256, 432, size_for("መልካም ቀን", 450, 104), YELLOW, rim="#E0702B")


@sticker("word_melkam_mishit", "words", "መልካም ምሽት", "Good evening", "ምሽት,evening,night,ማታ")
def _(): return moon(250, 170, 134) + face(196, 200, .78, "calm") + star(368, 90, 34) + star(420, 190, 22) + sparkle(96, 60, 22) + cloud(368, 296, 1.0, "#CBD6F2") + words("መልካም ምሽት", 256, 430, size_for("መልካም ምሽት", 460, 100), YELLOW, rim=NIGHT)


@sticker("word_melkam_edil", "words", "መልካም እድል", "Good luck", "እድል,luck,ይቅናህ,exam")
def _(): return "".join(star(x, y, r, c) for x, y, r, c in ((256, 120, 92, YELLOW), (116, 176, 48, "#7CC7F2"), (396, 176, 48, PINK))) + face(256, 130, .74, "wink") + words("መልካም እድል", 256, 356, size_for("መልካም እድል", 460, 104), WHITE, rim=GREEN)


@sticker("word_welcome", "words", "እንኳን ደህና መጡ", "Welcome", "welcome,እንግዳ,ሰላምታ")
def _(): return plate(["እንኳን", "ደህና መጡ!"], letters=RED, extra=flower(30, 100, 54, turn=12) + flower(482, 412, 54, turn=30))


@sticker("word_temesgen", "words", "እግዚአብሔር ይመስገን", "Thanks be to God", "ተመስገን,faith,እምነት,pray,God")
def _(): return rays(256, 256, 120, 330, 20, "#FCE3A0") + plate(["እግዚአብሔር", "ይመስገን"], letters=GOLD, most=84)


@sticker("word_inshallah", "words", "ኢንሻአላህ", "Inshallah", "faith,እምነት,God willing,ኢንሻላህ")
def _(): return stamp("ኢንሻአላህ", "#16806E", moon(466, 134, 44, YELLOW, 8), 110)


@sticker("word_mashallah", "words", "ማሻአላህ", "Mashallah", "faith,እምነት,beautiful,ማሻላህ")
def _(): return arch("ማሻአላህ", YELLOW, "#16806E", sparkle(96, 150, 30) + sparkle(420, 146, 36) + "".join(flower(x, 392, 42, 7, c, YELLOW, 6) for x, c in ((160, "#7CC7F2"), (256, WHITE), (352, "#7CC7F2"))), 130)


@sticker("word_des", "words", "ደስ ይላል!", "How lovely!", "ደስታ,happy,nice,lovely")
def _(): return arch("ደስ ይላል!", YELLOW, "#7A3DA0", shape(ell(256, 396, 92), YELLOW, "#E8A01F", 10, (-9, -10)) + face(256, 384, 1.0, "love", gap=40) + flower(92, 376, 50, turn=5) + flower(420, 376, 50, turn=-5), 126)


@sticker("word_agreed", "words", "ተስማምተናል", "It's a deal", "እሺ,deal,agreed,ok,handshake")
def _():
    arm_ = lambda s, c, k: shape(poly((256 + s * 236, 118), (256 + s * 236, 250), (256 + s * 120, 262), (256 + s * 106, 130)), c, w=10, by=(-6, -7)) + shape(poly((256 + s * 122, 122), (256 + s * 122, 268), (256 + s * 94, 268), (256 + s * 94, 122)), WHITE, w=9, by=(-3, -4))
    shake = shape("M150 140Q214 110 262 140L352 218Q368 244 344 258Q330 264 316 254Q322 280 296 284Q286 286 276 276Q274 300 250 296Q206 280 160 244Z", "#8A5232", w=10, by=(-6, -7)) + shape("M362 140Q306 116 262 136L216 180Q206 204 232 210Q258 208 282 184L352 246Z", "#C98A59", w=10, by=(-6, -7)) + line("M316 254L286 226M276 276L248 250", INK, 7)
    return arm_(-1, "#2E6FB5", 0) + arm_(1, "#0E8A4A", 1) + shake + words("ተስማምተናል", 256, 408, size_for("ተስማምተናል", 460, 104), YELLOW, rim=RED)


@sticker("word_really", "words", "የምር?", "Seriously?", "እውነት,really,እውነትህን ነው,ገረመኝ")
def _(): return bubble("የምር?", "#FFD9E2", INK, -1, "wow", 104)


@sticker("word_girum", "words", "ግሩም!", "Wonderful!", "ግሩም ነው,wonderful,excellent,wow")
def _(): return burst("ግሩም!", "#2E86C1", YELLOW, 18)


@sticker("word_bertu", "words", "በርቱ!", "Keep it up!", "በርታ,በርቺ,strong,support,ጎበዝ")
def _():
    arm_ = shape("M96 300Q70 210 128 130Q148 96 186 108Q214 122 206 158Q200 178 178 180L172 214Q240 176 304 196Q380 222 392 300Q300 372 178 352Q118 340 96 300Z", "#A9693F", w=11, by=(-11, -11), shine=(268, 226, 12, 32, 78)) + line("M206 158Q180 150 160 160M178 180Q160 176 150 182M172 214Q168 250 190 262", INK, 8)
    return group(arm_, 10, -20, 1.04) + line("M56 110L22 84M74 66L58 28M360 150l34 -30M396 200h42", RED, 12) + words("በርቱ!", 256, 474, 132, YELLOW, rim=GREEN)


# ---- Tigrinya --------------------------------------------------------------------
@sticker("ti_kemey", "tigrinya", "ከመይ ኣለኹም?", "How are you? (Tigrinya)", "ትግርኛ,tigrinya,ሰላምታ,hello,ከመይ")
def _(): return bubble("ከመይ ኣለኹም?", YELLOW, INK, -1, "happy")


@sticker("ti_yeqenyeley", "tigrinya", "የቐንየለይ", "Thank you (Tigrinya)", "ትግርኛ,tigrinya,ምስጋና,thanks")
def _(): return over("buni", "calm", "የቐንየለይ", YELLOW, RED)


@sticker("ti_ewe", "tigrinya", "እወ!", "Yes! (Tigrinya)", "ትግርኛ,tigrinya,yes")
def _(): return burst("እወ!", GREEN, YELLOW, 13)


@sticker("ti_ayfal", "tigrinya", "ኣይፋል!", "No! (Tigrinya)", "ትግርኛ,tigrinya,no")
def _(): return burst("ኣይፋል!", RED, WHITE, 16)


@sticker("ti_hiray", "tigrinya", "ሕራይ", "Okay (Tigrinya)", "ትግርኛ,tigrinya,ok")
def _(): return over("anbessa", "wink", "ሕራይ!", YELLOW, GREEN, 124)


@sticker("ti_yiqreta", "tigrinya", "ይቕሬታ", "Sorry (Tigrinya)", "ትግርኛ,tigrinya,sorry,apology")
def _(): return over("anbessa", "plead", "ይቕሬታ", SKY, WHITE, 124)


@sticker("ti_yohana", "tigrinya", "ዮሃና!", "Congratulations! (Tigrinya)", "ትግርኛ,tigrinya,congrats,ሓጎስ,party")
def _(): return confetti(41, 26, (256, 262, 190)) + arch("ዮሃና!", YELLOW, "#7A3DA0", group(trophy(256, 420, .72), 0, 0), 150)


@sticker("ti_tsibuq", "tigrinya", "ጽቡቕ!", "Good! (Tigrinya)", "ትግርኛ,tigrinya,good,nice")
def _(): return burst("ጽቡቕ!", "#2E86C1", YELLOW, 18)


@sticker("ti_dehan", "tigrinya", "ደሓን ሕደሩ", "Good night (Tigrinya)", "ትግርኛ,tigrinya,ለይቲ,night,sleep")
def _(): return moon(250, 170, 134) + face(196, 200, .78, "sleep") + zzz(330, 150, .7) + star(96, 74, 24) + words("ደሓን ሕደሩ", 256, 414, size_for("ደሓን ሕደሩ", 450, 104), YELLOW, rim=NIGHT)


@sticker("ti_morning", "tigrinya", "ከመይ ሓዲርኩም", "Good morning (Tigrinya)", "ትግርኛ,tigrinya,morning,ንግሆ,ሰላምታ")
def _(): return sun(256, 176, 122, 16) + face(256, 176, 1.2, "happy") + cloud(108, 300, 1.15) + cloud(404, 300, 1.15) + words("ከመይ ሓዲርኩም", 256, 432, size_for("ከመይ ሓዲርኩም", 460, 100), YELLOW, rim="#E0702B")


@sticker("ti_enqua", "tigrinya", "እንቋዕ ሓጎሰኩም", "Congratulations to you all (Tigrinya)", "ትግርኛ,tigrinya,congrats,ሓጎስ,ምረቓ")
def _(): return plate(["እንቋዕ", "ሓጎሰኩም!"], letters=GREEN, extra=flower(30, 100, 54, turn=12) + flower(482, 412, 54, turn=30))


@sticker("ti_rihus", "tigrinya", "ርሑስ በዓል", "Happy holiday (Tigrinya)", "ትግርኛ,tigrinya,በዓል,holiday,ሓድሽ ዓመት")
def _(): return "".join(flower(x, y, r, turn=t) for x, y, r, t in ((256, 120, 84, 0), (130, 170, 62, 14), (382, 170, 62, -14))) + leaf(56, 220, 1.0, -70) + leaf(456, 220, 1.0, 70) + words("ርሑስ በዓል", 256, 344, size_for("ርሑስ በዓል", 460, 112), YELLOW, rim=RED)


# ---- Afaan Oromo --------------------------------------------------------------------
@sticker("om_akkam", "oromo", "Akkam jirtu?", "How are you? (Oromo)", "oromo,ኦሮምኛ,akkam,hello,nagaa")
def _(): return bubble("Akkam jirtu?", YELLOW, INK, -1, "happy")


@sticker("om_galatoomaa", "oromo", "Galatoomaa", "Thank you (Oromo)", "oromo,ኦሮምኛ,galatoomi,thanks")
def _(): return over("buni", "calm", "Galatoomaa!", YELLOW, RED)


@sticker("om_eeyyee", "oromo", "Eeyyee!", "Yes! (Oromo)", "oromo,ኦሮምኛ,yes")
def _(): return burst("Eeyyee!", GREEN, YELLOW, 15)


@sticker("om_lakki", "oromo", "Lakki!", "No! (Oromo)", "oromo,ኦሮምኛ,no")
def _(): return burst("Lakki!", RED, WHITE, 16)


@sticker("om_tole", "oromo", "Tole!", "Okay! (Oromo)", "oromo,ኦሮምኛ,ok")
def _(): return over("anbessa", "wink", "Tole!", YELLOW, GREEN, 130)


@sticker("om_dhiifama", "oromo", "Dhiifama", "Sorry (Oromo)", "oromo,ኦሮምኛ,sorry")
def _(): return over("anbessa", "plead", "Dhiifama", SKY, WHITE, 120)


@sticker("om_gammaddan", "oromo", "Baga gammaddan!", "Congratulations! (Oromo)", "oromo,ኦሮምኛ,congrats")
def _(): return confetti(43, 24, (256, 256, 215)) + plate(["Baga", "gammaddan!"], letters=GREEN)


@sticker("om_halkan", "oromo", "Halkan gaarii", "Good night (Oromo)", "oromo,ኦሮምኛ,night,sleep")
def _(): return moon(250, 170, 134) + face(196, 200, .78, "sleep") + zzz(330, 150, .7) + star(96, 74, 24) + words("Halkan gaarii", 256, 414, size_for("Halkan gaarii", 450, 96), YELLOW, rim=NIGHT)


@sticker("om_guyyaa", "oromo", "Guyyaa gaarii", "Have a good day (Oromo)", "oromo,ኦሮምኛ,day,morning")
def _(): return sun(256, 176, 122, 16) + face(256, 176, 1.2, "joy") + cloud(108, 300, 1.15) + cloud(404, 300, 1.15) + words("Guyyaa gaarii", 256, 432, size_for("Guyyaa gaarii", 460, 96), YELLOW, rim="#E0702B")


@sticker("om_dhuftan", "oromo", "Baga nagaan dhuftan", "Welcome (Oromo)", "oromo,ኦሮምኛ,welcome")
def _(): return plate(["Baga nagaan", "dhuftan!"], letters=RED, extra=flower(30, 100, 54, turn=12) + flower(482, 412, 54, turn=30))


@sticker("om_ayyaana", "oromo", "Ayyaana gaarii", "Happy holiday (Oromo)", "oromo,ኦሮምኛ,holiday,በዓል")
def _(): return "".join(flower(x, y, r, turn=t) for x, y, r, t in ((256, 120, 84, 0), (130, 170, 62, 14), (382, 170, 62, -14))) + leaf(56, 220, 1.0, -70) + leaf(456, 220, 1.0, 70) + words("Ayyaana gaarii", 256, 344, size_for("Ayyaana gaarii", 460, 100), YELLOW, rim=GREEN)


# ---- English ------------------------------------------------------------------------
@sticker("en_hello", "english", "Hello!", "Hello!", "hi,hey,ሰላም")
def _(): return over("buni", "happy", "Hello!", YELLOW, RED, 130)


@sticker("en_thanks", "english", "Thank you", "Thank you", "thanks,ty,አመሰግናለሁ")
def _(): return arch("Thank you!", WHITE, ROSE, heart(256, 392, 56) + flower(130, 384, 46, turn=8) + flower(382, 384, 46, turn=-8), 124)


@sticker("en_yes", "english", "Yes!", "Yes!", "yeah,yep,አዎ")
def _(): return burst("YES!", GREEN, YELLOW, 13)


@sticker("en_no", "english", "No!", "No!", "nope,never,አይ")
def _(): return burst("NO!", RED, WHITE, 15)


@sticker("en_ok", "english", "OK", "OK", "okay,fine,እሺ")
def _(): return over("anbessa", "cool", "OK!", YELLOW, GREEN, 140)


@sticker("en_omg", "english", "OMG", "Oh my God", "wow,shock,ወይ ጉድ")
def _(): return over("anbessa", "wow", "OMG!", WHITE, RED, 136)


@sticker("en_lol", "english", "LOL", "Laughing out loud", "haha,funny,ሳቅ")
def _(): return over("buni", "laugh", "LOL!", YELLOW, "#7A3DA0", 140)


@sticker("en_love_you", "english", "Love you", "Love you", "love,heart,ፍቅር")
def _(): return shape(heart_d(256, 252, 206), ROSE, w=12, by=(-17, -17), shine=(128, 158, 20, 46, 42)) + words("Love", 256, 220, 112, WHITE, w=11, shade=False) + words("you!", 256, 316, 96, WHITE, w=11, shade=False) + heart(66, 404, 30, PINK) + heart(446, 404, 36, PINK)


@sticker("en_good_morning", "english", "Good morning", "Good morning", "morning,sun,እንደምን አደሩ")
def _(): return sun(256, 176, 122, 16) + face(256, 176, 1.2, "wink") + cloud(108, 300, 1.15) + cloud(404, 300, 1.15) + words("Good morning", 256, 432, size_for("Good morning", 460, 96), YELLOW, rim="#E0702B")


@sticker("en_good_night", "english", "Good night", "Good night", "night,sleep,ደህና እደሩ")
def _(): return over("buni", "sleep", "Good night", YELLOW, NIGHT) + zzz(420, 180, .8)


@sticker("en_sorry", "english", "Sorry", "Sorry", "apology,ይቅርታ")
def _(): return bubble("Sorry!", "#CDEBFB", INK, -1, "plead", 120)


@sticker("en_birthday", "english", "Happy birthday", "Happy birthday", "birthday,party,ልደት")
def _(): return confetti(71, 26, (256, 250, 200)) + over("anbessa", "joy", "Happy birthday!", YELLOW, "#7A3DA0") + party_hat(256, 86, 1.0)


@sticker("en_congrats", "english", "Congrats!", "Congratulations", "well done,graduation,እንኳን ደስ አለህ")
def _(): return confetti(73, 26, (256, 250, 205)) + over("buni", "joy", "Congrats!", YELLOW, GREEN, 120)
