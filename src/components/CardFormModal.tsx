import { useRef, useState } from 'react';
import { ArrowLeft, Camera, ImagePlus, Tag, Trash2 } from 'lucide-react';
import {
  BipCard,
  CardCategory,
  CATEGORIES,
  FRANJA_COLORES,
  MONTH_NAMES,
} from '../lib/types';
import {
  buildDate,
  calculateShift,
  checkDescription,
  franjaDe,
  parseDateParts,
  ShiftPlan,
} from '../lib/helpers';
import { CardMedia } from './CardThumbnail';
import { PhotoCropper } from './PhotoCropper';
import { BgTrimModal } from './BgTrimModal';

interface CardFormModalProps {
  existing: BipCard | null;
  catalog: BipCard[];
  onClose: () => void;
  onSave: (card: BipCard, shifts: { card: BipCard; delta: number }[]) => void;
}

export function CardFormModal({ existing, catalog, onClose, onSave }: CardFormModalProps) {
  const parts = parseDateParts(existing?.fecha);
  const initialBanner = existing ? franjaDe(existing) : null;

  const [titulo, setTitulo] = useState(existing?.titulo || '');
  const [anio, setAnio] = useState(parts ? String(parts.y) : '');
  const [mes, setMes] = useState(parts?.m ? String(parts.m).padStart(2, '0') : '');
  const [dia, setDia] = useState(parts?.d ? String(parts.d).padStart(2, '0') : '');
  const [nroOrden, setNroOrden] = useState(
    typeof existing?.nroOrden === 'number' ? String(existing.nroOrden) : ''
  );
  const [tipo, setTipo] = useState<CardCategory>(existing?.tipo || 'Marca');
  const [descripcion, setDescripcion] = useState(existing?.descripcion || '');
  const [franjaTexto, setFranjaTexto] = useState(initialBanner?.texto || '');
  const [franjaColor, setFranjaColor] = useState(initialBanner?.color || FRANJA_COLORES[0].hex);
  const [showFranja, setShowFranja] = useState(false);

  const [imgBase64, setImgBase64] = useState<string | null>(existing?.imgBase64 || null);
  const [trimSrc, setTrimSrc] = useState<string | null>(null);
  const [cropSrc, setCropSrc] = useState<string | null>(null);

  const [formError, setFormError] = useState<string | null>(null);
  const [descWarnings, setDescWarnings] = useState<string[] | null>(null);
  const [shiftPlan, setShiftPlan] = useState<ShiftPlan | null>(null);

  const galleryRef = useRef<HTMLInputElement | null>(null);
  const cameraRef = useRef<HTMLInputElement | null>(null);

  const onFilePicked = (file?: File) => {
    if (!file) return;
    const reader = new FileReader();
    reader.onload = () => {
      if (typeof reader.result === 'string') {
        setTrimSrc(reader.result);
      }
    };
    reader.readAsDataURL(file);
  };

  const commit = (shifts: { card: BipCard; delta: number }[]) => {
    const fecha = buildDate(anio, mes, dia);
    const parsedNro = nroOrden.trim() ? Number(nroOrden.trim()) : undefined;
    const obj: BipCard = {
      ...(existing || {
        id: Date.now().toString(),
        tengo: false,
        numSerie: '',
        repetidas: 0,
      }),
      titulo: titulo.trim(),
      fecha,
      tipo,
      descripcion,
      noComercializada: false,
      retirada: false,
      franjaTexto: franjaTexto.trim(),
      franjaColor: franjaTexto.trim() ? franjaColor : '',
      imgBase64,
    };
    if (parsedNro && Number.isInteger(parsedNro) && parsedNro >= 1) {
      obj.nroOrden = parsedNro;
    } else {
      delete obj.nroOrden;
    }
    onSave(obj, shifts);
  };

  const checkShiftOrCommit = () => {
    const parsedNro = nroOrden.trim() ? Number(nroOrden.trim()) : undefined;
    if (parsedNro && Number.isInteger(parsedNro) && parsedNro >= 1) {
      const plan = calculateShift(parsedNro, existing?.id || null, catalog);
      if (plan) {
        setShiftPlan(plan);
        return;
      }
    }
    commit([]);
  };

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    setFormError(null);
    if (!titulo.trim()) {
      setFormError('Por favor ingresa el nombre de la tarjeta.');
      return;
    }
    if (!anio.trim() || Number(anio) < 1990 || Number(anio) > 2100) {
      setFormError('Por favor ingresa al menos el año de lanzamiento.');
      return;
    }
    if (nroOrden.trim()) {
      const n = Number(nroOrden.trim());
      if (!Number.isInteger(n) || n < 1) {
        setFormError('El N° de orden debe ser un número entero desde 1.');
        return;
      }
    }
    const warnings = checkDescription(descripcion, existing?.id || null, catalog);
    if (warnings.length) {
      setDescWarnings(warnings);
      return;
    }
    checkShiftOrCommit();
  };

  return (
    <div className="fixed inset-0 z-40 flex flex-col bg-[#f8fafc] dark:bg-[#0a0a0a] text-[#1e293b] dark:text-[#f0f0f0]">
      <header className="flex h-14 shrink-0 items-center bg-[#0052cc] dark:bg-[#0a1628] px-2 text-white pt-safe">
        <button
          type="button"
          onClick={onClose}
          aria-label="Volver"
          className="flex h-11 w-11 items-center justify-center rounded-lg hover:bg-white/10"
        >
          <ArrowLeft className="h-5 w-5" />
        </button>
        <h2 className="px-2 text-base font-bold">
          {existing ? 'Editar tarjeta' : 'Nueva tarjeta'}
        </h2>
      </header>

      <form onSubmit={handleSubmit} className="flex-1 overflow-y-auto pb-safe">
        <div className="mx-auto max-w-2xl space-y-4 p-4">
          {formError && (
            <div className="rounded-lg border border-[#ef4444]/40 bg-[#ef4444]/10 px-3 py-2 text-xs font-semibold text-[#ef4444]">
              {formError}
            </div>
          )}

          <div className="space-y-1">
            <label className="block text-xs font-semibold text-[#64748b] dark:text-[#a0a0a0]">
              Nombre de la tarjeta
            </label>
            <input
              type="text"
              value={titulo}
              onChange={(e) => setTitulo(e.target.value)}
              placeholder="Ej: bip! McDonald's"
              className="w-full min-h-[44px] rounded-lg border border-[#e2e8f0] dark:border-[#2a2a2a] bg-white dark:bg-[#141414] px-3 text-sm outline-none focus:border-[#0052cc] dark:focus:border-[#3b82f6]"
            />
          </div>

          <div className="space-y-1">
            <label className="block text-xs font-semibold text-[#64748b] dark:text-[#a0a0a0]">
              Fecha de lanzamiento
            </label>
            <div className="grid grid-cols-3 gap-2">
              <select
                value={anio}
                onChange={(e) => setAnio(e.target.value)}
                aria-label="Año"
                className="min-h-[44px] rounded-lg border border-[#e2e8f0] dark:border-[#2a2a2a] bg-white dark:bg-[#141414] px-2 text-sm tabular-nums outline-none focus:border-[#0052cc]"
              >
                <option value="">Año</option>
                {Array.from(
                  { length: new Date().getFullYear() + 1 - 2000 + 1 },
                  (_, i) => String(new Date().getFullYear() + 1 - i)
                ).map((y) => (
                  <option key={y} value={y}>
                    {y}
                  </option>
                ))}
              </select>
              <select
                value={mes}
                onChange={(e) => {
                  setMes(e.target.value);
                  if (!e.target.value) setDia('');
                }}
                className="min-h-[44px] rounded-lg border border-[#e2e8f0] dark:border-[#2a2a2a] bg-white dark:bg-[#141414] px-2 text-sm outline-none focus:border-[#0052cc]"
              >
                <option value="">Mes (no sé)</option>
                {MONTH_NAMES.slice(1).map((m, idx) => (
                  <option key={m} value={String(idx + 1).padStart(2, '0')}>
                    {m}
                  </option>
                ))}
              </select>
              <select
                value={dia}
                disabled={!mes}
                onChange={(e) => setDia(e.target.value)}
                className="min-h-[44px] rounded-lg border border-[#e2e8f0] dark:border-[#2a2a2a] bg-white dark:bg-[#141414] px-2 text-sm outline-none focus:border-[#0052cc] disabled:opacity-45"
              >
                <option value="">Día (no sé)</option>
                {Array.from({ length: 31 }, (_, i) => i + 1).map((d) => (
                  <option key={d} value={String(d).padStart(2, '0')}>
                    {d}
                  </option>
                ))}
              </select>
            </div>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div className="space-y-1">
              <label className="block text-xs font-semibold text-[#64748b] dark:text-[#a0a0a0]">
                N° de orden (opcional)
              </label>
              <input
                type="number"
                inputMode="numeric"
                min={1}
                step={1}
                value={nroOrden}
                onChange={(e) => setNroOrden(e.target.value)}
                placeholder="Ej: 15"
                className="w-full min-h-[44px] rounded-lg border border-[#e2e8f0] dark:border-[#2a2a2a] bg-white dark:bg-[#141414] px-3 text-sm tabular-nums outline-none focus:border-[#0052cc]"
              />
            </div>

            <div className="space-y-1">
              <label className="block text-xs font-semibold text-[#64748b] dark:text-[#a0a0a0]">
                Categoría
              </label>
              <select
                value={tipo}
                onChange={(e) => setTipo(e.target.value as CardCategory)}
                className="w-full min-h-[44px] rounded-lg border border-[#e2e8f0] dark:border-[#2a2a2a] bg-white dark:bg-[#141414] px-3 text-sm outline-none focus:border-[#0052cc]"
              >
                {CATEGORIES.map((c) => (
                  <option key={c.key} value={c.key}>
                    {c.label}
                  </option>
                ))}
              </select>
            </div>
          </div>

          <div className="flex items-center justify-between rounded-xl border border-[#e2e8f0] dark:border-[#2a2a2a] bg-white dark:bg-[#141414] px-3.5 py-3">
            <div className="flex items-center gap-2 min-w-0">
              <Tag className="h-4 w-4 shrink-0 text-[#64748b] dark:text-[#a0a0a0]" />
              {franjaTexto.trim() ? (
                <span
                  className="truncate rounded px-2 py-0.5 text-[11px] font-bold text-white uppercase"
                  style={{ backgroundColor: franjaColor }}
                >
                  {franjaTexto}
                </span>
              ) : (
                <span className="text-xs text-[#64748b] dark:text-[#a0a0a0]">
                  Sin franja en la miniatura
                </span>
              )}
            </div>
            <button
              type="button"
              onClick={() => setShowFranja(true)}
              className="min-h-[38px] rounded-lg px-3 text-xs font-semibold text-[#0052cc] dark:text-[#3b82f6] whitespace-nowrap shrink-0"
            >
              {franjaTexto.trim() ? 'Editar' : 'Agregar franja'}
            </button>
          </div>

          <div className="space-y-1">
            <label className="block text-xs font-semibold text-[#64748b] dark:text-[#a0a0a0]">
              Descripción
            </label>
            <textarea
              rows={3}
              value={descripcion}
              onChange={(e) => setDescripcion(e.target.value)}
              placeholder="Descripción de la edición..."
              className="w-full rounded-lg border border-[#e2e8f0] dark:border-[#2a2a2a] bg-white dark:bg-[#141414] px-3 py-2.5 text-sm outline-none focus:border-[#0052cc]"
            />
          </div>

          <div className="space-y-2">
            <label className="block text-xs font-semibold text-[#64748b] dark:text-[#a0a0a0]">
              Imagen del catálogo
            </label>
            <CardMedia
              src={imgBase64}
              alt={titulo || 'Vista previa'}
              bannerText={franjaTexto.trim() || null}
              bannerColor={franjaColor}
            />
            <input
              ref={galleryRef}
              type="file"
              accept="image/*"
              className="hidden"
              onChange={(e) => {
                onFilePicked(e.target.files?.[0]);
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
                onFilePicked(e.target.files?.[0]);
                e.target.value = '';
              }}
            />
            <div className="flex gap-2">
              <button
                type="button"
                onClick={() => galleryRef.current?.click()}
                className="flex flex-1 min-h-[44px] items-center justify-center gap-2 rounded-lg border border-[#e2e8f0] dark:border-[#2a2a2a] bg-white dark:bg-[#141414] text-xs font-semibold"
              >
                <ImagePlus className="h-4 w-4" />
                Galería
              </button>
              <button
                type="button"
                onClick={() => cameraRef.current?.click()}
                className="flex flex-1 min-h-[44px] items-center justify-center gap-2 rounded-lg border border-[#e2e8f0] dark:border-[#2a2a2a] bg-white dark:bg-[#141414] text-xs font-semibold"
              >
                <Camera className="h-4 w-4" />
                Cámara
              </button>
              {imgBase64 && (
                <button
                  type="button"
                  aria-label="Quitar foto"
                  onClick={() => setImgBase64(null)}
                  className="flex h-[44px] w-[44px] items-center justify-center rounded-lg border border-[#ef4444]/40 text-[#ef4444]"
                >
                  <Trash2 className="h-4 w-4" />
                </button>
              )}
            </div>
          </div>

          <button
            type="submit"
            className="mt-2 w-full min-h-[48px] rounded-xl bg-[#0052cc] dark:bg-[#3b82f6] text-sm font-bold text-white hover:opacity-95"
          >
            Guardar en Catálogo
          </button>
        </div>
      </form>

      {trimSrc && (
        <BgTrimModal
          src={trimSrc}
          onCancel={() => setTrimSrc(null)}
          onUseOriginal={() => {
            const orig = trimSrc;
            setTrimSrc(null);
            setCropSrc(orig);
          }}
          onUseTrimmed={(trimmedDataUrl) => {
            setTrimSrc(null);
            setCropSrc(trimmedDataUrl);
          }}
        />
      )}

      {cropSrc && (
        <PhotoCropper
          src={cropSrc}
          fitMode="stretch"
          onCancel={() => setCropSrc(null)}
          onConfirm={(dataUrl) => {
            setImgBase64(dataUrl);
            setCropSrc(null);
          }}
        />
      )}

      {showFranja && (
        <FranjaDialog
          initialText={franjaTexto}
          initialColor={franjaColor}
          onClose={() => setShowFranja(false)}
          onRemove={() => {
            setFranjaTexto('');
            setShowFranja(false);
          }}
          onApply={(txt, col) => {
            setFranjaTexto(txt);
            setFranjaColor(col);
            setShowFranja(false);
          }}
        />
      )}

      {descWarnings && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/55 p-4">
          <div className="w-full max-w-sm rounded-2xl bg-white dark:bg-[#141414] p-5 shadow-xl">
            <h3 className="text-base font-bold">Revisión de la descripción</h3>
            <ul className="mt-2 space-y-1.5 text-xs text-[#64748b] dark:text-[#a0a0a0]">
              {descWarnings.map((w) => (
                <li key={w}>• {w}</li>
              ))}
            </ul>
            <div className="mt-5 flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setDescWarnings(null)}
                className="min-h-[40px] rounded-lg px-3 text-xs font-semibold text-[#64748b]"
              >
                Corregir
              </button>
              <button
                type="button"
                onClick={() => {
                  setDescWarnings(null);
                  checkShiftOrCommit();
                }}
                className="min-h-[40px] rounded-lg bg-[#0052cc] px-4 text-xs font-semibold text-white"
              >
                Guardar igual
              </button>
            </div>
          </div>
        </div>
      )}

      {shiftPlan && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/55 p-4">
          <div className="w-full max-w-sm rounded-2xl bg-white dark:bg-[#141414] p-5 shadow-xl">
            <h3 className="text-base font-bold">N° de orden ocupado</h3>
            <p className="mt-2 text-xs leading-relaxed text-[#64748b] dark:text-[#a0a0a0]">
              Ya existe «{shiftPlan.occupant.titulo}» con ese número. ¿Quieres correr{' '}
              {shiftPlan.movements.length} tarjeta(s) del N° {shiftPlan.from} al N° {shiftPlan.to}{' '}
              ({shiftPlan.direction === 'adelante' ? '+1' : '-1'})?
            </p>
            <div className="mt-5 flex flex-col gap-2">
              <button
                type="button"
                onClick={() => {
                  const moves = shiftPlan.movements;
                  setShiftPlan(null);
                  commit(moves);
                }}
                className="min-h-[42px] rounded-lg bg-[#0052cc] text-xs font-semibold text-white"
              >
                Sí, correr los números
              </button>
              <button
                type="button"
                onClick={() => {
                  setShiftPlan(null);
                  commit([]);
                }}
                className="min-h-[42px] rounded-lg border border-[#e2e8f0] dark:border-[#2a2a2a] text-xs font-semibold"
              >
                Dejar número repetido
              </button>
              <button
                type="button"
                onClick={() => setShiftPlan(null)}
                className="min-h-[38px] text-xs font-semibold text-[#64748b]"
              >
                Cancelar
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}

