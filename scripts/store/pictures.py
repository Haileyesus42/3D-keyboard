"""The pictures for the Google Play page, drawn with the real keyboard.

    cd native && ./gradlew :fidel-keyboard:testDebugUnitTest --tests '*StorePictures*'
    python3 scripts/store/build.py

StorePictures draws the keyboard itself; this file puts a headline and a chat
above it. Chrome turns the pages into pictures, so it must be installed, with
the fonts Noto Sans, Noto Sans Ethiopic and Noto Color Emoji.
"""
import html
import os

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
KEYS = os.path.join(ROOT, "native/keyboard/build/store-pictures")
STICKERS = os.path.join(ROOT, "native/keyboard/src/main/assets/stickers")

INK, GREEN, GOLD, RUBRIC = "#121513", "#0B6B3A", "#F3C94B", "#BE3226"

BACK = '<svg viewBox="0 0 24 24"><path d="M20 11H7.8l5.6-5.6L12 4l-8 8 8 8 1.4-1.4L7.8 13H20z"/></svg>'
SEND = '<svg viewBox="0 0 24 24"><path d="M3 20.5v-6.2l8-2.3-8-2.3V3.5L21 12z"/></svg>'
BATTERY = '<svg viewBox="0 0 24 24"><path d="M15.7 4H14V2h-4v2H8.3C7.6 4 7 4.6 7 5.3v15.3c0 .8.6 1.4 1.3 1.4h7.3c.8 0 1.4-.6 1.4-1.3V5.3c0-.7-.6-1.3-1.3-1.3z"/></svg>'
WIFI = '<svg viewBox="0 0 24 24"><path d="M12 21 24 6.5C23.500 6.100 18.900 2.500 12 2.500S.5 6.100 0 6.500z"/></svg>'
PLANE = '<svg viewBox="0 0 24 24"><path d="M21 16v-2l-8-5V3.500a1.500 1.500 0 0 0-3 0V9l-8 5v2l8-2.500V19l-2 1.500V22l3.500-1 3.500 1v-1.500L13 19v-5.500z"/></svg>'

CSS = """
* { box-sizing: border-box; margin: 0; padding: 0 }
body { font-family: 'Noto Sans', 'Noto Sans Ethiopic', 'Noto Color Emoji', sans-serif; -webkit-font-smoothing: antialiased }
.shot { position: relative; width: 1080px; height: 1920px; overflow: hidden; background: var(--bg); color: var(--fg) }
.shot header { height: 392px; padding: 0 72px 30px; display: flex; flex-direction: column; justify-content: center; text-align: center }
h1 { font-size: 78px; line-height: 1.16; font-weight: 700; letter-spacing: -.012em; text-wrap: balance }
h1.am { font-size: 68px; line-height: 1.26; letter-spacing: 0 }
header p { margin-top: 18px; font-size: 38px; line-height: 1.35; color: var(--soft) }
.phone { position: absolute; left: 84px; top: 392px; width: 912px; height: 1700px; padding: 16px 16px 0; background: #0A0B0A; border-radius: 76px 76px 0 0;
  box-shadow: 0 0 0 2px rgba(255,255,255,.14), 0 30px 80px rgba(0,0,0,.34) }
.screen { position: relative; width: 880px; height: 1512px; border-radius: 60px 60px 0 0; overflow: hidden; display: flex; flex-direction: column; background: var(--page); color: var(--text) }
.status { height: 72px; padding: 14px 44px 0; display: flex; align-items: center; justify-content: space-between; font-size: 28px; font-weight: 600 }
.status i { display: flex; gap: 10px } svg { width: 34px; height: 34px; fill: currentColor; display: block }
.bar { height: 104px; padding: 0 34px; display: flex; align-items: center; gap: 24px; border-bottom: 2px solid var(--line); font-size: 38px; font-weight: 600 }
.bar svg { width: 46px; height: 46px } .face { width: 68px; height: 68px; border-radius: 50%; background: var(--face); color: #fff; display: grid; place-items: center; font-size: 34px }
.chat { flex: 1; min-height: 0; padding: 26px 30px; display: flex; flex-direction: column; justify-content: flex-end; gap: 16px }
.in, .out { max-width: 640px; padding: 18px 28px; font-size: 35px; line-height: 1.42; border-radius: 34px }
.in { align-self: flex-start; background: var(--in); border-bottom-left-radius: 10px }
.out { align-self: flex-end; background: var(--out); border-bottom-right-radius: 10px }
.day { align-self: center; padding: 6px 0; font-size: 27px; color: var(--faint) }
.sticker { width: 280px; height: 280px } .sticker.mine { align-self: flex-end }
.write { padding: 10px 24px 22px; display: flex; align-items: center; gap: 18px }
.box { flex: 1; height: 88px; padding: 0 34px; border-radius: 44px; background: var(--in); display: flex; align-items: center; font-size: 36px; white-space: pre }
.box u { text-decoration-thickness: 3px; text-underline-offset: 9px } .box s { width: 4px; height: 46px; margin-left: 4px; background: var(--accent); text-decoration: none } .box em { color: var(--faint); font-style: normal }
.send { width: 88px; height: 88px; border-radius: 50%; background: var(--accent); color: var(--onaccent); display: grid; place-items: center } .send svg { width: 42px; height: 42px }
.keys { width: 880px; display: block } .nav { height: 46px; background: #000; display: grid; place-items: center } .nav b { width: 230px; height: 8px; border-radius: 4px; background: #E8EAE7 }
.light { --page:#fff; --text:#121513; --line:#E4E6E3; --in:#EFF1EE; --out:#D5EBDD; --faint:#6B716D; --accent:#0B6B3A; --onaccent:#fff; --face:#BE3226 }
.night { --page:#0D0F0E; --text:#F1F2EF; --line:#242826; --in:#242826; --out:#1D4A33; --faint:#8D938F; --accent:#5EC18C; --onaccent:#04170C; --face:#B4552F }
.note { flex: 1; padding: 40px 48px; font-size: 38px; line-height: 1.75 } .note b { display: block; font-size: 46px; margin-bottom: 10px }
"""


