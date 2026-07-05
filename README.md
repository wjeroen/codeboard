# Codeboard

[![Build APK](https://github.com/wjeroen/codeboard/actions/workflows/android.yml/badge.svg)](https://github.com/wjeroen/codeboard/actions/workflows/android.yml)

**A coding keyboard (IME) for Android.** No more switching between letters,
numbers and symbols just to type `{`, `}`, `;`, `|` or `&`. Codeboard puts the
characters programmers actually use one tap away, with arrow keys, Tab, Esc,
and copy/cut/paste/select-all built right in.

This repository (`wjeroen/codeboard`) is a **maintained fork** of the original
[**gazlaws-dev/codeboard**](https://github.com/gazlaws-dev/codeboard) by
**gazlaws**. All credit for the original app goes to them. If you find Codeboard
useful, please consider supporting the original author (see [Credits](#credits--license)).

---

## Table of contents

- [Differences from the original](#differences-from-the-original)
- [Features](#features)
- [Install](#install)
- [Build from source](#build-from-source)
- [Continuous integration (building APKs on GitHub)](#continuous-integration-building-apks-on-github)
- [Using the keyboard](#using-the-keyboard)
- [Special-key tokens in custom rows](#special-key-tokens-in-custom-rows)
- [Long-press reference](#long-press-reference)
- [Settings reference](#settings-reference)
- [Backup and restore](#backup-and-restore)
- [Architecture and codebase map](#architecture-and-codebase-map)
- [Project facts](#project-facts)
- [Credits and license](#credits--license)

---

## Differences from the original

High-level changes in this fork versus
[gazlaws-dev/codeboard](https://github.com/gazlaws-dev/codeboard). If you are
deciding whether to switch, this is what to expect:

- **Separate, coexisting app.** Its own app ID (`com.gazlaws.codeboard.fork`),
  name ("CodeBoard Fork"), and a purple theme, so it installs alongside the
  original instead of replacing it.
- **Working signed APK builds** from GitHub Actions, so you can download and
  install a build without a local toolchain.
- **Shift+Enter inserts a real newline** in apps where Enter sends (chat apps).
- **Settings backup:** export and import all settings (custom rows, themes, pins)
  to a JSON file.
- **One keyboard entry** in the system switcher (the redundant French one is gone).
- **Gboard-style long-press keyboard on all four layouts** (QWERTY, AZERTY, Dvorak,
  QWERTZ): corner symbols on every letter, a bright press preview, and a hold-to-open
  grid of accents/symbols you slide to pick (see
  [Long-press reference](#long-press-reference)).
- **Spacebar cursor:** drag the spacebar left/right to move the caret (haptic tick per
  character).
- **Number keys long-press to fractions** (Gboard-style): any digit on the editable top
  row holds for its superscript plus common fractions (e.g. `1` → `½ … ⅒`).
- **Split keyboard** for wide screens (tablets/foldables): Off / Auto / On in settings
  (Auto by default). It splits the letter and symbol rows into two thumb-friendly halves with a
  Gboard-style stagger (on QWERTY the `asdf`/`zxcv` rows are inset a little and Shift/Backspace
  widen to match, so the columns line up). The centre gap is the same width on every row and grows
  on very wide screens, where each half stops at 5 key-heights so the keys stay near your thumbs.
  The left/right margin is adjustable (**Split side margin (%)**, default 5).
- **Three-state Shift and Ctrl** (Gboard-style), with Ctrl behaving exactly like
  Shift: tap for a one-shot, double-tap or long-press to lock, tap again to clear.
  Shift shows an outline arrow when off, a filled arrow while one-shot, and a
  filled arrow with an underline while caps-locked. Ctrl mirrors it: "Ctrl", then
  "CTRL" while one-shot, then underlined "CTRL" while locked. The bottom row is
  symmetric (equal-width Ctrl and Enter).
- **Nearly every row is customizable**: the top action row, the extra symbol rows,
  the SYM page's navigation and F-key rows, and the bottom-row segments beside the
  spacebar are all plain text settings that accept `{token}`s (`{esc}`, arrows,
  `{copy}`, `{f1}`..`{f12}`, ...) next to plain characters (see
  [Special-key tokens](#special-key-tokens-in-custom-rows)). Only the letter rows,
  Shift, Ctrl, Space, Enter, and Backspace are fixed.
- **Clipboard history + pins** on the Ctrl+SYM page: 8 slots, your pinned snippets
  first (marked 📌), the rest automatically filled with your most recent copies; a
  Clear key wipes the history. Empty by default; clips flagged sensitive by
  password managers are never recorded. Snippet text is left-aligned and smaller
  than the key font, so the start of a long snippet stays readable.
- **Suggested-word key** (`{suggest}`, not on any default row): a single key that
  shows the Android spellchecker's correction for the word you just typed
  ("wont" → "won't"); tap it to apply. Three keys wide, long corrections shrink
  to fit. Needs a spell checker enabled in the system settings; the key stays
  blank when there is nothing to fix. Corrections are in the keyboard's language
  (English), whatever other languages the phone has set.
- **AI reword keys** (`{p1}`…`{p6}`, not on any default row): select text in any
  app, press a prompt key, and the selection is replaced by an AI's answer to
  "your prompt + the selection". Bring your own OpenAI-compatible API (OpenAI,
  Groq, OpenRouter, a local server, ...): base URL, API key, model, an editable
  system prompt, a reasoning-effort control (Auto keeps replies fast on thinking
  models), and the six prompts are all settings. A separate **Debug log** (in the
  Diagnostics settings) records what the keyboard is doing for troubleshooting.
  Inspired by DictateKeyboard's rewording.
- **Emoji page** (`{emoji}` key, on the main action row by default): category
  tabs, a scrollable grid, and a recently-used row, with ABC/space/backspace at
  the bottom.
- **Scroll keys** (`{scrollup}` / `{scrolldown}`, not on any default row): each
  press acts like one click of a mouse wheel and sends a configurable number of
  arrow-key events; hold to repeat. Whether that scrolls depends on the focused
  app treating arrow keys as scrolling (browsers do, terminals do not).
- **Ghost mode** (`{ghost}` key, on the SYM action row by default): the keyboard
  turns highly transparent and stops pushing the app's content up, so a
  remote-desktop screen keeps its full size while you type. Only the system
  navigation bar's strip stays reserved, since that bar stays opaque.
- **Settings key** (`{settings}`, on both action rows by default): opens the
  app's settings straight from the keyboard.
- Plus fixes: symbol-row defaults, a third symbol row, the settings banner overlap.
- **Planned:** an advanced clipboard history (see [`TODO.md`](./TODO.md)).

## Features

- **Programmer symbols front and center:** braces `{ [ < (`, plus `; / \ ! | & $`
  and friends, without flipping to a symbol page.
- **Editing keys built in:** cut, copy, paste, select-all, undo/redo, Tab, Esc.
- **Arrow keys** (left / down / up / right), all auto-repeating on hold.
- **Four base layouts:** QWERTY, AZERTY, Dvorak, QWERTZ, all Gboard-style (corner
  symbols + long-press accent/symbol popups).
- **Seven themes** (System Default, Material Dark, Material Light, Pure Black,
  White, Blue, Purple) plus a fully custom foreground/background color option.
- **Customisable rows everywhere.** The action row (default Esc, Tab, emoji,
  arrows, settings, SYM), the number/symbol rows, the SYM page's navigation and
  F-key rows, and the bottom-row segments beside the spacebar are all plain text
  fields in settings. They accept **special-key tokens** like `{esc}`, `{left}`,
  `{copy}`, `{emoji}`, `{ghost}`, `{settings}` next to ordinary characters - see
  [Special-key tokens](#special-key-tokens-in-custom-rows). Only the letter rows,
  Shift, Ctrl, Space, Enter, and Backspace are fixed.
- **Emoji page**: tap the emoji key for a Gboard-style emoji picker (category
  tabs, scrollable grid, recents) that types straight into the current field.
- **Scroll keys and ghost mode** for remote-desktop use: wheel-like scroll clicks
  with a lines-per-click setting, and a transparent keyboard that does not squeeze
  the app behind it.
- **Clipboard history + pins (Ctrl+SYM or `{clip}`):** 8 slots, pinned snippets
  first (📌), the rest showing your recent copies; Clear wipes the history.
- **Suggested-word key** (`{suggest}`): one tap fixes the word you just typed
  using the Android spellchecker's correction.
- **AI reword keys** (`{p1}`…`{p6}`): send the selected text to your own
  OpenAI-compatible AI with a preset prompt; the reply replaces the selection.
- **Backup and restore:** export every setting and custom symbol row to a JSON
  file, then import it on another device or after a reinstall.
- **Quality-of-life:** adjustable key size (portrait and landscape separately),
  font size, optional key-press sound, vibration (with tunable length), a
  key-press preview, key borders, and an optional notification shortcut to pop
  the keyboard open.
- **No ads, no in-app purchases.** Made for students.

The keyboard registers a single English (`en_US`) IME subtype, so it shows up
once in the system keyboard switcher.

---

## Install

Two ways to get the app:

1. **Download a build (easiest).** Grab the latest debug APK from
   [GitHub Actions](#continuous-integration-building-apks-on-github): open the
   newest **Build APK** run, download the `codeboard-debug` artifact, unzip it,
   and install `app-debug.apk`.
2. **Build it yourself.** See [Build from source](#build-from-source).

After installing, you have to **enable** the keyboard (Android hides new IMEs by
default): open the Codeboard app, follow the intro/tutorial, then in
*System Settings, Languages & input, On-screen keyboards*, switch Codeboard on
and select it as your active keyboard.

---

## Build from source

Codeboard is a standard Gradle Android project. You need **JDK 17** and the
Android SDK (Android Studio is the easiest way to get both).

```bash
# Debug APK (installable, signed with the repo's committed debug key)
./gradlew assembleDebug

# Output:
#   app/build/outputs/apk/debug/app-debug.apk

# Release APK (unsigned unless you add a signing config)
./gradlew assembleRelease
```

On Windows use `gradlew.bat` instead of `./gradlew`.

> **Note:** the first build downloads the Android Gradle Plugin and
> dependencies from `dl.google.com` and Maven Central. A sandbox that blocks
> those hosts (some CI/agent environments do) cannot build the app. GitHub's
> hosted runners are not restricted, which is why the CI build below works.

---

## Continuous integration (building APKs on GitHub)

The workflow at [`.github/workflows/android.yml`](.github/workflows/android.yml)
builds a debug APK automatically.

- **Triggers:** every `push`, plus a manual **"Run workflow"** button
  (`workflow_dispatch`) on the Actions tab.
- **Runner:** `ubuntu-latest` with Temurin JDK 17.
- **Command:** `./gradlew assembleDebug --no-daemon --stacktrace`.
- **Result:** the APK is uploaded as a build **artifact** named
  `codeboard-debug` (kept for 7 days). Download it from the run's summary page,
  unzip, and install `app-debug.apk` on your device.

### If no build appears

GitHub Actions only runs when it is enabled and when a push is made with normal
credentials. If you push the workflow and see no run, check, in order:

1. **Actions enabled?** On a forked repo, GitHub disables Actions until you open
   the **Actions** tab once and click *"I understand my workflows, go ahead and
   enable them."* Forks start with Actions off.
2. **Who pushed?** Pushes made by a GitHub App / automation token (for example,
   commits created through an API or bot) deliberately do **not** trigger
   workflows. Push from your own machine, or use the **Run workflow** button on
   the Actions tab to start it by hand.
3. **Right branch?** The workflow runs on the branch you pushed. Merge to
   `master` (or use *Run workflow* and pick the branch) to build the mainline.

This workflow is modelled on the working build in the author's
[TrackyTime](https://github.com/wjeroen/TrackyTime) repo.

### Signing (why builds install over each other)

Every build is signed with the **same** debug key, so a new APK installs straight
over an older one with no uninstall. The key comes from a `debug.keystore`
committed at the repo root. That is safe: a *debug* keystore is not a secret (it
uses Android's well-known debug credentials), and it is never used for store
releases.

If you would rather keep the keystore out of the repo, add these four repository
secrets and delete `debug.keystore`; the build picks them up automatically when
they are present:

- `DEBUG_KEYSTORE_BASE64` (the keystore file, base64-encoded)
- `DEBUG_KEYSTORE_PASSWORD`
- `DEBUG_KEY_ALIAS`
- `DEBUG_KEY_PASSWORD`

This is **debug** signing only. A real **release** signing key must never be
committed, always keep that in secrets.

---

## Using the keyboard

- **SYM key:** switches between the main page and the symbol pages.
- **Ctrl+SYM (or a `{clip}` key):** opens the clipboard page: 8 slots holding your
  pinned snippets first (marked 📌, set in settings) and your most recent copies in
  the rest, with a Clear key to wipe the history. While Ctrl is held the SYM key
  itself turns into the clipboard icon, matching the `{clip}` key.
- **Top action row:** editable per page in settings. The default is Esc, Tab,
  emoji (ghost on the SYM page), arrows, settings, SYM.
- **Shift and Ctrl are three-state and behave identically:** tap for one key press,
  lock to keep them on, tap again to clear. Shift shows an outline arrow when off, a
  **filled arrow** while one-shot, and a filled arrow **with an underline** while
  caps-locked. Ctrl shows "Ctrl", then "CTRL" while one-shot, then an underlined
  "CTRL" while locked. Both lock the same two ways: **double-tap** the key, or
  **long-press** it.
- **Drag the Spacebar** left/right to move the cursor character by character, with a
  haptic tick per character (a plain tap still types a space). This replaced the old
  space long-press IME picker.
- **Split keyboard:** Settings has an Off / Auto / On switch (Auto by default). Auto splits
  the keyboard into two halves on wide screens (>= 600dp, tablets/foldables). The letter rows
  duplicate their inner key (e.g. G and V on QWERTY) so each thumb has one. The action, number,
  symbol, and custom rows split down the middle (rows wider than ~12.5 key-widths stay full
  width). On QWERTY the home (`asdf`) and bottom (`zxcv`)
  rows are inset slightly and Shift/Backspace widen by the same amount, so `s d f g` line up over
  `z x c v` (a Gboard-style stagger). The central gap is identical on every row and, on very wide
  screens, each half stops growing at 5 key-heights so the gap takes the extra space and the keys
  stay near your thumbs. The left/right margin is set by **Split side margin (%)** (default 5).
- **Hold an arrow key** to auto-repeat it.
- **Emoji page:** tap an `{emoji}` key to open it. Category tabs on top (the clock
  is your recently used emojis), a scrollable grid in the middle, and ABC (back to
  letters), space, and backspace at the bottom. Tapping an emoji types it.
- **Ghost mode:** tap a `{ghost}` key (the ghost icon, on the SYM action row by
  default) to toggle. The keyboard becomes highly transparent and the app behind
  it keeps almost its full size (only the system navigation bar's strip stays
  reserved, because that bar stays opaque and would otherwise permanently hide
  whatever sits behind it). Meant for remote-desktop apps, where the normal
  resize shrinks the mirrored screen. While it is on, everything behind the
  keyboard area is visible but not tappable; tap the ghost again to return to
  normal.
- **Scroll keys:** `{scrollup}` / `{scrolldown}` act like clicks of a mouse wheel:
  each press sends "Scroll lines per click" (default 3) arrow-key events, and
  holding repeats. They only scroll where arrow keys scroll (browsers, documents;
  terminals treat arrows as command history instead), so they are not on any
  default row; add them where you want them.
- **Suggested-word key:** add `{suggest}` to any editable row. After you type a
  word (and even right after the space that follows it), the key shows the
  Android spellchecker's correction when the word looks like a typo; tapping the
  key replaces the word. It stays blank when there is nothing to fix. This uses
  the system spell checker, so one must be enabled in
  *System Settings, Languages & input, Spell checker*; without one the key does
  nothing. It is a single key by design, not a suggestion strip. The key is
  three keys wide and shrinks long corrections to fit. Only single-word
  corrections are shown (the spellchecker's multi-word "personalized"
  predictions are filtered out), and only in the keyboard's language (English).
  If the system spellchecker service is having a bad moment (Gboard's crashes
  now and then), the keyboard quietly reconnects and retries; a suggestion may
  then take a beat longer to appear.
- **AI reword keys:** put `{p1}`…`{p6}` on any editable row, then fill in the
  **AI reword** section in settings: an OpenAI-compatible base URL (OpenAI by
  default; Groq and OpenRouter URLs are in the setting's help text), your own
  API key, a model name, and up to six prompts. Select text in any app, press a
  prompt key: the selection is sent as "prompt + selected text" and the AI's
  reply replaces the selection. While a request runs the keyboard shows small
  status toasts; if you move the cursor before the reply lands, the reply is
  parked on the clipboard (and the clipboard page) instead of being inserted in
  the wrong place. Keys with an empty prompt do nothing. Prompt 1 ships with a
  grammar-fixer as a working example. The **System prompt** (the "reply with
  only the text" instruction) is editable, and a **Reasoning effort** setting
  defaults to Auto, which sends reasoning-capable models (GPT-5.x, o-series,
  Groq gpt-oss) their lowest thinking level so replies stay fast, then falls
  back safely if a model does not accept it. Plain models like gpt-4o-mini are
  unaffected. Each provider needs its own model name, so a Groq base URL needs a
  Groq model (for example `llama-3.3-70b-versatile` or `openai/gpt-oss-20b`),
  not an OpenAI one. If a key seems to do nothing, the **Debug log** in the
  Diagnostics settings section shows the last requests and any error.

---

## Special-key tokens in custom rows

Every editable row accepts **tokens** next to plain characters: the per-page
action rows, the number/symbol rows, the SYM page's navigation and F-key rows,
and the bottom-row segments between Ctrl and space and between space and Enter.
A token is a key name in curly braces; anything else in the text stays an
ordinary character key. Unknown tokens and lone braces are kept as literal
characters, so the default SYM row `` \|/[]{}<>: `` still builds exactly as
before. An emptied row disappears entirely (the bottom rows keep their fixed
Ctrl, space, and Enter).

| Tokens | Keys they add |
|---|---|
| `{esc}` `{tab}` `{sym}` `{clip}` | Esc, Tab, the SYM page switch, the clipboard page (clipboard-with-lines icon) |
| `{left}` `{right}` `{up}` `{down}` | Arrow keys (auto-repeat on hold) |
| `{home}` `{end}` `{pgup}` `{pgdn}` `{ins}` `{del}` | Navigation and editing keys |
| `{f1}` ... `{f12}` | Function keys |
| `{selectall}` `{cut}` `{copy}` `{paste}` `{undo}` `{redo}` | Editing actions |
| `{space}` `{enter}` `{bksp}` | Extra space/Enter/Backspace keys |
| `{settings}` | Opens this app's settings |
| `{emoji}` | Opens the emoji page |
| `{scrollup}` `{scrolldown}` | Mouse-wheel-style scroll clicks (see the "Scroll lines per click" setting) |
| `{ghost}` | Toggles ghost mode (transparent keyboard that does not push the app up); ghost icon |
| `{suggest}` | Shows the spellchecker's correction for the word you just typed; tap to apply (3 keys wide) |
| `{p1}` ... `{p6}` | AI reword: send the selected text to your AI with prompt 1…6; the reply replaces the selection |

Example: the default main action row is
`{esc}{tab}{emoji}{left}{down}{up}{right}{settings}{sym}`; the SYM page's swaps
`{emoji}` for `{ghost}`. The letter rows and the Shift, Ctrl, Space, Enter, and
Backspace keys are not customizable, by design.

> **Why the scroll keys use arrow events:** Android does not let a keyboard app
> inject true mouse-wheel events into other apps, so each "click" sends N
> discrete arrow-key presses instead (N is the "Scroll lines per click"
> setting, like the lines-per-click setting of a real mouse wheel). Remote
> desktop clients forward these to the host machine.

---

## Long-press reference

All four layouts are Gboard-style. Each letter shows a small **corner symbol**
(top-right). **Pressing** a key instantly shows a bright popup cell above it with just
that character (same square shape as a grid cell). **Holding** for 300ms (Gboard's
default long-press delay) expands that cell into a popup grid of alternates: the
**[default]** (shown in brackets, which is also the corner symbol) plus every option.
Lifting without sliding types the default; sliding the finger onto another cell
highlights it and types that one instead. Single-option keys work the same way, they
just show one cell.

Every key uses this same floating cell now (Ctrl, Backspace, Enter, the F-keys, and so
on, not just letters), each with a soft drop shadow, floating just above the key. The
spacebar is the one exception: it stays put and brightens, because dragging it is the
cursor control. While Shift is held, the alternates are shown capitalised, matching what
gets typed.

> The tables below are the **QWERTY** reference. AZERTY, Dvorak, and QWERTZ share the
> same per-letter accents (a letter's accents follow the letter, not its position), but
> their popup *arrangement* (which cell is the default, column count) is generic for now
> and may be tuned per layout later. See [`TODO.md`](./TODO.md).

**Number keys** (the top row is the editable "Number/symbol row" setting, default
`` `1234567890-= ``; any digit, wherever it lands, holds for its superscript default plus
fractions, no corner symbol):

```
1 → ⅙ ⅐ ⅛ ⅑ ⅒  /  [¹] ½ ⅓ ¼ ⅕
2 → [²] ⅖ ⅔
3 → [³] ⅗ ¾ ⅜
4 → [⁴] ⅘
5 → [⁵] ⅝ ⅚
6 → [⁶]
7 → ⅞ [⁷]
8 → [⁸]
9 → [⁹]
0 → ⁿ ∅ [⁰]
```

**Corner symbols** (letters)

```
Row 1:  Q %   W \   E |   R =   T [   Y ]   U <   I >   O {   P }
Row 2:  A @   S #   D €   F -   G &   H -   J +   K (   L )
Row 3:  Z *   X "   C '   V :   B ;   N !   M ?
```

**Multi-character popups** (default in `[ ]`):

```
A → æ ã å ā ɒ ɑ  /  [@] à á â ä ɑ̃
E → ę ë ē ė ə ɛ̃  /  è [|] é ê ɜ ɛ
I → ɪ ij į ì ĩ  /  ī ï î [>] í
O → ɔ̃ œ̃ õ ō ø ò  /  ɔ œ ö ô ó [{]
U → ũ ù ū ʊ  /  û [<] ú ü
Y → ʏ ij [ ] ] ÿ ý
C → ć ['] ç č
N → ŋ ɲ ń [!] ñ
S → [#] ß ʃ
J → [+] j́
D → [€] $ £ ¥ ¢ ð
```

**Symbol keys** (corner symbol is the default; some add IPA):

```
Q [%] ʔ   W [\]   R [=] ʁ ɹ ɾ ʀ   T [[] θ   P [}]
F [-]   G [&] ɣ   H [-] ɦ   K [(]   L [)]
Z [*] ʒ   X ["]   V [:] ʌ   B [;]   M [?]
```

**Bottom row** (`Ctrl  ,  space  .  enter`; Ctrl and Enter are equal width, comma and
period are letter width):

```
,  (comma,  corner `) → [`] ː ˈ ˌ
.  (period, corner ,) → · _ & % " +
                        - : @ ' / ;
                        ( ) # ! [,] ?
```

The comma key also offers the backtick `` ` `` as its hold-default, with the IPA
stress/length marks kept as slide alternates.

---

## Settings reference

Settings live in the *Codeboard app*. The main screen has **Change keyboard**
(the system IME picker) at the top, then seven categories you tap into, each
opening with a back arrow. Every category except **About** starts with a
**View Keyboard** section (a "Click here to see changes" field, so you can test
without leaving the screen). Each category is backed by its own file in
[`res/xml/`](app/src/main/res/xml) (the root list is `preferences.xml`).

| Category | What it controls |
|---|---|
| **Layout and Features** | **Set Keyboard Layout** (QWERTY/AZERTY/Dvorak/QWERTZ) at the top, **Split keyboard** (Off / Auto / On, Auto default), **Split side margin (%)** (default 5), key-press sound, vibration (+ length in ms), font size, keyboard size (portrait and landscape separately), **Scroll lines per click** (default 3), **Ghost mode opacity (%)** (default 25), and the notification shortcut. |
| **Theme** | Theme picker, custom-theme toggle with background/foreground color pickers, key borders, and dynamic navigation-bar coloring. |
| **Custom Rows** | The **special-key token cheat sheet**, then the editable **Main page rows** (action row, number/symbol row, optional extra row, and the two bottom-row segments) and **Sym page rows** (action row, symbol rows 1-4, the navigation row, the F-key row, and the two bottom-row segments). |
| **Clipboard Page** | How the page works (pins fill first, history fills the rest) and the 7 pin snippet fields (empty by default). |
| **AI prompt keys** | The OpenAI-compatible API base URL (OpenAI default, Groq `https://api.groq.com/openai/v1`, OpenRouter `https://openrouter.ai/api/v1`), your API key, the model name, an editable **System prompt** (its summary shows your text), a **Reasoning effort** setting (**Auto** keeps thinking as low as each model allows so replies stay fast, or **Custom** to type an explicit level), and the six prompts behind `{p1}`…`{p6}`. |
| **Backup and Restore** | Export / import all settings, and reset everything to default or reset just the symbols to the "Old Codeboard" layout. |
| **About** | Restart the tutorial, an "Open on GitHub" link, and the **Debug log** (a tappable on-device log of what the keyboard is doing for troubleshooting, capped at 1000 lines, not part of Backup). |

---

## Backup and restore

The **Backup** category exports every `SharedPreferences` value (including your
custom symbol rows and clipboard pins) to a single JSON file, and imports it
back later.

- It uses Android's **Storage Access Framework** (the system file picker), so it
  needs **no extra permissions** and writes wherever you choose (Drive, local
  storage, etc.).
- **Heads-up:** the export contains every setting, including your **AI API
  key** (if set), so treat the exported file like a secret.
- Implementation: `KeyboardPreferences.exportToJson()` / `importFromJson()`
  handle the (de)serialisation; `SettingsFragment` wires up two
  `ActivityResultLauncher` instances for the create-document / open-document
  flows.

---

## Architecture and codebase map

**The big idea:** Codeboard is a **fully custom IME**. It does **not** use
Android's built-in `KeyboardView` / `Keyboard` XML system. Every key is its own
small `View`, and the whole keyboard is laid out from normalized coordinates.
Understanding these few facts explains most of the code:

1. **Each key is a `View`.** A key is a `KeyboardButtonView extends View`. Touch
   is handled in its `onTouchEvent` (`ACTION_DOWN` / `MOVE` / `UP` / `CANCEL`).
   `ACTION_MOVE` drives the long-press alternates popup (sliding to pick a character)
   and the spacebar cursor drag (`handleSpaceCursorDrag`).
2. **Geometry is normalized.** Keys are positioned with `Box` coordinates that
   are fractions from 0.0 to 1.0 of the keyboard's width and height. They are
   converted to pixels in `KeyboardButtonView.layout()`. A plain inset is just an
   `addGap` spacer (a real "key" with no view, `isSpacer`, skipped by `KeyboardUiFactory`).
   The split keyboard uses a dedicated central marker (`addSplitGap` / `KeyInfo.isSplitGap`): the
   row builder reserves a fixed fraction of the width for the gap and lays out each half
   independently (`KeyboardLayoutRowBuilder.buildSplit`), so the gap is identical on every row
   regardless of key count and the two halves can use different key widths (the Gboard stagger).
3. **Press preview, then long-press alternates.** Both are the same `PopupKeyboardView`
   in a non-touchable `PopupWindow` above the key. (a) The instant *preview* (character
   keys, `hasCharPreview()`): on press, a single bright cell showing just the pressed
   character (`configurePreview`). (b) The *alternates*: holding for `POPUP_DELAY_MS`
   (300ms) calls `showPopup()`, which resizes that same popup into the full grid
   (`configure(KeyInfo)`) with the default cell bright. The popup is anchored so the
   default/selected cell sits above the key. Icon, modifier, and multi-char keys have
   no text popup, so they instead lift in place (`setTranslationY(-200)` + scale) in
   `animatePress()`.
4. **Long-press has two paths.** For modifier keys, `CodeBoardIME.onPress()` starts a
   `Timer` that fires `onKeyLongPress()` after `ViewConfiguration.getLongPressTimeout()`;
   it handles shift-lock (code 16) and ctrl-lock (code 17). For keys that have an
   alternates popup, `KeyboardButtonView` runs its **own** `Handler`-based long-press
   that opens the popup. The **spacebar** no longer opens the IME picker on long-press;
   instead, dragging it horizontally moves the caret (`onSpaceCursorMove` uses
   `InputConnection.setSelection` so the caret stays inside the field and stops at the
   ends, with a per-character haptic tick; it sets `longPressedSpaceButton` so no space
   is typed). A boundary-guarded arrow-key fallback covers editors without
   `getExtractedText`.

### How a key-press becomes text (high level)

```
finger down on a KeyboardButtonView
        │
        ▼
onTouchEvent(ACTION_DOWN) ──► animatePress()  (lift/scale the key view)
        │                  └► CodeBoardIME.onPress(code)  (start long-press Timer)
        │
        ├─ (held long enough) ─► Timer fires ─► CodeBoardIME.onKeyLongPress(code)
        │                                        (shift-lock / ctrl-lock / IME picker)
        ▼
onTouchEvent(ACTION_UP) ───► animateRelease()  (drop the key view back)
                          └► CodeBoardIME.onKey(code) / onText(text)
                                   │
                                   ▼
                          InputConnection.commitText(...)      (normal characters)
                          InputConnection.sendKeyEvent(...)    (arrows, Tab, editing)
```

### File map

| File | Role |
|---|---|
| `CodeBoardIME.java` | The IME service. Assembles the keyboard, owns the long-press `Timer`, `onPress` / `onKey` / `onText` / `onKeyLongPress`, and dispatches characters and key events to the active text field. Also hosts the new action codes (settings/emoji/scroll/ghost/clip pages), the emoji page state, ghost mode's `onComputeInsets` override (which reserves only the opaque system navigation bar strip), the clipboard-history listener (`OnPrimaryClipChangedListener` + `recordPrimaryClip`, skipping sensitive clips), the suggested-word logic (a `SpellCheckerSession` fed per keystroke from `onUpdateSelection`, applied by `applySuggestion`, with a watchdog that recycles the session when Gboard's flaky spellchecker stops answering), and the AI reword keys (`handleAiPromptKey` + `AiRewordClient`). The Shift/Ctrl tap and long-press handling goes through one shared `handleModifierTap` / `applyModifierResult` pair, with the decisions made by `ModifierStateMachine`. |
| `ModifierStateMachine.java` | The pure (no-Android, JVM-testable) three-state Shift/Ctrl logic: tap, double-tap lock, tap-while-locked, long-press, and which raw modifier key event each transition sends. Exists exactly once so the two modifier keys can never drift apart. |
| `AiRewordClient.java` | Minimal OpenAI-compatible chat-completions client behind the `{p1}`…`{p6}` keys (OpenAI, Groq, OpenRouter, ... differ only by base URL/key/model). One background thread per request. Sends the editable system prompt as a `system` message, and asks reasoning models for their lowest thinking level with a none -> minimal -> low -> off fallback. Handles gateways that report errors as HTTP 200. |
| `layout/Box.java` | Normalized (0.0 to 1.0) rectangle used to position a key. |
| `layout/Key.java` | Runtime model of a placed key (its `Box` + its `KeyInfo`). |
| `layout/Definitions.java` | Concrete key/row definitions: the four base layouts (QWERTY/AZERTY/Dvorak/QWERTZ), the Gboard-style long-press rows (corner symbols + alternates) and bottom row, the arrows row, the copy/paste row, and custom symbol rows (incl. the editable top row; `addCustomRow` attaches digit fraction popups via `addDigitFractionPopup`). Also the **special-key token system**: `TOKENS` (the recognised names), `parseUnits` (splits a row string into characters and `{token}` units), and `addTokenKey` (the registry mapping each token to its key), plus the new action-code constants (`CODE_SETTINGS`, `CODE_EMOJI_PAGE`, `CODE_SCROLL_UP/DOWN`, `CODE_GHOST_MODE`, `CODE_CLIPBOARD_PAGE`). Per-letter long-press is split into shared accent **data** (`letterSymbol` / `letterAccents`) and per-layout **arrangement** (`addLetterKey`, the seam for future per-layout tuning; QWERTY keeps a hand-tuned arrangement inline). `splitCurrentRow` adds the central split gap to rows that have no manual split. |
| `layout/EmojiData.java` | Static emoji catalog for the emoji page: category tab glyphs and the emojis per category (index 0 = recents, filled from preferences at runtime). |
| `layout/ui/EmojiPageView.java` | The emoji page view: category tabs, the scrollable `GridView` of emojis, and the ABC/space/backspace bottom row. Calls back into `CodeBoardIME` (`commitEmoji`, `exitEmojiPage`, `keyFeedback`). |
| `layout/builder/KeyboardLayoutBuilder.java` | Fluent builder that assembles rows/keys and computes the normalized layout. |
| `layout/builder/KeyboardLayoutRowBuilder.java` | Distributes key widths within a single row. |
| `layout/builder/KeyInfo.java` | The per-key data model (label, codes, shift behavior, the long-press fields `cornerLabel` / `popupChars` / `popupDefaultIndex` / `popupColumns`, and `isSpacer` for empty gap "keys"). |
| `layout/builder/KeyboardLayoutException.java` | Thrown on malformed layout definitions. |
| `layout/ui/KeyboardButtonView.java` | The per-key `View`: drawing, touch (`onTouchEvent`), the press animation (`animatePress` / `animateRelease`), and the long-press alternates popup (`showPopup` / `PopupWindow`). |
| `layout/ui/PopupKeyboardView.java` | The grid of long-press alternates drawn above a held key. Display-only: the key view forwards absolute finger coordinates so this view can highlight the cell under the finger; the key view reads `getSelectedChar()` on release. |
| `layout/ui/KeyboardLayoutView.java` | The container `ViewGroup` that lays out all the key views from their `Box` coordinates. |
| `layout/ui/KeyboardUiFactory.java` | Builds the view hierarchy for a given layout + theme. |
| `theme/UiTheme.java` | The `Paint`s and colors the views draw with, including `previewBodyPaint` (brighter pressed key / popup cell), `popupSelectedPaint` (the highlighted alternate), and `cornerPaint` (the small corner symbol). |
| `theme/ThemeDefinitions.java` | The seven built-in theme presets, plus `byIndex(index, nightMode)`: THE one mapping from the "Choose Theme" list index to a theme (used by both the keyboard and the settings screen; it used to be copy-pasted in both and had drifted). |
| `theme/ThemeInfo.java` | Data holder for a single theme's colors. |
| `theme/IOnFocusListenable.java` | Small focus-callback interface. |
| `KeyboardPreferences.java` | Every `SharedPreferences` read/write in one place (incl. the editable row texts, scroll lines, ghost opacity, the recent-emojis list, and the clipboard history), plus `exportToJson()` / `importFromJson()` for Backup. |
| `SettingsFragment.java` | Drives every settings screen from one class: the root category list and each category's sub-screen (chosen by a `screen` argument, with every `findPreference` null-guarded since a screen holds only some keys). Hosts the Storage Access Framework launchers for Backup, the colour pickers, the reset dialogs, the reasoning Auto/Custom toggle, and the Debug log dialog. |
| `MainActivity.java` | Launcher activity and settings host. Implements `OnPreferenceStartFragmentCallback` so tapping a category opens its sub-screen on the fragment back stack, with a back arrow in the purple action bar. |
| `DebugLog.java` | App-wide diagnostic log for any feature (AI, spellchecker, backup, errors). Appends timestamped lines to a private file, capped at the most recent 1000 lines and kept out of the Backup export, shown by the About screen's Debug log item. |
| `IntroActivity.java` / `IntroFragment.java` | First-run tutorial (built on the AppIntro library). |
| `NotificationReceiver.java` | Backs the "open keyboard using notification" feature. |
| `res/xml/preferences.xml` | The root settings screen (the category list). Each category has its own file: `preferences_layout_features.xml`, `preferences_theme.xml`, `preferences_custom_rows.xml`, `preferences_clipboard.xml`, `preferences_ai.xml`, `preferences_backup_restore.xml`, `preferences_about.xml`. |
| `res/xml/method.xml` | IME metadata: declares the single `en_US` subtype. |
| `res/values/array.xml` | The Layouts and Themes lists shown in settings. |

### Tests

| File | Covers |
|---|---|
| `test/.../KeyboardLayoutRowBuilderTest.java` | Pure-JVM unit test of row width distribution, plus characterization tests of the split engine (`buildSplit` gap width and equal halves, `insertMidpointGap` marker placement, the max-width cutoff). |
| `test/.../ModifierStateMachineTest.java` | Pure-JVM characterization of the full Shift/Ctrl tap / double-tap / lock / long-press transition table. |
| `test/.../DefinitionsParseUnitsTest.java` | Pure-JVM characterization of the custom-row token parser (tokens vs literal characters vs lone/unknown braces). |
| `androidTest/.../DefinitionsTest.java` | Layout definitions (instrumented). |
| `androidTest/.../KeyboardLayoutBuilderTest.java` | Layout builder (instrumented). |
| `androidTest/.../MainActivityTest.java` | Main activity (instrumented). |

---

## Project facts

| | |
|---|---|
| Application ID | `com.gazlaws.codeboard.fork` (distinct from the original `com.gazlaws.codeboard`, so both can be installed side by side) |
| App name | "CodeBoard Fork" (placeholder, rename in `res/values/strings.xml`) |
| Version | 6.5.0 (versionCode 30) |
| Min SDK | 23 (Android 6.0) |
| Target SDK | 35 |
| Compile SDK | 34 |
| Language | Java |
| Build | Gradle 8.10.2, Android Gradle Plugin 8.8.0, JDK 17 |
| Permissions | `VIBRATE`, `POST_NOTIFICATIONS`, `INTERNET` (only for the AI reword keys) |
| Notable libraries | AndroidX AppCompat / Preference, Material Components, AppIntro, a Material color-picker dialog |

---

## Credits & license

- **Original app and all original code:** [**gazlaws**](https://github.com/gazlaws-dev)
  via [gazlaws-dev/codeboard](https://github.com/gazlaws-dev/codeboard). Please
  support the original author:

  <a href="https://www.buymeacoffee.com/gazlaws" target="_blank"><img src="https://www.buymeacoffee.com/assets/img/custom_images/orange_img.png" alt="Buy the original author a coffee" style="height: 41px !important;width: 164px !important;"></a>

- **This fork:** maintained at [wjeroen/codeboard](https://github.com/wjeroen/codeboard).

See [`LICENSE.txt`](./LICENSE.txt) for license terms.
