export type AppLanguage = 'bn' | 'en';

export interface ShellStrings {
  appName: string;
  tagline: string;
  phaseBadge: string;
  langToggleLabel: string;
  statusOnline: string;
  statusOffline: string;
  navHome: string;
  navOffline: string;
  navSetup: string;
  heroTitle: string;
  heroBody: string;
  heroAlt: string;
  installTitle: string;
  installBody: string;
  installAction: string;
  installManualHint: string;
  installedBadge: string;
  sectionStatusTitle: string;
  cardPwaTitle: string;
  cardPwaStandalone: string;
  cardPwaBrowser: string;
  cardSwTitle: string;
  cardSwReady: string;
  cardSwPending: string;
  cardDbTitle: string;
  cardDbReady: string;
  cardDbMissing: string;
  cardIndexedDbTitle: string;
  cardIndexedDbDesc: string;
  roadmapTitle: string;
  roadmapSubtitle: string;
  roadmapItems: Array<{ phase: string; title: string; state: 'done' | 'next' }>;
  offlineTitle: string;
  offlineSubtitle: string;
  offlineBody: string;
  offlineCachedNote: string;
  offlineRetry: string;
  offlineConnectedBanner: string;
  offlineDemoHint: string;
  setupTitle: string;
  setupSubtitle: string;
  setupFirebaseTitle: string;
  setupProjectLabel: string;
  setupDatabaseLabel: string;
  setupNamedDbOk: string;
  setupNamedDbWarn: string;
  setupEnvConfigured: string;
  setupEnvIncomplete: string;
  setupMissingLabel: string;
  setupNoWritesNote: string;
  setupAndroidSafeNote: string;
  setupLanguageLabel: string;
  setupManualStepsTitle: string;
  setupManualSteps: string[];
  // Phase 2: Auth, Account Isolation & Sync
  authCardTitle: string;
  authGuestMode: string;
  authGuestHint: string;
  authSignInGoogle: string;
  authSignOut: string;
  authSyncNow: string;
  authSyncing: string;
  authStatusSynced: string;
  authStatusOfflinePending: string;
  authStatusError: string;
  authLastSyncedLabel: string;
  authNeverSynced: string;
  authPendingTombstonesLabel: string;
  authScopeNotice: string;
  authAccountSwitchedNotice: string;
  authDismiss: string;
  authEnvRequiredNotice: string;
  // Phase 2: Guest Migration & Write Lock
  guestLockBanner: string;
  guestLockReviewBtn: string;
  migTitle: string;
  migSubtitle: string;
  migWriteLockNotice: string;
  migGuestCountLabel: string;
  migStateLabel: string;
  migMergeButton: string;
  migResumeButton: string;
  migKeepSeparateButton: string;
  migDownloadBackupButton: string;
  migConfirmClearButton: string;
  migReadyToClearNotice: string;
  migVerifyOk: string;
  migCloseButton: string;
  migStateNames: Record<string, string>;
  footerNote: string;
}

