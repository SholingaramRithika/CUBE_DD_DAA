import type { Tab } from '../components/FacultyDemo';

/**
 * Screen flow for the application shell. Pure, so the transitions can be unit-tested.
 *
 *  - The title screen is the first screen on launch.
 *  - START GAME opens the playable game. The game is mounted on first start and then kept mounted,
 *    so a puzzle in progress survives trips to the title screen and to the Lab.
 *  - Going back to the title screen never discards a puzzle. It sets `suspended`, which pauses the game clock.
 *    START GAME clears `suspended`, which resumes the clock if the app paused it.
 */
export type Screen = 'landing' | 'app';

export interface FlowState {
  screen: Screen;
  tab: Tab;
  /** True once the game has been mounted. The game is created lazily, not on page load. */
  gameStarted: boolean;
  /** True while the player is on the title screen. The game clock is paused by the app in that case. */
  suspended: boolean;
  gamePuzzle?: string;
}

export type FlowAction =
  | { type: 'start' }
  | { type: 'home' }
  | { type: 'open'; tab: Tab; puzzleId?: string };

/** How long the title screen fades out before the game appears. Matches the CSS transition. */
export const LEAVE_MS = 380;

export function initialFlow(): FlowState {
  return { screen: 'landing', tab: 'play', gameStarted: false, suspended: false };
}

export function flowReducer(state: FlowState, action: FlowAction): FlowState {
  switch (action.type) {
    case 'start':
      return { ...state, screen: 'app', tab: 'play', gameStarted: true, suspended: false };
    case 'home':
      return { ...state, screen: 'landing', suspended: true };
    case 'open': {
      const toPlay = action.tab === 'play';
      return {
        ...state,
        screen: 'app',
        tab: action.tab,
        gameStarted: state.gameStarted || toPlay,
        suspended: toPlay ? false : state.suspended,
        gamePuzzle: toPlay && action.puzzleId ? action.puzzleId : state.gamePuzzle,
      };
    }
  }
}
