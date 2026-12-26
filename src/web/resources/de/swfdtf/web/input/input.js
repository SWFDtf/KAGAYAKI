// Gamepad und Touch für den Web-Export: bedient die vorhandenen DOM-Knöpfe.
// window.kagayakiBack(): true = ein Overlay wurde geschlossen, false = nichts offen (App darf beenden).
(function () {
  'use strict';
  const body = document.body;
  const app = document.getElementById('app');
  const log = [];
  let overlay = null;

  const style = document.createElement('style');
  style.textContent = `
    html, body { overscroll-behavior: none; }
    body { -webkit-user-select: none; user-select: none; -webkit-touch-callout: none; }
    /* Nur eine überlange Auswahl darf scrollen; sonst nähme der Browser den Wisch nach oben weg. */
    body, #app, #stage { touch-action: none; }
    body.kg-scroll, body.kg-scroll #app { touch-action: pan-y; }
    body[data-input=pad] :focus { outline: 3px solid #0a84ff; }
    #pad-hint { display: none; position: fixed; z-index: 5; pointer-events: none; color: #a1a1a6; font-size: 14px;
      top: calc(max(env(safe-area-inset-top, 0px), var(--kg-top, 0px)) + 64px);
      left: calc(max(env(safe-area-inset-left, 0px), var(--kg-left, 0px)) + 12px); }
    body[data-input=pad] #pad-hint { display: block; }
    .kg-overlay { position: fixed; inset: 0; z-index: 10; background: rgba(0,0,0,.92); display: flex;
      flex-direction: column; gap: 12px; align-items: center; justify-content: safe center; box-sizing: border-box; overflow-y: auto;
      touch-action: pan-y;
      padding: max(16px, env(safe-area-inset-top), var(--kg-top, 0px))
        max(16px, env(safe-area-inset-right), var(--kg-right, 0px))
        max(16px, env(safe-area-inset-bottom), var(--kg-bottom, 0px))
        max(16px, env(safe-area-inset-left), var(--kg-left, 0px)); }
    .kg-overlay button { min-width: 240px; flex: none; }
    .kg-list { overflow-y: auto; touch-action: pan-y; width: 100%; max-width: 720px; min-height: 0; }`;
  document.head.appendChild(style);

  const hint = body.appendChild(document.createElement('div'));
  hint.id = 'pad-hint';

  const status = () => body.dataset.status;
  const toolbar = (name) => Array.from(document.querySelectorAll('nav button')).find((b) => b.textContent === name);
  const click = (name) => { const b = toolbar(name); if (b) { b.click(); } };
  // 3D-Bühne (stage3d.js, body[data-stage]).
  const stage = () => body.dataset.stage;

  // Modale Screens und das Hauptmenü (Klasse kg-modal) liegen außerhalb dieses Skripts.
  const modal = () => document.querySelector('.kg-modal');
  // Laufen aktiv: Stick und Steuerkreuz bewegen die Figur und wählen nichts aus.
  // Der Status zählt mit: data-walk hinkt beim Öffnen eines Dialogs ein Bild hinterher.
  const prompts = ['WAITING_DIALOGUE', 'WAITING_MENU', 'WAITING_INPUT'];
  const walking = () => !overlay && !modal() && (body.dataset.walk === 'true' || stage() === 'walk')
    && !prompts.includes(status());
  // Ob Stick und Steuerkreuz den Fokus bewegen dürfen. Steht eine 3D-Bühne, nur im Menümodus, in Overlays und
  // Fenstern sowie bei Auswahl oder Eingabe.
  const steers = () => !!(overlay || modal()) || (stage() ? stage() === 'menu' || status() === 'WAITING_MENU'
    || status() === 'WAITING_INPUT' : !walking());

  function advance() {
    if (!overlay && !modal() && status() === 'WAITING_DIALOGUE') {
      const next = app.querySelector('button');
      if (next) { next.click(); }
    }
  }

  function close() {
    if (!overlay) {
      const back = document.querySelector('.kg-modal [data-close]');
      if (back) { back.click(); return true; }
      return false;
    }
    overlay.remove();
    overlay = null;
    delete body.dataset.paused;
    focusFirst();
    return true;
  }

  function open(name, label) {
    close();
    overlay = body.appendChild(document.createElement('div'));
    overlay.className = 'kg-overlay';
    overlay.dataset.overlay = name;
    overlay.setAttribute('role', 'dialog');
    overlay.setAttribute('aria-modal', 'true');
    overlay.setAttribute('aria-label', label);
    body.dataset.paused = 'true';
    return overlay;
  }

  function button(parent, text, action) {
    const b = parent.appendChild(document.createElement('button'));
    b.textContent = text;
    b.addEventListener('click', action);
    return b;
  }

  function history() {
    const panel = open('history', 'Verlauf');
    const list = panel.appendChild(document.createElement('div'));
    list.className = 'kg-list';
    for (const entry of log) {
      const p = list.appendChild(document.createElement('p'));
      p.textContent = entry;
    }
    if (!log.length) { list.textContent = 'Noch kein Verlauf.'; }
    list.scrollTop = list.scrollHeight;
    button(panel, 'Zurück', close);
    focusFirst();
  }

  function menu() {
    const panel = open('menu', 'Menü');
    button(panel, 'Weiterspielen', close);
    button(panel, 'Speichern', () => { close(); click('Speichern'); });
    button(panel, 'Laden', () => { close(); click('Laden'); });
    button(panel, 'Verlauf', history);
    button(panel, 'Spielstände und Hauptmenü', () => { close(); click('Menü'); });
    button(panel, 'Auto an/aus', () => { close(); click('Auto'); });
    focusFirst();
  }

  window.kagayakiBack = close;
  window.kagayakiMenu = menu;

  function record() {
    if (status() === 'WAITING_DIALOGUE') {
      const who = app.querySelector('.who');
      const text = app.querySelector('p');
      const entry = (who ? who.textContent + ': ' : '') + (text ? text.textContent : '');
      if (entry && log[log.length - 1] !== entry) { log.push(entry); }
    }
    fit();
    if (body.dataset.input === 'pad' && !overlay) { focusFirst(); }
  }
  function fit() {
    const tall = status() !== 'WAITING_DIALOGUE' && document.documentElement.scrollHeight > window.innerHeight + 1;
    body.classList.toggle('kg-scroll', tall);
  }
  window.addEventListener('resize', fit);
  // Beim Loslaufen verliert die Leiste den Fokus, sonst bliebe dort ein Knopf markiert.
  new MutationObserver(() => {
    if ((stage() === 'walk' || (body.dataset.input === 'pad' && walking())) && document.activeElement) {
      document.activeElement.blur();
    }
  }).observe(body, { attributeFilter: ['data-walk', 'data-stage'] });
  new MutationObserver(() => { if (stage() === 'menu') { focusFirst(); } })
    .observe(body, { attributeFilter: ['data-stage'] });
  new MutationObserver(record).observe(app, { childList: true });
  new MutationObserver(() => { log.length = 0; record(); })
    .observe(body, { attributeFilter: ['data-loaded'] });

  // Fokus -----------------------------------------------------------------------------------------------------
  function focusables() {
    const panel = overlay || modal();
    const scope = panel ? panel.querySelectorAll('button')
      : document.querySelectorAll('#app input, #app button, nav button, .kg-screen button');
    return Array.from(scope).filter((e) => !e.disabled);
  }

  function focusFirst() {
    if (body.dataset.input !== 'pad' || !steers()) { return; }
    const first = focusables()[0];
    if (first) { first.focus(); }
  }

  function move(step) {
    if (!steers()) { return; }
    const list = focusables();
    if (!list.length) { return; }
    const at = list.indexOf(document.activeElement);
    list[at < 0 ? 0 : (at + step + list.length) % list.length].focus();
  }

  // Gamepad (W3C-Standardbelegung) ------------------------------------------------------------------------------
  const scroll = (delta) => { const list = overlay && overlay.querySelector('.kg-list'); if (list) { list.scrollTop += delta; } };
  const vertical = (step) => {
    if (overlay && overlay.dataset.overlay === 'history') { scroll(step * 80); } else { move(step); }
  };

  function confirm() {
    if (walking()) { return; }
    const active = document.activeElement;
    if (steers() && focusables().includes(active) && active.tagName === 'BUTTON') {
      active.click();
    } else if (!overlay && status() === 'WAITING_INPUT') {
      const next = app.querySelector('button');
      if (next) { next.click(); }
    } else {
      advance();
    }
  }

  const actions = {
    0: confirm,
    1: () => { if (!close() && document.activeElement) { document.activeElement.blur(); } },
    2: () => { if (stage()) { confirm(); } else if (!overlay && !walking()) { click('Auto'); } },
    3: () => { if (overlay && overlay.dataset.overlay === 'history') { close(); } else { history(); } },
    4: () => { if (!overlay) { click('Laden'); } },
    5: () => { if (!overlay) { click('Speichern'); } },
    9: () => { if (overlay) { close(); } else { menu(); } },
    10: () => {}, // L3 wertet stage3d.js aus; hier nur, damit die Eingabeart auf Gamepad wechselt.
    12: () => vertical(-1),
    13: () => vertical(1),
    14: () => move(-1),
    15: () => move(1)
  };
  actions[8] = actions[9];
  const repeating = [12, 13, 14, 15];
  const held = { taken: {} };
  const drawPad = { 0: 'confirm', 1: 'cancel', 12: 'up', 13: 'down', 14: 'left', 15: 'right' };

  function glyphs(id) {
    let names = ['A', 'B', 'X', 'Y', 'LB', 'RB', 'Menu'];
    if (/054c|playstation|dualsense|dualshock/i.test(id)) {
      names = ['Cross', 'Circle', 'Square', 'Triangle', 'L1', 'R1', 'Options'];
    } else if (/057e|nintendo|switch|joy-con/i.test(id)) {
      names = ['B', 'A', 'Y', 'X', 'L', 'R', '+'];
    }
    const [a, b, x, y, l, r, start] = names;
    const second = stage() ? `[${x}] Aktion  [L3] Menümodus` : `[${x}] Auto`;
    return `[${a}] Weiter  [${b}] Zurück  [${y}] Verlauf  ${second}  [${r}] Speichern  [${l}] Laden  [${start}] Menü`;
  }

  function input(kind) {
    if (body.dataset.input !== kind) { body.dataset.input = kind; }
  }

  function poll(now) {
    const pad = Array.from(navigator.getGamepads ? navigator.getGamepads() : []).find((p) => p && p.connected);
    if (pad) {
      const down = pad.buttons.map((b) => b.pressed);
      const x = pad.axes[0] || 0;
      const y = pad.axes[1] || 0;
      down[12] = down[12] || y < -0.5;
      down[13] = down[13] || y > 0.5;
      down[14] = down[14] || x < -0.5;
      down[15] = down[15] || x > 0.5;
      for (const key of Object.keys(actions)) {
        const i = Number(key);
        if (!down[i]) {
          delete held[i];
          delete held.taken[i];
        } else if (held[i] === undefined || (repeating.includes(i) && now >= held[i])) {
          held[i] = now + (held[i] === undefined ? 400 : 150);
          if (body.dataset.input !== 'pad') {
            input('pad');
          }
          hint.textContent = glyphs(pad.id);
          // Ein @Draw-Zeichner kann die Eingabe nehmen (stage2d.js).
          const draw = drawPad[i];
          if (held.taken[i] || (draw && window.kagayakiDraw && window.kagayakiDraw('pad', 0, 0, draw, false))) {
            held.taken[i] = true;
          } else {
            actions[i]();
          }
        }
      }
      const right = pad.axes[3] || 0;
      if (Math.abs(right) > 0.2) { scroll(right * 20); }
    }
    requestAnimationFrame(poll);
  }
  requestAnimationFrame(poll);
  document.addEventListener('keydown', () => input('keyboard'));

  // Touch: Tippen = weiter, Wisch nach oben = Verlauf, langes Drücken = Menü ---------------------------------
  let touch = null;
  let swallowUntil = 0;
  const cancel = () => { if (touch) { clearTimeout(touch.timer); touch = null; } };

  document.addEventListener('pointerdown', (event) => {
    swallowUntil = 0;
    if (event.pointerType === 'mouse') { input('keyboard'); return; }
    input('touch');
    cancel();
    // Beim Laufen gehören die Finger der Bühne (Stick, Wischen, Antippen); 3D hat dort einen Menüknopf.
    if (stage() === 'walk' || event.isPrimary === false || overlay || modal()
        || event.target.closest('button, input, label, nav, .kg-overlay, .kg-screen, .kg-touch')) { return; }
    touch = { id: event.pointerId, x: event.clientX, y: event.clientY };
    touch.timer = setTimeout(() => { touch.done = true; menu(); }, 500);
  });
  document.addEventListener('pointermove', (event) => {
    if (touch && event.pointerId === touch.id && Math.hypot(event.clientX - touch.x, event.clientY - touch.y) > 12) {
      clearTimeout(touch.timer);
    }
  });
  document.addEventListener('pointerup', (event) => {
    if (!touch || event.pointerId !== touch.id) { return; }
    const dx = event.clientX - touch.x;
    const dy = event.clientY - touch.y;
    const done = touch.done;
    cancel();
    if (done) {
      swallowUntil = Date.now() + 400;
    } else if (dy < -60 && -dy > Math.abs(dx)) {
      swallowUntil = Date.now() + 400;
      history();
    } else if (Math.hypot(dx, dy) <= 12) {
      // Sonst träfe der nachgelieferte Klick desselben Tippens eine eben erschienene Auswahl.
      swallowUntil = Date.now() + 400;
      advance();
    }
  });
  document.addEventListener('pointercancel', cancel);
  document.addEventListener('contextmenu', (event) => { if (body.dataset.input === 'touch') { event.preventDefault(); } });
  // Der Klick, den der Browser nach Wisch oder langem Druck nachliefert, darf nichts auslösen.
  document.addEventListener('click', (event) => {
    if (event.isTrusted && Date.now() < swallowUntil) {
      event.stopPropagation();
      event.preventDefault();
    }
  }, true);
})();
