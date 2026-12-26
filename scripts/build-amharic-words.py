#!/usr/bin/env python3
"""Build the Amharic word list the keyboard uses to rank and complete words.

The transliterator reads one Latin word many ways (ተ or ጠ, ሰ or ጸ, which
vowel order). This list tells it which readings are real Amharic words and
how common each one is.

Source: an Amharic Wikipedia articles dump, for example
  https://dumps.wikimedia.org/amwiki/latest/amwiki-latest-pages-articles.xml.bz2
Check it against the published amwiki-latest-sha1sums.txt.

Wikipedia text is available under CC BY-SA 4.0, so the word list is shared
under the same licence; the header written into the file says so.

Usage, from the repository root:
  python3 -I scripts/build-amharic-words.py path/to/amwiki-YYYYMMDD-pages-articles.xml.bz2

It writes:
  native/engine/src/main/resources/amharic-words.tsv   word <TAB> count, sorted by word
  native/engine/src/test/resources/amharic-eval.tsv    loose Latin <TAB> word, for the accuracy test

Standard library only.
"""

import argparse
import bz2
import collections
import hashlib
import os
import re
import sys
import xml.etree.ElementTree as ET

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
WORDS_PATH = os.path.join(ROOT, "native/engine/src/main/resources/amharic-words.tsv")
EVAL_PATH = os.path.join(ROOT, "native/engine/src/test/resources/amharic-eval.tsv")
NOT_SUGGESTED_PATH = os.path.join(ROOT, "native/engine/src/main/resources/not-suggested.txt")
NOT_SUGGESTED_KT = os.path.join(ROOT, "native/engine/src/main/kotlin/et/fidel/engine/NotSuggested.kt")
WA_EVAL_PATH = os.path.join(ROOT, "native/engine/src/test/resources/amharic-wa-eval.tsv")
LEXICON_PATH = os.path.join(ROOT, "native/engine/src/main/resources/lexicon.tsv")

MIN_COUNT = 3
MAX_WORDS = 60_000
EVAL_WORDS = 1_000
WA_EVAL_WORDS = 300

ORDER_WA = 7
GLOTTAL = 0x12A0

# Rows the transliterator can type, with the loose Latin most people use for
# them. Keep in step with Transliterator.buildConsonantRules.
ROWS = {
    0x1200: "h", 0x1210: "h", 0x1280: "h",
    0x1208: "l", 0x1218: "m", 0x1228: "r", 0x1230: "s", 0x1238: "sh",
    0x1240: "k", 0x1250: "Q", 0x1260: "b", 0x1268: "v", 0x1270: "t",
    0x1278: "ch", 0x1290: "n", 0x1298: "gn", 0x12A8: "k", 0x12B8: "kh",
    0x12C8: "w", 0x12D8: "z", 0x12E0: "zh", 0x12E8: "y", 0x12F0: "d",
    0x1300: "j", 0x1308: "g", 0x1320: "t", 0x1328: "ch", 0x1330: "P",
    0x1338: "ts", 0x1348: "f", 0x1350: "p",
}

# Seven rows keep their wa form in the labialised block (FidelAlphabet.syllable).
LABIALISED_WA = {
    0x1200: 0x128B,
    0x1240: 0x124B, 0x1250: 0x125B, 0x1280: 0x128B,
    0x12A8: 0x12B3, 0x12B8: 0x12C3, 0x1308: 0x1313,
}

# Older spellings folded into the forms the keyboard types: ሠ→ሰ, ፀ→ጸ, and
# ዐ (and ኣ) → አ, so ሥራ counts as ስራ and ዓመት as አመት.
FOLD_ROWS = {0x1220: 0x1230, 0x1340: 0x1338, 0x12D0: GLOTTAL}

VOWELS = ["e", "u", "i", "a", "e", "", "o"]
INITIAL_VOWELS = ["a", "u", "i", "a", "e", "e", "o"]


def syllable(base, order):
    if order == ORDER_WA:
        return chr(LABIALISED_WA.get(base, base + ORDER_WA))
    return chr(base + order)


TYPABLE = {syllable(base, order) for base in ROWS for order in range(8)} | {chr(GLOTTAL + order) for order in range(7)}
WA_TO_BASE = {syllable(base, ORDER_WA): base for base in ROWS}


