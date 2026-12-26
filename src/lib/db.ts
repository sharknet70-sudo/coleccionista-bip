import { BipCard, PhysicalPhotos } from './types';

const DB_NAME = 'BipAlbum';
const DB_VERSION = 2;

let dbPromise: Promise<IDBDatabase> | null = null;

function openDB(): Promise<IDBDatabase> {
  if (dbPromise) return dbPromise;
  dbPromise = new Promise((resolve, reject) => {
    if (typeof window === 'undefined' || !window.indexedDB) {
      reject(new Error('IndexedDB no disponible'));
      return;
    }
    let req: IDBOpenDBRequest;
    try {
      req = window.indexedDB.open(DB_NAME, DB_VERSION);
    } catch (err) {
      reject(err);
      return;
    }
    req.onupgradeneeded = (e) => {
      const db = (e.target as IDBOpenDBRequest).result;
      if (!db.objectStoreNames.contains('tarjetas')) {
        db.createObjectStore('tarjetas', { keyPath: 'id' });
      }
      if (!db.objectStoreNames.contains('fotos')) {
        db.createObjectStore('fotos', { keyPath: 'id' });
      }
    };
    req.onsuccess = () => resolve(req.result);
    req.onerror = () => reject(req.error || new Error('No se pudo abrir la base de datos'));
  });
  return dbPromise;
}

async function runTx<T>(
  stores: string | string[],
  mode: IDBTransactionMode,
  work: (tx: IDBTransaction) => IDBRequest<T> | void
): Promise<T | undefined> {
  const db = await openDB();
  return new Promise((resolve, reject) => {
    let req: IDBRequest<T> | void;
    const tx = db.transaction(stores, mode);
    tx.oncomplete = () => resolve(req ? req.result : undefined);
    tx.onerror = () => reject(tx.error || new Error('Error en la base de datos'));
    tx.onabort = () => reject(tx.error || new Error('Transacción cancelada'));
    try {
      req = work(tx);
    } catch (err) {
      try {
        tx.abort();
      } catch {
        // ignore abort failure
      }
      reject(err);
    }
  });
}

export async function getAllCards(): Promise<BipCard[]> {
  const res = await runTx<BipCard[]>('tarjetas', 'readonly', (tx) =>
    tx.objectStore('tarjetas').getAll()
  );
  return res || [];
}

export async function putCard(card: BipCard): Promise<void> {
  await runTx('tarjetas', 'readwrite', (tx) => {
    tx.objectStore('tarjetas').put(card);
  });
}

export async function putCards(cards: BipCard[]): Promise<void> {
  if (!cards.length) return;
  await runTx('tarjetas', 'readwrite', (tx) => {
    const store = tx.objectStore('tarjetas');
    for (const c of cards) store.put(c);
  });
}

export async function deleteCardAndPhotos(id: string): Promise<void> {
  await runTx(['tarjetas', 'fotos'], 'readwrite', (tx) => {
    tx.objectStore('tarjetas').delete(id);
    tx.objectStore('fotos').delete(id);
  });
}

export async function getPhotos(id: string): Promise<PhysicalPhotos | null> {
  const res = await runTx<PhysicalPhotos | undefined>('fotos', 'readonly', (tx) =>
    tx.objectStore('fotos').get(id)
  );
  return res || null;
}

export async function getAllPhotoKeys(): Promise<string[]> {
  const res = await runTx<IDBValidKey[]>('fotos', 'readonly', (tx) =>
    tx.objectStore('fotos').getAllKeys()
  );
  return (res || []).map(String);
}

export async function putCardAndPhotos(card: BipCard, photos: PhysicalPhotos): Promise<void> {
  await runTx(['tarjetas', 'fotos'], 'readwrite', (tx) => {
    tx.objectStore('tarjetas').put(card);
    tx.objectStore('fotos').put(photos);
  });
}

export async function replaceAllData(cards: BipCard[], photos: PhysicalPhotos[]): Promise<void> {
  await runTx(['tarjetas', 'fotos'], 'readwrite', (tx) => {
    const st = tx.objectStore('tarjetas');
    const sf = tx.objectStore('fotos');
    st.clear();
    sf.clear();
    for (const c of cards) st.put(c);
    for (const f of photos) sf.put(f);
  });
}

export async function mergeData(cards: BipCard[], photos: PhysicalPhotos[]): Promise<void> {
  await runTx(['tarjetas', 'fotos'], 'readwrite', (tx) => {
    const st = tx.objectStore('tarjetas');
    const sf = tx.objectStore('fotos');
    for (const c of cards) st.put(c);
    for (const f of photos) sf.put(f);
  });
}

export async function countPhotos(): Promise<number> {
  const res = await runTx<number>('fotos', 'readonly', (tx) =>
    tx.objectStore('fotos').count()
  );
  return res || 0;
}

export function lsGet(key: string): string | null {
  try {
    return window.localStorage.getItem(key);
  } catch {
    return null;
  }
}

export function lsSet(key: string, value: string): void {
  try {
    window.localStorage.setItem(key, value);
  } catch {
    // ignore storage errors
  }
}
