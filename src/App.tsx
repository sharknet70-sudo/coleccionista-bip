import { useEffect, useMemo, useRef, useState } from 'react';
import {
  BarChart3,
  ChevronDown,
  ChevronRight,
  Image as ImageIcon,
  Plus,
  Search,
  Settings,
  Upload,
  X,
} from 'lucide-react';
import {
  AlbumTab,
  BipCard,
  CATEGORIES,
  FontPreset,
  ParsedBackup,
  PhysicalPhotos,
  SORT_OPTIONS,
  SortOrder,
} from './lib/types';
import {
  countPhotos,
  deleteCardAndPhotos,
  getAllCards,
  getPhotos,
  lsGet,
  lsSet,
  mergeData,
  putCard,
  putCardAndPhotos,
  putCards,
  replaceAllData,
} from './lib/db';
import {
  autoNumberAllByDate,
  autoNumberMissingByDate,
  compareByOrderNumber,
  compareDateTuples,
  dateSortTuple,
  yearOfDate,
} from './lib/helpers';
import { buildBackupBlob, downloadBlob, validateBackup } from './lib/backup';
import { CardGridItem } from './components/CardThumbnail';
import { DetailModal } from './components/DetailModal';
import { CardFormModal } from './components/CardFormModal';
import { PhysicalFormModal } from './components/PhysicalFormModal';
import { StatsModal } from './components/StatsModal';
import { SettingsModal } from './components/SettingsModal';
import { FlipViewer } from './components/FlipViewer';
import { OfflineBanner, PWAInstallButton } from './components/PWAUI';
import { SplashIntro } from './components/SplashIntro';

const TABS: { key: AlbumTab; icon: string; label: string }[] = [
  { key: 'catalogo', icon: '📋', label: 'Catálogo' },
  { key: 'coleccion', icon: '⭐', label: 'Mi Colección' },
  { key: 'conseguir', icon: '🎯', label: 'Por Conseguir' },
  { key: 'repetidas', icon: '🔁', label: 'Repetidas' },
];

