/** Baut aus aufeinanderfolgenden Codebeispielen einen Umschalter. Ohne JavaScript stehen sie untereinander. */
document.querySelectorAll<HTMLElement>('.code-tabs').forEach((box, n) => {
  const panels = [...box.querySelectorAll<HTMLElement>(':scope > .code-tab')];
  const list = document.createElement('div');
  list.setAttribute('role', 'tablist');
  const buttons = panels.map((panel, i) => {
    const button = document.createElement('button');
    button.type = 'button';
    button.id = `tab-${n}-${i}`;
    button.textContent = panel.dataset.label ?? '';
    button.setAttribute('role', 'tab');
    button.setAttribute('aria-controls', `panel-${n}-${i}`);
    panel.id = `panel-${n}-${i}`;
    panel.setAttribute('role', 'tabpanel');
    panel.setAttribute('aria-labelledby', button.id);
    list.append(button);
    return button;
  });
  const select = (index: number, focus = false) => {
    buttons.forEach((button, i) => {
      button.setAttribute('aria-selected', String(i === index));
      button.tabIndex = i === index ? 0 : -1;
      panels[i].hidden = i !== index;
    });
    if (focus) buttons[index].focus();
  };
  buttons.forEach((button, i) => {
    button.addEventListener('click', () => select(i));
    button.addEventListener('keydown', (event) => {
      const step = { ArrowRight: 1, ArrowLeft: -1 }[event.key];
      if (step) select((i + step + buttons.length) % buttons.length, true);
    });
  });
  box.prepend(list);
  box.classList.add('ready');
  const windows = panels.findIndex((p) => /Windows/.test(p.dataset.label ?? ''));
  select(/Win/.test(navigator.userAgent) && windows >= 0 ? windows : 0);
});

/** Zeichnet Diagramme erst, wenn die Seite welche enthält, und neu, wenn das Design wechselt. */
const diagrams = [...document.querySelectorAll<HTMLElement>('pre.mermaid')];
if (diagrams.length) {
  const sources = diagrams.map((d) => d.textContent ?? '');
  const { default: mermaid } = await import('mermaid');
  const draw = async () => {
    const dark = document.documentElement.dataset.theme !== 'light';
    mermaid.initialize({ startOnLoad: false, theme: dark ? 'dark' : 'neutral', fontFamily: 'system-ui, sans-serif' });
    for (const [i, diagram] of diagrams.entries()) {
      try {
        diagram.innerHTML = (await mermaid.render(`diagramm-${i}`, sources[i])).svg;
        diagram.classList.add('drawn');
      } catch (error) {
        diagram.textContent = sources[i];
        console.error('Diagramm nicht darstellbar', error);
      }
    }
  };
  await draw();
  new MutationObserver(draw).observe(document.documentElement, { attributeFilter: ['data-theme'] });
}

export {};
