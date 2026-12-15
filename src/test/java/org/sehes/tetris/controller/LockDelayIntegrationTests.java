package org.sehes.tetris.controller;

import org.assertj.core.data.Offset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.sehes.tetris.common.event.Observer;
import org.sehes.tetris.config.GameParameters;
import org.sehes.tetris.controller.input.InputAction;
import org.sehes.tetris.model.GameBoard;
import org.sehes.tetris.model.GameSnapshot;
import org.sehes.tetris.model.TetrominoType;
import org.sehes.tetris.model.generator.PieceGenerator;
import org.sehes.tetris.model.score.LockPieceEvent;
import org.sehes.tetris.model.score.ScoreEvent;
import org.sehes.tetris.testUtil.UtilForTests;
import org.sehes.tetris.view.Rendering;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.assertj.core.api.Fail.fail;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LockDelayIntegrationTests {
    private static final int TICK_MS = 16;
    private static final double TICK_S = (double) TICK_MS / 1000;
    private static final long TICK_NANO = TimeUnit.MILLISECONDS.toNanos(TICK_MS);
    private static final double LOCK_DELAY_TIME_S = 0.500;
    private static final int MAX_GROUNDING_TICKS = 3000;
    private GameManager gameManager;
    @Mock private PieceGenerator pieceGenerator;
    @Mock private Observer<ScoreEvent> scoreObserver;
    @Mock private Rendering rendering;
    @Captor private ArgumentCaptor<GameSnapshot> gameSnapshotCaptor;
    @Captor private ArgumentCaptor<ScoreEvent> scoreEventCaptor;
    private final AtomicReference<GameSnapshot> latestSnapshot = new AtomicReference<>();

    @BeforeEach
    void setUp() {
        when(pieceGenerator.getNextPiece()).thenReturn(TetrominoType.T);
        when(pieceGenerator.peekNext()).thenReturn(TetrominoType.T);

        doAnswer(invocation -> {
            latestSnapshot.set(invocation.getArgument(0));
            return null;
        }).when(rendering).render(any());
    }

    @Nested
    class StandardBoardTests {
        @BeforeEach
        void startStandardGame() {
            startGame();
        }

    @Test
    @DisplayName("lock delay should start when ground is reached-by user moving down")
    void shouldStartLockDelayWhenGroundIsReachedMoving() {
        //act
        tick();
        moveToBottom();
        tick();
        verify(rendering, atLeastOnce()).render(gameSnapshotCaptor.capture());
        final var gameSnapshotList = gameSnapshotCaptor.getAllValues();
        final var firstMino = gameSnapshotList.getFirst().currentTetromino().orElseGet(() -> fail("Tetromino should not be empty"));
        //assert
        assertThat(gameSnapshotList.getFirst().lockTime()).isNull();
        assertThat(latestSnapshot.get().currentTetromino()).contains(firstMino);
        assertThat(latestSnapshot.get().currentTetromino().orElseThrow().getPositionY()).isEqualTo(GameParameters.ROWS - 1);
        assertThat(latestSnapshot.get().lockTime()).isLessThanOrEqualTo(TICK_S);
    }

    @Test
    @DisplayName("should set lock delay when ground is reached-by gravity")
    void shouldSetLockDelayWhenGroundIsReachedGravity() {
        //act
        tickUntilGrounded();
        verify(rendering, atLeastOnce()).render(gameSnapshotCaptor.capture());
        final var gameSnapshotList = gameSnapshotCaptor.getAllValues();
        //assert
        final var mino = gameSnapshotList.getFirst().currentTetromino().orElseGet(() -> fail("Tetromino should not be empty"));
        final var droppedMinoFrameOpt = gameSnapshotList.stream().filter(snapshot -> snapshot.lockTime() != null).findFirst();
        assertThat(droppedMinoFrameOpt).isNotEmpty();
        final var dropped = droppedMinoFrameOpt.get();
        assertThat(gameSnapshotList.getFirst().lockTime()).isNull();
        assertThat(dropped.currentTetromino().orElseGet(() -> fail("Tetromino should not be empty"))).isEqualTo(mino);
    }

    @Test
    @DisplayName("should lock after 500ms - gravity fall")
    void shouldLockAfter500msGravity() {
        //act
        tickUntilGrounded();
        runTickNTimes(500);
        verify(rendering, atLeastOnce()).render(gameSnapshotCaptor.capture());
        verify(scoreObserver, times(1)).update(scoreEventCaptor.capture());
        final var gameSnapshotList = gameSnapshotCaptor.getAllValues();
        final var scoreEvent = scoreEventCaptor.getValue();
        final var exactMino = gameSnapshotList.getFirst().currentTetromino().orElseGet(() -> fail("Tetromino should not be empty"));
        final var lockedFrames = gameSnapshotList.stream().filter(snapshot -> snapshot.lockTime() != null && snapshot.currentTetromino().orElseGet(() -> fail("Tetromino should not be empty")) == exactMino).toList();
        //assert
        assertThat(lockedFrames).hasSizeLessThan(600);
        assertThat(lockedFrames.getLast().lockTime()).isCloseTo(LOCK_DELAY_TIME_S, Offset.offset(TICK_S));
        assertThat(scoreEvent).isInstanceOf(LockPieceEvent.class);
    }

    @Test
    @DisplayName("should lock after 500ms sitting on bottom ")
    void shouldLockAfter500msSittingOnBottom() {
        //act
        moveToBottom();
        runTickNTimes(500);
        verify(rendering, atLeastOnce()).render(gameSnapshotCaptor.capture());
        verify(scoreObserver, atLeastOnce()).update(scoreEventCaptor.capture());
        final var gameSnapshotList = gameSnapshotCaptor.getAllValues();
        final var eventCaptured = scoreEventCaptor.getAllValues();
        //assert
        final var exactMino = gameSnapshotList.getFirst().currentTetromino().orElseGet(() -> fail("Tetromino should not be empty"));
        final var lockedFrames = gameSnapshotList.stream().filter(snapshot -> snapshot.lockTime() != null && snapshot.currentTetromino().orElseGet(() -> fail("Tetromino should not be empty")) == exactMino).toList();
        //+-one tick of lock delay because game manager accumulators always consume more than exact 1 tick
        assertThat(lockedFrames).hasSizeLessThan(600);
        assertThat(lockedFrames.getLast().lockTime()).isCloseTo(LOCK_DELAY_TIME_S, Offset.offset(TICK_S));
        assertThat(eventCaptured).filteredOn(LockPieceEvent.class::isInstance).hasSize(1);
    }


    @Test
    @DisplayName("should reset LockTime counting after move")
    void shouldResetLockTimeCountingAfterMove() {
        //act
        moveToBottom();
        tick();
        runTickNTimes(19);
        gameManager.handleInput(InputAction.MOVE_LEFT);
        tick();
        runTickNTimes(5);
        gameManager.handleInput(InputAction.MOVE_RIGHT);
        tick();
        runTickNTimes(10);
        verify(rendering, atLeastOnce()).render(gameSnapshotCaptor.capture());
        final var gameSnapshotList = gameSnapshotCaptor.getAllValues();
        //assert
        assertThat(gameSnapshotList).filteredOn(g ->
                (g.lockTime() != null && g.lockTime() >= 0 && g.lockTime() < 2 * TICK_S)).hasSize(3);
    }

    @Test
    @DisplayName("Hard drop ignore LockDealy Time")
    void hardDropIgnoreLockDelayTime() {
        //act
        moveToBottom();
        runTickNTimes(10);
        gameManager.handleInput(InputAction.HARD_DROP);
        runTickNTimes(1);
        verify(rendering, atLeastOnce()).render(gameSnapshotCaptor.capture());
        verify(scoreObserver, atLeastOnce()).update(scoreEventCaptor.capture());
        final var gameSnapshotList = gameSnapshotCaptor.getAllValues();
        final var eventCaptured = scoreEventCaptor.getAllValues();
        final var capturedCnt = gameSnapshotList.size();
        final var lastCaptBeforeNew = gameSnapshotList.get(capturedCnt - 2);
        final var firstMino = gameSnapshotList.getFirst().currentTetromino().orElseGet(() -> fail("Tetromino should not be empty"));
        final var newMino = gameSnapshotList.getLast().currentTetromino();
        //assert
        assertThat(eventCaptured.getLast()).isInstanceOf(LockPieceEvent.class);
        assertThat(eventCaptured).filteredOn(LockPieceEvent.class::isInstance).hasSize(1);
        assertThat(lastCaptBeforeNew.lockTime()).isNotNull().isBetween(0.1, 0.3);
        assertThat(gameSnapshotList.getLast().lockTime()).isNull();
        assertThat(newMino.orElseThrow()).isNotEqualTo(firstMino).isNotNull();
    }

    @Test
    @DisplayName("16th Move should Stop Resetting The Timer")
    void should16MoveStopResettingTheTimer() {
        //arrange
        final var ticksAfter15th = 10;
        final var ticksAfter16th = 12;
        final var TO_SEC = 1000;
        final var expectedLockedTime = (double) ((ticksAfter15th + ticksAfter16th) * TICK_MS) / TO_SEC;
        //act
        moveToBottom();
        for (int i = 0; i < 7; i++) {
            moveLeftAndBack();
        }
        runTickNTimes(10);//this is reset after next move
        gameManager.handleInput(InputAction.MOVE_LEFT);//15th move
        // any ticks after this shouldn't be resets
        runTickNTimes(ticksAfter15th);
        gameManager.handleInput(InputAction.MOVE_RIGHT);//16th move
        runTickNTimes(ticksAfter16th);
        //assert
        verify(rendering, atLeastOnce()).render(gameSnapshotCaptor.capture());
        assertThat(latestSnapshot.get().lockTime()).isEqualTo(expectedLockedTime);//16th moves
    }

    @Test
    void shouldTurnLockDelayOffWhenPieceIsKickedIntoAir() {
        //arrange
        //act
        moveToBottom();
        gameManager.handleInput(InputAction.ROTATE_CW);
        gameManager.handleInput(InputAction.ROTATE_CW);
        gameManager.handleInput(InputAction.ROTATE_CW);
        gameManager.handleInput(InputAction.ROTATE_CW);
        runTickNTimes(20);
        verify(rendering, atLeastOnce()).render(gameSnapshotCaptor.capture());
        final var gameSnapshotList = gameSnapshotCaptor.getAllValues();
        //assert
        GameSnapshot lastSnap = gameSnapshotList.getLast();
        assertThat(lastSnap.lockTime()).isNull();
        assertThat(lastSnap.currentTetromino().orElseThrow().getPositionY()).isEqualTo(20);
    }

    @Test
    @DisplayName("Hold/swap piece should reset lock delay state for the newly spawned piece")
    void holdOrSwapShouldResetLockDelay() {
        //act
        moveToBottom();
        runTickNTimes(20);
        gameManager.handleInput(InputAction.HOLD);
        tick();//result of action is always see after tick;
        verify(rendering, atLeastOnce()).render(gameSnapshotCaptor.capture());
        final var gameSnapshotList = gameSnapshotCaptor.getAllValues();
        final var lastSnapshot = gameSnapshotList.getLast();
        //assert
        assertThat(lastSnapshot.currentTetromino()).isPresent();
        assertThat(lastSnapshot.currentTetromino().get().getPositionY()).isEqualTo(GameBoard.SPAWN_POINT.y());
        assertThat(lastSnapshot.lockTime()).isNull();
    }
    }

    @Nested
    class CustomBoardTests {
        @Test
        @DisplayName("stepping off the stack turns lock delay off, and landing lower starts a fresh timer")
        void shouldStopLockDelayWhenMoveFromOneDepthToLowerAndStartFreshTimer() {
            //arrange
            final var board = """
                    ####I#####
                    ###III####
                    """;
            final String boardDescription = UtilForTests.CreateFullBoardDescription(board);
            startGame(boardDescription);
            //act
            tick();
            moveToBottom(19);
            int tickStayDropped = 10;
            runTickNTimes(tickStayDropped);
            final var droppedLockTime = latestSnapshot.get().lockTime();
            gameManager.handleInput(InputAction.MOVE_LEFT);
            tick();
            gameManager.handleInput(InputAction.MOVE_LEFT);
            tick();
            final var distanceOffStack=latestSnapshot.get().ghostDistance();
            final var timeAfterMoveToSpace = latestSnapshot.get().lockTime();
            gameManager.handleInput(InputAction.MOVE_DOWN);
            tick();
            GameSnapshot lastSnapshot = latestSnapshot.get();
            final var lastLockDealyTime = lastSnapshot.lockTime();
            //assert
            assertThat(distanceOffStack).isGreaterThan(0);
            assertThat(lastSnapshot.ghostDistance()).isZero();
            assertThat(droppedLockTime).isCloseTo(tickStayDropped*TICK_S,within(1e-9));
            assertThat(timeAfterMoveToSpace).isNull();
            assertThat(lastLockDealyTime).isEqualTo(TICK_S);
        }
    }

//internal helper methods for tests

    private GameManagerBuilder baseBuilder() {
        return GameManagerBuilder.create()
                .addScoreObserver(scoreObserver)
                .setGenerator(pieceGenerator)
                .setRender(rendering);
    }

    private void startGame() {
        gameManager = baseBuilder().build();
        gameManager.handleInput(InputAction.CONFIRM);
    }

    private void startGame(String boardDescription) {
        gameManager = baseBuilder()
                .setGameBoardSupplier(boardDescription)
                .build();
        gameManager.handleInput(InputAction.CONFIRM);
    }

    private void moveLeftAndBack() {
        gameManager.handleInput(InputAction.MOVE_LEFT);
        gameManager.handleInput(InputAction.MOVE_RIGHT);
    }

    private void tickUntilGrounded() {
        for (int ticks = 0; ticks < MAX_GROUNDING_TICKS; ticks++) {
            GameSnapshot snapshot = latestSnapshot.get();
            if (snapshot != null && snapshot.lockTime() != null) {
                return;
            }
            tick();
        }
        fail("Piece did not reach ground within " + MAX_GROUNDING_TICKS + " ticks");
    }

    private void runTickNTimes(int number) {
        for (var i = 0; i < number; i++) {
            tick();
        }
    }

    private void tick() {
        gameManager.tickObserver().update(TICK_NANO);
    }

    private void moveToBottom() {
        for (int i = GameBoard.SPAWN_POINT.y(); i < GameParameters.ROWS; i++) {
            gameManager.handleInput(InputAction.MOVE_DOWN);
        }
    }

    private void moveToBottom(int lastRow) {
        int spawnY = GameBoard.SPAWN_POINT.y();
        for (int i = spawnY; i <= lastRow-spawnY; i++) {
            gameManager.handleInput(InputAction.MOVE_DOWN);
        }
    }

}
