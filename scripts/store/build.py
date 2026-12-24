#!/usr/bin/env python3
"""Builds everything the Google Play page of Fidel needs, into build/store.

    cd native && ./gradlew :fidel-keyboard:testDebugUnitTest --tests '*StorePictures*'
    python3 scripts/store/build.py            # needs Google Chrome and Pillow

The words are in docs/store. Google's limits are checked here.
"""
import os
import re
import shutil
import subprocess
import sys
import tempfile

from PIL import Image

import page
import pictures

ROOT = pictures.ROOT
OUT = os.path.join(ROOT, "build/store")
LIMITS = {"Name": 30, "Short description": 80, "Full description": 4000, "What's new": 500}


def words(lang):
    """The texts of docs/store/<lang>.md, by heading."""
    text = open(os.path.join(ROOT, f"docs/store/{lang}.md"), encoding="utf-8").read()
    parts = dict((name.strip(), body.strip()) for name, body in re.findall(r"^## (.+?)\n(.*?)(?=^## |\Z)", text, re.M | re.S))
    for name, limit in LIMITS.items():
        length = len(parts[name])
        if not 0 < length <= limit:
            sys.exit(f"{lang}: {name} has {length} characters, Google allows {limit}")
    return parts


def draw(pages):
    """Turns pages of HTML into pictures: (html, width, height, file)."""
    chrome = shutil.which("google-chrome") or shutil.which("chromium") or sys.exit("Google Chrome is needed")
    with tempfile.TemporaryDirectory() as folder:
        for number, (body, width, height, file) in enumerate(pages):
            page, picture = os.path.join(folder, f"{number}.html"), os.path.join(folder, f"{number}.png")
            with open(page, "w", encoding="utf-8") as out:
                out.write(f"<!doctype html><meta charset=utf-8><style>{pictures.CSS}</style>{body}")
            subprocess.run(
                [chrome, "--headless=new", "--disable-gpu", "--hide-scrollbars", "--force-device-scale-factor=1", "--allow-file-access-from-files",
                 f"--user-data-dir={folder}/profile", f"--window-size={width},{height + 200}", f"--screenshot={picture}", f"file://{page}"],
                check=True, timeout=60, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL,
            )
            # The window is a little higher than its page, so ask for more and cut.
            image = Image.open(picture).convert("RGB").crop((0, 0, width, height))
            os.makedirs(os.path.dirname(file), exist_ok=True)
            image.save(file, optimize=True)


def main():
    only = sys.argv[1:]
    english, amharic = words("en"), words("am")
    pages = []
    for lang, folder in (("en", "screenshots English"), ("am", "screenshots Amharic")):
        for number, body in enumerate(pictures.shots(lang), 1):
            pages.append((body, 1080, 1920, os.path.join(OUT, folder, f"{number}.png")))
    pages.append((pictures.feature(), 1024, 500, os.path.join(OUT, "feature graphic.png")))
    pages = [page for page in pages if not only or any(part in page[3] for part in only)]
    draw(pages)
    Image.open(os.path.join(ROOT, "assets/images/icon.png")).convert("RGBA").resize((512, 512), Image.LANCZOS).save(os.path.join(OUT, "icon.png"), optimize=True)
    if not only:
        with open(os.path.join(OUT, "Open me first.html"), "w", encoding="utf-8") as out:
            out.write(page.page(english, amharic, OUT))
    print(f"{len(pages)} pictures and the icon -> {OUT}")


if __name__ == "__main__":
    main()
