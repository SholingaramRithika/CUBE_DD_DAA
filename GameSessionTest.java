package com.cubeverse.session;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.cubeverse.model.Direction;
import com.cubeverse.puzzles.PuzzleDefinition;
import com.cubeverse.puzzles.PuzzleLibrary;
import com.cubeverse.scoring.ScoringRules;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;

class GameSessionTest {

    private static final long MILLI = 1_000_000L;

    private static final class Fixture {
        final AtomicLong clock = new AtomicLong(0);
        final GameSession session;

        Fixture(String puzzleId) {
            PuzzleDefinition p = PuzzleLibrary.find(puzzleId).orElseThrow();
            session = new GameSession("test", p, ScoringRules.DEFAULT, clock::get);
        }

        void advanceMillis(long ms) {
            clock.addAndGet(ms * MILLI);
        }
    }

    private static void playSolution(GameSession s) {
        for (Direction d : s.puzzle().solution()) {
            s.move(d);
        }
    }

    @Test
    void solvingEasyPuzzleCompletesAndScoresOnce() {
        Fixture f = new Fixture("easy-1");
        f.advanceMillis(30_000);
        playSolution(f.session);

        assertTrue(f.session.completed());
        assertEquals(220, f.session.score().total());
        assertEquals(30_000, f.session.elapsedMillis());
    }

    @Test
    void timerStopsAtCompletionAndCompletedRunIgnoresFurtherMoves() {
        Fixture f = new Fixture("easy-1");
        f.advanceMillis(30_000);
        playSolution(f.session);
        f.advanceMillis(500_000);

        assertEquals(30_000, f.session.elapsedMillis(), "timer must stop at completion");
        assertThrows(GameRuleException.class, () -> f.session.move(Direction.NORTH));
        assertEquals(220, f.session.score().total(), "completion must not be awarded twice");
    }

    @Test
    void undoRestoresPreviousStateAndMoveCount() {
        Fixture f = new Fixture("easy-1");
        var before = f.session.state();
        f.session.move(Direction.SOUTH);
        assertEquals(1, f.session.moves());
        f.session.undo();
        assertEquals(before, f.session.state());
        assertEquals(0, f.session.moves());
        assertFalse(f.session.canUndo());
    }

    @Test
    void undoWithNoHistoryIsRejected() {
        Fixture f = new Fixture("easy-1");
        GameRuleException e = assertThrows(GameRuleException.class, f.session::undo);
        assertEquals(GameRuleException.Code.NOTHING_TO_UNDO, e.code());
    }

    @Test
    void undoAfterCompletionIsRejected() {
        Fixture f = new Fixture("easy-1");
        playSolution(f.session);
        GameRuleException e = assertThrows(GameRuleException.class, f.session::undo);
        assertEquals(GameRuleException.Code.COMPLETED, e.code());
    }

    @Test
    void restartClearsProgressAndCounters() {
        Fixture f = new Fixture("easy-1");
        f.session.move(Direction.SOUTH);
        f.session.hint();
        f.advanceMillis(5_000);
        f.session.restart();

        assertEquals(0, f.session.moves());
        assertEquals(0, f.session.hintsUsed());
        assertEquals(0, f.session.elapsedMillis());
        assertEquals(f.session.puzzle().initialState(), f.session.state());
    }

    @Test
    void pauseStopsTheTimerAndBlocksMoves() {
        Fixture f = new Fixture("easy-1");
        f.advanceMillis(10_000);
        f.session.setPaused(true);
        f.advanceMillis(60_000);
        assertEquals(10_000, f.session.elapsedMillis(), "paused time must not count");

        GameRuleException e = assertThrows(GameRuleException.class, () -> f.session.move(Direction.SOUTH));
        assertEquals(GameRuleException.Code.PAUSED, e.code());

        f.session.setPaused(false);
        f.advanceMillis(5_000);
        assertEquals(15_000, f.session.elapsedMillis());
        assertTrue(f.session.move(Direction.SOUTH).moved());
    }

    @Test
    void moveOffBoardReportsEdgeAndChangesNothing() {
        Fixture f = new Fixture("easy-1");
        // easy-1 starts at row 1, col 0, so WEST is off the board.
        var before = f.session.state();
        GameSession.MoveResult r = f.session.move(Direction.WEST);
        assertFalse(r.moved());
        assertEquals("EDGE", r.reason());
        assertEquals(before, f.session.state());
        assertEquals(0, f.session.moves());
    }

    @Test
    void hintFollowsSolutionAndIsChargedOncePerPosition() {
        Fixture f = new Fixture("easy-1");
        GameSession.HintResult first = f.session.hint();
        assertEquals(f.session.puzzle().solution().get(0), first.direction());
        assertEquals(1, first.hintsUsed());

        GameSession.HintResult again = f.session.hint();
        assertEquals(1, again.hintsUsed(), "repeat hint on the same position must not cost another penalty");

        f.session.move(first.direction());
        GameSession.HintResult next = f.session.hint();
        assertEquals(f.session.puzzle().solution().get(1), next.direction());
        assertEquals(2, next.hintsUsed());
    }

    @Test
    void hintIsUnavailableOffTheSolutionPath() {
        Fixture f = new Fixture("easy-1");
        f.session.move(Direction.EAST); // not the first solution move (SOUTH)
        GameRuleException e = assertThrows(GameRuleException.class, f.session::hint);
        assertEquals(GameRuleException.Code.NO_HINT, e.code());
    }

    @Test
    void hintsReduceTheFinalScore() {
        Fixture f = new Fixture("easy-1");
        f.session.hint();
        playSolution(f.session);
        // Hint used, so: 100 + 30 (par) + 40 (time) - 15 = 155 (no-hint bonus lost, no penalty applied beyond one hint).
        assertEquals(155, f.session.score().total());
    }
}