def fold(word):
    out = []
    for ch in word:
        cp = ord(ch)
        base, order = cp - (cp - 0x1200) % 8, (cp - 0x1200) % 8
        if base in FOLD_ROWS and order < ORDER_WA:
            base = FOLD_ROWS[base]
            # ዐ and ዓ (and ኣ) all sound "a": the keyboard writes them as አ.
            if base == GLOTTAL and order == 3:
                order = 0
            out.append(chr(base + order))
        elif cp == GLOTTAL + 3:
            out.append(chr(GLOTTAL))
        else:
            out.append(ch)
    return "".join(out)


def romanize(word, wa="wa"):
    """The everyday way to type a word: 'e' for the fifth order, no vowel for
    the sixth, 't' for both ተ and ጠ, 'k' for ቀ, 'ch' for ቸ and ጨ. The wa
    letters (ኳ, ጓ, ቷ) are typed [wa]: some people write kwas, most kuas."""
    out = []
    for index, ch in enumerate(word):
        if ch in WA_TO_BASE:
            out.append(ROWS[WA_TO_BASE[ch]] + wa)
            continue
        cp = ord(ch)
        base, order = cp - (cp - 0x1200) % 8, (cp - 0x1200) % 8
        if base == GLOTTAL:
            out.append(INITIAL_VOWELS[order])
        elif order == ORDER_WA:
            out.append(ROWS[base] + wa)
        else:
            out.append(ROWS[base] + VOWELS[order])
    return "".join(out)


TOKEN = re.compile(r"[\u1200-\u135A]+")
TEMPLATE = re.compile(r"\{\{[^{}]*\}\}")
COMMENT = re.compile(r"<!--.*?-->", re.S)
REF = re.compile(r"<ref[^>/]*/>|<ref[^>]*>.*?</ref>", re.S)
TAG = re.compile(r"<[^>]+>")
CATEGORY = re.compile(r"\[\[(?:Category|መደብ|File|Image|ስዕል|ሥዕል|ምስል|ፋይል):[^\]]*\]\]", re.I)
PIPED_LINK = re.compile(r"\[\[[^\]|]*\|([^\]]*)\]\]")


def clean(text):
    text = COMMENT.sub(" ", text)
    text = REF.sub(" ", text)
    # Templates nest: strip the innermost ones until none are left.
    for _ in range(8):
        stripped = TEMPLATE.sub(" ", text)
        if stripped == text:
            break
        text = stripped
    text = CATEGORY.sub(" ", text)
    text = PIPED_LINK.sub(r"\1", text)
    return TAG.sub(" ", text)


def count_words(dump_path):
    counts = collections.Counter()
    pages = 0
    with bz2.open(dump_path, "rb") as stream:
        for _, element in ET.iterparse(stream, events=("end",)):
            if not element.tag.endswith("}page"):
                continue
            namespace = element.find("{*}ns")
            redirect = element.find("{*}redirect")
            text = element.find("{*}revision/{*}text")
            if namespace is not None and namespace.text == "0" and redirect is None and text is not None and text.text:
                pages += 1
                for token in TOKEN.findall(clean(text.text)):
                    counts[fold(token)] += 1
            element.clear()
    return counts, pages


def sha1(path):
    digest = hashlib.sha1()
    with open(path, "rb") as stream:
        for block in iter(lambda: stream.read(1 << 20), b""):
            digest.update(block)
    return digest.hexdigest()


def lexicon_words():
    words = set()
    with open(LEXICON_PATH, encoding="utf-8") as stream:
        for line in stream:
            if line.strip() and not line.startswith("#"):
                columns = line.rstrip("\n").split("\t")
                if len(columns) >= 2:
                    words.update(columns[1].split())
    return words


def never_suggested():
    """A test for the insults and vulgar words of not-suggested.txt, with the
    prefixes and endings NotSuggested.kt knows. They stay out of the list."""
    stems = {line.strip() for line in open(NOT_SUGGESTED_PATH, encoding="utf-8") if line.strip() and not line.startswith("#")}
    source = open(NOT_SUGGESTED_KT, encoding="utf-8").read()
    prefixes, endings = (re.findall(r'"([^"]*)"', re.search(name + r" = arrayOf\((.*?)\)", source, re.S).group(1)) for name in ("PREFIXES", "ENDINGS"))
    forms = {prefix + stem + ending for stem in stems for prefix in prefixes for ending in endings}
    return lambda word: word in forms


