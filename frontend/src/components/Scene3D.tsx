import { Canvas, useFrame } from '@react-three/fiber';
import { useEffect, useMemo, useRef } from 'react';
import * as THREE from 'three';
import type { Dir, SessionView } from '../api/types';
import {
  ROLL_SECONDS,
  cellCentre,
  easeInOutCubic,
  rollAxis,
  rollPivot,
  rollTargetAngle,
  type Vec3,
} from '../game/rollMath';

export interface RollAnimation {
  id: number;
  dir: Dir;
  /** Session state after the roll. Shown once the animation finishes. */
  to: SessionView;
}

interface SceneProps {
  /** The state currently drawn. Lags the latest state while a roll is animating. */
  view: SessionView;
  roll: RollAnimation | null;
  onRollDone: (roll: RollAnimation) => void;
}

/**
 * Material index inside three.js BoxGeometry is [+x, -x, +y, -y, +z, -z].
 * Board coordinates map to world as x = column, z = row, so NORTH is -z.
 */
const MATERIAL_FOR_SLOT: Record<string, number> = {
  EAST: 0,
  WEST: 1,
  TOP: 2,
  BOTTOM: 3,
  SOUTH: 4,
  NORTH: 5,
};

export const BLUE = '#2f7bff';
export const WHITE = '#e9eef8';
const TILE = '#16213d';

function Board({ view }: { view: SessionView }) {
  const tileGeometry = useMemo(() => new THREE.BoxGeometry(0.94, 0.2, 0.94), []);
  const blueMat = useMemo(
    () => new THREE.MeshStandardMaterial({ color: BLUE, emissive: BLUE, emissiveIntensity: 0.55 }),
    [],
  );
  const tileMat = useMemo(() => new THREE.MeshStandardMaterial({ color: TILE, roughness: 0.8 }), []);

  return (
    <group>
      {view.board.flatMap((row, r) =>
        row.map((blue, c) => (
          <mesh
            key={`${r}-${c}`}
            geometry={tileGeometry}
            material={blue ? blueMat : tileMat}
            position={[c, -0.1, r]}
          />
        )),
      )}
    </group>
  );
}

function Cube({ view, roll, onRollDone }: Omit<SceneProps, 'view'> & { view: SessionView }) {
  const outer = useRef<THREE.Group>(null);
  const elapsed = useRef(0);
  const finished = useRef(false);
  const latestDone = useRef(onRollDone);
  latestDone.current = onRollDone;

  const { row, col } = view.cube;
  const pivot: Vec3 = roll ? rollPivot(roll.dir, row, col) : [col, 0, row];
  const centre = cellCentre(row, col);
  const offset: Vec3 = [centre[0] - pivot[0], centre[1] - pivot[1], centre[2] - pivot[2]];

  const materials = useMemo(
    () => ({
      blue: new THREE.MeshStandardMaterial({ color: BLUE, emissive: BLUE, emissiveIntensity: 0.6, roughness: 0.3 }),
      white: new THREE.MeshStandardMaterial({ color: WHITE, roughness: 0.35 }),
    }),
    [],
  );

  const faceMaterials = useMemo(() => {
    const list: THREE.Material[] = new Array(6);
    view.slotNames.forEach((name, i) => {
      list[MATERIAL_FOR_SLOT[name]] = view.slotBlue[i] ? materials.blue : materials.white;
    });
    return list;
  }, [view.slotNames, view.slotBlue, materials]);

  const geometry = useMemo(() => new THREE.BoxGeometry(0.98, 0.98, 0.98), []);

  // Reset the rotation when a roll starts or ends, so the cube always rests at its logical pose.
  useEffect(() => {
    elapsed.current = 0;
    finished.current = false;
    if (outer.current) outer.current.rotation.set(0, 0, 0);
  }, [roll?.id]);

  useFrame((_, delta) => {
    if (!roll || !outer.current || finished.current) return;
    elapsed.current += delta;
    const t = Math.min(1, elapsed.current / ROLL_SECONDS);
    const angle = rollTargetAngle(roll.dir) * easeInOutCubic(t);
    if (rollAxis(roll.dir) === 'x') {
      outer.current.rotation.set(angle, 0, 0);
    } else {
      outer.current.rotation.set(0, 0, angle);
    }
    if (t >= 1) {
      finished.current = true;
      latestDone.current(roll);
    }
  });

  return (
    <group ref={outer} position={pivot}>
      <group position={offset}>
        <mesh geometry={geometry} material={faceMaterials} />
      </group>
    </group>
  );
}

function Highlight({ row, col }: { row: number; col: number }) {
  return (
    <mesh position={[col, 0.02, row]} rotation={[-Math.PI / 2, 0, 0]}>
      <ringGeometry args={[0.56, 0.64, 40]} />
      <meshBasicMaterial color="#f5b942" transparent opacity={0.9} />
    </mesh>
  );
}

export default function Scene3D({ view, roll, onRollDone }: SceneProps) {
  const cx = (view.cols - 1) / 2;
  const cz = (view.rows - 1) / 2;
  const span = Math.max(view.rows, view.cols);
  const camPos: [number, number, number] = [cx, span * 1.05 + 2.5, cz + span * 0.85 + 3];

  return (
    <Canvas
      className="scene"
      camera={{ position: camPos, fov: 38 }}
      dpr={[1, 2]}
      onCreated={({ camera }) => camera.lookAt(cx, 0, cz)}
      gl={{ antialias: true, alpha: true }}
    >
      <ambientLight intensity={0.55} />
      <directionalLight position={[4, 10, 6]} intensity={1.1} />
      <pointLight position={[cx, 6, cz]} intensity={0.8} color="#7aa7ff" />
      <Board view={view} />
      <Highlight row={view.cube.row} col={view.cube.col} />
      <Cube view={view} roll={roll} onRollDone={onRollDone} />
    </Canvas>
  );
}
