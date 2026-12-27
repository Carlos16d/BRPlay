import React from 'react';
import { Download, Play, Plus, Check, X, ChevronDown, Film } from 'lucide-react';
import { AppData, Carousel, DEFAULT_GENRES, Movie } from '../types/models';
import { MovieCard } from '../components/MovieCard';

interface HomeViewProps {
  appData: AppData;
  myListTitles: string[];
  onSelectMovie: (movie: Movie) => void;
  onPlayUrl: (url: string, title: string) => void;
  onToggleBannerList: () => void;
  bannerInList: boolean;
  onOpenAdmin: () => void;
  showToast: (msg: string) => void;
}

export const HomeView: React.FC<HomeViewProps> = ({
  appData,
  onSelectMovie,
  onPlayUrl,
  onToggleBannerList,
  bannerInList,
  onOpenAdmin,
  showToast,
}) => {
  const [activeTab, setActiveTab] = React.useState<'home' | 'series' | 'movies' | 'category'>('home');
  const [activeCategory, setActiveCategory] = React.useState('');
  const [categoriesOpen, setCategoriesOpen] = React.useState(false);
  const [headerHidden, setHeaderHidden] = React.useState(false);
  const lastScrollRef = React.useRef(0);

  React.useEffect(() => {
    const onScroll = () => {
      const y = window.scrollY;
      if (y > 150 && y > lastScrollRef.current) {
        setHeaderHidden(true);
      } else if (y < 150 || y < lastScrollRef.current) {
        setHeaderHidden(false);
      }
      lastScrollRef.current = y;
    };
    window.addEventListener('scroll', onScroll, { passive: true });
    return () => window.removeEventListener('scroll', onScroll);
  }, []);

  const allCategories = React.useMemo(() => {
    const customPages = appData.pages
      .filter((p) => p.type === 'custom')
      .map((p) => p.name);
    return [...DEFAULT_GENRES, ...customPages];
  }, [appData.pages]);

  const displayedCarousels = React.useMemo<{ title?: string; carousels: Carousel[]; flatMovies?: Movie[] }>(() => {
    if (activeTab === 'home') {
      return {
        carousels: appData.carousels.filter((c) => c.movies.length > 0),
      };
    }

    const searchName =
      activeTab === 'series'
        ? 'Séries'
        : activeTab === 'movies'
        ? 'Filmes'
        : activeCategory;

    const matchingPage = appData.pages.find(
      (p) =>
        p.name.toLowerCase() === searchName.toLowerCase() ||
        (activeTab !== 'category' && p.name.toLowerCase().includes(searchName.toLowerCase()))
    );

    if (matchingPage && matchingPage.carousels.some((c) => c.movies.length > 0)) {
      return {
        carousels: matchingPage.carousels.filter((c) => c.movies.length > 0),
      };
    }

    const filtered: Movie[] = [];
    const seen = new Set<string>();
    const collect = (list: Carousel[]) => {
      list.forEach((c) => {
        c.movies.forEach((m) => {
          const matches =
            m.genre.toLowerCase().includes(searchName.toLowerCase()) ||
            m.title.toLowerCase().includes(searchName.toLowerCase()) ||
            c.name.toLowerCase().includes(searchName.toLowerCase());
          if (matches && !seen.has(m.title)) {
            seen.add(m.title);
            filtered.push(m);
          }
        });
      });
    };

    collect(appData.carousels);
    appData.pages.forEach((p) => collect(p.carousels));

    return {
      title: searchName,
      carousels: [],
      flatMovies: filtered,
    };
  }, [activeTab, activeCategory, appData]);

  const closeTabs = () => {
    setActiveTab('home');
    setActiveCategory('');
  };

  const banner = appData.banner;
  const hasBannerContent =
    Boolean(banner.imageUrl) || Boolean(banner.title) || Boolean(banner.subtitle);

  return (
    <div className="min-h-screen bg-[#121420] pb-28">
      {/* Barra superior auto-retrátil */}
      <header
        className={`fixed top-0 inset-x-0 z-30 transition-transform duration-300 ${
          headerHidden ? '-translate-y-full' : 'translate-y-0'
        }`}
        style={{
          background:
            'linear-gradient(180deg, rgba(18,20,32,0.92) 0%, rgba(18,20,32,0.55) 70%, rgba(18,20,32,0) 100%)',
        }}
      >
        <div className="max-w-7xl mx-auto px-4 sm:px-6 safe-top pb-2.5">
          <div className="flex items-center justify-between gap-4">
            <button
              type="button"
              onClick={closeTabs}
              className="text-xl font-bold text-[#E50914] tracking-[-0.04em] whitespace-nowrap shrink-0"
            >
              BRPlay
            </button>

            <button
              type="button"
              onClick={() => showToast('Downloads em breve!')}
              aria-label="Downloads"
              className="w-10 h-10 rounded-full liquid-glass-pill flex items-center justify-center text-white hover:bg-white/15 transition-colors"
            >
              <Download className="w-[18px] h-[18px]" />
            </button>
          </div>

          {/* Abas de filtro Liquid Glass */}
          <div className="flex items-center gap-2 mt-2.5 overflow-x-auto no-scrollbar pb-1 pr-4">
            {activeTab !== 'home' && (
              <button
                type="button"
                onClick={closeTabs}
                aria-label="Fechar filtro"
                className="w-8 h-8 rounded-full liquid-glass-pill text-white flex items-center justify-center shrink-0 hover:bg-white/15 transition-colors"
              >
                <X className="w-4 h-4" />
              </button>
            )}

            {(activeTab === 'home' || activeTab === 'series') && (
              <button
                type="button"
                onClick={() =>
                  activeTab === 'series' ? closeTabs() : setActiveTab('series')
                }
                className={`h-8 px-4 rounded-full text-sm font-bold whitespace-nowrap shrink-0 transition-colors ${
                  activeTab === 'series'
                    ? 'bg-white text-black'
                    : 'border border-[#444444] text-[#8E8E93] hover:text-white hover:border-white/50'
                }`}
              >
                Séries
              </button>
            )}

            {(activeTab === 'home' || activeTab === 'movies') && (
              <button
                type="button"
                onClick={() =>
                  activeTab === 'movies' ? closeTabs() : setActiveTab('movies')
                }
                className={`h-8 px-4 rounded-full text-sm font-bold whitespace-nowrap shrink-0 transition-colors ${
                  activeTab === 'movies'
                    ? 'bg-white text-black'
                    : 'border border-[#444444] text-[#8E8E93] hover:text-white hover:border-white/50'
                }`}
              >
                Filmes
              </button>
            )}

            {activeTab === 'home' && (
              <button
                type="button"
                onClick={() => setCategoriesOpen(true)}
                className="h-8 px-4 rounded-full border border-[#444444] text-[#8E8E93] hover:text-white hover:border-white/50 text-sm font-bold whitespace-nowrap shrink-0 flex items-center gap-1 transition-colors"
              >
                Categorias
                <ChevronDown className="w-3.5 h-3.5" />
              </button>
            )}

            {activeTab === 'category' && (
              <button
                type="button"
                onClick={() => setCategoriesOpen(true)}
                className="h-8 px-4 rounded-full bg-white text-black text-sm font-bold whitespace-nowrap shrink-0"
              >
                {activeCategory}
              </button>
            )}

            {activeTab !== 'home' && (
              <button
                type="button"
                onClick={() => setCategoriesOpen(true)}
                className="h-8 px-3.5 rounded-full border border-[#444444] text-[#8E8E93] hover:text-white text-xs font-bold whitespace-nowrap shrink-0 flex items-center gap-1 transition-colors"
              >
                Todas As Categorias
                <ChevronDown className="w-3 h-3" />
              </button>
            )}
          </div>
        </div>
      </header>

      <main className="max-w-7xl mx-auto pt-28 sm:pt-32 px-4 sm:px-6 space-y-6">
        {/* Banner principal (compacto quando vazio — corrige bloco gigante) */}
        {hasBannerContent ? (
          <section className="relative w-full h-[380px] sm:h-[440px] lg:h-[480px] rounded-3xl overflow-hidden bg-[#1A1A2E] border border-white/15 shadow-2xl animate-fade-slide-up">
            {banner.imageUrl && (
              <img
                src={banner.imageUrl}
                alt={banner.title || 'Banner principal'}
                referrerPolicy="no-referrer"
                className="w-full h-full object-cover"
              />
            )}

          {hasBannerContent && (
            <>
              <div className="absolute inset-0 bg-gradient-to-t from-black/90 via-black/35 to-transparent pointer-events-none" />
              <div className="absolute inset-x-0 bottom-0 p-5 sm:p-8 flex flex-col items-center text-center">
                {banner.logoUrl && (
                  <img
                    src={banner.logoUrl}
                    alt={banner.title}
                    referrerPolicy="no-referrer"
                    className="max-h-20 object-contain mb-3"
                  />
                )}
                {banner.title && (
                  <h1 className="text-2xl sm:text-4xl font-bold text-white text-balance">
                    {banner.title}
                  </h1>
                )}
                {banner.subtitle && (
                  <p className="text-xs sm:text-sm text-[#B0B0B0] mt-2 max-w-xl">
                    {banner.subtitle}
                  </p>
                )}
                {banner.genre && (
                  <p className="text-xs text-[#8E8E93] mt-1">{banner.genre}</p>
                )}

                {banner.trailerUrl && (
                  <div className="flex items-center justify-center gap-3 mt-5 w-full max-w-sm">
                    <button
                      type="button"
                      onClick={() => onPlayUrl(banner.trailerUrl, banner.title || 'Banner')}
                      className="flex-1 h-[48px] px-5 rounded-lg bg-white hover:bg-white/90 text-black font-bold text-sm sm:text-base flex items-center justify-center gap-2 transition-colors whitespace-nowrap"
                    >
                      <Play className="w-4 h-4 fill-black" />
                      Assistir
                    </button>
                    <button
                      type="button"
                      onClick={onToggleBannerList}
                      className="flex-1 h-[48px] px-4 rounded-lg bg-white/20 hover:bg-white/30 text-white font-semibold text-sm sm:text-base flex items-center justify-center gap-2 transition-colors whitespace-nowrap"
                    >
                      {bannerInList ? <Check className="w-4 h-4" /> : <Plus className="w-4 h-4" />}
                      {bannerInList ? 'Na Lista' : 'Minha Lista'}
                    </button>
                  </div>
                )}
              </div>
            </>
          )}
          </section>
        ) : (
          activeTab === 'home' && (
            <section className="liquid-glass-pill rounded-3xl px-5 py-6 flex flex-col sm:flex-row items-center justify-between gap-4 animate-fade-slide-up">
              <div className="flex items-center gap-3.5 text-center sm:text-left">
                <div className="w-11 h-11 rounded-2xl bg-[#E50914]/15 border border-[#E50914]/30 flex items-center justify-center shrink-0">
                  <Film className="w-5 h-5 text-[#FF454F]" />
                </div>
                <div>
                  <p className="text-sm sm:text-base font-bold text-white">
                    Nenhum banner em destaque
                  </p>
                  <p className="text-xs text-[#B0B0B0]">
                    Configure o destaque e os carrosséis no Painel Admin.
                  </p>
                </div>
              </div>
              <button
                type="button"
                onClick={onOpenAdmin}
                className="h-10 px-5 rounded-full bg-[#E50914] hover:bg-[#c80812] text-xs sm:text-sm font-bold text-white whitespace-nowrap shrink-0 transition-colors"
              >
                Abrir Painel Admin
              </button>
            </section>
          )
        )}

        {/* Carrosséis */}
        <section className="space-y-6 pb-8">
          {displayedCarousels.carousels.map((carousel, idx) => (
            <div key={`${carousel.name}-${idx}`}>
              <h2 className="text-base sm:text-lg font-bold text-white mb-3">
                {carousel.name}
              </h2>
              <div className="flex gap-3 overflow-x-auto no-scrollbar pb-2">
                {carousel.movies.map((movie, mIdx) => (
                  <MovieCard
                    key={`${movie.title}-${mIdx}`}
                    movie={movie}
                    onClick={onSelectMovie}
                  />
                ))}
              </div>
            </div>
          ))}

          {displayedCarousels.title && (
            <div>
              <h2 className="text-xl font-bold text-white mb-3">
                {displayedCarousels.title}
              </h2>
              {displayedCarousels.flatMovies && displayedCarousels.flatMovies.length > 0 ? (
                <div className="flex gap-3 overflow-x-auto no-scrollbar pb-2">
                  {displayedCarousels.flatMovies.map((movie, mIdx) => (
                    <MovieCard
                      key={`${movie.title}-${mIdx}`}
                      movie={movie}
                      onClick={onSelectMovie}
                    />
                  ))}
                </div>
              ) : (
                <p className="text-sm text-[#8E8E93] py-6 text-center">
                  Nenhum conteúdo encontrado para &ldquo;{displayedCarousels.title}&rdquo;
                </p>
              )}
            </div>
          )}

          {activeTab === 'home' && displayedCarousels.carousels.length === 0 && (
            <div className="py-10 text-center space-y-2">
              <p className="text-sm text-[#B0B0B0]">
                Seu catálogo está vazio no momento.
              </p>
              <p className="text-xs text-[#8E8E93]">
                Vá em Perfil → Configurações → Painel Admin para adicionar filmes, séries e carrosséis.
              </p>
            </div>
          )}
        </section>
      </main>

      {/* Overlay Categorias (z-[70] acima da barra inferior e sem sobreposição na status bar) */}
      {categoriesOpen && (
        <div
          className="fixed inset-0 z-[70] bg-black/80 backdrop-blur-2xl flex flex-col"
          role="dialog"
          aria-modal="true"
          aria-label="Categorias"
        >
          <div className="safe-top px-6 pb-4 pt-5 flex items-center justify-center shrink-0 border-b border-white/10">
            <h2 className="text-xl font-bold text-white tracking-tight">Categorias</h2>
          </div>

          <div className="flex-1 overflow-y-auto px-6 py-5">
            <div className="w-full max-w-md mx-auto grid grid-cols-1 gap-2.5 pb-6">
              {allCategories.map((cat) => (
                <button
                  key={cat}
                  type="button"
                  onClick={() => {
                    setCategoriesOpen(false);
                    setActiveCategory(cat);
                    setActiveTab('category');
                  }}
                  className="w-full h-12 px-5 rounded-2xl liquid-glass-pill hover:bg-white/15 text-white text-sm font-semibold text-center transition-all active:scale-[0.98]"
                >
                  {cat}
                </button>
              ))}
            </div>
          </div>

          <div className="shrink-0 flex justify-center pt-3 pb-[max(1.75rem,env(safe-area-inset-bottom))] bg-gradient-to-t from-black/90 via-black/70 to-transparent">
            <button
              type="button"
              onClick={() => setCategoriesOpen(false)}
              aria-label="Fechar categorias"
              className="w-14 h-14 rounded-full liquid-glass-bar text-white flex items-center justify-center shadow-2xl hover:scale-105 active:scale-95 transition-transform"
            >
              <X className="w-6 h-6" />
            </button>
          </div>
        </div>
      )}
    </div>
  );
};
