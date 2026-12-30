import React from 'react';
import {
  AppData,
  Avatar,
  Movie,
  UserProfile,
  createEmptyMovie,
} from './types/models';
import { StorageManager } from './data/storage';
import { isTorrentUrl } from './utils/media';
import { LiquidGlassNavBar, NavTab } from './components/LiquidGlassNavBar';
import { MovieDetailsModal } from './components/MovieDetailsModal';
import { LoginView } from './views/LoginView';
import { ProfileSelectView } from './views/ProfileSelectView';
import { HomeView } from './views/HomeView';
import { NewsView } from './views/NewsView';
import { SearchView } from './views/SearchView';
import { ProfileView } from './views/ProfileView';
import { AdminPanelView } from './views/AdminPanelView';
import { VideoPlayerView } from './views/VideoPlayerView';
import { TorrentEngineView } from './views/TorrentEngineView';

type Screen = 'login' | 'profiles' | 'main' | 'admin' | 'player' | 'torrent';

export default function App() {
  const [profiles, setProfiles] = React.useState<UserProfile[]>(() =>
    StorageManager.loadProfiles(),
  );
  const [avatars, setAvatars] = React.useState<Avatar[]>(() =>
    StorageManager.loadAvatars(),
  );
  const [appData, setAppData] = React.useState<AppData>(() =>
    StorageManager.loadAppData(),
  );
  const [currentProfile, setCurrentProfile] = React.useState<UserProfile | null>(
    () => (StorageManager.isLoggedIn() ? StorageManager.getCurrentProfile() : null),
  );
  const [screen, setScreen] = React.useState<Screen>(() => {
    if (!StorageManager.isLoggedIn()) return 'login';
    return StorageManager.getCurrentProfile() ? 'main' : 'profiles';
  });
  const [returnScreen, setReturnScreen] = React.useState<Screen>('main');
  const [activeTab, setActiveTab] = React.useState<NavTab>('home');
  const [categoriesOpen, setCategoriesOpen] = React.useState(false);
  const [glassOpacity, setGlassOpacity] = React.useState<number>(() =>
    StorageManager.loadGlassOpacity(),
  );

  const handleChangeGlassOpacity = React.useCallback((value: number) => {
    setGlassOpacity(value);
    StorageManager.saveGlassOpacity(value);
  }, []);

  React.useEffect(() => {
    const ratio = glassOpacity / 100;
    const root = document.documentElement;
    root.style.setProperty('--glass-opacity', ratio.toFixed(2));
    root.style.setProperty('--glass-bg-alpha', (0.24 + ratio * 0.40).toFixed(2));
    root.style.setProperty('--glass-surface-alpha', (0.38 + ratio * 0.34).toFixed(2));
    root.style.setProperty('--glass-blur', `${Math.round(18 + ratio * 16)}px`);
    root.style.setProperty('--glass-rim-alpha', (0.28 - ratio * 0.12).toFixed(2));
  }, [glassOpacity]);

  const [myList, setMyList] = React.useState<Movie[]>(() => {
    const p = StorageManager.getCurrentProfile();
    return p ? StorageManager.loadMyList(p.id) : [];
  });
  const [reminders, setReminders] = React.useState<string[]>(() => {
    const p = StorageManager.getCurrentProfile();
    return p ? StorageManager.loadReminders(p.id) : [];
  });

  const [selectedMovie, setSelectedMovie] = React.useState<Movie | null>(null);
  const [playerTarget, setPlayerTarget] = React.useState<{ url: string; title: string }>({
    url: '',
    title: '',
  });
  const [torrentMagnet, setTorrentMagnet] = React.useState('');

  const [toastMessage, setToastMessage] = React.useState<string | null>(null);
  const toastTimerRef = React.useRef<number | null>(null);

  const showToast = React.useCallback((msg: string) => {
    setToastMessage(msg);
    if (toastTimerRef.current !== null) {
      window.clearTimeout(toastTimerRef.current);
    }
    toastTimerRef.current = window.setTimeout(() => {
      setToastMessage(null);
      toastTimerRef.current = null;
    }, 2600);
  }, []);

  React.useEffect(() => {
    return () => {
      if (toastTimerRef.current !== null) {
        window.clearTimeout(toastTimerRef.current);
      }
    };
  }, []);

  const allMovies = React.useMemo(() => {
    const list: Movie[] = [];
    const seen = new Set<string>();
    const push = (m: Movie) => {
      if (!seen.has(m.title)) {
        seen.add(m.title);
        list.push(m);
      }
    };
    appData.carousels.forEach((c) => c.movies.forEach(push));
    appData.pages.forEach((p) => p.carousels.forEach((c) => c.movies.forEach(push)));
    return list;
  }, [appData]);

  const myListTitles = React.useMemo(() => myList.map((m) => m.title), [myList]);

  const syncProfileLists = React.useCallback((profile: UserProfile) => {
    setMyList(StorageManager.loadMyList(profile.id));
    setReminders(StorageManager.loadReminders(profile.id));
  }, []);

  const handleLoginSuccess = React.useCallback(() => {
    StorageManager.saveLoginState(true);
    setProfiles(StorageManager.loadProfiles());
    setScreen('profiles');
  }, []);

  const handleSelectProfile = React.useCallback(
    (profile: UserProfile) => {
      StorageManager.saveCurrentProfile(profile.id);
      setCurrentProfile(profile);
      syncProfileLists(profile);
      setActiveTab('home');
      setScreen('main');
    },
    [syncProfileLists],
  );

  const handleSaveProfiles = React.useCallback(
    (next: UserProfile[]) => {
      StorageManager.saveProfiles(next);
      setProfiles(next);
      if (currentProfile) {
        const updated = next.find((p) => p.id === currentProfile.id) ?? null;
        setCurrentProfile(updated);
      }
    },
    [currentProfile],
  );

  const handleSaveAvatars = React.useCallback((next: Avatar[]) => {
    StorageManager.saveAvatars(next);
    setAvatars(next);
  }, []);

  const handleSaveAppData = React.useCallback((next: AppData) => {
    StorageManager.saveAppData(next);
    setAppData(next);
  }, []);

  const handleLogout = React.useCallback(() => {
    StorageManager.logout();
    setCurrentProfile(null);
    setMyList([]);
    setReminders([]);
    setSelectedMovie(null);
    setActiveTab('home');
    setScreen('login');
    showToast('Sessão encerrada');
  }, [showToast]);

  const handleToggleMyList = React.useCallback(
    (movie: Movie) => {
      if (!currentProfile) return;
      const added = StorageManager.toggleMyList(currentProfile.id, movie);
      setMyList(StorageManager.loadMyList(currentProfile.id));
      showToast(added ? 'Adicionado à Minha lista' : 'Removido da Minha lista');
    },
    [currentProfile, showToast],
  );

  const handleToggleBannerList = React.useCallback(() => {
    if (!currentProfile || !appData.banner.title) return;
    const existing = allMovies.find((m) => m.title === appData.banner.title);
    const target: Movie =
      existing ??
      createEmptyMovie({
        title: appData.banner.title,
        description: appData.banner.subtitle,
        imageUrl: appData.banner.imageUrl,
        trailerUrl: appData.banner.trailerUrl,
        videoUrls: appData.banner.trailerUrl ? [appData.banner.trailerUrl] : [],
        genre: appData.banner.genre,
      });
    handleToggleMyList(target);
  }, [currentProfile, appData.banner, allMovies, handleToggleMyList]);

  const handleToggleReminder = React.useCallback(
    (title: string) => {
      if (!currentProfile) return;
      const added = StorageManager.toggleReminder(currentProfile.id, title);
      setReminders(StorageManager.loadReminders(currentProfile.id));
      showToast(added ? 'Lembrete ativado!' : 'Lembrete removido');
    },
    [currentProfile, showToast],
  );

  const handleSetFavorite = React.useCallback(
    (movie: Movie, isFavorite: boolean) => {
      const updateList = (list: Movie[]) =>
        list.map((m) => (m.title === movie.title ? { ...m, isFavorite } : m));

      const next: AppData = {
        ...appData,
        carousels: appData.carousels.map((c) => ({
          ...c,
          movies: updateList(c.movies),
        })),
        pages: appData.pages.map((p) => ({
          ...p,
          carousels: p.carousels.map((c) => ({
            ...c,
            movies: updateList(c.movies),
          })),
        })),
        lastUpdated: Date.now(),
      };
      handleSaveAppData(next);
      setSelectedMovie((prev) =>
        prev && prev.title === movie.title ? { ...prev, isFavorite } : prev,
      );
      showToast(isFavorite ? 'Adicionado aos favoritos' : 'Removido dos favoritos');
    },
    [appData, handleSaveAppData, showToast],
  );

  const handlePlayUrl = React.useCallback(
    (url: string, title: string) => {
      const trimmed = url.trim();
      setSelectedMovie(null);
      setReturnScreen(screen === 'player' || screen === 'torrent' ? 'main' : screen);
      if (isTorrentUrl(trimmed)) {
        setTorrentMagnet(trimmed);
        setScreen('torrent');
      } else {
        setPlayerTarget({ url: trimmed, title });
        setScreen('player');
      }
    },
    [screen],
  );

  const handlePlayMovie = React.useCallback(
    (movie: Movie) => {
      const candidate =
        movie.videoUrls.find((u) => u.trim()) ||
        movie.magnetUri?.trim() ||
        movie.torrentUrl?.trim() ||
        movie.trailerUrl?.trim() ||
        '';

      // Séries: usa o primeiro episódio com link quando o título não tem vídeo principal
      if (!candidate) {
        const firstEp = movie.episodes.find(
          (ep) => ep.videoUrls[0]?.trim() || ep.magnetUri?.trim() || ep.torrentUrl?.trim()
        );
        if (firstEp) {
          const epCandidate =
            firstEp.videoUrls[0]?.trim() ||
            firstEp.magnetUri?.trim() ||
            firstEp.torrentUrl?.trim() ||
            '';
          handlePlayUrl(
            epCandidate,
            `${movie.title} · T${firstEp.season} Ep ${firstEp.number}: ${firstEp.title}`
          );
          return;
        }
      }

      if (!candidate) {
        setSelectedMovie(movie);
        showToast('Sem link de vídeo configurado');
        return;
      }
      handlePlayUrl(candidate, movie.title);
    },
    [handlePlayUrl, showToast],
  );

  const handleOpenAdmin = React.useCallback(() => {
    setSelectedMovie(null);
    setReturnScreen('main');
    setScreen('admin');
  }, []);

  const bannerInList =
    Boolean(appData.banner.title) && myListTitles.includes(appData.banner.title);

  const activeProfileForNav = currentProfile ?? profiles[0];

  return (
    <div className="min-h-screen w-full bg-black text-white font-sans antialiased">
      {screen === 'login' && (
        <LoginView onLoginSuccess={handleLoginSuccess} showToast={showToast} />
      )}

      {screen === 'profiles' && (
        <ProfileSelectView
          profiles={profiles}
          avatars={avatars}
          onSelectProfile={handleSelectProfile}
          onSaveProfiles={handleSaveProfiles}
          showToast={showToast}
        />
      )}

      {screen === 'admin' && (
        <AdminPanelView
          appData={appData}
          avatars={avatars}
          onSaveAppData={handleSaveAppData}
          onSaveAvatars={handleSaveAvatars}
          onBack={() => setScreen(returnScreen === 'admin' ? 'main' : returnScreen)}
          showToast={showToast}
        />
      )}

      {screen === 'player' && (
        <VideoPlayerView
          initialUrl={playerTarget.url}
          initialTitle={playerTarget.title}
          onBack={() => setScreen(returnScreen === 'player' ? 'main' : returnScreen)}
          showToast={showToast}
        />
      )}

      {screen === 'torrent' && (
        <TorrentEngineView
          initialMagnet={torrentMagnet}
          onBack={() => setScreen(returnScreen === 'torrent' ? 'main' : returnScreen)}
          showToast={showToast}
        />
      )}

      {screen === 'main' && activeProfileForNav && (
        <div className="relative min-h-screen w-full pb-20">
          <div key={activeTab} className="animate-tab-enter">
            {activeTab === 'home' && (
              <HomeView
                appData={appData}
                myListTitles={myListTitles}
                onSelectMovie={setSelectedMovie}
                onPlayUrl={handlePlayUrl}
                onToggleBannerList={handleToggleBannerList}
                bannerInList={bannerInList}
                onOpenAdmin={handleOpenAdmin}
                onCategoriesOpenChange={setCategoriesOpen}
                showToast={showToast}
              />
            )}

            {activeTab === 'news' && (
              <NewsView
                appData={appData}
                reminders={reminders}
                myListTitles={myListTitles}
                onToggleReminder={handleToggleReminder}
                onToggleMyList={handleToggleMyList}
                onPlayMovie={handlePlayMovie}
                onGoSearch={() => setActiveTab('search')}
                showToast={showToast}
              />
            )}

            {activeTab === 'search' && (
              <SearchView appData={appData} onSelectMovie={setSelectedMovie} />
            )}

            {activeTab === 'profile' && (
              <ProfileView
                profile={activeProfileForNav}
                appData={appData}
                myList={myList}
                glassOpacity={glassOpacity}
                onChangeGlassOpacity={handleChangeGlassOpacity}
                onPlayMovie={handlePlayMovie}
                onOpenAdmin={handleOpenAdmin}
                onManageProfiles={() => setScreen('profiles')}
                onLogout={handleLogout}
              />
            )}
          </div>

          {/* Dock inferior unificado em vidro líquido (iOS 26) */}
          <LiquidGlassNavBar
            activeTab={activeTab}
            onChangeTab={setActiveTab}
            profile={activeProfileForNav}
            hidden={categoriesOpen}
          />
        </div>
      )}

      {selectedMovie && (
        <MovieDetailsModal
          movie={selectedMovie}
          allMovies={allMovies}
          isInList={myListTitles.includes(selectedMovie.title)}
          onClose={() => setSelectedMovie(null)}
          onPlay={handlePlayUrl}
          onToggleMyList={handleToggleMyList}
          onSetFavorite={handleSetFavorite}
          onSelectRelated={(m) => setSelectedMovie(m)}
        />
      )}

      {toastMessage && (
        <div
          role="status"
          aria-live="polite"
          className="fixed bottom-28 left-1/2 -translate-x-1/2 z-[100] px-5 py-2.5 rounded-full bg-black/80 text-white text-[14px] font-semibold shadow-2xl backdrop-blur-lg pointer-events-none animate-fade-in"
        >
          {toastMessage}
        </div>
      )}
    </div>
  );
}
