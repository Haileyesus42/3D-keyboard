#!/usr/bin/env python3
"""Draws the Fidel stickers and writes them where the keyboard and the server read them.

    python3 -m pip install -r scripts/stickers/requirements.txt
    python3 scripts/stickers/build.py            # draw everything
    python3 scripts/stickers/build.py buni_ food # only files that start with these
    python3 scripts/stickers/build.py --check    # check the files, draw nothing

Every sticker is 512 x 512 WebP under 100 KB, which is what WhatsApp asks of a
real sticker. The lettering uses Noto Sans Ethiopic and Nunito (both SIL Open
Font License); they are downloaded once into scripts/stickers/fonts, which git
ignores, and only their outlines end up in the pictures.
"""
import io
import os
import shutil
import sys
import urllib.request
from multiprocessing import Pool
from pathlib import Path

HERE = Path(__file__).resolve().parent
ROOT = HERE.parent.parent
KEYBOARD = ROOT / "native" / "keyboard" / "src" / "main" / "assets" / "stickers"
SERVER = ROOT / "backend" / "stickers"
FONTS = Path(os.environ.get("STICKER_FONTS", HERE / "fonts"))
PACKS = ("pack_mascots", "pack_people", "pack_words", "pack_love", "pack_holidays", "pack_food", "pack_places", "pack_life")
# The order of the tabs in the keyboard.
GROUPS = ("buni", "anbessa", "people", "words", "love", "holidays", "food", "places", "animals", "life", "tigrinya", "oromo", "english")
SOURCES = {
    "Ethiopic-Black.ttf": ("https://raw.githubusercontent.com/google/fonts/main/ofl/notosansethiopic/NotoSansEthiopic%5Bwdth%2Cwght%5D.ttf", {"wght": 900, "wdth": 100}),
    "Nunito-Black.ttf": ("https://raw.githubusercontent.com/google/fonts/main/ofl/nunito/Nunito%5Bwght%5D.ttf", {"wght": 1000}),
}
MAX_BYTES = 100 * 1024


def fetch_fonts():
    from fontTools.ttLib import TTFont
    from fontTools.varLib import instancer
    FONTS.mkdir(parents=True, exist_ok=True)
    for name, (url, axes) in SOURCES.items():
        if (FONTS / name).is_file():
            continue
        print("Downloading", name)
        with urllib.request.urlopen(url, timeout=60) as reply:
            font = TTFont(io.BytesIO(reply.read()))
        instancer.instantiateVariableFont(font, axes).save(FONTS / name)


def load():
    sys.path.insert(0, str(HERE))
    os.environ["STICKER_FONTS"] = str(FONTS)
    stickers = [s for pack in PACKS for s in __import__(pack).STICKERS]
    names = [s[0] for s in stickers]
    assert len(names) == len(set(names)), "two stickers share a file name"
    assert {s[1] for s in stickers} == set(GROUPS), "a group is missing from GROUPS"
    return sorted(stickers, key=lambda s: GROUPS.index(s[1]))


def draw(name):
    import imagequant
    from kit import render
    art = next(s for s in load() if s[0] == name)[5]()
    small = imagequant.quantize_pil_image(render(art), dithering_level=0.0, max_colors=56, min_quality=0, max_quality=100).convert("RGBA")
    small.save(KEYBOARD / f"{name}.webp", "WEBP", lossless=True, quality=90, method=5)


def words(*texts):
    """Search words: the names and the extra words, each once."""
    seen = []
    for text in texts:
        for word in text.split(","):
            if (word := word.strip()) and word.lower() not in [w.lower() for w in seen]:
                seen.append(word)
    return ",".join(seen)


def catalog(stickers):
    lines = ["# file<TAB>name in Amharic (or its own language)<TAB>name in English<TAB>group<TAB>search words", "# Written by scripts/stickers/build.py"]
    lines += ["\t".join((f"{file}.webp", am, en, group, words(am, en, more))) for file, group, am, en, more, _ in stickers]
    return "\n".join(lines) + "\n"


def check(folder, stickers):
    from PIL import Image
    expected, total = {f"{s[0]}.webp" for s in stickers}, 0
    found = {p.name for p in folder.glob("*.webp")}
    assert found == expected, f"{folder}: missing {sorted(expected - found)[:5]}, not listed {sorted(found - expected)[:5]}"
    for name in sorted(found):
        size = (folder / name).stat().st_size
        with Image.open(folder / name) as image:
            assert image.size == (512, 512) and image.mode == "RGBA", f"{name} is {image.size} {image.mode}"
            corners = [image.getpixel(p)[3] for p in ((0, 0), (511, 0), (0, 511), (511, 511))]
        assert size <= MAX_BYTES, f"{name} is {size} bytes"
        assert max(corners) < 48, f"{name} has no transparent background"
        total += size
    assert (folder / "catalog.tsv").read_text(encoding="utf-8") == catalog(stickers), f"{folder}/catalog.tsv is out of date"
    print(f"{folder.relative_to(ROOT)}: {len(found)} stickers, {total / 1048576:.1f} MB, average {total / len(found) / 1024:.1f} KB")


def main():
    args = sys.argv[1:]
    fetch_fonts()
    stickers = load()
    if "--check" not in args:
        KEYBOARD.mkdir(parents=True, exist_ok=True)
        names = [s[0] for s in stickers if not args or s[0].startswith(tuple(args))]
        with Pool(max(1, min(8, (os.cpu_count() or 2) - 2))) as pool:
            for done, _ in enumerate(pool.imap_unordered(draw, names, chunksize=4), 1):
                if done % 50 == 0 or done == len(names):
                    print(f"{done} of {len(names)} drawn")
        (KEYBOARD / "catalog.tsv").write_text(catalog(stickers), encoding="utf-8")
        listed = {f"{s[0]}.webp" for s in stickers}
        for old in KEYBOARD.glob("*.webp"):
            if old.name not in listed:
                old.unlink()
        # The server publishes the same set; phones skip the files they already have.
        SERVER.mkdir(parents=True, exist_ok=True)
        for old in SERVER.glob("*.webp"):
            old.unlink()
        for file in [*KEYBOARD.glob("*.webp"), KEYBOARD / "catalog.tsv", KEYBOARD / "CREDITS.md"]:
            shutil.copyfile(file, SERVER / file.name)
    for folder in (KEYBOARD, SERVER):
        check(folder, stickers)


if __name__ == "__main__":
    main()
