"""One page with every text the Play Console asks for, each with a Copy button."""
import base64
import html
import io
import os

from PIL import Image

POLICY = "https://github.com/Haileyesus42/3D-keyboard/blob/claude/play-store-release/PRIVACY.md"

CSS = """
:root { color-scheme: light dark; --page:#fff; --fill:#F2F3F1; --ink:#121513; --soft:#5A605C; --line:#DDE1DD; --green:#0B6B3A; --on:#fff }
@media (prefers-color-scheme: dark) { :root { --page:#0D0F0E; --fill:#1A1D1B; --ink:#F1F2EF; --soft:#A3A9A5; --line:#2B302D; --green:#5EC18C; --on:#04170C } }
* { box-sizing: border-box } body { margin: 0; background: var(--page); color: var(--ink); font: 16px/1.55 Roboto, 'Noto Sans', 'Noto Sans Ethiopic', system-ui, sans-serif }
main { max-width: 760px; margin: 0 auto; padding: 40px 20px 80px } h1 { font-size: 30px; line-height: 1.25; margin: 0 0 8px } p { margin: 0 0 14px } .soft { color: var(--soft) }
ol.steps { list-style: none; margin: 0; padding: 0; counter-reset: s } ol.steps > li { counter-increment: s; padding: 30px 0 14px; border-top: 1px solid var(--line); margin-top: 26px }
h2 { font-size: 21px; line-height: 1.3; margin: 0 0 8px } h2::before { content: counter(s) ". "; color: var(--green) } h3 { font-size: 17px; margin: 24px 0 8px }
.field { margin: 12px 0 18px } .field > div { display: flex; align-items: center; justify-content: space-between; gap: 12px; margin-bottom: 6px } .field b { font-weight: 600 }
pre { margin: 0; padding: 12px 14px; background: var(--fill); border-radius: 10px; font: inherit; white-space: pre-wrap; overflow-wrap: anywhere; max-height: 300px; overflow: auto }
button { font: inherit; font-size: 15px; font-weight: 600; min-height: 40px; padding: 0 18px; border: 0; border-radius: 20px; background: var(--green); color: var(--on); cursor: pointer }
button:focus-visible { outline: 3px solid var(--ink); outline-offset: 2px } .row { display: flex; gap: 10px; overflow-x: auto; padding-bottom: 8px } .row img { height: 220px; border-radius: 8px; flex: none }
table { width: 100%; border-collapse: collapse } td { padding: 10px 0; border-top: 1px solid var(--line); vertical-align: top } td:first-child { width: 38%; padding-right: 16px; font-weight: 600 }
"""

JS = """
document.addEventListener('click', async event => {
  const button = event.target.closest('button'); if (!button) return;
  const text = document.getElementById(button.dataset.of).textContent;
  try { await navigator.clipboard.writeText(text) } catch (error) {
    const area = document.createElement('textarea'); area.value = text; document.body.append(area); area.select(); document.execCommand('copy'); area.remove() }
  button.textContent = 'Copied'; setTimeout(() => { button.textContent = 'Copy' }, 1600);
});
"""


def small(path, height=440):
    """A picture small enough to carry inside the page."""
    image = Image.open(path).convert("RGB")
    image.thumbnail((height * 4, height), Image.LANCZOS)
    out = io.BytesIO()
    image.save(out, "JPEG", quality=82)
    return "data:image/jpeg;base64," + base64.b64encode(out.getvalue()).decode()


def page(english, amharic, folder):
    count = 0

    def field(label, text, note=""):
        nonlocal count
        count += 1
        note = f'<p class="soft">{note}</p>' if note else ""
        return f'<div class="field"><div><b>{label}</b><button data-of="f{count}">Copy</button></div>{note}<pre id="f{count}">{html.escape(text)}</pre></div>'

    def pictures(name):
        files = [os.path.join(folder, name, f"{number}.png") for number in range(1, 8)]
        return '<div class="row">' + "".join(f'<img src="{small(file)}" alt="Picture {number}">' for number, file in enumerate(files, 1)) + "</div>"

    def texts(words):
        return field("App name", words["Name"]) + field("Short description", words["Short description"]) + field("Full description", words["Full description"])

    # The Console wants every language in one box, between these marks.
    notes = "<en-US>\n{}\n</en-US>\n<am>\n{}\n</am>".format(english["What's new"], amharic["What's new"])
    answers = [
        ("Ads", "No, the app has no ads."),
        ("App access", "Everything works without signing in."),
        ("Data safety", "No, the app does not collect or share any user data. It has no internet permission."),
        ("Content rating", "Category: all other app types. One sticker shows ጠጅ (honey wine), so answer yes if it asks about alcohol. Everything else is no."),
        ("Target audience", "13 and older. Do not tick the younger ages: they bring extra rules for children's apps."),
        ("Advertising ID", "No."),
        ("Government, financial, health, news", "None of these."),
        ("Category", "Tools."),
    ]
    return f"""<!doctype html><html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1"><title>Fidel on Google Play</title><style>{CSS}</style></head><body><main>
<h1>Put Fidel on Google Play</h1><p class="soft">Open the Play Console and go down this page. The files are in the same folder as this one.</p>
<ol class="steps">
<li><h2>Create the app</h2><p>Language: English (United States). Type: App. Price: Free.</p>{field("App name", english["Name"])}</li>
<li><h2>Upload it for testing first</h2><p>Go to Internal testing, create a release, and upload <b>Fidel-1.3.0-playstore.aab</b>. Let Google manage the signing key when it offers.</p>{field("Release notes", notes)}</li>
<li><h2>Fill in the English page</h2><p>Go to Main store listing.</p>{texts(english)}
<p>Pictures: <b>icon.png</b>, <b>feature graphic.png</b>, then the seven in <b>screenshots English</b>, in order.</p>{pictures("screenshots English")}</li>
<li><h2>Add the Amharic page</h2><p>On the same screen, add a translation and choose Amharic.</p>{texts(amharic)}
<p>The icon and banner are the same. Use the seven pictures in <b>screenshots Amharic</b>.</p>{pictures("screenshots Amharic")}</li>
<li><h2>Answer Google's questions</h2><p>Go to App content.</p>{field("Privacy policy", POLICY)}
<table>{"".join(f"<tr><td>{name}</td><td>{answer}</td></tr>" for name, answer in answers)}</table>
<p style="margin-top:18px">Google also asks for a contact email and shows it to everyone, so use one you are happy to make public.</p></li>
<li><h2>Release it</h2><p>When testers are happy, send the same release to production. If your developer account is a personal one opened after 13 November 2023, Google first wants a closed test with at least 12 people for 14 days in a row.</p></li>
</ol></main><script>{JS}</script></body></html>"""
