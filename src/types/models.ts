export interface Avatar {
  id: number;
  name: string;
  imageUrl: string;
  colorIndex: number;
}

export interface Episode {
  number: number;
  title: string;
  duration: string;
  coverUrl: string;
  videoUrls: string[];
  audioUrls: string[];
  subtitleUrls: string[];
  torrentUrl?: string | null;
  magnetUri?: string | null;
  season: number;
  description: string;
  resolution: string;
  isDubbed: boolean;
  isSubtitled: boolean;
}

export interface Movie {
  id?: string;
  title: string;
  imageUrl: string;
  trailerUrl: string;
  videoUrls: string[];
  audioUrls: string[];
  subtitleUrls: string[];
  genre: string;
  rating: string;
  year: string;
  description: string;
  episodes: Episode[];
  isFavorite: boolean;
  torrentUrl?: string | null;
  magnetUri?: string | null;
  alternativeNames: string[];
  cast: string[];
  country: string;
  resolution: string;
  isDubbed: boolean;
  isSubtitled: boolean;
  isNew: boolean;
  hasNewEpisodes: boolean;
  dubbingAdded: boolean;
}

export interface Banner {
  title: string;
  subtitle: string;
  trailerUrl: string;
  imageUrl: string;
  genre: string;
  logoUrl: string;
}

export interface Carousel {
  name: string;
  movies: Movie[];
}

export interface Page {
  id: number;
  name: string;
  type: 'home' | 'series' | 'movies' | 'news' | 'categories' | 'custom' | string;
  banners: Banner[];
  carousels: Carousel[];
}

export interface AppData {
  banner: Banner;
  carousels: Carousel[];
  pages: Page[];
  lastUpdated: number;
}

export interface UserProfile {
  id: number;
  name: string;
  avatarEmoji: string;
  colorIndex: number;
  pin?: string | null;
  isKidsMode: boolean;
  audioLanguage: string;
  subtitleLanguage: string;
  isActive: boolean;
}

export const PROFILE_COLORS = [
  '#1b81e6', // Azul
  '#e50914', // Vermelho
  '#2b9d47', // Verde
  '#e67e22', // Laranja
] as const;

export const PROFILE_EMOJI_AVATARS = [
  '🍿', '🎬', '🦊', '🤖', '👾', '🦁', '🐼', '🚀',
  '🎮', '🌈', '⭐', '🔥', '💎', '🌙', '☀️', '🌊',
] as const;

export const SUPPORTED_LANGUAGES: ReadonlyArray<{ label: string; code: string }> = [
  { label: 'Português (Brasil)', code: 'pt-BR' },
  { label: 'Português (Portugal)', code: 'pt-PT' },
  { label: 'Inglês', code: 'en' },
  { label: 'Espanhol', code: 'es' },
  { label: 'Francês', code: 'fr' },
  { label: 'Alemão', code: 'de' },
  { label: 'Italiano', code: 'it' },
  { label: 'Japonês', code: 'ja' },
  { label: 'Coreano', code: 'ko' },
  { label: 'Chinês', code: 'zh' },
];

export const DEFAULT_GENRES = [
  'Ação',
  'Comédia',
  'Drama',
  'Ficção Científica',
  'Terror',
  'Romance',
  'Documentário',
  'Animação',
  'Suspense',
  'Aventura',
  'Policial',
  'Musical',
  'Guerra',
  'Faroeste',
  'Animes',
] as const;

export function createEmptyMovie(overrides: Partial<Movie> = {}): Movie {
  return {
    title: '',
    imageUrl: '',
    trailerUrl: '',
    videoUrls: [],
    audioUrls: [],
    subtitleUrls: [],
    genre: '',
    rating: 'A14',
    year: '',
    description: '',
    episodes: [],
    isFavorite: false,
    torrentUrl: null,
    magnetUri: null,
    alternativeNames: [],
    cast: [],
    country: '',
    resolution: 'HD',
    isDubbed: false,
    isSubtitled: true,
    isNew: false,
    hasNewEpisodes: false,
    dubbingAdded: false,
    ...overrides,
  };
}
