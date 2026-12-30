import React from 'react';
import { Bell, Check, Download, Flame, Play, Plus, Search, Sparkles } from 'lucide-react';
import { AppData, Movie } from '../types/models';

interface NewsViewProps {
  appData: AppData;
  reminders: string[];
  myListTitles: string[];
  onToggleReminder: (title: string) => void;
  onToggleMyList: (movie: Movie) => void;
  onPlayMovie: (movie: Movie) => void;
  onGoSearch: () => void;
  showToast: (msg: string) => void;
}

type NewsFilter = 'em_breve' | 'todo_mundo' | 'top_series' | 'top_filmes';

const SECTION_CONFIG: Array<{
  id: NewsFilter;
  filterLabel: string;
  sectionTitle: string;
  carouselName: string;
}> = [
  { id: 'em_breve', filterLabel: 'Em breve', sectionTitle: 'Em breve', carouselName: 'Em breve' },
  {
    id: 'todo_mundo',
    filterLabel: 'Todo mundo assistindo',
    sectionTitle: 'Todo mundo assistindo',
    carouselName: 'Todo mundo assistindo',
  },
  {
    id: 'top_series',
    filterLabel: 'Top 10 Séries',
    sectionTitle: 'Top 10 em Séries',
    carouselName: 'Top 10 Séries',
  },
  {
    id: 'top_filmes',
    filterLabel: 'Top 10 Filmes',
    sectionTitle: 'Top 10 em Filmes',
    carouselName: 'Top 10 Filmes',
  },
];

