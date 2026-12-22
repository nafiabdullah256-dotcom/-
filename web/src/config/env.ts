export const EXPECTED_PROJECT_ID = 'gen-lang-client-0566948713';
export const EXPECTED_FIRESTORE_DATABASE_ID =
  'ai-studio-android-ai-523efa9b-7ba1-45e0-8ece-e3b193ede1da';

export interface FirebaseWebEnv {
  apiKey: string;
  authDomain: string;
  projectId: string;
  storageBucket: string;
  messagingSenderId: string;
  appId: string;
  firestoreDatabaseId: string;
}

export interface FirebaseEnvStatus {
  isConfigured: boolean;
  missingKeys: string[];
  databaseIdConfigured: boolean;
  usesNamedDatabase: boolean;
  projectId: string;
  firestoreDatabaseId: string;
  env: FirebaseWebEnv;
}

function readEnv(value: string | undefined): string {
  return (value ?? '').trim();
}

/**
 * Reads Firebase Web SDK settings strictly from Vite environment variables.
 * Never embeds API keys or server secrets in source code.
 */
export function getFirebaseEnvStatus(): FirebaseEnvStatus {
  const env: FirebaseWebEnv = {
    apiKey: readEnv(import.meta.env.VITE_FIREBASE_API_KEY),
    authDomain: readEnv(import.meta.env.VITE_FIREBASE_AUTH_DOMAIN),
    projectId: readEnv(import.meta.env.VITE_FIREBASE_PROJECT_ID),
    storageBucket: readEnv(import.meta.env.VITE_FIREBASE_STORAGE_BUCKET),
    messagingSenderId: readEnv(import.meta.env.VITE_FIREBASE_MESSAGING_SENDER_ID),
    appId: readEnv(import.meta.env.VITE_FIREBASE_APP_ID),
    firestoreDatabaseId: readEnv(import.meta.env.VITE_FIREBASE_FIRESTORE_DATABASE_ID),
  };

  const missingKeys: string[] = [];
  if (!env.apiKey) missingKeys.push('VITE_FIREBASE_API_KEY');
  if (!env.authDomain) missingKeys.push('VITE_FIREBASE_AUTH_DOMAIN');
  if (!env.projectId) missingKeys.push('VITE_FIREBASE_PROJECT_ID');
  if (!env.appId) missingKeys.push('VITE_FIREBASE_APP_ID');
  if (!env.firestoreDatabaseId) {
    missingKeys.push('VITE_FIREBASE_FIRESTORE_DATABASE_ID');
  }

  const databaseIdConfigured = env.firestoreDatabaseId.length > 0;
  const usesNamedDatabase =
    databaseIdConfigured && env.firestoreDatabaseId !== '(default)';

  return {
    isConfigured: missingKeys.length === 0 && usesNamedDatabase,
    missingKeys,
    databaseIdConfigured,
    usesNamedDatabase,
    projectId: env.projectId || EXPECTED_PROJECT_ID,
    firestoreDatabaseId: env.firestoreDatabaseId || EXPECTED_FIRESTORE_DATABASE_ID,
    env,
  };
}

/**
 * Resolves the server-side AI endpoint path/URL.
 * Only permits same-origin relative `/api/...` paths or explicit `https://` / `http://127.0.0.1` URLs.
 * Never holds or reads a Gemini API key in browser code.
 */
export function getAiApiEndpoint(): string {
  const raw = readEnv(import.meta.env.VITE_AI_API_ENDPOINT);
  if (!raw) return '/api/ai/chat';
  if (raw.startsWith('/') && !raw.startsWith('//')) {
    return raw;
  }
  try {
    const parsed = new URL(raw);
    if (
      parsed.protocol === 'https:' ||
      (parsed.protocol === 'http:' &&
        (parsed.hostname === '127.0.0.1' || parsed.hostname === 'localhost'))
    ) {
      return parsed.toString();
    }
  } catch {
    // Fall back to safe same-origin default
  }
  return '/api/ai/chat';
}

