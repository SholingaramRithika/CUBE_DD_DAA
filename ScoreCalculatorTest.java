package com.cubeverse.scoring;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.cubeverse.puzzles.Difficulty;
import com.cubeverse.puzzles.PuzzleDefinition;
import com.cubeverse.puzzles.PuzzleLibrary;
import org.junit.jupiter.api.Test;

class ScoreCalculatorTest {

    private static final ScoringRules R = ScoringRules.DEFAULT;
    private static final PuzzleDefinition EASY = PuzzleLibrary.find("easy-1").orElseThrow(); // par 6, target 60 s
    private static final PuzzleDefinition HARD = PuzzleLibrary.find("hard-1").orElseThrow();

    @Test
    void perfectEasyRunScoresAllBonuses() {
        // Completed in par moves, no hints, within target time: 100 + 50 + 30 + 40 = 220.
        ScoreBreakdown s = ScoreCalculator.compute(EASY, 6, 0, 30_000, true, R);
        assertEquals(220, s.total());
        assertTrue(s.completed());
    }

    @Test
    void hintAndExtraMovesRemoveBonusesAndApplyPenalty() {
        // 7 moves (over par), 90 s (over target), one hint: 100 - 15 = 85.
        ScoreBreakdown s = ScoreCalculator.compute(EASY, 7, 1, 90_000, true, R);
        assertEquals(85, s.total());
    }

    @Test
    void advancedPuzzleEarnsAdvancedBonus() {
        // HARD target is 240 s; completed in 200 s, par 15, no hints: 100+50+30+50+40 = 270.
        ScoreBreakdown s = ScoreCalculator.compute(HARD, 15, 0, 200_000, true, R);
        assertEquals(270, s.total());
    }

    @Test
    void projectedScoreExcludesCompletionPoints() {
        ScoreBreakdown projected = ScoreCalculator.compute(EASY, 0, 0, 0, false, R);
        assertEquals(70, projected.total(), "30 par + 40 time, no completion points yet");
        assertEquals(false, projected.completed());
    }

    @Test
    void scoreNeverGoesBelowZero() {
        ScoreBreakdown s = ScoreCalculator.compute(EASY, 99, 20, 999_999, true, R);
        assertEquals(0, s.total());
    }

    @Test
    void sameInputsGiveSameScore() {
        ScoreBreakdown a = ScoreCalculator.compute(EASY, 8, 2, 50_000, true, R);
        ScoreBreakdown b = ScoreCalculator.compute(EASY, 8, 2, 50_000, true, R);
        assertEquals(a, b);
    }

    @Test
    void difficultyTargetsAreConfigured() {
        assertEquals(60, Difficulty.EASY.targetSeconds());
        assertTrue(Difficulty.EXPERT.targetSeconds() > Difficulty.HARD.targetSeconds());
    }
}
