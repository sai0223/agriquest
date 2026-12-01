import React, { Suspense } from 'react';
import { useGLTF } from '@react-three/drei';

class FarmAssetBoundary extends React.Component {
  constructor(props) {
    super(props);
    this.state = { hasError: false };
  }

  static getDerivedStateFromError() {
    return { hasError: true };
  }

  render() {
    if (this.state.hasError) return this.props.fallback;
    return this.props.children;
  }
}

function FarmAssetModel({ src, position, rotation, scale }) {
  const { scene } = useGLTF(src);

  return (
    <primitive
      object={scene}
      position={position}
      rotation={rotation}
      scale={scale}
      castShadow
      receiveShadow
    />
  );
}

export default function FarmAsset({ src, fallback, position = [0, 0, 0], rotation = [0, 0, 0], scale = 1 }) {
  const enabled = import.meta.env.VITE_ENABLE_FARM_ASSETS === 'true';

  if (!enabled) return fallback;

  return (
    <FarmAssetBoundary fallback={fallback}>
      <Suspense fallback={fallback}>
        <FarmAssetModel
          src={src}
          position={position}
          rotation={rotation}
          scale={scale}
        />
      </Suspense>
    </FarmAssetBoundary>
  );
}
