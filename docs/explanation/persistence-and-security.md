# Speichern, Zurückrollen und Sicherheit

Diese Seite erklärt, was ein Spielstand enthält, warum das Zurückrollen funktioniert, was ein Hot-Reload nicht kann und welchem Code du vertrauen musst. Das genaue Dateiformat steht im [Spielstand-Schema](../reference/save-schema.md).

## Vier Schichten von Zustand

| Schicht | Klasse | Lebensdauer | Beispiel |
| :--- | :--- | :--- | :--- |
| Sitzung | `SessionState` | bis zum Beenden | Spielzeit seit dem Start, aktiver Platz |
| Spielstand | `RevertableStateStore`, `HistoryLog`, `SaveManager` | ein Durchgang | Variablen, Skriptposition, Verlauf |
| Dauerhaft | `PersistentState` | über alle Spielstände | gelesene Zeilen, freigeschaltete Bilder, Enden, Erfolge |
| Einstellungen | `PreferencesState` | über alle Spielstände | Lautstärke, Sprache, Textgeschwindigkeit |

Die Trennung hat einen Grund: Ein geladener Spielstand darf Erfolge nicht zurücknehmen und die Lautstärke nicht ändern.

| Datei in `saves/` | Inhalt |
| :--- | :--- |
| `<platz>.ksav` | ein Spielstand als gepacktes JSON |
| `<platz>.ksav` mit Endung `.bak` | die vorige Fassung |
| `persistent.dat` | dauerhafte Werte, gepacktes JSON |
| `preferences.json` | Einstellungen, lesbares JSON |

## Zurückrollen

Beim Zurückrollen (Rollback) springt das Spiel zu einem früheren Moment. KAGAYAKI spielt dafür nichts rückwärts ab. Es legt an jeder Stelle, an der das Spiel auf dich wartet, einen Schnappschuss an.

```mermaid
sequenceDiagram
    participant Skript as ScriptRuntime
    participant Store as RevertableStateStore
    participant Sp as Spieler
    Skript->>Store: Schnappschuss 1 (Dialog)
    Sp->>Skript: Weiter
    Skript->>Store: Schnappschuss 2 (Menü)
    Sp->>Skript: Auswahl A
    Skript->>Store: Schnappschuss 3 (Dialog)
    Sp->>Store: zurück zu 2
    Store->>Skript: Variablen, Position und Bühne von 2
    Sp->>Skript: Auswahl B
    Skript->>Store: Schnappschuss 3 verwerfen, neuer Schnappschuss
```

- Ein Schnappschuss entsteht bei Dialog, Menü, Texteingabe und freiem Erkunden.
- Er enthält Variablen, Skriptposition, Aufrufstapel, Schleifen, 2D- und 3D-Bühne und die Tonkanäle.
- Es gibt höchstens 200 Schnappschüsse. Der älteste fällt weg.
- Spielst du nach dem Zurückrollen dasselbe noch einmal, bleibt der Weg nach vorn erhalten. Bei einer anderen Entscheidung wird er verworfen.
- `block_rollback` setzt eine Sperre. Davor kommt niemand zurück.
- Vor einen geladenen Spielstand kannst du nicht zurückrollen.

### Was nicht zurückgerollt wird

- **`persistent`-Werte und Einstellungen.** Sie gehören nicht zum Durchgang.
- **`static`-Felder und Felder ohne `@Save`** in deinem Java-Code.
- **Objekte aus Java-Blöcken, die nicht `Serializable` sind.** Der Schnappschuss hält nur einen Verweis auf dasselbe Objekt. Änderungen daran bleiben.
- **Wirkungen nach außen:** geschriebene Dateien, Netzwerk.
- **2D-Reaktionen:** `on_interact`, `attract` und `collider` fehlen nach dem Laden oder Zurückrollen bis zum nächsten Zonenwechsel.

## Determinismus