export default function App() {
  const [cards, setCards] = useState<BipCard[]>([]);
  const [photoCount, setPhotoCount] = useState(0);
  const [loading, setLoading] = useState(true);
  const [showIntro, setShowIntro] = useState(true);

  const [darkMode, setDarkMode] = useState(() => lsGet('bip_dark') === '1');
  const [fontPreset, setFontPreset] = useState<FontPreset>(() => {
    const saved = lsGet('bip_font');
    return saved === 'small' || saved === 'large' ? saved : 'normal';
  });
  const [sortOrder, setSortOrder] = useState<SortOrder>(() => {
    const saved = lsGet('bip_orden');
    return SORT_OPTIONS.some((o) => o.key === saved) ? (saved as SortOrder) : 'fecha_asc';
  });
  const [soloColumns, setSoloColumns] = useState<3 | 4>(() =>
    lsGet('bip_solo_cols') === '4' ? 4 : 3
  );

  const [tab, setTab] = useState<AlbumTab>('catalogo');
  const [search, setSearch] = useState('');
  const [category, setCategory] = useState<string>('Todos');
  const [soloMode, setSoloMode] = useState(false);
  const [expandedYears, setExpandedYears] = useState<Record<string, boolean>>({});

  // Modals
  const [detailId, setDetailId] = useState<string | null>(null);
  const [editCard, setEditCard] = useState<{ open: boolean; card: BipCard | null }>({
    open: false,
    card: null,
  });
  const [physicalEdit, setPhysicalEdit] = useState<{
    card: BipCard;
    photos: PhysicalPhotos | null;
  } | null>(null);
  const [showStats, setShowStats] = useState(false);
  const [showSettings, setShowSettings] = useState(false);
  const [viewer, setViewer] = useState<{
    title: string;
    front?: string | null;
    back?: string | null;
    initialBack?: boolean;
  } | null>(null);

  const [pendingImport, setPendingImport] = useState<ParsedBackup | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [changesSinceExport, setChangesSinceExport] = useState(
    () => Number(lsGet('CAMBIOS_DESDE_EXPORT') || '0') || 0
  );
  const [lastExport, setLastExport] = useState(
    () => Number(lsGet('ULTIMO_EXPORT') || '0') || 0
  );
  const [snoozeUntil, setSnoozeUntil] = useState(
    () => Number(lsGet('BACKUP_SNOOZE_UNTIL') || '0') || 0
  );

  const quickImportRef = useRef<HTMLInputElement | null>(null);

  // Sync theme and font scale to <html>
  useEffect(() => {
    document.documentElement.classList.toggle('dark', darkMode);
    lsSet('bip_dark', darkMode ? '1' : '0');
    const metaTheme = document.querySelector('meta[name="theme-color"]');
    if (metaTheme) metaTheme.setAttribute('content', darkMode ? '#0a1628' : '#0052cc');
  }, [darkMode]);

  useEffect(() => {
    document.documentElement.setAttribute('data-font', fontPreset);
    lsSet('bip_font', fontPreset);
  }, [fontPreset]);

  useEffect(() => {
    lsSet('bip_orden', sortOrder);
  }, [sortOrder]);

  useEffect(() => {
    lsSet('bip_solo_cols', String(soloColumns));
  }, [soloColumns]);

  const reloadFromDB = async () => {
    try {
      const [all, pCount] = await Promise.all([getAllCards(), countPhotos()]);
      setCards(all);
      setPhotoCount(pCount);
    } catch {
      setNotice('No se pudo abrir el almacenamiento local del navegador.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    reloadFromDB();
  }, []);

  const recordChange = () => {
    const next = changesSinceExport + 1;
    setChangesSinceExport(next);
    lsSet('CAMBIOS_DESDE_EXPORT', String(next));
  };

  const markExported = () => {
    const now = Date.now();
    setLastExport(now);
    setChangesSinceExport(0);
    setSnoozeUntil(0);
    lsSet('ULTIMO_EXPORT', String(now));
    lsSet('CAMBIOS_DESDE_EXPORT', '0');
    lsSet('BACKUP_SNOOZE_UNTIL', '0');
  };

  const showBackupBanner = useMemo(() => {
    if (cards.length < 3) return false;
    const now = Date.now();
    if (now < snoozeUntil) return false;
    const daysSince = lastExport > 0 ? (now - lastExport) / (1000 * 60 * 60 * 24) : Infinity;
    return changesSinceExport >= 10 || (lastExport > 0 && daysSince >= 30);
  }, [cards.length, snoozeUntil, lastExport, changesSinceExport]);

  const visibleCards = useMemo(() => {
    const q = search.trim().toLowerCase();
    const filtered = cards.filter((c) => {
      if (tab === 'coleccion' && !c.tengo) return false;
      if (tab === 'conseguir' && c.tengo) return false;
      if (tab === 'repetidas' && !(c.repetidas > 0)) return false;
      if (category !== 'Todos' && c.tipo !== category) return false;
      if (q) {
        const hay =
          c.titulo.toLowerCase().includes(q) ||
          (c.descripcion || '').toLowerCase().includes(q) ||
          (c.numSerie || '').toLowerCase().includes(q);
        if (!hay) return false;
      }
      return true;
    });

    return [...filtered].sort((a, b) => {
      switch (sortOrder) {
        case 'fecha_asc': {
          const cmp = compareDateTuples(dateSortTuple(a.fecha), dateSortTuple(b.fecha));
          return cmp !== 0 ? cmp : compareByOrderNumber(a, b);
        }
        case 'fecha_desc': {
          const cmp = compareDateTuples(dateSortTuple(b.fecha), dateSortTuple(a.fecha));
          return cmp !== 0 ? cmp : compareByOrderNumber(a, b);
        }
        case 'nombre_asc':
          return a.titulo.localeCompare(b.titulo);
        case 'nombre_desc':
          return b.titulo.localeCompare(a.titulo);
        case 'nro_orden': {
          const nro = compareByOrderNumber(a, b);
          return nro !== 0
            ? nro
            : compareDateTuples(dateSortTuple(a.fecha), dateSortTuple(b.fecha));
        }
        case 'anios_carpetas': {
          const cmp = compareDateTuples(dateSortTuple(a.fecha), dateSortTuple(b.fecha));
          return cmp !== 0 ? cmp : compareByOrderNumber(a, b);
        }
      }
    });
  }, [cards, tab, search, category, sortOrder]);

  const yearGroups = useMemo(() => {
    const map = new Map<string, BipCard[]>();
    for (const c of visibleCards) {
      const y = yearOfDate(c.fecha);
      const arr = map.get(y);
      if (arr) arr.push(c);
      else map.set(y, [c]);
    }
    return Array.from(map.entries()).sort(([a], [b]) => {
      if (a === 'Sin fecha') return 1;
      if (b === 'Sin fecha') return -1;
      return Number(b) - Number(a);
    });
  }, [visibleCards]);

  const totalCount = cards.length;
  const ownedCount = cards.filter((c) => c.tengo).length;
  const pct = totalCount > 0 ? Math.round((ownedCount / totalCount) * 100) : 0;

  const detailCard = detailId ? cards.find((c) => c.id === detailId) || null : null;

  const handleSaveCard = async (card: BipCard, shifts: { card: BipCard; delta: number }[]) => {
    setBusy(true);
    try {
      const updatedShifts = shifts.map((s) => ({
        ...s.card,
        nroOrden: (s.card.nroOrden || 0) + s.delta,
      }));
      await putCards([card, ...updatedShifts]);
      await reloadFromDB();
      recordChange();
      setEditCard({ open: false, card: null });
    } catch {
      setNotice('No se pudo guardar la tarjeta. Revisa el espacio disponible del dispositivo.');
    } finally {
      setBusy(false);
    }
  };

  const handleSavePhysical = async (card: BipCard, photos: PhysicalPhotos) => {
    setBusy(true);
    try {
      await putCardAndPhotos(card, photos);
      await reloadFromDB();
      recordChange();
      setPhysicalEdit(null);
    } catch {
      setNotice('No se pudo guardar la copia física.');
    } finally {
      setBusy(false);
    }
  };

  const handleMarkObtained = async (card: BipCard) => {
    const next = { ...card, tengo: true };
    await putCard(next);
    setCards((prev) => prev.map((c) => (c.id === card.id ? next : c)));
    recordChange();
  };

  const handleRemoveObtained = async (card: BipCard) => {
    const next = { ...card, tengo: false, repetidas: 0 };
    await putCard(next);
    setCards((prev) => prev.map((c) => (c.id === card.id ? next : c)));
    recordChange();
  };

  const handleAddDuplicate = async (card: BipCard) => {
    const next = { ...card, repetidas: (card.repetidas || 0) + 1 };
    await putCard(next);
    setCards((prev) => prev.map((c) => (c.id === card.id ? next : c)));
    recordChange();
  };

  const handleDeleteCard = async (card: BipCard) => {
    setBusy(true);
    try {
      await deleteCardAndPhotos(card.id);
      setDetailId(null);
      await reloadFromDB();
      recordChange();
    } catch {
      setNotice('No se pudo eliminar la tarjeta.');
    } finally {
      setBusy(false);
    }
  };

  const handleNumberAll = async () => {
    setBusy(true);
    try {
      const numbered = autoNumberAllByDate(cards);
      await putCards(numbered);
      await reloadFromDB();
      recordChange();
      setNotice(`Se numeraron ${numbered.length} tarjetas por fecha.`);
    } finally {
      setBusy(false);
    }
  };

  const handleNumberMissing = async () => {
    setBusy(true);
    try {
      const missing = cards.filter((c) => typeof c.nroOrden !== 'number').length;
      if (!missing) {
        setNotice('Todas las tarjetas ya tienen N° de orden.');
        return;
      }
      const numbered = autoNumberMissingByDate(cards);
      await putCards(numbered);
      await reloadFromDB();
      recordChange();
      setNotice(`Se asignó N° de orden a ${missing} tarjeta(s).`);
    } finally {
      setBusy(false);
    }
  };

  const handleClearNumbers = async () => {
    setBusy(true);
    try {
      const cleared = cards.map((c) => {
        const copy = { ...c };
        delete copy.nroOrden;
        return copy;
      });
      await putCards(cleared);
      await reloadFromDB();
      recordChange();
      setNotice('Se quitaron todos los números de orden.');
    } finally {
      setBusy(false);
    }
  };

  const handleExport = async (catalogOnly: boolean) => {
    setBusy(true);
    try {
      const blob = await buildBackupBlob(cards, catalogOnly);
      const date = new Date().toISOString().split('T')[0];
      downloadBlob(
        blob,
        catalogOnly ? `album-bip-catalogo-${date}.json` : `album-bip-respaldo-${date}.json`
      );
      if (!catalogOnly) markExported();
      setNotice(
        catalogOnly
          ? 'Catálogo descargado correctamente.'
          : `Copia de seguridad descargada (${cards.length} tarjetas).`
      );
    } catch {
      setNotice('No se pudo preparar el respaldo.');
    } finally {
      setBusy(false);
    }
  };

  const handleExportIntroHd = async () => {
    const withImg = cards
      .filter((c) => Boolean(c.imgBase64))
      .slice()
      .sort((a, b) => {
        const na = a.nroOrden ?? Number.MAX_SAFE_INTEGER;
        const nb = b.nroOrden ?? Number.MAX_SAFE_INTEGER;
        if (na !== nb) return na - nb;
        return a.id.localeCompare(b.id);
      });

    if (!withImg.length) {
      setNotice('Primero carga tu respaldo en esta vista previa.');
      return;
    }

    setBusy(true);
    try {
      const W = 480;
      const H = 303;
      const canvas = document.createElement('canvas');
      canvas.width = W;
      canvas.height = H;
      const ctx = canvas.getContext('2d');
      if (!ctx) throw new Error('Sin canvas');
      ctx.imageSmoothingEnabled = true;
      ctx.imageSmoothingQuality = 'high';

      const images: string[] = [];
      for (const card of withImg) {
        const src = card.imgBase64;
        if (!src) continue;
        const dataUrl = await new Promise<string | null>((resolve) => {
          const img = new Image();
          img.crossOrigin = 'anonymous';
          img.onload = () => {
            try {
              const scale = Math.max(W / img.width, H / img.height);
              const dw = img.width * scale;
              const dh = img.height * scale;
              ctx.clearRect(0, 0, W, H);
              ctx.fillStyle = '#0a1628';
              ctx.fillRect(0, 0, W, H);
              ctx.drawImage(img, (W - dw) / 2, (H - dh) / 2, dw, dh);
              resolve(canvas.toDataURL('image/jpeg', 0.86));
            } catch {
              resolve(null);
            }
          };
          img.onerror = () => resolve(null);
          img.src = src;
        });
        if (dataUrl) images.push(dataUrl);
      }

      const payload = JSON.stringify({
        version: 2,
        width: W,
        height: H,
        count: images.length,
        images,
      });
      const blob = new Blob([payload], { type: 'application/json' });
      downloadBlob(blob, 'intro-bip-hd.json');
      const mb = (blob.size / (1024 * 1024)).toFixed(2);
      setNotice(`Listo: intro-bip-hd.json descargado (${images.length} tarjetas HD, ${mb} MB).`);
    } catch {
      setNotice('No se pudo generar el archivo HD.');
    } finally {
      setBusy(false);
    }
  };

  const handlePickImportFile = async (file: File) => {
    setBusy(true);
    try {
      const text = await file.text();
      const raw = JSON.parse(text);
      const parsed = validateBackup(raw);
      setPendingImport(parsed);
    } catch (err) {
      setNotice(
        err instanceof Error
          ? err.message
          : 'El archivo seleccionado no es un respaldo JSON válido.'
      );
    } finally {
      setBusy(false);
    }
  };

  const executeReplace = async () => {
    if (!pendingImport) return;
    setBusy(true);
    try {
      await replaceAllData(pendingImport.datosCatalogo, pendingImport.datosFotos);
      const count = pendingImport.datosCatalogo.length;
      setPendingImport(null);
      await reloadFromDB();
      markExported();
      setNotice(`Respaldo restaurado: ${count} tarjetas cargadas.`);
    } catch {
      setNotice('No se pudo restaurar el respaldo.');
    } finally {
      setBusy(false);
    }
  };

  const executeMerge = async () => {
    if (!pendingImport) return;
    setBusy(true);
    try {
      const existingMap = new Map(cards.map((c) => [c.id, c]));
      const mergedCards: BipCard[] = [];
      let added = 0;
      let updated = 0;
      for (const incoming of pendingImport.datosCatalogo) {
        const current = existingMap.get(incoming.id);
        if (!current) {
          mergedCards.push(incoming);
          added++;
        } else {
          mergedCards.push({
            ...current,
            titulo: incoming.titulo,
            fecha: incoming.fecha || current.fecha,
            nroOrden: incoming.nroOrden ?? current.nroOrden,
            tipo: incoming.tipo,
            descripcion: incoming.descripcion || current.descripcion,
            franjaTexto: incoming.franjaTexto || current.franjaTexto,
            franjaColor: incoming.franjaColor || current.franjaColor,
            imgBase64: current.imgBase64 || incoming.imgBase64,
          });
          updated++;
        }
      }

      const mergedPhotos: PhysicalPhotos[] = [];
      for (const ft of pendingImport.datosFotos) {
        const cur = await getPhotos(ft.id);
        mergedPhotos.push({
          id: ft.id,
          front: cur?.front || ft.front || null,
          back: cur?.back || ft.back || null,
        });
      }

      await mergeData(mergedCards, mergedPhotos);
      setPendingImport(null);
      await reloadFromDB();
      recordChange();
      setNotice(`Fusión lista: ${added} nuevas y ${updated} actualizadas.`);
    } catch {
      setNotice('No se pudo fusionar el respaldo.');
    } finally {
      setBusy(false);
    }
  };

  const gridClasses = soloMode
    ? soloColumns === 4
      ? 'grid grid-cols-2 landscape:grid-cols-4 gap-2'
      : 'grid grid-cols-2 landscape:grid-cols-3 gap-2'
    : 'grid grid-cols-2 gap-2.5';

  return (
    <div className="min-h-screen bg-[#f8fafc] dark:bg-[#0a0a0a] text-[#1e293b] dark:text-[#f0f0f0] transition-colors">
      {/* Compact Header + integrated Progress + flush 1-row Tabs + slim Toolbar */}
      <div className="sticky top-0 z-30 shadow-xs">
        <header className="bg-[#0052cc] dark:bg-[#0a1628] text-white pt-safe">
          <div className="mx-auto flex h-[44px] max-w-3xl items-center justify-between gap-1 px-2">
            <button
              type="button"
              onClick={() => setShowStats(true)}
              aria-label="Estadísticas"
              className="flex h-9 w-9 shrink-0 items-center justify-center rounded-lg hover:bg-white/15"
            >
              <BarChart3 className="h-[18px] w-[18px]" />
            </button>

            <h1 className="flex-1 truncate text-center text-[15px] sm:text-base font-bold tracking-tight whitespace-nowrap px-1">
              Coleccionista bip!
            </h1>

            <div className="flex items-center gap-0.5 shrink-0">
              <PWAInstallButton compact />
              <button
                type="button"
                onClick={() => setSoloMode((v) => !v)}
                aria-label="Modo solo tarjetas"
                title="Modo solo tarjetas"
                className={`flex h-9 w-9 items-center justify-center rounded-lg hover:bg-white/15 ${
                  soloMode ? 'bg-white/20 text-[#fde047]' : ''
                }`}
              >
                <ImageIcon className="h-[18px] w-[18px]" />
              </button>
              <button
                type="button"
                onClick={() => setShowSettings(true)}
                aria-label="Configuración"
                className="flex h-9 w-9 items-center justify-center rounded-lg hover:bg-white/15"
              >
                <Settings className="h-[18px] w-[18px]" />
              </button>
            </div>
          </div>

          {/* Progress bar integrated directly inside the header band */}
          {!soloMode && (
            <div className="mx-auto max-w-3xl px-2.5 pb-2">
              <div className="rounded-lg bg-white dark:bg-[#141414] px-2.5 py-1.5">
                <div className="flex items-center justify-between text-[11px] font-bold leading-tight text-[#1e293b] dark:text-[#f0f0f0]">
                  <span>Progreso de Colección</span>
                  <span className="tabular-nums">
                    {ownedCount} de {totalCount} ({pct}%)
                  </span>
                </div>
                <div className="mt-1 h-[5px] w-full overflow-hidden rounded-full bg-[#e2e8f0] dark:bg-[#2a2a2a]">
                  <div
                    className="h-full rounded-full bg-[#22c55e] transition-all duration-300"
                    style={{ width: `${pct}%` }}
                  />
                </div>
              </div>
            </div>
          )}
        </header>

        {/* Backup reminder banner */}
        {!soloMode && showBackupBanner && (
          <div className="bg-[#f8fafc] dark:bg-[#0a0a0a] px-2.5 pt-1.5">
            <div className="mx-auto flex max-w-3xl flex-wrap items-center justify-between gap-2 rounded-lg border border-[#b45309]/40 bg-[#f59e0b]/12 px-2.5 py-1.5 text-[11px]">
              <span className="font-semibold text-[#92400e] dark:text-[#fbbf24]">
                Hace tiempo que no guardas una copia de seguridad.
              </span>
              <div className="flex items-center gap-1.5">
                <button
                  type="button"
                  onClick={() => handleExport(false)}
                  className="rounded-md bg-[#b45309] px-2.5 py-1 font-semibold text-white hover:bg-[#92400e]"
                >
                  Guardar respaldo
                </button>
                <button
                  type="button"
                  onClick={() => {
                    const until = Date.now() + 7 * 24 * 60 * 60 * 1000;
                    setSnoozeUntil(until);
                    lsSet('BACKUP_SNOOZE_UNTIL', String(until));
                  }}
                  className="px-1.5 py-1 font-medium text-[#64748b] dark:text-[#a0a0a0]"
                >
                  Más tarde
                </button>
              </div>
            </div>
          </div>
        )}

        {/* Flush 1-row 4-Tab Bar */}
        {!soloMode && (
          <nav
            aria-label="Vistas del álbum"
            className="border-b-2 border-[#e2e8f0] dark:border-[#2a2a2a] bg-white dark:bg-[#141414]"
          >
            <div className="mx-auto grid max-w-3xl grid-cols-4">
              {TABS.map((t) => {
                const active = tab === t.key;
                return (
                  <button
                    key={t.key}
                    type="button"
                    onClick={() => setTab(t.key)}
                    className={`relative flex h-[42px] flex-col sm:flex-row items-center justify-center gap-0.5 sm:gap-1 px-0.5 text-[9.5px] sm:text-[11px] font-bold leading-none transition-colors whitespace-nowrap truncate ${
                      active
                        ? 'text-[#0052cc] dark:text-[#3b82f6] bg-[#dbeafe]/25 dark:bg-[#1a2a4a]/40'
                        : 'text-[#64748b] dark:text-[#a0a0a0] hover:bg-[#f1f5f9] dark:hover:bg-[#1a1a1a]'
                    }`}
                  >
                    <span aria-hidden="true" className="text-[12px] leading-none">
                      {t.icon}
                    </span>
                    <span className="truncate max-w-full">{t.label}</span>
                    {active && (
                      <span className="absolute inset-x-0 bottom-[-2px] h-[2.5px] bg-[#0052cc] dark:bg-[#3b82f6]" />
                    )}
                  </button>
                );
              })}
            </div>
          </nav>
        )}

        {/* Compact Search & Filter Toolbar */}
        {!soloMode && (
          <div className="border-b border-[#e2e8f0] dark:border-[#2a2a2a] bg-white dark:bg-[#141414]">
            <div className="mx-auto flex max-w-3xl flex-col gap-1.5 px-2.5 py-1.5 sm:flex-row sm:items-center">
              <div className="relative flex-1">
                <Search className="pointer-events-none absolute left-2.5 top-1/2 h-3.5 w-3.5 -translate-y-1/2 text-[#94a3b8]" />
                <input
                  type="text"
                  value={search}
                  onChange={(e) => setSearch(e.target.value)}
                  placeholder="Buscar tarjeta..."
                  className="w-full h-[32px] rounded-lg border border-[#e2e8f0] dark:border-[#2a2a2a] bg-[#f1f5f9] dark:bg-[#1e1e1e] pl-8 pr-7 text-[12px] outline-none focus:border-[#0052cc] dark:focus:border-[#3b82f6]"
                />
                {search && (
                  <button
                    type="button"
                    onClick={() => setSearch('')}
                    aria-label="Limpiar búsqueda"
                    className="absolute right-1 top-1/2 flex h-6 w-6 -translate-y-1/2 items-center justify-center text-[#94a3b8]"
                  >
                    <X className="h-3.5 w-3.5" />
                  </button>
                )}
              </div>

              <div className="flex items-center gap-1.5 sm:shrink-0">
                <div className="flex min-w-0 flex-1 items-center gap-1">
                  <label
                    htmlFor="sort-select"
                    className="shrink-0 text-[10px] font-bold text-[#64748b] dark:text-[#a0a0a0]"
                  >
                    Orden:
                  </label>
                  <select
                    id="sort-select"
                    value={sortOrder}
                    onChange={(e) => setSortOrder(e.target.value as SortOrder)}
                    className="h-[28px] min-w-0 flex-1 rounded-md border border-[#cbd5e1] dark:border-[#333333] bg-white dark:bg-[#141414] px-1.5 text-[10.5px] font-medium outline-none focus:border-[#0052cc]"
                  >
                    {SORT_OPTIONS.map((o) => (
                      <option key={o.key} value={o.key}>
                        {o.label}
                      </option>
                    ))}
                  </select>
                </div>

                <div className="flex min-w-0 flex-1 items-center gap-1">
                  <label
                    htmlFor="cat-select"
                    className="shrink-0 text-[10px] font-bold text-[#64748b] dark:text-[#a0a0a0]"
                  >
                    Categoría:
                  </label>
                  <select
                    id="cat-select"
                    value={category}
                    onChange={(e) => setCategory(e.target.value)}
                    className="h-[28px] min-w-0 flex-1 rounded-md border border-[#cbd5e1] dark:border-[#333333] bg-white dark:bg-[#141414] px-1.5 text-[10.5px] font-medium outline-none focus:border-[#0052cc]"
                  >
                    <option value="Todos">Todos</option>
                    {CATEGORIES.map((c) => (
                      <option key={c.key} value={c.key}>
                        {c.plural}
                      </option>
                    ))}
                  </select>
                </div>
              </div>
            </div>
          </div>
        )}
      </div>

      <main className="mx-auto max-w-3xl px-2.5 sm:px-4 pb-24">
        {/* Content */}
        <div className="pt-2.5">
          {loading ? (
            <div className="py-20 text-center text-sm text-[#64748b] dark:text-[#a0a0a0]">
              Cargando tu álbum…
            </div>
          ) : visibleCards.length === 0 ? (
            <div className="mx-auto mt-6 max-w-md rounded-2xl border border-[#e2e8f0] dark:border-[#2a2a2a] bg-white dark:bg-[#141414] p-7 text-center">
              <h2 className="text-base font-bold">
                {cards.length === 0
                  ? 'Tu álbum está listo'
                  : search
                  ? 'Sin resultados para tu búsqueda'
                  : tab === 'coleccion'
                  ? 'Aún no tienes tarjetas obtenidas'
                  : tab === 'repetidas'
                  ? 'No tienes tarjetas repetidas'
                  : 'No hay tarjetas en esta vista'}
              </h2>
              <p className="mt-2 text-xs leading-relaxed text-[#64748b] dark:text-[#a0a0a0]">
                {cards.length === 0
                  ? 'Carga tu archivo de respaldo .json de siempre o agrega tu primera tarjeta bip! para empezar.'
                  : 'Prueba cambiando el filtro o limpiando el buscador.'}
              </p>

              {cards.length === 0 && (
                <div className="mt-5 flex flex-col gap-2.5">
                  <button
                    type="button"
                    onClick={() => quickImportRef.current?.click()}
                    className="flex min-h-[46px] w-full items-center justify-center gap-2 rounded-xl bg-[#0052cc] dark:bg-[#3b82f6] text-sm font-semibold text-white hover:opacity-95"
                  >
                    <Upload className="h-4 w-4" />
                    Importar mi respaldo .json
                  </button>
                  <button
                    type="button"
                    onClick={() => setEditCard({ open: true, card: null })}
                    className="flex min-h-[44px] w-full items-center justify-center gap-2 rounded-xl border border-[#e2e8f0] dark:border-[#2a2a2a] text-sm font-semibold hover:bg-[#f1f5f9] dark:hover:bg-[#1a1a1a]"
                  >
                    <Plus className="h-4 w-4" />
                    Agregar primera tarjeta
                  </button>
                  <input
                    ref={quickImportRef}
                    type="file"
                    accept=".json,application/json"
                    className="hidden"
                    onChange={(e) => {
                      const file = e.target.files?.[0];
                      if (file) handlePickImportFile(file);
                      e.target.value = '';
                    }}
                  />
                </div>
              )}
            </div>
          ) : sortOrder === 'anios_carpetas' && !soloMode ? (
            <div className="space-y-3">
              {yearGroups.map(([year, list]) => {
                const open = Boolean(expandedYears[year]);
                const ownedYear = list.filter((c) => c.tengo).length;
                return (
                  <section
                    key={year}
                    className="overflow-hidden rounded-xl border border-[#e2e8f0] dark:border-[#2a2a2a] bg-white dark:bg-[#141414]"
                  >
                    <button
                      type="button"
                      onClick={() =>
                        setExpandedYears((prev) => ({ ...prev, [year]: !prev[year] }))
                      }
                      className="flex min-h-[52px] w-full items-center justify-between px-4 text-left hover:bg-[#f8fafc] dark:hover:bg-[#1a1a1a]"
                    >
                      <span className="flex items-center gap-2 text-sm font-bold tabular-nums">
                        {open ? (
                          <ChevronDown className="h-4 w-4 text-[#64748b]" />
                        ) : (
                          <ChevronRight className="h-4 w-4 text-[#64748b]" />
                        )}
                        {year}
                      </span>
                      <span className="text-xs font-semibold tabular-nums text-[#64748b] dark:text-[#a0a0a0]">
                        {ownedYear}/{list.length}
                      </span>
                    </button>
                    {open && (
                      <div className={`border-t border-[#e2e8f0] dark:border-[#2a2a2a] p-3 ${gridClasses}`}>
                        {list.map((card) => (
                          <CardGridItem
                            key={card.id}
                            card={card}
                            isRepeatsTab={tab === 'repetidas'}
                            soloMode={false}
                            onOpen={(c) => setDetailId(c.id)}
                          />
                        ))}
                      </div>
                    )}
                  </section>
                );
              })}
            </div>
          ) : (
            <div className={gridClasses}>
              {visibleCards.map((card) => (
                <CardGridItem
                  key={card.id}
                  card={card}
                  isRepeatsTab={tab === 'repetidas'}
                  soloMode={soloMode}
                  onOpen={(c) => setDetailId(c.id)}
                />
              ))}
            </div>
          )}
        </div>
      </main>

      {/* Floating add button */}
      {!soloMode && (
        <button
          type="button"
          onClick={() => setEditCard({ open: true, card: null })}
          aria-label="Agregar tarjeta"
          className="fixed bottom-4 right-4 z-20 flex h-[52px] w-[52px] items-center justify-center rounded-full bg-[#0052cc] text-white dark:bg-[#facc15] dark:text-[#0a0a0a] shadow-lg transition-transform hover:scale-105 active:scale-95"
        >
          <Plus className="h-6 w-6" />
        </button>
      )}

      {/* Modals */}
      {detailCard && (
        <DetailModal
          card={detailCard}
          onClose={() => setDetailId(null)}
          onEditCatalog={() => setEditCard({ open: true, card: detailCard })}
          onEditPhysical={(photos) => setPhysicalEdit({ card: detailCard, photos })}
          onMarkObtained={() => handleMarkObtained(detailCard)}
          onRemoveObtained={() => handleRemoveObtained(detailCard)}
          onAddDuplicate={() => handleAddDuplicate(detailCard)}
          onDelete={() => handleDeleteCard(detailCard)}
          onOpenViewer={(opts) => setViewer(opts)}
        />
      )}

      {editCard.open && (
        <CardFormModal
          existing={editCard.card}
          catalog={cards}
          onClose={() => setEditCard({ open: false, card: null })}
          onSave={handleSaveCard}
        />
      )}

      {physicalEdit && (
        <PhysicalFormModal
          card={physicalEdit.card}
          initialPhotos={physicalEdit.photos}
          onClose={() => setPhysicalEdit(null)}
          onSave={handleSavePhysical}
        />
      )}

      {showStats && <StatsModal catalog={cards} onClose={() => setShowStats(false)} />}

      {showSettings && (
        <SettingsModal
          darkMode={darkMode}
          fontPreset={fontPreset}
          soloColumns={soloColumns}
          totalCards={cards.length}
          photoCount={photoCount}
          onClose={() => setShowSettings(false)}
          onToggleDark={setDarkMode}
          onSetFont={setFontPreset}
          onSetSoloColumns={setSoloColumns}
          onNumberAll={handleNumberAll}
          onNumberMissing={handleNumberMissing}
          onClearNumbers={handleClearNumbers}
          onExportFull={() => handleExport(false)}
          onExportCatalog={() => handleExport(true)}
          onPickImportFile={handlePickImportFile}
          onReplayIntro={() => {
            setShowSettings(false);
            setShowIntro(true);
          }}
          onExportIntroHd={handleExportIntroHd}
        />
      )}

      {viewer && (
        <FlipViewer
          title={viewer.title}
          frontSrc={viewer.front}
          backSrc={viewer.back}
          initialBack={viewer.initialBack}
          onClose={() => setViewer(null)}
        />
      )}

      {pendingImport && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/55 p-4">
          <div className="w-full max-w-sm rounded-2xl bg-white dark:bg-[#141414] p-5 shadow-xl">
            <h3 className="text-base font-bold">Importar respaldo</h3>
            <p className="mt-2 text-xs leading-relaxed text-[#64748b] dark:text-[#a0a0a0]">
              Se encontraron <strong>{pendingImport.datosCatalogo.length}</strong> tarjetas y{' '}
              <strong>{pendingImport.datosFotos.length}</strong> juegos de fotos.
              {pendingImport.fotosDescartadas > 0
                ? ` (${pendingImport.fotosDescartadas} fotos descartadas por no coincidir).`
                : ''}{' '}
              ¿Cómo quieres cargarlas?
            </p>
            <div className="mt-4 flex flex-col gap-2">
              <button
                type="button"
                onClick={executeMerge}
                className="min-h-[42px] rounded-lg bg-[#0052cc] text-xs font-semibold text-white"
              >
                Fusionar con las que tengo
              </button>
              <button
                type="button"
                onClick={executeReplace}
                className="min-h-[42px] rounded-lg border border-[#ef4444]/40 text-xs font-semibold text-[#ef4444]"
              >
                Reemplazar toda mi colección
              </button>
              <button
                type="button"
                onClick={() => setPendingImport(null)}
                className="min-h-[38px] text-xs font-semibold text-[#64748b]"
              >
                Cancelar
              </button>
            </div>
          </div>
        </div>
      )}

      {notice && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4">
          <div className="w-full max-w-sm rounded-2xl bg-white dark:bg-[#141414] p-5 shadow-xl">
            <h3 className="text-base font-bold">Coleccionista bip!</h3>
            <p className="mt-2 text-sm text-[#64748b] dark:text-[#a0a0a0]">{notice}</p>
            <div className="mt-4 flex justify-end">
              <button
                type="button"
                onClick={() => setNotice(null)}
                className="min-h-[40px] rounded-lg bg-[#0052cc] px-5 text-xs font-semibold text-white"
              >
                OK
              </button>
            </div>
          </div>
        </div>
      )}

      {busy && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/45">
          <div className="rounded-xl bg-white dark:bg-[#141414] px-6 py-4 text-sm font-semibold shadow-lg">
            Procesando…
          </div>
        </div>
      )}

      <OfflineBanner />

      {showIntro && (
        <SplashIntro
          ready={!loading}
          onFinish={() => setShowIntro(false)}
        />
      )}
    </div>
  );
}
