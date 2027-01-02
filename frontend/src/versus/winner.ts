/**
 * Winner rule for Human vs Computer. Pure, so the rule can be tested and explained in the UI.
 *
 *  1. The match is decided once the human has completed the puzzle and the computer's solver has finished.
 *     The computer's solution length is known when its solver finishes, so it does not wait for the replay.
 *  2. If the computer found no solution within its limits, it cannot complete the puzzle and the human wins.
 *  3. Otherwise the side with fewer moves wins.
 *  4. On equal moves, the shorter time wins: the human's completion time against the computer's solver
 *     execution time. Animation time is playback and is not compared.
 *  5. Equal moves and equal time is a draw.
 */

export interface HumanSide {
  solved: boolean;
  moves: number;
  /** Elapsed time when the human completed the puzzle (from the backend session clock). */
  completionMillis: number;
}

export interface ComputerSide {
  /** True once the solver job has finished, whether or not it found a solution. */
  solverDone: boolean;
  solved: boolean;
  /** Solution length reported by the solver. Meaningful only when solved. */
  moves: number;
  /** Measured solver execution time. Meaningful only when solved. */
  solverMillis: number;
}

export type Winner = 'human' | 'computer' | 'draw' | null;

export interface MatchOutcome {
  decided: boolean;
  winner: Winner;
  headline: string;
  reasons: string[];
}

export function decideMatch(h: HumanSide, c: ComputerSide): MatchOutcome {
  if (!h.solved) {
    if (!c.solverDone) {
      return pending('In progress', ['The computer\'s solver is still searching.']);
    }
    if (!c.solved) {
      return pending('In progress', [
        'The computer found no solution within its limits. You can still complete the puzzle; the match is decided when you do.',
      ]);
    }
    return pending('In progress', [
      `The computer has a ${c.moves}-move solution. The match is decided when you complete the puzzle.`,
    ]);
  }

  if (!c.solverDone) {
    return pending('Waiting for the computer', ['You have completed the puzzle. Waiting for the solver to finish.']);
  }
  if (!c.solved) {
    return {
      decided: true,
      winner: 'human',
      headline: 'You win',
      reasons: ['The computer did not find a solution within its limits, so it could not complete the puzzle.'],
    };
  }

  const fewer = `Fewer moves wins. You: ${h.moves} moves. Computer: ${c.moves} moves.`;
  if (h.moves < c.moves) return done('human', 'You win', [fewer]);
  if (h.moves > c.moves) return done('computer', 'Computer wins', [fewer]);

  const timeLine =
    `Moves are equal, so the shorter time wins. You: ${formatMs(h.completionMillis)}. ` +
    `Computer solver: ${formatMs(c.solverMillis)} (animation time not counted).`;
  if (h.completionMillis < c.solverMillis) return done('human', 'You win', [`Moves are equal (${h.moves}).`, timeLine]);
  if (h.completionMillis > c.solverMillis) return done('computer', 'Computer wins', [`Moves are equal (${h.moves}).`, timeLine]);
  return done('draw', 'Draw', [`Moves and time are equal (${h.moves} moves, ${formatMs(h.completionMillis)}).`]);
}

function pending(headline: string, reasons: string[]): MatchOutcome {
  return { decided: false, winner: null, headline, reasons };
}

function done(winner: Winner, headline: string, reasons: string[]): MatchOutcome {
  return { decided: true, winner, headline, reasons };
}

export function formatMs(ms: number): string {
  if (ms < 1000) return `${ms.toFixed(0)} ms`;
  return `${(ms / 1000).toFixed(2)} s`;
}
