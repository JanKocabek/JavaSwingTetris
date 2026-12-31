package org.sehes.tetris.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.sehes.tetris.common.Utils;

import static org.assertj.core.api.Assertions.assertThat;

class CountDownTests {

    @ParameterizedTest
    @CsvSource({
            "THREE, 3",
            "TWO,   2",
            "ONE,   1"
    })
    void valueReturnsNumericStep(CountDown countDown, int expectedValue) {
        assertThat(countDown.value()).isEqualTo(expectedValue);
    }

    @Test
    void toStringReturnsEnumName() {
        assertThat(CountDown.THREE.toString()).hasToString("THREE");
        assertThat(CountDown.TWO.toString()).hasToString("TWO");
        assertThat(CountDown.ONE.toString()).hasToString("ONE");
    }

    @ParameterizedTest
    @CsvSource({
            "1,          ONE",
            "1000000000, ONE",
            "1000000001, TWO",
            "2000000000, TWO",
            "2000000001, THREE",
            "3000000000, THREE"
    })
    void currentStepMapsRemainingTimeToStep(long remainingNanos, CountDown expected) {
        assertThat(CountDown.currentStep(remainingNanos)).isEqualTo(expected);
    }

    @Test
    void fullDurationMatchesStepCountInSeconds() {
        assertThat(3L * (long) Utils.NANOS_PER_SECOND).isEqualTo(CountDown.FULL_DURATION_NS);
    }
}
