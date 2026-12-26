import { useEffect, useMemo, useRef, useState } from 'react';
import { BipCard } from '../lib/types';

interface SplashIntroProps {
  cards: BipCard[];
  ready: boolean;
  onFinish: () => void;
}

const TOTAL_CARDS = 70;

const FALLBACK_COLORS = [
  '#0052cc',
  '#facc15',
  '#16a34a',
  '#db2777',
  '#6366f1',
  '#0891b2',
  '#ea580c',
  '#7c3aed',
  '#dc2626',
  '#0ea5e9',
  '#f59e0b',
  '#10b981',
];

interface IntroSlot {
  // Normalized coordinates (0..1 = viewport edges)
  sx: number;
  sy: number;
  srot: number;
  ex: number;
  ey: number;
  erot: number;
  delay: number;
  widthPct: number;
}

function pseudoRandom(seed: number): number {
  const x = Math.sin(seed * 127.1 + 311.7) * 43758.5453123;
  return x - Math.floor(x);
}

function buildSlots(landscape: boolean): IntroSlot[] {
  const cols = landscape ? 10 : 5;
  const rows = landscape ? 7 : 14;
  const widthPct = landscape ? 13.4 : 26.0;
  const slots: IntroSlot[] = [];

  for (let i = 0; i < TOTAL_CARDS; i++) {
    const row = Math.floor(i / cols);
    const col = i % cols;
    const r1 = pseudoRandom(i + 1);
    const r2 = pseudoRandom(i + 101);
    const r3 = pseudoRandom(i + 202);
    const r4 = pseudoRandom(i + 303);

    // Slight brick offset on alternate rows for an organic collage feel
    const brick = row % 2 === 0 ? -0.025 : 0.025;
    const bx = cols > 1 ? -0.02 + (col / (cols - 1)) * 1.04 : 0.5;
    const by = rows > 1 ? -0.01 + (row / (rows - 1)) * 1.02 : 0.5;

    const ex = bx + brick + (r1 - 0.5) * 0.048;
    const ey = by + (r2 - 0.5) * 0.032;
    const erot = (r3 - 0.5) * 22;

    // Push start position outside the nearest viewport direction
    const dx = ex - 0.5;
    const dy = ey - 0.5;
    const len = Math.hypot(dx, dy) || 0.2;
    const push = 0.65 + r4 * 0.35;
    const sx = ex + (dx / len) * push;
    const sy = ey + (dy / len) * push;
    const srot = erot + (r4 - 0.5) * 60;

    // Diagonal wave cascade across ~1.35s so all 70 cards flood the screen smoothly
    const wave = (col / Math.max(1, cols - 1)) * 0.42 + (row / Math.max(1, rows - 1)) * 0.58;
    const delay = Math.round(wave * 1120 + r4 * 240);

    slots.push({ sx, sy, srot, ex, ey, erot, delay, widthPct });
  }

  return slots;
}

