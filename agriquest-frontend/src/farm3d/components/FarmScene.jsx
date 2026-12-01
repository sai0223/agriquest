/* ═══════════════════════════════════════════════════════════════
   FarmScene — Main 3D Canvas with camera, lights, controls
   Connects IrrigationSystem to borewell state
   ═══════════════════════════════════════════════════════════════ */
import React, { Suspense, useEffect, useRef, useState } from 'react';
import { Canvas, useThree } from '@react-three/fiber';
import { ContactShadows, OrbitControls } from '@react-three/drei';
import { gsap } from 'gsap';
import FarmTerrain from './FarmTerrain.jsx';
import FarmPlot, { getPlotPosition } from './FarmPlot.jsx';
import FarmEnvironment from './FarmEnvironment.jsx';
import Farmer3D from './Farmer3D.jsx';
import IrrigationSystem from './IrrigationSystem.jsx';
import { useFarmState } from '../simulation/farmState.jsx';

function getSceneQuality() {
  const memory = navigator.deviceMemory || 4;
  const cores = navigator.hardwareConcurrency || 4;
  const reducedMotion = window.matchMedia?.('(prefers-reduced-motion: reduce)').matches;

  if (cores <= 2 || memory <= 2) {
    return {
      mode: 'fallback',
      dpr: [1, 1.25],
      shadows: false,
      shadowMapSize: 512,
      fogNear: 18,
      fogFar: 58,
      lightIntensity: 1.15,
      contactShadows: false,
      contactShadowOpacity: 0,
      contactShadowResolution: 256,
      reducedMotion,
    };
  }

  if (cores <= 4 || memory <= 4) {
    return {
      mode: 'balanced',
      dpr: [1, 1.5],
      shadows: 'soft',
      shadowMapSize: 1024,
      fogNear: 22,
      fogFar: 66,
      lightIntensity: 1.3,
      contactShadows: true,
      contactShadowOpacity: 0.3,
      contactShadowResolution: 512,
      reducedMotion,
    };
  }

  return {
    mode: 'high',
    dpr: [1, 2],
    shadows: 'soft',
    shadowMapSize: 2048,
    fogNear: 24,
    fogFar: 72,
    lightIntensity: 1.5,
    contactShadows: true,
    contactShadowOpacity: 0.38,
    contactShadowResolution: 1024,
    reducedMotion,
  };
}

/* ─── Error Boundary for 3D components ────────────────────── */
class Scene3DErrorBoundary extends React.Component {
  constructor(props) {
    super(props);
    this.state = { hasError: false, error: null };
  }
  static getDerivedStateFromError(error) {
    return { hasError: true, error };
  }
  componentDidCatch(error, info) {
    console.error('3D Scene Error:', error, info);
  }
  render() {
    if (this.state.hasError) {
      return (
        <group>
          <ambientLight intensity={0.5} />
          <mesh position={[0, 1, 0]}>
            <boxGeometry args={[2, 2, 2]} />
            <meshStandardMaterial color="red" wireframe />
          </mesh>
        </group>
      );
    }
    return this.props.children;
  }
}

/* ─── Plots Grid ──────────────────────────────────────────── */
function FarmPlots() {
  const { state } = useFarmState();

  return (
    <group>
      {Object.values(state.plots).map(plot => (
        <FarmPlot key={plot.id} plot={plot} />
      ))}
    </group>
  );
}

/* ─── Irrigation connected to borewell ────────────────────── */
function FarmIrrigation() {
  const { state } = useFarmState();

  return (
    <IrrigationSystem
      isActive={state.borewellActive}
      plots={state.plots}
      flowProgress={state.borewellFlowProgress}
      waterLevel={state.borewellWaterLevel}
    />
  );
}

function FarmCameraFocus({ reducedMotion }) {
  const { state } = useFarmState();
  const { camera, controls } = useThree();
  const selectedPlot = state.selectedPlotId ? state.plots[state.selectedPlotId] : null;
  const selectedPlotId = state.selectedPlotId;
  const row = selectedPlot?.row;
  const col = selectedPlot?.col;

  useEffect(() => {
    if (reducedMotion || !selectedPlotId || row == null || col == null || !controls) return undefined;

    const [x, , z] = getPlotPosition(row, col);
    const wasEnabled = controls.enabled;
    controls.enabled = false;
    const timeline = gsap.timeline({ defaults: { duration: 0.65, ease: 'power2.out' } });

    timeline
      .to(camera.position, { x: x + 5, y: 7, z: z + 5 }, 0)
      .to(controls.target, {
        x,
        y: 0,
        z,
        onUpdate: () => controls.update(),
      }, 0)
      .eventCallback('onComplete', () => {
        controls.enabled = wasEnabled;
      });

    return () => {
      timeline.kill();
      controls.enabled = wasEnabled;
    };
  }, [camera, col, controls, reducedMotion, row, selectedPlotId]);

  return null;
}

/* ─── Main Scene Content (inside Canvas) ──────────────────── */
function SceneContent({ quality }) {
  return (
    <>
      {/* Environment (lights, sky, trees) — outside Suspense since Sky can suspend */}
      <Scene3DErrorBoundary>
        <FarmEnvironment quality={quality} />
      </Scene3DErrorBoundary>

      {quality.contactShadows && (
        <ContactShadows
          position={[0, 0.01, 0]}
          opacity={quality.contactShadowOpacity}
          scale={22}
          blur={2.5}
          far={10}
          resolution={quality.contactShadowResolution}
          color="#152016"
        />
      )}

      {/* Main farm content */}
      <Scene3DErrorBoundary>
        <FarmTerrain />
        <FarmPlots />
      </Scene3DErrorBoundary>

      <Scene3DErrorBoundary>
        <FarmIrrigation />
      </Scene3DErrorBoundary>

      <Scene3DErrorBoundary>
        <Farmer3D />
      </Scene3DErrorBoundary>

      <FarmCameraFocus reducedMotion={quality.reducedMotion} />

      <OrbitControls
        makeDefault
        target={[0, 0, 0]}
        minPolarAngle={0.2}
        maxPolarAngle={Math.PI / 2.3}
        minDistance={5}
        maxDistance={28}
        enableDamping
        dampingFactor={0.08}
        rotateSpeed={0.6}
        panSpeed={0.6}
        zoomSpeed={0.8}
      />
    </>
  );
}

/* ─── Main Scene Component ────────────────────────────────── */
export default function FarmScene() {
  const sceneRef = useRef(null);
  const [quality] = useState(getSceneQuality);

  useEffect(() => {
    if (quality.reducedMotion) {
      gsap.set(sceneRef.current, { opacity: 1, y: 0 });
      return undefined;
    }

    const context = gsap.context(() => {
      gsap.fromTo(sceneRef.current,
        { opacity: 0, y: 14 },
        { opacity: 1, y: 0, duration: 0.9, ease: 'power3.out' },
      );
    }, sceneRef);

    return () => context.revert();
  }, [quality.reducedMotion]);

  return (
    <div ref={sceneRef} className="farm3d-canvas-container">
      <Canvas
        shadows={quality.shadows}
        dpr={quality.dpr}
        camera={{
          position: [12, 14, 12],
          fov: 45,
          near: 0.1,
          far: 200,
        }}
        gl={{
          antialias: true,
          powerPreference: 'high-performance',
          toneMapping: 3,
          toneMappingExposure: 1.0,
        }}
        style={{ background: '#87ceeb' }}
      >
        <Suspense fallback={null}>
          <SceneContent quality={quality} />
        </Suspense>
      </Canvas>
    </div>
  );
}
