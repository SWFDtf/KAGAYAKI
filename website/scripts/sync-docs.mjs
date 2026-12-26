// Übernimmt docs/ in die Website: Titel aus der ersten Überschrift, Links zwischen Seiten, Hinweiskästen,
// Umschalter für Codebeispiele und Diagramme. Die Quelle bleibt docs/, das Ergebnis ist nicht eingecheckt.
import { cpSync, existsSync, mkdirSync, readFileSync, readdirSync, rmSync, statSync, writeFileSync } from 'node:fs';
import { dirname, join, posix, relative, resolve, sep } from 'node:path';
import { fileURLToPath } from 'node:url';

const website = resolve(dirname(fileURLToPath(import.meta.url)), '..');
const repo = resolve(website, '..');
const docs = join(repo, 'docs');
const target = join(website, 'src/content/docs');
const publicDir = join(website, 'public');
const BASE = '/KAGAYAKI';
const GITHUB = 'https://github.com/SWFDtf/KAGAYAKI';
const MOVED = 'Diese Seite ist umgezogen';

// Adressen der alten Website, die weiterhin funktionieren sollen.
const OLD_PAGES = {
  'getting-started.html': 'tutorials/01-getting-started/',
  'erste-schritte.html': 'tutorials/01-getting-started/',
  'konzepte.html': 'explanation/architecture/',
  'anleitungen.html': 'how-to/gameplay-recipes/',
  'sprachreferenz.html': 'reference/',
  'impressum.html': 'rechtliches/impressum/',
  'datenschutz.html': 'rechtliches/datenschutz/',
  'lizenz.html': 'rechtliches/lizenz/',
};
// Fertige Seiten aus docs/, die unverändert mit ausgeliefert werden.
const STATIC_FILES = ['grammatik-diagramme.html', 'css/style.css'];

const files = readdirSync(docs, { recursive: true })
  .map((f) => f.split(sep).join('/'))
  .filter((f) => f.endsWith('.md'))
  .sort();
const sources = new Map(files.map((f) => [f, readFileSync(join(docs, f), 'utf8').replaceAll('\r\n', '\n')]));

function route(file) {
  if (file === 'README.md') return 'docs';
  const path = file.replace(/\.md$/, '').replace(/(^|\/)(index|README)$/, '');
  const slug = path.toLowerCase().replaceAll('.', '-').replace(/\/$/, '');
  return slug === 'en' ? 'en/docs' : slug;
}

