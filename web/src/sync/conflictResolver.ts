export type SyncDecision =
  | 'PUSH_LOCAL'
  | 'PULL_REMOTE'
  | 'DELETE_LOCAL'
  | 'PUSH_DELETE'
  | 'NO_OP';

/**
 * Exact 1:1 TypeScript port of Android `SyncConflictResolver.decide(...)`
 * from `app/src/main/java/com/example/data/cloud/CloudModels.kt`.
 */
export function decideSyncAction(
  localUpdatedAtMillis: number | null,
  localDeletedAtMillis: number | null,
  remoteUpdatedAtMillis: number | null,
  remoteDeleted: boolean
): SyncDecision {
  // Case 1: Only local exists (active)
  if (remoteUpdatedAtMillis === null && localUpdatedAtMillis !== null) {
    return localDeletedAtMillis !== null && localDeletedAtMillis >= localUpdatedAtMillis
      ? 'PUSH_DELETE'
      : 'PUSH_LOCAL';
  }
  // Case 2: Only local tombstone exists (never uploaded or already deleted locally)
  if (remoteUpdatedAtMillis === null && localDeletedAtMillis !== null) {
    return 'PUSH_DELETE';
  }
  // Case 3: Only remote exists
  if (
    localUpdatedAtMillis === null &&
    localDeletedAtMillis === null &&
    remoteUpdatedAtMillis !== null
  ) {
    return remoteDeleted ? 'NO_OP' : 'PULL_REMOTE';
  }
  // Case 4: Local tombstone vs remote record
  if (localDeletedAtMillis !== null && remoteUpdatedAtMillis !== null) {
    if (remoteDeleted) return 'NO_OP';
    return localDeletedAtMillis >= remoteUpdatedAtMillis ? 'PUSH_DELETE' : 'PULL_REMOTE';
  }
  // Case 5: Both local active and remote exist
  if (localUpdatedAtMillis !== null && remoteUpdatedAtMillis !== null) {
    if (remoteDeleted) {
      return remoteUpdatedAtMillis >= localUpdatedAtMillis ? 'DELETE_LOCAL' : 'PUSH_LOCAL';
    }
    if (remoteUpdatedAtMillis > localUpdatedAtMillis) return 'PULL_REMOTE';
    if (localUpdatedAtMillis > remoteUpdatedAtMillis) return 'PUSH_LOCAL';
    return 'NO_OP';
  }
  return 'NO_OP';
}

/**
 * Profile sync decision matching Android `CloudSyncRepository.syncProfile(...)`
 * (separate rule from entity sync; tie = NO_OP, no deletion flag).
 */
export function decideProfileSyncAction(
  localUpdatedAtMillis: number | null,
  remoteUpdatedAtMillis: number | null
): 'PUSH_CREATE' | 'PUSH_UPDATE' | 'PULL' | 'NO_OP' {
  if (remoteUpdatedAtMillis === null && localUpdatedAtMillis !== null) {
    return 'PUSH_CREATE';
  }
  if (
    remoteUpdatedAtMillis !== null &&
    (localUpdatedAtMillis === null || remoteUpdatedAtMillis > localUpdatedAtMillis)
  ) {
    return 'PULL';
  }
  if (
    remoteUpdatedAtMillis !== null &&
    localUpdatedAtMillis !== null &&
    localUpdatedAtMillis > remoteUpdatedAtMillis
  ) {
    return 'PUSH_UPDATE';
  }
  return 'NO_OP';
}
