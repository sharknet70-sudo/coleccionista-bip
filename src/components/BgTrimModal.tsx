import { useEffect, useMemo, useRef, useState } from 'react';
import { ArrowLeft, Pipette, RotateCcw } from 'lucide-react';
import {
  loadImageElement,
  rgbToHex,
  sampleImageRgbFromCanvas,
  SampledRgb,
  TRIM_PRESETS,
  trimCanvasByColor,
  TrimBgPreset,
  TrimResult,
} from '../lib/autoTrim';

interface BgTrimModalProps {
  src: string;
  onCancel: () => void;
  onUseOriginal: () => void;
  onUseTrimmed: (trimmedDataUrl: string) => void;
}

export function BgTrimModal({
  src,
  onCancel,
  onUseOriginal,
  onUseTrimmed,
}: BgTrimModalProps) {
  const sourceCanvasRef = useRef<HTMLCanvasElement | null>(null);
  const imgRef = useRef<HTMLImageElement | null>(null);

  const [ready, setReady] = useState(false);
  const [selectedPreset, setSelectedPreset] = useState<TrimBgPreset | null>(null);
  const [sampledRgb, setSampledRgb] = useState<SampledRgb | null>(null);
  const [tolerance, setTolerance] = useState(65);
  const [showOriginalPreview, setShowOriginalPreview] = useState(true);

  useEffect(() => {
    let cancelled = false;
    setReady(false);
    loadImageElement(src).then((img) => {
      if (cancelled || !img) return;
      const canvas = document.createElement('canvas');
      canvas.width = img.naturalWidth;
      canvas.height = img.naturalHeight;
      const ctx = canvas.getContext('2d');
      if (!ctx) return;
      ctx.drawImage(img, 0, 0);
      sourceCanvasRef.current = canvas;
      setReady(true);
    });
    return () => {
      cancelled = true;
    };
  }, [src]);

  const trimResult: TrimResult | null = useMemo(() => {
    if (!ready || !sourceCanvasRef.current) return null;
    if (!selectedPreset && !sampledRgb) return null;
    return trimCanvasByColor(sourceCanvasRef.current, {
      preset: selectedPreset,
      customRgb: sampledRgb,
      tolerance,
    });
  }, [ready, selectedPreset, sampledRgb, tolerance]);

  const hasColorSelection = Boolean(selectedPreset || sampledRgb);
  const showingTrimmed = Boolean(trimResult && !showOriginalPreview);

  const handleImageClick = (e: React.MouseEvent<HTMLImageElement>) => {
    const canvas = sourceCanvasRef.current;
    const imgEl = imgRef.current;
    if (!canvas || !imgEl) return;

    const rect = imgEl.getBoundingClientRect();
    if (!rect.width || !rect.height) return;

    // Account for object-contain letterboxing inside <img> element bounds
    const imgAspect = canvas.width / canvas.height;
    const boxAspect = rect.width / rect.height;
    let drawW = rect.width;
    let drawH = rect.height;
    let offsetX = 0;
    let offsetY = 0;

    if (imgAspect > boxAspect) {
      drawH = rect.width / imgAspect;
      offsetY = (rect.height - drawH) / 2;
    } else {
      drawW = rect.height * imgAspect;
      offsetX = (rect.width - drawW) / 2;
    }

    const localX = e.clientX - rect.left - offsetX;
    const localY = e.clientY - rect.top - offsetY;
    if (localX < 0 || localX > drawW || localY < 0 || localY > drawH) return;

    const rgb = sampleImageRgbFromCanvas(canvas, localX / drawW, localY / drawH);
    if (!rgb) return;
    setSelectedPreset(null);
    setSampledRgb(rgb);
    setShowOriginalPreview(false);
  };

  const handleSelectPreset = (preset: TrimBgPreset) => {
    setSampledRgb(null);
    setSelectedPreset(preset);
    setShowOriginalPreview(false);
  };

  const handleResetOriginal = () => {
    setSelectedPreset(null);
    setSampledRgb(null);
    setShowOriginalPreview(true);
  };

  return (
    <div className="fixed inset-0 z-50 flex flex-col bg-[#f8fafc] dark:bg-[#0a0a0a] text-[#1e293b] dark:text-[#f0f0f0]">
      <header className="flex h-[52px] shrink-0 items-center gap-2 bg-[#0052cc] dark:bg-[#0a1628] px-2 text-white pt-safe">
        <button
          type="button"
          onClick={onCancel}
          aria-label="Cancelar"
          className="flex h-10 w-10 items-center justify-center rounded-lg hover:bg-white/15"
        >
          <ArrowLeft className="h-5 w-5" />
        </button>
        <h2 className="truncate text-base font-bold">Recortar fondo</h2>
      </header>

      <div className="flex-1 overflow-y-auto px-4 py-4">
        <div className="mx-auto flex max-w-md flex-col gap-4">
          {/* Interactive preview area */}
          <div className="relative overflow-hidden rounded-xl border border-[#e2e8f0] dark:border-[#2a2a2a] bg-[#0f172a] p-2">
            {showingTrimmed && trimResult ? (
              <div className="mx-auto w-full max-w-[360px] aspect-[1.586/1] overflow-hidden rounded-lg border border-white/25 bg-black">
                <img
                  src={trimResult.trimmedDataUrl}
                  alt="Vista previa recortada"
                  className="h-full w-full object-fill"
                />
              </div>
            ) : (
              <div className="relative flex items-center justify-center">
                <img
                  ref={imgRef}
                  src={src}
                  alt="Toca el fondo para elegir color"
                  onClick={handleImageClick}
                  className="max-h-[280px] w-full object-contain cursor-crosshair select-none"
                />
              </div>
            )}

            {showingTrimmed && (
              <button
                type="button"
                onClick={() => setShowOriginalPreview(true)}
                className="absolute right-3 top-3 flex items-center gap-1 rounded-lg bg-black/75 px-2.5 py-1.5 text-[11px] font-semibold text-white backdrop-blur-xs hover:bg-black/90"
              >
                <Pipette className="h-3.5 w-3.5" />
                Elegir otro punto
              </button>
            )}
          </div>

          {/* Status caption */}
          <p className="text-center text-xs leading-relaxed text-[#64748b] dark:text-[#a0a0a0]">
            {!hasColorSelection ? (
              'Toca el fondo en la imagen (gotero) o elige un color rápido abajo.'
            ) : trimResult ? (
              <>
                Recortando fondo{' '}
                <strong className="text-[#1e293b] dark:text-[#f0f0f0]">
                  {sampledRgb ? 'elegido en la foto' : trimResult.colorLabel}
                </strong>
                . Revisa la vista previa antes de continuar.
              </>
            ) : (
              <>
                No encontramos un margen de ese color en los bordes. Prueba tocando directo el fondo o sube la tolerancia.
              </>
            )}
          </p>

          {/* Preset chips */}
          <div className="space-y-2">
            <div className="flex items-center justify-between">
              <span className="text-[11px] font-bold tracking-wide text-[#64748b] dark:text-[#a0a0a0] uppercase">
                Color a recortar
              </span>
              {sampledRgb && (
                <span className="flex items-center gap-1.5 text-[11px] font-semibold text-[#1e293b] dark:text-[#f0f0f0]">
                  <span
                    className="h-3.5 w-3.5 rounded-full border border-black/25 dark:border-white/30"
                    style={{ backgroundColor: rgbToHex(sampledRgb) }}
                  />
                  Gotero activo
                </span>
              )}
            </div>

            <div className="grid grid-cols-3 gap-2">
              {TRIM_PRESETS.map((p) => {
                const active = selectedPreset === p.key && !sampledRgb;
                return (
                  <button
                    key={p.key}
                    type="button"
                    onClick={() => handleSelectPreset(p.key)}
                    className={`flex min-h-[40px] items-center justify-center gap-2 rounded-lg border px-2 text-xs font-semibold transition-colors ${
                      active
                        ? 'border-[#0052cc] bg-[#dbeafe]/60 text-[#0052cc] dark:border-[#3b82f6] dark:bg-[#1a2a4a] dark:text-[#93c5fd]'
                        : 'border-[#e2e8f0] dark:border-[#2a2a2a] bg-white dark:bg-[#141414] text-[#1e293b] dark:text-[#f0f0f0] hover:bg-[#f1f5f9] dark:hover:bg-[#1e1e1e]'
                    }`}
                  >
                    <span
                      className="h-3.5 w-3.5 shrink-0 rounded-full border border-black/20 dark:border-white/25"
                      style={{ backgroundColor: p.swatch }}
                    />
                    {p.label}
                  </button>
                );
              })}
            </div>

            {hasColorSelection && (
              <div className="flex items-center justify-between pt-1">
                <button
                  type="button"
                  onClick={handleResetOriginal}
                  className="inline-flex items-center gap-1 text-xs font-semibold text-[#64748b] dark:text-[#a0a0a0] hover:text-[#1e293b] dark:hover:text-white"
                >
                  <RotateCcw className="h-3.5 w-3.5" />
                  Ver imagen original
                </button>
                {trimResult && showOriginalPreview && (
                  <button
                    type="button"
                    onClick={() => setShowOriginalPreview(false)}
                    className="text-xs font-semibold text-[#0052cc] dark:text-[#3b82f6]"
                  >
                    Ver recorte
                  </button>
                )}
              </div>
            )}
          </div>

          {/* Tolerance slider */}
          {hasColorSelection && (
            <label className="block space-y-1 rounded-xl border border-[#e2e8f0] dark:border-[#2a2a2a] bg-white dark:bg-[#141414] px-3.5 py-2.5">
              <div className="flex items-center justify-between text-xs font-semibold">
                <span className="text-[#64748b] dark:text-[#a0a0a0]">Tolerancia del color</span>
                <span className="tabular-nums text-[#1e293b] dark:text-[#f0f0f0]">
                  {tolerance}
                </span>
              </div>
              <input
                type="range"
                min={20}
                max={120}
                step={1}
                value={tolerance}
                onChange={(e) => {
                  setTolerance(Number(e.target.value));
                  setShowOriginalPreview(false);
                }}
                className="w-full accent-[#0052cc] dark:accent-[#3b82f6]"
              />
            </label>
          )}
        </div>
      </div>

      {/* Bottom action buttons */}
      <div className="border-t border-[#e2e8f0] dark:border-[#2a2a2a] bg-white dark:bg-[#141414] p-4 pb-safe">
        <div className="mx-auto flex max-w-md flex-col gap-2">
          {trimResult ? (
            <>
              <button
                type="button"
                onClick={() => onUseTrimmed(trimResult.trimmedDataUrl)}
                className="min-h-[46px] w-full rounded-xl bg-[#0052cc] dark:bg-[#3b82f6] text-sm font-bold text-white hover:opacity-95"
              >
                Usar esta imagen (recortada)
              </button>
              <button
                type="button"
                onClick={onUseOriginal}
                className="min-h-[42px] w-full rounded-xl border border-[#e2e8f0] dark:border-[#2a2a2a] text-sm font-semibold text-[#1e293b] dark:text-[#f0f0f0] hover:bg-[#f1f5f9] dark:hover:bg-[#1a1a1a]"
              >
                Usar imagen original
              </button>
            </>
          ) : (
            <button
              type="button"
              onClick={onUseOriginal}
              className="min-h-[46px] w-full rounded-xl bg-[#0052cc] dark:bg-[#3b82f6] text-sm font-bold text-white hover:opacity-95"
            >
              Usar imagen original
            </button>
          )}
        </div>
      </div>
    </div>
  );
}
