"""Buni and Anbessa in every mood."""
from mascots import *
from props import *

STICKERS = []
sticker = registry(STICKERS)


# ---- Buni, the jebena ----------------------------------------------------------
@sticker("buni_hello", "buni", "ሰላም", "Hello", "ሰላምታ,hi,wave")
def _(): return buni("happy", "wave", front=ribbon("ሰላም", 470, GREEN, room=250))


@sticker("buni_laugh", "buni", "ሳቅ", "Laughing", "ሃሃሃ,haha,lol,funny")
def _(): return buni("laugh", "up", front=words("ሃሃሃ", 256, 520, 104, YELLOW, rim=RED))


@sticker("buni_love", "buni", "ፍቅር", "In love", "ልብ,heart,እወዳለሁ")
def _(): return buni("love", "hug", front=heart(88, 118, 34) + heart(444, 96, 42) + heart(452, 372, 24))


@sticker("buni_kiss", "buni", "መሳም", "Kiss", "ሳም,mwah,ፍቅር,love")
def _(): return buni("kiss", "rest", front=heart(400, 330, 30) + heart(450, 262, 40) + heart(424, 178, 24))


@sticker("buni_joy", "buni", "ደስታ", "Yay", "ደስ አለኝ,happy,hooray,party")
def _(): return confetti(4, 30, (256, 290, 210)) + buni("joy", "up", hat=party_hat(256, 78, .92))


@sticker("buni_cry", "buni", "ለቅሶ", "Crying", "አዘንኩ,sad,cry")
def _(): return buni("cry", "rest", back=shape(ell(256, 468, 190, 30), "#8AD3F7", w=9, by=(0, -8)))


@sticker("buni_angry", "buni", "ተናደድኩ", "Angry", "ንዴት,mad")
def _(): return buni("angry", "hips", back=puff(30, 142, 1.35, -10) + puff(-28, 76, 1.0, 12), front=line("M404 88l34 -34M424 118l46 -14M376 70l8 -48", RED, 13))


@sticker("buni_wow", "buni", "ገረመኝ", "Wow", "ወይ ጉድ,surprised,omg")
def _(): return buni("wow", "cheeks", front=bang(60, 130, .95, YELLOW) + bang(462, 150, 1.1, YELLOW))


@sticker("buni_night", "buni", "ደህና እደሩ", "Good night", "እንቅልፍ,sleep,tired,ሌሊት")
def _(): return buni("sleep", "rest", hat=nightcap(256, 120, .86), front=zzz(424, 214, .82))


@sticker("buni_morning", "buni", "እንደምን አደሩ", "Good morning", "ጠዋት,ጥዋት,morning,sun,ፀሐይ")
def _(): return sun(256, 250, 190, 16) + group(buni("joy", "rest"), 0, 40, .86) + ribbon("እንደምን አደሩ", 484, RED, room=400)


@sticker("buni_think", "buni", "ማሰብ", "Thinking", "hmm,እ?,question,ጥያቄ")
def _(): return buni("think", "chin", front=words("?", 62, 128, 130, SKY, rim=WHITE) + words("?", 452, 128, 90, YELLOW, rim=WHITE))


@sticker("buni_cool", "buni", "አሪፍ", "Cool", "አራዳ,swag,sunglasses")
def _(): return buni("cool", "thumb", front=sparkle(70, 110, 36) + sparkle(446, 70, 28) + sparkle(110, 60, 18))


@sticker("buni_ok", "buni", "እሺ", "Okay", "ok,እሽ,fine,yes")
def _(): return buni("wink", "thumb", front=ribbon("እሺ", 474, GREEN, room=220))


@sticker("buni_shy", "buni", "አፈርኩ", "Shy", "ሀፍረት,blush")
def _(): return buni("shy", "cheeks", front=heart(72, 128, 22, PINK, 6) + heart(446, 330, 18, PINK, 6) + sparkle(452, 92, 22, PINK))


@sticker("buni_sick", "buni", "አመመኝ", "Sick", "ህመም,ill,fever")
def _():
    glass = group(shape(box(-13, -96, 26, 128, 13), WHITE, w=7, by=(-3, -3)) + shape(ell(0, 40, 21), RED, w=7, by=(-3, -4)) + plain(box(-5, -34, 10, 70, 5), RED), 330, 396, .9, 62, (0, 0))
    ice = shape("M188 262Q180 214 236 206H280Q336 214 326 262Q256 246 188 262Z", "#9ADCF7", w=9, inside=line("M214 214l-14 50M258 204v48M300 214l14 46", "#CDEFFC", 9))
    return buni("sick", "rest", front=ice + glass)