def write_wa_evaluation(words):
    """The most common words with a wa letter, typed with ua."""
    chosen = [word for word in words if len(word) > 1 and any(ch in WA_TO_BASE for ch in word)][:WA_EVAL_WORDS]
    with open(WA_EVAL_PATH, "w", encoding="utf-8", newline="\n") as out:
        out.write(f"# The {len(chosen)} most common words of amharic-words.tsv with a wa letter, typed with ua.\n")
        for word in chosen:
            out.write(f"{romanize(word, wa='ua')}\t{word}\n")
    print(f"{len(chosen)} words with a wa letter -> {WA_EVAL_PATH}")


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("dump", help="amwiki-YYYYMMDD-pages-articles.xml.bz2")
    args = parser.parse_args()

    name = os.path.basename(args.dump)
    match = re.search(r"(\d{8})", name)
    dump_date = match.group(1) if match else "unknown"
    checksum = sha1(args.dump)

    counts, pages = count_words(args.dump)
    tokens = sum(counts.values())
    typable = {w: c for w, c in counts.items() if c >= MIN_COUNT and all(ch in TYPABLE for ch in w)}
    rude = never_suggested()
    # A wa letter alone (ኋ) is a scrap of a word, and would win over ህዋ for hwa.
    typable = {word: count for word, count in typable.items() if not rude(word) and word not in WA_TO_BASE}
    kept = sorted(typable.items(), key=lambda item: (-item[1], item[0]))[:MAX_WORDS]
    kept_tokens = sum(c for _, c in kept)

    header = [
        "# Amharic words and how often each appears, for ranking and completing",
        "# transliteration readings. word <TAB> count, sorted by word.",
        f"# Counted from the Amharic Wikipedia articles dump {dump_date} ({name}, sha1 {checksum}):",
        f"# {pages} articles, {tokens} words. Kept: {len(kept)} words seen at least {MIN_COUNT} times,",
        f"# covering {kept_tokens / tokens:.1%} of the text. Older spellings are folded (ሠ→ሰ, ፀ→ጸ, ዐ→አ).",
        "# Source text: Wikipedia contributors, https://am.wikipedia.org, CC BY-SA 4.0.",
        "# This list is shared under CC BY-SA 4.0: https://creativecommons.org/licenses/by-sa/4.0/",
        "# Rebuild with scripts/build-amharic-words.py.",
    ]
    with open(WORDS_PATH, "w", encoding="utf-8", newline="\n") as out:
        out.write("\n".join(header) + "\n")
        for word, count in sorted(kept):
            out.write(f"{word}\t{count}\n")

    # Evaluation: the most common words that the hand-made lexicon does not
    # already spell, typed the loose everyday way.
    known = lexicon_words()
    evaluation = []
    for word, _ in kept:
        if len(word) < 2 or word in known:
            continue
        evaluation.append((romanize(word), word))
        if len(evaluation) == EVAL_WORDS:
            break
    with open(EVAL_PATH, "w", encoding="utf-8", newline="\n") as out:
        out.write(f"# The {len(evaluation)} most common words of amharic-words.tsv not in lexicon.tsv,\n")
        out.write("# typed loosely: e for the fifth order, no vowel for the sixth, t for ተ and ጠ.\n")
        for latin, word in evaluation:
            out.write(f"{latin}\t{word}\n")

    write_wa_evaluation([word for word, _ in kept])

    size = os.path.getsize(WORDS_PATH)
    print(f"{pages} articles, {tokens} words, {len(counts)} distinct")
    print(f"kept {len(kept)} words ({kept_tokens / tokens:.1%} of the text), {size / 1024:.0f} KiB -> {WORDS_PATH}")
    print(f"{len(evaluation)} evaluation words -> {EVAL_PATH}")
    print("most common:", " ".join(w for w, _ in kept[:40]))


if __name__ == "__main__":
    sys.exit(main())
