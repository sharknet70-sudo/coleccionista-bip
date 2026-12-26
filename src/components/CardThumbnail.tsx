import { Check, CreditCard, Lock } from 'lucide-react';
import { BipCard, CONDITIONS } from '../lib/types';
import { categoryMeta, formatDate, franjaDe } from '../lib/helpers';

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
  if (!estado || !CONDITIONS[estado]) return null;
  const info = CONDITIONS[estado];
  return (
    <div className="flex items-center gap-1.5">
      <div className="flex items-center gap-0.5" aria-hidden="true">
        {[1, 2, 3].map((n) => (
          <span
            key={n}
            className="h-1.5 w-3 rounded-sm"
            style={{ backgroundColor: n <= info.nivel ? info.color : 'rgba(148,163,184,0.35)' }}
          />
        ))}
      </div>
      <span className="text-[11px] font-medium text-[#64748b] dark:text-[#a0a0a0]">
        {info.nombre}
      </span>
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
  const banner = franjaDe(card);
  const cat = categoryMeta(card.tipo);
  const isLocked = !isRepeatsTab && !card.tengo;

  const borderClass = isRepeatsTab
    ? 'border-[#b45309]/60 dark:border-[#fbbf24]/50'
    : card.tengo
    ? 'border-[#22c55e]/60 dark:border-[#22c55e]/50'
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
      className="absolute right-1.5 top-1.5 flex h-6 w-6 items-center justify-center rounded-full bg-[#475569]/80 text-white shadow-sm"
    >
      <Lock className="h-3.5 w-3.5 stroke-[2.2]" />
    </span>
  );

  if (soloMode) {
    return (
      <button
        type="button"
        onClick={() => onOpen(card)}
        className={`relative group block w-full overflow-hidden rounded-lg border bg-white dark:bg-[#141414] text-left transition-transform active:scale-[0.98] focus-visible:outline-2 focus-visible:outline-[#0052cc] ${borderClass}`}
        aria-label={card.titulo}
      >
        <CardMedia
          src={card.imgBase64}
          alt={card.titulo}
          bannerText={banner?.texto}
          bannerColor={banner?.color}
          rounded={false}
          dimmed={isLocked}
        />
        {statusCorner}
      </button>
    );
  }

  return (
    <button
      type="button"
      onClick={() => onOpen(card)}
      className={`group flex w-full flex-col rounded-xl border p-2.5 text-left transition-colors hover:border-[#0052cc]/50 dark:hover:border-[#3b82f6]/60 active:scale-[0.99] focus-visible:outline-2 focus-visible:outline-[#0052cc] ${borderClass} ${
        card.tengo && !isRepeatsTab
          ? 'bg-[#22c55e]/[0.04] dark:bg-[#22c55e]/[0.07]'
          : 'bg-white dark:bg-[#141414]'
      }`}
    >
      <div className="relative w-full">
        <CardMedia
          src={card.imgBase64}
          alt={card.titulo}
          bannerText={banner?.texto}
          bannerColor={banner?.color}
          dimmed={isLocked}
        />
        {typeof card.nroOrden === 'number' && (
          <span className="absolute left-1.5 top-1.5 rounded bg-black/70 px-1.5 py-0.5 text-[10px] font-bold tabular-nums text-white">
            #{card.nroOrden}
          </span>
        )}
        {statusCorner}
      </div>

      <h3 className="mt-2 line-clamp-2 text-[13px] font-semibold leading-snug text-[#1e293b] dark:text-[#f0f0f0]">
        {card.titulo}
      </h3>

      <div className="mt-1 flex items-center gap-1.5 text-[11px] text-[#64748b] dark:text-[#a0a0a0]">
        <span className="tabular-nums whitespace-nowrap">{formatDate(card.fecha)}</span>
        <span aria-hidden="true">·</span>
        <span className="truncate font-medium" style={{ color: cat.color }}>
          {cat.label}
        </span>
      </div>

      {card.tengo && card.estado && !isRepeatsTab && (
        <div className="mt-1.5">
          <ConditionBar estado={card.estado} />
        </div>
      )}
    </button>
  );
}
