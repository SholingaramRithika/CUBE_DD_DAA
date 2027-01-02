import { describe, expect, it } from 'vitest';
import type { Dir } from '../api/types';
import { cellCentre, easeInOutCubic, rollAxis, rollPivot, rollTargetAngle, rotatePoint } from '../game/rollMath';

const DIRS: Dir[] = ['NORTH', 'SOUTH', 'EAST', 'WEST'];
const DELTA: Record<Dir, [number, number]> = {
  NORTH: [-1, 0],
  SOUTH: [1, 0],
  EAST: [0, 1],
  WEST: [0, -1],
};

function close(a: number[], b: number[]) {
  expect(a.length).toBe(b.length);
  a.forEach((v, i) => expect(v).toBeCloseTo(b[i], 9));
}

describe('roll animation geometry', () => {
  it.each(DIRS)('%s: rotating the cube centre by a full roll lands on the next cell', (dir) => {
    const row = 2;
    const col = 1;
    const pivot = rollPivot(dir, row, col);
    const centreRelative = [
      cellCentre(row, col)[0] - pivot[0],
      cellCentre(row, col)[1] - pivot[1],
      cellCentre(row, col)[2] - pivot[2],
    ] as [number, number, number];

    const rotated = rotatePoint(centreRelative, rollAxis(dir), rollTargetAngle(dir));
    const landed = [pivot[0] + rotated[0], pivot[1] + rotated[1], pivot[2] + rotated[2]];

    const [dr, dc] = DELTA[dir];
    close(landed, cellCentre(row + dr, col + dc));
  });

  it.each(DIRS)('%s: the pivot lies on the ground edge in the direction of travel', (dir) => {
    const [dr, dc] = DELTA[dir];
    const pivot = rollPivot(dir, 0, 0);
    expect(pivot[1]).toBe(0);
    expect(pivot[0]).toBeCloseTo(dc * 0.5, 9);
    expect(pivot[2]).toBeCloseTo(dr * 0.5, 9);
  });

  it('uses the x axis for north/south and the z axis for east/west', () => {
    expect(rollAxis('NORTH')).toBe('x');
    expect(rollAxis('SOUTH')).toBe('x');
    expect(rollAxis('EAST')).toBe('z');
    expect(rollAxis('WEST')).toBe('z');
  });

  it('rotatePoint preserves distance from the axis', () => {
    const p: [number, number, number] = [0.3, 0.7, -0.4];
    const q = rotatePoint(p, 'x', 1.1);
    expect(Math.hypot(q[1], q[2])).toBeCloseTo(Math.hypot(p[1], p[2]), 9);
    expect(q[0]).toBeCloseTo(p[0], 9);
  });

  it('easing starts at 0 and ends at 1', () => {
    expect(easeInOutCubic(0)).toBe(0);
    expect(easeInOutCubic(1)).toBe(1);
    expect(easeInOutCubic(0.5)).toBeCloseTo(0.5, 9);
  });
});