// Umzugsseiten verweisen auf ihr erstes Ziel.
const moved = new Map();
for (const [file, text] of sources) {
  if (!text.includes(MOVED)) continue;
  const link = /\]\(([^)#]+\.md)(#[^)]*)?\)/.exec(text);
  if (!link) throw new Error(`Umzugsseite ohne Ziel: ${file}`);
  moved.set(file, [posix.join(posix.dirname(file), link[1]), link[2] ?? '']);
}

function rewriteLink(file, url) {
  if (/^([a-z]+:|#|\/)/i.test(url)) return url;
  const [path, hash = ''] = url.split('#');
  let page = posix.normalize(posix.join(posix.dirname(file), path));
  let anchor = hash ? `#${hash}` : '';
  if (moved.has(page)) [page, anchor] = moved.get(page);
  if (sources.has(page)) return `${BASE}/${route(page)}/${anchor}`;
  if (STATIC_FILES.includes(page)) return `${BASE}/${page}`;
  const onDisk = resolve(docs, page);
  if (!existsSync(onDisk)) throw new Error(`Toter Link in docs/${file}: ${url}`);
  const kind = statSync(onDisk).isDirectory() ? 'tree' : 'blob';
  return `${GITHUB}/${kind}/main/${relative(repo, onDisk).split(sep).join('/')}${anchor}`;
}

const ASIDES = { NOTE: 'note', TIP: 'tip', IMPORTANT: 'caution', WARNING: 'caution', CAUTION: 'danger' };
const ASIDE_TITLES = { NOTE: 'Hinweis', TIP: 'Tipp', IMPORTANT: 'Wichtig', WARNING: 'Achtung', CAUTION: 'Vorsicht' };
const escapeHtml = (s) => s.replaceAll('&', '&amp;').replaceAll('<', '&lt;').replaceAll('>', '&gt;');

function convert(file, text) {
  const out = [];
  let fence = null;
  let mermaid = null;
  let tabs = false;
  let tabOpen = false;
  let aside = false;
  for (const line of text.split('\n')) {
    const mark = /^\s*(`{3,}|~{3,})(.*)$/.exec(line);
    if (mermaid) {
      if (mark) {
        out.push(`<pre class="mermaid" role="img" aria-label="Diagramm">${escapeHtml(mermaid.join('\n'))}</pre>`);
        mermaid = null;
      } else mermaid.push(line);
      continue;
    }
    if (fence) {
      if (mark && mark[1].startsWith(fence) && !mark[2].trim()) fence = null;
      out.push(line);
      continue;
    }
    if (mark) {
      if (mark[2].trim() === 'mermaid') mermaid = [];
      else {
        fence = mark[1];
        out.push(line);
      }
      continue;
    }
    if (aside) {
      if (line.startsWith('>')) {
        out.push(links(file, line.replace(/^> ?/, '')));
        continue;
      }
      out.push(':::', '');
      aside = false;
    }
    const alert = /^> \[!(\w+)\]$/.exec(line);
    if (alert) {
      out.push(`:::${ASIDES[alert[1]]}[${ASIDE_TITLES[alert[1]]}]`);
      aside = true;
    } else if (line === '<!-- tabs -->') {
      out.push('<div class="code-tabs">', '');
      tabs = true;
    } else if (line === '<!-- /tabs -->') {
      out.push('</div>', '</div>');
      tabs = tabOpen = false;
    } else if (tabs && /^\*\*.+\*\*$/.test(line)) {
      if (tabOpen) out.push('</div>', '');
      out.push(`<div class="code-tab" data-label="${escapeHtml(line.slice(2, -2))}">`, '');
      tabOpen = true;
    } else out.push(links(file, line));
  }
  if (aside) out.push(':::');
  return out.join('\n');
}

function links(file, line) {
  return line.replace(/\]\(([^)\s]+)\)/g, (all, url, at) => {
    const ticks = line.slice(0, at).split('`').length - 1;
    return ticks % 2 ? all : `](${rewriteLink(file, url)})`;
  });
}

const plain = (s) => s.replace(/\[([^\]]*)\]\([^)]*\)/g, '$1').replace(/[`*]/g, '').replace(/\s+/g, ' ').trim();

rmSync(target, { recursive: true, force: true });
for (const [file, text] of sources) {
  if (moved.has(file)) continue;
  const heading = /^# (.+)$/m.exec(text);
  if (!heading) throw new Error(`Überschrift fehlt: docs/${file}`);
  const body = text.slice(heading.index + heading[0].length).replace(/^\n+/, '');
  const first = body.split(/\n\s*\n/).find((p) => /^[\p{L}`*„[]/u.test(p));
  const meta = {
    title: plain(heading[1]),
    description: first ? plain(first).slice(0, 180) : undefined,
    slug: route(file),
    editUrl: !text.includes("Nicht von Hand ändern") && `${GITHUB}/edit/main/docs/${file}`,
  };
  if (file.startsWith('reference/api/pakete/') && !file.endsWith('index.md')) {
    meta.tableOfContents = { maxHeadingLevel: 2 };
  }
  const front = Object.entries(meta).filter(([, v]) => v !== undefined).map(([k, v]) => `${k}: ${JSON.stringify(v)}`);
  const path = join(target, `${route(file)}.md`);
  mkdirSync(dirname(path), { recursive: true });
  // Die Java-API nennt fast jedes Wort. In der Suche stehen Anleitungen und Referenz deshalb davor.
  const converted = convert(file, body);
  const content = meta.tableOfContents ? `<div data-pagefind-weight="0.1">\n\n${converted}\n\n</div>\n` : converted;
  writeFileSync(path, `---\n${front.join('\n')}\n---\n\n${content}`);
}

for (const file of STATIC_FILES) {
  mkdirSync(dirname(join(publicDir, file)), { recursive: true });
  cpSync(join(docs, file), join(publicDir, file));
}
for (const [old, to] of Object.entries(OLD_PAGES)) {
  const url = `${BASE}/${to}`;
  writeFileSync(join(publicDir, old), `<!doctype html>
<html lang="de"><head><meta charset="utf-8"><title>Seite umgezogen</title>
<meta http-equiv="refresh" content="0; url=${url}"><link rel="canonical" href="${url}"><meta name="robots" content="noindex"></head>
<body><p>Diese Seite ist umgezogen: <a href="${url}">zur neuen Seite</a></p></body></html>
`);
}
console.log(`${sources.size - moved.size} Seiten aus docs/ übernommen, ${moved.size} Umzugsseiten aufgelöst.`);
