import { getApp, getApps, initializeApp, type FirebaseApp } from 'firebase/app';
import {
  browserLocalPersistence,
  getAuth,
  setPersistence,
  type Auth,
} from 'firebase/auth';
import {
  getFirestore,
  initializeFirestore,
  memoryLocalCache,
  type Firestore,
} from 'firebase/firestore';
import { getFirebaseEnvStatus } from '../config/env';

export interface FirebaseFoundationClient {
  app: FirebaseApp;
  auth: Auth;
  firestore: Firestore;
  databaseId: string;
}

let cachedClient: FirebaseFoundationClient | null = null;
let persistenceConfigured = false;

/**
 * Lazily prepares the Firebase App, Firebase Auth, and the EXISTING named
 * Firestore database (`ai-studio-android-ai-523efa9b-7ba1-45e0-8ece-e3b193ede1da`).
 *
 * Architectural notes:
 * - Uses `memoryLocalCache()` so Dexie.js remains the single authoritative
 *   local database (no split-brain dual IndexedDB caches).
 * - Strictly refuses to fall back to the `(default)` Firestore database.
 * - Never initializes automatically when environment variables are missing.
 */
export function getFirebaseFoundationClient(): FirebaseFoundationClient | null {
  if (cachedClient) {
    return cachedClient;
  }

  const status = getFirebaseEnvStatus();
  if (!status.isConfigured || !status.usesNamedDatabase) {
    return null;
  }

  const app =
    getApps().length > 0
      ? getApp()
      : initializeApp({
          apiKey: status.env.apiKey,
          authDomain: status.env.authDomain,
          projectId: status.env.projectId,
          storageBucket: status.env.storageBucket || undefined,
          messagingSenderId: status.env.messagingSenderId || undefined,
          appId: status.env.appId,
        });

  let firestore: Firestore;
  try {
    firestore = initializeFirestore(
      app,
      { localCache: memoryLocalCache() },
      status.firestoreDatabaseId
    );
  } catch {
    // Already initialized (e.g., HMR reload)
    firestore = getFirestore(app, status.firestoreDatabaseId);
  }

  const auth = getAuth(app);
  if (!persistenceConfigured) {
    persistenceConfigured = true;
    void setPersistence(auth, browserLocalPersistence).catch(() => {
      // Non-fatal in constrained private browsing contexts
    });
  }

  cachedClient = {
    app,
    auth,
    firestore,
    databaseId: status.firestoreDatabaseId,
  };

  return cachedClient;
}
