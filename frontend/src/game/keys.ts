import type { Dir } from '../api/types';

export type KeyAction =
  | { type: 'move'; dir: Dir }
  | { type: 'undo' }
  | { type: 'restart' }
  | { type: 'pause' }
  | { type: 'hint' };

/** Maps keyboard input to actions. Arrow keys and WASD both roll the cube. */
export function keyToAction(key: string, ctrlOrMeta = false): KeyAction | null {
  const k = key.length === 1 ? key.toLowerCase() : key;
  switch (k) {
    case 'ArrowUp':
    case 'w':
      return { type: 'move', dir: 'NORTH' };
    case 'ArrowDown':
    case 's':
      return { type: 'move', dir: 'SOUTH' };
    case 'ArrowLeft':
    case 'a':
      return { type: 'move', dir: 'WEST' };
    case 'ArrowRight':
    case 'd':
      return { type: 'move', dir: 'EAST' };
    case 'u':
      return { type: 'undo' };
    case 'z':
      return ctrlOrMeta ? { type: 'undo' } : null;
    case 'r':
      return { type: 'restart' };
    case 'p':
      return { type: 'pause' };
    case 'h':
      return { type: 'hint' };
    default:
      return null;
  }
}