export function SplashIntro({ cards, ready, onFinish }: SplashIntroProps) {
  const [phase, setPhase] = useState<'scatter' | 'gather' | 'title' | 'exit'>('scatter');
  const [landscape] = useState(() =>
    typeof window !== 'undefined' ? window.innerWidth > window.innerHeight : false
  );

  const slots = useMemo(() => buildSlots(landscape), [landscape]);

  const tiles = useMemo(() => {
    const withImg = cards.filter((c) => Boolean(c.imgBase64));
    const pool = [...withImg];
    // Fisher-Yates shuffle so each replay picks 70 fresh designs from the user's collection
    for (let i = pool.length - 1; i > 0; i--) {
      const j = Math.floor(Math.random() * (i + 1));
      [pool[i], pool[j]] = [pool[j], pool[i]];
    }
    return Array.from({ length: TOTAL_CARDS }, (_, i) => {
      const color = FALLBACK_COLORS[i % FALLBACK_COLORS.length];
      if (pool.length > 0) {
        return { src: pool[i % pool.length].imgBase64, color };
      }
      return { src: null, color };
    });
  }, [cards]);

  const onFinishRef = useRef(onFinish);
  useEffect(() => {
    onFinishRef.current = onFinish;
  }, [onFinish]);

  useEffect(() => {
    if (!ready) return;
    const t1 = window.setTimeout(() => setPhase('gather'), 60);
    const t2 = window.setTimeout(() => setPhase('title'), 2700);
    const t3 = window.setTimeout(() => setPhase('exit'), 4700);
    const t4 = window.setTimeout(() => onFinishRef.current(), 6950);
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
      {/* Full-screen 70-card bip! mosaic */}
      <div
        className="absolute inset-0 overflow-hidden will-change-transform"
        style={{
          transform: showTitle ? 'scale(0.965)' : 'scale(1)',
          opacity: showTitle ? 0.34 : 1,
          transition: 'opacity 760ms ease, transform 760ms cubic-bezier(0.22, 1, 0.36, 1)',
        }}
      >
        {slots.map((slot, i) => {
          const tile = tiles[i];
          const tx = gathered ? slot.ex : slot.sx;
          const ty = gathered ? slot.ey : slot.sy;
          const rot = gathered ? slot.erot : slot.srot;
          const scale = gathered ? 1 : 0.42;
          const opacity = gathered ? 0.98 : 0;

          return (
            <div
              key={i}
              className="absolute left-0 top-0 aspect-[1.586/1] overflow-hidden rounded-md border border-white/25 shadow-md will-change-transform"
              style={{
                width: `${slot.widthPct}%`,
                backgroundColor: tile.color,
                transform: `translate3d(${tx * 100}vw, ${ty * 100}vh, 0) translate(-50%, -50%) rotate(${rot}deg) scale(${scale})`,
                opacity,
                transition: `transform 720ms cubic-bezier(0.22, 1, 0.36, 1) ${slot.delay}ms, opacity 520ms ease ${slot.delay}ms`,
              }}
            >
              {tile.src ? (
                <img
                  src={tile.src}
                  alt=""
                  decoding="async"
                  referrerPolicy="no-referrer"
                  className="h-full w-full object-cover"
                />
              ) : (
                <div className="flex h-full w-full flex-col justify-between p-1">
                  <div className="h-1 w-4 rounded-full bg-white/45" />
                  <div className="flex items-end justify-between">
                    <div className="h-1 w-5 rounded-full bg-white/35" />
                    <span
                      className={`text-[7px] font-extrabold leading-none ${
                        tile.color === '#facc15' ? 'text-[#0a1628]' : 'text-white/95'
                      }`}
                    >
                      bip!
                    </span>
                  </div>
                </div>
              )}
            </div>
          );
        })}
      </div>

      {/* Soft center radial glow behind title so it reads crisply over the 70-card wall */}
      <div
        aria-hidden="true"
        className={`pointer-events-none absolute inset-0 bg-[radial-gradient(circle_at_center,rgba(0,48,135,0.82)_0%,rgba(0,82,204,0.35)_45%,rgba(0,0,0,0)_80%)] dark:bg-[radial-gradient(circle_at_center,rgba(10,22,40,0.88)_0%,rgba(10,22,40,0.42)_48%,rgba(0,0,0,0)_82%)] ${
          showTitle ? 'opacity-100' : 'opacity-0'
        }`}
        style={{ transition: 'opacity 700ms ease' }}
      />

      {/* Title emerging cleanly from the full-screen mosaic */}
      <div
        className={`relative z-10 flex flex-col items-center justify-center text-center px-6 ${
          showTitle ? 'opacity-100 scale-100 translate-y-0' : 'opacity-0 scale-75 translate-y-3'
        }`}
        style={{
          transition: 'opacity 720ms ease, transform 760ms cubic-bezier(0.22, 1, 0.36, 1)',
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
