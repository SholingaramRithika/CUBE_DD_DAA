import { useMemo, useRef, useState } from 'react';
import type { LabNode, NodeStatus } from '../api/types';
import { layoutTree, statusColour, type StepState } from '../lab/trace';

interface Props {
  nodes: LabNode[];
  step: StepState;
  collapsed: Set<number>;
  maxDepth: number | null;
  selected: number | null;
  solutionIds: Set<number>;
  onSelect: (id: number) => void;
  onToggle: (id: number) => void;
}

/** Interactive state-space tree. Positions come from layoutTree; colours come from the recorded status. */
export default function StateTree({ nodes, step, collapsed, maxDepth, selected, solutionIds, onSelect, onToggle }: Props) {
  const layout = useMemo(
    () => layoutTree(nodes, step.visible, collapsed, maxDepth),
    [nodes, step.visible, collapsed, maxDepth],
  );
  const pos = useMemo(() => new Map(layout.points.map((p) => [p.id, p])), [layout]);
  const [scale, setScale] = useState(1);
  const [offset, setOffset] = useState({ x: 40, y: 30 });
  const drag = useRef<{ x: number; y: number; ox: number; oy: number } | null>(null);

  const zoom = (factor: number) => setScale((s) => Math.min(4, Math.max(0.2, s * factor)));
  const reset = () => {
    setScale(1);
    setOffset({ x: 40, y: 30 });
  };

  if (nodes.length === 0) {
    return <div className="tree-empty">Run an algorithm to build its state-space tree.</div>;
  }

  return (
    <div className="tree-wrap">
      <div className="tree-tools">
        <button onClick={() => zoom(1.25)} aria-label="Zoom in">＋</button>
        <button onClick={() => zoom(0.8)} aria-label="Zoom out">－</button>
        <button onClick={reset}>Reset view</button>
        <span className="muted small">Drag to pan · wheel to zoom · double-click a node to collapse or expand</span>
      </div>
      <svg
        className="tree-svg"
        onPointerDown={(e) => {
          drag.current = { x: e.clientX, y: e.clientY, ox: offset.x, oy: offset.y };
          (e.currentTarget as SVGSVGElement).setPointerCapture(e.pointerId);
        }}
        onPointerMove={(e) => {
          if (!drag.current) return;
          setOffset({
            x: drag.current.ox + (e.clientX - drag.current.x),
            y: drag.current.oy + (e.clientY - drag.current.y),
          });
        }}
        onPointerUp={() => {
          drag.current = null;
        }}
        onWheel={(e) => zoom(e.deltaY < 0 ? 1.1 : 0.9)}
        role="img"
        aria-label="State-space tree"
      >
        <g transform={`translate(${offset.x} ${offset.y}) scale(${scale})`}>
          {layout.points.map((p) => {
            if (p.parentId < 0 || !pos.has(p.parentId)) return null;
            const parent = pos.get(p.parentId)!;
            const onPath = solutionIds.has(p.id) && solutionIds.has(p.parentId);
            return (
              <line
                key={`e${p.id}`}
                x1={parent.x}
                y1={parent.y}
                x2={p.x}
                y2={p.y}
                className={onPath ? 'edge solution' : 'edge'}
              />
            );
          })}
          {layout.points.map((p) => {
            const status: NodeStatus | undefined = step.statusById.get(p.id);
            const isSel = selected === p.id;
            const isCollapsed = collapsed.has(p.id);
            return (
              <g
                key={`n${p.id}`}
                transform={`translate(${p.x} ${p.y})`}
                className="node"
                onClick={(e) => {
                  e.stopPropagation();
                  onSelect(p.id);
                }}
                onDoubleClick={(e) => {
                  e.stopPropagation();
                  onToggle(p.id);
                }}
              >
                <circle
                  r={isSel ? 12 : 9}
                  fill={statusColour(status)}
                  stroke={solutionIds.has(p.id) ? '#3ddc97' : isSel ? '#ffffff' : '#0a1128'}
                  strokeWidth={solutionIds.has(p.id) || isSel ? 3 : 1.5}
                  className={status === 'ACTIVE' ? 'pulse' : undefined}
                />
                {isCollapsed && <circle r={15} fill="none" stroke="#8ea0c8" strokeDasharray="3 3" />}
                <text y={-14} textAnchor="middle" className="node-label">{p.id}</text>
              </g>
            );
          })}
        </g>
      </svg>
    </div>
  );
}
