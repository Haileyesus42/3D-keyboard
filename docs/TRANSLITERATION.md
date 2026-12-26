# Transliteration

The engine lives in `native/engine/src/main/kotlin/et/fidel/engine` and has no
Android dependency. The keyboard and the app's demo both call this code.

## Syllables

Every consonant row has seven vowel orders plus the labialised `wa` form:

| Order | Typed vowel | Example |
| --- | --- | --- |
| 1st | `e` | ሰ |
| 2nd | `u` | ሱ |
| 3rd | `i` | ሲ |
| 4th | `a` | ሳ |
| 5th | `ie`, `E`, `é` | ሴ |
| 6th | no vowel, or `I` | ስ |
| 7th | `o` | ሶ |
| wa | `ua`, `wa` or `uwa` after the consonant | ሷ |

Fidel rows are generated from Unicode: a row starts at one Ethiopic code point
and the next eight code points are its forms. This avoids a hand-typed table
that can drift. The consonant aliases are defined in `Transliterator.kt`.

| Latin | Fidel | Latin | Fidel |
| --- | --- | --- | --- |
| `h` | ሀ / ሐ / ኀ | `s` | ሰ / ጸ |
| `l` | ለ | `sh`, `x` | ሸ |
| `H` | ሐ | `q` | ቀ |
| `m` | መ | `Q` | ቐ |
| `r` | ረ | `b` | በ |
| `t` | ተ / ጠ | `v` | ቨ |
| `T`, `t'` | ጠ | `ch`, `c` | ቸ / ጨ |
| `n` | ነ | `ny`, `gn` | ኘ |
| `k` | ከ / ቀ | `kh` | ኸ |
| `w` | ወ | `z` | ዘ |
| `zh` | ዠ | `y` | የ |
| `d` | ደ | `j` | ጀ |
| `g` | ገ | `C`, `ch'` | ጨ |
| `P`, `p'` | ጰ | `S`, `ts` | ጸ |
| `f` | ፈ | `p` | ፐ |

Word-initial vowels use the glottal row: `a` → አ, `e` → እ (or አ), `i` → ኢ,
`u` → ኡ, `o` → ኦ, `ie`/`E`/`é` → ኤ.

## Loose spelling

Real chat typing is not a one-to-one code. The engine handles:

- `e` as 1st, **5th**, or 6th order. The 5th-order reading is needed for common
  spellings such as `tena` → ጤና and `endet` → እንዴት. The 6th-order reading
  produces `ሰላም`-style alternatives.
- `i` and `u` can also be read as the 6th order (for `yistilign` → ይስጥልኝ,
  `Wubet` → ውበት). Word-initial `i` remains ኢ, except through a dictionary entry.
- Missing vowels are the 6th order.
- `t` can be ተ or ጠ; `s` ሰ or ጸ; `ch` ቸ or ጨ; `k` ከ or ቀ; `h` prefers ሀ and
  considers ሐ/ኀ.
- Doubled consonants collapse: `ss` is one ሰ.
- Two letters that write one sound are read together (`sh` ሸ, `ts` ጸ, `kh` ኸ,
  `ie` ሴ). Reading them apart, as in ኢስሃቅ for `ishaq`, costs a little, so it
  needs a known word to win.
- `wa` after a consonant is the wa column, but a literal consonant+wa reading
  is also generated.
- `gn` can be ኘ or `g` + `n`; `ny` can be ኘ.

Each reading is a path through a token lattice. A beam of at most 128 states is
kept at each boundary. The parser is deliberately small and easy to debug.

## Ranking

For a single Latin word the candidates are:

1. Exact lexicon entries: Fidel, frequency, and optional exact-phrase bonus.
2. Rule readings from the lattice.
3. Personal memory with the same Latin spelling.
4. Previous-word bigrams and personal frequency boosts.

The first candidate is what space writes, and the letters typed decide it:

- One consonant and one vowel always write their letter. `se` is ሰ and `sie` is
  ሴ, whatever was typed or picked before; what was picked comes second.
- A word written before with *other* letters only settles a near tie
  (`WRITTEN_BEFORE`, less than the cost of any vowel). Having typed ሴ with `sie`
  must not turn `se` into ሴ. In the rest of the bar such words go ahead.
- A longer word tapped early (ሰላም after `sel`) is offered again right after the
  first candidate, but space does not write it for those letters.
- A reading chosen for exactly the letters typed does come first from then on.

For a multi-word input, per-word candidate lists are combined with a beam. A
spaceless input is split into known dictionary segments only when it is not a
known word (`tenaystlgn` → `tena` + `yistilign`).

Exact dictionary matches are given a large base bonus. This is what makes the
required vectors (`ishi` → እሺ, `tenaystlgn` → ጤና ይስጥልኝ) stable even though the
letter rules alone would choose different first readings. A dictionary is not a
substitute for rules: words outside the dictionary still get a ranked set of
rule readings.

## Dictionary and corpus

`assets/dictionaries/phrases-source.tsv` contains 103 curated conversational
utterances. `scripts/generate-datasets.mjs` derives five realistic spellings
per utterance (canonical, compact, doubled letter, vowel/letter substitution,
etc.), checks for collisions, and writes:

- `native/engine/src/main/resources/lexicon.tsv`
- `assets/dictionaries/chat-corpus.tsv`
- `native/engine/src/test/resources/chat-corpus.tsv`

Current result: 515 cases, 100% top-1 and top-3. This is a coverage and
regression suite: every generated spelling is an alias in the lexicon, so it is
not a measure of generalisation to unseen text. `RuleTransliterationTest` and
the non-vector tests exercise the cold-start rules without a phrase dictionary.
The final report calls this out as a gap.

## Performance

`./gradlew :fidel-engine:benchmark` runs 28,000 warm calls across common inputs.
On this development machine it measured:

```text
Benchmark: 28000 transliteration calls, 0.0595 ms/call
```

The budget is < 5 ms per key on a low-end phone. The benchmark is a JVM run, not
an on-device measurement; the IME's measured open timings are in the phase
report.
