import { GUEST_DB_NAME, type HisabBondhuWorkspaceDb } from '../sync/dbSchema';
import { serializeProfileCreate } from '../sync/serializers';
import { nextMonotonicEpochMillis } from '../sync/validation';
import type { WorkspaceManager } from '../sync/workspaceManager';
import type { DefaultAvatar, LocalUserProfile } from '../types/sync';

const DRY_SENTINELS = { serverTimestamp: () => 0, deleteField: () => undefined };

export type ProfileFieldKey =
  | 'personalName'
  | 'businessType'
  | 'businessName'
  | 'businessAddress';

async function runWrite<T>(
  manager: WorkspaceManager,
  db: HisabBondhuWorkspaceDb,
  fn: (targetDb: HisabBondhuWorkspaceDb) => Promise<T>
): Promise<T> {
  if (db.workspaceDbName === GUEST_DB_NAME) {
    return manager.mutateGuestWorkspace(fn);
  }
  return fn(db);
}

function makeBaseProfile(existing: LocalUserProfile | undefined): LocalUserProfile {
  return {
    key: 'main',
    personalName: existing?.personalName ?? '',
    businessType: existing?.businessType ?? '',
    businessName: existing?.businessName ?? '',
    businessAddress: existing?.businessAddress ?? '',
    defaultAvatar: existing?.defaultAvatar ?? 'NONE',
    updatedAtMillis: nextMonotonicEpochMillis(existing?.updatedAtMillis ?? null),
    localAvatarDataUrl: existing?.localAvatarDataUrl ?? null,
  };
}

export async function saveProfileDetails(
  manager: WorkspaceManager,
  db: HisabBondhuWorkspaceDb,
  params: {
    personalName: string;
    businessType: string;
    businessName: string;
    businessAddress: string;
  }
): Promise<LocalUserProfile> {
  return runWrite(manager, db, async (targetDb) => {
    const existing = await targetDb.profile.get('main');
    const next: LocalUserProfile = {
      ...makeBaseProfile(existing),
      personalName: params.personalName.trim(),
      businessType: params.businessType.trim(),
      businessName: params.businessName.trim(),
      businessAddress: params.businessAddress.trim(),
    };
    serializeProfileCreate('schema_check_uid', next, DRY_SENTINELS);
    await manager.upsertProfile(targetDb, next);
    return next;
  });
}

export async function updateProfileField(
  manager: WorkspaceManager,
  db: HisabBondhuWorkspaceDb,
  field: ProfileFieldKey,
  value: string
): Promise<LocalUserProfile> {
  return runWrite(manager, db, async (targetDb) => {
    const existing = await targetDb.profile.get('main');
    const next: LocalUserProfile = {
      ...makeBaseProfile(existing),
      [field]: value.trim(),
    };
    serializeProfileCreate('schema_check_uid', next, DRY_SENTINELS);
    await manager.upsertProfile(targetDb, next);
    return next;
  });
}

export async function setDefaultAvatar(
  manager: WorkspaceManager,
  db: HisabBondhuWorkspaceDb,
  avatar: DefaultAvatar
): Promise<LocalUserProfile> {
  return runWrite(manager, db, async (targetDb) => {
    const existing = await targetDb.profile.get('main');
    const next: LocalUserProfile = {
      ...makeBaseProfile(existing),
      defaultAvatar: avatar,
    };
    serializeProfileCreate('schema_check_uid', next, DRY_SENTINELS);
    await manager.upsertProfile(targetDb, next);
    return next;
  });
}

/**
 * Resizes/compresses a picked image strictly client-side to <= 256x256 JPEG data URL
 * so device-local avatars stay compact in IndexedDB and are never uploaded to Firestore.
 */
export async function compressAvatarFile(file: File): Promise<string> {
  if (!file.type.startsWith('image/')) {
    throw new Error('Only image files are supported.');
  }
  const objectUrl = URL.createObjectURL(file);
  try {
    const img = await new Promise<HTMLImageElement>((resolve, reject) => {
      const el = new Image();
      el.onload = () => resolve(el);
      el.onerror = () => reject(new Error('Failed to load selected image.'));
      el.src = objectUrl;
    });

    const maxSize = 256;
    const scale = Math.min(1, maxSize / Math.max(img.width, img.height));
    const width = Math.max(1, Math.round(img.width * scale));
    const height = Math.max(1, Math.round(img.height * scale));
    const canvas = document.createElement('canvas');
    canvas.width = width;
    canvas.height = height;
    const ctx = canvas.getContext('2d');
    if (!ctx) throw new Error('Canvas unavailable.');
    ctx.drawImage(img, 0, 0, width, height);
    return canvas.toDataURL('image/jpeg', 0.8);
  } finally {
    URL.revokeObjectURL(objectUrl);
  }
}

export async function saveLocalAvatar(
  manager: WorkspaceManager,
  db: HisabBondhuWorkspaceDb,
  dataUrl: string
): Promise<LocalUserProfile> {
  return runWrite(manager, db, async (targetDb) => {
    const existing = await targetDb.profile.get('main');
    const next: LocalUserProfile = {
      ...makeBaseProfile(existing),
      localAvatarDataUrl: dataUrl,
    };
    await targetDb.profile.put(next);
    return next;
  });
}

export async function removeLocalAvatar(
  manager: WorkspaceManager,
  db: HisabBondhuWorkspaceDb
): Promise<void> {
  return runWrite(manager, db, async (targetDb) => {
    const existing = await targetDb.profile.get('main');
    if (!existing) return;
    await targetDb.profile.put({
      ...existing,
      localAvatarDataUrl: null,
      updatedAtMillis: nextMonotonicEpochMillis(existing.updatedAtMillis),
    });
  });
}
