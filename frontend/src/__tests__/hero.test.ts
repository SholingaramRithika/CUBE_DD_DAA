import { describe, expect, it } from 'vitest';
import { rockAngle } from '../components/HeroCube';

describe('hero cube rocking animation', () => {
  it('starts at rest and always stays between rest and the tipping angle', () => {
    expect(rockAngle(0)).toBeCloseTo(0, 9);
    for (let t = 0; t < 12; t += 0.037) {
      const a = rockAngle(t);
      expect(a).toBeLessThanOrEqual(1e-9);
      expect(a).toBeGreaterThanOrEqual(-Math.PI / 2 - 1e-9);
    }
  });

  it('reaches the tipping angle and returns to rest, repeating periodically', () => {
    let min = 0;
    for (let t = 0; t < 4.4; t += 0.01) min = Math.min(min, rockAngle(t));
    expect(min).toBeCloseTo(-Math.PI / 2, 3);
    expect(rockAngle(0.25)).toBeCloseTo(rockAngle(0.25 + 4.4), 9);
  });
});
