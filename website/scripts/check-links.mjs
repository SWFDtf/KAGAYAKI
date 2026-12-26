// Prüft nach dem Build jeden internen Link, jedes Bild und jeden Anker in dist/.
import { existsSync, readFileSync, readdirSync, statSync } from 'node:fs';
import { dirname, join, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const dist = resolve(dirname(fileURLToPath(import.meta.url)), '../dist');
const BASE = '/KAGAYAKI';
const decode = (s) => s.replaceAll('&amp;', '&').replaceAll('&#38;', '&').replaceAll('&quot;', '"').replaceAll('&#39;', "'");
const pages = readdirSync(dist, { recursive: true }).filter((f) => f.endsWith('.html'));
const ids = new Map();
const html = new Map();
for (const page of pages) {
  const text = readFileSync(join(dist, page), 'utf8');
  html.set(page, text);
  ids.set(join(dist, page), new Set([...text.matchAll(/\s(?:id|name)="([^"]+)"/g)].map((m) => decode(m[1]))));
}
let checked = 0;
const dead = new Set();
for (const [page, text] of html) {
  const self = `${BASE}/${page.replaceAll('\\', '/').replace(/index\.html$/, '')}`;
  for (const [, raw] of text.matchAll(/<[a-z][^>]*?\s(?:href|src)="([^"]+)"/g)) {
    const url = new URL(decode(raw), `https://site.invalid${self}`);
    if (url.host !== 'site.invalid') continue;
    checked++;
    const path = decodeURIComponent(url.pathname);
    if (path !== BASE && !path.startsWith(`${BASE}/`)) {
      dead.add(`${page}: ${raw} (außerhalb von ${BASE})`);
      continue;
    }
    let file = join(dist, path.slice(BASE.length));
    if (existsSync(file) && statSync(file).isDirectory()) file = join(file, 'index.html');
    if (!existsSync(file)) dead.add(`${page}: ${raw}`);
    else if (url.hash.length > 1 && ids.has(file) && !ids.get(file).has(decodeURIComponent(url.hash.slice(1)))
      && url.hash !== '#_top') dead.add(`${page}: ${raw} (Anker fehlt)`);
  }
}
for (const line of [...dead].slice(0, 50)) console.error(`Toter Link: ${line}`);
console.log(`${pages.length} Seiten, ${checked} interne Links geprüft, ${dead.size} tote Links.`);
process.exit(dead.size ? 1 : 0);
