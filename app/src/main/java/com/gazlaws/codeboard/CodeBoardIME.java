package com.gazlaws.codeboard;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.ClipData;
import android.content.ClipDescription;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.Color;
import android.inputmethodservice.InputMethodService;
import android.inputmethodservice.KeyboardView;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.ResultReceiver;
import android.os.SystemClock;
import android.os.Vibrator;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.ExtractedText;
import android.view.inputmethod.ExtractedTextRequest;
import android.view.inputmethod.InputConnection;
import android.media.MediaPlayer; // for keypress sound

import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.app.RemoteInput;
import androidx.core.graphics.ColorUtils;

import com.gazlaws.codeboard.layout.Box;
import com.gazlaws.codeboard.layout.Definitions;
import com.gazlaws.codeboard.layout.Key;
import com.gazlaws.codeboard.layout.builder.KeyboardLayoutBuilder;
import com.gazlaws.codeboard.layout.builder.KeyboardLayoutException;
import com.gazlaws.codeboard.layout.ui.EmojiPageView;
import com.gazlaws.codeboard.layout.ui.KeyboardLayoutView;
import com.gazlaws.codeboard.layout.ui.KeyboardUiFactory;
import com.gazlaws.codeboard.theme.ThemeDefinitions;
import com.gazlaws.codeboard.theme.ThemeInfo;
import com.gazlaws.codeboard.theme.UiTheme;

import java.util.Collection;
import java.util.Objects;
import java.util.Timer;
import java.util.TimerTask;

import static android.view.inputmethod.InputMethodManager.HIDE_IMPLICIT_ONLY;
import static android.view.inputmethod.InputMethodManager.HIDE_NOT_ALWAYS;

/*Created by Ruby(aka gazlaws) on 13/02/2016.
 */


