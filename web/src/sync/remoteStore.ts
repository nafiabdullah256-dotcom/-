import {
  collection,
  doc,
  getDoc,
  getDocs,
  setDoc,
  updateDoc,
  type Firestore,
} from 'firebase/firestore';

export interface RemoteDocEntry {
  id: string;
  data: Record<string, unknown>;
}

/**
 * Abstraction over Firestore collection/document operations so the exact same
 * SyncEngine runs against production Firestore, the Firestore Emulator, and
 * fast in-memory Vitest mocks.
 */
export interface RemoteSyncStore {
  getProfile(uid: string): Promise<Record<string, unknown> | null>;
  setProfile(uid: string, payload: Record<string, unknown>): Promise<void>;
  updateProfile(uid: string, payload: Record<string, unknown>): Promise<void>;
  listCollection(uid: string, collectionName: string): Promise<RemoteDocEntry[]>;
  setDocument(
    uid: string,
    collectionName: string,
    syncId: string,
    payload: Record<string, unknown>
  ): Promise<void>;
  updateDocument(
    uid: string,
    collectionName: string,
    syncId: string,
    payload: Record<string, unknown>
  ): Promise<void>;
}

export class FirestoreRemoteSyncStore implements RemoteSyncStore {
  private readonly db: Firestore;

  constructor(db: Firestore) {
    this.db = db;
  }

  async getProfile(uid: string): Promise<Record<string, unknown> | null> {
    const snap = await getDoc(doc(this.db, 'users', uid, 'profile', 'main'));
    return snap.exists() ? (snap.data() as Record<string, unknown>) : null;
  }

  async setProfile(uid: string, payload: Record<string, unknown>): Promise<void> {
    await setDoc(doc(this.db, 'users', uid, 'profile', 'main'), payload);
  }

  async updateProfile(uid: string, payload: Record<string, unknown>): Promise<void> {
    await updateDoc(doc(this.db, 'users', uid, 'profile', 'main'), payload);
  }

  async listCollection(uid: string, collectionName: string): Promise<RemoteDocEntry[]> {
    const snap = await getDocs(collection(this.db, 'users', uid, collectionName));
    return snap.docs.map((d) => ({
      id: d.id,
      data: d.data() as Record<string, unknown>,
    }));
  }

  async setDocument(
    uid: string,
    collectionName: string,
    syncId: string,
    payload: Record<string, unknown>
  ): Promise<void> {
    await setDoc(doc(this.db, 'users', uid, collectionName, syncId), payload);
  }

  async updateDocument(
    uid: string,
    collectionName: string,
    syncId: string,
    payload: Record<string, unknown>
  ): Promise<void> {
    await updateDoc(doc(this.db, 'users', uid, collectionName, syncId), payload);
  }
}
