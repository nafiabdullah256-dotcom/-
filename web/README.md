# হিসাব বন্ধু — Progressive Web App (Netlify + GitHub)

Isolated bilingual (Bengali-first / English) Progressive Web App located strictly inside `/web`. The Android project, `firebase.json`, and `firestore.rules` remain untouched.

## What Is Included
- **Phase 1 — PWA Foundation**: Installable manifest (`display: "standalone"`), app icons, Workbox service worker, offline fallback shell, responsive mobile/tablet/desktop layout.
- **Phase 2 — Storage, Auth & Sync**: Separate Dexie IndexedDB workspaces (`hisab_bondhu_guest` / `hisab_bondhu_u_<uid>`), Google Sign-In (popup + redirect fallback), named Firestore database, conflict resolution, tombstones, and crash-safe Guest migration with backup and Guest Write Lock.
- **Phase 3 — Business Mode**: Dashboard, Cash Transactions, Parties, Due Management, Financial Reports, Inventory, safe linked-delete guards, and Recently Deleted recovery.
- **Phase 4 — Student Mode**: Lazy-loaded 6 levels, 74 lessons, 25 accounts, 36 quiz questions, 3 guided exercises, 7 workshop tools, device-local progress, and Copy Study Prompt.
- **Phase 5 — Gemini AI Assistant**: Lazy-loaded bilingual chat for Business Mode (explicit opt-in checkboxes, all OFF by default, read-only) and Student Mode (isolated tutor), local Dexie `v3` conversation history, and streaming replies via Netlify Functions (`/api/ai/chat`).
- **Phase 6 — Production Release**: Netlify Functions v2 (`web/netlify/functions/`), `web/netlify.toml` routing/security/cache rules, and optional standalone server (`web/server/aiServer.mjs`, `web/Dockerfile`).

## Step-by-Step: Deploy with GitHub + Netlify (Beginner Guide)

### Step 1: Push Your Code to GitHub
Make sure `web/.env.local` is **never** committed (already ignored by `web/.gitignore`).
```bash
git status
# Confirm web/.env.local does NOT appear in the list to commit
```
Push the repository to GitHub (private or public).

### Step 2: Import Repository into Netlify
1. Log in to **Netlify** → **Add new site** → **Import an existing project**.
2. Choose **GitHub** and select this repository.
3. Enter these **exact** Build Settings:
   - **Base directory**: `web`
   - **Build command**: `npm run build`
   - **Publish directory**: `dist` *(relative to Base directory `web`, or `web/dist` if UI displays full path)*
   - **Functions directory**: `netlify/functions` *(automatically read from `web/netlify.toml`)*

### Step 3: Add Environment Variables in Netlify
Go to **Site configuration → Environment variables → Add a variable** and enter:

**A. Build-time client variables (Scope: Builds / All scopes — NOT secret server keys)**
- `VITE_FIREBASE_API_KEY` — *(your Firebase Web App `apiKey`)*
- `VITE_FIREBASE_AUTH_DOMAIN` — `gen-lang-client-0566948713.firebaseapp.com`
- `VITE_FIREBASE_PROJECT_ID` — `gen-lang-client-0566948713`
- `VITE_FIREBASE_STORAGE_BUCKET` — `gen-lang-client-0566948713.firebasestorage.app`
- `VITE_FIREBASE_MESSAGING_SENDER_ID` — `641325361780`
- `VITE_FIREBASE_APP_ID` — `1:641325361780:web:b12a6f32abc5274c783f21`
- `VITE_FIREBASE_FIRESTORE_DATABASE_ID` — `ai-studio-android-ai-523efa9b-7ba1-45e0-8ece-e3b193ede1da`
- `VITE_AI_API_ENDPOINT` — `/api/ai/chat`

**B. Function-runtime server variables (Scope: Functions ONLY — mark as Secret)**
- `GEMINI_API_KEY` — *(your Google Gemini API key; never prefix with `VITE_`)*
- `FIREBASE_WEB_API_KEY` — *(your Firebase Web App `apiKey`, used server-side to verify sign-in tokens)*
- `ALLOWED_ORIGIN` — *(your final Netlify HTTPS URL, e.g. `https://your-site.netlify.app`)*
- `ALLOW_GUEST_AI` — `false` *(recommended)*
- `GEMINI_PRIMARY_MODEL` — `gemini-2.5-flash` *(optional)*
- `GEMINI_FALLBACK_MODEL` — `gemini-2.5-flash-lite` *(optional)*

*(Tip: Do not attach `GEMINI_API_KEY` to the Build scope so it is only available inside Netlify Functions.)*

### Step 4: Deploy & Finish Firebase Setup
1. Click **Deploy site** (Netlify automatically installs, builds `web/dist`, bundles `/api/ai/chat` & `/api/ai/health`, and gives you one `https://...netlify.app` link).
2. In **Firebase Console** (`gen-lang-client-0566948713`):
   - Go to **Authentication → Settings → Authorized domains** → add your `your-site.netlify.app` domain.
3. In **Google Cloud Console → APIs & Services → Credentials**:
   - Add `https://your-site.netlify.app` to OAuth **Authorized JavaScript origins** (if using custom OAuth client).
   - Restrict your Firebase Web App API key by HTTP referrer to your Netlify domain.
4. Set `ALLOWED_ORIGIN` in Netlify to your exact `https://your-site.netlify.app` URL and trigger **Clear cache and deploy site** once so build + function env vars are active.
5. Open your Netlify URL on Android Chrome → test **Install app** (standalone mode), offline reload, Google Sign-In, Firestore sync, and AI Assistant replies.

## Local Development & Verification Commands
```bash
npm --prefix web ci
npm --prefix web run typecheck
npm --prefix web run test:unit
firebase emulators:exec --only firestore --project demo-hisab-web-p2 "npm --prefix web run test:emulator"
npm --prefix web run build
```
*(Optional alternative hosting: `web/Dockerfile` and `web/server/aiServer.mjs` remain available if you ever choose to run the app as a standalone container on Cloud Run / Node 20+.)*
