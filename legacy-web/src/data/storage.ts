import { AppData, Avatar, Movie, UserProfile } from '../types/models';
import { BUILTIN_AVATAR_URLS } from './avatars';
import { NETFLIX_AVATARS } from './netflixAvatars';

const KEYS = {
  isLoggedIn: 'brplay_is_logged_in',
  profiles: 'brplay_profiles',
  currentProfile: 'brplay_current_profile',
  avatars: 'brplay_avatars',
  appData: 'brplay_app_data',
  myListPrefix: 'brplay_mylist_',
  remindersPrefix: 'brplay_reminders_',
  playerPrefs: 'brplay_player_prefs',
} as const;

export interface PlayerPrefs {
  brightness: number;
  volume: number;
  positions: Record<string, number>;
}

function defaultProfiles(): UserProfile[] {
  return [
    {
      id: 1,
      name: 'Lucas',
      avatarEmoji: '🍿',
      colorIndex: 0,
      pin: null,
      isKidsMode: false,
      audioLanguage: 'pt-BR',
      subtitleLanguage: 'pt-BR',
      isActive: true,
    },
    {
      id: 2,
      name: 'Convidado',
      avatarEmoji: '🎬',
      colorIndex: 1,
      pin: null,
      isKidsMode: false,
      audioLanguage: 'pt-BR',
      subtitleLanguage: 'pt-BR',
      isActive: true,
    },
  ];
}

function defaultAvatars(): Avatar[] {
  const netflix: Avatar[] = NETFLIX_AVATARS.map((a, idx) => ({
    id: 1000 + idx,
    name: a.name,
    imageUrl: a.url,
    colorIndex: idx % 4,
  }));
  const builtin: Avatar[] = [
    { id: 1, name: 'Claquete Azul', imageUrl: BUILTIN_AVATAR_URLS[0], colorIndex: 0 },
    { id: 2, name: 'Raposa Cinema', imageUrl: BUILTIN_AVATAR_URLS[1], colorIndex: 1 },
    { id: 3, name: 'Robô Retrô', imageUrl: BUILTIN_AVATAR_URLS[2], colorIndex: 2 },
    { id: 4, name: 'Leão VIP', imageUrl: BUILTIN_AVATAR_URLS[3], colorIndex: 3 },
  ];
  return [...netflix, ...builtin];
}

function defaultAppData(): AppData {
  return {
    banner: {
      title: '',
      subtitle: '',
      trailerUrl: '',
      imageUrl: '',
      genre: '',
      logoUrl: '',
    },
    carousels: [
      { name: 'Em Alta', movies: [] },
      { name: 'Séries', movies: [] },
      { name: 'Filmes', movies: [] },
    ],
    pages: [],
    lastUpdated: Date.now(),
  };
}

function readJson<T>(key: string, fallback: () => T): T {
  try {
    const raw = localStorage.getItem(key);
    if (!raw) return fallback();
    return JSON.parse(raw) as T;
  } catch {
    return fallback();
  }
}

