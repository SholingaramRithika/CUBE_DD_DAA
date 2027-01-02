import { useCallback, useEffect, useRef, useState } from 'react';
import { ApiError, api } from '../api/client';
import type { Dir, PuzzleSummary, SessionView } from '../api/types';
import Controls from './Controls';
import Hud from './Hud';
import LevelSelect from './LevelSelect';
import { HowToPlay, PauseOverlay, VictoryOverlay } from './Overlays';
import Scene3D, { type RollAnimation } from './Scene3D';
import { keyToAction } from '../game/keys';

/**
 * Two copies of the state are kept on purpose:
 *  - view: the latest authoritative state from the Java backend (drives HUD and controls).
 *  - display: what the 3D cube is drawn with. It lags behind view during a roll, so the
 *    animation can play from the old pose before the new one is shown.
 * The frontend never computes moves or colours itself.
 */
export default function GameScreen({ active, initialPuzzleId, suspended = false }: {
  active: boolean;
  initialPuzzleId?: string;
  /** True while the player is on the title screen. The clock is paused then and resumed when play continues. */
  suspended?: boolean;
}) {
  const [puzzles, setPuzzles] = useState<PuzzleSummary[]>([]);
  const [view, setView] = useState<SessionView | null>(null);
  const [display, setDisplay] = useState<SessionView | null>(null);
  const [viewAt, setViewAt] = useState(0);
  const [roll, setRoll] = useState<RollAnimation | null>(null);
  const [requesting, setRequesting] = useState(false);
  const [hintDir, setHintDir] = useState<Dir | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [showHelp, setShowHelp] = useState(false);
  const [now, setNow] = useState(() => performance.now());
  const rollCounter = useRef(0);

  const applyState = useCallback((s: SessionView) => {
    setView(s);
    setDisplay(s);
    setViewAt(performance.now());
  }, []);

  const showError = useCallback((e: unknown) => {
    if (e instanceof ApiError) setError(e.message);
    else setError('Something went wrong. Check the backend console for details.');
  }, []);

  const startPuzzle = useCallback(
    async (id: string) => {
      setRequesting(true);
      setError(null);
      setHintDir(null);
      setRoll(null);
      try {
        applyState(await api.newGame(id));
      } catch (e) {
        showError(e);
      } finally {
        setRequesting(false);
      }
    },
    [applyState, showError],
  );

  useEffect(() => {
    let cancelled = false;
    (async () => {
      try {
        const list = await api.puzzles();
        if (cancelled) return;
        setPuzzles(list.puzzles);
        if (list.puzzles.length > 0) await startPuzzle(initialPuzzleId ?? list.puzzles[0].id);
      } catch (e) {
        if (!cancelled) showError(e);
      }
    })();
    return () => {
      cancelled = true;
    };
  }, [showError, startPuzzle]);

  // Tick the displayed clock while the run is live.
  useEffect(() => {
    const id = window.setInterval(() => setNow(performance.now()), 250);
    return () => window.clearInterval(id);
  }, []);

  const rolling = roll !== null;
  const busy = rolling || requesting;

  const move = useCallback(
    async (dir: Dir) => {
      if (!view || busy || view.paused || view.solved) return;
      setError(null);
      setHintDir(null);
      setRequesting(true);
      try {
        const r = await api.move(view.sessionId, dir);
        if (!r.moved) {
          setError('The edge of the board blocks that way.');
          return;
        }
        setView(r.state);
        setViewAt(performance.now());
        rollCounter.current += 1;
        setRoll({ id: rollCounter.current, dir, to: r.state });
      } catch (e) {
        showError(e);
      } finally {
        setRequesting(false);
      }
    },
    [view, busy, showError],
  );

  const onRollDone = useCallback((done: RollAnimation) => {
    setDisplay(done.to);
    setRoll(null);
  }, []);

  const withSession = useCallback(
    async (fn: (sessionId: string) => Promise<SessionView>) => {
      if (!view || busy) return;
      setError(null);
      setHintDir(null);
      setRequesting(true);
      try {
        applyState(await fn(view.sessionId));
      } catch (e) {
        showError(e);
      } finally {
        setRequesting(false);
      }
    },
    [view, busy, applyState, showError],
  );

  const undo = () => withSession((id) => api.undo(id));
  const restart = () => withSession((id) => api.restart(id));
  const togglePause = () => {
    if (!view) return;
    withSession((id) => api.pause(id, !view.paused));
  };
  const hint = async () => {
    if (!view || busy) return;
    setError(null);
    setRequesting(true);
    try {
      const r = await api.hint(view.sessionId);
      applyState(r.state);
      setHintDir(r.direction);
    } catch (e) {
      showError(e);
    } finally {
      setRequesting(false);
    }
  };

  const nextPuzzle = () => {
    if (!view || puzzles.length === 0) return;
    const i = puzzles.findIndex((p) => p.id === view.puzzle.id);
    void startPuzzle(puzzles[(i + 1) % puzzles.length].id);
  };

  // Keyboard controls. Ignored while typing in form fields.
  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (!active) return;
      const target = e.target as HTMLElement | null;
      if (target && (target.tagName === 'INPUT' || target.tagName === 'TEXTAREA')) return;
      if (e.key.startsWith('Arrow')) e.preventDefault();
      const action = keyToAction(e.key, e.ctrlKey || e.metaKey);
      if (!action) return;
      switch (action.type) {
        case 'move':
          void move(action.dir);
          break;
        case 'undo':
          void undo();
          break;
        case 'restart':
          void restart();
          break;
        case 'pause':
          togglePause();
          break;
        case 'hint':
          void hint();
          break;
      }
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
    // The handlers close over the latest view and busy flag, so re-bind when they change.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [move, view, busy, active]);

  // Pause the clock while the player is on the title screen, and resume it only if this screen paused it.
  // A puzzle the player had already paused stays paused. Gameplay logic is unchanged.
  const viewRef = useRef<SessionView | null>(null);
  viewRef.current = view;
  const pausedBySuspend = useRef(false);
  useEffect(() => {
    const v = viewRef.current;
    if (suspended) {
      if (v && !v.paused && !v.solved) {
        pausedBySuspend.current = true;
        api.pause(v.sessionId, true).then(applyState).catch(showError);
      }
    } else if (pausedBySuspend.current) {
      pausedBySuspend.current = false;
      if (v && v.paused) {
        api.pause(v.sessionId, false).then(applyState).catch(showError);
      }
    }
    // Runs only when the suspended flag changes.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [suspended]);

  const liveTime =
    view === null
      ? 0
      : view.elapsedMillis + (!view.paused && !view.solved ? Math.max(0, now - viewAt) : 0);

  return (
    <div className="game-screen">
      <div className="layout">
        <aside className="sidebar">
          <LevelSelect puzzles={puzzles} currentId={view?.puzzle.id ?? null} onSelect={startPuzzle} />
        </aside>

        <main className="stage">
          <div className="board-frame">
            {display ? (
              <Scene3D view={display} roll={roll} onRollDone={onRollDone} />
            ) : (
              <div className="loading">Connecting to the CUBEVERSE backend…</div>
            )}
            {display && view?.paused && <PauseOverlay onResume={togglePause} />}
            {display?.solved && !rolling && (
              <VictoryOverlay view={display} onReplay={restart} onNext={nextPuzzle} />
            )}
          </div>
          {error && <div className="error" role="alert">{error}</div>}
          {view && (
            <div className="puzzle-title">
              <span className={`badge ${view.puzzle.difficulty.toLowerCase()}`}>{view.puzzle.difficulty}</span>
              {view.puzzle.title} <small>{view.rows}×{view.cols} grid · {view.puzzle.blueSquares} blue squares</small>
            </div>
          )}
        </main>

        <section className="panel">
          {view ? (
            <>
              <Hud view={view} timeMs={liveTime} />
              <Controls
                legal={view.legalMoves}
                disabled={busy || view.solved}
                paused={view.paused}
                canUndo={view.canUndo && !busy}
                hintDir={hintDir}
                onMove={(d) => void move(d)}
                onUndo={() => void undo()}
                onRestart={() => void restart()}
                onPause={togglePause}
                onHint={() => void hint()}
              />
              <button onClick={() => setShowHelp(true)}>How to play</button>
              <p className="keys-hint">Keys: arrows / WASD roll · U undo · R restart · H hint · P pause</p>
            </>
          ) : (
            <p className="muted">Loading…</p>
          )}
        </section>
      </div>

      {showHelp && <HowToPlay onClose={() => setShowHelp(false)} />}
    </div>
  );
}
