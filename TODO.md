# Codeboard TODO

Task list for **wjeroen/codeboard**, a maintained fork of
[gazlaws-dev/codeboard](https://github.com/gazlaws-dev/codeboard).

The checklist is up top. The detailed implementation plans for the planned
features are in **Feature Plans** at the bottom of this file. How the app
actually works (architecture, codebase map, build and install) is in the
[README](./README.md).

> 📌 **When you add a big feature or behaviour change versus the original**, also
> record it (high level) in the README's "Differences from the original" section,
> so people deciding whether to switch know what to expect.

---

## Current Sprint

### High Priority
- [ ] **Decide the narrow-screen label strategy** (deferred, needs the user's pick). On the
      cover screen (~344dp, single non-split keyboard) multi-letter labels (SYM, CLIP, Home,
      PgUp, PgDn, Ctrl, Clear, F10) are wider than their keys and get clipped. Per-key auto-fit
      was prototyped (shrink each label to fit) and REJECTED as too ragged (mixed text sizes in
      one row). Front-runners: (1) give the pure-action keys real icons (PgUp/PgDn already have
      the scroll double-chevron icons; Home/End can be first/last-page bars; Del has no clean
      icon), plus a quiet auto-fit floor for the leftovers; or (2) one consistent smaller font
      for every 2+ character label (Gboard "?123" style). See the chat discussion.
- [ ] **On-device check of the rest of the v6.2.x batch** on BOTH screens (see the
      [Fold4 testing memory] for the two display ids and the wm-size narrow-screen trick):
      clipboard history recording + the 8-slot page + Clear key, the editable
      action/nav/F-key/bottom rows, the action row splitting, and ghost mode reserving only
      the navigation-bar strip. (Shift/Ctrl three-state visuals, the Ctrl double-tap lock, and
      the SYM->clipboard icon swap were confirmed on the inner screen in v6.2.2.)
- [ ] **Remaining on-device checks for the v6.3/v6.4 batch** (most of it was verified on device
      2026-07-04 by subagent test sweeps, see Completed Recently; these are the leftovers):
      - **AI reword keys: user-tested WORKING** (2026-07-04 evening, with their real API key:
        "the llm prompt keys work well!!"). Still untested minor paths: the error toasts (no key
        set / nothing selected) and the "selection changed -> reply parked on the clipboard" path.
      - **AI reword v6.5.0 additions (installed on the Fold4, need finger-testing)**: the new
        System prompt setting, the Reasoning effort Auto/fallback (confirm GPT-5.x replies are now
        fast, not medium-slow), and the general Debug log dialog (Diagnostics). Retry the earlier
        Groq failure with a real Groq model name (e.g. `llama-3.3-70b-versatile`), and read the
        Debug log if it still fails.
      - **Suggested-word reliability**: REBOOT THE PHONE (still untried), then finger-test.
        Late-day findings (2026-07-04): Gboard's spellchecker stopped answering ALL queries
        system-wide; force-stopping Gboard did not revive it; the user's evening field test:
        worked twice (once right after switching to Gboard and back, which recreates our
        session at a lucky moment), mostly blank, and toggling Gboard's own spellcheck settings
        changed nothing. The keyboard's side is provably correct (sessions bind, queries go
        out, the 4s watchdog recycles dead sessions; it all worked flawlessly earlier the same
        day when the service was healthy). Log markers for future debugging: "spellchecker
        session", "spellcheck answered", "recycling". Code-free option to try someday: select a
        non-Google spell-checker service in the system settings if the phone offers one (the
        keyboard binds whatever service is selected).
      - **Cover screen** pass for the wide {suggest} key and the AI keys (narrow layout).
      - **Themes**: pick each theme once; "System Default" from the settings screen now follows
        dark mode (it previously always seeded the dark colors - that was the drift the dedup
        fixed).
- [ ] Install the CI-built `codeboard-debug` APK on a real device and smoke-test
      the two never-run app changes (Backup export/import, third SYM row fix).
      The CI build is green; this is the on-device check.
- [ ] **Tune the non-QWERTY long-press POPUP arrangements** (AZERTY, Dvorak, QWERTZ).
      Splitting looks okay on all of them (confirmed on device, 2026-07-04) - what is NOT right
      yet is the long-press popup grid: every non-QWERTY layout uses one generic arrangement
      (symbol first, then accents, ≤6 columns), so the characters sit in positions that don't
      look good / don't put the default cell where the finger is. The shared accent DATA
      (`letterSymbol`/`letterAccents`) is fine; the per-layout ARRANGEMENT is the part to tune.
      The seam is `Definitions.addLetterKey` (QWERTY's hand-tuned arrangement in
      `addGboardQwertyRows` is the reference; Gboard puts the default cell nearest the key's
      screen position).

### Features to Implement

> 🧭 **Roadmap note (updated 2026-07-02):** the token **foundation has landed** (see Completed
> Recently), along with the Settings button, the Emoji page, scroll keys, and ghost mode. The
> remaining button features below now really are "register one more button".

- [ ] **AI reword follow-ups** (v1 landed 2026-07-04 as the `{p1}`..`{p6}` token keys, see
      Completed Recently; these are the "full DictateKeyboard parity" ideas from reading their
      code): an AI-prompts PAGE listing all prompts with names (like the emoji/clipboard pages);
      named prompts (label + instruction instead of bare instruction); a prompt library to pick
      from; per-prompt provider/model; a model-catalog picker (GET /models, like Dictate's
      OpenRouter picker); streaming; an Anthropic-native provider option (currently reachable
      via OpenRouter's OpenAI-compatible layer).
- [ ] **Korean (Hangul) characters on the QWERTY keys** (an opt-in setting, purely for fun; it
      deliberately diverges from the standard Korean *dubeolsik* layout by mapping jamo onto their
      closest Latin-alphabet cousins, e.g. g→ㄱ, n→ㄴ; tense/compound relatives like ㄲ can sit as
      extra long-press alternatives on the same key). Two phases:
      1. **Phase 1 - jamo as long-press alternates, no combining** (small): a setting that swaps
         the IPA characters in the letter popups (`letterAccents`) for Hangul jamo. Mostly data
         entry on the existing popup system. LIMITATION: taps output disconnected jamo (ㅎㅏㄴ,
         not 한), because the keyboard only ever `commitText`s final characters - to a Korean
         reader that looks broken, so phase 1 is a stepping stone / single-letter tool.
      2. **Phase 2 - a real Hangul automaton** (a proper feature, roughly emoji-page sized): a
         state machine that composes jamo into syllable blocks via `setComposingText` (the
         "still building this" underlined mode), finalizing the block on any other key, cursor
         move, or page switch. Must handle compound vowels (ㅗ+ㅏ=ㅘ), compound tails (ㄱ+ㅅ=ㄳ),
         the carry-over case (한 + vowel -> 하나), and per-jamo backspace. Keep it scoped to the
         Korean mode only, so the rest of the keyboard keeps its commit-immediately behaviour
         (see the README architecture notes on why commitText suits a coding keyboard).
- [ ] **Visual row-builder UI** (the "deluxe" version of the token foundation): a settings screen
      that builds a custom row by picking keys from a palette instead of typing `{tokens}`.
- [ ] **Apply the split stagger to QWERTZ / AZERTY / Dvorak** once QWERTY is confirmed good on a
      device. QWERTY has the hand-tuned 0.4 inset; the others currently split without it. Doing this
      also brings their bottom row (Ctrl/comma/period/Enter) into line, since the shared bottom row
      is now sized to the staggered Shift/Backspace width. NOTES (2026-07-04): the split engine now
      has characterization tests (`KeyboardLayoutRowBuilderTest`), so this refactor has its safety
      net; and the user reports the un-staggered split already looks okay on those layouts, so this
      is optional polish, not a fix.
- [ ] **Feature E: clipboard history** (medium-large, not yet designed). Replace the
      current fixed setup (7 manually-set pins plus the single current clipboard) with a
      real, growing history of recently copied items you can scroll and paste from on the
      Ctrl+SYM page. Needs a design pass first: where/how history is stored, how many
      items, and how to clear it for privacy.

### Bug Fixes
- [ ] (none open)

### Testing
- [x] Build the debug APK in CI: run is green, `codeboard-debug` artifact (~5.4 MB) produced (2026-06-25)
- [ ] Install that APK on a device and smoke-test the two never-run changes (tracked under High Priority)

### Documentation
- [x] Rewrite README: full feature list, build/CI steps, settings, and a codebase map (2026-06-25)
- [x] Convert this TODO into a proper checklist; keep the feature plans in this file (2026-06-25)
- [x] Drop the Google Play references, this fork will diverge from the original (2026-06-25)

---

## Completed Recently
- [x] **Settings menu restructured into tap-in categories, git identity scrub, semicolon sweep**
      (2026-07-05, still v6.5.0, installed on the Fold4 and confirmed working by the user):
      - **Nested settings**: the flat screen is split into one file per category (`preferences.xml`
        root plus layout_features / theme / custom_rows / clipboard / ai / backup_restore / about).
        The root has Change keyboard plus 7 category rows you tap into, each with a back arrow.
        AndroidX nested `<PreferenceScreen>` is no longer supported, so this uses one
        `SettingsFragment` class per screen via `MainActivity.OnPreferenceStartFragmentCallback`
        plus the fragment back stack. Every category except About opens with a "View Keyboard" /
        "Click here to see changes" section, so you can test without leaving the screen. Layout and
        Features leads with Set Keyboard Layout.
      - **AI tweaks**: the System prompt summary now shows the user's text
        (useSimpleSummaryProvider). Reasoning effort is now **Auto / Custom** (picking Custom reveals
        a field to type the level) instead of the full none/minimal/low dropdown. The client-side
        fallback ladder in `AiRewordClient` is unchanged.
      - **Debug log** moved into the About screen as its third item (no separate Diagnostics
        category). The `<think>` strip stayed reverted.
      - **Git identity scrub**: 9 commits carried the real name/email
        (jeroenrawillems / antonius.willems@gmail.com). Another session had already cleaned the
        online branch up to an earlier point, but the local v6.3.0 and v6.4.0 commits (holding the
        real work) were still stamped wrong and not online. Fixed by replaying those 3 commits onto
        the clean online base as `wjeroen` (content byte-identical, nothing lost) and pushing
        (fast-forward, the other session's fix left intact). Local and online now have zero leaked
        identities.
      - **Semicolon sweep**: 54 prose sentence-break semicolons removed from old code comments
        across 14 files (real code semicolons and commented-out code left untouched). No em/en
        dashes remain in scope.
- [x] **AI reword: editable system prompt + reasoning control, plus a general Debug log**
      (2026-07-05, v6.5.0, versionCode 30). Compiled green and installed on the Fold4. Still needs
      hands-on testing with a real key and a valid provider model (see High Priority).
      - **System prompt is now an editable setting** and is sent as a real `system` message
        (before, the "reply with only the text" discipline was glued onto the end of the user
        turn). Default text unchanged, so behaviour for the working OpenAI setup is the same or
        cleaner. `KeyboardPreferences.getAiSystemPrompt`, `ai_system_prompt` preference.
      - **Reasoning effort setting** (`ai_reasoning`, ListPreference, default **Auto**). Auto asks
        reasoning-capable models to think as little as possible so replies are fast. A small
        per-model table picks the lowest supported value up front (gpt-5.1+ and Qwen -> none,
        gpt-5 family -> minimal, o-series / gpt-oss / DeepSeek-R -> low, plain models like
        gpt-4o-mini -> send no field), then falls back down a **none -> minimal -> low -> off**
        ladder if a value is rejected (only on a reasoning-related 400/422, so real errors are not
        masked). Known models use [best value -> off], unknown models walk the whole ladder. A
        manual pick (none/minimal/low/medium/high/off) is used verbatim with no fallback. All in
        `AiRewordClient` (`resolveChain`, `knownReasoningDefault`, `requestWithFallback`).
      - **Why this matters**: with no reasoning field, GPT-5-mini / GPT-5.4-mini defaulted to
        MEDIUM reasoning, which is why they felt much slower than gpt-4o-mini.
      - **General Debug log** (new `DebugLog` class, "Diagnostics" settings section). Logs ANY
        feature, not just AI: AI requests, spellchecker session/answer/recycle events, backup
        import/export, and errors. File-based (`filesDir/debug_log.txt`, kept OUT of the settings
        Backup), trimmed to the most recent 1000 lines so it cannot grow without bound, mirrored to
        logcat. The settings dialog shows the tail with Copy-all and Clear. Replaced the earlier
        AI-only, 80-line, prefs-based log.
      - **`<think>` stripping was tried and REVERTED** the same day (the user said it was not an
        issue and could make things worse). Output is the raw model content again.
      - **Groq help text** now spells out that each provider needs its own model names, with Groq
        examples (`llama-3.3-70b-versatile`, `openai/gpt-oss-20b`). Most likely cause of the user's
        Groq failure: a Groq base URL with an OpenAI model name (gpt-4o-mini), which Groq rejects.
- [x] **Suggest-key overhaul + watchdog, AI reword v1, config cleanups** (2026-07-04, v6.4.0,
      versionCode 29; on-device verified by subagent test sweeps except where noted):
      - **Suggested-word key made to actually work on the Fold4** (the 6.3.0 version had never
        answered once on device). Root causes found by on-device debugging: (1) the spellchecker
        session MUST be bound to an explicit valid locale ("null + refer to settings" never calls
        back on this phone, and a raw `new Locale("en_US")` builds a bogus locale the service
        rejects); (2) Gboard's spellchecker service crashes in bursts ("Failed to reset decoder"
        in logcat) and a session bound to a crashed service stays silently dead forever. Fixes:
        proper BCP-47 locale parsing (`spellLocale`), PER-KEYSTROKE re-querying (a debounced
        variant was tried and reverted, user preference, and redundancy helps with the flaky
        service), and a **watchdog** that recycles an unresponsive session after 1.5s and re-asks
        once per word. Also: only single-word corrections are shown (the sentence API's
        personalized multi-word predictions like "recipe vegan" for "recieve" are filtered out),
        and the key is now **3 keys wide with shrink-to-fit text** (a full-size centered
        correction used to overflow onto neighbouring keys). Permanent Log.d markers
        ("spellchecker session", "spellcheck answered", "recycling") stay in for field debugging.
      - **AI reword v1** (`{p1}`..`{p6}` token keys, user-requested basic version): select text
        anywhere, tap a prompt key, the selection is replaced by the AI's answer to "prompt +
        selection". New `AiRewordClient` (OpenAI-compatible `/chat/completions`; OpenAI, Groq,
        OpenRouter etc. differ only by the new base URL/key/model settings), one request at a
        time, Toast feedback, and if the selection changed while waiting the reply is parked on
        the clipboard instead of inserted wrong. Modeled on DictateKeyboard's rewording (their
        `OpenAiCompatibleClient` + single-user-message prompt shape, incl. handling gateways
        that report errors as HTTP 200). New INTERNET permission (used ONLY for this). NOT yet
        run against a live API (needs the user's key), see High Priority.
      - **On-device test sweep results** (subagent-driven, screenshots on file): clipboard page
        left-aligned snippet rendering PASS; Shift three-state (outline/filled/underline caps
        lock, one-shot consumption) PASS; Ctrl three-state incl. SYM->clipboard icon swap PASS;
        blank suggest key tap is a safe no-op PASS. Found one new bug (clipboard page does not
        live-refresh, see Bug Fixes).
      - **Config cleanups**: dropped the AGP-ignored `buildToolsVersion`, the duplicate
        androidx.preference dependency, and the deprecated manifest `package=` attribute (all
        three had produced warnings on every build).
      - **Clipboard page live-refresh fixed and VERIFIED on device**: a copy made while the
        clipboard page is open now appears in its slots immediately (the listener rebuilds the
        view when the page is showing); previously it only showed after closing and reopening,
        which read as "copy failed".
      - **Spellchecker service saga, end-of-day state**: the {suggest} pipeline is correct and
        was verified working on-device in the morning; from ~21:00 Gboard's spellchecker service
        answered zero queries from ANY fresh session, and restarting Gboard's process did NOT
        revive it -> system-level wedge, reboot pending (see High Priority). The watchdog was
        raised 1.5s -> 4s after logs showed the degraded service answers late rather than never,
        so eager recycling was discarding late answers.
      - **In-app export warning**: the Backup > Export settings row now warns that the export
        includes the AI API key.
      - **Testing infra**: new `.claude/agents/phone-tester.md` subagent definition (Sonnet,
        effort low, the whole Fold4 adb rulebook baked in) so future on-device testing is driven
        by cheap subagents, per the user's workflow preference. Division of labor: finger-testable
        things go to the user by default; subagents handle logcat/process-level work.
- [x] **Suggested-word key, clipboard readability, dedup refactor + its test safety net**
      (2026-07-04, v6.3.0, versionCode 28; compiled + JVM tests green, on-device check pending,
      see High Priority):
      - **Suggested-word key (`{suggest}`)**: a SINGLE key (not a suggestion strip) showing the
        Android spellchecker's correction for the word just typed ("wont" -> "won't"); tapping it
        replaces the word (kept safe: it re-reads the editor text first, so a stale suggestion
        can never eat other text; survives up to two trailing spaces). Not on any default row;
        all spellcheck work is skipped when no {suggest} key is on the current layout. Blank when
        there is nothing to fix or no system spellchecker is enabled.
      - **Clipboard page readability**: snippet slots now draw their text LEFT-aligned at ~2/3 of
        the key font, clipped to the key (was: centered full-size, which hid the start of long
        snippets off both edges); newlines shown as spaces (`KeyInfo.isSnippet`,
        `UiTheme.snippetPaint`, `KeyboardButtonView.drawSnippetLabel`).
      - **Characterization tests** (37 JVM tests, all green): `ModifierStateMachineTest` pins the
        full Shift/Ctrl tap/double-tap/lock/long-press table (quirks included);
        `DefinitionsParseUnitsTest` pins the token parser (tokens vs literals vs lone/unknown
        braces; `parseUnits` made package-visible for it); `KeyboardLayoutRowBuilderTest` gained
        9 split-engine tests (`buildSplit` gap width + equal halves + clamping,
        `insertMidpointGap` marker position by width, the 12.5-unit cutoff).
      - **Consolidated the duplicated logic** (the "changes only land in one spot" fix):
        1. Shift/Ctrl tap+long-press logic extracted into the pure `ModifierStateMachine` and one
           shared `handleModifierTap(isShift)` / `applyModifierResult` pair in `CodeBoardIME` -
           the old mirror-image cases 16/17 are gone and can never drift again.
        2. The theme index switch now lives ONCE in `ThemeDefinitions.byIndex`; the copies in
           `CodeBoardIME` and `SettingsFragment` HAD already drifted (the settings copy ignored
           dark mode for "System Default") - both now follow the system dark-mode flag.
        3. `applyShiftModifier`/`applyCtrlModifier` share the label swap via
           `applyModifierLabel`; the icon-vs-label difference stays deliberate.
        The four per-layout row methods stay duplicated on purpose (wanted seam).
- [x] **Ctrl = Shift parity, clipboard icon, reverted auto-fit** (2026-07-03, v6.2.2):
      - **Ctrl now behaves exactly like Shift**: the same three-state tap logic (tap = one-shot,
        double-tap = lock, tap-while-locked = clear, long-press = lock). Previously Ctrl only
        locked via long-press and a tap-while-locked did nothing. Both share one
        `MODIFIER_DOUBLE_TAP_MS` constant and mirror-image `onKey` blocks. Confirmed on device.
      - **SYM key shows the clipboard icon while Ctrl is held** (matching the `{clip}` key),
        instead of the text "CLIP". New `KeyInfo.onCtrlIcon` + `onCtrlShowIcon()`; the view
        blanks the label and swaps the icon in `applyCtrlModifier`. The Ctrl key itself still
        shows text "CTRL". Confirmed on device.
      - **Reverted the per-key label auto-fit** (prototyped in this session, never committed):
        it shrank each over-wide label to fit, which looked ragged. The narrow-screen label
        overflow is now a deferred decision (see High Priority).
- [x] **Full-row customization, clipboard history, three-state Shift/Ctrl** (2026-07-03, v6.2.x):
      - **Every row is an editable token row now**: the per-page action rows (defaults
        `{esc}{tab}{emoji}{left}{down}{up}{right}{settings}{sym}`, the SYM page swaps {emoji}
        for {ghost}), the SYM nav row ({home}{end}{del}{pgup}{pgdn}), the F-key row between the
        fixed Shift/Backspace ({f1}..{f7}), and the bottom-row segments between Ctrl-space and
        space-Enter on BOTH pages (main: "," and "."; SYM: {f8}{f9}{f10} and {f11}{f12}). Only
        the letter rows, Shift, Ctrl, Space, Enter, Backspace stay fixed. Comma/period keep
        their Gboard popups wherever they are placed.
      - **Settings relabelled and regrouped** into "Main page rows" / "Sym page rows"; dropped
        the wrong "Main+Sym keyboard [Bottom Row]" setting (it only ever fed the SYM page when a
        4th row was set) and the "Replace arrows with cut/copy/paste" toggle (compose the action
        row instead). The old sym3/sym4 "replace the F rows" behaviour is gone: rows simply show
        when non-empty. The demo second-row default from v6.1.0 was reverted (scroll keys are on
        no default row; they do not help in terminals, where arrows mean command history).
      - **Clipboard history** (Ctrl+SYM or {clip}): 8 slots, pins first (📌 corner, still set in
        settings, defaults now empty), the rest filled newest-first from a recorded history
        (OnPrimaryClipChangedListener, capped at 20, skips sensitive clips, JSON in prefs);
        Clear key wipes it. The live clipboard folds in when the page opens.
      - **Three-state Shift/Ctrl visuals**: Shift = outline arrow -> filled arrow (one-shot) ->
        filled arrow + underline (caps lock); Ctrl = "Ctrl" -> "CTRL" -> underlined "CTRL"
        (long-press to lock). Press previews follow label/underline changes too.
      - **Ghost mode polish**: reserves exactly the opaque system navigation bar's strip (the
        app resizes by that sliver, nothing hides behind it); neutral vector ghost icon instead
        of the 👻 emoji. {clip} got a clipboard-with-lines icon (distinct from paste).
      - **Split by width units**: rows split when their summed key sizes are <= ~12.5 units
        (was: <= 12 keys), the gap lands at the width midpoint, and the action row splits too.
