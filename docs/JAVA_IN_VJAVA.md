# Eigene Java-Klassen in vJava

Mit eigenen `.java`-Dateien kannst du größere Spiel-Logik in Java schreiben und aus deiner `.vjava`-Story aufrufen.
Das ist **optional**. Ein neues Projekt (`createProject`) enthält nur `.vjava`. Wenn du keine `.java`-Datei anlegst,
ändert sich nichts.

Dieses Dokument beschreibt den Stand des Zweigs. Was noch nicht gebaut oder nicht geprüft ist, steht am Ende
unter **Was (noch) nicht geht oder ungeprüft ist**.

Das Beispielprojekt steht in `demo/java-beispiel/`. Es wird von `JavaBeispielProjektTest` headless durchgespielt.

---

## 1. Schritt für Schritt

### 1.1 Datei anlegen

Lege im Projektordner eine Datei an, zum Beispiel `Kampf.java`:

```java
import de.swfdtf.game.*;

public class Kampf {
    @Save int hp = 100;

    @VJava public int angriff(int schaden) {
        hp -= schaden;
        return schaden;
    }

    @VJava public int hp() {
        return hp;
    }
}
```

- Die Datei darf überall im Projekt liegen. Ordner sind Pakete, wenn die Datei eine `package`-Zeile hat
  (`inventar/Rucksack.java` mit `package inventar;`). Ohne `package`-Zeile liegt die Klasse im Standardpaket.
- Ordner, die mit `.` beginnen, sowie `lib`, `test` und `tests` werden nicht übersetzt. `lib` ist für fremde JARs
  reserviert (siehe 1.9).
- Jeder einfache Klassenname darf nur einmal vorkommen. Bei doppelten Namen meldet die Engine beide Pfade.
- Die Pakete `de.swfdtf`, `java` und `javax` sind reserviert.

### 1.2 In der `.vjava` einbinden

Die Zeile `@Java import {...}` steht **ganz am Anfang** der Datei, vor allen anderen Deklarationen:

```vjava
@Java import {Kampf, Gegner, inventar.Rucksack}

label start:
    "Hallo."
```

- Eine Klasse in einem Unterordner nennst du mit dem Ordner, zum Beispiel `inventar.Rucksack`.
- Die Namen gelten für das ganze Projekt. Eine Zeile wie `Kampf.angriff(5)` als eigene Zeile funktioniert aber nur
  in Dateien, die selbst `@Java import` haben. Schreib die Zeile deshalb in jede Datei, die die Klassen nutzt.
- Eine `@Java import`-Zeile nach einer Deklaration ist ein Fehler.

### 1.3 Aufrufen

Methoden mit `@VJava` (öffentlich) rufst du überall auf, wo ein Ausdruck steht:

```vjava
@Java import {Kampf}

label start:
    $ schaden = Kampf.angriff(5)        # Klassenname = das eine Objekt der Klasse
    "Du machst [schaden] Schaden. Lebenspunkte: [Kampf.hp()]."
    Kampf.angriff(1)                    # als eigene Zeile, ohne Ergebnis
```

- `Klasse.methode()` ruft die Methode auf dem **einen** Objekt der Klasse auf.
- Für mehr Objekte benutzt du `new` oder den Konstruktor: `$ wolf = Gegner("Wolf", 30)` oder
  `$ baer = new Gegner("Baer", 50)`. Die Objekte liegen in Variablen und werden mit dem Spielstand gesichert.
- Erlaubt sind einfache Typen, Texte, Listen, Maps, eigene Objekte, Labels und Callbacks.
- Auch in Dialogtexten: `"Hallo [Kampf.gruss('Mia')]."`

### 1.4 Speichern

- Felder mit `@Save` werden mit dem Spielstand gespeichert und beim Zurückrollen (Rollback) wiederhergestellt.
  Jede Klasse hat genau eine Instanz; die Werte liegen je Feld.
