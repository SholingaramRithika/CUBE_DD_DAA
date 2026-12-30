package com.cubeverse.model;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.cubeverse.engine.GameEngine;
import com.cubeverse.engine.GameState;
import java.util.Optional;
import java.util.Random;
import org.junit.jupiter.api.Test;

/**
 * Verifies the orientation permutation tables independently of the table itself.
 *
 * The cube is tracked as a 3x3 rotation matrix in a fixed world frame (x = east, y = north, z = up).
 * Each physical face has a fixed normal, and each roll is a 90 degree rotation about a world axis.
 * After any sequence of rolls, the slot of a face must equal the slot whose normal matches the
 * rotated normal. The permutation tables must agree with this reference at every step.
 */
class CubeOrientationTest {

    /** Normal vector of each slot in the world frame, indexed by Slot ordinal. */
    private static final int[][] SLOT_NORMAL = {
        {0, 0, 1},   // TOP
        {0, 0, -1},  // BOTTOM
        {0, 1, 0},   // NORTH
        {0, -1, 0},  // SOUTH
        {1, 0, 0},   // EAST
        {-1, 0, 0}   // WEST
    };

    private static final int[][] R_NORTH = {{1, 0, 0}, {0, 0, 1}, {0, -1, 0}};   // rotation about x by -90
    private static final int[][] R_SOUTH = {{1, 0, 0}, {0, 0, -1}, {0, 1, 0}};   // rotation about x by +90
    private static final int[][] R_EAST = {{0, 0, 1}, {0, 1, 0}, {-1, 0, 0}};    // rotation about y by +90
    private static final int[][] R_WEST = {{0, 0, -1}, {0, 1, 0}, {1, 0, 0}};    // rotation about y by -90

    private static int[][] rotationFor(Direction d) {
        return switch (d) {
            case NORTH -> R_NORTH;
            case SOUTH -> R_SOUTH;
            case WEST -> R_WEST;
            case EAST -> R_EAST;
        };
    }

