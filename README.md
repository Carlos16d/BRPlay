# BRPlay — Android nativo

App de streaming **100% nativo Android**, sem WebView:

- Kotlin + Jetpack Compose
- Media3/ExoPlayer para MP4/HLS e controle nativo de velocidade
- Room para catálogo/perfis locais; DataStore para preferências
- Retrofit + TMDB para busca de títulos e pôsteres
- Sem dependência de biblioteca torrent nesta etapa; o motor próprio será encaixado depois no ponto reservado
- 262 avatares Netflix WebP transparentes em `app/src/main/assets/avatars/netflix/`

O projeto web anterior foi arquivado em `legacy-web/` e não participa da build Android.

## Identidade que não pode mudar

- `applicationId` / namespace: `com.example.mynative.brplay`
- Nome do app: `BRPlay`
- Toda release assinada usa a mesma keystore e `versionCode = GITHUB_RUN_NUMBER`; assim o APK novo instala por cima do antigo.

## Secrets no GitHub Actions

Settings → Secrets and variables → Actions:

| Secret | Uso |
|---|---|
| `KEYSTORE_BASE64` | Keystore de release em base64 |
| `KEYSTORE_PASSWORD` | Senha da keystore |
| `KEY_ALIAS` | Alias da chave |
| `KEY_PASSWORD` | Senha da chave |
| `TMDB_API_KEY` | Chave da API TMDB (busca nativa) |

Gerar a keystore uma única vez:

```bash
keytool -genkeypair -v -storetype PKCS12 \
  -keystore release.jks -alias brplay \
  -keyalg RSA -keysize 2048 -validity 10000
base64 -w 0 release.jks
```

Nunca troque a keystore depois de publicar: uma assinatura diferente impede a instalação por cima.

## Build no GitHub

1. Push na branch `main`, tag `v*`, ou **Actions → Build Native APK → Run workflow**.
2. O workflow roda `gradle :app:assembleRelease` (release) ou `:app:assembleDebug` (teste).
3. Valida `aapt dump badging` e, na release, `apksigner verify`.
4. O arquivo solto `BRPlay-vX.Y.Z.apk` é publicado em Releases e também enviado como artifact.

Não há `.zip`: o Release contém o `.apk` diretamente.

## Build local (Android Studio)

- Android Studio Hedgehog ou superior
- SDK 34, Build Tools 34.0.0, JDK 17
- Sincronize o Gradle e execute `:app:assembleRelease`
- Chave local opcional em `local.properties`:

```properties
TMDB_API_KEY=sua_chave
```

## Estrutura principal

```
app/src/main/java/com/example/mynative/brplay/
├── MainActivity.kt              # navegação Compose
├── BrPlayApp.kt
├── data/                        # Room, DataStore, TMDB, catálogo de avatares
├── player/                      # Media3 e ponto de integração torrent
└── ui/
    ├── theme/
    ├── components/              # dock de vidro, cartazes, badges
    └── screens/                 # Login, Perfis, Home, Novidades, Busca, Perfil, Admin, detalhes
```

## Admin nativo

O Painel Admin cadastra título, pôster, sinopse, URLs diretas, magnet, `.torrent` e lista de episódios com temporada, número, nome, sinopse, faixas e sinalização DUB/LEG. Os dados ficam no Room local.

## Estado do suporte a torrent/magnet

Nesta etapa o build não declara `org.libtorrent4j` e não usa WebView. URLs diretas de vídeo (MP4/HLS) abrem no Media3/ExoPlayer. Itens com magnet ou `.torrent` apenas mostram um aviso no player; `player/TorrentEngine.kt` permanece como ponto reservado para você portar o seu próprio motor de streaming depois, sem travar a build com uma biblioteca removida.
