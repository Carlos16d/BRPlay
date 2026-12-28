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
      <header className="sticky top-0 z-30 bg-black/80 backdrop-blur-2xl">
        <div className="max-w-7xl mx-auto px-5 safe-top pb-3">
          <div className="flex items-center justify-between gap-4">
            <button
              type="button"
              onClick={closeTabs}
              className="text-[26px] font-extrabold text-[#E50914] tracking-[-0.03em] whitespace-nowrap shrink-0 leading-none"
            >
              BRPlay
            </button>

            <button
              type="button"
              onClick={() => showToast('Downloads em breve!')}
              aria-label="Downloads"
              className="w-10 h-10 rounded-full liquid-glass-pill flex items-center justify-center text-white active:scale-95 transition-all"
            >
              <Download className="w-[18px] h-[18px]" />
            </button>
          </div>

          {/* Abas de filtro */}
          <div className="flex items-center gap-2 mt-3 overflow-x-auto no-scrollbar pb-0.5 pr-4">
            {activeTab !== 'home' && (
              <button
                type="button"
                onClick={closeTabs}
                aria-label="Fechar filtro"
                className="w-9 h-9 rounded-full liquid-glass-pill text-white flex items-center justify-center shrink-0 active:scale-95 transition-all"
              >
                <X className="w-3.5 h-3.5" />
              </button>
            )}

            {(activeTab === 'home' || activeTab === 'series') && (
              <button
                type="button"
                onClick={() =>
                  activeTab === 'series' ? closeTabs() : setActiveTab('series')
                }
                className={`h-9 px-4 rounded-full text-[14px] font-bold whitespace-nowrap shrink-0 active:scale-95 transition-all ${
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
                className={`h-9 px-4 rounded-full text-[14px] font-bold whitespace-nowrap shrink-0 active:scale-95 transition-all ${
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
                className="h-9 px-4 rounded-full liquid-glass-pill text-[#E5E5EA] hover:text-white text-[14px] font-bold whitespace-nowrap shrink-0 flex items-center gap-1.5 active:scale-95 transition-all"
              >
                Categorias
                <ChevronDown className="w-3.5 h-3.5" />
              </button>
            )}

            {activeTab === 'category' && (
              <button
                type="button"
                onClick={() => setCategoriesOpen(true)}
                className="h-9 px-4 rounded-full bg-white text-black text-[14px] font-bold whitespace-nowrap shrink-0"
              >
                {activeCategory}
              </button>
            )}

            {activeTab !== 'home' && (
              <button
                type="button"
                onClick={() => setCategoriesOpen(true)}
                className="h-9 px-3.5 rounded-full liquid-glass-pill text-[#E5E5EA] hover:text-white text-[13px] font-bold whitespace-nowrap shrink-0 flex items-center gap-1.5 transition-all"
              >
                Todas As Categorias
                <ChevronDown className="w-3.5 h-3.5" />
              </button>
            )}
          </div>
        </div>
      </header>

      <main className="max-w-7xl mx-auto pt-5 px-5 space-y-6">
        {/* Banner principal (compacto quando vazio — corrige bloco gigante) */}
        {hasBannerContent ? (
          <section className="relative w-full h-[360px] sm:h-[420px] lg:h-[460px] rounded-3xl overflow-hidden bg-[#1C1C1E] shadow-2xl animate-fade-slide-up">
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
                  <h1 className="text-[26px] sm:text-4xl font-extrabold text-white text-balance tracking-tight">
                    {banner.title}
                  </h1>
                )}
                {banner.subtitle && (
                  <p className="text-[13px] sm:text-[15px] font-medium text-[#C7C7CC] mt-2 max-w-xl">
                    {banner.subtitle}
                  </p>
                )}
                {banner.genre && (
                  <p className="text-[12px] font-semibold text-[#98989D] mt-1.5">{banner.genre}</p>
                )}

                {banner.trailerUrl && (
                  <div className="flex items-center justify-center gap-2.5 mt-5 w-full max-w-sm">
                    <button
                      type="button"
                      onClick={() => onPlayUrl(banner.trailerUrl, banner.title || 'Banner')}
                      className="flex-1 h-12 px-5 rounded-xl bg-white hover:bg-white/90 text-black font-bold text-sm sm:text-[15px] flex items-center justify-center gap-2 transition-colors whitespace-nowrap active:scale-[0.97]"
                    >
                      <Play className="w-4 h-4 fill-black" />
                      Assistir
                    </button>
                    <button
                      type="button"
                      onClick={onToggleBannerList}
                      className="flex-1 h-12 px-4 rounded-xl bg-white/20 hover:bg-white/30 text-white font-bold text-sm sm:text-[15px] flex items-center justify-center gap-2 transition-colors whitespace-nowrap active:scale-[0.97]"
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
                <div className="w-14 h-14 rounded-2xl bg-white/10 border border-white/10 flex items-center justify-center shrink-0">
                  <Film className="w-7 h-7 text-white" />
                </div>
                <div>
                  <p className="text-xl font-extrabold text-white tracking-tight">
                    Nenhum banner em destaque
                  </p>
                  <p className="text-[15px] font-medium text-[#98989D] mt-1">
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
              <h2 className="text-lg sm:text-xl font-bold text-white mb-2.5 tracking-tight">
                {carousel.name}
              </h2>
              <div className="flex gap-2.5 overflow-x-auto no-scrollbar pb-2">
                {carousel.movies.map((movie, mIdx) => (
                  <MovieCard
                    key={`${movie.title}-${mIdx}`}
                    movie={movie}
                    onClick={onSelectMovie}
                    style={{ animationDelay: `${Math.min(mIdx * 35, 280)}ms` }}
                  />
                ))}
              </div>
            </div>
          ))}

          {displayedCarousels.title && (
            <div>
              <h2 className="text-xl font-bold text-white mb-2.5 tracking-tight">
                {displayedCarousels.title}
              </h2>
              {displayedCarousels.flatMovies && displayedCarousels.flatMovies.length > 0 ? (
                <div className="flex gap-2.5 overflow-x-auto no-scrollbar pb-2">
                  {displayedCarousels.flatMovies.map((movie, mIdx) => (
                    <MovieCard
                      key={`${movie.title}-${mIdx}`}
                      movie={movie}
                      onClick={onSelectMovie}
                      style={{ animationDelay: `${Math.min(mIdx * 35, 280)}ms` }}
                    />
                  ))}
                </div>
              ) : (
                <p className="text-[14px] font-medium text-[#8E8E93] py-6 text-center">
                  Nenhum conteúdo encontrado para &ldquo;{displayedCarousels.title}&rdquo;
                </p>
              )}
            </div>
          )}

          {activeTab === 'home' && displayedCarousels.carousels.length === 0 && (
            <div className="py-10 text-center space-y-2">
              <p className="text-[15px] font-medium text-[#B0B0B0]">
                Seu catálogo está vazio no momento.
              </p>
              <p className="text-[13px] text-[#8E8E93]">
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
          <div className="safe-top px-6 pb-4 flex items-center justify-center shrink-0">
            <h2 className="text-[22px] font-extrabold text-white tracking-tight pt-2">Categorias</h2>
          </div>

          <div className="flex-1 overflow-y-auto px-6 py-5">
            <div className="w-full max-w-md mx-auto grid grid-cols-1 gap-2.5 pb-6">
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
                  className="w-full h-[52px] px-5 rounded-2xl liquid-glass-pill hover:bg-white/15 text-white text-[16px] font-bold text-center transition-all active:scale-[0.97] animate-fade-slide-up"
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
