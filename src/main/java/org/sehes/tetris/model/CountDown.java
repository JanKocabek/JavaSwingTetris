package org.sehes.tetris.model;

import org.sehes.tetris.common.Utils;

import java.util.concurrent.TimeUnit;

public enum CountDown {
    THREE(3), TWO(2), ONE(1);
    private static final CountDown[] STEPS = values();
    public static final long FULL_DURATION_NS = TimeUnit.SECONDS.toNanos(CountDown.STEPS.length);
    private final int value;

    CountDown(int value) {
        this.value = value;
    }

    @Override
    public String toString() {
        return String.valueOf(value);
    }

    public static CountDown currentStep(long countTime) {
        final int sec = (int) Math.ceilDiv(countTime, (long) Utils.NANOS_PER_SECOND);
        return STEPS[STEPS.length - sec];
    }
}
