import React from 'react';
import { Flame, Home, Search } from 'lucide-react';
import { UserProfile } from '../types/models';
import { ProfileAvatarView } from './ProfileAvatarView';

export type NavTab = 'home' | 'news' | 'search' | 'profile';

interface LiquidGlassNavBarProps {
  activeTab: NavTab;
  onChangeTab: (tab: NavTab) => void;
  profile: UserProfile;
  hidden?: boolean;
}

const MAIN_TABS: Array<{ id: Exclude<NavTab, 'search'>; label: string }> = [
  { id: 'home', label: 'Início' },
  { id: 'news', label: 'Novidades' },
  { id: 'profile', label: 'Perfil' },
];

export const LiquidGlassNavBar: React.FC<LiquidGlassNavBarProps> = ({
  activeTab,
  onChangeTab,
  profile,
  hidden = false,
}) => {
  const trackRef = React.useRef<HTMLDivElement | null>(null);
  const [compact, setCompact] = React.useState(false);
  const lastScrollRef = React.useRef(0);

  // Smooth minimize on scroll down (exact iOS 26 Photos/Safari behavior)
  React.useEffect(() => {
    const onScroll = () => {
      const y = window.scrollY;
      const delta = y - lastScrollRef.current;
      if (y > 80 && delta > 5) {
        setCompact(true);
      } else if (y < 40 || delta < -5) {
        setCompact(false);
      }
      lastScrollRef.current = y;
    };
    window.addEventListener('scroll', onScroll, { passive: true });
    return () => window.removeEventListener('scroll', onScroll);
  }, []);

  React.useEffect(() => {
    setCompact(false);
  }, [activeTab]);

  const isSearchActive = activeTab === 'search';
  const mainActiveIdx = MAIN_TABS.findIndex((t) => t.id === activeTab);

  // Real damped-spring physics for sliding glass pill inside the left capsule
  const posRef = React.useRef(mainActiveIdx >= 0 ? mainActiveIdx : 0);
  const velRef = React.useRef(0);
  const targetRef = React.useRef(mainActiveIdx >= 0 ? mainActiveIdx : 0);
  const liftRef = React.useRef(0);
  const liftVelRef = React.useRef(0);
  const liftTargetRef = React.useRef(0);
  const rafRef = React.useRef<number | null>(null);
  const isDraggingRef = React.useRef(false);
  const pointerIdRef = React.useRef<number | null>(null);
  const dragMovedRef = React.useRef(false);
  const startXRef = React.useRef(0);

  const [spring, setSpring] = React.useState({
    pos: mainActiveIdx >= 0 ? mainActiveIdx : 0,
    vel: 0,
    lift: 0,
    hoveredIdx: mainActiveIdx,
  });

  const startSpring = React.useCallback(() => {
    if (rafRef.current !== null) return;
    let lastTime = performance.now();

    const step = (now: number) => {
      const dt = Math.min(0.032, Math.max(0.004, (now - lastTime) / 1000));
      lastTime = now;

      const stiffness = isDraggingRef.current ? 480 : 320;
      const damping = isDraggingRef.current ? 30 : 21;
      const acc = (targetRef.current - posRef.current) * stiffness - velRef.current * damping;
      velRef.current += acc * dt;
      posRef.current += velRef.current * dt;

      const liftAcc = (liftTargetRef.current - liftRef.current) * 320 - liftVelRef.current * 21;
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
        MAIN_TABS.length - 1,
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
    if (mainActiveIdx < 0) return;
    targetRef.current = mainActiveIdx;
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
  }, [mainActiveIdx, startSpring]);

  React.useEffect(() => {
    return () => {
      if (rafRef.current !== null) cancelAnimationFrame(rafRef.current);
    };
  }, []);

  const getRatioFromX = (clientX: number) => {
    const el = trackRef.current;
    if (!el) return 0;
    const rect = el.getBoundingClientRect();
    const raw = (clientX - rect.left) / Math.max(1, rect.width);
    return Math.min(MAIN_TABS.length - 1, Math.max(0, raw * MAIN_TABS.length - 0.5));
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
      MAIN_TABS.length - 1,
      Math.max(0, Math.round(getRatioFromX(e.clientX))),
    );
    pointerIdRef.current = null;
    isDraggingRef.current = false;
    targetRef.current = idx;
    liftTargetRef.current = 0;
    startSpring();

    const nextTab = MAIN_TABS[idx].id;
    if (nextTab !== activeTab) {
      onChangeTab(nextTab);
    }
  };

  const count = MAIN_TABS.length;
  const tabPct = 100 / count;
  const speed = Math.min(1, Math.abs(spring.vel) / 9);
  const lift = Math.max(0, spring.lift);

  return (
    <nav
      aria-label="Navegação principal"
      className={`fixed left-1/2 -translate-x-1/2 z-40 flex items-center justify-center gap-3 select-none touch-none transition-all duration-350 ease-[cubic-bezier(0.22,1,0.36,1)] ${
        hidden ? 'opacity-0 translate-y-12 pointer-events-none' : 'opacity-100 translate-y-0'
      }`}
      style={{
        bottom: 'max(1rem, env(safe-area-inset-bottom))',
        width: compact ? 'min(calc(100% - 88px), 270px)' : 'min(calc(100% - 28px), 368px)',
      }}
    >
      {/* Left main capsule — exact iOS 26 Photos / App Store Liquid Glass pill */}
      <div
        ref={trackRef}
        onPointerDown={handlePointerDown}
        onPointerMove={handlePointerMove}
        onPointerUp={handlePointerEnd}
        onPointerCancel={handlePointerEnd}
        className="relative flex-1 rounded-full liquid-glass-bar cursor-grab active:cursor-grabbing transition-all duration-300 ease-[cubic-bezier(0.22,1,0.36,1)]"
        style={{ padding: compact ? '3px' : '5px' }}
      >
        {/* Live optical refraction glare following the active/dragged droplet */}
        {!isSearchActive && (
          <div
            aria-hidden="true"
            className="pointer-events-none absolute inset-0 rounded-full z-0"
            style={{
              background: `radial-gradient(92px circle at ${((spring.pos + 0.5) * tabPct).toFixed(
                1,
              )}% 50%, rgba(120, 195, 255, ${(0.16 + lift * 0.22).toFixed(
                2,
              )}) 0%, rgba(255,255,255,0.06) 42%, transparent 72%)`,
            }}
          />
        )}

        {/* Sliding glass droplet pill strictly behind icons (z-0) */}
        {!isSearchActive && (
          <div
            aria-hidden="true"
            className="pointer-events-none absolute rounded-full will-change-transform z-0"
            style={{
              top: compact ? '3px' : '5px',
              bottom: compact ? '3px' : '5px',
              width: `calc(${tabPct}% - 2px)`,
              left: `calc(${spring.pos * tabPct}% + 1px)`,
              transform: `scaleX(${(1 + lift * 0.09 + speed * 0.16).toFixed(3)}) scaleY(${(
                1 + lift * 0.14 - speed * 0.05
              ).toFixed(3)})`,
              background:
                lift > 0.15
                  ? 'linear-gradient(180deg, rgba(255,255,255,0.38) 0%, rgba(200,225,255,0.16) 52%, rgba(255,255,255,0.22) 100%)'
                  : 'linear-gradient(180deg, rgba(255,255,255,0.26) 0%, rgba(255,255,255,0.10) 56%, rgba(255,255,255,0.14) 100%)',
              boxShadow:
                lift > 0.15
                  ? `inset 0 1.5px 0.75px rgba(255,255,255,0.88),
                     inset 0 -1.25px 1px rgba(255,255,255,0.32),
                     inset ${(-3 * Math.sign(spring.vel || 1)).toFixed(1)}px 0 10px rgba(41,151,255,0.58),
                     inset ${(2 * Math.sign(spring.vel || 1)).toFixed(1)}px 0 8px rgba(180,225,255,0.34),
                     0 0 0 0.85px rgba(255,255,255,0.48),
                     0 8px 22px rgba(0,0,0,0.48)`
                  : 'inset 0 1px 0 rgba(255,255,255,0.58), inset 0 -0.75px 0 rgba(255,255,255,0.2), 0 0 0 0.65px rgba(255,255,255,0.24), 0 4px 14px rgba(0,0,0,0.34)',
            }}
          >
            <div className="absolute inset-x-2.5 top-[1px] h-[42%] rounded-full bg-gradient-to-b from-white/50 to-transparent" />
          </div>
        )}

        {/* Large crisp readable icons & labels strictly above the lens (z-10) */}
        <div className="relative z-10 grid grid-cols-3 items-center">
          {MAIN_TABS.map((tab, idx) => {
            const isFocused = !isSearchActive && idx === spring.hoveredIdx;
            const colorClass = isFocused ? 'text-[#2997FF]' : 'text-white/90';
            const dist = Math.abs(spring.pos - idx);
            const iconScale =
              !isSearchActive ? 1 + Math.max(0, 1 - dist * 1.4) * (0.04 + lift * 0.12) : 1;

            return (
              <button
                key={tab.id}
                type="button"
                onClick={() => {
                  if (compact) setCompact(false);
                  if (!dragMovedRef.current && tab.id !== activeTab) {
                    onChangeTab(tab.id);
                  }
                }}
                aria-label={tab.label}
                aria-current={tab.id === activeTab ? 'page' : undefined}
                className="flex flex-col items-center justify-center rounded-full focus-visible:outline-none transition-all duration-300"
                style={{ height: compact ? '42px' : '54px' }}
              >
                <div
                  className="flex flex-col items-center justify-center will-change-transform"
                  style={{
                    transform: `scale(${iconScale.toFixed(3)})`,
                    gap: compact ? '0px' : '3px',
                  }}
                >
                  {tab.id === 'home' && (
                    <Home
                      className={`w-[22px] h-[22px] transition-colors duration-150 ${colorClass}`}
                      strokeWidth={isFocused ? 2.4 : 1.95}
                    />
                  )}
                  {tab.id === 'news' && (
                    <Flame
                      className={`w-[22px] h-[22px] transition-colors duration-150 ${colorClass}`}
                      strokeWidth={isFocused ? 2.4 : 1.95}
                    />
                  )}
                  {tab.id === 'profile' && (
                    <ProfileAvatarView
                      avatar={profile.avatarEmoji}
                      colorIndex={profile.colorIndex}
                      name={profile.name}
                      size={22}
                      rounded="rounded-full"
                      borderWhite={isFocused}
                    />
                  )}
                  <span
                    className={`text-[11px] font-semibold tracking-tight leading-none overflow-hidden transition-all duration-250 ${colorClass}`}
                    style={{
                      maxHeight: compact ? '0px' : '14px',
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

      {/* Separate circular Liquid Glass Search button (exact iOS 26 Photos layout) */}
      <button
        type="button"
        onClick={() => {
          if (compact) setCompact(false);
          onChangeTab('search');
        }}
        aria-label="Buscar"
        aria-current={isSearchActive ? 'page' : undefined}
        className={`rounded-full liquid-glass-bar flex items-center justify-center shrink-0 transition-all duration-300 ease-[cubic-bezier(0.22,1,0.36,1)] active:scale-90 ${
          isSearchActive
            ? 'text-[#2997FF] ring-1 ring-white/40'
            : 'text-white/95 hover:text-white'
        }`}
        style={{
          width: compact ? '48px' : '64px',
          height: compact ? '48px' : '64px',
          boxShadow: isSearchActive
            ? 'inset 0 1px 0.75px rgba(255,255,255,0.65), inset 0 0 18px rgba(10,132,255,0.28), 0 14px 36px rgba(0,0,0,0.75)'
            : undefined,
        }}
      >
        <Search
          className={`relative z-10 ${compact ? 'w-[21px] h-[21px]' : 'w-[24px] h-[24px]'}`}
          strokeWidth={isSearchActive ? 2.5 : 2.1}
        />
      </button>
    </nav>
  );
};
