import { useRef, useState } from 'react';
import { ArrowLeft, Camera, ImagePlus, Trash2 } from 'lucide-react';
import { BipCard, CardCondition, CONDITIONS, PhysicalPhotos } from '../lib/types';
import { CardMedia } from './CardThumbnail';
import { PhotoCropper } from './PhotoCropper';

interface PhysicalFormModalProps {
  card: BipCard;
  initialPhotos: PhysicalPhotos | null;
  onClose: () => void;
  onSave: (card: BipCard, photos: PhysicalPhotos) => void;
}

export function PhysicalFormModal({
  card,
  initialPhotos,
  onClose,
  onSave,
}: PhysicalFormModalProps) {
  const [tengo, setTengo] = useState(true);
  const [numSerie, setNumSerie] = useState(card.numSerie || '');
  const [estado, setEstado] = useState<CardCondition>(card.estado || 'bueno');
  const [front, setFront] = useState<string | null>(initialPhotos?.front || null);
  const [back, setBack] = useState<string | null>(initialPhotos?.back || null);

  const [cropSlot, setCropSlot] = useState<'front' | 'back' | null>(null);
  const [cropSrc, setCropSrc] = useState<string | null>(null);

  const galleryRef = useRef<HTMLInputElement | null>(null);
  const cameraRef = useRef<HTMLInputElement | null>(null);

  const triggerPick = (slot: 'front' | 'back', mode: 'gallery' | 'camera') => {
    setCropSlot(slot);
    if (mode === 'camera') cameraRef.current?.click();
    else galleryRef.current?.click();
  };

  const handleFile = (file?: File) => {
    if (!file) return;
    const reader = new FileReader();
    reader.onload = () => {
      if (typeof reader.result === 'string') setCropSrc(reader.result);
    };
    reader.readAsDataURL(file);
  };

  const handleSave = (e: React.FormEvent) => {
    e.preventDefault();
    const updatedCard: BipCard = {
      ...card,
      tengo,
      numSerie: tengo ? numSerie.trim() : '',
    };
    if (tengo) updatedCard.estado = estado;
    else delete updatedCard.estado;

    onSave(updatedCard, { id: card.id, front, back });
  };

  return (
    <div className="fixed inset-0 z-40 flex flex-col bg-[#f8fafc] dark:bg-[#0a0a0a] text-[#1e293b] dark:text-[#f0f0f0]">
      <header className="flex h-14 shrink-0 items-center bg-[#166534] px-2 text-white pt-safe">
        <button
          type="button"
          onClick={onClose}
          aria-label="Volver"
          className="flex h-11 w-11 items-center justify-center rounded-lg hover:bg-white/10"
        >
          <ArrowLeft className="h-5 w-5" />
        </button>
        <h2 className="px-2 text-base font-bold">Mi copia física</h2>
      </header>

      <form onSubmit={handleSave} className="flex-1 overflow-y-auto pb-safe">
        <div className="mx-auto max-w-2xl space-y-4 p-4">
          <label className="flex items-center justify-between gap-3 rounded-xl border border-[#e2e8f0] dark:border-[#2a2a2a] bg-white dark:bg-[#141414] px-4 py-3 cursor-pointer">
            <div>
              <span className="block text-sm font-bold">{card.titulo}</span>
              <span className="text-xs text-[#64748b] dark:text-[#a0a0a0]">
                Tengo esta tarjeta en mi colección
              </span>
            </div>
            <input
              type="checkbox"
              checked={tengo}
              onChange={(e) => setTengo(e.target.checked)}
              className="h-5 w-5 accent-[#16a34a]"
            />
          </label>

          {tengo && (
            <>
              <div className="space-y-2">
                <span className="block text-xs font-semibold text-[#64748b] dark:text-[#a0a0a0]">
                  Estado de conservación
                </span>
                <div className="space-y-2">
                  {(Object.keys(CONDITIONS) as CardCondition[]).map((key) => {
                    const info = CONDITIONS[key];
                    const selected = estado === key;
                    return (
                      <button
                        key={key}
                        type="button"
                        onClick={() => setEstado(key)}
                        className={`flex w-full items-start gap-3 rounded-xl border p-3 text-left transition-colors ${
                          selected
                            ? 'bg-white dark:bg-[#141414]'
                            : 'border-[#e2e8f0] dark:border-[#2a2a2a] bg-white/70 dark:bg-[#141414]/70'
                        }`}
                        style={{ borderColor: selected ? info.color : undefined }}
                      >
                        <span
                          className="mt-1 h-3.5 w-3.5 shrink-0 rounded-full"
                          style={{ backgroundColor: info.color }}
                        />
                        <span>
                          <span className="block text-sm font-bold">{info.nombre}</span>
                          <span className="mt-0.5 block text-xs leading-relaxed text-[#64748b] dark:text-[#a0a0a0]">
                            {info.desc}
                          </span>
                        </span>
                      </button>
                    );
                  })}
                </div>
              </div>

              <div className="space-y-1">
                <label className="block text-xs font-semibold text-[#64748b] dark:text-[#a0a0a0]">
                  Número de serie (opcional)
                </label>
                <input
                  type="text"
                  value={numSerie}
                  onChange={(e) => setNumSerie(e.target.value)}
                  placeholder="Ej: 1234567890"
                  className="w-full min-h-[44px] rounded-lg border border-[#e2e8f0] dark:border-[#2a2a2a] bg-white dark:bg-[#141414] px-3 text-sm tabular-nums outline-none focus:border-[#16a34a]"
                />
              </div>

              <PhotoSlot
                label="Foto anverso (frente)"
                src={front}
                onGallery={() => triggerPick('front', 'gallery')}
                onCamera={() => triggerPick('front', 'camera')}
                onClear={() => setFront(null)}
              />

              <PhotoSlot
                label="Foto reverso (atrás)"
                src={back}
                onGallery={() => triggerPick('back', 'gallery')}
                onCamera={() => triggerPick('back', 'camera')}
                onClear={() => setBack(null)}
              />
            </>
          )}

          <button
            type="submit"
            className="w-full min-h-[48px] rounded-xl bg-[#166534] text-sm font-bold text-white hover:bg-[#15803d]"
          >
            Guardar copia física
          </button>
        </div>
      </form>

      <input
        ref={galleryRef}
        type="file"
        accept="image/*"
        className="hidden"
        onChange={(e) => {
          handleFile(e.target.files?.[0]);
          e.target.value = '';
        }}
      />
      <input
        ref={cameraRef}
        type="file"
        accept="image/*"
        capture="environment"
        className="hidden"
        onChange={(e) => {
          handleFile(e.target.files?.[0]);
          e.target.value = '';
        }}
      />

      {cropSrc && cropSlot && (
        <PhotoCropper
          src={cropSrc}
          onCancel={() => {
            setCropSrc(null);
            setCropSlot(null);
          }}
          onConfirm={(dataUrl) => {
            if (cropSlot === 'front') setFront(dataUrl);
            else setBack(dataUrl);
            setCropSrc(null);
            setCropSlot(null);
          }}
        />
      )}
    </div>
  );
}

