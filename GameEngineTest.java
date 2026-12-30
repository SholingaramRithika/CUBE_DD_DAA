package com.cubeverse.engine;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.cubeverse.model.CubeOrientation;
import com.cubeverse.model.Direction;
import com.cubeverse.model.Slot;
import java.util.HashSet;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

class GameEngineTest {

    /** Cube at (1,1) on a 3x3 board, all faces white, one blue tile at the given cell. */
    private static GameState startWithBlueAt(int row, int col) {
        boolean[] board = new boolean[9];
        board[row * 3 + col] = true;
        return new GameState(3, 3, 1, 1, CubeOrientation.identity(), new boolean[6], board);
    }

    @Test
    void rollingEastMovesCubeOneCellAndSwapsContactFace() {
        GameState s = startWithBlueAt(1, 2);
        GameState next = GameEngine.move(s, Direction.EAST).orElseThrow();

        assertEquals(1, next.cubeRow());
        assertEquals(2, next.cubeCol());
        // EAST face was white and touched a blue tile: the face picks up the blue, the tile is cleared.
        assertTrue(next.faceBlue()[CubeOrientation.identity()[Slot.EAST.ordinal()]]);
        assertFalse(next.boardBlueAt(1, 2));
        assertEquals(0, next.boardBlueCount());
    }

    @Test
    void touchingFaceIsTheOneOnTheSideOfTravel() {
        for (Direction d : Direction.values()) {
            int r = 1 + d.dRow, c = 1 + d.dCol;
            GameState s = startWithBlueAt(r, c);
            GameState next = GameEngine.move(s, d).orElseThrow();
            int landing = next.faceAtSlot(Slot.BOTTOM);
            assertTrue(next.faceBlue()[landing], d + ": the face that landed must now be blue");
            assertEquals(0, next.boardBlueCount(), d + ": blue tile must be picked up");
        }
    }

    @Test
    void blueFaceRolledOntoWhiteTilePutsBlueDown() {
        // Cube at (1,1) with its NORTH face blue. Rolling NORTH onto a white tile puts the blue down.
        boolean[] faces = new boolean[6];
        faces[Slot.NORTH.ordinal()] = true; // identity orientation: face NORTH sits in slot NORTH
        GameState s = new GameState(3, 3, 1, 1, CubeOrientation.identity(), faces, new boolean[9]);

        GameState next = GameEngine.move(s, Direction.NORTH).orElseThrow();

        assertTrue(next.boardBlueAt(0, 1), "the white tile must become blue");
        assertEquals(1, next.boardBlueCount());
        assertEquals(0, next.cubeBlueCount(), "the blue face must be put down");
    }

    @Test
    void blueCountIsConservedAcrossRandomWalks() {
        Random rnd = new Random(42);
        GameState s = startWithBlueAt(0, 0);
        int total = s.boardBlueCount() + s.cubeBlueCount();
        for (int i = 0; i < 2000; i++) {
            Optional<GameState> next = GameEngine.move(s, Direction.values()[rnd.nextInt(4)]);
            if (next.isPresent()) {
                s = next.get();
            }
            assertEquals(total, s.boardBlueCount() + s.cubeBlueCount(), "blue squares must never be created or destroyed");
        }
    }

    @Test
    void moveOffBoardIsRejectedAndLeavesStateUnchanged() {
        GameState s = startWithBlueAt(0, 0);
        GameState corner = new GameState(3, 3, 0, 0, s.slotOfFace(), s.faceBlue(), s.boardBlue());
        assertTrue(GameEngine.move(corner, Direction.NORTH).isEmpty());
        assertTrue(GameEngine.move(corner, Direction.WEST).isEmpty());
        assertTrue(GameEngine.move(corner, Direction.SOUTH).isPresent());
        assertTrue(GameEngine.move(corner, Direction.EAST).isPresent());
    }

    @Test
    void inverseMoveIsExactPredecessorForEveryDirection() {
        Random rnd = new Random(7);
        for (int trial = 0; trial < 500; trial++) {
            boolean[] board = new boolean[16];
            boolean[] faces = new boolean[6];
            for (int i = 0; i < 16; i++) board[i] = rnd.nextBoolean();
            for (int i = 0; i < 6; i++) faces[i] = rnd.nextBoolean();
            int r = rnd.nextInt(4), c = rnd.nextInt(4);
            GameState s = new GameState(4, 4, r, c, CubeOrientation.identity(), faces, board);
            for (Direction d : Direction.values()) {
                int pr = r - d.dRow, pc = c - d.dCol;
                if (!s.isInside(pr, pc)) continue;
                GameState pred = GameEngine.inverseMove(s, d);
                assertEquals(s, GameEngine.move(pred, d).orElseThrow(),
                        "forward(inverse(s)) must equal s for " + d);
            }
        }
    }

