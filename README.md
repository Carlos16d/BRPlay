# BRPlay

Aplicação de streaming inspirada no visual **iOS Liquid Glass** (OLED `#000000`), construída com **React + Vite + TypeScript + Tailwind CSS** e configurada com **Capacitor + GitHub Actions** para gerar automaticamente um **`.apk` instalável (sem `.zip`)** direto em **GitHub Releases**.

## Gerar APK no GitHub Releases (sem `.zip` e instalando por cima)

Este repositório já inclui:
- `capacitor.config.json` (pacote fixo `com.example.mynative.brplay`)
- `.github/workflows/release-apk.yml` (gera e publica `BRPlay-vX.Y.Z.apk` diretamente em **Releases**, sem compactar em `.zip`, incrementando `versionCode` automaticamente a cada execução)

### Passo único para toda versão nova instalar por cima sem erro

O Android só deixa instalar uma versão nova por cima da anterior se as duas tiverem a **mesma assinatura (keystore)**:

1. Gere uma keystore permanente (uma única vez no PC ou Termux):
   ```bash
   keytool -genkey -v -keystore release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias brplay
   ```
2. Converta para base64:
   ```bash
   base64 -w 0 release.jks
   ```
3. No GitHub, vá em **Settings → Secrets and variables → Actions → New repository secret** e crie:
   - `KEYSTORE_BASE64`: saída do comando `base64`
   - `KEYSTORE_PASSWORD`: senha da keystore
   - `KEY_ALIAS`: `brplay`
   - `KEY_PASSWORD`: senha da chave
4. Toda vez que você enviar um push para `main` (ou criar uma tag `v1.1.0`, ou clicar em **Actions → Build Release APK → Run workflow**), o APK pronto aparecerá em **Releases** para baixar e instalar diretamente por cima da versão anterior.

> Se os 4 secrets ainda não estiverem cadastrados, o workflow gera um APK assinado com a chave `debug` temporária para testes — mas para atualizações contínuas instalarem por cima sem erro, cadastre sua keystore fixa.

## Desenvolvimento local

```bash
npm install
npm run dev
```

Servidor local em `http://0.0.0.0:3000`.

### Busca automática no TMDB (opcional)

Crie um `.env` com:

```env
VITE_TMDB_API_KEY=sua_chave_tmdb
```

Sem a chave, o Painel Admin continua funcionando com cadastro manual completo.
