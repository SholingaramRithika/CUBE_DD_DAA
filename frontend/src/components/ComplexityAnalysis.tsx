import { useState } from 'react';
import type { AlgorithmInfo, LabResult, SearchLimitsInput } from '../api/types';
import { boundChecks, formatBig, maxStatesWithinDepth } from '../complexity/analysis';

interface Props {
  algorithms: AlgorithmInfo[];
  result: LabResult | undefined;
  limits: SearchLimitsInput;
  /** Algorithm to open first (the one selected in the Lab). */
  initial: string;
}

const TITLE: Record<string, string> = {
  backtracking: 'Backtracking',
  'branch-and-bound': 'Branch and Bound',
  bfs: 'BFS (baseline)',
};

const ORDER = ['backtracking', 'branch-and-bound', 'bfs'];

/**
 * Complexity Analysis for the Algorithm Laboratory. Each algorithm has its own tab with time and space sections.
 * Formulas and text come from the Java backend. The measured panel uses the counters of the selected run.
 * Theoretical bounds and measured numbers are shown separately: a bound is not a prediction of runtime.
 */
export default function ComplexityAnalysis({ algorithms, result, limits, initial }: Props) {
  const [tab, setTab] = useState<string>(ORDER.includes(initial) ? initial : 'backtracking');
  const D = limits.maxDepth;
  const info = algorithms.find((a) => a.id === tab);
  const detail = info?.details ?? null;
  const ordered = ORDER.map((id) => algorithms.find((a) => a.id === id)).filter((a): a is AlgorithmInfo => Boolean(a));

  return (
    <section className="panel complexity-section" aria-labelledby="complexity-title">
      <h2 id="complexity-title">Complexity Analysis</h2>

      <div className="definition-grid">
        <div className="definition">
          <span className="symbol">n</span>
          <p><b>Distinct reachable states</b> within the depth limit: the vertices of the search graph. A state is one full configuration (cube cell, orientation, face colours, tile colours). <b>n is not the grid size.</b></p>
        </div>
        <div className="definition">
          <span className="symbol">N</span>
          <p><b>Search-tree nodes created</b> by the algorithm (one per generated child). N can be larger than n, because a state can appear on several paths.</p>
        </div>
        <div className="definition">
          <span className="symbol">b, d</span>
          <p><b>Branching factor</b> b ≤ 4 (four rolls per state). <b>Depth limit</b> d = D = {D} for this run.</p>
        </div>
        <div className="definition">
          <span className="symbol">B</span>
          <p><b>Board cells</b>. Copying or hashing one state costs O(B). B is fixed for a puzzle, so it is a constant factor.</p>
        </div>
      </div>

      <h3>Comparison table (theoretical)</h3>
      <div className="table-scroll">
        <table className="trace complexity-table">
          <thead>
            <tr><th>Algorithm</th><th>Worst-case time (in n)</th><th>Space (in n)</th><th>What it means</th></tr>
          </thead>
          <tbody>
            {ordered.map((a) => (
              <tr key={a.id}>
                <td>{TITLE[a.id] ?? a.name}</td>
                <td><code className="formula">{a.timeFormula}</code></td>
                <td><code className="formula">{a.spaceFormula}</code></td>
                <td className="plain">{a.beginner}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      <h3>Per-algorithm analysis</h3>
      <div className="analysis-tabs" role="tablist" aria-label="Algorithm analysis">
        {ordered.map((a) => (
          <button
            key={a.id}
            role="tab"
            aria-selected={tab === a.id}
            className={tab === a.id ? 'tab active' : 'tab'}
            onClick={() => setTab(a.id)}
          >
            {TITLE[a.id] ?? a.name}
          </button>
        ))}
      </div>

      {!detail || !info ? (
        <p className="muted small">The analysis for this algorithm is not available from the backend.</p>
      ) : (
        <div className="analysis-body" role="tabpanel">
          <p className="small muted">{detail.notation}</p>

          <div className="analysis-two">
            <div className="theory-block">
              <h4>1. Time complexity</h4>
              <p className="formula-block"><code className="formula big">{detail.timeFormula}</code></p>
              <ol className="plain steps-list">
                {detail.timeSteps.map((t, i) => <li key={i}>{t.replace(/^\d+\.\s*/, '')}</li>)}
              </ol>
              <dl className="case-list">
                <dt>Best case</dt><dd>{detail.bestCase}</dd>
                <dt>Average case</dt><dd>{detail.averageCase}</dd>
                <dt>Worst case</dt><dd>{detail.worstCase}</dd>
              </dl>
            </div>

            <div className="theory-block">
              <h4>2. Space complexity</h4>
              <p className="formula-block"><code className="formula big">{detail.spaceFormula}</code></p>
              <ol className="plain steps-list">
                {detail.spaceSteps.map((t, i) => <li key={i}>{t.replace(/^\d+\.\s*/, '')}</li>)}
              </ol>
            </div>
          </div>

          <div className="analysis-two">
            <div className="theory-block">
              <h4>3. Small illustrative example</h4>
              <p className="plain">{detail.example}</p>
              <p className="small muted">Hand-worked on a small graph to show the mechanism. It is not a measured run.</p>
            </div>
            <div className="theory-block">
              <h4>4. Practical optimisations in the code</h4>
              <ul className="plain">
                {detail.optimizations.map((o, i) => <li key={i}>{o}</li>)}
              </ul>
              <p className="small"><b>Optimality:</b> {info.optimality}</p>
            </div>
          </div>
        </div>
      )}

      <h3>Theoretical note</h3>
      <p className="plain small">
        Why the depth-first bounds are not written as plain O(n): a depth-first search can reach a state again by a
        longer route, and it must expand that state again when a shorter route arrives. The bound limits how often this
        can happen (at most min(D, n−1)+1 times), but it does not remove the repetition. For this limit D = {D}, the largest
        possible reachable count is (4^(D+1) − 1)/3 = {formatBig(maxStatesWithinDepth(D))}.
      </p>

      <h3>Experimental performance (this run only)</h3>
      {!result ? (
        <p className="muted small">Run an algorithm above to see its measured figures and whether they agree with the analysis.</p>
      ) : (
        <>
          <p className="small">
            Measured for <b>{result.algorithmName}</b>, depth limit D = {D}. Runtime depends on the machine and Java warm-up.
            The counts are the more reliable comparison, and they are not Big-O values.
          </p>
          <div className="table-scroll">
            <table className="trace compare">
              <thead>
                <tr>
                  <th>Status</th><th>Runtime (ms)</th><th>Generated (N−1)</th><th>Expanded</th>
                  <th>Visited (n observed)</th><th>Pruned</th><th>Peak frontier</th><th>Solution length</th><th>Memory (modelled)</th>
                </tr>
              </thead>
              <tbody>
                <tr>
                  <td>{result.status.replace(/_/g, ' ').toLowerCase()}</td>
                  <td>{result.executionMillis.toFixed(1)}</td>
                  <td>{formatBig(result.generated)}</td>
                  <td>{formatBig(result.expanded)}</td>
                  <td>{formatBig(result.visited)}</td>
                  <td>{result.algorithmId === 'backtracking' ? '0 (no bound)' : formatBig(result.pruned)}</td>
                  <td>{formatBig(result.peakFrontier)}</td>
                  <td>{result.solutionLength >= 0 ? result.solutionLength : '—'}</td>
                  <td>{(result.memoryEstimateBytes / 1024).toFixed(1)} KiB</td>
                </tr>
              </tbody>
            </table>
          </div>
          <p className="small muted">
            Expansions per visited state: <b>{(result.expanded / Math.max(1, result.visited)).toFixed(2)}</b>.
            Peak frontier is the DFS stack depth for the depth-first methods and the queue length for BFS.
          </p>
          <h4>Checks against the analysis</h4>
          <ul className="checks">
            {boundChecks(result, D).map((c) => (
              <li key={c.id} className={c.holds ? 'check ok' : 'check fail'}>
                <span className="badge-check">{c.holds ? '✓' : '✗'}</span>
                <span>{c.label}: <code className="formula">{c.formula}</code> with {formatBig(c.lhs)} ≤ {formatBig(c.rhs)}</span>
              </li>
            ))}
          </ul>
        </>
      )}
    </section>
  );
}
