package com.cubeverse.api;

import static com.cubeverse.api.Json.object;

import com.cubeverse.engine.GameEngine;
import com.cubeverse.engine.GameState;
import com.cubeverse.model.Direction;
import com.cubeverse.puzzles.PuzzleDefinition;
import com.cubeverse.scoring.ScoreBreakdown;
import com.cubeverse.scoring.ScoreLine;
import com.cubeverse.session.GameSession;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Converts domain objects into the JSON views the frontend renders. Contains no rule logic.
 *
 * slotBlue is ordered TOP, BOTTOM, NORTH, SOUTH, EAST, WEST, so the frontend can colour each
 * cube face without performing any orientation mathematics itself.
 */
public final class GameJson {

    private GameJson() {
    }

    public static Map<String, Object> puzzleSummary(PuzzleDefinition p) {
        return object(
                "id", p.id(),
                "title", p.title(),
                "difficulty", p.difficulty().name(),
                "rows", p.rows(),
                "cols", p.cols(),
                "blueSquares", p.blueCells().length,
                "parMoves", p.parMoves(),
                "targetSeconds", p.difficulty().targetSeconds());
    }

    public static Map<String, Object> session(GameSession s) {
        GameState st = s.state();
        ScoreBreakdown score = s.score();
        return object(
                "sessionId", s.id(),
                "puzzle", puzzleSummary(s.puzzle()),
                "rows", st.rows(),
                "cols", st.cols(),
                "cube", object("row", st.cubeRow(), "col", st.cubeCol()),
                "slotNames", List.of("TOP", "BOTTOM", "NORTH", "SOUTH", "EAST", "WEST"),
                "slotBlue", st.slotBlue(),
                "board", boardRows(st),
                "legalMoves", legalLetters(st),
                "moves", s.moves(),
                "hintsUsed", s.hintsUsed(),
                "elapsedMillis", s.elapsedMillis(),
                "paused", s.paused(),
                "solved", s.completed(),
                "canUndo", s.canUndo(),
                "lastMove", s.lastMove() == null ? null : s.lastMove().name(),
                "blueRemaining", st.boardBlueCount(),
                "score", scoreView(score));
    }

    private static List<List<Boolean>> boardRows(GameState st) {
        List<List<Boolean>> rows = new ArrayList<>();
        for (int r = 0; r < st.rows(); r++) {
            List<Boolean> row = new ArrayList<>();
            for (int c = 0; c < st.cols(); c++) {
                row.add(st.boardBlueAt(r, c));
            }
            rows.add(row);
        }
        return rows;
    }

    private static List<String> legalLetters(GameState st) {
        List<String> out = new ArrayList<>();
        for (Direction d : GameEngine.legalMoves(st)) {
            out.add(d.name());
        }
        return out;
    }

    public static Map<String, Object> scoreView(ScoreBreakdown score) {
        List<Map<String, Object>> lines = new ArrayList<>();
        for (ScoreLine line : score.lines()) {
            lines.add(object("label", line.label(), "points", line.points()));
        }
        return object("total", score.total(), "completed", score.completed(), "lines", lines);
    }
}
