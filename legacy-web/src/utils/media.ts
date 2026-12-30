const defaultCountryMap: Record<string, string> = {
  pt: 'Brasil', por: 'Brasil', en: 'Estados Unidos', eng: 'Estados Unidos',
  ja: 'Japão', jpn: 'Japão', ko: 'Coreia do Sul', kor: 'Coreia do Sul',
  zh: 'China', zho: 'China', chi: 'China', ar: 'Mundo', ara: 'Mundo',
  fi: 'Finlândia', fin: 'Finlândia', ru: 'Rússia', rus: 'Rússia',
  es: 'Espanha', spa: 'Espanha', de: 'Alemanha', deu: 'Alemanha', ger: 'Alemanha',
  fr: 'França', fra: 'França', fre: 'França', it: 'Itália', ita: 'Itália',
  pl: 'Polônia', pol: 'Polônia', sv: 'Suécia', swe: 'Suécia',
  da: 'Dinamarca', dan: 'Dinamarca', nl: 'Holanda', nld: 'Holanda', dut: 'Holanda',
  cs: 'República Tcheca', ces: 'República Tcheca', cze: 'República Tcheca',
  el: 'Grécia', ell: 'Grécia', gre: 'Grécia', he: 'Israel', heb: 'Israel',
  hi: 'Índia', hin: 'Índia', hu: 'Hungria', hun: 'Hungria',
  ro: 'Romênia', ron: 'Romênia', rum: 'Romênia', th: 'Tailândia', tha: 'Tailândia',
  tr: 'Turquia', tur: 'Turquia', ms: 'Malásia', msa: 'Malásia', may: 'Malásia',
  id: 'Indonésia', ind: 'Indonésia', uk: 'Ucrânia', ukr: 'Ucrânia',
  vi: 'Vietnã', vie: 'Vietnã', no: 'Noruega', nor: 'Noruega',
  sk: 'Eslováquia', slk: 'Eslováquia', slo: 'Eslováquia',
  sl: 'Eslovênia', slv: 'Eslovênia', et: 'Estônia', est: 'Estônia',
  lv: 'Letônia', lav: 'Letônia', lt: 'Lituânia', lit: 'Lituânia',
  bg: 'Bulgária', bul: 'Bulgária', sr: 'Sérvia', srp: 'Sérvia',
  hr: 'Croácia', hrv: 'Croácia', bs: 'Bósnia', bos: 'Bósnia',
  sq: 'Albânia', sqi: 'Albânia', alb: 'Albânia',
  is: 'Islândia', isl: 'Islândia', ice: 'Islândia',
  ga: 'Irlanda', gle: 'Irlanda', cy: 'País de Gales',
};

const languageNamesToCode: Record<string, string> = {
  português: 'pt', inglês: 'en', japonês: 'ja', francês: 'fr',
  alemão: 'de', italiano: 'it', espanhol: 'es', coreano: 'ko',
  chinês: 'zh', árabe: 'ar', russo: 'ru', polonês: 'pl',
  holandês: 'nl', sueco: 'sv', dinamarquês: 'da', finlandês: 'fi',
  norueguês: 'no', tcheco: 'cs', grego: 'el', hebraico: 'he',
  hindi: 'hi', húngaro: 'hu', romeno: 'ro', tailandês: 'th',
  turco: 'tr', malaio: 'ms', indonésio: 'id', ucraniano: 'uk',
  vietnamita: 'vi', portuguese: 'pt', english: 'en', japanese: 'ja',
  french: 'fr', german: 'de', italian: 'it', spanish: 'es',
  korean: 'ko', chinese: 'zh', arabic: 'ar', russian: 'ru',
  polish: 'pl', swedish: 'sv', danish: 'da', dutch: 'nl',
  finnish: 'fi', norwegian: 'no', czech: 'cs', greek: 'el',
  hebrew: 'he', hungarian: 'hu', romanian: 'ro', thai: 'th',
  turkish: 'tr', malay: 'ms', indonesian: 'id', ukrainian: 'uk',
  vietnamese: 'vi', brazilian: 'pt-BR', brasileiro: 'pt-BR',
};

