# Source-Set `web` (#5435)

Browser-Code (TeaVM 0.17.0, JSO), Build-Werkzeug und Playwright-Tests. Nicht im Fat-JAR, nicht in `check`.

## Eigene TeaVM-Testseite bauen (für andere Web-Agenten)

1. Klasse mit `public static void main(String[] args)` unter `src/web/java/de/swfdtf/web/<thema>/`.
2. Im Test (ebenfalls `src/web/java`, Name `*Test`):

```java
Path dir = WebPages.workDir("mein-thema");                 // build/web/mein-thema
TeaVmWebBuilder.build(MeinMain.class, dir, "app");         // app.wasm + app.wasm-runtime.js
WebPages.writeIndex(dir, "app", "Mein Thema");             // index.html, lädt und startet main()
try (WebTestServer server = new WebTestServer(dir)) {      // nur 127.0.0.1, Port frei gewählt
    BrowserHarness.forEachEngine((engine, page) -> {       // Chromium, Firefox, WebKit
        page.navigate(server.url("index.html"));
        ...
    });
}
```

`BrowserHarness` sammelt Konsolenfehler und lässt den Test bei `pageerror` scheitern.
`build.gradle` gehört Agent A; wer einen weiteren Build-Schritt braucht, meldet ihn im Bericht.

## Läufe

- `./gradlew webBuild` baut demo-vn nach `build/web/demo-vn/`.
- `./gradlew webTest` baut und testet (`--tests '...'` zum Filtern). Auf CI übersprungen; kein Browser-Download.

## Keep-Regeln, API-Gate, Größenbericht (#5469, #5509, #5546, #5547)

- `TeaVmWebBuilder.build(main, dir, name, reflect, preserve)`: Klassen für Reflexion bzw. ganz erhalten.
- `webBuild` prüft zuerst Quellen und `plugins/*.jar` auf verbotene APIs; `-PwebProject=<Ordner>` baut ein anderes Projekt.
- Größenbericht mit Treemap: `build/web/demo-vn-work/size-report.html`.
