import { ArrowLeft } from 'lucide-react';
import { BipCard, CATEGORIES } from '../lib/types';
import { compareDateTuples, dateSortTuple } from '../lib/helpers';

interface StatsModalProps {
  catalog: BipCard[];
  onClose: () => void;
}

export function StatsModal({ catalog, onClose }: StatsModalProps) {
  const total = catalog.length;
  const owned = catalog.filter((t) => t.tengo).length;
  const pending = total - owned;
  const pct = total > 0 ? Math.round((owned / total) * 100) : 0;

  const latest = catalog
    .filter((t) => t.tengo && t.fecha)
    .sort((a, b) => compareDateTuples(dateSortTuple(b.fecha), dateSortTuple(a.fecha)))[0];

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
        <h2 className="px-2 text-base font-bold">Estadísticas</h2>
      </header>

      <div className="flex-1 overflow-y-auto pb-safe">
        <div className="mx-auto max-w-2xl space-y-5 p-4">
          <div className="grid grid-cols-2 sm:grid-cols-4 gap-3">
            <StatTile label="Conseguidas" value={owned} color="#22c55e" />
            <StatTile label="Pendientes" value={pending} color="#64748b" />
            <StatTile label="Total catálogo" value={total} color="#3b82f6" />
            <StatTile label="Completado" value={`${pct}%`} color="#f59e0b" />
          </div>

          <section className="rounded-xl border border-[#e2e8f0] dark:border-[#2a2a2a] bg-white dark:bg-[#141414] p-4">
            <h3 className="mb-4 text-xs font-bold uppercase tracking-wide text-[#64748b] dark:text-[#a0a0a0]">
              Por categoría
            </h3>
            <div className="space-y-3">
              {CATEGORIES.map((cat) => {
                const catTotal = catalog.filter((t) => t.tipo === cat.key).length;
                const catOwned = catalog.filter((t) => t.tipo === cat.key && t.tengo).length;
                const p = catTotal > 0 ? Math.round((catOwned / catTotal) * 100) : 0;
                return (
                  <div key={cat.key} className="flex items-center gap-3">
                    <span
                      className="w-28 shrink-0 truncate rounded-full px-2.5 py-0.5 text-center text-[11px] font-bold text-white"
                      style={{ backgroundColor: cat.color }}
                    >
                      {cat.label}
                    </span>
                    <div className="h-2.5 flex-1 overflow-hidden rounded-full bg-[#f1f5f9] dark:bg-[#1a1a1a]">
                      <div
                        className="h-full rounded-full transition-all"
                        style={{ width: `${p}%`, backgroundColor: cat.color }}
                      />
                    </div>
                    <span className="w-12 text-right text-xs font-bold tabular-nums">
                      {catOwned}/{catTotal}
                    </span>
                  </div>
                );
              })}
            </div>
          </section>

          <section className="rounded-xl border border-[#e2e8f0] dark:border-[#2a2a2a] bg-white dark:bg-[#141414] p-4">
            <h3 className="text-xs font-bold uppercase tracking-wide text-[#64748b] dark:text-[#a0a0a0]">
              Última conseguida
            </h3>
            <p className="mt-1.5 text-sm font-semibold">{latest ? latest.titulo : '—'}</p>
          </section>
        </div>
      </div>
    </div>
  );
}

function StatTile({ label, value, color }: { label: string; value: number | string; color: string }) {
  return (
    <div className="rounded-xl border border-[#e2e8f0] dark:border-[#2a2a2a] bg-white dark:bg-[#141414] p-4 text-center">
      <div className="text-2xl font-bold tabular-nums" style={{ color }}>
        {value}
      </div>
      <div className="mt-1 text-xs font-medium text-[#64748b] dark:text-[#a0a0a0]">{label}</div>
    </div>
  );
}
