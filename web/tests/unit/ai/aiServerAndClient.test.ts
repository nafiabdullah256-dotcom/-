import { describe, expect, it, vi } from 'vitest';
import {
  createRateLimiter,
  handleAiChatRequest,
  resolveCorsHeaders,
  validateAiRequestPayload,
} from '../../../server/aiHandler.mjs';
import { AiClientError, sendAiChatStream } from '../../../src/services/aiClient';

function makeSseStream(chunks: string[]): ReadableStream<Uint8Array> {
  const encoder = new TextEncoder();
  return new ReadableStream({
    start(controller) {
      for (const c of chunks) {
        controller.enqueue(encoder.encode(c));
      }
      controller.close();
    },
  });
}

function makeNdjsonStream(events: object[]): ReadableStream<Uint8Array> {
  const encoder = new TextEncoder();
  return new ReadableStream({
    start(controller) {
      for (const evt of events) {
        controller.enqueue(encoder.encode(`${JSON.stringify(evt)}\n`));
      }
      controller.close();
    },
  });
}

describe('server/aiHandler.mjs — auth, isolation, failover, limits & CORS', () => {
  it('returns 503 SERVER_NOT_CONFIGURED when GEMINI_API_KEY is missing', async () => {
    const res = await handleAiChatRequest({
      method: 'POST',
      rawBody: JSON.stringify({ mode: 'student', language: 'bn', prompt: 'Hi', history: [] }),
      env: { GEMINI_API_KEY: '' },
      rateLimiter: createRateLimiter(),
    });
    expect(res.status).toBe(503);
    expect(res.body?.code).toBe('SERVER_NOT_CONFIGURED');
  });

  it('rejects unauthenticated Guest requests by default with 401 AUTH_REQUIRED', async () => {
    const res = await handleAiChatRequest({
      method: 'POST',
      rawBody: JSON.stringify({ mode: 'student', language: 'bn', prompt: 'Hi', history: [] }),
      env: { GEMINI_API_KEY: 'test-key-never-real', ALLOW_GUEST_AI: 'false' },
      rateLimiter: createRateLimiter(),
    });
    expect(res.status).toBe(401);
    expect(res.body?.code).toBe('AUTH_REQUIRED');
  });

  it('strips financialContextBlock server-side in Student Mode', () => {
    const validated = validateAiRequestPayload({
      mode: 'student',
      language: 'bn',
      prompt: 'Explain debit and credit',
      history: [],
      financialContextBlock: 'SECRET_BUSINESS_REVENUE_99999',
      topicContext: 'Level 1: Debit and Credit',
    });
    expect(validated.ok).toBe(true);
    if (validated.ok) {
      expect(validated.data.financialContextBlock).toBe('');
      expect(validated.data.topicContext).toBe('Level 1: Debit and Credit');
    }
  });

  it('rejects oversized prompts and invalid modes', () => {
    expect(
      validateAiRequestPayload({
        mode: 'admin',
        language: 'bn',
        prompt: 'Hi',
        history: [],
      }).ok
    ).toBe(false);

    expect(
      validateAiRequestPayload({
        mode: 'business',
        language: 'en',
        prompt: 'x'.repeat(4001),
        history: [],
      }).ok
    ).toBe(false);
  });

  it('enforces explicit CORS allowlist and never emits wildcard *', () => {
    const allowed = resolveCorsHeaders('https://app.example.com', 'https://app.example.com');
    expect(allowed['Access-Control-Allow-Origin']).toBe('https://app.example.com');

    const denied = resolveCorsHeaders('https://evil.example.com', 'https://app.example.com');
    expect(denied['Access-Control-Allow-Origin']).toBeUndefined();
    expect(allowed['Access-Control-Allow-Origin']).not.toBe('*');
  });

  it('enforces per-caller rate limit with 429 QUOTA_EXCEEDED', async () => {
    const limiter = createRateLimiter(60_000);
    const mockFetch = vi.fn(async () =>
      new Response(
        makeSseStream([
          'data: {"candidates":[{"content":{"parts":[{"text":"OK"}]}}]}\n\n',
        ]),
        { status: 200, headers: { 'Content-Type': 'text/event-stream' } }
      )
    );

    let lastStatus = 200;
    for (let i = 0; i < 6; i++) {
      const res = await handleAiChatRequest({
        method: 'POST',
        clientIp: '10.0.0.1',
        rawBody: JSON.stringify({ mode: 'student', language: 'en', prompt: 'Hello', history: [] }),
        env: { GEMINI_API_KEY: 'test-key-never-real', ALLOW_GUEST_AI: 'true' },
        fetchImpl: mockFetch,
        rateLimiter: limiter,
      });
      lastStatus = res.status;
    }
    expect(lastStatus).toBe(429);
  });

  it('fails over from primary model to fallback model on transient 503 and redacts API key', async () => {
    const calledUrls: string[] = [];
    const mockFetch = vi.fn(async (url: string) => {
      calledUrls.push(String(url));
      if (calledUrls.length === 1) {
        return new Response('temporary overloaded secret-key-123', { status: 503 });
      }
      return new Response(
        makeSseStream([
          'data: {"candidates":[{"content":{"parts":[{"text":"হিসাব "}]}}]}\n\n',
          'data: {"candidates":[{"content":{"parts":[{"text":"ঠিক আছে"}]}}]}\n\n',
        ]),
        { status: 200, headers: { 'Content-Type': 'text/event-stream' } }
      );
    });

    const deltas: string[] = [];
    const res = await handleAiChatRequest({
      method: 'POST',
      headers: { Authorization: 'Bearer fake-token' },
      rawBody: JSON.stringify({
        mode: 'business',
        language: 'bn',
        prompt: 'Analyze profit',
        history: [],
      }),
      env: {
        GEMINI_API_KEY: 'secret-key-123',
        GEMINI_PRIMARY_MODEL: 'gemini-2.5-flash',
        GEMINI_FALLBACK_MODEL: 'gemini-2.5-flash-lite',
      },
      verifyToken: async () => ({ uid: 'verified_uid_1' }),
      fetchImpl: mockFetch,
      rateLimiter: createRateLimiter(),
      onStreamEvent: (evt: { type: string; delta?: string }) => {
        if (evt.type === 'delta' && evt.delta) deltas.push(evt.delta);
      },
    });

    expect(res.status).toBe(200);
    expect(res.body?.text).toBe('হিসাব ঠিক আছে');
    expect(deltas).toEqual(['হিসাব ', 'ঠিক আছে']);
    expect(calledUrls).toHaveLength(2);
    expect(calledUrls[0]).toContain('gemini-2.5-flash:');
    expect(calledUrls[1]).toContain('gemini-2.5-flash-lite:');

    // Verify API key redaction on non-transient failure
    const failingFetch = vi.fn(
      async () => new Response('Rejected key=secret-key-123', { status: 403 })
    );
    const errRes = await handleAiChatRequest({
      method: 'POST',
      headers: { Authorization: 'Bearer fake-token' },
      rawBody: JSON.stringify({ mode: 'business', language: 'en', prompt: 'Hi', history: [] }),
      env: { GEMINI_API_KEY: 'secret-key-123' },
      verifyToken: async () => ({ uid: 'verified_uid_1' }),
      fetchImpl: failingFetch,
      rateLimiter: createRateLimiter(),
    });
    expect(errRes.status).toBe(403);
    expect(JSON.stringify(errRes.body)).not.toContain('secret-key-123');
    expect(JSON.stringify(errRes.body)).toContain('[REDACTED]');
  });
});