- Objekte in Skriptvariablen speichern **alle** Felder, außer `transient`-Feldern.
- Erlaubt sind die Typen, die der Spielstand kennt: Zahlen, Text, Wahrheitswerte, Listen, Maps, Arrays,
  Aufzählungen und eigene Objekte. `Await` wird nicht gespeichert. Innere Klassen müssen `static` sein.
- Ein `@Save`-Feld mit einem nicht speicherbaren Wert meldet einen Fehler mit dem Feldnamen.
- Beim Neuladen eines Spielstands wird die Methode von `await` erneut aufgerufen (siehe 1.6).

### 1.5 Ereignisse

Eine Methode mit einer Ereignis-Annotation läuft automatisch:

| Annotation | Wann | Parameter |
| :-- | :-- | :-- |
| `@EveryFrame` | jeden Spiel-Takt | keiner oder `double dt` (Sekunden) |
| `@OnLabel("ziel")` | beim Betreten des Labels; ohne Namen jedes Label | keiner oder `String label` |
| `@OnClick("id")` | wenn das 2D- oder 3D-Objekt mit dieser Id angeklickt wird | keiner |
| `@OnZone("mitte")` | wenn die Figur in die 3D-Zone geht | keiner |
| `@OnSave` | kurz vor dem Speichern | keiner |
| `@OnLoad` | nach dem Laden | keiner |
| `@Draw` / `@Draw("name")` | bei jedem Bild, zum Zeichnen | `GameCanvas` (siehe 1.8) |

Falsche Parameter melden einen Fehler beim Start, zum Beispiel
`Methode 'x' darf nur den Parameter GameCanvas haben`.

<!-- verify: skip Methoden ohne Klasse -->
```java
@OnLabel("ziel") void ziel(String label) { lastLabel = label; }
@EveryFrame void tick(double dt) { zeit += dt; }
@OnClick("truhe") void auf() { offen = true; }
```

### 1.6 Warten mit `await`

Eine Methode gibt ein `Await<T>` zurück. Das Skript wartet, bis die Klasse es erfüllt. Es braucht dafür keinen Thread:

```java
import de.swfdtf.game.*;

public class Welt {
    Await<Integer> offen;

    @VJava public Await<Integer> warten() {
        offen = new Await<>();
        return offen;
    }

    @OnClick("tuer") void tuer() {
        offen.complete(3);      // nur der erste Aufruf zählt
    }
}
```

```vjava
@Java import {Welt}

label start:
    $ ergebnis = await Welt.warten()
    "Ergebnis [ergebnis]"
```

- `await` steht vor `$ x = ...` oder vor der Aufrufzeile.
- Das Spiel wartet dabei. Das Skript bleibt an dieser Stelle stehen, auch im Spielstand.
- Ein Ergebnis, das nie kommt, lässt das Skript ewig warten. Bau für Abbruch selbst etwas ein.

### 1.7 Springen, Aufrufen, Später

Die Klasse bekommt die Engine über ein Feld vom Typ `Game`. Die Engine setzt es selbst, bevor die erste Methode läuft:

```java
import de.swfdtf.game.*;

public class Flucht {
    Game game;

    @VJava public void raus() {
        game.jump("ende");                                    // ohne Rückkehr, sobald der Aufruf endet
    }

    @VJava public void unterprogramm() {
        game.call("frage", antwort -> game.vars().set("antwort", antwort)); // mit Rückkehr
    }

    @VJava public void spaeter() {
        game.after(2.0, () -> game.jump("ende"));              // nach 2 Spielsekunden
    }
}
```

| Methode | Verhalten | Gespeichert? |
| :-- | :-- | :-- |
| `jump(label)` | Springt ohne Rückkehr in das Label, sobald der laufende Aufruf beendet ist. Ohne Warten. | kein offener Zustand, nichts zu speichern |
| `call(label, rückgabe -> ...)` | Ruft ein Label wie ein Unterprogramm auf. Das Label beendet sich mit `return wert`, der Wert geht an den Callback. Mit Warten. | **nein** |
| `after(sekunden, aufgabe)` | Führt die Aufgabe nach so vielen Spielsekunden aus (im Spiel-Takt). | **nein** |

