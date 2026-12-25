# Warum eine hybride Sprache

vJava verbindet eine kurze Skriptsprache für Geschichten mit echtem Java. Diese Seite erklärt, warum es beide Teile gibt, wo die Grenze liegt und wie du aus Ren'Py oder aus der Java-Welt umsteigst.

## Das Problem

Eine Visual Novel besteht zum größten Teil aus Text, Bildern und Verzweigungen. Dafür ist Java zu umständlich. Sobald aber ein Inventar, ein Kampf oder ein Minispiel dazukommt, wird eine reine Skriptsprache eng: Es fehlen Typen, Werkzeuge und Bibliotheken.

vJava (eine DSL, also eine Sprache für einen bestimmten Zweck) löst das mit drei Stufen. Du nimmst immer die einfachste, die reicht.

| Stufe | Wofür | Beispiel |
| :--- | :--- | :--- |
| Skript | Text, Bühne, Auswahl, einfache Variablen | `show mia happy`, `$ mut += 1` |
| Java-Block `@->{ ... }<<` | wenige Zeilen Logik mitten in der Szene | eine Berechnung mit Schleife |
| Eigene `.java`-Datei | Spielsysteme, die du testen willst | Klasse `Kampf` mit `@VJava`-Methoden |

## Dieselbe Aufgabe in drei Stufen

Als Skript:

```vjava
default mut = 0

label start:
    $ mut += 1
    "Dein Mut ist jetzt [mut]."
    if mut >= 1:
        "Du traust dich."
    return
```

Mit einem Java-Block:

```vjava
default mut = 0

label start:
    @->{
        int alt = state.getInt("mut", 0);
        state.set("mut", Math.min(10, alt + 1));
    }<<
    "Dein Mut ist jetzt [mut]."
    return
```

Als eigene Klasse in der Datei `Held.java`:

```java
import de.swfdtf.game.*;

public class Held {
    @Save int mut;

    @VJava public int staerken(int wert) {
        mut = Math.min(10, mut + wert);
        return mut;
    }
}
```

Im Skript bindest du sie mit `@Java import {Held}` am Dateianfang ein und rufst `Held.staerken(1)` auf. Die Anleitung steht unter [Java einbetten](../how-to/embed-java.md).

## Wie die Teile zusammenfinden

```mermaid
flowchart LR
    V[".vjava-Skript"] --> P["VJavaParser"]
    P --> A["Anweisungen"]
    P --> B["Java-Blöcke"]
    J["eigene .java-Dateien"] --> G["Prüfung und Übersetzung"]
    B --> C["JavaBlockCompiler"]
    A --> R["ScriptRuntime"]
    C --> R
    G --> R
    R <--> S["StateStore: gemeinsame Variablen"]
```

Der gemeinsame Treffpunkt ist der `StateStore`, der Speicher der Skriptvariablen. Ein Block sieht dieselben Werte wie das Skript. Eigene Klassen erreichen sie über `Game`. Was dort liegt, wird gespeichert und beim Zurückrollen wiederhergestellt.

## Entscheidungen und ihr Preis

| Entscheidung | Gewinn | Preis |
| :--- | :--- | :--- |
| Einrückung statt Klammern im Skript | Text bleibt gut lesbar. | Falsche Einrückung ist ein Fehler. |
| Klare Grenze `@->{` und `}<<` | Im Block gilt normales Java 21, ohne Sonderregeln. | Zwei Schreibweisen in einer Datei. |
| Blöcke werden beim Laden übersetzt | Tippfehler fallen sofort auf, mit Datei und Zeile. | Zum Entwickeln brauchst du ein JDK. Ein ausgeliefertes Spiel enthält die fertigen Klassen. |
| Ausdrücke im Skript wertet ein eigener Auswerter aus | Bedingungen funktionieren überall gleich, auch im Browser. | Es ist nicht der volle Sprachumfang von Java. Er lehnt außerdem Zugriffe auf Reflection und Systemklassen ab. |
| Eigene Klassen sprechen nur mit `de.swfdtf.game` | Die Schnittstelle bleibt stabil und läuft auch im Browser. | Interne Klassen der Engine sind ohne vollen Zugriff nicht erreichbar. |
| Blöcke sehen die Engine direkt | Du kommst an alles heran. | Blöcke haben volle Rechte und können bei einem Versionswechsel brechen. |

