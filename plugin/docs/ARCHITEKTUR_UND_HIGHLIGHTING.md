# Architektur & Highlighting-Tiefe

Ein gutes Sprach-Plugin trennt **schnelle Grund-Tokenisierung**, **inkrementelle Struktur (PSI/CST)**, **kontextsensitive Semantik** und **eingebettete Sub-Sprachen** sauber voneinander. So entsteht weder „Weihnachtsbaum-Chaos“ noch Farb-Ausbluten bei unfertigem Code.

---

## 1. Mehrstufige Analyse-Pipeline (IntelliJ IDEA)

```text
  .vjava Datei
       │
       ▼
  [1] VJavaLexer (JFlex, VJavaLexer.flex)
       │  • Schnelle Grund-Tokens, Einrückungstoleranz
       │  • Zeilenbegrenzte Strings (yypushback bei \n) -> kein Ausbluten!
       │  • Heredocs """…""", Präfix-Strings r"…"/regex"…"/path"…/color"…"
       │  • 1- & 2-zeilige :: Beschreibung @->{ … }<< Java-Blöcke
       ▼
  [2] VJavaPsiParser + VJavaStubTypes + VJavaDeclarationIndex
       │  • Verlustfreier PSI-Baum (Statements, Declarations, String-Literals, JavaBlocks)
       │  • Persistenter Stub-Index (VERSION = 4) für label, screen, transform,
       │    define, default, image, layeredimage, object3d, room3d, def/fn, record, enum, trait, …
       ▼
  [3a] VJavaSemanticAnnotator          [3b] VJavaStringAnnotator          [3c] VJavaJavaInjector
       │  • Kontextuelle Rollen            │  • Nutzt Engine-Parser direkt:   │  • MultiHostInjector
       │  • Gecacht pro PsiFile            │    DialogueMarkupParser          │    für VJavaJavaBlockElement
       │    (CachedValuesManager)          │    DialogueBeatTokenizer         │  • JavaLanguage.INSTANCE
       │  • @deprecated / mutierbar        │    CodexLinkTokenizer, ModalLexer│  • Führende imports + Bindings
```

---

## 2. Fehlertoleranz & Performance

- **Kein Ausbluten bei offenen Strings:** In `VJavaLexer.flex` brechen einzeilige Strings (`"..."` und `'...'`) beim ungeschlossenen Zeilenumbruch per `yypushback(1)` kontrolliert in den `YYINITIAL`-Zustand zurück. Die nächste Zeile wird wieder regulär als `label`, `if`, Kommentar oder Dialog erkannt — statt die gesamte Restdatei grün einzufärben.
- **Abgegrenzte Multi-Line-Konstrukte:**
  - Triple-Quoted-Heredocs (`"""..."""`) sind explizit für mehrzeilige Texte/Shader gedacht.
  - `@->{ ... }<<` ignoriert innere `{}`-Klammern und endet exakt bei `}<<`.
- **Inkrementelles Caching:** `VJavaSemanticAnnotator` berechnet dateiweite Symboltabellen (deklarierte Labels, Charaktere, Images, Screens, Transforms, Konstanten, veränderliche Variablen, Parameter, Typen, `@deprecated`-Markierungen) über IntelliJs `CachedValuesManager` mit `PsiModificationTracker.MODIFICATION_COUNT`. Beim Tippen werden nur geänderte Bereiche neu annotiert.
- **Gemeinsame Engine-Quellen (`engineSources`):** Der Gradle-Build synchronisiert `FileTokenIndex`, die CST-Klassen (`VJavaCstParser`, `VJavaSyntaxTree`, …), die String-/Doc-Parser und `VJavaFormatter`/`FormatterConfig` direkt aus `../src/main/java`. Dadurch weicht die IDE **niemals** von der Runtime oder `vjfmt` ab.

---

## 3. Vollständige Semantik- & Token-Hierarchie

Alle Attribute sind unter *Settings → Editor → Color Scheme → vjava* (`VJavaColorSettingsPage`) konfigurierbar:

### Deklarationen, Symbole & Kontext

