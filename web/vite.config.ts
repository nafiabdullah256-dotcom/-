import { defineConfig, type Plugin } from 'vite';
import react from '@vitejs/plugin-react';
import { VitePWA } from 'vite-plugin-pwa';
import { AI_SERVER_LIMITS, handleAiChatRequest } from './server/aiHandler.mjs';

function aiDevProxyPlugin(): Plugin {
  return {
    name: 'hisab-ai-dev-proxy',
    apply: 'serve',
    configureServer(server) {
      server.middlewares.use('/api/ai/chat', async (req, res) => {
        const chunks: Buffer[] = [];
        let bytes = 0;
        let overflow = false;
        if (req.method === 'POST') {
          await new Promise<void>((resolve) => {
            req.on('data', (chunk: Buffer) => {
              bytes += chunk.length;
              if (bytes > AI_SERVER_LIMITS.MAX_BODY_BYTES) {
                overflow = true;
                req.destroy();
                resolve();
                return;
              }
              chunks.push(chunk);
            });
            req.on('end', () => resolve());
            req.on('error', () => resolve());
          });
        }
        if (overflow) {
          res.writeHead(413, { 'Content-Type': 'application/json' });
          res.end(JSON.stringify({ code: 'PAYLOAD_TOO_LARGE', message: 'Request body too large.' }));
          return;
        }
        const rawBody = Buffer.concat(chunks).toString('utf8');
        const wantsStream = String(req.headers.accept || '').includes('application/x-ndjson');
        let streamStarted = false;
        const result = await handleAiChatRequest({
          method: req.method || 'GET',
          headers: req.headers as Record<string, string | string[] | undefined>,
          rawBody,
          clientIp: req.socket.remoteAddress || '127.0.0.1',
          env: process.env,
          onStreamEvent: wantsStream
            ? (evt: unknown) => {
                if (!streamStarted) {
                  streamStarted = true;
                  res.writeHead(200, {
                    'Content-Type': 'application/x-ndjson; charset=utf-8',
                    'Cache-Control': 'no-store',
                    'X-Content-Type-Options': 'nosniff',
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
        res.writeHead(result.status, result.headers);
        res.end(result.body === null ? undefined : JSON.stringify(result.body));
      });
    },
  };
}

export default defineConfig({
  plugins: [
    react(),
    aiDevProxyPlugin(),
    VitePWA({
      registerType: 'autoUpdate',
      injectRegister: false,
      manifest: {
        id: '/',
        name: 'হিসাব বন্ধু',
        short_name: 'হিসাব বন্ধু',
        description: 'ব্যবসা ও শিক্ষার আধুনিক হিসাবরক্ষণ অ্যাপ',
        lang: 'bn',
        dir: 'ltr',
        display: 'standalone',
        orientation: 'portrait',
        start_url: '/',
        scope: '/',
        theme_color: '#047857',
        background_color: '#F6F8F7',
        categories: ['finance', 'business', 'education'],
        icons: [
          {
            src: '/icons/icon-192.png',
            sizes: '192x192',
            type: 'image/png',
            purpose: 'any',
          },
          {
            src: '/icons/icon-512.png',
            sizes: '512x512',
            type: 'image/png',
            purpose: 'any',
          },
          {
            src: '/icons/icon-maskable-512.png',
            sizes: '512x512',
            type: 'image/png',
            purpose: 'maskable',
          },
        ],
      },
      workbox: {
        globPatterns: ['**/*.{js,css,html,ico,png,jpg,jpeg,svg,webp,woff2}'],
        cleanupOutdatedCaches: true,
        clientsClaim: true,
        skipWaiting: true,
        // Safe SPA app-shell fallback; never intercept Firebase reserved paths.
        navigateFallback: '/index.html',
        navigateFallbackDenylist: [/^\/__\/.*/, /^\/api\/.*/],
        runtimeCaching: [
          // Never cache AI proxy endpoints or authenticated responses in SW.
          {
            urlPattern: ({ url }) => url.pathname.startsWith('/api/'),
            handler: 'NetworkOnly',
          },
          // Never cache Firebase Auth, Firestore, or Google API traffic in SW.
          {
            urlPattern: ({ url }) =>
              (url.hostname.endsWith('googleapis.com') &&
                url.origin !== 'https://fonts.googleapis.com') ||
              url.hostname.endsWith('firebaseio.com') ||
              url.hostname.endsWith('firebaseapp.com') ||
              (url.hostname.endsWith('gstatic.com') &&
                url.pathname.startsWith('/firebasejs')),
            handler: 'NetworkOnly',
          },
          // Cache Google Fonts stylesheets safely for offline Bengali typography.
          {
            urlPattern: ({ url }) => url.origin === 'https://fonts.googleapis.com',
            handler: 'StaleWhileRevalidate',
            options: {
              cacheName: 'hisab-google-fonts-styles',
              expiration: {
                maxEntries: 8,
                maxAgeSeconds: 60 * 60 * 24 * 30,
              },
            },
          },
          // Cache font files after first download.
          {
            urlPattern: ({ url }) => url.origin === 'https://fonts.gstatic.com',
            handler: 'CacheFirst',
            options: {
              cacheName: 'hisab-google-fonts-files',
              expiration: {
                maxEntries: 20,
                maxAgeSeconds: 60 * 60 * 24 * 365,
              },
              cacheableResponse: {
                statuses: [0, 200],
              },
            },
          },
        ],
      },
      devOptions: {
        enabled: false,
      },
    }),
  ],
  server: {
    host: '127.0.0.1',
    port: 5173,
  },
  preview: {
    host: '127.0.0.1',
    port: 4173,
  },
});
