import { describe, expect, it } from 'vitest';
import { decideProfileSyncAction, decideSyncAction } from '../../src/sync/conflictResolver';

describe('Android SyncConflictResolver exact parity', () => {
  it('Case 1: only local active exists', () => {
    expect(decideSyncAction(100, null, null, false)).toBe('PUSH_LOCAL');
    expect(decideSyncAction(100, 100, null, false)).toBe('PUSH_DELETE');
    expect(decideSyncAction(100, 150, null, false)).toBe('PUSH_DELETE');
    expect(decideSyncAction(200, 150, null, false)).toBe('PUSH_LOCAL');
  });

  it('Case 2: only local tombstone exists', () => {
    expect(decideSyncAction(null, 100, null, false)).toBe('PUSH_DELETE');
  });

  it('Case 3: only remote exists', () => {
    expect(decideSyncAction(null, null, 100, false)).toBe('PULL_REMOTE');
    expect(decideSyncAction(null, null, 100, true)).toBe('NO_OP');
  });

  it('Case 4: local tombstone vs remote', () => {
    expect(decideSyncAction(null, 100, 200, true)).toBe('NO_OP');
    expect(decideSyncAction(null, 200, 200, false)).toBe('PUSH_DELETE');
    expect(decideSyncAction(null, 300, 200, false)).toBe('PUSH_DELETE');
    expect(decideSyncAction(null, 100, 200, false)).toBe('PULL_REMOTE');
  });

  it('Case 5: both local active and remote exist', () => {
    expect(decideSyncAction(100, null, 100, true)).toBe('DELETE_LOCAL');
    expect(decideSyncAction(100, null, 200, true)).toBe('DELETE_LOCAL');
    // Newer offline edit resurrects remote soft-deleted doc (matches Android)
    expect(decideSyncAction(300, null, 200, true)).toBe('PUSH_LOCAL');
    expect(decideSyncAction(100, null, 200, false)).toBe('PULL_REMOTE');
    expect(decideSyncAction(300, null, 200, false)).toBe('PUSH_LOCAL');
    expect(decideSyncAction(200, null, 200, false)).toBe('NO_OP');
  });

  it('handles profile LWW separately (tie = NO_OP)', () => {
    expect(decideProfileSyncAction(100, null)).toBe('PUSH_CREATE');
    expect(decideProfileSyncAction(null, 100)).toBe('PULL');
    expect(decideProfileSyncAction(100, 200)).toBe('PULL');
    expect(decideProfileSyncAction(300, 200)).toBe('PUSH_UPDATE');
    expect(decideProfileSyncAction(200, 200)).toBe('NO_OP');
    expect(decideProfileSyncAction(null, null)).toBe('NO_OP');
  });
});