- [x] **Custom-row special keys (the "foundation") + five new buttons** (2026-07-02, v6.1.0):
      every editable row (main top/second, SYM rows, SYM-page bottom row) now accepts special keys
      via `{token}` syntax. The registry lives in `Definitions.addTokenKey` (names in `TOKENS`);
      parsing is in `Definitions.parseUnits` (unknown tokens and lone braces like the default
      `[]{}` row stay literal characters, so old rows are untouched). Letter rows, Shift/Ctrl and
      the fixed bottom row stay hardcoded, as planned. Tokens for every existing action key
      ({esc} {tab} {sym} {clip} arrows {home} {end} {pgup} {pgdn} {ins} {del} {f1}..{f12}
      {selectall} {cut} {copy} {paste} {undo} {redo} {space} {enter} {bksp}) plus five NEW keys:
      - **{settings}**: opens the app's settings screen.
      - **{emoji}**: a full emoji page (category tabs, scrollable grid, recents stored in prefs,
        ABC/space/backspace bottom row). New files `EmojiData.java` + `EmojiPageView.java`; page
        state `keyboard_emoji`. Inspired by DictateKeyboard's picker but built natively (Dictate is
        Kotlin-on-FlorisBoard, nothing portable).
      - **{scrollup}/{scrolldown}**: mouse-wheel-style scroll clicks. One press sends N discrete
        arrow-key events (new "Scroll lines per click" setting, default 3, like Windows' wheel
        setting); hold to auto-repeat. NOTE: Android IMEs cannot inject true wheel MotionEvents
        into other apps, so arrow keys are the closest primitive; remote-desktop clients forward
        them to the host.
      - **{ghost}**: ghost mode. The keyboard turns highly transparent (new "Ghost mode opacity
        (%)" setting, default 25) and stops pushing app content up (`onComputeInsets` reports zero
        content inset + `TOUCHABLE_INSETS_FRAME`), for remoting into a desktop without the
        mirrored screen shrinking. Tradeoff: while on, UI behind the keyboard area cannot be
        tapped (the whole frame belongs to the keyboard).
      The second main row's DEFAULT is now `{emoji}{scrollup}{scrolldown}{ghost}{settings}` as a
      demo (an existing saved row wins; clear it in settings to get the demo row). Settings gained
      a token cheat-sheet above the row fields. Verified on the Fold4: token row renders split
      3+2, emoji typing + recents work, ghost toggles on/off with full-size app behind, settings
      key opens settings. versionCode 24 / 6.1.0.
