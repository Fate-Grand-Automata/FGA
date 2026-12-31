# Localization

`app/src/main/res/values/localized.xml` holds the English source of every translatable
string — add and edit them there, in the source tree. `values/strings.xml` is only for
`translatable="false"` values (app name, server names, links, language labels).

The translated `values-*/localized.xml` files can be edited in-repo as well as on POEditor;
see the sync below. The `MissingTranslation` lint errors are the expected steady state.

## The POEditor sync

**Repo to POEditor (automatic).** When a push to `master` changes a `values-*/localized.xml`,
`.github/workflows/upload-translations.yml` resets the **`translations`** branch to `master` and
uploads each `<string>` whose translation differs from POEditor's, marked as fuzzy so translators
review it there. It skips `<string-array>` entries and strings that aren't POEditor terms yet, so
change those on POEditor instead.

The upload also replaces POEditor edits that aren't on `master` yet, and the reset drops an
export still waiting on `translations`. So before merging a change to a translated file, export
the POEditor edits and merge that export into `master`.

**New source strings (automatic).** POEditor imports new and changed English strings from the
repo by itself.

**POEditor to repo (manual).** Only the GitHub user **reconman** can trigger an export of the
translations on the POEditor website. It lands on the `translations` branch, never on `master`
directly.

1. Make sure `translations` matches `master` first, so the export cannot revert unrelated
   changes: `git fetch origin && git push --force origin origin/master:translations`. Running
   the upload workflow would reset it too, but would also replace the POEditor edits the export
   is meant to bring in.
2. Trigger the export on the POEditor website.
3. **Review every export for lost translations before merging** — the export is lossy in
   practice. Pay particular attention to `<string-array>` entries, which are the most
   frequent casualty.

## Default support images carry translated names

`app/src/main/assets/Support/servant/<Name>/` and `app/src/main/assets/Support/ce/<Name>.png`
ship the default servants and craft essences. Those English names *are* the identity of a
support entry — they are the keys written to preferences and the names matched against the
extracted image files — so never translate them in place. The UI shows a translated label
instead, resolved through `SupportNameResources`
(`app/src/main/java/io/github/fate_grand_automata/util/SupportNameResources.kt`), which maps
each servant folder name and each CE file name (minus the extension) to a string resource.

Adding, renaming or removing anything under `assets/Support` therefore takes three edits:

1. the asset — a folder under `servant/`, or a `.png` under `ce/`;
2. a `servant_name_*` / `ce_name_*` entry in `values/localized.xml`;
3. the matching line in `servantNameResIds` or `ceNameResIds`.

A missing entry fails silently: the lookup falls back to the raw English name, which is also
how user-added custom supports are meant to display. A rename that skips step 3 breaks the
mapping the same quiet way, so the existing translation just stops being used. New strings
reach the other languages through the POEditor sync above like any other source string.

### Looking up official names

Take translated servant and CE names from the game data on [Atlas Academy](https://atlasacademy.io)
rather than translating them by hand. The language folders map to servers: `values-ja` → JP,
`values-b+zh+CN` → CN, `values-b+zh+TW` → TW, `values-ko` → KR.

- Search by English name: `https://api.atlasacademy.io/basic/NA/servant/search?name=<name>`.
  For an entry that isn't on NA yet, or to look up many at once, download
  `https://api.atlasacademy.io/export/<region>/basic_servant.json` (CEs: `basic_equip.json`).
  Find the ID by its JP or NA name, then read the other regions' names under that same ID.
  Keep only `type` `normal`/`heroine` (servants) or `servantEquip` (CEs).
- One JP name can belong to several servants (Jalter Avenger and Berserker, Skadi Caster and
  Ruler). Choose by class to match the asset.
- If the ID is missing from a region's export, the servant or CE isn't released there yet.
  Leave the string out; the app then falls back to English.
- Short names a region uses in battle are in the `nice` endpoint
  (`/nice/<region>/servant/<id>`) under `ascensionAdd.overWriteServantBattleName`.

Servant labels stay short, at most 15 characters, like the English ones:

- Use the first name alone when no other servant shares it (マシュ, not マシュ・キリエライト).
- Add the class in parentheses when the asset is one of several versions of a servant:
  クロエ(アヴェンジャー), 克洛伊(Avenger), 클로에(어벤저).
CE names stay in their full official form.

## Vietnamese keeps in-game terms in English

Vietnamese players mostly play on the NA server, so `values-vi` uses NA's English wording for
anything the game itself displays: Servant, CE, skill and skill-choice names, materials,
classes, card types, and screen or button labels the user has to find in-game. Such a term
stays English inside an otherwise Vietnamese sentence. Entries in `values-vi` that are
identical to English are intended and come back with every POEditor export, so keep them.
