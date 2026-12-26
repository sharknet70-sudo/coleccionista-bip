import { useEffect, useMemo, useRef, useState } from 'react';

interface SplashIntroProps {
  ready: boolean;
  onFinish: () => void;
}

// 7 x 19 = 133 exact bundled card thumbnails filling the entire screen edge-to-edge
const TOTAL_CARDS = 133;
const CARD_ASPECT = 1.586;

const INTRO_IMAGES = Array.from(
  { length: TOTAL_CARDS },
  (_, i) => `/intro/card_${String(i).padStart(3, '0')}.jpg`
);

interface IntroSlot {
  sx: number;
  sy: number;
  srot: number;
  ex: number;
  ey: number;
  erot: number;
  delay: number;
  duration: number;
  z: number;
}

function pseudoRandom(seed: number): number {
  const x = Math.sin(seed * 127.1 + 311.7) * 43758.5453123;
  return x - Math.floor(x);
}

function computeLayout(width: number, height: number) {
  const landscape = width > height;
  const cols = landscape ? 19 : 7;
  const rows = landscape ? 7 : 19;

  // Compute card width dynamically from BOTH axes so cards ALWAYS overlap
  // generously with ZERO blue gaps between rows or columns on any aspect ratio
  const colStepPx = width / Math.max(1, cols - 1);
  const rowStepPx = height / Math.max(1, rows - 1);
  const neededForCols = colStepPx * 1.36;
  const neededForRows = rowStepPx * 1.44 * CARD_ASPECT;
  const cardWidthPx = Math.max(neededForCols, neededForRows);

  const slots: IntroSlot[] = [];

  for (let i = 0; i < TOTAL_CARDS; i++) {
    const row = Math.floor(i / cols);
    const col = i % cols;
    const r1 = pseudoRandom(i + 1);
    const r2 = pseudoRandom(i + 137);
    const r3 = pseudoRandom(i + 271);
    const r4 = pseudoRandom(i + 409);
    const r5 = pseudoRandom(i + 547);

    // Subtle organic scatter around the grid so it doesn't look like rigid straight rows
    const brick = row % 2 === 0 ? -0.022 : 0.022;
    const bx = cols > 1 ? -0.02 + (col / (cols - 1)) * 1.04 : 0.5;
    const by = rows > 1 ? -0.02 + (row / (rows - 1)) * 1.04 : 0.5;

    const ex = bx + brick + (r1 - 0.5) * 0.032;
    const ey = by + (r2 - 0.5) * 0.022;
    const erot = (r3 - 0.5) * 16;

    // Gentle radial swirl start position for fluid drifting entrance
    const dx = ex - 0.5;
    const dy = ey - 0.5;
    const angle = Math.atan2(dy, dx) + (r4 - 0.5) * 0.7;
    const dist = Math.hypot(dx, dy);
    const drift = 0.48 + r5 * 0.34;
    const sx = ex + Math.cos(angle) * drift;
    const sy = ey + Math.sin(angle) * drift;
    const srot = erot + (r4 - 0.5) * 42;

    // Flowing organic ripple (radial distance + generous organic variation) instead of stiff rows
    const normDist = Math.min(1, dist / 0.72);
    const delay = Math.round(normDist * 780 + r5 * 780);
    // Individual slight speed variance makes the arrival feel alive and silky
    const duration = Math.round(860 + r4 * 340);
    const z = Math.floor(r1 * 100);

    slots.push({ sx, sy, srot, ex, ey, erot, delay, duration, z });
  }

  return { cardWidthPx, slots };
}