| Scope (`TextAttributesKey`) | Bedeutung / Herkunft | Visuelles Signal (Darcula / Dark Slate) |
| :--- | :--- | :--- |
| `VJAVA_LABEL_DECLARATION` | `label <name>:` | Warm-Orange, **Fett** |
| `VJAVA_LABEL_REFERENCE` | Ziel in `jump`, `call`, `->`, `[[label]]` | Warm-Orange |
| `VJAVA_CHARACTER_SPEAKER` | `define e = Character(…)` und Sprecher in Dialogzeilen | Korall-Rosa, **Fett** |
| `VJAVA_IMAGE_TAG` | `image`, `layeredimage`, `object3d`, `room3d`, `show`/`scene`/`spawn3d` | Türkis |
| `VJAVA_SPRITE_ATTRIBUTE` | Attribute nach dem Tag (z. B. `show lena happy`) | Limetten-Grün, *Kursiv* |
| `VJAVA_SCREEN_NAME` | `screen <name>:` und `show/hide/use screen` | Hellblau, **Fett** |
| `VJAVA_TRANSFORM_NAME` | `transform <name>:` und `at <transform>` | Violett |
| `VJAVA_FUNCTION_DECLARATION` | `def`, `fn`, `defmacro`, `macro`, `music_graph`, `dsp_bus`, … | Blau, **Fett** |
| `VJAVA_FUNCTION_CALL` | Funktionsaufrufe inkl. `Jump`, `Call`, `print`, `sqrt`, `await_all` | Hellblau |
| `VJAVA_BUILTIN_TYPE` / `VJAVA_TYPE_NAME` | Eingebaute Typen vs. `record`/`struct`/`enum`/`trait`/`type` | Türkis (Built-ins **Fett**) |
| `VJAVA_PARAMETER` | Parameter in `label`/`screen`/`def`/`fn` | Gold, *Kursiv* |
| `VJAVA_CONSTANT` | `define`, `let` (unveränderlich) | Gedämpftes Eisblau |
| `VJAVA_MUTABLE_VARIABLE` | `default`, `var`, `$` (mutierbarer Zustand) | Orange + **Unterstreichung** |
| `VJAVA_PROPERTY_KEY` | Benannte Argumente/Eigenschaften (`xpos`, `color`, `fov`, `action`, …) | Neutral-Eisblau |
| `VJAVA_ANNOTATION` | `@pure`, `@derive`, `@figure`, `@Rigidbody`, `@tilemap`, … | Gold |
| `VJAVA_DEPRECATED_SYMBOL` | Symbole mit `# @deprecated` / `/// @deprecated` | Grau + **Durchstreichung** |

### Kommentare & Dokumentation

| Scope | Bedeutung |
| :--- | :--- |
| `VJAVA_LINE_COMMENT` | Zeilenkommentare mit `#` oder `//` (*Kursiv*, gedämpft) |
| `VJAVA_DOC_COMMENT` | Dokumentationskommentare beginnend mit `///` |
| `VJAVA_DOC_COMMENT_TAG` | `@param`, `@returns` innerhalb von `///` |
| `VJAVA_DOC_COMMENT_LINK` | `[[label]]`-Querverweise innerhalb von `///` |

### Strings & AST-basiertes Rich-Text-Highlighting (`VJavaStringAnnotator`)