- [x] **Split-mode bottom-row + SYM-row alignment** (2026-06-30): with the QWERTY stagger,
      Shift/Backspace are 1.4 wide, so the shared bottom row (Ctrl/comma/space/period/Enter) and the
      SYM page's F-key row had drifted out of line. Made `0.4` a single `SPLIT_END_SPACER` constant
      and sized both rows from it. Bottom row: Ctrl/Enter now match Shift/Backspace and comma/period
      are letter-width, so Ctrl sits under Shift, comma under z, period under m, Enter under
      Backspace (both modes; the non-split Ctrl/Enter went 1.25 -> 1.5). SYM page: Shift/F1-F4/Backspace
      line up with the letter page's Shift/z-v/Backspace, and F5-F7 widen to fill the right half.
      Confirmed on device. Caveat: AZERTY/Dvorak/QWERTZ are not staggered yet, so their bottom row
      will not line up until the stagger is applied to them (see Features to Implement).
- [x] **Split-mode Gboard stagger + consistent centre gap** (2026-06-30): reworked how the split
      keyboard reserves its central gap. The gap is now a fixed FRACTION of the keyboard width
      reserved by the row builder (`KeyInfo.isSplitGap` + `KeyboardLayoutRowBuilder.buildSplit`),
      with each side laid out independently. So the centre gap is now identical on every row
      regardless of key count, which also fixes the long-standing annoyance where a custom 12-char
      number row showed a narrower gap than the letter rows. On QWERTY the home (a..l) and bottom
      (z..m) rows are inset by `splitEndSpacer` (0.4 of a key) while Shift/Backspace grow by the
      same amount, so `s d f g` line up exactly over `z x c v` and `a..g` read slightly narrower
      than `q..t`, mimicking Gboard. The gap still grows on wider screens (each half capped at 5
      key-heights). QWERTZ uses the same split markers; AZERTY/Dvorak/custom/SYM rows get the
      consistent gap via the midpoint split. **Needs on-device check** (compiled in CI only).