export function SplashIntro({ ready, onFinish }: SplashIntroProps) {
  const [phase, setPhase] = useState<'scatter' | 'gather' | 'title' | 'exit'>('scatter');
  const [size, setSize] = useState(() => ({
    w: typeof window !== 'undefined' ? window.innerWidth : 390,
    h: typeof window !== 'undefined' ? window.innerHeight : 844,
  }));

  useEffect(() => {
    const onResize = () => setSize({ w: window.innerWidth, h: window.innerHeight });
    window.addEventListener('resize', onResize);
    return () => window.removeEventListener('resize', onResize);
  }, []);

  const { cardWidthPx, slots } = useMemo(
    () => computeLayout(size.w, size.h),
    [size.w, size.h]
  );

  const onFinishRef = useRef(onFinish);
  useEffect(() => {
    onFinishRef.current = onFinish;
  }, [onFinish]);

  useEffect(() => {
    if (!ready) return;
    const t1 = window.setTimeout(() => setPhase('gather'), 60);
    const t2 = window.setTimeout(() => setPhase('title'), 3050);
    const t3 = window.setTimeout(() => setPhase('exit'), 5050);
    const t4 = window.setTimeout(() => onFinishRef.current(), 7300);
    return () => {
      window.clearTimeout(t1);
      window.clearTimeout(t2);
      window.clearTimeout(t3);
      window.clearTimeout(t4);
    };
  }, [ready]);

  const gathered = phase === 'gather' || phase === 'title' || phase === 'exit';
  const showTitle = phase === 'title' || phase === 'exit';
  const exiting = phase === 'exit';

  return (
    <div
      role="button"
      tabIndex={0}
      aria-label="Omitir intro"
      onClick={onFinish}
      onKeyDown={(e) => {
        if (e.key === 'Enter' || e.key === ' ') onFinish();
      }}
      className={`fixed inset-0 z-[100] flex items-center justify-center overflow-hidden bg-[#0052cc] dark:bg-[#0a1628] cursor-pointer select-none ${
        exiting ? 'opacity-0 scale-[1.035] pointer-events-none' : 'opacity-100 scale-100'
      }`}
      style={{
        transition:
          'opacity 2200ms cubic-bezier(0.45, 0.05, 0.55, 0.95), transform 2200ms cubic-bezier(0.45, 0.05, 0.55, 0.95)',
      }}
    >
      {/* Seamless gap-free 133-card overlapping collage */}
      <div
        className="absolute inset-0 overflow-hidden will-change-transform"
        style={{
          transform: showTitle ? 'scale(0.95)' : 'scale(1.01)',
          opacity: showTitle ? 0.34 : 1,
          transition:
            'opacity 900ms cubic-bezier(0.45, 0.05, 0.55, 0.95), transform 1100ms cubic-bezier(0.22, 1, 0.36, 1)',
        }}
      >
        {slots.map((slot, i) => {
          const tx = gathered ? slot.ex : slot.sx;
          const ty = gathered ? slot.ey : slot.sy;
          const rot = gathered ? slot.erot : slot.srot;
          const scale = gathered ? 1 : 0.72;
          const opacity = gathered ? 1 : 0;

          return (
            <div
              key={i}
              className="absolute left-0 top-0 aspect-[1.586/1] overflow-hidden rounded-[6px] border border-white/15 bg-[#0a1628] shadow-[0_6px_18px_rgba(0,0,0,0.28)] will-change-transform"
              style={{
                width: `${cardWidthPx}px`,
                zIndex: slot.z,
                transform: `translate3d(${tx * 100}vw, ${ty * 100}vh, 0) translate(-50%, -50%) rotate(${rot}deg) scale(${scale})`,
                opacity,
                transition: `transform ${slot.duration}ms cubic-bezier(0.16, 1, 0.3, 1) ${slot.delay}ms, opacity 580ms ease-out ${slot.delay}ms`,
              }}
            >
              <img
                src={INTRO_IMAGES[i]}
                alt=""
                loading="eager"
                decoding="async"
                className="h-full w-full object-cover"
              />
            </div>
          );
        })}
      </div>

      {/* Soft center radial glow behind title so it reads crisply over the full-bleed wall */}
      <div
        aria-hidden="true"
        className={`pointer-events-none absolute inset-0 bg-[radial-gradient(circle_at_center,rgba(0,48,135,0.85)_0%,rgba(0,82,204,0.38)_46%,rgba(0,0,0,0)_80%)] dark:bg-[radial-gradient(circle_at_center,rgba(10,22,40,0.90)_0%,rgba(10,22,40,0.45)_48%,rgba(0,0,0,0)_82%)] ${
          showTitle ? 'opacity-100' : 'opacity-0'
        }`}
        style={{ transition: 'opacity 850ms ease-out' }}
      />

      {/* Title emerging smoothly from the collage */}
      <div
        className={`relative z-10 flex flex-col items-center justify-center text-center px-6 ${
          showTitle ? 'opacity-100 scale-100 translate-y-0' : 'opacity-0 scale-80 translate-y-3'
        }`}
        style={{
          transition:
            'opacity 850ms cubic-bezier(0.22, 1, 0.36, 1), transform 900ms cubic-bezier(0.16, 1, 0.3, 1)',
        }}
      >
        <span className="text-[32px] sm:text-[38px] font-extrabold tracking-tight text-white drop-shadow-[0_4px_22px_rgba(0,0,0,0.55)] leading-none">
          Coleccionista
        </span>
        <span className="mt-1.5 inline-block rounded-xl bg-[#facc15] px-4 py-1 text-[34px] sm:text-[40px] font-extrabold tracking-tight text-[#0a1628] shadow-[0_8px_28px_rgba(250,204,21,0.45)] leading-none">
          bip!
        </span>
      </div>

      <span className="absolute bottom-8 z-10 text-[11px] font-medium text-white/70">
        Toca para omitir
      </span>
    </div>
  );
}
