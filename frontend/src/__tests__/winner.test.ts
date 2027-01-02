import { describe, expect, it } from 'vitest';
import { decideMatch, type ComputerSide, type HumanSide } from '../versus/winner';

const human = (over: Partial<HumanSide> = {}): HumanSide => ({ solved: true, moves: 12, completionMillis: 30_000, ...over });
const computer = (over: Partial<ComputerSide> = {}): ComputerSide => ({ solverDone: true, solved: true, moves: 10, solverMillis: 800, ...over });

describe('Human vs Computer winner rule', () => {
  it('awards the win to the side with fewer moves', () => {
    expect(decideMatch(human({ moves: 9 }), computer({ moves: 10 })).winner).toBe('human');
    expect(decideMatch(human({ moves: 14 }), computer({ moves: 10 })).winner).toBe('computer');
  });

  it('breaks equal moves by the shorter time, comparing human completion with solver time', () => {
    const faster = decideMatch(human({ moves: 10, completionMillis: 500 }), computer({ moves: 10, solverMillis: 800 }));
    expect(faster.winner).toBe('human');
    const slower = decideMatch(human({ moves: 10, completionMillis: 9000 }), computer({ moves: 10, solverMillis: 800 }));
    expect(slower.winner).toBe('computer');
    expect(slower.reasons.join(' ')).toMatch(/animation time not counted/);
  });

  it('is a draw when moves and time are equal', () => {
    const d = decideMatch(human({ moves: 10, completionMillis: 800 }), computer({ moves: 10, solverMillis: 800 }));
    expect(d.winner).toBe('draw');
    expect(d.decided).toBe(true);
  });

  it('gives the human the win when the computer found no solution, and never counts the computer as completed', () => {
    const d = decideMatch(human(), computer({ solved: false, moves: -1, solverMillis: 0 }));
    expect(d.winner).toBe('human');
    expect(d.reasons.join(' ')).toMatch(/could not complete the puzzle/);
  });

  it('is undecided while the human is still playing, whatever the computer has found', () => {
    const d = decideMatch(human({ solved: false }), computer({ moves: 10 }));
    expect(d.decided).toBe(false);
    expect(d.winner).toBeNull();
    expect(d.reasons.join(' ')).toMatch(/10-move solution/);
  });

  it('is undecided while the solver is still running, even when the human has finished', () => {
    const d = decideMatch(human(), computer({ solverDone: false, solved: false }));
    expect(d.decided).toBe(false);
    expect(d.headline).toBe('Waiting for the computer');
  });

  it('does not let the computer win without a human completion', () => {
    const d = decideMatch(human({ solved: false, moves: 40 }), computer({ moves: 5 }));
    expect(d.winner).toBeNull();
  });
});
