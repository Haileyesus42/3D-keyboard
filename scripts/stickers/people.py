"""Small round people with the faces, hair and clothes of Ethiopia and Eritrea."""
from kit import *

TAN, TONE, DEEP, RICH = "#C98A59", "#A9693F", "#8A5232", "#6D3E27"
HAIR, SILVER = "#2C1A16", "#D9D6D2"
SOFT = "#E8735F"  # blush on brown skin
COTTON = "#FFFDF6"


def _skull(): return "M154 172Q152 78 256 76Q360 78 358 172Q358 268 256 270Q154 268 154 172Z"


CAP = "M150 182Q140 62 256 60Q372 62 362 182Q350 128 304 118Q256 108 208 118Q162 128 150 182Z"


def hair_back(style, color=HAIR):
    if style == "afro":
        dots = [(round(256 + 118 * math.cos(math.radians(a))), round(146 + 112 * math.sin(math.radians(a)))) for a in range(-205, 30, 23)]
        return "".join(plain(ell(x, y, 45), INK) for x, y in dots) + "".join(plain(ell(x, y, 36), color) for x, y in dots) + plain(ell(256, 146, 118, 110), color)
    if style == "braids":  # shuruba: tight rows on top, loose hair at the back
        dots = [(142, 208), (130, 244), (146, 276), (370, 208), (382, 244), (366, 276), (180, 288), (332, 288)]
        return "".join(plain(ell(x, y, 40), INK) for x, y in dots) + "".join(plain(ell(x, y, 31), color) for x, y in dots)
    if style == "long": return shape("M148 170Q118 300 146 330Q256 356 366 330Q394 300 364 170Z", color, w=9)
    if style == "bun": return shape(ell(256, 44, 42, 38), color, w=9, by=(-5, -5))
    if style == "puffs": return shape(ell(138, 92, 46), color, w=9, by=(-5, -5)) + shape(ell(374, 92, 46), color, w=9, by=(-5, -5))
    if style == "locks": return "".join(line(f"M{x} {y}Q{x + b} {y + 60} {x + b * .5} {y + 116}", INK, 36) + line(f"M{x} {y}Q{x + b} {y + 60} {x + b * .5} {y + 116}", color, 20) for x, y, b in ((160, 150, -26), (184, 170, -14), (352, 150, 26), (328, 170, 14)))
    return ""


def hair_front(style, color=HAIR):
    shine = light(color, .2)
    if style in ("short", "afro", "long", "bun", "locks"):
        return shape(CAP, color, w=9, by=(-3, -5)) + ("" if style == "afro" else line("M188 100Q214 82 246 80", shine, 7))
    if style == "fade":
        return shape("M168 142Q160 66 256 60Q352 66 344 142Q318 108 256 106Q194 108 168 142Z", color, w=9, by=(-3, -5))
    if style == "puffs": return shape(CAP, color, w=9, by=(-3, -5)) + line("M256 64V112", shine, 6)
    if style == "braids":
        i = uid("h")
        rows = "".join(line(f"M{256 + k * 27} 122Q{256 + k * 34} 88 {256 + k * 25} 56", shine, 5) for k in range(-4, 5))
        return shape(CAP, color, w=9, by=(-3, -5), inside=rows)
    if style == "elder": return shape("M150 186Q134 130 172 104Q160 128 172 146Q166 170 150 186Z", SILVER, w=8, by=(-2, -3)) + shape("M362 186Q378 130 340 104Q352 128 340 146Q346 170 362 186Z", SILVER, w=8, by=(-2, -3))
    return ""


