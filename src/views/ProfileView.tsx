import React from 'react';
import { Settings, ShieldCheck, Users, LogOut, X, Layers } from 'lucide-react';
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
    <div className="min-h-screen bg-[#121420] safe-top pt-6 pb-28">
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
            <h1 className="text-[22px] font-bold text-white truncate">{profile.name}</h1>
            <button
              type="button"
              onClick={() => setOptionsOpen(true)}
              className="mt-1.5 flex items-center gap-1.5 text-sm text-[#B0B0B0] hover:text-white transition-colors"
            >
              <Settings className="w-4 h-4" />
              Configurações
            </button>
          </div>
        </div>

        {/* Continuar Assistindo */}
        <section className="mt-6">
          <h2 className="text-base font-bold text-white mb-3">Continuar Assistindo</h2>
          {continueWatching.length === 0 ? (
            <p className="text-sm text-[#8E8E93] py-6 text-center">
              Nenhum conteúdo para continuar assistindo
            </p>
          ) : (
            <div className="flex gap-3 overflow-x-auto no-scrollbar pb-2">
              {continueWatching.map((movie, idx) => (
                <MovieCard
                  key={`cw-${movie.title}-${idx}`}
                  movie={movie}
                  onClick={onPlayMovie}
                />
              ))}
            </div>
          )}
        </section>

        {/* Minha Lista */}
        <section className="mt-6">
          <h2 className="text-base font-bold text-white mb-3">Minha Lista</h2>
          {myList.length === 0 ? (
            <p className="text-sm text-[#8E8E93] py-6 text-center">
              Sua lista está vazia
            </p>
          ) : (
            <div className="flex gap-3 overflow-x-auto no-scrollbar pb-2">
              {myList.map((movie, idx) => (
                <MovieCard
                  key={`ml-${movie.title}-${idx}`}
                  movie={movie}
                  onClick={onPlayMovie}
                />
              ))}
            </div>
          )}
        </section>

        {/* Assistido Recentemente */}
        <section className="mt-6">
          <h2 className="text-base font-bold text-white mb-3">Assistido Recentemente</h2>
          {recentlyWatched.length === 0 ? (
            <p className="text-sm text-[#8E8E93] py-6 text-center">
              Nenhum conteúdo assistido recentemente
            </p>
          ) : (
            <div className="flex gap-3 overflow-x-auto no-scrollbar pb-2">
              {recentlyWatched.map((movie, idx) => (
                <MovieCard
                  key={`rw-${movie.title}-${idx}`}
                  movie={movie}
                  onClick={onPlayMovie}
                />
              ))}
            </div>
          )}
        </section>
      </div>

      {/* Opções do Perfil (Liquid Glass sheet + controle de opacidade) */}
      {optionsOpen && (
        <div
          className="fixed inset-0 z-[70] bg-black/55 backdrop-blur-md flex items-center justify-center p-4"
          onClick={() => setOptionsOpen(false)}
        >
          <div
            onClick={(e) => e.stopPropagation()}
            className="w-full max-w-sm liquid-glass-sheet rounded-3xl p-5 space-y-2.5 animate-fade-slide-up"
          >
            <div className="flex items-center justify-between mb-1">
              <h2 className="text-base font-bold text-white">Opções do Perfil</h2>
              <button
                type="button"
                onClick={() => setOptionsOpen(false)}
                aria-label="Fechar"
                className="w-8 h-8 rounded-full liquid-glass-pill flex items-center justify-center text-white/80 hover:text-white transition-colors"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            <button
              type="button"
              onClick={() => {
                setOptionsOpen(false);
                onOpenAdmin();
              }}
              className="w-full min-h-[48px] px-4 rounded-2xl liquid-glass-pill hover:bg-white/15 text-white text-sm font-medium flex items-center gap-3 text-left transition-colors"
            >
              <ShieldCheck className="w-4 h-4 text-[#7AA2F7]" />
              Painel Admin
            </button>

            <button
              type="button"
              onClick={() => {
                setOptionsOpen(false);
                onManageProfiles();
              }}
              className="w-full min-h-[48px] px-4 rounded-2xl liquid-glass-pill hover:bg-white/15 text-white text-sm font-medium flex items-center gap-3 text-left transition-colors"
            >
              <Users className="w-4 h-4 text-[#7AA2F7]" />
              Gerenciar Perfis
            </button>

            {/* Controle de transparência estilo iOS Liquid Glass */}
            <div className="pt-2 pb-1 px-3.5 rounded-2xl bg-white/[0.04] border border-white/10 space-y-2">
              <div className="flex items-center justify-between text-xs font-semibold text-white/90">
                <span className="flex items-center gap-1.5">
                  <Layers className="w-3.5 h-3.5 text-[#5AC8FA]" />
                  Liquid Glass
                </span>
                <span className="tabular-nums text-[#B0B0B0]">
                  {glassOpacity < 35
                    ? 'Transparente'
                    : glassOpacity > 70
                    ? 'Opaco'
                    : 'Equilibrado'}
                </span>
              </div>
              <div className="flex items-center gap-2.5">
                <span className="text-[10px] text-[#8E8E93] shrink-0">Claro</span>
                <input
                  type="range"
                  min={0}
                  max={100}
                  value={glassOpacity}
                  onChange={(e) => onChangeGlassOpacity(Number(e.target.value))}
                  aria-label="Opacidade do Liquid Glass"
                  className="br-range flex-1 accent-[#5AC8FA]"
                />
                <span className="text-[10px] text-[#8E8E93] shrink-0">Opaco</span>
              </div>
              <p className="text-[10px] leading-snug text-[#8E8E93]">
                Transparente permite ver o conteúdo por trás; Opaco aumenta o contraste.
              </p>
            </div>

            <button
              type="button"
              onClick={() => {
                setOptionsOpen(false);
                onLogout();
              }}
              className="w-full min-h-[48px] px-4 rounded-2xl bg-[#E50914]/20 hover:bg-[#E50914]/30 border border-[#E50914]/35 text-[#ff6b72] text-sm font-semibold flex items-center gap-3 text-left transition-colors"
            >
              <LogOut className="w-4 h-4" />
              Sair
            </button>
          </div>
        </div>
      )}
    </div>
  );
};
