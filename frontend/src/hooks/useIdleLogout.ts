import { useEffect, useRef } from 'react';

/**
 * Auto-logout after `timeoutMs` of user inactivity.
 *
 * Activity = mouse move, keydown, click, scroll, touch, visibility change.
 * A warning callback fires `warnBeforeMs` before actual logout so UI can toast the user.
 *
 * Disabled when `enabled=false` (e.g. user not logged in) — no listeners attached.
 */
export function useIdleLogout(opts: {
  enabled: boolean;
  timeoutMs: number;
  warnBeforeMs?: number;
  onWarn?: () => void;
  onLogout: () => void;
}) {
  const { enabled, timeoutMs, warnBeforeMs = 60_000, onWarn, onLogout } = opts;
  const warnTimer = useRef<number | null>(null);
  const logoutTimer = useRef<number | null>(null);

  useEffect(() => {
    if (!enabled) return;

    const clear = () => {
      if (warnTimer.current !== null) window.clearTimeout(warnTimer.current);
      if (logoutTimer.current !== null) window.clearTimeout(logoutTimer.current);
    };

    const reset = () => {
      clear();
      if (onWarn && warnBeforeMs < timeoutMs) {
        warnTimer.current = window.setTimeout(onWarn, timeoutMs - warnBeforeMs);
      }
      logoutTimer.current = window.setTimeout(onLogout, timeoutMs);
    };

    const windowEvents = ['mousemove', 'mousedown', 'keydown', 'scroll', 'touchstart'] as const;
    windowEvents.forEach((ev) => window.addEventListener(ev, reset, { passive: true }));
    document.addEventListener('visibilitychange', reset);
    reset();

    return () => {
      clear();
      windowEvents.forEach((ev) => window.removeEventListener(ev, reset));
      document.removeEventListener('visibilitychange', reset);
    };
  }, [enabled, timeoutMs, warnBeforeMs, onWarn, onLogout]);
}