def person(skin=TONE, hair="short", outfit="kemis", mood="happy", arms="rest", color="#3C8DCB", hair_color=HAIR, cover=None, back="", front="", hold="", beard=False, earrings=False, scarf=None, legs="#3B4A6B"):
    """`cover` goes over the hair (a hijab, netela, turban or cap); `scarf` is a netela over the shoulder."""
    o, sleeve = [back], {"kemis": COTTON, "tunic": COTTON, "shirt": color, "jersey": color, "gown": "#2F3650", "suit": "#38415E", "dress": color, "coat": COTTON}[outfit]
    if cover not in ("hijab", "netela"): o.append(hair_back(hair, hair_color))
    if cover == "hijab": o.append(shape("M148 150Q130 40 256 36Q382 40 364 150Q372 250 398 330Q256 392 114 330Q140 250 148 150Z", color, w=10))
    if cover == "netela": o.append(shape("M146 150Q128 36 256 32Q384 36 366 150Q374 250 404 350Q256 400 108 350Q138 250 146 150Z", COTTON, "#E3D8C4", 10))
    long_dress = outfit in ("kemis", "gown", "dress", "tunic", "coat")
    if long_dress:
        o += [shape(ell(x, 472, 30, 17), skin if outfit != "gown" else "#2B2B33", w=8, by=(-3, -4)) for x in (218, 294)]
        hem = 470 if outfit != "tunic" else 440
        if outfit == "tunic": o += [shape(box(x, 400, 44, 66, 8), COTTON, "#E3D8C4", 9, (-5, 0)) for x in (204, 264)]
        body = f"M208 258Q256 276 304 258Q340 270 346 320L{378 if outfit != 'tunic' else 344} {hem - 14}Q256 {hem + 14} {134 if outfit != 'tunic' else 168} {hem - 14}L166 320Q172 270 208 258Z"
        inside = ""
        if outfit == "kemis": inside = f'<g transform="rotate(90 256 360)">{tibeb(150, 341, 220, 38)}</g>' + tibeb(120, hem - 50, 272, 34)
        if outfit == "tunic": inside = f'<g transform="rotate(90 256 300)">{tibeb(200, 288, 110, 24)}</g>'
        if outfit == "dress": inside = "".join(plain(ell(x, y, 9), light(color, .55)) for x, y in ((190, 330), (250, 350), (310, 330), (170, 400), (226, 420), (290, 410), (346, 420)))
        if outfit == "gown": inside = plain("M214 250L256 360L298 250L320 256L262 400H250L192 256Z", YELLOW)
        if outfit == "coat": inside = line("M256 262V470", "#C9C2B4", 7) + plain(box(280, 380, 50, 44, 6), "#E9E3D6") + shape(box(272, 318, 40, 26, 4), RED, w=0)
        o.append(shape(body, sleeve if outfit != "dress" else color, {"kemis": "#E3D8C4", "tunic": "#E3D8C4", "coat": "#E0DACB"}.get(outfit), 10, (-12, -6), inside=inside))
    else:
        o += [shape(box(x, 388, 46, 76, 10), legs, w=9, by=(-6, 0)) for x in (204, 262)] + [shape(ell(x, 470, 36, 17), "#F4F0EA" if outfit != "suit" else "#241C1C", w=8, by=(-4, -5)) for x in (218, 294)]
        inside = {"jersey": plain(box(130, 318, 260, 24), YELLOW) + plain(box(130, 342, 260, 22), RED), "suit": plain("M222 252L256 330L290 252Z", WHITE) + plain("M248 268h16l8 66l-16 20l-16 -20Z", RED)}.get(outfit, plain(box(130, 330, 260, 26), light(color, .5)))
        o.append(shape("M208 258Q256 276 304 258Q344 268 350 314L346 416H166L162 314Q168 268 208 258Z", sleeve, w=10, by=(-12, -6), inside=inside))
    if scarf: o.append(shape("M196 256Q168 300 160 356Q214 420 338 408L350 372Q260 372 232 262Z", COTTON, "#E3D8C4", 9, (-6, -5), inside=f'<g transform="rotate(12 256 390)">{tibeb(140, 378, 230, 26)}</g>'))
    P = {
        "rest": (["M186 300Q156 336 170 376", "M326 300Q356 336 342 376"], [(171, 384), (341, 384)]),
        "wave": (["M186 300Q156 336 170 376", "M328 300Q392 288 408 226"], [(171, 384), (411, 214)]),
        "up": (["M184 302Q120 290 102 222", "M328 302Q392 290 410 222"], [(99, 210), (413, 210)]),
        "hips": (["M184 302Q112 322 162 372", "M328 302Q400 322 350 372"], [(168, 374), (344, 374)]),
        "pray": (["M184 306Q168 366 238 352", "M328 306Q344 366 274 352"], []),
        "hold": (["M184 306Q160 372 208 380", "M328 306Q352 372 304 380"], [(212, 380), (300, 380)]),
        "shrug": (["M184 306Q132 356 96 304", "M328 306Q380 356 416 304"], [(92, 294), (420, 294)]),
        "cheeks": (["M184 306Q140 330 158 262", "M328 306Q372 330 354 262"], [(162, 246), (350, 246)]),
        "chin": (["M186 300Q156 336 170 376", "M328 306Q372 344 306 296"], [(171, 384), (298, 286)]),
        "thumb": (["M186 300Q156 336 170 376", "M328 304Q374 330 400 296"], [(171, 384)]),
        "head": (["M184 302Q104 264 150 150", "M328 302Q408 264 362 150"], [(156, 140), (356, 140)]),
        "bow": (["M184 306Q176 360 262 344", "M328 306Q350 352 300 366"], [(268, 342)]),
        "call": (["M186 300Q156 336 170 376", "M328 304Q414 300 380 204"], [(171, 384)]), "none": ([], []),
        "dance": (["M184 302Q104 316 116 246", "M328 302Q404 336 356 382"], [(118, 236), (350, 386)]),
    }[arms]
    draw_arm = lambda d: line(d, INK, 45) + line(d, sleeve, 28)
    behind = arms in ("up", "wave", "head", "call")
    if behind: o += [draw_arm(d) for d in P[0]]
    o.append(plain(box(232, 244, 48, 34, 10), dark(skin, .22)))
    if cover not in ("hijab", "netela"): o += [shape(ell(x, 184, 19, 23), skin, w=8, by=(-3, -3)) for x in (154, 358)]
    o.append(shape(_skull(), skin, w=10, by=(-11, -10), shine=(192, 122, 11, 24, 42)))
    if beard: o.append(shape("M160 206Q168 252 206 262Q230 300 256 302Q282 300 306 262Q344 252 352 206Q326 230 296 222Q256 206 216 222Q186 230 160 206Z", hair_color if hair != "elder" else SILVER, w=8, by=(-4, -5)))
    if beard and hair != "elder": o.append(plain(ell(256, 224, 34, 20), skin))
    o.append(face(256, 188, .92, mood, "#260F08", SOFT, 50))
    if cover not in ("hijab", "netela"): o.append(hair_front(hair, hair_color))
    if earrings: o += [shape(ell(x, 216, 11), YELLOW, w=6, by=(-2, -2)) for x in (152, 360)]
    if cover == "hijab": o.append(shape("M146 184Q136 56 256 54Q376 56 366 184Q370 262 392 326Q330 300 256 306Q182 300 120 326Q142 262 146 184ZM256 98Q170 100 170 184Q172 262 256 264Q340 262 342 184Q342 100 256 98Z", color, w=9, by=(-7, -7), stroke=INK, inside="").replace('<path d="M146', '<path fill-rule="evenodd" clip-rule="evenodd" d="M146'))
    if cover == "netela":
        o.append(shape("M144 184Q132 50 256 48Q380 50 368 184Q372 262 400 344Q330 316 256 322Q182 316 112 344Q140 262 144 184ZM256 100Q166 104 168 186Q170 262 256 264Q342 262 344 186Q346 104 256 100Z", COTTON, "#E3D8C4", 9, (-7, -7)).replace('<path d="M144', '<path fill-rule="evenodd" clip-rule="evenodd" d="M144'))
        o.append(line("M160 190Q156 92 256 88Q356 92 352 190", GREEN, 6) + line("M150 190Q144 74 256 71Q368 74 362 190", RED, 6))
    if cover == "turban": o.append(shape("M146 140Q126 30 256 20Q386 30 366 140Q312 104 256 104Q200 104 146 140Z", COTTON, "#DCD2BF", 10, (-7, -6)) + line("M170 112Q236 40 340 60M160 84Q256 74 350 114", "#CFC3AC", 7))
    if not behind: o += [draw_arm(d) for d in P[0]] if arms != "hold" else [hold] + [draw_arm(d) for d in P[0]]
    else: o.append(hold)
    r = 21
    o += [shape(ell(x, y, r), skin, w=8, by=(-4, -4)) for x, y in P[1]]
    if arms == "pray": o.append(shape("M256 366Q232 366 232 336L250 276Q256 268 262 276L280 336Q280 366 256 366Z", skin, w=8, by=(-4, -3)) + line("M256 278V358", INK, 6))
    if arms == "wave": o.append(line("M442 184q14 16 10 36M434 160q34 24 30 66", INK, 8))
    if arms == "thumb":
        d = "M-22 -8Q-24 24 4 26H16Q30 26 28 12Q36 4 29 -5Q33 -15 22 -18H6Q14 -42 0 -48Q-12 -50 -11 -34Q-12 -20 -22 -8Z"
        o.append(group(shape(d, skin, by=(-4, -5), w=8), 410, 280, 1.15, about=(0, 0)))
    return "".join(o) + front


def hand_dot(x, y, skin, r=21):
    """A hand drawn over what it holds."""
    return shape(ell(x, y, r), skin, w=8, by=(-4, -4))
