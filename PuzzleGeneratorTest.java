package com.cubeverse.puzzles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.cubeverse.engine.GameEngine;
import com.cubeverse.engine.GameState;
import org.junit.jupiter.api.Test;

class PuzzleGeneratorTest {

    @Test
    void generatedPuzzlesAreSolvableByConstruction() {
        for (long seed = 1; seed <= 60; seed++) {
            int steps = 6 + (int) (seed % 15);
            PuzzleDefinition p = PuzzleGenerator.generate("g" + seed, "g", Difficulty.MEDIUM, 4, 4, steps, seed);
            // The constructor already replays the solution; check the outcome explicitly as well.
            GameState s = p.initialState();
            for (var d : p.solution()) {
                s = GameEngine.move(s, d).orElseThrow();
            }
            assertTrue(GameEngine.isSolved(s), "seed " + seed);
            assertEquals(steps, p.parMoves(), "solution length equals the number of backward steps, seed " + seed);
        }
    }

    @Test
    void generationIsDeterministicForASeed() {
        PuzzleDefinition a = PuzzleGenerator.generate("a", "a", Difficulty.HARD, 4, 4, 14, 999L);
        PuzzleDefinition b = PuzzleGenerator.generate("b", "b", Difficulty.HARD, 4, 4, 14, 999L);
        assertEquals(a.solutionLetters(), b.solutionLetters());
        assertEquals(a.cubeRow(), b.cubeRow());
        assertEquals(a.cubeCol(), b.cubeCol());
    }

    @Test
    void everyGeneratedPuzzleHasSixBlueSquares() {
        for (long seed = 100; seed < 130; seed++) {
            PuzzleDefinition p = PuzzleGenerator.generate("p", "p", Difficulty.EASY, 5, 5, 10, seed);
            assertEquals(PuzzleDefinition.BLUE_SQUARES, p.blueCells().length);
        }
    }

    @Test
    void rejectsNonPositiveStepCount() {
        assertThrows(IllegalArgumentException.class,
                () -> PuzzleGenerator.generate("x", "x", Difficulty.EASY, 4, 4, 0, 1L));
    }
}