**Faustregel:** Schreib Blöcke nur für wenige Zeilen. Was länger ist oder einen eigenen Zustand hat, gehört in eine eigene Klasse. Die Entscheidung für die stabile Schnittstelle erklärt [ADR-0006](../adr/0006-api-fuer-eigene-java-klassen.md).

## Brücke für Ren'Py-Entwickler

Vieles heißt gleich. Der wichtigste Unterschied: Statt Python steht Java oder ein vJava-Ausdruck.

| Ren'Py | vJava | Unterschied |
| :--- | :--- | :--- |
| `define e = Character("Eileen")` | `define e = Character("Eileen")` | gleich |
| `default punkte = 0` | `default punkte = 0` | gleich |
| `True`, `False`, `None` | `true`, `false`, `null` | `Character(None)` für den Erzähler gibt es auch hier |
| `label start:` | `label start:` | Fehlt ein `return` oder `jump` am Ende, ergänze es. Der Importer schreibt den Übergang als `jump` aus. |
| `e "Hallo"` | `e "Hallo"` | gleich |
| `scene bg raum with fade` | `scene bg raum with fade` | gleich |
| `show eileen happy at left` | `show eileen happy at left` | gleich |
| `menu:` | `menu:` | gleich; dazu Zeitlimit möglich |
| `jump`, `call`, `return` | `jump`, `call`, `return` | gleich |
| `$ punkte += 1` | `$ punkte += 1` | rechts steht ein vJava-Ausdruck, kein Python |
| `python:` | `@->{ ... }<<` | Java statt Python |
| `init python:` mit Klasse | eigene `.java`-Datei | Klasse mit `@VJava`-Methoden |
| `play music "a.ogg" fadein 1.0` | `play music "a.ogg" fadein 1.0` | nur Ogg Vorbis und WAV |
| `persistent.x` | `persistent.x` | bleibt über Spielstände hinweg erhalten |
| `screen name():` | `screen name():` | eigener Bausteinsatz, siehe [UI-Elemente](../reference/ui/elements.md) |
| `renpy.pause(1)` | `pause 1` | Anweisung statt Funktion |
| `game/` | Projektordner mit `project.vjava.json` | siehe [Assets und Konventionen](../reference/assets-and-conventions.md) |
| `.rpyc`, `.rpa` | `.vpak` | Paketformat der Engine |

```vjava
define e = Character("Eileen", color="#c8ffc8")
default punkte = 0

label start:
    e "Hallo."
    menu:
        "Freundlich antworten":
            $ punkte += 1
            e "Das freut mich."
        "Schweigen":
            e "Na gut."
    return
```

### Der Ren'Py-Importer

`RenPyImporter.convertProject(gameDir, target)` übersetzt den Ordner `game/` eines Ren'Py-Projekts. Er ist eine Java-Methode. Es gibt weder einen Kommandozeilenbefehl noch einen Knopf im Studio dafür.

| Ren'Py-Inhalt | Ergebnis |
| :--- | :--- |
| `define`, `Character`, `default`, `image` | übersetzt |
| Labels, `jump`, `call`, `return` | übersetzt; Durchfallen ins nächste Label wird zu `jump` |
| Dialoge | übersetzt; Bildattribute vor dem Text fallen mit Warnung weg |
| `menu` | übersetzt; die Überschrift wird zur Zeile davor |
| `if`, `elif`, `else`, `while` | übersetzt |
| `scene`, `show`, `hide`, `with` | übersetzt; `as`, `behind`, `onlayer`, `zorder` fallen mit Warnung weg |
| `play`, `queue` | nur Ogg und WAV; bei anderen Formaten muss eine gleichnamige `.ogg` vorhanden sein |
| einfache `$`-Zuweisungen | übersetzt |
| Python-Blöcke | als auskommentierter Hinweis in einem leeren Java-Block; du schreibst die Logik neu |
| Label-Parameter und ATL-Blöcke | fallen mit Warnung weg |
| `gui.rpy`, `screens.rpy`, `options.rpy`, `testcases.rpy` | nicht übersetzt; aus den Optionen wird nur der Titel gelesen |
| alle übrigen Anweisungen | als Kommentar übernommen |
| Bilder | PNG und JPG werden kopiert |

Rechne also damit, dass Text und Verzweigungen ankommen. Oberfläche, Animationen und Python-Logik baust du neu.

