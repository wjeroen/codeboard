package com.gazlaws.codeboard;

/**
 * The pure Shift/Ctrl three-state decision logic, extracted from CodeBoardIME.onKey (the old
 * mirror-image cases 16 and 17) so it exists exactly ONCE and is unit-testable on the JVM.
 * No Android imports here, on purpose: that is what makes it testable without a device.
 *
 * Both modifiers share the same three states and transitions (Gboard-style):
 *   off --tap--> one-shot (active) --tap--> off
 *   two quick taps, or a long-press, engage the lock. A tap while locked clears everything.
 *
 * Each transition also says which raw modifier key event (if any) the IME must send to the app
 * (DOWN = hold the modifier, UP = release it), so terminals and shortcut-aware apps stay in sync.
 *
 * The transition table is CHARACTERIZED from the pre-refactor code (v6.2.2), including its
 * quirks. See ModifierStateMachineTest. Change behaviour there first, then here.
 */
public final class ModifierStateMachine {

    /** The raw key event a transition asks the IME to send (NONE = nothing to send). */
    public enum KeyEventAction { NONE, DOWN, UP }

    /** The state after a transition: is the modifier on, is it locked, and what to send. */
    public static final class Result {
        public final boolean active;
        public final boolean locked;
        public final KeyEventAction event;

        Result(boolean active, boolean locked, KeyEventAction event) {
            this.active = active;
            this.locked = locked;
            this.event = event;
        }
    }

    private ModifierStateMachine() {
        // static-only
    }

    /**
     * One tap on the modifier key. {@code isDoubleTap} is true when this tap follows the
     * previous one within the double-tap window (the IME owns the clock, this class stays pure).
     */
    public static Result onTap(boolean active, boolean locked, boolean isDoubleTap) {
        if (locked) {
            // Locked: a tap turns the lock (and the modifier) off. This wins over double-tap.
            return new Result(false, false, KeyEventAction.UP);
        }
        if (isDoubleTap) {
            // Two quick taps engage the lock. Only send DOWN if the modifier was not already
            // held (the first tap of the pair usually sent it).
            return new Result(true, true, active ? KeyEventAction.NONE : KeyEventAction.DOWN);
        }
        if (active) {
            // Single tap while one-shot: drop the modifier.
            return new Result(false, false, KeyEventAction.UP);
        }
        // Single tap from off: one-shot.
        return new Result(true, false, KeyEventAction.DOWN);
    }

    /**
     * A long-press toggles the lock. Note (characterized quirk): locking always sends DOWN,
     * even when the modifier was already active from the tap that preceded the long-press.
     */
    public static Result onLongPress(boolean active, boolean locked) {
        boolean nextLocked = !locked;
        return new Result(nextLocked, nextLocked,
                nextLocked ? KeyEventAction.DOWN : KeyEventAction.UP);
    }
}
