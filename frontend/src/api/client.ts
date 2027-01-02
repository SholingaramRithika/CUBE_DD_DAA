import type { Dir, HintResponse, MoveResponse, PuzzleSummary, SessionView } from './types';

export class ApiError extends Error {
  readonly status: number;
  readonly code: string;

  constructor(status: number, code: string, message: string) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
    this.code = code;
  }
}

export type Fetch = (input: string, init?: RequestInit) => Promise<Response>;

/** Thin wrapper over the REST API. Holds no game rules; it only sends requests and reports errors. */
export function createApi(fetchImpl: Fetch = (i, init) => fetch(i, init), base = '/api') {
  async function request<T>(method: 'GET' | 'POST', path: string, body?: unknown): Promise<T> {
    const init: RequestInit = { method, headers: {} };
    if (body !== undefined) {
      (init.headers as Record<string, string>)['Content-Type'] = 'application/json';
      init.body = JSON.stringify(body);
    }
    let res: Response;
    try {
      res = await fetchImpl(base + path, init);
    } catch {
      throw new ApiError(0, 'NETWORK', 'Cannot reach the CUBEVERSE backend. Is it running on port 8080?');
    }
    const text = await res.text();
    const data = text ? JSON.parse(text) : {};
    if (!res.ok) {
      throw new ApiError(res.status, data.error ?? 'HTTP_ERROR', data.message ?? res.statusText);
    }
    return data as T;
  }

  return {
    health: () => request<{ status: string; phase: number }>('GET', '/health'),
    puzzles: () => request<{ puzzles: PuzzleSummary[] }>('GET', '/puzzles'),
    newGame: (puzzleId: string) => request<SessionView>('POST', '/game/new', { puzzleId }),
    state: (sessionId: string) =>
      request<SessionView>('GET', `/game/state?sessionId=${encodeURIComponent(sessionId)}`),
    move: (sessionId: string, direction: Dir) =>
      request<MoveResponse>('POST', '/game/move', { sessionId, direction }),
    undo: (sessionId: string) => request<SessionView>('POST', '/game/undo', { sessionId }),
    restart: (sessionId: string) => request<SessionView>('POST', '/game/restart', { sessionId }),
    hint: (sessionId: string) => request<HintResponse>('POST', '/game/hint', { sessionId }),
    pause: (sessionId: string, paused: boolean) =>
      request<SessionView>('POST', '/game/pause', { sessionId, paused }),
  };
}

export const api = createApi();