def uri(path): return "file://" + path
def sticker(name, mine=False): return f'<img class="sticker{" mine" if mine else ""}" src="{uri(os.path.join(STICKERS, name + ".webp"))}">'
def came(text): return f'<div class="in">{html.escape(text)}</div>'
def day(text): return f'<div class="day">{html.escape(text)}</div>'
def went(text): return f'<div class="out">{html.escape(text)}</div>'


def shot(lang, title, soft, colours, scene, who, chat, typed="", composing="", dark=False, offline=False, note=None):
    bg, fg, quiet = colours
    box = f"{html.escape(typed)}<u>{html.escape(composing)}</u><s></s>" if typed or composing else f'<s></s><em>&nbsp;{"መልእክት" if lang == "am" else "Message"}</em>'
    middle = f'<div class="note">{note}<s style="display:inline-block;width:4px;height:44px;background:var(--accent);vertical-align:middle"></s></div>' if note else (
        f'<div class="chat">{"".join(chat)}</div><div class="write"><div class="box">{box}</div><div class="send">{SEND}</div></div>')
    return f"""<div class="shot" style="--bg:{bg};--fg:{fg};--soft:{quiet}">
<header><h1 class="{lang}">{title}</h1><p>{soft}</p></header>
<div class="phone"><div class="screen {"night" if dark else "light"}">
<div class="status"><span>12:30</span><i>{PLANE if offline else WIFI}{BATTERY}</i></div>
<div class="bar">{BACK}<div class="face">{who[0]}</div>{who}</div>
{middle}<img class="keys" src="{uri(os.path.join(KEYS, f"{scene}-{lang}.png"))}"><div class="nav"><b></b></div>
</div></div></div>"""


