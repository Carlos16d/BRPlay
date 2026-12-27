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

  // Real-time spring physics state for iOS 26 fluid droplet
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

  const [renderState, setRenderState] = React.useState({
    pos: activeIndex,
    vel: 0,
    lift: 0,
    dragging: false,
    hoveredIdx: activeIndex,
  });

  const startSpring = React.useCallback(() => {
    if (rafRef.current !== null) return;
    let lastTime = performance.now();

    const step = (now: number) => {
      const dt = Math.min(0.032, Math.max(0.004, (now - lastTime) / 1000));
      lastTime = now;

      // Damped spring for horizontal pill position
      const stiffness = isDraggingRef.current ? 460 : 300;
      const damping = isDraggingRef.current ? 30 : 21;
      const force = (targetRef.current - posRef.current) * stiffness;
      const acc = force - velRef.current * damping;
      velRef.current += acc * dt;
      posRef.current += velRef.current * dt;

      // Damped spring for optical bubble lift (swells outside capsule like iOS 26)
      const liftForce = (liftTargetRef.current - liftRef.current) * 320;
      const liftAcc = liftForce - liftVelRef.current * 20;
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

      setRenderState({
        pos: posRef.current,
        vel: velRef.current,
        lift: liftRef.current,
        dragging: isDraggingRef.current,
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

  // Sync spring target whenever activeTab changes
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
      }, 210);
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
  const speed = Math.min(1, Math.abs(renderState.vel) / 8);
  const lift = Math.max(0, renderState.lift);

  // Squash & stretch matching iOS 26 liquid lens bubble
  const scaleX = 1 + lift * 0.1 + speed * 0.16;
  const scaleY = 1 + lift * 0.24 - speed * 0.05;
  const sheenOpacity = Math.min(1, lift * 0.85 + speed * 0.65);

  return (
    <nav
      aria-label="Navegação principal"
      className="fixed safe-bottom-nav left-1/2 -translate-x-1/2 z-40 w-[calc(100%-26px)] max-w-[400px] select-none touch-none"
    >
      {/* Hidden SVG refraction filter definition for liquid glass optics */}
      <svg className="sr-only" aria-hidden="true" width="0" height="0">
        <defs>
          <filter id="brplay-liquid-lens" x="-15%" y="-15%" width="130%" height="130%">
            <feTurbulence
              type="fractalNoise"
              baseFrequency="0.014"
              numOctaves="2"
              seed="7"
              result="noise"
            />
            <feDisplacementMap
              in="SourceGraphic"
              in2="noise"
              scale="6"
              xChannelSelector="R"
              yChannelSelector="G"
            />
          </filter>
        </defs>
      </svg>

      <div
        ref={trackRef}
        onPointerDown={handlePointerDown}
        onPointerMove={handlePointerMove}
        onPointerUp={handlePointerEnd}
        onPointerCancel={handlePointerEnd}
        className="relative liquid-glass-bar rounded-full p-[5px] cursor-grab active:cursor-grabbing overflow-visible"
      >
        {/* Active/dragging iOS 26 Liquid Glass bubble lens */}
        <div
          aria-hidden="true"
          className="pointer-events-none absolute top-[5px] bottom-[5px] rounded-full will-change-transform"
          style={{
            width: `calc(${tabPct}% - 2px)`,
            left: `calc(${renderState.pos * tabPct}% + 1px)`,
            transform: `scaleX(${scaleX.toFixed(3)}) scaleY(${scaleY.toFixed(3)})`,
            transformOrigin: 'center center',
            zIndex: lift > 0.25 ? 25 : 5,
            background:
              lift > 0.15
                ? `radial-gradient(ellipse at 50% 10%, rgba(255,255,255,${(
                    0.22 + lift * 0.12
                  ).toFixed(2)}) 0%, rgba(255,255,255,${(0.05 + lift * 0.04).toFixed(
                    2,
                  )}) 55%, rgba(0,0,0,0.08) 100%)`
                : 'linear-gradient(180deg, rgba(255,255,255,0.18) 0%, rgba(255,255,255,0.08) 100%)',
            backdropFilter:
              lift > 0.15
                ? 'blur(6px) saturate(240%) brightness(1.18)'
                : 'blur(14px) saturate(190%) brightness(1.08)',
            WebkitBackdropFilter:
              lift > 0.15
                ? 'blur(6px) saturate(240%) brightness(1.18)'
                : 'blur(14px) saturate(190%) brightness(1.08)',
            boxShadow:
              lift > 0.15
                ? `inset 0 1.5px 1.5px rgba(255,255,255,${(0.68 + lift * 0.2).toFixed(
                    2,
                  )}),
                   inset 0 -1.5px 2px rgba(255,255,255,0.28),
                   inset ${(-3 * Math.sign(renderState.vel || 1)).toFixed(1)}px 0 9px rgba(10,132,255,${(
                     sheenOpacity * 0.55
                   ).toFixed(2)}),
                   inset ${(3 * Math.sign(renderState.vel || 1)).toFixed(1)}px 0 9px rgba(255,159,10,${(
                     sheenOpacity * 0.35
                   ).toFixed(2)}),
                   0 0 0 0.75px rgba(255,255,255,0.34),
                   0 12px 30px rgba(0,0,0,0.65)`
                : `inset 0 1px 0 rgba(255,255,255,0.36),
                   inset 0 -0.5px 0 rgba(255,255,255,0.1),
                   0 0 0 0.5px rgba(255,255,255,0.18)`,
          }}
        >
          {/* Curved specular dome top arc */}
          <div
            className="absolute inset-x-3 top-[1.5px] h-[34%] rounded-full bg-gradient-to-b from-white/45 to-transparent"
            style={{ opacity: 0.45 + lift * 0.45 }}
          />
          {/* Subtle bottom caustic reflection when bubble lifts */}
          <div
            className="absolute inset-x-4 bottom-[2px] h-[22%] rounded-full bg-gradient-to-t from-white/25 to-transparent"
            style={{ opacity: sheenOpacity * 0.7 }}
          />
        </div>

        {/* Tab buttons */}
        <div className="relative z-10 grid grid-cols-4 items-center">
          {TABS.map((tab, idx) => {
            const isFocused = idx === renderState.hoveredIdx;
            const iconColor = isFocused ? 'text-[#2997FF]' : 'text-white/85';
            const labelColor = isFocused ? 'text-[#2997FF]' : 'text-white/80';
            const dist = Math.abs(renderState.pos - idx);
            const magnetScale =
              1 + Math.max(0, 1 - dist * 1.4) * (0.04 + lift * 0.14);

            return (
              <button
                key={tab.id}
                type="button"
                onClick={() => {
                  if (!dragMovedRef.current && tab.id !== activeTab) {
                    onChangeTab(tab.id);
                  }
                }}
                aria-current={idx === activeIndex ? 'page' : undefined}
                className="flex flex-col items-center justify-center h-[52px] rounded-full focus-visible:outline-none"
              >
                <div
                  className="flex flex-col items-center justify-center gap-[3px] will-change-transform"
                  style={{
                    transform: `scale(${magnetScale.toFixed(3)})`,
                  }}
                >
                  {tab.id === 'home' && (
                    <Home
                      className={`w-[22px] h-[22px] transition-colors duration-150 ${iconColor}`}
                      strokeWidth={isFocused ? 2.3 : 1.8}
                    />
                  )}
                  {tab.id === 'news' && (
                    <Flame
                      className={`w-[22px] h-[22px] transition-colors duration-150 ${iconColor}`}
                      strokeWidth={isFocused ? 2.3 : 1.8}
                    />
                  )}
                  {tab.id === 'search' && (
                    <Search
                      className={`w-[22px] h-[22px] transition-colors duration-150 ${iconColor}`}
                      strokeWidth={isFocused ? 2.3 : 1.8}
                    />
                  )}
                  {tab.id === 'profile' && (
                    <ProfileAvatarView
                      avatar={profile.avatarEmoji}
                      colorIndex={profile.colorIndex}
                      name={profile.name}
                      size={22}
                      rounded="rounded-md"
                      borderWhite={isFocused}
                    />
                  )}
                  <span
                    className={`text-[10px] font-semibold tracking-tight leading-none transition-colors duration-150 ${labelColor}`}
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
