import fs from 'node:fs';
import http from 'node:http';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { AI_SERVER_LIMITS, handleAiChatRequest, resolveCorsHeaders } from './aiHandler.mjs';

/**
 * Unified production Node.js HTTP server for হিসাব বন্ধু PWA.
 *
 * Serves BOTH:
 * - `/api/ai/health` (GET) and `/api/ai/chat` (POST/OPTIONS, streaming NDJSON + JSON)
 * - Built static PWA assets from `web/dist/` (when present) with SPA fallback
 *   to `index.html`, excluding `/api/**` and `/__/**`.
 *
 * Enables single-origin HTTPS hosting (one shareable URL, zero CORS issues).
 * Local AI-only dev usage still works identically:
 *   GEMINI_API_KEY=... FIREBASE_WEB_API_KEY=... npm --prefix web run ai:server
 */

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);
const DIST_ROOT = path.resolve(process.env.STATIC_DIST_DIR || path.join(__dirname, '..', 'dist'));
const SERVE_STATIC = String(process.env.SERVE_STATIC || 'true').toLowerCase() !== 'false';

const PORT = Number(process.env.AI_SERVER_PORT || process.env.PORT || 8787);
const HOST = process.env.AI_SERVER_HOST || '127.0.0.1';

const MIME_TYPES = {
  '.html': 'text/html; charset=utf-8',
  '.js': 'text/javascript; charset=utf-8',
  '.mjs': 'text/javascript; charset=utf-8',
  '.css': 'text/css; charset=utf-8',
  '.json': 'application/json; charset=utf-8',
  '.webmanifest': 'application/manifest+json; charset=utf-8',
  '.png': 'image/png',
  '.jpg': 'image/jpeg',
  '.jpeg': 'image/jpeg',
  '.webp': 'image/webp',
  '.svg': 'image/svg+xml',
  '.ico': 'image/x-icon',
  '.woff2': 'font/woff2',
  '.txt': 'text/plain; charset=utf-8',
};

const BASE_SECURITY_HEADERS = {
  'X-Content-Type-Options': 'nosniff',
  'Referrer-Policy': 'strict-origin-when-cross-origin',
};

function readBody(req) {
  return new Promise((resolve, reject) => {
    const chunks = [];
    let bytes = 0;
    req.on('data', (chunk) => {
      bytes += chunk.length;
      if (bytes > AI_SERVER_LIMITS.MAX_BODY_BYTES) {
        reject(Object.assign(new Error('Payload too large'), { status: 413 }));
        req.destroy();
        return;
      }
      chunks.push(chunk);
    });
    req.on('end', () => resolve(Buffer.concat(chunks).toString('utf8')));
    req.on('error', reject);
  });
}

function cacheControlFor(relPath) {
  if (
    relPath === 'index.html' ||
    relPath === 'sw.js' ||
    relPath === 'offline.html' ||
    relPath === 'manifest.webmanifest' ||
    relPath.startsWith('workbox-')
  ) {
    return 'no-cache, must-revalidate';
  }
  if (relPath.startsWith('assets/')) {
    return 'public, max-age=31536000, immutable';
  }
  return 'public, max-age=86400';
}

function sendFile(res, filePath, relPath, method) {
  const ext = path.extname(filePath).toLowerCase();
  const contentType = MIME_TYPES[ext] || 'application/octet-stream';
  const stat = fs.statSync(filePath);
  res.writeHead(200, {
    ...BASE_SECURITY_HEADERS,
    'Content-Type': contentType,
    'Content-Length': stat.size,
    'Cache-Control': cacheControlFor(relPath),
  });
  if (method === 'HEAD') {
    res.end();
    return;
  }
  fs.createReadStream(filePath).pipe(res);
}

