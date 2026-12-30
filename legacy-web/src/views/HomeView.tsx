import React from 'react';
import { Download, Play, Plus, Check, ChevronDown, ChevronRight, Film, X } from 'lucide-react';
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
      return { carousels: appData.carousels.filter((c) => c.movies.length > 0) };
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
      return { carousels: matchingPage.carousels.filter((c) => c.movies.length > 0) };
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

    return { title: searchName, carousels: [], flatMovies: filtered };
  }, [activeTab, activeCategory, appData]);

  // Filme de destaque de fallback quando o banner principal não tem imagem
  const heroFallback = React.useMemo<Movie | null>(() => {
    const sources = [
      ...appData.carousels.flatMap((c) => c.movies),
      ...appData.pages.flatMap((p) => p.carousels.flatMap((c) => c.movies)),
    ];
    return sources.find((m) => m.imageUrl) ?? null;
  }, [appData]);

  const closeTabs = () => {
    setActiveTab('home');
    setActiveCategory('');
  };

  const banner = appData.banner;
  const hasBannerContent = Boolean(banner.imageUrl) || Boolean(banner.title) || Boolean(banner.subtitle);

  const heroImage = banner.imageUrl || heroFallback?.imageUrl || '';
  const heroTitle = banner.title || heroFallback?.title || '';
  const heroSubtitle = banner.subtitle || heroFallback?.description || '';
  const heroGenre = banner.genre || heroFallback?.genre || '';
  const heroTrailer =
    banner.trailerUrl ||
    heroFallback?.videoUrls[0] ||
    heroFallback?.trailerUrl ||
    heroFallback?.magnetUri ||
    heroFallback?.torrentUrl ||
    '';

  const heroMeta: string[] = [];
  if (heroFallback?.year) heroMeta.push(heroFallback.year);
  if (heroFallback?.rating) heroMeta.push(heroFallback.rating);
  if (heroFallback?.resolution) heroMeta.push(heroFallback.resolution.toUpperCase());
  if (heroFallback?.isDubbed) heroMeta.push('DUBLADO');
  if (heroFallback?.isSubtitled) heroMeta.push('LEGENDADO');

  const handleHeroPlay = () => {
    if (heroTrailer) {
      onPlayUrl(heroTrailer, heroTitle || 'Destaque');
    } else if (heroFallback) {
      onSelectMovie(heroFallback);
    } else {
      showToast('Adicione um título no Painel Admin');
    }
  };

  return (
    <div className="min-h-screen bg-black pb-36">
      {/* Cabeçalho sticky em vidro translúcido */}
      <header className="sticky top-0 z-30 safe-top bg-black/35 backdrop-blur-2xl border-b border-white/[0.04]">
        <div className="max-w-6xl mx-auto px-4 pt-2.5 pb-2.5">
          <div className="flex items-center justify-between gap-3">
            <button
              type="button"
              onClick={closeTabs}
              className="text-[24px] font-extrabold text-[#E50914] tracking-[-0.03em] whitespace-nowrap leading-none"
            >
              BRPlay
            </button>
            <button
              type="button"
              onClick={() => showToast('Downloads em breve!')}
              aria-label="Downloads"
              className="w-9 h-9 rounded-full dock-capsule flex items-center justify-center text-white active:scale-90 transition-transform"
            >
              <Download className="w-[17px] h-[17px]" />
            </button>
          </div>

          <div className="flex items-center gap-2 mt-2.5 overflow-x-auto no-scrollbar pb-0.5">
            {activeTab !== 'home' && (
              <button
                type="button"
                onClick={closeTabs}
                aria-label="Fechar filtro"
                className="w-9 h-9 rounded-full dock-capsule text-white flex items-center justify-center shrink-0 active:scale-90 transition-transform"
              >
                <X className="w-4 h-4" />
              </button>
            )}

            {(activeTab === 'home' || activeTab === 'series') && (
              <button
                type="button"
                onClick={() => (activeTab === 'series' ? closeTabs() : setActiveTab('series'))}
                className={`h-10 px-4 rounded-full text-[14px] font-semibold whitespace-nowrap shrink-0 active:scale-95 transition-all ${
                  activeTab === 'series'
                    ? 'bg-white text-black shadow-lg'
                    : 'dock-capsule text-white/85 hover:text-white'
                }`}
              >
                Séries
              </button>
            )}

            {(activeTab === 'home' || activeTab === 'movies') && (
              <button
                type="button"
                onClick={() => (activeTab === 'movies' ? closeTabs() : setActiveTab('movies'))}
                className={`h-10 px-4 rounded-full text-[14px] font-semibold whitespace-nowrap shrink-0 active:scale-95 transition-all ${
                  activeTab === 'movies'
                    ? 'bg-white text-black shadow-lg'
                    : 'dock-capsule text-white/85 hover:text-white'
                }`}
              >
                Filmes
              </button>
            )}

            {activeTab === 'home' && (
              <button
                type="button"
                onClick={() => setCategoriesOpen(true)}
                className="h-10 px-4 rounded-full dock-capsule text-white/85 hover:text-white text-[14px] font-semibold whitespace-nowrap shrink-0 flex items-center gap-1.5 active:scale-95 transition-all"
              >
                Categorias
                <ChevronDown className="w-3.5 h-3.5" />
              </button>
            )}

            {activeTab === 'category' && (
              <button
                type="button"
                onClick={() => setCategoriesOpen(true)}
                className="h-10 px-4 rounded-full bg-white text-black text-[14px] font-semibold whitespace-nowrap shrink-0"
              >
                {activeCategory}
              </button>
            )}

            {activeTab !== 'home' && (
              <button
                type="button"
                onClick={() => setCategoriesOpen(true)}
                className="h-10 px-3.5 rounded-full dock-capsule text-white/85 hover:text-white text-[13px] font-semibold whitespace-nowrap shrink-0 flex items-center gap-1.5 active:scale-95 transition-all"
              >
                Todas as Categorias
                <ChevronDown className="w-3.5 h-3.5" />
              </button>
            )}
          </div>
        </div>
      </header>

      <main className="pt-3 space-y-7">
        {/* HERO estilo Netflix: imagem grande, gradiente inferior, ações à esquerda */}
        {heroImage || hasBannerContent ? (
          <section className="relative mx-3 h-[54vh] min-h-[340px] max-h-[480px] rounded-[26px] overflow-hidden shadow-[0_18px_44px_rgba(0,0,0,0.55)] animate-row-reveal">
            {heroImage && (
              <img
                src={heroImage}
                alt={heroTitle || 'Destaque'}
                referrerPolicy="no-referrer"
                loading="eager"
                decoding="async"
                className="absolute inset-0 w-full h-full object-cover hero-kenburns"
              />
            )}
            <div className="absolute inset-0 bg-gradient-to-t from-black/95 via-black/35 to-black/15 pointer-events-none" />
            <div className="absolute inset-x-0 bottom-0 p-5 flex flex-col items-start text-left">
              {banner.logoUrl && (
                <img
                  src={banner.logoUrl}
                  alt={heroTitle}
                  referrerPolicy="no-referrer"
                  className="max-h-16 object-contain mb-2"
                />
              )}
              {heroTitle && (
                <h1 className="text-[30px] leading-tight font-extrabold text-white tracking-tight max-w-[88%] text-balance">
                  {heroTitle}
                </h1>
              )}
              {heroMeta.length > 0 && (
                <p className="text-[13px] font-semibold text-white/85 mt-1.5 tabular-nums">
                  {heroMeta.join('  •  ')}
                </p>
              )}
              {(heroGenre || heroSubtitle) && (
                <p className="text-[12.5px] font-medium text-white/65 mt-1 line-clamp-2 max-w-md">
                  {heroGenre || heroSubtitle}
                </p>
              )}

              <div className="flex items-center gap-2.5 mt-4 w-full max-w-sm">
                <button
                  type="button"
                  onClick={handleHeroPlay}
                  className="flex-1 h-12 px-5 rounded-xl bg-white text-black font-bold text-[15px] flex items-center justify-center gap-2 transition-all active:scale-[0.96] shadow-lg"
                >
                  <Play className="w-[18px] h-[18px] fill-black" />
                  Assistir
                </button>
                {(banner.title || heroFallback) && (
                  <button
                    type="button"
                    onClick={() => {
                      if (banner.title) onToggleBannerList();
                      else if (heroFallback) onSelectMovie(heroFallback);
                    }}
                    className="flex-1 h-12 px-4 rounded-xl dock-capsule text-white font-bold text-[14px] flex items-center justify-center gap-2 transition-all active:scale-[0.96]"
                  >
                    {bannerInList ? <Check className="w-4 h-4" /> : <Plus className="w-4 h-4" />}
                    {bannerInList ? 'Na Lista' : 'Minha Lista'}
                  </button>
                )}
              </div>
            </div>
          </section>
        ) : (
          activeTab === 'home' && (
            <section className="mx-3 rounded-[26px] dock-capsule px-5 py-6 flex flex-col sm:flex-row items-center gap-4 animate-row-reveal">
              <div className="w-12 h-12 rounded-2xl bg-white/10 flex items-center justify-center shrink-0">
                <Film className="w-6 h-6 text-white/80" />
              </div>
              <div className="flex-1 text-center sm:text-left">
                <p className="text-[17px] font-bold text-white tracking-tight">Sem destaque ainda</p>
                <p className="text-[13.5px] font-medium text-white/55 mt-0.5">
                  Adicione filmes, séries e o banner principal no Painel Admin.
                </p>
              </div>
              <button
                type="button"
                onClick={onOpenAdmin}
                className="h-11 px-5 rounded-full bg-white text-black text-[14px] font-bold whitespace-nowrap shrink-0 active:scale-95 transition-transform"
              >
                Abrir Painel Admin
              </button>
            </section>
          )
        )}

        {/* Carrosséis estilo Netflix */}
        <section className="space-y-7">
          {displayedCarousels.carousels.map((carousel, idx) => (
            <section
              key={`${carousel.name}-${idx}`}
              className="animate-row-reveal"
              style={{ animationDelay: `${idx * 70}ms` }}
            >
              <div className="flex items-center justify-between px-4 mb-2.5">
                <h2 className="text-[17px] font-bold text-white tracking-tight">{carousel.name}</h2>
                <ChevronRight className="w-[18px] h-[18px] text-white/40" />
              </div>
              <div className="flex gap-3 overflow-x-auto no-scrollbar px-4 pb-2">
                {carousel.movies.map((movie, mIdx) => (
                  <MovieCard
                    key={`${movie.title}-${mIdx}`}
                    movie={movie}
                    onClick={onSelectMovie}
                    style={{ animationDelay: `${Math.min(80 + mIdx * 35, 360)}ms` }}
                  />
                ))}
              </div>
            </section>
          ))}

          {displayedCarousels.title && (
            <section className="animate-row-reveal">
              <h2 className="text-[17px] font-bold text-white mb-2.5 px-4 tracking-tight">
                {displayedCarousels.title}
              </h2>
              {displayedCarousels.flatMovies && displayedCarousels.flatMovies.length > 0 ? (
                <div className="flex gap-3 overflow-x-auto no-scrollbar px-4 pb-2">
                  {displayedCarousels.flatMovies.map((movie, mIdx) => (
                    <MovieCard
                      key={`${movie.title}-${mIdx}`}
                      movie={movie}
                      onClick={onSelectMovie}
                      style={{ animationDelay: `${Math.min(80 + mIdx * 35, 360)}ms` }}
                    />
                  ))}
                </div>
              ) : (
                <p className="text-[14px] font-medium text-white/45 py-8 text-center px-6">
                  Nenhum conteúdo encontrado para &ldquo;{displayedCarousels.title}&rdquo;
                </p>
              )}
            </section>
          )}

          {activeTab === 'home' &&
            displayedCarousels.carousels.length === 0 &&
            !heroFallback && (
              <div className="px-8 py-10 text-center space-y-2">
                <p className="text-[15px] font-semibold text-white/80">Seu catálogo está vazio no momento.</p>
                <p className="text-[13px] text-white/45">
                  Vá em Perfil → Configurações → Painel Admin para adicionar filmes, séries e carrosséis.
                </p>
              </div>
            )}
        </section>
      </main>

      {/* Overlay Categorias */}
      {categoriesOpen && (
        <div
          className="fixed inset-0 z-[90] bg-black/85 backdrop-blur-2xl flex flex-col animate-fade-slide-up"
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
                  className="w-full h-[52px] px-5 rounded-2xl dock-capsule text-white text-[15px] font-semibold text-center transition-all active:scale-[0.97] animate-fade-slide-up"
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
              className="w-16 h-16 rounded-full bg-white text-black flex items-center justify-center shadow-[0_12px_36px_rgba(0,0,0,0.65)] active:scale-90 transition-transform"
            >
              <X className="w-7 h-7" strokeWidth={2.5} />
            </button>
          </div>
        </div>
      )}
    </div>
  );
};
