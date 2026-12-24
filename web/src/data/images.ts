import { AppConfig } from '../config';
import { firebaseApp, USE_EMULATOR } from '../firebase';

/**
 * İlan fotoğraflarını küçültüp sıkıştırır ve saklar (Android'deki ImageRepository ile aynı).
 * Dönen değerler her iki saklama biçiminde de ilanın imageUrls listesine yazılacak metinlerdir.
 */
export async function uploadAll(files: File[], uid: string): Promise<string[]> {
  const list = files.slice(0, AppConfig.MAX_PHOTOS);
  const out: string[] = [];
  for (const f of list) out.push(await upload(f, uid, list.length));
  return out;
}

async function upload(file: File, uid: string, count: number): Promise<string> {
  if (AppConfig.USE_FIREBASE_STORAGE) {
    const blob = await compress(file, 1280, 900_000);
    const { getStorage, connectStorageEmulator, ref, uploadBytes, getDownloadURL } = await import('firebase/storage');
    const storage = getStorage(firebaseApp);
    if (USE_EMULATOR) connectStorageEmulator(storage, AppConfig.EMULATOR_HOST, AppConfig.EMULATOR_STORAGE_PORT);
    const r = ref(storage, `listing_images/${uid}/${crypto.randomUUID()}.jpg`);
    await uploadBytes(r, blob, { contentType: 'image/jpeg' });
    return getDownloadURL(r);
  }
  // Firestore belgesi en fazla 1 MiB olabilir; Base64 ~%33 büyüttüğü için tüm fotoğraflara
  // toplam ~600 KB ayrılır ve fotoğraf sayısına bölünür (4 fotoğrafta her biri 150 KB).
  const blob = await compress(file, 720, Math.floor(600_000 / Math.max(1, count)));
  return blobToDataUrl(blob);
}

/** İlan silinirken Storage'daki fotoğrafı da siler (gömülü fotoğraflar için gerek yok). */
export async function deleteIfStored(url: string) {
  if (!url.startsWith('http') || !AppConfig.USE_FIREBASE_STORAGE) return;
  try {
    const { getStorage, ref, deleteObject } = await import('firebase/storage');
    await deleteObject(ref(getStorage(firebaseApp), url));
  } catch {
    /* fotoğraf zaten yoksa sorun değil */
  }
}

/** EXIF yönünü uygulayarak küçültür; boyut sınırına inene kadar JPEG kalitesini düşürür. */
async function compress(file: File, maxDim: number, maxBytes: number): Promise<Blob> {
  const bitmap = await createImageBitmap(file, { imageOrientation: 'from-image' }).catch(() => {
    throw new Error('Fotoğraf okunamadı.');
  });
  const scale = Math.min(1, maxDim / Math.max(bitmap.width, bitmap.height));
  const canvas = document.createElement('canvas');
  canvas.width = Math.max(1, Math.round(bitmap.width * scale));
  canvas.height = Math.max(1, Math.round(bitmap.height * scale));
  const ctx = canvas.getContext('2d')!;
  ctx.fillStyle = '#fff'; // şeffaf PNG'ler JPEG'de siyah görünmesin
  ctx.fillRect(0, 0, canvas.width, canvas.height);
  ctx.drawImage(bitmap, 0, 0, canvas.width, canvas.height);
  bitmap.close();
  for (let quality = 0.85; ; quality -= 0.1) {
    const blob = await new Promise<Blob>((res, rej) =>
      canvas.toBlob((b) => (b ? res(b) : rej(new Error('Fotoğraf sıkıştırılamadı.'))), 'image/jpeg', quality),
    );
    if (blob.size <= maxBytes || quality <= 0.3) return blob;
  }
}

const blobToDataUrl = (blob: Blob) =>
  new Promise<string>((res, rej) => {
    const r = new FileReader();
    r.onload = () => res(r.result as string);
    r.onerror = () => rej(r.error);
    r.readAsDataURL(blob);
  });