- [x] **Configurable split side margin** (2026-06-30): the left/right margin in split mode is now a
      "Split side margin (%)" setting (default 5, was a hardcoded 0.05). Normal mode stays
      edge-to-edge. (`KeyboardPreferences.getSplitSideMargin`, `preferences.xml`,
      `default_keyboard_preferences.xml`, `CodeBoardIME.onCreateInputView`.)
- [x] **Purple app icon everywhere** (2026-06-29): applied the same +113 deg hue shift used on
      the purple Play Store icon to every in-APK icon (the 5-density adaptive foreground, the
      legacy `ic_launcher`/`ic_launcher_round` rasters, the notification/intro `icon_large`, and
      the keyboard-switcher `icon_old_1`), plus the adaptive background colour `#3CE2D4` ->
      `#BD3CE2`. The launcher icon was unchanged before because modern Android builds it from the
      adaptive foreground + background colour, not the raster that was edited.
- [x] **Bright-theme popups, shadow layering, wider split margin** (2026-06-29):
  - Popup cells now **darken on bright themes** (luminance > 0.5) instead of lifting toward
    white, which was invisible on a light keyboard. Both levels flip (press/preview and the
    selected option).
  - Popup **shadows are drawn behind every cell** (a first pass), so one option's shadow no
    longer falls on the next option.
  - Split **side padding 0.03 → 0.05** (does not change key width thanks to the max-width cap).
