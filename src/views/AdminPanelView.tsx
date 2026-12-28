import React from 'react';
import {
  ArrowLeft,
  ChevronRight,
  Clapperboard,
  FilePlus2,
  FolderKanban,
  Pencil,
  Plus,
  Search,
  Trash2,
  UserCircle2,
  X,
} from 'lucide-react';
import {
  AppData,
  Avatar,
  Banner,
  Carousel,
  createEmptyMovie,
  Movie,
  Page,
} from '../types/models';
import { TmdbResult, TmdbService } from '../data/tmdb';

interface AdminPanelViewProps {
  appData: AppData;
  avatars: Avatar[];
  onSaveAppData: (data: AppData) => void;
  onSaveAvatars: (avatars: Avatar[]) => void;
  onBack: () => void;
  showToast: (msg: string) => void;
}

type AdminModal =
  | null
  | 'banner'
  | 'pages'
  | 'add_movie'
  | 'edit_content'
  | 'avatars';

interface DestOption {
  label: string;
  newsCategory?: string;
  pageIndex: number; // -1 = home
  carouselIndex: number;
}

function buildDestinationOptions(data: AppData): DestOption[] {
  const opts: DestOption[] = [
    { label: 'Novidades → Em breve', newsCategory: 'Em breve', pageIndex: -1, carouselIndex: 0 },
    {
      label: 'Novidades → Todo mundo assistindo',
      newsCategory: 'Todo mundo assistindo',
      pageIndex: -1,
      carouselIndex: 0,
    },
    {
      label: 'Novidades → Top 10 Séries',
      newsCategory: 'Top 10 Séries',
      pageIndex: -1,
      carouselIndex: 0,
    },
    {
      label: 'Novidades → Top 10 Filmes',
      newsCategory: 'Top 10 Filmes',
      pageIndex: -1,
      carouselIndex: 0,
    },
  ];

  data.carousels.forEach((c, idx) => {
    opts.push({ label: `Home → ${c.name}`, pageIndex: -1, carouselIndex: idx });
  });

  data.pages.forEach((p, pIdx) => {
    if (p.carousels.length === 0) {
      opts.push({ label: p.name, pageIndex: pIdx, carouselIndex: 0 });
    } else {
      p.carousels.forEach((c, cIdx) => {
        opts.push({ label: `${p.name} → ${c.name}`, pageIndex: pIdx, carouselIndex: cIdx });
      });
    }
  });

  return opts;
}

const FIXED_PAGES: Array<{ name: string; type: Page['type'] }> = [
  { name: 'Home', type: 'home' },
  { name: 'Séries', type: 'series' },
  { name: 'Filmes', type: 'movies' },
  { name: 'Novidades', type: 'news' },
  { name: 'Categorias', type: 'categories' },
];