export const STRINGS: Record<AppLanguage, ShellStrings> = {
  bn: {
    appName: 'হিসাব বন্ধু',
    tagline: 'ব্যবসা ও শিক্ষার আধুনিক হিসাবরক্ষণ অ্যাপ',
    phaseBadge: 'পর্ব ২ • অথেনটিকেশন ও সিঙ্ক',
    langToggleLabel: 'English',
    statusOnline: 'অনলাইন',
    statusOffline: 'অফলাইন',
    navHome: 'হোম',
    navOffline: 'অফলাইন',
    navSetup: 'সেটআপ',
    heroTitle: 'সহজ ও নিরাপদ ওয়েব হিসাবরক্ষণ',
    heroBody:
      'হিসাব বন্ধুর ওয়েব অ্যাপে এখন Google সাইন-ইন, অ্যাকাউন্ট-ভিত্তিক আলাদা IndexedDB স্টোরেজ, নিরাপদ গেস্ট মাইগ্রেশন ও Firestore সিঙ্ক ইঞ্জিন যুক্ত হয়েছে।',
    heroAlt: 'হিসাবরক্ষণ ও ব্যবসার অগ্রগতির চিত্র',
    installTitle: 'হোম স্ক্রিনে ইনস্টল করুন',
    installBody:
      'APK ছাড়াই ব্রাউজার বার ছাড়া পূর্ণ-স্ক্রিন অ্যাপ হিসেবে হিসাব বন্ধু ব্যবহার করুন।',
    installAction: 'ইনস্টল করুন',
    installManualHint:
      'অ্যান্ড্রয়েড Chrome-এ মেনু (⋮) খুলে “Add to Home screen” বা “Install app” নির্বাচন করুন।',
    installedBadge: 'ইনস্টল সম্পন্ন (Standalone)',
    sectionStatusTitle: 'পর্ব ২ প্রস্তুতির অবস্থা',
    cardPwaTitle: 'অ্যাপ মোড',
    cardPwaStandalone: 'পূর্ণ-স্ক্রিন (Standalone) চালু আছে',
    cardPwaBrowser: 'ব্রাউজারে চলছে — ইনস্টলের জন্য প্রস্তুত',
    cardSwTitle: 'সার্ভিস ওয়ার্কার',
    cardSwReady: 'অ্যাপ-শেল ক্যাশ সক্রিয় আছে',
    cardSwPending: 'প্রোডাকশন বিল্ড বা HTTPS-এ সক্রিয় হবে',
    cardDbTitle: 'নেমড Firestore সংযোগ',
    cardDbReady: 'কনফিগারেশন সম্পূর্ণ (নিরাপদ সিঙ্ক প্রস্তুত)',
    cardDbMissing: 'Firebase Web env ভ্যারিয়েবল দেওয়া বাকি আছে',
    cardIndexedDbTitle: 'IndexedDB (Dexie.js)',
    cardIndexedDbDesc: 'গেস্ট ও প্রতি Google অ্যাকাউন্টের জন্য সম্পূর্ণ আলাদা ডাটাবেস',
    roadmapTitle: 'পর্যায়ক্রমিক উন্নয়ন পরিকল্পনা',
    roadmapSubtitle: 'পর্ব ২ অনুমোদনের পর ব্যবসা মোড যুক্ত করা হবে',
    roadmapItems: [
      { phase: 'পর্ব ১', title: 'PWA শেল, ম্যানিফেস্ট, অফলাইন ফলব্যাক ও Firebase ভিত্তি', state: 'done' },
      { phase: 'পর্ব ২', title: 'Google সাইন-ইন, আলাদা IndexedDB, নিরাপদ গেস্ট মাইগ্রেশন ও সিঙ্ক', state: 'done' },
      { phase: 'পর্ব ৩', title: 'ব্যবসা মোড: লেনদেন, বাকি, রিপোর্ট ও ইনভেন্টরি', state: 'next' },
      { phase: 'পর্ব ৪', title: 'স্টুডেন্ট মোড: ৭৪টি পাঠ, অনুশীলন ও কুইজ', state: 'next' },
      { phase: 'পর্ব ৫', title: 'Gemini সহকারী (Firebase AI Logic + App Check)', state: 'next' },
    ],
    offlineTitle: 'অফলাইন ফলব্যাক স্ক্রিন',
    offlineSubtitle: 'ইন্টারনেট বিচ্ছিন্ন হলে এই স্ক্রিনটি স্বয়ংক্রিয়ভাবে কাজ করবে',
    offlineBody:
      'বর্তমানে ইন্টারনেট সংযোগ পাওয়া যাচ্ছে না। অ্যাপ-শেল ক্যাশ থাকায় মূল পাতা খোলা যাবে, এবং সংযোগ ফিরে এলে স্থানীয় পরিবর্তনগুলো স্বয়ংক্রিয়ভাবে সিঙ্ক হবে।',
    offlineCachedNote: 'নিরাপত্তার কারণে Firebase API ও অথেনটিকেশন কল কখনোই Service Worker-এ ক্যাশ করা হয় না।',
    offlineRetry: 'সংযোগ পুনরায় পরীক্ষা করুন',
    offlineConnectedBanner: 'আপনি এখন অনলাইনে আছেন। এটি অফলাইন ফলব্যাক স্ক্রিনের প্রিভিউ।',
    offlineDemoHint: 'সংযোগ বন্ধ করে রিলোড করলে এই ফলব্যাক স্বয়ংক্রিয়ভাবে দেখাবে।',
    setupTitle: 'কনফিগারেশন ও নিরাপত্তা অবস্থা',
    setupSubtitle: 'অ্যান্ড্রয়েড প্রজেক্ট ও Firestore Security Rules সম্পূর্ণ অপরিবর্তিত',
    setupFirebaseTitle: 'Firebase ও Named Firestore',
    setupProjectLabel: 'প্রজেক্ট আইডি',
    setupDatabaseLabel: 'Firestore ডাটাবেস আইডি',
    setupNamedDbOk: 'বিদ্যমান নেমড ডাটাবেস নির্বাচিত আছে',
    setupNamedDbWarn: 'সতর্কতা: (default) ডাটাবেস ব্যবহার করবেন না',
    setupEnvConfigured: 'Web SDK env ভ্যারিয়েবল প্রস্তুত',
    setupEnvIncomplete: 'Web SDK env ভ্যারিয়েবল অসম্পূর্ণ (.env.local দেখুন)',
    setupMissingLabel: 'বাকি ভ্যারিয়েবল',
    setupNoWritesNote: 'সকল সিঙ্ক রাইট কঠোর safe-integer এবং firestore.rules যাচাইয়ের মধ্য দিয়ে যায়।',
    setupAndroidSafeNote: 'মূল অ্যান্ড্রয়েড প্রজেক্ট ও Firestore Security Rules সম্পূর্ণ অপরিবর্তিত রয়েছে।',
    setupLanguageLabel: 'অ্যাপের ভাষা',
    setupManualStepsTitle: 'ম্যানুয়াল সেটআপ তালিকা',
    setupManualSteps: [
      'Firebase Console-এ গিয়ে একটি নতুন Web App (</>) নিবন্ধন করুন।',
      'web/.env.example কপি করে web/.env.local তৈরি করুন এবং apiKey ও appId বসান।',
      'Hosting ডোমেইনটি Firebase Auth Authorized Domains-এ যোগ করুন।',
      'AI যুক্ত করার আগে Firebase App Check-এ Web reCAPTCHA সাইট-কি নিবন্ধন করুন।',
    ],
    authCardTitle: 'অ্যাকাউন্ট ও ক্লাউড সিঙ্ক',
    authGuestMode: 'গেস্ট মোড (শুধু এই ডিভাইসে)',
    authGuestHint: 'আপনার হিসাব নিরাপদে সংরক্ষণ ও সব ডিভাইসে সিঙ্ক করতে Google দিয়ে সাইন-ইন করুন।',
    authSignInGoogle: 'Google দিয়ে সাইন-ইন করুন',
    authSignOut: 'সাইন-আউট করুন',
    authSyncNow: 'এখনই সিঙ্ক করুন',
    authSyncing: 'সিঙ্ক হচ্ছে...',
    authStatusSynced: 'ক্লাউডের সাথে সিঙ্ক সম্পন্ন',
    authStatusOfflinePending: 'অফলাইন — সংযোগ ফিরলে সিঙ্ক হবে',
    authStatusError: 'সিঙ্কে সমস্যা হয়েছে',
    authLastSyncedLabel: 'সর্বশেষ সিঙ্ক',
    authNeverSynced: 'এখনো সিঙ্ক হয়নি',
    authPendingTombstonesLabel: 'অপেক্ষমাণ মুছে ফেলার রেকর্ড',
    authScopeNotice: 'অ্যান্ড্রয়েড অ্যাপের ৮টি ব্যবসা কালেকশন সিঙ্ক হয় (ছাত্র অগ্রগতি ও AI চ্যাট আপাতত ডিভাইসে থাকে)।',
    authAccountSwitchedNotice: 'অন্য একটি Google অ্যাকাউন্টে লগইন করা হয়েছে। আগের অ্যাকাউন্টের স্থানীয় ডেটা সম্পূর্ণ আলাদা রাখা আছে।',
    authDismiss: 'বুঝেছি',
    authEnvRequiredNotice: 'Google সাইন-ইন চালু করতে web/.env.local-এ Firebase Web SDK তথ্য দিন।',
    guestLockBanner: 'গেস্ট ডেটা মাইগ্রেশন চলছে — তথ্য হারানো এড়াতে গেস্ট ওয়ার্কস্পেস সাময়িকভাবে লক করা আছে।',
    guestLockReviewBtn: 'অবস্থা দেখুন',
    migTitle: 'গেস্ট ডেটা Google অ্যাকাউন্টে যুক্ত করুন',
    migSubtitle: 'কোনো তথ্য না হারিয়ে ধাপে ধাপে নিরাপদ স্থানান্তর',
    migWriteLockNotice: 'সুরক্ষার জন্য মাইগ্রেশন সম্পূর্ণ বা বাতিল না হওয়া পর্যন্ত গেস্ট ডেটাবেসে নতুন পরিবর্তন সাময়িকভাবে বন্ধ রাখা হয়েছে।',
    migGuestCountLabel: 'গেস্ট ওয়ার্কস্পেসে মোট রেকর্ড',
    migStateLabel: 'বর্তমান ধাপ',
    migMergeButton: 'নিরাপদে যুক্ত করুন (প্রস্তাবিত)',
    migResumeButton: 'মাইগ্রেশন পুনরায় শুরু করুন',
    migKeepSeparateButton: 'আলাদা রাখুন ও আনলক করুন',
    migDownloadBackupButton: 'ব্যাকআপ JSON ডাউনলোড',
    migConfirmClearButton: 'নিশ্চিত: গেস্ট ডেটা পরিষ্কার করুন',
    migReadyToClearNotice: 'সব রেকর্ড যাচাই ও ক্লাউড সিঙ্ক সফল হয়েছে। আপনার অনুমতি ছাড়া গেস্ট ডেটা কখনোই স্বয়ংক্রিয়ভাবে মুছে ফেলা হবে না।',
    migVerifyOk: 'সকল রেকর্ডের ফরেন-কি ও safe-integer যাচাই সফল হয়েছে।',
    migCloseButton: 'পরে দেখুন',
    migStateNames: {
      IDLE: 'প্রস্তুত',
      BACKUP_CREATED: 'সম্পূর্ণ ব্যাকআপ তৈরি হয়েছে',
      COPYING_RECORDS: 'রেকর্ড কপি করা হচ্ছে',
      VERIFYING_INTEGRITY: 'তথ্যের অখণ্ডতা যাচাই চলছে',
      AWAITING_CLOUD_SYNC: 'ক্লাউড সিঙ্কের অপেক্ষায়',
      READY_TO_CLEAR_GUEST: 'যাচাই ও সিঙ্ক সম্পন্ন — অনুমোদনের অপেক্ষায়',
      COMPLETED: 'মাইগ্রেশন সম্পন্ন',
      FAILED_RECOVERABLE: 'সাময়িক ত্রুটি — পুনরুদ্ধারযোগ্য',
    },
    footerNote: 'হিসাব বন্ধু • বিচ্ছিন্ন ওয়েব PWA (/web)',
  },
  en: {
    appName: 'Hisab Bondhu',
    tagline: 'Modern accounting app for business and learning',
    phaseBadge: 'Phase 2 • Auth & Sync',
    langToggleLabel: 'বাংলা',
    statusOnline: 'Online',
    statusOffline: 'Offline',
    navHome: 'Home',
    navOffline: 'Offline',
    navSetup: 'Setup',
    heroTitle: 'Simple, safe web accounting shell',
    heroBody:
      'Hisab Bondhu Web now includes Google Sign-In, physically isolated per-account IndexedDB workspaces, a crash-safe guest migration journal, and the Firestore sync engine.',
    heroAlt: 'Accounting and business growth illustration',
    installTitle: 'Install to Home Screen',
    installBody:
      'Launch Hisab Bondhu fullscreen without browser address bars — no APK install required.',
    installAction: 'Install app',
    installManualHint:
      'On Android Chrome, open the menu (⋮) and choose “Add to Home screen” or “Install app”.',
    installedBadge: 'Installed (Standalone)',
    sectionStatusTitle: 'Phase 2 Readiness',
    cardPwaTitle: 'Display Mode',
    cardPwaStandalone: 'Running fullscreen (Standalone)',
    cardPwaBrowser: 'Running in browser — ready to install',
    cardSwTitle: 'Service Worker',
    cardSwReady: 'App-shell cache is active',
    cardSwPending: 'Activates on production preview / HTTPS build',
    cardDbTitle: 'Named Firestore Target',
    cardDbReady: 'Environment ready for secure sync',
    cardDbMissing: 'Awaiting Firebase Web env values',
    cardIndexedDbTitle: 'IndexedDB (Dexie.js)',
    cardIndexedDbDesc: 'Isolated database for Guest and each Google UID',
    roadmapTitle: 'Phased Rollout Plan',
    roadmapSubtitle: 'Business Mode UI begins after Phase 2 approval',
    roadmapItems: [
      { phase: 'Phase 1', title: 'PWA shell, manifest, offline fallback & Firebase setup', state: 'done' },
      { phase: 'Phase 2', title: 'Google Sign-In, isolated IndexedDB, safe migration & sync', state: 'done' },
      { phase: 'Phase 3', title: 'Business Mode: transactions, dues, reports & inventory', state: 'next' },
      { phase: 'Phase 4', title: 'Student Mode: 74 lessons, practice & quizzes', state: 'next' },
      { phase: 'Phase 5', title: 'Gemini Assistant (Firebase AI Logic + App Check)', state: 'next' },
    ],
    offlineTitle: 'Offline Fallback Screen',
    offlineSubtitle: 'Automatically shown whenever connectivity drops',
    offlineBody:
      'No internet connection is detected right now. Your cached app shell stays available, and queued changes sync automatically when you reconnect.',
    offlineCachedNote: 'Firebase API and Auth traffic are intentionally excluded from Service Worker caching (NetworkOnly).',
    offlineRetry: 'Check connection again',
    offlineConnectedBanner: 'You are currently online. Previewing the offline fallback screen.',
    offlineDemoHint: 'Go offline and reload to verify automatic fallback behavior.',
    setupTitle: 'Configuration & Safety Status',
    setupSubtitle: 'Android project and Firestore security rules remain untouched',
    setupFirebaseTitle: 'Firebase & Named Firestore',
    setupProjectLabel: 'Project ID',
    setupDatabaseLabel: 'Firestore Database ID',
    setupNamedDbOk: 'Targets the existing named database',
    setupNamedDbWarn: 'Warning: avoid using the (default) database',
    setupEnvConfigured: 'Web SDK env variables configured',
    setupEnvIncomplete: 'Web SDK env variables incomplete (see .env.local)',
    setupMissingLabel: 'Missing variables',
    setupNoWritesNote: 'Every sync payload passes strict safe-integer and firestore.rules checks.',
    setupAndroidSafeNote: 'The native Android project and Firestore security rules remain untouched.',
    setupLanguageLabel: 'Display language',
    setupManualStepsTitle: 'Manual Setup Checklist',
    setupManualSteps: [
      'Register a dedicated Web App (</>) inside Firebase Console.',
      'Copy web/.env.example to web/.env.local and provide apiKey and appId.',
      'Add your HTTPS hosting domain to Firebase Auth Authorized Domains.',
      'Before AI integration, register a Web reCAPTCHA site key in Firebase App Check.',
    ],
    authCardTitle: 'Account & Cloud Sync',
    authGuestMode: 'Guest Mode (device-only)',
    authGuestHint: 'Sign in with Google to safely sync across devices without losing local data.',
    authSignInGoogle: 'Sign in with Google',
    authSignOut: 'Sign out',
    authSyncNow: 'Sync now',
    authSyncing: 'Syncing...',
    authStatusSynced: 'Synced with cloud',
    authStatusOfflinePending: 'Offline — will sync when connected',
    authStatusError: 'Sync error',
    authLastSyncedLabel: 'Last synced',
    authNeverSynced: 'Not synced yet',
    authPendingTombstonesLabel: 'Pending delete tombstones',
    authScopeNotice: 'Syncs the 8 Android business collections (Student progress & AI chat remain device-local for now).',
    authAccountSwitchedNotice: 'Signed into a different Google account. The previous account’s local workspace remains completely isolated.',
    authDismiss: 'Got it',
    authEnvRequiredNotice: 'Add Firebase Web SDK values in web/.env.local to enable Google Sign-In.',
    guestLockBanner: 'Guest data migration is active — guest writes are temporarily locked to prevent data loss.',
    guestLockReviewBtn: 'Review status',
    migTitle: 'Link Guest Data to Google Account',
    migSubtitle: 'Crash-safe, step-by-step migration with zero data loss',
    migWriteLockNotice: 'For safety, guest workspace writes are temporarily locked until migration completes or is cancelled.',
    migGuestCountLabel: 'Records in Guest workspace',
    migStateLabel: 'Current step',
    migMergeButton: 'Merge Safely (Recommended)',
    migResumeButton: 'Resume Migration',
    migKeepSeparateButton: 'Keep Separate & Unlock',
    migDownloadBackupButton: 'Download Backup JSON',
    migConfirmClearButton: 'Confirm: Clear Guest Data',
    migReadyToClearNotice: 'All records passed integrity verification and cloud sync. Guest data is never deleted automatically without your confirmation.',
    migVerifyOk: 'Foreign-key and safe-integer verification passed.',
    migCloseButton: 'Later',
    migStateNames: {
      IDLE: 'Ready',
      BACKUP_CREATED: 'Full backup created',
      COPYING_RECORDS: 'Copying records',
      VERIFYING_INTEGRITY: 'Verifying data integrity',
      AWAITING_CLOUD_SYNC: 'Awaiting cloud sync',
      READY_TO_CLEAR_GUEST: 'Verified & synced — awaiting confirmation',
      COMPLETED: 'Migration completed',
      FAILED_RECOVERABLE: 'Recoverable error — resume available',
    },
    footerNote: 'Hisab Bondhu • Isolated Web PWA (/web)',
  },
};
