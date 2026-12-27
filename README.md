# BRPlay

Aplicação web de streaming inspirada na Netflix, reescrita em **React + Vite + TypeScript + Tailwind CSS** a partir do projeto Android original (`Carlos16d/BRPlay`).

## Funcionalidades preservadas

- **Login** (`user@brplay.com` / `123456` pré-preenchidos, alternância de visibilidade da senha e validação local).
- **Perfis** (até 4 perfis, proteção por PIN, criação/edição/exclusão, modo Infantil, 10 idiomas de áudio/legenda e seleção de avatares locais ou personalizados).
- **Início** (cabeçalho com gradiente ocultável no scroll, filtros `Séries`/`Filmes`/`Categorias`, banner hero e carrosséis com badges `4K`, `FHD`, `HD`, `DUB`, `LEG`, `NOVO`, `EP NOVO`, `DUB+`).
- **Novidades** (filtros sincronizados com scroll: `Em breve`, `Todo mundo assistindo`, `Top 10 Séries`, `Top 10 Filmes`, lembretes com sino e ações rápidas).
- **Buscar** (pesquisa instantânea por título, gênero e nomes alternativos).
- **Perfil** (estantes horizontais, configurações, acesso ao Painel Admin, Gerenciar Perfis e Sair).
- **Painel Admin** (Banner principal, Páginas/Carrosséis/Banners, Adição de Filmes/Séries via busca TMDB ou formulário manual, Edição de Conteúdos e gerenciamento de Avatares).
- **Player de Vídeo** (URL ou arquivo local, gestos de toque simples, duplo toque ±10s, segurar 2x, zoom, bloqueio de tela, brilho/volume verticais e painéis de Áudio e Legendas `.vtt`/`.srt` com personalização completa de tamanho, opacidade, cores, borda e sombra).
- **Tela Torrent Engine** (interface e console de logs em tempo real; reprodução direta de URLs HTTP/MP4/WebM e aviso honesto sobre a limitação de torrents no navegador).
- **Persistência local** via `localStorage` (mesmas chaves lógicas do `SharedPreferences("BRPlay")` original).

## Como executar

```bash
npm install
npm run dev
```

O servidor inicia em `http://0.0.0.0:3000`.

### Busca automática no TMDB (opcional)

Para habilitar a busca automática de filmes, pôsteres e logotipos no Painel Admin, defina uma chave v3 do TMDB no arquivo `.env`:

```env
VITE_TMDB_API_KEY=sua_chave_tmdb
```

Sem a chave configurada, o Painel Admin continua funcionando com cadastro manual completo.

## Limitações conhecidas (navegador)

- **Motor Torrent nativo (`jlibtorrent` / DHT / UDP / `ServerSocket`)**: não é suportado diretamente em navegadores. A tela **Torrent Engine** preserva a interface e os logs, com suporte a URLs HTTP diretas e um `TODO` para integração com um proxy torrent-para-HTTP no backend.
- **Google Cast nativo**: substituído por um aviso informativo em ambiente web.
- **Sem chave TMDB embutida**: a chave original do código Android foi removida por segurança e substituída por `VITE_TMDB_API_KEY`.
