import React from 'react';
import { X, Play, Plus, Check, ThumbsUp, ThumbsDown, Film, ChevronDown, ChevronUp } from 'lucide-react';
import { Episode, Movie } from '../types/models';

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
  const [expanded, setExpanded] = React.useState(false);

  React.useEffect(() => {
    setImgError(false);
    setExpanded(false);
  }, [movie.imageUrl, movie.title]);

  const metaParts: string[] = [];
  if (movie.year) metaParts.push(movie.year);
  if (movie.rating) metaParts.push(movie.rating);
  if (movie.resolution) metaParts.push(movie.resolution.toUpperCase());
  if (movie.isDubbed) metaParts.push('DUBLADO');
  if (movie.isSubtitled) metaParts.push('LEGENDADO');

  const epUrl = (ep: Episode): string =>
    ep.videoUrls[0]?.trim() ||
    ep.magnetUri?.trim() ||
    ep.torrentUrl?.trim() ||
    movie.videoUrls[0]?.trim() ||
    movie.magnetUri?.trim() ||
    movie.torrentUrl?.trim() ||
    movie.trailerUrl?.trim() ||
    '';

  const moviePlayable =
    movie.videoUrls[0]?.trim() ||
    movie.magnetUri?.trim() ||
    movie.torrentUrl?.trim() ||
    movie.trailerUrl?.trim() ||
    '';

  const seasons = React.useMemo(() => {
    const map = new Map<number, Episode[]>();
    movie.episodes.forEach((ep) => {
      const arr = map.get(ep.season) ?? [];
      arr.push(ep);
      map.set(ep.season, arr);
    });
    return [...map.entries()]
      .map(([season, eps]) => ({
        season,
        eps: eps.slice().sort((a, b) => a.number - b.number),
      }))
      .sort((a, b) => a.season - b.season);
  }, [movie.episodes]);

  const firstPlayableEp = movie.episodes.find((ep) => Boolean(epUrl(ep)));
  const primaryUrl = moviePlayable || (firstPlayableEp ? epUrl(firstPlayableEp) : '');
  const primaryLabel = firstPlayableEp
    ? `${movie.title} · T${firstPlayableEp.season} Ep ${firstPlayableEp.number}: ${firstPlayableEp.title}`
    : movie.title;

  const related = allMovies.filter((m) => m.title !== movie.title).slice(0, 8);

  const badges: Array<{ text: string; color: string }> = [];
  if (movie.isNew) badges.push({ text: 'NOVO', color: '#E50914' });
  if (movie.hasNewEpisodes) badges.push({ text: 'EP NOVO', color: '#E50914' });
  if (movie.dubbingAdded) badges.push({ text: 'DUB+', color: '#E67E22' });
  if (movie.isDubbed) badges.push({ text: 'DUBLADO', color: '#E67E22' });
  if (movie.isSubtitled) badges.push({ text: 'LEGENDADO', color: '#8E44AD' });

  const longSynopsis = movie.description.length > 170;

  return (
    <div
      className="fixed inset-0 z-50 bg-black/70 backdrop-blur-sm flex items-end sm:items-center justify-center p-0 sm:p-4"
      onClick={onClose}
      role="dialog"
      aria-modal="true"
      aria-label={movie.title}
    >
      <div
        className="w-full sm:max-w-2xl max-h-[92vh] overflow-y-auto br-scrollbar bg-[#0C0D12] rounded-t-[28px] sm:rounded-[28px] shadow-2xl animate-sheet-enter"
        onClick={(e) => e.stopPropagation()}
      >
        {/* Capa / backdrop */}
        <div className="relative h-60 sm:h-72 w-full bg-[#1A1A2E] overflow-hidden">
          {movie.imageUrl && !imgError ? (
            <img
              src={movie.imageUrl}
              alt={movie.title}
              referrerPolicy="no-referrer"
              onError={() => setImgError(true)}
              decoding="async"
              className="w-full h-full object-cover"
            />
          ) : (
            <div className="w-full h-full flex items-center justify-center bg-gradient-to-b from-[#1A1A2E] to-[#0F111A]">
              <Film className="w-12 h-12 text-[#565F89]" />
            </div>
          )}
          <div className="absolute inset-0 bg-gradient-to-t from-[#0C0D12] via-[#0C0D12]/30 to-transparent" />
          <button
            type="button"
            onClick={onClose}
            aria-label="Fechar"
            className="absolute top-3 right-3 w-10 h-10 rounded-full dock-capsule text-white flex items-center justify-center active:scale-90 transition-transform"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        {/* Conteúdo */}
        <div className="px-5 pb-7 -mt-8 relative">
          <h2 className="text-[26px] sm:text-[28px] font-extrabold text-white text-left tracking-tight">
            {movie.title}
          </h2>

          {metaParts.length > 0 && (
            <p className="text-[13px] font-semibold text-white/65 mt-1.5 tabular-nums">
              {metaParts.join('  •  ')}
            </p>
          )}

          {badges.length > 0 && (
            <div className="flex flex-wrap items-center gap-1.5 mt-3">
              {badges.map((b) => (
                <span
                  key={b.text}
                  style={{ backgroundColor: b.color }}
                  className="px-2 py-[3px] rounded-md text-[10px] font-bold text-white"
                >
                  {b.text}
                </span>
              ))}
            </div>
          )}

          {/* Ações */}
          <div className="flex flex-wrap items-center gap-2 mt-5">
            <button
              type="button"
              onClick={() => onPlay(primaryUrl, primaryLabel)}
              className="min-h-[46px] px-6 bg-white text-black font-bold text-[15px] rounded-xl flex items-center gap-2 transition-all active:scale-[0.97] whitespace-nowrap shadow-lg"
            >
              <Play className="w-[18px] h-[18px] fill-black" />
              {firstPlayableEp ? 'Assistir episódio' : 'Assistir'}
            </button>

            <button
              type="button"
              onClick={() => onToggleMyList(movie)}
              className="min-h-[46px] px-4 dock-capsule text-white font-bold text-[14px] rounded-xl flex items-center gap-2 transition-all active:scale-[0.97] whitespace-nowrap"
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
                  : 'dock-capsule text-white'
              }`}
            >
              <ThumbsUp className="w-[18px] h-[18px]" />
            </button>

            <button
              type="button"
              onClick={() => onSetFavorite(movie, false)}
              aria-label="Não curtir"
              title="Remover dos favoritos"
              className="w-11 h-11 rounded-xl dock-capsule text-white flex items-center justify-center transition-all active:scale-95"
            >
              <ThumbsDown className="w-[18px] h-[18px]" />
            </button>
          </div>

          {!primaryUrl && (
            <p className="text-[13px] font-medium text-white/45 mt-3">
              Nenhum URL de vídeo/magnet configurada ainda. Adicione no Painel Admin (filme ou episódios).
            </p>
          )}

          {/* Sinopse com expansão */}
          <div className="mt-6">
            <h3 className="text-[15px] font-bold text-white mb-1.5">Sinopse</h3>
            <p
              className={`text-[14px] font-medium text-white/70 leading-relaxed ${
                !expanded && longSynopsis ? 'line-clamp-3' : ''
              }`}
            >
              {movie.description || 'Sem descrição disponível.'}
            </p>
            {longSynopsis && (
              <button
                type="button"
                onClick={() => setExpanded((v) => !v)}
                className="mt-1.5 flex items-center gap-1 text-[13px] font-semibold text-[#7AB8FF] active:scale-95 transition-transform"
              >
                {expanded ? (
                  <>
                    Menos <ChevronUp className="w-3.5 h-3.5" />
                  </>
                ) : (
                  <>
                    Mostrar mais <ChevronDown className="w-3.5 h-3.5" />
                  </>
                )}
              </button>
            )}
          </div>

          {(movie.genre || movie.country) && (
            <p className="text-[13px] font-medium text-white/45 mt-3">
              {[movie.genre, movie.country].filter(Boolean).join('  •  ')}
            </p>
          )}

          {/* Elenco */}
          {movie.cast.length > 0 && (
            <div className="mt-5">
              <h3 className="text-[15px] font-bold text-white mb-1.5">Elenco</h3>
              <p className="text-[13px] font-medium text-white/65 leading-relaxed">
                {movie.cast.join(', ')}
              </p>
            </div>
          )}

          {/* Episódios agrupados por temporada */}
          {seasons.length > 0 && (
            <div className="mt-6 space-y-4">
              {seasons.map(({ season, eps }) => (
                <div key={season}>
                  <h3 className="text-[15px] font-bold text-white mb-2">
                    Temporada {season}
                    <span className="ml-2 text-[12px] font-medium text-white/45">{eps.length} episódios</span>
                  </h3>
                  <div className="space-y-1.5">
                    {eps.map((ep) => {
                      const url = epUrl(ep);
                      const badgesEp: string[] = [];
                      if (ep.duration) badgesEp.push(ep.duration);
                      if (ep.resolution) badgesEp.push(ep.resolution.toUpperCase());
                      if (ep.isDubbed) badgesEp.push('DUB');
                      if (ep.isSubtitled) badgesEp.push('LEG');
                      return (
                        <button
                          key={`${ep.season}-${ep.number}`}
                          type="button"
                          onClick={() =>
                            onPlay(
                              url,
                              `${movie.title} · T${ep.season} Ep ${ep.number}: ${ep.title}`
                            )
                          }
                          className="w-full p-3 rounded-2xl bg-white/[0.05] hover:bg-white/[0.09] active:scale-[0.99] transition-all flex items-center gap-3 text-left"
                        >
                          <span
                            className={`w-9 h-9 rounded-full shrink-0 flex items-center justify-center ${
                              url ? 'bg-[#2997FF]/25 text-[#7AB8FF]' : 'bg-white/10 text-white/50'
                            }`}
                          >
                            <Play className="w-4 h-4 fill-current" />
                          </span>
                          <span className="min-w-0 flex-1">
                            <span className="block text-[14px] font-semibold text-white truncate">
                              {ep.number}. {ep.title}
                            </span>
                            {ep.description && (
                              <span className="block text-[12px] font-medium text-white/45 line-clamp-2 mt-0.5">
                                {ep.description}
                              </span>
                            )}
                            {badgesEp.length > 0 && (
                              <span className="block text-[10.5px] font-semibold text-white/50 mt-1 tabular-nums">
                                {badgesEp.join('  ·  ')}
                              </span>
                            )}
                          </span>
                        </button>
                      );
                    })}
                  </div>
                </div>
              ))}
            </div>
          )}

          {/* Relacionados */}
          {related.length > 0 && (
            <div className="mt-6">
              <h3 className="text-[15px] font-bold text-white mb-2.5">Mais como este</h3>
              <div className="flex gap-3 overflow-x-auto no-scrollbar pb-1">
                {related.map((rel, idx) => (
                  <button
                    key={`${rel.title}-${idx}`}
                    type="button"
                    onClick={() => onSelectRelated(rel)}
                    className="w-[104px] aspect-[2/3] shrink-0 rounded-[12px] overflow-hidden bg-[#1A1A2E] hover:scale-[1.04] active:scale-95 transition-transform"
                  >
                    {rel.imageUrl ? (
                      <img
                        src={rel.imageUrl}
                        alt={rel.title}
                        referrerPolicy="no-referrer"
                        loading="lazy"
                        decoding="async"
                        className="w-full h-full object-cover"
                      />
                    ) : (
                      <div className="w-full h-full flex items-center justify-center p-2 text-center text-[11px] font-semibold text-white/70">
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
            className="mt-6 w-full min-h-[46px] rounded-xl dock-capsule text-[15px] font-bold text-white transition-all active:scale-[0.98]"
          >
            Fechar
          </button>
        </div>
      </div>
    </div>
  );
};
