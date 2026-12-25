# Website

Startseite und Doku-Portal von KAGAYAKI, gebaut mit [Astro Starlight](https://starlight.astro.build/). Die Inhalte kommen direkt aus [`docs/`](../docs/README.md). Ändere Texte dort, nicht hier.

## Lokal starten

Du brauchst Node.js ab Version 22.23.4.

```bash
cd website
npm ci
npm run dev        # http://localhost:4321/KAGAYAKI/
```

Nach einer Änderung in `docs/` übernimmt `npm run sync` den neuen Stand, während der Server weiterläuft. Die Suche gibt es nur im fertigen Build.

## Bauen und prüfen

```bash
npm run build      # schreibt dist/ und prüft alle internen Links und Anker
npm run preview    # zeigt dist/ an
```

Jeder Push auf `main` veröffentlicht die Seite über [`static.yml`](../.github/workflows/static.yml) auf GitHub Pages.

## Aufbau

| Pfad | Inhalt |
| :--- | :--- |
| `astro.config.mjs` | Seitenleiste, Farbthemen und vJava-Grammatik aus `editors/highlighting/` |
| `scripts/sync-docs.mjs` | übernimmt `docs/`, schreibt Links um und leitet alte Adressen weiter |
| `scripts/check-links.mjs` | prüft Links, Bilder und Anker in `dist/` |
| `src/components/Landing.astro` | Startseite auf Deutsch und Englisch, Texte und Vorlagen in `src/lib/landing.ts` |
| `src/lib/nav.ts` | obere Navigation und Versionsauswahl |
| `src/assets/shots/` | Bildschirmfotos der Beispielspiele `2d-dem` und `3d-dem` und des Studios |
| `src/assets/templates/` | Vorschaubilder der zehn Vorlagen, zusammengesetzt aus ihren eigenen Bildern |

## In `docs/` schreiben

- Eine neue Seite braucht genau eine Überschrift mit `#`. Trage sie in `astro.config.mjs` in die Seitenleiste ein.
- Hinweiskästen schreibst du wie auf GitHub: `> [!NOTE]`, `> [!TIP]`, `> [!IMPORTANT]`, `> [!WARNING]`, `> [!CAUTION]`.
- Codebeispiele zum Umschalten stehen zwischen `<!-- tabs -->` und `<!-- /tabs -->`, jedes nach einer Zeile mit fettem Namen, zum Beispiel `**Windows**`.
- Diagramme schreibst du als Codeblock mit der Sprache `mermaid`.
- Neue Version: Nummer in `src/lib/nav.ts` und in `src/lib/landing.ts` anpassen.
