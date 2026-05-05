/**
 * Idle Timeout Manager
 * 
 * Monitors user activity and automatically logs out after a configured period of inactivity.
 * Implements US 01 requirement: "Session timeout must auto-logout after inactivity"
 */

type IdleTimeoutCallback = () => void;
type WarningCallback = (remainingSeconds: number) => void;

class IdleTimeoutManager {
  private timeoutId: NodeJS.Timeout | null = null;
  private warningTimeoutId: NodeJS.Timeout | null = null;
  private intervalId: NodeJS.Timeout | null = null;
  private idleTimeMs: number;
  private warningTimeMs: number;
  private onTimeout: IdleTimeoutCallback | null = null;
  private onWarning: WarningCallback | null = null;
  private isActive: boolean = false;
  private lastActivityTime: number = Date.now();

  // Events that indicate user activity
  private readonly activityEvents = [
    'mousedown',
    'mousemove',
    'keypress',
    'scroll',
    'touchstart',
    'click',
  ];

  constructor(idleMinutes: number = 30, warningMinutes: number = 2) {
    this.idleTimeMs = idleMinutes * 60 * 1000;
    this.warningTimeMs = warningMinutes * 60 * 1000;
  }

  /**
   * Start monitoring user activity
   */
  start(onTimeout: IdleTimeoutCallback, onWarning?: WarningCallback): void {
    if (this.isActive) {
      return;
    }

    this.onTimeout = onTimeout;
    this.onWarning = onWarning || null;
    this.isActive = true;
    this.lastActivityTime = Date.now();

    // Bind activity listeners
    this.activityEvents.forEach(event => {
      window.addEventListener(event, this.handleActivity, { passive: true });
    });

    // Start the idle timer
    this.resetTimer();
  }

  /**
   * Stop monitoring and clean up
   */
  stop(): void {
    if (!this.isActive) {
      return;
    }

    this.isActive = false;

    // Remove activity listeners
    this.activityEvents.forEach(event => {
      window.removeEventListener(event, this.handleActivity);
    });

    // Clear all timers
    this.clearTimers();
  }

  /**
   * Reset the idle timer (called on user activity)
   */
  private resetTimer = (): void => {
    this.clearTimers();

    if (!this.isActive) {
      return;
    }

    // Set warning timer (shows warning before logout)
    if (this.onWarning && this.warningTimeMs < this.idleTimeMs) {
      const warningDelay = this.idleTimeMs - this.warningTimeMs;
      this.warningTimeoutId = setTimeout(() => {
        this.startWarningCountdown();
      }, warningDelay);
    }

    // Set main timeout timer
    this.timeoutId = setTimeout(() => {
      this.handleTimeout();
    }, this.idleTimeMs);
  };

  /**
   * Start countdown warning before logout
   */
  private startWarningCountdown(): void {
    if (!this.onWarning) {
      return;
    }

    let remainingSeconds = Math.floor(this.warningTimeMs / 1000);
    this.onWarning(remainingSeconds);

    // Update warning every second
    this.intervalId = setInterval(() => {
      remainingSeconds--;
      if (remainingSeconds > 0 && this.onWarning) {
        this.onWarning(remainingSeconds);
      } else {
        this.clearInterval();
      }
    }, 1000);
  }

  /**
   * Handle user activity
   */
  private handleActivity = (): void => {
    this.lastActivityTime = Date.now();
    this.resetTimer();
  };

  /**
   * Handle idle timeout
   */
  private handleTimeout(): void {
    this.stop();
    if (this.onTimeout) {
      this.onTimeout();
    }
  }

  /**
   * Clear all timers
   */
  private clearTimers(): void {
    if (this.timeoutId) {
      clearTimeout(this.timeoutId);
      this.timeoutId = null;
    }
    if (this.warningTimeoutId) {
      clearTimeout(this.warningTimeoutId);
      this.warningTimeoutId = null;
    }
    this.clearInterval();
  }

  /**
   * Clear interval timer
   */
  private clearInterval(): void {
    if (this.intervalId) {
      clearInterval(this.intervalId);
      this.intervalId = null;
    }
  }

  /**
   * Get time since last activity in milliseconds
   */
  getIdleTime(): number {
    return Date.now() - this.lastActivityTime;
  }

  /**
   * Check if currently active
   */
  isMonitoring(): boolean {
    return this.isActive;
  }

  /**
   * Manually trigger timeout (for testing)
   */
  triggerTimeout(): void {
    this.handleTimeout();
  }
}

// Singleton instance
let idleTimeoutManager: IdleTimeoutManager | null = null;

/**
 * Get or create the idle timeout manager instance
 */
export function getIdleTimeoutManager(idleMinutes?: number, warningMinutes?: number): IdleTimeoutManager {
  if (!idleTimeoutManager) {
    idleTimeoutManager = new IdleTimeoutManager(idleMinutes, warningMinutes);
  }
  return idleTimeoutManager;
}

/**
 * Destroy the idle timeout manager instance
 */
export function destroyIdleTimeoutManager(): void {
  if (idleTimeoutManager) {
    idleTimeoutManager.stop();
    idleTimeoutManager = null;
  }
}

export default IdleTimeoutManager;
