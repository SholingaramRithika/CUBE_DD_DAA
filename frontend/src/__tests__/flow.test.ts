import { describe, expect, it } from 'vitest';
import { flowReducer, initialFlow } from '../app/flow';

describe('screen flow', () => {
  it('starts on the title screen, with the game not yet created', () => {
    const s = initialFlow();
    expect(s.screen).toBe('landing');
    expect(s.gameStarted).toBe(false);
    expect(s.suspended).toBe(false);
  });

  it('START GAME opens the playable game on the Play tab', () => {
    const s = flowReducer(initialFlow(), { type: 'start' });
    expect(s.screen).toBe('app');
    expect(s.tab).toBe('play');
    expect(s.gameStarted).toBe(true);
    expect(s.suspended).toBe(false);
  });

  it('going back to the title screen keeps the game and suspends its clock', () => {
    const started = flowReducer(initialFlow(), { type: 'start' });
    const home = flowReducer(started, { type: 'home' });
    expect(home.screen).toBe('landing');
    expect(home.gameStarted).toBe(true); // the game is kept, not discarded
    expect(home.suspended).toBe(true);
  });

  it('START GAME after returning resumes the same game without recreating it', () => {
    const started = flowReducer(initialFlow(), { type: 'start' });
    const home = flowReducer(started, { type: 'home' });
    const again = flowReducer(home, { type: 'start' });
    expect(again.screen).toBe('app');
    expect(again.suspended).toBe(false);
    expect(again.gameStarted).toBe(true);
  });

  it('opening the Lab or Faculty Demo keeps an active game running', () => {
    const started = flowReducer(initialFlow(), { type: 'start' });
    const lab = flowReducer(started, { type: 'open', tab: 'lab' });
    expect(lab.tab).toBe('lab');
    expect(lab.gameStarted).toBe(true);
    expect(lab.suspended).toBe(false);
    const faculty = flowReducer(lab, { type: 'open', tab: 'faculty' });
    expect(faculty.tab).toBe('faculty');
    expect(faculty.gameStarted).toBe(true);
  });

  it('opening the Play tab with a puzzle selects that puzzle', () => {
    const s = flowReducer(initialFlow(), { type: 'open', tab: 'play', puzzleId: 'easy-1' });
    expect(s.screen).toBe('app');
    expect(s.gameStarted).toBe(true);
    expect(s.gamePuzzle).toBe('easy-1');
  });
});