export const NewsView: React.FC<NewsViewProps> = ({
  appData,
  reminders,
  myListTitles,
  onToggleReminder,
  onToggleMyList,
  onPlayMovie,
  onGoSearch,
  showToast,
}) => {
  const [activeFilter, setActiveFilter] = React.useState<NewsFilter>('em_breve');
  const [shakingTitle, setShakingTitle] = React.useState<string | null>(null);
  const sectionRefs = React.useRef<Record<NewsFilter, HTMLElement | null>>({
    em_breve: null,
    todo_mundo: null,
    top_series: null,
    top_filmes: null,
  });

  const newsPage = React.useMemo(
    () => appData.pages.find((p) => p.name.toLowerCase() === 'novidades'),
    [appData.pages]
  );

  const getMovies = (carouselName: string): Movie[] => {
    const carousel = newsPage?.carousels.find(
      (c) => c.name.toLowerCase() === carouselName.toLowerCase()
    );
    return carousel?.movies ?? [];
  };

  React.useEffect(() => {
    const onScroll = () => {
      const offset = 180;
      let current: NewsFilter = 'em_breve';
      for (const sec of SECTION_CONFIG) {
        const el = sectionRefs.current[sec.id];
        if (!el) continue;
        const rect = el.getBoundingClientRect();
        if (rect.top <= offset) {
          current = sec.id;
        }
      }
      setActiveFilter(current);
    };
    window.addEventListener('scroll', onScroll, { passive: true });
    return () => window.removeEventListener('scroll', onScroll);
  }, []);

  const scrollToSection = (id: NewsFilter) => {
    setActiveFilter(id);
    const el = sectionRefs.current[id];
    if (el) {
      el.scrollIntoView({ behavior: 'smooth', block: 'start' });
    }
  };

  const handleReminderClick = (title: string) => {
    const alreadySaved = reminders.includes(title);
    if (!alreadySaved) {
      setShakingTitle(title);
      window.setTimeout(() => {
        setShakingTitle((prev) => (prev === title ? null : prev));
        onToggleReminder(title);
      }, 450);
    } else {
      onToggleReminder(title);
    }
  };

  return (
    <div className="min-h-screen bg-black pb-36">
      {/* Cabeçalho + filtros fixos com safe-area e vidro */}
      <header className="sticky top-0 z-30 bg-black/80 backdrop-blur-2xl">
        <div className="max-w-4xl mx-auto px-5 safe-top pb-3 flex items-center justify-between gap-4">
          <h1 className="text-[26px] font-extrabold text-white leading-tight tracking-tight">
            Novidades
          </h1>
          <div className="flex items-center gap-1.5">
            <button
              type="button"
              onClick={() => showToast('Downloads em breve!')}
              aria-label="Downloads"
              className="w-9 h-9 rounded-full liquid-glass-pill flex items-center justify-center text-white hover:bg-white/15 active:scale-95 transition-all"
            >
              <Download className="w-4 h-4" />
            </button>
            <button
              type="button"
              onClick={onGoSearch}
              aria-label="Buscar"
              className="w-9 h-9 rounded-full liquid-glass-pill flex items-center justify-center text-white hover:bg-white/15 active:scale-95 transition-all"
            >
              <Search className="w-4 h-4" />
            </button>
          </div>
        </div>

        <div className="max-w-4xl mx-auto px-5 pb-3 flex items-center gap-2 overflow-x-auto no-scrollbar pr-8">
          {SECTION_CONFIG.map((sec) => {
            const active = activeFilter === sec.id;
            return (
              <button
                key={sec.id}
                type="button"
                onClick={() => scrollToSection(sec.id)}
                className={`h-9 px-3.5 rounded-full text-[13px] sm:text-[14px] font-bold flex items-center gap-1.5 whitespace-nowrap shrink-0 active:scale-95 transition-all ${
                  active
                    ? 'bg-white text-black shadow-lg'
                    : 'liquid-glass-pill text-[#D1D1D6] hover:text-white hover:bg-white/15'
                }`}
              >
                {sec.id === 'em_breve' && (
                  <Sparkles className={`w-4 h-4 ${active ? 'text-[#E50914]' : 'text-[#F5A623]'}`} />
                )}
                {sec.id === 'todo_mundo' && <Flame className="w-4 h-4 text-[#FF6B35]" />}
                {(sec.id === 'top_series' || sec.id === 'top_filmes') && (
                  <span className="w-5 h-5 rounded-[4px] bg-[#E50914] text-white flex flex-col items-center justify-center leading-none">
                    <span className="text-[5px] font-bold">TOP</span>
                    <span className="text-[9px] font-bold -mt-0.5">10</span>
                  </span>
                )}
                <span>{sec.filterLabel}</span>
              </button>
            );
          })}
        </div>
      </header>

      <main className="max-w-4xl mx-auto px-5 pt-6 space-y-9">
        {SECTION_CONFIG.map((sec) => {
          const movies = getMovies(sec.carouselName);
          const isEmBreve = sec.id === 'em_breve';
          const isTop10 = sec.id === 'top_series' || sec.id === 'top_filmes';

          return (
            <section
              key={sec.id}
              ref={(el) => {
                sectionRefs.current[sec.id] = el;
              }}
              className="scroll-mt-36"
            >
              <h2 className="text-[22px] sm:text-2xl font-extrabold text-white mb-4 tracking-tight">{sec.sectionTitle}</h2>

              {movies.length === 0 ? (
                <p className="text-[14px] font-medium text-[#98989D] py-6 rounded-2xl px-5 bg-white/[0.04] leading-relaxed">
                  Nenhum título em &ldquo;{sec.carouselName}&rdquo;. Adicione pelo Painel Admin selecionando Novidades → {sec.carouselName}.
                </p>
              ) : (
                <div className="space-y-5">
                  {movies.map((movie, idx) => {
                    const saved = reminders.includes(movie.title);
                    const inList = myListTitles.includes(movie.title);
                    return (
                      <article
                        key={`${sec.id}-${movie.title}-${idx}`}
                        style={{ animationDelay: `${Math.min(idx * 60, 240)}ms` }}
                        className="bg-[#121212] rounded-2xl overflow-hidden animate-fade-slide-up"
                      >
                        <div className="relative h-[260px] sm:h-[320px] w-full bg-[#1A1A1A] overflow-hidden">
                          {isTop10 && (
                            <span className="absolute top-2 left-3 z-10 text-7xl font-bold text-white/20 leading-none select-none tabular-nums">
                              {String(idx + 1).padStart(2, '0')}
                            </span>
                          )}

                          {movie.imageUrl && (
                            <img
                              src={movie.imageUrl}
                              alt={movie.title}
                              referrerPolicy="no-referrer"
                              loading="lazy"
                              decoding="async"
                              className="w-full h-full object-cover"
                            />
                          )}

                          <button
                            type="button"
                            onClick={() => onPlayMovie(movie)}
                            aria-label={`Assistir ${movie.title}`}
                            className="absolute inset-0 flex items-center justify-center bg-black/20 hover:bg-black/35 transition-colors"
                          >
                            <span className="w-14 h-14 rounded-full liquid-glass-pill flex items-center justify-center text-white transition-transform hover:scale-105 active:scale-95">
                              <Play className="w-6 h-6 fill-white ml-0.5" />
                            </span>
                          </button>

                          {(isEmBreve || isTop10) && movie.rating && (
                            <span className="absolute top-3 right-3 px-3 py-1 rounded bg-[#F5A623] text-black text-sm font-bold">
                              {movie.rating}
                            </span>
                          )}
                        </div>

                        <div className="p-5">
                          <h3 className="text-[22px] sm:text-[26px] font-extrabold text-[#E50914] uppercase tracking-tight leading-tight">
                            {movie.title}
                          </h3>

                          {isEmBreve && (movie.year || movie.rating) && (
                            <p className="text-[15px] font-bold text-white mt-2">
                              {[movie.year, movie.rating].filter(Boolean).join(' • ')}
                            </p>
                          )}

                          <p className="text-[14px] sm:text-[15px] font-medium text-[#C7C7CC] mt-3 leading-relaxed">
                            {movie.description || 'Sem descrição disponível.'}
                          </p>

                          <div className="mt-5">
                            {isEmBreve ? (
                              <button
                                type="button"
                                onClick={() => handleReminderClick(movie.title)}
                                className="h-12 px-5 rounded-xl bg-white hover:bg-white/90 text-black font-bold text-[15px] flex items-center gap-2 transition-all active:scale-[0.97]"
                              >
                                {saved ? (
                                  <Check className="w-5 h-5" />
                                ) : (
                                  <Bell
                                    className={`w-5 h-5 ${
                                      shakingTitle === movie.title ? 'animate-bell-shake' : ''
                                    }`}
                                  />
                                )}
                                {saved ? 'Lembrete salvo' : 'Receber aviso'}
                              </button>
                            ) : (
                              <div className="flex items-center gap-2.5 max-w-md">
                                <button
                                  type="button"
                                  onClick={() => onPlayMovie(movie)}
                                  className="flex-1 h-12 px-5 rounded-xl bg-white hover:bg-white/90 text-black font-bold text-[15px] flex items-center justify-center gap-2 transition-all active:scale-[0.97]"
                                >
                                  <Play className="w-[18px] h-[18px] fill-black" />
                                  Assistir
                                </button>
                                <button
                                  type="button"
                                  onClick={() => onToggleMyList(movie)}
                                  className={`flex-1 h-12 px-5 rounded-xl font-bold text-[15px] flex items-center justify-center gap-2 transition-all active:scale-[0.97] ${
                                    inList
                                      ? 'bg-[#1E3A2F] text-white'
                                      : 'bg-[#2D2D2D] hover:bg-[#3A3A3A] text-white'
                                  }`}
                                >
                                  {inList ? (
                                    <Check className="w-5 h-5" />
                                  ) : (
                                    <Plus className="w-5 h-5" />
                                  )}
                                  {inList ? 'Na lista' : 'Minha lista'}
                                </button>
                              </div>
                            )}
                          </div>
                        </div>
                      </article>
                    );
                  })}
                </div>
              )}
            </section>
          );
        })}
      </main>
    </div>
  );
};