def shots(lang):
    am = lang == "am"
    def t(english, amharic): return amharic if am else english
    return [
        shot(lang, t("Type “selam”,<br>get ሰላም", "selam ብለው ሲጽፉ<br>ሰላም ይሆናል"), t("Write Amharic with the letters you know", "በሚያውቋቸው ፊደላት አማርኛ ይጻፉ"),
             (GREEN, "#fff", "#CBE5D5"), "typing", "ሰላማዊት", [went("መልካም ምሽት!"), day(t("Today", "ዛሬ")), came("ሰላም!"), came("ዛሬ ቡና እንጠጣ?")], composing="ሰላም"),
        shot(lang, t("Or use Fidel keys", "ወይም በፊደል ቁልፎች"), t("Tap a letter, then pick its form", "ፊደሉን ይንኩ፣ ቅርጹን ከላይ ይምረጡ"),
             ("#EFE6D2", INK, "#5A4C2C"), "fidel", "ሀና", [came("የፊደል ቁልፎች አሉት?"), went("አዎ! ሀ ለ ሐ መ")], composing="ሀ"),
        shot(lang, t("244 Ethiopian stickers", "244 ኢትዮጵያዊ ስቲከሮች"), t("Coffee, taxis, holidays and more", "ቡና፣ ታክሲ፣ በዓላት እና ሌሎችም"),
             (GOLD, INK, "#4A3F12"), "stickers", "ዳዊት", [came("የት ደረሳችሁ?"), sticker("place_taxi", mine=True)]),
        shot(lang, t("Dressed up for Genna", "ለገና ያጌጠ ኪቦርድ"), t("Choose the look you like", "የሚወዱትን ገጽታ ይምረጡ"),
             ("#2C1E18", "#F6E3B8", "#D9BE92"), "night", "ቤተሰብ", [came("በገና ሁላችንም እንገናኝ!"), sticker("holiday_genna")],
             typed="መልካም ", composing="ገና", dark=True),
        shot(lang, t("Four languages,<br>one keyboard", "አራት ቋንቋዎች፣<br>አንድ ኪቦርድ"), t("Amharic, Tigrinya, Afaan Oromoo, English", "አማርኛ፣ ትግርኛ፣ ኦሮምኛ፣ እንግሊዝኛ"),
             ("#E2F0E7", INK, "#3F5A4A"), "languages", "ጓደኞች", [came("ከመይ ኣለኹም?"), went("Nagaadha, galatoomaa!"), came("See you at 6!"), went("እሺ፣ እንገናኝ")]),
        shot(lang, t("Search emoji<br>in Amharic", "ኢሞጂን በአማርኛ<br>ይፈልጉ"), t("Or in Tigrinya, Oromo and English", "በትግርኛ፣ በኦሮምኛ እና በእንግሊዝኛም"),
             (RUBRIC, "#fff", "#FAD9D4"), "search", "ማርታ", [went("ሰላም! እንዴት ነሽ?"), came("ደህና ነኝ! ዛሬ ልደቴ ነው")], typed="መልካም ልደት "),
        shot(lang, t("The Ethiopian calendar,<br>on your keyboard", "የኢትዮጵያ ካላንደር<br>በኪቦርድዎ ላይ"), t("Tap a day to write its date", "ቀኑን ነክተው ይጻፉ"),
             ("#C9D8CE", INK, "#3B4A41"), "calendar", "ሚካኤል", [came("በዓሉን አብረን እናሳልፍ"), went("እሺ! ደስ ይላል"), came("ገና መቼ ነው?")], typed="ገና "),
        shot(lang, t("Works without internet", "ያለ ኢንተርኔት ይሠራል"), t("What you type stays on your phone", "የሚጽፉት ከስልክዎ አይወጣም"),
             ("#0D0F0E", "#F1F2EF", "#A9B0AB"), "private", t("Notes", "ማስታወሻ"), [], dark=True, offline=True,
             note="<b>ለገና በዓል</b>ዶሮ፣ እንቁላል<br>በርበሬ፣ ቅቤ<br>ቡና፣ እጣን<br>"),
    ]


def feature():
    """The wide banner: the keys people press, and the word they get."""
    keys = "".join(f'<img src="{uri(os.path.join(KEYS, f"key-{letter}.png"))}">' for letter in "selam")
    def art(name, style): return f'<img src="{uri(os.path.join(STICKERS, name + ".webp"))}" style="{style}">'
    return f"""<style>
.feature {{ position: relative; width: 1024px; height: 500px; overflow: hidden; background: {GREEN}; color: #fff }}
.feature .word {{ position: absolute; left: 72px; top: 52px; width: 560px; text-align: center; font-size: 172px; line-height: 1.2; font-weight: 700 }}
.feature .keys5 {{ position: absolute; left: 72px; top: 300px; width: 560px; display: flex; justify-content: space-between }}
.feature .keys5 img {{ width: 104px; filter: drop-shadow(0 10px 14px rgba(0,0,0,.28)) }}
.feature > img {{ position: absolute; filter: drop-shadow(0 10px 18px rgba(0,0,0,.25)) }}
</style><div class="feature"><div class="word">ሰላም</div><div class="keys5">{keys}</div>
{art("buni_love", "width:286px;left:706px;top:8px")}{art("place_taxi", "width:214px;left:650px;top:262px")}{art("animal_gelada", "width:168px;left:848px;top:290px")}</div>"""
