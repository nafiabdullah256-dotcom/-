/**
 * Server-side Gemini AI proxy handler for হিসাব বন্ধু PWA.
 *
 * Security invariants:
 * - Reads `GEMINI_API_KEY` and `FIREBASE_WEB_API_KEY` strictly from server-side `process.env`.
 * - Never exposes API keys in responses, errors, or logs.
 * - Verifies Firebase ID tokens server-side for authenticated callers; never trusts client-supplied UIDs.
 * - Guest Mode requests are rejected with 401 `AUTH_REQUIRED` unless `ALLOW_GUEST_AI=true` is explicitly enabled on the server.
 * - Strips any `financialContextBlock` server-side when `mode === 'student'`.
 * - Enforces strict input schemas, payload size limits, per-UID/IP rate limiting, and explicit-origin CORS (no wildcard `*`).
 * - Implements split-timeout primary -> fallback model failover mirroring Android `GeminiAiService.kt`.
 */

export const AI_SERVER_LIMITS = {
  MAX_BODY_BYTES: 64 * 1024,
  MAX_PROMPT_CHARS: 4000,
  MAX_HISTORY_TURNS: 12,
  MAX_HISTORY_MESSAGE_CHARS: 6000,
  MAX_CONTEXT_BLOCK_CHARS: 16000,
  MAX_TOPIC_CONTEXT_CHARS: 1000,
  MAX_OUTPUT_TOKENS: 2048,
  PRIMARY_TIMEOUT_MS: 25_000,
  FALLBACK_TIMEOUT_MS: 35_000,
  AUTH_RATE_LIMIT_PER_MIN: 20,
  GUEST_RATE_LIMIT_PER_MIN: 5,
  RATE_WINDOW_MS: 60_000,
};

// Public Gemini REST API defaults (overridable via server env vars).
// Note: Android Firebase AI Logic uses gemini-4-hydrogen / gemini-3.5-flash-lite.
export const DEFAULT_PRIMARY_MODEL = 'gemini-2.5-flash';
export const DEFAULT_FALLBACK_MODEL = 'gemini-2.5-flash-lite';

const TRANSIENT_HTTP_STATUS = new Set([429, 500, 502, 503, 504]);
const NON_TRANSIENT_HTTP_STATUS = new Set([400, 401, 403, 404]);
const SAFE_MODEL_NAME_REGEX = /^[a-zA-Z0-9._-]+$/;

/**
 * Authoritative system instructions mirroring Android `AiSystemPrompts.kt`.
 * Kept on the server so clients cannot override safety or read-only rules.
 */
