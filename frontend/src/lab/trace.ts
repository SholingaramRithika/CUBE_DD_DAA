import type { LabEvent, LabNode, NodeStatus } from '../api/types';

/**
 * Derives what the search looked like after the first `step` recorded events.
 * Everything comes from the backend trace: a node is visible once an event refers to it,
 * and its status is the status recorded by its latest event. Stepping backwards is just a smaller step.
 */
export interface StepState {
  visible: Set<number>;
  statusById: Map<number, NodeStatus>;
  current: number | null;
  last: LabEvent | null;
  expandCount: number;
}

export function stateAtStep(events: LabEvent[], step: number): StepState {
  const visible = new Set<number>();
  const statusById = new Map<number, NodeStatus>();
  let current: number | null = null;
  let last: LabEvent | null = null;
  let expandCount = 0;
  const upto = Math.max(0, Math.min(step, events.length));

  for (let i = 0; i < upto; i++) {
    const e = events[i];
    last = e;
    if (e.nodeId >= 0) {
      visible.add(e.nodeId);
      statusById.set(e.nodeId, e.status);
    }
    if (e.type === 'EXPAND' || e.type === 'SELECT' || e.type === 'BACKTRACK') {
      if (e.type === 'EXPAND' || e.type === 'SELECT') expandCount++;
      if (e.nodeId >= 0) current = e.nodeId;
    }
  }

  // A node that was expanded and is no longer the focus is shown as EXPANDED rather than ACTIVE.
  for (const [id, status] of statusById) {
    if (status === 'ACTIVE' && id !== current) statusById.set(id, 'EXPANDED');
  }
  if (current !== null && visible.has(current)) statusById.set(current, 'ACTIVE');

  return { visible, statusById, current, last, expandCount };
}

/** Latest message the trace recorded for a node at or before the step (the event explanation). */
export function explanationFor(events: LabEvent[], step: number, nodeId: number): string | null {
  for (let i = Math.min(step, events.length) - 1; i >= 0; i--) {
    if (events[i].nodeId === nodeId) return events[i].message;
  }
  return null;
}

export interface TreePoint {
  id: number;
  parentId: number;
  depth: number;
  x: number;
  y: number;
}

export interface TreeLayout {
  points: TreePoint[];
  width: number;
  height: number;
}

export const X_GAP = 46;
export const Y_GAP = 64;

/**
 * Lays out the visible part of the search tree. Leaves are placed left to right in their creation order,
 * each parent is centred over its shown children, and depth sets the row. Collapsed nodes hide their subtree
 * and a depth limit hides everything deeper. Nodes whose parent is not visible are treated as roots.
 */
export function layoutTree(
  nodes: LabNode[],
  visible: Set<number>,
  collapsed: Set<number>,
  maxDepth: number | null,
): TreeLayout {
  const shown = nodes.filter((n) => visible.has(n.id) && (maxDepth === null || n.depth <= maxDepth));
  const shownIds = new Set(shown.map((n) => n.id));
  const children = new Map<number, LabNode[]>();
  const roots: LabNode[] = [];
  for (const n of shown) {
    if (shownIds.has(n.parentId)) {
      const list = children.get(n.parentId) ?? [];
      list.push(n);
      children.set(n.parentId, list);
    } else {
      roots.push(n);
    }
  }

  const points: TreePoint[] = [];
  let leaf = 0;
  const place = (n: LabNode): number => {
    const kids = collapsed.has(n.id) ? [] : children.get(n.id) ?? [];
    let x: number;
    if (kids.length === 0) {
      x = leaf * X_GAP;
      leaf++;
    } else {
      const xs = kids.map(place);
      x = (xs[0] + xs[xs.length - 1]) / 2;
    }
    points.push({ id: n.id, parentId: n.parentId, depth: n.depth, x, y: n.depth * Y_GAP });
    return x;
  };
  roots.forEach(place);

  const maxX = points.reduce((m, p) => Math.max(m, p.x), 0);
  const maxY = points.reduce((m, p) => Math.max(m, p.y), 0);
  return { points, width: maxX + X_GAP, height: maxY + Y_GAP };
}

export function statusColour(status: NodeStatus | undefined): string {
  switch (status) {
    case 'ROOT': return '#8ec5ff';
    case 'ACTIVE': return '#f5b942';
    case 'EXPANDED': return '#2f7bff';
    case 'GOAL': return '#3ddc97';
    case 'SOLUTION': return '#3ddc97';
    case 'DEAD_END': return '#e5484d';
    case 'PRUNED': return '#b48cff';
    case 'REJECTED': return '#55607a';
    case 'GENERATED': return '#9aa7c7';
    default: return '#55607a';
  }
}
