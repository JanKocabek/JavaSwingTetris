package org.sehes.tetris.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.sehes.tetris.common.GameState;
import org.sehes.tetris.controller.input.InputAction;
import org.sehes.tetris.model.GameSnapshot;

import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

public class GameManagerTests {


    private GameManager gm;
    private StateManager<GameState> sm;
    private final AtomicReference<GameSnapshot> latestSnapshot = new AtomicReference<>();

    @BeforeEach
    void setup() {
        sm = new GameStateManager(GameState.PREPARED);
        gm = GameManagerBuilder.create().setRender(latestSnapshot::set).setStateManager(sm).build();
    }

    @Test
    void GameManagerShouldSetStateOnNewGameAtStart() {
        //act
        gm.handleInput(InputAction.CONFIRM);
        //assert
        assertThat(sm.getState()).isEqualTo(GameState.NEW_GAME);
    }
}