public class CodeBoardIME extends InputMethodService
        implements KeyboardView.OnKeyboardActionListener {
    private static final String NOTIFICATION_CHANNEL_ID = "Codeboard";
    EditorInfo sEditorInfo;
    private boolean vibratorOn;
    private int vibrateLength;
    private boolean soundOn;
    private boolean shiftLock = false;
    private boolean ctrlLock = false;
    private boolean shift = false;
    private boolean ctrl = false;
    private int mKeyboardState = R.integer.keyboard_normal;
    private Timer timerLongPress = null;
    private KeyboardUiFactory mKeyboardUiFactory = null;
    private KeyboardLayoutView mCurrentKeyboardLayoutView = null;
    private boolean longPressedSpaceButton = false;
    private int mSpaceCursorTarget = -1; // local caret target during a spacebar drag; -1 = not dragging
    private int mSpaceCursorMax = 0;     // cached text length (max caret position) for the current drag
    // Minimum split centre-gap, as a fraction of the keyboard width, on screens too narrow to hit
    // the max-half-width cap. 0.2 matches the old key-width minimum (2.5 of a ~12.5-unit letter row).
    private static final float MIN_SPLIT_GAP_FRACTION = 0.2f;
    // Two taps of a modifier key (Shift or Ctrl) within this window (ms) toggle its lock, like
    // Gboard's caps lock. Shift and Ctrl share the exact same tap/lock logic (see onKey).
    private static final long MODIFIER_DOUBLE_TAP_MS = 300;
    private long mLastShiftTapMs = 0;
    private long mLastCtrlTapMs = 0;
    // Ghost mode ({ghost} key): the keyboard turns highly transparent and stops pushing the app's
    // content up (see onComputeInsets). Session state, reset when the IME service restarts.
    private boolean ghostMode = false;
    private float ghostOpacity = 0.25f; // from the "Ghost mode opacity (%)" setting
    // How many arrow-key events one press of a {scrollup}/{scrolldown} key sends (the
    // "Scroll lines per click" setting), like the lines-per-click of a mouse wheel.
    private int scrollLines = 3;
    // Clipboard history: every copy is recorded (newest first) and shown in the clipboard page's
    // non-pinned slots. The listener lives as long as the IME service does.
    private ClipboardManager.OnPrimaryClipChangedListener mClipChangedListener;

    @Override
    public void onCreate() {
        super.onCreate();
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) {
            mClipChangedListener = new ClipboardManager.OnPrimaryClipChangedListener() {
                @Override
                public void onPrimaryClipChanged() {
                    recordPrimaryClip();
                }
            };
            cm.addPrimaryClipChangedListener(mClipChangedListener);
        }
    }

    @Override
    public void onDestroy() {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null && mClipChangedListener != null) {
            cm.removePrimaryClipChangedListener(mClipChangedListener);
        }
        super.onDestroy();
    }

    /**
     * Reads the system clipboard and records its text into the stored history (dedup, capped).
     * Skips clips flagged sensitive (password managers set that flag). Safe to call any time; the
     * clipboard page also calls it when it opens, so history self-heals if a change was missed.
     */
    private void recordPrimaryClip() {
        try {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm == null || !cm.hasPrimaryClip()) {
                return;
            }
            ClipDescription desc = cm.getPrimaryClipDescription();
            if (Build.VERSION.SDK_INT >= 24 && desc != null && desc.getExtras() != null
                    && desc.getExtras().getBoolean("android.content.extra.IS_SENSITIVE", false)) {
                return;
            }
            ClipData clip = cm.getPrimaryClip();
            if (clip == null || clip.getItemCount() == 0) {
                return;
            }
            CharSequence text = clip.getItemAt(0).coerceToText(this);
            if (text == null || text.length() == 0) {
                return;
            }
            new KeyboardPreferences(this).addClipHistory(text.toString());
        } catch (Exception e) {
            Log.e(getClass().getSimpleName(), "recordPrimaryClip: " + e.getMessage());
        }
    }

    @Override
    public void onKey(int primaryCode, int[] KeyCodes) {
        //NOTE: Long press goes second, this is onDown
        InputConnection ic = getCurrentInputConnection();
        char code = (char) primaryCode;
        Log.d(getClass().getSimpleName(), "onKey: " + primaryCode);

        switch (primaryCode) {
            //First handle cases that  don't use shift/ctrl meta modifiers
            case 53737:
                ic.performContextMenuAction(android.R.id.selectAll);
                break;
            case 53738:
                ic.performContextMenuAction(android.R.id.cut);
                break;
            case 53739:
                ic.performContextMenuAction(android.R.id.copy);
                break;
            case 53740:
                ic.performContextMenuAction(android.R.id.paste);
                break;
            case 53741:
                ic.performContextMenuAction(android.R.id.undo);
                break;
            case 53742:
                ic.performContextMenuAction(android.R.id.redo);
                break;
            case Definitions.CODE_SETTINGS: {
                // Open the app's settings screen (started from a service, so it needs NEW_TASK).
                Intent settingsIntent = new Intent(this, MainActivity.class);
                settingsIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(settingsIntent);
                break;
            }
            case Definitions.CODE_EMOJI_PAGE:
                mKeyboardState = R.integer.keyboard_emoji;
                setInputView(onCreateInputView());
                break;
            case Definitions.CODE_CLIPBOARD_PAGE:
                mKeyboardState = R.integer.keyboard_clipboard;
                setInputView(onCreateInputView());
                break;
            case Definitions.CODE_CLIPBOARD_CLEAR:
                new KeyboardPreferences(this).clearClipHistory();
                if (mKeyboardState == R.integer.keyboard_clipboard) {
                    setInputView(onCreateInputView()); // refresh the page so the slots empty out
                }
                break;
            case Definitions.CODE_GHOST_MODE:
                // Toggle the transparent, non-pushing keyboard (see onComputeInsets). Rebuild the
                // view so the new opacity applies and the app relayouts around the new insets.
                ghostMode = !ghostMode;
                setInputView(onCreateInputView());
                controlKeyUpdateView();
                shiftKeyUpdateView();
                break;
            case Definitions.CODE_SCROLL_UP:
                sendScrollKeyEvents(ic, KeyEvent.KEYCODE_DPAD_UP);
                break;
            case Definitions.CODE_SCROLL_DOWN:
                sendScrollKeyEvents(ic, KeyEvent.KEYCODE_DPAD_DOWN);
                break;
            case -1:
                //SYM
                if (mKeyboardState == R.integer.keyboard_normal && !ctrl) {
                    mKeyboardState = R.integer.keyboard_sym;
                } else if (ctrl) {
                    mKeyboardState = R.integer.keyboard_clipboard;
                } else {
                    mKeyboardState = R.integer.keyboard_normal;
                }
                // regenerate view
                //Simple remove shift
                if (shift) {
                    shift = false;
                    shiftLock = false;
                    ic.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_SHIFT_LEFT));
                }
                if (ctrl) {
                    ctrl = false;
                    ctrlLock = false;
                    ic.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_CTRL_LEFT));
                }
                setInputView(onCreateInputView());
                controlKeyUpdateView();
                shiftKeyUpdateView();
                break;

            case 17: { //KEYCODE_CTRL_LEFT
                // Ctrl uses the SAME three-state logic as Shift (below): tap = one-shot, two quick
                // taps = lock, a tap while locked clears it, long-press also locks (onKeyLongPress).
                long nowCtrl = SystemClock.uptimeMillis();
                boolean ctrlDoubleTap = (nowCtrl - mLastCtrlTapMs) < MODIFIER_DOUBLE_TAP_MS;
                mLastCtrlTapMs = nowCtrl;
                if (ctrlLock) {
                    // Ctrl lock on: a tap turns it (and ctrl) off.
                    ctrlLock = false;
                    ctrl = false;
                    ic.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_CTRL_LEFT));
                } else if (ctrlDoubleTap) {
                    // Two quick taps engage ctrl lock.
                    ctrlLock = true;
                    if (!ctrl) {
                        ctrl = true;
                        ic.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_CTRL_LEFT));
                    }
                } else if (ctrl) {
                    // Single tap while ctrl is on: drop ctrl.
                    ctrl = false;
                    ic.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_CTRL_LEFT));
                } else {
                    // Single tap: one-shot ctrl.
                    ctrl = true;
                    ic.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_CTRL_LEFT));
                }
                controlKeyUpdateView();
                break;
            }

            case 16: { //KEYCODE_SHIFT_LEFT
                // Tap = one-shot shift; two quick taps = caps lock (like Gboard); a tap while
                // caps-locked clears it. Long-press also toggles caps lock (see onKeyLongPress).
                long nowShift = SystemClock.uptimeMillis();
                boolean shiftDoubleTap = (nowShift - mLastShiftTapMs) < MODIFIER_DOUBLE_TAP_MS;
                mLastShiftTapMs = nowShift;
                if (shiftLock) {
                    // Caps lock on: a tap turns it (and shift) off.
                    shiftLock = false;
                    shift = false;
                    ic.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_SHIFT_LEFT));
                } else if (shiftDoubleTap) {
                    // Two quick taps engage caps lock.
                    shiftLock = true;
                    if (!shift) {
                        shift = true;
                        ic.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_SHIFT_LEFT));
                    }
                } else if (shift) {
                    // Single tap while shifted: drop shift.
                    shift = false;
                    ic.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_SHIFT_LEFT));
                } else {
                    // Single tap: one-shot shift.
                    shift = true;
                    ic.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_SHIFT_LEFT));
                }
                shiftKeyUpdateView();
                break;
            }

            default: {
                int meta = 0;
                if (shift) {
                    meta = KeyEvent.META_SHIFT_ON;
                    code = Character.toUpperCase(code);
                    if (!shiftLock) {
                        shift = false;
                        ic.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_SHIFT_LEFT));
                        shiftKeyUpdateView();
                    }
                }
                if (ctrl) {
                    meta = meta | KeyEvent.META_CTRL_ON;
                    if (!ctrlLock) {
                        ctrl = false;
                        ic.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_CTRL_LEFT));
                        controlKeyUpdateView();
                    }
                }
                //Now shift/ctrl metadata is set
                //Convert primaryCode to KeyEvent:
                //primaryCode is the char value, it doesn't correspond to the KeyEvent that we want to press
                int ke = 0;
                switch (primaryCode) {
                    case 9:
                        ke = KeyEvent.KEYCODE_TAB;
                        //ic.commitText("\u0009", 1);
                        break;
                    case -2:
                        ke = KeyEvent.KEYCODE_ESCAPE;
                        break;
                    case 32:
                        ke = KeyEvent.KEYCODE_SPACE;
                        break;
                    case -5:
                        ke = KeyEvent.KEYCODE_DEL;
                        break;
                    case -4:
                        ke = KeyEvent.KEYCODE_ENTER;
                        break;
                    case -6:
                        ke = KeyEvent.KEYCODE_F1;
                        break;
                    case -7:
                        ke = KeyEvent.KEYCODE_F2;
                        break;
                    case -8:
                        ke = KeyEvent.KEYCODE_F3;
                        break;
                    case -9:
                        ke = KeyEvent.KEYCODE_F4;
                        break;
                    case -10:
                        ke = KeyEvent.KEYCODE_F5;
                        break;
                    case -11:
                        ke = KeyEvent.KEYCODE_F6;
                        break;
                    case -12:
                        ke = KeyEvent.KEYCODE_F7;
                        break;
                    case -13:
                        ke = KeyEvent.KEYCODE_F8;
                        break;
                    case -14:
                        ke = KeyEvent.KEYCODE_F9;
                        break;
                    case -15:
                        ke = KeyEvent.KEYCODE_F10;
                        break;
                    case -16:
                        ke = KeyEvent.KEYCODE_F11;
                        break;
                    case -17:
                        ke = KeyEvent.KEYCODE_F12;
                        break;
                    case -18:
                        ke = KeyEvent.KEYCODE_MOVE_HOME;
                        break;
                    case -19:
                        ke = KeyEvent.KEYCODE_MOVE_END;
                        break;
                    case -20:
                        ke = KeyEvent.KEYCODE_INSERT;
                        break;
                    case -21:
                        ke = KeyEvent.KEYCODE_FORWARD_DEL;
                        break;
                    case -22:
                        ke = KeyEvent.KEYCODE_PAGE_UP;
                        break;
                    case -23:
                        ke = KeyEvent.KEYCODE_PAGE_DOWN;
                        break;

                    //These are like a directional joystick - can jump outside the inputConnection
                    case 5000:
                        ke = KeyEvent.KEYCODE_DPAD_LEFT;
                        break;
                    case 5001:
                        ke = KeyEvent.KEYCODE_DPAD_DOWN;
                        break;
                    case 5002:
                        ke = KeyEvent.KEYCODE_DPAD_UP;
                        break;
                    case 5003:
                        ke = KeyEvent.KEYCODE_DPAD_RIGHT;
                        break;
                    default:
                        //(t key) code 116-> ke 48
                        if (Character.isLetter(code)) {
                            ke = KeyEvent.keyCodeFromString("KEYCODE_" + Character.toUpperCase(code));
                        }
//                        if (primaryCode >= 48 && primaryCode <= 57) {
//                            ke = KeyEvent.keyCodeFromString("KEYCODE_" + code);
//                        }
                }
                if (primaryCode == -4 && (meta & KeyEvent.META_SHIFT_ON) != 0) {
                    // Shift+Enter forces a literal newline. Shift+Enter is the common
                    // "new line without sending" shortcut, but on Android a soft keyboard
                    // cannot reliably deliver a real Shift+Enter to the app (Android does
                    // not guarantee key events, or modifier state, reach apps, especially
                    // web views). Typing a real "\n" through the text path gives a
                    // dependable line break. Plain Enter is left untouched, so it still
                    // sends where apps expect. Ctrl+Enter is intentionally NOT wired here,
                    // it is not a standard newline shortcut (some apps use it to send).
                    ic.commitText("\n", 1);
                } else if (ke != 0) {

                    Log.d(getClass().getSimpleName(), "onKey: keyEvent " + ke);

                    /*
                     *   The if statement was added in order to prevent the space button
                     *   from having an action down event attached to it.
                     *   Reason being that we first want to check
                     *   whether the space button has been long pressed or not
                     *   and afterwards produce the right output to the screen.
                     *   TODO: Investigate whether KeyEvent.ACTION_UP is still required.
                     */
                    if (primaryCode != 32) {
                        ic.sendKeyEvent(new KeyEvent(0, 0, KeyEvent.ACTION_DOWN, ke, 0, meta));
                    }

                    ic.sendKeyEvent(new KeyEvent(0, 0, KeyEvent.ACTION_UP, ke, 0, meta));
                } else {
                    //All non-letter characters are handled here
                    // This doesn't use modifiers.
                    // For most users, this usage makes sense.
                    //eg. (0 key) code 48 -> ke 7
                    // If we handled '0' with a keyEvent, shift+0 would result in ')'
                    Log.i(getClass().getSimpleName(), "onKey: committext " + String.valueOf(code));
                    ic.commitText(String.valueOf(code), 1);
                }
            }
        }
    }

    /** Key-press sound and vibration, following the user's settings. Public so views that are not
     *  KeyboardButtonViews (the emoji page) can give the same feedback. */
    public void keyFeedback() {
        if (soundOn) {
            MediaPlayer keypressSoundPlayer = MediaPlayer.create(this, R.raw.keypress_sound);
            keypressSoundPlayer.start();
            keypressSoundPlayer.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
                public void onCompletion(MediaPlayer mp) {
                    mp.release();
                }
            });
        }
        if (vibratorOn) {
            Vibrator vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
            if (vibrator != null)
                vibrator.vibrate(vibrateLength);
        }
    }

    public void onPress(final int primaryCode) {
        keyFeedback();

        clearLongPressTimer();
        timerLongPress = new Timer();
        timerLongPress.schedule(new TimerTask() {
            @Override
            public void run() {
                try {
                    Handler uiHandler = new Handler(Looper.getMainLooper());
                    Runnable runnable = new Runnable() {
                        @Override
                        public void run() {
                            try {
                                CodeBoardIME.this.onKeyLongPress(primaryCode);
                            } catch (Exception e) {
                                Log.e(getClass().getSimpleName(), "uiHandler.run: " + e.getMessage(), e);
                            }
                        }
                    };
                    uiHandler.post(runnable);
                } catch (Exception e) {
                    Log.e(getClass().getSimpleName(), "Timer.run: " + e.getMessage(), e);
                }
            }
        }, ViewConfiguration.getLongPressTimeout());
    }

    @Override
    public void onExtractingInputChanged(EditorInfo ei){
        Log.d(getClass().getSimpleName(), "onExtractingInputChanged: ");
    }
    @Override
    public void requestHideSelf(int flags){
        int new_flag = HIDE_IMPLICIT_ONLY;
        new_flag = flags;
        Log.d(getClass().getSimpleName(), "requestHideSelf: "+new_flag + ","+ flags);
        // do nothing
        super.requestHideSelf(new_flag);
    }

    @Override
    public void onWindowHidden() {
        super.onWindowHidden();
        clearLongPressTimer();
    }

    @Override
    public void onViewClicked(boolean focusChanged) {
        super.onViewClicked(focusChanged);
        clearLongPressTimer();
    }

    public void onRelease(int primaryCode) {

        /*
         *   After the space button is released,
         *   we check whether it was long pressed or not.
         *   If it was, we don't do anything,
         *   but If it wasn't, we print a "space" to the screen.
         */
        if ((primaryCode == 32) && (!longPressedSpaceButton)) {

            InputConnection ic = getCurrentInputConnection();
            ic.commitText(String.valueOf((char) primaryCode), 1);
        }

        longPressedSpaceButton = false;

        clearLongPressTimer();
    }

    public void onKeyLongPress(int keyCode) {
        // Process long-click here
        // This is following an onKey()
        InputConnection ic = getCurrentInputConnection();
        if (keyCode == 16) {
            shiftLock = !shiftLock;
            if (shiftLock) {
                shift = true;
                ic.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_SHIFT_LEFT));
            } else {
                shift = false;
                ic.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_SHIFT_LEFT));
            }
            shiftKeyUpdateView();
        }

        if (keyCode == 17) {
            ctrlLock = !ctrlLock;
            if (ctrlLock) {
                ctrl = true;
                ic.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_CTRL_LEFT));
            } else {
                ctrl = false;
                ic.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_CTRL_LEFT));
            }
            controlKeyUpdateView();
        }

        // Space long-press no longer opens the IME picker: the spacebar is now a cursor
        // control. Dragging it horizontally moves the caret (see onSpaceCursorMove); a plain
        // hold-then-release still types a space.

        if (vibratorOn) {
            Vibrator vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
            if (vibrator != null)
                vibrator.vibrate(vibrateLength);
        }
    }

    /**
     * Called when a finger lands on the spacebar, before any drag. Forces the next cursor move to
     * re-read the editor's real caret position (rather than reuse a stale target from a prior drag).
     */
    public void onSpaceCursorStart() {
        mSpaceCursorTarget = -1;
    }

    /**
     * Called by the space key view while the finger is dragged horizontally across the spacebar.
     * Each call nudges the caret one character left or right. Unlike arrow keys, this uses
     * InputConnection.setSelection so the caret stays inside the text field and simply stops at the
     * ends (arrow keys would jump focus out of the field at the boundaries, which Gboard never
     * does). A short haptic tick fires per character, like Gboard. Marks the space as "used as a
     * cursor" so onRelease will not also type a space.
     */
    public void onSpaceCursorMove(boolean right) {
        longPressedSpaceButton = true;
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) {
            return;
        }
        if (mSpaceCursorTarget < 0) {
            // First move of this drag: read the real caret position and text length.
            ExtractedText et = ic.getExtractedText(new ExtractedTextRequest(), 0);
            if (et != null && et.text != null) {
                mSpaceCursorMax = et.startOffset + et.text.length();
                mSpaceCursorTarget = et.startOffset + et.selectionStart;
                if (mSpaceCursorTarget < 0) mSpaceCursorTarget = 0;
                if (mSpaceCursorTarget > mSpaceCursorMax) mSpaceCursorTarget = mSpaceCursorMax;
            } else {
                // Editors that don't support getExtractedText (some web views): fall back to a
                // boundary-guarded arrow key so the caret still won't leave the field.
                boolean moved;
                if (right) {
                    CharSequence after = ic.getTextAfterCursor(1, 0);
                    moved = after != null && after.length() > 0;
                    if (moved) onKey(5003, null);
                } else {
                    CharSequence before = ic.getTextBeforeCursor(1, 0);
                    moved = before != null && before.length() > 0;
                    if (moved) onKey(5000, null);
                }
                if (moved) cursorTickVibrate();
                return;
            }
        }
        int newPos = right
                ? Math.min(mSpaceCursorTarget + 1, mSpaceCursorMax)
                : Math.max(mSpaceCursorTarget - 1, 0);
        if (newPos != mSpaceCursorTarget) {
            mSpaceCursorTarget = newPos;
            ic.setSelection(newPos, newPos);
            cursorTickVibrate();
        }
    }

    private void cursorTickVibrate() {
        if (vibratorOn) {
            Vibrator vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
            if (vibrator != null) {
                vibrator.vibrate(vibrateLength);
            }
        }
    }

    public void onText(CharSequence text) {
        InputConnection ic = getCurrentInputConnection();
        ic.commitText(text, 1);
        clearLongPressTimer();
    }

    /**
     * Commit a character chosen from a long-press popup. Applies the active shift
     * (uppercase) and consumes a non-locked shift, like a normal letter key.
     */
    public void onPopupCharacter(CharSequence text) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) {
            return;
        }
        CharSequence out = text;
        if (shift) {
            out = text.toString().toUpperCase();
            if (!shiftLock) {
                shift = false;
                ic.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_SHIFT_LEFT));
                shiftKeyUpdateView();
            }
        }
        ic.commitText(out, 1);
        clearLongPressTimer();
    }

    @Override
    public void swipeLeft() {

    }

    @Override
    public void swipeRight() {

    }

    @Override
    public void swipeDown() {

    }

    @Override
    public void swipeUp() {

    }

    @Override
    public View onCreateInputView() {

        if (mKeyboardUiFactory == null) {
            mKeyboardUiFactory = new KeyboardUiFactory(this);
        }
        KeyboardPreferences sharedPreferences = new KeyboardPreferences(this);
        setNotification(sharedPreferences.getNotification());
        if (sharedPreferences.getCustomTheme()) {
            mKeyboardUiFactory.theme = getDefaultThemeInfo();
            mKeyboardUiFactory.theme.foregroundColor = sharedPreferences.getFgColor();
            mKeyboardUiFactory.theme.backgroundColor = sharedPreferences.getBgColor();
        } else {
            mKeyboardUiFactory.theme = setThemeByIndex(sharedPreferences, sharedPreferences.getThemeIndex());
        }
        // Keyboard Features
        vibrateLength = sharedPreferences.getVibrateLength();
        vibratorOn = sharedPreferences.isVibrateEnabled();
        soundOn = sharedPreferences.isSoundEnabled();
        scrollLines = sharedPreferences.getScrollLines();
        ghostOpacity = sharedPreferences.getGhostOpacity();
        mKeyboardUiFactory.theme.enablePreview = sharedPreferences.isPreviewEnabled();
        mKeyboardUiFactory.theme.enableBorder = sharedPreferences.isBorderEnabled();
        mKeyboardUiFactory.theme.fontSize = sharedPreferences.getFontSizeAsSp();
        int mSize = sharedPreferences.getPortraitSize();
        int sizeLandscape = sharedPreferences.getLandscapeSize();
        mKeyboardUiFactory.theme.size = mSize / 100.0f;
        mKeyboardUiFactory.theme.sizeLandscape = sizeLandscape / 100.0f;
        if (sharedPreferences.getNavBarDark()) {
            Objects.requireNonNull(getWindow().getWindow()).
                    setNavigationBarColor(
                            ColorUtils.blendARGB(mKeyboardUiFactory.theme.backgroundColor,
                                    Color.BLACK, 0.2f));
        } else if (sharedPreferences.getNavBar()) {
            Objects.requireNonNull(getWindow().getWindow()).
                    setNavigationBarColor(mKeyboardUiFactory.theme.backgroundColor);
        }
        // The emoji page is its own view (tabs + scrollable grid), not a key layout.
        if (mKeyboardState == R.integer.keyboard_emoji) {
            EmojiPageView emojiView = new EmojiPageView(this, this,
                    UiTheme.buildFromInfo(mKeyboardUiFactory.theme), sharedPreferences);
            emojiView.setAlpha(ghostMode ? ghostOpacity : 1f);
            mCurrentKeyboardLayoutView = null;
            return emojiView;
        }

        //Key Layout
        String mCustomSymbolsMain = sharedPreferences.getCustomSymbolsMain();
        String mCustomSymbolsMain2 = sharedPreferences.getCustomSymbolsMain2();
        String mCustomSymbolsSym = sharedPreferences.getCustomSymbolsSym();
        String mCustomSymbolsSym2 = sharedPreferences.getCustomSymbolsSym2();
        String mCustomSymbolsSym3 = sharedPreferences.getCustomSymbolsSym3();
        String mCustomSymbolsSym4 = sharedPreferences.getCustomSymbolsSym4();
        // The top action row is an editable token row per page (the SYM page defaults to {ghost}
        // where the main page has {emoji}); the clipboard page reuses the main action row.
        String mActionRow = mKeyboardState == R.integer.keyboard_sym
                ? sharedPreferences.getActionRowSym()
                : sharedPreferences.getActionRowMain();
        String mSymNavRow = sharedPreferences.getSymNavRow();
        String mSymFKeyRow = sharedPreferences.getSymFKeyRow();
        int mLayout = sharedPreferences.getLayoutIndex();

        //Need this to get resources for drawables
        Definitions definitions = new Definitions(this);
        try {
            KeyboardLayoutBuilder builder = new KeyboardLayoutBuilder(this);

            String splitMode = sharedPreferences.getSplitMode();
            boolean split = splitMode.equals("on")
                    || (splitMode.equals("auto")
                        && getResources().getConfiguration().screenWidthDp >= 600);

            // Left/right margins only in split mode (a Gboard-style thumb gap on wide screens);
            // normal mode is edge-to-edge. With the max-half-width cap the keys stay at their max
            // size, so this just trades gap width for margin. Full height, nothing top/bottom.
            // Configurable via the "Split side margin (%)" setting (default 5%).
            float sidePadding = split ? sharedPreferences.getSplitSideMargin() : 0f;
            builder.setBox(Box.create(sidePadding, 0, 1 - 2 * sidePadding, 1));

            // In split mode each half is capped at 5 key-heights wide (so it stays near the thumb on
            // very wide screens); the central gap absorbs the leftover width. computeSplitGapFraction
            // needs the row count to know the key height, so count the rows this page will build.
            int numRows;
            if (mKeyboardState == R.integer.keyboard_sym) {
                numRows = 1; // bottom row (always present)
                if (!mActionRow.isEmpty()) numRows++;
                if (!mCustomSymbolsSym.isEmpty()) numRows++;
                if (!mCustomSymbolsSym2.isEmpty()) numRows++;
                if (!mCustomSymbolsSym3.isEmpty()) numRows++;
                if (!mCustomSymbolsSym4.isEmpty()) numRows++;
                if (!mSymNavRow.isEmpty()) numRows++;
                if (!mSymFKeyRow.isEmpty()) numRows++;
            } else { // normal page (clipboard never splits, so its count does not matter)
                numRows = 3 /*letters*/ + 1 /*bottom*/;
                if (!mActionRow.isEmpty()) numRows++;
                if (!mCustomSymbolsMain.isEmpty()) numRows++;  // customizable top row
                if (!mCustomSymbolsMain2.isEmpty()) numRows++;
            }
            float splitGap = split ? computeSplitGapFraction(numRows, sidePadding, mSize, sizeLandscape) : 0f;

            // Editable action row (splits like every other row). Empty text hides it.
            if (!mActionRow.isEmpty()) {
                definitions.addCustomRow(builder, mActionRow, splitGap);
            }

            if (mKeyboardState == R.integer.keyboard_sym) {
                if (!mCustomSymbolsSym.isEmpty()) {
                    definitions.addCustomRow(builder, mCustomSymbolsSym, splitGap);
                }
                if (!mCustomSymbolsSym2.isEmpty()) {
                    definitions.addCustomRow(builder, mCustomSymbolsSym2, splitGap);
                }
                if (!mCustomSymbolsSym3.isEmpty()) {
                    definitions.addCustomRow(builder, mCustomSymbolsSym3, splitGap);
                }
                if (!mCustomSymbolsSym4.isEmpty()) {
                    definitions.addCustomRow(builder, mCustomSymbolsSym4, splitGap);
                }
                // Editable navigation row (default Home/End/Del/PgUp/PgDn) and F-key row (fixed
                // Shift/Backspace around an editable middle, default F1-F7). Empty text hides them.
                if (!mSymNavRow.isEmpty()) {
                    definitions.addCustomRow(builder, mSymNavRow, splitGap);
                }
                if (!mSymFKeyRow.isEmpty()) {
                    definitions.addFKeyRow(builder, mSymFKeyRow, splitGap);
                }
                // Fixed Ctrl/space/Enter with editable segments beside the spacebar.
                definitions.addBottomRow(builder, sharedPreferences.getSymBottomLeft(),
                        sharedPreferences.getSymBottomRight(), splitGap);
            } else if (mKeyboardState == R.integer.keyboard_normal) {
                // Customizable top row (the editable "Main keyboard [Top Row]", default `1234567890-=).
                if (!mCustomSymbolsMain.isEmpty()) {
                    definitions.addCustomRow(builder, mCustomSymbolsMain, splitGap);
                }
                if (!mCustomSymbolsMain2.isEmpty()) {
                    definitions.addCustomRow(builder, mCustomSymbolsMain2, splitGap);
                }
                // Every layout is now Gboard-style (corner symbols + long-press popups).
                if (mLayout == 0) {
                    Definitions.addGboardQwertyRows(builder, splitGap);
                } else {
                    switch (mLayout) {
                        case 1:
                            Definitions.addAzertyRows(builder, splitGap);
                            break;
                        case 2:
                            Definitions.addDvorakRows(builder, splitGap);
                            break;
                        case 3:
                            Definitions.addQwertzRows(builder, splitGap);
                            break;
                    }
                }
                // Shared bottom row for all layouts: fixed Ctrl/space/Enter with editable
                // segments beside the spacebar (defaults comma and period).
                definitions.addBottomRow(builder, sharedPreferences.getMainBottomLeft(),
                        sharedPreferences.getMainBottomRight(), splitGap);
            } else if (mKeyboardState == R.integer.keyboard_clipboard) {
                definitions.addClipboardActions(builder);

                // Eight slots in four rows of two: pinned snippets first (marked 📌), the rest
                // filled with clipboard history (newest first; the live clipboard is folded in
                // when the page opens). Pins are set in settings; history records every copy.
                recordPrimaryClip();
                java.util.ArrayList<String> pins = new java.util.ArrayList<>();
                for (String pin : new String[]{
                        sharedPreferences.getPin1(), sharedPreferences.getPin2(),
                        sharedPreferences.getPin3(), sharedPreferences.getPin4(),
                        sharedPreferences.getPin5(), sharedPreferences.getPin6(),
                        sharedPreferences.getPin7()}) {
                    if (pin != null && !pin.isEmpty()) {
                        pins.add(pin);
                    }
                }
                final int slotCount = 8;
                java.util.ArrayList<String> slots = new java.util.ArrayList<>(pins);
                for (String h : sharedPreferences.getClipHistory()) {
                    if (slots.size() >= slotCount) {
                        break;
                    }
                    if (!pins.contains(h)) {
                        slots.add(h);
                    }
                }
                for (int i = 0; i < slotCount; i += 2) {
                    builder.newRow();
                    for (int j = i; j < i + 2; j++) {
                        if (j < slots.size()) {
                            builder.addKey(slots.get(j));
                            if (j < pins.size()) {
                                builder.withCornerLabel("📌"); // pinned, not history
                            }
                        } else {
                            builder.addKey("").withOutputText(""); // empty slot
                        }
                    }
                }
            }

            Collection<Key> keyboardLayout = builder.build();
            mCurrentKeyboardLayoutView = mKeyboardUiFactory.createKeyboardView(this, keyboardLayout);
            // A freshly built keyboard starts in the resting state; re-apply the current
            // shift/caps-lock and ctrl/ctrl-lock so the icons and labels match.
            mCurrentKeyboardLayoutView.applyShiftModifier(shift, shiftLock);
            mCurrentKeyboardLayoutView.applyCtrlModifier(ctrl, ctrlLock);
            mCurrentKeyboardLayoutView.setAlpha(ghostMode ? ghostOpacity : 1f);
            return mCurrentKeyboardLayoutView;

        } catch (KeyboardLayoutException e) {
            e.printStackTrace();
        }
        return null;
    }

    @Override
    public void onUpdateExtractingVisibility(EditorInfo ei) {
        ei.imeOptions |= EditorInfo.IME_FLAG_NO_EXTRACT_UI;
        super.onUpdateExtractingVisibility(ei);
    }

    @Override
    public void onStartInputView(EditorInfo attribute, boolean restarting) {
        super.onStartInputView(attribute, restarting);
        setInputView(onCreateInputView());
        sEditorInfo = attribute;
    }

    public void controlKeyUpdateView() {
        if (mCurrentKeyboardLayoutView != null) {
            mCurrentKeyboardLayoutView.applyCtrlModifier(ctrl, ctrlLock);
        }
    }

    public void shiftKeyUpdateView() {
        if (mCurrentKeyboardLayoutView != null) {
            mCurrentKeyboardLayoutView.applyShiftModifier(shift, shiftLock);
        }
    }

    /**
     * One press of a scroll key acts like one click of a mouse wheel: it fires N discrete
     * arrow-key events (N = the "Scroll lines per click" setting). Android does not let an IME
     * inject real mouse-wheel events into other apps, so arrow keys are the closest equivalent;
     * remote-desktop clients forward them to the remote machine, where they scroll whatever has
     * keyboard focus (a web page, a document) line by line.
     */
    private void sendScrollKeyEvents(InputConnection ic, int keyCode) {
        if (ic == null) {
            return;
        }
        for (int i = 0; i < scrollLines; i++) {
            ic.sendKeyEvent(new KeyEvent(0, 0, KeyEvent.ACTION_DOWN, keyCode, 0, 0));
            ic.sendKeyEvent(new KeyEvent(0, 0, KeyEvent.ACTION_UP, keyCode, 0, 0));
        }
    }

    /** Called by the emoji page when an emoji is tapped: type it into the current editor. */
    public void commitEmoji(String emoji) {
        InputConnection ic = getCurrentInputConnection();
        if (ic != null) {
            ic.commitText(emoji, 1);
        }
    }

    /** Called by the emoji page's ABC key: back to the normal letters page. */
    public void exitEmojiPage() {
        mKeyboardState = R.integer.keyboard_normal;
        setInputView(onCreateInputView());
        controlKeyUpdateView();
        shiftKeyUpdateView();
    }

    /**
     * Ghost mode: report the keyboard as occupying no content space, so the app behind it is NOT
     * resized or panned when the keyboard shows. Input fields may then sit hidden behind the
     * keyboard, which is the point: when remoting into a desktop, the mirrored screen keeps its
     * full size instead of being squeezed above the keyboard. The whole IME window stays
     * touchable (TOUCHABLE_INSETS_FRAME), so the transparent keys keep working.
     */
    @Override
    public void onComputeInsets(InputMethodService.Insets outInsets) {
        super.onComputeInsets(outInsets);
        if (ghostMode) {
            View decor = getWindow() != null && getWindow().getWindow() != null
                    ? getWindow().getWindow().getDecorView() : null;
            int height = decor != null ? decor.getHeight() : 0;
            // The system navigation bar (the dismiss/switch-keyboard strip) stays opaque, the
            // system draws it and an IME cannot make it see-through here. So reserve exactly that
            // strip: the app is resized by the bar's height and nothing can hide behind it, while
            // the transparent keyboard above it still overlaps the app without pushing it.
            int navBarInset = 0;
            if (decor != null && decor.getRootWindowInsets() != null) {
                navBarInset = decor.getRootWindowInsets().getSystemWindowInsetBottom();
            }
            int inset = Math.max(0, height - navBarInset);
            outInsets.contentTopInsets = inset;
            outInsets.visibleTopInsets = inset;
            outInsets.touchableInsets = InputMethodService.Insets.TOUCHABLE_INSETS_FRAME;
        }
    }

    /**
     * Central split-gap as a FRACTION of the keyboard width, so that each half of a split keyboard
     * is at most 5 key-heights wide (one key height = keyboard height / rows). On a wide screen the
     * gap grows to eat the leftover width, keeping the halves near the thumbs; on a narrow screen it
     * falls back to {@link #MIN_SPLIT_GAP_FRACTION}. Returning a fraction (not key-widths) lets every
     * row reserve the same gap regardless of how many keys it holds, so the gap lines up across rows.
     * The "10" is the two halves of 5 key-heights each: gapPx = boxWidth - 10*keyHeight.
     */
    private float computeSplitGapFraction(int numRows, float sidePadding, int portraitPct, int landscapePct) {
        DisplayMetrics dm = getResources().getDisplayMetrics();
        boolean landscape = dm.widthPixels > dm.heightPixels;
        float fraction = (landscape ? landscapePct : portraitPct) / 100f;
        float keyboardHeightPx = dm.heightPixels * fraction;
        float keyHeightPx = keyboardHeightPx / Math.max(1, numRows);
        float boxWidthPx = dm.widthPixels * (1f - 2f * sidePadding);
        if (keyHeightPx <= 0 || boxWidthPx <= 0) {
            return MIN_SPLIT_GAP_FRACTION;
        }
        float gapFraction = (boxWidthPx - 10f * keyHeightPx) / boxWidthPx;
        return Math.max(MIN_SPLIT_GAP_FRACTION, gapFraction);
    }

    private void clearLongPressTimer() {
        if (timerLongPress != null) {
            timerLongPress.cancel();
        }
        timerLongPress = null;
    }

    private ThemeInfo setThemeByIndex(KeyboardPreferences keyboardPreferences, int index) {
        ThemeInfo themeInfo = ThemeDefinitions.Default();
        switch (index) {
            case 0:
                switch (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) {
                    case Configuration.UI_MODE_NIGHT_YES:
                        themeInfo = ThemeDefinitions.MaterialDark();
                        break;
                    case Configuration.UI_MODE_NIGHT_NO:
                        themeInfo = ThemeDefinitions.MaterialWhite();
                        break;
                }
                break;
            case 1:
                themeInfo = ThemeDefinitions.MaterialDark();
                break;
            case 2:
                themeInfo = ThemeDefinitions.MaterialWhite();
                break;
            case 3:
                themeInfo = ThemeDefinitions.PureBlack();
                break;
            case 4:
                themeInfo = ThemeDefinitions.White();
                break;
            case 5:
                themeInfo = ThemeDefinitions.Blue();
                break;
            case 6:
                themeInfo = ThemeDefinitions.Purple();
                break;
            default:
                themeInfo = ThemeDefinitions.Default();
                break;
        }
        keyboardPreferences.setBgColor(String.valueOf(themeInfo.backgroundColor));
        keyboardPreferences.setFgColor(String.valueOf(themeInfo.foregroundColor));
        return themeInfo;
    }

    private ThemeInfo getDefaultThemeInfo() {
        return ThemeDefinitions.Default();
    }

    private void createNotificationChannel() {
        // Create the NotificationChannel, but only on API 26+ because
        // the NotificationChannel class is new and not in the support library
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            CharSequence name = getString(R.string.notification_channel_name);
            String description = getString(R.string.notification_channel_description);
            int importance = NotificationManager.IMPORTANCE_LOW;
            NotificationChannel channel = new NotificationChannel(NOTIFICATION_CHANNEL_ID, name, importance);
            channel.setDescription(description);
            // Register the channel with the system; you can't change the importance
            // or other notification behaviors after this
            NotificationManager notificationManager = getSystemService(NotificationManager.class);
            notificationManager.createNotificationChannel(channel);
        }
    }

    private NotificationReceiver mNotificationReceiver;

    private static final int NOTIFICATION_ONGOING_ID = 1001;

    //Code from Hacker keyboard's source
    @SuppressLint("MissingPermission")
    private void setNotification(boolean visible) {
        NotificationManager mNotificationManager =
                (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);

        if (visible && mNotificationReceiver == null) {
            CharSequence text = "Keyboard notification enabled.";
            Log.i(getClass().getSimpleName(), "setNotification:" + text);

            createNotificationChannel();
            mNotificationReceiver = new NotificationReceiver(this);
            final IntentFilter pFilter = new IntentFilter(NotificationReceiver.ACTION_SHOW);

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                registerReceiver(mNotificationReceiver, pFilter, Context.RECEIVER_NOT_EXPORTED);
            } else {
                registerReceiver(mNotificationReceiver, pFilter);
            }


            Intent imeIntent = new Intent(NotificationReceiver.ACTION_SHOW);
            PendingIntent imePendingIntent =
                    PendingIntent.getBroadcast(getApplicationContext(),
                            1, imeIntent, PendingIntent.FLAG_IMMUTABLE);

            // BUG: IM closes when notification drawer is closed
            // try making a input field here?
            // Key for the string that's delivered in the action's intent.
            String KEY_TEXT_REPLY = "key_text_reply";

            RemoteInput remoteInput = new RemoteInput.Builder(KEY_TEXT_REPLY)
                    .setLabel("Now click first icon")
                    .build();


            // Build a PendingIntent for the keyboard action to trigger first
            int flags = PendingIntent.FLAG_MUTABLE;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                flags = PendingIntent.FLAG_MUTABLE | PendingIntent.FLAG_ALLOW_UNSAFE_IMPLICIT_INTENT;
            }
            PendingIntent replyPendingIntent =
                    PendingIntent.getBroadcast(getApplicationContext(),
                            2,
                            imeIntent,
                            flags);


            // Create the reply action and add the remote input.
            NotificationCompat.Action action =
                    new NotificationCompat.Action.Builder(R.drawable.icon_large,
                            getString(R.string.notification_action_open_keyboard_workaround), replyPendingIntent)
                            .addRemoteInput(remoteInput)
                            .build();

            Intent settingsIntent = new Intent(this, MainActivity.class);
            settingsIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            PendingIntent settingsPendingIntent =
                    PendingIntent.getActivity(this,0
                            , settingsIntent, PendingIntent.FLAG_IMMUTABLE);
            String title = "Show Codeboard Keyboard";
            String body = "Select this to open the keyboard. Disable in settings. You may have to fix open the fix as a workaround for newer Android versions";

            NotificationCompat.Builder mBuilder =
                    new NotificationCompat.Builder(this, NOTIFICATION_CHANNEL_ID)
                            .setSmallIcon(R.drawable.icon_large)
                            .setColor(0xff220044)
                            .setAutoCancel(false)
                            .setTicker(text)
                            .setContentTitle(title)
                            .setContentText(body)
                            .setContentIntent(imePendingIntent)
                            .setOngoing(true)
                            .addAction(R.drawable.icon_large, getString(R.string.notification_action_open_keyboard),
                                    imePendingIntent)
                            .addAction(R.drawable.icon_large, getString(R.string.notification_action_settings),
                                    settingsPendingIntent)
                            .addAction(action)
                            .setPriority(NotificationCompat.PRIORITY_DEFAULT);

            NotificationManagerCompat notificationManager = NotificationManagerCompat.from(this);

            notificationManager.notify(NOTIFICATION_ONGOING_ID, mBuilder.build());

        } else if (!visible && mNotificationReceiver != null) {
            mNotificationManager.cancel(NOTIFICATION_ONGOING_ID);
            unregisterReceiver(mNotificationReceiver);
            mNotificationReceiver = null;
        }
    }

    @Override
    public AbstractInputMethodImpl onCreateInputMethodInterface() {
        return new MyInputMethodImpl();
    }

    IBinder mToken;

    public class MyInputMethodImpl extends InputMethodImpl {
        @Override
        public void attachToken(IBinder token) {
            super.attachToken(token);
            Log.i(getClass().getSimpleName(), "attachToken " + token);
            if (mToken == null) {
                mToken = token;
            }
        }
    }

}