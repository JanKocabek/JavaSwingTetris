package org.sehes.tetris.model;

import org.junit.jupiter.api.Test;
import org.sehes.tetris.model.score.LockPieceEvent;
import org.sehes.tetris.model.score.ScoreManager;
import org.sehes.tetris.model.score.TSpin;
import org.sehes.tetris.testUtil.UtilForTests;

import static org.assertj.core.api.Assertions.assertThat;
import static org.sehes.tetris.model.MinoSpawn.SpawnedTetromino;
import static org.sehes.tetris.model.MinoSpawn.spawnT;
import static org.sehes.tetris.testUtil.UtilForTests.prepareBoard;

class TSpinsLogicTests {

    /*
     * '#' is empty and 'I' is a filled board cell. Coordinates grow right/down.
     *
     * The T starts facing WEST, then rotates clockwise to NORTH around P (2,20):
     *
     *        x: 0 1 2 3 4
     *   y=19    # # T I I       front corners: (1,19) empty, (3,19) filled
     *   y=20    I T P T I
     *   y=21    I I # I I       back corners:  (1,21) filled, (3,21) filled
     *
     * Therefore, the rotation leaves one front and two back corners filled: a MINI T-spin.
     */
    private static final String T_SPIN_BOARD = UtilForTests.CreateFullBoardDescription("""
            ###II#####
            I###I#####
            II#II#####""");

    // =========================================================================
    // T-Spin Logic & Scoring Pipeline Tests
    // =========================================================================

    @Test
    void lockingTWithoutRotation_withThreeOccupiedCorners_returnsNone() {
        // This board has three occupied corners around the T pivot. Corner
        // occupancy alone must not classify a lock as a T-spin: the last action
        // also has to be a rotation.
        assertTSpin(
                T_SPIN_BOARD,
                spawnT(new Coordinate(2, 20), Orientation.WEST, null),
                Orientation.WEST, TSpin.NONE, 0, 0
        );
    }

    @Test
    void testScoreTSpinFullNoLines() {
        assertTSpin(
                T_SPIN_BOARD,
                spawnT(new Coordinate(2, 20), Orientation.WEST, RotationFlag.COUNTER_CLOCKWISE),
                Orientation.SOUTH, TSpin.FULL, 0, 400
        );
    }

    @Test
    void testScoreTSpinFullSingle() {
        final var board = UtilForTests.CreateFullBoardDescription("""
                II#II#####
                I###I#####
                II#IIIIIII
                """);

        assertTSpin(
                board,
                spawnT(new Coordinate(2, 20), Orientation.WEST, RotationFlag.COUNTER_CLOCKWISE),
                Orientation.SOUTH, TSpin.FULL, 1, 800
        );
    }

    @Test
    void testScoreTSpinFullDouble() {
        final var board = UtilForTests.CreateFullBoardDescription("""
                II#II#####
                I###IIIIII
                II#IIIIIII
                """);

        assertTSpin(
                board,
                spawnT(new Coordinate(2, 20), Orientation.WEST, RotationFlag.COUNTER_CLOCKWISE),
                Orientation.SOUTH, TSpin.FULL, 2, 1200
        );
    }

    @Test
    void testScoreTSpinFullTriple() {
        final var board = UtilForTests.CreateFullBoardDescription("""
                ########I#
                ########II
                #########I
                IIIIIIII#I
                IIIIIII##I
                IIIIIIII#I
                """);

        assertTSpin(
                board,
                spawnT(new Coordinate(7, 18), Orientation.NORTH, RotationFlag.COUNTER_CLOCKWISE),
                Orientation.WEST, TSpin.FULL, 3, 1600
        );
    }

    @Test
    void testScoreTSpinMiniNoLines() {
        assertTSpin(
                T_SPIN_BOARD,
                spawnT(new Coordinate(2, 20), Orientation.WEST, RotationFlag.CLOCKWISE),
                Orientation.NORTH, TSpin.MINI, 0, 100
        );
    }

    @Test
    void testScoreTSpinMiniSingle() {
        final var board = UtilForTests.CreateFullBoardDescription("""
                ###II#####
                I###IIIIII
                II#II#####""");

        assertTSpin(
                board,
                spawnT(new Coordinate(2, 20), Orientation.WEST, RotationFlag.CLOCKWISE),
                Orientation.NORTH, TSpin.MINI, 1, 200
        );
    }

    @Test
    void testScoreTSpinMiniDouble() {
        final var board = UtilForTests.CreateFullBoardDescription("""
                ########II
                #######III
                #########I
                ########II
                IIIIII##II
                IIIIIII#II
                """);

        assertTSpin(
                board,
                spawnT(new Coordinate(7, 18), Orientation.SOUTH, RotationFlag.CLOCKWISE),
                Orientation.WEST, TSpin.MINI, 2, 400
        );
    }