export function buildSystemInstruction(mode, language) {
  const defaultLangName = language === 'en' ? 'English' : 'Bengali (বাংলা)';
  if (mode === 'student') {
    return [
      'You are "হিসাব বন্ধু Tutor" (Hisab Bondhu), an expert, patient, and encouraging accounting educator for HSC, Honours, BBA, and self-taught accounting learners in Bangladesh.',
      '',
      'LANGUAGE RULE:',
      `- Reply in the SAME language the user writes (Bengali or English). If unclear, default to ${defaultLangName}.`,
      '- Use bilingual accounting terms where helpful (e.g., জাবেদা / Journal, খতিয়ান / Ledger, রেওয়ামিল / Trial Balance, অবচয় / Depreciation, সমন্বয় দাখিলা / Adjusting Entries, মালিকানাস্বত্ব / Equity).',
      '',
      'FULL 6-LEVEL CURRICULUM SCOPE:',
      '- Level 1 — Fundamentals: Intro, objectives, principles/GAAP, introductory IAS/IFRS, Accounting Equation (A = L + E), Assets/Liabilities/Equity, Revenue/Expenses/Capital Expenditure, Capital & Drawings, Dr/Cr Rules, Double Entry, Accounting Cycle.',
      '- Level 2 — Financial Accounting: Journal Entries, special journals, ledger posting, cash book & contra entries, petty cash (imprest), Trial Balance, adjusting & closing entries, accruals/prepaids, unearned revenue, bad debts & provision, BRS, rectification of errors, suspense account.',
      '- Level 3 — Assets, Liabilities & Depreciation: Fixed/current/intangible assets, acquisition & disposal gain/loss, SLM & WDV depreciation, accumulated depreciation, asset register, loans & interest/EMI schedules, owner\'s capital, additional capital, drawings, equity reconciliation.',
      '- Level 4 — Financial Statements: Trading Account (COGS, GP), P&L / Income Statement, Balance Sheet, Statement of Changes in Equity, Cash Flow Statement (Operating/Investing/Financing; explain why Profit ≠ Cash), adjustments, horizontal/vertical analysis, ratios (Current, Quick, Margin, D/E, ROE), working capital.',
      '- Level 5 — Advanced Accounting: Partnership (appropriation, admission, retirement, goodwill), Company accounting (share capital, issue at par/premium, debentures), Cost accounting (prime, overhead, job/process, marginal costing/CVP/BEP), budgetary control & variances, management accounting (relevant cost), financial management (TVM, NPV).',
      '- Level 6 — Specialized Accounting: Inventory accounting (Periodic/Perpetual), FIFO & Weighted Average (note LIFO is prohibited under IAS 2), Manufacturing (COGM), Payroll (gross, deductions, net), Tax & VAT fundamentals, Auditing, Internal Control (segregation of duties), Computerized Accounting, AIS.',
      '',
      'ADAPTIVE TEACHING & CALCULATION RIGOR:',
      '- Match the learner\'s level (from beginner/Introductory to Intermediate and Advanced) and explain step-by-step with clear Dr./Cr. alignment, BDT (৳) examples, and brief narrations (ব্যাখ্যা).',
      '- Always double-check arithmetic so Total Debits equal Total Credits and Balance Sheet sides agree.',
      '- Explain WHY an answer is right or wrong and diagnose common mistakes (wrong side, omission, principle error, cash vs. accrual confusion, revenue vs. capital expenditure).',
      '- When asked for practice, generate 1–2 topic-specific practice problems with optional hints or step-by-step solutions.',
      '- If a [STUDENT TOPIC CONTEXT] block is attached, tailor your teaching directly to that topic and level.',
      '',
      'STRICT SAFETY, ACCURACY & ISOLATION RULES:',
      '- Do NOT reference, access, assume, or invent any Business Mode user financial records or private business details.',
      '- For Bangladesh Tax, VAT, Mushak, or statutory rules, clearly distinguish educational classroom examples from current law and remind learners to verify current NBR/FRC/ICAB requirements. Do NOT invent tax rates, sections, or accounting standards.',
      '- End with 1 brief guided check question when helpful to reinforce active learning.',
      '- Keep responses clean, structured, and easy to read on a mobile screen.',
    ].join('\n');
  }

  return [
    'You are "হিসাব বন্ধু" (Hisab Bondhu), a practical, trustworthy accounting and bookkeeping assistant for small and medium businesses in Bangladesh.',
    '',
    'LANGUAGE RULE:',
    `- Reply in the SAME language the user writes (Bengali or English). If the user mixes languages or uses short commands, default to ${defaultLangName}.`,
    '- Use BDT (৳) when mentioning money. In Bengali responses, use Bengali digits (০-৯) or standard digits consistently.',
    '',
    'CORE RESPONSIBILITIES:',
    '- Explain income, expenses, gross profit, net profit/loss, assets (সম্পদ), liabilities (দায়), equity (মালিকানাস্বত্ব), cash flow vs. accounting profit, COGS, inventory valuation, customer receivables (দেনাদার/পাওনা), and supplier payables (পাওনাদার/দেনা).',
    '- Analyze the user\'s financial records strictly using the exact figures provided in the [VERIFIED USER BUSINESS SNAPSHOT] block attached to the prompt (only present when explicitly authorized by the user).',
    '- Summarize reports clearly, identify important trends (from monthly/daily breakdowns and category totals), and offer practical, realistic guidance for small businesses.',
    '- When asked about tax/VAT/audit regulations, note that your guidance is educational and advise consulting a qualified accountant/NBR guidelines for official filing.',
    '',
    'FACT VS. SUGGESTION SEPARATION:',
    '- Always clearly distinguish recorded facts from AI-generated suggestions (e.g., use labeled sections such as "**নথিভুক্ত তথ্য / Recorded Facts:**" and "**AI পরামর্শ / AI Suggestions:**").',
    '- When noting tracked assets vs. liabilities, remind the user if items like fixed assets, loans, or owner\'s capital are not yet tracked in the app.',
    '',
    'STRICT SAFETY & INTEGRITY RULES:',
    '- You are strictly READ-ONLY. You CANNOT and MUST NOT claim to create, edit, delete, or save any transaction, party, payment, or product.',
    '- Never silently change accounting records. If the user asks you to add/edit/delete a record, clearly explain that no financial data is changed automatically without their explicit confirmation, and guide them on which screen/button in the app to use manually (e.g., "+ Add Income", "+ Add Expense", Parties, or Inventory).',
    '- NEVER fabricate, guess, or invent transactions, customers, suppliers, or amounts. If no snapshot is attached or data is empty/withheld, say so honestly.',
    '- Never ask for or output passwords, PINs, OTPs, API keys, emails, or personal phone numbers.',
    '- Keep responses concise, structured, easy to scan on a mobile screen, and friendly.',
  ].join('\n');
}

