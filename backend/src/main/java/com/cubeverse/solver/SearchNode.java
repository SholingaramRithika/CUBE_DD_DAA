package com.cubeverse.solver;

import com.cubeverse.engine.GameState;
import com.cubeverse.model.CubeOrientation;
import com.cubeverse.model.Slot;
import java.util.ArrayList;
import java.util.List;

/**
 * A node in the state-space tree, captured from the real search. Holds the full state needed to
 * inspect it: cube cell, orientation (face to slot), face colours and blue tile indices.
 * parentId is -1 for the root. A state reached by two routes keeps the parent that first generated it.
 */
public record SearchNode(int id, int parentId, int depth, String move, int g, Integer h,
                         int cubeRow, int cubeCol, int[] slotOfFace, boolean[] faceBlue, int[] blueTiles) {

    public static SearchNode of(int id, int parentId, int depth, String move, GameState s, int g, Integer h) {
        List<Integer> blue = new ArrayList<>();
        boolean[] board = s.boardBlue();
        for (int i = 0; i < board.length; i++) {
            if (board[i]) blue.add(i);
        }
        int[] blueTiles = blue.stream().mapToInt(Integer::intValue).toArray();
        return new SearchNode(id, parentId, depth, move, g, h, s.cubeRow(), s.cubeCol(),
                s.slotOfFace(), s.faceBlue(), blueTiles);
    }

    /** Colour of the face in each slot, in Slot order, derived from the stored orientation. */
    public boolean[] slotBlue() {
        boolean[] out = new boolean[CubeOrientation.FACE_COUNT];
        for (int f = 0; f < CubeOrientation.FACE_COUNT; f++) {
            out[slotOfFace[f]] = faceBlue[f];
        }
        return out;
    }

    public static String slotName(int ordinal) {
        return Slot.values()[ordinal].name();
    }
}
