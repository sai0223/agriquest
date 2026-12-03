import { createContext, useContext, useLayoutEffect } from 'react';
import { useLocation } from 'react-router-dom';

export const TutorContext = createContext(null);

// Register the committed page's getter. Updating it never renders the widget or calls the API.
export function useTutorPage(read) {
  const reader = useContext(TutorContext);
  const { key } = useLocation();
  useLayoutEffect(() => {
    const registry = reader.current;
    registry.set(read, key);
    return () => registry.delete(read);
  }, [reader, key, read]);
}

export function useTutorSnapshot() {
  const reader = useContext(TutorContext);
  const { pathname, key } = useLocation();
  return () => ({
    route: pathname.replace(/\/$/, '') || '/',
    capturedAt: Date.now(),
    ...Object.assign({}, ...Array.from(reader.current, ([read, owner]) => owner === key ? read() : {})),
  });
}
