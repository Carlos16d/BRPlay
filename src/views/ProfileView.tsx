import React from 'react';
import { Settings, ShieldCheck, Users, LogOut, X, Layers, Square } from 'lucide-react';
import { AppData, Movie, UserProfile } from '../types/models';
import { ProfileAvatarView } from '../components/ProfileAvatarView';
import { MovieCard } from '../components/MovieCard';

interface ProfileViewProps {
  profile: UserProfile;
  appData: AppData;
  myList: Movie[];
  glassOpacity: number;
  onChangeGlassOpacity: (value: number) => void;
  onPlayMovie: (movie: Movie) => void;
  onOpenAdmin: () => void;
  onManageProfiles: () => void;
  onLogout: () => void;
}

export const ProfileView: React.FC<ProfileViewProps> = ({
  profile,
  appData,
  myList,
  glassOpacity,
  onChangeGlassOpacity,
  onPlayMovie,
  onOpenAdmin,
  onManageProfiles,
  onLogout,
}) => {
  const [optionsOpen, setOptionsOpen] = React.useState(false);

  const continueWatching = React.useMemo(() => {
    const list: Movie[] = [];
    appData.carousels.forEach((c) => {
      c.movies.slice(0, 3).forEach((m) => {
        if (m.videoUrls.length > 0 || m.torrentUrl || m.magnetUri) {
          list.push(m);
        }
      });
    });
    return list;
  }, [appData]);

  const recentlyWatched = React.useMemo(() => {
    const list: Movie[] = [];
    appData.carousels.forEach((c) => {
      c.movies.slice(0, 5).forEach((m) => list.push(m));
    });
    return list;
  }, [appData]);

  return (
    <div className="min-h-screen bg-black safe-top pt-6 pb-28">
      <div className="max-w-6xl mx-auto px-4 sm:px-6">
        {/* Cabeçalho do perfil */}
        <div className="flex items-center gap-4 py-4">
          <button
            type="button"
            onClick={() => setOptionsOpen(true)}
            className="rounded-2xl focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-white transition-transform hover:scale-[1.03]"
          >
            <ProfileAvatarView
              avatar={profile.avatarEmoji}
              colorIndex={profile.colorIndex}
              name={profile.name}
              size={80}
              rounded="rounded-2xl"
              borderWhite
            />
          </button>

          <div className="min-w-0 flex-1">
            <h1 className="text-[26px] font-extrabold text-white truncate tracking-tight">{profile.name}</h1>
            <button
              type="button"
              onClick={() => setOptionsOpen(true)}
              className="mt-1.5 flex items-center gap-2 text-[15px] font-semibold text-[#B0B0B0] hover:text-white transition-colors"
            >
              <Settings className="w-4 h-4" />
              Configurações
            </button>
          </div>
        </div>

        {/* Continuar Assistindo */}
        <section className="mt-6">
          <h2 className="text-xl font-bold text-white mb-2.5 tracking-tight">Continuar Assistindo</h2>
          {continueWatching.length === 0 ? (
            <p className="text-[14px] font-medium text-[#98989D] py-6 text-center">
              Nenhum conteúdo para continuar assistindo
            </p>
          ) : (
            <div className="flex gap-2.5 overflow-x-auto no-scrollbar pb-2">
              {continueWatching.map((movie, idx) => (
                <MovieCard
                  key={`cw-${movie.title}-${idx}`}
                  movie={movie}
                  onClick={onPlayMovie}
                  style={{ animationDelay: `${Math.min(idx * 35, 280)}ms` }}
                />
              ))}
            </div>
          )}
        </section>

        {/* Minha Lista */}
        <section className="mt-6">
          <h2 className="text-xl font-bold text-white mb-2.5 tracking-tight">Minha Lista</h2>
          {myList.length === 0 ? (
            <p className="text-[14px] font-medium text-[#98989D] py-6 text-center">
              Sua lista está vazia
            </p>
          ) : (
            <div className="flex gap-2.5 overflow-x-auto no-scrollbar pb-2">
              {myList.map((movie, idx) => (
                <MovieCard
                  key={`ml-${movie.title}-${idx}`}
                  movie={movie}
                  onClick={onPlayMovie}
                  style={{ animationDelay: `${Math.min(idx * 35, 280)}ms` }}
                />
              ))}
            </div>
          )}
        </section>

        {/* Assistido Recentemente */}
        <section className="mt-6">
          <h2 className="text-xl font-bold text-white mb-2.5 tracking-tight">Assistido Recentemente</h2>
          {recentlyWatched.length === 0 ? (
            <p className="text-[14px] font-medium text-[#98989D] py-6 text-center">
              Nenhum conteúdo assistido recentemente
            </p>
          ) : (
            <div className="flex gap-2.5 overflow-x-auto no-scrollbar pb-2">
              {recentlyWatched.map((movie, idx) => (
                <MovieCard
                  key={`rw-${movie.title}-${idx}`}
                  movie={movie}
                  onClick={onPlayMovie}
                  style={{ animationDelay: `${Math.min(idx * 35, 280)}ms` }}
                />
              ))}
            </div>
          )}
        </section>
      </div>

      {/* Opções do Perfil — Liquid Glass Sheet fiel ao iOS */}
      {optionsOpen && (
        <div
          className="fixed inset-0 z-[70] bg-black/50 backdrop-blur-md flex items-center justify-center p-4"
          onClick={() => setOptionsOpen(false)}
        >
          <div
            onClick={(e) => e.stopPropagation()}
            className="w-full max-w-sm liquid-glass-sheet rounded-[28px] p-5 space-y-2.5 animate-sheet-enter"
          >
            <div className="flex items-center justify-between mb-1">
              <h2 className="text-[17px] font-extrabold text-white tracking-tight">Opções do Perfil</h2>
              <button
                type="button"
                onClick={() => setOptionsOpen(false)}
                aria-label="Fechar"
                className="w-9 h-9 rounded-full liquid-glass-pill flex items-center justify-center text-white/85 hover:text-white active:scale-95 transition-all"
              >
                <X className="w-[18px] h-[18px]" />
              </button>
            </div>

            <button
              type="button"
              onClick={() => {
                setOptionsOpen(false);
                onOpenAdmin();
              }}
              className="w-full min-h-[52px] px-4 rounded-2xl bg-white/[0.08] hover:bg-white/[0.14] active:scale-[0.98] text-white text-[15px] font-semibold flex items-center gap-3 text-left transition-all"
            >
              <ShieldCheck className="w-5 h-5 text-[#2997FF]" />
              Painel Admin
            </button>

            <button
              type="button"
              onClick={() => {
                setOptionsOpen(false);
                onManageProfiles();
              }}
              className="w-full min-h-[52px] px-4 rounded-2xl bg-white/[0.08] hover:bg-white/[0.14] active:scale-[0.98] text-white text-[15px] font-semibold flex items-center gap-3 text-left transition-all"
            >
              <Users className="w-5 h-5 text-[#2997FF]" />
              Gerenciar Perfis
            </button>

            {/* Slider Liquid Glass estilo iOS 26 (track visível + preenchimento azul + thumb pílula branco) */}
            <div className="pt-3 pb-2.5 px-4 rounded-2xl bg-white/[0.06] space-y-2.5">
              <div className="flex items-center justify-between text-sm font-bold text-white">
                <span>Liquid Glass</span>
                <span className="tabular-nums text-[#98989D] font-medium">
                  {glassOpacity < 35
                    ? 'Transparente'
                    : glassOpacity > 70
                    ? 'Opaco'
                    : 'Equilibrado'}
                </span>
              </div>

              <div className="relative flex items-center gap-3">
                <Layers className="w-4 h-4 text-[#98989D] shrink-0" />
                <div className="relative flex-1 h-8 flex items-center">
                  {/* Track base */}
                  <div className="w-full h-[5px] rounded-full bg-white/20 overflow-hidden">
                    <div
                      className="h-full rounded-full bg-[#0A84FF]"
                      style={{ width: `${glassOpacity}%` }}
                    />
                  </div>
                  {/* White pill thumb */}
                  <div
                    aria-hidden="true"
                    className="pointer-events-none absolute top-1/2 -translate-y-1/2 -translate-x-1/2 w-8 h-5 rounded-full bg-white shadow-[0_2px_10px_rgba(0,0,0,0.5)] transition-transform duration-75"
                    style={{ left: `${glassOpacity}%` }}
                  />
                  {/* Accessible invisible input over custom track */}
                  <input
                    type="range"
                    min={0}
                    max={100}
                    value={glassOpacity}
                    onChange={(e) => onChangeGlassOpacity(Number(e.target.value))}
                    aria-label="Opacidade do Liquid Glass"
                    className="absolute inset-0 w-full h-full opacity-0 cursor-pointer"
                  />
                </div>
                <Square className="w-4 h-4 text-white/80 fill-white/60 shrink-0" />
              </div>

              <p className="text-[13px] font-medium leading-snug text-[#98989D]">
                Transparente permite ver o que está por trás, enquanto Opaco adiciona contraste ao conteúdo e aos controles.
              </p>
            </div>

            <button
              type="button"
              onClick={() => {
                setOptionsOpen(false);
                onLogout();
              }}
              className="w-full min-h-[52px] px-4 rounded-2xl bg-[#FF3B30]/15 hover:bg-[#FF3B30]/25 active:scale-[0.98] text-[#FF453A] text-[15px] font-bold flex items-center gap-3 text-left transition-all"
            >
              <LogOut className="w-5 h-5" />
              Sair
            </button>
          </div>
        </div>
      )}
    </div>
  );
};
