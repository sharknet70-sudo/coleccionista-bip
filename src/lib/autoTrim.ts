export type TrimBgPreset = 'white' | 'yellow' | 'celeste' | 'red' | 'green' | 'black';

export interface SampledRgb {
  r: number;
  g: number;
  b: number;
}

export interface TrimPresetMeta {
  key: TrimBgPreset;
  label: string;
  swatch: string;
}

export const TRIM_PRESETS: TrimPresetMeta[] = [
  { key: 'white', label: 'Blanco', swatch: '#ffffff' },
  { key: 'yellow', label: 'Amarillo', swatch: '#facc15' },
  { key: 'celeste', label: 'Celeste', swatch: '#38bdf8' },
  { key: 'red', label: 'Rojo', swatch: '#ef4444' },
  { key: 'green', label: 'Verde', swatch: '#22c55e' },
  { key: 'black', label: 'Negro', swatch: '#171717' },
];

export interface TrimOptions {
  preset?: TrimBgPreset | null;
  customRgb?: SampledRgb | null;
  /** Euclidean RGB tolerance for sampled color (default 65, typical range 20..120). */
  tolerance?: number;
}

export interface TrimResult {
  trimmedDataUrl: string;
  colorLabel: string;
  top: number;
  bottom: number;
  left: number;
  right: number;
  cropWidth: number;
  cropHeight: number;
}

function rgbToHsl(r: number, g: number, b: number): [number, number, number] {
  const rf = r / 255;
  const gf = g / 255;
  const bf = b / 255;
  const max = Math.max(rf, gf, bf);
  const min = Math.min(rf, gf, bf);
  const l = (max + min) / 2;

  if (max === min) return [0, 0, l];
  const d = max - min;
  const s = l > 0.5 ? d / (2 - max - min) : d / (max + min);

  let h = 0;
  if (max === rf) h = (gf - bf) / d + (gf < bf ? 6 : 0);
  else if (max === gf) h = (bf - rf) / d + 2;
  else h = (rf - gf) / d + 4;

  return [h * 60, s, l];
}

function colorDist(r1: number, g1: number, b1: number, r2: number, g2: number, b2: number): number {
  const dr = r1 - r2;
  const dg = g1 - g2;
  const db = b1 - b2;
  return Math.sqrt(dr * dr + dg * dg + db * db);
}

function matchesPreset(
  r: number,
  g: number,
  b: number,
  a: number,
  preset: TrimBgPreset,
  tolerance: number
): boolean {
  if (a < 10) return true;
  const [h, s, l] = rgbToHsl(r, g, b);
  // Extra flexibility scaled by slider (-0.08..+0.08 around default tolerance=65)
  const flex = (tolerance - 65) / 550;

  switch (preset) {
    case 'white': {
      const rgbMin = Math.round(Math.max(175, Math.min(245, 220 - (tolerance - 65) * 0.45)));
      return (r >= rgbMin && g >= rgbMin && b >= rgbMin) || (l >= 0.9 - flex && s <= 0.16 + Math.max(0, flex));
    }
    case 'black': {
      const rgbMax = Math.round(Math.max(18, Math.min(95, 48 + (tolerance - 65) * 0.45)));
      return (r <= rgbMax && g <= rgbMax && b <= rgbMax) || l <= 0.15 + flex;
    }
    case 'yellow':
      return (
        h >= 36 - flex * 25 &&
        h <= 70 + flex * 25 &&
        s >= Math.max(0.2, 0.36 - flex) &&
        l >= Math.max(0.22, 0.34 - flex) &&
        l <= Math.min(0.95, 0.89 + flex)
      );
    case 'celeste':
      return (
        s >= Math.max(0.14, 0.22 - flex) &&
        ((h >= 170 - flex * 20 && h <= 212 + flex * 20 && l >= Math.max(0.26, 0.36 - flex) && l <= Math.min(0.95, 0.92 + flex)) ||
          (h > 212 && h <= 224 + flex * 20 && l >= Math.max(0.48, 0.62 - flex) && l <= Math.min(0.96, 0.92 + flex)))
      );
    case 'red':
      return (
        (h >= 338 - flex * 20 || h <= 20 + flex * 20) &&
        s >= Math.max(0.2, 0.36 - flex) &&
        l >= Math.max(0.14, 0.22 - flex) &&
        l <= Math.min(0.84, 0.72 + flex)
      );
    case 'green':
      return (
        h >= 75 - flex * 25 &&
        h <= 165 + flex * 25 &&
        s >= Math.max(0.16, 0.26 - flex) &&
        l >= Math.max(0.14, 0.2 - flex) &&
        l <= Math.min(0.88, 0.8 + flex)
      );
  }
}

export function loadImageElement(src: string): Promise<HTMLImageElement | null> {
  return new Promise((resolve) => {
    const img = new Image();
    img.onload = () => resolve(img);
    img.onerror = () => resolve(null);
    img.src = src;
  });
}

export function rgbToHex(rgb: SampledRgb): string {
  const toHex = (v: number) => Math.max(0, Math.min(255, Math.round(v))).toString(16).padStart(2, '0');
  return `#${toHex(rgb.r)}${toHex(rgb.g)}${toHex(rgb.b)}`;
}

