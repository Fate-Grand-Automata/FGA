---
name: add-material
description: Add a new FGO material to FGA's material drop tracking - its MaterialEnum entry, names, and the mat_*.png template the app matches on the drop screen, made from Atlas Academy's item images without a screenshot. Use when a new material is released ("add the new JP material X", "FGA doesn't know material Y") or a material template fails to match.
argument-hint: "[material name or Atlas item ID]"
model: sonnet
effort: medium
context: fork
background: false
---

# Adding a material

Material to add: $ARGUMENTS

It may be an English or Japanese name, or an Atlas Academy item ID. This skill runs as a
subagent that can't ask the user anything: if the material is empty or ambiguous, or a name
below says to ask the user, stop before changing files and report what's missing.

Finish with a short report: the item ID, the names added per language, the template's size, any
lookalike warning (see below), and the build result.

A material needs a `MaterialEnum` entry, display names and a drop template. The template in
`app/src/main/res/drawable/mat_*.png` is matched in grayscale against the 720p drop screen
(`MaterialsTracker`), so it must look like the item there, rarity frame background included.
`make_material_template.py` (next to this file; needs numpy and opencv-python-headless, plus
Pillow for `--screenshot`) builds it from Atlas Academy, so no screenshot is needed.

## Finding the item

Find the ID in Atlas Academy's JP export, where new materials appear first:

```bash
curl -sL https://api.atlasacademy.io/export/JP/nice_item.json \
  | jq -c '.[] | select(.type == "skillLvUp") | [.id, .name, .background]' | tail
```

Then read each region's name from `https://api.atlasacademy.io/nice/<REGION>/item/<id>`; a 404
means the item isn't released there.

- **English name:** NA's. Before the NA release, try the ID in
  `/export/JP/nice_item_lang_en.json`; if it still shows Japanese, ask the user.
- **Translations:** JP, CN, TW and KR, placed as
  [`docs/agents/translations.md`](../../../docs/agents/translations.md) describes for servant
  and CE names.

## Making the template

```bash
python3 .claude/skills/add-material/make_material_template.py 6565 \
    --out app/src/main/res/drawable/mat_amber_of_dark_seas.png
```

Look at the template by eye.

- **Lookalikes:** materials with their own art don't match each other. One that differs from an
  existing material only by class symbol or frame color, like a new class's gem, Monument or
  Piece, gets miscounted: grayscale matching can't tell them apart, whatever the crop. Add it
  anyway and say so in the report.
- **Screenshot:** if someone has a drop screenshot, pass it with `--screenshot` (repeatable). A
  correct template scores above 0.95.
- **Scale:** to recheck `SCALE`, run `--calibrate` against a template still cut from a
  screenshot: the gem, Monument and Piece templates, e.g. 6103 with
  `mat_skill_red_lancer.png`. Every other `mat_*.png` is made by this script.

## Wiring it up

1. `MaterialEnum` in `scripts/.../enums/MaterialEnum.kt`, in its group. Battle configs store
   materials by enum name, so never rename an existing entry.
2. `MaterialEnum.drawable` in `app/.../util/ImageLoader.kt`.
3. `MaterialEnum.stringRes` in `app/.../util/LocalizationExtensions.kt`.
4. A `mat_*` string in `values/localized.xml`, and the translations found above. The translated
   files are sorted by key.

Then run `./gradlew :app:compileDebugKotlin :scripts:test`.