Deterministisch heißt: Gleiche Eingaben führen zum gleichen Ergebnis. In KAGAYAKI gilt das nur teilweise.

| Teil | Deterministisch? | Grund |
| :--- | :---: | :--- |
| Spielzeit, Bewegung, 3D-Physik | ja, bei gleicher Eingabe | feste Schritte von 1/60 Sekunde |
| Reihenfolge der Skriptdateien | ja | alphabetische Pfade |
| Anweisung `random:` | nein | Zufallsgenerator ohne festen Startwert |
| `choice` in Animationen | nein | eigener Zufallsgenerator |
| Partikel | nein | eigener Zufallsgenerator |
| `Math.random()` und Uhrzeit im Java-Code | nein | kommt von außen |

Der Zustand des Zufallsgenerators steht weder im Schnappschuss noch im Spielstand. Rollst du vor ein `random:` zurück, kann es anders ausgehen. Das lädt dazu ein, bis zum Wunschergebnis zurückzurollen.

Zwei Wege dagegen: Setz nach dem Wurf eine Sperre, oder würfle einmal am Anfang und merke dir das Ergebnis in einer Variablen.

```vjava
default wurf = 0

label start:
    "Du würfelst."
    random:
        weight 1:
            $ wurf = 1
        weight 1:
            $ wurf = 6
    block_rollback
    "Eine [wurf]. Daran ist nichts mehr zu ändern."
    return
```

Für Tests setzt `ScriptRuntime.setRandomSeed(long)` einen festen Startwert. Ein Skriptbefehl dafür existiert nicht.

## Speichern und Laden

```mermaid
flowchart LR
    A["Spielstand anfordern"] --> B["Eigene Klassen: @OnSave, dann @Save-Felder"]
    B --> C["JSON aufbauen und packen"]
    C --> D["in Temp-Datei schreiben"]
    D --> E["alte Datei nach .bak kopieren"]
    E --> F["Temp-Datei umbenennen"]
```

Das Umbenennen ist atomar, also ganz oder gar nicht. Ein Absturz beim Schreiben zerstört den alten Stand nicht. Ist eine Datei beim Laden beschädigt, versucht die Engine die `.bak`-Fassung.

Automatisch gespeichert wird in drei Plätze reihum: alle 300 Sekunden, nach 25 Dialogschritten und beim Öffnen eines Auswahlmenüs.

### Unterschied zwischen Laden und Zurückrollen

| | Zurückrollen | Laden |
| :--- | :--- | :--- |
| Quelle | Speicher | Datei |
| Musik und Geräusche | alle Kanäle werden wiederhergestellt | nicht im Spielstand; nur die Stelle der Sprachausgabe wird gemerkt |
| Dialogtext | aus dem Schnappschuss | neu aus dem Skript gelesen, wenn die Zeile noch da ist |
| Java-Objekte | Kopie oder Verweis | neu aufgebaut aus JSON |

Weil die Musik nicht im Spielstand steht, starte sie nach wichtigen Übergängen im Skript wieder oder setze sie in einer `@OnLoad`-Methode.

### Alte Spielstände nach einem Update

Ein Spielstand merkt sich Label und Position der Anweisung im Label. Änderst du ein Label stark, kann die Position danebenliegen. Benenne Labels deshalb nach einer Veröffentlichung nicht um und füge neue Zeilen möglichst am Ende oder in neuen Labels ein. Wie sich Formate umwandeln lassen, steht im [Spielstand-Schema](../reference/save-schema.md).

### Spielstände sind nicht geschützt

Spielstände sind weder verschlüsselt noch signiert. Wer sie entpackt, kann Werte ändern. Klassen zum Signieren und Verschlüsseln liegen im Code, aber die Engine benutzt sie nicht. Verlass dich also nie auf Werte aus einem Spielstand, wenn es um Bestenlisten oder Käufe geht.

