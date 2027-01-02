# Diagnosen und Lint-Regeln

Der Linter prüft dein Projekt, ohne es zu starten. Diese Seite erklärt jeden Code, den er und die Werkzeuge daneben melden, dazu Laufzeitfehler und Exitcodes. Die Texte aller Parser-, Compiler- und Laufzeitfehler stehen in [Parser-, Compiler- und Laufzeitmeldungen](diagnostics-parser-errors.md).

## Projekt prüfen

```bash
java -cp kagayaki-all.jar de.swfdtf.tools.StudioCliRunner lint meinspiel
java -cp kagayaki-all.jar de.swfdtf.tools.StudioCliRunner --explain VJ0001
java -cp kagayaki-all.jar de.swfdtf.tools.StudioCliRunner --list
```

- `lint` prüft den Projektordner und schreibt am Ende `Lint result: errors=<Zahl>, warnings=<Zahl>`.
- Einzelne Befunde erscheinen nur, wenn mindestens ein Fehler dabei ist. Gibt es nur Warnungen, siehst du auf der Kommandozeile nur ihre Anzahl. Studio zeigt alle Befunde.
- `--explain` erklärt einen Code. Du gibst die VJ-Nummer oder den Lint-Code an. Die Regel-ID mit Bindestrichen kennt der Befehl nicht.
- `--list` zeigt alle VJ-Codes.

Eine Befundzeile sieht so aus:

```text
[ERROR] MISSING_JUMP_TARGET (main.vjava:12): Jump target label 'ende' is not defined.
```

Wie du Linter und Editor einrichtest, steht in [Werkzeuge und Linting einrichten](../how-to/setup-tooling-and-linting.md).

## Schweregrade

| Schweregrad | Im Code | Wirkung |
| :--- | :--- | :--- |
| Fehler | `ERROR` | `lint` endet mit Exitcode `1`. Der Export bricht ab. |
| Warnung | `WARNING` | Der Befund wird gezählt, stoppt aber nichts. |
| Hinweis | `INFO` | Der Befund ist eine Empfehlung und wird in der Ausgabe von `lint` nicht mitgezählt. |

## Drei Namen für eine Regel

| Name | Beispiel | Wo du ihn siehst |
| :--- | :--- | :--- |
| Lint-Code | `MISSING_JUMP_TARGET` | Ausgabe von `lint`, Studio, `.vjavalint.json` |
| VJ-Nummer | `VJ0024` | `--list`, `--explain`, SARIF-Berichte, `vjlint:allow` |
| Regel-ID | `missing-jump-target` | SARIF-Berichte, GitHub-Annotationen, `.vjavalint.toml`, `vjlint:allow` |

Die Regel-ID ist der Lint-Code in Kleinbuchstaben mit Bindestrichen. `UNUSED_CHARACTER` und `UNUSED_VARIABLE` teilen sich die Regel-ID `unused`.

## Übersicht der VJ-Codes

