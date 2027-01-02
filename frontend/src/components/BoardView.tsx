import type { StateView } from '../api/types';

/** Top-down view of a board state: blue tiles, and the cube's cell. Colours come from the backend state. */
export default function BoardView({ state }: { state: StateView }) {
  const blue = new Set(state.blueTiles);
  const cells = [];
  for (let r = 0; r < state.rows; r++) {
    for (let c = 0; c < state.cols; c++) {
      const idx = r * state.cols + c;
      const isCube = state.cube.row === r && state.cube.col === c;
      cells.push(
        <div
          key={idx}
          className={`cell ${blue.has(idx) ? 'blue' : ''} ${isCube ? 'cube-here' : ''}`}
          title={`row ${r}, col ${c}`}
        >
          {isCube ? 'C' : ''}
        </div>,
      );
    }
  }
  return (
    <div className="board-view" style={{ gridTemplateColumns: `repeat(${state.cols}, 1fr)` }}>
      {cells}
    </div>
  );
}
