"""People: greetings, feelings and everyday moments."""
from people import *
from props import *

STICKERS = []
sticker = registry(STICKERS)


def pair(left, right, gap=128, scale=.84):
    return group(left, -gap, 0, scale, about=(256, 470)) + group(right, gap, 0, scale, about=(256, 470))


def label(text, fill=YELLOW, rim=RED, y=560, size=96, room=430): return words(text, 256, y, fit(text, room, size, 4), fill, rim=rim)


@sticker("people_selam", "people", "ሰላም", "Hello", "ሰላምታ,hi,wave,ሀበሻ ቀሚስ")
def _(): return person(TONE, "braids", "kemis", "happy", "wave", earrings=True, front=label("ሰላም!", YELLOW, GREEN))


@sticker("people_tena", "people", "ጤና ይስጥልኝ", "Good health to you", "ሰላምታ,hello,doctor,ሐኪም,ጤና")
def _():
    scope = line("M216 262Q214 330 256 336Q298 330 296 262M256 336V372", "#3C4A66", 9) + shape(ell(256, 384, 15), "#C7D0DA", w=6, by=(-2, -3))
    return person(TAN, "bun", "coat", "happy", "wave", front=scope + ribbon("ጤና ይስጥልኝ", 520, "#2E86C1", room=360))


@sticker("people_thanks", "people", "አመሰግናለሁ", "Thank you", "ምስጋና,thanks,እናመሰግናለን,respect")
def _(): return group(person(DEEP, "short", "tunic", "calm", "bow", scarf=True), angle=5, about=(256, 470)) + ribbon("አመሰግናለሁ", 520, GREEN, room=380)


@sticker("people_bless", "people", "እግዜር ይስጥልኝ", "God bless you", "ምስጋና,thanks,ምርቃት,blessing,አባባ")
def _():
    cane = line("M402 470V262Q402 226 372 230Q350 234 352 258", INK, 27) + line("M402 470V262Q402 226 372 230Q350 234 352 258", BROWN, 12)
    return cane + person(DEEP, "elder", "tunic", "happy", "wave", beard=True, scarf=True, front=ribbon("እግዜር ይስጥልኝ", 520, RED, room=400))


@sticker("people_mother", "people", "እናቴ", "My mother", "እማዬ,mom,mother,ፍቅር,love")
def _(): return person(TONE, "elder", "kemis", "calm", "hold", cover="netela", hold=heart(256, 372, 56), front=label("እናቴ", ROSE, WHITE))


@sticker("people_amen", "people", "አሜን", "Amen", "ጸሎት,pray,prayer,faith,እምነት")
def _(): return rays(256, 210, 170, 300, 16, "#FBDD8A") + person(TONE, "short", "kemis", "calm", "pray", cover="netela", front=label("አሜን", YELLOW, WHITE))


@sticker("people_alhamdulillah", "people", "አልሐምዱሊላህ", "Alhamdulillah", "ዱዓ,dua,pray,prayer,faith,እምነት")
def _():
    palms = "".join(group(shape("M-24 26Q-34 -8 -20 -36Q-2 -46 16 -36Q34 -10 22 26Q0 38 -24 26Z", TAN, w=8, by=(-4, -4)) + line("M-6 -34V-8M8 -32V-8", dark(TAN, .35), 5), 256 + s * 44, 350, 1, s * 12, (0, 0)) for s in (-1, 1))
    return person(TAN, "short", "dress", "calm", "hold", "#2FA39A", cover="hijab", front=palms + ribbon("አልሐምዱሊላህ", 520, "#16806E", room=390))


@sticker("people_love", "people", "እወዳችኋለሁ", "I love you all", "ፍቅር,love,ልብ,heart")
def _(): return person(TONE, "puffs", "dress", "love", "cheeks", "#F28AA6", front=heart(80, 330, 34) + heart(438, 316, 40) + heart(462, 232, 22) + ribbon("እወዳችኋለሁ", 520, ROSE, room=370))


@sticker("people_dontknow", "people", "እኔንጃ", "I don't know", "shrug,አላውቅም,idk,ማን ያውቃል")
def _(): return person(DEEP, "locks", "shirt", "think", "shrug", YELLOW, front=label("እኔንጃ", SKY, WHITE))