    @Test
    void testTSpinWallKickTypeNoTSpinResult() {
        final var board = UtilForTests.CreateFullBoardDescription("""
                ####I#####
                ####I#####
                #I##I#####
                #II#I#####
                #IIII#####
                """);
        assertTSpin(
                board,
                spawnT(new Coordinate(3, 19), Orientation.WEST, RotationFlag.CLOCKWISE),
                Orientation.NORTH, TSpin.NONE, 0, 0
        );
    }

    @Test
    void testTSpinWallKickTypeTSpinResult() {
        // 1 front corner (2,19) and 2 back corners (0,19), (0,21) are occupied (total 3).
        // Front corner (2,21) is empty. Under normal rules, 1 front + 2 back = MINI.
        // But because of the (-1, 2) Test 5 kick, it is promoted to FULL (T-Spin Double = 1200).
        final var board = UtilForTests.CreateFullBoardDescription("""
                II##IIIIII
                I###IIIIII
                I#IIIIIIII
                I##IIIIIII
                I##IIIIIII
                """);
        assertTSpin(
                board,
                spawnT(new Coordinate(2, 18), Orientation.NORTH, RotationFlag.CLOCKWISE),
                Orientation.EAST, TSpin.FULL, 2, 1200
        );
    }

    @Test
    void testNormalRotationInEmptySpace_returnsNone() {
        final var board = UtilForTests.CreateFullBoardDescription("""
                ##########
                ##########
                ##########
                """);
        assertTSpin(
                board,
                spawnT(new Coordinate(4, 18), Orientation.NORTH, RotationFlag.CLOCKWISE),
                Orientation.EAST, TSpin.NONE, 0, 0
        );
    }

    @Test
    void testTSpinStayIfHardDropWithoutMove() {
        //arrange
        final ScoreManager scoreMgr = new ScoreManager();
        final var board = UtilForTests.CreateFullBoardDescription("""
                II#II#####
                I###I#####
                II#IIIIIII
                """);
        final GameBoard gameBoard = prepareBoard(board);
        final var spawned = spawnT(new Coordinate(2, 20), Orientation.WEST, RotationFlag.COUNTER_CLOCKWISE);
        //act
        gameBoard.trySpawnTetromino(spawned.tetromino());
        gameBoard.tryRotatePiece(spawned.rotation());
      final var distance=  gameBoard.tryHardDrop();
        gameBoard.lockTetrominoInPlace();
        gameBoard.tryClearLines();
        final var lastAction = gameBoard.getLastAction();
        LockPieceEvent scoreEvent = new LockPieceEvent(lastAction.linesCleared(), lastAction.tSpin(), 1);
        scoreMgr.updateScore(scoreEvent);
        //assert
        assertThat(distance).isZero();
        assertThat(scoreEvent.clearedLines()).isEqualTo(1);
        assertThat(lastAction.tSpin()).isEqualTo(TSpin.FULL);
    }

    /**
     * Spawns a tetromino on the given board, optionally rotates it, locks it in place, clears full lines,
     * and asserts the resulting orientation, T-Spin classification, cleared line count, and awarded score.
     *
     * @param initialBoard         ASCII representation of the board state before spawning
     * @param spawned              tetromino fixture with spawn coordinate, starting orientation, and optional rotation ({@code null} to skip rotation)
     * @param expectedOrientation  expected orientation after the rotation step
     * @param expectedTSpin        expected {@link TSpin} classification after locking
     * @param expectedLinesCleared expected number of cleared lines
     * @param expectedScore        expected score awarded by a fresh {@link ScoreManager}
     */
    private static void assertTSpin(
            String initialBoard,
            SpawnedTetromino spawned,
            Orientation expectedOrientation,
            TSpin expectedTSpin,
            int expectedLinesCleared,
            int expectedScore
    ) {
        final GameBoard gameBoard = prepareBoard(initialBoard);
        final Tetromino tetromino = spawned.tetromino();

        assertThat(gameBoard.trySpawnTetromino(tetromino))
                .as("Tetromino failed to spawn on board")
                .isTrue();

        if (spawned.rotation() != null) {
            assertThat(gameBoard.tryRotatePiece(spawned.rotation()))
                    .as("Tetromino failed to rotate")
                    .isTrue();
        }

        assertThat(tetromino.getCurrentOrientation())
                .as("Orientation after rotation")
                .isEqualTo(expectedOrientation);

        gameBoard.lockTetrominoInPlace();
        gameBoard.tryClearLines();

        final var lastAction = gameBoard.getLastAction();
        assertThat(lastAction.tSpin())
                .as("T-Spin classification")
                .isEqualTo(expectedTSpin);
        assertThat(lastAction.linesCleared())
                .as("Lines cleared")
                .isEqualTo(expectedLinesCleared);

        final var scoreManager = new ScoreManager();
        scoreManager.updateScore(new LockPieceEvent(lastAction.linesCleared(), lastAction.tSpin(), 1));
        assertThat(scoreManager)
                .as("Awarded score")
                .extracting("score")
                .isEqualTo(expectedScore);
    }
}
