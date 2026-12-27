import React from 'react';
import { Flame, Home, Search } from 'lucide-react';
import { UserProfile } from '../types/models';
import { ProfileAvatarView } from './ProfileAvatarView';

export type NavTab = 'home' | 'news' | 'search' | 'profile';

interface LiquidGlassNavBarProps {
  activeTab: NavTab;
  onChangeTab: (tab: NavTab) => void;
  profile: UserProfile;
}

const TABS: Array<{ id: NavTab; label: string }> = [
  { id: 'home', label: 'Início' },
  { id: 'news', label: 'Novidades' },
  { id: 'search', label: 'Buscar' },
  { id: 'profile', label: 'Perfil' },
];

export const LiquidGlassNavBar: React.FC<LiquidGlassNavBarProps> = ({
  activeTab,
  onChangeTab,
  profile,
}) => {
  const trackRef = React.useRef<HTMLDivElement | null>(null);
  const activeIndex = Math.max(
    0,
    TABS.findIndex((t) => t.id === activeTab),
  );

  // Compact minimize on scroll down (exact iOS 26 behavior)
  const [compact, setCompact] = React.useState(false);
  const lastScrollRef = React.useRef(0);

  React.useEffect(() => {
    const onScroll = () => {
      const y = window.scrollY;
      const delta = y - lastScrollRef.current;
      if (y > 90 && delta > 6) {
        setCompact(true);
      } else if (y < 40 || delta < -6) {
        setCompact(false);
      }
      lastScrollRef.current = y;
    };
    window.addEventListener('scroll', onScroll, { passive: true });
    return () => window.removeEventListener('scroll', onScroll);
  }, []);

  // Reset compact when switching tabs
  React.useEffect(() => {
    setCompact(false);
  }, [activeTab]);

  // Real-time spring physics for sliding pill lens (ALWAYS behind icons!)
  const posRef = React.useRef(activeIndex);
  const velRef = React.useRef(0);
  const targetRef = React.useRef(activeIndex);
  const liftRef = React.useRef(0);
  const liftVelRef = React.useRef(0);
  const liftTargetRef = React.useRef(0);
  const rafRef = React.useRef<number | null>(null);
  const isDraggingRef = React.useRef(false);
  const pointerIdRef = React.useRef<number | null>(null);
  const dragMovedRef = React.useRef(false);
  const startXRef = React.useRef(0);

  const [spring, setSpring] = React.useState({
    pos: activeIndex,
    vel: 0,
    lift: 0,
    hoveredIdx: activeIndex,
  });

  const startSpring = React.useCallback(() => {
    if (rafRef.current !== null) return;
    let lastTime = performance.now();

    const step = (now: number) => {
      const dt = Math.min(0.032, Math.max(0.004, (now - lastTime) / 1000));
      lastTime = now;

      const stiffness = isDraggingRef.current ? 480 : 320;
      const damping = isDraggingRef.current ? 30 : 22;
      const acc = (targetRef.current - posRef.current) * stiffness - velRef.current * damping;
      velRef.current += acc * dt;
      posRef.current += velRef.current * dt;

      const liftAcc = (liftTargetRef.current - liftRef.current) * 320 - liftVelRef.current * 22;
      liftVelRef.current += liftAcc * dt;
      liftRef.current += liftVelRef.current * dt;

      const settledPos =
        Math.abs(targetRef.current - posRef.current) < 0.002 &&
        Math.abs(velRef.current) < 0.004;
      const settledLift =
        Math.abs(liftTargetRef.current - liftRef.current) < 0.004 &&
        Math.abs(liftVelRef.current) < 0.004;

      if (settledPos && !isDraggingRef.current) {
        posRef.current = targetRef.current;
        velRef.current = 0;
      }
      if (settledLift && !isDraggingRef.current) {
        liftRef.current = liftTargetRef.current;
        liftVelRef.current = 0;
      }

      const hoveredIdx = Math.min(
        TABS.length - 1,
        Math.max(0, Math.round(posRef.current)),
      );

      setSpring({
        pos: posRef.current,
        vel: velRef.current,
        lift: liftRef.current,
        hoveredIdx,
      });

      if (isDraggingRef.current || !settledPos || !settledLift) {
        rafRef.current = requestAnimationFrame(step);
      } else {
        rafRef.current = null;
      }
    };

    rafRef.current = requestAnimationFrame(step);
  }, []);

  React.useEffect(() => {
    targetRef.current = activeIndex;
    if (!isDraggingRef.current) {
      liftTargetRef.current = 1;
      startSpring();
      const t = window.setTimeout(() => {
        if (!isDraggingRef.current) {
          liftTargetRef.current = 0;
          startSpring();
        }
      }, 190);
      return () => window.clearTimeout(t);
    }
  }, [activeIndex, startSpring]);

  React.useEffect(() => {
    return () => {
      if (rafRef.current !== null) cancelAnimationFrame(rafRef.current);
    };
  }, []);

  const getRatioFromX = (clientX: number) => {
    const el = trackRef.current;
    if (!el) return activeIndex;
    const rect = el.getBoundingClientRect();
    const raw = (clientX - rect.left) / Math.max(1, rect.width);
    return Math.min(TABS.length - 1, Math.max(0, raw * TABS.length - 0.5));
  };

  const handlePointerDown = (e: React.PointerEvent<HTMLDivElement>) => {
    if (compact) setCompact(false);
    pointerIdRef.current = e.pointerId;
    startXRef.current = e.clientX;
    dragMovedRef.current = false;
    isDraggingRef.current = true;
    e.currentTarget.setPointerCapture(e.pointerId);
    targetRef.current = getRatioFromX(e.clientX);
    liftTargetRef.current = 1;
    startSpring();
  };

  const handlePointerMove = (e: React.PointerEvent<HTMLDivElement>) => {
    if (!isDraggingRef.current || pointerIdRef.current !== e.pointerId) return;
    if (Math.abs(e.clientX - startXRef.current) > 4) {
      dragMovedRef.current = true;
    }
    targetRef.current = getRatioFromX(e.clientX);
    startSpring();
  };

  const handlePointerEnd = (e: React.PointerEvent<HTMLDivElement>) => {
    if (!isDraggingRef.current || pointerIdRef.current !== e.pointerId) return;
    if (e.currentTarget.hasPointerCapture(e.pointerId)) {
      e.currentTarget.releasePointerCapture(e.pointerId);
    }
    const idx = Math.min(
      TABS.length - 1,
      Math.max(0, Math.round(getRatioFromX(e.clientX))),
    );
    pointerIdRef.current = null;
    isDraggingRef.current = false;
    targetRef.current = idx;
    liftTargetRef.current = 0;
    startSpring();

    const nextTab = TABS[idx].id;
    if (nextTab !== activeTab) {
      onChangeTab(nextTab);
    }
  };

  const count = TABS.length;
  const tabPct = 100 / count;
  const speed = Math.min(1, Math.abs(spring.vel) / 9);
  const lift = Math.max(0, spring.lift);

  const lensScaleX = 1 + lift * 0.08 + speed * 0.14;
  const lensScaleY = 1 + lift * 0.14 - speed * 0.04;

  return (
    <nav
      aria-label="Navegação principal"
      className="fixed left-1/2 -translate-x-1/2 z-40 select-none touch-none transition-all duration-300 ease-[cubic-bezier(0.22,1,0.36,1)]"
      style={{
        bottom: 'max(0.65rem, env(safe-area-inset-bottom))',
        width: compact ? 'min(calc(100% - 110px), 232px)' : 'min(calc(100% - 48px), 336px)',
      }}
    >
      <div
        ref={trackRef}
        onPointerDown={handlePointerDown}
        onPointerMove={handlePointerMove}
        onPointerUp={handlePointerEnd}
        onPointerCancel={handlePointerEnd}
        className="relative rounded-full cursor-grab active:cursor-grabbing transition-all duration-300 ease-[cubic-bezier(0.22,1,0.36,1)] liquid-glass-bar"
        style={{
          padding: compact ? '3px' : '4px',
        }}
      >
        {/* Sliding glass pill — ALWAYS strictly behind icons (z-0) so icons are never obscured */}
        <div
          aria-hidden="true"
          className="pointer-events-none absolute rounded-full will-change-transform z-0"
          style={{
            top: compact ? '3px' : '4px',
            bottom: compact ? '3px' : '4px',
            width: `calc(${tabPct}% - 2px)`,
            left: `calc(${spring.pos * tabPct}% + 1px)`,
            transform: `scaleX(${lensScaleX.toFixed(3)}) scaleY(${lensScaleY.toFixed(3)})`,
            background:
              lift > 0.15
                ? `linear-gradient(180deg, rgba(255,255,255,0.28) 0%, rgba(255,255,255,0.12) 100%)`
                : `linear-gradient(180deg, rgba(255,255,255,0.19) 0%, rgba(255,255,255,0.09) 100%)`,
            boxShadow:
              lift > 0.15
                ? `inset 0 1px 0.5px rgba(255,255,255,0.65),
                   inset 0 -1px 1px rgba(255,255,255,0.18),
                   inset ${(-2.5 * Math.sign(spring.vel || 1)).toFixed(1)}px 0 8px rgba(10,132,255,0.42),
                   0 0 0 0.75px rgba(255,255,255,0.32),
                   0 6px 18px rgba(0,0,0,0.45)`
                : `inset 0 0.75px 0 rgba(255,255,255,0.34),
                   0 0 0 0.5px rgba(255,255,255,0.14)`,
          }}
        >
          {/* Crisp top curved specular highlight */}
          <div className="absolute inset-x-2.5 top-[1px] h-[38%] rounded-full bg-gradient-to-b from-white/35 to-transparent" />
        </div>

        {/* Crisp icons & labels strictly above the lens (z-10) */}
        <div className="relative z-10 grid grid-cols-4 items-center">
          {TABS.map((tab, idx) => {
            const isFocused = idx === spring.hoveredIdx;
            const colorClass = isFocused ? 'text-[#2997FF]' : 'text-white/85';
            const dist = Math.abs(spring.pos - idx);
            const iconScale = 1 + Math.max(0, 1 - dist * 1.4) * (0.04 + lift * 0.12);

            return (
              <button
                key={tab.id}
                type="button"
                onClick={() => {
                  if (compact) {
                    setCompact(false);
                  }
                  if (!dragMovedRef.current && tab.id !== activeTab) {
                    onChangeTab(tab.id);
                  }
                }}
                aria-label={tab.label}
                aria-current={idx === activeIndex ? 'page' : undefined}
                className="flex flex-col items-center justify-center rounded-full focus-visible:outline-none transition-all duration-300"
                style={{
                  height: compact ? '38px' : '46px',
                }}
              >
                <div
                  className="flex flex-col items-center justify-center will-change-transform"
                  style={{
                    transform: `scale(${iconScale.toFixed(3)})`,
                    gap: compact ? '0px' : '2px',
                  }}
                >
                  {tab.id === 'home' && (
                    <Home
                      className={`w-[19px] h-[19px] transition-colors duration-150 ${colorClass}`}
                      strokeWidth={isFocused ? 2.4 : 1.9}
                    />
                  )}
                  {tab.id === 'news' && (
                    <Flame
                      className={`w-[19px] h-[19px] transition-colors duration-150 ${colorClass}`}
                      strokeWidth={isFocused ? 2.4 : 1.9}
                    />
                  )}
                  {tab.id === 'search' && (
                    <Search
                      className={`w-[19px] h-[19px] transition-colors duration-150 ${colorClass}`}
                      strokeWidth={isFocused ? 2.4 : 1.9}
                    />
                  )}
                  {tab.id === 'profile' && (
                    <ProfileAvatarView
                      avatar={profile.avatarEmoji}
                      colorIndex={profile.colorIndex}
                      name={profile.name}
                      size={19}
                      rounded="rounded-full"
                      borderWhite={isFocused}
                    />
                  )}
                  <span
                    className={`text-[9.5px] font-semibold tracking-tight leading-none overflow-hidden transition-all duration-250 ${colorClass}`}
                    style={{
                      maxHeight: compact ? '0px' : '12px',
                      opacity: compact ? 0 : 1,
                      transform: compact ? 'translateY(3px)' : 'translateY(0)',
                    }}
                  >
                    {tab.label}
                  </span>
                </div>
              </button>
            );
          })}
        </div>
      </div>
    </nav>
  );
};
