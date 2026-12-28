package org.sehes.tetris.model;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.sehes.tetris.common.GameState;

import java.util.Optional;

@NullMarked
public record GameSnapshot(BoardView boardView, Optional<Tetromino> currentTetromino, boolean isBoardDirty,
                           int ghostDistance, GhostType ghostType, @Nullable Double lockTime, GameState gState,
                           @Nullable CountDown cnt) {
}