@sticker("buni_pour", "buni", "ቡና ቀረበ", "Coffee is served", "ቡና,coffee,buna,pour")
def _():
    stream = line("M54 300Q44 340 46 432", INK, 25) + line("M54 300Q44 340 46 432", COFFEE, 11)
    return stream + sini(48, 474, .95) + group(buni("joy", "none", ring=False), 24, 0, 1, -30, (256, 300)) + steam(6, 398, 62) + steam(-34, 420, 48)


@sticker("buni_thanks", "buni", "አመሰግናለሁ", "Thank you", "ምስጋና,thanks,እናመሰግናለን")
def _(): return buni("calm", "hug", front=ribbon("አመሰግናለሁ", 480, RED, room=390) + heart(70, 124, 28) + heart(448, 96, 24))


@sticker("buni_sorry", "buni", "ይቅርታ", "Sorry", "አዝናለሁ,apology,please")
def _(): return buni("plead", "hug", front=ribbon("ይቅርታ", 478, "#3C78C2", room=280))


@sticker("buni_dance", "buni", "ጭፈራ", "Dancing", "ሙዚቃ,ዳንስ,dance,music,እስክስታ")
def _(): return note(48, 128, 1.35, RED) + note(424, 96, 1.5, GREEN) + note(458, 420, 1.05, ORANGE) + group(buni("joy", "up"), 0, 0, 1, 10, (256, 460)) + line("M60 470q40 26 90 14M452 484q-50 22 -96 2", INK, 9)


@sticker("buni_rain", "buni", "ዝናብ", "Rainy day", "ክረምት,rain,umbrella,ጃንጥላ")
def _():
    wet = "".join(drop(x, y, 20, w=6, angle=14) for x, y in ((14, 180), (54, 300), (22, 410), (492, 190), (470, 316), (500, 424)))
    return wet + buni("happy", "wave", back=line("M438 262V60", INK, 19) + line("M438 262V60", BROWN, 7), front=umbrella(312, -8, 1.12)) + hand(438, 262, dark(CLAY, .1), 19)


@sticker("buni_call", "buni", "ደውልልኝ", "Call me", "ስልክ,phone,call,ደውይልኝ")
def _():
    waves = line("M352 158q26 6 34 34M364 122q46 10 58 58", GREEN, 11)
    return buni("happy", "wave", front=phone(438, 226, .86, 16, content=plain("M-20 -30q14 34 40 42l10 -14l-14 -10l-8 6q-10 -8 -14 -20l8 -4l-4 -18Z", WHITE)) + waves + hand(436, 276, dark(CLAY, .1), 20))


@sticker("buni_hot", "buni", "ሞቀኝ", "So hot", "ሙቀት,sweat,ፀሐይ")
def _(): return sun(72, 88, 58, 12) + buni("sweat", "rest", front=drop(116, 262, 22) + drop(388, 246, 20) + steam(236, 40, 60, "#E8604C") + steam(286, 40, 60, "#E8604C"))


# ---- Anbessa, the lion cub --------------------------------------------------------
@sticker("anbessa_hello", "anbessa", "ሰላም", "Hi", "ሰላምታ,hello,wave,lion")
def _(): return anbessa("happy", "wave", front=words("ሰላም!", 256, 548, 96, YELLOW, rim=GREEN))


@sticker("anbessa_roar", "anbessa", "አንበሳ!", "Lion!", "ጀግና,hero,roar,strong")
def _(): return rays(256, 210, 150, 290, 14, ORANGE) + anbessa("roar", "strong", front=ribbon("አንበሳ!", 494, RED, room=300))


@sticker("anbessa_laugh", "anbessa", "ሳቄ አመለጠኝ", "Laughing out loud", "ሳቅ,ሃሃሃ,haha,lol,funny")
def _(): return anbessa("laugh", "up", front=words("ሃሃ", 46, 120, 78, YELLOW, rim=RED) + words("ሃሃ", 476, 96, 64, YELLOW, rim=RED))


@sticker("anbessa_love", "anbessa", "ወደድኩት", "Love it", "ፍቅር,love,ልብ,heart")
def _(): return anbessa("love", "cheeks", front=heart(54, 90, 34) + heart(464, 66, 40) + heart(478, 210, 22))


@sticker("anbessa_heart", "anbessa", "እነሆ ልቤ", "Here is my heart", "ፍቅር,love,ልብ,heart")
def _(): return anbessa("shy", "hold", hold=heart(256, 402, 74), front=sparkle(64, 100, 24, PINK) + sparkle(456, 86, 30, PINK))


@sticker("anbessa_cry", "anbessa", "አለቀስኩ", "So sad", "ለቅሶ,cry,sad,አዘንኩ")
def _(): return shape(ell(256, 484, 176, 26), "#8AD3F7", w=9, by=(0, -7)) + anbessa("cry", "rest")


@sticker("anbessa_angry", "anbessa", "በጣም ተናደድኩ", "Furious", "ንዴት,angry,mad,fire")
def _(): return flames(140, 120, .82) + flames(372, 120, .82) + flames(256, 90, .95) + anbessa("angry", "rest")


