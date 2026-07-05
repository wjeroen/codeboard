package com.gazlaws.codeboard.layout.builder;


import android.graphics.drawable.Drawable;

/**
 * contains information on how to build up the real key
 */
public class KeyInfo {
    /**
     * key press code sent when pressing the key
     */
    public int code;

    /**
     * label is shown on the keyboard
     */
    public String label;

    /**
     * size relative to other keys in the same row
     */
    public float size;

    /**
     * Key can be held to repeat
     */
    public boolean isRepeatable;

    /**
     * This key is a modifier (Shift/Ctrl)
     */
    public boolean isModifier;

    /**
     * When key is pressed output this text
     */
    public String outputText;

    /**
     * When shift modifier is pressed, show this label instead
     */
    public String onShiftLabel;

    /**
     * When control modifier is pressed, show this label instead
     */
    public String onCtrlLabel;

    /**
     * When control modifier is pressed, show this icon instead of the label (e.g. the SYM key
     * shows the clipboard icon while Ctrl is held, matching the {clip} key). Takes precedence
     * over onCtrlLabel when set.
     */
    public Drawable onCtrlIcon;

    /**
     * Drawable is shown on the keyboard
     */
    public Drawable icon;

    /**
     * Small secondary symbol drawn in the top-right corner (Gboard-style)
     */
    public String cornerLabel;

    /**
     * Long-press popup alternates, in on-screen order (top-left to bottom-right).
     * Null or empty means the key has no long-press popup.
     */
    public String[] popupChars;

    /**
     * Index in popupChars selected when the finger lifts without sliding
     */
    public int popupDefaultIndex;

    /**
     * Number of columns the popup is laid out in
     */
    public int popupColumns;

    /**
     * Clipboard snippet slot: draw the label LEFT-aligned at a reduced font size, clipped to
     * the key, so the start of a long snippet stays readable (a centered full-size label hid
     * it off both edges).
     */
    public boolean isSnippet;

    /**
     * Suggested-word key ({suggest}): its label is a spellcheck correction set at runtime, so it
     * is drawn centered and SHRUNK to fit the key width (corrections vary in length).
     */
    public boolean isSuggestion;

    /**
     * Spacer/gap: reserves horizontal space in its row but renders no key (no view, no
     * touch target). Used to inset a row, e.g. half-key gaps on the ends of the home row.
     */
    public boolean isSpacer;

    /**
     * Central split marker for a split keyboard. When set, this spacer is NOT distributed like a
     * normal key: the row builder reserves a fixed gap of {@code size} (interpreted as a fraction
     * of the row width, so the gap is identical on every row no matter how many keys the row holds)
     * and lays out the keys before/after it into the two halves independently. This is what keeps
     * the centre gap consistent across rows and lets the two sides use different key widths.
     */
    public boolean isSplitGap;
}