Die Skript-Seite hat dafür `jump label`, `call label(...)` und `await`. Im Skript gibt `return` den Wert zurück.

### 1.8 Zeichnen mit `@Draw`

Eine `@Draw`-Methode bekommt bei jedem Bild eine `GameCanvas`. Die Koordinaten sind logische Spielkoordinaten
(Ursprung oben links):

```java
import de.swfdtf.game.*;

public class Minispiel {
    @Save int treffer;
    Await<Integer> offen;

    @VJava public Await<Integer> starten() {
        treffer = 0;
        offen = new Await<>();
        return offen;
    }

    @Draw void zeichne(GameCanvas canvas) {
        if (offen == null || offen.isDone()) {
            return;
        }
        canvas.rect(0, 0, canvas.width(), canvas.height(), "#000000aa");
        canvas.text("Klicke dreimal: " + treffer, 40, 60, "#ffffff");
        if (canvas.clicked()) {
            treffer++;
        }
        if (treffer >= 3) {
            offen.complete(treffer);
        }
    }
}
```

- `@Draw` ohne Namen zeichnet über dem Spiel. `@Draw("hud")` ist ein Name, unter dem man die Zeichnung in einen
  Screen einbetten kann.
- Methoden: `width()`, `height()`, `rect(x, y, w, h, farbe)`, `line(x1, y1, x2, y2, breite, farbe)`,
  `image(bild, x, y, w, h)`, `text(text, x, y, farbe)`.
- Farben: `#rgb`, `#rrggbb` oder `#rrggbbaa`.
- Eingaben: `mouseX()`, `mouseY()`, `clicked()` (in diesem Bild geklickt oder getippt) und
  `pressed("left" | "right" | "up" | "down" | "confirm" | "cancel")` (Tastatur und Gamepad, neu gedrückt).

### 1.9 3D-Bühne

`game.stage3d()` steuert Objekte der 3D-Szene. Das Modell ist ein `object3d`-Name aus dem Skript:

<!-- verify: skip Anweisungen ohne Klasse -->
```java
game.stage3d().spawn("kiste", "truhe", 0, 0, 0);   // Modell, Id, x, y, z
game.stage3d().move("truhe", 1, 0, 2);
double[] pos = game.stage3d().position("truhe");   // Position der Figur mit dieser Id
game.stage3d().despawn("truhe");
```

Zonen und Klicks gehen über `@OnZone` und `@OnClick` (siehe 1.5). Im Skript brauchst du dafür `scene3d` und
`spawn3d`.

### 1.10 Rechte: `fullAccess`

Ohne Freischaltung gilt eine Sperre. Sie verbietet unter anderem:

- Dateien: `java.io.File`, `java.io.FileInputStream`/`FileOutputStream`/`FileReader`/`FileWriter`,
  `RandomAccessFile`, `java.nio.file.*`
- Prozesse und System: `Runtime.getRuntime`, `ProcessBuilder`, `System.exit`, `System.load`
- Netz: `java.net.Socket`, `ServerSocket`, `java.net.URL`, `HttpURLConnection`, `java.net.http.*`
- Reflexion: `java.lang.reflect.*`, `Class.forName`
- Im fertigen Bytecode zusätzlich: Threads, Timer, ClassLoader, `ServiceLoader`, Module und ähnliche Klassen
- `lib/*.jar` wird nicht geladen

Die Sperre prüft den Quelltext und den übersetzten Bytecode. Die Fehlermeldung nennt Datei und Verbot, zum Beispiel
`Sandbox: Boese.java benutzt java.io.File. Freischalten: ...`.

Freischalten, zum Beispiel in `project.vjava.json`:

```json
{
  "title": "Mein Spiel",
  "java": { "fullAccess": true }
}
```

Dann dürfen die Klassen Threads, Dateien, Netz, Reflexion und `lib/*.jar` benutzen. Die Engine schreibt beim Start
eine Warnung ins Protokoll, dass das Projekt vollen Zugriff hat.

