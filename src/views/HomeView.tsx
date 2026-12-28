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
  onCategoriesOpenChange?: (open: boolean) => void;
  showToast: (msg: string) => void;
}

export const HomeView: React.FC<HomeViewProps> = ({
  appData,
  onSelectMovie,
  onPlayUrl,
  onToggleBannerList,
  bannerInList,
  onOpenAdmin,
  onCategoriesOpenChange,
  showToast,
}) => {
  const [activeTab, setActiveTab] = React.useState<'home' | 'series' | 'movies' | 'category'>('home');
  const [activeCategory, setActiveCategory] = React.useState('');
  const [categoriesOpen, setCategoriesOpen] = React.useState(false);

  React.useEffect(() => {
    onCategoriesOpenChange?.(categoriesOpen);
    return () => onCategoriesOpenChange?.(false);
  }, [categoriesOpen, onCategoriesOpenChange]);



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
    <div className="min-h-screen bg-black pb-32">
      {/* Cabeçalho sticky em fluxo normal — nunca sobrepõe o banner ou a status bar */}
      <header className="sticky top-0 z-30 bg-black/82 backdrop-blur-2xl border-b border-white/[0.06]">
        <div className="max-w-7xl mx-auto px-5 safe-top pb-3">
          <div className="flex items-center justify-between gap-4">
            <button
              type="button"
              onClick={closeTabs}
              className="text-[28px] font-bold text-[#E50914] tracking-[-0.04em] whitespace-nowrap shrink-0 leading-none"
            >
              BRPlay
            </button>

            <button
              type="button"
              onClick={() => showToast('Downloads em breve!')}
              aria-label="Downloads"
              className="w-11 h-11 rounded-full liquid-glass-pill flex items-center justify-center text-white active:scale-95 transition-all"
            >
              <Download className="w-5 h-5" />
            </button>
          </div>

          {/* Abas de filtro maiores e bem visíveis */}
          <div className="flex items-center gap-2.5 mt-3.5 overflow-x-auto no-scrollbar pb-0.5 pr-4">
            {activeTab !== 'home' && (
              <button
                type="button"
                onClick={closeTabs}
                aria-label="Fechar filtro"
                className="w-10 h-10 rounded-full liquid-glass-pill text-white flex items-center justify-center shrink-0 active:scale-95 transition-all"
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
                className={`h-10 px-5 rounded-full text-[15px] font-semibold whitespace-nowrap shrink-0 active:scale-95 transition-all ${
                  activeTab === 'series'
                    ? 'bg-white text-black shadow-lg'
                    : 'liquid-glass-pill text-[#E5E5EA] hover:text-white'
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
                className={`h-10 px-5 rounded-full text-[15px] font-semibold whitespace-nowrap shrink-0 active:scale-95 transition-all ${
                  activeTab === 'movies'
                    ? 'bg-white text-black shadow-lg'
                    : 'liquid-glass-pill text-[#E5E5EA] hover:text-white'
                }`}
              >
                Filmes
              </button>
            )}

            {activeTab === 'home' && (
              <button
                type="button"
                onClick={() => setCategoriesOpen(true)}
                className="h-10 px-5 rounded-full liquid-glass-pill text-[#E5E5EA] hover:text-white text-[15px] font-semibold whitespace-nowrap shrink-0 flex items-center gap-1.5 active:scale-95 transition-all"
              >
                Categorias
                <ChevronDown className="w-4 h-4" />
              </button>
            )}

            {activeTab === 'category' && (
              <button
                type="button"
                onClick={() => setCategoriesOpen(true)}
                className="h-10 px-5 rounded-full bg-white text-black text-[15px] font-semibold whitespace-nowrap shrink-0"
              >
                {activeCategory}
              </button>
            )}

            {activeTab !== 'home' && (
              <button
                type="button"
                onClick={() => setCategoriesOpen(true)}
                className="h-10 px-4 rounded-full liquid-glass-pill text-[#E5E5EA] hover:text-white text-[14px] font-semibold whitespace-nowrap shrink-0 flex items-center gap-1.5 transition-all"
              >
                Todas As Categorias
                <ChevronDown className="w-4 h-4" />
              </button>
            )}
          </div>
        </div>
      </header>

      <main className="max-w-7xl mx-auto pt-5 px-5 space-y-7">
        {/* Banner principal (compacto quando vazio — corrige bloco gigante) */}
        {hasBannerContent ? (
          <section className="relative w-full h-[380px] sm:h-[440px] lg:h-[480px] rounded-3xl overflow-hidden bg-[#1C1C1E] border border-white/12 shadow-2xl animate-fade-slide-up">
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
            <section className="liquid-glass-pill rounded-[28px] px-6 py-7 flex flex-col sm:flex-row items-center justify-between gap-5 animate-sheet-enter">
              <div className="flex flex-col sm:flex-row items-center gap-4 text-center sm:text-left">
                <div className="w-14 h-14 rounded-2xl bg-white/10 border border-white/15 flex items-center justify-center shrink-0">
                  <Film className="w-7 h-7 text-white" />
                </div>
                <div>
                  <p className="text-xl font-bold text-white tracking-tight">
                    Nenhum banner em destaque
                  </p>
                  <p className="text-[15px] text-[#98989D] mt-1">
                    Adicione filmes, séries ou configure o destaque no Painel Admin.
                  </p>
                </div>
              </div>
              <button
                type="button"
                onClick={onOpenAdmin}
                className="h-12 px-7 rounded-full bg-white hover:bg-white/90 active:scale-95 text-[15px] font-bold text-black whitespace-nowrap shrink-0 transition-all shadow-lg"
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

      {/* Overlay Categorias (z-[90] com dock oculto — botão X sempre 100% visível!) */}
      {categoriesOpen && (
        <div
          className="fixed inset-0 z-[90] bg-black/88 backdrop-blur-2xl flex flex-col animate-fade-slide-up"
          role="dialog"
          aria-modal="true"
          aria-label="Categorias"
        >
          <div className="safe-top px-6 pb-4 flex items-center justify-center shrink-0 border-b border-white/10">
            <h2 className="text-2xl font-bold text-white tracking-tight pt-2">Categorias</h2>
          </div>

          <div className="flex-1 overflow-y-auto px-6 py-5">
            <div className="w-full max-w-md mx-auto grid grid-cols-1 gap-3 pb-6">
              {allCategories.map((cat, idx) => (
                <button
                  key={cat}
                  type="button"
                  onClick={() => {
                    setCategoriesOpen(false);
                    setActiveCategory(cat);
                    setActiveTab('category');
                  }}
                  style={{ animationDelay: `${Math.min(idx * 25, 250)}ms` }}
                  className="w-full h-14 px-5 rounded-2xl liquid-glass-pill hover:bg-white/15 text-white text-[17px] font-semibold text-center transition-all active:scale-[0.97] animate-fade-slide-up"
                >
                  {cat}
                </button>
              ))}
            </div>
          </div>

          <div className="shrink-0 flex justify-center pt-3 pb-[max(2rem,env(safe-area-inset-bottom))] bg-gradient-to-t from-black via-black/80 to-transparent">
            <button
              type="button"
              onClick={() => setCategoriesOpen(false)}
              aria-label="Fechar categorias"
              className="w-16 h-16 rounded-full bg-white text-black flex items-center justify-center shadow-[0_12px_36px_rgba(0,0,0,0.65)] hover:scale-105 active:scale-90 transition-transform"
            >
              <X className="w-7 h-7" strokeWidth={2.5} />
            </button>
          </div>
        </div>
      )}
    </div>
  );
};
