import type { Dir } from '../api/types';

/**
 * Geometry for the roll animation. World axes: x = column (east positive), y = up, z = row (south positive).
 *
 * A roll is a 90 degree rotation about the bottom edge in the direction of travel. The pivot is the
 * ground-level edge of the current cell, and the cube's centre moves from the old cell to the new one.
 * rollMath.test.ts checks that the rotated centre lands exactly on the target cell for every direction,
 * so the 3D motion always matches the logical move.
 */

export type Vec3 = [number, number, number];
export type Axis = 'x' | 'z';

export const ROLL_SECONDS = 0.28;

export function cellCentre(row: number, col: number): Vec3 {
  return [col, 0.5, row];
}

/** Ground-level pivot on the edge the cube tips over. */
export function rollPivot(dir: Dir, row: number, col: number): Vec3 {
  switch (dir) {
    case 'NORTH':
      return [col, 0, row - 0.5];
    case 'SOUTH':
      return [col, 0, row + 0.5];
    case 'WEST':
      return [col - 0.5, 0, row];
    case 'EAST':
      return [col + 0.5, 0, row];
  }
}

export function rollAxis(dir: Dir): Axis {
  return dir === 'NORTH' || dir === 'SOUTH' ? 'x' : 'z';
}

/** Rotation angle that completes one roll, in radians. Matches the right-hand rule used by three.js. */
export function rollTargetAngle(dir: Dir): number {
  return dir === 'NORTH' || dir === 'EAST' ? -Math.PI / 2 : Math.PI / 2;
}

/** Rotates p about the given world axis through the origin by angle radians (right-hand rule). */
export function rotatePoint(p: Vec3, axis: Axis, angle: number): Vec3 {
  const c = Math.cos(angle);
  const s = Math.sin(angle);
  const [x, y, z] = p;
  if (axis === 'x') {
    return [x, y * c - z * s, y * s + z * c];
  }
  return [x * c - y * s, x * s + y * c, z];
}

export function easeInOutCubic(t: number): number {
  return t < 0.5 ? 4 * t * t * t : 1 - Math.pow(-2 * t + 2, 3) / 2;
}
