# Audio

Diese Seite beschreibt die Anweisungen für Musik, Geräusche und Stimmen sowie die Deklarationen für Musikgraphen, DSP-Busse, Audiozonen, Mischeinstellungen, Stimmengruppen und Raumakustik. DSP steht für digitale Signalverarbeitung, also Filter und Effekte.

## Was im Spiel wirklich läuft

| Element | Wirkung im Spiel |
| :--- | :--- |
| `play`, `queue`, `stop`, `voice` | Ja. Sie spielen, reihen ein, stoppen und sprechen. |
| `music_graph` mit `state`, `transition`, `stinger` | Nein. Der Parser liest sie, der Linter prüft sie. Es erklingt nichts. |
| `dsp_bus` | Nein. Parser und Linter prüfen ihn. Aus Java baut `AudioBusMatrix.fromDeclarations` daraus Busse, die Engine schließt sie nicht an. |
| `dsp_node` | Nein. Er wird nur gelesen. Auch die Java-API erzeugt daraus keinen Effekt. |
| `audio_zone` | Nein. Sie wird nur gelesen. |
| `audio_snapshot`, `apply_snapshot` | Ja. Sie ändern die Lautstärke der Kanäle. |
| `polyphony_group`, `@audio_material`, `@audio_portal` | Nein. Sie werden nur gelesen. |

Für Musik, die auf das Spiel reagiert, nimm heute `play music "…" crossfade <s>` an den passenden Stellen.

## Kanäle

Ein Kanal spielt eine Datei auf einmal. Ein neues `play` auf demselben Kanal ersetzt die alte Datei.

| Kanal | Zweck | Wiederholt sich ohne Angabe | Lautstärkeregler |
| :--- | :--- | :--- | :--- |
| `music` | Hintergrundmusik | Ja | Musik |
| `ambient` | Umgebungsgeräusche | Ja | Umgebung |
| `sound` | Geräusche | Nein | Geräusche |
| `voice` | Sprache | Nein | Stimme |
| eigener Name | weitere Kanäle, etwa `sfx2` | Nein | Geräusche |

- Kanalnamen unterscheiden Groß- und Kleinschreibung nicht. Schreibe sie ohne Anführungszeichen.
- Die Lautstärke ist Gesamtlautstärke mal Kanalregler mal `volume`.
- Spricht der Kanal `voice`, werden `music` und `ambient` am Desktop auf 35 % gesenkt. Das Absenken dauert 0,12 s, das Anheben 0,45 s. Im Browser gibt es diese Absenkung nicht.
- Zwei Geräusche gleichzeitig brauchen zwei Kanäle.

## Formate und Pfade

- Gespielt werden Ogg Vorbis (`.ogg`) und WAV (`.wav`). `.mp3`, `.flac`, `.aac` und `.m4a` meldet der Linter als `UNSUPPORTED_AUDIO_FORMAT`.
- Der Pfad gilt relativ zum Projekt oder zu `assets/`. Gibt es eine Fassung für die gewählte Sprache, geht sie vor.
- Ein Name ohne `/` und ohne Endung wird in `assets/audio/` gesucht, und zwar in den Ordnern `bgm`, `music`, `sfx`, `sound`, `ambient`, `voice` (in dieser Reihenfolge), jeweils erst als `.ogg`, dann als `.wav`.
- Statt eines Pfads geht auch der Name eines Audio-Cues, der aus Java in der `AudioCueRegistry` angemeldet ist.
- Eine fehlende Datei gibt eine Warnung im Protokoll. Das Spiel läuft weiter.

Einzelheiten stehen in [Assets und Konventionen](../assets-and-conventions.md).

## `play`

**Kategorie:** Audio | **Kontext:** Label | **Visual-Graph-Support:** Nein | **AST-Knoten:** `PlayStatement`

### Kurzbeschreibung

Startet eine Audiodatei auf einem Kanal.

### Syntax

```text
play <kanal> "<datei>" [loop|noloop] [fadein <s>|crossfade <s>] [volume <v>] [loop_start_sec <s>]
```

