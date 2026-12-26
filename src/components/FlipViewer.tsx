import { useState } from 'react';
import { FlipHorizontal2, X, ZoomIn, ZoomOut } from 'lucide-react';

interface FlipViewerProps {
  title: string;
  frontSrc?: string | null;
  backSrc?: string | null;
  initialBack?: boolean;
  onClose: () => void;
}

export function FlipViewer({ title, frontSrc, backSrc, initialBack = false, onClose }: FlipViewerProps) {
  const canFlip = Boolean(frontSrc && backSrc);
  const [showBack, setShowBack] = useState(initialBack && Boolean(backSrc));
  const [zoom, setZoom] = useState(1);

  return (
    <div className="fixed inset-0 z-50 flex flex-col bg-black/95 text-white pt-safe pb-safe">
      <div className="flex h-14 items-center justify-between px-4">
        <h2 className="truncate text-sm font-bold pr-3">{title}</h2>
        <button
          type="button"
          onClick={onClose}
          aria-label="Cerrar visor"
          className="flex h-11 w-11 items-center justify-center rounded-full bg-white/10 hover:bg-white/20"
        >
          <X className="h-5 w-5" />
        </button>
      </div>

      <div className="flex flex-1 items-center justify-center overflow-auto p-5">
        <div
          className="perspective-1200 w-full max-w-xl"
          onDoubleClick={() => setZoom((z) => (z > 1 ? 1 : 2))}
        >
          <div
            className="preserve-3d relative w-full aspect-[1.586/1] transition-transform duration-500 ease-out"
            style={{
              transform: `scale(${zoom}) rotateY(${showBack ? 180 : 0}deg)`,
            }}
          >
            <div className="backface-hidden absolute inset-0 overflow-hidden rounded-2xl bg-black">
              {(frontSrc || backSrc) && (
                <img
                  src={frontSrc || backSrc || ''}
                  alt={`${title} - Anverso`}
                  referrerPolicy="no-referrer"
                  className="h-full w-full object-contain"
                />
              )}
            </div>

            {canFlip && (
              <div
                className="backface-hidden absolute inset-0 overflow-hidden rounded-2xl bg-black"
                style={{ transform: 'rotateY(180deg)' }}
              >
                <img
                  src={backSrc || ''}
                  alt={`${title} - Reverso`}
                  referrerPolicy="no-referrer"
                  className="h-full w-full object-contain"
                />
              </div>
            )}
          </div>
        </div>
      </div>

      <div className="flex items-center justify-center gap-3 px-4 py-4">
        <button
          type="button"
          onClick={() => setZoom((z) => Math.max(1, +(z - 0.5).toFixed(1)))}
          className="flex h-11 w-11 items-center justify-center rounded-full bg-white/10 hover:bg-white/20"
          aria-label="Alejar"
        >
          <ZoomOut className="h-5 w-5" />
        </button>

        {canFlip && (
          <button
            type="button"
            onClick={() => {
              setZoom(1);
              setShowBack((b) => !b);
            }}
            className="flex min-h-[44px] items-center gap-2 rounded-xl border border-[#0052cc] bg-[#0052cc] dark:border-[#1e3a5f] dark:bg-[#0a1628] px-5 text-sm font-semibold text-white hover:opacity-90"
          >
            <FlipHorizontal2 className="h-4 w-4" />
            {showBack ? 'Ver anverso' : 'Ver reverso'}
          </button>
        )}

        <button
          type="button"
          onClick={() => setZoom((z) => Math.min(3, +(z + 0.5).toFixed(1)))}
          className="flex h-11 w-11 items-center justify-center rounded-full bg-white/10 hover:bg-white/20"
          aria-label="Acercar"
        >
          <ZoomIn className="h-5 w-5" />
        </button>
      </div>
    </div>
  );
}
