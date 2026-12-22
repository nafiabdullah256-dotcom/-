import type { AiErrorKind } from '../types/ai';
import type { AiStrings } from '../i18n/aiStrings';

/**
 * Maps server error codes, HTTP statuses, and network failures to safe, actionable UI categories.
 * Mirrors Android `AiErrorClassifier`.
 */
export function classifyAiErrorCode(code: string | undefined, httpStatus?: number): AiErrorKind {
  switch (code) {
    case 'OFFLINE':
      return 'OFFLINE';
    case 'TIMEOUT':
      return 'TIMEOUT';
    case 'QUOTA_EXCEEDED':
      return 'QUOTA_EXCEEDED';
    case 'AUTH_REQUIRED':
      return 'AUTH_REQUIRED';
    case 'PERMISSION_DENIED':
      return 'PERMISSION_DENIED';
    case 'SERVER_NOT_CONFIGURED':
      return 'SERVER_NOT_CONFIGURED';
    case 'EMPTY_RESPONSE':
      return 'EMPTY_RESPONSE';
    default:
      break;
  }

  if (httpStatus === 401) return 'AUTH_REQUIRED';
  if (httpStatus === 403) return 'PERMISSION_DENIED';
  if (httpStatus === 429) return 'QUOTA_EXCEEDED';
  if (httpStatus === 503) return 'SERVER_NOT_CONFIGURED';
  if (httpStatus === 504) return 'TIMEOUT';
  return 'GENERIC';
}

export function classifyAiThrownError(err: unknown, isOnline = true): AiErrorKind {
  if (!isOnline) return 'OFFLINE';
  if (err && typeof err === 'object' && 'kind' in err) {
    const kind = (err as { kind?: unknown }).kind;
    if (typeof kind === 'string') {
      return kind as AiErrorKind;
    }
  }
  const msg = err instanceof Error ? err.message.toLowerCase() : String(err).toLowerCase();
  if (msg.includes('failed to fetch') || msg.includes('networkerror') || msg.includes('offline')) {
    return 'OFFLINE';
  }
  if (msg.includes('timeout') || msg.includes('deadline')) return 'TIMEOUT';
  if (msg.includes('quota') || msg.includes('429')) return 'QUOTA_EXCEEDED';
  if (msg.includes('401') || msg.includes('unauthenticated')) return 'AUTH_REQUIRED';
  if (msg.includes('403') || msg.includes('permission')) return 'PERMISSION_DENIED';
  return 'GENERIC';
}

export function aiErrorMessageFor(kind: AiErrorKind, s: AiStrings): string {
  switch (kind) {
    case 'OFFLINE':
      return s.errorOffline;
    case 'TIMEOUT':
      return s.errorTimeout;
    case 'QUOTA_EXCEEDED':
      return s.errorQuotaExceeded;
    case 'AUTH_REQUIRED':
      return s.errorAuthRequired;
    case 'PERMISSION_DENIED':
      return s.errorPermissionDenied;
    case 'SERVER_NOT_CONFIGURED':
      return s.errorServerNotConfigured;
    case 'EMPTY_RESPONSE':
      return s.errorEmptyResponse;
    case 'GENERIC':
    case 'NONE':
      return s.errorGeneric;
  }
}
