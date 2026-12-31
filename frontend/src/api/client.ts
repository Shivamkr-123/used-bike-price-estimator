import type { ProblemDetailError } from './types';

const API_BASE_URL = (import.meta.env.VITE_API_BASE_URL as string | undefined)
  ?.replace(/\/$/, '') || 'http://localhost:8080/api/v1';

const TOKEN_KEY = 'bikevalue_token';
const USER_KEY = 'bikevalue_username';
const SLOW_REQUEST_MS = 3000;

let activeSlowCount = 0;
const slowListeners = new Set<(wakingUp: boolean) => void>();

export function subscribeWakingUp(listener: (wakingUp: boolean) => void): () => void {
  slowListeners.add(listener);
  listener(activeSlowCount > 0);
  return () => {
    slowListeners.delete(listener);
  };
}

function notifySlow(delta: number) {
  activeSlowCount = Math.max(0, activeSlowCount + delta);
  const waking = activeSlowCount > 0;
  slowListeners.forEach((fn) => fn(waking));
}

export class ApiError extends Error {
  status: number;
  fieldErrors?: Record<string, string>;

  constructor(message: string, status: number, fieldErrors?: Record<string, string>) {
    super(message);
    this.status = status;
    this.fieldErrors = fieldErrors;
  }
}

export function getStoredToken(): string | null {
  return localStorage.getItem(TOKEN_KEY);
}

export async function apiRequest<T>(
  path: string,
  options: RequestInit = {}
): Promise<T> {
  const headers = new Headers(options.headers);
  if (options.body && !headers.has('Content-Type')) {
    headers.set('Content-Type', 'application/json');
  }
  const token = getStoredToken();
  if (token && !headers.has('Authorization')) {
    headers.set('Authorization', `Bearer ${token}`);
  }

  let markedSlow = false;
  const timer = window.setTimeout(() => {
    markedSlow = true;
    notifySlow(1);
  }, SLOW_REQUEST_MS);

  try {
    const response = await fetch(`${API_BASE_URL}${path}`, {
      ...options,
      headers,
    });

    if (!response.ok) {
      if (response.status === 401 && path !== '/auth/login' && token) {
        localStorage.removeItem(TOKEN_KEY);
        localStorage.removeItem(USER_KEY);
        if (window.location.pathname !== '/login') {
          window.location.assign('/login');
        }
      }

      let message = `Request failed (${response.status})`;
      let fieldErrors: Record<string, string> | undefined;
      try {
        const problem = (await response.json()) as ProblemDetailError;
        message = problem.detail || problem.title || message;
        fieldErrors = problem.fieldErrors;
      } catch {
        // non-JSON error body
      }
      throw new ApiError(message, response.status, fieldErrors);
    }

    return (await response.json()) as T;
  } finally {
    window.clearTimeout(timer);
    if (markedSlow) {
      notifySlow(-1);
    }
  }
}