function PhotoSlot({
  label,
  src,
  onGallery,
  onCamera,
  onClear,
}: {
  label: string;
  src: string | null;
  onGallery: () => void;
  onCamera: () => void;
  onClear: () => void;
}) {
  return (
    <div className="space-y-2">
      <span className="block text-xs font-semibold text-[#64748b] dark:text-[#a0a0a0]">
        {label}
      </span>
      <CardMedia src={src} alt={label} />
      <div className="flex gap-2">
        <button
          type="button"
          onClick={onGallery}
          className="flex flex-1 min-h-[44px] items-center justify-center gap-2 rounded-lg border border-[#e2e8f0] dark:border-[#2a2a2a] bg-white dark:bg-[#141414] text-xs font-semibold"
        >
          <ImagePlus className="h-4 w-4" />
          Galería
        </button>
        <button
          type="button"
          onClick={onCamera}
          className="flex flex-1 min-h-[44px] items-center justify-center gap-2 rounded-lg border border-[#e2e8f0] dark:border-[#2a2a2a] bg-white dark:bg-[#141414] text-xs font-semibold"
        >
          <Camera className="h-4 w-4" />
          Cámara
        </button>
        {src && (
          <button
            type="button"
            aria-label="Quitar foto"
            onClick={onClear}
            className="flex h-[44px] w-[44px] items-center justify-center rounded-lg border border-[#ef4444]/40 text-[#ef4444]"
          >
            <Trash2 className="h-4 w-4" />
          </button>
        )}
      </div>
    </div>
  );
}