**Ehrlich dazu:** Die Sperre ist keine Sandbox. Wer ein fremdes Projekt öffnet, kann `fullAccess` selbst in
`project.vjava.json` setzen. Die Warnung beim Start ist dann der einzige Schutz. Die Sperrliste deckt auch nicht
alles ab, was Java kann. Sie ist ein Schutz vor Versehen und vor leichten Fremdprojekten, keine Sicherheitsgrenze.

**Ehrlich dazu, die `@->{ }<<`-Blöcke:** Für Java in `@->{ }<<`-Blöcken gibt es heute **keine** Sperre. Es gibt zwar
einen Schalter für die Sperrliste (`JavaBlockCompiler.setSandboxEnabled`), aber im Programm wird er nirgends
eingeschaltet. Eigene `.java`-Dateien und `@->{ }<<`-Blöcke werden also nicht gleich geschützt.

### 1.11 Fehler

- **Kompilierfehler** (zum Beispiel `int x = "a";`): Die Meldung nennt Datei und Zeile, zum Beispiel
  `Kaputt.java:2: incompatible types`. Das Spiel startet dann nicht.
- **Laufzeitfehler** (eine Methode wirft eine Exception): Die Engine meldet den Fehler mit Datei und Zeile und das
  Spiel läuft weiter. Die Zuweisung unterbleibt, die Variable behält ihren alten Wert.
- **Zu langer Aufruf** (mehr als 100 ms): Die Engine schreibt eine Warnung ins Protokoll. Sie bricht den Aufruf nicht
  ab.
- **Endlosschleife** in einer Java-Methode: Es gibt kein Zeitlimit. Das Spiel hält an.
- **Ungültige Annotation** oder Parameter: Fehler beim Start mit Klassennamen.

### 1.12 Entwickeln und Hot-Reload

- Die Engine kann die Klassen während des Spiels neu übersetzen und austauschen (`hotSwapProject`). `@Save`-Werte
  bleiben erhalten. Im Engine-Test geprüft; dass das Studio beim Speichern einer `.java`-Datei so aufruft, habe ich
  **nicht geprüft**.
- Schlägt die Übersetzung fehl, meldet die Engine einen Fehler und die alte Fassung bleibt aktiv.
- In der IDE: `./gradlew setupIde -PkagayakiProject=<Ordner>` legt `build.gradle` und `settings.gradle` an (nie
  beim Anlegen eines Projekts, nie über vorhandene Dateien). `./gradlew testGame -PkagayakiProject=<Ordner>` führt
  die JUnit-Tests aus `test/` aus. Das vJava-Plugin vervollständigt `@VJava`-Methoden und springt zur Java-Datei.

### 1.13 Testen mit `FakeGame`

`FakeGame` ist eine Engine ohne Fenster. Damit testest du eine Klasse mit JUnit:

<!-- verify: skip braucht JUnit -->
```java
import de.swfdtf.game.*;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MinispielTest {
    static class Ziel {
        Game game;
        void start() {
            game.audio().music("kampf.ogg");
            game.after(1.0, () -> game.jump("ende"));
            game.call("frage", r -> game.vars().set("antwort", r));
        }
    }

    @Test
    void zeichnetAlles() {
        FakeGame game = new FakeGame();
        game.inject(new Ziel()).start();
        game.advance(1.0);
        assertEquals(java.util.List.of("ende"), game.jumps());
        game.returnFrom("frage", 3);
        assertEquals(3, game.vars().getInt("antwort", 0));
    }
}
```

- `inject(objekt)` setzt alle Felder vom Typ `Game`.
- `events()` zeigt, was passiert ist (zum Beispiel `music kampf.ogg`, `call frage`).
- `jumps()` zeigt die Sprünge.
- `advance(sekunden)` lässt `after`-Aufgaben laufen.
- `returnFrom(label, wert)` beendet einen `call`.

Für eine ganze Story (mit `.vjava`) nimmst du eine `ScriptSession` ohne Fenster, wie in
`JavaBeispielProjektTest`: `new ScriptSession(ProjectScanner.scan(dir), new EngineAPI(EngineConfig.builder().headless(true).build()))`.

---

## 2. API-Referenz

Paket `de.swfdtf.game` (stabil, nur additive Änderungen).