export const AdminPanelView: React.FC<AdminPanelViewProps> = ({
  appData,
  avatars,
  onSaveAppData,
  onSaveAvatars,
  onBack,
  showToast,
}) => {
  const [modal, setModal] = React.useState<AdminModal>(null);

  // Banner state
  const [bannerDraft, setBannerDraft] = React.useState<Banner>(appData.banner);
  const [bannerQuery, setBannerQuery] = React.useState('');
  const [bannerResults, setBannerResults] = React.useState<TmdbResult[]>([]);
  const [bannerMsg, setBannerMsg] = React.useState('');

  // Pages & carousels state
  const [newPageName, setNewPageName] = React.useState('');
  const [selectedPageKey, setSelectedPageKey] = React.useState<string | null>(null);
  const [newCarouselName, setNewCarouselName] = React.useState('');

  // Add / Edit movie state
  const [movieQuery, setMovieQuery] = React.useState('');
  const [movieResults, setMovieResults] = React.useState<TmdbResult[]>([]);
  const [movieSearchMsg, setMovieSearchMsg] = React.useState('');
  const [movieSearchLoading, setMovieSearchLoading] = React.useState(false);
  const [posterPicker, setPosterPicker] = React.useState<{
    result: TmdbResult;
    posters: string[];
  } | null>(null);

  const [editingMovieRef, setEditingMovieRef] = React.useState<{
    scope: 'home' | 'page';
    pageIndex: number;
    carouselIndex: number;
    movieIndex: number;
  } | null>(null);
  const [movieForm, setMovieForm] = React.useState<Movie | null>(null);
  const [originalTitleField, setOriginalTitleField] = React.useState('');
  const [altNamesField, setAltNamesField] = React.useState('');
  const [castField, setCastField] = React.useState('');
  const [videoUrlField, setVideoUrlField] = React.useState('');
  const [destIdx, setDestIdx] = React.useState(4); // defaults to Home -> first carousel

  // Avatars state
  const [newAvatarName, setNewAvatarName] = React.useState('');
  const [newAvatarUrl, setNewAvatarUrl] = React.useState('');

  const destOptions = React.useMemo(() => buildDestinationOptions(appData), [appData]);

  const openBannerEditor = () => {
    setBannerDraft({ ...appData.banner });
    setBannerQuery('');
    setBannerResults([]);
    setBannerMsg('');
    setModal('banner');
  };

  const handleBannerSearch = async () => {
    if (bannerQuery.trim().length < 2) return;
    setBannerMsg('Buscando...');
    const { results, error } = await TmdbService.searchMulti(bannerQuery.trim());
    setBannerResults(results.slice(0, 6));
    setBannerMsg(error ?? (results.length === 0 ? 'Nenhum resultado encontrado.' : ''));
  };

  const handleBannerPick = async (item: TmdbResult) => {
    const details = await TmdbService.getDetails(item.mediaType, item.id);
    const chosen = details ?? item;
    setBannerDraft((prev) => ({
      ...prev,
      imageUrl: chosen.backdropUrl || chosen.posterUrl || prev.imageUrl,
      title: chosen.title || prev.title,
      subtitle: `${chosen.year} • ${chosen.rating.toFixed(1)}`.replace(/^ • /, ''),
      genre: chosen.genres.join(', '),
    }));
  };

  const saveBanner = (e: React.FormEvent) => {
    e.preventDefault();
    onSaveAppData({ ...appData, banner: bannerDraft });
    showToast('Banner salvo!');
    setModal(null);
  };

  const cloneAppData = (): AppData => JSON.parse(JSON.stringify(appData)) as AppData;

  const ensureFixedPage = (name: string, type: Page['type']): number => {
    const existing = appData.pages.findIndex(
      (p) => p.name.toLowerCase() === name.toLowerCase()
    );
    if (existing >= 0) return existing;
    const next = cloneAppData();
    next.pages.push({
      id: Date.now(),
      name,
      type,
      banners: [],
      carousels: [],
    });
    onSaveAppData(next);
    return next.pages.length - 1;
  };

  const handleCreatePage = (e: React.FormEvent) => {
    e.preventDefault();
    const name = newPageName.trim();
    if (!name) return;
    const next = cloneAppData();
    next.pages.push({
      id: Date.now(),
      name,
      type: 'custom',
      banners: [],
      carousels: [],
    });
    onSaveAppData(next);
    setNewPageName('');
    showToast('Página criada!');
  };

  const handleDeletePage = (pageIndex: number) => {
    const next = cloneAppData();
    next.pages.splice(pageIndex, 1);
    onSaveAppData(next);
    setSelectedPageKey(null);
    showToast('Página excluída!');
  };

  const getSelectedPageCarousels = (): {
    title: string;
    carousels: Carousel[];
    scope: 'home' | 'page';
    pageIndex: number;
  } | null => {
    if (!selectedPageKey) return null;
    if (selectedPageKey === 'home') {
      return { title: 'Home', carousels: appData.carousels, scope: 'home', pageIndex: -1 };
    }
    const pIdx = Number(selectedPageKey);
    const page = appData.pages[pIdx];
    if (!page) return null;
    return { title: page.name, carousels: page.carousels, scope: 'page', pageIndex: pIdx };
  };

  const handleAddCarousel = (e: React.FormEvent) => {
    e.preventDefault();
    const name = newCarouselName.trim();
    const target = getSelectedPageCarousels();
    if (!name || !target) return;
    const next = cloneAppData();
    if (target.scope === 'home') {
      next.carousels.push({ name, movies: [] });
    } else {
      next.pages[target.pageIndex].carousels.push({ name, movies: [] });
    }
    onSaveAppData(next);
    setNewCarouselName('');
    showToast('Carrossel criado!');
  };

  const handleDeleteCarousel = (carouselIndex: number) => {
    const target = getSelectedPageCarousels();
    if (!target) return;
    const next = cloneAppData();
    if (target.scope === 'home') {
      next.carousels.splice(carouselIndex, 1);
    } else {
      next.pages[target.pageIndex].carousels.splice(carouselIndex, 1);
    }
    onSaveAppData(next);
    showToast('Carrossel excluído!');
  };

  const handleTmdbSearch = async () => {
    const q = movieQuery.trim();
    if (q.length < 2) return;
    setMovieSearchLoading(true);
    setMovieSearchMsg('');
    const { results, error } = await TmdbService.searchMulti(q);
    setMovieResults(results.slice(0, 12));
    setMovieSearchMsg(error ?? (results.length === 0 ? 'Nenhum resultado encontrado.' : ''));
    setMovieSearchLoading(false);
  };

  const handleSelectTmdbResult = async (result: TmdbResult) => {
    const posters = await TmdbService.getAllPosters(result.mediaType, result.id);
    if (posters.length > 0) {
      setPosterPicker({ result, posters: posters.slice(0, 12) });
    } else {
      openNewMovieForm(result, result.posterUrl);
    }
  };

  const openNewMovieForm = async (result: TmdbResult | null, posterUrl: string) => {
    setPosterPicker(null);
    const details = result ? await TmdbService.getDetails(result.mediaType, result.id) : null;
    const src = details ?? result;
    setEditingMovieRef(null);
    setMovieForm(
      createEmptyMovie({
        title: src?.title ?? '',
        imageUrl: posterUrl || src?.posterUrl || '',
        genre: src?.genres.join(', ') ?? '',
        year: src?.year ?? '',
        country: src?.country ?? '',
        rating: src?.ageRating ?? 'A14',
        description: src?.overview ?? '',
      })
    );
    setOriginalTitleField(src?.originalTitle ?? '');
    setAltNamesField('');
    setCastField('');
    setVideoUrlField('');
    setDestIdx(Math.min(4, Math.max(0, destOptions.length - 1)));
  };

  const openEditMovieForm = (
    movie: Movie,
    ref: { scope: 'home' | 'page'; pageIndex: number; carouselIndex: number; movieIndex: number }
  ) => {
    setEditingMovieRef(ref);
    setMovieForm(JSON.parse(JSON.stringify(movie)) as Movie);
    setOriginalTitleField(movie.alternativeNames[0] ?? '');
    setAltNamesField(movie.alternativeNames.slice(1).join(', '));
    setCastField(movie.cast.join(', '));
    setVideoUrlField(movie.videoUrls[0] || movie.magnetUri || movie.torrentUrl || movie.trailerUrl || '');
  };

  const handleSaveMovieForm = (e: React.FormEvent) => {
    e.preventDefault();
    if (!movieForm) return;
    const altNames = altNamesField
      .split(',')
      .map((s) => s.trim())
      .filter(Boolean);
    const combinedAlt = [
      ...(originalTitleField.trim() && originalTitleField.trim() !== movieForm.title
        ? [originalTitleField.trim()]
        : []),
      ...altNames,
    ];
    const cast = castField
      .split(',')
      .map((s) => s.trim())
      .filter(Boolean);

    const url = videoUrlField.trim();
    const isMag = url.toLowerCase().startsWith('magnet:') || url.toLowerCase().endsWith('.torrent');

    const finalMovie: Movie = {
      ...movieForm,
      title: movieForm.title.trim() || 'Sem título',
      alternativeNames: combinedAlt,
      cast,
      videoUrls: url && !isMag ? [url] : movieForm.videoUrls.filter((u) => !isMag),
      magnetUri: isMag && url.toLowerCase().startsWith('magnet:') ? url : null,
      torrentUrl: isMag && url.toLowerCase().endsWith('.torrent') ? url : null,
    };

    const next = cloneAppData();
    if (editingMovieRef) {
      if (editingMovieRef.scope === 'home') {
        next.carousels[editingMovieRef.carouselIndex].movies[editingMovieRef.movieIndex] =
          finalMovie;
      } else {
        next.pages[editingMovieRef.pageIndex].carousels[editingMovieRef.carouselIndex].movies[
          editingMovieRef.movieIndex
        ] = finalMovie;
      }
    } else {
      const dest = destOptions[destIdx] ?? destOptions[0];
      if (dest?.newsCategory) {
        let newsIdx = next.pages.findIndex((p) => p.name.toLowerCase() === 'novidades');
        if (newsIdx < 0) {
          next.pages.push({
            id: Date.now(),
            name: 'Novidades',
            type: 'news',
            banners: [],
            carousels: [],
          });
          newsIdx = next.pages.length - 1;
        }
        const newsPage = next.pages[newsIdx];
        let car = newsPage.carousels.find(
          (c) => c.name.toLowerCase() === dest.newsCategory!.toLowerCase()
        );
        if (!car) {
          car = { name: dest.newsCategory!, movies: [] };
          newsPage.carousels.push(car);
        }
        car.movies.push(finalMovie);
      } else if (dest && dest.pageIndex === -1) {
        if (!next.carousels[dest.carouselIndex]) {
          next.carousels.push({ name: 'Em Alta', movies: [] });
        }
        next.carousels[dest.carouselIndex].movies.push(finalMovie);
      } else if (dest) {
        const page = next.pages[dest.pageIndex];
        if (page) {
          if (page.carousels.length === 0) {
            page.carousels.push({ name: page.name, movies: [finalMovie] });
          } else {
            page.carousels[dest.carouselIndex].movies.push(finalMovie);
          }
        }
      }
    }

    onSaveAppData(next);
    setMovieForm(null);
    setEditingMovieRef(null);
    showToast('Salvo!');
  };

  const handleDeleteMovie = (ref: {
    scope: 'home' | 'page';
    pageIndex: number;
    carouselIndex: number;
    movieIndex: number;
  }) => {
    const next = cloneAppData();
    if (ref.scope === 'home') {
      next.carousels[ref.carouselIndex].movies.splice(ref.movieIndex, 1);
    } else {
      next.pages[ref.pageIndex].carousels[ref.carouselIndex].movies.splice(ref.movieIndex, 1);
    }
    onSaveAppData(next);
    setMovieForm(null);
    setEditingMovieRef(null);
    showToast('Conteúdo removido!');
  };

  const handleAddAvatar = (e: React.FormEvent) => {
    e.preventDefault();
    if (!newAvatarName.trim() || !newAvatarUrl.trim()) return;
    onSaveAvatars([
      ...avatars,
      {
        id: Date.now(),
        name: newAvatarName.trim(),
        imageUrl: newAvatarUrl.trim(),
        colorIndex: avatars.length % 4,
      },
    ]);
    setNewAvatarName('');
    setNewAvatarUrl('');
    showToast('Avatar adicionado!');
  };

  const menuItems = [
    {
      title: 'Banner',
      desc: 'Editar banner principal da Home',
      icon: Clapperboard,
      onClick: openBannerEditor,
    },
    {
      title: 'Criar Página/Carrossel/Banner',
      desc: 'Criar e gerenciar páginas e carrosséis',
      icon: FolderKanban,
      onClick: () => {
        setSelectedPageKey(null);
        setModal('pages');
      },
    },
    {
      title: 'Adicionar Filmes/Séries',
      desc: 'Buscar e adicionar novos conteúdos',
      icon: FilePlus2,
      onClick: () => {
        setMovieQuery('');
        setMovieResults([]);
        setMovieSearchMsg('');
        setPosterPicker(null);
        setMovieForm(null);
        setModal('add_movie');
      },
    },
    {
      title: 'Editar Conteúdos',
      desc: 'Editar filmes, séries e banners',
      icon: Pencil,
      onClick: () => {
        setMovieForm(null);
        setModal('edit_content');
      },
    },
    {
      title: 'Avatares',
      desc: 'Adicionar e editar avatares',
      icon: UserCircle2,
      onClick: () => setModal('avatars'),
    },
  ];

  const selectedPageInfo = getSelectedPageCarousels();

  return (
    <div className="min-h-screen bg-black pb-16">
      {/* Barra superior com safe-area real para nunca bater no relógio/notch */}
      <header className="sticky top-0 z-30 safe-top bg-black/80 backdrop-blur-2xl">
        <div className="h-14 px-3 flex items-center gap-2">
          <button
            type="button"
            onClick={onBack}
            aria-label="Voltar"
            className="w-10 h-10 rounded-full liquid-glass-pill flex items-center justify-center text-white active:scale-95 transition-all"
          >
            <ArrowLeft className="w-5 h-5" />
          </button>
          <h1 className="text-xl font-extrabold text-white tracking-tight ml-1">Painel Admin</h1>
        </div>
      </header>

      <main className="max-w-2xl mx-auto px-5 pt-6">
        <h2 className="text-3xl font-extrabold text-white tracking-tight">Painel Admin</h2>
        <p className="text-[15px] font-medium text-[#98989D] mt-1.5 mb-7">
          Gerencie todo o conteúdo do app
        </p>

        <div className="space-y-3">
          {menuItems.map((item, idx) => {
            const Icon = item.icon;
            return (
              <button
                key={item.title}
                type="button"
                onClick={item.onClick}
                className="w-full p-4 rounded-2xl admin-card-bg hover:bg-[#2C2C2E] active:scale-[0.98] flex items-center gap-4 text-left transition-all animate-fade-slide-up"
                style={{ animationDelay: `${idx * 45}ms` }}
              >
                <div className="w-12 h-12 rounded-2xl bg-[#0A84FF]/15 border border-[#0A84FF]/20 flex items-center justify-center shrink-0 text-[#2997FF]">
                  <Icon className="w-5 h-5" />
                </div>
                <div className="min-w-0 flex-1">
                  <p className="text-[17px] font-bold text-white truncate">{item.title}</p>
                  <p className="text-[14px] font-medium text-[#98989D] truncate mt-0.5">{item.desc}</p>
                </div>
                <ChevronRight className="w-5 h-5 text-[#636366] shrink-0" />
              </button>
            );
          })}
        </div>
      </main>

      {/* Modal wrapper */}
      {modal && (
        <div
          className="fixed inset-0 z-50 bg-black/75 backdrop-blur-md flex items-center justify-center p-4"
          onClick={() => {
            setModal(null);
            setMovieForm(null);
            setPosterPicker(null);
          }}
        >
          <div
            onClick={(e) => e.stopPropagation()}
            className="w-full max-w-xl max-h-[88vh] overflow-y-auto br-scrollbar liquid-glass-sheet rounded-[28px] p-6 animate-sheet-enter"
          >
            {/* Header do modal */}
            <div className="flex items-center justify-between mb-4">
              <h3 className="text-lg font-bold text-white">
                {modal === 'banner' && 'Editar Banner'}
                {modal === 'pages' && (selectedPageInfo ? selectedPageInfo.title : 'Gerenciar Páginas')}
                {modal === 'add_movie' && (movieForm ? 'Adicionar Conteúdo' : posterPicker ? 'Escolha uma capa' : 'Adicionar Filmes/Séries')}
                {modal === 'edit_content' && (movieForm ? 'Editar Conteúdo' : 'Editar Conteúdos')}
                {modal === 'avatars' && 'Avatares'}
              </h3>
              <button
                type="button"
                onClick={() => {
                  setModal(null);
                  setMovieForm(null);
                  setPosterPicker(null);
                }}
                aria-label="Fechar"
                className="w-9 h-9 rounded-full hover:bg-white/10 flex items-center justify-center text-[#8E8E93] hover:text-white"
              >
                <X className="w-5 h-5" />
              </button>
            </div>

            {/* BANNER */}
            {modal === 'banner' && (
              <form onSubmit={saveBanner} className="space-y-3">
                <label className="block text-xs text-[#8E8E93]">Título</label>
                <input
                  value={bannerDraft.title}
                  onChange={(e) => setBannerDraft({ ...bannerDraft, title: e.target.value })}
                  className="w-full h-11 px-3 br-input text-sm"
                />
                <label className="block text-xs text-[#8E8E93]">Subtítulo</label>
                <input
                  value={bannerDraft.subtitle}
                  onChange={(e) => setBannerDraft({ ...bannerDraft, subtitle: e.target.value })}
                  className="w-full h-11 px-3 br-input text-sm"
                />
                <label className="block text-xs text-[#8E8E93]">Gêneros</label>
                <input
                  value={bannerDraft.genre}
                  onChange={(e) => setBannerDraft({ ...bannerDraft, genre: e.target.value })}
                  className="w-full h-11 px-3 br-input text-sm"
                />
                <label className="block text-xs text-[#8E8E93]">URL da Capa</label>
                <input
                  value={bannerDraft.imageUrl}
                  onChange={(e) => setBannerDraft({ ...bannerDraft, imageUrl: e.target.value })}
                  placeholder="https://..."
                  className="w-full h-11 px-3 br-input text-sm"
                />

                <label className="block text-xs text-[#8E8E93]">Buscar capa no TMDB</label>
                <div className="flex gap-2">
                  <input
                    value={bannerQuery}
                    onChange={(e) => setBannerQuery(e.target.value)}
                    placeholder="Digite o nome..."
                    className="flex-1 h-10 px-3 br-input text-sm"
                  />
                  <button
                    type="button"
                    onClick={handleBannerSearch}
                    className="px-4 h-10 rounded-lg bg-[#24283B] text-white text-sm font-medium hover:bg-[#323750]"
                  >
                    Buscar
                  </button>
                </div>
                {bannerMsg && <p className="text-xs text-[#7AA2F7]">{bannerMsg}</p>}
                {bannerResults.length > 0 && (
                  <div className="grid grid-cols-3 gap-2 pt-1">
                    {bannerResults.map((r) => (
                      <button
                        key={r.id}
                        type="button"
                        onClick={() => handleBannerPick(r)}
                        className="aspect-[2/3] rounded overflow-hidden bg-[#1A1A2E] hover:ring-2 ring-white"
                      >
                        {r.posterUrl && (
                          <img
                            src={r.posterUrl}
                            alt={r.title}
                            referrerPolicy="no-referrer"
                            className="w-full h-full object-cover"
                          />
                        )}
                      </button>
                    ))}
                  </div>
                )}

                <label className="block text-xs text-[#8E8E93]">URL do Logotipo</label>
                <input
                  value={bannerDraft.logoUrl}
                  onChange={(e) => setBannerDraft({ ...bannerDraft, logoUrl: e.target.value })}
                  placeholder="https://..."
                  className="w-full h-11 px-3 br-input text-sm"
                />
                <label className="block text-xs text-[#8E8E93]">URL do Trailer ou Vídeo</label>
                <input
                  value={bannerDraft.trailerUrl}
                  onChange={(e) => setBannerDraft({ ...bannerDraft, trailerUrl: e.target.value })}
                  placeholder="https://... (.mp4, .webm, magnet:...)"
                  className="w-full h-11 px-3 br-input text-sm"
                />

                <div className="flex gap-2 pt-3">
                  <button
                    type="button"
                    onClick={() => setModal(null)}
                    className="flex-1 min-h-[42px] rounded-lg bg-white/10 text-sm text-white"
                  >
                    Cancelar
                  </button>
                  <button
                    type="submit"
                    className="flex-1 min-h-[42px] rounded-lg bg-[#E50914] text-sm font-bold text-white"
                  >
                    Salvar
                  </button>
                </div>
              </form>
            )}

            {/* PÁGINAS & CARROSSÉIS */}
            {modal === 'pages' && !selectedPageInfo && (
              <div className="space-y-4">
                <div>
                  <p className="text-xs font-semibold text-[#8E8E93] mb-2">Páginas</p>
                  <div className="space-y-1.5">
                    {FIXED_PAGES.map((fp) => (
                      <button
                        key={fp.type}
                        type="button"
                        onClick={() => {
                          if (fp.type === 'home') {
                            setSelectedPageKey('home');
                          } else {
                            const idx = ensureFixedPage(fp.name, fp.type);
                            setSelectedPageKey(String(idx));
                          }
                        }}
                        className="w-full px-3.5 py-3 rounded-lg bg-[#1A1A2E] hover:bg-[#24283B] flex items-center justify-between text-left"
                      >
                        <span className="text-sm font-medium text-white">{fp.name}</span>
                        <span className="text-xs text-[#8E8E93]">Página fixa</span>
                      </button>
                    ))}
                    {appData.pages.map((p, idx) =>
                      FIXED_PAGES.some(
                        (f) => f.name.toLowerCase() === p.name.toLowerCase()
                      ) ? null : (
                        <div
                          key={p.id}
                          className="flex items-center gap-2 bg-[#1A1A2E] rounded-lg pr-2"
                        >
                          <button
                            type="button"
                            onClick={() => setSelectedPageKey(String(idx))}
                            className="flex-1 px-3.5 py-3 flex items-center justify-between text-left"
                          >
                            <span className="text-sm font-medium text-white">{p.name}</span>
                            <span className="text-xs text-[#8E8E93]">Personalizada</span>
                          </button>
                          <button
                            type="button"
                            onClick={() => handleDeletePage(idx)}
                            aria-label={`Excluir ${p.name}`}
                            className="p-2 text-[#8E8E93] hover:text-[#E50914]"
                          >
                            <Trash2 className="w-4 h-4" />
                          </button>
                        </div>
                      )
                    )}
                  </div>
                </div>

                <form onSubmit={handleCreatePage} className="space-y-2 pt-2 border-t border-white/[0.06]">
                  <p className="text-xs font-semibold text-[#8E8E93]">Criar Nova Página</p>
                  <input
                    value={newPageName}
                    onChange={(e) => setNewPageName(e.target.value)}
                    placeholder="Nome da nova página"
                    className="w-full h-11 px-3 br-input text-sm"
                  />
                  <button
                    type="submit"
                    className="w-full min-h-[42px] rounded-lg bg-[#2ECC71] text-black font-bold text-sm"
                  >
                    Criar Página
                  </button>
                </form>
              </div>
            )}

            {modal === 'pages' && selectedPageInfo && (
              <div className="space-y-4">
                <button
                  type="button"
                  onClick={() => setSelectedPageKey(null)}
                  className="text-xs text-[#7AA2F7] hover:underline flex items-center gap-1"
                >
                  <ArrowLeft className="w-3.5 h-3.5" />
                  Voltar para páginas
                </button>

                <div className="space-y-1.5">
                  {selectedPageInfo.carousels.map((c, cIdx) => (
                    <div
                      key={`${c.name}-${cIdx}`}
                      className="flex items-center justify-between px-3.5 py-3 rounded-lg bg-[#1A1A2E]"
                    >
                      <div>
                        <p className="text-sm font-medium text-white">{c.name}</p>
                        <p className="text-xs text-[#8E8E93] tabular-nums">
                          {c.movies.length} itens
                        </p>
                      </div>
                      <button
                        type="button"
                        onClick={() => handleDeleteCarousel(cIdx)}
                        aria-label={`Excluir ${c.name}`}
                        className="p-2 text-[#8E8E93] hover:text-[#E50914]"
                      >
                        <Trash2 className="w-4 h-4" />
                      </button>
                    </div>
                  ))}
                  {selectedPageInfo.carousels.length === 0 && (
                    <p className="text-xs text-[#8E8E93] py-4 text-center">
                      Nenhum carrossel nesta página ainda.
                    </p>
                  )}
                </div>

                <form onSubmit={handleAddCarousel} className="space-y-2 pt-2 border-t border-white/[0.06]">
                  <input
                    value={newCarouselName}
                    onChange={(e) => setNewCarouselName(e.target.value)}
                    placeholder="Nome do novo carrossel"
                    className="w-full h-11 px-3 br-input text-sm"
                  />
                  <button
                    type="submit"
                    className="w-full min-h-[42px] rounded-lg bg-[#2ECC71] text-black font-bold text-sm"
                  >
                    Adicionar Carrossel
                  </button>
                </form>
              </div>
            )}

            {/* ADICIONAR FILME/SÉRIE */}
            {modal === 'add_movie' && !posterPicker && !movieForm && (
              <div className="space-y-4">
                <div>
                  <label className="block text-xs text-[#8E8E93] mb-1.5">Buscar no TMDB</label>
                  <div className="flex gap-2">
                    <input
                      value={movieQuery}
                      onChange={(e) => setMovieQuery(e.target.value)}
                      onKeyDown={(e) => e.key === 'Enter' && handleTmdbSearch()}
                      placeholder="Digite o nome..."
                      className="flex-1 h-11 px-3 br-input text-sm"
                    />
                    <button
                      type="button"
                      onClick={handleTmdbSearch}
                      disabled={movieSearchLoading}
                      className="h-11 px-4 rounded-lg bg-[#7AA2F7] text-[#0F111A] font-bold text-sm flex items-center gap-1.5"
                    >
                      <Search className="w-4 h-4" />
                      Buscar
                    </button>
                  </div>
                </div>

                {movieSearchMsg && (
                  <p className="text-xs text-[#7AA2F7] bg-[#1A1A2E] rounded-lg p-3">
                    {movieSearchMsg}
                  </p>
                )}

                <button
                  type="button"
                  onClick={() => openNewMovieForm(null, '')}
                  className="w-full min-h-[44px] rounded-lg bg-[#1A1A2E] hover:bg-[#24283B] border border-white/[0.06] text-white text-sm font-semibold flex items-center justify-center gap-2"
                >
                  <Plus className="w-4 h-4" />
                  Adicionar manualmente
                </button>

                <div className="space-y-2">
                  {movieResults.map((r) => (
                    <button
                      key={`${r.mediaType}-${r.id}`}
                      type="button"
                      onClick={() => handleSelectTmdbResult(r)}
                      className="w-full p-2 rounded-lg bg-[#1A1A2E] hover:bg-[#24283B] flex items-center gap-3 text-left"
                    >
                      <div className="w-12 h-16 rounded bg-[#0F111A] overflow-hidden shrink-0">
                        {r.posterUrl && (
                          <img
                            src={r.posterUrl}
                            alt={r.title}
                            referrerPolicy="no-referrer"
                            className="w-full h-full object-cover"
                          />
                        )}
                      </div>
                      <div className="min-w-0">
                        <p className="text-sm font-semibold text-white truncate">{r.title}</p>
                        <p className="text-xs text-[#8E8E93]">
                          {r.mediaType === 'movie' ? 'Filme' : 'Série'}
                          {r.year ? ` · ${r.year}` : ''}
                        </p>
                      </div>
                    </button>
                  ))}
                </div>
              </div>
            )}

            {modal === 'add_movie' && posterPicker && !movieForm && (
              <div className="space-y-3">
                <button
                  type="button"
                  onClick={() => setPosterPicker(null)}
                  className="text-xs text-[#7AA2F7] hover:underline flex items-center gap-1"
                >
                  <ArrowLeft className="w-3.5 h-3.5" />
                  Voltar aos resultados
                </button>
                <div className="grid grid-cols-3 gap-2">
                  {posterPicker.posters.map((url, idx) => (
                    <button
                      key={idx}
                      type="button"
                      onClick={() => openNewMovieForm(posterPicker.result, url)}
                      className="aspect-[2/3] rounded overflow-hidden bg-[#1A1A2E] hover:ring-2 ring-white"
                    >
                      <img
                        src={url}
                        alt={`Capa ${idx + 1}`}
                        referrerPolicy="no-referrer"
                        className="w-full h-full object-cover"
                      />
                    </button>
                  ))}
                </div>
              </div>
            )}

            {/* EDITAR CONTEÚDOS LIST */}
            {modal === 'edit_content' && !movieForm && (
              <div className="space-y-4">
                <button
                  type="button"
                  onClick={openBannerEditor}
                  className="w-full px-3.5 py-3 rounded-lg bg-[#1A1A2E] hover:bg-[#24283B] text-white text-sm font-semibold text-left flex items-center justify-between"
                >
                  <span>Editar Banner Principal</span>
                  <ChevronRight className="w-4 h-4 text-[#8E8E93]" />
                </button>

                {appData.carousels.map((c, cIdx) => (
                  <div key={`h-${c.name}-${cIdx}`}>
                    <p className="text-xs font-bold text-[#6db3f2] mb-1.5">Home · {c.name}</p>
                    <div className="space-y-1">
                      {c.movies.map((m, mIdx) => (
                        <button
                          key={`${m.title}-${mIdx}`}
                          type="button"
                          onClick={() =>
                            openEditMovieForm(m, {
                              scope: 'home',
                              pageIndex: -1,
                              carouselIndex: cIdx,
                              movieIndex: mIdx,
                            })
                          }
                          className="w-full px-3 py-2.5 rounded-lg bg-[#1A1A2E] hover:bg-[#24283B] flex items-center justify-between text-left"
                        >
                          <span className="text-sm text-white truncate">{m.title}</span>
                          <span className="text-xs text-[#8E8E93] tabular-nums">{m.year}</span>
                        </button>
                      ))}
                      {c.movies.length === 0 && (
                        <p className="text-xs text-[#565F89] px-1">Sem itens</p>
                      )}
                    </div>
                  </div>
                ))}

                {appData.pages.map((p, pIdx) => (
                  <div key={p.id} className="space-y-2 pt-2 border-t border-white/[0.06]">
                    <p className="text-xs font-bold text-[#6db3f2]">{p.name}</p>
                    {p.carousels.map((c, cIdx) => (
                      <div key={`p-${p.id}-${cIdx}`} className="pl-2 space-y-1">
                        <p className="text-xs text-[#8E8E93]">{c.name}</p>
                        {c.movies.map((m, mIdx) => (
                          <button
                            key={`${m.title}-${mIdx}`}
                            type="button"
                            onClick={() =>
                              openEditMovieForm(m, {
                                scope: 'page',
                                pageIndex: pIdx,
                                carouselIndex: cIdx,
                                movieIndex: mIdx,
                              })
                            }
                            className="w-full px-3 py-2.5 rounded-lg bg-[#1A1A2E] hover:bg-[#24283B] flex items-center justify-between text-left"
                          >
                            <span className="text-sm text-white truncate">{m.title}</span>
                            <span className="text-xs text-[#8E8E93] tabular-nums">{m.year}</span>
                          </button>
                        ))}
                      </div>
                    ))}
                  </div>
                ))}
              </div>
            )}

            {/* FORMULÁRIO DE FILME/SÉRIE */}
            {(modal === 'add_movie' || modal === 'edit_content') && movieForm && (
              <form onSubmit={handleSaveMovieForm} className="space-y-3">
                <label className="block text-xs text-[#8E8E93]">Título</label>
                <input
                  value={movieForm.title}
                  onChange={(e) => setMovieForm({ ...movieForm, title: e.target.value })}
                  className="w-full h-10 px-3 br-input text-sm"
                  required
                />

                <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                  <div>
                    <label className="block text-xs text-[#8E8E93] mb-1">Título Original</label>
                    <input
                      value={originalTitleField}
                      onChange={(e) => setOriginalTitleField(e.target.value)}
                      className="w-full h-10 px-3 br-input text-sm"
                    />
                  </div>
                  <div>
                    <label className="block text-xs text-[#8E8E93] mb-1">Ano</label>
                    <input
                      value={movieForm.year}
                      onChange={(e) => setMovieForm({ ...movieForm, year: e.target.value })}
                      className="w-full h-10 px-3 br-input text-sm"
                    />
                  </div>
                </div>

                <label className="block text-xs text-[#8E8E93]">Nomes Alternativos (vírgula)</label>
                <input
                  value={altNamesField}
                  onChange={(e) => setAltNamesField(e.target.value)}
                  className="w-full h-10 px-3 br-input text-sm"
                />

                <label className="block text-xs text-[#8E8E93]">URL da Capa</label>
                <input
                  value={movieForm.imageUrl}
                  onChange={(e) => setMovieForm({ ...movieForm, imageUrl: e.target.value })}
                  placeholder="https://..."
                  className="w-full h-10 px-3 br-input text-sm"
                />

                <label className="block text-xs text-[#8E8E93]">URL do Vídeo ou Magnet</label>
                <input
                  value={videoUrlField}
                  onChange={(e) => setVideoUrlField(e.target.value)}
                  placeholder="https://...mp4 ou magnet:?xt=..."
                  className="w-full h-10 px-3 br-input text-sm"
                />

                <div className="grid grid-cols-2 sm:grid-cols-3 gap-3">
                  <div>
                    <label className="block text-xs text-[#8E8E93] mb-1">Gêneros</label>
                    <input
                      value={movieForm.genre}
                      onChange={(e) => setMovieForm({ ...movieForm, genre: e.target.value })}
                      className="w-full h-10 px-3 br-input text-sm"
                    />
                  </div>
                  <div>
                    <label className="block text-xs text-[#8E8E93] mb-1">País</label>
                    <input
                      value={movieForm.country}
                      onChange={(e) => setMovieForm({ ...movieForm, country: e.target.value })}
                      className="w-full h-10 px-3 br-input text-sm"
                    />
                  </div>
                  <div>
                    <label className="block text-xs text-[#8E8E93] mb-1">Classificação</label>
                    <input
                      value={movieForm.rating}
                      onChange={(e) => setMovieForm({ ...movieForm, rating: e.target.value })}
                      className="w-full h-10 px-3 br-input text-sm"
                    />
                  </div>
                </div>

                <label className="block text-xs text-[#8E8E93]">Elenco (vírgula)</label>
                <input
                  value={castField}
                  onChange={(e) => setCastField(e.target.value)}
                  className="w-full h-10 px-3 br-input text-sm"
                />

                <label className="block text-xs text-[#8E8E93]">Qualidade</label>
                <select
                  value={movieForm.resolution}
                  onChange={(e) => setMovieForm({ ...movieForm, resolution: e.target.value })}
                  className="w-full h-10 px-3 br-input text-sm"
                >
                  <option value="HD">HD</option>
                  <option value="FullHD">FullHD</option>
                  <option value="4K">4K</option>
                </select>

                <label className="block text-xs text-[#8E8E93]">Sinopse</label>
                <textarea
                  rows={3}
                  value={movieForm.description}
                  onChange={(e) => setMovieForm({ ...movieForm, description: e.target.value })}
                  className="w-full p-3 br-input text-sm"
                />

                <div className="grid grid-cols-2 sm:grid-cols-3 gap-2 pt-1 text-sm text-white">
                  <label className="flex items-center gap-2">
                    <input
                      type="checkbox"
                      checked={movieForm.isDubbed}
                      onChange={(e) => setMovieForm({ ...movieForm, isDubbed: e.target.checked })}
                      className="accent-[#E50914]"
                    />
                    Dublado
                  </label>
                  <label className="flex items-center gap-2">
                    <input
                      type="checkbox"
                      checked={movieForm.isSubtitled}
                      onChange={(e) =>
                        setMovieForm({ ...movieForm, isSubtitled: e.target.checked })
                      }
                      className="accent-[#E50914]"
                    />
                    Legendado
                  </label>
                  <label className="flex items-center gap-2">
                    <input
                      type="checkbox"
                      checked={movieForm.isNew}
                      onChange={(e) => setMovieForm({ ...movieForm, isNew: e.target.checked })}
                      className="accent-[#E50914]"
                    />
                    Novo
                  </label>
                  <label className="flex items-center gap-2">
                    <input
                      type="checkbox"
                      checked={movieForm.hasNewEpisodes}
                      onChange={(e) =>
                        setMovieForm({ ...movieForm, hasNewEpisodes: e.target.checked })
                      }
                      className="accent-[#E50914]"
                    />
                    EP Novo
                  </label>
                  <label className="flex items-center gap-2">
                    <input
                      type="checkbox"
                      checked={movieForm.dubbingAdded}
                      onChange={(e) =>
                        setMovieForm({ ...movieForm, dubbingAdded: e.target.checked })
                      }
                      className="accent-[#E50914]"
                    />
                    DUB+
                  </label>
                </div>

                {!editingMovieRef && (
                  <div>
                    <label className="block text-xs text-[#8E8E93] mb-1">
                      Destino do Conteúdo
                    </label>
                    <select
                      value={destIdx}
                      onChange={(e) => setDestIdx(Number(e.target.value))}
                      className="w-full h-10 px-3 br-input text-sm"
                    >
                      {destOptions.map((o, idx) => (
                        <option key={`${o.label}-${idx}`} value={idx}>
                          {o.label}
                        </option>
                      ))}
                    </select>
                  </div>
                )}

                <div className="flex gap-2 pt-3">
                  {editingMovieRef && (
                    <button
                      type="button"
                      onClick={() => handleDeleteMovie(editingMovieRef)}
                      className="min-h-[42px] px-4 rounded-lg bg-[#E50914]/20 text-[#ff6b72] text-sm font-semibold hover:bg-[#E50914]/30"
                    >
                      Excluir
                    </button>
                  )}
                  <button
                    type="button"
                    onClick={() => {
                      setMovieForm(null);
                      setEditingMovieRef(null);
                    }}
                    className="flex-1 min-h-[42px] rounded-lg bg-white/10 text-sm text-white"
                  >
                    Cancelar
                  </button>
                  <button
                    type="submit"
                    className="flex-1 min-h-[42px] rounded-lg bg-[#E50914] text-sm font-bold text-white"
                  >
                    Salvar
                  </button>
                </div>
              </form>
            )}

            {/* AVATARES */}
            {modal === 'avatars' && (
              <div className="space-y-4">
                <div className="space-y-2">
                  {avatars.map((av, idx) => (
                    <div
                      key={av.id}
                      className="flex items-center gap-3 p-2.5 rounded-lg bg-[#1A1A2E]"
                    >
                      <img
                        src={av.imageUrl}
                        alt={av.name}
                        referrerPolicy="no-referrer"
                        className="w-10 h-10 rounded object-cover bg-[#0F111A]"
                      />
                      <span className="flex-1 text-sm text-white truncate">{av.name}</span>
                      <button
                        type="button"
                        onClick={() => {
                          onSaveAvatars(avatars.filter((_, i) => i !== idx));
                          showToast('Avatar removido!');
                        }}
                        aria-label={`Excluir ${av.name}`}
                        className="p-2 text-[#8E8E93] hover:text-[#E50914]"
                      >
                        <Trash2 className="w-4 h-4" />
                      </button>
                    </div>
                  ))}
                </div>

                <form onSubmit={handleAddAvatar} className="space-y-2 pt-3 border-t border-white/[0.06]">
                  <p className="text-xs font-semibold text-[#8E8E93]">Adicionar</p>
                  <input
                    value={newAvatarName}
                    onChange={(e) => setNewAvatarName(e.target.value)}
                    placeholder="Nome"
                    className="w-full h-10 px-3 br-input text-sm"
                  />
                  <input
                    value={newAvatarUrl}
                    onChange={(e) => setNewAvatarUrl(e.target.value)}
                    placeholder="URL da imagem"
                    className="w-full h-10 px-3 br-input text-sm"
                  />
                  <button
                    type="submit"
                    className="w-full min-h-[42px] rounded-lg bg-[#2ECC71] text-black font-bold text-sm"
                  >
                    Adicionar
                  </button>
                </form>
              </div>
            )}
          </div>
        </div>
      )}
    </div>
  );
};