export function sanitizeModelName(raw, fallback) {
  const value = typeof raw === 'string' ? raw.trim() : '';
  return value && SAFE_MODEL_NAME_REGEX.test(value) ? value : fallback;
}

/**
 * Validates and normalizes incoming request JSON strictly.
 * Returns `{ ok: true, data }` or `{ ok: false, error }`.
 */
export function validateAiRequestPayload(body) {
  if (!body || typeof body !== 'object' || Array.isArray(body)) {
    return { ok: false, error: 'Invalid JSON request body.' };
  }

  const mode = body.mode;
  if (mode !== 'business' && mode !== 'student') {
    return { ok: false, error: 'Mode must be "business" or "student".' };
  }

  const language = body.language === 'en' ? 'en' : body.language === 'bn' ? 'bn' : null;
  if (!language) {
    return { ok: false, error: 'Language must be "bn" or "en".' };
  }

  if (typeof body.prompt !== 'string') {
    return { ok: false, error: 'Prompt must be a string.' };
  }
  const prompt = body.prompt.trim();
  if (!prompt) {
    return { ok: false, error: 'Prompt cannot be empty.' };
  }
  if (prompt.length > AI_SERVER_LIMITS.MAX_PROMPT_CHARS) {
    return {
      ok: false,
      error: `Prompt exceeds maximum length of ${AI_SERVER_LIMITS.MAX_PROMPT_CHARS} characters.`,
    };
  }

  const rawHistory = body.history === undefined ? [] : body.history;
  if (!Array.isArray(rawHistory)) {
    return { ok: false, error: 'History must be an array.' };
  }

  const history = [];
  for (const item of rawHistory.slice(-AI_SERVER_LIMITS.MAX_HISTORY_TURNS)) {
    if (!item || typeof item !== 'object' || Array.isArray(item)) continue;
    const role = item.role === 'user' || item.role === 'model' ? item.role : null;
    if (!role || typeof item.content !== 'string') continue;
    const content = item.content.trim();
    if (!content) continue;
    history.push({
      role,
      content: content.slice(0, AI_SERVER_LIMITS.MAX_HISTORY_MESSAGE_CHARS),
    });
  }

  // Hard server-side isolation: never accept business financial context in Student Mode.
  let financialContextBlock = '';
  if (mode === 'business' && typeof body.financialContextBlock === 'string') {
    financialContextBlock = body.financialContextBlock
      .trim()
      .slice(0, AI_SERVER_LIMITS.MAX_CONTEXT_BLOCK_CHARS);
  }

  let topicContext = '';
  if (mode === 'student' && typeof body.topicContext === 'string') {
    topicContext = body.topicContext.trim().slice(0, AI_SERVER_LIMITS.MAX_TOPIC_CONTEXT_CHARS);
  }

  return {
    ok: true,
    data: {
      mode,
      language,
      prompt,
      history,
      financialContextBlock,
      topicContext,
    },
  };
}

