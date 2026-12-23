// Verbindet Editoren der Seite mit dem WebAssembly-Modul (window.kagayaki).
(function () {
  const encode = text => btoa(String.fromCharCode(...new TextEncoder().encode(text)))
    .replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');
  const decode = code => new TextDecoder().decode(
    Uint8Array.from(atob(code.replace(/-/g, '+').replace(/_/g, '/')), c => c.charCodeAt(0)));

  function setup() {
    document.querySelectorAll('[data-example]').forEach(block => {
      const source = block.querySelector('textarea');
      const diagnostics = block.querySelector('.diagnostics');
      const output = block.querySelector('.output');
      const run = () => {
        diagnostics.textContent = window.kagayaki.lint(source.value) || 'Keine Befunde';
        output.textContent = window.kagayaki.run(source.value);
        block.dataset.done = 'true';
      };
      block.querySelector('.run').addEventListener('click', run);
      block.querySelector('.run').disabled = false;
      const share = block.querySelector('.share');
      if (share) {
        share.disabled = false;
        share.addEventListener('click', () => {
          location.hash = 'code=' + encode(source.value);
          block.querySelector('.link').value = location.href;
        });
        if (location.hash.startsWith('#code=')) {
          source.value = decode(location.hash.slice(6));
          run();
        }
      }
    });
    document.body.dataset.ready = 'true';
  }

  window.addEventListener('kagayaki-ready', setup);
  if (window.TeaVM) {
    TeaVM.wasmGC.load('playground/playground.wasm').then(teavm => teavm.exports.main([]))
      .catch(error => { document.body.dataset.error = String(error); });
  } else {
    document.getElementById('missing').hidden = false;
  }
})();
