import { useCallback, useEffect, useRef, useState } from 'react';

interface SplashIntroProps {
  ready: boolean;
  onFinish: () => void;
}

export function SplashIntro({ ready, onFinish }: SplashIntroProps) {
  const [exiting, setExiting] = useState(false);
  const videoRef = useRef<HTMLVideoElement | null>(null);
  const exitStartedRef = useRef(false);
  const onFinishRef = useRef(onFinish);

  useEffect(() => {
    onFinishRef.current = onFinish;
  }, [onFinish]);

  const startExit = useCallback(() => {
    if (exitStartedRef.current) return;
    exitStartedRef.current = true;
    setExiting(true);
    window.setTimeout(() => onFinishRef.current(), 2200);
  }, []);

  const skipNow = useCallback(() => {
    if (videoRef.current) {
      try {
        videoRef.current.pause();
      } catch {
        // Ignore pause errors
      }
    }
    onFinishRef.current();
  }, []);

  useEffect(() => {
    if (!ready) return;
    const vid = videoRef.current;
    if (vid) {
      vid.currentTime = 0;
      vid.play().catch(() => {
        // If autoplay is blocked, dissolve gracefully instead of hanging
        window.setTimeout(startExit, 600);
      });
    }
    // Safety fallback timer matching the 6.5s video
    const fallback = window.setTimeout(startExit, 5200);
    return () => window.clearTimeout(fallback);
  }, [ready, startExit]);

  return (
    <div
      role="button"
      tabIndex={0}
      aria-label="Omitir intro"
      onClick={skipNow}
      onKeyDown={(e) => {
        if (e.key === 'Enter' || e.key === ' ') skipNow();
      }}
      className={`fixed inset-0 z-[100] flex items-center justify-center overflow-hidden bg-[#0a1628] cursor-pointer select-none ${
        exiting ? 'opacity-0 scale-[1.03] pointer-events-none' : 'opacity-100 scale-100'
      }`}
      style={{
        transition:
          'opacity 2200ms cubic-bezier(0.45, 0.05, 0.55, 0.95), transform 2200ms cubic-bezier(0.45, 0.05, 0.55, 0.95)',
      }}
    >
      <video
        ref={videoRef}
        src="/intro/intro-bip.mp4"
        autoPlay
        muted
        playsInline
        preload="auto"
        onTimeUpdate={(e) => {
          const v = e.currentTarget;
          if (v.currentTime >= 4.75) startExit();
        }}
        onEnded={startExit}
        onError={startExit}
        className="h-full w-full object-cover landscape:object-contain"
      />

      <span className="absolute bottom-8 z-10 text-[11px] font-medium text-white/70 drop-shadow">
        Toca para omitir
      </span>
    </div>
  );
}
