import { getAllPhotoKeys, getPhotos } from './db';
import { isValidCategory, isValidCondition } from './helpers';
import { BipCard, ParsedBackup, PhysicalPhotos } from './types';

function* listParts<T>(key: string, items: T[], isLast: boolean): Generator<string> {
  const comma = isLast ? '' : ',';
  if (!items.length) {
    yield `  "${key}": []${comma}\n`;
    return;
  }
  yield `  "${key}": [\n`;
  for (let i = 0; i < items.length; i++) {
    yield `    ${JSON.stringify(items[i], null, 2).replace(/\n/g, '\n    ')}${i < items.length - 1 ? ',\n' : '\n'}`;
  }
  yield `  ]${comma}\n`;
}

export async function buildBackupBlob(catalog: BipCard[], catalogOnly: boolean): Promise<Blob> {
  const list: BipCard[] = catalogOnly
    ? catalog.map((t) => {
        const copy: BipCard = { ...t, tengo: false, numSerie: '', repetidas: 0 };
        delete copy.estado;
        return copy;
      })
    : catalog;

  const chunks: BlobPart[] = ['{\n  "version": 2,\n'];
  if (catalogOnly) chunks.push('  "tipo": "catalogo",\n');
  for (const part of listParts('catalogo', list, false)) chunks.push(part);

  if (catalogOnly) {
    chunks.push('  "fotos": []\n}');
    return new Blob(chunks, { type: 'application/json' });
  }

  const photoIds = await getAllPhotoKeys();
  if (!photoIds.length) {
    chunks.push('  "fotos": []\n}');
    return new Blob(chunks, { type: 'application/json' });
  }

  chunks.push('  "fotos": [\n');
  for (let i = 0; i < photoIds.length; i++) {
    const photo = (await getPhotos(photoIds[i])) || { id: photoIds[i] };
    chunks.push(
      `    ${JSON.stringify(photo, null, 2).replace(/\n/g, '\n    ')}${i < photoIds.length - 1 ? ',\n' : '\n'}`
    );
  }
  chunks.push('  ]\n}');
  return new Blob(chunks, { type: 'application/json' });
}

export function downloadBlob(blob: Blob, filename: string): void {
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  document.body.removeChild(a);
  window.setTimeout(() => URL.revokeObjectURL(url), 60000);
}

export function validateBackup(raw: unknown): ParsedBackup {
  let rawCatalog: unknown[];
  let rawPhotos: unknown[] = [];

  if (Array.isArray(raw)) {
    rawCatalog = raw;
  } else if (raw && typeof raw === 'object' && Array.isArray((raw as { catalogo?: unknown }).catalogo)) {
    const obj = raw as { catalogo: unknown[]; fotos?: unknown[] };
    rawCatalog = obj.catalogo;
    rawPhotos = Array.isArray(obj.fotos) ? obj.fotos : [];
  } else {
    throw new Error('Este archivo no parece un respaldo de Coleccionista bip! (no trae una lista de tarjetas).');
  }

  if (!rawCatalog.length) {
    throw new Error('El respaldo no contiene ninguna tarjeta.');
  }

  const ids = new Set<string>();
  const cleanCatalog: BipCard[] = rawCatalog.map((item, i) => {
    const n = i + 1;
    if (!item || typeof item !== 'object' || Array.isArray(item)) {
      throw new Error(`La tarjeta ${n} del respaldo no es válida.`);
    }
    const r = item as Record<string, unknown>;
    const idOk = (typeof r.id === 'string' && r.id.trim() !== '') || (typeof r.id === 'number' && Number.isFinite(r.id));
    if (!idOk) throw new Error(`La tarjeta ${n} no tiene identificador.`);
    const id = String(r.id).trim();
    if (ids.has(id)) throw new Error(`El archivo tiene tarjetas repetidas (tarjeta ${n}).`);
    ids.add(id);

    if (typeof r.titulo !== 'string' || !r.titulo.trim()) {
      throw new Error(`La tarjeta ${n} no tiene nombre.`);
    }
    if (r.imgBase64 != null && typeof r.imgBase64 !== 'string') {
      throw new Error(`La imagen de la tarjeta ${n} no es válida.`);
    }

    const nro =
      typeof r.nroOrden === 'number' && Number.isInteger(r.nroOrden) && r.nroOrden >= 1
        ? r.nroOrden
        : undefined;

    return {
      id,
      titulo: r.titulo.trim(),
      fecha: typeof r.fecha === 'string' ? r.fecha : '',
      nroOrden: nro,
      tipo: isValidCategory(r.tipo) ? r.tipo : 'Marca',
      descripcion: typeof r.descripcion === 'string' ? r.descripcion : '',
      franjaTexto: typeof r.franjaTexto === 'string' ? r.franjaTexto : '',
      franjaColor: typeof r.franjaColor === 'string' ? r.franjaColor : '',
      noComercializada: Boolean(r.noComercializada),
      retirada: Boolean(r.retirada),
      tengo: Boolean(r.tengo),
      numSerie: typeof r.numSerie === 'string' ? r.numSerie : '',
      estado: isValidCondition(r.estado) ? r.estado : undefined,
      repetidas: typeof r.repetidas === 'number' && r.repetidas > 0 ? Math.floor(r.repetidas) : 0,
      imgBase64: typeof r.imgBase64 === 'string' ? r.imgBase64 : null,
    };
  });

  const seenPhotos = new Set<string>();
  const cleanPhotos: PhysicalPhotos[] = [];
  for (const ft of rawPhotos) {
    if (!ft || typeof ft !== 'object') continue;
    const f = ft as Record<string, unknown>;
    const fid = f.id != null ? String(f.id).trim() : '';
    if (!fid || !ids.has(fid) || seenPhotos.has(fid)) continue;
    if ((f.front != null && typeof f.front !== 'string') || (f.back != null && typeof f.back !== 'string')) {
      continue;
    }
    seenPhotos.add(fid);
    cleanPhotos.push({
      id: fid,
      front: typeof f.front === 'string' ? f.front : null,
      back: typeof f.back === 'string' ? f.back : null,
    });
  }

  return {
    datosCatalogo: cleanCatalog,
    datosFotos: cleanPhotos,
    fotosDescartadas: rawPhotos.length - cleanPhotos.length,
  };
}
