import {
  BipCard,
  CardCategory,
  CardCondition,
  CATEGORIES,
  CONDITIONS,
  MONTH_NAMES,
} from './types';

export function categoryMeta(tipo: string) {
  return CATEGORIES.find((c) => c.key === tipo) || CATEGORIES[0];
}

export function isValidCondition(v: unknown): v is CardCondition {
  return typeof v === 'string' && Object.prototype.hasOwnProperty.call(CONDITIONS, v);
}

export function isValidCategory(v: unknown): v is CardCategory {
  return typeof v === 'string' && CATEGORIES.some((c) => c.key === v);
}

export function franjaDe(t: BipCard): { texto: string; color: string } | null {
  const texto = (t.franjaTexto || '').trim();
  if (texto) return { texto, color: t.franjaColor || '#b8860b' };
  if (t.noComercializada) return { texto: 'SIN VENTA PÚBLICA', color: '#b8860b' };
  if (t.retirada) return { texto: 'RETIRADA', color: '#dc2626' };
  return null;
}

export function hasOrderNumber(t: BipCard): t is BipCard & { nroOrden: number } {
  return typeof t.nroOrden === 'number' && Number.isFinite(t.nroOrden);
}

export function compareByOrderNumber(a: BipCard, b: BipCard): number {
  const ta = hasOrderNumber(a);
  const tb = hasOrderNumber(b);
  if (ta && tb) return a.nroOrden - b.nroOrden;
  if (ta) return -1;
  if (tb) return 1;
  return 0;
}

export function parseDateParts(f?: string): { y: number; m: number | null; d: number | null } | null {
  if (!f) return null;
  const p = String(f).split('-');
  const y = parseInt(p[0], 10);
  if (!Number.isFinite(y)) return null;
  const m = p[1] ? parseInt(p[1], 10) : null;
  const d = p[2] ? parseInt(p[2], 10) : null;
  return {
    y,
    m: m && m >= 1 && m <= 12 ? m : null,
    d: d && d >= 1 && d <= 31 ? d : null,
  };
}

export function dateSortTuple(f?: string): [number, number, number] {
  const p = parseDateParts(f);
  if (!p) return [9999, 13, 99];
  return [p.y, p.m || 13, p.d || 99];
}

export function compareDateTuples(a: [number, number, number], b: [number, number, number]): number {
  if (a[0] !== b[0]) return a[0] - b[0];
  if (a[1] !== b[1]) return a[1] - b[1];
  return a[2] - b[2];
}

export function formatDate(f?: string): string {
  const p = parseDateParts(f);
  if (!p) return 'Sin fecha';
  if (p.m && p.d) {
    return `${String(p.d).padStart(2, '0')}/${String(p.m).padStart(2, '0')}/${p.y}`;
  }
  if (p.m) return `${MONTH_NAMES[p.m]} ${p.y}`;
  return String(p.y);
}

export function buildDate(anio: string, mes: string, dia: string): string {
  const a = anio.trim();
  if (!a) return '';
  let f = a;
  if (mes) {
    f += `-${mes}`;
    if (dia) f += `-${dia}`;
  }
  return f;
}

export function yearOfDate(f?: string): string {
  const p = parseDateParts(f);
  return p ? String(p.y) : 'Sin fecha';
}

const KNOWN_TYPOS: Record<string, string> = {
  dia: 'día',
  dias: 'días',
  mas: 'más',
  linea: 'línea',
  simultanea: 'simultánea',
  especifico: 'específico',
  orígen: 'origen',
  psicodelico: 'psicodélico',
  aplicandose: 'aplicándose',
  pudu: 'pudú',
  bibliografíca: 'biográfica o bibliográfica',
};

