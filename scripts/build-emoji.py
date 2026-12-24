#!/usr/bin/env python3
"""Builds the keyboard's emoji files from Unicode data and Fidel's own word list.

    python3 scripts/build-emoji.py [folder with the downloaded files]

Reads emoji-test.txt (Unicode 17) and the CLDR emoji annotations for Amharic,
Tigrinya and English, downloading what is missing. Writes, in
native/keyboard/src/main/assets/emoji:

  catalog.tsv      every emoji by category, how it takes a skin tone, and search words
  suggestions.tsv  word -> emoji, for the bar while typing (from emoji-words.txt)

Unicode data: (c) Unicode, Inc., Unicode License v3. See assets/emoji/CREDITS.md.
"""
import collections
import itertools
import json
import re
import sys
import urllib.request
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "native" / "keyboard" / "src" / "main" / "assets" / "emoji"
SOURCE = Path(sys.argv[1]) if len(sys.argv) > 1 else ROOT / ".scratch" / "emoji"
CLDR = "https://raw.githubusercontent.com/unicode-org/cldr-json/main/cldr-json/cldr-%s-full/%s/%s/annotations.json"
LANGUAGES = ("am", "ti", "en")
TONES = "\U0001F3FB\U0001F3FC\U0001F3FD\U0001F3FE\U0001F3FF"
GROUPS = {"Smileys & Emotion": "smileys", "People & Body": "people", "Animals & Nature": "nature", "Food & Drink": "food",
          "Travel & Places": "travel", "Activities": "activities", "Objects": "objects", "Symbols": "symbols", "Flags": "flags"}
# Shown under "recent" until the user has their own, and first among equal search results.
POPULAR = "❤️ 😂 🙏 😍 🥰 😘 👍 🎉 🔥 😊 😭 🤣 🌹 ☕ 🇪🇹 👏 💪 😎 💯 🤲 🌼 😁 🥺 🤗 😉 🎂 🤔 💕 😅 ✨ 💔 🙈 👌 😢 🥳 💐 😋 👋 😱 😴 🙌 💃 🕺 ⚽ 🏆 🎁 ✅ 👀 😡 🤦 🤷 😔 💚 💛 💙 💜 🖤 🤍 😜 🤪 😏 🙄 😇 🌸 🌙 ⭐ ☀️ 🎶 📞 💰 🦁 🐑 ✝️ ☪️ 🕌 ⛪".split()
# Words that say nothing about a single emoji.
STOP = {"am": "እና ያለ ያለው ያላቸው ጋር ከ የ በ ላይ ወደ ውስጥ ምልክት ነገር ሰው ኢሞጂ ኢሞጅ".split(), "ti": "ምስ ናይ ኣብ እና ዘለዎ ዘለዋ ናብ ምልክት ኢሞጂ".split(),
        "en": "with and of the a an in on for to or at by from emoji symbol sign".split()}


def fetch(path, url):
    if not path.is_file():
        print("Downloading", path.name)
        path.parent.mkdir(parents=True, exist_ok=True)
        with urllib.request.urlopen(url, timeout=60) as reply:
            path.write_bytes(reply.read())
    return path.read_text(encoding="utf-8")


def bare(emoji): return emoji.replace("\ufe0f", "")


def annotations(language):
    found = {}
    for kind, root in (("annotations", "annotations"), ("annotations-derived", "annotationsDerived")):
        data = json.loads(fetch(SOURCE / f"{root}-{language}.json", CLDR % (kind, root, language)))
        for emoji, words in data[root]["annotations"].items():
            # The name comes first, then the other words.
            found[bare(emoji)] = words.get("tts", []) + words.get("default", [])
    return found


def split(phrases, language):
    """Each word once, in order, without words that match everything."""
    seen = []
    for phrase in phrases:
        for word in re.split(r"[\s,:;()“”\"/፡፣።፦|]+", phrase.lower()):
            word = word.strip("-'’.!?")
            if len(word) > 1 and word not in seen and word not in STOP[language]:
                seen.append(word)
    return seen


def main():
    test = fetch(SOURCE / "emoji-test-17.0.txt", "https://www.unicode.org/Public/17.0.0/emoji/emoji-test.txt")
    names = {language: annotations(language) for language in LANGUAGES}
    groups, templates, group = collections.OrderedDict(), {}, None
    for line in test.splitlines():
        if line.startswith("# group:"):
            group = GROUPS.get(line.split(":", 1)[1].strip())
        if group is None or "; fully-qualified" not in line:
            continue
        emoji = "".join(chr(int(code, 16)) for code in line.split(";")[0].split())
        tones = {c for c in emoji if c in TONES}
        if not tones:
            groups.setdefault(group, []).append(emoji)
        elif len(tones) == 1:
            # The same emoji with ~ where the skin tone goes; both people in a pair get it.
            templates.setdefault(bare(re.sub(f"[{TONES}]", "", emoji)), re.sub(f"[{TONES}]", "~", emoji))
    emoji = {bare(e): e for items in groups.values() for e in items}

    suggestions, own = collections.OrderedDict(), collections.defaultdict(list)
    for number, line in enumerate((ROOT / "scripts" / "emoji-words.txt").read_text(encoding="utf-8").splitlines(), 1):
        if not line.strip() or line.startswith("#"):
            continue
        shown, words = (part.split() for part in line.split("|"))
        for e in shown:
            assert bare(e) in emoji, f"emoji-words.txt:{number}: {e} is not an emoji in Unicode 17"
        for word in words:
            word = word.lower()
            suggestions.setdefault(word, [emoji[bare(e)] for e in shown])
            for e in shown[:1]:
                if word not in own[bare(e)]:
                    own[bare(e)].append(word)
    for e in POPULAR:
        assert bare(e) in emoji, e

    lines = ["# Written by scripts/build-emoji.py. emoji<TAB>with ~ for the skin tone<TAB>words from emoji-words.txt<TAB>words from Unicode, best first", "@popular\t" + " ".join(emoji[bare(e)] for e in POPULAR)]
    for group, items in groups.items():
        lines.append("@" + group)
        for e in items:
            # One word of each language in turn, so no language ranks behind another.
            lists, words = [split(names[language].get(bare(e), []), language) for language in LANGUAGES], []
            for turn in itertools.zip_longest(*lists):
                words += [w for w in dict.fromkeys(turn) if w and w not in words and w not in own[bare(e)]]
            lines.append("\t".join((e, templates.get(bare(e), ""), " ".join(own[bare(e)]), " ".join(words))))
    OUT.mkdir(parents=True, exist_ok=True)
    (OUT / "catalog.tsv").write_text("\n".join(lines) + "\n", encoding="utf-8")
    (OUT / "suggestions.tsv").write_text("# Written by scripts/build-emoji.py from scripts/emoji-words.txt. word<TAB>emoji, best first\n" + "".join(f"{w}\t{' '.join(e)}\n" for w, e in suggestions.items()), encoding="utf-8")
    count = sum(map(len, groups.values()))
    print(f"{count} emoji, {len(templates)} with skin tones, {count + 5 * len(templates)} in all; {len(suggestions)} words with a suggestion")
    for language in LANGUAGES:
        print(f"  {language}: {sum(bare(e) in names[language] for items in groups.values() for e in items)} have names")


if __name__ == "__main__":
    main()
