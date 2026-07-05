package com.gazlaws.codeboard;

import android.content.ContextWrapper;
import android.content.SharedPreferences;
import android.content.res.Resources;
import android.util.DisplayMetrics;
import android.util.TypedValue;

import androidx.preference.PreferenceManager;

import android.text.TextUtils;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public class KeyboardPreferences {
    private SharedPreferences preferences;
    private Resources res;

    public KeyboardPreferences(ContextWrapper contextWrapper) {
        res = contextWrapper.getResources();
        this.preferences =
                PreferenceManager.getDefaultSharedPreferences(contextWrapper);
    }

    public boolean isFirstStart() {
        return read("FIRST_START", true);
    }

    public void setFirstStart(boolean value) {
        write("FIRST_START", value);
    }

    public boolean isSoundEnabled() {
        return read("sound",
                res.getBoolean(R.bool.sound));
    }

    public void setSoundEnabled(boolean bool) {
        write("sound", bool);
    }

    public boolean isVibrateEnabled() {
        try {
            return read("vibrate",
                    res.getBoolean(R.bool.vibrate));
        }
        catch (Exception e){
            return true;
        }

    }

    //Note: EditTextPreference saves these as strings. Could be null
    public int getVibrateLength() {
        try{
        return Integer.parseInt(safeRead("vibrate_ms",
                String.valueOf(res.getInteger(R.integer.vibrate_length))));
    }
        catch (Exception e){
            return 1;
        }
    }

    public void setVibrateLength(int length) {
        write("vibrate_ms", String.valueOf(length));
    }

    public int getBgColor() {
        return Integer.parseInt(safeRead("bg_colour_picker",
                String.valueOf(res.getInteger(R.integer.bg_color))));
    }

    public void setBgColor(String color) {
        write("bg_colour_picker",
                color);
    }

    public int getFgColor() {
        return Integer.parseInt(safeRead("fg_colour_picker",
                String.valueOf(res.getInteger(R.integer.fg_color))));
    }

    public void setFgColor(String color) {
        write("fg_colour_picker",
                color);
    }

    public int getPortraitSize() {
        try{
        return Integer.parseInt(safeRead("size_portrait",
                String.valueOf(res.getInteger(R.integer.size_portrait))));
        } catch (Exception e){
            return 40;
        }
    }

    public int getLandscapeSize() {
        try {
            return Integer.parseInt(safeRead("size_landscape",
                    String.valueOf(res.getInteger(R.integer.size_landscape))));
        } catch (Exception e){
            return 70;
        }
    }


    public float getFontSizeAsSp() {
        String fontSize = safeRead("font_size",
                String.valueOf(res.getInteger(R.integer.font_size)));
        DisplayMetrics dm = res.getDisplayMetrics();
        float sp = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP,
                Float.parseFloat(fontSize), dm);
        return sp;
    }

    public boolean isPreviewEnabled() {
        return read("preview",
                res.getBoolean(R.bool.preview));
    }

    public boolean isBorderEnabled() {
        return read("borders",
                res.getBoolean(R.bool.borders));
    }

    public String getCustomSymbolsMain() {
        return read("input_symbols_main", res.getString(R.string.input_symbols_main));
    }

    public void setCustomSymbolsMain(String symbols) {
        write("input_symbols_main", symbols);
    }

    public String getCustomSymbolsMain2() {
        return read("input_symbols_main_2", res.getString(R.string.input_symbols_main_2));
    }

    public void setCustomSymbolsMain2(String symbols) {
        write("input_symbols_main_2", symbols);
    }

    // --- The editable action / bottom / nav / F-key rows (all accept {token}s) ---

    /** The main page's top action row (default {esc}{tab}{emoji}{left}{down}{up}{right}{settings}{sym}). */
    public String getActionRowMain() {
        return read("input_action_main", res.getString(R.string.input_action_main));
    }

    /** The SYM page's top action row (same as main but {ghost} instead of {emoji} by default). */
    public String getActionRowSym() {
        return read("input_action_sym", res.getString(R.string.input_action_sym));
    }

    /** Main page bottom row, keys between Ctrl and the spacebar (default ","). */
    public String getMainBottomLeft() {
        return read("input_main_bottom_left", res.getString(R.string.input_main_bottom_left));
    }

    /** Main page bottom row, keys between the spacebar and Enter (default "."). */
    public String getMainBottomRight() {
        return read("input_main_bottom_right", res.getString(R.string.input_main_bottom_right));
    }

    /** SYM page bottom row, keys between Ctrl and the spacebar (default {f8}{f9}{f10}). */
    public String getSymBottomLeft() {
        return read("input_sym_bottom_left", res.getString(R.string.input_sym_bottom_left));
    }

    /** SYM page bottom row, keys between the spacebar and Enter (default {f11}{f12}). */
    public String getSymBottomRight() {
        return read("input_sym_bottom_right", res.getString(R.string.input_sym_bottom_right));
    }

    /** SYM page navigation row (default {home}{end}{del}{pgup}{pgdn}). */
    public String getSymNavRow() {
        return read("input_sym_nav", res.getString(R.string.input_sym_nav));
    }

    /** SYM page F-key row between the fixed Shift and Backspace (default {f1}..{f7}). */
    public String getSymFKeyRow() {
        return read("input_sym_fkeys", res.getString(R.string.input_sym_fkeys));
    }

    public String getCustomSymbolsSym() {
        // Fall back to this row's own default (was crossed with input_symbols_sym_2).
        return read("input_symbols_sym", res.getString(R.string.input_symbols_sym));
    }

    public void setCustomSymbolsSym(String symbols) {
        write("input_symbols_sym", symbols);
    }

    public String getCustomSymbolsSym2() {
        // Fall back to this row's own default (was crossed with input_symbols_sym).
        return read("input_symbols_sym_2", res.getString(R.string.input_symbols_sym_2));
    }

    public String getCustomSymbolsSym3() {
        return read("input_symbols_sym_3", res.getString(R.string.input_symbols_sym_3));
    }

    public String getCustomSymbolsSym4() {
        return read("input_symbols_sym_4", res.getString(R.string.input_symbols_sym_4));
    }
    public void setCustomSymbolsSym2(String symbols) {
        write("input_symbols_sym_2", symbols);
    }
    public void setCustomSymbolsSym3(String symbols) {
        write("input_symbols_sym_3", symbols);
    }
    public void setCustomSymbolsSym4(String symbols) {
        write("input_symbols_sym_4", symbols);
    }


    public boolean getNavBar() {
        return read("navbar", res.getBoolean(R.bool.navbar));
    }

    public boolean getNavBarDark() {
        return read("navbar_dark", res.getBoolean(R.bool.navbar_dark));
    }

    public int getLayoutIndex() {
        return Integer.parseInt(safeRead("layout", "0"));
    }

    /** Split-keyboard mode: "off", "auto" (default, wide screens), or "on". */
    public String getSplitMode() {
        return safeRead("split_keyboard", "auto");
    }

    /**
     * Left/right margin applied only in split mode, as a fraction of the keyboard width per side.
     * Stored as a whole-number percent (EditTextPreference), default 5 (= 0.05). Clamped to 0..25%
     * so a typo can't push every key off-screen.
     */
    public float getSplitSideMargin() {
        try {
            int pct = Integer.parseInt(safeRead("split_side_margin",
                    String.valueOf(res.getInteger(R.integer.split_side_margin))));
            if (pct < 0) pct = 0;
            if (pct > 25) pct = 25;
            return pct / 100f;
        } catch (Exception e) {
            return 0.05f;
        }
    }

    /**
     * How many "lines" one press of a {scrollup}/{scrolldown} key moves: each press sends this
     * many arrow-key events, like the lines-per-click setting of a mouse wheel. Clamped 1..50.
     */
    public int getScrollLines() {
        try {
            int n = Integer.parseInt(safeRead("scroll_lines",
                    String.valueOf(res.getInteger(R.integer.scroll_lines))));
            if (n < 1) n = 1;
            if (n > 50) n = 50;
            return n;
        } catch (Exception e) {
            return 3;
        }
    }

    /**
     * Keyboard opacity while ghost mode is on, as a fraction (stored as a whole-number percent,
     * default 25). Clamped to 5..100% so the keyboard can never become fully invisible.
     */
    public float getGhostOpacity() {
        try {
            int pct = Integer.parseInt(safeRead("ghost_opacity",
                    String.valueOf(res.getInteger(R.integer.ghost_opacity))));
            if (pct < 5) pct = 5;
            if (pct > 100) pct = 100;
            return pct / 100f;
        } catch (Exception e) {
            return 0.25f;
        }
    }

    // --- AI reword ({p1}..{p6} keys) ---

    /** Base URL of the OpenAI-compatible API. Default OpenAI. Groq is
     *  https://api.groq.com/openai/v1, OpenRouter https://openrouter.ai/api/v1. */
    public String getAiBaseUrl() {
        String s = read("ai_base_url", res.getString(R.string.ai_base_url));
        return (s == null || s.trim().isEmpty()) ? res.getString(R.string.ai_base_url) : s.trim();
    }

    /** The user's own API key for that provider. Empty = feature unconfigured. */
    public String getAiApiKey() {
        String s = read("ai_api_key", "");
        return s == null ? "" : s.trim();
    }

    /** Model name sent with each request (e.g. gpt-4o-mini, llama-3.3-70b-versatile). */
    public String getAiModel() {
        String s = read("ai_model", res.getString(R.string.ai_model));
        return (s == null || s.trim().isEmpty()) ? res.getString(R.string.ai_model) : s.trim();
    }

    /** The instruction behind the {pN} key (1-based). Empty = that key is unconfigured.
     *  Only prompt 1 ships a default (a grammar fixer), as a working example. */
    public String getAiPrompt(int n) {
        String fallback = n == 1 ? res.getString(R.string.ai_prompt1) : "";
        String s = read("ai_prompt" + n, fallback);
        return s == null ? "" : s.trim();
    }

    /** Editable system prompt (the "reply with only the resulting text" discipline). Empty = none. */
    public String getAiSystemPrompt() {
        String s = read("ai_system_prompt", res.getString(R.string.ai_system_prompt));
        return s == null ? "" : s.trim();
    }

    /** Reasoning-effort setting: "auto" (fast, per-model fallback), or the user's typed Custom
     *  value (none/minimal/low/medium/high/off). Only matters for reasoning-capable models. */
    public String getAiReasoning() {
        String mode = read("ai_reasoning", "auto");
        if (mode != null && mode.trim().equalsIgnoreCase("custom")) {
            String custom = read("ai_reasoning_custom", "");
            if (custom != null && !custom.trim().isEmpty()) {
                return custom.trim().toLowerCase(java.util.Locale.US);
            }
            return "auto"; // Custom selected but left blank, fall back to Auto.
        }
        return "auto";
    }

    // --- Clipboard history (the non-pinned slots of the Ctrl+SYM page) ---

    private static final int MAX_CLIP_HISTORY = 20;

    /** Recently copied texts, newest first. Stored as a JSON array so any characters are safe. */
    public List<String> getClipHistory() {
        ArrayList<String> list = new ArrayList<>();
        try {
            org.json.JSONArray arr = new org.json.JSONArray(safeRead("clip_history", "[]"));
            for (int i = 0; i < arr.length(); i++) {
                String s = arr.optString(i, "");
                if (!s.isEmpty()) {
                    list.add(s);
                }
            }
        } catch (JSONException ignored) {
        }
        return list;
    }

    /** Prepends a copied text to the history (dedup, capped at MAX_CLIP_HISTORY). */
    public void addClipHistory(String text) {
        if (text == null || text.isEmpty()) {
            return;
        }
        List<String> list = getClipHistory();
        if (!list.isEmpty() && list.get(0).equals(text)) {
            return; // unchanged clipboard, nothing to record
        }
        list.remove(text);
        list.add(0, text);
        while (list.size() > MAX_CLIP_HISTORY) {
            list.remove(list.size() - 1);
        }
        org.json.JSONArray arr = new org.json.JSONArray();
        for (String s : list) {
            arr.put(s);
        }
        write("clip_history", arr.toString());
    }

    /** Wipes the stored clipboard history (the Clear key on the clipboard page). */
    public void clearClipHistory() {
        write("clip_history", "[]");
    }

    private static final int MAX_RECENT_EMOJIS = 40;

    /** Recently used emojis for the emoji page, most recent first (comma-separated in prefs). */
    public List<String> getRecentEmojis() {
        String raw = read("recent_emojis", "");
        ArrayList<String> list = new ArrayList<>();
        if (raw != null && !raw.isEmpty()) {
            for (String s : raw.split(",")) {
                if (!s.isEmpty()) {
                    list.add(s);
                }
            }
        }
        return list;
    }

    /** Moves (or inserts) an emoji to the front of the recent list, capped at MAX_RECENT_EMOJIS. */
    public void addRecentEmoji(String emoji) {
        if (emoji == null || emoji.isEmpty() || emoji.contains(",")) {
            return;
        }
        List<String> list = getRecentEmojis();
        list.remove(emoji);
        list.add(0, emoji);
        while (list.size() > MAX_RECENT_EMOJIS) {
            list.remove(list.size() - 1);
        }
        write("recent_emojis", TextUtils.join(",", list));
    }

    public int getThemeIndex() {
        return Integer.parseInt(safeRead("theme", "0"));
    }

    public boolean getCustomTheme() {
        return read("custom_theme", res.getBoolean(R.bool.custom_theme));
    }

    public String getPin1() {
        return read("pin1", res.getString(R.string.pin1));
    }

    public String getPin2() {
        return read("pin2", res.getString(R.string.pin2));
    }

    public String getPin3() {
        return read("pin3", res.getString(R.string.pin3));
    }

    public String getPin4() {
        return read("pin4", res.getString(R.string.pin4));
    }

    public String getPin5() {
        return read("pin5", res.getString(R.string.pin5));
    }

    public String getPin6() {
        return read("pin6", res.getString(R.string.pin6));
    }

    public String getPin7() {
        return read("pin7", res.getString(R.string.pin7));
    }

    public boolean getNotification() {
        return read("notification", res.getBoolean(R.bool.notification));
    }

    public void resetAllToDefault() {
        SharedPreferences.Editor editor = preferences.edit();
        editor.clear();
        editor.apply();
        setFirstStart(false);
    }

    /**
     * Serialises every stored preference into a JSON string. Each entry records its
     * value type so that import can restore the exact SharedPreferences type (writing a
     * String back as a boolean, or vice versa, would crash the callers that read them).
     */
    public String exportToJson() throws JSONException {
        JSONObject root = new JSONObject();
        root.put("version", 1);
        JSONObject prefs = new JSONObject();
        for (Map.Entry<String, ?> entry : preferences.getAll().entrySet()) {
            Object value = entry.getValue();
            if (value == null) {
                continue;
            }
            JSONObject node = new JSONObject();
            if (value instanceof Boolean) {
                node.put("type", "boolean");
                node.put("value", (Boolean) value);
            } else if (value instanceof String) {
                node.put("type", "string");
                node.put("value", (String) value);
            } else if (value instanceof Integer) {
                node.put("type", "int");
                node.put("value", (Integer) value);
            } else if (value instanceof Long) {
                node.put("type", "long");
                node.put("value", (Long) value);
            } else if (value instanceof Float) {
                node.put("type", "float");
                node.put("value", (Float) value);
            } else {
                // Unsupported type (e.g. Set<String>) - skip rather than corrupt the file.
                continue;
            }
            prefs.put(entry.getKey(), node);
        }
        root.put("preferences", prefs);
        return root.toString(2);
    }

    /**
     * Replaces all stored preferences with the contents of a JSON string previously
     * produced by {@link #exportToJson()}. Values are restored using the type recorded
     * for each key.
     */
    public void importFromJson(String json) throws JSONException {
        JSONObject root = new JSONObject(json);
        JSONObject prefs = root.getJSONObject("preferences");
        SharedPreferences.Editor editor = preferences.edit();
        editor.clear();
        Iterator<String> keys = prefs.keys();
        while (keys.hasNext()) {
            String key = keys.next();
            JSONObject node = prefs.getJSONObject(key);
            String type = node.getString("type");
            switch (type) {
                case "boolean":
                    editor.putBoolean(key, node.getBoolean("value"));
                    break;
                case "string":
                    editor.putString(key, node.getString("value"));
                    break;
                case "int":
                    editor.putInt(key, node.getInt("value"));
                    break;
                case "long":
                    editor.putLong(key, node.getLong("value"));
                    break;
                case "float":
                    editor.putFloat(key, (float) node.getDouble("value"));
                    break;
                default:
                    break;
            }
        }
        editor.apply();
        setFirstStart(false);
    }

    private boolean read(String key, boolean defaultValue) {
        return preferences.getBoolean(key, defaultValue);
    }

    private void write(String key, boolean value) {
        SharedPreferences.Editor editor = preferences.edit();
        editor.putBoolean(key, value);
        editor.apply();
    }

    private int read(String key, int defaultValue) {
        return preferences.getInt(key, defaultValue);
    }

    private String read(String key, String defaultValue) {
        return preferences.getString(key, defaultValue);
    }

    private String safeRead(String key, String defaultValue) {
        String s = read(key, defaultValue);
        if (s == null) {
            return "0";
        }
        return s;
    }

    private void write(String key, String value) {
        SharedPreferences.Editor editor = preferences.edit();
        editor.putString(key, value);
        editor.apply();
    }

}