| Typ | Art | Inhalt |
| :-- | :-- | :-- |
| `Game` | interface | `vars()`, `scene()`, `audio()`, `stage3d()`, `log()`, `jump(label)`, `call(label, Consumer<Object>)`, `after(sekunden, Runnable)` |
| `GameVars` | interface | `get(name)`, `set(name, wert)`, `getInt(name, vorgabe)` |
| `GameScene` | interface | `background(bild)`, `show(bild, x, y)`, `hide(tag)` |
| `GameAudio` | interface | `music(datei)`, `stopMusic()`, `sound(datei)` |
| `GameStage` | interface | `spawn(modell, id, x, y, z)`, `despawn(id)`, `move(id, x, y, z)`, `double[] position(id)` |
| `GameLog` | interface | `info(text)`, `warn(text)` |
| `GameCanvas` | interface | siehe 1.8 |
| `Await<T>` | class | `complete(wert)` (nur der erste Aufruf), `isDone()`, `value()` |
| `FakeGame` | class | Testengine: `inject`, `events`, `jumps`, `advance`, `returnFrom` |
| `@VJava` | Methoden-Annotation | Methode ist aus `.vjava` aufrufbar (öffentlich) |
| `@Save` | Feld-Annotation | Feld wird gespeichert und zurückgerollt |
| `@EveryFrame` | Methoden-Annotation | jeder Spiel-Takt |
| `@OnLabel(String)` | Methoden-Annotation | Labelbetritt |
| `@OnClick(String)` | Methoden-Annotation | Klick auf Objekt-Id |
| `@OnZone(String)` | Methoden-Annotation | Zone betreten |
| `@OnSave` / `@OnLoad` | Methoden-Annotation | vor dem Speichern / nach dem Laden |
| `@Draw(String)` | Methoden-Annotation | Zeichnen, Name optional |
| `@Keep` | Annotation | Name bleibt beim Verschleiern (JAR-Export mit `-Pobfuscate`) |

Im Skript: `@Java import {...}` am Dateianfang. Aufrufe `Klasse.methode(...)`, `Klasse(...)` und `new Klasse(...)`,
`await Klasse.methode(...)`.

---

## 3. Export und Plattformen

In jedem Export liegen die Klassen **übersetzt**, nie als Quelltext, und das fertige Spiel braucht kein JDK. Beim
Bauen wird auch die Sperre geprüft (1.10); Fehler brechen den Export mit Datei und Zeile ab. Kein Export nimmt
`.java`-Dateien mit (also auch nicht die Tests in `test/`) und auch nicht die `build.gradle` und `settings.gradle`,
die `setupIde` anlegt.
Ein Projekt ohne `@Java import` wird wie bisher exportiert.

| Weg | Stand | Geprüft mit |
| :-- | :-- | :-- |
| Studio und Desktop (Entwicklung) | übersetzt beim Start, Hot-Reload; braucht ein JDK mit `jdk.compiler` | Engine-Tests |
| `exportGame` (vpak, auch Studio-Export) | Klassen und `@->{ }<<`-Blöcke in `bytecode/kagayaki-java.bin` | Lauf ohne `jdk.compiler`, `demo/java-beispiel` |
| Streaming-Paket (vpak v3) | wie vpak, `lib/*.jar` liegen im Bootstrap-Paket | ausgepackt und gestartet |
| JAR (`-Pexport=jar`, mit `-Pobfuscate`, `-PencryptStrings`) | wie vpak | Lauf ohne `jdk.compiler`, `demo/java-beispiel` |
| Android nativ (`buildAndroidNative`) | beim Bauen übersetzt und nach DEX gewandelt | Emulator API 36 (Beispiel samt `@Draw`) und API 29 (Speichern, Laden) |
| iOS nativ (`buildIosNative`) | beim Bauen übersetzt, ins native Abbild gelinkt | Simulator (Beispiel samt `@Draw` bis zum Ende, 2D-`@OnClick`; Speichern, Laden) |
| Web (`webBuild`, TeaVM) | mitübersetzt, ohne Reflexion | Chromium, Firefox, WebKit (`OwnJavaBrowserTest`) |