- [x] **Split max-width, caps lock, popup polish** (2026-06-29):
  - **Split halves capped:** each half of a split keyboard is now at most 5 key-heights wide
    (`5/rows` of the keyboard height), so on a wide screen the keys stop stretching and the
    central gap grows to keep each half near the thumb. Keys keep their relative sizes
    (irregular ones like Ctrl/Enter are not forced square). The gap is computed per-build
    (`CodeBoardIME.computeSplitGap`), floored at `MIN_SPLIT_GAP` on narrow screens.
  - **Caps lock is clear now:** the Shift key shows an underlined arrow
    (`ic_caps_lock_24dp`) while caps lock is on. Enable it by **double-tapping Shift**
    (Gboard-style) or long-pressing it; a single tap clears it. The long-press floating cell
    shows the arrow you are switching to.
  - **No more popup slide:** the popup window is now always sized to the full alternates grid,
    so the press preview and the long-press grid share one window. The preview just draws one
    cell and the grid fills the rest, so it never repositions.
  - **Float height** lowered to half a key height (was ~a full key height). **Shadow** deepened
    (radius 30, 10px down). **Shift alternates** show capitalised while Shift is held.
- [x] **Popup unification + split/feedback tweaks** (2026-06-29):
  - **Unified popups:** every key now uses the same floating cell as the letter preview
    (Ctrl, Backspace, Enter, F-keys, etc. no longer jump up in place). Each cell has a
    soft drop shadow and floats `POPUP_LIFT_PX` (100px, half the old lift) above the key.
    Brightness unchanged (preview dimmer than the selected alternate). The spacebar still
    just brightens (it is the cursor control). Pop-in animation disabled (`setAnimationStyle(0)`).
  - **Shift shows capital alternates:** while Shift is held, the long-press grid draws its
    characters uppercased, matching what gets typed (display-only).
  - **Split spacing:** left/right padding only in split mode (0.03, normal mode is now
    edge-to-edge with no padding); central gap widened 1.5 → 2.0.
  - **Number keys:** `0` gains `ⁿ` as its left-most option (`ⁿ ∅ ⁰`). QWERTY `n` popup
    reordered to `ŋ ɲ ń ! ñ` (`!` still the default).
