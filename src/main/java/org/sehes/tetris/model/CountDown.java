package org.sehes.tetris.model;

import org.sehes.tetris.common.Utils;

public enum CountDown {
    THREE(3), TWO(2), ONE(1);
    final int value;
    private static final CountDown[] cache=values();
    CountDown(int value) {
        this.value = value;
    }

    @Override
    public String toString() {
        return String.valueOf(value);
    }

    public static CountDown currentStep(long countTime) {
        final int sec = (int) Math.ceilDiv(countTime ,(long)Utils.NANOS_PER_SECOND);
        return cache[cache.length - sec];
    }
}
