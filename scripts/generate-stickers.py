#!/usr/bin/env python3
"""Generates the Phase 1 placeholder sticker pack.

The final pack is meant to use AI-generated artwork. These placeholders are
deliberately simple vector-like drawings, under 30 KB each, so the keyboard,
FileProvider, and sticker picker can be tested without shipping large assets.
"""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "assets" / "stickers"
KB = ROOT / "native" / "keyboard" / "src" / "main" / "assets" / "stickers"
OUT.mkdir(parents=True, exist_ok=True)
KB.mkdir(parents=True, exist_ok=True)

ETH = "/usr/share/fonts/truetype/noto/NotoSansEthiopic-Bold.ttf"
LAT = "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"
W = 300

def font(path, size):
    return ImageFont.truetype(path, size)

def rounded(draw, box, radius, fill, outline=None, width=1):
    draw.rounded_rectangle(box, radius=radius, fill=fill, outline=outline, width=width)

def base(color, accent):
    im = Image.new("RGB", (W, W), color)
    d = ImageDraw.Draw(im)
    d.ellipse((-50, -40, W + 60, W + 20), fill=accent)
    return im, d

def jebena(im, d):
    d.ellipse((80, 70, 220, 110), fill="#3B2A1E")
    d.polygon([(95, 88), (205, 88), (188, 225), (112, 225)], fill="#4A2F1B")
    d.arc((195, 92, 270, 190), -70, 70, fill="#4A2F1B", width=12)
    d.line((95, 180, 58, 150), fill="#4A2F1B", width=12)
    d.ellipse((118, 42, 182, 75), fill="#F0C36A")

def injera(im, d):
    d.ellipse((45, 65, 255, 255), fill="#C9A66B", outline="#8C6239", width=8)
    for x, y in [(100, 125), (150, 110), (200, 140), (135, 170), (185, 195), (110, 210)]:
        d.ellipse((x - 13, y - 9, x + 13, y + 9), fill="#9D6B3D")

def mesob(im, d):
    d.polygon([(70, 110), (230, 110), (198, 230), (102, 230)], fill="#B57A3C")
    d.ellipse((58, 80, 242, 145), fill="#D6A45C", outline="#7A4D22", width=6)
    for x in range(90, 220, 28):
        d.line((x, 130, x - 8 + (x - 90) * 0.1, 228), fill="#7A4D22", width=4)
    for y in range(155, 225, 28):
        d.line((100, y, 200, y), fill="#7A4D22", width=4)

def kemis(im, d):
    d.polygon([(150, 65), (105, 160), (70, 245), (230, 245), (195, 160)], fill="#F7F1E3", outline="#0B6B3A", width=7)
    d.line((150, 95, 150, 235), fill="#D23B3B", width=6)
    d.line((90, 220, 210, 220), fill="#F2C94C", width=10)
    d.ellipse((125, 45, 175, 95), fill="#8D5524")

def netela(im, d):
    rounded(d, (65, 65, 235, 240), 18, "#FBF8EE", "#C9B98F", 4)
    for i in range(4):
        d.rectangle((75 + i * 12, 75, 83 + i * 12, 230), fill=["#0B6B3A", "#F2C94C", "#D23B3B"][i % 3])
    d.line((160, 110, 210, 110), fill="#D23B3B", width=5)
    d.line((160, 130, 210, 130), fill="#F2C94C", width=5)

def demera(im, d):
    d.polygon([(95, 235), (205, 235), (150, 80)], fill="#6B3F1D")
    d.polygon([(150, 190), (112, 95), (128, 95), (150, 155), (172, 95), (188, 95)], fill="#F28C28")
    d.polygon([(150, 210), (130, 130), (150, 160), (170, 130)], fill="#F2C94C")
    d.line((60, 240, 240, 240), fill="#5B3A1E", width=12)

def timket(im, d):
    d.rectangle((0, 180, W, W), fill="#2B6CB0")
    for y in range(195, 290, 24):
        d.arc((30, y, 270, y + 30), 0, 180, fill="#8CC5F2", width=5)
    d.rectangle((142, 70, 158, 200), fill="#F7F1E3")
    d.rectangle((110, 100, 190, 116), fill="#F7F1E3")
    d.ellipse((135, 40, 165, 70), fill="#F2C94C")

def lalibela(im, d):
    d.rectangle((65, 125, 235, 245), fill="#8C6239")
    d.polygon([(65, 125), (150, 55), (235, 125)], fill="#B07B45")
    d.rectangle((135, 160, 165, 245), fill="#3B2A1E")
    for x, y in [(90, 165), (200, 165)]:
        d.rounded_rectangle((x - 15, y - 22, x + 15, y + 22), radius=10, fill="#3B2A1E")

def eskista(im, d):
    d.ellipse((130, 45, 180, 95), fill="#8D5524")
    d.line((150, 95, 130, 175), fill="#D23B3B", width=14)
    d.line((130, 175, 95, 245), fill="#8D5524", width=12)
    d.line((130, 175, 195, 225), fill="#8D5524", width=12)
    d.line((140, 115, 70, 80), fill="#8D5524", width=12)
    d.line((145, 115, 225, 80), fill="#8D5524", width=12)

def flag(im, d):
    d.rectangle((65, 80, 235, 155), fill="#0B6B3A")
    d.rectangle((65, 155, 235, 230), fill="#F2C94C")
    d.rectangle((65, 230, 235, 245), fill="#D23B3B")
    draw_star(d, 150, 157, 30, 14, "#2D6CDF")

