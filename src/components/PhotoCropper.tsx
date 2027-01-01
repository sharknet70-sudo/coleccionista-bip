import { useEffect, useRef, useState } from 'react';
import { RotateCcw, RotateCw, X } from 'lucide-react';

interface PhotoCropperProps {
  src: string;
  fitMode?: 'cover' | 'stretch';
  onCancel: () => void;
  onConfirm: (dataUrl: string) => void;
}

const CARD_RATIO = 1.586;

export function PhotoCropper({
  src,
  fitMode = 'cover',
  onCancel,
  onConfirm,
}: PhotoCropperProps) {
  const frameRef = useRef<HTMLDivElement | null>(null);
  const imgRef = useRef<HTMLImageElement | null>(null);
  const dragRef = useRef<{ x: number; y: number; startOx: number; startOy: number } | null>(null);

  const [zoom, setZoom] = useState(1);
  const [rot90, setRot90] = useState(0);
  const [level, setLevel] = useState(0);
  const [offset, setOffset] = useState({ x: 0, y: 0 });
  const [natural, setNatural] = useState<{ w: number; h: number } | null>(null);

  useEffect(() => {
    const img = new Image();
    img.onload = () => {
      setNatural({ w: img.naturalWidth, h: img.naturalHeight });
    };
    img.src = src;
  }, [src]);

  const handlePointerDown = (e: React.PointerEvent<HTMLDivElement>) => {
    e.currentTarget.setPointerCapture(e.pointerId);
    dragRef.current = { x: e.clientX, y: e.clientY, startOx: offset.x, startOy: offset.y };
  };

  const handlePointerMove = (e: React.PointerEvent<HTMLDivElement>) => {
    if (!dragRef.current) return;
    setOffset({
      x: dragRef.current.startOx + (e.clientX - dragRef.current.x),
      y: dragRef.current.startOy + (e.clientY - dragRef.current.y),
    });
  };

  const handlePointerUp = () => {
    dragRef.current = null;
  };

  const handleExport = () => {
    const img = imgRef.current;
    const frame = frameRef.current;
    if (!img || !frame || !natural) return;

    const outW = 1200;
    const outH = Math.round(outW / CARD_RATIO);
    const canvas = document.createElement('canvas');
    canvas.width = outW;
    canvas.height = outH;
    const ctx = canvas.getContext('2d');
    if (!ctx) return;

    const fw = frame.clientWidth || 1;
    const fh = frame.clientHeight || 1;
    const scaleX = outW / fw;
    const scaleY = outH / fh;

    // In 'stretch' mode (catalog cards, matching original album-bip), fill the full
    // card silhouette without chopping off edges; in 'cover' mode preserve aspect ratio.
    const baseScale = Math.max(outW / natural.w, outH / natural.h);
    const drawW = fitMode === 'stretch' ? outW : natural.w * baseScale;
    const drawH = fitMode === 'stretch' ? outH : natural.h * baseScale;

    ctx.fillStyle = '#000000';
    ctx.fillRect(0, 0, outW, outH);
    ctx.save();
    ctx.translate(outW / 2 + offset.x * scaleX, outH / 2 + offset.y * scaleY);
    ctx.scale(zoom, zoom);
    ctx.rotate(((rot90 + level) * Math.PI) / 180);
    ctx.drawImage(img, -drawW / 2, -drawH / 2, drawW, drawH);
    ctx.restore();

    onConfirm(canvas.toDataURL('image/jpeg', 0.85));
  };

  const resetAll = () => {
    setZoom(1);
    setRot90(0);
    setLevel(0);
    setOffset({ x: 0, y: 0 });
  };

  return (
    <div className="fixed inset-0 z-50 flex flex-col bg-[#0a0a0a] text-white pt-safe pb-safe">
      <div className="flex h-14 items-center justify-between border-b border-white/10 px-4">
        <button
          type="button"
          onClick={onCancel}
          className="flex min-h-[44px] items-center gap-1.5 text-sm font-medium text-white/80 hover:text-white"
        >
          <X className="h-5 w-5" />
          Cancelar
        </button>
        <h2 className="text-sm font-bold">Encuadrar tarjeta</h2>
        <button
          type="button"
          onClick={handleExport}
          disabled={!natural}
          className="min-h-[40px] rounded-lg bg-[#0052cc] px-4 text-sm font-semibold text-white hover:bg-[#0041a3] disabled:opacity-40"
        >
          Usar
        </button>
      </div>

      <div className="flex flex-1 items-center justify-center p-5 overflow-hidden">
        <div
          ref={frameRef}
          onPointerDown={handlePointerDown}
          onPointerMove={handlePointerMove}
          onPointerUp={handlePointerUp}
          onPointerCancel={handlePointerUp}
          className="relative w-full max-w-lg aspect-[1.586/1] overflow-hidden rounded-xl bg-black touch-none select-none cursor-grab active:cursor-grabbing"
        >
          <img
            ref={imgRef}
            src={src}
            alt="Vista previa de recorte"
            draggable={false}
            className={`h-full w-full pointer-events-none ${
              fitMode === 'stretch' ? 'object-fill' : 'object-cover'
            }`}
            style={{
              transform: `translate(${offset.x}px, ${offset.y}px) scale(${zoom}) rotate(${rot90 + level}deg)`,
            }}
          />
        </div>
      </div>

      <div className="mx-auto w-full max-w-lg space-y-3 border-t border-white/10 px-5 py-4">
        <p className="text-center text-xs text-white/60">Arrastra la foto para encuadrar</p>

        <div className="space-y-1">
          <div className="text-center text-xs font-semibold text-white/85">
            Zoom: <span className="tabular-nums text-white">{Math.round(zoom * 100)}%</span>
          </div>
          <div className="flex items-center gap-2.5">
            <button
              type="button"
              aria-label="Reducir zoom"
              onClick={() => setZoom((z) => Math.max(1, Number((z - 0.01).toFixed(2))))}
              className="flex h-8 w-8 shrink-0 items-center justify-center rounded-full border border-white/25 bg-white/10 text-base font-bold leading-none text-white hover:bg-white/20 active:scale-95"
            >
              −
            </button>
            <input
              type="range"
              min={1}
              max={3.5}
              step={0.01}
              value={zoom}
              aria-label="Zoom"
              onChange={(e) => setZoom(parseFloat(e.target.value))}
              className="flex-1 accent-[#3b82f6]"
            />
            <button
              type="button"
              aria-label="Aumentar zoom"
              onClick={() => setZoom((z) => Math.min(3.5, Number((z + 0.01).toFixed(2))))}
              className="flex h-8 w-8 shrink-0 items-center justify-center rounded-full border border-white/25 bg-white/10 text-base font-bold leading-none text-white hover:bg-white/20 active:scale-95"
            >
              +
            </button>
          </div>
        </div>

        <div className="space-y-1">
          <div className="text-center text-xs font-semibold text-white/85">
            Nivelar: <span className="tabular-nums text-white">{level.toFixed(1)}°</span>
          </div>
          <div className="flex items-center gap-2.5">
            <button
              type="button"
              aria-label="Disminuir ángulo"
              onClick={() => setLevel((v) => Math.max(-15, Number((v - 0.1).toFixed(1))))}
              className="flex h-8 w-8 shrink-0 items-center justify-center rounded-full border border-white/25 bg-white/10 text-base font-bold leading-none text-white hover:bg-white/20 active:scale-95"
            >
              −
            </button>
            <input
              type="range"
              min={-15}
              max={15}
              step={0.1}
              value={level}
              aria-label="Nivelar"
              onChange={(e) => setLevel(parseFloat(e.target.value))}
              className="flex-1 accent-[#3b82f6]"
            />
            <button
              type="button"
              aria-label="Aumentar ángulo"
              onClick={() => setLevel((v) => Math.min(15, Number((v + 0.1).toFixed(1))))}
              className="flex h-8 w-8 shrink-0 items-center justify-center rounded-full border border-white/25 bg-white/10 text-base font-bold leading-none text-white hover:bg-white/20 active:scale-95"
            >
              +
            </button>
          </div>
        </div>

        <div className="grid grid-cols-3 gap-2 pt-1">
          <button
            type="button"
            onClick={() => setRot90((r) => (r - 90) % 360)}
            className="flex min-h-[44px] items-center justify-center gap-1.5 rounded-lg border border-white/20 bg-white/5 text-xs font-semibold hover:bg-white/10"
          >
            <RotateCcw className="h-4 w-4" />
            90°
          </button>
          <button
            type="button"
            onClick={() => setRot90((r) => (r + 90) % 360)}
            className="flex min-h-[44px] items-center justify-center gap-1.5 rounded-lg border border-white/20 bg-white/5 text-xs font-semibold hover:bg-white/10"
          >
            <RotateCw className="h-4 w-4" />
            90°
          </button>
          <button
            type="button"
            onClick={resetAll}
            className="flex min-h-[44px] items-center justify-center rounded-lg border border-white/20 bg-white/5 text-xs font-semibold hover:bg-white/10"
          >
            Centrar
          </button>
        </div>
      </div>
    </div>
  );
}
