import { describe, expect, it } from 'vitest';
import { ApiError, } from '../api/client';
import { createLabApi } from '../api/labClient';

function json(status: number, body: unknown): Response {
  return new Response(JSON.stringify(body), { status, headers: { 'Content-Type': 'application/json' } });
}

describe('lab API client', () => {
  it('posts a run request with the limits merged into the body', async () => {
    let url = ''; let body: unknown;
    const api = createLabApi(async (u, init) => {
      url = u; body = JSON.parse(String(init?.body));
      return json(200, { jobId: 'x', state: 'RUNNING' });
    });
    await api.run('easy-1', 'bfs', { maxStates: 100, maxMillis: 500, maxDepth: 10 });
    expect(url).toBe('/api/solver/run');
    expect(body).toEqual({ puzzleId: 'easy-1', algorithm: 'bfs', maxStates: 100, maxMillis: 500, maxDepth: 10 });
  });

  it('requests a job trace by id', async () => {
    let url = '';
    const api = createLabApi(async (u) => { url = u; return json(200, { jobId: 'abc', state: 'DONE' }); });
    await api.job('abc');
    expect(url).toBe('/api/solver/trace/abc');
  });

  it('reports backend errors with their codes', async () => {
    const api = createLabApi(async () => json(400, { error: 'BAD_REQUEST', message: 'maxDepth must be between 1 and 40' }));
    const err = await api.run('easy-1', 'bfs', { maxStates: 1, maxMillis: 1, maxDepth: 99 }).catch((e: unknown) => e);
    expect(err).toBeInstanceOf(ApiError);
    expect((err as ApiError).status).toBe(400);
  });
});
