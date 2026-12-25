// Web-App des Web-Builds: Vorladen der Textdateien vor dem Spielstart und Service Worker (offline, installierbar).
// window.kagayakiPreload[url] enthält danach jede Textdatei, die das Spiel synchron lädt (DemoVnMain#fetch).
// Der Service Worker läuft nur in sicheren Kontexten (HTTPS oder localhost); ohne ihn bleibt die Seite online.
(function () {
  'use strict';
  const files = window.kagayakiPreload = {};
  const text = (url) => fetch(url).then((r) => {
    if (!r.ok) { throw new Error(url + ': HTTP ' + r.status); }
    return r.text();
  });
  window.kagayakiReady = text('game/files.txt')
    .then((list) => {
      const names = list.split('\n').map((n) => n.trim()).filter((n) => n).map((n) => 'game/' + n);
      return Promise.all(['game/files.txt', 'game/audio.txt', 'game/images.txt'].concat(names).map((url) =>
        text(url).then((body) => { files[url] = body; })));
    })
    .catch((error) => console.warn('Vorladen fehlgeschlagen: ' + error));
  if (!('serviceWorker' in navigator) || !window.isSecureContext) { return; }
  navigator.serviceWorker.register('sw.js', { scope: './' })
    .catch((error) => console.warn('Service Worker nicht registriert: ' + error));
})();