/**
 * Samples a 3x3 average RGB color at normalized coordinates (0..1, 0..1).
 */
export function sampleImageRgbFromCanvas(
  canvas: HTMLCanvasElement,
  normX: number,
  normY: number
): SampledRgb | null {
  const ctx = canvas.getContext('2d');
  if (!ctx) return null;
  const w = canvas.width;
  const h = canvas.height;
  if (!w || !h) return null;

  const cx = Math.max(0, Math.min(w - 1, Math.round(normX * (w - 1))));
  const cy = Math.max(0, Math.min(h - 1, Math.round(normY * (h - 1))));

  let sr = 0;
  let sg = 0;
  let sb = 0;
  let count = 0;
  for (let dy = -1; dy <= 1; dy++) {
    for (let dx = -1; dx <= 1; dx++) {
      const x = Math.max(0, Math.min(w - 1, cx + dx));
      const y = Math.max(0, Math.min(h - 1, cy + dy));
      const d = ctx.getImageData(x, y, 1, 1).data;
      if (d[3] >= 10) {
        sr += d[0];
        sg += d[1];
        sb += d[2];
        count++;
      }
    }
  }
  if (count === 0) return { r: 255, g: 255, b: 255 };
  return {
    r: Math.round(sr / count),
    g: Math.round(sg / count),
    b: Math.round(sb / count),
  };
}

/**
 * Trims surrounding borders matching either a chosen preset family or an exact sampled RGB color.
 * Returns null if no meaningful margin matching that color is found on the edges.
 */
export function trimCanvasByColor(
  sourceCanvas: HTMLCanvasElement,
  options: TrimOptions
): TrimResult | null {
  const { preset, customRgb } = options;
  const tolerance = options.tolerance ?? 65;
  if (!preset && !customRgb) return null;

  const w = sourceCanvas.width;
  const h = sourceCanvas.height;
  if (!w || !h || w < 30 || h < 30) return null;

  const ctx = sourceCanvas.getContext('2d');
  if (!ctx) return null;
  const data = ctx.getImageData(0, 0, w, h).data;

  const stepX = Math.max(1, Math.floor(w / 300));
  const stepY = Math.max(1, Math.floor(h / 300));

  const isBg = (x: number, y: number): boolean => {
    const i = (y * w + x) * 4;
    const r = data[i];
    const g = data[i + 1];
    const b = data[i + 2];
    const a = data[i + 3];
    if (a < 10) return true;
    if (customRgb) {
      return colorDist(r, g, b, customRgb.r, customRgb.g, customRgb.b) <= tolerance;
    }
    if (preset) {
      return matchesPreset(r, g, b, a, preset, tolerance);
    }
    return false;
  };

  const rowThreshold = customRgb ? 0.62 : 0.65;
  const colThreshold = customRgb ? 0.62 : 0.65;

  const rowIsBg = (y: number): boolean => {
    let bg = 0;
    let n = 0;
    for (let x = 0; x < w; x += stepX) {
      n++;
      if (isBg(x, y)) bg++;
    }
    return n > 0 && bg / n > rowThreshold;
  };

  const colIsBg = (x: number): boolean => {
    let bg = 0;
    let n = 0;
    for (let y = 0; y < h; y += stepY) {
      n++;
      if (isBg(x, y)) bg++;
    }
    return n > 0 && bg / n > colThreshold;
  };

  let top = 0;
  let bottom = h - 1;
  let left = 0;
  let right = w - 1;

  const maxY = Math.floor(h * 0.38);
  const maxX = Math.floor(w * 0.38);

  while (top < maxY && rowIsBg(top)) top++;
  while (bottom > h - 1 - maxY && rowIsBg(bottom)) bottom--;
  while (left < maxX && colIsBg(left)) left++;
  while (right > w - 1 - maxX && colIsBg(right)) right--;

  const trimTop = top;
  const trimBottom = h - 1 - bottom;
  const trimLeft = left;
  const trimRight = w - 1 - right;
  const cropW = right - left + 1;
  const cropH = bottom - top + 1;
  const maxTrim = Math.max(trimTop, trimBottom, trimLeft, trimRight);

  if (maxTrim < 2 || cropW <= 20 || cropH <= 20) return null;

  const out = document.createElement('canvas');
  out.width = cropW;
  out.height = cropH;
  const outCtx = out.getContext('2d');
  if (!outCtx) return null;
  outCtx.drawImage(sourceCanvas, left, top, cropW, cropH, 0, 0, cropW, cropH);

  const label = customRgb
    ? rgbToHex(customRgb).toUpperCase()
    : TRIM_PRESETS.find((p) => p.key === preset)?.label.toLowerCase() || 'elegido';

  return {
    trimmedDataUrl: out.toDataURL('image/jpeg', 0.95),
    colorLabel: label,
    top: trimTop,
    bottom: trimBottom,
    left: trimLeft,
    right: trimRight,
    cropWidth: cropW,
    cropHeight: cropH,
  };
}
