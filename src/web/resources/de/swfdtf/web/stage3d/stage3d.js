// Geraeteseite der 3D-Buehne: Leinwand, Tasten, Maus mit Pointer-Lock, Finger, Gamepad, Fadenkreuz, Stick, Knoepfe.
// Was die Eingaben im Spiel bedeuten, entscheidet WebStage3D (Java) wie Stage3DControls am Desktop.
(function () {
  'use strict';
  const body = document.body;
  const canvas = document.createElement('canvas');
  canvas.id = 'stage3d';
  canvas.setAttribute('aria-hidden', 'true');
  canvas.style.cssText = 'position:fixed;inset:0;width:100%;height:100%;z-index:-1;display:none';
  body.appendChild(canvas);
  body.style.background = 'transparent';

  const style = document.head.appendChild(document.createElement('style'));
  style.textContent = `
    .kg3 { position: fixed; pointer-events: none; z-index: 4; display: none; }
    .kg3-cross { left: 50%; top: 50%; width: 22px; height: 22px; margin: -11px 0 0 -11px;
      background: linear-gradient(#fff, #fff) center/22px 2px no-repeat,
        linear-gradient(#fff, #fff) center/2px 22px no-repeat; opacity: .85; }
    .kg3-ring { width: 96px; height: 96px; margin: -48px 0 0 -48px; border-radius: 50%;
      background: rgba(255,255,255,.25); }
    .kg3-knob { width: 40px; height: 40px; margin: -20px 0 0 -20px; border-radius: 50%;
      background: rgba(255,255,255,.6); }
    .kg3-note { left: 50%; transform: translateX(-50%); color: #f5f5f7; font-size: 14px; white-space: nowrap;
      background: rgba(0,0,0,.5); padding: 4px 10px; border-radius: 8px;
      top: calc(max(env(safe-area-inset-top, 0px), var(--kg-top, 0px)) + 100px); }
    .kg3-buttons { pointer-events: auto; flex-direction: column; gap: 10px;
      right: max(16px, env(safe-area-inset-right), var(--kg-right, 0px));
      bottom: calc(max(env(safe-area-inset-bottom), var(--kg-bottom, 0px)) + 96px); }
    .kg3-buttons button { min-width: 96px; touch-action: none; }
    /* Die Buehne fuellt das Bild; #app darf dort keine Finger und Klicks schlucken. */
    body[data-stage] #app { pointer-events: none; }
    body[data-stage] #app > * { pointer-events: auto; }`;

  const make = (className) => {
    const element = body.appendChild(document.createElement('div'));
    element.className = 'kg3 ' + className;
    return element;
  };
  const cross = make('kg3-cross');
  const ring = make('kg3-ring');
  const knob = make('kg3-knob');
  const note = make('kg3-note');
  const buttons = make('kg3-buttons');

  const held = new Set();
  let edges = new Set();
  let pointers = [];
  const fingers = new Map();
  let nextFinger = 1;
  let look = [0, 0];
  let mouseDown = false;
  let lockWanted = false;
  let lockFailed = false;
  // Selbst freigegeben (Dialog, Menü): beim Weiterlaufen ohne Klick neu fangen. Nach Esc bleibt die Maus frei.
  let released = false;
  let automatic = false;
  let walking = false;
  let active = false;
  const coarse = window.matchMedia('(pointer: coarse)').matches;
  const before = [];

  const button = (label, action) => {
    const b = buttons.appendChild(document.createElement('button'));
    b.textContent = label;
    return b.addEventListener.bind(b);
  };
  // Aufsetzen statt Klick: bei gehaltenem Stick erzeugt der zweite Finger keinen Klick. detail 0: Tastatur, Gamepad.
  const press = (label, edge) => {
    const on = button(label);
    on('pointerdown', () => edges.add(edge));
    on('click', (event) => { if (event.detail === 0) { edges.add(edge); } });
  };
  press('Aktion', 'action');
  press('Kamera', 'camera');
  button('Menü')('click', () => { if (window.kagayakiMenu) { window.kagayakiMenu(); } });

  const ui = (target) => target.closest && target.closest('button, input, label, textarea, select, nav, .kg-overlay, .kg-screen');
  const locked = () => document.pointerLockElement === canvas;
  const reset = () => { held.clear(); edges.clear(); pointers = []; fingers.clear(); look = [0, 0]; mouseDown = false; };
  const moveKeys = ['ArrowUp', 'ArrowDown', 'ArrowLeft', 'ArrowRight', 'Space'];

  document.addEventListener('keydown', (event) => {
    // Mit Cmd gedrückte Buchstaben melden auf macOS oft kein keyup.
    if (!active || event.metaKey || event.ctrlKey || ui(event.target) && event.target.tagName !== 'BUTTON') { return; }
    if (walking && moveKeys.includes(event.code)) {
      event.preventDefault();
      // Sonst löste die Leertaste zum Springen auch einen noch angewählten Knopf aus.
      if (event.code === 'Space' && event.target.tagName === 'BUTTON') { event.target.blur(); }
    }
    held.add(event.code);
    if (!event.repeat) { edges.add(event.code); }
  });
  document.addEventListener('keyup', (event) => held.delete(event.code));
  window.addEventListener('blur', () => { reset(); edges.add('cancel'); });

  const capture = (byItself) => {
    automatic = byItself;
    const failed = (error) => {
      console.info('Pointer-Lock abgelehnt: ' + (error && error.message || 'ohne Angabe'));
      lockFailed = lockFailed || !automatic;
    };
    const request = canvas.requestPointerLock();
    if (request && request.catch) { request.catch(failed); }
  };

  const push = (id, phase, event) => pointers.push(id, phase, event.clientX, event.clientY);

  document.addEventListener('pointerdown', (event) => {
    if (!active || ui(event.target)) { return; }
    if (event.pointerType === 'mouse') {
      if (event.button !== 0) { return; }
      if (locked()) {
        mouseDown = true;
        edges.add('click');
      } else if (lockWanted && !lockFailed && canvas.requestPointerLock) {
        // Dieser Klick faengt nur die Maus.
        capture(false);
      } else {
        // Ohne Fang: ziehen zum Umsehen, klicken zum Hinlaufen; naechster Klick versucht den Fang erneut.
        lockFailed = false;
        fingers.set(event.pointerId, 0);
        push(0, 0, event);
      }
      return;
    }
    const id = nextFinger++;
    fingers.set(event.pointerId, id);
    push(id, 0, event);
  });
  document.addEventListener('pointermove', (event) => {
    if (fingers.has(event.pointerId)) { push(fingers.get(event.pointerId), 1, event); }
  });
  const up = (event) => {
    if (event.pointerType === 'mouse') { mouseDown = false; }
    if (!fingers.has(event.pointerId)) { return; }
    push(fingers.get(event.pointerId), 2, event);
    fingers.delete(event.pointerId);
  };
  document.addEventListener('pointerup', up);
  document.addEventListener('pointercancel', (event) => {
    if (fingers.delete(event.pointerId)) { edges.add('cancel'); }
  });
  document.addEventListener('mousemove', (event) => {
    if (locked()) { look[0] += event.movementX; look[1] += event.movementY; }
  });
  document.addEventListener('pointerlockerror', () => {
    console.info('Pointer-Lock abgelehnt');
    lockFailed = lockFailed || !automatic;
  });
  document.addEventListener('pointerlockchange', () => { if (!locked()) { mouseDown = false; } });

  const show = (element, visible, display) => { element.style.display = visible ? display || 'block' : 'none'; };
  const axis = (value) => Math.abs(value || 0) < 0.15 ? 0 : value;
  const key = (...codes) => codes.some((c) => held.has(c)) ? 1 : 0;

  window.kagayakiStage3d = {
    canvas: canvas,

    // Puffergroesse in Geraetepixeln (Verhaeltnis hoechstens 2); die Aufloesung der Buehne regelt Java.
    resize() {
      const ratio = Math.min(window.devicePixelRatio || 1, 2);
      const width = Math.max(1, Math.round(window.innerWidth * ratio));
      const height = Math.max(1, Math.round(window.innerHeight * ratio));
      if (canvas.width !== width || canvas.height !== height) {
        canvas.width = width;
        canvas.height = height;
      }
    },

    // Zustand der Geraete seit dem letzten Bild, Reihenfolge wie in WebStage3D.
    poll() {
      const pad = Array.from(navigator.getGamepads ? navigator.getGamepads() : []).find((p) => p && p.connected);
      const pressed = (i) => !!(pad && pad.buttons[i] && pad.buttons[i].pressed);
      const once = (i) => {
        const now = pressed(i);
        const edge = now && !before[i];
        before[i] = now;
        return edge ? 1 : 0;
      };
      const stick = (i) => pad ? axis(pad.axes[i]) : 0;
      const edge = (name) => edges.has(name) ? 1 : 0;
      const values = [
        key('KeyW', 'ArrowUp') - key('KeyS', 'ArrowDown'), key('KeyD', 'ArrowRight') - key('KeyA', 'ArrowLeft'),
        stick(0), stick(1), (pressed(15) ? 1 : 0) - (pressed(14) ? 1 : 0), (pressed(12) ? 1 : 0) - (pressed(13) ? 1 : 0),
        stick(2), stick(3), look[0], look[1], key('ShiftLeft', 'ShiftRight'),
        edge('KeyE'), edge('KeyT'), edge('Space'), once(0), once(2), once(1), once(10), edge('click'), edge('action'),
        edge('camera'), pad ? 1 : 0, locked() ? 1 : 0, edge('cancel')
      ];
      edges = new Set();
      look = [0, 0];
      return new Float32Array(values);
    },

    takePointers() {
      const out = new Float32Array(pointers);
      pointers = [];
      return out;
    },

    // mode: '' ohne Buehne, 'walk', 'menu' oder 'stage' (steht, aber kein Laufen).
    update(mode, lock, crosshair, stickX, stickY, knobX, knobY) {
      active = mode !== '';
      walking = mode === 'walk';
      const again = lock && !lockWanted && released && canvas.requestPointerLock;
      lockWanted = lock;
      if (mode === '') { delete body.dataset.stage; reset(); } else { body.dataset.stage = mode; }
      canvas.style.display = active ? 'block' : 'none';
      if (!lock && locked()) {
        released = true;
        document.exitPointerLock();
      } else if (again) {
        released = false;
        capture(true);
      }
      show(cross, crosshair);
      const stick = stickX >= 0;
      show(ring, stick);
      show(knob, stick);
      if (stick) {
        ring.style.left = stickX + 'px';
        ring.style.top = stickY + 'px';
        knob.style.left = knobX + 'px';
        knob.style.top = knobY + 'px';
      }
      const touch = body.dataset.input === 'touch' || coarse && body.dataset.input !== 'pad';
      show(buttons, walking && touch, 'flex');
      const text = mode === 'menu' ? 'Menümodus: B oder L3 zurück'
        : lock && !locked() && !touch && body.dataset.input !== 'pad' && !lockFailed ? 'Klicken zum Umsehen' : '';
      note.textContent = text;
      show(note, text !== '');
    }
  };
})();