| Scope | Bedeutung | Besonderheit |
| :--- | :--- | :--- |
| `VJAVA_STRING` | String-Literale `"…"`, `'…'`, `"""…"""` | Zeilenbegrenzt für einzeilige Strings |
| `VJAVA_STRING_PREFIX` | `r"…"`, `regex"…"`, `path"…"`, `color"#…"` | `r`/`regex` schalten Dialog-Markup & `[expr]` ab |
| `VJAVA_STRING_ESCAPE` / `VJAVA_INVALID_STRING_ESCAPE` | `\n`, `\t`, `\r`, `\\`, `\"`, `\'`, `\x..`, `\u....`, `[[`, `{{` vs. ungültige Escapes | Ungültige Escapes rot + wellenunterstrichen |
| `VJAVA_INTERPOLATION` | Verschachtelte `[expr]`-Interpolationen (via `ModalLexer`), z. B. `[items[0].name]` | Erkennt innere Strings, Operatoren & Index-Klammern |
| `VJAVA_MARKUP_TAG` / `VJAVA_MARKUP_ATTRIBUTE` | `{b}…{/b}`, `{color=#58a6ff}`, `{cps=30}`, `{wave}`, … (via `DialogueMarkupParser`) | **Fehlermeldung**, wenn ein Tag in Dialog/UI ungeschlossen oder unerwartet geschlossen wird |
| `VJAVA_DIALOGUE_BEAT` | Regie-Cues `[beat 400ms]`, `[breath]`, `[overlap +150ms]`, `[cut]` (via `DialogueBeatTokenizer`) | Eigene Regie-Farbe |
| `VJAVA_CODEX_LINK` | Codex- & Beweis-Links `[[codex:id|Text]]`, `[[ev:id]]` (via `CodexLinkTokenizer`) | Unterstrichenes Türkis |
| `VJAVA_ICU_KEYWORD` | ICU-MessageFormat (`{n, plural, =0 {…} one {…} other {#}}`) | `plural`, `select`, `selectordinal`, Zweige & `#` |
| `VJAVA_HEX_COLOR` | `#RGB`, `#RGBA`, `#RRGGBB`, `#RRGGBBAA` | Zusätzlicher Inline-Farb-Swatch via `VJavaColorProvider` |

---

## 4. Eingebettete Java-21-Blöcke (`VJavaJavaInjector`)

Blöcke der Form `@->{ … }<<` (optional mit 1- oder 2-zeiligem `:: Beschreibung`-Präfix) werden über `VJavaJavaBlockElement` (`PsiLanguageInjectionHost`) als **vollständiger, zusammenhängender Java-21-Block** (`JavaLanguage.INSTANCE`) injiziert:

- **Führende `import ...;`-Anweisungen:** Werden automatisch erkannt und vor den synthetischen Wrapper-Klassenkopf geschoben, sodass beliebige Java-Imports im Block funktionieren.
- **Klassen-/Member- vs. Statement-Blöcke:** Deklarationen (`class`, `interface`, `enum`, `record`, `public`/`static` Member) werden auf Klassenebene injiziert; imperativer Code läuft innerhalb eines Methodenrumpfes (`void __vjavaRun() throws Exception`).
- **Automatische KAGAYAKI-Bindings:** Im Block stehen `state` (`StateStore`), `persistent` (`PersistentAccess`), `engine` (`EngineAPI`) und `scene` (`SceneController`) direkt mit Auto-Completion und Typprüfung zur Verfügung — entweder über den Projekt-Klassenpfad (`de.swfdtf.*`) oder über eingebaute typsichere Fallback-Interfaces außerhalb von Java-Projekten.

---

## 5. Ergonomie & WCAG 2.2 AA Barrierefreiheit

- **Kontrast >= 4,5:1:** Sowohl `VJavaDefault.xml` (Light) als auch `VJavaDarcula.xml` (Dark) sowie die VS-Code-Themes `KAGAYAKI Dark Slate` und `KAGAYAKI Light` halten WCAG-2.2-AA-Kontrastwerte ein.
- **Keine reine Rot-Grün-Codierung:** Kritische semantische Unterschiede tragen **nicht-farbliche Zusatzsignale**:
  - `VJAVA_MUTABLE_VARIABLE`: unterstrichen (`EFFECT_TYPE="1"`)
  - `VJAVA_DEPRECATED_SYMBOL`: durchgestrichen (`EFFECT_TYPE="3"`)
  - `VJAVA_INVALID_STRING_ESCAPE`: fett + gewellt unterstrichen (`EFFECT_TYPE="2"`)
  - `VJAVA_KEYWORD` / `VJAVA_LABEL_DECLARATION` / `VJAVA_CHARACTER_SPEAKER`: fett; Kommentare & Parameter: kursiv.
- **Zurückhaltende Hierarchie:** Interpunktion und unveränderliche Variablen bleiben bewusst ruhig, damit Dialogtext, Labels, Sprecher und Kontrollfluss sofort herausstechen.
