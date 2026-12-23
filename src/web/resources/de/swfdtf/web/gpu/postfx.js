// WebGPU-Laufzeit des Post-FX-Exports (#1611): führt plan.json auf scene.bin aus.
(async () => {
  const status = document.getElementById('status');
  try {
    const plan = await (await fetch('plan.json')).json();
    const scene = new Uint8Array(await (await fetch('scene.bin')).arrayBuffer());
    const adapter = navigator.gpu && await navigator.gpu.requestAdapter();
    if (!adapter) { throw new Error('Kein WebGPU-Adapter'); }
    const device = await adapter.requestDevice();
    const size = [plan.width, plan.height];
    const textures = {};
    textures.scene = device.createTexture({ size, format: 'rgba8unorm',
      usage: GPUTextureUsage.TEXTURE_BINDING | GPUTextureUsage.COPY_DST });
    device.queue.writeTexture({ texture: textures.scene }, scene, { bytesPerRow: plan.width * 4 }, size);
    const output = device.createTexture({ size, format: 'rgba8unorm',
      usage: GPUTextureUsage.RENDER_ATTACHMENT | GPUTextureUsage.COPY_SRC });
    const encoder = device.createCommandEncoder();
    const draw = (code, format, inputs, target) => {
      const module = device.createShaderModule({ code });
      const pipeline = device.createRenderPipeline({ layout: 'auto', vertex: { module, entryPoint: 'vs' },
        fragment: { module, entryPoint: 'fs', targets: [{ format }] } });
      const group = device.createBindGroup({ layout: pipeline.getBindGroupLayout(0),
        entries: inputs.map((t, i) => ({ binding: i, resource: t.createView() })) });
      const pass = encoder.beginRenderPass({ colorAttachments: [
        { view: target.createView(), loadOp: 'clear', storeOp: 'store' }] });
      pass.setPipeline(pipeline);
      pass.setBindGroup(0, group);
      pass.draw(3);
      pass.end();
    };
    for (const p of plan.passes) {
      textures[p.output] = device.createTexture({ size, format: 'rgba16float',
        usage: GPUTextureUsage.RENDER_ATTACHMENT | GPUTextureUsage.TEXTURE_BINDING });
      draw(p.wgsl, 'rgba16float', p.inputs.map(n => textures[n]), textures[p.output]);
    }
    draw(`@group(0) @binding(0) var t: texture_2d<f32>;
      @vertex fn vs(@builtin(vertex_index) i: u32) -> @builtin(position) vec4f {
        return vec4f(f32((i << 1u) & 2u) * 2.0 - 1.0, f32(i & 2u) * 2.0 - 1.0, 0.0, 1.0); }
      @fragment fn fs(@builtin(position) p: vec4f) -> @location(0) vec4f {
        return textureLoad(t, vec2i(p.xy), 0); }`, 'rgba8unorm', [textures[plan.present]], output);
    const stride = Math.ceil(plan.width * 4 / 256) * 256;
    const buffer = device.createBuffer({ size: stride * plan.height,
      usage: GPUBufferUsage.COPY_DST | GPUBufferUsage.MAP_READ });
    encoder.copyTextureToBuffer({ texture: output }, { buffer, bytesPerRow: stride }, size);
    device.queue.submit([encoder.finish()]);
    await buffer.mapAsync(GPUMapMode.READ);
    const mapped = new Uint8Array(buffer.getMappedRange());
    const pixels = new Uint8ClampedArray(plan.width * plan.height * 4);
    for (let y = 0; y < plan.height; y++) {
      pixels.set(mapped.subarray(y * stride, y * stride + plan.width * 4), y * plan.width * 4);
    }
    const canvas = document.querySelector('canvas');
    canvas.width = plan.width;
    canvas.height = plan.height;
    canvas.getContext('2d').putImageData(new ImageData(pixels.slice(), plan.width, plan.height), 0, 0);
    let text = '';
    for (const b of pixels) { text += String.fromCharCode(b); }
    document.body.dataset.result = btoa(text);
    status.textContent = plan.passes.length + ' Pässe';
  } catch (e) {
    status.textContent = String(e);
    document.body.dataset.error = String(e && e.stack || e);
  }
})();
