import { useEffect, useRef, useState } from 'react';
import { ApiError } from '../api/client';
import { labApi } from '../api/labClient';
import type { AlgorithmInfo, JobView, LabResult, SearchLimitsInput } from '../api/types';

/** Runs every Review 1 algorithm on the same puzzle with the same limits and shows measured and theoretical figures side by side. */
export default function ComparisonDashboard({ puzzleId, limits, algorithms }: {
  puzzleId: string;
  limits: SearchLimitsInput;
  algorithms: AlgorithmInfo[];
}) {
  const [job, setJob] = useState<JobView | null>(null);
  const [running, setRunning] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const alive = useRef(true);
  useEffect(() => () => { alive.current = false; }, []);

  async function compare() {
    setError(null);
    setRunning(true);
    setJob(null);
    try {
      let view = await labApi.compare(puzzleId, limits);
      const id = view.jobId;
      while (view.state !== 'DONE' && alive.current) {
        await new Promise((r) => setTimeout(r, 250));
        view = await labApi.job(id);
        if (alive.current) setJob(view);
      }
      if (alive.current) setJob(view);
    } catch (e) {
      if (alive.current) setError(e instanceof ApiError ? e.message : 'Comparison failed');
    } finally {
      if (alive.current) setRunning(false);
    }
  }

  const rows: LabResult[] = job?.comparison ?? [];
  const optimum = rows.filter((r) => r.status === 'SOLVED' && r.provenOptimal).map((r) => r.solutionLength);
  const bestKnown = optimum.length ? Math.min(...optimum) : null;

  return (
    <div className="panel dashboard">
      <div className="tree-header">
        <h3>Comparison dashboard</h3>
        <button className="primary" onClick={() => void compare()} disabled={running}>
          {running ? 'Comparing…' : 'Run all three on this puzzle'}
        </button>
      </div>
      <p className="small muted">
        Same puzzle and the same limits for each algorithm. Measured columns are observations from this run and depend on
        the machine and the instance. Complexity columns are theoretical and do not predict the timing shown.
      </p>
      {error && <div className="error" role="alert">{error}</div>}
      {rows.length > 0 && (
        <div className="trace-scroll">
          <table className="trace compare">
            <thead>
              <tr>
                <th>Algorithm</th><th>Status</th><th>Solution length</th><th>Optimal?</th>
                <th>Generated</th><th>Expanded</th><th>Visited</th><th>Pruned</th>
                <th>Time (ms)</th><th>Memory (modelled)</th>
              </tr>
            </thead>
            <tbody>
              {rows.map((r) => (
                <tr key={r.algorithmId}>
                  <td>{r.algorithmName}</td>
                  <td>{r.status.replace(/_/g, ' ').toLowerCase()}{r.stopReason ? ` (${r.stopReason.toLowerCase()})` : ''}</td>
                  <td>{r.solutionLength >= 0 ? r.solutionLength : '—'}{bestKnown !== null && r.solutionLength > bestKnown ? ' ↑' : ''}</td>
                  <td>{r.provenOptimal ? 'yes (proven)' : 'no'}</td>
                  <td>{r.generated}</td>
                  <td>{r.expanded}</td>
                  <td>{r.visited}</td>
                  <td>{r.pruned}</td>
                  <td>{r.executionMillis.toFixed(1)}</td>
                  <td>{(r.memoryEstimateBytes / 1024).toFixed(1)} KiB</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      {rows.length > 0 && (
        <table className="trace complexity-table">
          <thead><tr><th>Algorithm</th><th>Worst-case time (in n)</th><th>Space (in n)</th><th>Optimality</th></tr></thead>
          <tbody>
            {algorithms.map((a) => (
              <tr key={a.id}><td>{a.name}</td><td><code className="formula">{a.timeFormula}</code></td><td><code className="formula">{a.spaceFormula}</code></td><td>{a.optimality}</td></tr>
            ))}
          </tbody>
        </table>
      )}
    </div>
  );
}