Beim Laden baut die Engine nur Klassen der Engine, Klassen aus Java-Blöcken und Klassen ohne Paket wieder auf. Andere Klassennamen lehnt sie ab. Das ist ein Schutz gegen manipulierte Dateien, aber keine Garantie. Lade fremde Spielstände nur, wenn du der Quelle traust.

## Grenzen des Hot-Reload

Hot-Reload heißt: Du änderst eine Datei und siehst das Ergebnis im laufenden Spiel. Er funktioniert nur am Desktop und nur mit einem losen Projektordner, nicht mit `game.vpak`.

```mermaid
flowchart TB
    A["Datei geändert, Reload angefordert"] --> B["Projekt neu lesen und übersetzen"]
    B -- "Fehler" --> C["Alte Sitzung läuft weiter, Meldung erscheint"]
    B -- "in Ordnung" --> D["Neue Sitzung anlegen"]
    D --> E["Variablen übernehmen"]
    E --> F["Skriptposition und 3D-Räume wiederherstellen"]
    F --> G["Screens neu aufbauen"]
```

Was dabei verloren geht oder überrascht:

- Alte Schnappschüsse und der Dialogverlauf sind weg. Zurückrollen geht nur bis zum Reload.
- `default` setzt keine neuen Werte für Variablen, die es schon gibt. Teste neue Startwerte mit einem neuen Spiel.
- Die Position zählt als Nummer im Label. Fügst du davor Zeilen ein, kann das Spiel an einer anderen Zeile weitermachen.
- Eigene Klassen: `@Save`-Werte bleiben, offene `Await` und Aufgaben werden verworfen, alle übrigen Felder beginnen neu.
- `static`-Felder aus Java-Blöcken beginnen neu, weil die Klassen neu geladen werden.
- Plugins werden nicht neu geladen.

## Vertrauensmodell

**Der wichtigste Satz dieser Seite: Die Sperre ist keine Sandbox.** Eine Sandbox wäre ein abgeschlossener Bereich, aus dem Code nicht herauskommt. So etwas hat KAGAYAKI nicht. Wer ein Spiel mit Java-Code startet, führt ein Programm mit den eigenen Rechten aus.

| Code | Was ihn einschränkt | Rechte in der Praxis |
| :--- | :--- | :--- |
| vJava-Ausdrücke | Der Auswerter lehnt Reflection, Klassenlader, Dateizugriff und Prozessstart nach Namen ab. | gering, aber keine geprüfte Grenze |
| Java-Blöcke `@->{ ... }<<` | nichts | volle Rechte des Programms |
| Eigene `.java`-Dateien ohne `fullAccess` | Textsuche und Prüfung des Bytecodes gegen eine Erlaubnisliste | nur erlaubte Klassen; keine Grenze für Zeit und Speicher |
| Eigene `.java`-Dateien mit `fullAccess` | nichts; die Engine schreibt eine Warnung ins Protokoll | volle Rechte |
| JARs in `lib/` | nur mit `fullAccess` geladen | volle Rechte |
| Plugins in `plugins/*.jar` | nichts | volle Rechte |

```mermaid
flowchart TB
    subgraph Voll["Volle Rechte: nur aus vertrauter Quelle"]
        B["Java-Blöcke"]
        P["plugins/*.jar"]
        F["Eigene Klassen mit fullAccess, lib/*.jar"]
    end
    subgraph Teil["Eingeschränkt durch Prüfung"]
        E["Eigene Klassen ohne fullAccess"]
        A["vJava-Ausdrücke"]
    end
    Voll --> OS["Dateien, Netz, Programme"]
    Teil --> G["Schnittstelle de.swfdtf.game"]
```

### Warum die Sperre trotzdem nützlich ist

Die Prüfung eigener Klassen erlaubt nur bekannte Teile: die eigenen Klassen, `de.swfdtf.game` und ausgewählte Teile der Java-Bibliothek für Sammlungen, Text, Zahlen und Zeit. Dateien, Netz, Threads, Reflection und Prozesse fehlen. Das hält versehentliche Abhängigkeiten fern und macht den Code im Browser lauffähig.

