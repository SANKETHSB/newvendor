/**
 * Single source of truth for all error handling on the frontend.
 *
 * The backend always returns (for non-2xx):
 *   { success:false, error, message, fieldErrors?, status, timestamp }
 *
 * This module:
 *   - extracts a short, user-facing message from any caught error (Axios, native, unknown).
 *   - extracts field-level errors for form highlighting.
 *   - offers `showError(err)` which toasts a friendly message instead of a stack trace.
 *
 * Import anywhere:
 *   import { getErrorMessage, getFieldErrors, showError } from '../utils/errorHandler';
 */

import axios, { AxiosError } from 'axios';
import toast from 'react-hot-toast';
import type { ErrorResponse } from '../types';

// =============================================================
//                        MESSAGE CATALOG
// =============================================================
// Short friendly messages used when the backend didn't include one,
// or for purely client-side failures (network down, timeouts, etc.).
// Mirror of the backend ValidationMessages ERR_* keys.
export const ERR_MESSAGES = {
  network: 'Cannot reach the server. Check your internet connection and try again.',
  timeout: 'The server took too long to respond. Please try again.',
  canceled: 'Request was canceled.',
  unauthorized: 'Please sign in to continue.',
  sessionExpired: 'Your session has expired. Please sign in again.',
  forbidden: "You don't have permission to perform this action.",
  notFound: 'The requested record was not found.',
  conflict: 'A record with the same details already exists.',
  validation: 'Some fields are invalid. Please review and try again.',
  tooLarge: 'The uploaded file is too large (maximum 10 MB).',
  serverError: 'Something went wrong on our side. Please try again shortly.',
  invalidCredentials: 'Invalid email or password.',
  accountLocked: 'Your account is locked. Please contact the administrator.',
  unknown: 'An unexpected error occurred.',
} as const;

// =============================================================
//                        TYPE GUARDS
// =============================================================

function isAxiosError(err: unknown): err is AxiosError<ErrorResponse> {
  return axios.isAxiosError(err);
}

// =============================================================
//                        PUBLIC API
// =============================================================

/**
 * Return a short, user-facing message describing `err`. Never throws.
 * Prefers the backend's `message` field over any technical exception text.
 */
export function getErrorMessage(err: unknown): string {
  // 1. Axios errors ------------------------------------------------
  if (isAxiosError(err)) {
    // no response => network / CORS / offline
    if (!err.response) {
      if (err.code === 'ECONNABORTED' || err.code === 'ETIMEDOUT') return ERR_MESSAGES.timeout;
      if (err.code === 'ERR_CANCELED') return ERR_MESSAGES.canceled;
      return ERR_MESSAGES.network;
    }

    const body = err.response.data as Partial<ErrorResponse> | undefined;

    // backend sent a structured error? use its message
    if (body?.message && typeof body.message === 'string' && body.message.trim() !== '') {
      return body.message;
    }
    // fallback: first field error if any
    if (body?.fieldErrors) {
      const first = Object.values(body.fieldErrors).find(Boolean);
      if (first) return first;
    }
    // fallback to status-based friendly message
    return statusToMessage(err.response.status);
  }

  // 2. Native Error objects ---------------------------------------
  if (err instanceof Error && err.message) {
    // hide technical stuff; keep short
    return trimNoise(err.message);
  }

  // 3. Plain string thrown -----------------------------------------
  if (typeof err === 'string' && err.trim() !== '') {
    return trimNoise(err);
  }

  return ERR_MESSAGES.unknown;
}

/**
 * Extract { field: message } from a backend validation response.
 * Returns an empty object if the error isn't a validation failure.
 */
export function getFieldErrors(err: unknown): Record<string, string> {
  if (!isAxiosError(err) || !err.response) return {};
  const body = err.response.data as Partial<ErrorResponse> | undefined;
  return body?.fieldErrors ?? {};
}

/**
 * Toast the friendly message for `err`. Good default in `.catch()` blocks.
 * Pass `{ silent: true }` to suppress (useful when a parent handles it).
 */
export function showError(err: unknown, opts?: { silent?: boolean }): string {
  const msg = getErrorMessage(err);
  if (!opts?.silent) toast.error(msg);
  // also log full error to devtools console so debugging is still possible
  if (typeof window !== 'undefined' && window.location.hostname === 'localhost') console.error('[error]', err);
  return msg;
}

/**
 * Convenience: returns true if the error is a 401 (auth required / expired).
 */
export function isAuthError(err: unknown): boolean {
  return isAxiosError(err) && err.response?.status === 401;
}

/**
 * Convenience: returns true if the error is a 400 with fieldErrors.
 */
export function isValidationError(err: unknown): boolean {
  return (
    isAxiosError(err) &&
    err.response?.status === 400 &&
    !!(err.response.data as Partial<ErrorResponse>)?.fieldErrors
  );
}

// =============================================================
//                        INTERNAL HELPERS
// =============================================================

function statusToMessage(status: number): string {
  switch (status) {
    case 400: return ERR_MESSAGES.validation;
    case 401: return ERR_MESSAGES.unauthorized;
    case 403: return ERR_MESSAGES.forbidden;
    case 404: return ERR_MESSAGES.notFound;
    case 409: return ERR_MESSAGES.conflict;
    case 413: return ERR_MESSAGES.tooLarge;
    case 422: return ERR_MESSAGES.validation;
    case 429: return 'Too many requests — please wait a moment and try again.';
    case 500:
    case 502:
    case 503:
    case 504:
      return ERR_MESSAGES.serverError;
    default:
      return ERR_MESSAGES.unknown;
  }
}

/** Strip long/technical noise like Java stack traces or HTML bodies. */
function trimNoise(s: string): string {
  const firstLine = s.split('\n')[0] ?? s;
  // remove anything that looks like a package path (e.g. com.infosys.vms.Foo)
  const cleaned = firstLine.replace(/\b[a-z]+(?:\.[a-z0-9_]+){2,}\b/gi, '').trim();
  return cleaned.length > 160 ? cleaned.slice(0, 157) + '…' : cleaned || ERR_MESSAGES.unknown;
}
