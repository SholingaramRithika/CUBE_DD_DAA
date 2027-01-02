import { describe, expect, it } from 'vitest';
import type { LabEvent, LabNode } from '../api/types';
import { explanationFor, layoutTree, stateAtStep } from '../lab/trace';

function ev(step: number, type: LabEvent['type'], nodeId: number, status: LabEvent['status'], message = 'm'): LabEvent {
  return { step, type, nodeId, status, g: 0, h: null, bound: null, message };
}

function node(id: number, parentId: number, depth: number): LabNode {
  return {
    id, parentId, depth, move: null, g: depth, h: null,
    cube: { row: 0, col: 0 }, slotOfFace: [0, 1, 2, 3, 4, 5], slotBlue: [false, false, false, false, false, false], blueTiles: [],
  };
}

// Root 0 generates 1 and 2; expand 1 (child 3 generated); backtrack to 1; expand 2 (child 4 pruned).
const events: LabEvent[] = [
  ev(1, 'GENERATE', 0, 'ROOT'),
  ev(2, 'GENERATE', 1, 'GENERATED'),
  ev(3, 'GENERATE', 2, 'GENERATED'),
  ev(4, 'EXPAND', 1, 'ACTIVE'),
  ev(5, 'GENERATE', 3, 'GENERATED'),
  ev(6, 'BACKTRACK', 1, 'ACTIVE'),
  ev(7, 'EXPAND', 2, 'ACTIVE'),
  ev(8, 'PRUNE', 4, 'PRUNED'),
];

describe('stateAtStep', () => {
  it('shows nothing before the first event', () => {
    const s = stateAtStep(events, 0);
    expect(s.visible.size).toBe(0);
    expect(s.current).toBeNull();
  });

  it('marks a node visible only once an event refers to it', () => {
    const s = stateAtStep(events, 3);
    expect([...s.visible].sort()).toEqual([0, 1, 2]);
    expect(s.visible.has(3)).toBe(false);
  });

  it('shows the expanded-but-unfocused node as EXPANDED and the focus as ACTIVE', () => {
    const s = stateAtStep(events, 7);
    expect(s.current).toBe(2);
    expect(s.statusById.get(2)).toBe('ACTIVE');
    expect(s.statusById.get(1)).toBe('EXPANDED');
  });

  it('stepping backwards restores the earlier picture exactly', () => {
    const forward = stateAtStep(events, 8);
    expect(forward.statusById.get(4)).toBe('PRUNED');
    const back = stateAtStep(events, 7);
    expect(back.visible.has(4)).toBe(false);
  });

  it('counts expansion events up to the step', () => {
    expect(stateAtStep(events, 4).expandCount).toBe(1);
    expect(stateAtStep(events, 8).expandCount).toBe(2);
  });

  it('returns the latest explanation recorded for a node', () => {
    expect(explanationFor(events, 8, 1)).toBe('m');
    expect(explanationFor(events, 0, 1)).toBeNull();
  });
});

describe('layoutTree', () => {
  const nodes = [node(0, -1, 0), node(1, 0, 1), node(2, 0, 1), node(3, 1, 2), node(4, 2, 2)];
  const all = new Set([0, 1, 2, 3, 4]);

  it('places the root above its children and centres it over them', () => {
    const layout = layoutTree(nodes, all, new Set(), null);
    const byId = new Map(layout.points.map((p) => [p.id, p]));
    expect(byId.get(0)!.y).toBe(0);
    expect(byId.get(1)!.y).toBeGreaterThan(0);
    expect(byId.get(0)!.x).toBeCloseTo((byId.get(1)!.x + byId.get(2)!.x) / 2, 6);
    expect(byId.get(3)!.y).toBe(2 * 64);
  });

  it('hides the subtree of a collapsed node', () => {
    const layout = layoutTree(nodes, all, new Set([1]), null);
    const ids = layout.points.map((p) => p.id).sort();
    expect(ids).toEqual([0, 1, 2, 4].sort());
  });

  it('applies the depth filter', () => {
    const layout = layoutTree(nodes, all, new Set(), 1);
    expect(layout.points.every((p) => p.depth <= 1)).toBe(true);
    expect(layout.points.length).toBe(3);
  });

  it('skips nodes that are not visible yet', () => {
    const layout = layoutTree(nodes, new Set([0, 1]), new Set(), null);
    expect(layout.points.map((p) => p.id).sort()).toEqual([0, 1]);
  });
});
