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
    <div className="min-h-screen bg-black safe-top pt-6 pb-28">
      <div className="max-w-5xl mx-auto px-4 sm:px-6">
        <form onSubmit={handleSubmit} className="flex items-center gap-3 mb-6">
          <div className="flex-1 h-[52px] px-4 rounded-full liquid-glass-pill flex items-center gap-3">
            <Search className="w-5 h-5 text-[#B0B0B0] shrink-0" />
            <input
              type="search"
              value={query}
              onChange={(e) => {
                setQuery(e.target.value);
                setSubmittedQuery(e.target.value);
              }}
              placeholder="Buscar filmes e séries..."
              className="flex-1 h-full bg-transparent text-white text-base placeholder-[#98989D] focus:outline-none"
            />
          </div>
          <button
            type="submit"
            aria-label="Buscar"
            className="w-[52px] h-[52px] rounded-full liquid-glass-bar hover:bg-white/15 text-white flex items-center justify-center transition-colors shrink-0"
          >
            <Search className="w-5 h-5" />
          </button>
        </form>

        {!submittedQuery.trim() ? (
          <div className="py-16 text-center text-[#98989D] text-base leading-relaxed">
            Digite o nome de um filme, série ou gênero para buscar no catálogo.
          </div>
        ) : results.length === 0 ? (
          <div className="py-16 text-center text-[#98989D] text-base">
            Nenhum resultado encontrado
          </div>
        ) : (
          <div>
            <h2 className="text-lg font-bold text-white mb-4">
              Resultados ({results.length})
            </h2>
            <div className="flex flex-wrap gap-3">
              {results.map((movie, idx) => (
                <MovieCard
                  key={`${movie.title}-${idx}`}
                  movie={movie}
                  onClick={onSelectMovie}
                />
              ))}
            </div>
          </div>
        )}
      </div>
    </div>
  );
};