    private static int[][] multiply(int[][] a, int[][] b) {
        int[][] out = new int[3][3];
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                for (int k = 0; k < 3; k++) {
                    out[i][j] += a[i][k] * b[k][j];
                }
            }
        }
        return out;
    }

    private static int[] apply(int[][] m, int[] v) {
        int[] out = new int[3];
        for (int i = 0; i < 3; i++) {
            for (int k = 0; k < 3; k++) {
                out[i] += m[i][k] * v[k];
            }
        }
        return out;
    }

    private static int slotWithNormal(int[] n) {
        for (int s = 0; s < 6; s++) {
            if (java.util.Arrays.equals(SLOT_NORMAL[s], n)) {
                return s;
            }
        }
        throw new AssertionError("rotated normal is not a face normal: " + java.util.Arrays.toString(n));
    }

    /** Asserts the engine's slotOfFace agrees with the matrix reference for every face. */
    private static void assertMatchesReference(GameState s, int[][] orientation) {
        int[] engine = s.slotOfFace();
        for (int face = 0; face < 6; face++) {
            // Face f starts in slot f, so its initial normal is SLOT_NORMAL[f].
            int expected = slotWithNormal(apply(orientation, SLOT_NORMAL[face]));
            assertEquals(expected, engine[face], "face " + face + " in wrong slot");
        }
    }

    @Test
    void everyRollTableIsAPermutation() {
        for (Direction d : Direction.values()) {
            int[] image = new int[6];
            for (int slot = 0; slot < 6; slot++) {
                image[slot] = CubeOrientation.roll(d, slot);
            }
            assertTrue(CubeOrientation.isPermutation(image), d + " roll is not a permutation");
        }
    }

    @Test
    void inverseTablesUndoForwardTables() {
        for (Direction d : Direction.values()) {
            for (int slot = 0; slot < 6; slot++) {
                assertEquals(slot, CubeOrientation.inverseRoll(d, CubeOrientation.roll(d, slot)));
                assertEquals(slot, CubeOrientation.roll(d, CubeOrientation.inverseRoll(d, slot)));
            }
        }
    }

    @Test
    void referenceRotationMatricesAreProper() {
        // A rotation has determinant +1 and is orthogonal. Check each roll matrix maps the
        // slot normals onto slot normals, i.e. the matrices are valid cube symmetries.
        for (Direction d : Direction.values()) {
            int[][] m = rotationFor(d);
            for (int s = 0; s < 6; s++) {
                slotWithNormal(apply(m, SLOT_NORMAL[s]));
            }
            int det = m[0][0] * (m[1][1] * m[2][2] - m[1][2] * m[2][1])
                    - m[0][1] * (m[1][0] * m[2][2] - m[1][2] * m[2][0])
                    + m[0][2] * (m[1][0] * m[2][1] - m[1][1] * m[2][0]);
            assertEquals(1, det, "rotation for " + d + " must have determinant 1");
        }
    }

    @Test
    void rollTablesAgreeWithReferenceForEachSingleMove() {
        for (Direction d : Direction.values()) {
            for (int slot = 0; slot < 6; slot++) {
                int viaMatrix = slotWithNormal(apply(rotationFor(d), SLOT_NORMAL[slot]));
                assertEquals(viaMatrix, CubeOrientation.roll(d, slot), d + " from slot " + slot);
            }
        }
    }

    @Test
    void fourRollsInOneDirectionRestoreOrientation() {
        for (Direction d : Direction.values()) {
            int[] slots = CubeOrientation.identity();
            for (int i = 0; i < 4; i++) {
                for (int f = 0; f < 6; f++) {
                    slots[f] = CubeOrientation.roll(d, slots[f]);
                }
            }
            assertArrayEquals(CubeOrientation.identity(), slots, "four " + d + " rolls");
        }
    }

    @Test
    void rollThenReverseRestoresOrientation() {
        for (Direction d : Direction.values()) {
            int[] slots = CubeOrientation.identity();
            for (int f = 0; f < 6; f++) {
                slots[f] = CubeOrientation.roll(d.opposite(), CubeOrientation.roll(d, slots[f]));
            }
            assertArrayEquals(CubeOrientation.identity(), slots, d + " then " + d.opposite());
        }
    }

    @Test
    void engineOrientationMatchesMatrixReferenceAcrossRandomWalks() {
        Random rnd = new Random(20260624L);
        for (int walk = 0; walk < 50; walk++) {
            GameState s = new GameState(40, 40, 20, 20, CubeOrientation.identity(),
                    new boolean[6], new boolean[1600]);
            int[][] orientation = {{1, 0, 0}, {0, 1, 0}, {0, 0, 1}};
            for (int step = 0; step < 200; step++) {
                Direction d = Direction.values()[rnd.nextInt(4)];
                Optional<GameState> next = GameEngine.move(s, d);
                if (next.isEmpty()) {
                    continue; // blocked by the edge: no roll, no orientation change
                }
                s = next.get();
                orientation = multiply(rotationFor(d), orientation);
                assertMatchesReference(s, orientation);
            }
        }
    }

    @Test
    void sequenceWithReversalStaysConsistent() {
        // A deliberate path: east, north, west, south returns to the start cell with a known orientation.
        GameState s = new GameState(3, 3, 1, 1, CubeOrientation.identity(), new boolean[6], new boolean[9]);
        int[][] orientation = {{1, 0, 0}, {0, 1, 0}, {0, 0, 1}};
        for (Direction d : new Direction[]{Direction.EAST, Direction.NORTH, Direction.WEST, Direction.SOUTH}) {
            s = GameEngine.move(s, d).orElseThrow();
            orientation = multiply(rotationFor(d), orientation);
            assertMatchesReference(s, orientation);
        }
        assertEquals(1, s.cubeRow());
        assertEquals(1, s.cubeCol());
    }
}
