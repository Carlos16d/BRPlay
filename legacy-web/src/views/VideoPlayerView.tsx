import React from 'react';
import {
  ArrowLeft,
  Cast,
  FastForward,
  FolderOpen,
  Lock,
  LockOpen,
  Maximize2,
  Minimize2,
  Pause,
  Play,
  Rewind,
  Subtitles,
  Sun,
  Volume2,
  VolumeX,
  X,
} from 'lucide-react';
import { StorageManager } from '../data/storage';
import { formatTime, srtToVtt, translateTrackLabel } from '../utils/media';

interface VideoPlayerViewProps {
  initialUrl?: string;
  initialTitle?: string;
  onBack: () => void;
  showToast: (msg: string) => void;
}

const SUBTITLE_COLORS = [
  { name: 'Branco', hex: '#ffffff' },
  { name: 'Amarelo', hex: '#ffff00' },
  { name: 'Vermelho', hex: '#ff0000' },
  { name: 'Azul', hex: '#3399ff' },
  { name: 'Verde', hex: '#33cc33' },
] as const;

interface TrackItem {
  id: number;
  label: string;
  language: string;
  kind: 'text' | 'audio';
}

export const VideoPlayerView: React.FC<VideoPlayerViewProps> = ({
  initialUrl = '',
  initialTitle = '',
  onBack,
  showToast,
}) => {
  const videoRef = React.useRef<HTMLVideoElement | null>(null);
  const fileInputRef = React.useRef<HTMLInputElement | null>(null);
  const subFileRef = React.useRef<HTMLInputElement | null>(null);
  const hideTimerRef = React.useRef<number | null>(null);
  const skipTimerRef = React.useRef<number | null>(null);
  const lastTapRef = React.useRef<{ time: number; x: number }>({ time: 0, x: 0 });
  const holdTimerRef = React.useRef<number | null>(null);

  const [urlInput, setUrlInput] = React.useState(initialUrl);
  const [activeUrl, setActiveUrl] = React.useState(initialUrl);
  const [title, setTitle] = React.useState(initialTitle || 'Sem título');
  const [status, setStatus] = React.useState('Cole uma URL ou selecione um vídeo local');

  const [isPlaying, setIsPlaying] = React.useState(false);
  const [currentTime, setCurrentTime] = React.useState(0);
  const [duration, setDuration] = React.useState(0);
  const [showControls, setShowControls] = React.useState(true);
  const [isLocked, setIsLocked] = React.useState(false);
  const [isZoomed, setIsZoomed] = React.useState(false);
  const [speed2x, setSpeed2x] = React.useState(false);

  const prefs = React.useMemo(() => StorageManager.loadPlayerPrefs(), []);
  const [volume, setVolume] = React.useState(prefs.volume ?? 80);
  const [brightness, setBrightness] = React.useState(prefs.brightness ?? 100);

  const [skipFeedback, setSkipFeedback] = React.useState<{
    dir: 'left' | 'right';
    seconds: number;
  } | null>(null);

  const [panel, setPanel] = React.useState<'none' | 'audio' | 'subtitles'>('none');
  const [audioTracks, setAudioTracks] = React.useState<TrackItem[]>([
    { id: 0, label: 'Português (Brasil)', language: 'pt-BR', kind: 'audio' },
  ]);
  const [selectedAudio, setSelectedAudio] = React.useState(0);
  const [subtitleTracks, setSubtitleTracks] = React.useState<Array<TrackItem & { url?: string }>>([]);
  const [selectedSub, setSelectedSub] = React.useState(-1);
  const [activeCueText, setActiveCueText] = React.useState('');

  // Subtitle customization matching VideoPlayerActivity.kt
  const [cfgBgIntensity, setCfgBgIntensity] = React.useState(60);
  const [cfgColorHex, setCfgColorHex] = React.useState('#ffffff');
  const [cfgSize, setCfgSize] = React.useState<20 | 26 | 32>(20);
  const [cfgBorder, setCfgBorder] = React.useState<'none' | 'thin' | 'medium' | 'thick'>('none');
  const [cfgShadow, setCfgShadow] = React.useState<'none' | 'light' | 'medium' | 'heavy'>('medium');
  const [cfgShadowAlpha, setCfgShadowAlpha] = React.useState(50);

  const persistPrefs = React.useCallback(
    (vol = volume, bri = brightness, posUrl = activeUrl, posTime = currentTime) => {
      const current = StorageManager.loadPlayerPrefs();
      const positions = { ...current.positions };
      if (posUrl && posTime > 0 && !posUrl.startsWith('blob:')) {
        positions[posUrl] = posTime;
      }
      StorageManager.savePlayerPrefs({ volume: vol, brightness: bri, positions });
    },
    [volume, brightness, activeUrl, currentTime]
  );

  const resetHideTimer = React.useCallback(() => {
    if (hideTimerRef.current) window.clearTimeout(hideTimerRef.current);
    if (panel === 'none' && !isLocked) {
      hideTimerRef.current = window.setTimeout(() => {
        setShowControls(false);
      }, 5000);
    }
  }, [panel, isLocked]);

  React.useEffect(() => {
    if (activeUrl) {
      resetHideTimer();
    }
    return () => {
      if (hideTimerRef.current) window.clearTimeout(hideTimerRef.current);
      if (skipTimerRef.current) window.clearTimeout(skipTimerRef.current);
      if (holdTimerRef.current) window.clearTimeout(holdTimerRef.current);
    };
  }, [activeUrl, resetHideTimer]);

  React.useEffect(() => {
    const v = videoRef.current;
    if (v) {
      v.volume = Math.max(0, Math.min(1, volume / 100));
    }
  }, [volume, activeUrl]);

  const startUrl = (url: string, customTitle?: string) => {
    const cleaned = url.trim();
    if (!cleaned) {
      setStatus('Digite uma URL');
      return;
    }
    setActiveUrl(cleaned);
    setTitle(
      customTitle ||
        cleaned.split('/').pop()?.split('?')[0]?.replace(/\.[^.]+$/, '').replace(/_/g, ' ') ||
        'Vídeo'
    );
    setStatus('Carregando...');
    setShowControls(true);
    setPanel('none');
  };

  const handleLocalFile = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const objUrl = URL.createObjectURL(file);
    startUrl(objUrl, file.name.replace(/\.[^.]+$/, ''));
  };

  const handleLocalSubtitle = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const raw = await file.text();
    const vtt = file.name.toLowerCase().endsWith('.srt') ? srtToVtt(raw) : raw;
    const blobUrl = URL.createObjectURL(new Blob([vtt], { type: 'text/vtt' }));
    const label = translateTrackLabel(file.name.replace(/\.[^.]+$/, ''), 'pt-BR');
    setSubtitleTracks((prev) => {
      const next = [...prev, { id: prev.length, label, language: 'pt-BR', kind: 'text' as const, url: blobUrl }];
      setSelectedSub(next.length - 1);
      return next;
    });
    showToast(`Legenda carregada: ${file.name}`);
  };

  const togglePlayPause = () => {
    const v = videoRef.current;
    if (!v) return;
    if (v.paused) {
      v.play().catch(() => setStatus('Erro ao reproduzir este vídeo'));
    } else {
      v.pause();
    }
    resetHideTimer();
  };

  const doSkip = (dir: 'left' | 'right') => {
    const v = videoRef.current;
    if (!v) return;
    const delta = dir === 'right' ? 10 : -10;
    v.currentTime = Math.max(0, Math.min(v.duration || Infinity, v.currentTime + delta));
    setSkipFeedback((prev) =>
      prev && prev.dir === dir
        ? { dir, seconds: prev.seconds + 10 }
        : { dir, seconds: 10 }
    );
    if (skipTimerRef.current) window.clearTimeout(skipTimerRef.current);
    skipTimerRef.current = window.setTimeout(() => setSkipFeedback(null), 850);
  };

  const handleVideoPointerDown = () => {
    if (isLocked || !activeUrl) return;
    holdTimerRef.current = window.setTimeout(() => {
      if (videoRef.current) {
        videoRef.current.playbackRate = 2;
        setSpeed2x(true);
      }
    }, 500);
  };

  const handleVideoPointerUp = (e: React.PointerEvent<HTMLDivElement>) => {
    if (holdTimerRef.current) {
      window.clearTimeout(holdTimerRef.current);
      holdTimerRef.current = null;
    }
    if (speed2x) {
      if (videoRef.current) videoRef.current.playbackRate = 1;
      setSpeed2x(false);
      return;
    }
    if (isLocked) {
      setShowControls((prev) => !prev);
      return;
    }

    const now = Date.now();
    const rect = e.currentTarget.getBoundingClientRect();
    const x = e.clientX - rect.left;
    if (now - lastTapRef.current.time < 320 && Math.abs(x - lastTapRef.current.x) < 100) {
      doSkip(x < rect.width / 2 ? 'left' : 'right');
      lastTapRef.current = { time: 0, x: 0 };
    } else {
      lastTapRef.current = { time: now, x };
      setShowControls((prev) => !prev);
      resetHideTimer();
    }
  };

  const handleLoadedMetadata = () => {
    const v = videoRef.current;
    if (!v) return;
    setDuration(v.duration || 0);
    setStatus('Tocando');
    const savedPos = activeUrl && !activeUrl.startsWith('blob:') ? prefs.positions[activeUrl] : 0;
    if (savedPos && savedPos > 1 && savedPos < v.duration - 2) {
      v.currentTime = savedPos;
    }
    // Check audioTracks if browser supports it
    const nativeAudio = (v as HTMLVideoElement & {
      audioTracks?: ArrayLike<{ language?: string; label?: string }>;
    }).audioTracks;
    if (nativeAudio && nativeAudio.length > 0) {
      const mapped: TrackItem[] = [];
      for (let i = 0; i < nativeAudio.length; i++) {
        const t = nativeAudio[i];
        mapped.push({
          id: i,
          label: translateTrackLabel(t.label ?? '', t.language ?? 'pt'),
          language: t.language ?? '',
          kind: 'audio',
        });
      }
      setAudioTracks(mapped);
    }
    v.play().catch(() => {});
  };

  // Sync active subtitle cue from <track>
  React.useEffect(() => {
    const v = videoRef.current;
    if (!v) return;
    const tracks = v.textTracks;
    for (let i = 0; i < tracks.length; i++) {
      tracks[i].mode = i === selectedSub ? 'hidden' : 'disabled';
    }
    if (selectedSub < 0 || !tracks[selectedSub]) {
      setActiveCueText('');
      return;
    }
    const activeTrack = tracks[selectedSub];
    const onCueChange = () => {
      const cues = activeTrack.activeCues;
      if (cues && cues.length > 0) {
        const text = Array.from(cues)
          .map((c) => (c as VTTCue).text ?? '')
          .join(' ');
        setActiveCueText(text);
      } else {
        setActiveCueText('');
      }
    };
    activeTrack.addEventListener('cuechange', onCueChange);
    onCueChange();
    return () => activeTrack.removeEventListener('cuechange', onCueChange);
  }, [selectedSub, subtitleTracks]);

  const subtitleOutlineStyle = (): React.CSSProperties => {
    const alpha = Math.max(0, Math.min(1, cfgShadowAlpha / 100));
    const shadowPx =
      cfgShadow === 'light' ? 2 : cfgShadow === 'medium' ? 4 : cfgShadow === 'heavy' ? 6 : 0;
    const borderPx =
      cfgBorder === 'thin' ? 1 : cfgBorder === 'medium' ? 2 : cfgBorder === 'thick' ? 3 : 0;
    const parts: string[] = [];
    if (borderPx > 0) {
      parts.push(
        `-${borderPx}px -${borderPx}px 0 #000`,
        `${borderPx}px -${borderPx}px 0 #000`,
        `-${borderPx}px ${borderPx}px 0 #000`,
        `${borderPx}px ${borderPx}px 0 #000`
      );
    }
    if (shadowPx > 0) {
      parts.push(`0 ${shadowPx}px ${shadowPx * 1.6}px rgba(0,0,0,${alpha})`);
    }
    return {
      color: cfgColorHex,
      fontSize: `${cfgSize}px`,
      backgroundColor: `rgba(0,0,0,${(cfgBgIntensity / 100).toFixed(2)})`,
      textShadow: parts.length ? parts.join(', ') : 'none',
    };
  };

  if (!activeUrl) {
    return (
      <div className="min-h-screen bg-black flex flex-col items-center justify-center p-8 relative">
        <button
          type="button"
          onClick={onBack}
          aria-label="Voltar"
          className="absolute top-4 left-4 w-10 h-10 rounded-full liquid-glass-pill active:scale-90 text-white flex items-center justify-center"
        >
          <ArrowLeft className="w-5 h-5" />
        </button>

        <div className="w-full max-w-md flex flex-col items-center">
          <h1 className="text-[26px] font-extrabold text-white mb-7 tracking-tight">Player</h1>

          <input
            type="url"
            value={urlInput}
            onChange={(e) => setUrlInput(e.target.value)}
            placeholder="URL do vídeo (opcional)"
            className="w-full h-[52px] px-4 rounded-xl bg-white/[0.08] border border-white/10 text-white placeholder-[#888888] text-[15px] font-medium mb-4 focus:outline-none focus:ring-2 focus:ring-[#E50914]"
          />

          <div className="w-full flex gap-2.5">
            <button
              type="button"
              onClick={() => startUrl(urlInput)}
              className="flex-1 h-12 rounded-xl bg-[#E50914] hover:bg-[#c80812] text-white font-bold text-[15px] flex items-center justify-center gap-2 transition-all active:scale-[0.97]"
            >
              <Play className="w-4 h-4 fill-white" />
              Assistir URL
            </button>

            <button
              type="button"
              onClick={() => fileInputRef.current?.click()}
              className="flex-1 h-12 rounded-xl bg-white/[0.08] hover:bg-white/[0.16] text-white font-bold text-[15px] flex items-center justify-center gap-2 transition-all active:scale-[0.97]"
            >
              <FolderOpen className="w-4 h-4" />
              Local
            </button>
            <input
              ref={fileInputRef}
              type="file"
              accept="video/*"
              className="hidden"
              onChange={handleLocalFile}
            />
          </div>

          <p className="mt-4 text-[14px] font-semibold text-[#4CAF50] text-center">{status}</p>
        </div>
      </div>
    );
  }

  return (
    <div className="fixed inset-0 bg-black overflow-hidden select-none">
      {/* Camada de vídeo com brilho e zoom */}
      <div
        className="w-full h-full flex items-center justify-center transition-transform duration-300"
        style={{
          transform: isZoomed ? 'scale(1.25)' : 'scale(1)',
          filter: `brightness(${Math.max(0.2, brightness / 100)})`,
        }}
        onPointerDown={handleVideoPointerDown}
        onPointerUp={handleVideoPointerUp}
      >
        <video
          ref={videoRef}
          src={activeUrl}
          className="w-full h-full object-contain"
          playsInline
          onLoadedMetadata={handleLoadedMetadata}
          onPlay={() => setIsPlaying(true)}
          onPause={() => setIsPlaying(false)}
          onTimeUpdate={() => setCurrentTime(videoRef.current?.currentTime ?? 0)}
          onEnded={() => setStatus('Finalizado')}
          onWaiting={() => setStatus('Carregando...')}
          onError={() => setStatus('Erro ao carregar o vídeo')}
        >
          {subtitleTracks.map((t, idx) =>
            t.url ? (
              <track key={idx} kind="subtitles" src={t.url} label={t.label} srcLang={t.language} />
            ) : null
          )}
        </video>
      </div>

      {/* Legenda customizada */}
      {selectedSub >= 0 && (activeCueText || panel === 'subtitles') && (
        <div
          className="pointer-events-none absolute bottom-24 inset-x-0 flex justify-center px-6"
          aria-live="polite"
        >
          <span
            style={subtitleOutlineStyle()}
            className="px-3 py-1 rounded text-center font-bold max-w-3xl leading-snug"
          >
            {activeCueText || 'Prévia da legenda personalizada'}
          </span>
        </div>
      )}

      {/* Indicador 2x */}
      {speed2x && (
        <div className="absolute inset-0 flex items-center justify-center pointer-events-none">
          <span className="px-4 py-2 rounded-full bg-black/75 text-white text-lg font-bold animate-pop">
            2x
          </span>
        </div>
      )}

      {/* Skip Feedback */}
      {skipFeedback && (
        <div
          className={`absolute top-1/2 -translate-y-1/2 pointer-events-none ${
            skipFeedback.dir === 'right' ? 'right-12 sm:right-20' : 'left-12 sm:left-20'
          }`}
        >
          <div className="flex flex-col items-center gap-1 animate-skip-pop">
            {skipFeedback.dir === 'right' ? (
              <FastForward className="w-8 h-8 text-white" />
            ) : (
              <Rewind className="w-8 h-8 text-white" />
            )}
            <span className="text-[13px] font-bold text-white tabular-nums">
              {skipFeedback.dir === 'right' ? '+' : '-'}
              {skipFeedback.seconds}s
            </span>
          </div>
        </div>
      )}

      {/* Controles (aparecem/desaparecem com fade suave) */}
      <div
        className={`absolute inset-0 z-20 transition-opacity duration-300 ${
          showControls && !isLocked ? 'opacity-100' : 'opacity-0 pointer-events-none'
        }`}
      >
          <div className="absolute inset-0 bg-gradient-to-b from-black/65 via-transparent to-black/80 pointer-events-none" />

          {/* Barra superior */}
          <div className="absolute top-0 inset-x-0 p-3 sm:p-4 flex items-center gap-2 animate-controls">
            <button
              type="button"
              onClick={() => {
                persistPrefs();
                onBack();
              }}
              aria-label="Voltar"
              className="w-10 h-10 rounded-full liquid-glass-pill active:scale-90 flex items-center justify-center text-white"
            >
              <ArrowLeft className="w-5 h-5" />
            </button>
            <h1 className="flex-1 text-center text-[15px] sm:text-xl font-bold text-white truncate">
              {title}
            </h1>
            <button
              type="button"
              onClick={() => setIsZoomed((prev) => !prev)}
              aria-label={isZoomed ? 'Ajustar tela' : 'Ampliar vídeo'}
              className="w-10 h-10 rounded-full liquid-glass-pill active:scale-90 flex items-center justify-center text-white"
            >
              {isZoomed ? <Minimize2 className="w-[18px] h-[18px]" /> : <Maximize2 className="w-[18px] h-[18px]" />}
            </button>
            <button
              type="button"
              onClick={() => showToast('Transmissão Cast requer dispositivo compatível')}
              aria-label="Transmitir"
              className="w-10 h-10 rounded-full liquid-glass-pill active:scale-90 flex items-center justify-center text-white"
            >
              <Cast className="w-[18px] h-[18px]" />
            </button>
            <button
              type="button"
              onClick={() => setIsLocked(true)}
              aria-label="Bloquear tela"
              className="w-10 h-10 rounded-full liquid-glass-pill active:scale-90 flex items-center justify-center text-white"
            >
              <LockOpen className="w-[18px] h-[18px]" />
            </button>
          </div>

          {/* Brilho (esquerda) */}
          <div className="hidden sm:flex absolute left-6 top-1/2 -translate-y-1/2 flex-col items-center gap-2 z-20">
            <span className="text-xs font-bold text-white tabular-nums">{brightness}%</span>
            <input
              type="range"
              min={20}
              max={100}
              value={brightness}
              onChange={(e) => setBrightness(Number(e.target.value))}
              aria-label="Brilho"
              className="w-28 -rotate-90 my-12 br-range"
            />
            <Sun className="w-5 h-5 text-white" />
          </div>

          {/* Volume (direita) */}
          <div className="hidden sm:flex absolute right-6 top-1/2 -translate-y-1/2 flex-col items-center gap-2 z-20">
            <span className="text-xs font-bold text-white tabular-nums">{volume}%</span>
            <input
              type="range"
              min={0}
              max={100}
              value={volume}
              onChange={(e) => setVolume(Number(e.target.value))}
              aria-label="Volume"
              className="w-28 -rotate-90 my-12 br-range"
            />
            {volume === 0 ? (
              <VolumeX className="w-5 h-5 text-white" />
            ) : (
              <Volume2 className="w-5 h-5 text-white" />
            )}
          </div>

          {/* Play/Pause central */}
          <button
            type="button"
            onClick={togglePlayPause}
            aria-label={isPlaying ? 'Pausar' : 'Reproduzir'}
            className="absolute top-1/2 left-1/2 -translate-x-1/2 -translate-y-1/2 w-[68px] h-[68px] rounded-full liquid-glass-pill flex items-center justify-center text-white z-20 active:scale-90 transition-transform"
          >
            {isPlaying ? (
              <Pause className="w-8 h-8 fill-white" />
            ) : (
              <Play className="w-8 h-8 fill-white ml-0.5" />
            )}
          </button>

          {/* Barra inferior */}
          <div className="absolute bottom-0 inset-x-0 px-4 sm:px-14 pb-4 z-20 space-y-2.5 animate-controls">
            <div className="flex items-center gap-3">
              <span className="text-[12px] sm:text-[13px] font-semibold text-white tabular-nums w-11">
                {formatTime(currentTime)}
              </span>
              <input
                type="range"
                min={0}
                max={duration || 100}
                step={0.1}
                value={currentTime}
                onChange={(e) => {
                  const val = Number(e.target.value);
                  setCurrentTime(val);
                  if (videoRef.current) videoRef.current.currentTime = val;
                }}
                aria-label="Linha do tempo"
                className="flex-1 br-range"
                style={{
                  background: `linear-gradient(90deg, #0A84FF ${
                    duration > 0 ? (currentTime / duration) * 100 : 0
                  }%, rgba(255,255,255,0.22) ${
                    duration > 0 ? (currentTime / duration) * 100 : 0
                  }%)`,
                }}
              />
              <span className="text-[12px] sm:text-[13px] font-semibold text-white tabular-nums w-11 text-right">
                {formatTime(duration)}
              </span>
            </div>

            <div className="flex items-center justify-center gap-3">
              <button
                type="button"
                onClick={() => setPanel('audio')}
                className="min-h-[40px] px-3.5 rounded-full liquid-glass-pill active:scale-95 text-white text-[13px] font-semibold flex items-center gap-1.5"
              >
                <Volume2 className="w-4 h-4" />
                Faixas de Áudio
              </button>
              <button
                type="button"
                onClick={() => setPanel('subtitles')}
                className="min-h-[40px] px-3.5 rounded-full liquid-glass-pill active:scale-95 text-white text-[13px] font-semibold flex items-center gap-1.5"
              >
                <Subtitles className="w-4 h-4" />
                Legendas
              </button>
            </div>
          </div>
      </div>

      {/* Overlay de bloqueio */}
      {isLocked && showControls && (
        <div
          className="absolute inset-0 z-30 bg-black/65 flex flex-col items-center justify-center gap-4"
          onClick={() => setShowControls(false)}
        >
          <button
            type="button"
            onClick={(e) => {
              e.stopPropagation();
              setIsLocked(false);
              setShowControls(true);
            }}
            className="w-[72px] h-[72px] rounded-full liquid-glass-pill active:scale-90 flex items-center justify-center text-white"
          >
            <Lock className="w-8 h-8" />
          </button>
          <p className="text-[15px] font-medium text-white">Toque para destravar</p>
        </div>
      )}

      {/* Painel lateral: Áudio */}
      {panel === 'audio' && (
        <div
          className="fixed inset-0 z-40 flex justify-end bg-black/40"
          onClick={() => setPanel('none')}
        >
          <aside
            onClick={(e) => e.stopPropagation()}
            className="w-[300px] h-full panel-gradient p-6 overflow-y-auto br-scrollbar text-white"
          >
            <div className="flex items-center justify-between pb-3 border-b border-white/10 mb-4">
              <h2 className="text-base font-bold">Selecionar Faixa de Áudio</h2>
              <button type="button" onClick={() => setPanel('none')} aria-label="Fechar">
                <X className="w-5 h-5" />
              </button>
            </div>

            <div className="space-y-2">
              {audioTracks.map((t, idx) => (
                <button
                  key={t.id}
                  type="button"
                  onClick={() => {
                    setSelectedAudio(idx);
                    setPanel('none');
                  }}
                  className={`w-full min-h-[46px] px-4 rounded-xl text-left text-[14px] font-semibold transition-all active:scale-[0.98] ${
                    selectedAudio === idx
                      ? 'bg-white text-[#2b1055] font-bold'
                      : 'bg-white/15 hover:bg-white/25 text-white'
                  }`}
                >
                  {t.label}
                </button>
              ))}
            </div>
          </aside>
        </div>
      )}

      {/* Painel lateral: Legendas */}
      {panel === 'subtitles' && (
        <div
          className="fixed inset-0 z-40 flex justify-end bg-black/40"
          onClick={() => setPanel('none')}
        >
          <aside
            onClick={(e) => e.stopPropagation()}
            className="w-[310px] h-full panel-gradient p-6 overflow-y-auto br-scrollbar text-white space-y-5"
          >
            <div className="flex items-center justify-between pb-3 border-b border-white/10">
              <h2 className="text-base font-bold">Selecionar Legendas</h2>
              <button type="button" onClick={() => setPanel('none')} aria-label="Fechar">
                <X className="w-5 h-5" />
              </button>
            </div>

            <div className="space-y-2">
              <button
                type="button"
                onClick={() => setSelectedSub(-1)}
                className={`w-full min-h-[44px] px-4 rounded-xl text-left text-[14px] font-semibold transition-all active:scale-[0.98] ${
                  selectedSub === -1
                    ? 'bg-white text-[#2b1055] font-bold'
                    : 'bg-white/15 hover:bg-white/25 text-white'
                }`}
              >
                Desativada
              </button>
              {subtitleTracks.map((t, idx) => (
                <button
                  key={t.id}
                  type="button"
                  onClick={() => setSelectedSub(idx)}
                  className={`w-full min-h-[44px] px-4 rounded-xl text-left text-[14px] font-semibold transition-all active:scale-[0.98] ${
                    selectedSub === idx
                      ? 'bg-white text-[#2b1055] font-bold'
                      : 'bg-white/15 hover:bg-white/25 text-white'
                  }`}
                >
                  {t.label}
                </button>
              ))}
              <button
                type="button"
                onClick={() => subFileRef.current?.click()}
                className="w-full min-h-[42px] px-4 rounded-xl border border-dashed border-white/25 text-[13px] font-medium text-white/90 hover:bg-white/10"
              >
                + Carregar legenda (.vtt / .srt)
              </button>
              <input
                ref={subFileRef}
                type="file"
                accept=".vtt,.srt"
                className="hidden"
                onChange={handleLocalSubtitle}
              />
            </div>

            <div className="space-y-4 pt-3 border-t border-white/10">
              <p className="text-xs font-bold tracking-wider text-white/80">
                Personalizar Legenda
              </p>

              <div>
                <p className="text-[11px] font-bold text-white/75 mb-2">TAMANHO</p>
                <div className="grid grid-cols-3 gap-2">
                  {[
                    { label: 'Padrão', val: 20 as const },
                    { label: 'Médio', val: 26 as const },
                    { label: 'Grande', val: 32 as const },
                  ].map((s) => (
                    <button
                      key={s.label}
                      type="button"
                      onClick={() => setCfgSize(s.val)}
                      className={`h-9 rounded text-xs font-bold ${
                        cfgSize === s.val
                          ? 'bg-white text-[#2b1055]'
                          : 'bg-white/20 text-white hover:bg-white/30'
                      }`}
                    >
                      {s.label}
                    </button>
                  ))}
                </div>
              </div>

              <div>
                <p className="text-[11px] font-bold text-white/75 mb-2">
                  TARJA (FUNDO) · {cfgBgIntensity}%
                </p>
                <input
                  type="range"
                  min={0}
                  max={100}
                  value={cfgBgIntensity}
                  onChange={(e) => setCfgBgIntensity(Number(e.target.value))}
                  className="w-full br-range"
                />
              </div>

              <div>
                <p className="text-[11px] font-bold text-white/75 mb-2">COR DO TEXTO</p>
                <div className="flex items-center gap-2">
                  {SUBTITLE_COLORS.map((c) => (
                    <button
                      key={c.hex}
                      type="button"
                      onClick={() => setCfgColorHex(c.hex)}
                      aria-label={c.name}
                      style={{ backgroundColor: c.hex }}
                      className={`w-10 h-6 rounded ${
                        cfgColorHex === c.hex ? 'ring-2 ring-white scale-110' : 'opacity-80'
                      }`}
                    />
                  ))}
                </div>
              </div>

              <div>
                <p className="text-[11px] font-bold text-white/75 mb-2">BORDA</p>
                <div className="grid grid-cols-3 gap-2">
                  {[
                    { label: 'Fina', val: 'thin' as const },
                    { label: 'Média', val: 'medium' as const },
                    { label: 'Grossa', val: 'thick' as const },
                  ].map((b) => (
                    <button
                      key={b.label}
                      type="button"
                      onClick={() => setCfgBorder(cfgBorder === b.val ? 'none' : b.val)}
                      className={`h-9 rounded text-xs font-bold ${
                        cfgBorder === b.val
                          ? 'bg-white text-[#2b1055]'
                          : 'bg-white/20 text-white hover:bg-white/30'
                      }`}
                    >
                      {b.label}
                    </button>
                  ))}
                </div>
              </div>

              <div>
                <p className="text-[11px] font-bold text-white/75 mb-2">SOMBRA</p>
                <div className="grid grid-cols-3 gap-2">
                  {[
                    { label: 'Leve', val: 'light' as const },
                    { label: 'Média', val: 'medium' as const },
                    { label: 'Pesada', val: 'heavy' as const },
                  ].map((sh) => (
                    <button
                      key={sh.label}
                      type="button"
                      onClick={() => setCfgShadow(cfgShadow === sh.val ? 'none' : sh.val)}
                      className={`h-9 rounded text-xs font-bold ${
                        cfgShadow === sh.val
                          ? 'bg-white text-[#2b1055]'
                          : 'bg-white/20 text-white hover:bg-white/30'
                      }`}
                    >
                      {sh.label}
                    </button>
                  ))}
                </div>
              </div>

              <div>
                <p className="text-[11px] font-bold text-white/75 mb-2">
                  INTENSIDADE DA SOMBRA · {cfgShadowAlpha}%
                </p>
                <input
                  type="range"
                  min={0}
                  max={100}
                  value={cfgShadowAlpha}
                  onChange={(e) => setCfgShadowAlpha(Number(e.target.value))}
                  className="w-full br-range"
                />
              </div>
            </div>
          </aside>
        </div>
      )}
    </div>
  );
};
