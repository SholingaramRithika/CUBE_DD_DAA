/** Shapes returned by the Java backend. The backend is the source of truth for every field. */

export type Dir = 'NORTH' | 'SOUTH' | 'EAST' | 'WEST';

export interface PuzzleSummary {
  id: string;
  title: string;
  difficulty: 'EASY' | 'MEDIUM' | 'HARD' | 'EXPERT';
  rows: number;
  cols: number;
  blueSquares: number;
  parMoves: number;
  targetSeconds: number;
}

export interface ScoreLine {
  label: string;
  points: number;
}

export interface ScoreView {
  total: number;
  completed: boolean;
  lines: ScoreLine[];
}

export interface SessionView {
  sessionId: string;
  puzzle: PuzzleSummary;
  rows: number;
  cols: number;
  cube: { row: number; col: number };
  /** Order: TOP, BOTTOM, NORTH, SOUTH, EAST, WEST. */
  slotNames: string[];
  slotBlue: boolean[];
  board: boolean[][];
  legalMoves: Dir[];
  moves: number;
  hintsUsed: number;
  elapsedMillis: number;
  paused: boolean;
  solved: boolean;
  canUndo: boolean;
  lastMove: Dir | null;
  blueRemaining: number;
  score: ScoreView;
}

export interface MoveResponse {
  moved: boolean;
  reason: 'MOVED' | 'SOLVED' | 'EDGE';
  state: SessionView;
}

export interface HintResponse {
  direction: Dir;
  hintsUsed: number;
  state: SessionView;
}

export interface ApiErrorBody {
  error: string;
  message: string;
}

/* ---------- Algorithm Laboratory (Review 1) ---------- */

export type NodeStatus =
  | 'ROOT' | 'GENERATED' | 'ACTIVE' | 'EXPANDED' | 'GOAL' | 'DEAD_END' | 'PRUNED' | 'REJECTED' | 'SOLUTION';

export type EventType =
  | 'GENERATE' | 'SELECT' | 'EXPAND' | 'GOAL' | 'DEAD_END' | 'BACKTRACK' | 'PRUNE'
  | 'BOUND_UPDATE' | 'REJECT_VISITED' | 'STOP';

export interface LabEvent {
  step: number;
  type: EventType;
  nodeId: number;
  status: NodeStatus;
  g: number;
  h: number | null;
  bound: number | null;
  message: string;
}

export interface LabNode {
  id: number;
  parentId: number;
  depth: number;
  move: string | null;
  g: number;
  h: number | null;
  cube: { row: number; col: number };
  slotOfFace: number[];
  slotBlue: boolean[];
  blueTiles: number[];
}

export interface StateView {
  cube: { row: number; col: number };
  slotBlue: boolean[];
  blueTiles: number[];
  rows: number;
  cols: number;
}

export interface AlgorithmInfo {
  id: string;
  name: string;
  review: string;
  paradigm: string;
  bestCase: string;
  averageCase: string;
  worstCase: string;
  space: string;
  optimality: string;
  summary: string;
  timeFormula: string;
  spaceFormula: string;
  beginner: string;
  /** Paragraphs separated by blank lines. */
  analysis: string;
  details: ComplexityDetails | null;
  status: string;
}

/** Faculty-facing analysis, written in Java (ComplexityCatalog) and verified by ComplexityClaimsTest. */
export interface ComplexityDetails {
  notation: string;
  timeFormula: string;
  timeSteps: string[];
  bestCase: string;
  averageCase: string;
  worstCase: string;
  spaceFormula: string;
  spaceSteps: string[];
  example: string;
  optimizations: string[];
}

export type LabStatus = 'SOLVED' | 'NO_SOLUTION_WITHIN_DEPTH' | 'LIMIT_REACHED' | 'CANCELLED';

export interface LabResult {
  algorithmId: string;
  algorithmName: string;
  status: LabStatus;
  solutionMoves: string;
  solutionLength: number;
  provenOptimal: boolean;
  stopReason: string | null;
  generated: number;
  expanded: number;
  visited: number;
  pruned: number;
  duplicates: number;
  backtracks: number;
  peakFrontier: number;
  executionMillis: number;
  memoryEstimateBytes: number;
  heapDeltaBytes: number;
  solutionNodeIds: number[];
  events?: LabEvent[];
  eventsTruncated?: boolean;
  nodes?: LabNode[];
  nodesTruncated?: boolean;
  solutionStates?: StateView[];
}

export interface JobView {
  jobId: string;
  kind: 'run' | 'compare';
  algorithm: string;
  state: 'RUNNING' | 'DONE';
  cancelRequested: boolean;
  error: string | null;
  result?: LabResult;
  comparison?: LabResult[];
}

export interface SearchLimitsInput {
  maxStates: number;
  maxMillis: number;
  maxDepth: number;
}
