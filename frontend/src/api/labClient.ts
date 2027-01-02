import { ApiError } from './client';
import type { AlgorithmInfo, JobView, SearchLimitsInput } from './types';

/** Solver endpoints. Every request is answered by the Java backend; nothing is computed here. */
type Fetcher = (input: string, init?: RequestInit) => Promise<Response>;

export function createLabApi(fetchImpl: Fetcher = (i, init) => fetch(i, init), base = '/api') {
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
    if (!res.ok) throw new ApiError(res.status, data.error ?? 'HTTP_ERROR', data.message ?? res.statusText);
    return data as T;
  }

  return {
    algorithms: () => request<{ algorithms: AlgorithmInfo[] }>('GET', '/solver/algorithms'),
    run: (puzzleId: string, algorithm: string, limits: SearchLimitsInput) =>
      request<JobView>('POST', '/solver/run', { puzzleId, algorithm, ...limits }),
    compare: (puzzleId: string, limits: SearchLimitsInput) =>
      request<JobView>('POST', '/solver/compare', { puzzleId, ...limits }),
    job: (jobId: string) => request<JobView>('GET', `/solver/trace/${encodeURIComponent(jobId)}`),
    cancel: (jobId: string) => request<JobView>('POST', `/solver/cancel/${encodeURIComponent(jobId)}`),
  };
}

export const labApi = createLabApi();
