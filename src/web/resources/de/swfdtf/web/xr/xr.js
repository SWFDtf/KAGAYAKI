// WebXR-Testszene (#6065): ein Würfel 2 m vor dem Betrachter, je Auge eine eigene Ansicht.
(async () => {
  const canvas = document.querySelector('canvas');
  const button = document.querySelector('button');
  const gl = canvas.getContext('webgl2', { xrCompatible: true, preserveDrawingBuffer: true });
  const compile = (type, source) => {
    const shader = gl.createShader(type);
    gl.shaderSource(shader, source);
    gl.compileShader(shader);
    if (!gl.getShaderParameter(shader, gl.COMPILE_STATUS)) { throw new Error(gl.getShaderInfoLog(shader)); }
    return shader;
  };
  const program = gl.createProgram();
  gl.attachShader(program, compile(gl.VERTEX_SHADER, `#version 300 es
    uniform mat4 projection, view;
    out vec3 color;
    void main() {
      int face = gl_VertexID / 6;
      vec2 q = vec2[](vec2(-1,-1), vec2(1,-1), vec2(1,1), vec2(-1,-1), vec2(1,1), vec2(-1,1))[gl_VertexID % 6];
      int axis = face / 2;
      float side = face % 2 == 0 ? -1.0 : 1.0;
      vec3 p = axis == 0 ? vec3(side, q) : axis == 1 ? vec3(q.x, side, q.y) : vec3(q, side);
      color = vec3(0.3) + 0.6 * vec3(axis == 0, axis == 1, axis == 2);
      gl_Position = projection * view * vec4(p * 0.25 + vec3(0.0, 0.0, -2.0), 1.0);
    }`));
  gl.attachShader(program, compile(gl.FRAGMENT_SHADER, `#version 300 es
    precision mediump float;
    in vec3 color;
    out vec4 result;
    void main() { result = vec4(color, 1.0); }`));
  gl.linkProgram(program);
  gl.useProgram(program);
  gl.enable(gl.DEPTH_TEST);
  const projectionAt = gl.getUniformLocation(program, 'projection');
  const viewAt = gl.getUniformLocation(program, 'view');

  if (!navigator.xr || !await navigator.xr.isSessionSupported('immersive-vr')) {
    button.textContent = 'VR nicht verfügbar';
    return;
  }
  button.disabled = false;
  button.addEventListener('click', async () => {
    const session = await navigator.xr.requestSession('immersive-vr');
    session.updateRenderState({ baseLayer: new XRWebGLLayer(session, gl) });
    const space = await session.requestReferenceSpace('local');
    const onFrame = (time, frame) => {
      session.requestAnimationFrame(onFrame);
      const pose = frame.getViewerPose(space);
      if (!pose) { return; }
      const layer = session.renderState.baseLayer;
      gl.bindFramebuffer(gl.FRAMEBUFFER, layer.framebuffer);
      gl.clear(gl.COLOR_BUFFER_BIT | gl.DEPTH_BUFFER_BIT);
      for (const view of pose.views) {
        const viewport = layer.getViewport(view);
        gl.viewport(viewport.x, viewport.y, viewport.width, viewport.height);
        gl.uniformMatrix4fv(projectionAt, false, view.projectionMatrix);
        gl.uniformMatrix4fv(viewAt, false, view.transform.inverse.matrix);
        gl.drawArrays(gl.TRIANGLES, 0, 36);
      }
      document.body.dataset.views = String(pose.views.length);
    };
    session.requestAnimationFrame(onFrame);
  });
})();
