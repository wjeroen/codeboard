package com.gazlaws.codeboard;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Characterization tests for the Shift/Ctrl three-state logic. These pin the EXACT behaviour of
 * the pre-refactor CodeBoardIME.onKey cases 16/17 and onKeyLongPress (v6.2.2), quirks included,
 * so any future change to the modifier flow trips a red light here first.
 */
public class ModifierStateMachineTest {

    // --- taps -----------------------------------------------------------------------------

    @Test
    public void tapFromOff_turnsOneShotOn_andSendsDown() {
        ModifierStateMachine.Result r = ModifierStateMachine.onTap(false, false, false);
        assertTrue(r.active);
        assertFalse(r.locked);
        assertEquals(ModifierStateMachine.KeyEventAction.DOWN, r.event);
    }

    @Test
    public void tapWhileOneShot_turnsOff_andSendsUp() {
        ModifierStateMachine.Result r = ModifierStateMachine.onTap(true, false, false);
        assertFalse(r.active);
        assertFalse(r.locked);
        assertEquals(ModifierStateMachine.KeyEventAction.UP, r.event);
    }

    @Test
    public void tapWhileLocked_clearsEverything_andSendsUp() {
        ModifierStateMachine.Result r = ModifierStateMachine.onTap(true, true, false);
        assertFalse(r.active);
        assertFalse(r.locked);
        assertEquals(ModifierStateMachine.KeyEventAction.UP, r.event);
    }

    @Test
    public void tapWhileLocked_winsOverDoubleTap() {
        // A quick second tap on a locked modifier still unlocks (it does not re-lock).
        ModifierStateMachine.Result r = ModifierStateMachine.onTap(true, true, true);
        assertFalse(r.active);
        assertFalse(r.locked);
        assertEquals(ModifierStateMachine.KeyEventAction.UP, r.event);
    }

    @Test
    public void doubleTapFromOneShot_engagesLock_withoutASecondDown() {
        // The first tap of the pair already sent DOWN; the second only sets the lock.
        ModifierStateMachine.Result r = ModifierStateMachine.onTap(true, false, true);
        assertTrue(r.active);
        assertTrue(r.locked);
        assertEquals(ModifierStateMachine.KeyEventAction.NONE, r.event);
    }

    @Test
    public void doubleTapFromOff_engagesLock_andSendsDown() {
        // Possible when the first tap's one-shot was consumed by a key typed in between.
        ModifierStateMachine.Result r = ModifierStateMachine.onTap(false, false, true);
        assertTrue(r.active);
        assertTrue(r.locked);
        assertEquals(ModifierStateMachine.KeyEventAction.DOWN, r.event);
    }

    @Test
    public void tapInDefensiveLockedButInactiveState_stillClears_andSendsUp() {
        // locked-but-not-active should be unreachable; the old code still sent UP, pin that.
        ModifierStateMachine.Result r = ModifierStateMachine.onTap(false, true, false);
        assertFalse(r.active);
        assertFalse(r.locked);
        assertEquals(ModifierStateMachine.KeyEventAction.UP, r.event);
    }

    // --- long-presses ---------------------------------------------------------------------

    @Test
    public void longPressFromOff_locks_andSendsDown() {
        ModifierStateMachine.Result r = ModifierStateMachine.onLongPress(false, false);
        assertTrue(r.active);
        assertTrue(r.locked);
        assertEquals(ModifierStateMachine.KeyEventAction.DOWN, r.event);
    }

    @Test
    public void longPressWhileOneShot_locks_andSendsDownAgain() {
        // Characterized quirk: the tap that started the long-press already sent DOWN, and the
        // old long-press code sent a second DOWN anyway. Pinned as-is.
        ModifierStateMachine.Result r = ModifierStateMachine.onLongPress(true, false);
        assertTrue(r.active);
        assertTrue(r.locked);
        assertEquals(ModifierStateMachine.KeyEventAction.DOWN, r.event);
    }

    @Test
    public void longPressWhileLocked_unlocks_andSendsUp() {
        ModifierStateMachine.Result r = ModifierStateMachine.onLongPress(true, true);
        assertFalse(r.active);
        assertFalse(r.locked);
        assertEquals(ModifierStateMachine.KeyEventAction.UP, r.event);
    }
}