## Weitere Importer

Auch diese Importer sind nur Java-Methoden ohne Befehl und ohne Knopf im Studio.

| Quelle | Methode | Was ankommt | Was fehlt |
| :--- | :--- | :--- | :--- |
| Twine (Twee 3, HTML aus Twine 2) | `TwineImporter.importStory` | Passagen als Labels, Links als Menü | Makros nur als Kommentar; fehlende Passagen werden Platzhalter |
| Fountain (Drehbuch) | `FountainImporter.importScript` | Szenen als Labels in fester Reihenfolge, Figuren als Sprecher, Handlung als Erzähltext | Regieanweisungen in Klammern, Übergänge, Abschnitte nur als Kommentar; Titelseite und Notizen entfallen |
| Ink, Quelltext `.ink` | `NarrativeScriptImporter.importScript` | Knots, Stitches, Auswahlen mit Bedingung, Gathers, Diverts, Tunnel, `VAR`, `CONST`, einfache Bedingungen | Sequenzen, Fallback-Auswahlen, Funktionen, Threads, Listen: werden gemeldet |
| Ink, übersetzt `.ink.json` ab Version 20 | `InkJsonTranspiler.transpile` | Text, Auswahlen, Variablen, Sprünge | Sequenzen, Besuchszähler, Listen, Fallback-Auswahlen: werden gemeldet |
| Yarn Spinner `.yarn` | `YarnImporter.importYarn` | Knoten, Optionen, `if`, `set`, `declare`, `jump`, `stop` | `wait` und eigene Befehle nur als Kommentar |

`NarrativeScriptImporter` wählt nach der Dateiendung `.yarn`, `.ink.json` oder `.ink` den passenden Importer. Prüfe das Ergebnis immer mit dem Linter, siehe [Diagnosen](../reference/diagnostics-and-lints.md).

## Brücke für Java-Entwickler

| Du kennst | In vJava | Hinweis |
| :--- | :--- | :--- |
| `main` | `label start:` | das Startlabel steht in `project.vjava.json` |
| Methode aufrufen | `call label` | Rückgabewert über `return wert` |
| Feld | `default name = wert` | landet im Spielstand |
| `final`-Konstante | `define name = wert` | nicht im Spielstand gedacht |
| `if`, `while` | `if`, `while` | mit Doppelpunkt und Einrückung |
| `Thread.sleep` | `pause 1` oder `Await` | blockiere nie den Thread |
| Hauptschleife | `@EveryFrame` | läuft 60-mal pro Sekunde Spielzeit |
| Listener | `@OnClick`, `@OnZone`, `@OnLabel` | Methode mit Annotation genügt |
| Serialisierung | `@Save` | nur Typen, die der Spielstand kennt |
| `Graphics2D` | `@Draw` mit `GameCanvas` | `java.awt` ist nicht vorgesehen |
| `new Thread` | nicht erlaubt in eigenen Klassen ohne vollen Zugriff | der Spielcode läuft auf einem Thread |
| JAR im Klassenpfad | `lib/` und `"java": {"fullAccess": true}` | mit vollen Rechten, siehe [Sicherheit](persistence-and-security.md) |

Drei Gewohnheiten, die hier schaden:

1. **Warten im Code.** Eine Schleife, die auf etwas wartet, friert das Spiel ein. Gib stattdessen ein `Await` zurück.
2. **Zustand in `static`-Feldern.** Er wird weder gespeichert noch zurückgerollt. Nutze `@Save` oder Skriptvariablen.
3. **Aktionen mit Außenwirkung in Blöcken.** Nach dem Zurückrollen läuft derselbe Block noch einmal.

## Zwei Schichten der Sprache

Die Laufzeit arbeitet mit `VJavaParser`. Daneben gibt es eine typisierte Kernsprache mit eigener Prüfung, die der Linter verwendet. Was davon zur Laufzeit wirkt, steht unter [Kernsprache](../reference/statements/kernsprache.md). Die formale Grammatik liegt in [VJAVA_EBNF.md](../VJAVA_EBNF.md).

## Siehe auch

- [Spickzettel](../reference/vjava-cheatsheet.md)
- [Umstieg von Version 1 auf 2](../MIGRATION_V1_V2.md)
- [Zugriff in Java-Blöcken](../reference/api/embedded-java-scope.md)
- [Architektur](architecture.md)
