import type { SyncErrorKind } from '../types/sync';

export class SchemaValidationError extends Error {
  constructor(message: string) {
    super(message);
    this.name = 'SchemaValidationError';
  }
}

export class AccountMismatchError extends Error {
  readonly previousOwnerEmail: string | null;

  constructor(previousOwnerEmail: string | null) {
    super('Local data belongs to a different Google account.');
    this.name = 'AccountMismatchError';
    this.previousOwnerEmail = previousOwnerEmail;
  }
}

export class GuestMigrationLockError extends Error {
  readonly migrationId: string;

  constructor(migrationId: string) {
    super(
      'Guest workspace is temporarily locked while migrating data to your Google account.'
    );
    this.name = 'GuestMigrationLockError';
    this.migrationId = migrationId;
  }
}

export class SyncAuthError extends Error {
  readonly kind: SyncErrorKind;

  constructor(kind: SyncErrorKind, message: string, cause?: unknown) {
    super(message);
    this.name = 'SyncAuthError';
    this.kind = kind;
    if (cause !== undefined) {
      (this as Error & { cause?: unknown }).cause = cause;
    }
  }
}

export function classifySyncError(error: unknown): {
  kind: SyncErrorKind;
  message: string;
  transient: boolean;
} {
  if (error instanceof SchemaValidationError) {
    return { kind: 'VALIDATION_ERROR', message: error.message, transient: false };
  }
  if (error instanceof SyncAuthError) {
    return {
      kind: error.kind,
      message: error.message,
      transient: error.kind === 'OFFLINE' || error.kind === 'QUOTA_EXCEEDED',
    };
  }

  const record = error as { code?: string; message?: string } | null;
  const code = (record?.code ?? '').toLowerCase();
  const message = (record?.message ?? String(error)).trim();
  const lower = message.toLowerCase();

  if (
    code.includes('unavailable') ||
    lower.includes('offline') ||
    lower.includes('network') ||
    lower.includes('failed to fetch')
  ) {
    return { kind: 'OFFLINE', message, transient: true };
  }
  if (code.includes('deadline-exceeded') || lower.includes('timeout')) {
    return { kind: 'OFFLINE', message, transient: true };
  }
  if (code.includes('resource-exhausted') || lower.includes('quota')) {
    return { kind: 'QUOTA_EXCEEDED', message, transient: true };
  }
  if (code.includes('permission-denied') || lower.includes('insufficient permissions')) {
    return { kind: 'PERMISSION_DENIED', message, transient: false };
  }
  if (code.includes('unauthenticated') || code.includes('auth/')) {
    return { kind: 'AUTH_FAILED', message, transient: false };
  }
  return { kind: 'GENERIC', message, transient: false };
}
