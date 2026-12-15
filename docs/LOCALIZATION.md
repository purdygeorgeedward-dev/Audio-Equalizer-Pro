# Language localization (branch project)

Branch: `l10n/localization` (made 2026-12-15 11:40 AM MT from main `a06785e`).
Status: **notes only. No code changed yet.** Nothing on this branch is built or merged.

Owner, 2026-12-15, AE Pro thread:
- 11:33 AM: "Should we offer language localizations? You never know. It could be huge in India or Japan."
- 11:34 AM: "Make the language localizations a branch project. Write copious notes"

Rules that apply here as everywhere (from the handoff and memory):
- No code change, push or build on this branch unless the owner approved that change ("Don't make changes without approval", RULE).
- Discussion phase first. Mockups before UI changes. Test at the owner's Galaxy A26 screen size (411 x 797 dp, 420 dpi).
- Comment out old code with a dated comment instead of deleting it. Dated `docs/PUSH_LOG.md` entry for every push. `[skip ci]` on pushes.
- Anything not okayed for commercial use gets pulled (RULE). Translation tools and fonts used must be clear for a paid app.
- Never use general knowledge; research fresh. Re-check every fact below before relying on it; each has the date it was read.

---

## 1. What already works (no work needed)

- **Text in any language displays.** The app uses Android's system fonts (`ProTheme.FACE_MEDIUM` = `Typeface.create("sans-serif-medium")`,
  `FACE_LIGHT`, `FACE_ITALIC`, `Typeface.DEFAULT_BOLD`, `Typeface.MONOSPACE`). No custom font files are bundled (`res/` has no `font/`,
  `assets/` holds only Butterchurn). Android's system font fallback covers Japanese, Devanagari (Hindi), other Indian scripts and color
  emoji, so song titles, artist names, station names, podcast titles and anything a person types show correctly. Checked in code 2026-12-15.
- **Emoji** already show the same way (owner asked 2026-12-15 11:30 AM; answer: nothing to add).
- **No layout XML text.** `res/layout` has no hard-coded `android:text`, `android:hint` or `android:contentDescription` (grep 2026-12-15: 0).
- **Plurals exist:** `player_tracks`, `player_added`, `player_scan_done` in `res/values/strings.xml` (3). These already translate properly.

## 2. What blocks translation now

### 2.1 Hard-coded labels in Java (the main job)

- `res/values/strings.xml` has **559** `<string>` entries; code uses `R.string` about **648** times. Those translate.
- A scan of `java/` found **594 candidate hard-coded strings in 56 files** that look like visible text
  ([inventory](l10n/HARDCODED_STRINGS_2026-12-15.md)). It over-counts. Rough sorting from a sample:
  - **Must move to strings.xml:** settings panels, mastering rack, tools, preset panels, nav, bubble, status lines. Biggest files:
    `RoutingAndSettingsPanels` 107, `AudioToolsPanels` 55, `MainKnobRackController` 33, `PresetPanels` 32, `MainEqDeckController` 31,
    `MainNavigationController` 26, `EqEngine` 23 (device names like "Phone Speaker", "Wired Headphones", "EQ Off",
    "Waiting for Audio Session"), `BubblePopupController` 19, `ProWidgets` 16, `EqSliderBankView` 14, `EqService` 11 (notification text),
    `ProTheme` 10 (accent color names: Red, Orange, Sky Blue ...).
  - **Probably stays English:** `AutoEqCatalog` 49 (headphone model names stay; the short tuning descriptions like "Tames 8k sibilance"
    could be translated later), `EqStore` keys (`bassBoost`, `preampDb`, ...), the app name, "Kokerqualizer" credit, units (dB, Hz, BPM).
  - **Must stay English:** `CrashLog` report text (it is sent to the developer to read).
  - **Not text:** `ProIcons` (SVG path data; already filtered out of the inventory).
- Some labels have emoji built in (e.g. "🎧 Auto-Switch on Wired / USB-C Headphones"). Keep the emoji outside the translated text or in the
  string, but be consistent.
- Labels built by joining pieces in code (e.g. `"BT: " + name`, `"Auto-Start " + ...`) need one string with a placeholder (`%1$s`) so
  translators can reorder words.
- **15 `drawText("...")` calls** draw fixed text straight onto canvas views. These need `getString(R.string...)` and a width check.

Suggested order (each step its own approved push):
1. Screens a new user sees first: paywall/subscription dialog (check `sub_*` strings are complete), Now Playing, player mode buttons,
   EQ page, presets, notification text.
2. Settings and routing panels.
3. Tools, mastering rack, bubble, widgets, tile.
4. Leftovers from the inventory.
Mark strings that must never be translated with `translatable="false"` (app name, "Kokerqualizer", unit symbols).

### 2.2 Text that must fit

Many controls are drawn on canvas or have fixed widths (mode buttons, knob labels, rack titles, the preset row). Translations run longer:
German and French labels are often much longer than English; Japanese is often shorter but taller glyphs. Before shipping a language:
- Render every screen in that language at 411 x 797 dp with the Robolectric harness (outside the repo, /tmp/harness in Claude sessions;
  see the handoff) and check for cut or overlapping text.
