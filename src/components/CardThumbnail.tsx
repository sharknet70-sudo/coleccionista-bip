import { Check, CreditCard, Lock } from 'lucide-react';
import { BipCard, CONDITIONS } from '../lib/types';
import { categoryMeta, franjaDe } from '../lib/helpers';

interface CardMediaProps {
  src?: string | null;
  alt: string;
  bannerText?: string | null;
  bannerColor?: string | null;
  rounded?: boolean;
  dimmed?: boolean;
  onClick?: () => void;
}

export function CardMedia({
  src,
  alt,
  bannerText,
  bannerColor,
  rounded = true,
  dimmed = false,
  onClick,
}: CardMediaProps) {
  return (
    <div
      onClick={onClick}
      className={`relative w-full aspect-[1.586/1] overflow-hidden bg-[#f1f5f9] dark:bg-[#1a1a1a] border border-[#e2e8f0] dark:border-[#2a2a2a] ${
        rounded ? 'rounded-lg' : ''
      } ${onClick ? 'cursor-pointer' : ''}`}
    >
      {src ? (
        <img
          src={src}
          alt={alt}
          referrerPolicy="no-referrer"
          className={`h-full w-full object-cover transition-all ${
            dimmed ? 'grayscale-[40%] opacity-75' : ''
          }`}
          loading="lazy"
        />
      ) : (
        <div
          className={`flex h-full w-full flex-col items-center justify-center gap-1 text-[#94a3b8] dark:text-[#666666] ${
            dimmed ? 'opacity-70' : ''
          }`}
        >
          <CreditCard className="h-7 w-7 stroke-[1.5]" />
          <span className="text-[11px] font-medium">Sin foto</span>
        </div>
      )}

      {bannerText && (
        <div
          className="absolute inset-x-0 bottom-0 px-2 py-0.5 text-center text-[10px] font-bold tracking-wide text-white uppercase truncate"
          style={{ backgroundColor: `${bannerColor || '#b8860b'}e6` }}
        >
          {bannerText}
        </div>
      )}
    </div>
  );
}

interface ConditionBarProps {
  estado?: BipCard['estado'];
}

export function ConditionBar({ estado }: ConditionBarProps) {
  const info = estado ? CONDITIONS[estado] : null;
  const nivel = info ? info.nivel : 0;
  return (
    <div className="space-y-1.5">
      <div className="flex items-center gap-1" aria-hidden="true">
        {[1, 2, 3].map((n) => (
          <span
            key={n}
            className="h-2.5 flex-1 rounded-[5px] bg-[#cbd5e1] dark:bg-[#334155]"
            style={info && n <= nivel ? { backgroundColor: info.color } : undefined}
          />
        ))}
      </div>
      <p className="text-xs font-bold text-[#1e293b] dark:text-[#f0f0f0]">
        Estado:{' '}
        <span className={info ? '' : 'font-medium text-[#64748b] dark:text-[#a0a0a0]'}>
          {info ? info.nombre : 'Sin registrar'}
        </span>
      </p>
    </div>
  );
}

interface CardGridItemProps {
  card: BipCard;
  isRepeatsTab: boolean;
  soloMode: boolean;
  onOpen: (card: BipCard) => void;
}

export function CardGridItem({ card, isRepeatsTab, soloMode, onOpen }: CardGridItemProps) {
  const banner = isRepeatsTab ? null : franjaDe(card);
  const cat = categoryMeta(card.tipo);
  const isLocked = !isRepeatsTab && !card.tengo;

  const borderClass = isRepeatsTab
    ? 'border-[#b45309]/65 dark:border-[#fbbf24]/60'
    : card.tengo
    ? 'border-[#22c55e]/65 dark:border-[#22c55e]/60'
    : 'border-[#e2e8f0] dark:border-[#2a2a2a]';

  const statusCorner = isRepeatsTab ? (
    card.repetidas > 0 ? (
      <span className="absolute right-1.5 top-1.5 rounded-full bg-[#b45309] px-1.5 py-0.5 text-[10px] font-bold tabular-nums text-white shadow-sm">
        ×{card.repetidas}
      </span>
    ) : null
  ) : card.tengo ? (
    <span
      aria-label="Obtenida"
      className="absolute right-1.5 top-1.5 flex h-6 w-6 items-center justify-center rounded-full bg-[#22c55e]/90 text-white shadow-sm"
    >
      <Check className="h-3.5 w-3.5 stroke-[3]" />
    </span>
  ) : (
    <span
      aria-label="Bloqueada"
      className="absolute right-1.5 top-1.5 flex h-6 w-6 items-center justify-center rounded-full bg-[#475569]/85 text-white shadow-sm"
    >
      <Lock className="h-3.5 w-3.5 stroke-[2.2]" />
    </span>
  );

  const noPhotoBg = card.tengo ? cat.color : '#475569';

  return (
    <button
      type="button"
      onClick={() => onOpen(card)}
      aria-label={card.titulo}
      className={`relative group block w-full aspect-[1.586/1] overflow-hidden rounded-[10px] border text-center transition-transform active:scale-[0.98] focus-visible:outline-2 focus-visible:outline-[#0052cc] ${borderClass}`}
      style={card.imgBase64 ? undefined : { backgroundColor: noPhotoBg }}
    >
      {card.imgBase64 ? (
        <img
          src={card.imgBase64}
          alt={card.titulo}
          referrerPolicy="no-referrer"
          loading="lazy"
          className="h-full w-full object-cover"
        />
      ) : (
        <div className="flex h-full w-full items-center justify-center px-3 py-3">
          <span className="line-clamp-3 text-[12.5px] font-bold leading-snug text-white">
            {card.titulo}
          </span>
        </div>
      )}

      {isLocked && (
        <div aria-hidden="true" className="pointer-events-none absolute inset-0 bg-[#0f172a]/32" />
      )}

      {banner && (
        <div
          className="absolute inset-x-0 bottom-0 px-2 py-0.5 text-center text-[9.5px] font-bold tracking-wide text-white uppercase truncate"
          style={{ backgroundColor: `${banner.color || '#b8860b'}e0` }}
        >
          {banner.texto}
        </div>
      )}

      {!soloMode && (
        <span
          aria-hidden="true"
          className={`pointer-events-none absolute right-2 text-[10px] font-extrabold text-white/80 drop-shadow-sm ${
            banner ? 'bottom-5' : 'bottom-1.5'
          }`}
        >
          bip!
        </span>
      )}

      {statusCorner}
    </button>
  );
}
