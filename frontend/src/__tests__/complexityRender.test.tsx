import { describe, expect, it } from 'vitest';
import { renderToStaticMarkup } from 'react-dom/server';
import ComplexityAnalysis from '../components/ComplexityAnalysis';
import type { AlgorithmInfo, ComplexityDetails, LabResult } from '../api/types';

// Shaped like the backend's AlgorithmInfo (see BacktrackingSolver / BranchAndBoundSolver / BfsSolver).
function detail(id: string): ComplexityDetails {
  return {
    notation: 'n = distinct reachable states.', timeFormula: 'O(n)', timeSteps: ['1. Each state is processed once.'],
    bestCase: 'best', averageCase: 'avg', worstCase: 'worst', spaceFormula: 'O(n)', spaceSteps: ['1. Table of states.'],
    example: `example for ${id}`, optimizations: ['Visited check.'],
  };
}

const algorithms: AlgorithmInfo[] = [
  {
    id: 'backtracking', name: 'Backtracking', review: 'Review 1', paradigm: '', bestCase: '', averageCase: '',
    worstCase: '', space: '', optimality: 'Not optimal', summary: '',
    timeFormula: 'O(n · min(D, n))  ⊆  O(n²)', spaceFormula: 'O(n)',
    beginner: 'Tries a roll, then another, undoing when stuck.',
    analysis: 'Each expansion creates at most four children.\n\nA state is re-expanded only on a shorter path.',
    status: 'IMPLEMENTED',
    details: detail('backtracking'),
  },
  {
    id: 'branch-and-bound', name: 'Branch and Bound', review: 'Review 1', paradigm: '', bestCase: '', averageCase: '',
    worstCase: '', space: '', optimality: 'Optimal when complete', summary: '',
    timeFormula: 'O(n · min(D, n))  ⊆  O(n²)  (same as Backtracking)', spaceFormula: 'O(n)',
    beginner: 'Prunes branches that cannot beat the best solution.', analysis: 'Pruning keeps the proof.',
    status: 'IMPLEMENTED',
    details: detail('branch-and-bound'),
  },
  {
    id: 'bfs', name: 'Breadth-First Search (baseline)', review: 'Baseline', paradigm: '', bestCase: '', averageCase: '',
    worstCase: '', space: '', optimality: 'Optimal', summary: '',
    timeFormula: 'O(n + |E|)  with  |E| ≤ 4n,  so  O(n)', spaceFormula: 'O(n)',
    beginner: 'Explores in rings.', analysis: 'Each state is expanded once.', status: 'IMPLEMENTED', details: detail('bfs'),
  },
];

const bfsRun: LabResult = {
  algorithmId: 'bfs', algorithmName: 'Breadth-First Search (baseline)', status: 'NO_SOLUTION_WITHIN_DEPTH',
  solutionMoves: '', solutionLength: -1, provenOptimal: false, stopReason: null,
  generated: 3755, expanded: 2970, visited: 2970, pruned: 0, duplicates: 785, backtracks: 0, peakFrontier: 12,
  executionMillis: 21.9, memoryEstimateBytes: 653400, heapDeltaBytes: 0, solutionNodeIds: [],
};

describe('Complexity Analysis section', () => {
  it('defines n, shows the comparison table with the backend formulas, and says n is not the grid size', () => {
    const html = renderToStaticMarkup(
      <ComplexityAnalysis algorithms={algorithms} result={undefined} limits={{ maxStates: 1, maxMillis: 1, maxDepth: 8 }} initial="backtracking" />,
    );
    expect(html).toContain('Complexity Analysis');
    expect(html).toContain('Distinct reachable states');
    expect(html).toContain('n is not the grid size');
    expect(html).toContain('O(n · min(D, n))');
    expect(html).toContain('O(n + |E|)');
    expect(html).toContain('Time complexity');
    expect(html).toContain('Space complexity');
    expect(html).toContain('Small illustrative example');
    expect(html).toContain('Practical optimisations');
    expect(html).toContain('Experimental performance');
    expect(html).toContain('Backtracking');
    expect(html).toContain('Branch and Bound');
    expect(html).toContain('Run an algorithm above');
  });

  it('shows measured counts and passing checks for a real-shaped BFS run', () => {
    const html = renderToStaticMarkup(
      <ComplexityAnalysis algorithms={algorithms} result={bfsRun} limits={{ maxStates: 1, maxMillis: 1, maxDepth: 8 }} initial="bfs" />,
    );
    expect(html).toContain('2,970');
    expect(html).toContain('Checks against the analysis');
    expect(html).toContain('expands each visited state once');
    expect(html).toContain('check ok');
    expect(html).not.toContain('check fail');
    expect(html).toContain('Peak frontier');
    expect(html).toContain('Each state is processed once.');
  });
});