function tryServeStatic(req, res, urlPath) {
  if (!SERVE_STATIC || (req.method !== 'GET' && req.method !== 'HEAD')) {
    return false;
  }
  if (urlPath.startsWith('/api/') || urlPath.startsWith('/__/')) {
    return false;
  }
  if (!fs.existsSync(DIST_ROOT)) {
    return false;
  }

  let decoded;
  try {
    decoded = decodeURIComponent(urlPath);
  } catch {
    res.writeHead(400, {
      ...BASE_SECURITY_HEADERS,
      'Content-Type': 'application/json',
      'Cache-Control': 'no-store',
    });
    res.end(JSON.stringify({ code: 'BAD_PATH', message: 'Invalid URL path.' }));
    return true;
  }

  // Block path traversal and null bytes strictly
  if (decoded.includes('\0')) {
    res.writeHead(400, {
      ...BASE_SECURITY_HEADERS,
      'Content-Type': 'application/json',
      'Cache-Control': 'no-store',
    });
    res.end(JSON.stringify({ code: 'BAD_PATH', message: 'Invalid URL path.' }));
    return true;
  }

  const relativeCandidate = decoded === '/' ? 'index.html' : decoded.replace(/^\/+/, '');
  const resolved = path.resolve(DIST_ROOT, relativeCandidate);
  const distPrefix = DIST_ROOT.endsWith(path.sep) ? DIST_ROOT : DIST_ROOT + path.sep;

  if (!resolved.startsWith(distPrefix)) {
    res.writeHead(403, {
      ...BASE_SECURITY_HEADERS,
      'Content-Type': 'application/json',
      'Cache-Control': 'no-store',
    });
    res.end(JSON.stringify({ code: 'FORBIDDEN', message: 'Access denied.' }));
    return true;
  }

  if (fs.existsSync(resolved) && fs.statSync(resolved).isFile()) {
    const relNormalized = path.relative(DIST_ROOT, resolved).split(path.sep).join('/');
    sendFile(res, resolved, relNormalized, req.method);
    return true;
  }

  // Safe SPA navigation fallback only for extensionless routes (never mask missing asset files)
  if (!path.extname(relativeCandidate)) {
    const indexPath = path.join(DIST_ROOT, 'index.html');
    if (fs.existsSync(indexPath)) {
      sendFile(res, indexPath, 'index.html', req.method);
      return true;
    }
  }

  return false;
}

const server = http.createServer(async (req, res) => {
  const urlPath = (req.url || '/').split('?')[0];

  if (urlPath === '/api/ai/health' && (req.method === 'GET' || req.method === 'HEAD')) {
    const cors = resolveCorsHeaders(req.headers.origin, process.env.ALLOWED_ORIGIN);
    res.writeHead(200, {
      ...BASE_SECURITY_HEADERS,
      ...cors,
      'Content-Type': 'application/json',
      'Cache-Control': 'no-store',
    });
    res.end(
      req.method === 'HEAD'
        ? undefined
        : JSON.stringify({
            ok: true,
            configured: Boolean((process.env.GEMINI_API_KEY || '').trim()),
            guestEnabled: String(process.env.ALLOW_GUEST_AI || '').toLowerCase() === 'true',
          })
    );
    return;
  }

  if (urlPath === '/api/ai/chat') {
    let rawBody = '';
    try {
      if (req.method === 'POST') {
        rawBody = await readBody(req);
      }
    } catch (err) {
      const status = err?.status || 400;
      res.writeHead(status, {
        ...BASE_SECURITY_HEADERS,
        'Content-Type': 'application/json',
        'Cache-Control': 'no-store',
      });
      res.end(JSON.stringify({ code: 'INVALID_INPUT', message: 'Could not read request body.' }));
      return;
    }

    const forwarded = String(req.headers['x-forwarded-for'] || '').split(',')[0].trim();
    const clientIp = forwarded || req.socket.remoteAddress || 'unknown';
    const wantsStream = String(req.headers.accept || '').includes('application/x-ndjson');

    let streamStarted = false;
    const cors = resolveCorsHeaders(req.headers.origin, process.env.ALLOWED_ORIGIN);

    const result = await handleAiChatRequest({
      method: req.method || 'GET',
      headers: req.headers,
      rawBody,
      clientIp,
      env: process.env,
      onStreamEvent: wantsStream
        ? (evt) => {
            if (!streamStarted) {
              streamStarted = true;
              res.writeHead(200, {
                ...BASE_SECURITY_HEADERS,
                ...cors,
                'Content-Type': 'application/x-ndjson; charset=utf-8',
                'Cache-Control': 'no-store',
              });
            }
            res.write(`${JSON.stringify(evt)}\n`);
          }
        : null,
    });

    if (streamStarted) {
      res.end();
      return;
    }

    res.writeHead(result.status, { ...BASE_SECURITY_HEADERS, ...result.headers });
    if (result.body === null) {
      res.end();
    } else {
      res.end(JSON.stringify(result.body));
    }
    return;
  }

  if (tryServeStatic(req, res, urlPath)) {
    return;
  }

  res.writeHead(404, {
    ...BASE_SECURITY_HEADERS,
    'Content-Type': 'application/json',
    'Cache-Control': 'no-store',
  });
  res.end(JSON.stringify({ code: 'NOT_FOUND', message: 'Route not found.' }));
});

server.listen(PORT, HOST, () => {
  const configured = Boolean((process.env.GEMINI_API_KEY || '').trim());
  const hasDist = SERVE_STATIC && fs.existsSync(DIST_ROOT);
  console.log(
    `[hisab-bondhu-server] listening on http://${HOST}:${PORT} (static=${hasDist}, aiConfigured=${configured})`
  );
});
