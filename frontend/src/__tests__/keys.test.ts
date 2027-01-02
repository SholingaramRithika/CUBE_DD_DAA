import { describe, expect, it } from 'vitest';
import { keyToAction } from '../game/keys';

describe('keyboard mapping', () => {
  it('maps arrow keys and WASD to the same four directions', () => {
    expect(keyToAction('ArrowUp')).toEqual({ type: 'move', dir: 'NORTH' });
    expect(keyToAction('w')).toEqual({ type: 'move', dir: 'NORTH' });
    expect(keyToAction('W')).toEqual({ type: 'move', dir: 'NORTH' });
    expect(keyToAction('ArrowDown')).toEqual({ type: 'move', dir: 'SOUTH' });
    expect(keyToAction('s')).toEqual({ type: 'move', dir: 'SOUTH' });
    expect(keyToAction('ArrowLeft')).toEqual({ type: 'move', dir: 'WEST' });
    expect(keyToAction('a')).toEqual({ type: 'move', dir: 'WEST' });
    expect(keyToAction('ArrowRight')).toEqual({ type: 'move', dir: 'EAST' });
    expect(keyToAction('d')).toEqual({ type: 'move', dir: 'EAST' });
  });

  it('maps control keys', () => {
    expect(keyToAction('u')).toEqual({ type: 'undo' });
    expect(keyToAction('r')).toEqual({ type: 'restart' });
    expect(keyToAction('p')).toEqual({ type: 'pause' });
    expect(keyToAction('h')).toEqual({ type: 'hint' });
  });

  it('treats Ctrl+Z as undo but plain z as nothing', () => {
    expect(keyToAction('z', true)).toEqual({ type: 'undo' });
    expect(keyToAction('z', false)).toBeNull();
  });

  it('ignores unrelated keys', () => {
    expect(keyToAction('q')).toBeNull();
    expect(keyToAction('Enter')).toBeNull();
  });
});
