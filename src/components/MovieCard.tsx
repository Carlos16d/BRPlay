import React from 'react';
import { Film } from 'lucide-react';
import { Movie } from '../types/models';

interface MovieCardProps {
  movie: Movie;
  onClick: (movie: Movie) => void;
  className?: string;
  style?: React.CSSProperties;
}

interface BadgeItem {
  text: string;
  color: string;
}

function getMovieBadges(movie: Movie): BadgeItem[] {
  const badges: BadgeItem[] = [];
  const res = (movie.resolution || '').toUpperCase();

  if (res === '4K' || res === 'UHD') badges.push({ text: '4K', color: '#E50914' });
  else if (res === 'FULLHD' || res === 'FHD' || res === '1080P')
    badges.push({ text: 'FHD', color: '#1b81e6' });
  else if (res === 'HD' || res === '720P') badges.push({ text: 'HD', color: '#2b9d47' });
  else if (movie.resolution) badges.push({ text: movie.resolution, color: '#2b9d47' });

  if (movie.isDubbed) badges.push({ text: 'DUB', color: '#E67E22' });
  if (movie.isSubtitled) badges.push({ text: 'LEG', color: '#8E44AD' });
  if (movie.isNew) badges.push({ text: 'NOVO', color: '#E50914' });
  if (movie.hasNewEpisodes) badges.push({ text: 'EP NOVO', color: '#E50914' });
  if (movie.dubbingAdded) badges.push({ text: 'DUB+', color: '#E67E22' });

  return badges;
}

export const MovieCard: React.FC<MovieCardProps> = ({ movie, onClick, className = '', style }) => {
  const [imgError, setImgError] = React.useState(false);
  const badges = getMovieBadges(movie);

  return (
    <button
      type="button"
      onClick={() => onClick(movie)}
      style={style}
      className={`group relative w-[118px] sm:w-[138px] lg:w-[158px] shrink-0 text-left focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-white rounded-xl overflow-hidden bg-[#1C1C1E] transition-all duration-200 ease-[cubic-bezier(0.22,1,0.36,1)] hover:scale-[1.035] active:scale-[0.95] animate-fade-slide-up ${className}`}
    >
      <div className="relative aspect-[2/3] w-full bg-[#1C1C1E] overflow-hidden">
        {movie.imageUrl && !imgError ? (
          <img
            src={movie.imageUrl}
            alt={movie.title}
            referrerPolicy="no-referrer"
            onError={() => setImgError(true)}
            className="w-full h-full object-cover transition-transform duration-300 group-hover:scale-105"
            loading="lazy"
          />
        ) : (
          <div className="w-full h-full flex flex-col items-center justify-center p-3 text-center bg-gradient-to-b from-[#242426] to-[#121214]">
            <Film className="w-6 h-6 text-[#636366] mb-2" />
            <span className="text-[11px] font-bold text-white/85 line-clamp-3">
              {movie.title}
            </span>
          </div>
        )}

        <div className="absolute inset-x-0 bottom-0 h-16 bg-gradient-to-t from-black/85 via-black/40 to-transparent pointer-events-none" />

        {badges.length > 0 && (
          <div className="absolute bottom-1.5 left-1.5 right-1.5 flex flex-wrap gap-1">
            {badges.slice(0, 4).map((b, i) => (
              <span
                key={`${b.text}-${i}`}
                style={{ backgroundColor: b.color }}
                className="px-1.5 py-0.5 rounded-[3px] text-[9px] font-bold leading-none text-white tracking-tight"
              >
                {b.text}
              </span>
            ))}
          </div>
        )}
      </div>
      <div className="sr-only">{movie.title}</div>
    </button>
  );
};