- Prefer shrinking text to fit or wrapping over cutting it. Owner's design rules still hold ("No space. Just stick rows of buttons
  together.", "NO TITLES EMBEDDED IN METAL.").

### 2.3 Right-to-left languages (Arabic, Hebrew, Urdu)

- `AndroidManifest.xml` does not set `android:supportsRtl` (grep 2026-12-15). Code uses `Gravity.LEFT/RIGHT` and `setPadding(...)`
  in about 173 places. RTL would need start/end everywhere and a mirrored layout check.
- Play's translation help says that if you select RTL languages, the app must be RTL-ready (read 2026-12-15, link in section 3).
- Suggestion: leave RTL out of the first round. Arabic is in Play's free store-listing list, so the listing can still be in Arabic.

### 2.4 Numbers, dates, formats

- `String.format("...")` without a `Locale`: 1 call (grep 2026-12-15). Number formatting in labels (dB values, Hz, percentages)
  should use the user's locale where it is shown to people; decimals use a comma in many languages.
- Date/time formatting: 8 uses of `DateFormat`/`DateUtils` (check each).
- `toUpperCase()`/`toLowerCase()` without a locale: 0 (good; Turkish dotted i problem avoided).

## 3. How Google Play can do the translating (read 2026-12-15)

Source: [Play Console Help: Translate and localize your app](https://support.google.com/googleplay/android-developer/answer/9844778?hl=en)
- **App strings (`strings.xml`):** Play Console can "continuously translate your app strings using Gemini models at no cost". It applies
  translations to bundles in draft releases and future uploads; you can preview and edit them before publishing. It overrides existing
  translations for the selected languages. The page does not list the supported languages or limits.
- **Store listing and in-app products:** free machine translation into Arabic, French (France), German, Indonesian, Italian, Japanese,
  Portuguese (Brazil), Spanish (Latin America), Spanish (Spain) and Thai (more planned). Machine translations are not human-reviewed.
  Hindi is not on that list.
- **Paid human translation** (store listing and in-app products only): "as little as USD 0.07 per word", within seven days. Costs money:
  owner decides.
- This only works on bundles uploaded to Play, so it starts with the closed test upload (the `.aab` is held until the app is finished).

Open questions to research before starting:
- Which languages the Gemini app-string translation supports (Hindi? Japanese? Tamil, Telugu, Bengali?). Not on the page read 2026-12-15.
- Whether Play's translated strings come back into the repo or live only in the Play bundle (matters for keeping `res/values-xx/` in git
  and for the GitHub-sideloaded test APKs, which would stay English).
- Store listing in Hindi without the free tool: write it by hand or another way.
- Licensing of any other translation tool before using it (RULE: commercial use must be cleared).

## 4. Languages to aim for (owner's words plus facts to check)

- Owner named **India** and **Japan**.
- Japan: Japanese (`values-ja`). In Play's free store-listing list.
- India: Hindi (`values-hi`) first; English is widely used there, so the English app already works for many. Other Indian languages
  (Bengali, Tamil, Telugu, Marathi ...) later if the numbers justify it. Market size figures not researched yet; research before choosing.
- Cheap extra languages that Play's free listing tool covers: Spanish, Portuguese (Brazil), German, French, Italian, Indonesian, Thai.

## 5. Things that are not text but still matter

- Podcast Index and Radio Browser searches can take a language/country; Radio Browser station lists could default to the phone's country.
  (Not checked in code yet.)
- The Butterchurn visualizer has its own UI strings in `assets/butterchurn` (check whether any show).
- Store screenshots per language (optional).
- Privacy policy (`docs/PRIVACY.md`) stays English unless the owner wants it translated.

## 6. Steps, once the owner says go

1. Move hard-coded labels to `strings.xml` in batches (section 2.1 order). No visible change in English. Harness render after each batch.
2. Add `translatable="false"` where needed.
3. Fix the format calls (section 2.4).
4. Pick the first languages (owner).
5. Either let Play's Gemini tool translate on upload, or add `res/values-ja/strings.xml`, `res/values-hi/strings.xml` in the repo.
6. Render every screen in each language at the A26 size; fix overflows.
7. Store listing translations in Play Console (owner does this in the console).
8. Merge into main and build only when the owner says.

## How the inventory was made

`docs/l10n/scan-hardcoded-strings.py` walks `java/`, skips comments and lines with log calls, preference keys, intents, URLs and parsing,
and keeps string literals with at least two letters that are not plain keys or paths. Then SVG path data (`M12 ...`), camelCase keys and
date patterns were dropped. Run: `python3 -I docs/l10n/scan-hardcoded-strings.py java` (prints counts per file; a second argument names the JSON file to write,
default `scan.json`). Counts on 2026-12-15 at `a06785e`: 660 raw, 594 after filtering.

## Log

- 2026-12-15 11:40 AM MT: branch made, notes and inventory written. No code changes.
