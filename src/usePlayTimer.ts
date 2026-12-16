import { useEffect, useRef } from 'react';

/**
 * Counts seconds while `active` is true and the page is visible, and reports them when
 * `active` turns false (or the component unmounts). A tab left open in the background
 * does not count as play time.
 */
export function usePlayTimer(active: boolean, onFlush: (seconds: number) => void) {
  const flush = useRef(onFlush);
  useEffect(() => {
    flush.current = onFlush;
  });

  useEffect(() => {
    if (!active) return;
    let seconds = 0;
    const id = setInterval(() => {
      if (document.visibilityState === 'visible') seconds += 1;
    }, 1000);
    return () => {
      clearInterval(id);
      if (seconds > 0) flush.current(seconds);
    };
  }, [active]);
}
