package org.sehes.tetris.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.sehes.tetris.common.GameState;
import org.sehes.tetris.controller.input.InputAction;
import org.sehes.tetris.model.GameSnapshot;
import org.sehes.tetris.model.TetrominoType;

import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

public class GameManagerTests {


    private GameManagerBuilder gmBuilder;
    private StateManager<GameState> sm;
    private final AtomicReference<GameSnapshot> latestSnapshot = new AtomicReference<>();

    @BeforeEach
    void setup() {
        sm = new GameStateManager(GameState.PREPARED);
        gmBuilder = GameManagerBuilder.create().setRender(latestSnapshot::set).setStateManager(sm);
    }

    @Test
    void GameManagerShouldSetStateOnNewGameAtStart() {
        //arrange
        final var gm = gmBuilder.build();
        //act
        gm.handleInput(InputAction.CONFIRM);
        //assert
        assertThat(sm.getState()).isEqualTo(GameState.NEW_GAME);
    }

    @DisplayName("should keep the last locked piece visible in the final snapshot on game over")
    @Test
    void shouldRenderLastLockedPieceOnGameOver() {
        //arrange
        final var board = """
                ###I######
                """.repeat(19);
        gmBuilder.setBoardBottomRows(board)
                .setGenerator(TetrominoType.T);
        final var gm = gmBuilder.build();
        GMHelper.startGameSkipCnt(gm);
        //act
        gm.handleInput(InputAction.HARD_DROP);
        //assert
        final var snap = latestSnapshot.get();
        assertThat(snap.currentTetromino()).isEmpty();
        assertThat(snap.gState()).isEqualTo(GameState.GAME_OVER);
        assertThat(snap.boardView().getBlockContent(2, 4)).isEqualTo(TetrominoType.T);
        assertThat(snap.isBoardDirty()).isTrue();
    }
}
