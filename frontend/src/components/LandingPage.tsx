import { useState } from 'react';
import HeroCube from './HeroCube';

interface Props {
  /** True while the page fades out after START GAME. */
  leaving: boolean;
  onStart: () => void;
}

function prefersReducedMotion(): boolean {
  return typeof window !== 'undefined' && typeof window.matchMedia === 'function'
    && window.matchMedia('(prefers-reduced-motion: reduce)').matches;
}

/** Title screen: the first thing the player sees. Visual only; it has no game logic. */
export default function LandingPage({ leaving, onStart }: Props) {
  const [reduced] = useState(prefersReducedMotion);
  return (
    <section className={leaving ? 'landing leaving' : 'landing'} aria-labelledby="landing-title">
      <div className="landing-bg" aria-hidden="true">
        <span className="glow glow-blue" />
        <span className="glow glow-amber" />
        <span className="grid-pattern" />
      </div>

      <div className="landing-inner">
        <div className="landing-copy">
          <p className="landing-kicker">Design and Analysis of Algorithms · Review 1</p>
          <h1 id="landing-title" className="landing-title">CUBE<span>VERSE</span></h1>
          <p className="landing-tagline">ROLL • COLLECT • CONQUER</p>
          <p className="landing-desc">Roll through the grid. Collect all six colours. Conquer every puzzle.</p>
          <button className="start-btn" onClick={onStart} disabled={leaving}>START GAME</button>
        </div>
        <div className="landing-hero" aria-hidden="true">
          <HeroCube still={reduced} />
        </div>
      </div>

      <footer className="landing-footer">
        Rules after Simon Tatham's Portable Puzzle Collection (MIT). Scores and solver results come from the Java backend.
      </footer>
    </section>
  );
}