describe('services/aiClient.ts — streaming NDJSON, JSON fallback, offline & stripping', () => {
  it('streams NDJSON deltas and strips financialContextBlock in Student Mode', async () => {
    let sentBody = '';
    const mockFetch = vi.fn(async (_url: string | URL | Request, init?: RequestInit) => {
      sentBody = String(init?.body ?? '');
      return new Response(
        makeNdjsonStream([
          { type: 'delta', delta: 'Step 1: ' },
          { type: 'delta', delta: 'Debit Cash' },
          { type: 'done', text: 'Step 1: Debit Cash' },
        ]),
        { status: 200, headers: { 'Content-Type': 'application/x-ndjson' } }
      );
    });

    const chunks: string[] = [];
    const reply = await sendAiChatStream({
      payload: {
        mode: 'student',
        language: 'en',
        prompt: 'Explain cash debit',
        history: [],
        financialContextBlock: 'SHOULD_BE_STRIPPED',
      },
      idToken: 'token_abc',
      isOnline: true,
      fetchImpl: mockFetch as typeof fetch,
      onChunk: (acc) => chunks.push(acc),
    });

    expect(reply).toBe('Step 1: Debit Cash');
    expect(chunks).toEqual(['Step 1: ', 'Step 1: Debit Cash']);
    expect(sentBody).not.toContain('SHOULD_BE_STRIPPED');
  });

  it('throws typed AiClientError for offline and 503 responses', async () => {
    await expect(
      sendAiChatStream({
        payload: { mode: 'business', language: 'bn', prompt: 'Hi', history: [] },
        isOnline: false,
      })
    ).rejects.toMatchObject({ name: 'AiClientError', kind: 'OFFLINE' });

    const mockFetch = vi.fn(
      async () =>
        new Response(JSON.stringify({ code: 'SERVER_NOT_CONFIGURED', message: 'Missing key' }), {
          status: 503,
          headers: { 'Content-Type': 'application/json' },
        })
    );

    try {
      await sendAiChatStream({
        payload: { mode: 'business', language: 'bn', prompt: 'Hi', history: [] },
        isOnline: true,
        fetchImpl: mockFetch as typeof fetch,
      });
      expect.fail('Expected AiClientError');
    } catch (err) {
      expect(err).toBeInstanceOf(AiClientError);
      expect((err as AiClientError).kind).toBe('SERVER_NOT_CONFIGURED');
    }
  });
});