@sticker("people_enough", "people", "በቃ!", "Enough!", "ንዴት,angry,stop,ተናደድኩ")
def _(): return person(TAN, "bun", "shirt", "angry", "hips", "#8E5BC0", front=label("በቃ!", RED, WHITE) + puff(88, 86, 1.0, -10) + puff(424, 86, 1.0, 10))


@sticker("people_shock", "people", "ወይ ጉድ!", "Oh my goodness", "ገረመኝ,wow,omg,shock,ጉድ")
def _(): return person(RICH, "fade", "shirt", "wow", "head", "#F0803C", front=label("ወይ ጉድ!", YELLOW, RED))


@sticker("people_laugh", "people", "ሃሃሃ", "Hahaha", "ሳቅ,laugh,lol,funny")
def _(): return group(person(RICH, "afro", "shirt", "laugh", "up", "#2E9E6B"), angle=-6, about=(256, 470)) + label("ሃሃሃሃ", YELLOW, RED)


@sticker("people_best", "people", "ያለቀለት", "Top class", "አሪፍ,cool,like,thumbs up,ምርጥ")
def _(): return person(DEEP, "fade", "suit", "cool", "thumb", beard=True, front=label("ያለቀለት!", YELLOW, "#2F3650"))


@sticker("people_tired", "people", "ደከመኝ", "I'm tired", "ድካም,tired,sleep,ደክሞኛል")
def _():
    pillow = shape("M60 372Q50 300 96 312Q256 286 416 312Q462 300 452 372Q466 446 412 430Q256 452 100 430Q46 446 60 372Z", "#8FC4EE", w=10, inside=line("M96 344Q256 324 416 344", "#C5E1F7", 9))
    head = f'<clipPath id="hd"><rect x="60" y="-80" width="400" height="376"/></clipPath><g clip-path="url(#hd)">{person(TONE, "afro", "shirt", "sleep", "none")}</g>'
    return pillow + group(head, 0, 78, 1) + line("M150 372Q256 350 362 372", "#6AA5D6", 8) + zzz(404, 120, .84) + label("ደከመኝ", SKY, WHITE, 540)


@sticker("people_bye", "people", "ቻው", "Bye", "ደህና ሁኑ,goodbye,wave,ciao")
def _(): return person(TAN, "long", "dress", "wink", "wave", RED, front=label("ቻው ቻው!", YELLOW, GREEN))


@sticker("people_coming", "people", "እየመጣሁ ነው", "On my way", "መጣሁ,coming,run,መንገድ")
def _():
    dust = puff(70, 452, 1.1) + puff(22, 420, .7) + line("M40 300h70M20 344h60M56 256h40", INK, 9)
    return dust + group(person(DEEP, "short", "shirt", "sweat", "hips", "#3C8DCB"), 30, 0, 1, 11, (256, 470)) + ribbon("እየመጣሁ ነው", 530, "#E0702B", room=360)


@sticker("people_hungry", "people", "ራበኝ!", "I'm hungry", "ርሃብ,hungry,food,ምግብ")
def _():
    plate = shape(ell(256, 388, 92, 26), WHITE, w=8, by=(0, -6)) + path(ell(256, 384, 58, 14), stroke="#C9CDD2", w=5)
    fork = line("M416 240V390M398 240v36q0 14 18 14t18 -14v-36", INK, 20) + line("M416 240V390M398 240v36q0 14 18 14t18 -14v-36", "#D5DADF", 8)
    return person(TONE, "fade", "shirt", "plead", "hold", "#C74634", front=plate + hand_dot(172, 390, TONE) + hand_dot(340, 390, TONE) + fork + label("ራበኝ!", ORANGE, WHITE))


@sticker("people_goal", "people", "ጎል!", "Goal!", "ኳስ,football,እግር ኳስ,ስፖርት,win")
def _(): return person(TONE, "fade", "jersey", "joy", "up", GREEN, legs=WHITE, front=ball(420, 440, 46, 20) + words("ጎል!", 256, 572, 130, YELLOW, rim=RED), back=confetti(12, 20, (256, 260, 220)))