export function checkDescription(text: string, currentId: string | null, catalog: BipCard[]): string[] {
  const t = text || '';
  const warnings: string[] = [];

  for (const m of t.matchAll(/(\S+)( {2,})(\S+)/g)) {
    warnings.push(`Hay ${m[2].length} espacios seguidos entre «${m[1]}» y «${m[3]}».`);
  }

  for (const m of t.matchAll(/(?<![\p{L}\p{N}])([\p{L}\p{N}]+)[ \t]+\1(?![\p{L}\p{N}])/giu)) {
    if (/^\d+$/.test(m[1])) continue;
    warnings.push(`La palabra «${m[1]}» está repetida seguida.`);
  }

  const seen = new Set<string>();
  for (const m of t.matchAll(/(?<![\p{L}\p{N}])[\p{L}\p{N}]+(?![\p{L}\p{N}])/gu)) {
    const w = m[0];
    const key = w.toLowerCase();
    if (seen.has(key) || !Object.prototype.hasOwnProperty.call(KNOWN_TYPOS, key)) continue;
    seen.add(key);
    let sug = KNOWN_TYPOS[key];
    if (w[0] !== w[0].toLowerCase()) sug = sug[0].toUpperCase() + sug.slice(1);
    warnings.push(`«${w}» parece mal escrita; ¿quisiste decir «${sug}»?`);
  }

  const tt = t.trim();
  if (tt) {
    if (!/^Tarjeta\b/i.test(tt)) {
      warnings.push('No empieza con «Tarjeta» (regla 1 de la guía).');
    }
    if (tt.length > 450) {
      warnings.push(`Tiene ${tt.length} caracteres; el máximo sugerido es unos 450.`);
    }
    const rel = new Set<string>();
    for (const m of tt.matchAll(/\beste año\b|\bpróxim[oa]s?\b|\besperad[oa]s?\b/gi)) {
      const k = m[0].toLowerCase();
      if (rel.has(k)) continue;
      rel.add(k);
      warnings.push(`«${m[0]}» depende de cuándo se lea; mejor indicar el año o quitarla.`);
    }
    if (/\bBip!/.test(tt) || /\bbip\b(?!!)/i.test(tt)) {
      warnings.push('Escribe «bip!» siempre en minúscula y con signo de exclamación.');
    }
    if (/\bComic Con\b/i.test(tt)) {
      warnings.push('Escribe «Comic-Con» con guion.');
    }
    const norm = (x: string) => x.trim().replace(/\s+/g, ' ').toLowerCase();
    const equal = catalog.filter((o) => o.id !== currentId && norm(o.descripcion || '') === norm(tt));
    if (equal.length) {
      const more = equal.length > 1 ? ` (y ${equal.length - 1} más)` : '';
      warnings.push(`Es igual a la descripción de «${equal[0].titulo}»${more}.`);
    }
  }

  return warnings.length > 6 ? [...warnings.slice(0, 6), `…y ${warnings.length - 6} más.`] : warnings;
}

export interface ShiftPlan {
  occupant: BipCard;
  direction: 'adelante' | 'atras';
  from: number;
  to: number;
  movements: { card: BipCard; delta: number }[];
}

export function calculateShift(newNumber: number, editId: string | null, catalog: BipCard[]): ShiftPlan | null {
  const others = catalog.filter((t) => t.id !== editId && hasOrderNumber(t));
  const occupant = others.filter((t) => t.nroOrden === newNumber).sort(compareByOrderNumber)[0];
  if (!occupant) return null;

  const own = editId ? catalog.find((t) => t.id === editId) : null;
  const before = own && hasOrderNumber(own) ? own.nroOrden : null;
  const used = new Set(others.map((t) => t.nroOrden as number));

  if (before !== null && newNumber > before) {
    let hole = before;
    while (hole < newNumber && used.has(hole)) hole++;
    if (hole < newNumber) {
      const movements = others
        .filter((t) => (t.nroOrden as number) > hole && (t.nroOrden as number) <= newNumber)
        .map((card) => ({ card, delta: -1 }));
      return { occupant, direction: 'atras', from: hole + 1, to: newNumber, movements };
    }
  }

  let gap = newNumber;
  while (used.has(gap)) gap++;
  const movements = others
    .filter((t) => (t.nroOrden as number) >= newNumber && (t.nroOrden as number) < gap)
    .map((card) => ({ card, delta: 1 }));
  return { occupant, direction: 'adelante', from: newNumber, to: gap - 1, movements };
}

export function autoNumberAllByDate(catalog: BipCard[]): BipCard[] {
  const sorted = [...catalog].sort((a, b) => {
    const cmp = compareDateTuples(dateSortTuple(a.fecha), dateSortTuple(b.fecha));
    if (cmp !== 0) return cmp;
    const nro = compareByOrderNumber(a, b);
    if (nro !== 0) return nro;
    return a.titulo.localeCompare(b.titulo);
  });
  return sorted.map((c, idx) => ({ ...c, nroOrden: idx + 1 }));
}

export function autoNumberMissingByDate(catalog: BipCard[]): BipCard[] {
  const existing = catalog.filter(hasOrderNumber).sort(compareByOrderNumber);
  const missing = catalog
    .filter((t) => !hasOrderNumber(t))
    .sort((a, b) => {
      const cmp = compareDateTuples(dateSortTuple(a.fecha), dateSortTuple(b.fecha));
      return cmp !== 0 ? cmp : a.titulo.localeCompare(b.titulo);
    });
  if (!missing.length) return catalog;
  if (!existing.length) return autoNumberAllByDate(catalog);

  const combined: BipCard[] = [...existing];
  for (const card of missing) {
    const key = dateSortTuple(card.fecha);
    const idx = combined.findIndex((e) => compareDateTuples(dateSortTuple(e.fecha), key) > 0);
    if (idx === -1) combined.push(card);
    else combined.splice(idx, 0, card);
  }
  return combined.map((c, idx) => ({ ...c, nroOrden: idx + 1 }));
}
