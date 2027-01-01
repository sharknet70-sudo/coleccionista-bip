import { useEffect, useState } from 'react';
import {
  ArrowLeft,
  Camera,
  Check,
  Edit3,
  Lock,
  Repeat,
  RotateCcw,
  Search,
  Trash2,
} from 'lucide-react';
import { BipCard, PhysicalPhotos } from '../lib/types';
import { categoryMeta, formatDate, franjaDe } from '../lib/helpers';
import { getPhotos } from '../lib/db';
import { CardMedia, ConditionBar } from './CardThumbnail';

interface DetailModalProps {
  card: BipCard;
  onClose: () => void;
  onEditCatalog: () => void;
  onEditPhysical: (photos: PhysicalPhotos | null) => void;
  onMarkObtained: () => Promise<void>;
  onRemoveObtained: () => Promise<void>;
  onAddDuplicate: () => Promise<void>;
  onDelete: () => void;
  onOpenViewer: (opts: { title: string; front?: string | null; back?: string | null; initialBack?: boolean }) => void;
}

export function DetailModal({
  card,
  onClose,
  onEditCatalog,
  onEditPhysical,
  onMarkObtained,
  onRemoveObtained,
  onAddDuplicate,
  onDelete,
  onOpenViewer,
}: DetailModalProps) {
  const [photos, setPhotos] = useState<PhysicalPhotos | null>(null);
  const [flipped, setFlipped] = useState(false);
  const [confirmDelete, setConfirmDelete] = useState(false);
  const [confirmRemove, setConfirmRemove] = useState(false);
  const [celebrating, setCelebrating] = useState<'in' | 'out' | null>(null);
  const [marking, setMarking] = useState(false);

  useEffect(() => {
    let active = true;
    getPhotos(card.id).then((res) => {
      if (active) setPhotos(res);
    });
    return () => {
      active = false;
    };
  }, [card.id]);

  const banner = franjaDe(card);
  const cat = categoryMeta(card.tipo);
  const hasAnyPhysicalPhoto = Boolean(photos?.front || photos?.back);

  const handleMarkAsObtained = async () => {
    if (marking) return;
    setMarking(true);
    try {
      await onMarkObtained();
      setCelebrating('in');
      window.setTimeout(() => {
        setCelebrating('out');
        window.setTimeout(() => {
          setCelebrating(null);
          setMarking(false);
        }, 300);
      }, 1050);
    } catch {
      setMarking(false);
    }
  };

  return (
    <div className="fixed inset-0 z-40 flex flex-col bg-[#f8fafc] dark:bg-[#0a0a0a] text-[#1e293b] dark:text-[#f0f0f0]">
      <header className="flex h-14 shrink-0 items-center justify-between bg-[#0052cc] dark:bg-[#0a1628] px-2 text-white pt-safe">
        <button
          type="button"
          onClick={onClose}
          aria-label="Volver"
          className="flex h-11 w-11 items-center justify-center rounded-lg hover:bg-white/10"
        >
          <ArrowLeft className="h-5 w-5" />
        </button>
        <h2 className="flex-1 truncate px-2 text-base font-bold">{card.titulo}</h2>
        <button
          type="button"
          onClick={onEditCatalog}
          aria-label="Editar ficha"
          className="flex h-11 w-11 items-center justify-center rounded-lg hover:bg-white/10"
        >
          <Edit3 className="h-5 w-5" />
        </button>
      </header>

      <div className="flex-1 overflow-y-auto pb-safe">
        <div className="mx-auto max-w-2xl space-y-4 p-4">
          <div className="relative">
            <CardMedia
              src={card.imgBase64}
              alt={card.titulo}
              bannerText={banner?.texto}
              bannerColor={banner?.color}
              dimmed={!card.tengo}
              onClick={
                card.imgBase64
                  ? () => onOpenViewer({ title: card.titulo, front: card.imgBase64 })
                  : undefined
              }
            />
            {!card.tengo && (
              <span
                aria-label="Bloqueada"
                className="absolute right-2.5 top-2.5 flex h-8 w-8 items-center justify-center rounded-full bg-[#475569]/85 text-white shadow"
              >
                <Lock className="h-4 w-4" />
              </span>
            )}
          </div>

          <section className="rounded-xl border border-[#e2e8f0] dark:border-[#2a2a2a] bg-white dark:bg-[#141414] p-4 space-y-2.5">
            <div className="flex items-center justify-between gap-2 text-xs">
              <p className="text-sm text-[#1e293b] dark:text-[#f0f0f0]">
                <span className="font-bold text-[#64748b] dark:text-[#a0a0a0]">Categoría: </span>
                <span
                  className="inline-block rounded-full px-2.5 py-0.5 text-xs font-bold text-white"
                  style={{ backgroundColor: cat.color }}
                >
                  {cat.label}
                </span>
              </p>
              {typeof card.nroOrden === 'number' && (
                <span className="tabular-nums text-[#64748b] dark:text-[#a0a0a0] font-semibold shrink-0">
                  N° de orden {card.nroOrden}
                </span>
              )}
            </div>
            <p className="text-sm text-[#1e293b] dark:text-[#f0f0f0] tabular-nums">
              <span className="font-bold text-[#64748b] dark:text-[#a0a0a0]">Lanzamiento: </span>
              <span>{formatDate(card.fecha)}</span>
            </p>
            <div className="pt-0.5 text-sm leading-relaxed text-[#334155] dark:text-[#d4d4d8]">
              <p className="font-bold text-[#64748b] dark:text-[#a0a0a0]">Descripción:</p>
              <p className="mt-0.5">{card.descripcion || 'Sin descripción.'}</p>
            </div>
          </section>

          <section className="space-y-2.5">
            <h4 className="px-0.5 text-xs font-bold uppercase tracking-wide text-[#64748b] dark:text-[#a0a0a0]">
              Mi Tarjeta Física
            </h4>

            {card.tengo ? (
              <div className="rounded-xl border border-[#22c55e]/35 bg-[#22c55e]/[0.06] dark:bg-[#22c55e]/[0.09] p-4 space-y-3">
                <div className="space-y-2">
                  <span className="block text-xs font-bold text-[#166534] dark:text-[#4ade80]">
                    Vista de mi tarjeta física
                  </span>
                  <ConditionBar estado={card.estado} />
                </div>

                {/* Single 3D Flip Card — shows front first, tap or use buttons to flip */}
                <div className="perspective-1200 relative w-full">
                  {hasAnyPhysicalPhoto && (
                    <button
                      type="button"
                      onClick={(e) => {
                        e.stopPropagation();
                        onOpenViewer({
                          title: card.titulo,
                          front: photos?.front,
                          back: photos?.back,
                          initialBack: flipped,
                        });
                      }}
                      aria-label="Ampliar foto"
                      className="absolute right-2.5 top-2.5 z-10 flex h-9 w-9 items-center justify-center rounded-full bg-black/60 text-white hover:bg-black/80"
                    >
                      <Search className="h-4 w-4" />
                    </button>
                  )}

                  <div
                    role="button"
                    tabIndex={0}
                    aria-label={flipped ? 'Mostrar frente de la tarjeta' : 'Mostrar reverso de la tarjeta'}
                    onClick={() => setFlipped((f) => !f)}
                    onKeyDown={(e) => {
                      if (e.key === 'Enter' || e.key === ' ') {
                        e.preventDefault();
                        setFlipped((f) => !f);
                      }
                    }}
                    className="preserve-3d relative w-full aspect-[856/540] cursor-pointer transition-transform duration-500 ease-out"
                    style={{ transform: flipped ? 'rotateY(180deg)' : 'rotateY(0deg)' }}
                  >
                    {/* Front face */}
                    <div className="backface-hidden absolute inset-0 overflow-hidden rounded-xl border border-[#e2e8f0] dark:border-[#2a2a2a] bg-white dark:bg-[#1a1a1a] flex items-center justify-center">
                      {photos?.front ? (
                        <img
                          src={photos.front}
                          alt={`${card.titulo} frente`}
                          referrerPolicy="no-referrer"
                          className="h-full w-full object-cover"
                        />
                      ) : (
                        <span className="text-xs font-medium text-[#64748b] dark:text-[#a0a0a0]">
                          Frente — sin foto
                        </span>
                      )}
                    </div>

                    {/* Back face */}
                    <div
                      className="backface-hidden absolute inset-0 overflow-hidden rounded-xl border border-[#e2e8f0] dark:border-[#2a2a2a] bg-white dark:bg-[#1a1a1a] flex items-center justify-center"
                      style={{ transform: 'rotateY(180deg)' }}
                    >
                      {photos?.back ? (
                        <img
                          src={photos.back}
                          alt={`${card.titulo} reverso`}
                          referrerPolicy="no-referrer"
                          className="h-full w-full object-cover"
                        />
                      ) : (
                        <span className="text-xs font-medium text-[#64748b] dark:text-[#a0a0a0]">
                          Reverso — sin foto
                        </span>
                      )}
                    </div>
                  </div>
                </div>

                <p className="text-center text-[11px] text-[#64748b] dark:text-[#a0a0a0]">
                  Toca la tarjeta para voltearla
                </p>

                <div className="grid grid-cols-2 gap-2">
                  <button
                    type="button"
                    onClick={() => setFlipped(false)}
                    className={`min-h-[40px] rounded-lg border text-xs font-semibold transition-colors ${
                      !flipped
                        ? 'border-[#0052cc] bg-[#0052cc] dark:border-[#1e3a5f] dark:bg-[#0a1628] text-white'
                        : 'border-[#e2e8f0] dark:border-[#2a2a2a] bg-white dark:bg-[#141414] text-[#1e293b] dark:text-[#f0f0f0]'
                    }`}
                  >
                    Frente
                  </button>
                  <button
                    type="button"
                    onClick={() => setFlipped(true)}
                    className={`min-h-[40px] rounded-lg border text-xs font-semibold transition-colors ${
                      flipped
                        ? 'border-[#0052cc] bg-[#0052cc] dark:border-[#1e3a5f] dark:bg-[#0a1628] text-white'
                        : 'border-[#e2e8f0] dark:border-[#2a2a2a] bg-white dark:bg-[#141414] text-[#1e293b] dark:text-[#f0f0f0]'
                    }`}
                  >
                    Reverso
                  </button>
                </div>

                <div className="flex items-center justify-between border-t border-[#22c55e]/20 pt-2.5 text-xs">
                  <span className="font-semibold text-[#64748b] dark:text-[#a0a0a0]">N° Serie</span>
                  <span className="font-semibold tabular-nums">
                    {card.numSerie || 'Sin registrar'}
                  </span>
                </div>

                <div className="space-y-2 pt-1">
                  <button
                    type="button"
                    onClick={() => onEditPhysical(photos)}
                    className="flex min-h-[46px] w-full items-center justify-center gap-2 rounded-xl border border-[#0052cc]/40 bg-white dark:bg-[#141414] text-sm font-semibold text-[#0052cc] dark:text-[#3b82f6] hover:bg-[#dbeafe]/30 dark:hover:bg-[#1a2a4a]/40"
                  >
                    <Camera className="h-4 w-4" />
                    Editar Fotos Físicas
                  </button>

                  <button
                    type="button"
                    onClick={onAddDuplicate}
                    className="flex min-h-[46px] w-full items-center justify-center gap-2 rounded-xl border border-[#b45309]/40 bg-white dark:bg-[#141414] text-sm font-semibold text-[#b45309] dark:text-[#fbbf24] hover:bg-[#f59e0b]/10"
                  >
                    <Repeat className="h-4 w-4" />
                    {card.repetidas > 0
                      ? `Agregar duplicado (tienes ${card.repetidas})`
                      : 'Agregar duplicado'}
                  </button>

                  <button
                    type="button"
                    onClick={() => setConfirmRemove(true)}
                    className="flex min-h-[44px] w-full items-center justify-center gap-2 rounded-xl border border-[#e2e8f0] dark:border-[#2a2a2a] bg-white dark:bg-[#141414] text-xs font-semibold text-[#64748b] dark:text-[#a0a0a0] hover:bg-[#f1f5f9] dark:hover:bg-[#1a1a1a]"
                  >
                    <RotateCcw className="h-4 w-4" />
                    Quitar de Mis Tarjetas
                  </button>
                </div>
              </div>
            ) : (
              <div className="space-y-3 rounded-xl border border-dashed border-[#cbd5e1] dark:border-[#3a3a3a] bg-white dark:bg-[#141414] p-4 text-center">
                <div className="mx-auto flex h-11 w-11 items-center justify-center rounded-full bg-[#f1f5f9] dark:bg-[#1a1a1a] text-[#64748b]">
                  <Lock className="h-5 w-5" />
                </div>
                <p className="text-xs leading-relaxed text-[#64748b] dark:text-[#a0a0a0]">
                  No tienes esta tarjeta. Márcala como conseguida para agregar tus fotos físicas.
                </p>
                <button
                  type="button"
                  disabled={marking}
                  onClick={handleMarkAsObtained}
                  className="flex min-h-[48px] w-full items-center justify-center gap-2 rounded-xl bg-[#16a34a] text-sm font-bold text-white shadow-sm hover:bg-[#15803d] disabled:opacity-60"
                >
                  <Check className="h-5 w-5 stroke-[2.5]" />
                  Marcar como Conseguida
                </button>
              </div>
            )}
          </section>

          <div className="grid grid-cols-2 gap-3 pt-1">
            <button
              type="button"
              onClick={onEditCatalog}
              className="flex min-h-[46px] items-center justify-center gap-2 rounded-xl border border-[#e2e8f0] dark:border-[#2a2a2a] bg-white dark:bg-[#141414] text-sm font-semibold hover:bg-[#f1f5f9] dark:hover:bg-[#1a1a1a]"
            >
              <Edit3 className="h-4 w-4" />
              Editar ficha
            </button>
            <button
              type="button"
              onClick={() => setConfirmDelete(true)}
              className="flex min-h-[46px] items-center justify-center gap-2 rounded-xl border border-[#ef4444]/40 bg-white dark:bg-[#141414] text-sm font-semibold text-[#ef4444] hover:bg-[#ef4444]/5"
            >
              <Trash2 className="h-4 w-4" />
              Eliminar
            </button>
          </div>
        </div>
      </div>

      {/* Unlock celebration overlay */}
      {celebrating && (
        <div
          className={`fixed inset-0 z-50 flex items-center justify-center bg-black/55 backdrop-blur-xs ${
            celebrating === 'out' ? 'animate-fade-out' : ''
          }`}
        >
          <div className="animate-pop-in flex flex-col items-center gap-4 text-center">
            <div className="flex h-24 w-24 items-center justify-center rounded-full bg-[#22c55e] text-white shadow-2xl ring-8 ring-[#22c55e]/30">
              <Check className="h-12 w-12 stroke-[3]" />
            </div>
            <p className="text-xl font-bold text-white drop-shadow">¡Tarjeta conseguida!</p>
          </div>
        </div>
      )}

      {confirmRemove && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/55 p-4">
          <div className="w-full max-w-sm rounded-2xl bg-white dark:bg-[#141414] p-5 text-[#1e293b] dark:text-[#f0f0f0] shadow-xl">
            <h3 className="text-base font-bold">Quitar de Mis Tarjetas</h3>
            <p className="mt-2 text-sm text-[#64748b] dark:text-[#a0a0a0]">
              ¿Quitar «{card.titulo}» de tu colección? Seguirá en el catálogo.
            </p>
            <div className="mt-5 flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setConfirmRemove(false)}
                className="min-h-[42px] rounded-lg px-4 text-sm font-semibold text-[#64748b] dark:text-[#a0a0a0]"
              >
                Cancelar
              </button>
              <button
                type="button"
                onClick={async () => {
                  setConfirmRemove(false);
                  await onRemoveObtained();
                }}
                className="min-h-[42px] rounded-lg bg-[#0052cc] px-4 text-sm font-semibold text-white"
              >
                Quitar
              </button>
            </div>
          </div>
        </div>
      )}

      {confirmDelete && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/55 p-4">
          <div className="w-full max-w-sm rounded-2xl bg-white dark:bg-[#141414] p-5 text-[#1e293b] dark:text-[#f0f0f0] shadow-xl">
            <h3 className="text-base font-bold">Eliminar tarjeta</h3>
            <p className="mt-2 text-sm text-[#64748b] dark:text-[#a0a0a0]">
              ¿Seguro que quieres borrar «{card.titulo}» y sus fotos? Esto no se puede deshacer.
            </p>
            <div className="mt-5 flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setConfirmDelete(false)}
                className="min-h-[42px] rounded-lg px-4 text-sm font-semibold text-[#64748b] dark:text-[#a0a0a0]"
              >
                Cancelar
              </button>
              <button
                type="button"
                onClick={() => {
                  setConfirmDelete(false);
                  onDelete();
                }}
                className="min-h-[42px] rounded-lg bg-[#ef4444] px-4 text-sm font-semibold text-white hover:bg-[#dc2626]"
              >
                Eliminar
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