@sticker("people_gold", "people", "ወርቅ!", "Gold medal", "ሩጫ,run,athletics,win,አሸነፍን,ስፖርት")
def _():
    medal = line("M222 262L256 344L290 262", "#2E5FA8", 15) + shape(ell(256, 368, 32), YELLOW, "#E09A1F", 8, (-5, -6)) + plain(outline("1", 256, 382, 40), "#A8681A")
    return rays(256, 200, 160, 310, 16, "#FBD56B") + person(DEEP, "short", "jersey", "joy", "up", GREEN, legs=RED, front=medal + label("ወርቅ!", YELLOW, GREEN))


@sticker("people_eskista", "people", "እስክስታ", "Eskista", "ጭፈራ,dance,music,ሙዚቃ,ባህል,culture")
def _(): return note(60, 130, 1.3, RED) + note(452, 110, 1.2, GREEN) + group(person(TONE, "braids", "kemis", "joy", "dance", earrings=True), angle=-8, about=(256, 470)) + line("M196 306q-14 -12 -8 -30M320 306q14 -12 8 -30", INK, 7) + label("እስክስታ", YELLOW, RED)


@sticker("people_eskista_pair", "people", "እንጨፍር", "Let's dance", "እስክስታ,ጭፈራ,dance,party,wedding,ሰርግ")
def _(): return note(256, 90, 1.3, ORANGE) + pair(group(person(DEEP, "short", "tunic", "joy", "hips", scarf=True), angle=7, about=(256, 470)), group(person(TONE, "braids", "kemis", "laugh", "hips", earrings=True), angle=-7, about=(256, 470)))


@sticker("people_ceremony", "people", "ቡና እንጠጣ", "Let's have coffee", "ቡና,coffee,buna,ceremony,ጀበና")
def _():
    from mascots import buni
    table = shape(box(76, 420, 360, 58, 14), "#A8693A", w=10, inside=tibeb(60, 438, 400, 24)) + shape(box(104, 474, 34, 40, 6), "#8A5232", w=9) + shape(box(374, 474, 34, 40, 6), "#8A5232", w=9)
    pot = group(buni("happy", "none"), 116, 24, .36, about=(256, 470))
    cups = "".join(group(sini(0, 0, .44), x, 394) .replace('translate(256 256)', 'translate(0 0)').replace('translate(-256 -256)', 'translate(0 0)') for x in (142, 220))
    return person(TONE, "braids", "kemis", "happy", "hips", earrings=True) + table + steam(142, 352, 44) + steam(220, 352, 44) + cups + group(pot, 0, -74) + ribbon("ቡና እንጠጣ", 560, RED, room=330)


@sticker("people_gursha", "people", "ጉርሻ", "Gursha", "ብላ,ብዪ,eat,food,ምግብ,እንጀራ,injera")
def _():
    roll = shape("M322 236Q348 214 376 226L392 262Q364 286 334 272Z", "#D9B28C", w=8, by=(-4, -4), inside=plain(ell(340, 250, 14, 16), "#B5432E"))
    feed = line("M520 320Q470 290 420 262", INK, 60) + line("M520 320Q470 290 420 262", COTTON, 42) + shape("M376 226Q412 214 434 236Q446 266 424 284Q398 292 384 270Z", TAN, w=9, by=(-4, -5)) + line("M388 244q16 -2 24 6M388 260q12 0 20 6", INK, 6)
    return person(DEEP, "short", "tunic", "aah", "rest", scarf=True, front=roll + feed + label("ጉርሻ!", YELLOW, GREEN))


@sticker("people_wedding", "people", "መልካም ጋብቻ", "Happy marriage", "ሰርግ,wedding,ሙሽራ,bride,groom,couple")
def _():
    veil = shape("M150 150Q128 28 256 26Q384 28 362 150Q388 280 420 400Q330 430 256 420Q180 430 92 400Q124 280 150 150Z", "#FFFFFF", "#E9E4F0", 9)
    bride = veil + person(TONE, "bun", "kemis", "shy", "hold", earrings=True, hold=bouquet(256, 392, .56, CREAM, (RED, ROSE, WHITE), YELLOW)) + "".join(shape(ell(x, y, 11), YELLOW, w=5, by=(-2, -2)) for x, y in ((190, 104), (222, 92), (256, 88), (290, 92), (322, 104)))
    groom = person(DEEP, "fade", "suit", "happy", "rest")
    return pair(groom, bride, 112) + heart(256, 74, 40) + ribbon("መልካም ጋብቻ", 520, RED, room=360)