    @Test
    void reverseOfMoveIsNotAnInvolutionSoUndoNeedsHistory() {
        // Moving back the other way does not restore the colours. This is why undo uses a history stack.
        GameState s = startWithBlueAt(1, 2);
        GameState there = GameEngine.move(s, Direction.EAST).orElseThrow();
        GameState back = GameEngine.move(there, Direction.WEST).orElseThrow();
        assertNotEquals(s, back);
    }

    @Test
    void solvedOnlyWhenBoardHasNoBlueTiles() {
        boolean[] faces = {true, true, true, true, true, true};
        GameState solved = new GameState(2, 2, 0, 0, CubeOrientation.identity(), faces, new boolean[4]);
        assertTrue(GameEngine.isSolved(solved));

        boolean[] board = {true, false, false, false};
        GameState notSolved = new GameState(2, 2, 0, 0, CubeOrientation.identity(), new boolean[6], board);
        assertFalse(GameEngine.isSolved(notSolved));
    }

    @Test
    void stateEqualityUsesEveryComponent() {
        GameState base = startWithBlueAt(0, 0);
        boolean[] faces = base.faceBlue();
        faces[3] = true;
        GameState differentFace = new GameState(3, 3, 1, 1, base.slotOfFace(), faces, base.boardBlue());
        GameState differentOrientation = new GameState(3, 3, 1, 1,
                GameEngine.move(base, Direction.EAST).orElseThrow().slotOfFace(), base.faceBlue(), base.boardBlue());
        GameState differentCell = new GameState(3, 3, 1, 0, base.slotOfFace(), base.faceBlue(), base.boardBlue());

        assertNotEquals(base, differentFace);
        assertNotEquals(base, differentOrientation);
        assertNotEquals(base, differentCell);
        assertEquals(base, startWithBlueAt(0, 0));
        assertEquals(base.hashCode(), startWithBlueAt(0, 0).hashCode());
    }

    @Test
    void rollingOverWhiteTilesAndBackRestoresTheStartState() {
        // No colour is exchanged when a white face meets a white tile, so E then W is an exact return.
        GameState s = startWithBlueAt(0, 0);
        GameState back = GameEngine.move(GameEngine.move(s, Direction.EAST).orElseThrow(), Direction.WEST).orElseThrow();
        assertEquals(s, back);
    }

    @Test
    void pickingUpBlueThenReturningIsADifferentStateFromStart() {
        // Blue at (1,2): rolling EAST picks it up, rolling WEST back lands on a white tile.
        GameState s = startWithBlueAt(1, 2);
        GameState picked = GameEngine.move(s, Direction.EAST).orElseThrow();
        GameState back = GameEngine.move(picked, Direction.WEST).orElseThrow();

        assertEquals(s.cubeRow(), back.cubeRow());
        assertEquals(s.cubeCol(), back.cubeCol());
        assertEquals(1, back.cubeBlueCount(), "the blue square stays on the cube after the return roll");
        assertEquals(0, back.boardBlueCount());
        assertNotEquals(s, back);
    }

    @Test
    void gettersReturnDefensiveCopies() {
        GameState s = startWithBlueAt(0, 0);
        s.boardBlue()[0] = false;
        assertTrue(s.boardBlueAt(0, 0), "mutating a returned board array must not change the state");
        s.faceBlue()[0] = true;
        assertEquals(0, s.cubeBlueCount());
        s.slotOfFace()[0] = 5;
        assertArrayEquals(CubeOrientation.identity(), s.slotOfFace());
    }

    @Test
    void faceAtSlotIsInverseOfSlotOfFace() {
        GameState s = GameEngine.move(startWithBlueAt(1, 2), Direction.EAST).orElseThrow();
        for (Slot slot : Slot.values()) {
            int face = s.faceAtSlot(slot);
            assertEquals(slot.ordinal(), s.slotOfFace()[face]);
        }
        assertEquals(6, s.slotBlue().length);
    }
}
