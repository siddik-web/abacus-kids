import { useEffect, useState } from 'react';
import { useSettings } from './store/settings';

const QUERY = '(prefers-reduced-motion: reduce)';

/** True when the device asks for less motion, or a parent turned animations off. */
export function useReducedMotion(): boolean {
  const forced = useSettings((s) => s.reduceMotion);
  const [system, setSystem] = useState(() => (typeof window !== 'undefined' && typeof window.matchMedia === 'function' ? window.matchMedia(QUERY).matches : false));

  useEffect(() => {
    if (typeof window.matchMedia !== 'function') return;
    const mq = window.matchMedia(QUERY);
    const onChange = () => setSystem(mq.matches);
    mq.addEventListener?.('change', onChange);
    return () => mq.removeEventListener?.('change', onChange);
  }, []);

  return forced || system;
}
