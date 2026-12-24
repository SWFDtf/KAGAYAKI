// KAGAYAKI Web-Mixer (#5437): läuft im AudioWorklet. Kanäle = Stimmen mit Gleichleistungs-Crossfade, Busse =
// Baum wie de.swfdtf.audio.AudioBusMatrix (Gain in dB, TPT-Tiefpass, Kinder vor Eltern verarbeitet).
const OPEN_CUTOFF = 20000;
const MIN_DB = -96;

class KagayakiMixer extends AudioWorkletProcessor {
  constructor() {
    super();
    this.buffers = new Map();
    this.channels = new Map();
    this.buses = [];
    this.busIndex = new Map();
    this.underruns = 0;
    this.addBus('master', null);
    this.port.onmessage = event => this.receive(event.data);
  }

  addBus(name, parent) {
    if (this.busIndex.has(name)) { return; }
    this.busIndex.set(name, this.buses.length);
    this.buses.push({
      parent: parent === null ? -1 : this.busIndex.get(parent),
      db: 0, toDb: 0, stepDb: 0, logCut: Math.log(OPEN_CUTOFF), toLogCut: Math.log(OPEN_CUTOFF), stepCut: 0,
      left: 0, ramp: 0, cached: -1, a1: 0, a2: 0, a3: 0, state: [0, 0, 0, 0], inL: 0, inR: 0,
    });
  }

  channel(name) {
    let channel = this.channels.get(name);
    if (!channel) {
      this.addBus(name, 'master');
      channel = { bus: this.busIndex.get(name), voices: [], queue: [] };
      this.channels.set(name, channel);
    }
    return channel;
  }

  receive(m) {
    switch (m.type) {
      case 'buffer':
        this.buffers.set(m.id, { rate: m.rate, data: m.data });
        break;
      case 'unload':
        this.buffers.delete(m.id);
        break;
      case 'play':
        this.channel(m.channel).queue.length = 0;
        this.start(m.channel, this.voice(m), m.fade);
        break;
      case 'queue':
        this.channel(m.channel).queue.push(...m.ids);
        break;
      case 'stop': {
        const names = m.channel === 'all' ? [...this.channels.keys()] : [m.channel];
        for (const name of names) {
          const channel = this.channel(name);
          channel.queue.length = 0;
          this.fadeOut(channel, m.fade);
        }
        break;
      }
      case 'chunk':
        for (const voice of this.channel(m.channel).voices) {
          if (voice.chunks && !voice.ended) { voice.chunks.push(m.data); }
        }
        break;
      case 'endStream':
        for (const voice of this.channel(m.channel).voices) {
          if (voice.chunks) { voice.ended = true; }
        }
        break;
      case 'bus': {
        this.addBus(m.name, m.parent);
        const bus = this.buses[this.busIndex.get(m.name)];
        const ramp = Math.max(1, m.ramp);
        bus.toDb = Math.max(MIN_DB, m.db);
        bus.toLogCut = Math.log(Math.min(m.cutoff, sampleRate * 0.45));
        if (m.cutoff >= OPEN_CUTOFF) { bus.toLogCut = Math.log(OPEN_CUTOFF); }
        bus.stepDb = (bus.toDb - bus.db) / ramp;
        bus.stepCut = (bus.toLogCut - bus.logCut) / ramp;
        bus.left = ramp;
        break;
      }
      case 'stats':
        this.port.postMessage({ type: 'stats', underruns: this.underruns });
        break;
    }
  }

  voice(m) {
    return {
      tag: m.tag, id: m.id, loop: m.loop, loopStart: m.loopStart, volume: m.volume, position: 0, started: false,
      chunks: m.stream ? [] : null, chunkOffset: 0, ended: false, rate: m.rate, channels: m.channels,
      gain: 1, from: 1, direction: 0, elapsed: 0, length: 0,
    };
  }

  // Neue Stimme; eine laufende wird bei fade > 0 vom aktuellen Pegel aus ausgeblendet (unterbrechbar).
  start(name, voice, fade) {
    const channel = this.channel(name);
    const crossfade = fade > 0 && channel.voices.length > 0;
    if (crossfade) { this.fadeOut(channel, fade); } else { channel.voices.length = 0; }
    if (fade > 0) {
      voice.direction = 1;
      voice.gain = 0;
      voice.length = fade;
    }
    channel.voices.push(voice);
  }

  fadeOut(channel, fade) {
    if (fade <= 0) {
      channel.voices.length = 0;
      return;
    }
    for (const voice of channel.voices) {
      voice.from = voice.gain;
      voice.direction = -1;
      voice.elapsed = 0;
      voice.length = fade;
    }
  }

