/**
 * Pure helpers for the Complexity Analysis section.
 *
 * Every formula here is the one stated in the backend's AlgorithmInfo and verified by ComplexityClaimsTest.
 * The functions only compare values the backend reported for a run. They never compute search results.
 *
 *   n = distinct states reachable within the depth limit D (visited count of an exhaustive run)
 *   D = the maxDepth limit used for the run
 */

/** Largest possible n for depth D: each level holds at most 4^k states, so n <= (4^(D+1) - 1) / 3. */
export function maxStatesWithinDepth(D: number): number {
  return (Math.pow(4, D + 1) - 1) / 3;
}

/** Bound on expansions for depth-first search: n * (min(D, n-1) + 1). */
export function depthFirstExpansionBound(n: number, D: number): number {
  return n * (Math.min(D, Math.max(0, n - 1)) + 1);
}

export interface BoundCheck {
  id: string;
  label: string;
  formula: string;
  lhs: number;
  rhs: number;
  holds: boolean;
}

export interface CheckableResult {
  algorithmId: string;
  visited: number;
  expanded: number;
  generated: number;
}

/**
 * The inequalities the analysis predicts for one run. A failed check would mean the implementation
 * disagrees with the analysis, so each one is shown to the user next to the measured numbers.
 */
export function boundChecks(result: CheckableResult, D: number): BoundCheck[] {
  const n = result.visited;
  const isDepthFirst = result.algorithmId === 'backtracking' || result.algorithmId === 'branch-and-bound';
  const checks: BoundCheck[] = [];

  checks.push({
    id: 'fanout',
    label: 'Each expansion creates at most four children',
    formula: 'generated ≤ 4 × expanded',
    lhs: result.generated,
    rhs: 4 * result.expanded,
    holds: result.generated <= 4 * result.expanded,
  });

  if (isDepthFirst) {
    const bound = depthFirstExpansionBound(n, D);
    checks.push({
      id: 'repeat',
      label: 'Each state is re-expanded at most min(D, n−1) + 1 times',
      formula: 'expanded ≤ n · (min(D, n−1) + 1)',
      lhs: result.expanded,
      rhs: bound,
      holds: result.expanded <= bound,
    });
  } else {
    checks.push({
      id: 'once',
      label: 'Breadth-first search expands each visited state once',
      formula: 'expanded ≤ n',
      lhs: result.expanded,
      rhs: n,
      holds: result.expanded <= n,
    });
  }

  const cap = maxStatesWithinDepth(D);
  checks.push({
    id: 'cap',
    label: 'The reachable count respects the four-way branching sum',
    formula: 'n ≤ (4^(D+1) − 1) / 3',
    lhs: n,
    rhs: cap,
    holds: n <= cap,
  });
  return checks;
}

/** Formats large counts with thin separators, or in scientific notation when they are too large to read. */
export function formatBig(x: number): string {
  if (!Number.isFinite(x)) return '∞';
  if (x >= 1e12) return x.toExponential(2);
  return Math.round(x).toLocaleString('en-US');
}
