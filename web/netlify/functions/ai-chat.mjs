import { handleAiChatRequest, resolveCorsHeaders } from '../../server/aiHandler.mjs';

/**
 * Netlify Functions v2 handler for `/api/ai/chat`.
 *
 * Reuses `server/aiHandler.mjs` as the single source of truth so Firebase ID-token
 * verification, rate limiting, CORS origin allowlisting, input validation,
 * Student Mode isolation, key redaction, and primary -> fallback Gemini failover
 * stay 100% identical across dev, Node server, and Netlify production.
 */
export default async function handler(req, context) {
  const env = typeof process !== 'undefined' ? process.env : {};
  const headers = Object.fromEntries(req.headers.entries());
  const rawBody = req.method === 'POST' ? await req.text() : '';
  const forwarded = (headers['x-nf-client-connection-ip'] || headers['x-forwarded-for'] || '')
    .split(',')[0]
    .trim();
  const clientIp = context?.ip || forwarded || 'unknown';
  const wantsStream = (headers.accept || '').includes('application/x-ndjson');

  const baseSecurityHeaders = {
    'X-Content-Type-Options': 'nosniff',
    'Referrer-Policy': 'strict-origin-when-cross-origin',
    'Cache-Control': 'no-store',
  };

  if (!wantsStream) {
    const result = await handleAiChatRequest({
      method: req.method,
      headers,
      rawBody,
      clientIp,
      env,
      onStreamEvent: null,
    });
    return new Response(result.body === null ? null : JSON.stringify(result.body), {
      status: result.status,
      headers: { ...baseSecurityHeaders, ...result.headers },
    });
  }

  // Streaming path: wait for first delta before locking HTTP 200 so auth/quota/config
  // failures still return exact HTTP status codes (401, 429, 503, 504).
  const encoder = new TextEncoder();
  const cors = resolveCorsHeaders(headers.origin, env.ALLOWED_ORIGIN);
  let streamController = null;
  let streamStarted = false;
  let resolveFirstDecision;
  const firstDecision = new Promise((resolve) => {
    resolveFirstDecision = resolve;
  });

  const stream = new ReadableStream({
    start(controller) {
      streamController = controller;
    },
    cancel() {
      streamController = null;
    },
  });

  const writeLine = (evt) => {
    if (!streamController) return;
    try {
      streamController.enqueue(encoder.encode(`${JSON.stringify(evt)}\n`));
    } catch {
      streamController = null;
    }
  };

  const closeStream = () => {
    if (!streamController) return;
    try {
      streamController.close();
    } catch {
      // already closed
    }
    streamController = null;
  };

  const work = handleAiChatRequest({
    method: req.method,
    headers,
    rawBody,
    clientIp,
    env,
    onStreamEvent: (evt) => {
      if (!streamStarted) {
        streamStarted = true;
        resolveFirstDecision({ kind: 'stream' });
      }
      writeLine(evt);
    },
  })
    .then((result) => {
      if (!streamStarted) {
        resolveFirstDecision({ kind: 'json', result });
        closeStream();
      } else {
        closeStream();
      }
    })
    .catch((err) => {
      if (!streamStarted) {
        resolveFirstDecision({
          kind: 'json',
          result: {
            status: 500,
            headers: { ...cors, 'Content-Type': 'application/json' },
            body: { code: 'GENERIC', message: err?.message || 'Internal AI server error.' },
          },
        });
      } else {
        writeLine({ type: 'error', code: 'GENERIC', message: 'AI streaming interrupted.' });
      }
      closeStream();
    });

  const decision = await firstDecision;
  if (decision.kind === 'stream') {
    // Keep background promise attached to avoid unhandled rejection notices
    void work;
    return new Response(stream, {
      status: 200,
      headers: {
        ...baseSecurityHeaders,
        ...cors,
        'Content-Type': 'application/x-ndjson; charset=utf-8',
      },
    });
  }

  await work;
  const { result } = decision;
  return new Response(result.body === null ? null : JSON.stringify(result.body), {
    status: result.status,
    headers: { ...baseSecurityHeaders, ...result.headers },
  });
}

export const config = {
  path: '/api/ai/chat',
};
