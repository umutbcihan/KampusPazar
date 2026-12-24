import { initializeApp } from 'firebase/app';
import { connectAuthEmulator, getAuth } from 'firebase/auth';
import { connectFirestoreEmulator, getFirestore } from 'firebase/firestore';
import { AppConfig } from './config';

/**
 * .env.local içinde gerçek proje ayarları yoksa site, bilgisayarda çalışan Firebase Emulator
 * Suite'e bağlanır (Android uygulamasındaki google-services.json kuralıyla aynı mantık).
 */
const env = import.meta.env;
export const USE_EMULATOR = !env.VITE_FIREBASE_API_KEY;

const app = initializeApp(
  USE_EMULATOR
    ? {
        projectId: AppConfig.EMULATOR_PROJECT_ID,
        apiKey: 'demo-key-for-local-emulator-only',
        appId: '1:000000000000:web:0000000000000000',
        storageBucket: `${AppConfig.EMULATOR_PROJECT_ID}.appspot.com`,
      }
    : {
        apiKey: env.VITE_FIREBASE_API_KEY,
        authDomain: env.VITE_FIREBASE_AUTH_DOMAIN,
        projectId: env.VITE_FIREBASE_PROJECT_ID,
        storageBucket: env.VITE_FIREBASE_STORAGE_BUCKET,
        appId: env.VITE_FIREBASE_APP_ID,
      },
);

export const firebaseApp = app;
export const auth = getAuth(app);
export const db = getFirestore(app);

if (USE_EMULATOR) {
  connectAuthEmulator(auth, `http://${AppConfig.EMULATOR_HOST}:${AppConfig.EMULATOR_AUTH_PORT}`, {
    disableWarnings: true,
  });
  connectFirestoreEmulator(db, AppConfig.EMULATOR_HOST, AppConfig.EMULATOR_FIRESTORE_PORT);
}
