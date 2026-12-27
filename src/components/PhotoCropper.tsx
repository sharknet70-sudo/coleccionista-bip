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
          className="relative w-full max-w-lg aspect-[1.586/1] overflow-hidden rounded-xl border-2 border-white/85 bg-black touch-none select-none cursor-grab active:cursor-grabbing"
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

        <label className="flex items-center gap-3 text-xs">
          <span className="w-14 text-white/80">Zoom</span>
          <input
            type="range"
            min={1}
            max={3.5}
            step={0.01}
            value={zoom}
            onChange={(e) => setZoom(parseFloat(e.target.value))}
            className="flex-1 accent-[#3b82f6]"
          />
          <span className="w-10 text-right tabular-nums text-white/70">{Math.round(zoom * 100)}%</span>
        </label>

        <label className="flex items-center gap-3 text-xs">
          <span className="w-14 text-white/80">Nivelar</span>
          <input
            type="range"
            min={-15}
            max={15}
            step={0.5}
            value={level}
            onChange={(e) => setLevel(parseFloat(e.target.value))}
            className="flex-1 accent-[#3b82f6]"
          />
          <span className="w-10 text-right tabular-nums text-white/70">{level}°</span>
        </label>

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