function FranjaDialog({
  initialText,
  initialColor,
  onClose,
  onRemove,
  onApply,
}: {
  initialText: string;
  initialColor: string;
  onClose: () => void;
  onRemove: () => void;
  onApply: (text: string, color: string) => void;
}) {
  const [text, setText] = useState(initialText);
  const [color, setColor] = useState(initialColor);

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/55 p-4">
      <div className="w-full max-w-sm rounded-2xl bg-white dark:bg-[#141414] p-5 shadow-xl space-y-3">
        <h3 className="text-base font-bold">Franja en la miniatura</h3>
        <input
          type="text"
          value={text}
          onChange={(e) => setText(e.target.value)}
          placeholder="Ej: SIN VENTA PÚBLICA"
          className="w-full min-h-[44px] rounded-lg border border-[#e2e8f0] dark:border-[#2a2a2a] bg-transparent px-3 text-sm outline-none focus:border-[#0052cc]"
        />
        <div className="flex gap-2">
          <button
            type="button"
            onClick={() => {
              setText('SIN VENTA PÚBLICA');
              setColor('#b8860b');
            }}
            className="rounded-lg bg-[#f1f5f9] dark:bg-[#1a1a1a] px-2.5 py-1.5 text-xs font-medium"
          >
            Sin venta
          </button>
          <button
            type="button"
            onClick={() => {
              setText('RETIRADA');
              setColor('#dc2626');
            }}
            className="rounded-lg bg-[#f1f5f9] dark:bg-[#1a1a1a] px-2.5 py-1.5 text-xs font-medium"
          >
            Retirada
          </button>
        </div>
        <div className="flex items-center justify-between pt-1">
          {FRANJA_COLORES.map((c) => (
            <button
              key={c.hex}
              type="button"
              aria-label={c.nombre}
              onClick={() => setColor(c.hex)}
              className={`h-8 w-8 rounded-full border-2 ${
                color.toLowerCase() === c.hex.toLowerCase()
                  ? 'border-[#1e293b] dark:border-white scale-110'
                  : 'border-transparent'
              }`}
              style={{ backgroundColor: c.hex }}
            />
          ))}
        </div>
        <div className="flex justify-end gap-2 pt-2">
          {initialText && (
            <button
              type="button"
              onClick={onRemove}
              className="min-h-[40px] px-3 text-xs font-semibold text-[#ef4444]"
            >
              Quitar
            </button>
          )}
          <button
            type="button"
            onClick={onClose}
            className="min-h-[40px] px-3 text-xs font-semibold text-[#64748b]"
          >
            Cancelar
          </button>
          <button
            type="button"
            onClick={() => {
              if (text.trim()) onApply(text.trim(), color);
            }}
            className="min-h-[40px] rounded-lg bg-[#0052cc] px-4 text-xs font-semibold text-white"
          >
            Aplicar
          </button>
        </div>
      </div>
    </div>
  );
}
