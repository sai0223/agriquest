import { useRef } from 'react';
import { TutorContext } from './tutor';

export function TutorProvider({ children }) {
  const reader = useRef(new Map());
  return <TutorContext.Provider value={reader}>{children}</TutorContext.Provider>;
}

