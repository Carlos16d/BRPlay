import http from 'node:http';
import fs from 'node:fs';
import path from 'node:path';

const PORT = Number(process.env.PORT) || 3000;
const HOST = '0.0.0.0';

function getKotlinCount() {
  let count = 0;
  const root = path.join(process.cwd(), 'app', 'src', 'main', 'java');
  function walk(dir) {
    if (!fs.existsSync(dir)) return;
    for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
      const full = path.join(dir, entry.name);
      if (entry.isDirectory()) walk(full);
      else if (entry.name.endsWith('.kt')) count++;
    }
  }
  walk(root);
  return count;
}

const html = `<!doctype html>
<html lang="pt-BR">
<head>
  <meta charset="utf-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1" />
  <title>BRPlay — Android Nativo</title>
  <style>
    * { box-sizing: border-box; margin: 0; padding: 0; }
    body {
      min-height: 100vh;
      background: radial-gradient(circle at 50% 0%, rgba(229, 9, 20, 0.16), transparent 52%), #000;
      color: #f5f5f7;
      font-family: -apple-system, BlinkMacSystemFont, "SF Pro Display", "Segoe UI", Roboto, sans-serif;
      display: flex;
      align-items: center;
      justify-content: center;
      padding: 24px;
    }
    .card {
      width: 100%;
      max-width: 480px;
      background: rgba(22, 22, 27, 0.86);
      border: 1px solid rgba(255, 255, 255, 0.12);
      border-radius: 28px;
      padding: 28px;
      backdrop-filter: blur(24px);
      -webkit-backdrop-filter: blur(24px);
      box-shadow: 0 24px 64px rgba(0, 0, 0, 0.75);
    }
    .brand {
      color: #e50914;
      font-size: 30px;
      font-weight: 900;
      letter-spacing: -0.03em;
      margin-bottom: 6px;
    }
    .title {
      font-size: 20px;
      font-weight: 700;
      margin-bottom: 10px;
    }
    .desc {
      color: #b8b8bf;
      font-size: 14px;
      line-height: 1.55;
      margin-bottom: 20px;
    }
    .list {
      display: flex;
      flex-direction: column;
      gap: 10px;
      margin-bottom: 22px;
    }
    .item {
      background: rgba(255, 255, 255, 0.05);
      border: 1px solid rgba(255, 255, 255, 0.08);
      border-radius: 14px;
      padding: 12px 14px;
      font-size: 13.5px;
      color: #e5e5ea;
      display: flex;
      justify-content: space-between;
      align-items: center;
      gap: 12px;
    }
    .badge {
      background: rgba(10, 132, 255, 0.2);
      color: #4ba3ff;
      font-weight: 700;
      font-size: 12px;
      padding: 4px 10px;
      border-radius: 999px;
      white-space: nowrap;
    }
    .foot {
      color: #8e8e93;
      font-size: 12.5px;
      line-height: 1.5;
      border-top: 1px solid rgba(255, 255, 255, 0.08);
      padding-top: 14px;
    }
    code {
      background: rgba(255, 255, 255, 0.09);
      padding: 2px 6px;
      border-radius: 6px;
      font-size: 12px;
      color: #fff;
    }
  </style>
</head>
<body>
  <main class="card">
    <div class="brand">BRPlay</div>
    <h1 class="title">Projeto Android Nativo</h1>
    <p class="desc">
      Este repositório é um aplicativo <strong>Android nativo (Kotlin + Jetpack Compose)</strong>.
      A compilação do APK acontece automaticamente no GitHub Actions quando você envia as alterações para <code>main</code>.
    </p>
    <div class="list">
      <div class="item"><span>Arquivos Kotlin nativos</span><span class="badge">${getKotlinCount()} arquivos</span></div>
      <div class="item"><span>Liquid Glass (RenderEffect + AGSL)</span><span class="badge">Ativo</span></div>
      <div class="item"><span>Workflow APK Release</span><span class="badge">release-apk.yml</span></div>
    </div>
    <p class="foot">
      Para gerar e baixar o novo <code>.apk</code>, faça o push via <strong>GitHub Sync</strong> para o branch <code>main</code> e aguarde o workflow em <strong>Actions → Releases</strong>.
    </p>
  </main>
</body>
</html>`;

const server = http.createServer((req, res) => {
  res.writeHead(200, { 'Content-Type': 'text/html; charset=utf-8' });
  res.end(html);
});

server.listen(PORT, HOST, () => {
  console.log(`BRPlay Android status server listening on http://${HOST}:${PORT}`);
});