  // Liefert das nächste Stereo-Sample in out; false = Stimme beendet.
  sample(voice, out) {
    if (voice.chunks) {
      const chunk = voice.chunks[0];
      if (!chunk) {
        out[0] = 0;
        out[1] = 0;
        if (voice.ended) { return false; }
        if (voice.started) { this.underruns++; }
        return true;
      }
      const frame = Math.floor(voice.chunkOffset);
      const fraction = voice.chunkOffset - frame;
      for (let c = 0; c < 2; c++) {
        const channel = Math.min(c, chunk.length - 1);
        const current = chunk[channel][frame];
        const following = frame + 1 < chunk[0].length ? chunk[channel][frame + 1]
          : (voice.chunks[1] ? voice.chunks[1][channel][0] : current);
        out[c] = current + (following - current) * fraction;
      }
      voice.chunkOffset += voice.rate / sampleRate;
      if (voice.chunkOffset >= chunk[0].length) {
        voice.chunkOffset -= chunk[0].length;
        voice.chunks.shift();
      }
      return true;
    }
    const buffer = voice.buffer;
    const data = buffer.data;
    const length = data[0].length;
    if (voice.position >= length) {
      if (!voice.loop) { return false; }
      voice.position = voice.loopStart * buffer.rate + (voice.position - length);
    }
    const index = Math.floor(voice.position);
    const t = voice.position - index;
    const next = index + 1 < length ? index + 1 : (voice.loop ? Math.floor(voice.loopStart * buffer.rate) : index);
    for (let c = 0; c < 2; c++) {
      const source = data[Math.min(c, data.length - 1)];
      out[c] = source[index] + (source[next] - source[index]) * t;
    }
    voice.position += buffer.rate / sampleRate;
    return true;
  }

  stepVoice(voice) {
    if (voice.direction === 0) { return true; }
    voice.elapsed++;
    const t = Math.min(1, voice.elapsed / voice.length);
    if (voice.direction > 0) {
      voice.gain = Math.sin(t * Math.PI / 2);
      if (t >= 1) { voice.direction = 0; }
      return true;
    }
    voice.gain = voice.from * Math.cos(t * Math.PI / 2);
    return t < 1;
  }

  filter(bus, x, side) {
    if (bus.logCut >= Math.log(OPEN_CUTOFF) - 1e-9) { return x; }
    if (bus.logCut !== bus.cached) {
      const g = Math.tan(Math.PI * Math.exp(bus.logCut) / sampleRate);
      bus.a1 = 1 / (1 + g * (g + Math.SQRT2));
      bus.a2 = g * bus.a1;
      bus.a3 = g * bus.a2;
      bus.cached = bus.logCut;
    }
    const s = bus.state;
    const i = side * 2;
    const v3 = x - s[i + 1];
    const v1 = bus.a1 * s[i] + bus.a2 * v3;
    const v2 = s[i + 1] + bus.a2 * s[i] + bus.a3 * v3;
    s[i] = 2 * v1 - s[i];
    s[i + 1] = 2 * v2 - s[i + 1];
    return v2;
  }

  process(inputs, outputs) {
    const left = outputs[0][0];
    const right = outputs[0][1] || left;
    const out = [0, 0];
    for (let i = 0; i < left.length; i++) {
      for (const [name, channel] of this.channels) {
        const bus = this.buses[channel.bus];
        for (let v = 0; v < channel.voices.length; v++) {
          const voice = channel.voices[v];
          if (!voice.started) {
            if (voice.chunks ? voice.chunks.length === 0 : !this.buffers.has(voice.id)) { continue; }
            // Die Stimme hält den Puffer selbst: ein Räumen während des Ausblendens darf sie nicht treffen.
            voice.buffer = this.buffers.get(voice.id);
            voice.started = true;
            this.port.postMessage({ type: 'started', tag: voice.tag, frame: currentFrame + i });
          }
          let alive = this.sample(voice, out);
          if (alive) {
            bus.inL += out[0] * voice.gain * voice.volume;
            bus.inR += out[1] * voice.gain * voice.volume;
            alive = this.stepVoice(voice);
          }
          if (alive) { continue; }
          channel.voices.splice(v--, 1);
          if (voice.direction < 0) { continue; }
          this.port.postMessage({ type: 'ended', tag: voice.tag, channel: name });
          const next = channel.queue.shift();
          if (next) {
            // Lückenlos: die nächste Stimme übernimmt ab diesem Sample.
            channel.voices.push(this.voice({ tag: next.tag, id: next.id, loop: false, loopStart: 0,
              volume: voice.volume }));
          }
        }
      }
      for (let b = this.buses.length - 1; b >= 0; b--) {
        const bus = this.buses[b];
        if (bus.left > 0) {
          bus.left--;
          bus.db = bus.left === 0 ? bus.toDb : bus.db + bus.stepDb;
          bus.logCut = bus.left === 0 ? bus.toLogCut : bus.logCut + bus.stepCut;
        }
        const gain = bus.db <= MIN_DB ? 0 : Math.pow(10, bus.db / 20);
        const l = this.filter(bus, bus.inL, 0) * gain;
        const r = this.filter(bus, bus.inR, 1) * gain;
        bus.inL = 0;
        bus.inR = 0;
        if (bus.parent >= 0) {
          this.buses[bus.parent].inL += l;
          this.buses[bus.parent].inR += r;
        } else {
          left[i] = l;
          right[i] = r;
        }
      }
    }
    return true;
  }
}

registerProcessor('kagayaki-mixer', KagayakiMixer);
