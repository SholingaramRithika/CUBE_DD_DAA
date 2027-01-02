import { describe, expect, it } from 'vitest';
import { boundChecks, depthFirstExpansionBound, formatBig, maxStatesWithinDepth } from '../complexity/analysis';

describe('complexity formulas', () => {
  it('computes the branching-sum cap', () => {
    // D = 8: (4^9 - 1) / 3 = 87381
    expect(maxStatesWithinDepth(8)).toBe(87381);
    expect(maxStatesWithinDepth(0)).toBe(1);
  });

  it('computes the depth-first expansion bound with the path-length cap', () => {
    // n = 2970, D = 8: min(8, 2969) + 1 = 9, so 26730 (matches a measured medium-1 run)
    expect(depthFirstExpansionBound(2970, 8)).toBe(26730);
    // When n is tiny the path-length cap n-1 is the smaller term.
    expect(depthFirstExpansionBound(3, 30)).toBe(3 * 3);
  });
});

describe('bound checks on measured runs', () => {
  // Numbers measured on medium-1 with D = 8 (see ComplexityClaimsTest and the lab run).
  it('holds for a measured Backtracking run', () => {
    const checks = boundChecks({ algorithmId: 'backtracking', visited: 2970, expanded: 3045, generated: 3795 }, 8);
    expect(checks.every((c) => c.holds)).toBe(true);
  });

  it('holds for BFS, which expands every visited state once', () => {
    const checks = boundChecks({ algorithmId: 'bfs', visited: 2970, expanded: 2970, generated: 3755 }, 8);
    expect(checks.find((c) => c.id === 'once')!.holds).toBe(true);
    expect(checks.every((c) => c.holds)).toBe(true);
  });

  it('reports a violation when a count contradicts the analysis', () => {
    const checks = boundChecks({ algorithmId: 'bfs', visited: 10, expanded: 12, generated: 20 }, 3);
    expect(checks.find((c) => c.id === 'once')!.holds).toBe(false);
  });

  it('reports a fan-out violation', () => {
    const checks = boundChecks({ algorithmId: 'backtracking', visited: 100, expanded: 10, generated: 41 }, 5);
    expect(checks.find((c) => c.id === 'fanout')!.holds).toBe(false);
  });
});

describe('formatBig', () => {
  it('uses separators for normal counts and exponents for very large ones', () => {
    expect(formatBig(26730)).toBe('26,730');
    expect(formatBig(1.5e18)).toMatch(/e\+18$/);
    expect(formatBig(Infinity)).toBe('∞');
  });
});
