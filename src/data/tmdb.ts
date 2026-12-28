export interface TmdbResult {
  id: number;
  title: string;
  originalTitle: string;
  mediaType: 'movie' | 'tv';
  year: string;
  overview: string;
  posterUrl: string;
  backdropUrl: string;
  rating: number;
  genres: string[];
  country: string;
  ageRating: string;
}

const BASE_URL = 'https://api.themoviedb.org/3';
const IMAGE_BASE = 'https://image.tmdb.org/t/p/w500';
const IMAGE_ORIG = 'https://image.tmdb.org/t/p/original';

function getApiKey(): string {
  return (import.meta.env.VITE_TMDB_API_KEY as string | undefined)?.trim() ?? '';
}

export function isTmdbConfigured(): boolean {
  return getApiKey().length > 0;
}

function normalizeString(s: string): string {
  return s
    .toLowerCase()
    .trim()
    .replace(/[áàâã]/g, 'a')
    .replace(/[éê]/g, 'e')
    .replace(/í/g, 'i')
    .replace(/[óôõ]/g, 'o')
    .replace(/[úü]/g, 'u')
    .replace(/ç/g, 'c')
    .replace(/\s+/g, ' ')
    .trim();
}

async function correctSpelling(word: string): Promise<string> {
  try {
    const encoded = encodeURIComponent(word);
    const res = await fetch(`https://api.datamuse.com/words?sp=${encoded}&max=1`);
    if (!res.ok) return word;
    const arr = (await res.json()) as Array<{ word?: string; score?: number }>;
    if (arr.length > 0) {
      const suggested = arr[0].word ?? word;
      const score = arr[0].score ?? 0;
      if (score > 80 && suggested.toLowerCase() !== word.toLowerCase()) {
        return suggested;
      }
    }
    return word;
  } catch {
    return word;
  }
}

async function translateToEnglish(text: string): Promise<string> {
  try {
    const encoded = encodeURIComponent(text);
    const res = await fetch(
      `https://api.mymemory.translated.net/get?q=${encoded}&langpair=pt|en`
    );
    if (!res.ok) return text;
    const json = (await res.json()) as { responseData?: { translatedText?: string } };
    const translated = json.responseData?.translatedText ?? '';
    if (translated && translated.toLowerCase() !== text.toLowerCase()) {
      return translated;
    }
    return text;
  } catch {
    return text;
  }
}

async function fetchJson<T>(url: string): Promise<T | null> {
  try {
    const res = await fetch(url);
    if (!res.ok) return null;
    return (await res.json()) as T;
  } catch {
    return null;
  }
}

interface RawTmdbItem {
  id: number;
  media_type?: string;
  title?: string;
  name?: string;
  original_title?: string;
  original_name?: string;
  release_date?: string;
  first_air_date?: string;
  overview?: string;
  poster_path?: string | null;
  backdrop_path?: string | null;
  vote_average?: number;
}

function mapItem(item: RawTmdbItem, fallbackType: 'movie' | 'tv'): TmdbResult {
  const mediaType =
    item.media_type === 'movie' || item.media_type === 'tv' ? item.media_type : fallbackType;
  const title = mediaType === 'movie' ? item.title ?? '' : item.name ?? '';
  const originalTitle =
    mediaType === 'movie' ? item.original_title ?? title : item.original_name ?? title;
  const date = mediaType === 'movie' ? item.release_date ?? '' : item.first_air_date ?? '';

  return {
    id: item.id,
    title,
    originalTitle,
    mediaType,
    year: date.slice(0, 4),
    overview: item.overview ?? '',
    posterUrl: item.poster_path ? `${IMAGE_BASE}${item.poster_path}` : '',
    backdropUrl: item.backdrop_path ? `${IMAGE_BASE}${item.backdrop_path}` : '',
    rating: item.vote_average ?? 0,
    genres: [],
    country: '',
    ageRating: 'A14',
  };
}