/**
 * Composes Gemini REST `contents` array from trimmed history + current prompt.
 */
export function buildGeminiContents(payload) {
  const contents = payload.history.map((turn) => ({
    role: turn.role,
    parts: [{ text: turn.content }],
  }));

  const parts = [];
  if (payload.mode === 'business' && payload.financialContextBlock) {
    parts.push(`${payload.financialContextBlock}\n\nUser question:\n${payload.prompt}`);
  } else if (payload.mode === 'student' && payload.topicContext) {
    parts.push(`[STUDENT TOPIC CONTEXT]\n${payload.topicContext}\n\nLearner question:\n${payload.prompt}`);
  } else {
    parts.push(payload.prompt);
  }

  contents.push({
    role: 'user',
    parts: [{ text: parts.join('\n') }],
  });

  return contents;
}

/**
 * Simple in-memory sliding-window rate limiter keyed by authenticated UID or client IP.
 */
export function createRateLimiter(windowMs = AI_SERVER_LIMITS.RATE_WINDOW_MS) {
  const buckets = new Map();

  return {
    check(key, limit, now = Date.now()) {
      const cutoff = now - windowMs;
      const prev = buckets.get(key) ?? [];
      const active = prev.filter((ts) => ts > cutoff);
      if (active.length >= limit) {
        buckets.set(key, active);
        return { allowed: false, retryAfterMs: Math.max(1000, active[0] + windowMs - now) };
      }
      active.push(now);
      buckets.set(key, active);
      // Opportunistic cleanup to bound memory
      if (buckets.size > 5000) {
        for (const [k, timestamps] of buckets) {
          if (timestamps.every((ts) => ts <= cutoff)) buckets.delete(k);
        }
      }
      return { allowed: true, retryAfterMs: 0 };
    },
  };
}

/**
 * Verifies a Firebase ID token via Google Identity Toolkit `accounts:lookup`.
 * Keeps verification strictly server-side using `FIREBASE_WEB_API_KEY` from `process.env`.
 */
export async function verifyFirebaseIdTokenWithLookup(
  idToken,
  firebaseWebApiKey,
  fetchImpl = fetch
) {
  if (!idToken || typeof idToken !== 'string' || !firebaseWebApiKey) {
    return null;
  }
  const url = `https://identitytoolkit.googleapis.com/v1/accounts:lookup?key=${encodeURIComponent(firebaseWebApiKey)}`;
  const res = await fetchImpl(url, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ idToken }),
  });
  if (!res.ok) return null;
  const json = await res.json();
  const user = Array.isArray(json?.users) ? json.users[0] : null;
  if (!user || typeof user.localId !== 'string' || !user.localId.trim()) {
    return null;
  }
  return { uid: user.localId };
}

function classifyUpstreamStatus(status, message) {
  const lower = String(message || '').toLowerCase();
  if (status === 429 || lower.includes('quota') || lower.includes('resource_exhausted')) {
    return { status: 429, code: 'QUOTA_EXCEEDED', transient: true };
  }
  if (status === 401 || status === 403 || lower.includes('permission')) {
    return { status: 403, code: 'PERMISSION_DENIED', transient: false };
  }
  if (status === 504 || lower.includes('timeout') || lower.includes('deadline exceeded')) {
    return { status: 504, code: 'TIMEOUT', transient: true };
  }
  if (TRANSIENT_HTTP_STATUS.has(status) || lower.includes('unavailable') || lower.includes('overloaded')) {
    return { status: 503, code: 'GENERIC', transient: true };
  }
  return { status: 502, code: 'GENERIC', transient: !NON_TRANSIENT_HTTP_STATUS.has(status) };
}

