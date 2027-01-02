import { Canvas, useFrame } from '@react-three/fiber';
import { useMemo, useRef } from 'react';
import * as THREE from 'three';
import { easeInOutCubic } from '../game/rollMath';
import { BLUE, WHITE } from './Scene3D';

/**
 * Decorative hero cube for the title screen. It only animates: it rocks over one edge, then rests,
 * and it turns slowly. It has no link to the game session, the API or the rules, so it cannot change game state.
 */

const CUBE_SIZE = 1.6;
const ROLL_SEC = 0.9;
const HOLD_SEC = 1.3;
const HALF_CYCLE = ROLL_SEC + HOLD_SEC;
const CYCLE = 2 * HALF_CYCLE;
const TIP = -Math.PI / 2;

/** Rocking angle in radians at time t seconds: 0 → TIP → 0, then repeats. Always within [TIP, 0]. */
export function rockAngle(t: number): number {
  const c = ((t % CYCLE) + CYCLE) % CYCLE;
  if (c < ROLL_SEC) return TIP * easeInOutCubic(c / ROLL_SEC);
  if (c < HALF_CYCLE) return TIP;
  if (c < HALF_CYCLE + ROLL_SEC) return TIP * (1 - easeInOutCubic((c - HALF_CYCLE) / ROLL_SEC));
  return 0;
}

function Cube({ still }: { still: boolean }) {
  const spin = useRef<THREE.Group>(null);
  const rock = useRef<THREE.Group>(null);

  const materials = useMemo(() => {
    const blue = new THREE.MeshStandardMaterial({ color: BLUE, emissive: BLUE, emissiveIntensity: 0.35, roughness: 0.3 });
    const white = new THREE.MeshStandardMaterial({ color: WHITE, roughness: 0.35 });
    // BoxGeometry face order: +x, -x, +y, -y, +z, -z. The top face is white, the others blue.
    return [blue, blue, white, blue, blue, blue];
  }, []);
  const geometry = useMemo(() => new THREE.BoxGeometry(CUBE_SIZE, CUBE_SIZE, CUBE_SIZE), []);

  useFrame(({ clock }) => {
    const t = clock.getElapsedTime();
    if (spin.current) {
      spin.current.rotation.y = still ? 0.6 : t * 0.35;
      spin.current.position.y = still ? 0 : Math.sin(t * 1.6) * 0.06;
    }
    if (rock.current) rock.current.rotation.x = still ? 0 : rockAngle(t);
  });

  // Pivot on the bottom front edge. The inner group offsets the cube so its centre sits at the origin at rest.
  const pivotY = -CUBE_SIZE / 2;
  const pivotZ = CUBE_SIZE / 2;
  return (
    <group ref={spin}>
      <group ref={rock} position={[0, pivotY, pivotZ]}>
        <group position={[0, CUBE_SIZE / 2, -CUBE_SIZE / 2]}>
          <mesh geometry={geometry} material={materials} />
        </group>
      </group>
    </group>
  );
}

export default function HeroCube({ still = false }: { still?: boolean }) {
  return (
    <Canvas
      className="hero-canvas"
      camera={{ position: [0, 0.7, 5.2], fov: 36 }}
      dpr={[1, 2]}
      gl={{ antialias: true, alpha: true }}
    >
      <ambientLight intensity={0.6} />
      <directionalLight position={[4, 8, 6]} intensity={1.2} />
      <pointLight position={[-3, 2, 3]} intensity={0.9} color="#7aa7ff" />
      <Cube still={still} />
      <mesh position={[0, -1.7, 0]} rotation={[-Math.PI / 2, 0, 0]}>
        <ringGeometry args={[1.1, 1.28, 72]} />
        <meshBasicMaterial color="#f5b942" transparent opacity={0.35} />
      </mesh>
    </Canvas>
  );
}
