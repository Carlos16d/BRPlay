import React from 'react';
import { X, Play, Plus, Check, ThumbsUp, ThumbsDown, Film } from 'lucide-react';
import { Movie } from '../types/models';

interface MovieDetailsModalProps {
  movie: Movie;
  allMovies: Movie[];
  isInList: boolean;
  onClose: () => void;
  onPlay: (url: string, title: string) => void;
  onToggleMyList: (movie: Movie) => void;
  onSetFavorite: (movie: Movie, isFavorite: boolean) => void;
  onSelectRelated: (movie: Movie) => void;
}

export const MovieDetailsModal: React.FC<MovieDetailsModalProps> = ({
  movie,
  allMovies,
  isInList,
  onClose,
  onPlay,
  onToggleMyList,
  onSetFavorite,
  onSelectRelated,
}) => {
  const [imgError, setImgError] = React.useState(false);

  React.useEffect(() => {
    setImgError(false);
  }, [movie.imageUrl, movie.title]);

  const metaParts: string[] = [];
  if (movie.year) metaParts.push(movie.year);
  if (movie.rating) metaParts.push(movie.rating);
  if (movie.resolution) metaParts.push(movie.resolution);
  if (movie.isDubbed) metaParts.push('DUB');
  if (movie.isSubtitled) metaParts.push('LEG');

  const playableUrl =
    movie.videoUrls[0] || movie.torrentUrl || movie.magnetUri || movie.trailerUrl || '';

  const related = allMovies
    .filter((m) => m.title !== movie.title)
    .slice(0, 8);

  const badges: Array<{ text: string; color: string }> = [];
  if (movie.isNew) badges.push({ text: 'NOVO', color: '#E50914' });
  if (movie.hasNewEpisodes) badges.push({ text: 'EP NOVO', color: '#E50914' });
  if (movie.dubbingAdded) badges.push({ text: 'DUB+', color: '#E67E22' });
  if (movie.isDubbed) badges.push({ text: 'DUBLADO', color: '#E67E22' });
  if (movie.isSubtitled) badges.push({ text: 'LEGENDADO', color: '#8E44AD' });

  return (
    <div
      className="fixed inset-0 z-50 bg-black/80 backdrop-blur-sm flex items-end sm:items-center justify-center p-0 sm:p-4"
      onClick={onClose}
      role="dialog"
      aria-modal="true"
      aria-label={movie.title}
    >
      <div
        className="w-full sm:max-w-2xl max-h-[92vh] overflow-y-auto br-scrollbar bg-[#0C0D12] rounded-t-3xl sm:rounded-[28px] shadow-2xl animate-sheet-enter"
        onClick={(e) => e.stopPropagation()}
      >
        {/* Capa */}
        <div className="relative h-56 sm:h-72 w-full bg-[#1A1A2E] overflow-hidden">
          {movie.imageUrl && !imgError ? (
            <img
              src={movie.imageUrl}
              alt={movie.title}
              referrerPolicy="no-referrer"
              onError={() => setImgError(true)}
              className="w-full h-full object-cover"
            />
          ) : (
            <div className="w-full h-full flex items-center justify-center bg-gradient-to-b from-[#1A1A2E] to-[#0F111A]">
              <Film className="w-12 h-12 text-[#565F89]" />
            </div>
          )}
          <div className="absolute inset-0 bg-gradient-to-t from-[#0F111A] via-[#0F111A]/35 to-transparent" />
          <button
            type="button"
            onClick={onClose}
            aria-label="Fechar"
            className="absolute top-3 right-3 w-10 h-10 rounded-full liquid-glass-pill text-white flex items-center justify-center active:scale-95 transition-all"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        {/* Conteúdo */}
        <div className="px-5 pb-6 -mt-6 relative">
          <h2 className="text-[24px] sm:text-[26px] font-extrabold text-white text-center text-balance tracking-tight">
            {movie.title}
          </h2>

          {metaParts.length > 0 && (
            <p className="text-[13px] font-medium text-[#B0B0B0] text-center mt-1.5">
              {metaParts.join(' • ')}
            </p>
          )}

          {badges.length > 0 && (
            <div className="flex flex-wrap items-center justify-center gap-1.5 mt-3">
              {badges.map((b) => (
                <span
                  key={b.text}
                  style={{ backgroundColor: b.color }}
                  className="px-2 py-0.5 rounded text-[10px] font-bold text-white"
                >
                  {b.text}
                </span>
              ))}
            </div>
          )}

          {/* Ações */}
          <div className="flex flex-wrap items-center justify-center gap-2 mt-5">
            <button
              type="button"
              onClick={() => {
                if (playableUrl) {
                  onPlay(playableUrl, movie.title);
                } else {
                  onPlay('', movie.title);
                }
              }}
              className="min-h-[44px] px-6 bg-white hover:bg-white/90 text-black font-bold text-[15px] rounded-xl flex items-center gap-2 transition-all active:scale-[0.97] whitespace-nowrap"
            >
              <Play className="w-4 h-4 fill-black" />
              Assistir
            </button>

            <button
              type="button"
              onClick={() => onToggleMyList(movie)}
              className="min-h-[44px] px-4 bg-white/15 hover:bg-white/25 text-white font-bold text-[14px] rounded-xl flex items-center gap-2 transition-all active:scale-[0.97] whitespace-nowrap"
            >
              {isInList ? <Check className="w-4 h-4" /> : <Plus className="w-4 h-4" />}
              {isInList ? 'Na Lista' : 'Minha Lista'}
            </button>

            <button
              type="button"
              onClick={() => onSetFavorite(movie, true)}
              aria-label="Curtir"
              title="Curtir"
              className={`w-11 h-11 rounded-xl flex items-center justify-center transition-all active:scale-95 ${
                movie.isFavorite
                  ? 'bg-[#2b9d47] text-white'
                  : 'bg-white/15 hover:bg-white/25 text-white'
              }`}
            >
              <ThumbsUp className="w-4 h-4" />
            </button>

            <button
              type="button"
              onClick={() => onSetFavorite(movie, false)}
              aria-label="Não curtir"
              title="Remover dos favoritos"
              className="w-11 h-11 rounded-xl bg-white/15 hover:bg-white/25 text-white flex items-center justify-center transition-all active:scale-95"
            >
              <ThumbsDown className="w-4 h-4" />
            </button>
          </div>

          {!playableUrl && (
            <p className="text-center text-[13px] font-medium text-[#8E8E93] mt-3">
              Nenhuma URL de vídeo/magnet configurada ainda. Adicione pelo Painel Admin ou abra o player manual.
            </p>
          )}

          {/* Sinopse */}
          <div className="mt-6">
            <h3 className="text-[15px] font-bold text-white mb-1.5">Sinopse</h3>
            <p className="text-[14px] font-medium text-[#B0B0B0] leading-relaxed">
              {movie.description || 'Sem descrição disponível.'}
            </p>
          </div>

          {/* Gênero / País */}
          {(movie.genre || movie.country) && (
            <p className="text-[13px] font-medium text-[#8E8E93] mt-3">
              {[movie.genre, movie.country].filter(Boolean).join(' · ')}
            </p>
          )}

          {/* Elenco */}
          <div className="mt-5">
            <h3 className="text-[15px] font-bold text-white mb-1.5">Elenco</h3>
            <p className="text-[13px] font-medium text-[#B0B0B0]">
              {movie.cast.length > 0 ? movie.cast.join(', ') : 'Elenco não disponível'}
            </p>
          </div>

          {/* Episódios */}
          {movie.episodes.length > 0 && (
            <div className="mt-6">
              <h3 className="text-[15px] font-bold text-white mb-2">Episódios</h3>
              <div className="space-y-1.5">
                {movie.episodes.map((ep, idx) => {
                  const epUrl =
                    ep.videoUrls[0] || ep.torrentUrl || ep.magnetUri || movie.videoUrls[0] || '';
                  return (
                    <button
                      key={`${ep.season}-${ep.number}-${idx}`}
                      type="button"
                      onClick={() => onPlay(epUrl, `${movie.title} - Ep ${ep.number}: ${ep.title}`)}
                      className="w-full py-3 px-2.5 flex items-center justify-between gap-3 text-left hover:bg-white/5 rounded-xl transition-colors"
                    >
                      <div className="min-w-0">
                        <p className="text-[14px] font-semibold text-white truncate">
                          T{ep.season} · Ep {ep.number}: {ep.title}
                        </p>
                        {ep.description && (
                          <p className="text-[12px] font-medium text-[#8E8E93] line-clamp-1 mt-0.5">
                            {ep.description}
                          </p>
                        )}
                      </div>
                      <span className="text-[12px] font-medium text-[#B0B0B0] shrink-0 tabular-nums">
                        {ep.duration || 'Assistir'}
                      </span>
                    </button>
                  );
                })}
              </div>
            </div>
          )}

          {/* Relacionados */}
          {related.length > 0 && (
            <div className="mt-6">
              <h3 className="text-[15px] font-bold text-white mb-2.5">Relacionados</h3>
              <div className="flex gap-2.5 overflow-x-auto no-scrollbar pb-1">
                {related.map((rel, idx) => (
                  <button
                    key={`${rel.title}-${idx}`}
                    type="button"
                    onClick={() => onSelectRelated(rel)}
                    className="w-[100px] aspect-[2/3] shrink-0 rounded-md overflow-hidden bg-[#1A1A2E] hover:scale-[1.03] transition-transform"
                  >
                    {rel.imageUrl ? (
                      <img
                        src={rel.imageUrl}
                        alt={rel.title}
                        referrerPolicy="no-referrer"
                        className="w-full h-full object-cover"
                      />
                    ) : (
                      <div className="w-full h-full flex items-center justify-center p-2 text-center text-[11px] text-white/80">
                        {rel.title}
                      </div>
                    )}
                  </button>
                ))}
              </div>
            </div>
          )}

          <button
            type="button"
            onClick={onClose}
            className="mt-6 w-full min-h-[44px] rounded-xl bg-white/10 hover:bg-white/15 text-[15px] font-bold text-white transition-all active:scale-[0.98]"
          >
            Fechar
          </button>
        </div>
      </div>
    </div>
  );
};
