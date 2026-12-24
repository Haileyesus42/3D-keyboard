# Sticker artwork

Every sticker in this folder is original artwork for Fidel. The drawings are
code: `scripts/stickers/` describes each one as shapes, and
`python3 scripts/stickers/build.py` draws them. No picture, icon or drawing from
anyone else is used, and no image generator was involved.

- **Format:** 512 × 512 WebP with a transparent background, under 100 KB, which
  is what WhatsApp asks of a real sticker.
- **Characters:** Buni (ቡኒ), a jebena, and Anbessa (አንበሳ), a lion cub, are
  Fidel's own.
- **Lettering:** outlines of Noto Sans Ethiopic Black (© The Noto Project
  Authors) and Nunito Black (© The Nunito Project Authors), both under the SIL
  Open Font License 1.1. The fonts themselves are not in the app.
- **Flag:** the Ethiopian flag sticker shows the current national flag.

`catalog.tsv` lists each sticker with its names, its group and its search words.
To add one, draw it in a `pack_*.py` file and run the build again.
