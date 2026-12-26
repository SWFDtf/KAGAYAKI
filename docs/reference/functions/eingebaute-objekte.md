# Eingebaute Objekte

Diese Seite zeigt alle Namen, die ein Ausdruck der Geschichte ohne eigene Definition kennt. Es sind `state`, `persistent`, `Math`, die Namen von 3D-Objekten und zwei Angaben zur Version im Text.

## Welcher Name gewinnt?

Sucht die Engine einen Namen in einem Ausdruck, geht sie diese Liste von oben nach unten durch:

1. `state`, `persistent` und `Math`
2. deine Variablen aus `default`, `define`, `set`, `local` und `$` (auch mit `$` davor geschrieben)
3. dauerhafte Werte aus `persistent`
4. Klassen aus `@Java import`
5. platzierte 3D-Objekte
6. sonst `null`

Ein Tippfehler ergibt also `null` und keinen Fehler. In `[name]` im Text bleibt ein unbekannter Name dagegen sichtbar stehen.

### Namen, die es in Ausdrücken nicht gibt

| Name | Wo es ihn gibt |
| :--- | :--- |
| `engine`, `scene` | nur in Java-Blöcken, siehe [Java-Umgebung](../api/embedded-java-scope.md) |
| `preferences` | an keiner Stelle im Skript verbunden. Einstellungen erreichst du über die Java-API. |
| `world3d` | nur als Anfang von Schlüsseln im Block `config:`, zum Beispiel `world3d.camera`, siehe [Einstellungen](../statements/buehne-3d.md#einstellungen-world3d). 3D-Objekte sprichst du mit ihrem Namen an, siehe [3D-Objekte](#3d-objekte). |

### Reservierte Variablen

Diese Variablen legt die Engine selbst an. Benutz die Namen nicht für eigene Werte.

| Name | Inhalt |
| :--- | :--- |
| `_return` | Wert aus dem letzten `return <Ausdruck>`, siehe [`return`](../statements/kontrollfluss.md#return) |
| `_call_args` | Liste der Argumente des letzten `call` mit Argumenten, zum Beispiel `_call_args[0]` |
| `__java.save` | gespeicherte Daten eigener Java-Klassen |

## `state`

**Kategorie:** Eingebautes Objekt | **Kontext:** Ausdrücke in `$`, `if`, `elif`, `while`, `repeat`, `match`, `return` und `[name]` im Text | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.state.StateStore` | **Thread-Safety:** Die Methoden sind synchronisiert. Benutze sie trotzdem nur im Thread der Geschichte.

### Kurzbeschreibung

Der Speicher aller Variablen der Geschichte. `$ gold = 5` und `state.set("gold", 5)` tun dasselbe. Du brauchst `state` vor allem für Namen, die du erst im Spiel zusammensetzt.

### Signaturen & Überladungen

```text
state.set(String key, Object value) -> nichts
state.get(String key) -> Object
state.getOrDefault(String key, Object defaultValue) -> Object
state.getString(String key, String defaultValue) -> String
state.getInt(String key, int defaultValue) -> int
state.getDouble(String key, double defaultValue) -> double
state.getBoolean(String key, boolean defaultValue) -> boolean
state.has(String key) -> boolean
state.remove(String key) -> Object
state.keys() -> Set
state.snapshotMap() -> Map
state.restoreMap(Map snapshot) -> nichts
state.blockRollback() -> nichts
state.isRollbackBlocked() -> boolean
state.transaction(Consumer block) -> nichts
state.clear() -> nichts
```

### Argumente (`args`)

| Name | Typ | Wertebereich/Constraints | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `key` | Text | nicht `null` | ja | keiner | Name der Variablen. |
| `value` | beliebig | speicherbarer Wert, siehe [Spielstand](../save-schema.md) | ja | keiner | Neuer Wert. |
| `defaultValue` | je nach Methode |  | ja | keiner | Ersatzwert, wenn die Variable fehlt. |
| `snapshot` | Map | aus `snapshotMap()` | ja | keiner | Frühere Kopie. |
| `block` | `Consumer<StateStore>` | nur Java | ja | keiner | Änderungen, die zusammen gelten. Bei einem Fehler wird alles zurückgenommen. |

### Rückgabewert

- **Typ:** je nach Methode
- **Bedeutung:** siehe Tabelle unten

### Fehler / Exceptions

| Fehler | Wann |
| :--- | :--- |
| `IllegalStateException`: `Error invoking method` | `key` ist `null` |
| `IllegalArgumentException`: `Unknown member` | `state.gold` statt `state.get("gold")`. Variablen liest du direkt als `gold`. |

### Beispiel

```vjava
label start:
    $ raum = 3
    $ ok = state.set("besucht_" + raum, true)
    if state.getBoolean("besucht_3", false):
        "Hier warst du schon."
    return
```

**Alle Methoden:**

| Signatur | Rückgabe | Bedeutung |
| :--- | :--- | :--- |
| `state.set(String key, Object value)` | nichts, im Ausdruck `null` | Setzt einen Wert. `null` löscht die Variable. |
| `state.get(String key)` | `Object` | Liest einen Wert, fehlt er: `null`. |
| `state.getOrDefault(String key, Object defaultValue)` | `Object` | Liest einen Wert, fehlt er: Ersatzwert. |
| `state.getString(String key, String defaultValue)` | `String` | Liest als Text. |
| `state.getInt(String key, int defaultValue)` | `int` | Liest als ganze Zahl. Text wie `"12"` wird umgewandelt. |
| `state.getDouble(String key, double defaultValue)` | `double` | Liest als Kommazahl. |
| `state.getBoolean(String key, boolean defaultValue)` | `boolean` | Liest als Wahrheitswert. Zahlen ungleich 0 sind wahr, der Text `"false"` ist falsch, eine leere Liste ist wahr. |
| `state.has(String key)` | `boolean` | Ist die Variable gesetzt? |
| `state.remove(String key)` | `Object` | Löscht die Variable und liefert den alten Wert. |
| `state.keys()` | `Set` | Alle Namen. |
| `state.snapshotMap()` | `Map` | Kopie aller Werte. |
| `state.restoreMap(Map snapshot)` | nichts, im Ausdruck `null` | Ersetzt alle Werte durch die Kopie. |
| `state.blockRollback()` | nichts, im Ausdruck `null` | Ab hier kann man nicht weiter zurückspulen, siehe [`block_rollback`](../statements/dialog-und-text.md#block_rollback). |
| `state.isRollbackBlocked()` | `boolean` | Ist das Zurückspulen gesperrt? |
| `state.transaction(Consumer block)` | nichts, im Ausdruck `null` | Ändert mehrere Werte zusammen. Braucht ein Java-Funktionsobjekt und geht nur in Java-Blöcken. |
| `state.clear()` | nichts, im Ausdruck `null` | Löscht alle Variablen. |

Die Werte gehören zum Spielstand und zum Zurückspulen. Eine Methode ohne Rückgabe liefert `null`. `$ ok = state.set()` löscht deshalb nebenbei die Variable `ok`, und das schadet nicht.

## `persistent`

**Kategorie:** Eingebautes Objekt | **Kontext:** Ausdrücke in `$`, `if`, `elif`, `while`, `repeat`, `match`, `return` und `[name]` im Text | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.state.PersistentAccess` | **Thread-Safety:** Die Methoden sind synchronisiert. Benutze sie trotzdem nur im Thread der Geschichte.

### Kurzbeschreibung

Speicher, der für alle Spielstände gemeinsam gilt. Ein neues Spiel löscht ihn nicht. Gut für Galerie, Enden und Erfolge.

### Signaturen & Überladungen

```text
persistent.set(String key, Object value) -> nichts
persistent.get(String key) -> Object
persistent.getOrDefault(String key, Object defaultValue) -> Object
persistent.has(String key) -> boolean
persistent.markLineRead(String lineId) -> nichts
persistent.isLineRead(String lineId) -> boolean
persistent.unlockCg(String cgId) -> nichts
persistent.isCgUnlocked(String cgId) -> boolean
persistent.unlockTrack(String trackId) -> nichts
persistent.isTrackUnlocked(String trackId) -> boolean
persistent.unlockEnding(String endingId) -> nichts
persistent.isEndingUnlocked(String endingId) -> boolean
persistent.unlockAchievement(String achievementId) -> nichts
persistent.isAchievementUnlocked(String achievementId) -> boolean
persistent.getUnlockedCgs() -> Set
persistent.getUnlockedTracks() -> Set
persistent.getUnlockedEndings() -> Set
persistent.getUnlockedAchievements() -> Set
```

### Argumente (`args`)

| Name | Typ | Wertebereich/Constraints | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `key` | Text | nicht `null` | ja | keiner | Name des Werts. |
| `value` | beliebig | speicherbarer Wert | ja | keiner | Neuer Wert. |
| `defaultValue` | beliebig |  | ja | keiner | Ersatzwert. |
| `lineId` | Text | leer oder `null` wird ignoriert | ja | keiner | Kennung einer Dialogzeile. |
| `cgId` | Text | leer oder `null` wird ignoriert | ja | keiner | Kennung eines Bilds. |
| `trackId` | Text | leer oder `null` wird ignoriert | ja | keiner | Kennung eines Musikstücks. |
| `endingId` | Text | leer oder `null` wird ignoriert | ja | keiner | Kennung eines Endes. |
| `achievementId` | Text | leer oder `null` wird ignoriert | ja | keiner | Kennung eines Erfolgs. |

### Rückgabewert

- **Typ:** je nach Methode
- **Bedeutung:** siehe Tabelle unten

### Fehler / Exceptions

| Fehler | Wann |
| :--- | :--- |
| `IllegalStateException`: `Error invoking method` | `key` ist `null` |
| `IllegalArgumentException`: `Unknown member` | `persistent.name` statt `persistent.get("name")` |

### Beispiel

```vjava
label start:
    if persistent.isEndingUnlocked("gutes_ende"):
        "Schön, dass du wieder da bist."
    $ ok = persistent.unlockEnding("gutes_ende")
    return
```

**Alle Methoden:**

| Signatur | Rückgabe | Bedeutung |
| :--- | :--- | :--- |
| `persistent.set(String key, Object value)` | nichts, im Ausdruck `null` | Setzt einen dauerhaften Wert. `null` löscht ihn. |
| `persistent.get(String key)` | `Object` | Liest einen Wert, fehlt er: `null`. |
| `persistent.getOrDefault(String key, Object defaultValue)` | `Object` | Liest einen Wert, fehlt er: Ersatzwert. |
| `persistent.has(String key)` | `boolean` | Gibt es den Wert? |
| `persistent.markLineRead(String lineId)` | nichts, im Ausdruck `null` | Merkt eine Dialogzeile als gelesen. |
| `persistent.isLineRead(String lineId)` | `boolean` | Wurde die Zeile schon gelesen? |
| `persistent.unlockCg(String cgId)` | nichts, im Ausdruck `null` | Schaltet ein Bild der Galerie frei. |
| `persistent.isCgUnlocked(String cgId)` | `boolean` | Ist das Bild frei? |
| `persistent.unlockTrack(String trackId)` | nichts, im Ausdruck `null` | Schaltet ein Musikstück frei. |
| `persistent.isTrackUnlocked(String trackId)` | `boolean` | Ist das Musikstück frei? |
| `persistent.unlockEnding(String endingId)` | nichts, im Ausdruck `null` | Merkt ein erreichtes Ende. |
| `persistent.isEndingUnlocked(String endingId)` | `boolean` | Wurde das Ende erreicht? |
| `persistent.unlockAchievement(String achievementId)` | nichts, im Ausdruck `null` | Schaltet einen Erfolg frei. |
| `persistent.isAchievementUnlocked(String achievementId)` | `boolean` | Ist der Erfolg frei? |
| `persistent.getUnlockedCgs()` | `Set` | Alle freien Bilder. |
| `persistent.getUnlockedTracks()` | `Set` | Alle freien Musikstücke. |
| `persistent.getUnlockedEndings()` | `Set` | Alle erreichten Enden. |
| `persistent.getUnlockedAchievements()` | `Set` | Alle freien Erfolge. |

Im fertigen Spiel liegt der Inhalt in der Datei `persistent.dat` im Ordner der Spielstände. Werte aus `set` und Freischaltungen werden sofort geschrieben. `markLineRead` schreibt nicht sofort. Startest du `ScriptRuntime` selbst ohne `PersistentAccess`, bleibt alles nur im Arbeitsspeicher.

Einen dauerhaften Wert kannst du auch direkt mit seinem Namen lesen, solange keine Variable gleich heißt. Ändern geht nur mit `persistent.set`.

## `Math (Verweis)`

**Kategorie:** Eingebautes Objekt | **Kontext:** Ausdrücke in `$`, `if`, `elif`, `while`, `repeat`, `match`, `return` und `[name]` im Text | **Visual-Graph-Support:** Nein

**Herkunft:** `java.lang.Math` | **Thread-Safety:** Threadsicher.

### Kurzbeschreibung

Rechenfunktionen. Alle Methoden stehen unter [`Math`](ausdruecke-und-methoden.md#math).

### Signaturen & Überladungen

```text
Math.<methode>(<zahl> {, <zahl>}) -> Zahl
```

### Argumente (`args`)

| Name | Typ | Wertebereich/Constraints | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `zahl` | Zahl | je nach Methode | je nach Methode | keiner | Eingabe. |

### Rückgabewert

- **Typ:** Zahl
- **Bedeutung:** Ergebnis der Rechnung.

### Fehler / Exceptions

Keine eigenen Fehler.

### Beispiel

```vjava
label start:
    $ groesser = Math.max(3, 8)
    "Die größere Zahl ist [groesser]."
    return
```

## `3D-Objekte`

**Kategorie:** Eingebautes Objekt | **Kontext:** Ausdrücke in `$`, `if`, `elif`, `while`, `repeat`, `match`, `return` und `[name]` im Text | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.graphics.stage3d.Stage3DViews.Node` | **Thread-Safety:** Der gelesene Stand ist unveränderlich.

### Kurzbeschreibung

Der Name eines mit `spawn3d` platzierten Objekts ist selbst ein Wert. Du liest daran Ort, Drehung und Aussehen. Ändern geht mit `$ name.feld = wert`.

### Signaturen & Überladungen

```text
<id>.x                     -> Zahl
<id>.y                     -> Zahl
<id>.z                     -> Zahl
<id>.position              -> Wert mit x, y, z
<id>.position.x            -> Zahl (ebenso position.y und position.z)
<id>.rotation              -> Wert mit x, y, z in Grad
<id>.rotation.x            -> Zahl (ebenso rotation.y und rotation.z)
<id>.scale                 -> Zahl
<id>.visible               -> Wahrheitswert
<id>.color                 -> Text oder null
<id>.animation             -> Text oder null
```

### Argumente (`args`)

| Name | Typ | Wertebereich/Constraints | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `id` | Bezeichner | Name aus `spawn3d` | ja | keiner | Eigene Variablen mit demselben Namen haben Vorrang. |

### Rückgabewert

- **Typ:** je nach Feld
- **Bedeutung:** Stand im Moment des Lesens. Eine gespeicherte Kopie ändert sich später nicht mit.

### Fehler / Exceptions

| Fehler | Wann |
| :--- | :--- |
| `Unknown 3D id 'name' (not placed)` | Der Name ist bekannt, aber das Objekt steht gerade nicht auf der Bühne. In `if` gilt die Bedingung dann als falsch. |
| `IllegalArgumentException`: `Unknown member` | Unbekanntes Feld |

### Beispiel

```vjava
label start:
    scene3d hall
    spawn3d k1 cube at 2 0 0
    if k1.x > 1:
        "Die Kiste steht rechts."
    $ k1.y = 1.5
    "Die Kiste schwebt auf Höhe [k1.y]."
    return
```

Setzen kannst du `x`, `y`, `z`, `position.x`, `position.y`, `position.z`, `rotation.x`, `rotation.y`, `rotation.z`, `scale`, `visible`, `color` und `animation`. Mit weichem Übergang geht es über [`set3d`](../statements/buehne-3d.md#set3d).

## `engine.version und engine.vjava`

**Kategorie:** Textvariable | **Kontext:** nur `[name]` in Texten der Geschichte | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.core.EngineVersion` | **Thread-Safety:** Konstanten.

### Kurzbeschreibung

Zeigt die Version der Engine und der Sprache im Text an. In einem Ausdruck wie `if` gibt es diese Namen nicht.

### Signaturen & Überladungen

```text
[engine.version] -> Text
[engine.vjava] -> Text
```

### Argumente (`args`)

Keine Argumente.

### Rückgabewert

- **Typ:** Text
- **Bedeutung:** `engine.version` ist die Version der Engine, `engine.vjava` die Version der Sprache.

### Fehler / Exceptions

Keine eigenen Fehler.

### Beispiel

```vjava
label start:
    "Dieses Spiel läuft mit KAGAYAKI [engine.version] und vJava [engine.vjava]."
    return
```

## Werte im Text anzeigen

In Dialogen, Menüs und Eingabefragen ersetzt die Engine `[name]` durch einen Wert. Sie sucht zuerst eine Variable, dann einen dauerhaften Wert, dann die Versionsnamen. Nur wenn der Inhalt `.`, `[` oder `(` enthält, rechnet sie ihn als Ausdruck aus. `[gold + 1]` bleibt deshalb wörtlich stehen. Rechne vorher mit `$`.

| Schreibweise | Ergebnis |
| :--- | :--- |
| `[gold]` | Wert der Variablen |
| `[tasche.size()]` | Ergebnis des Aufrufs |
| `[[` | eine echte eckige Klammer |
| `[liste[0]]` | geht nicht, eine innere Klammer verhindert das Ersetzen. Nimm `$ erstes = liste[0]` und `[erstes]`. |
| `[unbekannt]` | bleibt wörtlich stehen |

### Zahlenformat

Nach einem Doppelpunkt folgt ein Format: `[wert:.2f]`. Der Aufbau ist `Zeichen Breite .Stellen Art`. Der Dezimaltrenner ist immer ein Punkt.

| Teil | Erlaubt | Wirkung |
| :--- | :--- | :--- |
| Zeichen | `0`, `+`, `,`, `-`, Leerzeichen | mit Nullen auffüllen, Vorzeichen zeigen, Tausender trennen, links ausrichten, Platz für das Vorzeichen |
| Breite | ganze Zahl | Mindestzahl der Zeichen |
| `.Stellen` | Punkt und ganze Zahl | Nachkommastellen, nicht bei `d` |
| Art | `f`, `F`, `d`, `D`, `s`, `%` | Kommazahl, ganze Zahl, Text, Prozent (Wert mal 100) |

Passt das Format nicht zum Wert, erscheint der Wert ohne Format.

### Mehrzahl und Auswahl

Diese Formen stammen aus dem ICU-Standard für Übersetzungen. Sie werden vor `[name]` ersetzt.

```vjava
default anzahl = 1
default held = "f"

label start:
    "Du findest {anzahl, plural, =0 {nichts} one {# Apfel} other {# Äpfel}}."
    "{held, select, f {Sie} m {Er} other {Es}} freut sich."
    return
```

- `plural` wählt nach der Zahl. `=0` meint genau diese Zahl und hat Vorrang. Dann zählt die Form der Sprache: `one`, `few`, `many`, `other`. `#` wird zur Zahl.
- Deutsch und Englisch kennen `one` und `other`. Französisch nutzt `one` auch für 0. Polnisch kennt zusätzlich `few` und `many`. Japanisch hat nur `other`.
- `select` wählt nach dem Text, Groß und Klein sind egal.
- Fehlt der passende Zweig, gilt `other`. Fehlt auch dieser, gilt der erste Zweig.