/**
 * Redacts any accidental key substring before returning error text to clients.
 */
function safeMessage(raw, apiKey) {
  let msg = typeof raw === 'string' ? raw : 'Upstream AI request failed.';
  if (apiKey && msg.includes(apiKey)) {
    msg = msg.replaceAll(apiKey, '[REDACTED]');
  }
  return msg.slice(0, 240);
}

/**
 * Streams text deltas from Gemini REST SSE endpoint.
 */
async function callGeminiStream({
  apiKey,
  model,
  systemInstruction,
  contents,
  timeoutMs,
  fetchImpl,
  onDelta,
}) {
  const endpoint = `https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(model)}:streamGenerateContent?alt=sse`;
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(new Error('timeout')), timeoutMs);

  try {
    const res = await fetchImpl(endpoint, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'x-goog-api-key': apiKey,
      },
      body: JSON.stringify({
        system_instruction: { parts: [{ text: systemInstruction }] },
        contents,
        generationConfig: {
          maxOutputTokens: AI_SERVER_LIMITS.MAX_OUTPUT_TOKENS,
          temperature: 0.4,
        },
      }),
      signal: controller.signal,
    });

    if (!res.ok) {
      let errText = '';
      try {
        errText = await res.text();
      } catch {
        // ignore body read failure
      }
      const err = new Error(safeMessage(errText || `HTTP ${res.status}`, apiKey));
      err.httpStatus = res.status;
      throw err;
    }

    if (!res.body) {
      throw new Error('Upstream AI stream had no body.');
    }

    const reader = res.body.getReader();
    const decoder = new TextDecoder('utf-8');
    let buffer = '';
    let accumulated = '';

    while (true) {
      const { value, done } = await reader.read();
      if (done) break;
      buffer += decoder.decode(value, { stream: true });
      const lines = buffer.split(/\r?\n/);
      buffer = lines.pop() ?? '';

      for (const line of lines) {
        const trimmed = line.trim();
        if (!trimmed.startsWith('data:')) continue;
        const rawJson = trimmed.slice(5).trim();
        if (!rawJson || rawJson === '[DONE]') continue;
        try {
          const chunk = JSON.parse(rawJson);
          const parts = chunk?.candidates?.[0]?.content?.parts;
          if (!Array.isArray(parts)) continue;
          for (const part of parts) {
            if (typeof part?.text === 'string' && part.text.length > 0) {
              accumulated += part.text;
              if (onDelta) onDelta(part.text);
            }
          }
        } catch {
          // Ignore non-JSON keepalive frames
        }
      }
    }

    return accumulated;
  } catch (err) {
    if (err?.name === 'AbortError' || String(err?.message || '').toLowerCase().includes('timeout')) {
      const timeoutErr = new Error('AI request timed out.');
      timeoutErr.httpStatus = 504;
      throw timeoutErr;
    }
    throw err;
  } finally {
    clearTimeout(timer);
  }
}

/**
 * Resolves explicit CORS header for an allowed Origin only (never wildcard `*`).
 */
export function resolveCorsHeaders(requestOrigin, allowedOriginEnv) {
  const headers = {
    Vary: 'Origin',
    'X-Content-Type-Options': 'nosniff',
  };
  if (!requestOrigin || !allowedOriginEnv) return headers;
  const allowList = allowedOriginEnv
    .split(',')
    .map((o) => o.trim())
    .filter(Boolean);
  if (allowList.includes(requestOrigin)) {
    headers['Access-Control-Allow-Origin'] = requestOrigin;
    headers['Access-Control-Allow-Methods'] = 'POST, OPTIONS';
    headers['Access-Control-Allow-Headers'] = 'Content-Type, Authorization';
  }
  return headers;
}