Sie schützt aber nicht vor einem böswilligen Projekt:

- Das Projekt schaltet `"java": {"fullAccess": true}` in seiner eigenen `project.vjava.json` selbst ein. Der Spieler wird nicht gefragt.
- Dasselbe Projekt kann jederzeit einen Java-Block ohne jede Prüfung enthalten.
- Eine Endlosschleife hängt das Spiel auf. Es gibt keine Zeitgrenze.

In `JavaBlockCompiler` gibt es einen Schalter `setSandboxEnabled` für Blöcke. Er ist aus, die Engine schaltet ihn nie ein, und er wäre nur eine Textsuche nach verbotenen Namen.

### Mods

Für Mods (Erweiterungen von Spielern) hat die Engine kein fertiges, abgesichertes System. Im Code liegen Bausteine, die das laufende Spiel **nicht** verwendet:

| Baustein | Idee | Stand |
| :--- | :--- | :--- |
| `ModScriptSandbox` | Klassenlader-Filter und Bytecode-Prüfung | nicht angeschlossen |
| `PluginTrustPolicy`, `PackageSignatureVerifier`, `PluginBytecodeVerifier` | Signaturen und Prüfung von Paketen | nicht angeschlossen |
| `PluginModuleLayerLoader` | getrennte Module für Plugins | nicht angeschlossen |
| `PluginQuotaWatchdog` | Grenzen für Verbrauch | nicht angeschlossen |
| `ModManager`, `GameVfs` | Reihenfolge und Überlagern von Mod-Dateien | nicht angeschlossen |
| Berechtigungen `fs.read`, `fs.write`, `net.http`, `audio.capture`, `ffi.native`, `net.raw` | Rechte je Plugin | nicht durchgesetzt |

Ein Plugin aus `plugins/` wird mit einem normalen Klassenlader geladen. Es gibt keine Signaturprüfung und keine Rückfrage. Sag deinen Spielern das, wenn du Plugins oder Mods erlaubst. Anleitung: [Verpacken und Mods](../how-to/packaging-and-modding.md).

### Spielpakete

| Schutz | Was er leistet | Was er nicht leistet |
| :--- | :--- | :--- |
| Prüfsumme CRC32 je Eintrag | erkennt zufällige Schäden | erkennt keine Manipulation |
| Verschlüsselung AES-256-CTR (Version 2) | verhindert einfaches Öffnen | Der Schlüssel muss beim Spieler ankommen. Veränderungen werden nicht erkannt. |
| Verschlüsselte Texte im JAR-Export | verhindert Mitlesen im Editor | Der Schlüssel steckt im Spiel. |
| Signatur | nicht vorhanden | niemand kann die Herkunft prüfen |

Gegen Pfade, die aus dem Zielordner herausführen, ist das Entpacken geschützt.

## Empfehlungen

1. Starte fremde Projekte, Plugins und Mods nur, wenn du der Quelle traust. Schau vorher in `.vjava`-Dateien nach `@->{` und in `project.vjava.json` nach `fullAccess`.
2. Führe Unbekanntes in einer virtuellen Maschine oder unter einem eigenen Benutzerkonto aus. Diese Grenze zieht das Betriebssystem, nicht die Engine.
3. Lass `fullAccess` aus, solange du es nicht brauchst.
4. Leg keine Geheimnisse in Skripte, Assets oder Schlüsselfelder. Alles davon liegt beim Spieler.
5. Signiere fertige Programme mit den Mitteln des Betriebssystems, siehe [Veröffentlichen](../VEROEFFENTLICHEN.md).

## Siehe auch

- [Java einbetten](../how-to/embed-java.md)
- [Entscheidung zur Mod-Sandbox (ADR-0004)](../adr/0004-mod-skript-sandbox.md)
- [Plattformgrenzen](platform-constraints.md)
- [Architektur](architecture.md)