@sticker("people_graduate", "people", "እንኳን ደስ አላችሁ", "Congratulations", "ምረቃ,graduation,ምስራች,congrats")
def _():
    scroll = shape(box(396, 128, 34, 104, 10), CREAM, w=8, by=(-5, -5)) + plain(box(396, 168, 34, 18), RED)
    return confetti(21, 26, (256, 270, 205)) + person(TAN, "long", "gown", "joy", "up", front=group(scroll, angle=18, about=(413, 180)) + hand_dot(410, 214, TAN) + cap(256, 92, 1.02) + ribbon("እንኳን ደስ አላችሁ", 524, RED, room=420))


@sticker("people_student", "people", "መልካም ፈተና", "Good luck in your exam", "ፈተና,exam,study,መልካም እድል,luck,ተማሪ")
def _(): return person(TONE, "braids", "shirt", "wink", "hold", "#2F6FB5", hold=book(256, 384, .8, RED), front=ribbon("መልካም ፈተና", 520, GREEN, room=360))


@sticker("people_baby", "people", "ልጄ", "My baby", "ህፃን,baby,እናት,mother,love,ፍቅር")
def _():
    baby = shape("M196 384Q190 330 256 330Q322 330 316 384Q312 432 256 436Q200 432 196 384Z", "#F7D66B", w=9, by=(-7, -7)) + shape(ell(256, 360, 42, 38), TAN, w=8, by=(-5, -5)) + face(256, 366, .4, "sleep", "#260F08", SOFT, 48) + line("M250 324q-4 -16 10 -18", INK, 7)
    return person(TONE, "bun", "dress", "calm", "hold", "#E4685C", hold=baby, front=heart(430, 150, 28) + heart(92, 190, 22), earrings=True)


@sticker("people_selfie", "people", "ፎቶ አንሱኝ", "Take my picture", "photo,selfie,ፎቶ,camera")
def _(): return person(TAN, "puffs", "shirt", "tongue", "wave", "#F0803C", front=phone(424, 178, .72, 14, "#CDEBFB", content=plain(ell(0, -30, 15), WHITE)) + hand_dot(412, 220, TAN) + sparkle(470, 86, 30) + sparkle(92, 110, 22))


@sticker("people_music", "people", "ሙዚቃ", "Listening to music", "music,ዘፈን,song,headphones")
def _():
    phones = line("M146 186Q136 40 256 38Q376 40 366 186", INK, 32) + line("M146 186Q136 40 256 38Q376 40 366 186", "#3C4A66", 15) + shape(box(124, 158, 42, 74, 18), RED, w=9, by=(-5, -5)) + shape(box(346, 158, 42, 74, 18), RED, w=9, by=(-5, -5))
    return person(DEEP, "short", "shirt", "calm", "rest", "#2FA39A", front=phones + note(442, 130, 1.25, GREEN) + note(66, 170, 1.0, ORANGE))


@sticker("people_call", "people", "ሃሎ?", "Hello? (phone)", "ስልክ,phone,call,ደውልልኝ")
def _(): return person(TONE, "afro", "shirt", "happy", "call", "#D9486A", front=phone(376, 206, .62, 14) + hand_dot(388, 226, TONE) + words("ሃሎ?", 110, 90, 78, SKY, rim=WHITE))


@sticker("people_dad", "people", "አባቴ", "My father", "አባዬ,dad,father,ፍቅር,love")
def _(): return person(DEEP, "fade", "shirt", "joy", "hold", "#3E7D5A", beard=True, hold=heart(256, 366, 50), front=label("አባቴ", SKY, WHITE))


@sticker("people_friends", "people", "ጓደኛዬ", "My friend", "ጓደኛ,friend,bff,ፍቅር,ወዳጅ")
def _(): return pair(person(RICH, "afro", "shirt", "joy", "wave", YELLOW), person(TAN, "puffs", "dress", "wink", "thumb", "#6BA8E5"), 118, .82) + ribbon("ጓደኛዬ", 520, "#E0702B", room=300)