**Obfuskieren** (nur JAR): Klassen-, Feld- und Parameternamen deiner Klassen bleiben, weil Skripte und Spielstände sie
benutzen; umbenannt werden Methoden ohne `@VJava`, ohne Ereignis-Annotation und ohne `@Keep`, und die Debug-Angaben
fallen weg. Wer selbst per Reflexion nach Methodennamen sucht (`fullAccess`), markiert sie mit `@Keep`.

**`lib/*.jar`** (nur mit `fullAccess`): vpak und JAR legen sie unverändert in `lib/` neben das Spiel, Android und iOS
bauen sie mit ein. Auf Android, iOS und im Web laufen sie nur, soweit die Plattform kann, was die Bibliothek braucht;
mit echten Bibliotheken ist das **ungeprüft**.

**Grenzen im Web:** Im Browser gibt es keine Dateien, keine Threads wie gewohnt, keine Reflexion, und manche
JDK-Klassen fehlen. Benutzt eine Klasse so etwas, bricht `webBuild` mit Projektdatei und Zeile ab (auch mit
`fullAccess`). Ordner `test/` werden dabei nicht geprüft. Kein Hot-Reload.

**Bedienung auf Android und iOS:** `clicked()` und `@OnClick` reagieren auf Antippen. `pressed(...)` braucht Tastatur
oder Gamepad; auf iOS wird es nicht ausgelöst. Auf iOS zeigt die App 2D-Sprites heute in einem festen Rahmen von
600x960 (eingepasst) statt in Bildgröße; die Klickfläche eines `@OnClick`-Sprites ist dieser Rahmen und damit anders
als am Desktop.

## 4. Was (noch) nicht geht oder ungeprüft ist

- **`@Draw`:** Desktop (Engine-Tests), Web (Browser-Tests), Android (Emulator) und iOS (Simulator) zeichnen. Ein
  Screen-Widget `draw "name"` ist auf iOS nicht eigens geprüft.
- **Nicht geprüft:** echte Android- und iOS-Geräte; `lib/*.jar` mit echten Bibliotheken auf Android, iOS und im Web;
  die IDE-Unterstützung von Hand in IntelliJ.

Ehrliche Einschränkungen der Engine, so wie sie heute sind:

- **Geteilte Objekte werden beim Laden zu zweien.** Hält zwei Variablen dasselbe Objekt, sind es nach dem Laden
  zwei getrennte Objekte.
- **Zyklen lassen sich nicht speichern.** Objekte, die sich gegenseitig referenzieren, sind beim Speichern ein Fehler.
- **`call` und `after` werden nicht gespeichert.** Ein offener Aufruf oder eine offene Spielzeit-Aufgabe ist nach dem
  Laden weg. Das gilt auch für den Callback von `call`.
- **Endlosschleifen halten das Spiel an.** Es gibt kein Zeitlimit. Es gibt nur eine Warnung ab 100 ms.
- **Die Sperre ist keine Sandbox** (siehe 1.10), und die `@->{ }<<`-Blöcke haben heute keine Sperre.
- **Threads** sind nur mit Freischaltung erlaubt.

---

## 5. Beispielprojekt

`demo/java-beispiel/` enthält:

- `main.vjava`: Story mit Kampf, Inventar, Minispiel und Sprung nach `ende`
- `Kampf.java`: `@Save`-Lebenspunkte, `@VJava`-Methoden
- `figuren/Gegner.java`: Objekte mit `new`-Aufruf im Skript
- `inventar/Rucksack.java`: Paket `inventar`, Objekt mit Speicherung
- `Minispiel.java`: `await` und `@Draw`

Der Test `src/test/java/de/swfdtf/parser/JavaBeispielProjektTest.java` kopiert das Projekt in einen temporären Ordner,
spielt es headless durch und prüft Texte, den Wartezustand des Minispiels und die Lebenspunkte. Start:

```
./gradlew test --tests de.swfdtf.parser.JavaBeispielProjektTest
```
