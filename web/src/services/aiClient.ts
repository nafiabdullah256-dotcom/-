import { getAiApiEndpoint } from '../config/env';
import { classifyAiErrorCode, classifyAiThrownError } from '../domain/aiErrorClassifier';
import type { AiChatRequestPayload, AiErrorKind } from '../types/ai';

export class AiClientError extends Error {
  readonly kind: AiErrorKind;
  readonly httpStatus?: number;

  constructor(kind: AiErrorKind, message: string, httpStatus?: number) {
    super(message);
    this.name = 'AiClientError';
    this.kind = kind;
    this.httpStatus = httpStatus;
  }
}

export interface SendAiChatOptions {
  payload: AiChatRequestPayload;
  idToken?: string | null;
  endpoint?: string;
  signal?: AbortSignal;
  isOnline?: boolean;
  fetchImpl?: typeof fetch;
  onChunk?: (accumulatedText: string) => void;
}

/**
 * Calls the secure server-side `/api/ai/chat` proxy (never holds or sends a Gemini API key).
 * Supports NDJSON streaming deltas with graceful JSON fallback and AbortController cancellation.
 */
export async function sendAiChatStream(options: SendAiChatOptions): Promise<string> {
  const {
    payload,
    idToken = null,
    endpoint = getAiApiEndpoint(),
    signal,
    isOnline = typeof navigator !== 'undefined' ? navigator.onLine : true,
    fetchImpl = fetch,
    onChunk,
  } = options;

  if (!isOnline) {
    throw new AiClientError('OFFLINE', 'No internet connection.');
  }

  const headers: Record<string, string> = {
    'Content-Type': 'application/json',
    Accept: 'application/x-ndjson, application/json',
  };
  if (idToken) {
    headers.Authorization = `Bearer ${idToken}`;
  }

  // Defense-in-depth: never attach business context in Student Mode on the client either.
  const sanitizedPayload: AiChatRequestPayload =
    payload.mode === 'student'
      ? {
          mode: 'student',
          language: payload.language,
          prompt: payload.prompt,
          history: payload.history,
          topicContext: payload.topicContext,
        }
      : {
          mode: 'business',
          language: payload.language,
          prompt: payload.prompt,
          history: payload.history,
          financialContextBlock: payload.financialContextBlock,
        };

  let response: Response;
  try {
    response = await fetchImpl(endpoint, {
      method: 'POST',
      headers,
      body: JSON.stringify(sanitizedPayload),
      signal,
    });
  } catch (err) {
    if (err instanceof DOMException && err.name === 'AbortError') {
      throw err;
    }
    throw new AiClientError(
      classifyAiThrownError(err, isOnline),
      err instanceof Error ? err.message : 'Network request failed.'
    );
  }

  if (!response.ok) {
    let code: string | undefined;
    let message = `AI request failed (${response.status}).`;
    try {
      const errJson = (await response.json()) as { code?: unknown; message?: unknown };
      if (typeof errJson.code === 'string') code = errJson.code;
      if (typeof errJson.message === 'string') message = errJson.message;
    } catch {
      // keep default message
    }
    throw new AiClientError(classifyAiErrorCode(code, response.status), message, response.status);
  }

  const contentType = (response.headers.get('content-type') || '').toLowerCase();

  if (contentType.includes('application/x-ndjson') && response.body) {
    const reader = response.body.getReader();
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
        if (!trimmed) continue;
        let evt: { type?: string; delta?: string; text?: string; code?: string; message?: string };
        try {
          evt = JSON.parse(trimmed);
        } catch {
          continue;
        }
        if (evt.type === 'delta' && typeof evt.delta === 'string') {
          accumulated += evt.delta;
          onChunk?.(accumulated);
        } else if (evt.type === 'done' && typeof evt.text === 'string' && !accumulated) {
          accumulated = evt.text;
          onChunk?.(accumulated);
        } else if (evt.type === 'error') {
          throw new AiClientError(
            classifyAiErrorCode(evt.code),
            evt.message || 'AI streaming failed.'
          );
        }
      }
    }

    if (!accumulated.trim()) {
      throw new AiClientError('EMPTY_RESPONSE', 'Model returned an empty response.');
    }
    return accumulated;
  }

  // Standard JSON response fallback
  const data = (await response.json()) as { text?: unknown; code?: string; message?: string };
  if (typeof data.text !== 'string' || !data.text.trim()) {
    throw new AiClientError(
      classifyAiErrorCode(data.code || 'EMPTY_RESPONSE'),
      data.message || 'Model returned an empty response.'
    );
  }
  onChunk?.(data.text);
  return data.text;
}
