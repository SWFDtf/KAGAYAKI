document.querySelectorAll('tab-set').forEach((set) => {
  const tabs = [...set.querySelectorAll<HTMLButtonElement>('[role=tab]')];
  const select = (index: number, focus = false) => {
    tabs.forEach((tab, i) => {
      tab.setAttribute('aria-selected', String(i === index));
      tab.tabIndex = i === index ? 0 : -1;
      set.querySelector<HTMLElement>(`[data-panel="${tab.dataset.value}"]`)!.hidden = i !== index;
    });
    if (focus) tabs[index].focus();
  };
  tabs.forEach((tab, i) => {
    tab.addEventListener('click', () => select(i));
    tab.addEventListener('keydown', (event) => {
      const step = { ArrowRight: 1, ArrowLeft: -1 }[event.key];
      if (step) select((i + step + tabs.length) % tabs.length, true);
    });
  });
});

document.querySelectorAll('quick-start').forEach((box) => {
  const buttons = [...box.querySelectorAll<HTMLButtonElement>('button[data-tool], button[data-os]')];
  let tool = 'Gradle';
  let os = /Win/.test(navigator.userAgent) ? 'Windows' : /Mac/.test(navigator.userAgent) ? 'macOS' : 'Linux';
  const show = () => {
    buttons.forEach((b) => b.setAttribute('aria-pressed', String(b.dataset.tool === tool || b.dataset.os === os)));
    box.querySelectorAll<HTMLElement>('[data-files]').forEach((e) => (e.hidden = e.dataset.files !== tool));
    box.querySelectorAll<HTMLElement>('[data-commands]').forEach((e) => (e.hidden = e.dataset.commands !== `${tool}-${os}`));
  };
  buttons.forEach((b) =>
    b.addEventListener('click', () => {
      tool = b.dataset.tool ?? tool;
      os = b.dataset.os ?? os;
      show();
    }),
  );
  show();
});

document.querySelectorAll<HTMLButtonElement>('button[data-copy]').forEach((button) => {
  const label = button.querySelector('code')!;
  const name = label.textContent;
  button.addEventListener('click', async () => {
    await navigator.clipboard.writeText(button.dataset.copy!);
    label.textContent = button.dataset.done!;
    setTimeout(() => (label.textContent = name), 1500);
  });
});

export {};
