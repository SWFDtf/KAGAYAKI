// XPBD-Softbody auf der GPU (#3819). Konfiguration: globale Konstante SCENE aus scene.js.
(async () => {
  const status = document.getElementById('status');
  try {
    const { columns, rows, substeps, iterations, compliance } = SCENE;
    const count = columns * rows;
    const spacing = 2.0 / (columns - 1);
    const adapter = navigator.gpu && await navigator.gpu.requestAdapter();
    if (!adapter) { throw new Error('Kein WebGPU-Adapter'); }
    const device = await adapter.requestDevice();
    const canvas = document.querySelector('canvas');
    canvas.width = 960;
    canvas.height = 720;
    const context = canvas.getContext('webgpu');
    const format = navigator.gpu.getPreferredCanvasFormat();
    context.configure({ device, format, alphaMode: 'opaque' });
    const h = 1 / 60 / substeps;

    // Je Partikel: Position (xyz, inverse Masse), vorige Position, Geschwindigkeit.
    const start = new Float32Array(count * 4);
    for (let r = 0; r < rows; r++) {
      for (let c = 0; c < columns; c++) {
        const pinned = r === 0 && (c === 0 || c === columns - 1);
        start.set([c * spacing - 1, 1.0, r * spacing - 1, pinned ? 0 : 1], (r * columns + c) * 4);
      }
    }
    const usage = GPUBufferUsage.STORAGE | GPUBufferUsage.COPY_DST | GPUBufferUsage.COPY_SRC;
    const buffer = size => device.createBuffer({ size, usage });
    const current = buffer(count * 16);
    const solved = buffer(count * 16);
    const previous = buffer(count * 16);
    const velocity = buffer(count * 16);
    const lambda = buffer(count * 8 * 4);
    device.queue.writeBuffer(current, 0, start);

    const code = `
      @group(0) @binding(0) var<storage, read_write> current: array<vec4f>;
      @group(0) @binding(1) var<storage, read_write> solved: array<vec4f>;
      @group(0) @binding(2) var<storage, read_write> previous: array<vec4f>;
      @group(0) @binding(3) var<storage, read_write> velocity: array<vec4f>;
      @group(0) @binding(4) var<storage, read_write> lambda: array<f32>;
      const H = ${h};
      const ALPHA = ${compliance / (h * h)};
      const COLS = ${columns};
      const ROWS = ${rows};
      const REST = ${spacing};
      const RELAX = 0.2;
      @compute @workgroup_size(64) fn predict(@builtin(global_invocation_id) id: vec3u) {
        let i = id.x;
        if (i >= ${count}u) { return; }
        var p = current[i];
        previous[i] = p;
        if (p.w > 0.0) {
          velocity[i] += vec4f(0.0, -9.81 * H, 0.0, 0.0);
          current[i] = vec4f(p.xyz + velocity[i].xyz * H, p.w);
        }
        for (var k = 0u; k < 8u; k++) { lambda[i * 8u + k] = 0.0; }
      }
      const OFFSETS = array<vec2i, 8>(vec2i(-1, 0), vec2i(1, 0), vec2i(0, -1), vec2i(0, 1),
        vec2i(-1, -1), vec2i(1, -1), vec2i(-1, 1), vec2i(1, 1));
      @compute @workgroup_size(64) fn solve(@builtin(global_invocation_id) id: vec3u) {
        let i = id.x;
        if (i >= ${count}u) { return; }
        let p = current[i];
        var sum = vec3f(0.0);
        if (p.w > 0.0) {
          let cell = vec2i(i32(i) % COLS, i32(i) / COLS);
          for (var k = 0; k < 8; k++) {
            var offsets = OFFSETS;
            let o = cell + offsets[k];
            if (o.x < 0 || o.y < 0 || o.x >= COLS || o.y >= ROWS) { continue; }
            let q = current[u32(o.y * COLS + o.x)];
            let d = p.xyz - q.xyz;
            let len = length(d);
            if (len < 1e-7) { continue; }
            let rest = select(REST, REST * 1.41421356, k > 3);
            let slot = i * 8u + u32(k);
            let delta = (-(len - rest) - ALPHA * lambda[slot]) / (p.w + q.w + ALPHA);
            lambda[slot] += delta * RELAX;
            sum += d / len * delta * p.w;
          }
        }
        var x = p.xyz + sum * RELAX;
        let center = vec3f(0.0, 0.25, 0.0);
        let away = x - center;
        if (p.w > 0.0 && length(away) < 0.5) { x = center + normalize(away) * 0.5; }
        if (x.y < -1.0) { x.y = -1.0; }
        solved[i] = vec4f(x, p.w);
      }
      @compute @workgroup_size(64) fn commit(@builtin(global_invocation_id) id: vec3u) {
        if (id.x < ${count}u) { current[id.x] = solved[id.x]; }
      }
      @compute @workgroup_size(64) fn integrate(@builtin(global_invocation_id) id: vec3u) {
        let i = id.x;
        if (i >= ${count}u) { return; }
        velocity[i] = vec4f((current[i].xyz - previous[i].xyz) / H * 0.998, 0.0);
      }`;
    const module = device.createShaderModule({ code });
    const bindings = [current, solved, previous, velocity, lambda];
    const layout = device.createBindGroupLayout({ entries: bindings.map((_, i) =>
      ({ binding: i, visibility: GPUShaderStage.COMPUTE, buffer: { type: 'storage' } })) });
    const group = device.createBindGroup({ layout,
      entries: bindings.map((b, i) => ({ binding: i, resource: { buffer: b } })) });
    const pipelineLayout = device.createPipelineLayout({ bindGroupLayouts: [layout] });
    const stages = {};
    for (const entryPoint of ['predict', 'solve', 'commit', 'integrate']) {
      stages[entryPoint] = device.createComputePipeline({ layout: pipelineLayout,
        compute: { module, entryPoint } });
    }

    const draw = device.createShaderModule({ code: `
      @group(0) @binding(0) var<storage, read> points: array<vec4f>;
      struct Out { @builtin(position) position: vec4f, @location(0) shade: f32 };
      @vertex fn vs(@builtin(vertex_index) v: u32, @builtin(instance_index) i: u32) -> Out {
        let p = points[i].xyz;
        let corner = vec2f(f32(v & 1u), f32(v >> 1u)) - 0.5;
        let tilted = vec3f(p.x, p.y * 0.9 - p.z * 0.35, p.z * 0.9 + p.y * 0.35 + 3.2);
        var out: Out;
        out.position = vec4f(tilted.x * 1.6 + corner.x * 0.03, tilted.y * 2.1 + corner.y * 0.04,
          tilted.z * 0.2 * tilted.z, tilted.z);
        out.shade = clamp(0.6 + p.y * 0.4, 0.2, 1.0);
        return out;
      }
      @fragment fn fs(in: Out) -> @location(0) vec4f {
        return vec4f(0.04, 0.52, 1.0, 1.0) * in.shade;
      }` });
    const render = device.createRenderPipeline({ layout: 'auto', vertex: { module: draw, entryPoint: 'vs' },
      fragment: { module: draw, entryPoint: 'fs', targets: [{ format }] },
      primitive: { topology: 'triangle-strip' } });
    const renderGroup = device.createBindGroup({ layout: render.getBindGroupLayout(0),
      entries: [{ binding: 0, resource: { buffer: current } }] });

    function frame() {
      const encoder = device.createCommandEncoder();
      const compute = encoder.beginComputePass();
      compute.setBindGroup(0, group);
      const run = name => {
        compute.setPipeline(stages[name]);
        compute.dispatchWorkgroups(Math.ceil(count / 64));
      };
      for (let s = 0; s < substeps; s++) {
        run('predict');
        for (let it = 0; it < iterations; it++) { run('solve'); run('commit'); }
        run('integrate');
      }
      compute.end();
      const pass = encoder.beginRenderPass({ colorAttachments: [{ view: context.getCurrentTexture().createView(),
        clearValue: [0, 0, 0, 1], loadOp: 'clear', storeOp: 'store' }] });
      pass.setPipeline(render);
      pass.setBindGroup(0, renderGroup);
      pass.draw(4, count);
      pass.end();
      device.queue.submit([encoder.finish()]);
    }

    async function positions() {
      const read = device.createBuffer({ size: count * 16, usage: GPUBufferUsage.COPY_DST | GPUBufferUsage.MAP_READ });
      const encoder = device.createCommandEncoder();
      encoder.copyBufferToBuffer(current, 0, read, 0, count * 16);
      device.queue.submit([encoder.finish()]);
      await read.mapAsync(GPUMapMode.READ);
      return new Float32Array(read.getMappedRange().slice(0));
    }

    // Jedes Bild wartet auf die GPU: gemessen wird die tatsächlich fertig gerechnete Rate.
    let frames = 0;
    let since = 0;
    const tick = async now => {
      frame();
      await device.queue.onSubmittedWorkDone();
      frames++;
      if (frames === 60) { since = performance.now(); }
      if (frames === 360) {
        const fps = 300 * 1000 / (performance.now() - since);
        const x = await positions();
        let finite = true;
        let lowest = 1;
        let strain = 0;
        for (let i = 0; i < count; i++) {
          finite = finite && Number.isFinite(x[i * 4]) && Number.isFinite(x[i * 4 + 1]);
          lowest = Math.min(lowest, x[i * 4 + 1]);
          if (i % columns) {
            strain += Math.abs(Math.hypot(x[i * 4] - x[i * 4 - 4], x[i * 4 + 1] - x[i * 4 - 3],
              x[i * 4 + 2] - x[i * 4 - 2]) - spacing) / spacing;
          }
        }
        document.body.dataset.result = JSON.stringify({ particles: count, fps, finite, lowest,
          strain: strain / (count - rows), pinned: x[1] });
      }
      status.textContent = count + ' Partikel';
      requestAnimationFrame(tick);
    };
    requestAnimationFrame(tick);
  } catch (e) {
    status.textContent = String(e);
    document.body.dataset.error = String(e && e.stack || e);
  }
})();
