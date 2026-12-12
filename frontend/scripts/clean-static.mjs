import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const staticDir = path.resolve(__dirname, '../../src/main/resources/static');
const assetsDir = path.join(staticDir, 'assets');
const indexHtml = path.join(staticDir, 'index.html');

// Only clear Vite build outputs; preserve static/images safely.
if (fs.existsSync(assetsDir)) {
  fs.rmSync(assetsDir, { recursive: true, force: true });
}
if (fs.existsSync(indexHtml)) {
  fs.rmSync(indexHtml, { force: true });
}
