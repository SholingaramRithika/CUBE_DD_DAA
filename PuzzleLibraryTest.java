package com.cubeverse.puzzles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.cubeverse.engine.GameEngine;
import com.cubeverse.engine.GameState;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class PuzzleLibraryTest {

    @Test
    void libraryContainsEveryDifficultyBand() {
        Set<Difficulty> seen = new HashSet<>();
        for (PuzzleDefinition p : PuzzleLibrary.all()) seen.add(p.difficulty());
        assertEquals(Set.of(Difficulty.values()), seen);
    }

    @Test
    void presetIdsAreUnique() {
        Set<String> ids = new HashSet<>();
        for (PuzzleDefinition p : PuzzleLibrary.all()) {
            assertTrue(ids.add(p.id()), "duplicate id " + p.id());
        }
        assertEquals(PuzzleLibrary.all().size(), ids.size());
    }

    @Test
    void everyPresetReplaysToTheSolvedState() {
        for (PuzzleDefinition p : PuzzleLibrary.all()) {
            GameState s = p.initialState();
            for (var d : p.solution()) {
                s = GameEngine.move(s, d).orElseThrow(() -> new AssertionError(p.id() + " leaves the board"));
            }
            assertTrue(GameEngine.isSolved(s), p.id() + " does not reach the solved state");
            assertEquals(0, s.boardBlueCount(), p.id());
        }
    }

    @Test
    void everyPresetHasSixBlueSquaresAndNoBlueCubeFaces() {
        for (PuzzleDefinition p : PuzzleLibrary.all()) {
            GameState s = p.initialState();
            assertEquals(6, s.boardBlueCount(), p.id() + " blue squares");
            assertEquals(0, s.cubeBlueCount(), p.id() + " cube must start with no blue faces");
        }
    }

    @Test
    void solutionStatesStartAtInitialStateAndEndSolved() {
        for (PuzzleDefinition p : PuzzleLibrary.all()) {
            var path = p.solutionStates();
            assertEquals(p.initialState(), path.get(0));
            assertTrue(GameEngine.isSolved(path.get(path.size() - 1)));
            assertEquals(p.parMoves() + 1, path.size());
        }
    }

    @Test
    void findReturnsPresetOrEmpty() {
        assertTrue(PuzzleLibrary.find("easy-1").isPresent());
        assertFalse(PuzzleLibrary.find("nope").isPresent());
        assertEquals("easy-1", PuzzleLibrary.defaultPuzzle().id());
    }
}