export function translateLanguageCode(code: string): string {
  const n = code.toLowerCase().replace(/_/g, '-').trim();
  if (n.startsWith('zh-hans') || n.startsWith('zh-cn') || n.startsWith('zh-sg') || n === 'chi' || n === 'zho')
    return 'Chinês (Simplificado)';
  if (n.startsWith('zh-hant') || n.startsWith('zh-tw') || n.startsWith('zh-hk'))
    return 'Chinês (Tradicional)';
  if (n.startsWith('zh')) return 'Chinês';
  if (n.startsWith('pt-br')) return 'Português (Brasil)';
  if (n.startsWith('pt-pt')) return 'Português (Portugal)';
  if (n.startsWith('pt')) return 'Português';
  if (n.startsWith('es-419') || n.startsWith('es-mx') || n.startsWith('es-ar') || n.startsWith('es-co') || n.startsWith('es-cl'))
    return 'Espanhol (América Latina)';
  if (n.startsWith('es')) return 'Espanhol';
  if (n.startsWith('en')) return 'Inglês';
  if (n.startsWith('fr')) return 'Francês';
  if (n.startsWith('de')) return 'Alemão';
  if (n.startsWith('it')) return 'Italiano';
  if (n.startsWith('ja')) return 'Japonês';
  if (n.startsWith('ko')) return 'Coreano';
  if (n.startsWith('ar')) return 'Árabe';
  if (n.startsWith('ru')) return 'Russo';
  if (n.startsWith('pl')) return 'Polonês';
  if (n.startsWith('nl')) return 'Holandês';
  if (n.startsWith('sv')) return 'Sueco';
  if (n.startsWith('da')) return 'Dinamarquês';
  if (n.startsWith('fi')) return 'Finlandês';
  if (n.startsWith('no')) return 'Norueguês';
  if (n.startsWith('cs')) return 'Tcheco';
  if (n.startsWith('el')) return 'Grego';
  if (n.startsWith('he')) return 'Hebraico';
  if (n.startsWith('hi')) return 'Hindi';
  if (n.startsWith('hu')) return 'Húngaro';
  if (n.startsWith('ro')) return 'Romeno';
  if (n.startsWith('th')) return 'Tailandês';
  if (n.startsWith('tr')) return 'Turco';
  if (n.startsWith('ms')) return 'Malaio';
  if (n.startsWith('id')) return 'Indonésio';
  if (n.startsWith('uk')) return 'Ucraniano';
  if (n.startsWith('vi')) return 'Vietnamita';
  return code.toUpperCase();
}

export function translateTrackLabel(label: string, languageCode: string): string {
  if (!label.trim()) {
    const base = translateLanguageCode(languageCode);
    const country = defaultCountryMap[languageCode.toLowerCase().split('-')[0]];
    return country && !base.includes(country) && !languageCode.includes('-')
      ? `${base} (${country})`
      : base;
  }

  const suffixes: string[] = [];
  let cleaned = label
    .replace(/\[(Forced|CC|SDH|FORCED|cc|sdh)\]/g, (_, suf: string) => {
      suffixes.push(suf.toUpperCase() === 'FORCED' ? 'Forced' : suf.toUpperCase());
      return '';
    })
    .trim();

  const dashIdx = cleaned.lastIndexOf(' - ');
  if (dashIdx >= 0) cleaned = cleaned.slice(dashIdx + 3).trim();

  let extractedCode = languageCode;
  const codeMatch = cleaned.match(/\b([A-Za-z]{2,3}(?:[-_][A-Za-z0-9]{2,4})?)\b/);
  if (codeMatch) {
    const candidate = codeMatch[1].toLowerCase().replace(/_/g, '-');
    if (translateLanguageCode(candidate) !== candidate.toUpperCase()) {
      extractedCode = candidate;
    }
  } else {
    const lower = cleaned.toLowerCase();
    for (const [name, code] of Object.entries(languageNamesToCode)) {
      if (lower.includes(name)) {
        extractedCode = code;
        break;
      }
    }
  }

  const baseName = translateLanguageCode(extractedCode);
  const displayName =
    baseName === extractedCode.toUpperCase() && cleaned
      ? cleaned.charAt(0).toUpperCase() + cleaned.slice(1).toLowerCase()
      : baseName;

  const country = !extractedCode.includes('-')
    ? defaultCountryMap[extractedCode.split('-')[0].toLowerCase()]
    : undefined;

  let result = displayName;
  if (country && !displayName.includes(country)) {
    result += ` (${country})`;
  }
  for (const s of suffixes) {
    result += ` [${s}]`;
  }
  return result;
}

export function formatTime(seconds: number): string {
  if (!Number.isFinite(seconds) || seconds < 0) return '00:00';
  const total = Math.floor(seconds);
  const s = total % 60;
  const m = Math.floor(total / 60) % 60;
  const h = Math.floor(total / 3600);
  const pad = (n: number) => String(n).padStart(2, '0');
  return h > 0 ? `${pad(h)}:${pad(m)}:${pad(s)}` : `${pad(m)}:${pad(s)}`;
}

export function isTorrentUrl(url: string): boolean {
  const lower = url.trim().toLowerCase();
  return lower.startsWith('magnet:') || lower.endsWith('.torrent');
}

export function srtToVtt(srt: string): string {
  const normalized = srt.replace(/\r\n/g, '\n').replace(/\r/g, '\n');
  const converted = normalized.replace(/(\d{2}:\d{2}:\d{2}),(\d{3})/g, '$1.$2');
  return converted.startsWith('WEBVTT') ? converted : `WEBVTT\n\n${converted}`;
}
