import {
  GoogleAuthProvider,
  getRedirectResult,
  onAuthStateChanged,
  signInWithPopup,
  signInWithRedirect,
  signOut,
  type User,
} from 'firebase/auth';
import { getFirebaseFoundationClient } from '../lib/firebase';
import { SyncAuthError } from '../sync/errors';
import type { AuthUserInfo } from '../types/sync';

function mapUser(user: User | null): AuthUserInfo | null {
  if (!user) return null;
  return {
    uid: user.uid,
    displayName: user.displayName ?? '',
    email: user.email ?? '',
    photoUrl: user.photoURL ?? null,
  };
}

function createGoogleProvider(): GoogleAuthProvider {
  const provider = new GoogleAuthProvider();
  provider.setCustomParameters({ prompt: 'select_account' });
  return provider;
}

export function getCurrentAuthUser(): AuthUserInfo | null {
  const client = getFirebaseFoundationClient();
  if (!client) return null;
  return mapUser(client.auth.currentUser);
}

export function subscribeToAuthState(
  callback: (user: AuthUserInfo | null) => void
): () => void {
  const client = getFirebaseFoundationClient();
  if (!client) {
    callback(null);
    return () => {};
  }
  return onAuthStateChanged(client.auth, (user) => {
    callback(mapUser(user));
  });
}

export async function consumeRedirectSignIn(): Promise<AuthUserInfo | null> {
  const client = getFirebaseFoundationClient();
  if (!client) return null;
  try {
    const result = await getRedirectResult(client.auth);
    return mapUser(result?.user ?? null);
  } catch (error) {
    const code = (error as { code?: string })?.code ?? '';
    if (code === 'auth/popup-closed-by-user' || code === 'auth/cancelled-popup-request') {
      return null;
    }
    throw new SyncAuthError('AUTH_FAILED', (error as Error)?.message || 'Redirect sign-in failed.', error);
  }
}

/**
 * Signs in using Google Sign-In ONLY (anonymous auth is strictly prohibited).
 * Uses popup primary with automatic redirect fallback when blocked in mobile/standalone PWA.
 */
export async function signInWithGoogle(): Promise<AuthUserInfo | 'REDIRECT_STARTED'> {
  const client = getFirebaseFoundationClient();
  if (!client) {
    throw new SyncAuthError(
      'AUTH_CONFIG_MISSING',
      'Firebase Web App environment variables are not configured.'
    );
  }

  const provider = createGoogleProvider();
  try {
    const credential = await signInWithPopup(client.auth, provider);
    const mapped = mapUser(credential.user);
    if (!mapped) {
      throw new SyncAuthError('AUTH_FAILED', 'No Google account returned.');
    }
    return mapped;
  } catch (error) {
    const code = (error as { code?: string })?.code ?? '';
    if (code === 'auth/popup-blocked' || code === 'auth/operation-not-supported-in-this-environment') {
      await signInWithRedirect(client.auth, provider);
      return 'REDIRECT_STARTED';
    }
    if (code === 'auth/popup-closed-by-user' || code === 'auth/cancelled-popup-request') {
      throw new SyncAuthError('AUTH_FAILED', 'Sign-in cancelled.', error);
    }
    throw new SyncAuthError(
      'AUTH_FAILED',
      (error as Error)?.message || 'Google Sign-In failed.',
      error
    );
  }
}

export async function signOutGoogle(): Promise<void> {
  const client = getFirebaseFoundationClient();
  if (!client) return;
  await signOut(client.auth);
}
