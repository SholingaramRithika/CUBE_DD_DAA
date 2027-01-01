package com.cubeverse.puzzles;

import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

/** A puzzle definition that is not valid must be rejected rather than silently accepted. */
class PuzzleDefinitionTest {

    private static PuzzleDefinition build(int rows, int cols, int cr, int cc, int[] blue, String solution) {
        return new PuzzleDefinition("t", "t", Difficulty.EASY, rows, cols, cr, cc, blue, solution);
    }

    @Test
    void rejectsWrongBlueSquareCount() {
        assertThrows(IllegalArgumentException.class, () -> build(4, 4, 1, 0, new int[]{2, 3, 5}, "SENENE"));
    }

    @Test
    void rejectsDuplicateBlueSquares() {
        assertThrows(IllegalArgumentException.class, () -> build(4, 4, 1, 0, new int[]{2, 2, 5, 6, 8, 9}, "SENENE"));
    }

    @Test
    void rejectsBlueSquareOffBoard() {
        assertThrows(IllegalArgumentException.class, () -> build(4, 4, 1, 0, new int[]{2, 3, 5, 6, 8, 99}, "SENENE"));
    }

    @Test
    void rejectsCubeOffBoard() {
        assertThrows(IllegalArgumentException.class, () -> build(4, 4, 4, 0, new int[]{2, 3, 5, 6, 8, 9}, "SENENE"));
    }

    @Test
    void rejectsBoardOutsideSupportedSize() {
        assertThrows(IllegalArgumentException.class, () -> build(1, 4, 0, 0, new int[]{0, 1, 2, 3, 4, 5}, "S"));
        assertThrows(IllegalArgumentException.class, () -> build(9, 9, 0, 0, new int[]{0, 1, 2, 3, 4, 5}, "S"));
    }

    @Test
    void rejectsSolutionThatLeavesTheBoard() {
        // Cube starts on the top row, so NORTH is illegal as the first move.
        assertThrows(IllegalArgumentException.class, () -> build(4, 4, 0, 0, new int[]{2, 3, 5, 6, 8, 9}, "N"));
    }

    @Test
    void rejectsSolutionThatDoesNotSolve() {
        assertThrows(IllegalArgumentException.class, () -> build(4, 4, 1, 0, new int[]{2, 3, 5, 6, 8, 9}, "SE"));
    }

    @Test
    void rejectsEmptySolution() {
        assertThrows(IllegalArgumentException.class, () -> build(4, 4, 1, 0, new int[]{2, 3, 5, 6, 8, 9}, ""));
    }

    @Test
    void rejectsUnknownMoveLetter() {
        assertThrows(IllegalArgumentException.class, () -> build(4, 4, 1, 0, new int[]{2, 3, 5, 6, 8, 9}, "SEX"));
    }
}
