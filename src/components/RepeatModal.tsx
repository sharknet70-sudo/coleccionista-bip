import { useEffect, useState } from 'react';
import { ArrowLeft, Minus, Plus } from 'lucide-react';
import { BipCard } from '../lib/types';
import { CardMedia } from './CardThumbnail';

interface RepeatModalProps {
  card: BipCard;
  onClose: () => void;
  onUpdateRepeats: (qty: number) => void;
  onOpenViewer: (opts: { title: string; front?: string | null }) => void;
}

export function RepeatModal({
  card,
  onClose,
  onUpdateRepeats,
  onOpenViewer,
}: RepeatModalProps) {
  const [inputValue, setInputValue] = useState(String(card.repetidas || 0));

  useEffect(() => {
    setInputValue(String(card.repetidas || 0));
  }, [card.id, card.repetidas]);

  const applyQty = (raw: string | number) => {
    const parsed = typeof raw === 'number' ? raw : parseInt(raw, 10);
    const next = Number.isNaN(parsed) || parsed < 0 ? 0 : Math.floor(parsed);
    setInputValue(String(next));
    onUpdateRepeats(next);
  };

  return (
    <div className="fixed inset-0 z-40 flex flex-col bg-[#f8fafc] dark:bg-[#0a0a0a]">
      <header className="bg-[#b45309] text-white pt-safe shadow-xs">
        <div className="mx-auto flex h-[52px] max-w-2xl items-center gap-2 px-2">
          <button
            type="button"
            onClick={onClose}
            aria-label="Volver"
            className="flex h-10 w-10 items-center justify-center rounded-lg hover:bg-white/15"
          >
            <ArrowLeft className="h-5 w-5" />
          </button>
          <h2 className="truncate text-base font-bold">Tarjeta Repetida</h2>
        </div>
      </header>

      <div className="flex-1 overflow-y-auto px-4 py-6">
        <div className="mx-auto flex max-w-sm flex-col items-center">
          <div className="w-full max-w-[320px]">
            <CardMedia
              src={card.imgBase64}
              alt={card.titulo}
              onClick={
                card.imgBase64
                  ? () => onOpenViewer({ title: card.titulo, front: card.imgBase64 })
                  : undefined
              }
            />
          </div>

          <h3 className="mt-4 text-center text-lg font-bold leading-snug text-[#1e293b] dark:text-[#f0f0f0]">
            {card.titulo}
          </h3>

          <p className="mt-6 text-center text-xs font-bold tracking-wide text-[#64748b] dark:text-[#a0a0a0] uppercase">
            Cantidad de repetidas
          </p>

          <div className="mt-4 flex items-center justify-center gap-4">
            <button
              type="button"
              onClick={() => applyQty((card.repetidas || 0) - 1)}
              aria-label="Disminuir repetidas"
              className="flex h-12 w-12 items-center justify-center rounded-full border border-[#cbd5e1] dark:border-[#333333] bg-white dark:bg-[#1a1a1a] text-[#1e293b] dark:text-[#f0f0f0] shadow-xs transition-transform active:scale-95 hover:bg-[#f1f5f9] dark:hover:bg-[#242424]"
            >
              <Minus className="h-5 w-5 stroke-[2.5]" />
            </button>

            <input
              type="number"
              inputMode="numeric"
              min={0}
              value={inputValue}
              aria-label="Cantidad de repetidas"
              onChange={(e) => {
                setInputValue(e.target.value);
              }}
              onBlur={() => applyQty(inputValue)}
              onKeyDown={(e) => {
                if (e.key === 'Enter') {
                  (e.currentTarget as HTMLInputElement).blur();
                }
              }}
              className="h-12 w-[78px] rounded-xl border border-[#cbd5e1] dark:border-[#333333] bg-white dark:bg-[#141414] text-center text-2xl font-bold tabular-nums text-[#1e293b] dark:text-[#f0f0f0] outline-none focus:border-[#f59e0b]"
            />

            <button
              type="button"
              onClick={() => applyQty((card.repetidas || 0) + 1)}
              aria-label="Aumentar repetidas"
              className="flex h-12 w-12 items-center justify-center rounded-full bg-[#f59e0b] text-white shadow-xs transition-transform active:scale-95 hover:bg-[#d97706]"
            >
              <Plus className="h-5 w-5 stroke-[2.5]" />
            </button>
          </div>

          <p className="mt-5 text-center text-xs leading-relaxed text-[#64748b] dark:text-[#a0a0a0]">
            Si llega a 0, la tarjeta se quita de esta pestaña.
          </p>
        </div>
      </div>
    </div>
  );
}
