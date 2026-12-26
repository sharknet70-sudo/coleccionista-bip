import { useState } from 'react';
import { Download, WifiOff } from 'lucide-react';
import { usePWAInstall } from '../hooks/usePWAInstall';
import { useOnlineStatus } from '../hooks/useOnlineStatus';

export function PWAInstallButton({ compact = false }: { compact?: boolean }) {
  const { isInstallable, isInstalled, isIOS, install } = usePWAInstall();
  const [showIOSGuide, setShowIOSGuide] = useState(false);

  if (isInstalled) return null;

  if (isInstallable) {
    return (
      <button
        type="button"
        onClick={install}
        className={
          compact
            ? 'flex min-h-[44px] items-center gap-1.5 rounded-lg bg-white/15 px-3 text-xs font-semibold text-white hover:bg-white/25 whitespace-nowrap shrink-0'
            : 'flex min-h-[46px] w-full items-center justify-center gap-2 rounded-xl bg-[#0052cc] px-4 text-sm font-semibold text-white hover:bg-[#0041a3] whitespace-nowrap'
        }
      >
        <Download className="h-4 w-4" />
        {compact ? 'Instalar' : 'Instalar en mi celular'}
      </button>
    );
  }

  if (isIOS) {
    return (
      <>
        <button
          type="button"
          onClick={() => setShowIOSGuide(true)}
          className={
            compact
              ? 'flex min-h-[44px] items-center gap-1.5 rounded-lg bg-white/15 px-3 text-xs font-semibold text-white hover:bg-white/25 whitespace-nowrap shrink-0'
              : 'flex min-h-[46px] w-full items-center justify-center gap-2 rounded-xl border border-[#e2e8f0] dark:border-[#2a2a2a] px-4 text-sm font-semibold text-[#1e293b] dark:text-[#f0f0f0]'
          }
        >
          <Download className="h-4 w-4" />
          Instalar en iPhone
        </button>

        {showIOSGuide && (
          <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4">
            <div className="w-full max-w-sm rounded-2xl bg-white dark:bg-[#141414] p-5 text-[#1e293b] dark:text-[#f0f0f0] shadow-xl">
              <h3 className="text-base font-bold">Instalar en iPhone o iPad</h3>
              <p className="mt-2 text-sm text-[#64748b] dark:text-[#a0a0a0] leading-relaxed">
                1. Toca el botón <strong>Compartir</strong> en la barra de Safari.
                <br />
                2. Elige <strong>Agregar a inicio</strong>.
              </p>
              <button
                type="button"
                onClick={() => setShowIOSGuide(false)}
                className="mt-4 w-full min-h-[44px] rounded-lg bg-[#f1f5f9] dark:bg-[#1a1a1a] text-sm font-semibold"
              >
                Cerrar
              </button>
            </div>
          </div>
        )}
      </>
    );
  }

  return null;
}

export function OfflineBanner() {
  const isOnline = useOnlineStatus();
  if (isOnline) return null;
  return (
    <div className="fixed bottom-4 left-4 z-50 flex items-center gap-2 rounded-lg bg-[#b45309] px-3 py-2 text-xs font-semibold text-white shadow-lg">
      <WifiOff className="h-4 w-4" />
      <span>Sin conexión — usando datos guardados</span>
    </div>
  );
}
