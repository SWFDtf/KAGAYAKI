// KAGAYAKI Web-Worker-Pool (#5517): Ein Worker holt Aufgaben über einen atomaren Zähler im gemeinsamen Speicher.
// Dekodierung: komprimierte Bilder liegen im SharedArrayBuffer, die RGBA-Pixel werden hineingeschrieben.
// Mischen: jeder Worker mischt seinen Stimmenanteil mit dem SIMD-Kern (#5518) in einen eigenen Stereo-Abschnitt.
importScripts('decode.js');
let mixer = null;

async function decode(job) {
  const next = new Int32Array(job.counter);
  const input = new Uint8Array(job.input);
  const output = new Uint8Array(job.output);
  for (;;) {
    const i = Atomics.add(next, 0, 1);
    if (i >= job.items.length) { return; }
    const item = job.items[i];
    // Die Dekoder nehmen keine geteilten Puffer: slice() kopiert in privaten Speicher.
    await kagayakiDecode(input.slice(item.offset, item.offset + item.length), output, item.target);
  }
}

function mix(job) {
  if (!mixer) {
    mixer = new WebAssembly.Instance(new WebAssembly.Module(job.module)).exports;
  }
  const frames = job.frames;
  const heap = new Float32Array(mixer.memory.buffer);
  const source = new Float32Array(job.samples);
  const base = 1 << 16;
  heap.set(source, base / 4);
  heap.fill(0, 0, frames * 2);
  for (let v = job.first; v < job.voices; v += job.stride) {
    const voice = job.table[v];
    mixer.mix(base + voice.offset * 4, 0, frames * 4, frames, 0, voice.rate, voice.left, voice.right);
  }
  new Float32Array(job.output, job.first * frames * 8, frames * 2).set(heap.subarray(0, frames * 2));
}

onmessage = async event => {
  const job = event.data;
  try {
    if (job.type === 'decode') { await decode(job); } else if (job.type === 'mix') { mix(job); }
    postMessage({ ok: true, retries: self.kagayakiRetries || 0 });
    self.kagayakiRetries = 0;
  } catch (error) {
    postMessage({ ok: false, error: String(error) });
  }
};