@sticker("anbessa_wow", "anbessa", "እንዴ!", "What?!", "ገረመኝ,wow,omg,surprised")
def _(): return anbessa("wow", "cheeks", front=words("እንዴ!", 256, 552, 104, YELLOW, rim=RED))


@sticker("anbessa_sleep", "anbessa", "እንቅልፌ መጣ", "Sleepy", "እንቅልፍ,sleep,tired,ደክሞኛል,zzz")
def _(): return moon(58, 92, 56) + anbessa("sleep", "rest", front=zzz(398, 70, .84))


@sticker("anbessa_think", "anbessa", "እስቲ ላስብ", "Let me think", "ማሰብ,hmm,thinking")
def _():
    idea = cloud(438, 6, .95) + shape(ell(414, 82, 15), WHITE, w=7) + shape(ell(392, 112, 9), WHITE, w=6) + "".join(plain(ell(x, 0, 9), INK) for x in (404, 438, 472))
    return anbessa("think", "chin", front=idea)


@sticker("anbessa_cool", "anbessa", "ምርጥ!", "The best", "አሪፍ,cool,like,thumbs up,ጥሩ")
def _(): return anbessa("cool", "thumb", front=words("ምርጥ!", 236, 552, 100, SKY, rim=WHITE))


@sticker("anbessa_please", "anbessa", "እባክህ", "Pretty please", "እባክሽ,please,ልመና")
def _(): return anbessa("plead", "hold", hold="", front=sparkle(70, 120, 26) + sparkle(450, 110, 22))


@sticker("anbessa_tongue", "anbessa", "ቀልድ", "Just kidding", "joke,silly,tongue")
def _(): return group(anbessa("tongue", "wave"), angle=-7)


@sticker("anbessa_king", "anbessa", "ንጉሥ", "King", "crown,ዘውድ,boss,አለቃ")
def _(): return anbessa("cool", "rest", front=crown(256, 88, 1.18), back=rays(256, 200, 150, 300, 18, "#FBD56B"))


@sticker("anbessa_football", "anbessa", "ኳስ እንጫወት", "Let's play football", "እግር ኳስ,ball,football,soccer,ስፖርት")
def _(): return anbessa("joy", "hold", hold=ball(256, 408, 62, 12))


@sticker("anbessa_gift", "anbessa", "ስጦታ", "A gift for you", "present,ልደት,birthday,gift")
def _(): return anbessa("happy", "hold", hold=gift(256, 424, .82), front=sparkle(76, 330, 22) + sparkle(440, 292, 26))


@sticker("anbessa_flowers", "anbessa", "አበባ ላንቺ", "Flowers for you", "አበባ,flower,ፍቅር,love")
def _(): return anbessa("shy", "rest", front=bouquet(256, 416, .92, PINK, (RED, ROSE, "#FFB3C4"), YELLOW) + hand(206, 440, FUR, 22) + hand(306, 440, FUR, 22))


@sticker("anbessa_study", "anbessa", "እያጠናሁ ነው", "Studying", "ጥናት,study,book,መጽሐፍ,school,ፈተና")
def _(): return anbessa("think", "hold", hold=book(256, 410, .92))


@sticker("anbessa_coffee", "anbessa", "የቡና ሰዓት", "Coffee time", "ቡና,coffee,buna,morning")
def _(): return anbessa("yum", "hold", hold=mug(256, 406, .88), front=steam(236, 344, 40) + steam(276, 344, 40))


@sticker("anbessa_graduate", "anbessa", "ተመረቅኩ!", "I graduated", "ምረቃ,graduation,degree,ዲግሪ")
def _(): return confetti(9, 26, (256, 260, 215)) + anbessa("joy", "up", front=cap(256, 92, 1.12))


@sticker("anbessa_strong", "anbessa", "ጎበዝ!", "Well done", "በርታ,bravo,strong,ጀግና")
def _(): return anbessa("wink", "strong", front=words("ጎበዝ!", 256, 556, 104, YELLOW, rim=GREEN) + line("M44 250l-26 -20M40 292H8M468 250l26 -20M472 292h32", RED, 11))


@sticker("anbessa_facepalm", "anbessa", "ኧረ በስመአብ", "Facepalm", "ኧረ,oh no,አይይ")
def _(): return anbessa("meh", "palm", front=drop(118, 96, 26, angle=20))


@sticker("anbessa_money", "anbessa", "ደመወዝ ገባ!", "Payday", "ብር,money,salary,ገንዘብ")
def _(): return "".join(birr(x, y, .62, a) for x, y, a in ((44, 96, -24), (470, 78, 20), (30, 250, 14), (486, 236, -16))) + anbessa("laugh", "up", front=ribbon("ደመወዝ ገባ!", 492, GREEN, room=360))
