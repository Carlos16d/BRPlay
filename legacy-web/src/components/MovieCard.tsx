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
      className={`group relative w-[132px] sm:w-[150px] lg:w-[168px] shrink-0 text-left focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-white/70 rounded-[14px] overflow-hidden bg-[#17181C] shadow-[0_10px_24px_rgba(0,0,0,0.45)] transition-transform duration-200 ease-[cubic-bezier(0.22,1,0.36,1)] hover:scale-[1.045] active:scale-[0.96] animate-fade-slide-up ${className}`}
    >
      <div className="relative aspect-[2/3] w-full bg-[#17181C] overflow-hidden">
        {movie.imageUrl && !imgError ? (
          <img
            src={movie.imageUrl}
            alt={movie.title}
            referrerPolicy="no-referrer"
            loading="lazy"
            decoding="async"
            draggable={false}
            onError={() => setImgError(true)}
            className="w-full h-full object-cover transition-transform duration-300 ease-out group-hover:scale-[1.06]"
          />
        ) : (
          <div className="w-full h-full flex flex-col items-center justify-center p-3 text-center bg-gradient-to-b from-[#26272B] to-[#121316]">
            <Film className="w-7 h-7 text-[#5C5D62] mb-2" />
            <span className="text-[11px] font-bold text-white/85 leading-snug line-clamp-3">
              {movie.title}
            </span>
          </div>
        )}

        <div className="absolute inset-x-0 bottom-0 h-14 bg-gradient-to-t from-black/80 via-black/30 to-transparent pointer-events-none" />

        {badges.length > 0 && (
          <div className="absolute bottom-1.5 left-1.5 flex flex-wrap gap-1 max-w-[calc(100%-12px)]">
            {badges.slice(0, 3).map((b, i) => (
              <span
                key={`${b.text}-${i}`}
                style={{ backgroundColor: b.color }}
                className="px-1.5 py-[3px] rounded-[5px] text-[9px] font-extrabold leading-none text-white tracking-tight shadow-sm"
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
