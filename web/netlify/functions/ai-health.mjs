import { resolveCorsHeaders } from '../../server/aiHandler.mjs';

/**
 * Netlify Functions v2 health endpoint for `/api/ai/health`.
 * Never returns any secret values — only boolean readiness flags.
 */
export default async function handler(req) {
  const env = typeof process !== 'undefined' ? process.env : {};
  const origin = req.headers.get('origin') || '';
  const cors = resolveCorsHeaders(origin, env.ALLOWED_ORIGIN);

  if (req.method === 'OPTIONS') {
    return new Response(null, {
      status: 204,
      headers: {
        ...cors,
        'X-Content-Type-Options': 'nosniff',
        'Referrer-Policy': 'strict-origin-when-cross-origin',
        'Cache-Control': 'no-store',
      },
    });
  }

  return new Response(
    JSON.stringify({
      ok: true,
      configured: Boolean((env.GEMINI_API_KEY || '').trim()),
      guestEnabled: String(env.ALLOW_GUEST_AI || '').toLowerCase() === 'true',
    }),
    {
      status: 200,
      headers: {
        ...cors,
        'Content-Type': 'application/json; charset=utf-8',
        'X-Content-Type-Options': 'nosniff',
        'Referrer-Policy': 'strict-origin-when-cross-origin',
        'Cache-Control': 'no-store',
      },
    }
  );
}

export const config = {
  path: '/api/ai/health',
};
