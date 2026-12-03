import { useEffect } from 'react';
import { useThree } from '@react-three/fiber';

import { capture } from './farmCapture.js';

export function FarmCapture() {
  const {gl,scene,camera}=useThree();
  useEffect(()=>{
    const take=event=>event.detail.receive(capture(gl,scene,camera));
    window.addEventListener('agriquest:capture-farm',take);
    return ()=>window.removeEventListener('agriquest:capture-farm',take);
  },[gl,scene,camera]);
  return null;
}
