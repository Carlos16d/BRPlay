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
  const [isDragging, setIsDragging] = React.useState(false);
  const [dragCenterPct, setDragCenterPct] = React.useState<number | null>(null);
  const [hoveredIndex, setHoveredIndex] = React.useState<number | null>(null);
  const [stretch, setStretch] = React.useState(1);
  const [pulseActive, setPulseActive] = React.useState(false);
  const lastXRef = React.useRef<number | null>(null);
  const pulseTimerRef = React.useRef<number | null>(null);
  const pointerIdRef = React.useRef<number | null>(null);

  const activeIndex = Math.max(
    0,
    TABS.findIndex((t) => t.id === activeTab),
  );
  const tabCount = TABS.length;
  const tabWidthPct = 100 / tabCount;

  const triggerPulse = React.useCallback(() => {
    setPulseActive(true);
    if (pulseTimerRef.current !== null) {
      window.clearTimeout(pulseTimerRef.current);
    }
    pulseTimerRef.current = window.setTimeout(() => {
      setPulseActive(false);
      pulseTimerRef.current = null;
    }, 340);
  }, []);

  React.useEffect(() => {
    return () => {
      if (pulseTimerRef.current !== null) {
        window.clearTimeout(pulseTimerRef.current);
      }
    };
  }, []);

  const getIndexFromClientX = (clientX: number) => {
    const el = trackRef.current;
    if (!el) return { pct: (activeIndex + 0.5) * tabWidthPct, index: activeIndex };
    const rect = el.getBoundingClientRect();
    const rawRatio = (clientX - rect.left) / Math.max(1, rect.width);
    const clampedRatio = Math.min(1 - 0.5 / tabCount, Math.max(0.5 / tabCount, rawRatio));
    const idx = Math.min(tabCount - 1, Math.max(0, Math.floor(rawRatio * tabCount)));
    return { pct: clampedRatio * 100, index: idx };
  };

  const handlePointerDown = (e: React.PointerEvent<HTMLDivElement>) => {
    // Allow direct scrubbing across the pill like iOS 26 Liquid Glass
    pointerIdRef.current = e.pointerId;
    e.currentTarget.setPointerCapture(e.pointerId);
    const { pct, index } = getIndexFromClientX(e.clientX);
    lastXRef.current = e.clientX;
    setIsDragging(true);
    setDragCenterPct(pct);
    setHoveredIndex(index);
    setStretch(1.06);
  };

  const handlePointerMove = (e: React.PointerEvent<HTMLDivElement>) => {
    if (!isDragging || pointerIdRef.current !== e.pointerId) return;
    const { pct, index } = getIndexFromClientX(e.clientX);
    if (lastXRef.current !== null) {
      const dx = Math.abs(e.clientX - lastXRef.current);
      setStretch(Math.min(1.26, 1.04 + dx * 0.015));
    }
    lastXRef.current = e.clientX;
    setDragCenterPct(pct);
    setHoveredIndex(index);
  };

  const finishDrag = (e: React.PointerEvent<HTMLDivElement>) => {
    if (!isDragging || pointerIdRef.current !== e.pointerId) return;
    const { index } = getIndexFromClientX(e.clientX);
    if (e.currentTarget.hasPointerCapture(e.pointerId)) {
      e.currentTarget.releasePointerCapture(e.pointerId);
    }
    pointerIdRef.current = null;
    lastXRef.current = null;
    setIsDragging(false);
    setDragCenterPct(null);
    setHoveredIndex(null);
    setStretch(1);
    const nextTab = TABS[index].id;
    if (nextTab !== activeTab) {
      triggerPulse();
      onChangeTab(nextTab);
    }
  };

  const lensCenterPct =
    dragCenterPct !== null ? dragCenterPct : (activeIndex + 0.5) * tabWidthPct;
  const lensElevated = isDragging || pulseActive;
  const focusedIdx = hoveredIndex !== null ? hoveredIndex : activeIndex;

  return (
    <nav
      aria-label="Navegação principal"
      className="fixed safe-bottom-nav left-1/2 -translate-x-1/2 z-40 w-[calc(100%-28px)] max-w-[420px] select-none touch-none"
    >
      <div
        ref={trackRef}
        onPointerDown={handlePointerDown}
        onPointerMove={handlePointerMove}
        onPointerUp={finishDrag}
        onPointerCancel={finishDrag}
        className="relative liquid-glass-bar rounded-full px-1.5 py-1.5 cursor-grab active:cursor-grabbing"
      >
        {/* Lente Liquid Glass deslizante com borda cromática refrativa */}
        <div
          aria-hidden="true"
          className="pointer-events-none absolute top-1.5 bottom-1.5 rounded-full"
          style={{
            width: `calc(${tabWidthPct}% - 4px)`,
            left: `calc(${lensCenterPct}% - ${tabWidthPct / 2}% + 2px)`,
            transform: `scaleX(${lensElevated ? stretch : 1}) scaleY(${lensElevated ? 1.1 : 1})`,
            transition: isDragging
              ? 'transform 120ms ease-out'
              : 'left 420ms cubic-bezier(0.22, 1.28, 0.36, 1), transform 320ms cubic-bezier(0.22, 1.35, 0.36, 1)',
          }}
        >
          <div
            className={`w-full h-full rounded-full relative overflow-hidden liquid-glass-lens ${
              lensElevated ? 'liquid-glass-lens-active' : ''
            }`}
          >
            {/* Reflexo prismático nas bordas quando em movimento */}
            <div
              className="absolute inset-0 rounded-full liquid-prism-ring transition-opacity duration-250"
              style={{ opacity: lensElevated ? 0.92 : 0.22 }}
            />
            {/* Brilho especular superior */}
            <div className="absolute inset-x-3 top-0.5 h-[36%] rounded-full bg-gradient-to-b from-white/35 to-transparent" />
          </div>
        </div>

        {/* Botões das abas */}
        <div className="relative z-10 grid grid-cols-4 items-center">
          {TABS.map((tab, idx) => {
            const isActive = idx === activeIndex;
            const isFocused = idx === focusedIdx;
            const scaleBoost = lensElevated && isFocused ? 1.1 : isActive ? 1.03 : 1;

            return (
              <button
                key={tab.id}
                type="button"
                onClick={() => {
                  if (tab.id !== activeTab) {
                    triggerPulse();
                    onChangeTab(tab.id);
                  }
                }}
                aria-current={isActive ? 'page' : undefined}
                className="flex flex-col items-center justify-center gap-0.5 h-[50px] rounded-full transition-colors focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-white/60"
              >
                <div
                  className="flex flex-col items-center justify-center gap-0.5 transition-transform duration-200"
                  style={{ transform: `scale(${scaleBoost})` }}
                >
                  {tab.id === 'home' && (
                    <Home
                      className={`w-[21px] h-[21px] transition-colors ${
                        isFocused
                          ? 'text-[#FF454F] drop-shadow-[0_0_8px_rgba(229,9,20,0.45)]'
                          : 'text-white/75'
                      }`}
                      strokeWidth={isFocused ? 2.4 : 1.9}
                    />
                  )}
                  {tab.id === 'news' && (
                    <Flame
                      className={`w-[21px] h-[21px] transition-colors ${
                        isFocused
                          ? 'text-[#FF454F] drop-shadow-[0_0_8px_rgba(229,9,20,0.45)]'
                          : 'text-white/75'
                      }`}
                      strokeWidth={isFocused ? 2.4 : 1.9}
                    />
                  )}
                  {tab.id === 'search' && (
                    <Search
                      className={`w-[21px] h-[21px] transition-colors ${
                        isFocused
                          ? 'text-[#FF454F] drop-shadow-[0_0_8px_rgba(229,9,20,0.45)]'
                          : 'text-white/75'
                      }`}
                      strokeWidth={isFocused ? 2.4 : 1.9}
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
                    className={`text-[10px] font-semibold tracking-tight leading-none transition-colors ${
                      isFocused ? 'text-[#FF454F]' : 'text-white/75'
                    }`}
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
