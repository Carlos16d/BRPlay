import React from 'react';
import { ArrowLeft, Copy, Play, Square } from 'lucide-react';
import { isTorrentUrl } from '../utils/media';

interface TorrentEngineViewProps {
  initialMagnet?: string;
  onBack: () => void;
  showToast: (msg: string) => void;
}

export const TorrentEngineView: React.FC<TorrentEngineViewProps> = ({
  initialMagnet = '',
  onBack,
  showToast,
}) => {
  const [magnetInput, setMagnetInput] = React.useState(initialMagnet);
  const [activeStreamUrl, setActiveStreamUrl] = React.useState('');
  const [statusText, setStatusText] = React.useState('Aguardando link Magnet...');
  const [detailText, setDetailText] = React.useState('');
  const [logs, setLogs] = React.useState<string[]>([]);
  const logEndRef = React.useRef<HTMLDivElement | null>(null);

  const addLog = React.useCallback((message: string) => {
    const now = new Date();
    const ts = [now.getHours(), now.getMinutes(), now.getSeconds()]
      .map((n) => String(n).padStart(2, '0'))
      .join(':');
    setLogs((prev) => [...prev.slice(-499), `[${ts}] ${message}`]);
  }, []);

  React.useEffect(() => {
    addLog('BRPlay Torrent Engine - Web');
    addLog('Modo navegador: DHT/UDP nativo (jlibtorrent) requer app Android ou proxy backend.');
    if (initialMagnet) {
      addLog('Link recebido de outra tela.');
      handleStart(initialMagnet);
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  React.useEffect(() => {
    logEndRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [logs]);

  const handleStart = (raw?: string) => {
    const value = (raw ?? magnetInput).trim();
    if (!value) {
      showToast('Cole um link Magnet primeiro!');
      return;
    }

    if (activeStreamUrl) {
      setActiveStreamUrl('');
      setStatusText('Reprodução interrompida');
      addLog('Transmissão encerrada.');
      return;
    }

    if (isTorrentUrl(value)) {
      // TODO: Integrate a backend torrent-to-HTTP proxy (e.g. WebTorrent/libtorrent service)
      // because browsers cannot open raw UDP/DHT sockets or bind 127.0.0.1 ServerSocket.
      setStatusText('Streaming Magnet nativo indisponível no navegador');
      setDetailText('Configure um servidor proxy HTTP/WebRTC ou use uma URL MP4/WebM direta.');
      addLog(`Magnet detectado: ${value.slice(0, 64)}...`);
      addLog('AVISO: jlibtorrent (C++ arm64) e ServerSocket local não são suportados em navegadores.');
      addLog('TODO: Conectar a um endpoint proxy de torrent para HTTP 206 Partial Content.');
      return;
    }

    setStatusText('Reproduzindo URL direta');
    setDetailText('');
    setActiveStreamUrl(value);
    addLog(`Abrindo stream direto: ${value}`);
  };

  const handleCopyLogs = async () => {
    try {
      await navigator.clipboard.writeText(logs.join('\n'));
      showToast('Copiado!');
    } catch {
      showToast('Não foi possível copiar os logs.');
    }
  };

  return (
    <div className="min-h-screen bg-black text-white flex flex-col">
      {/* Barra superior */}
      <header className="h-14 px-4 flex items-center gap-2 shrink-0">
        <button
          type="button"
          onClick={onBack}
          aria-label="Voltar"
          className="w-9 h-9 rounded-full liquid-glass-pill active:scale-90 flex items-center justify-center text-white"
        >
          <ArrowLeft className="w-5 h-5" />
        </button>
        <h1 className="text-[15px] font-bold text-[#7AA2F7]">BRPlay Torrent Engine</h1>
      </header>

      <div className="flex-1 max-w-4xl w-full mx-auto flex flex-col p-4 gap-4">
        {/* Player / Status do Buffer */}
        <section className="rounded-2xl overflow-hidden bg-white/[0.04] min-h-[220px] flex items-center justify-center">
          {activeStreamUrl ? (
            <video
              src={activeStreamUrl}
              controls
              autoPlay
              className="w-full max-h-[360px] bg-black"
            />
          ) : (
            <div className="p-6 text-center space-y-2">
              <p className="text-[16px] font-bold text-[#565F89]">{statusText}</p>
              {detailText && (
                <p className="text-[13px] font-medium text-[#9ECE6A] max-w-md mx-auto">{detailText}</p>
              )}
            </div>
          )}
        </section>

        {/* Entrada Magnet */}
        <section className="space-y-3">
          <input
            type="text"
            value={magnetInput}
            onChange={(e) => setMagnetInput(e.target.value)}
            placeholder="Cole seu link Magnet ou URL de vídeo aqui..."
            className="w-full h-12 px-4 rounded-xl bg-white/[0.08] border border-white/10 text-white placeholder-[#565F89] text-[14px] font-medium focus:outline-none focus:ring-2 focus:ring-[#7AA2F7]"
          />
          <div className="flex gap-2.5">
            <button
              type="button"
              onClick={() => handleStart()}
              className="flex-[2] h-12 rounded-xl bg-[#7AA2F7] hover:bg-[#668fe8] text-[#0F111A] font-bold text-[14px] flex items-center justify-center gap-2 transition-all active:scale-[0.98]"
            >
              {activeStreamUrl ? (
                <>
                  <Square className="w-4 h-4 fill-[#0F111A]" />
                  Parar
                </>
              ) : (
                <>
                  <Play className="w-4 h-4 fill-[#0F111A]" />
                  Transmitir Vídeo
                </>
              )}
            </button>
            <button
              type="button"
              onClick={handleCopyLogs}
              className="flex-1 h-12 rounded-xl bg-white/[0.08] hover:bg-white/[0.16] text-[#7AA2F7] font-bold text-[14px] flex items-center justify-center gap-2 transition-all active:scale-[0.98]"
            >
              <Copy className="w-4 h-4" />
              Copiar Logs
            </button>
          </div>
        </section>

        {/* Console de Logs */}
        <section className="flex-1 min-h-[220px] rounded-2xl bg-white/[0.04] p-3 flex flex-col">
          <div className="flex items-center justify-between mb-2">
            <span className="text-[11px] font-bold tracking-wider text-[#565F89]">
              CONSOLE DE LOGS EM TEMPO REAL
            </span>
            <span className="text-[11px] font-medium text-[#565F89] tabular-nums">
              {logs.length} linhas
            </span>
          </div>
          <div className="flex-1 rounded-lg bg-black/40 p-3 overflow-y-auto br-scrollbar font-mono text-[12px] text-[#9ECE6A] space-y-1 max-h-[300px]">
            {logs.map((line, idx) => (
              <div key={idx} className="break-words">
                {line}
              </div>
            ))}
            <div ref={logEndRef} />
          </div>
        </section>
      </div>
    </div>
  );
};