def draw_star(d, cx, cy, outer, inner, fill):
    import math
    pts = []
    for i in range(10):
        ang = -math.pi / 2 + i * math.pi / 5
        r = outer if i % 2 == 0 else inner
        pts.append((cx + r * math.cos(ang), cy + r * math.sin(ang)))
    d.polygon(pts, fill=fill)

def flower(im, d, color="#F2C94C"):
    for i in range(8):
        import math
        ang = i * math.pi / 4
        x = 150 + 55 * math.cos(ang)
        y = 150 + 55 * math.sin(ang)
        d.ellipse((x - 34, y - 34, x + 34, y + 34), fill=color)
    d.ellipse((115, 115, 185, 185), fill="#8C6239")
    d.line((150, 185, 150, 270), fill="#2F7D32", width=8)
    d.ellipse((165, 220, 220, 250), fill="#2F7D32")

def hearth(im, d):
    d.ellipse((50, 160, 250, 235), fill="#4A2F1B")
    d.ellipse((75, 145, 225, 190), fill="#8B5A2B")
    for x in (105, 150, 195):
        d.arc((x - 16, 90, x + 16, 160), 180, 360, fill="#F2C94C", width=6)

def crescent(im, d):
    d.ellipse((70, 50, 230, 230), fill="#F2C94C")
    d.ellipse((115, 35, 260, 195), fill=im.getpixel((5, 5)))
    draw_star(d, 220, 95, 18, 8, "#F2C94C")

ITEMS = [
    ("jebena.webp", "ጀበና", "Jebena coffee ceremony", "coffee", "coffee,buna,ጀበና", jebena, "#F4E4C9", "#E9D2AC"),
    ("mesob.webp", "መሶብ", "Mesob table", "food", "food,mesob,መሶብ", mesob, "#F1E3C6", "#E4D0AA"),
    ("injera.webp", "እንጀራ", "Injera", "food", "food,injera,እንጀራ", injera, "#F8F0DC", "#EAD8B4"),
    ("habesha_kemis.webp", "የሀበሻ ቀሚስ", "Habesha kemis", "culture", "culture,clothes,ቀሚስ", kemis, "#DFF1E4", "#C5E3CE"),
    ("netela.webp", "ነጠላ", "Netela", "culture", "culture,clothes,ነጠላ", netela, "#F6EBD7", "#E7D6B7"),
    ("demera.webp", "ደመራ", "Demera", "holiday", "holiday,meskel,ደመራ", demera, "#FBE3C2", "#F3CE9E"),
    ("timket.webp", "ጥምቀት", "Timket", "holiday", "holiday,timket,ጥምቀት", timket, "#D7EAF8", "#B7D9F2"),
    ("lalibela.webp", "ላሊበላ", "Lalibela", "country", "country,lalibela,ቤተክርስቲያን", lalibela, "#E9DCC8", "#D8C4A6"),
    ("eskista.webp", "እስክስታ", "Eskista", "culture", "culture,music,dance,እስክስታ", eskista, "#F7DDD8", "#EFC3BA"),
    ("flag.webp", "የኢትዮጵያ ሰንደቅ", "Ethiopian flag", "country", "country,flag,ሰንደቅ", flag, "#E4F1E7", "#CBE4D3"),
    ("enkutatash.webp", "እንቁጣጣሽ", "Enkutatash", "holiday", "holiday,new year,እንቁጣጣሽ,አበባ", flower, "#FFF1B8", "#F7DE7A"),
    ("meskel.webp", "መስቀል", "Meskel", "holiday", "holiday,meskel,መስቀል", demera, "#FBE3C2", "#F3CE9E"),
    ("genna.webp", "ገና", "Genna", "holiday", "holiday,christmas,ገና", hearth, "#F4E3C7", "#E8D0A8"),
    ("eid.webp", "ኢድ", "Eid", "holiday", "holiday,eid,ኢድ", crescent, "#E4EEF8", "#CBDDEE"),
    ("coffee_cup.webp", "ቡና", "Coffee", "coffee", "coffee,cup,ቡና", jebena, "#F4E4C9", "#E9D2AC"),
    ("mehaber.webp", "መሃበር", "Mehaber", "food", "food,family,መሃበር", mesob, "#F1E3C6", "#E4D0AA"),
]

rows = []
for name, am, en, holiday, keywords, painter, bg, accent in ITEMS:
    im, d = base(bg, accent)
    painter(im, d)
    # Subtle placeholder label; remove when the AI-generated pack replaces it.
    d.text((12, 276), "art placeholder", font=font(LAT, 14), fill="#5B5B5B")
    out = OUT / name
    im.save(out, "WEBP", quality=72, method=6)
    im.save(out, "WEBP", quality=70, method=6)
    (KB / name).write_bytes(out.read_bytes())
    rows.append(f"{name}\t{am}\t{en}\t{holiday}\t{keywords}")

(KB / "catalog.tsv").write_text("\n".join(rows) + "\n", encoding="utf-8")
(OUT / "catalog.tsv").write_text("\n".join(rows) + "\n", encoding="utf-8")
# A neutral fallback used if an individual file is ever missing.
fallback = Image.new("RGB", (W, W), "#EFE9DA")
fd = ImageDraw.Draw(fallback)
fd.ellipse((60, 55, 240, 235), fill="#D8CDB8")
fd.text((92, 138), "ፊደል", font=font(ETH, 42), fill="#5A4A34")
fallback.save(OUT / "placeholder.webp", "WEBP", quality=70, method=6)
(KB / "placeholder.webp").write_bytes((OUT / "placeholder.webp").read_bytes())
print(f"Generated {len(rows)} stickers and a fallback")
