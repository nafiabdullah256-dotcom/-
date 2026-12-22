import { afterEach, describe, expect, it, vi } from 'vitest';
import aiChatHandler, { config as chatConfig } from '../../../netlify/functions/ai-chat.mjs';
import aiHealthHandler, { config as healthConfig } from '../../../netlify/functions/ai-health.mjs';

function makeSseResponse(chunks: string[]): Response {
  const encoder = new TextEncoder();
  const stream = new ReadableStream<Uint8Array>({
    start(controller) {
      for (const c of chunks) controller.enqueue(encoder.encode(c));
      controller.close();
    },
  });
  return new Response(stream, {
    status: 200,
    headers: { 'Content-Type': 'text/event-stream' },
  });
}

describe('Netlify Functions v2 — /api/ai/chat & /api/ai/health', () => {
  const savedEnv = { ...process.env };
  const realFetch = globalThis.fetch;

  afterEach(() => {
    process.env = { ...savedEnv };
    globalThis.fetch = realFetch;
    vi.restoreAllMocks();
  });

  it('registers exact same-origin /api/ai/* route paths', () => {
    expect(chatConfig.path).toBe('/api/ai/chat');
    expect(healthConfig.path).toBe('/api/ai/health');
  });

  it('ai-health returns boolean readiness flags without exposing secrets', async () => {
    process.env.GEMINI_API_KEY = '';
    process.env.ALLOW_GUEST_AI = 'false';

    const res = await aiHealthHandler(new Request('https://hisab.netlify.app/api/ai/health'));
    expect(res.status).toBe(200);
    expect(res.headers.get('cache-control')).toBe('no-store');
    expect(res.headers.get('x-content-type-options')).toBe('nosniff');
    expect(await res.json()).toEqual({ ok: true, configured: false, guestEnabled: false });
  });

  it('ai-chat returns 503 SERVER_NOT_CONFIGURED when GEMINI_API_KEY is missing (even with streaming Accept header)', async () => {
    process.env.GEMINI_API_KEY = '';

    const req = new Request('https://hisab.netlify.app/api/ai/chat', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        Accept: 'application/x-ndjson, application/json',
      },
      body: JSON.stringify({ mode: 'student', language: 'bn', prompt: 'Hello', history: [] }),
    });

    const res = await aiChatHandler(req, { ip: '127.0.0.1' });
    expect(res.status).toBe(503);
    const json = await res.json();
    expect(json.code).toBe('SERVER_NOT_CONFIGURED');
  });

  it('ai-chat rejects unauthenticated Guest calls with 401 AUTH_REQUIRED by default', async () => {
    process.env.GEMINI_API_KEY = 'fake-server-key-for-test';
    process.env.ALLOW_GUEST_AI = 'false';

    const req = new Request('https://hisab.netlify.app/api/ai/chat', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        Accept: 'application/x-ndjson',
      },
      body: JSON.stringify({ mode: 'business', language: 'en', prompt: 'Profit?', history: [] }),
    });

    const res = await aiChatHandler(req, { ip: '203.0.113.10' });
    expect(res.status).toBe(401);
    const json = await res.json();
    expect(json.code).toBe('AUTH_REQUIRED');
  });

  it('ai-chat streams NDJSON deltas when authenticated token verifies server-side', async () => {
    process.env.GEMINI_API_KEY = 'fake-server-key-for-test';
    process.env.FIREBASE_WEB_API_KEY = 'fake-firebase-web-key';
    process.env.ALLOWED_ORIGIN = 'https://hisab.netlify.app';

    globalThis.fetch = vi.fn(async (url: string | URL | Request) => {
      const target = String(url);
      if (target.includes('identitytoolkit.googleapis.com')) {
        return new Response(JSON.stringify({ users: [{ localId: 'uid_netlify_1' }] }), {
          status: 200,
          headers: { 'Content-Type': 'application/json' },
        });
      }
      return makeSseResponse([
        'data: {"candidates":[{"content":{"parts":[{"text":"স্বাগতম "}]}}]}\n\n',
        'data: {"candidates":[{"content":{"parts":[{"text":"হিসাব বন্ধু"}]}}]}\n\n',
      ]);
    }) as typeof fetch;

    const req = new Request('https://hisab.netlify.app/api/ai/chat', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        Accept: 'application/x-ndjson',
        Origin: 'https://hisab.netlify.app',
        Authorization: 'Bearer valid_test_id_token',
      },
      body: JSON.stringify({
        mode: 'student',
        language: 'bn',
        prompt: 'Explain debit',
        history: [],
        financialContextBlock: 'MUST_BE_STRIPPED',
      }),
    });

    const res = await aiChatHandler(req, { ip: '203.0.113.11' });
    expect(res.status).toBe(200);
    expect(res.headers.get('content-type')).toContain('application/x-ndjson');
    expect(res.headers.get('access-control-allow-origin')).toBe('https://hisab.netlify.app');
    expect(res.headers.get('cache-control')).toBe('no-store');

    const text = await res.text();
    const lines = text
      .trim()
      .split('\n')
      .map((line) => JSON.parse(line));
    expect(lines.some((e) => e.type === 'delta' && e.delta === 'স্বাগতম ')).toBe(true);
    expect(lines.some((e) => e.type === 'done' && e.text === 'স্বাগতম হিসাব বন্ধু')).toBe(true);

    // Ensure Student Mode never forwarded business context to Gemini upstream
    const geminiCall = (globalThis.fetch as ReturnType<typeof vi.fn>).mock.calls.find((c) =>
      String(c[0]).includes('generativelanguage.googleapis.com')
    );
    expect(String(geminiCall?.[1]?.body ?? '')).not.toContain('MUST_BE_STRIPPED');
  });
});
