#!/usr/bin/env python3
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "assets" / "images"
OUT.mkdir(parents=True, exist_ok=True)
FONT = "/usr/share/fonts/truetype/noto/NotoSansEthiopic-Bold.ttf"
GREEN = "#0B6B3A"
DARK = "#064A27"
IVORY = "#FFF8E8"
GOLD = "#F2C94C"

def centered_text(draw, box, text, font, fill):
    left, top, right, bottom = draw.textbbox((0, 0), text, font=font)
    w, h = right - left, bottom - top
    x = (box[0] + box[2] - w) / 2 - left
    y = (box[1] + box[3] - h) / 2 - top
    draw.text((x, y), text, font=font, fill=fill)

def foreground():
    im = Image.new("RGBA", (1024, 1024), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    # Keep the mark inside the 66% adaptive-icon safe zone.
    d.ellipse((172, 172, 852, 852), fill=IVORY)
    d.ellipse((172, 172, 852, 852), outline=GOLD, width=26)
    centered_text(d, (172, 172, 852, 842), "ፊ", ImageFont.truetype(FONT, 500), DARK)
    return im

fg = foreground()
fg.save(OUT / "android-icon-foreground.png")

bg = Image.new("RGB", (1024, 1024), GREEN)
d = ImageDraw.Draw(bg)
d.ellipse((-300, -340, 760, 700), fill="#0D7A43")
d.ellipse((300, 360, 1324, 1400), fill=DARK)
bg.save(OUT / "android-icon-background.png")

icon = bg.convert("RGBA")
icon.alpha_composite(fg)
icon.convert("RGB").save(OUT / "icon.png")

mono = Image.new("RGBA", (1024, 1024), (0, 0, 0, 0))
md = ImageDraw.Draw(mono)
md.ellipse((180, 180, 844, 844), outline=(255, 255, 255, 255), width=28)
centered_text(md, (172, 172, 852, 842), "ፊ", ImageFont.truetype(FONT, 500), (255, 255, 255, 255))
mono.save(OUT / "android-icon-monochrome.png")

splash = Image.new("RGBA", (512, 512), (0, 0, 0, 0))
sd = ImageDraw.Draw(splash)
sd.rounded_rectangle((56, 56, 456, 456), radius=110, fill=GREEN)
centered_text(sd, (56, 56, 456, 456), "ፊ", ImageFont.truetype(FONT, 300), IVORY)
splash.save(OUT / "splash-icon.png")
print("Generated app icons")
