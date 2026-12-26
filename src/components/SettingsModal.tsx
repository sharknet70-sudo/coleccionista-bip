import { useRef, useState } from 'react';
import { ArrowLeft, Download, Hash, Play, Trash2, Upload } from 'lucide-react';
import { FontPreset } from '../lib/types';
import { PWAInstallButton } from './PWAUI';

interface SettingsModalProps {
  darkMode: boolean;
  fontPreset: FontPreset;
  soloColumns: 3 | 4;
  totalCards: number;
  photoCount: number;
  onClose: () => void;
  onToggleDark: (on: boolean) => void;
  onSetFont: (preset: FontPreset) => void;
  onSetSoloColumns: (cols: 3 | 4) => void;
  onNumberAll: () => void;
  onNumberMissing: () => void;
  onClearNumbers: () => void;
  onExportFull: () => void;
  onExportCatalog: () => void;
  onPickImportFile: (file: File) => void;
  onReplayIntro: () => void;
  onExportIntroHd: () => void;
}

export function SettingsModal({
  darkMode,
  fontPreset,
  soloColumns,
  totalCards,
  photoCount,
  onClose,
  onToggleDark,
  onSetFont,
  onSetSoloColumns,
  onNumberAll,
  onNumberMissing,
  onClearNumbers,
  onExportFull,
  onExportCatalog,
  onPickImportFile,
  onReplayIntro,
  onExportIntroHd,
}: SettingsModalProps) {
  const importRef = useRef<HTMLInputElement | null>(null);
  const [confirmClear, setConfirmClear] = useState(false);
  const [showNumberChoice, setShowNumberChoice] = useState(false);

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
        <h2 className="px-2 text-base font-bold">Configuración</h2>
      </header>

      <div className="flex-1 overflow-y-auto pb-safe">
        <div className="mx-auto max-w-2xl space-y-5 p-4">
          {/* Install PWA directly */}
          <PWAInstallButton />

          <section className="space-y-3">
            <h3 className="text-xs font-bold uppercase tracking-wide text-[#64748b] dark:text-[#a0a0a0]">
              Apariencia
            </h3>

            <label className="flex items-center justify-between rounded-xl border border-[#e2e8f0] dark:border-[#2a2a2a] bg-white dark:bg-[#141414] px-4 py-3 cursor-pointer">
              <div>
                <span className="block text-sm font-bold">Modo oscuro</span>
                <span className="text-xs text-[#64748b] dark:text-[#a0a0a0]">
                  Cambia a tema oscuro
                </span>
              </div>
              <input
                type="checkbox"
                checked={darkMode}
                onChange={(e) => onToggleDark(e.target.checked)}
                className="h-5 w-5 accent-[#0052cc]"
              />
            </label>

            <div className="rounded-xl border border-[#e2e8f0] dark:border-[#2a2a2a] bg-white dark:bg-[#141414] p-4 space-y-2">
              <span className="block text-sm font-bold">Tamaño de fuente</span>
              <div className="grid grid-cols-3 gap-2">
                {(
                  [
                    ['small', 'Pequeña'],
                    ['normal', 'Normal'],
                    ['large', 'Grande'],
                  ] as [FontPreset, string][]
                ).map(([key, label]) => (
                  <button
                    key={key}
                    type="button"
                    onClick={() => onSetFont(key)}
                    className={`min-h-[42px] rounded-lg border text-xs font-semibold transition-colors ${
                      fontPreset === key
                        ? 'border-[#0052cc] bg-[#0052cc] text-white'
                        : 'border-[#e2e8f0] dark:border-[#2a2a2a] text-[#1e293b] dark:text-[#f0f0f0]'
                    }`}
                  >
                    {label}
                  </button>
                ))}
              </div>
            </div>

            <div className="rounded-xl border border-[#e2e8f0] dark:border-[#2a2a2a] bg-white dark:bg-[#141414] p-4 space-y-2">
              <span className="block text-sm font-bold">Columnas — Modo solo tarjetas</span>
              <p className="text-xs text-[#64748b] dark:text-[#a0a0a0]">
                Al ver la colección en pantalla horizontal
              </p>
              <div className="grid grid-cols-2 gap-2">
                {([3, 4] as const).map((cols) => (
                  <button
                    key={cols}
                    type="button"
                    onClick={() => onSetSoloColumns(cols)}
                    className={`min-h-[42px] rounded-lg border text-xs font-semibold transition-colors ${
                      soloColumns === cols
                        ? 'border-[#0052cc] bg-[#0052cc] text-white'
                        : 'border-[#e2e8f0] dark:border-[#2a2a2a] text-[#1e293b] dark:text-[#f0f0f0]'
                    }`}
                  >
                    {cols} columnas
                  </button>
                ))}
              </div>
            </div>

            <button
              type="button"
              onClick={onReplayIntro}
              className="flex min-h-[46px] w-full items-center justify-center gap-2 rounded-xl border border-[#e2e8f0] dark:border-[#2a2a2a] bg-white dark:bg-[#141414] text-sm font-semibold hover:bg-[#f1f5f9] dark:hover:bg-[#1a1a1a]"
            >
              <Play className="h-4 w-4" />
              Ver intro de bienvenida
            </button>
            <button
              type="button"
              onClick={onExportIntroHd}
              className="flex min-h-[42px] w-full items-center justify-center gap-2 rounded-xl border border-dashed border-[#0052cc]/45 dark:border-[#3b82f6]/50 bg-[#0052cc]/5 dark:bg-[#3b82f6]/10 text-xs font-semibold text-[#0052cc] dark:text-[#60a5fa] hover:bg-[#0052cc]/10"
            >
              <Download className="h-3.5 w-3.5" />
              Exportar tarjetas HD para video intro (.json)
            </button>
          </section>

          <section className="space-y-2.5">
            <h3 className="text-xs font-bold uppercase tracking-wide text-[#64748b] dark:text-[#a0a0a0]">
              Numeración
            </h3>
            <button
              type="button"
              onClick={() => setShowNumberChoice(true)}
              className="flex min-h-[46px] w-full items-center justify-center gap-2 rounded-xl border border-[#e2e8f0] dark:border-[#2a2a2a] bg-white dark:bg-[#141414] text-sm font-semibold hover:bg-[#f1f5f9] dark:hover:bg-[#1a1a1a]"
            >
              <Hash className="h-4 w-4" />
              Numerar por fecha
            </button>
            <button
              type="button"
              onClick={() => setConfirmClear(true)}
              className="flex min-h-[46px] w-full items-center justify-center gap-2 rounded-xl border border-[#e2e8f0] dark:border-[#2a2a2a] bg-white dark:bg-[#141414] text-sm font-semibold text-[#ef4444] hover:bg-[#ef4444]/5"
            >
              <Trash2 className="h-4 w-4" />
              Quitar todos los números
            </button>
          </section>

          <section className="space-y-2.5">
            <h3 className="text-xs font-bold uppercase tracking-wide text-[#64748b] dark:text-[#a0a0a0]">
              Mis datos ({totalCards} tarjetas · {photoCount} con fotos)
            </h3>
            <button
              type="button"
              onClick={onExportFull}
              className="flex min-h-[46px] w-full items-center justify-center gap-2 rounded-xl bg-[#0052cc] dark:bg-[#3b82f6] text-sm font-semibold text-white hover:opacity-95"
            >
              <Download className="h-4 w-4" />
              Exportar colección (hacer respaldo)
            </button>
            <button
              type="button"
              onClick={() => importRef.current?.click()}
              className="flex min-h-[46px] w-full items-center justify-center gap-2 rounded-xl border border-[#e2e8f0] dark:border-[#2a2a2a] bg-white dark:bg-[#141414] text-sm font-semibold hover:bg-[#f1f5f9] dark:hover:bg-[#1a1a1a]"
            >
              <Upload className="h-4 w-4" />
              Importar colección (cargar respaldo .json)
            </button>
            <input
              ref={importRef}
              type="file"
              accept=".json,application/json"
              className="hidden"
              onChange={(e) => {
                const file = e.target.files?.[0];
                if (file) onPickImportFile(file);
                e.target.value = '';
              }}
            />
            <button
              type="button"
              onClick={onExportCatalog}
              className="flex min-h-[46px] w-full items-center justify-center gap-2 rounded-xl border border-[#e2e8f0] dark:border-[#2a2a2a] bg-white dark:bg-[#141414] text-sm font-semibold hover:bg-[#f1f5f9] dark:hover:bg-[#1a1a1a]"
            >
              <Download className="h-4 w-4" />
              Compartir solo el catálogo
            </button>
            <p className="text-xs leading-relaxed text-[#64748b] dark:text-[#a0a0a0]">
              Compatible con tus respaldos .json anteriores. Tus tarjetas y fotos quedan guardadas localmente en este dispositivo y también funcionan sin conexión.
            </p>
          </section>
        </div>
      </div>

      {showNumberChoice && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/55 p-4">
          <div className="w-full max-w-sm rounded-2xl bg-white dark:bg-[#141414] p-5 shadow-xl">
            <h3 className="text-base font-bold">Numerar por fecha</h3>
            <p className="mt-2 text-xs text-[#64748b] dark:text-[#a0a0a0]">
              ¿Quieres asignar número solo a las tarjetas que aún no tienen o renumerar todo desde cero?
            </p>
            <div className="mt-4 flex flex-col gap-2">
              <button
                type="button"
                onClick={() => {
                  setShowNumberChoice(false);
                  onNumberMissing();
                }}
                className="min-h-[42px] rounded-lg bg-[#0052cc] text-xs font-semibold text-white"
              >
                Solo las que no tienen número
              </button>
              <button
                type="button"
                onClick={() => {
                  setShowNumberChoice(false);
                  onNumberAll();
                }}
                className="min-h-[42px] rounded-lg border border-[#e2e8f0] dark:border-[#2a2a2a] text-xs font-semibold"
              >
                Numerar todo desde 1
              </button>
              <button
                type="button"
                onClick={() => setShowNumberChoice(false)}
                className="min-h-[38px] text-xs font-semibold text-[#64748b]"
              >
                Cancelar
              </button>
            </div>
          </div>
        </div>
      )}

      {confirmClear && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/55 p-4">
          <div className="w-full max-w-sm rounded-2xl bg-white dark:bg-[#141414] p-5 shadow-xl">
            <h3 className="text-base font-bold">Quitar todos los números</h3>
            <p className="mt-2 text-xs text-[#64748b] dark:text-[#a0a0a0]">
              Las tarjetas no se borrarán; solo perderán su N° de orden. Esta acción no se puede deshacer.
            </p>
            <div className="mt-5 flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setConfirmClear(false)}
                className="min-h-[40px] px-3 text-xs font-semibold text-[#64748b]"
              >
                Cancelar
              </button>
              <button
                type="button"
                onClick={() => {
                  setConfirmClear(false);
                  onClearNumbers();
                }}
                className="min-h-[40px] rounded-lg bg-[#ef4444] px-4 text-xs font-semibold text-white"
              >
                Quitar
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