- [x] **Gboard polish pass (one big commit)** (2026-06-29):
  - **Fixed number row** for every layout: `1 2 3 4 5 6 7 8 9 0`, no longer editable
    (the "Main keyboard [Top Row]" setting and its `` `-= `` keys are gone). Each digit
    long-presses to its superscript (the default) plus Gboard's fractions, e.g. `1` →
    `½ … ⅒`, `2` → `⅖ ⅔`. Splits `1 2 3 4 5 | 6 7 8 9 0`. (`addGboardNumberRow`)
    > ⚠️ **Later reverted (2026-06-30):** the top row is the editable "Main keyboard [Top Row]"
    > again (default `` `1234567890-= ``), built by `addCustomRow`; the digit-fraction popups now
    > attach to whatever digit lands in any custom row (`addDigitFractionPopup`). There is no
    > `addGboardNumberRow`. The README's editable-top-row description is the current, correct one.
  - `` ` `` (backtick) rehomed onto the **comma** key as its corner symbol + hold-default,
    keeping the IPA stress marks as slide alternates. The **period** key now shows `,` as
    its corner symbol.
  - **Symmetric bottom row**: Ctrl and Enter are equal width (1.25), comma/period stay
    letter-width (1.0), spacebar takes the rest. Works in normal and split mode.
  - **Shift key** is now an up-arrow icon (was "Shft" text) and matches the backspace
    width; the whole bottom letter row matches the home row's key sizes.
  - **Splitting** now also applies to custom rows and the SYM-page rows (generic
    midpoint split: half the keys each side, the left side gets the odd key, dropped
    above 12 keys). Best-effort: the F8-F12 spacebar row is left whole.
  - **AZERTY / Dvorak / QWERTZ** got the same Gboard treatment as QWERTY (corner
    symbols, long-press accent popups, split). Built on a future-proof seam: the shared
    accent DATA lives in `letterSymbol`/`letterAccents`, the per-layout ARRANGEMENT
    lives in `addLetterKey` (generic for now; QWERTY keeps a hand-tuned arrangement as
    the reference). See "needs testing" below.
  - **Defaults**: font size 25, portrait keyboard size 35, landscape size 40 (landscape
    is genuinely independent now; the landscape field was defaulting to the portrait
    integer). Corner symbols slightly smaller (0.52× font). Small left/right side
    padding (0.015), nothing top/bottom.
- [x] Stage 3 + preview refinements: (1) press preview keeps its original brightness
      (`previewBodyPaint`); only its shape/size changed, not the colour. (2) Spacebar
      cursor now moves the caret with `InputConnection.setSelection` (stays inside the
      field, stops at the ends) instead of arrow-key events that jumped focus out;
      slightly faster (`CURSOR_STEP_DP` 11) with a per-character haptic tick. (3) Bottom
      row rebalanced so comma/period are exactly the letter-key width and Enter is exactly
      the Esc/Tab/SYM width (1/7) in BOTH normal and split modes: the bottom row total
      tracks the letter-row total, and in split mode the central gap's width goes to the
      spacebar (so comma/period shrink with the letters and the spacebar is a bigger
      target). (4) Period popup reordered to the agreed layout (2026-06-29)
- [x] Long-press keyboard Stage 3: **split keyboard** + **spacebar cursor**. A new
      "Split keyboard (QWERTY)" setting (Off / Auto / On; Auto splits at >= 600dp) pushes
      the main QWERTY into two halves with a central gap and duplicates the inner G and V
      (`addGboardQwertyRows(builder, split)`). Dragging the spacebar horizontally moves
      the caret; space long-press no longer opens the IME picker (2026-06-28)
- [x] Long-press polish: pressing a key now instantly shows a bright single popup cell
      with just that character (same square shape as a grid cell); holding for 300ms
      (Gboard's default long-press delay) expands it into the alternates grid. Single-
      option keys show a one-cell popup too. Made `a`/`l` the same width as the other
      letters with half-key gaps on the home-row ends (new `addGap` spacer; dropped
      their 1.5x size) (2026-06-28)
- [x] Long-press keyboard Stage 2: holding a key now shows a real popup grid of
      alternates above it (new `PopupKeyboardView` + a non-touchable `PopupWindow`
      in `KeyboardButtonView`). Slide the finger onto a cell to pick it; resting on
      the default and lifting types the bracketed default. Selected cell is the
      brightest (`popupSelectedPaint`) (2026-06-28)
- [x] Made the corner symbols a bit larger (`cornerPaint` text size 0.62× the key
      font, was smaller) so they're readable (2026-06-28)
- [x] Turned popup/key previews on by default and removed the now-pointless toggle
      from settings (`default_keyboard_preferences.xml`, `preferences.xml`) (2026-06-28)
- [x] Long-press keyboard Stage 1: Gboard-style QWERTY with corner symbols and a
      hold-types-the-default framework; new bottom row (Ctrl, comma, space, period,
      enter). Full character spec recorded in the README (2026-06-26)
- [x] Feature B: brighter key-press preview. Pressed/previewed keys now draw with a
      lightened `previewBodyPaint` so they stand out (`UiTheme`, `KeyboardButtonView`)
      (2026-06-26)
- [x] Recolor the app chrome (action bar in light and dark mode, intro screens) to
      purple (#9C27B0), distinct from the original indigo. The keyboard themes are
      unaffected (2026-06-26)
- [x] Settings banner overlap fixed (confirmed on device) via `fitsSystemWindows` on the
      settings layout root (2026-06-26)
- [x] Remove the duplicate French keyboard entry: dropped the fr_FR IME subtype from
      `method.xml` (the layout is chosen in settings, not by subtype) (2026-06-25)
- [x] Point the in-app "Open on GitHub" link at this fork (wjeroen/codeboard) (2026-06-25)
- [x] Shift+Enter now inserts a real newline in "Enter = send" apps (confirmed working
      on device). Ctrl+Enter left stock. The old behaviour failed because Android does
      not reliably deliver a soft-keyboard Shift+Enter to web editors
      (`CodeBoardIME.onKey`) (2026-06-25)
- [x] Fix swapped SYM-row defaults: `getCustomSymbolsSym()` and `getCustomSymbolsSym2()`
      now fall back to their own default strings, so a fresh install shows the top two
      SYM rows with the intended characters (`KeyboardPreferences.java`) (2026-06-25)
- [x] Give the fork its own app ID `com.gazlaws.codeboard.fork` and name "CodeBoard
      Fork" so it installs next to the original instead of conflicting. Also pointed
      the Restart Tutorial intent at the new ID (2026-06-25)
- [x] Remove the in-app "Rate on Google Play" button (`preferences.xml`) (2026-06-25)
- [x] Fixed debug signing so every CI build uses the SAME key and new APKs install
      over old ones with no uninstall. Committed a `debug.keystore` (a debug key is
      not secret) and wired an optional repo-secrets override into `android.yml`
      and `app/build.gradle` (2026-06-25)
- [x] Rewrite the CI workflow to build on `ubuntu-latest` with `assembleDebug`,
      modelled on the working TrackyTime workflow (was `windows-latest` +
      `gradlew.bat assemble`); added a manual "Run workflow" trigger. Verified
      green: the first run built and uploaded the APK in ~1m45s (2026-06-25)
- [x] Fix attribution: upstream is `gazlaws-dev/codeboard`, not `gazlaws/codeboard`
      (the old link 404s); credit the original author by name with a link (2026-06-25)
- [x] Settings **export/import** ("Backup" section) via the Storage Access
      Framework; serialises all prefs to JSON (2026-06-25)
- [x] Third SYM row fix: a 3rd symbol row now augments the F-key/PgUp/PgDn block
      instead of being ignored (`CodeBoardIME.java`) (2026-06-25)

> ⚠️ The two app-code items (Backup export/import, the SYM-row fix) were
> code-reviewed but **never run on a device** yet. CI now compiles them, but they
> still need an on-device smoke test before being trusted.

---

## Future Ideas
- [ ] **Ghost mode: per-key touchable region.** Right now the whole keyboard frame captures
      touches while ghost mode is on, so buttons behind it (e.g. a dialog's OK) cannot be tapped.
      `onComputeInsets` also supports `TOUCHABLE_INSETS_REGION` + a `touchableRegion` of just the
      key rectangles, which would let taps between keys fall through to the app.
- [ ] **True mouse-wheel scrolling** for the scroll keys. An IME cannot inject wheel MotionEvents
      into other apps; arrow-key forwarding proved useless in Windows Terminal (arrows mean
      command history there). The real fix is a Bluetooth-HID mouse emulator (the phone pairs to
      the PC as a mouse), a project on its own. A cheap intermediate experiment: a scroll-token
      variant that sends Ctrl+Shift+Up/Down, which is Windows Terminal's native line-scrollback
      shortcut (but selects text in most other apps, so it must not be the default).
- [ ] **Emoji page extras**: skin-tone variants on long-press, search, smarter recents (frequency
      instead of most-recent-first).
- [ ] **Floating keyboard** (low priority, far future): a movable/floating keyboard window like
      DictateKeyboard. Android IMEs do not float easily (needs special window handling), so this is
      a project on its own, not a quick button.
- [ ] Credit the original author / upstream in the in-app About screen.
- [ ] Pick a permanent name and app ID for the fork (currently the placeholder
      "CodeBoard Fork" and `com.gazlaws.codeboard.fork`).
- [ ] Optional vertical spacebar drag for line navigation (Stage 3 added horizontal only).
- [ ] Code cleanup: `Definitions.addQwertyRows` (the old non-Gboard QWERTY) and the
      single-arg `addGboardQwertyRows(keyboard)` overload are now dead (nothing calls
      them). Left in place on purpose as a reference; delete once the new layouts are
      confirmed good on-device.

---

## Feature Plans

No detailed plans are pending. The long-press keyboard work (Stages 1-3: corner
symbols, alternates grid, press preview, split keyboard, spacebar cursor) and the
custom-row token foundation (with the settings/emoji/scroll/ghost keys) are done,
see Completed Recently and the README "Long-press reference" / architecture
section for how they work. The open features (**clipboard history (Feature E)**,
**AI reword**, **the Hangul automaton (Korean phase 2)**) still need a design
pass before they get a plan here.

Tunables worth revisiting after on-device testing (all in code, easy to change):
- Split central gap: computed per-build by `CodeBoardIME.computeSplitGap` so each half is
  capped at 5 key-heights wide; floored at `MIN_SPLIT_GAP` (2.5) on narrow screens. The
  "10" in that formula is the two halves of 5 keys. Signalled to the row methods as the
  `splitGap` float (<= 0 means "not split").
- Max width for a row to still split: the `12.5f` units passed to `splitCurrentRow` (rows whose
  summed key sizes exceed it stay full-width).
- Ctrl/Enter width on the bottom row: `ctrlEnterSize` in `addBottomRow` (1.5 normal, 1.4 split).
- Side padding: `sidePadding` in `CodeBoardIME.onCreateInputView` (split only: 0.05,
  normal mode 0 / edge-to-edge). With the max-width cap this trades gap for margin, not
  key width.
- Popup cell contrast flip: `BRIGHT_THEME_LUMINANCE` in `UiTheme` (0.5). Above it the
  popup cells darken instead of lighten so they show on bright themes.
- Corner symbol size: `cornerPaint` text size in `UiTheme` (0.52× the key font).
- Floating popup lift: `lift = cellH * 0.5f` in `KeyboardButtonView.showOrUpdatePopup`
  (half a key height above the key). Applies to the preview cell and the alternates grid.
- Popup drop shadow: `SHADOW_PAD` / `SHADOW_RADIUS` / `SHADOW_DY` / `SHADOW_COLOR` in
  `PopupKeyboardView` (44 / 30 / 10 / ~40% black). Drawn on a software layer, in a first
  pass behind all cells so a cell's shadow never lands on another cell.
- Caps-lock double-tap window: `SHIFT_DOUBLE_TAP_MS` in `CodeBoardIME` (300ms).
- Popup pop-in is animation-free (`setAnimationStyle(0)` in `KeyboardButtonView`), and the
  window is grid-sized from the preview on, so it never repositions on long-press.
- Spacebar cursor sensitivity: `CURSOR_STEP_DP` in `KeyboardButtonView` (11dp/char).
- Cursor haptic tick reuses the keypress vibration length (`vibrateLength`).
- Auto-split screen threshold: 600dp in `CodeBoardIME.onCreateInputView`.
- Per-layout long-press arrangement seam: `Definitions.addLetterKey` (shared accent
  data in `letterSymbol`/`letterAccents`).
- SYM F-key row in split mode: `addFKeyRow` uses the generic midpoint split (all units 1.0),
  so its columns no longer line up pixel-perfectly with the letter page's staggered rows (the
  old hand-tuned F5-F7 widths did). Revisit if it bothers on-device.

---

## Reference
- [README.md](./README.md): features, build and install, settings, and the
  architecture and codebase map.
- Upstream project: [gazlaws-dev/codeboard](https://github.com/gazlaws-dev/codeboard).
