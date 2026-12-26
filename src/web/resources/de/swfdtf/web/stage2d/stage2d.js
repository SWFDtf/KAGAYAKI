// 2D-Bühne im Web: Aussehen, Skalierung und Lauf-Eingaben (WASD/Pfeile/E, linker Stick, Touch-Joystick).
// window.kagayaki2d.poll() liefert einmal je Bild den Eingabezustand, key() die nächste Taste für Screens.
(function () {
  'use strict';
  const body = document.body;
  const root = document.documentElement;

  const style = document.createElement('style');
  style.textContent = `
    #kg-stage { position: fixed; z-index: 0; overflow: hidden; background: #000;
      left: var(--ox); top: var(--oy); width: calc(1920px * var(--s)); height: calc(1080px * var(--s)); }
    #kg-stage[data-stage3d=true] { display: none; }
    body:has(#kg-stage[data-stage3d=true]) #stage[data-kg2d] { display: none; }
    #kg-world { position: absolute; left: 0; top: 0; width: 1920px; height: 1080px; transform-origin: 0 0;
      transform: scale(var(--s)); }
    #kg-world > div { position: absolute; }
    #kg-draw, canvas[data-draw] { pointer-events: none; }
    #kg-draw { position: fixed; z-index: 4; left: var(--ox); top: var(--oy); width: calc(1920px * var(--s));
      height: calc(1080px * var(--s)); }
    #kg-world img { position: absolute; left: 0; top: 0; width: 100%; height: 100%; }
    #app { position: relative; z-index: 2; pointer-events: none; }
    #app > * { pointer-events: auto; }
    #app > button, #app > input { background: rgba(36,40,56,.92); }
    #app > input { font: inherit; color: inherit; border: 1px solid #555; border-radius: 12px; padding: 10px; }
    #app > .who, #app > p { margin: 0; padding: 8px 14px; background: rgba(22,24,34,.9); border-radius: 12px; }
    #app > .who { align-self: flex-start; }
    #app.kg-bubble { position: fixed; min-height: 0; margin: 0; padding: 0; z-index: 4; gap: 4px; }
    #app.kg-bubble > button { align-self: flex-end; }
    nav { z-index: 5; }
    .kg-screen { position: fixed; inset: 0; z-index: 3; pointer-events: none;
      font-size: calc(16px * var(--f)); line-height: 1.35; }
    .kg-screen * { box-sizing: border-box; }
    .kg-screen button, .kg-screen input, .kg-screen label, .kg-screen .kg-frame { pointer-events: auto; }
    .kg-screen button { font: inherit; min-height: 32px; padding: 4px 10px; border-radius: 8px; }
    .kg-at { position: absolute; max-width: calc(100vw - 16px); }
    .kg-frame { border-style: solid; border-width: 0; }
    .kg-vbox { display: flex; flex-direction: column; align-items: flex-start; }
    .kg-hbox { display: flex; flex-direction: row; flex-wrap: wrap; align-items: center; }
    .kg-grid { display: grid; width: 100%; }
    .kg-text { overflow-wrap: anywhere; max-width: 100%; }
    .kg-screen[data-modal=true] { pointer-events: auto; display: flex; flex-direction: column;
      align-items: center; justify-content: safe center; overflow: auto; background: rgba(0,0,0,.6);
      padding: max(8px, env(safe-area-inset-top), var(--kg-top, 0px)) 8px
        max(8px, env(safe-area-inset-bottom), var(--kg-bottom, 0px)); }
    .kg-screen[data-modal=true] .kg-at { position: static; transform: none !important; flex: none;
      max-width: calc(100vw - 16px); }
    @media (max-width: 900px) {
      .kg-screen[data-modal=true] .kg-grid { grid-template-columns: repeat(auto-fit, minmax(140px, 1fr)) !important; }
      .kg-screen:not([data-modal=true]) .kg-at.kg-upper { top: max(calc(var(--oy) + var(--y) * var(--s)),
        calc(env(safe-area-inset-top, 0px) + var(--kg-top, 0px) + 68px)) !important; left: 8px !important;
        max-width: min(72vw, 340px); }
      nav button { padding: 8px 10px; }
      nav { gap: 4px !important; }
    }
    /* Hochformat: Das HUD steht über der schmalen Bühne statt darauf. */
    @media (orientation: portrait) {
      .kg-screen:not([data-modal=true]) .kg-at.kg-upper {
        top: calc(max(env(safe-area-inset-top, 0px), var(--kg-top, 0px)) + 68px) !important; max-width: 96vw; }
    }
    .kg-toast { position: fixed; z-index: 11; right: 12px; bottom: 12px; max-width: min(360px, 90vw);
      background: #161822; border: 2px solid #3fb950; border-radius: 12px; padding: 10px 14px; }
    #kg-touch { display: none; }
    body[data-walk=true][data-input=touch] #kg-touch { display: block; }
    @media (pointer: coarse) { body[data-walk=true]:not([data-input=pad]) #kg-touch { display: block; } }
    #kg-touch > * { position: fixed; z-index: 6; touch-action: none; -webkit-user-select: none; user-select: none;
      bottom: calc(max(env(safe-area-inset-bottom, 0px), var(--kg-bottom, 0px)) + 16px); border-radius: 50%;
      background: rgba(255,255,255,.14); border: 2px solid rgba(255,255,255,.35); }
    #kg-stick { left: calc(max(env(safe-area-inset-left, 0px), var(--kg-left, 0px)) + 16px);
      width: 120px; height: 120px; }
    #kg-knob { position: absolute; left: 36px; top: 36px; width: 44px; height: 44px; border-radius: 50%;
      background: rgba(255,255,255,.5); pointer-events: none; }
    #kg-use { right: calc(max(env(safe-area-inset-right, 0px), var(--kg-right, 0px)) + 16px);
      width: 72px; height: 72px; color: #fff; font: 600 22px sans-serif; }`;
  document.head.appendChild(style);

  function resize() {
    const s = Math.min(window.innerWidth / 1920, window.innerHeight / 1080);
    root.style.setProperty('--s', s);
    root.style.setProperty('--f', Math.min(1.2, Math.max(0.68, s)));
    root.style.setProperty('--ox', (window.innerWidth - 1920 * s) / 2 + 'px');
    root.style.setProperty('--oy', (window.innerHeight - 1080 * s) / 2 + 'px');
  }
  window.addEventListener('resize', resize);
  resize();

  // Tasten ----------------------------------------------------------------------------------------------------
  const moves = { KeyW: 1, ArrowUp: 1, KeyS: 2, ArrowDown: 2, KeyA: 4, ArrowLeft: 4, KeyD: 8, ArrowRight: 8 };
  const held = new Set();
  const keys = [];
  let interact = false;
  let jump = false;
  const typing = (target) => target && target.tagName === 'INPUT' && target.type === 'text';

  window.addEventListener('keydown', (event) => {
    if (typing(event.target) || event.ctrlKey || event.metaKey || event.altKey) { return; }
    if (moves[event.code]) {
      held.add(event.code);
      if (body.dataset.walk === 'true') { event.preventDefault(); }
    }
    if (event.repeat) { return; }
    if (event.code === 'KeyE') { interact = true; }
    if (event.code === 'Space' || moves[event.code] === 1) { jump = true; }
    const name = event.code.startsWith('Key') ? event.code.slice(3) : event.key.toUpperCase();
    if ((name === ' ' || name === 'ENTER') && event.target.tagName === 'BUTTON') { return; }
    keys.push(event.code === 'Space' ? 'SPACE' : name);
    if (keys.length > 8) { keys.shift(); }
  });
  window.addEventListener('keyup', (event) => held.delete(event.code));
  window.addEventListener('blur', () => held.clear());

  // @Draw und 2D-@OnClick: die Engine sieht Zeiger und Tasten zuerst (window.kagayakiDraw). Was sie verbraucht,
  // erreicht weder Knöpfe noch Tipp-Gesten noch die Tastenlisten.
  const drawKeys = { ArrowLeft: 'left', KeyA: 'left', ArrowRight: 'right', KeyD: 'right', ArrowUp: 'up', KeyW: 'up',
    ArrowDown: 'down', KeyS: 'down', Space: 'confirm', Enter: 'confirm', NumpadEnter: 'confirm', Escape: 'cancel' };
  const taken = new Set();
  let swallowClick = false;
  const stop = (event) => { event.preventDefault(); event.stopImmediatePropagation(); };
  const tell = (kind, event, action) => !!window.kagayakiDraw && window.kagayakiDraw(kind, event.clientX || 0,
    event.clientY || 0, action, !!(event.target.closest && event.target.closest(
      'button, input, label, nav, #app > *, .kg-overlay, .kg-modal, .kg-frame, .kg-touch')));
  window.addEventListener('pointermove', (event) => tell('move', event, ''), true);
  window.addEventListener('pointerdown', (event) => {
    swallowClick = false;
    if (event.button !== 0 || event.target.closest('nav, .kg-overlay, .kg-touch, [data-close]')) { return; }
    if (tell('click', event, '')) {
      swallowClick = true;
      stop(event);
    }
  }, true);
  window.addEventListener('click', (event) => {
    if (swallowClick && event.isTrusted) {
      swallowClick = false;
      stop(event);
    }
  }, true);
  window.addEventListener('keydown', (event) => {
    const action = drawKeys[event.code];
    if (!action || typing(event.target) || event.ctrlKey || event.metaKey || event.altKey) { return; }
    if (event.repeat ? taken.has(event.code) : tell('key', event, action)) {
      taken.add(event.code);
      stop(event);
    }
  }, true);
  window.addEventListener('keyup', (event) => {
    // Sonst löst das Loslassen der Leertaste noch den fokussierten Knopf aus.
    if (taken.delete(event.code)) { stop(event); }
  }, true);

  // Touch: Joystick und Aktionsknopf ----------------------------------------------------------------------------
  const touch = document.createElement('div');
  touch.id = 'kg-touch';
  touch.className = 'kg-touch';
  touch.innerHTML = '<div id="kg-stick"><div id="kg-knob"></div></div><button id="kg-use" type="button">E</button>';
  body.appendChild(touch);
  const stick = touch.firstChild;
  const knob = stick.firstChild;
  let stickId = null;
  let sx = 0;
  let sy = 0;
  function drag(event) {
    const box = stick.getBoundingClientRect();
    let dx = (event.clientX - box.left - box.width / 2) / 44;
    let dy = (event.clientY - box.top - box.height / 2) / 44;
    const length = Math.hypot(dx, dy);
    if (length > 1) { dx /= length; dy /= length; }
    sx = dx;
    sy = dy;
    knob.style.transform = `translate(${dx * 36}px, ${dy * 36}px)`;
  }
  function release(event) {
    if (event.pointerId !== stickId) { return; }
    stickId = null;
    sx = 0;
    sy = 0;
    knob.style.transform = '';
  }
  stick.addEventListener('pointerdown', (event) => {
    stickId = event.pointerId;
    stick.setPointerCapture(stickId);
    drag(event);
  });
  stick.addEventListener('pointermove', (event) => { if (event.pointerId === stickId) { drag(event); } });
  stick.addEventListener('pointerup', release);
  stick.addEventListener('pointercancel', release);
  touch.lastChild.addEventListener('pointerdown', () => { interact = true; });

  // Gamepad -----------------------------------------------------------------------------------------------------
  let padUse = false;
  let padJump = false;

  window.kagayaki2d = {
    poll() {
      let bits = 0;
      for (const code of held) { bits |= moves[code]; }
      let x = sx;
      let y = sy;
      const pad = Array.from(navigator.getGamepads ? navigator.getGamepads() : []).find((p) => p && p.connected);
      if (pad) {
        const ax = pad.axes[0] || 0;
        const ay = pad.axes[1] || 0;
        if (Math.hypot(ax, ay) > 0.25) { x = ax; y = ay; }
        const down = (i) => !!(pad.buttons[i] && pad.buttons[i].pressed);
        bits |= (down(12) ? 1 : 0) | (down(13) ? 2 : 0) | (down(14) ? 4 : 0) | (down(15) ? 8 : 0);
        const use = down(0) || down(2);
        // Außerhalb des Laufens (Dialog, Menü) gehören A und X input.js.
        if (use && !padUse && body.dataset.walk === 'true') { interact = true; }
        padUse = use;
        if (down(3) && !padJump) { jump = true; }
        padJump = down(3);
      }
      if (interact) { bits |= 16; }
      if (jump) { bits |= 32; }
      interact = false;
      jump = false;
      return [bits, x, y];
    },
    key() { return keys.length ? keys.shift() : null; }
  };
})();
