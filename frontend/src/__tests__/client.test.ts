import { describe, expect, it } from 'vitest';
import { ApiError, createApi, type Fetch } from '../api/client';

function jsonResponse(status: number, body: unknown): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: { 'Content-Type': 'application/json' },
  });
}

describe('API client', () => {
  it('sends a move request with the session id and direction', async () => {
    let seenUrl = '';
    let seenInit: RequestInit | undefined;
    const fakeFetch: Fetch = async (url, init) => {
      seenUrl = url;
      seenInit = init;
      return jsonResponse(200, { moved: true, reason: 'MOVED', state: {} });
    };
    const api = createApi(fakeFetch);
    await api.move('abc123', 'EAST');

    expect(seenUrl).toBe('/api/game/move');
    expect(seenInit?.method).toBe('POST');
    expect(JSON.parse(String(seenInit?.body))).toEqual({ sessionId: 'abc123', direction: 'EAST' });
  });

  it('url-encodes the session id for state requests', async () => {
    let seenUrl = '';
    const api = createApi(async (url) => {
      seenUrl = url;
      return jsonResponse(200, {});
    });
    await api.state('a b&c');
    expect(seenUrl).toBe('/api/game/state?sessionId=a%20b%26c');
  });

  it('turns backend error bodies into ApiError with the stable code', async () => {
    const api = createApi(async () => jsonResponse(409, { error: 'PAUSED', message: 'paused' }));
    await expect(api.move('x', 'NORTH')).rejects.toMatchObject({
      status: 409,
      code: 'PAUSED',
      message: 'paused',
    });
  });

  it('reports an unreachable backend as a network error', async () => {
    const api = createApi(async () => {
      throw new TypeError('fetch failed');
    });
    const err = await api.health().catch((e: unknown) => e);
    expect(err).toBeInstanceOf(ApiError);
    expect((err as ApiError).code).toBe('NETWORK');
  });
});
