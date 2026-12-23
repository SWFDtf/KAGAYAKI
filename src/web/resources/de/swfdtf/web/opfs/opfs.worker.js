// KAGAYAKI OPFS-Cache (#5521): läuft in einem Worker, weil nur dort synchrone Zugriffshandles existieren.
// Manifest: [{ name, size, sum }] mit sum = Summe der 32-Bit-Wörter modulo 2^32 (size durch 4 teilbar).
const BLOCK = 4 * 1024 * 1024;

function addWords(sum, bytes) {
  const words = new Uint32Array(bytes.buffer, bytes.byteOffset, bytes.byteLength >>> 2);
  for (let i = 0; i < words.length; i++) { sum = (sum + words[i]) | 0; }
  return sum;
}

async function withHandle(dir, name, use) {
  const handle = await (await dir.getFileHandle(encodeURIComponent(name), { create: true })).createSyncAccessHandle();
  try { return await use(handle); } finally { handle.close(); }
}

function cached(handle, asset, buffer) {
  if (handle.getSize() !== asset.size) { return false; }
  let sum = 0;
  for (let at = 0; at < asset.size; at += BLOCK) {
    const view = buffer.subarray(0, Math.min(BLOCK, asset.size - at));
    handle.read(view, { at: at });
    sum = addWords(sum, view);
  }
  return (sum >>> 0) === asset.sum;
}

async function download(handle, asset, base) {
  const response = await fetch(base + asset.name);
  if (!response.ok) { throw new Error('HTTP ' + response.status + ' für ' + asset.name); }
  const data = new Uint8Array(await response.arrayBuffer());
  if (data.length !== asset.size || (addWords(0, data) >>> 0) !== asset.sum) {
    throw new Error('Prüfsumme: ' + asset.name);
  }
  handle.truncate(0);
  handle.write(data, { at: 0 });
  handle.flush();
}

// Netz zuerst, damit Aktualisierungen ankommen; ohne Netz gilt das zuletzt gespeicherte Manifest.
async function manifest(dir, url) {
  try {
    const text = await (await fetch(url)).text();
    const list = JSON.parse(text);
    await withHandle(dir, 'manifest.json', handle => {
      handle.truncate(0);
      handle.write(new TextEncoder().encode(text), { at: 0 });
      handle.flush();
    });
    return list;
  } catch (error) {
    return withHandle(dir, 'manifest.json', handle => {
      const bytes = new Uint8Array(handle.getSize());
      handle.read(bytes, { at: 0 });
      return JSON.parse(new TextDecoder().decode(bytes));
    });
  }
}

async function sync(job) {
  const started = performance.now();
  const dir = await (await navigator.storage.getDirectory()).getDirectoryHandle('assets', { create: true });
  const list = await manifest(dir, job.manifest);
  const buffer = new Uint8Array(BLOCK);
  const result = { cache: 0, network: 0, bytes: 0 };
  for (const asset of list) {
    await withHandle(dir, asset.name, async handle => {
      if (cached(handle, asset, buffer)) {
        result.cache++;
      } else {
        await download(handle, asset, job.base);
        result.network++;
      }
      result.bytes += asset.size;
    });
  }
  result.millis = performance.now() - started;
  return result;
}

postMessage({ ready: true });

onmessage = async event => {
  try {
    postMessage({ ok: true, result: JSON.stringify(await sync(event.data)) });
  } catch (error) {
    postMessage({ ok: false, result: String(error) });
  }
};