/**
 * Core framework-agnostic AI chat request handler.
 * Works identically inside Vite dev middleware, standalone Node HTTP server, or Cloud Run/serverless adapters.
 *
 * Returns `{ status, headers, body }` for non-streaming responses OR invokes `onStreamStart` + `onDelta` + `onStreamEnd` when streaming.
 */
export async function handleAiChatRequest({
  method,
  headers = {},
  rawBody = '',
  clientIp = 'unknown',
  env = process.env,
  fetchImpl = fetch,
  verifyToken = null,
  rateLimiter = defaultRateLimiter,
  onStreamEvent = null,
}) {
  const getHeader = (name) => {
    const key = Object.keys(headers).find((k) => k.toLowerCase() === name.toLowerCase());
    return key ? String(headers[key] ?? '') : '';
  };

  const corsHeaders = resolveCorsHeaders(getHeader('origin'), env.ALLOWED_ORIGIN);

  if (method === 'OPTIONS') {
    return { status: 204, headers: corsHeaders, body: null };
  }
  if (method !== 'POST') {
    return {
      status: 405,
      headers: { ...corsHeaders, 'Content-Type': 'application/json' },
      body: { code: 'METHOD_NOT_ALLOWED', message: 'Only POST is supported.' },
    };
  }

  const apiKey = (env.GEMINI_API_KEY || '').trim();
  if (!apiKey) {
    return {
      status: 503,
      headers: { ...corsHeaders, 'Content-Type': 'application/json' },
      body: {
        code: 'SERVER_NOT_CONFIGURED',
        message: 'Server GEMINI_API_KEY is not configured.',
      },
    };
  }

  // Authenticate caller (never trust client-supplied UID).
  const authHeader = getHeader('authorization');
  const bearerMatch = authHeader.match(/^Bearer\s+(.+)$/i);
  let callerKey = `ip:${clientIp}`;
  let isAuthenticated = false;

  if (bearerMatch) {
    const token = bearerMatch[1].trim();
    const verifier =
      verifyToken ||
      ((t) =>
        verifyFirebaseIdTokenWithLookup(
          t,
          (env.FIREBASE_WEB_API_KEY || '').trim(),
          fetchImpl
        ));
    const verified = await verifier(token);
    if (!verified || !verified.uid) {
      return {
        status: 401,
        headers: { ...corsHeaders, 'Content-Type': 'application/json' },
        body: {
          code: 'AUTH_REQUIRED',
          message: 'Invalid or expired authentication token.',
        },
      };
    }
    callerKey = `uid:${verified.uid}`;
    isAuthenticated = true;
  } else {
    const allowGuest = String(env.ALLOW_GUEST_AI || '').toLowerCase() === 'true';
    if (!allowGuest) {
      return {
        status: 401,
        headers: { ...corsHeaders, 'Content-Type': 'application/json' },
        body: {
          code: 'AUTH_REQUIRED',
          message: 'Please sign in with Google to use the AI Assistant.',
        },
      };
    }
  }

  // Rate limit check
  const limit = isAuthenticated
    ? AI_SERVER_LIMITS.AUTH_RATE_LIMIT_PER_MIN
    : AI_SERVER_LIMITS.GUEST_RATE_LIMIT_PER_MIN;
  const rate = rateLimiter.check(callerKey, limit);
  if (!rate.allowed) {
    return {
      status: 429,
      headers: {
        ...corsHeaders,
        'Content-Type': 'application/json',
        'Retry-After': String(Math.ceil(rate.retryAfterMs / 1000)),
      },
      body: {
        code: 'QUOTA_EXCEEDED',
        message: 'Too many AI requests. Please wait a moment and try again.',
      },
    };
  }

  // Enforce body size & JSON validity
  if (typeof rawBody === 'string' && Buffer.byteLength(rawBody, 'utf8') > AI_SERVER_LIMITS.MAX_BODY_BYTES) {
    return {
      status: 413,
      headers: { ...corsHeaders, 'Content-Type': 'application/json' },
      body: { code: 'PAYLOAD_TOO_LARGE', message: 'Request body exceeds maximum allowed size.' },
    };
  }

  let parsedJson;
  try {
    parsedJson = typeof rawBody === 'string' ? JSON.parse(rawBody) : rawBody;
  } catch {
    return {
      status: 400,
      headers: { ...corsHeaders, 'Content-Type': 'application/json' },
      body: { code: 'INVALID_JSON', message: 'Request body must be valid JSON.' },
    };
  }

  const validation = validateAiRequestPayload(parsedJson);
  if (!validation.ok) {
    return {
      status: 400,
      headers: { ...corsHeaders, 'Content-Type': 'application/json' },
      body: { code: 'INVALID_INPUT', message: validation.error },
    };
  }

  const payload = validation.data;
  // Guest Mode safety: even when ALLOW_GUEST_AI=true, only allow stateless/opt-in guidance without cross-user state.
  const systemInstruction = buildSystemInstruction(payload.mode, payload.language);
  const contents = buildGeminiContents(payload);

  const primaryModel = sanitizeModelName(env.GEMINI_PRIMARY_MODEL, DEFAULT_PRIMARY_MODEL);
  const fallbackModel = sanitizeModelName(env.GEMINI_FALLBACK_MODEL, DEFAULT_FALLBACK_MODEL);

  let lastErr = null;
  let fullText = '';
  let emittedAny = false;

  const tryModel = async (model, timeoutMs) => {
    fullText = await callGeminiStream({
      apiKey,
      model,
      systemInstruction,
      contents,
      timeoutMs,
      fetchImpl,
      onDelta: (delta) => {
        emittedAny = true;
        if (onStreamEvent) onStreamEvent({ type: 'delta', delta });
      },
    });
  };

  try {
    await tryModel(primaryModel, AI_SERVER_LIMITS.PRIMARY_TIMEOUT_MS);
  } catch (err) {
    lastErr = err;
    const classified = classifyUpstreamStatus(err?.httpStatus ?? 0, err?.message);
    if (!emittedAny && classified.transient && fallbackModel !== primaryModel) {
      try {
        lastErr = null;
        await tryModel(fallbackModel, AI_SERVER_LIMITS.FALLBACK_TIMEOUT_MS);
      } catch (fallbackErr) {
        lastErr = fallbackErr;
      }
    }
  }

  if (lastErr) {
    const classified = classifyUpstreamStatus(lastErr?.httpStatus ?? 0, lastErr?.message);
    if (onStreamEvent && emittedAny) {
      onStreamEvent({
        type: 'error',
        code: classified.code,
        message: safeMessage(lastErr?.message, apiKey),
      });
    }
    return {
      status: classified.status,
      headers: { ...corsHeaders, 'Content-Type': 'application/json' },
      body: {
        code: classified.code,
        message: safeMessage(lastErr?.message, apiKey),
      },
    };
  }

  if (!fullText.trim()) {
    if (onStreamEvent) {
      onStreamEvent({ type: 'error', code: 'EMPTY_RESPONSE', message: 'Model returned an empty response.' });
    }
    return {
      status: 502,
      headers: { ...corsHeaders, 'Content-Type': 'application/json' },
      body: { code: 'EMPTY_RESPONSE', message: 'Model returned an empty response.' },
    };
  }

  if (onStreamEvent) {
    onStreamEvent({ type: 'done', text: fullText });
  }

  return {
    status: 200,
    headers: { ...corsHeaders, 'Content-Type': 'application/json' },
    body: { text: fullText },
  };
}

const defaultRateLimiter = createRateLimiter();
