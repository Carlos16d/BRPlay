# BRPlay

App de streaming **Android (APK)** com interface em **React + Vite + TypeScript + Tailwind CSS** e shell nativo **Capacitor**. O GitHub Actions gera o `.apk` assinado direto em **GitHub Releases** — arquivo solto, **sem `.zip`** — e toda versão nova instala por cima da anterior, desde que a mesma keystore seja usada sempre.

## Como o APK é gerado (pipeline no GitHub)

1. `npm ci` + `npm run build` gera o bundle web em `dist/`.
2. `npx cap add android` + `npx cap sync android` monta o projeto Android a partir de `capacitor.config.json` (pacote fixo `com.example.mynative.brplay`).
3. `./gradlew assembleRelease` gera o APK assinado com a keystore fixa, com `versionCode` sempre crescente.
4. Validação de assinatura (`apksigner verify`) e metadados (`aapt dump badging`).
5. O `BRPlay-vX.Y.Z.apk` é publicado solto em **Releases** e também disponível como artifact na aba **Actions**.

## Segredos obrigatórios

No GitHub: **Settings → Secrets and variables → Actions → New repository secret**:

| Secret | Para quê |
|---|---|
| `KEYSTORE_BASE64` | Conteúdo da keystore em base64 (assinatura de release) |
| `KEYSTORE_PASSWORD` | Senha da keystore (store password) |
| `KEY_ALIAS` | Nome da chave (ex.: `brplay`) |
| `KEY_PASSWORD` | Senha da chave (key password) |
| `VITE_TMDB_API_KEY` | Sua chave da API TMDB (busca de capas, títulos e detalhes) |

### Criar a keystore uma única vez (guarde o arquivo e as senhas com segurança)

```bash
keytool -genkeypair -v -storetype PKCS12 \
  -keystore release.jks -alias brplay \
  -keyalg RSA -keysize 2048 -validity 10000
```

Converter para base64 para colar no secret:

```bash
# Linux / macOS
base64 -w 0 release.jks

# Windows PowerShell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("release.jks"))
```

> A keystore nunca pode mudar: se ela for perdida, não será possível publicar atualizações por cima da versão instalada (seria necessário outro pacote/app novo).

## Por que a nova versão instala por cima da anterior (e o que causa erro)

O Android aceita atualização por cima quando as 3 condições abaixo são verdadeiras:

1. **Mesmo `applicationId`** — `com.example.mynative.brplay` (fixo em `capacitor.config.json`, não altere).
2. **Mesma assinatura** — todas as releases usam a mesma keystore. Misturar APK release assinado com APK `debug` (chave temporária) quebra a instalação por cima.
3. **`versionCode` maior** — o workflow usa o número da execução do GitHub Actions, que sempre cresce; nunca volta para trás.

Se no aparelho já houver um APK antigo assinado com a chave `debug` (construído sem os secrets), a **primeira** release assinada exige desinstalar o app antigo uma única vez. Depois disso, todos os updates seguintes instalam normalmente por cima.

Mensagens comuns e causa:

- `INSTALL_FAILED_UPDATE_INCOMPATIBLE` / "App não instalado": assinatura diferente (keystore trocada ou mistura release/debug).
- `INSTALL_FAILED_VERSION_DOWNGRADE`: `versionCode` menor que o instalado (não ocorre neste fluxo).
- `INSTALL_FAILED_INVALID_APK`: APK corrompido — baixe novamente o arquivo em Releases.

## Fluxo de uso

1. Envie o código para a branch `main` (ou crie uma tag `v1.1.0`, ou use **Actions → Build Release APK → Run workflow**).
2. Quando a Actions terminar verde, abra **Releases**.
3. Baixe `BRPlay-vX.Y.Z.apk` diretamente — é o APK, sem `.zip` — e instale por cima da versão atual.

Build de teste rápido sem keystore: **Actions → Build Debug APK** (gera apenas artifact na aba Actions; essa versão **não** deve ser usada como atualização de uma release assinada).

## Desenvolvimento local

```bash
npm install
npm run dev        # http://0.0.0.0:3000
npm run build      # gera dist/
```

Chave TMDB local (arquivo `.env`, ignorado pelo git):

```env
VITE_TMDB_API_KEY=sua_chave_tmdb
```

Sem a chave, o Painel Admin continua funcionando com cadastro manual; a busca automática por capas e títulos fica desativada.

## Estrutura

- `src/views/` — telas (Início, Novidades, Perfil, Busca, Login, Player, Torrent, Admin)
- `src/components/` — dock de vidro, cartazes, modal de detalhes, avatar
- `src/data/` — armazenamento local e cliente TMDB
- `.github/workflows/release-apk.yml` — release assinada; `debug-apk.yml` — teste sem keystore
- `capacitor.config.json` — identidade fixa do aplicativo Android
