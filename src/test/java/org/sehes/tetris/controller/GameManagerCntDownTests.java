package org.sehes.tetris.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.sehes.tetris.common.GameState;
import org.sehes.tetris.common.Utils;
import org.sehes.tetris.controller.input.InputAction;
import org.sehes.tetris.model.CountDown;
import org.sehes.tetris.model.GameSnapshot;

import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;


public class GameManagerCntDownTests {
    private GameManager gm;
    private final AtomicReference<GameSnapshot> latestSnapshot = new AtomicReference<>();

    @BeforeEach
    void setup() {
        gm = GameManagerBuilder.create().setRender(latestSnapshot::set).build();
        gm.handleInput(InputAction.CONFIRM);
    }

    @ParameterizedTest
    @CsvSource( textBlock = """
     # TIME_RUN, EXPECTED_VALUE
     0,   THREE
     0.5, THREE
     1,   TWO
     2,   ONE
     2.5, ONE
     2.99,ONE
     3,
     """)
    void snapshotShowsCountdownStepForElapsedTime(double time, CountDown cnt) {
        // act
        gm.tickObserver().update((long) (time * Utils.NANOS_PER_SECOND));
        final var lastCnt = latestSnapshot.get().cnt();
        //assert
        assertThat(lastCnt).isEqualTo(cnt);
    }

    @Test
    void shouldTurnToPlayAfterTimeRunsOuT(){
        gm.tickObserver().update((long) (3*Utils.NANOS_PER_SECOND));
        assertThat(latestSnapshot.get().gState()).isEqualTo(GameState.PLAYING);
    }
}
