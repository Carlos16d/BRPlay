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
  hidden = false,
}) => {
  const activeIdx = Math.max(0, TABS.findIndex((t) => t.id === activeTab));

  // Mola amortecida para a pílula de vidro deslizar entre abas
  const posRef = React.useRef(activeIdx);
  const velRef = React.useRef(0);
  const targetRef = React.useRef(activeIdx);
  const rafRef = React.useRef<number | null>(null);
  const [pos, setPos] = React.useState(activeIdx);

  const stepRef = React.useRef((now: number) => {
    let last = now;
    const loop = (t: number) => {
      const dt = Math.min(0.032, Math.max(0.004, (t - last) / 1000));
      last = t;
      const stiffness = 380;
      const damping = 26;
      const acc = (targetRef.current - posRef.current) * stiffness - velRef.current * damping;
      velRef.current += acc * dt;
      posRef.current += velRef.current * dt;

      const settled =
        Math.abs(targetRef.current - posRef.current) < 0.002 &&
        Math.abs(velRef.current) < 0.004;
      if (settled) {
        posRef.current = targetRef.current;
        velRef.current = 0;
        setPos(posRef.current);
        rafRef.current = null;
        return;
      }
      setPos(posRef.current);
      rafRef.current = requestAnimationFrame(loop);
    };
    rafRef.current = requestAnimationFrame(loop);
  });

  React.useEffect(() => {
    targetRef.current = activeIdx;
    if (rafRef.current === null) {
      stepRef.current(performance.now());
    }
    return () => {
      if (rafRef.current !== null) cancelAnimationFrame(rafRef.current);
      rafRef.current = null;
    };
  }, [activeIdx]);

  const count = TABS.length;
  const tabPct = 100 / count;
  const speed = Math.min(1, Math.abs(velRef.current) / 10);

  return (
    <nav
      aria-label="Navegação principal"
      className={`fixed left-1/2 -translate-x-1/2 z-40 transition-all duration-300 ease-[cubic-bezier(0.22,1,0.36,1)] ${
        hidden ? 'opacity-0 translate-y-16 pointer-events-none' : 'opacity-100 translate-y-0'
      }`}
      style={{
        bottom: 'max(0.75rem, env(safe-area-inset-bottom))',
        width: 'min(calc(100% - 24px), 430px)',
      }}
    >
      <div
        className="dock-capsule relative rounded-full"
        style={{ padding: '5px' }}
      >
        {/* Pílula azul de vidro da aba ativa (atrás dos ícones) */}
        <div
          aria-hidden="true"
          className="dock-active-pill pointer-events-none absolute rounded-full will-change-transform"
          style={{
            top: 5,
            bottom: 5,
            width: `calc(${tabPct}% - 8px)`,
            left: `calc(${pos * tabPct}% + 4px)`,
            transform: `scaleX(${(1 + speed * 0.08).toFixed(3)})`,
          }}
        />

        <div className="relative z-10 grid grid-cols-4">
          {TABS.map((tab) => {
            const isActive = tab.id === activeTab;
            const colorClass = isActive ? 'text-[#7AB8FF]' : 'text-white/70';
            return (
              <button
                key={tab.id}
                type="button"
                onClick={() => onChangeTab(tab.id)}
                aria-label={tab.label}
                aria-current={isActive ? 'page' : undefined}
                className="flex flex-col items-center justify-center gap-[3px] rounded-full py-1.5 focus-visible:outline-none focus-visible:ring-1 focus-visible:ring-white/40 active:scale-90 transition-transform duration-150"
              >
                {tab.id === 'home' && (
                  <Home
                    className={`w-[23px] h-[23px] transition-colors duration-200 ${colorClass}`}
                    strokeWidth={isActive ? 2.4 : 1.9}
                  />
                )}
                {tab.id === 'news' && (
                  <Flame
                    className={`w-[23px] h-[23px] transition-colors duration-200 ${colorClass}`}
                    strokeWidth={isActive ? 2.4 : 1.9}
                  />
                )}
                {tab.id === 'search' && (
                  <Search
                    className={`w-[23px] h-[23px] transition-colors duration-200 ${colorClass}`}
                    strokeWidth={isActive ? 2.4 : 1.9}
                  />
                )}
                {tab.id === 'profile' && (
                  <ProfileAvatarView
                    avatar={profile.avatarEmoji}
                    colorIndex={profile.colorIndex}
                    name={profile.name}
                    size={24}
                    rounded="rounded-full"
                    borderWhite={isActive}
                  />
                )}
                <span
                  className={`text-[10.5px] leading-none font-semibold tracking-tight transition-colors duration-200 ${colorClass}`}
                >
                  {tab.label}
                </span>
              </button>
            );
          })}
        </div>
      </div>
    </nav>
  );
};