export const TmdbService = {
  async searchMulti(query: string): Promise<{ results: TmdbResult[]; error?: string }> {
    const apiKey = getApiKey();
    if (!apiKey) {
      return {
        results: [],
        error: 'Configure VITE_TMDB_API_KEY no ambiente para buscar no TMDB ou preencha os campos manualmente.',
      };
    }

    const results: TmdbResult[] = [];
    const seenIds = new Set<number>();
    const normalized = normalizeString(query);
    const [corrected, translated] = await Promise.all([
      correctSpelling(normalized),
      translateToEnglish(normalized),
    ]);

    const queries = Array.from(
      new Set([corrected, normalized, translated].filter((q) => q.length > 0))
    );

    for (const q of queries) {
      if (results.length >= 50) break;
      const encoded = encodeURIComponent(q);
      const urls: Array<{ url: string; fallback: 'movie' | 'tv'; multi: boolean }> = [
        {
          url: `${BASE_URL}/search/multi?api_key=${apiKey}&query=${encoded}&language=pt-BR&include_adult=false`,
          fallback: 'movie',
          multi: true,
        },
        {
          url: `${BASE_URL}/search/multi?api_key=${apiKey}&query=${encoded}&language=en-US&include_adult=false`,
          fallback: 'movie',
          multi: true,
        },
        {
          url: `${BASE_URL}/search/movie?api_key=${apiKey}&query=${encoded}&language=pt-BR&include_adult=false`,
          fallback: 'movie',
          multi: false,
        },
        {
          url: `${BASE_URL}/search/movie?api_key=${apiKey}&query=${encoded}&language=en-US&include_adult=false`,
          fallback: 'movie',
          multi: false,
        },
        {
          url: `${BASE_URL}/search/tv?api_key=${apiKey}&query=${encoded}&language=pt-BR&include_adult=false`,
          fallback: 'tv',
          multi: false,
        },
        {
          url: `${BASE_URL}/search/tv?api_key=${apiKey}&query=${encoded}&language=en-US&include_adult=false`,
          fallback: 'tv',
          multi: false,
        },
      ];

      const payloads = await Promise.all(
        urls.map((u) => fetchJson<{ results?: RawTmdbItem[] }>(u.url))
      );

      payloads.forEach((payload, idx) => {
        const meta = urls[idx];
        for (const item of payload?.results ?? []) {
          if (meta.multi && item.media_type !== 'movie' && item.media_type !== 'tv') continue;
          if (seenIds.has(item.id)) continue;
          seenIds.add(item.id);
          results.push(mapItem(item, meta.fallback));
        }
      });
    }

    return { results };
  },

  async getAllPosters(mediaType: 'movie' | 'tv', id: number): Promise<string[]> {
    const apiKey = getApiKey();
    if (!apiKey) return [];
    const data = await fetchJson<{
      posters?: Array<{ file_path?: string; vote_average?: number }>;
    }>(`${BASE_URL}/${mediaType}/${id}/images?api_key=${apiKey}`);

    return (data?.posters ?? [])
      .filter((p) => Boolean(p.file_path))
      .sort((a, b) => (b.vote_average ?? 0) - (a.vote_average ?? 0))
      .map((p) => `${IMAGE_ORIG}${p.file_path}`);
  },

  async getAllLogos(mediaType: 'movie' | 'tv', id: number): Promise<string[]> {
    const apiKey = getApiKey();
    if (!apiKey) return [];
    const data = await fetchJson<{
      logos?: Array<{ file_path?: string; vote_average?: number }>;
    }>(`${BASE_URL}/${mediaType}/${id}/images?api_key=${apiKey}&include_image_language=pt,en,null`);

    return (data?.logos ?? [])
      .filter((l) => Boolean(l.file_path))
      .sort((a, b) => (b.vote_average ?? 0) - (a.vote_average ?? 0))
      .map((l) => `${IMAGE_ORIG}${l.file_path}`);
  },

  async searchLogos(query: string): Promise<string[]> {
    const { results } = await this.searchMulti(query);
    if (results.length === 0) return [];
    const topMatches = results.slice(0, 3);
    const logoLists = await Promise.all(
      topMatches.map((item) => this.getAllLogos(item.mediaType, item.id))
    );
    return Array.from(new Set(logoLists.flat()));
  },

  async getDetails(mediaType: 'movie' | 'tv', id: number): Promise<TmdbResult | null> {
    const apiKey = getApiKey();
    if (!apiKey) return null;

    interface RawDetail extends RawTmdbItem {
      genres?: Array<{ name?: string }>;
      production_countries?: Array<{ name?: string }>;
      content_ratings?: { results?: Array<{ iso_3166_1?: string; rating?: string }> };
    }

    const json = await fetchJson<RawDetail>(
      `${BASE_URL}/${mediaType}/${id}?api_key=${apiKey}&language=pt-BR&append_to_response=content_ratings`
    );
    if (!json) return null;

    const base = mapItem(json, mediaType);
    const genres = (json.genres ?? []).map((g) => g.name ?? '').filter(Boolean);
    const country = json.production_countries?.[0]?.name ?? '';
    const brRating = json.content_ratings?.results?.find((r) => r.iso_3166_1 === 'BR')?.rating;

    return {
      ...base,
      genres,
      country,
      ageRating: brRating || 'A14',
    };
  },
};
