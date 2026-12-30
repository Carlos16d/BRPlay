import React from 'react';
import { Search } from 'lucide-react';
import { AppData, Movie } from '../types/models';
import { MovieCard } from '../components/MovieCard';

interface SearchViewProps {
  appData: AppData;
  onSelectMovie: (movie: Movie) => void;
}

export const SearchView: React.FC<SearchViewProps> = ({ appData, onSelectMovie }) => {
  const [query, setQuery] = React.useState('');
  const [submittedQuery, setSubmittedQuery] = React.useState('');

  const allMovies = React.useMemo(() => {
    const list: Movie[] = [];
    const seen = new Set<string>();
    const add = (m: Movie) => {
      if (!seen.has(m.title)) {
        seen.add(m.title);
        list.push(m);
      }
    };
    appData.carousels.forEach((c) => c.movies.forEach(add));
    appData.pages.forEach((p) => p.carousels.forEach((c) => c.movies.forEach(add)));
    return list;
  }, [appData]);

  const results = React.useMemo(() => {
    const q = submittedQuery.trim().toLowerCase();
    if (!q) return [];
    return allMovies.filter(
      (m) =>
        m.title.toLowerCase().includes(q) ||
        m.genre.toLowerCase().includes(q) ||
        m.alternativeNames.some((n) => n.toLowerCase().includes(q))
    );
  }, [allMovies, submittedQuery]);

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    setSubmittedQuery(query);
  };

  return (
    <div className="min-h-screen bg-black safe-top pt-6 pb-36">
      <div className="max-w-5xl mx-auto px-4 sm:px-6">
        <form onSubmit={handleSubmit} className="flex items-center gap-2.5 mb-5">
          <div className="flex-1 h-[50px] px-4 rounded-full liquid-glass-pill flex items-center gap-2.5">
            <Search className="w-[18px] h-[18px] text-[#B0B0B0] shrink-0" />
            <input
              type="search"
              value={query}
              onChange={(e) => {
                setQuery(e.target.value);
                setSubmittedQuery(e.target.value);
              }}
              placeholder="Buscar filmes e séries..."
              className="flex-1 h-full bg-transparent text-white text-[15px] font-medium placeholder-[#98989D] focus:outline-none"
            />
          </div>
          <button
            type="submit"
            aria-label="Buscar"
            className="w-[50px] h-[50px] rounded-full liquid-glass-bar hover:bg-white/15 active:scale-95 text-white flex items-center justify-center transition-all shrink-0"
          >
            <Search className="w-[18px] h-[18px]" />
          </button>
        </form>

        {!submittedQuery.trim() ? (
          <div className="py-16 text-center text-[#98989D] text-[15px] font-medium leading-relaxed">
            Digite o nome de um filme, série ou gênero para buscar no catálogo.
          </div>
        ) : results.length === 0 ? (
          <div className="py-16 text-center text-[#98989D] text-[15px] font-medium">
            Nenhum resultado encontrado
          </div>
        ) : (
          <div>
            <h2 className="text-xl font-bold text-white mb-4 tracking-tight">
              Resultados ({results.length})
            </h2>
            <div className="flex flex-wrap gap-2.5">
              {results.map((movie, idx) => (
                <MovieCard
                  key={`${movie.title}-${idx}`}
                  movie={movie}
                  onClick={onSelectMovie}
                  style={{ animationDelay: `${Math.min(idx * 40, 320)}ms` }}
                />
              ))}
            </div>
          </div>
        )}
      </div>
    </div>
  );
};