Die Optionen dürfen in beliebiger Reihenfolge stehen.

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| Kanal | positional | Wort | Ja | keiner | `music`, `ambient`, `sound`, `voice` oder ein eigener Name |
| Datei | positional | Pfad oder Kurzname | Ja | keiner | die Audiodatei |
| `loop` | Schalter | ohne Wert | Nein | an bei `music` und `ambient` | wiederholt die Datei |
| `noloop` | Schalter | ohne Wert | Nein | an bei allen anderen Kanälen | spielt die Datei einmal |
| `fadein` | benannt | feste Zahl ab 0, Sekunden | Nein | `0` | Einblenden. Läuft auf dem Kanal schon etwas, wird überblendet. |
| `crossfade` | benannt | feste Zahl ab 0, Sekunden | Nein | `0` | dasselbe wie `fadein` |
| `volume` | benannt | feste Zahl, wirksam 0 bis 1 | Nein | `1.0` | Lautstärke dieser Datei. Werte außerhalb werden auf 0 oder 1 begrenzt. |
| `loop_start_sec` | benannt | feste Zahl ab 0, Sekunden | Nein | `0` | Stelle, an der die Wiederholung beginnt. So spielt ein Vorspann nur einmal. |

Stehen `loop` und `noloop` oder `fadein` und `crossfade` beide da, gilt die letzte Angabe.

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt:** sofort. Das Skript wartet nicht auf das Ende.
- **Nebeneffekte:** Leert die Warteschlange des Kanals. Ohne Blende bricht die alte Datei sofort ab. Auf dem Kanal `music` wird das Stück im Musikraum freigeschaltet. Die Untertitel für Geräusche zeigen den Dateinamen kurz an.
- **Persistenz im Savegame:** Ein Spielstand enthält weder Musik noch Geräusche, nur die laufende Stimme mit ihrer Stelle. Rollback stellt dagegen alle Kanäle mit Datei, Stelle, Lautstärke und Wiederholung wieder her. Der Wert von `loop_start_sec` geht dabei verloren, danach beginnt die Wiederholung bei 0.

### Minimalbeispiel

<!-- verify: skip braucht Audiodateien im Projekt -->
```vjava
label start:
    play music "audio/bgm/theme.ogg" fadein 1.5 volume 0.8
    play sound "audio/sfx/tuer.wav"
    "Die Tür fällt zu."
    play music "audio/bgm/gefahr.ogg" crossfade 2 loop_start_sec 4.5
    "Etwas stimmt nicht."
```

### Typische Fehler und Hinweise

- Ohne Kanal meldet der Parser `Expected 'play <channel> "<asset>"'`.
- Eine unbekannte Option meldet `Unknown option in 'play' statement: …`.
- `volume 80` ist nicht 80 %, sondern volle Lautstärke. Schreibe `volume 0.8`.
- Variablen sind in `play` nicht möglich. Wähle die Datei mit `if` oder `match`.
- Fehlt die neue Datei, läuft die alte weiter. Die Warteschlange ist trotzdem leer.

### Siehe auch