export const StorageManager = {
  // ===== AUTENTICAÇÃO =====
  saveLoginState(isLoggedIn: boolean) {
    localStorage.setItem(KEYS.isLoggedIn, isLoggedIn ? 'true' : 'false');
  },

  isLoggedIn(): boolean {
    return localStorage.getItem(KEYS.isLoggedIn) === 'true';
  },

  // ===== PERFIS =====
  saveProfiles(profiles: UserProfile[]) {
    localStorage.setItem(KEYS.profiles, JSON.stringify(profiles));
  },

  loadProfiles(): UserProfile[] {
    const list = readJson<UserProfile[]>(KEYS.profiles, defaultProfiles);
    return Array.isArray(list) && list.length > 0 ? list : defaultProfiles();
  },

  saveCurrentProfile(profileId: number) {
    localStorage.setItem(KEYS.currentProfile, String(profileId));
  },

  getCurrentProfileId(): number | null {
    const raw = localStorage.getItem(KEYS.currentProfile);
    if (!raw) return null;
    const parsed = Number(raw);
    return Number.isFinite(parsed) && parsed > 0 ? parsed : null;
  },

  getCurrentProfile(): UserProfile | null {
    const id = this.getCurrentProfileId();
    if (id === null) return null;
    return this.loadProfiles().find((p) => p.id === id) ?? null;
  },

  // ===== AVATARES =====
  saveAvatars(avatars: Avatar[]) {
    localStorage.setItem(KEYS.avatars, JSON.stringify(avatars));
  },

  loadAvatars(): Avatar[] {
    const defaults = defaultAvatars();
    let saved: Avatar[] | null = null;
    try {
      const raw = localStorage.getItem(KEYS.avatars);
      if (raw) saved = JSON.parse(raw) as Avatar[];
    } catch {
      saved = null;
    }
    if (!Array.isArray(saved) || saved.length === 0) return defaults;

    const hasNetflixPack = saved.some(
      (a) => typeof a.imageUrl === 'string' && a.imageUrl.includes('/avatars/netflix/')
    );
    // Atualização de instalações antigas: mantém os avatares customizados e
    // acrescenta o pacote Netflix recém-embarcado quando ainda não existir.
    if (hasNetflixPack) return saved;
    const custom = saved.filter(
      (a) => !defaults.some((d) => d.imageUrl === a.imageUrl)
    );
    return [...defaults, ...custom];
  },

  // ===== DADOS DO APP =====
  saveAppData(data: AppData) {
    localStorage.setItem(
      KEYS.appData,
      JSON.stringify({ ...data, lastUpdated: Date.now() })
    );
  },

  loadAppData(): AppData {
    const data = readJson<AppData>(KEYS.appData, defaultAppData);
    return {
      banner: data.banner ?? defaultAppData().banner,
      carousels: Array.isArray(data.carousels) ? data.carousels : defaultAppData().carousels,
      pages: Array.isArray(data.pages) ? data.pages : [],
      lastUpdated: data.lastUpdated ?? Date.now(),
    };
  },

  // ===== MINHA LISTA =====
  saveMyList(profileId: number, movies: Movie[]) {
    localStorage.setItem(`${KEYS.myListPrefix}${profileId}`, JSON.stringify(movies));
  },

  loadMyList(profileId: number): Movie[] {
    return readJson<Movie[]>(`${KEYS.myListPrefix}${profileId}`, () => []);
  },

  toggleMyList(profileId: number, movie: Movie): boolean {
    const list = this.loadMyList(profileId);
    const exists = list.some((m) => m.title === movie.title);
    const next = exists ? list.filter((m) => m.title !== movie.title) : [...list, movie];
    this.saveMyList(profileId, next);
    return !exists;
  },

  isInMyList(profileId: number, title: string): boolean {
    return this.loadMyList(profileId).some((m) => m.title === title);
  },

  // ===== LEMBRETES (Em breve) =====
  loadReminders(profileId: number): string[] {
    return readJson<string[]>(`${KEYS.remindersPrefix}${profileId}`, () => []);
  },

  toggleReminder(profileId: number, title: string): boolean {
    const list = this.loadReminders(profileId);
    const exists = list.includes(title);
    const next = exists ? list.filter((t) => t !== title) : [...list, title];
    localStorage.setItem(`${KEYS.remindersPrefix}${profileId}`, JSON.stringify(next));
    return !exists;
  },

  // ===== PREFERÊNCIAS DO PLAYER =====
  loadPlayerPrefs(): PlayerPrefs {
    return readJson<PlayerPrefs>(KEYS.playerPrefs, () => ({
      brightness: 100,
      volume: 80,
      positions: {},
    }));
  },

  savePlayerPrefs(prefs: PlayerPrefs) {
    localStorage.setItem(KEYS.playerPrefs, JSON.stringify(prefs));
  },

  // ===== LIQUID GLASS (0 = transparente, 100 = opaco) =====
  loadGlassOpacity(): number {
    try {
      const raw = localStorage.getItem('brplay_glass_opacity');
      if (raw === null) return 38;
      const parsed = Number(raw);
      return Number.isFinite(parsed) ? Math.min(100, Math.max(0, parsed)) : 38;
    } catch {
      return 38;
    }
  },

  saveGlassOpacity(value: number) {
    const clamped = Math.min(100, Math.max(0, Math.round(value)));
    localStorage.setItem('brplay_glass_opacity', String(clamped));
  },

  // ===== LOGOUT =====
  logout() {
    localStorage.removeItem(KEYS.currentProfile);
    localStorage.setItem(KEYS.isLoggedIn, 'false');
  },
};
