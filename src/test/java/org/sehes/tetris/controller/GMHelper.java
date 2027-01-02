package org.sehes.tetris.controller;

import org.sehes.tetris.controller.input.InputAction;
import org.sehes.tetris.model.CountDown;

import java.util.concurrent.TimeUnit;

final class GMHelper {
    static final int TICK_MS = 16;
    static final long TICK_NANO = TimeUnit.MILLISECONDS.toNanos(TICK_MS);
    static final double TICK_S = (double) TICK_MS / 1000;

    /**
     * Starts a new game and immediately completes the countdown in a single tick
     * so the game enters {@code PLAYING} state ready for test assertions.
     *
     * @param gm {@link GameManager} used in the test
     */
    static void startGameSkipCnt(GameManager gm) {
        doCountDownInOneTick(gm, InputAction.CONFIRM);
    }

    /**
     * Restarts the current game and immediately completes the countdown in a single tick
     * so the game returns to {@code PLAYING} state ready for test assertions.
     *
     * @param gm {@link GameManager} used in the test
     */
    static void restartGameSkipCnt(GameManager gm) {
        doCountDownInOneTick(gm, InputAction.RESTART);
    }

    /**
     * Triggers the given lifecycle action and sends one tick equal to
     * {@link CountDown#FULL_DURATION_NS} to run through the {@code NEW_GAME} countdown.
     *
     * <p>Note: this tick triggers a single render call during setup.
     *
     * @param gm     {@link GameManager} used in the test
     * @param action lifecycle input action to send (e.g. {@link InputAction#CONFIRM} or {@link InputAction#RESTART})
     */
    private static void doCountDownInOneTick(GameManager gm, InputAction action) {
        gm.handleInput(action);
        gm.tickObserver().update(CountDown.FULL_DURATION_NS);
    }
}