- [`queue`](#queue), [`stop`](#stop), [Kanäle](#kanäle)

## `queue`

**Kategorie:** Audio | **Kontext:** Label | **Visual-Graph-Support:** Nein | **AST-Knoten:** `QueueStatement`

### Kurzbeschreibung

Reiht Dateien hinter der laufenden Datei eines Kanals ein.

### Syntax

```text
queue <kanal> "<datei>" ["<datei>"]
queue <kanal> ["<datei>", "<datei>"]
queue <kanal>:
    "<datei>"
    "<datei>"
```

In der ersten Form dürfen beliebig viele Dateien folgen, mit Leerzeichen oder Komma getrennt. Die zweite Form ist eine Liste in eckigen Klammern. Im Block steht je Zeile eine Datei, ein Komma am Zeilenende ist erlaubt.

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| Kanal | positional | Wort | Ja | keiner | wie bei `play` |
| Dateien | variadisch | Pfade oder Kurznamen | Ja, mindestens eine | keiner | werden der Reihe nach gespielt |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt:** Eine Datei startet, sobald der Kanal frei ist. Ist er schon frei, beginnt die erste sofort.
- **Nebeneffekte:** Jede eingereihte Datei spielt einmal, ohne Blende und mit voller Dateilautstärke.
- **Persistenz im Savegame:** Die Warteschlange wird nicht gespeichert. Auch Rollback stellt sie nicht wieder her.

### Minimalbeispiel

<!-- verify: skip braucht Audiodateien im Projekt -->
```vjava
label start:
    play music "audio/bgm/vorspann.ogg" noloop
    queue music:
        "audio/bgm/strophe.ogg"
        "audio/bgm/refrain.ogg"
    "Die Stücke spielen nacheinander."
```

### Typische Fehler und Hinweise

- `play music` wiederholt sich ohne Angabe. Dahinter kommt die Warteschlange nie an die Reihe. Schreibe `noloop`.
- `play` und `stop` auf demselben Kanal leeren die Warteschlange.
- Ohne Datei meldet der Parser `Expected at least one asset path in 'queue' statement`.

### Siehe auch

- [`play`](#play)

## `stop`

**Kategorie:** Audio | **Kontext:** Label | **Visual-Graph-Support:** Nein | **AST-Knoten:** `StopStatement`

### Kurzbeschreibung

Hält einen Kanal oder alle Kanäle an.

### Syntax

```text
stop <kanal> [fadeout <s>]
stop all [fadeout <s>]
```

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| Kanal | positional | Wort oder `all` | Ja | keiner | Kanal zum Anhalten. `all` meint jeden Kanal. |
| `fadeout` | benannt | feste Zahl, Sekunden | Nein | `0` | Ausblenden. Negative Werte zählen als 0. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt:** sofort. Das Skript wartet nicht auf das Ausblenden.
- **Nebeneffekte:** Leert die Warteschlange. Beim Kanal `voice` endet auch das Absenken der Musik.
- **Persistenz im Savegame:** Rollback stellt die Kanäle wieder her. Ein Spielstand enthält nur die Stimme.

### Minimalbeispiel

```vjava
label start:
    "Die Musik wird leiser."
    stop music fadeout 2.0
    stop all
    "Stille."
```

### Typische Fehler und Hinweise

- Weitere Angaben melden `Invalid options in 'stop' statement: …`.
- `stop all` direkt hinter einem Ausblenden beendet dieses sofort.

### Siehe auch

- [`play`](#play)

## `voice`

**Kategorie:** Audio | **Kontext:** Label | **Visual-Graph-Support:** Nein | **AST-Knoten:** `VoiceStatement`

### Kurzbeschreibung

Spielt eine Sprachaufnahme und verbindet sie mit der nächsten Dialogzeile.

### Syntax

```text
voice "<datei>"
```

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| Datei | positional | Pfad oder Kurzname | Ja | keiner | die Aufnahme |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt:** sofort auf dem Kanal `voice`, einmal und mit voller Dateilautstärke.
- **Nebeneffekte:** Eine laufende Stimme wird ersetzt. Musik und Umgebung werden am Desktop abgesenkt. Die nächste Dialogzeile merkt sich die Datei.
- **Persistenz im Savegame:** Wird gespeichert, solange sie läuft. Nach dem Laden spricht sie an derselben Stelle weiter.

### Minimalbeispiel

<!-- verify: skip braucht eine Audiodatei im Projekt -->
```vjava
define mira = Character("Mira", color="#ffcc88")

label start:
    voice "audio/voice/mira_001.ogg"
    mira "Da bist du ja endlich."
```

### Typische Fehler und Hinweise

- `voice` gehört direkt vor die Dialogzeile.
- Optionen gibt es nicht. Alles nach `voice` gilt als Pfad. Für Lautstärke oder Blende nimm `play voice "<datei>" volume <v>`.
- Das Weiterblättern hält die Aufnahme nicht an. Sie läuft zu Ende oder bis zur nächsten Stimme. Mit `stop voice` beendest du sie.

### Siehe auch

- [`play`](#play), [Dialog und Text](dialog-und-text.md)

## Regeln der Audio-Deklarationen

Die folgenden Blöcke stehen auf oberster Ebene, nicht in einem Label. Für alle gilt:

- Eine Eigenschaft ist eine Zeile aus Name und Werten, getrennt durch Leerzeichen: `cutoff 8000`. Es gibt kein `=`.
- Der Parser prüft Aufbau und Verweise. **Namen und Werte der Eigenschaften prüft er nicht.** Jeder Name ist erlaubt, auch ein Tippfehler. Unten steht, welche Namen irgendein Teil der Engine auswertet.
- Texte mit Leerzeichen, `:` oder `->` brauchen doppelte Anführungszeichen.
- Ein Kopf mit `:` braucht einen eingerückten Block, ein Block braucht `:` am Kopf.
- Eingebettetes Java ist in diesen Blöcken nicht erlaubt.
- Nichts davon steht im Spielstand.

Aus Java liest `VJavaAudioDslParser.parse(datei, quelltext)` die Deklarationen, `VJavaAudioAst.print(liste)` schreibt sie einheitlich zurück.

## `music_graph`

**Kategorie:** Audio | **Kontext:** oberste Ebene | **Visual-Graph-Support:** Nein | **AST-Knoten:** `MusicGraphDecl`

### Kurzbeschreibung

Beschreibt Musik als Zustände und Übergänge. **Wird nur gelesen und vom Linter geprüft. Im Spiel erklingt nichts.**

### Syntax

```text
music_graph <name>:
    [<eigenschaft> <werte>]
    state <name>[:]
    stinger <name> ["<datei>"][:]
    transition <von> -> <nach> [on <auslöser>][:]
```

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| Name | positional | Wort | Ja | keiner | Name des Graphen |
| `initial` | Eigenschaft | Name eines Zustands | Nein | erster Zustand | Startzustand. Der Linter prüft von hier die Erreichbarkeit. |
| `tempo` | Eigenschaft | Zahl | Nein | keiner | übliche Angabe für Schläge je Minute. Wird nirgends ausgewertet. |
| `meter` | Eigenschaft | etwa `4/4` | Nein | keiner | übliche Angabe für die Taktart. Wird nirgends ausgewertet. |
| `state` | Unterblock | siehe [`state`](#state) | Nein | keiner | Musikzustand |
| `transition` | Unterblock | siehe [`transition`](#transition) | Nein | keiner | Übergang |
| `stinger` | Unterblock | siehe [`stinger`](#stinger) | Nein | keiner | kurzer Akzent |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt:** keiner. Geprüft wird beim Laden und beim Lint.
- **Persistenz im Savegame:** Keine.

Der Linter meldet:

| Code | Schwere | Bedeutung |
| :--- | :--- | :--- |
| `MISSING_STEM_FILE` | Fehler | Datei eines `stem` oder `stinger` fehlt |
| `STEM_SAMPLE_RATE_MISMATCH` | Fehler | Stems des Graphen haben verschiedene Abtastraten |
| `STEM_DURATION_MISMATCH` | Fehler | Stems eines Zustands sind mehr als 0,002 s verschieden lang |
| `UNREACHABLE_MUSIC_STATE` | Warnung | Zustand ist vom Startzustand aus nicht erreichbar |

### Minimalbeispiel

```vjava
music_graph wald:
    tempo 112
    meter 4/4
    initial ruhig
    state ruhig
    state gefahr
    transition ruhig -> gefahr on "gegner_gesehen":
        quantize bar
        fade 2.0
    transition gefahr -> ruhig on "gegner_weg"

label start:
    "Der Musikgraph ist beschrieben, spielt aber nicht."
```

### Typische Fehler und Hinweise

- Doppelte Namen melden `Duplicate music state '…'` und `Duplicate stinger '…'`.
- Lass dich vom fehlerfreien Lint nicht täuschen: Ohne `play` bleibt es still.

### Siehe auch

- [`play`](#play), [Diagnosen und Lints](../diagnostics-and-lints.md)

## `state`

**Kategorie:** Audio | **Kontext:** in `music_graph` | **Visual-Graph-Support:** Nein | **AST-Knoten:** `MusicStateDecl`

### Kurzbeschreibung

Ein Zustand des Musikgraphen mit seinen Stems. Ein Stem ist eine einzelne Tonspur, etwa nur das Schlagzeug. **Nur gelesen und geprüft.**

### Syntax

```text
state <name>
state <name>:
    stem "<datei>" [<werte>]
    <eigenschaft> <werte>
```

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| Name | positional | Wort, je Graph einmal | Ja | keiner | Name des Zustands |
| `stem` | Eigenschaft, mehrfach | Pfad, danach freie Werte wie `gain -3.0` | Nein | keiner | Tonspur. Der Linter prüft Datei, Abtastrate und Länge. Weitere Werte wertet nichts aus. |
| `loop` | Eigenschaft | etwa `true` | Nein | keiner | übliche Angabe für Wiederholung. Wird nirgends ausgewertet. |

### Laufzeit-, Event- und Savegame-Verhalten

Keine Wirkung im Spiel, nichts im Spielstand.

### Minimalbeispiel

<!-- verify: skip braucht Audiodateien im Projekt -->
```vjava
music_graph wald:
    state ruhig:
        stem "audio/bgm/wald_flaeche.ogg" gain -3.0
        stem "audio/bgm/wald_floete.ogg"
        loop true

label start:
    "Still."
```

### Typische Fehler und Hinweise

- Alle Stems eines Zustands müssen gleich lang sein, alle Stems des Graphen dieselbe Abtastrate haben.

### Siehe auch

- [`music_graph`](#music_graph)

## `transition`

**Kategorie:** Audio | **Kontext:** in `music_graph` | **Visual-Graph-Support:** Nein | **AST-Knoten:** `TransitionDecl`

### Kurzbeschreibung

Beschreibt den Wechsel zwischen zwei Zuständen. **Nur gelesen und geprüft.**

### Syntax

```text
transition <von> -> <nach>
transition <von> -> <nach> on <auslöser>:
    <eigenschaft> <werte>
```

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| von | positional | Zustand oder `*` | Ja | keiner | Ausgangszustand, `*` steht für jeden |
| nach | positional | Zustand | Ja | keiner | Zielzustand |
| `on` | Schlüsselwort | Wort oder Text | Nein | kein Auslöser | Name des Auslösers. Es gibt keine Anweisung, die ihn sendet. |
| `stinger` | Eigenschaft | Name eines `stinger` | Nein | keiner | Akzent zum Übergang. Der Parser prüft, ob es ihn gibt. |
| `quantize` | Eigenschaft | etwa `bar` oder `beat` | Nein | keiner | übliche Angabe für den Wechsel am Takt oder Schlag. Wird nirgends ausgewertet. |
| `fade` | Eigenschaft | Zahl | Nein | keiner | übliche Angabe für die Blende in Sekunden. Wird nirgends ausgewertet. |

### Laufzeit-, Event- und Savegame-Verhalten

Keine Wirkung im Spiel, nichts im Spielstand. Übergänge mit `*` machen ihr Ziel für den Linter immer erreichbar.

### Minimalbeispiel

```vjava
music_graph kampf:
    state suche
    state angriff
    state sieg
    stinger schlag
    transition suche -> angriff on "treffer":
        quantize beat
        stinger schlag
    transition * -> sieg on "gewonnen"

label start:
    "Drei Zustände, zwei Übergänge."
```

### Typische Fehler und Hinweise

- `Transition references unknown state '…'` heißt: Der Zustand fehlt im selben Graphen. Die Reihenfolge im Block ist egal.
- `Transition references unknown stinger …` heißt: Der Stinger fehlt oder es steht mehr als ein Name da.

### Siehe auch

- [`state`](#state), [`stinger`](#stinger)

## `stinger`

**Kategorie:** Audio | **Kontext:** in `music_graph` | **Visual-Graph-Support:** Nein | **AST-Knoten:** `StingerDecl`

### Kurzbeschreibung

Benennt einen kurzen musikalischen Akzent. **Nur gelesen und geprüft.**

### Syntax

```text
stinger <name> ["<datei>"]
stinger <name> ["<datei>"]:
    <eigenschaft> <werte>
```

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| Name | positional | Wort, je Graph einmal | Ja | keiner | Name des Stingers |
| Datei | positional | Pfad in Anführungszeichen | Nein | keine | Audiodatei. Der Linter prüft, ob sie da ist. |
| Eigenschaften | Zeilen | frei | Nein | keine | werden gelesen, aber nirgends ausgewertet |

### Laufzeit-, Event- und Savegame-Verhalten

Keine Wirkung im Spiel, nichts im Spielstand.

### Minimalbeispiel

```vjava
music_graph kampf:
    state suche
    stinger schlag:
        gain -2.0

label start:
    "Ein Stinger ohne Datei."
```

### Typische Fehler und Hinweise

- Einen kurzen Akzent im Spiel bekommst du heute mit `play sound "<datei>"`.

### Siehe auch

- [`transition`](#transition)

## `dsp_bus`

**Kategorie:** Audio | **Kontext:** oberste Ebene | **Visual-Graph-Support:** Nein | **AST-Knoten:** `DspBusDecl`

### Kurzbeschreibung

Beschreibt einen Mischbus: eine Sammelstelle, die mehrere Klänge gemeinsam regelt. **Die Engine schließt ihn nicht an.** Aus Java kannst du ihn mit `AudioBusMatrix` benutzen.

### Syntax

```text
dsp_bus <name> [-> <elternbus>]
dsp_bus <name> [-> <elternbus>]:
    <eigenschaft> <werte>
    dsp_node <art> <name>[:]
```

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| Name | positional | Wort | Ja | keiner | Name des Busses. `master` ist der Hauptbus. |
| Elternbus | nach `->` | Name eines Busses | Nein | `master` in der Java-API | Bus, in den dieser läuft |
| `gain` | Eigenschaft | Zahl in dB | Nein | `0` | Lautstärke. Ausgewertet von `AudioBusMatrix.fromDeclarations`. |
| `cutoff` | Eigenschaft | Zahl über 0 in Hz | Nein | `20000` | Grenzfrequenz des Tiefpasses. Ausgewertet von `AudioBusMatrix.fromDeclarations`. |
| `dsp_node` | Unterblock, mehrfach | siehe [`dsp_node`](#dsp_node) | Nein | keiner | Effekt in der Kette. Wird nicht ausgewertet. |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt:** keiner im Spiel.
- **Nebeneffekte:** Der Linter meldet Ringe als Fehler `AUDIO_GRAPH_CYCLE`.
- **Persistenz im Savegame:** Keine.

### Minimalbeispiel

```vjava
dsp_bus master
dsp_bus musik -> master:
    gain -6.0
    cutoff 8000

label start:
    "Zwei Busse sind beschrieben."
```

Aus Java:

```java
import de.swfdtf.audio.AudioBusMatrix;
import de.swfdtf.parser.VJavaAudioAst;
import de.swfdtf.parser.VJavaAudioDslParser;
import java.util.List;

static AudioBusMatrix busse(String quelltext) {
    List<VJavaAudioAst.DspBusDecl> liste = VJavaAudioDslParser.parse("busse.vjava", quelltext).stream()
            .filter(VJavaAudioAst.DspBusDecl.class::isInstance)
            .map(VJavaAudioAst.DspBusDecl.class::cast)
            .toList();
    return AudioBusMatrix.fromDeclarations(48000f, liste);
}
```

### Typische Fehler und Hinweise

- Ein Bus in sich selbst meldet `dsp_bus '…' cannot route into itself`.
- Einen unbekannten Elternbus meldet weder Parser noch Linter. Erst `fromDeclarations` wirft `IllegalArgumentException`.
- `gain` ist in Dezibel. `play … volume` ist dagegen ein Faktor von 0 bis 1.

### Siehe auch

- [`dsp_node`](#dsp_node), [Engine-API](../api/engine-api.md)

## `dsp_node`

**Kategorie:** Audio | **Kontext:** oberste Ebene, in `dsp_bus` | **Visual-Graph-Support:** Nein | **AST-Knoten:** `DspNodeDecl`

### Kurzbeschreibung

Beschreibt einen Effekt mit Art und Namen. **Wird nur gelesen. Kein Teil der Engine erzeugt daraus einen Effekt.**

### Syntax

```text
dsp_node <art> <name>
dsp_node <art> <name>:
    <parameter> <werte>
```

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| Art | positional | beliebiges Wort | Ja | keiner | Art des Effekts. Es gibt keine feste Liste, der Parser nimmt jedes Wort. |
| Name | positional | Wort, je Bus einmal | Ja | keiner | Name des Knotens |
| Parameter | Zeilen | frei | Nein | keine | werden gelesen, aber weder geprüft noch ausgewertet |

Üblich sind die Arten `lowpass`, `compressor` und `reverb`. Sie sind nur Bezeichnungen und haben keine festgelegten Parameter.

**DSP-Knoten der Java-API.** Echte Effekte gibt es als Klassen in `de.swfdtf.audio.DspNodes`. Du verbindest sie in Java mit `AudioGraphCompiler`. Sie haben keine Verbindung zu `dsp_node`:

| Klasse | Parameter im Konstruktor | Zur Laufzeit änderbar | Wirkung |
| :--- | :--- | :--- | :--- |
| `SineOscillator` | `sampleRate` (Hz, über 0), `frequencyHz` (Hz), `amplitude` (Faktor) | `PARAM_FREQUENCY` (Frequenz), `PARAM_GAIN` (Amplitude) | erzeugt einen Sinuston, der Eingang zählt nicht |
| `Gain` | `gain` (Faktor) | `PARAM_GAIN` | verstärkt oder senkt, mehrere Eingänge werden addiert |
| `Lowpass` | `sampleRate` (Hz), `cutoffHz` (10 Hz bis 49 % der Abtastrate, sonst begrenzt), `q` (Güte) | `PARAM_FREQUENCY` (Grenzfrequenz) | Tiefpass, dämpft Höhen |
| `SoftClip` | `drive` (Faktor vor der Sättigung) | `PARAM_GAIN` (`drive`) | begrenzt weich auf -1 bis 1 |

`PARAM_GAIN` hat den Wert 0, `PARAM_FREQUENCY` den Wert 1.

### Laufzeit-, Event- und Savegame-Verhalten

Keine Wirkung im Spiel, nichts im Spielstand.

### Minimalbeispiel

```vjava
dsp_bus musik -> master:
    dsp_node lowpass dumpf:
        cutoff 1200
    dsp_node compressor dichte:
        threshold -18
        ratio 3

label start:
    "Die Knoten sind nur beschrieben."
```

Ein echter Tiefpass aus Java:

```java
import de.swfdtf.audio.AudioGraphCompiler;
import de.swfdtf.audio.CompiledAudioGraph;
import de.swfdtf.audio.DspNodes;

static float[] gedaempfterTon() {
    AudioGraphCompiler graph = new AudioGraphCompiler();
    int ton = graph.addNode("ton", new DspNodes.SineOscillator(48000f, 440f, 0.5f));
    int filter = graph.addNode("filter", new DspNodes.Lowpass(48000f, 1200f, 0.707f));
    graph.connect(ton, filter);
    graph.setOutput(filter);
    CompiledAudioGraph fertig = graph.compile(512);
    float[] block = new float[512];
    fertig.renderBlock(block);
    return block;
}
```

### Typische Fehler und Hinweise

- `Expected 'dsp_node KIND NAME'` heißt: Art oder Name fehlt.
- Zwei Knoten mit demselben Namen in einem Bus melden `Duplicate dsp_node '…' in bus '…'`.

### Siehe auch

- [`dsp_bus`](#dsp_bus), [API-Pakete](../api/pakete/index.md)

## `audio_zone`

**Kategorie:** Audio | **Kontext:** oberste Ebene | **Visual-Graph-Support:** Nein | **AST-Knoten:** `AudioZoneDecl`

### Kurzbeschreibung

Beschreibt einen Bereich im Raum mit eigenem Klang. **Wird nur gelesen, ohne Prüfung und ohne Wirkung.**

### Syntax

```text
audio_zone <name>
audio_zone <name>:
    <eigenschaft> <werte>
```

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| Name | positional | Wort | Ja | keiner | Name der Zone |
| `bounds` | Eigenschaft | Zahlen, etwa `0 0 0 12 6 20` | Nein | keiner | übliche Angabe für die Grenzen. Wird nirgends ausgewertet. |
| `bus` | Eigenschaft | Name eines Busses | Nein | keiner | übliche Angabe für den Bus. Wird nirgends ausgewertet. |
| `snapshot` | Eigenschaft | Name | Nein | keiner | übliche Angabe für eine Mischeinstellung. Wird nirgends ausgewertet. |

### Laufzeit-, Event- und Savegame-Verhalten

Keine Wirkung im Spiel, nichts im Spielstand.

### Minimalbeispiel

```vjava
audio_zone hoehle:
    bounds 0 0 0 12 6 20
    bus musik

label start:
    "Die Zone ist nur beschrieben."
```

### Typische Fehler und Hinweise

- Einen Klang beim Betreten eines Bereichs bekommst du mit [`zone3d`](buehne-3d.md#zone3d) und `play ambient "<datei>"` im Ziel-Label.

### Siehe auch

- [`dsp_bus`](#dsp_bus)

## `audio_snapshot`

**Kategorie:** Audio | **Kontext:** oberste Ebene | **Visual-Graph-Support:** Nein | **AST-Knoten:** `SnapshotDecl`

### Kurzbeschreibung

Beschreibt eine Mischeinstellung: Wie viel leiser jeder genannte Kanal werden soll. [`apply_snapshot`](#apply_snapshot) schaltet sie ein.

### Syntax

```text
audio_snapshot <name>:
    bus_parameter <kanal> gain <dB>
```

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| Name | positional | Wort | Ja | keiner | Name der Mischeinstellung |
| `bus_parameter` | Eigenschaft | Kanalname, dann `gain` und eine Zahl bis 0 | Nein | keiner | Absenkung des Kanals in Dezibel |

### Laufzeit-, Event- und Savegame-Verhalten

Die Deklaration allein ändert nichts.

### Minimalbeispiel

```vjava
audio_snapshot tunnel:
    bus_parameter music gain -6

label start:
    apply_snapshot "tunnel" over 1.2s
    "Alles klingt gedämpft."
```

### Typische Fehler und Hinweise

- Ein Wert über 0 meldet `bus_parameter gain must be 0 dB or lower`.
- Eine andere Zeile meldet `Expected 'bus_parameter BUS gain DB'`.

### Siehe auch

- [`apply_snapshot`](#apply_snapshot), [Kanäle](#kanäle)

## `apply_snapshot`

**Kategorie:** Audio | **Kontext:** Label | **Visual-Graph-Support:** Nein | **AST-Knoten:** `ApplySnapshotStatement`

### Kurzbeschreibung

Blendet auf eine [`audio_snapshot`](#audio_snapshot)-Mischeinstellung über.

### Syntax

```text
apply_snapshot "<name>" [over <s>s]
```

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| Name | positional | Text in Anführungszeichen | Ja | keiner | Name einer deklarierten Mischeinstellung |
| `over` | benannt | feste Zahl ab 0 mit `s` | Nein | `0` | Dauer der Überblendung in Sekunden |

### Laufzeit-, Event- und Savegame-Verhalten

- **Ausführungszeitpunkt:** sofort. Das Skript wartet nicht auf das Ende der Überblendung.
- **Nebeneffekte:** Die Absenkung kommt zu den Lautstärkereglern hinzu und bleibt bis zum nächsten `apply_snapshot`.
- **Rollback:** stellt die vorherige Mischung wieder her.

### Minimalbeispiel

```vjava
audio_snapshot normal:
    bus_parameter music gain 0

label start:
    apply_snapshot "normal" over 0.5s
    "Die Musik ist wieder voll da."
```

### Typische Fehler und Hinweise

- Ein unbekannter Name meldet der Linter als [`VJ0052`](../diagnostics-and-lints.md#vj0052-audio-snapshot-nicht-deklariert). Im Spiel steht eine Warnung im Protokoll.

### Siehe auch

- [`audio_snapshot`](#audio_snapshot)

## `polyphony_group`

**Kategorie:** Audio | **Kontext:** oberste Ebene | **Visual-Graph-Support:** Nein | **AST-Knoten:** `PolyphonyGroupDecl`

### Kurzbeschreibung

Begrenzt, wie viele Stimmen einer Gruppe gleichzeitig klingen sollen. **Wird nur gelesen, ohne Wirkung im Spiel.**

### Syntax

```text
polyphony_group <name>:
    max_voices <anzahl>
    stealing_policy oldest|quietest|furthest
```

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| Name | positional | Wort | Ja | keiner | Name der Gruppe |
| `max_voices` | Eigenschaft | ganze Zahl 1 bis 9999 | Ja | keiner | höchste Zahl gleichzeitiger Stimmen |
| `stealing_policy` | Eigenschaft | `oldest`, `quietest`, `furthest` | Nein | `oldest` | welche Stimme weichen soll |

### Laufzeit-, Event- und Savegame-Verhalten

Keine Wirkung im Spiel, nichts im Spielstand.

### Minimalbeispiel

```vjava
polyphony_group schritte:
    max_voices 4
    stealing_policy oldest

label start:
    "Die Gruppe ist nur beschrieben."
```

### Typische Fehler und Hinweise

- Ohne `max_voices` meldet der Parser `polyphony_group needs max_voices`.

### Siehe auch

- [`play`](#play)

## `@audio_material`

**Kategorie:** Audio | **Kontext:** oberste Ebene | **Visual-Graph-Support:** Nein | **AST-Knoten:** `AudioMaterialDecl`

### Kurzbeschreibung

Ordnet einer Fläche ein Material für die Raumakustik zu. **Wird gelesen und vom Linter geprüft, ohne Wirkung im Spiel.**

### Syntax

```text
@audio_material <flaeche> <material>
```

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| Fläche | positional | Wort | Ja | keiner | Name der Fläche |
| Material | positional | `concrete`, `wood`, `glass`, `fabric`, `water`, `carpet`, `marble` | Ja | keiner | Material der Fläche |

### Laufzeit-, Event- und Savegame-Verhalten

Keine Wirkung im Spiel, nichts im Spielstand.

### Minimalbeispiel

```vjava
@audio_material boden wood

label start:
    "Das Material ist nur beschrieben."
```

### Typische Fehler und Hinweise

- Ein unbekanntes Material meldet der Linter als [`VJ0053`](../diagnostics-and-lints.md#vj0053-akustik-material-unbekannt).

### Siehe auch

- [`@audio_portal`](#audio_portal)

## `@audio_portal`

**Kategorie:** Audio | **Kontext:** oberste Ebene | **Visual-Graph-Support:** Nein | **AST-Knoten:** `AudioPortalDecl`

### Kurzbeschreibung

Beschreibt eine Öffnung zwischen zwei Räumen, durch die Schall geht. **Wird nur gelesen, ohne Wirkung im Spiel.**

### Syntax

```text
@audio_portal <von> <nach> [<breite>]
```

### Argumente

| Name | Art | Typ / Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| Von | positional | Wort | Ja | keiner | erster Raum |
| Nach | positional | Wort | Ja | keiner | zweiter Raum |
| Breite | positional | feste Zahl über 0, Meter | Nein | `1.0` | Breite der Öffnung |

### Laufzeit-, Event- und Savegame-Verhalten

Keine Wirkung im Spiel, nichts im Spielstand.

### Minimalbeispiel

```vjava
@audio_portal flur kueche 1.2

label start:
    "Die Öffnung ist nur beschrieben."
```

### Typische Fehler und Hinweise

- Fehlt ein Raum oder ist die Breite nicht positiv, meldet der Parser `Expected '@audio_portal FROM TO [WIDTH]' with a positive width`.

### Siehe auch

- [`@audio_material`](#audio_material)
