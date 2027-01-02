import { useEffect, useMemo, useRef, useState } from 'react';
import { ApiError } from '../api/client';
import { labApi } from '../api/labClient';
import type { AlgorithmInfo, JobView, LabEvent, LabResult, PuzzleSummary, SearchLimitsInput, StateView } from '../api/types';
import { explanationFor, stateAtStep } from '../lab/trace';
import BoardView from './BoardView';
import ComplexityAnalysis from './ComplexityAnalysis';
import StateTree from './StateTree';

export interface LabRequest {
  puzzleId?: string;
  algorithm?: string;
  autoRun?: boolean;
}

const SPEEDS = [
  { label: '0.5×', ms: 1000 },
  { label: '1×', ms: 500 },
  { label: '2×', ms: 250 },
  { label: '4×', ms: 120 },
  { label: '8×', ms: 60 },
];

const DEFAULT_LIMITS: SearchLimitsInput = { maxStates: 200000, maxMillis: 10000, maxDepth: 30 };

function errorText(e: unknown): string {
  return e instanceof ApiError ? e.message : 'Unexpected error. See the backend window for details.';
}

export default function AlgorithmLab({ request }: { request?: LabRequest }) {
  const [puzzles, setPuzzles] = useState<PuzzleSummary[]>([]);
  const [algorithms, setAlgorithms] = useState<AlgorithmInfo[]>([]);
  const [puzzleId, setPuzzleId] = useState(request?.puzzleId ?? 'easy-1');
  const [algorithm, setAlgorithm] = useState(request?.algorithm ?? 'branch-and-bound');
  const [limits, setLimits] = useState<SearchLimitsInput>(DEFAULT_LIMITS);
  const [job, setJob] = useState<JobView | null>(null);
  const [running, setRunning] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [step, setStep] = useState(0);
  const [playing, setPlaying] = useState(false);
  const [speed, setSpeed] = useState(1);
  const [depthFilter, setDepthFilter] = useState<number | null>(null);
  const [collapsed, setCollapsed] = useState<Set<number>>(new Set());
  const [selected, setSelected] = useState<number | null>(null);
  const [replay, setReplay] = useState(0);
  const [replayPlaying, setReplayPlaying] = useState(false);
  const alive = useRef(true);

  useEffect(() => {
    alive.current = true;
    (async () => {
      try {
        const [p, a] = await Promise.all([fetchPuzzles(), labApi.algorithms()]);
        if (!alive.current) return;
        setPuzzles(p);
        setAlgorithms(a.algorithms);
      } catch (e) {
        if (alive.current) setError(errorText(e));
      }
    })();
    return () => {
      alive.current = false;
    };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const result: LabResult | undefined = job?.result;
  const events: LabEvent[] = useMemo(() => result?.events ?? [], [result]);
  const nodes = useMemo(() => result?.nodes ?? [], [result]);
  const stepState = useMemo(() => stateAtStep(events, step), [events, step]);
  const total = events.length;
  const maxNodeDepth = useMemo(() => nodes.reduce((m, n) => Math.max(m, n.depth), 0), [nodes]);
  const solutionIds = useMemo(() => new Set(result?.solutionNodeIds ?? []), [result]);
  const info = algorithms.find((a) => a.id === algorithm);

  async function run(id = puzzleId, algo = algorithm) {
    setError(null);
    setPlaying(false);
    setJob(null);
    setSelected(null);
    setCollapsed(new Set());
    setStep(0);
    setReplay(0);
    setRunning(true);
    try {
      let view = await labApi.run(id, algo, limits);
      const jobId = view.jobId;
      while (view.state !== 'DONE' && alive.current) {
        await new Promise((r) => setTimeout(r, 200));
        view = await labApi.job(jobId);
        if (alive.current) setJob(view);
      }
      if (!alive.current) return;
      setJob(view);
      if (view.error) setError(view.error);
      setStep(view.result?.events?.length ?? 0);
    } catch (e) {
      if (alive.current) setError(errorText(e));
    } finally {
      if (alive.current) setRunning(false);
    }
  }

  // Requests from the Faculty Demo run once on mount.
  const autoRan = useRef(false);
  useEffect(() => {
    if (request?.autoRun && !autoRan.current) {
      autoRan.current = true;
      void run(request.puzzleId ?? puzzleId, request.algorithm ?? algorithm);
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  // Automatic playback through the recorded events.
  useEffect(() => {
    if (!playing) return;
    if (step >= total) {
      setPlaying(false);
      return;
    }
    const id = window.setTimeout(() => setStep((s) => Math.min(total, s + 1)), SPEEDS[speed].ms);
    return () => window.clearTimeout(id);
  }, [playing, step, total, speed]);

  // Solution replay through the states the backend recorded.
  useEffect(() => {
    if (!replayPlaying) return;
    const states = result?.solutionStates ?? [];
    if (replay >= states.length - 1) {
      setReplayPlaying(false);
      return;
    }
    const id = window.setTimeout(() => setReplay((r) => r + 1), 450);
    return () => window.clearTimeout(id);
  }, [replayPlaying, replay, result]);

  const selectedNode = nodes.find((n) => n.id === selected) ?? null;
  const tableWindow = events.slice(Math.max(0, step - 80), step);
  const replayStates: StateView[] = result?.solutionStates ?? [];

  return (
    <div className="lab">
      <section className="lab-controls panel">
        <h2>Algorithm Laboratory</h2>
        <p className="muted small">
          Every step, node and counter comes from a real execution on the Java backend. Nothing is simulated.
        </p>
        <label>Puzzle
          <select value={puzzleId} onChange={(e) => setPuzzleId(e.target.value)} disabled={running}>
            {puzzles.map((p) => (
              <option key={p.id} value={p.id}>{p.title} · {p.difficulty} · {p.rows}×{p.cols} · par {p.parMoves}</option>
            ))}
          </select>
        </label>
        <label>Algorithm
          <select value={algorithm} onChange={(e) => setAlgorithm(e.target.value)} disabled={running}>
            {algorithms.map((a) => (
              <option key={a.id} value={a.id}>{a.name} ({a.review})</option>
            ))}
          </select>
        </label>
        <div className="limits">
          <label>Max states
            <input type="number" value={limits.maxStates} min={1} max={2000000}
              onChange={(e) => setLimits({ ...limits, maxStates: Number(e.target.value) })} disabled={running} />
          </label>
          <label>Time (ms)
            <input type="number" value={limits.maxMillis} min={1} max={60000}
              onChange={(e) => setLimits({ ...limits, maxMillis: Number(e.target.value) })} disabled={running} />
          </label>
          <label>Max depth
            <input type="number" value={limits.maxDepth} min={1} max={40}
              onChange={(e) => setLimits({ ...limits, maxDepth: Number(e.target.value) })} disabled={running} />
          </label>
        </div>
        <div className="action-row">
          <button className="primary" onClick={() => void run()} disabled={running}>
            {running ? 'Running on backend…' : 'Run on backend'}
          </button>
          {running && job && (
            <button onClick={() => void labApi.cancel(job.jobId)}>Cancel</button>
          )}
        </div>
        {info && (
          <p className="small muted">
            Complexity of <b>{info.name}</b>: <code className="formula">{info.timeFormula}</code>. Full analysis at the bottom of this page.
          </p>
        )}
      </section>

      <section className="lab-main">
        {error && <div className="error" role="alert">{error}</div>}

        {result && (
          <div className="panel summary">
            <div className="cards">
              <div className="card-mini"><span>Status</span><b>{result.status.replace(/_/g, ' ')}</b></div>
              <div className="card-mini"><span>Solution length</span><b>{result.solutionLength >= 0 ? result.solutionLength : '—'}</b>
                <small>{result.provenOptimal ? 'proven optimal' : 'not proven optimal'}</small></div>
              <div className="card-mini"><span>Measured time</span><b>{result.executionMillis.toFixed(1)} ms</b></div>
              <div className="card-mini"><span>Generated / expanded</span><b>{result.generated} / {result.expanded}</b></div>
              <div className="card-mini"><span>Visited / pruned</span><b>{result.visited} / {result.pruned}</b></div>
              <div className="card-mini"><span>Memory (modelled)</span><b>{formatBytes(result.memoryEstimateBytes)}</b>
                <small>visited × 220 B</small></div>
            </div>
            {result.stopReason && <p className="warn">Stopped early: {result.stopReason.replace(/_/g, ' ').toLowerCase()}. The result is incomplete.</p>}
            {result.eventsTruncated && <p className="warn">Trace is capped at 20,000 events. Counters are exact; the timeline shows only the first part.</p>}
            {result.nodesTruncated && <p className="warn">Tree is capped at 5,000 nodes. The rest is counted but not drawn.</p>}
            {result.solutionMoves && <p className="small">Solution moves: <code>{result.solutionMoves}</code></p>}
          </div>
        )}

        <div className="panel stepper">
          <div className="action-row">
            <button onClick={() => { setPlaying(false); setStep(0); }} disabled={!total}>⏮ Reset</button>
            <button onClick={() => { setPlaying(false); setStep((s) => Math.max(0, s - 1)); }} disabled={!total || step === 0}>◀ Back</button>
            <button onClick={() => setPlaying((p) => !p)} disabled={!total || step >= total}>{playing ? '❚❚ Pause' : '▶ Play'}</button>
            <button onClick={() => { setPlaying(false); setStep((s) => Math.min(total, s + 1)); }} disabled={!total || step >= total}>Forward ▶</button>
            <button onClick={() => { setPlaying(false); setStep(total); }} disabled={!total}>End ⏭</button>
            <label className="inline">Speed
              <select value={speed} onChange={(e) => setSpeed(Number(e.target.value))}>
                {SPEEDS.map((s, i) => <option key={s.label} value={i}>{s.label}</option>)}
              </select>
            </label>
          </div>
          <input type="range" min={0} max={Math.max(0, total)} value={step}
            onChange={(e) => { setPlaying(false); setStep(Number(e.target.value)); }} disabled={!total} aria-label="Step" />
          <p className="small">Step {step} of {total}{stepState.last ? ` · ${stepState.last.type.replace(/_/g, ' ').toLowerCase()}` : ''}</p>
        </div>

        <div className="panel tree-panel">
          <div className="tree-header">
            <h3>State-space tree</h3>
            <label className="inline">Depth filter
              <select value={depthFilter ?? 'all'} onChange={(e) => setDepthFilter(e.target.value === 'all' ? null : Number(e.target.value))}>
                <option value="all">all depths</option>
                {Array.from({ length: maxNodeDepth + 1 }, (_, d) => (
                  <option key={d} value={d}>up to depth {d}</option>
                ))}
              </select>
            </label>
            <div className="legend small">
              <span className="dot" style={{ background: '#f5b942' }} /> active
              <span className="dot" style={{ background: '#2f7bff' }} /> expanded
              <span className="dot" style={{ background: '#e5484d' }} /> dead end
              <span className="dot" style={{ background: '#b48cff' }} /> pruned
              <span className="dot" style={{ background: '#3ddc97' }} /> goal / solution path
            </div>
          </div>
          <div className="tree-and-detail">
            <StateTree
              nodes={nodes}
              step={stepState}
              collapsed={collapsed}
              maxDepth={depthFilter}
              selected={selected}
              solutionIds={solutionIds}
              onSelect={setSelected}
              onToggle={(id) => setCollapsed((prev) => {
                const next = new Set(prev);
                if (next.has(id)) next.delete(id); else next.add(id);
                return next;
              })}
            />
            <aside className="node-detail">
              {selectedNode ? (
                <>
                  <h4>Node {selectedNode.id}</h4>
                  <table className="mini">
                    <tbody>
                      <tr><th>Parent</th><td>{selectedNode.parentId < 0 ? 'none (root)' : selectedNode.parentId}</td></tr>
                      <tr><th>Move</th><td>{selectedNode.move ?? '—'}</td></tr>
                      <tr><th>Depth / g</th><td>{selectedNode.depth} / {selectedNode.g}</td></tr>
                      <tr><th>Bound h</th><td>{selectedNode.h ?? '—'}</td></tr>
                      <tr><th>Status now</th><td>{stepState.statusById.get(selectedNode.id) ?? 'not reached yet'}</td></tr>
                      <tr><th>Cube cell</th><td>row {selectedNode.cube.row}, col {selectedNode.cube.col}</td></tr>
                      <tr><th>Blue tiles left</th><td>{selectedNode.blueTiles.length}</td></tr>
                    </tbody>
                  </table>
                  <p className="small"><b>Event:</b> {explanationFor(events, step, selectedNode.id) ?? 'not yet reached at this step.'}</p>
                  <p className="small"><b>Orientation (face → slot):</b> {selectedNode.slotOfFace.map((s, f) => `F${f}→${['T', 'B', 'N', 'S', 'E', 'W'][s]}`).join(' ')}</p>
                  <p className="small"><b>Face colours:</b> {['TOP', 'BOTTOM', 'NORTH', 'SOUTH', 'EAST', 'WEST'].map((n, i) => `${n[0]}:${selectedNode.slotBlue[i] ? 'blue' : 'white'}`).join('  ')}</p>
                  <button onClick={() => setCollapsed((prev) => {
                    const next = new Set(prev);
                    if (next.has(selectedNode.id)) next.delete(selectedNode.id); else next.add(selectedNode.id);
                    return next;
                  })}>{collapsed.has(selectedNode.id) ? 'Expand subtree' : 'Collapse subtree'}</button>
                </>
              ) : (
                <p className="muted small">Select a node to see its state, the move that created it, and the event that last touched it.</p>
              )}
            </aside>
          </div>
        </div>

        <div className="panel trace-panel">
          <h3>Execution trace</h3>
          {total === 0 ? <p className="muted small">No trace yet.</p> : (
            <div className="trace-scroll">
              <table className="trace">
                <thead>
                  <tr><th>#</th><th>Event</th><th>Node</th><th>Status</th><th>g</th><th>h</th><th>Bound</th><th>Explanation</th></tr>
                </thead>
                <tbody>
                  {tableWindow.map((e) => (
                    <tr key={e.step} className={e.step === step ? 'current' : ''}>
                      <td>{e.step}</td>
                      <td>{e.type.replace(/_/g, ' ').toLowerCase()}</td>
                      <td>{e.nodeId >= 0 ? e.nodeId : '—'}</td>
                      <td>{e.status.toLowerCase()}</td>
                      <td>{e.g}</td>
                      <td>{e.h ?? '—'}</td>
                      <td>{e.bound ?? '—'}</td>
                      <td>{e.message}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>

        {replayStates.length > 0 && (
          <div className="panel replay">
            <h3>Solution replay</h3>
            <p className="small">Showing the states the backend recorded along the returned solution.</p>
            <BoardView state={replayStates[replay]} />
            <div className="action-row">
              <button onClick={() => { setReplayPlaying(false); setReplay(0); }}>⏮</button>
              <button onClick={() => { setReplayPlaying(false); setReplay((r) => Math.max(0, r - 1)); }} disabled={replay === 0}>◀</button>
              <button onClick={() => setReplayPlaying((p) => !p)}>{replayPlaying ? '❚❚' : '▶'}</button>
              <button onClick={() => { setReplayPlaying(false); setReplay((r) => Math.min(replayStates.length - 1, r + 1)); }} disabled={replay >= replayStates.length - 1}>▶</button>
              <span className="small">state {replay} of {replayStates.length - 1}</span>
            </div>
          </div>
        )}
        <ComplexityAnalysis algorithms={algorithms} result={result} limits={limits} initial={algorithm} />
      </section>
    </div>
  );
}

async function fetchPuzzles(): Promise<PuzzleSummary[]> {
  const res = await fetch('/api/puzzles');
  if (!res.ok) throw new ApiError(res.status, 'HTTP_ERROR', 'Could not load puzzles');
  return ((await res.json()) as { puzzles: PuzzleSummary[] }).puzzles;
}

function formatBytes(n: number): string {
  if (n < 1024) return `${n} B`;
  if (n < 1024 * 1024) return `${(n / 1024).toFixed(1)} KiB`;
  return `${(n / 1024 / 1024).toFixed(2)} MiB`;
}