| Code | Lint-Code | Schweregrad | Bedeutung |
| :--- | :--- | :--- | :--- |
| [`VJ0001`](#vj0001-blockierender-aufruf-im-java-block) | `BLOCKING_CALL_IN_JAVA_BLOCK` | Warnung | Blockierender Aufruf im Java-Block |
| [`VJ0002`](#vj0002-groß-kleinschreibung-kollidiert) | `CASE_COLLISION` | Warnung | Groß-/Kleinschreibung kollidiert |
| [`VJ0003`](#vj0003-veraltetes-label-ziel) | `DEPRECATED_LABEL_TARGET` | Hinweis | Veraltetes Label-Ziel |
| [`VJ0004`](#vj0004-doppelter-kollisionsauslöser) | `DUPLICATE_COLLISION_TRIGGER` | Warnung | Doppelter Kollisionsauslöser |
| [`VJ0005`](#vj0005-doppelte-definition) | `DUPLICATE_DEFINITION` | Warnung | Doppelte Definition |
| [`VJ0006`](#vj0006-doppelter-match-fall) | `DUPLICATE_MATCH_CASE` | Fehler | Doppelter match-Fall |
| [`VJ0007`](#vj0007-mesh-mit-sehr-vielen-vertices) | `HIGH_POLY_MESH` | Warnung | Mesh mit sehr vielen Vertices |
| [`VJ0008`](#vj0008-icu-argumente-passen-nicht-zum-schema) | `ICU_SCHEMA_MISMATCH` | Fehler | ICU-Argumente passen nicht zum Schema |
| [`VJ0009`](#vj0009-icu-syntaxfehler) | `ICU_SYNTAX_ERROR` | Fehler | ICU-Syntaxfehler |
| [`VJ0010`](#vj0010-übersetzung-unvollständig) | `INCOMPLETE_TRANSLATION_COVERAGE` | Fehler | Übersetzung unvollständig |
| [`VJ0011`](#vj0011-ungültige-bewegungsdauer) | `INVALID_MOVE_DURATION` | Warnung | Ungültige Bewegungsdauer |
| [`VJ0012`](#vj0012-ungültige-physik-konfiguration) | `INVALID_PHYSICS_CONFIG` | Warnung | Ungültige Physik-Konfiguration |
| [`VJ0013`](#vj0013-ungültige-wasd-grenzen) | `INVALID_WASD_BOUNDS` | Warnung | Ungültige WASD-Grenzen |
| [`VJ0014`](#vj0014-ungültige-wasd-geschwindigkeit) | `INVALID_WASD_SPEED` | Warnung | Ungültige WASD-Geschwindigkeit |
| [`VJ0015`](#vj0015-java-block-lässt-sich-nicht-kompilieren) | `JAVA_COMPILE_ERROR` | Fehler | Java-Block lässt sich nicht kompilieren |
| [`VJ0016`](#vj0016-match-ohne-standardfall) | `MATCH_MISSING_DEFAULT` | Warnung | match ohne Standardfall |
| [`VJ0017`](#vj0017-asset-fehlt) | `MISSING_ASSET` | Fehler | Asset fehlt |
| [`VJ0018`](#vj0018-call-ziel-fehlt) | `MISSING_CALL_TARGET` | Fehler | call-Ziel fehlt |
| [`VJ0019`](#vj0019-on_collide-ziel-fehlt) | `MISSING_COLLIDE_TARGET` | Fehler | on_collide-Ziel fehlt |
| [`VJ0020`](#vj0020-cutscene-ziel-fehlt) | `MISSING_CUTSCENE_TARGET` | Fehler | Cutscene-Ziel fehlt |
| [`VJ0021`](#vj0021-einstiegslabel-fehlt) | `MISSING_ENTRY_LABEL` | Fehler | Einstiegslabel fehlt |
| [`VJ0022`](#vj0022-event-ziel-fehlt) | `MISSING_EVENT_TARGET` | Fehler | Event-Ziel fehlt |
| [`VJ0023`](#vj0023-interaktionsziel-fehlt) | `MISSING_INTERACT_TARGET` | Fehler | Interaktionsziel fehlt |
| [`VJ0024`](#vj0024-jump-ziel-fehlt) | `MISSING_JUMP_TARGET` | Fehler | jump-Ziel fehlt |
| [`VJ0025`](#vj0025-menu-ziel-fehlt) | `MISSING_MENU_TARGET` | Fehler | menu-Ziel fehlt |
| [`VJ0026`](#vj0026-overlap-ziel-fehlt) | `MISSING_OVERLAP_TARGET` | Fehler | overlap-Ziel fehlt |
| [`VJ0027`](#vj0027-timeout-ziel-fehlt) | `MISSING_TIMEOUT_TARGET` | Fehler | Timeout-Ziel fehlt |
| [`VJ0028`](#vj0028-timer-ziel-fehlt) | `MISSING_TIMER_TARGET` | Fehler | Timer-Ziel fehlt |
| [`VJ0029`](#vj0029-trigger-ziel-fehlt) | `MISSING_TRIGGER_TARGET` | Fehler | Trigger-Ziel fehlt |
| [`VJ0030`](#vj0030-tween-endziel-fehlt) | `MISSING_TWEEN_END_TARGET` | Fehler | Tween-Endziel fehlt |
| [`VJ0031`](#vj0031-negative-fade-dauer) | `NEGATIVE_FADE_DURATION` | Fehler | Negative Fade-Dauer |
| [`VJ0032`](#vj0032-syntaxfehler) | `PARSE_ERROR` | Fehler | Syntaxfehler |
| [`VJ0033`](#vj0033-projektdatei-nicht-lesbar) | `PROJECT_IO_ERROR` | Fehler | Projektdatei nicht lesbar |
| [`VJ0034`](#vj0034-projekt-nicht-gefunden) | `PROJECT_NOT_FOUND` | Fehler | Projekt nicht gefunden |
| [`VJ0035`](#vj0035-platzhalter-stimmen-nicht-überein) | `TRANSLATION_PLACEHOLDER_MISMATCH` | Warnung | Platzhalter stimmen nicht überein |
| [`VJ0036`](#vj0036-typfehler) | `TYPE_MISMATCH` | Fehler | Typfehler |
| [`VJ0037`](#vj0037-unbekannter-sprecher) | `UNDEFINED_SPEAKER` | Warnung | Unbekannter Sprecher |
| [`VJ0038`](#vj0038-unbekannte-easing-kurve) | `UNKNOWN_EASING` | Warnung | Unbekannte Easing-Kurve |
| [`VJ0039`](#vj0039-unbekannte-transformation) | `UNKNOWN_TRANSFORM` | Warnung | Unbekannte Transformation |
| [`VJ0040`](#vj0040-label-nicht-erreichbar) | `UNREACHABLE_LABEL` | Warnung | Label nicht erreichbar |
| [`VJ0041`](#vj0041-nicht-unterstütztes-audioformat) | `UNSUPPORTED_AUDIO_FORMAT` | Fehler | Nicht unterstütztes Audioformat |
| [`VJ0042`](#vj0042-ungenutzter-charakter) | `UNUSED_CHARACTER` | Hinweis | Ungenutzter Charakter |
| [`VJ0043`](#vj0043-ungenutzte-variable) | `UNUSED_VARIABLE` | Hinweis | Ungenutzte Variable |
| [`VJ0044`](#vj0044-ungültige-ui-bindung) | `VJ-UI-101` | Fehler | Ungültige UI-Bindung |
| [`VJ0045`](#vj0045-ungültige-responsive-abfrage) | `VJ-UI-102` | Fehler | Ungültige Responsive-Abfrage |
| [`VJ0046`](#vj0046-zyklus-im-audio-graphen) | `AUDIO_GRAPH_CYCLE` | Fehler | Zyklus im Audio-Graphen |
| [`VJ0047`](#vj0047-stems-mit-unterschiedlicher-länge) | `STEM_DURATION_MISMATCH` | Fehler | Stems mit unterschiedlicher Länge |
| [`VJ0048`](#vj0048-stems-mit-unterschiedlicher-abtastrate) | `STEM_SAMPLE_RATE_MISMATCH` | Fehler | Stems mit unterschiedlicher Abtastrate |
| [`VJ0049`](#vj0049-stem-datei-fehlt) | `MISSING_STEM_FILE` | Fehler | Stem-Datei fehlt |
| [`VJ0050`](#vj0050-musikzustand-nicht-erreichbar) | `UNREACHABLE_MUSIC_STATE` | Warnung | Musikzustand nicht erreichbar |
| [`VJ0051`](#vj0051-untertitel-zu-schnell) | `SUBTITLE_CPS_EXCEEDED` | Warnung | Untertitel zu schnell |
| [`VJ0052`](#vj0052-audio-snapshot-nicht-deklariert) | `UNKNOWN_AUDIO_SNAPSHOT` | Fehler | Audio-Snapshot nicht deklariert |
| [`VJ0053`](#vj0053-akustik-material-unbekannt) | `UNKNOWN_ACOUSTIC_MATERIAL` | Fehler | Akustik-Material unbekannt |
| [`VJ0054`](#vj0054-sound-modifikator-außerhalb-des-bereichs) | `INVALID_SOUND_MODIFIER` | Fehler | Sound-Modifikator außerhalb des Bereichs |
| [`VJ0055`](#vj0055-asset-überschreitet-budget) | `ASSET_BUDGET_EXCEEDED` | Warnung | Asset überschreitet Budget |

## VJ-Codes im Detail

### `VJ0001` Blockierender Aufruf im Java-Block

| Lint-Code | Regel-ID | Schweregrad | Auto-Fix |
| :--- | :--- | :--- | :--- |
| `BLOCKING_CALL_IN_JAVA_BLOCK` | `blocking-call-in-java-block` | Warnung (`WARNING`) | Nein. |

Ein Java-Block enthält den Text `Thread.sleep(`. Der Spielthread steht dann still, und das Bild friert ein. Andere blockierende Aufrufe erkennt der Linter nicht.

Meldung: `Blocking call 'Thread.sleep(...)' in Java block stalls the render thread; prefer DSL 'pause <sec>'.`

Falsch:

```text
label start:
    @->{
        Thread.sleep(2000);
    }<<
    return
```

Richtig: Warte im Skript mit `pause`.

```vjava
label start:
    pause 2.0
    return
```

### `VJ0002` Groß-/Kleinschreibung kollidiert

| Lint-Code | Regel-ID | Schweregrad | Auto-Fix |
| :--- | :--- | :--- | :--- |
| `CASE_COLLISION` | `case-collision` | Warnung (`WARNING`) | Nein. |

Zwei Dateien unterscheiden sich nur in Groß- und Kleinschreibung. Unter Windows und macOS sind sie dieselbe Datei. Eine Datei überschreibt dann die andere.

Falsch:

```text
assets/images/Hero.png
assets/images/hero.png
```

Richtig: Benenne eine der beiden Dateien um.

```text
assets/images/hero.png
assets/images/hero_alt.png
```

### `VJ0003` Veraltetes Label-Ziel

| Lint-Code | Regel-ID | Schweregrad | Auto-Fix |
| :--- | :--- | :--- | :--- |
| `DEPRECATED_LABEL_TARGET` | `deprecated-label-target` | Hinweis (`INFO`) | Nein. |

`jump` oder `call` springt zu einem Label, über dem ein Kommentar mit `@deprecated` steht. Der Kommentar muss in der Zeile direkt über dem Label stehen.

Meldung: `Target label '<Label>' is marked @deprecated (<Kommentar>).`

Falsch:

```text
label start:
    jump alt

# @deprecated nutze stattdessen neu
label alt:
    return
```

Richtig: Springe zum neuen Label.

```vjava
label start:
    jump neu

label neu:
    return
```

### `VJ0004` Doppelter Kollisionsauslöser

| Lint-Code | Regel-ID | Schweregrad | Auto-Fix |
| :--- | :--- | :--- | :--- |
| `DUPLICATE_COLLISION_TRIGGER` | `duplicate-collision-trigger` | Warnung (`WARNING`) | Nein. |

Dasselbe Label enthält zwei `on_collide`-Zeilen für dasselbe Paar. Die Reihenfolge der beiden Tags spielt keine Rolle.

Meldung: `Duplicate on_collide trigger for sprite pair '<Tag>' / '<Tag>' (first declared at line <Zeile>, duplicated at line <Zeile>).`

Falsch:

```text
label start:
    on_collide hero coin jump treffer
    on_collide coin hero jump treffer
    return

label treffer:
    return
```

Richtig: Behalte eine Zeile pro Paar.

```vjava
label start:
    on_collide hero coin jump treffer
    return

label treffer:
    return
```

### `VJ0005` Doppelte Definition

| Lint-Code | Regel-ID | Schweregrad | Auto-Fix |
| :--- | :--- | :--- | :--- |
| `DUPLICATE_DEFINITION` | `duplicate-definition` | Warnung (`WARNING`) | Nein. |

Ein Name ist zweimal vergeben. Geprüft werden `Character`, `image`, `layeredimage`, `transform`, `label`, `screen`, `object3d` und `room3d`. Die spätere Definition gilt. Doppelte `default`-Variablen meldet der Linter nicht.

Meldung: `Duplicate <Art> '<Name>' at <Datei>:<Zeile> overrides previous definition at <Datei>:<Zeile>`

Falsch:

```text
label start:
    jump haus

label haus:
    return

label haus:
    return
```

Richtig: Benenne eine Definition um oder lösche sie.

```vjava
label start:
    jump haus

label haus:
    jump haus_innen

label haus_innen:
    return
```

### `VJ0006` Doppelter match-Fall

| Lint-Code | Regel-ID | Schweregrad | Auto-Fix |
| :--- | :--- | :--- | :--- |
| `DUPLICATE_MATCH_CASE` | `duplicate-match-case` | Fehler (`ERROR`) | Nein. |

Ein `match`-Block enthält denselben Fall zweimal. Der zweite Fall läuft nie.

Meldung: `Duplicate match case pattern '<Muster>'.`

Falsch:

```text
default wert = 1
label start:
    match wert:
        case 1:
            "Eins"
        case 1:
            "Noch einmal eins"
        default:
            "Etwas anderes"
    return
```

Richtig: Ändere oder lösche den zweiten Fall.

```vjava
default wert = 1
label start:
    match wert:
        case 1:
            "Eins"
        case 2:
            "Zwei"
        default:
            "Etwas anderes"
    return
```

### `VJ0007` Mesh mit sehr vielen Vertices

| Lint-Code | Regel-ID | Schweregrad | Auto-Fix |
| :--- | :--- | :--- | :--- |
| `HIGH_POLY_MESH` | `high-poly-mesh` | Warnung (`WARNING`) | Nein. |

Ein 3D-Modell hat mehr als 100000 Eckpunkte (Vertices). Das kostet Bildrate. Geprüft werden `.obj` und `.glb`.

Meldung: `3D mesh '<Pfad>' has <Anzahl> vertices (exceeds 100000).`

Falsch:

```text
object3d fels:
    mesh "assets/models/fels.obj"
label start:
    spawn3d fels at 0 0 0
    return
```

Richtig: Vereinfache das Modell in deinem 3D-Programm.

<!-- verify: skip braucht ein 3D-Modell -->
```vjava
object3d fels:
    mesh "assets/models/fels_klein.obj"
label start:
    spawn3d fels at 0 0 0
    return
```

### `VJ0008` ICU-Argumente passen nicht zum Schema

| Lint-Code | Regel-ID | Schweregrad | Auto-Fix |
| :--- | :--- | :--- | :--- |
| `ICU_SCHEMA_MISMATCH` | `icu-schema-mismatch` | Fehler (`ERROR`) | Nein. |

Ein Text im ICU-Format (Regeln für Mehrzahl und Auswahl) passt nicht zu deinen Variablen. Entweder fehlt der Fall `other`, die Variable ist nicht angelegt, sie hat den falschen Typ, oder ein Argument wird mit zwei Typen genutzt.

Meldung: `ICU argument '<Name>' (<Art>): <Ursache>`

Falsch:

```text
default anzahl = 2
label start:
    "{anzahl, plural, one {# Apfel}}"
    return
```

Richtig: Ergänze `other` und lege die Variable mit passendem Typ an.

```vjava
default anzahl = 2
label start:
    "{anzahl, plural, one {# Apfel} other {# Äpfel}}"
    return
```

### `VJ0009` ICU-Syntaxfehler

| Lint-Code | Regel-ID | Schweregrad | Auto-Fix |
| :--- | :--- | :--- | :--- |
| `ICU_SYNTAX_ERROR` | `icu-syntax-error` | Fehler (`ERROR`) | Nein. |

Ein Text im ICU-Format ist falsch geschrieben. Hier ist `viele` keine erlaubte Pluralform.

Meldung: `Invalid ICU message '<Text>': <Ursache>`

Falsch:

```text
default anzahl = 2
label start:
    "{anzahl, plural, viele {# Äpfel} other {# Äpfel}}"
    return
```

Richtig: Prüfe Klammern und Schlüsselwörter.

```vjava
default anzahl = 2
label start:
    "{anzahl, plural, one {# Apfel} other {# Äpfel}}"
    return
```

### `VJ0010` Übersetzung unvollständig

| Lint-Code | Regel-ID | Schweregrad | Auto-Fix |
| :--- | :--- | :--- | :--- |
| `INCOMPLETE_TRANSLATION_COVERAGE` | `incomplete-translation-coverage` | Fehler (`ERROR`) | Nein. |

Einer Sprache fehlen übersetzte Zeilen. Diese Regel läuft nur im strengen Modus der Java-API: `VJavaLinter.lint(projekt, true)`. Der Befehl `lint` prüft sie nicht.

Meldung: `Language '<Sprache>' has incomplete translation coverage: <Anzahl>/<Anzahl> (<Prozent>).`

Falsch:

```text
label start:
    "Hallo."
    "Bis bald."
    return

translate english strings:
    old "Hallo."
    new "Hello."
```

Richtig: Übersetze die fehlenden Zeilen.

```vjava
label start:
    "Hallo."
    "Bis bald."
    return

translate english strings:
    old "Hallo."
    new "Hello."
    old "Bis bald."
    new "See you."
```

### `VJ0011` Ungültige Bewegungsdauer

| Lint-Code | Regel-ID | Schweregrad | Auto-Fix |
| :--- | :--- | :--- | :--- |
| `INVALID_MOVE_DURATION` | `invalid-move-duration` | Warnung (`WARNING`) | Nein. |

Die Dauer von `move`, `move_by`, `move_path`, `rotate` oder `scale` ist negativ. Die Dauer 0 ist erlaubt und wird nicht gemeldet.

Meldung: `Negative move duration <Zahl> for sprite '<Tag>'.`

Falsch:

```text
label start:
    move hero 300 200 duration -1
    return
```

Richtig: Nutze 0 oder eine positive Zahl.

```vjava
label start:
    move hero 300 200 duration 0.5
    return
```

### `VJ0012` Ungültige Physik-Konfiguration

| Lint-Code | Regel-ID | Schweregrad | Auto-Fix |
| :--- | :--- | :--- | :--- |
| `INVALID_PHYSICS_CONFIG` | `invalid-physics-config` | Warnung (`WARNING`) | Nein. |

`gravity` oder `jump_force` in `physics_init` ist negativ.

Meldung: `Physics gravity and jump_force must be >= 0 for sprite '<Tag>'.`

Falsch:

```text
label start:
    physics_init hero gravity -900
    return
```

Richtig: Nutze Werte ab 0.

```vjava
label start:
    physics_init hero gravity 900 jump_force 450
    return
```

### `VJ0013` Ungültige WASD-Grenzen

| Lint-Code | Regel-ID | Schweregrad | Auto-Fix |
| :--- | :--- | :--- | :--- |
| `INVALID_WASD_BOUNDS` | `invalid-wasd-bounds` | Warnung (`WARNING`) | Nein. |

Bei `bounds` ist die linke Grenze nicht kleiner als die rechte, oder die obere nicht kleiner als die untere.

Meldung: `WASD bounds must have min < max for sprite '<Tag>'.`

Falsch:

```text
label start:
    wasd_init hero bounds 800 0 100 600
    return
```

Richtig: Schreibe zuerst die kleineren Werte, dann die größeren.

```vjava
label start:
    wasd_init hero bounds 100 0 800 600
    return
```

### `VJ0014` Ungültige WASD-Geschwindigkeit

| Lint-Code | Regel-ID | Schweregrad | Auto-Fix |
| :--- | :--- | :--- | :--- |
| `INVALID_WASD_SPEED` | `invalid-wasd-speed` | Warnung (`WARNING`) | Nein. |

`speed` in `wasd_init` ist 0 oder negativ.

Meldung: `WASD speed must be positive for sprite '<Tag>'.`

Falsch:

```text
label start:
    wasd_init hero speed -4
    return
```

Richtig: Nutze eine positive Zahl.

```vjava
label start:
    wasd_init hero speed 240
    return
```

### `VJ0015` Java-Block lässt sich nicht kompilieren

| Lint-Code | Regel-ID | Schweregrad | Auto-Fix |
| :--- | :--- | :--- | :--- |
| `JAVA_COMPILE_ERROR` | `java-compile-error` | Fehler (`ERROR`) | Nein. |

Der Java-Compiler javac meldet einen Fehler in einem Java-Block. Auch gesperrte Klassen der Sandbox erscheinen hier.

Meldung: `<Meldung von javac>`

Falsch:

```text
label start:
    @->{
        int punkte = "zehn";
    }<<
    return
```

Richtig: Korrigiere den Java-Code. Beginnt der Code erst in der Zeile unter `@->{`, liegt die gemeldete Zeile eine Zeile zu hoch im Text. Schau dann eine Zeile tiefer.

```vjava
label start:
    @->{
        int punkte = 10;
        state.set("punkte", punkte);
    }<<
    return
```

### `VJ0016` match ohne Standardfall

| Lint-Code | Regel-ID | Schweregrad | Auto-Fix |
| :--- | :--- | :--- | :--- |
| `MATCH_MISSING_DEFAULT` | `match-missing-default` | Warnung (`WARNING`) | Nein. |

Ein `match`-Block hat keinen `default:`-Zweig. Bei anderen Werten passiert nichts.

Meldung: `Non-exhaustive match statement is missing a 'default:' branch.`

Falsch:

```text
default tag = 1
label start:
    match tag:
        case 1:
            "Montag"
    return
```

Richtig: Ergänze `default:`.

```vjava
default tag = 1
label start:
    match tag:
        case 1:
            "Montag"
        default:
            "Ein anderer Tag"
    return
```

### `VJ0017` Asset fehlt

| Lint-Code | Regel-ID | Schweregrad | Auto-Fix |
| :--- | :--- | :--- | :--- |
| `MISSING_ASSET` | `missing-asset` | Fehler (`ERROR`) | Nur für Bilder und nur aus Java: `createPlaceholderPngForMissingAsset` legt ein Schachbrettbild als Platzhalter an. |

Ein Skript nennt eine Bilddatei, Audiodatei oder ein Modell, das es im Projekt nicht gibt. Bei `show` und `scene` ohne passende Datei lautet die Meldung `Referenced visual asset for`.

Meldung: `Missing referenced asset: '<Pfad>'.`

Falsch:

```text
label start:
    play music "assets/audio/fehlt.ogg"
    return
```

Richtig: Lege die Datei unter `assets/` ab oder korrigiere den Pfad.

<!-- verify: skip braucht eine Audiodatei -->
```vjava
label start:
    play music "assets/audio/thema.ogg"
    return
```

### `VJ0018` call-Ziel fehlt

| Lint-Code | Regel-ID | Schweregrad | Auto-Fix |
| :--- | :--- | :--- | :--- |
| `MISSING_CALL_TARGET` | `missing-call-target` | Fehler (`ERROR`) | Ja. Der Auto-Fix hängt ein leeres Label mit `return` an. |

`call` nennt ein Label, das es nicht gibt.

Meldung: `Call target label '<Label>' is not defined.`

Falsch:

```text
label start:
    call begruessung
    return
```

Richtig: Lege das Label an oder korrigiere den Namen.

```vjava
label start:
    call begruessung
    return

label begruessung:
    "Hallo."
    return
```

### `VJ0019` on_collide-Ziel fehlt

| Lint-Code | Regel-ID | Schweregrad | Auto-Fix |
| :--- | :--- | :--- | :--- |
| `MISSING_COLLIDE_TARGET` | `missing-collide-target` | Fehler (`ERROR`) | Nein. |

`on_collide` nennt ein Label, das es nicht gibt.

Meldung: `Collision target label '<Label>' is not defined.`

Falsch:

```text
label start:
    on_collide hero tuer jump tuer_offen
    return
```

Richtig: Lege das Label an oder korrigiere den Namen.

```vjava
label start:
    on_collide hero tuer jump tuer_offen
    return

label tuer_offen:
    return
```

### `VJ0020` Cutscene-Ziel fehlt

| Lint-Code | Regel-ID | Schweregrad | Auto-Fix |
| :--- | :--- | :--- | :--- |
| `MISSING_CUTSCENE_TARGET` | `missing-cutscene-target` | Fehler (`ERROR`) | Nein. |

`spawn_cutscene` nennt ein Label, das es nicht gibt.

Meldung: `Cutscene target label '<Label>' is not defined.`

Falsch:

```text
label start:
    spawn_cutscene vorspann
    return
```

Richtig: Lege das Label an oder korrigiere den Namen.

```vjava
label start:
    spawn_cutscene vorspann
    return

label vorspann:
    "Es war einmal."
    return
```

### `VJ0021` Einstiegslabel fehlt

| Lint-Code | Regel-ID | Schweregrad | Auto-Fix |
| :--- | :--- | :--- | :--- |
| `MISSING_ENTRY_LABEL` | `missing-entry-label` | Fehler (`ERROR`) | Nein. |

Das Label, mit dem das Spiel beginnt, fehlt. Ohne Angabe heißt es `start`. Ein anderer Name steht in `project.vjava.json` bei `entryLabel`.

Meldung: `Entry label '<Label>' is not defined in any .vjava script.`

Falsch:

```text
label anfang:
    return
```

Richtig: Lege `label start:` an oder ändere `entryLabel`.

```vjava
label start:
    return
```

### `VJ0022` Event-Ziel fehlt

| Lint-Code | Regel-ID | Schweregrad | Auto-Fix |
| :--- | :--- | :--- | :--- |
| `MISSING_EVENT_TARGET` | `missing-event-target` | Fehler (`ERROR`) | Nein. |

`on_event` nennt ein Label, das es nicht gibt.

Meldung: `Event target label '<Label>' is not defined.`

Falsch:

```text
label start:
    on_event "quest_fertig" call belohnung
    return
```

Richtig: Lege das Label an oder korrigiere den Namen.

```vjava
label start:
    on_event "quest_fertig" call belohnung
    return

label belohnung:
    return
```

### `VJ0023` Interaktionsziel fehlt

| Lint-Code | Regel-ID | Schweregrad | Auto-Fix |
| :--- | :--- | :--- | :--- |
| `MISSING_INTERACT_TARGET` | `missing-interact-target` | Fehler (`ERROR`) | Nein. |

`on_interact` nennt ein Label, das es nicht gibt.

Meldung: `Interact target label '<Label>' is not defined.`

Falsch:

```text
label start:
    on_interact kiste 80 call kiste_auf
    return
```

Richtig: Lege das Label an oder korrigiere den Namen.

```vjava
label start:
    on_interact kiste 80 call kiste_auf
    return

label kiste_auf:
    return
```

### `VJ0024` jump-Ziel fehlt

| Lint-Code | Regel-ID | Schweregrad | Auto-Fix |
| :--- | :--- | :--- | :--- |
| `MISSING_JUMP_TARGET` | `missing-jump-target` | Fehler (`ERROR`) | Ja. Der Auto-Fix hängt ein leeres Label mit `return` an. Für `on_click` gibt es keinen Auto-Fix. |

`jump` nennt ein Label, das es nicht gibt. Das gilt auch für `on_click jump` in `object3d`. Dort lautet die Meldung `on_click target`.

Meldung: `Jump target label '<Label>' is not defined.`

Falsch:

```text
label start:
    jump wald
```

Richtig: Lege das Label an oder korrigiere den Namen.

```vjava
label start:
    jump wald

label wald:
    return
```

### `VJ0025` menu-Ziel fehlt

| Lint-Code | Regel-ID | Schweregrad | Auto-Fix |
| :--- | :--- | :--- | :--- |
| `MISSING_MENU_TARGET` | `missing-menu-target` | Fehler (`ERROR`) | Nein. |

Eine Auswahl im Menü nennt ein Label, das es nicht gibt.

Meldung: `Menu choice target label '<Label>' is not defined.`

Falsch:

```text
label start:
    menu:
        "Zum Tor" -> jump tor
```

Richtig: Lege das Label an oder korrigiere den Namen.

```vjava
label start:
    menu:
        "Zum Tor" -> jump tor

label tor:
    return
```

### `VJ0026` overlap-Ziel fehlt

| Lint-Code | Regel-ID | Schweregrad | Auto-Fix |
| :--- | :--- | :--- | :--- |
| `MISSING_OVERLAP_TARGET` | `missing-overlap-target` | Fehler (`ERROR`) | Nein. |

`on_overlap` nennt ein Label, das es nicht gibt.

Meldung: `Overlap target label '<Label>' is not defined.`

Falsch:

```text
label start:
    on_overlap hero tuer enter flur
    return
```

Richtig: Lege das Label an oder korrigiere den Namen.

```vjava
label start:
    on_overlap hero tuer enter flur
    return

label flur:
    return
```

### `VJ0027` Timeout-Ziel fehlt

| Lint-Code | Regel-ID | Schweregrad | Auto-Fix |
| :--- | :--- | :--- | :--- |
| `MISSING_TIMEOUT_TARGET` | `missing-timeout-target` | Fehler (`ERROR`) | Nein. |

`timeout` in einem Menü nennt ein Label, das es nicht gibt.

Meldung: `Menu timeout target label '<Label>' is not defined.`

Falsch:

```text
label start:
    menu:
        timeout 5 -> jump zu_spaet
        "Weiter" -> jump weiter

label weiter:
    return
```

Richtig: Lege das Label an oder korrigiere den Namen.

```vjava
label start:
    menu:
        timeout 5 -> jump zu_spaet
        "Weiter" -> jump weiter

label weiter:
    return

label zu_spaet:
    return
```

### `VJ0028` Timer-Ziel fehlt

| Lint-Code | Regel-ID | Schweregrad | Auto-Fix |
| :--- | :--- | :--- | :--- |
| `MISSING_TIMER_TARGET` | `missing-timer-target` | Fehler (`ERROR`) | Nein. |

`after` nennt ein Label, das es nicht gibt.

Meldung: `Timer target label '<Label>' is not defined.`

Falsch:

```text
label start:
    after 3 jump alarm
    return
```

Richtig: Lege das Label an oder korrigiere den Namen.

```vjava
label start:
    after 3 jump alarm
    return

label alarm:
    return
```

### `VJ0029` Trigger-Ziel fehlt

| Lint-Code | Regel-ID | Schweregrad | Auto-Fix |
| :--- | :--- | :--- | :--- |
| `MISSING_TRIGGER_TARGET` | `missing-trigger-target` | Fehler (`ERROR`) | Nein. |

`trigger_zone` oder `zone3d` nennt ein Label, das es nicht gibt.

Meldung: `Trigger zone target label '<Label>' is not defined.`

Falsch:

```text
label start:
    trigger_zone falle rect 100 200 64 64 call falle_zu
    return
```

Richtig: Lege das Label an oder korrigiere den Namen.

```vjava
label start:
    trigger_zone falle rect 100 200 64 64 call falle_zu
    return

label falle_zu:
    return
```

### `VJ0030` Tween-Endziel fehlt

| Lint-Code | Regel-ID | Schweregrad | Auto-Fix |
| :--- | :--- | :--- | :--- |
| `MISSING_TWEEN_END_TARGET` | `missing-tween-end-target` | Fehler (`ERROR`) | Nein. |

Ein Tween ist eine laufende Bewegung. `on_tween_end` nennt ein Label, das es nicht gibt.

Meldung: `Tween-end target label '<Label>' is not defined.`

Falsch:

```text
label start:
    on_tween_end hero call angekommen
    return
```

Richtig: Lege das Label an oder korrigiere den Namen.

```vjava
label start:
    on_tween_end hero call angekommen
    return

label angekommen:
    return
```

### `VJ0031` Negative Fade-Dauer

| Lint-Code | Regel-ID | Schweregrad | Auto-Fix |
| :--- | :--- | :--- | :--- |
| `NEGATIVE_FADE_DURATION` | `negative-fade-duration` | Fehler (`ERROR`) | Nein. |

Die Dauer einer Blende bei `play` ist negativ oder keine endliche Zahl. In `.vjava`-Dateien siehst du diesen Code nicht: Der Parser lehnt den Wert vorher ab und meldet [`VJ0032`](#vj0032-syntaxfehler). Der Code bleibt für Projekte, die ein Java-Programm direkt zusammensetzt. Einen negativen Wert bei `stop` mit `fadeout` meldet der Linter nicht.

Meldung: `Audio fade/crossfade duration must be >= 0, got: <Zahl>`

Falsch:

```text
label start:
    play music "assets/audio/thema.ogg" fadein -1.5
    return
```

Richtig: Nutze 0 oder eine positive Zahl.

<!-- verify: skip braucht eine Audiodatei -->
```vjava
label start:
    play music "assets/audio/thema.ogg" fadein 1.5
    return
```

### `VJ0032` Syntaxfehler

| Lint-Code | Regel-ID | Schweregrad | Auto-Fix |
| :--- | :--- | :--- | :--- |
| `PARSE_ERROR` | `parse-error` | Fehler (`ERROR`) | Nein. |

Der Parser versteht eine Zeile nicht. Der Linter prüft das Projekt dann nicht weiter und meldet nur diesen Fehler. Alle Texte stehen in [Parser-, Compiler- und Laufzeitmeldungen](diagnostics-parser-errors.md).

Meldung: `[<Datei>:<Zeile>] <Meldung des Parsers>`

Falsch:

```text
label start
    return
```

Richtig: Korrigiere die genannte Zeile und starte die Prüfung neu.

```vjava
label start:
    return
```

### `VJ0033` Projektdatei nicht lesbar

| Lint-Code | Regel-ID | Schweregrad | Auto-Fix |
| :--- | :--- | :--- | :--- |
| `PROJECT_IO_ERROR` | `project-io-error` | Fehler (`ERROR`) | Nein. |

Eine Datei des Projekts lässt sich nicht lesen. Gründe sind fehlende Rechte oder ein falscher Zeichensatz. Tritt der Fehler erst bei der Prüfung der Screens auf, ist er nur eine Warnung.

Falsch:

```text
main.vjava ist als Latin-1 gespeichert
```

Richtig: Prüfe die Rechte und speichere die Datei als UTF-8.

```text
main.vjava ist als UTF-8 gespeichert
```

### `VJ0034` Projekt nicht gefunden

| Lint-Code | Regel-ID | Schweregrad | Auto-Fix |
| :--- | :--- | :--- | :--- |
| `PROJECT_NOT_FOUND` | `project-not-found` | Fehler (`ERROR`) | Nein. |

Den Projektordner gibt es nicht, oder der Pfad zeigt auf eine Datei.

Meldung: `Project directory does not exist or is not a directory: <Pfad>`

Falsch:

```text
lint /pfad/der/fehlt
```

Richtig: Korrigiere den Pfad.

```text
lint /pfad/zum/projekt
```

### `VJ0035` Platzhalter stimmen nicht überein

| Lint-Code | Regel-ID | Schweregrad | Auto-Fix |
| :--- | :--- | :--- | :--- |
| `TRANSLATION_PLACEHOLDER_MISMATCH` | `translation-placeholder-mismatch` | Warnung (`WARNING`) | Nein. |

In der Übersetzung fehlt ein Platzhalter wie `[name]` oder ein Text-Tag wie `{b}` aus dem Original. Zusätzliche Platzhalter in der Übersetzung meldet diese Regel nicht.

Meldung: `Translation in block '<Id>' (<Sprache>) omits source placeholders/tags: <Liste>`

Falsch:

```text
label start:
    "Hallo [name]."
    return

translate english strings:
    old "Hallo [name]."
    new "Hello."
```

Richtig: Übernimm alle Platzhalter und Tags unverändert.

```vjava
label start:
    "Hallo [name]."
    return

translate english strings:
    old "Hallo [name]."
    new "Hello [name]."
```

### `VJ0036` Typfehler

| Lint-Code | Regel-ID | Schweregrad | Auto-Fix |
| :--- | :--- | :--- | :--- |
| `TYPE_MISMATCH` | `type-mismatch` | Fehler (`ERROR`) | Nein. |

Eine Rechnung in einer Zuweisung mischt Typen, die nicht zusammenpassen. Wahrheitswerte gehen nicht mit `+`. Texte und Wahrheitswerte gehen nicht mit `-`, `*`, `/` und `%`. Text plus Zahl ist erlaubt und ergibt Text.

Meldung: `Type mismatch in assignment to '<Variable>': cannot add <Typ> and <Typ>.`

Falsch:

```text
default aktiv = true
label start:
    $ summe = aktiv + 1
    return
```

Richtig: Rechne nur mit Zahlen.

```vjava
default punkte = 5
label start:
    $ summe = punkte + 1
    "[summe]"
    return
```

### `VJ0037` Unbekannter Sprecher

| Lint-Code | Regel-ID | Schweregrad | Auto-Fix |
| :--- | :--- | :--- | :--- |
| `UNDEFINED_SPEAKER` | `undefined-speaker` | Warnung (`WARNING`) | Ja. Der Auto-Fix legt `define <Name> = Character("<Name>")` an. |

Eine Dialogzeile oder Übersetzung nennt einen Sprecher ohne `Character`.

Meldung: `Undefined speaker ID '<Name>' (missing 'define <Name> = Character(...)').`

Falsch:

```text
label start:
    geist "Buh!"
    return
```

Richtig: Lege den Charakter an oder korrigiere den Namen.

```vjava
define geist = Character("Geist")
label start:
    geist "Buh!"
    return
```

### `VJ0038` Unbekannte Easing-Kurve

| Lint-Code | Regel-ID | Schweregrad | Auto-Fix |
| :--- | :--- | :--- | :--- |
| `UNKNOWN_EASING` | `unknown-easing` | Warnung (`WARNING`) | Nein. |

Eine Easing-Kurve steuert, wie eine Bewegung anfährt und bremst. Dieser Name ist unbekannt. Erlaubt sind `linear`, `ease_in`, `ease_out`, `ease_in_out` und `spring`.

Meldung: `Unknown easing '<Name>' for sprite '<Tag>'.`

Falsch:

```text
label start:
    move hero 300 200 duration 1 ease bounce_xl
    return
```

Richtig: Nutze einen erlaubten Namen.

```vjava
label start:
    move hero 300 200 duration 1 ease ease_out
    return
```

### `VJ0039` Unbekannte Transformation

| Lint-Code | Regel-ID | Schweregrad | Auto-Fix |
| :--- | :--- | :--- | :--- |
| `UNKNOWN_TRANSFORM` | `unknown-transform` | Warnung (`WARNING`) | Nein. |

Hinter `at` steht weder eine eingebaute Position noch ein eigenes `transform`. Eingebaut sind `left`, `center`, `truecenter`, `right`, `offscreenleft`, `offscreenright` und `reset`. Bei einem ähnlichen Namen macht die Meldung einen Vorschlag.

Meldung: `Unknown transform or position '<Name>'`

Falsch:

```text
image hero happy = "assets/images/hero.png"
label start:
    show hero happy at centr
    return
```

Richtig: Korrigiere den Namen oder lege das `transform` an.

<!-- verify: skip braucht eine Bilddatei -->
```vjava
image hero happy = "assets/images/hero.png"
label start:
    show hero happy at center
    return
```

### `VJ0040` Label nicht erreichbar

| Lint-Code | Regel-ID | Schweregrad | Auto-Fix |
| :--- | :--- | :--- | :--- |
| `UNREACHABLE_LABEL` | `unreachable-label` | Warnung (`WARNING`) | Nein. |

Vom Einstiegslabel aus führt kein Weg zu diesem Label.

Meldung: `Label '<Label>' is unreachable from entry label '<Label>'.`

Falsch:

```text
label start:
    return

label geheim:
    return
```

Richtig: Ergänze einen Sprung oder lösche das Label.

```vjava
label start:
    jump geheim

label geheim:
    return
```

### `VJ0041` Nicht unterstütztes Audioformat

| Lint-Code | Regel-ID | Schweregrad | Auto-Fix |
| :--- | :--- | :--- | :--- |
| `UNSUPPORTED_AUDIO_FORMAT` | `unsupported-audio-format` | Fehler (`ERROR`) | Nein. |

Die Audiodatei endet auf `.mp3`, `.flac`, `.aac` oder `.m4a`, ist leer, oder ihr Inhalt passt nicht zur Endung `.wav` oder `.ogg`.

Meldung: `Unsupported audio format '<Pfad>'. Please convert to Ogg Vorbis (.ogg) or WAV (.wav).`

Falsch:

```text
label start:
    play music "assets/audio/thema.mp3"
    return
```

Richtig: Speichere die Datei als Ogg Vorbis oder WAV.

<!-- verify: skip braucht eine Audiodatei -->
```vjava
label start:
    play music "assets/audio/thema.ogg"
    return
```

### `VJ0042` Ungenutzter Charakter

| Lint-Code | Regel-ID | Schweregrad | Auto-Fix |
| :--- | :--- | :--- | :--- |
| `UNUSED_CHARACTER` | `unused` | Hinweis (`INFO`) | Nein. |

Kein Skript nutzt den Charakter.

Meldung: `Character '<Name>' is defined but never referenced.`

Falsch:

```text
define geist = Character("Geist")
label start:
    "Es ist still."
    return
```

Richtig: Nutze oder lösche ihn. Ist er geplant, unterdrücke die Meldung.

```vjava
define geist = Character("Geist")
label start:
    geist "Buh!"
    return
```

### `VJ0043` Ungenutzte Variable

| Lint-Code | Regel-ID | Schweregrad | Auto-Fix |
| :--- | :--- | :--- | :--- |
| `UNUSED_VARIABLE` | `unused` | Hinweis (`INFO`) | Nein. |

Kein Skript liest die Variable.

Meldung: `Default variable '<Name>' is initialized but never read.`

Falsch:

```text
default alter_wert = 3
label start:
    return
```

Richtig: Nutze oder lösche sie. Ist sie geplant, unterdrücke die Meldung.

```vjava
default leben = 3
label start:
    "Du hast [leben] Leben."
    return
```

### `VJ0044` Ungültige UI-Bindung

| Lint-Code | Regel-ID | Schweregrad | Auto-Fix |
| :--- | :--- | :--- | :--- |
| `VJ-UI-101` | `vj-ui-101` | Fehler (`ERROR`) | Nein. |

`bind`, `twoWay` oder `expr` in einem Screen nennt eine unbekannte Variable, hat einen falschen Typ oder ist falsch geschrieben. Alle Texte stehen unter [UI-Bindungen](diagnostics-parser-errors.md#ui-bindungen-und-responsive-abfragen).

Meldung: `Unbekannter StateStore-Pfad '$<Name>'`

Falsch:

```text
default gold = 5
screen hud():
    vbox:
        text bind($goldd)
label start:
    return
```

Richtig: Lege die Variable mit `default` an oder korrigiere den Ausdruck.

```vjava
default gold = 5
screen hud():
    vbox:
        text bind($gold)
label start:
    return
```

### `VJ0045` Ungültige Responsive-Abfrage

| Lint-Code | Regel-ID | Schweregrad | Auto-Fix |
| :--- | :--- | :--- | :--- |
| `VJ-UI-102` | `vj-ui-102` | Fehler (`ERROR`) | Nein. |

Die Bedingung bei `@media` oder `@container` ist falsch. Alle Texte stehen unter [UI-Bindungen](diagnostics-parser-errors.md#ui-bindungen-und-responsive-abfragen).

Meldung: `Unbekanntes Merkmal '<Name>' in <Bedingung>`

Falsch:

```text
screen hud():
    vbox:
        spacing 8
        @media (breite: 600):
            spacing 4
label start:
    return
```

Richtig: Nutze ein erlaubtes Merkmal.

```vjava
screen hud():
    vbox:
        spacing 8
        @media (max-width: 600):
            spacing 4
label start:
    return
```

### `VJ0046` Zyklus im Audio-Graphen

| Lint-Code | Regel-ID | Schweregrad | Auto-Fix |
| :--- | :--- | :--- | :--- |
| `AUDIO_GRAPH_CYCLE` | `audio-graph-cycle` | Fehler (`ERROR`) | Nein. |

Verbindungen zwischen Bussen (Signalwegen) bilden einen Kreis.

Meldung: `Zyklus in den DSP-Verbindungen: <Kette>`

Falsch:

```text
dsp_bus musik -> hall
dsp_bus hall -> musik
label start:
    return
```

Richtig: Entferne eine Verbindung.

```vjava
dsp_bus musik -> hall
dsp_bus hall
label start:
    return
```

### `VJ0047` Stems mit unterschiedlicher Länge

| Lint-Code | Regel-ID | Schweregrad | Auto-Fix |
| :--- | :--- | :--- | :--- |
| `STEM_DURATION_MISMATCH` | `stem-duration-mismatch` | Fehler (`ERROR`) | Nein. |

Stems sind Einzelspuren eines Musikstücks. Zwei Spuren eines Zustands sind verschieden lang.

Meldung: `Stem '<Pfad>' ist <Zahl> s lang, '<Pfad>' aber <Zahl> s (Zustand '<Name>')`

Falsch:

```text
music_graph welt:
    state ruhe:
        stem "assets/audio/bass.wav"
        stem "assets/audio/drums_kurz.wav"
label start:
    return
```

Richtig: Schneide die Spuren auf dieselbe Länge.

<!-- verify: skip braucht Audiodateien -->
```vjava
music_graph welt:
    state ruhe:
        stem "assets/audio/bass.wav"
        stem "assets/audio/drums.wav"
label start:
    return
```

### `VJ0048` Stems mit unterschiedlicher Abtastrate

| Lint-Code | Regel-ID | Schweregrad | Auto-Fix |
| :--- | :--- | :--- | :--- |
| `STEM_SAMPLE_RATE_MISMATCH` | `stem-sample-rate-mismatch` | Fehler (`ERROR`) | Nein. |

Zwei Spuren im selben `music_graph` haben verschiedene Abtastraten. Verglichen wird über alle Zustände.

Meldung: `Stem '<Pfad>' hat <Zahl> Hz, '<Pfad>' aber <Zahl> Hz`

Falsch:

```text
music_graph welt:
    state ruhe:
        stem "assets/audio/bass.wav"
        stem "assets/audio/drums_44100.wav"
label start:
    return
```

Richtig: Exportiere alle Spuren mit derselben Rate.

<!-- verify: skip braucht Audiodateien -->
```vjava
music_graph welt:
    state ruhe:
        stem "assets/audio/bass.wav"
        stem "assets/audio/drums.wav"
label start:
    return
```

### `VJ0049` Stem-Datei fehlt

| Lint-Code | Regel-ID | Schweregrad | Auto-Fix |
| :--- | :--- | :--- | :--- |
| `MISSING_STEM_FILE` | `missing-stem-file` | Fehler (`ERROR`) | Nein. |

Die Datei eines Stems oder Stingers (kurzer Klang beim Übergang) gibt es nicht.

Meldung: `Stem-Datei '<Pfad>' in Zustand '<Name>' fehlt`

Falsch:

```text
music_graph welt:
    state ruhe:
        stem "assets/audio/fehlt.wav"
label start:
    return
```

Richtig: Lege die Datei an oder korrigiere den Pfad.

<!-- verify: skip braucht eine Audiodatei -->
```vjava
music_graph welt:
    state ruhe:
        stem "assets/audio/bass.wav"
label start:
    return
```

### `VJ0050` Musikzustand nicht erreichbar

| Lint-Code | Regel-ID | Schweregrad | Auto-Fix |
| :--- | :--- | :--- | :--- |
| `UNREACHABLE_MUSIC_STATE` | `unreachable-music-state` | Warnung (`WARNING`) | Nein. |

Kein Übergang führt vom Startzustand zu diesem Zustand.

Meldung: `Musik-Zustand '<Name>' in '<Name>' ist vom Startzustand '<Name>' aus nicht erreichbar`

Falsch:

```text
music_graph welt:
    state ruhe:
        volume 1.0
    state kampf:
        volume 1.0
label start:
    return
```

Richtig: Ergänze eine `transition` oder lösche den Zustand.

```vjava
music_graph welt:
    state ruhe:
        volume 1.0
    state kampf:
        volume 1.0
    transition ruhe -> kampf on gegner
label start:
    return
```

### `VJ0051` Untertitel zu schnell

| Lint-Code | Regel-ID | Schweregrad | Auto-Fix |
| :--- | :--- | :--- | :--- |
| `SUBTITLE_CPS_EXCEEDED` | `subtitle-cps-exceeded` | Warnung (`WARNING`) | Nein. |

Eine Zeile nach `voice` braucht mehr als 17 Zeichen je Sekunde Sprachaufnahme, oder eine ihrer fest umbrochenen Zeilen ist länger als 42 Zeichen. Zeilen ohne Sprachaufnahme werden nicht geprüft, Aufnahmen unter 0,5 Sekunden gelten als Platzhalter.

Meldung: `Voiced line needs <n> characters per second, at most 17.`

### `VJ0052` Audio-Snapshot nicht deklariert

| Lint-Code | Regel-ID | Schweregrad | Auto-Fix |
| :--- | :--- | :--- | :--- |
| `UNKNOWN_AUDIO_SNAPSHOT` | `unknown-audio-snapshot` | Fehler (`ERROR`) | Nein. |

`apply_snapshot` nennt einen Namen, zu dem keine Skriptdatei eine `audio_snapshot`-Deklaration enthält.

Meldung: `Audio snapshot '<name>' is not declared.`

```vjava
audio_snapshot tunnel:
    bus_parameter music gain -6

label start:
    apply_snapshot "tunnel" over 1.2s
```

### `VJ0053` Akustik-Material unbekannt

| Lint-Code | Regel-ID | Schweregrad | Auto-Fix |
| :--- | :--- | :--- | :--- |
| `UNKNOWN_ACOUSTIC_MATERIAL` | `unknown-acoustic-material` | Fehler (`ERROR`) | Nein. |

`@audio_material` nennt ein Material, das die Akustik nicht kennt. Bekannt sind `concrete`, `wood`, `glass`,
`fabric`, `water`, `carpet` und `marble`.

Meldung: `Acoustic material '<name>' is not known.`

```vjava
@audio_material boden wood
@audio_portal flur kueche 1.2

label start:
    return
```

### `VJ0054` Sound-Modifikator außerhalb des Bereichs

| Lint-Code | Regel-ID | Schweregrad | Auto-Fix |
| :--- | :--- | :--- | :--- |
| `INVALID_SOUND_MODIFIER` | `invalid-sound-modifier` | Fehler (`ERROR`) | Nein. |

Bei `play` liegt `lpf` außerhalb von 20 bis 20000 Hz oder `pitch` außerhalb von 0,25 bis 4.

Meldung: `lpf must be 20..20000 Hz and pitch 0.25..4.`

```text
label start:
    play sound "hit.ogg" pitch=0.9..1.1 lpf=4000
```

### `VJ0055` Asset überschreitet Budget

| Lint-Code | Regel-ID | Schweregrad | Auto-Fix |
| :--- | :--- | :--- | :--- |
| `ASSET_BUDGET_EXCEEDED` | `asset-budget-exceeded` | Warnung (`WARNING`) | Nein. |

Ein Asset überschreitet das Projektbudget: eine Textur ist größer als 4096 px (mit Hinweis bei Nicht-Potenz-von-Zwei), ein UI-Icon größer als 512 px, eine WAV-Musikdatei unkomprimiert zu lang/groß oder eine OGG-Datei über dem Bitratenlimit.

Meldung: `Textur '<Pfad>' (<B>x<H>px) überschreitet Textur-Limit von 4096px.`

Falsch:

```text
assets/images/bg/riesig.png  (5000x3000px)
```

Richtig: Verkleinere Texturen und UI-Icons und exportiere lange Musikstücke als Ogg Vorbis (`.ogg`).

## Weitere Lint-Codes ohne VJ-Nummer

Diese Codes meldet derselbe Linter. `--list` und `--explain` kennen sie nicht. Keiner davon hat einen Auto-Fix.

| Lint-Code | Schweregrad | Ursache | Korrektur |
| :--- | :--- | :--- | :--- |
| `INVALID_WORLD3D_SETTING` | Fehler | In `config` hat ein Schalter mit `world3d.` einen unerlaubten Wert. Die Zeile im Befund ist `0`. | Nutze die Werte aus der Tabelle unten. |
| `THEME_CONTRAST` | Warnung | Text und Hintergrund eines Themes unterscheiden sich zu wenig. Die Grenze stammt aus der Richtlinie WCAG 2.2 für Barrierefreiheit. Die Zeile im Befund ist `0`. | Wähle eine hellere oder dunklere Farbe. |
| `DEPRECATED_SYMBOL` | Warnung | Eine Funktion der Kernsprache ist mit `@deprecated` markiert und wird benutzt. | Nutze den Ersatz, den die Funktion nennt. |
| `PACING_LONG_MONOLOGUE` | Hinweis | Ein Label erreicht 15 Sätze ohne `menu`, `scene`, `jump`, `call` oder `input`. | Baue eine Auswahl oder einen Szenenwechsel ein. |
| `WLD-104` | Fehler | Einer Tilemap-Ebene fehlt der Atlas (das Bild mit den Kacheln), oder Ebenen hängen im Kreis voneinander ab. | Trage den Atlas ein oder löse den Kreis auf. |
| `WLD-105` | Fehler | `@autotile` oder eine Ebene verweist auf eine unbekannte Ebene. | Korrigiere den Ebenennamen. |
| `KGY-INP-101` | Fehler | Eine Eingabe-Deklaration hat einen falschen Typ oder einen Wert außerhalb des Bereichs. | Siehe Tabelle „Codes der Eingabe-Deklarationen“. |
| `KGY-INP-102` | Fehler | Ein Name ist doppelt vergeben. | Siehe Tabelle „Codes der Eingabe-Deklarationen“. |
| `KGY-INP-103` | Warnung | Eine Taste liegt auf zwei Aktionen. | Siehe Tabelle „Codes der Eingabe-Deklarationen“. |
| `KGY-INP-104` | Fehler | Ein Verweis zeigt ins Leere, oder Eingabe-Sets erben im Kreis. | Siehe Tabelle „Codes der Eingabe-Deklarationen“. |

### Erlaubte Werte für `world3d.`

| Schalter | Erlaubte Werte |
| :--- | :--- |
| `world3d.camera` | `first`, `third` |
| `world3d.collision` | `boxes`, `mesh` |
| `world3d.physics` | `on`, `off`, `true`, `false` |
| `world3d.flow` | `exclusive`, `together` |
| `world3d.touch` | `stick`, `tap`, `both` |
| `world3d.speed`, `world3d.distance` | Zahl größer als 0 und höchstens 100 |
| `world3d.mouselock` | `on`, `off`, `true`, `false` |

### Codes der Eingabe-Deklarationen

| Code | Meldung | Korrektur |
| :--- | :--- | :--- |
| `KGY-INP-101` | `Combo '<Name>' requires positive window_ms, got <Zahl>` | Gib ein Zeitfenster größer als 0 an. |
| `KGY-INP-101` | `Combo '<Name>' requires at least 2 actions in sequence` | Nenne mindestens zwei Aktionen. |
| `KGY-INP-101` | `Action '<Name>' has no bound controls` | Trage mindestens eine Taste oder Achse ein. |
| `KGY-INP-101` | `Invalid control ID '<Taste>' for action '<Name>'` | Korrigiere den Namen der Taste. |
| `KGY-INP-101` | `Analog action '<Name>' cannot bind digital control '<Taste>'` | Nutze für analoge Aktionen eine Achse. |
| `KGY-INP-101` | `Digital action '<Name>' cannot bind continuous axis '<Achse>' (use axis+:/axis-: or analog)` | Nutze eine Richtung der Achse oder mache die Aktion analog. |
| `KGY-INP-101` | `Trigger profile '<Name>' has invalid trigger '<Wert>'` | Korrigiere den Namen des Triggers. |
| `KGY-INP-101` | `Trigger profile '<Name>' has invalid mode or out-of-range parameters` | Korrigiere Modus und Zahlen. |
| `KGY-INP-102` | `Duplicate input_set '<Name>'` | Benenne ein Set um. |
| `KGY-INP-102` | `Duplicate combo '<Name>'` | Benenne eine Kombination um. |
| `KGY-INP-102` | `Duplicate trigger_profile '<Name>'` | Benenne ein Profil um. |
| `KGY-INP-102` | `Duplicate action '<Name>' in input_set '<Name>'` | Benenne eine Aktion um. |
| `KGY-INP-103` | `Control '<Taste>' in input_set '<Name>' is bound to both '<Aktion>' and '<Aktion>'` | Lege eine der Aktionen auf eine andere Taste. |
| `KGY-INP-104` | `Action layer '<Name>' references undefined parent input_set '<Name>'` | Lege das Eltern-Set an oder korrigiere den Namen. |
| `KGY-INP-104` | `Combo '<Name>' references undefined action '<Aktion>'` | Lege die Aktion an oder korrigiere den Namen. |
| `KGY-INP-104` | `Circular action layer inheritance detected: <Kette>` | Löse den Kreis auf. |
| `KGY-INP-104` | `Trigger profile '<Name>' references undefined action '<Aktion>'` | Lege die Aktion an oder korrigiere den Namen. |

Die Syntax beschreibt [Eingabe, Körper und Tilemap](statements/eingabe-koerper-tilemap.md).

## Codes der Kernsprache

Die Kernsprache ist der typisierte Teil von vJava mit `def`, `record`, `enum` und `trait`. Ihre Meldungen haben diese Form:

```text
main.vjava:12:9: ERROR TYPE_MISMATCH: Typfehler: erwartet Int, gefunden String
```

`lint` meldet Typfehler der Kernsprache nicht. Von diesen Codes zeigt er nur `DEPRECATED_SYMBOL`. Der [Language Server](#diagnosen-des-language-servers) zeigt alle im Editor. Beim Übersetzen brechen Fehler mit `vJava-Übersetzung fehlgeschlagen:` und einer Liste ab. Alle Texte stehen unter [Kernsprache: Typen und Regeln](diagnostics-parser-errors.md#kernsprache-typen-und-regeln).

| Code | Schweregrad | Ursache | Korrektur |
| :--- | :--- | :--- | :--- |
| `TYPE_MISMATCH` | Fehler | Ein Wert hat einen anderen Typ als verlangt. | Ändere den Wert oder die Typangabe. |
| `UNKNOWN_SYMBOL` | Fehler | Eine Variable oder Funktion ist nicht bekannt. | Deklariere oder importiere sie. |
| `UNKNOWN_TYPE` | Fehler | Ein Typname ist nicht bekannt. | Deklariere oder importiere den Typ. |
| `UNKNOWN_FIELD` | Fehler | Der Typ hat dieses Feld nicht. | Korrigiere den Feldnamen. |
| `AMBIGUOUS_FIELD` | Fehler | Der Typ des Werts ist nicht eindeutig, deshalb findet der Prüfer das Feld nicht. | Schreibe den Typ dazu. |
| `ARITY_MISMATCH` | Fehler | Ein Aufruf hat zu viele oder zu wenige Argumente. | Passe die Anzahl an. |
| `INFINITE_TYPE` | Fehler | Ein Typ würde sich selbst enthalten. | Schreibe die Typen ausdrücklich hin. |
| `IMMUTABLE_ASSIGNMENT` | Fehler | Eine unveränderliche Variable bekommt einen neuen Wert. | Deklariere sie mit `var`. Bei Feldern nutze `struct` statt `record`. |
| `NON_EXHAUSTIVE_MATCH` | Fehler oder Warnung | `match` behandelt nicht alle Fälle. | Ergänze die fehlenden Fälle oder `_`. |
| `AWAIT_OUTSIDE_ASYNC` | Fehler | `await` steht außerhalb einer `async`-Funktion. | Mache die Funktion `async`. |
| `AWAIT_POSITION` | Fehler | `await` steht an einer Stelle, die nicht erlaubt ist. | Nutze `await` nur als eigene Anweisung oder direkt nach `let x =` oder `x =`. |
| `DUPLICATE_SYMBOL` | Fehler | Ein Name ist doppelt vergeben. | Benenne eine Stelle um. |
| `CYCLIC_MODULE_IMPORT` | Fehler | Module importieren sich im Kreis. | Verschiebe gemeinsame Teile in ein eigenes Modul. |
| `UNKNOWN_MODULE` | Fehler | Das importierte Modul gibt es nicht. | Korrigiere den Modulnamen. |
| `DUPLICATE_MODULE` | Fehler | Zwei Dateien liefern dasselbe Modul. | Benenne ein Modul um. |
| `SYMBOL_NOT_EXPORTED` | Fehler | Das Modul gibt diesen Namen nicht frei. | Exportiere ihn oder importiere einen anderen. |
| `UNSUPPORTED_BYTECODE` | Warnung | Der Übersetzer kann diese Funktion nicht in Bytecode (Code für die Java-Laufzeit) wandeln. | Nichts nötig. Die Funktion läuft im langsameren Interpreter. |
| `UNSATISFIED_TYPE_BOUND` | Fehler | Ein Typ erfüllt den verlangten `trait` nicht. | Ergänze ein passendes `impl`. |
| `NULLABLE_DEREF` | Fehler | Auf einen Wert, der leer sein kann, wird ohne Prüfung zugegriffen. | Nutze `?.`, `?:` oder prüfe mit `if x != null:`. |
| `INVALID_TAILREC` | Fehler | `@tailrec` steht an einer Funktion, deren Selbstaufruf nicht der letzte Schritt ist. | Baue die Funktion um oder entferne `@tailrec`. |
| `MISSING_TRAIT_METHOD` | Fehler | Einem `impl` fehlt eine Methode des `trait`. | Ergänze die Methode. |
| `INVALID_TYPE_DECLARATION` | Fehler | Eine Typdeklaration ist widersprüchlich. | Korrigiere die Deklaration laut Meldung. |
| `INVALID_TRY_OPERATOR` | Fehler | `?` steht in einer Funktion, die weder `Result` noch `Option` liefert, oder mitten in einer Anweisung. | Ändere den Rückgabetyp oder behandle den Fall mit `match`. |
| `UNREACHABLE_MATCH_ARM` | Warnung | Ein früherer Fall fängt diesen Fall schon ab. | Lösche den Fall oder ändere die Reihenfolge. |
| `AMBIGUOUS_METHOD` | Fehler | Eine Methode ist für denselben Typ mehrfach definiert. | Lösche oder benenne eine Definition um. |
| `MIXED_INDENTATION` | Fehler oder Warnung | Einrückung mischt Tabs und Leerzeichen. | Nutze überall Leerzeichen. |
| `INCONSISTENT_DEDENT` | Fehler | Eine Zeile springt auf eine Einrückung zurück, die es vorher nicht gab. | Richte die Zeile am passenden Block aus. |
| `IMPURE_IN_PURE_FN` | Fehler | Eine `@pure`-Funktion schreibt eine globale Variable. | Entferne die Zuweisung oder `@pure`. |
| `ORPHAN_IMPL_FORBIDDEN` | Fehler | Bei einem `impl` stammen weder `trait` noch Typ aus diesem Modul. | Verschiebe es in das Modul des Typs oder des `trait`. |
| `UNDECLARED_EFFECT` | Fehler | Eine Funktion nutzt einen Effekt, den sie nicht angibt. | Ergänze den Effekt in der Funktion. |
| `REFINEMENT_OUT_OF_RANGE` | Fehler | Ein Wert liegt außerhalb des Bereichs, den der Typ erlaubt. | Nutze einen Wert im Bereich. |
| `DEPRECATED_SYMBOL` | Warnung | Eine veraltete Funktion wird benutzt. | Nutze den Ersatz. |
| `HIGH_COGNITIVE_COMPLEXITY` | Warnung | Eine Funktion ist stark verschachtelt. Die Grenze liegt bei 15. | Teile die Funktion auf. |

## Story-Lint

Der Story-Lint sucht Fehler im Ablauf deiner Geschichte. Er startet immer beim Label `start`. Ein Ende erkennt er am Namen: Das Label muss mit `ending` beginnen.

```bash
./gradlew checkNarrative -PnarrativeProject=/pfad/zum/projekt
java -cp kagayaki-all.jar de.swfdtf.tools.NarrativeLintCli meinspiel
```

| Code | Schweregrad | Ursache | Korrektur |
| :--- | :--- | :--- | :--- |
| `NAR001` | Warnung | Ein Teil der Geschichte ist von `start` aus nicht erreichbar. | Ergänze einen Sprung oder lösche den Teil. |
| `NAR002` | Warnung | Die Geschichte endet in einem Label, das kein Ende ist. | Springe weiter oder nenne das Label `ending_<Name>`. |
| `NAR002_ORPHAN_FLAG` | Warnung | Eine Variable wird gesetzt, aber nie gelesen. | Nutze oder lösche sie. |
| `NAR003` | Fehler | Labels springen im Kreis, und kein Weg führt zu einem Ende. | Baue einen Ausweg ein. |
| `NAR004_UNSAT_GUARD` | Warnung | Eine Bedingung kann nie wahr werden. Geprüft werden Bedingungen mit höchstens 16 Wahrheitswerten. | Korrigiere die Bedingung. |
| `NAR005_EMPTY_CHOICE` | Fehler | Eine Auswahl im Menü hat keinen Text. | Schreibe einen Text. |
| `NAR006_UNKNOWN_SPEAKER` | Fehler | Der Sprecher ist nirgends als Figur definiert. | Ergänze `define <Name> = Character("<Anzeigename>")`. |

`StudioCliRunner story-lint` prüft nur einen Teil davon: unerreichbare Teile und unerfüllbare Bedingungen.

## Diagnosen des Language Servers

Der Language Server prüft beim Tippen. Er meldet alle [Codes der Kernsprache](#codes-der-kernsprache) und zusätzlich diese Codes. Die Quelle heißt im Editor `vjava`.

| Code | Schweregrad | Ursache | Korrektur |
| :--- | :--- | :--- | :--- |
| `SYNTAX` | Fehler | Der Parser versteht die Zeile nicht. | Suche den Text in den [Parsermeldungen](diagnostics-parser-errors.md). |
| `MIXED_INDENTATION` | Warnung | Tabs und Leerzeichen sind gemischt. | Formatiere die Datei. |
| `ASSET_MISSING` | Warnung | Eine genannte Datei fehlt. | Lege die Datei an oder korrigiere den Pfad. |
| `ASSET_LINK_MISSING` | Warnung | Ein Pfad in einem Text zeigt auf keine Datei. | Lege die Datei an oder korrigiere den Pfad. |
| `ASSET_TYPE_MISMATCH` | Fehler | Die Dateiart passt nicht, zum Beispiel ein Ton bei `image`. | Nutze eine Datei der erwarteten Art. |
| `LOC_MISSING_KEY` | Warnung | Eine Übersetzung fehlt oder ist leer. | Ergänze sie im Block `translate`. |
| `LOC_UNUSED_KEY` | Warnung | Das Original zur Übersetzung kommt im Skript nicht mehr vor. | Passe den Schlüssel an oder lösche ihn. |
| `LOC_PLACEHOLDER_MISMATCH` | Fehler | Ein Platzhalter fehlt in der Übersetzung oder ist dort unbekannt. | Übernimm die Platzhalter aus dem Original. |
| `SPELL_UNKNOWN_WORD` | Warnung | Das Wort steht nicht im Wörterbuch. | Korrigiere es oder trage es in `dictionaries/project.txt` ein. |
| `STYLE_REPETITION` | Hinweis | Ein Wort steht dreimal im selben Absatz. | Nutze ein anderes Wort. |
| `STYLE_LONG_SENTENCE` | Hinweis | Ein Satz hat mehr als 30 Wörter. | Teile den Satz. |
| `STYLE_READABILITY` | Hinweis | Der Lesbarkeitswert (Flesch-Index) liegt unter 30. Geprüft wird ab 20 Wörtern. | Schreibe kürzere Sätze und Wörter. |
| `VOICE_ADDRESS` | Hinweis | Eine Figur duzt oder siezt gegen ihre Regel. | Ändere die Anrede. |
| `VOICE_ENDING` | Hinweis | Ein Satz endet nicht so, wie die Regel der Figur es verlangt. | Ändere das Satzende. |
| `VOICE_FORBIDDEN` | Hinweis | Eine Figur sagt ein verbotenes Wort. | Nutze ein anderes Wort. |

### Rechtschreibung einschalten

Die Rechtschreibprüfung läuft nur mit Wörterbuch. Lege im Projekt `dictionaries/<sprache>.dic` ab. Eine passende `.aff`-Datei mit Beugungsregeln ist freiwillig. Eigene Wörter kommen in `dictionaries/project.txt`. Die Sprache nennt dort eine Zeile wie `# language: de`.

### Sprachregeln für Figuren

Schreibe jede Regel in eine eigene Kommentarzeile über der Figur:

```vjava
# @voice siezt immer
# @voice nie "okay"
define butler = Character("Butler")

label start:
    butler "Guten Abend, darf ich Ihnen den Mantel abnehmen?"
    return
```

Möglich sind `siezt immer`, `duzt immer`, `endet "<Text>"` und `nie "<Wort>"`.

### Codes, die nur aus Java kommen

Diese Prüfungen gibt es als Java-Klassen. Weder Linter noch Language Server rufen sie auf.

| Code | Klasse | Bedeutung |
| :--- | :--- | :--- |
| `NAR001` | `de.swfdtf.lsp.NarrativeLinter` | Label ist vom Einstieg aus nicht erreichbar. |
| `NAR010_NEVER_SET_FLAG` | `de.swfdtf.lsp.NarrativeLinter` | Eine Bedingung liest eine Variable, die nie gesetzt wird. |
| `NAR011_CHARACTER_WITHOUT_DIALOG` | `de.swfdtf.lsp.NarrativeLinter` | Eine Figur hat keine Dialogzeile. |
| `NAR012_DEAD_END_WITHOUT_RETURN` | `de.swfdtf.lsp.NarrativeLinter` | Ein Label endet ohne `return` oder `jump`. |
| `DF_CONSTANT_CONDITION` | `de.swfdtf.lsp.DataflowDiagnostics` | Eine Bedingung ist immer wahr oder immer falsch. |
| `DF_DEAD_VALUE` | `de.swfdtf.lsp.DataflowDiagnostics` | Ein berechneter Wert wird nie gelesen. |
| `PLOT_DEAD_SPEAKS` | `de.swfdtf.lsp.PlotHoleDetector` | Eine tote Figur spricht. |
| `PLOT_DEAD_APPEARS` | `de.swfdtf.lsp.PlotHoleDetector` | Eine tote Figur wird gezeigt. |
| `PLOT_GONE_SPEAKS` | `de.swfdtf.lsp.PlotHoleDetector` | Eine abgereiste Figur spricht. |
| `FSM_UNKNOWN_STATE` | `de.swfdtf.parser.StateMachineTable` | Der Startzustand ist nicht deklariert. |
| `FSM_UNDECLARED_TRANSITION` | `de.swfdtf.parser.StateMachineTable` | Ein Zustandswechsel ist nicht erlaubt. |
| `VOICE_CUE_MISMATCH` | `de.swfdtf.tools.VoiceSubtitleSyncService` | Zahl der Untertitel und Zahl der Sprachclips sind verschieden. |

## Prüfung vor dem Export

`StudioCliRunner preflight <Projekt>` druckt eine Prüfliste. `[x]` heißt bestanden, `[!]` Warnung und `[ ]` Fehler. Die Liste prüft nur. Den Export selbst stoppen Fehler des Linters.

| Eintrag | Ergebnis |
| :--- | :--- |
| `Project Directory` | Fehler, wenn der Projektordner fehlt. Weitere Prüfungen entfallen dann. |
| `Project Descriptor` | Fehler, wenn `project.vjava.json` fehlt oder nicht lesbar ist. |
| `Descriptor Metadata` | Fehler, wenn `title`, `version` oder `entryLabel` fehlt oder leer ist. |
| `VJava Linter` | Fehler bei mindestens einem Lint-Fehler, sonst Warnung bei Lint-Warnungen. |
| `Assets Directory` | Fehler, wenn `assets/` fehlt oder leer ist. |
| `Translations Directory` | Warnung, wenn `tl/` fehlt oder leer ist. |
| `KI-Platzhalter` | Fehler, wenn eine als Platzhalter markierte Stimme noch nicht ersetzt ist. Warnung bei solchen Bildern. |
| `Performance Budget` | Erscheint nur mit `perf-budget.json`. Fehler, wenn eine Grenze überschritten ist. |

## Prüfung der Portierbarkeit

`StudioCliRunner port <Projekt> --target android` sucht in Java-Code Stellen, die auf dem Zielgerät nicht laufen.

| Regel | Gemeldet für | Korrektur |
| :--- | :--- | :--- |
| `java.awt` | Web, iOS, Android | Nutze die Zeichenfunktionen der Engine. |
| `javax.imageio` | Web, iOS, Android | Lade Bilder über die Engine. |
| `java.io.File` | Web, iOS | Lade Dateien über die Engine. |
| `Class.forName` | Web, iOS | Nutze die Klasse direkt. |
| `loadClass` | Web, iOS | Nutze die Klasse direkt. |
| `URLClassLoader` | Web, iOS | Liefere den Code mit dem Spiel aus. |
| Windows-Pfadtrenner | alle Ziele | Schreibe Pfade mit `/`. |

Auf der Kommandozeile ist nur `android` als Ziel möglich.

## Lizenzkopf prüfen

`de.swfdtf.tools.LicenseHeaderLint [--fix] [--header <Datei>] <Projekt>` prüft, ob jede Quelldatei mit deinem Lizenztext beginnt. Der Text steht in [`.vjava-license-header`](config-and-file-formats.md#vjava-license-header).

| Code | Regel-ID | Schweregrad | Meldung | Auto-Fix |
| :--- | :--- | :--- | :--- | :--- |
| `LH0001` | `license-header` | Warnung | `Lizenzkopf fehlt` | Ja, mit `--fix` |

## Regeln einstellen und unterdrücken

### `.vjavalint.json`

Diese Datei wirkt in `lint`, im Studio und beim Export. Schlüssel ist der Lint-Code. Werte sind `error`, `warning`, `info` und `off`.

```json
{
  "rules": {
    "UNREACHABLE_LABEL": "off",
    "UNDEFINED_SPEAKER": "error"
  }
}
```

- VJ-Nummern und Regel-IDs wirken hier nicht.
- Ungültiges JSON wird ohne Meldung übergangen.
- `PARSE_ERROR`, `PROJECT_NOT_FOUND`, `PROJECT_IO_ERROR` und `CASE_COLLISION` lassen sich nicht ändern.

Alle Werte stehen unter [`.vjavalint.json`](config-and-file-formats.md#vjavalintjson).

### `.vjavalint.toml`

Diese Datei liest nur die Java-Klasse `VJavaLintEngine`. `lint` und Studio beachten sie nicht.

```toml
[rules]
unreachable-label = "off"
undefined-speaker = "error"
```

Schlüssel sind Regel-ID oder Lint-Code. VJ-Nummern wirken hier nicht.

### Einzelne Stellen: `vjlint:allow`

Auch dieser Kommentar wirkt nur mit `VJavaLintEngine`. Er steht in derselben Zeile oder als eigene Kommentarzeile direkt darüber:

```vjava
label start:
    jump ende

# vjlint:allow(unreachable-label, VJ0025)
label bonus:
    return

label ende:
    return
```

In der Klammer stehen Regel-IDs oder VJ-Nummern, getrennt durch Kommas. `--explain` empfiehlt den Kommentar allgemein. Für `lint` nutzt du trotzdem `.vjavalint.json`.

## Auto-Fix

Im Studio behebt „One-Click Auto-Fix“ drei Codes. Aus Java heißt der Aufruf `VJavaLinterAutoFixer.applySafeFixes(root)`.

| Lint-Code | Was der Auto-Fix tut |
| :--- | :--- |
| `UNDEFINED_SPEAKER` | Ergänzt eine Figur mit diesem Namen. |
| `MISSING_JUMP_TARGET` | Legt das fehlende Label mit `return` an. |
| `MISSING_CALL_TARGET` | Legt das fehlende Label mit `return` an. |

Der Editor bietet über den Language Server eigene Korrekturen an:

| Korrektur | Wirkung |
| :--- | :--- |
| `Label '<Name>' anlegen` | Legt ein fehlendes Label an. |
| `Tippfehler korrigieren: <Name>` | Ersetzt den Namen durch einen ähnlichen, vorhandenen. |
| `Import hinzufügen: from <Modul> import <Name>` | Ergänzt den Import. |
| `Imports organisieren` | Sortiert die Importe. |
| `Makro expandieren` | Ersetzt den Makroaufruf durch seinen Inhalt. |

## Laufzeitfehler

Laufzeitfehler entstehen erst beim Spielen. Die Texte stehen in den [Laufzeittabellen](diagnostics-parser-errors.md#laufzeit-skript-und-ausdrücke).

### Exceptions

Eine Exception ist ein Fehlerobjekt von Java. Der Klassenname steht am Anfang der Fehlerausgabe.

| Exception | Wann sie auftritt | Was du tust |
| :--- | :--- | :--- |
| `KagayakiException` | Oberklasse der Engine-Fehler. Trägt einen Fehlercode. | Lies Code und Text. |
| `VJavaParseException` | Eine Datei hat einen Syntaxfehler. Code `VJAVA_PARSE_ERROR`. | Korrigiere die genannte Zeile. |
| `VJavaCompileException` | `javac`, der Java-Compiler, lehnt einen Java-Block ab. Code `VJAVA_COMPILE_ERROR`. | Korrigiere den Java-Code. |
| `VJavaDiagnostic.CompilationFailure` | Die Kernsprache hat Typfehler. | Behebe alle Fehler der Liste. |
| `ScriptExecutionException` | Eine Anweisung oder Rechnung im Skript scheitert. | Prüfe die genannte Zeile. |
| `ContractViolationException` | Eine Bedingung einer Funktion der Kernsprache ist verletzt. | Prüfe die übergebenen Werte. |
| `GameFault` | Eine eigene Java-Klasse wirft eine Exception. | Suche die Ursache im Teil `Caused by`. |
| `SaveCorruptionException` | Ein Spielstand ist beschädigt. Code `SAVE_CORRUPTION`. | Nutze einen anderen Spielstand. |
| `CorruptSaveHeaderException` | Der Kopf eines Spielstands ist beschädigt. | Nutze einen anderen Spielstand. |
| `StreamTamperException` | Verschlüsselte Daten wurden verändert. | Stelle die Datei aus einer Sicherung her. |
| `VpakIntegrityException` | Ein `.vpak`-Archiv ist beschädigt oder verändert. | Exportiere neu. |
| `KshaderException` | Eine `.kshader`-Datei ist fehlerhaft. Der Text beginnt mit `kshader Zeile <Zahl>:`. | Korrigiere die Zeile im Shader. |
| `KernelCycleException` | Engine-Module hängen im Kreis voneinander ab. | Löse den Kreis in deinen Modulen auf. |
| `SchedulerCycleException` | Systeme verlangen eine Reihenfolge im Kreis. | Ändere die Reihenfolge. |
| `PluginSecurityException` | Ein Plugin darf nicht geladen werden. | Prüfe Signatur und Rechte. |
| `ModManifestException` | `mod.toml` ist ungültig. | Korrigiere die Datei. |
| `ModCapabilityException` | Ein Mod nutzt ein Recht, das er nicht hat. | Trage das Recht in `mod.toml` ein. |
| `BtCompileException` | Ein Verhaltensbaum ist ungültig. | Korrigiere den Baum. |
| `AiAccessDeniedException` | Für eine Anfrage an einen KI-Dienst ist kein Anbieter freigegeben. | Gib im Projekt einen Anbieter frei. |
| `XrException` | Ein Fehler bei VR-Geräten. | Prüfe Gerät und Treiber. |
| `QuotaExceededException` | Der Speicherplatz der Plattform ist voll. | Schaffe Platz oder lösche Spielstände. |
| `StoreSdkException` | Die Anbindung an einen Store schlägt fehl. | Prüfe, ob der Store läuft. |
| `NativeIntegrityException` | Eine Systembibliothek hat eine falsche Prüfsumme. | Lade die Bibliothek neu. |
| `VfxFormatException` | Eine Effektdatei ist fehlerhaft. | Korrigiere die Datei. |

Die Paketpfade der Klassen stehen im [Verzeichnis der Exceptions](api/pakete/exceptions.md).

### Gesperrte Aufrufe in eigenen Java-Klassen

Eigene Java-Klassen sind `.java`-Dateien im Projekt. Vor dem Übersetzen durchsucht die Engine sie nach gesperrten Namen. Bei einem Fund bricht der Start mit `VJavaCompileException` ab. Gesperrt sind:

- Dateien: `java.io.File`, `java.io.FileInputStream`, `java.io.FileOutputStream`, `java.io.FileWriter`, `java.io.FileReader`, `java.io.RandomAccessFile`, `java.nio.file.`
- Prozesse: `Runtime.getRuntime`, `ProcessBuilder`, `System.exit`, `System.load`
- Netzwerk: `java.net.Socket`, `java.net.ServerSocket`, `java.net.URL`, `java.net.HttpURLConnection`, `java.net.http.`
- Reflexion: `Class.forName`, `java.lang.reflect.`

Du hebst die Sperre mit `"java": {"fullAccess": true}` in `project.vjava.json` auf. Für Java-Blöcke mit `@->{ }<<` gilt die Sperre nicht. Mehr dazu unter [Eingebettetes Java](api/embedded-java-scope.md#sperren-1).

### Grenzen beim Ausführen

| Grenze | Wert | Abhilfe |
| :--- | :--- | :--- |
| Durchläufe von `while` und `repeat` | 1000 | Verkürze die Schleife oder prüfe ihre Bedingung. |
| Anweisungen ohne Pause | 100000 | Baue Dialog, Menü oder `pause` ein. |
| Verschachtelte `call` | 128 | Beende Unterlabels mit `return`. |

## Fehler einer Stelle zuordnen

| Quelle | Form | Hinweis |
| :--- | :--- | :--- |
| Parser | `[<Datei>:<Zeile>] <Text>` | Der Pfad gilt ab dem Projektordner. |
| Parser der Kernsprache | `[<Datei>:<Zeile>] <Text> (Spalte <Zahl>)` | Die Spalte zählt ab 1. |
| Typprüfung der Kernsprache | `<Datei>:<Zeile>:<Spalte>: <Schweregrad> <Code>: <Text>` | Ein Fehler je Zeile. |
| Java-Block | `[<Block>] <Datei>:<Zeile>:<Spalte> (<Art>): <Text>` | Die Zeile gehört zur `.vjava`-Datei. Die Spalte zählt im erzeugten Code. |
| Laufzeit im Java-Block | `Error executing VJava block '<Block>' (<Datei>:<Zeile>): <Text>` | Die Zeile ist der Beginn des Blocks. |
| Linter | `[<Schweregrad>] <Code> (<Datei>:<Zeile>): <Text>` | Zeile `0` heißt: Der Befund gilt für das ganze Projekt. |
| Story-Lint | `[<Schweregrad>] <Code> <Datei>:<Zeile>: <Text>` | |

Der Name eines Blocks verrät seine Stelle: `jb_main_vjava_L2_1` ist der erste Block, er beginnt in `main.vjava` in Zeile 2.

Bei `JAVA_COMPILE_ERROR` im Linter kann die Zeile um 1 zu niedrig sein, wenn der Code erst unter der Zeile mit `@->{` beginnt.

## Exitcodes

Der Exitcode ist die Zahl, mit der ein Programm endet. Skripte und CI-Systeme lesen daran Erfolg oder Fehler ab.

| Programm | `0` | `1` | `2` |
| :--- | :--- | :--- | :--- |
| `StudioCliRunner lint` | kein Fehler, Warnungen sind erlaubt | mindestens ein Fehler | falscher Aufruf |
| `StudioCliRunner preflight` | bereit | mindestens ein Fehler | falscher Aufruf |
| `StudioCliRunner story-lint` | kein Befund | mindestens ein Befund | falscher Aufruf |
| `NarrativeLintCli` | kein Fehler | mindestens ein Fehler | falscher Aufruf |
| `StudioCliRunner port` | kein Fehler | mindestens ein Fehler | falscher Aufruf |
| `FormatterCli` | alles formatiert | Dateien weichen ab oder sind fehlerhaft | falscher Aufruf |
| `VJavaPreCommitHooks` | Commit erlaubt | Commit blockiert | falscher Aufruf |
| `LicenseHeaderLint` | alle Köpfe vorhanden | Köpfe fehlen | falscher Aufruf |
| `VJavaLanguageServer` | nach `shutdown` und `exit` | Ende ohne `shutdown` | |
| `StandaloneMain` | Spiel regulär beendet | Syntaxfehler oder Abbruch durch eine Exception | |

Ein Testlauf mit `StandaloneMain --headless --smoke-test` prüft ohne `--start-label` nur das Hauptmenü. Fehler in Java-Blöcken, ein fehlendes Startlabel und sogar ein fehlender Projektordner enden dann mit `0`. Gib ein Label an, damit dein Skript wirklich läuft:

```bash
java -cp kagayaki-all.jar de.swfdtf.StandaloneMain --project meinspiel --headless --smoke-test --start-label start
```

## Siehe auch

- [Parser-, Compiler- und Laufzeitmeldungen](diagnostics-parser-errors.md)
- [Werkzeuge und Linting einrichten](../how-to/setup-tooling-and-linting.md)
- [Kommandozeile und Build-Tasks](cli-and-build-tasks.md)
- [Konfiguration und Dateiformate](config-and-file-formats.md)
