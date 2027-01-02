import { useEffect, useReducer, useRef, useState } from 'react';
import { labApi } from './api/labClient';
import type { AlgorithmInfo } from './api/types';
import AlgorithmLab, { type LabRequest } from './components/AlgorithmLab';
import FacultyDemo, { type Tab } from './components/FacultyDemo';
import GameScreen from './components/GameScreen';
import LandingPage from './components/LandingPage';
import { LEAVE_MS, flowReducer, initialFlow } from './app/flow';

/**
 * Application shell: title screen, header, navigation and the three views.
 * The title screen is shown first. START GAME fades it out and reveals the same shell as before.
 * The game screen stays mounted for the rest of the session, so a puzzle in progress is never discarded.
 */
export default function App() {
  const [flow, dispatch] = useReducer(flowReducer, undefined, initialFlow);
  const [leaving, setLeaving] = useState(false);
  const [labRequest, setLabRequest] = useState<LabRequest | undefined>(undefined);
  const [algorithms, setAlgorithms] = useState<AlgorithmInfo[]>([]);
  const [labKey, setLabKey] = useState(0);
  const leaveTimer = useRef<number | undefined>(undefined);

  useEffect(() => {
    labApi.algorithms().then((r) => setAlgorithms(r.algorithms)).catch(() => setAlgorithms([]));
    return () => window.clearTimeout(leaveTimer.current);
  }, []);

  const navigate = (next: Tab, puzzleId?: string, algorithm?: string, autoRun?: boolean) => {
    if (next === 'lab') {
      setLabRequest({ puzzleId, algorithm, autoRun });
      setLabKey((k) => k + 1);
    }
    dispatch({ type: 'open', tab: next, puzzleId });
  };

  const startGame = () => {
    if (leaving) return;
    setLeaving(true);
    leaveTimer.current = window.setTimeout(() => {
      dispatch({ type: 'start' });
      setLeaving(false);
    }, LEAVE_MS);
  };

  const goHome = () => dispatch({ type: 'home' });

  const onTitle = flow.screen === 'landing';

  return (
    <div className="app">
      {onTitle && <LandingPage leaving={leaving} onStart={startGame} />}

      <div className="app-shell" hidden={onTitle}>
        <header className="topbar">
          <div className="brand">
            <span className="logo">CUBE<span>VERSE</span></span>
            <span className="tagline">ROLL • COLLECT • CONQUER</span>
          </div>
          <nav className="tabs" aria-label="Main navigation">
            <button className="tab home-tab" onClick={goHome} title="Return to the title screen">Title screen</button>
            <button className={flow.tab === 'play' ? 'tab active' : 'tab'} onClick={() => navigate('play')}>Play</button>
            <button className={flow.tab === 'lab' ? 'tab active' : 'tab'} onClick={() => navigate('lab')}>Algorithm Lab</button>
            <button className={flow.tab === 'faculty' ? 'tab active' : 'tab'} onClick={() => navigate('faculty')}>Faculty Demo</button>
          </nav>
          <span className="phase-tag">Review 1</span>
        </header>

        {flow.gameStarted && (
          <div hidden={flow.tab !== 'play'}>
            <GameScreen
              active={!onTitle && flow.tab === 'play'}
              initialPuzzleId={flow.gamePuzzle}
              suspended={flow.suspended}
            />
          </div>
        )}
        {!onTitle && flow.tab === 'lab' && <AlgorithmLab key={labKey} request={labRequest} />}
        {!onTitle && flow.tab === 'faculty' && <FacultyDemo algorithms={algorithms} onNavigate={navigate} />}

        <footer className="footer">
          Rules after Simon Tatham's Portable Puzzle Collection (MIT). Scores and solver results are produced by the Java backend.
        </footer>
      </div>
    </div>
  );
}
