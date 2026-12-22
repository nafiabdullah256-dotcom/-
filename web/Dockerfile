# Single-origin production container for হিসাব বন্ধু PWA + secure Gemini AI proxy.
# Build from repository root:
#   docker build -f web/Dockerfile -t hisab-bondhu-pwa ./web \
#     --build-arg VITE_FIREBASE_API_KEY="..." \
#     --build-arg VITE_FIREBASE_AUTH_DOMAIN="gen-lang-client-0566948713.firebaseapp.com" \
#     --build-arg VITE_FIREBASE_PROJECT_ID="gen-lang-client-0566948713" \
#     --build-arg VITE_FIREBASE_STORAGE_BUCKET="gen-lang-client-0566948713.firebasestorage.app" \
#     --build-arg VITE_FIREBASE_MESSAGING_SENDER_ID="641325361780" \
#     --build-arg VITE_FIREBASE_APP_ID="1:641325361780:web:b12a6f32abc5274c783f21" \
#     --build-arg VITE_FIREBASE_FIRESTORE_DATABASE_ID="ai-studio-android-ai-523efa9b-7ba1-45e0-8ece-e3b193ede1da"
#
# Run (pass server secrets ONLY at runtime, never as build args):
#   GEMINI_API_KEY, FIREBASE_WEB_API_KEY, ALLOWED_ORIGIN, ALLOW_GUEST_AI=false

FROM node:20-alpine AS builder
WORKDIR /app

COPY package.json package-lock.json ./
RUN npm ci --no-audit --no-fund

COPY . .

ARG VITE_FIREBASE_API_KEY
ARG VITE_FIREBASE_AUTH_DOMAIN=gen-lang-client-0566948713.firebaseapp.com
ARG VITE_FIREBASE_PROJECT_ID=gen-lang-client-0566948713
ARG VITE_FIREBASE_STORAGE_BUCKET=gen-lang-client-0566948713.firebasestorage.app
ARG VITE_FIREBASE_MESSAGING_SENDER_ID=641325361780
ARG VITE_FIREBASE_APP_ID=1:641325361780:web:b12a6f32abc5274c783f21
ARG VITE_FIREBASE_FIRESTORE_DATABASE_ID=ai-studio-android-ai-523efa9b-7ba1-45e0-8ece-e3b193ede1da
ARG VITE_AI_API_ENDPOINT=/api/ai/chat

ENV VITE_FIREBASE_API_KEY=$VITE_FIREBASE_API_KEY \
    VITE_FIREBASE_AUTH_DOMAIN=$VITE_FIREBASE_AUTH_DOMAIN \
    VITE_FIREBASE_PROJECT_ID=$VITE_FIREBASE_PROJECT_ID \
    VITE_FIREBASE_STORAGE_BUCKET=$VITE_FIREBASE_STORAGE_BUCKET \
    VITE_FIREBASE_MESSAGING_SENDER_ID=$VITE_FIREBASE_MESSAGING_SENDER_ID \
    VITE_FIREBASE_APP_ID=$VITE_FIREBASE_APP_ID \
    VITE_FIREBASE_FIRESTORE_DATABASE_ID=$VITE_FIREBASE_FIRESTORE_DATABASE_ID \
    VITE_AI_API_ENDPOINT=$VITE_AI_API_ENDPOINT

RUN npm run build

FROM node:20-alpine AS runner
WORKDIR /app
ENV NODE_ENV=production \
    AI_SERVER_HOST=0.0.0.0 \
    PORT=8080 \
    SERVE_STATIC=true

COPY --from=builder /app/package.json ./package.json
COPY --from=builder /app/dist ./dist
COPY --from=builder /app/server ./server

USER node
EXPOSE 8080
CMD ["node", "server/aiServer.mjs"]
