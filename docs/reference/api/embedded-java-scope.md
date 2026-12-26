# Eingebettetes Java: Regeln und Umfang

Diese Seite ist der vollständige Vertrag für Java in KAGAYAKI. Sie beschreibt zuerst Java-Blöcke (`@->{ }<<`) in `.vjava`-Dateien und danach eigene `.java`-Klassen im Projekt. Eine Anleitung mit Schritten steht unter [Java einbetten](../../how-to/embed-java.md).

| Frage | Java-Block `@->{ }<<` | Eigene `.java`-Klasse |
| :--- | :--- | :--- |
| Wo steht der Code? | direkt in der `.vjava`-Datei | in einer Datei im Projektordner |
| Wie wird er aktiv? | sobald das Skript den Block erreicht | über `@Java import {Name}` |
| Was sieht der Code? | `state`, `persistent`, `engine`, `scene` | ein Feld vom Typ `Game` und das Paket `de.swfdtf.game` |
| Kann das Skript warten? | nein | ja, mit `await` |
| Gibt es eine Sperre? | nein, voller Zugriff | ja, bis `"fullAccess": true` gesetzt ist |
| Folge einer Exception | der Aufruf der Engine bricht mit einer Exception ab | Meldung, das Spiel läuft weiter |
| Neu laden im Studio | beim Neuladen des Skripts | automatisch beim Speichern der Datei |

## `@->{ }<<`

**Kategorie:** Java-Einbettung | **Kontext:** Dateiebene und Anweisungsebene | **Visual-Graph-Support:** Nein, Blöcke bleiben beim Speichern unverändert erhalten

### Begrenzer

```text
@->{
    <Java-Code>
}<<

:: <Beschreibung> @->{ <Java-Code> }<<

:: <Beschreibung>
@->{
    <Java-Code>
}<<
```

| Regel | Meldung bei Verstoß |
| :--- | :--- |
| Der Block beginnt mit den vier Zeichen `@->{`. Vor ihnen steht in der Zeile nur Einrückung oder eine Beschreibung mit `::`. | |
| Eine Zeile, die nur aus `:: Beschreibung` besteht, braucht direkt danach eine Zeile, die mit `@->{` beginnt. | `Expected '@->{' after '::' Java block header` |
| Der Block endet mit den drei Zeichen `}<<`. | `Unterminated native Java block '@->{' (missing closing '}<<')` |
| Nach `}<<` darf in derselben Zeile nur ein Kommentar mit `//` oder `#` folgen. | `Unexpected content after '}<<'` |

Das Ende `}<<` wird innerhalb von Java-Texten, Zeichen-Literalen, Textblöcken und Kommentaren nicht erkannt. Du darfst es dort also schreiben. Die Einrückung im Block ist frei. Steht vor der Beschreibung `Kode für VN:` oder `Kode fuer VN:`, wird dieser Vorspann entfernt.

```vjava
label start:
    :: Startgeld setzen @->{ state.set("gold", 10); }<<  // Kommentar ist erlaubt
    :: Bonus berechnen
    @->{
        int gold = state.getInt("gold", 0);
        state.set("gold", gold * 2);
    }<<
    "Du hast [gold] Gold."
```

### Erlaubte Stellen

| Stelle | Erlaubt | Wann der Block läuft |
| :--- | :--- | :--- |
| Dateiebene, außerhalb von Labels | Ja | beim Start eines neuen Spiels, nach den `default`-Werten und vor dem ersten Label |
| in einem `label` | Ja | wenn das Skript die Stelle erreicht |
| in `if`, `elif`, `else` | Ja | wenn der Zweig gewählt wird |
| in den Zweigen von `match` | Ja | wenn der Zweig gewählt wird |
| in `while` und `repeat` | Ja | in jedem Durchlauf |
| in `random` | Ja | wenn der Zweig gezogen wird |
| in `parallel` | Ja | wenn der Zweig läuft |
| in einer Auswahl von `menu` | Ja | nach der Wahl |
| in `room3d` | Nein | Fehler beim Parsen: `Expected script line in room3d block, found JAVA_BLOCK` |

Blöcke auf Dateiebene laufen beim Laden eines Spielstands nicht noch einmal. Ihre Variablen kommen dann aus dem Spielstand.

### Was im Block stehen darf

Ein Block wird vor dem Übersetzen in vier Teile zerlegt.

| Teil | Erkennung | Sichtbarkeit |
| :--- | :--- | :--- |
| Importe | Zeilen mit `import` | gelten für alle Blöcke des Projekts |
| Typen | `class`, `interface`, `enum`, `record`, `@interface` | in allen Blöcken des Projekts; werden zu `public static` |
| Hilfsmethoden und statische Felder | Deklarationen mit `public`, `private`, `protected` oder `static`, `static { }` und Methoden aus Rückgabetyp, Name, Parametern und Rumpf | in allen Blöcken des Projekts; werden zu `public static` |
| Anweisungen | alles Übrige | nur in diesem Block |

Ein Block nur mit Deklarationen tut zur Laufzeit nichts. Hilfsmethoden sind statisch. Sie sehen `state`, `persistent`, `engine` und `scene` nicht von selbst. Gib ihnen diese Werte als Argument mit.

```vjava
@->{
    public static class Held {
        public String name = "Mira";
        public int hp = 20;
    }

    static int wuerfel(int seiten) {
        return new Random().nextInt(seiten) + 1;
    }

    static void addGold(StateStore state, int menge) {
        state.set("gold", state.getInt("gold", 0) + menge);
    }
}<<

label start:
    @->{
        state.set("held", new Held());
        state.set("wurf", wuerfel(6));
        addGold(state, 5);
    }<<
    "[held.name] würfelt [wurf] und hat [gold] Gold."
```

### Zeitpunkt der Übersetzung

| Startart | Wann übersetzt wird | Braucht ein JDK? |
| :--- | :--- | :--- |
| Studio, Quelltext-Projekt, Bibliothek | beim Start der Sitzung, alle Blöcke zusammen, vor dem ersten Label | Ja, mit dem Modul `jdk.compiler` |
| erneuter Start ohne Änderung | gar nicht; die Klassen kommen aus `build/.vjava-cache` | Nein, wenn der Cache passt |
| Neuladen des Skripts | beim Neuladen, wenn sich Blöcke geändert haben | Ja |
| exportiertes Spiel (vpak, JAR) | beim Export; das Spiel enthält fertigen Bytecode | Nein |

Der Cache liegt je Projekt in `build/.vjava-cache/<sha256>.vjc`. Der Schlüssel hängt vom Inhalt aller Blöcke und von der Java-Version ab. Du darfst den Ordner jederzeit löschen. Übersetzt wird mit UTF-8, ohne Annotation-Prozessoren und mit gespeicherten Parameternamen.

### Implizite Importe

Diese Importe stehen in jedem Block bereit:

| Import | Enthält zum Beispiel |
| :--- | :--- |
| `java.lang.*` | `String`, `Math`, `Integer` (Java-Regel) |
| `java.util.*` | `List`, `Map`, `Random`, `HashMap` |
| `de.swfdtf.state.*` | `StateStore`, `PersistentAccess` |
| `de.swfdtf.core.*` | `EngineAPI`, `InputManager`, `GameClock` |
| `de.swfdtf.graphics.*` | `SceneController`, `SpriteNode` |
| `de.swfdtf.math.*` | `Transform2D`, `Easing` |
| `de.swfdtf.parser.VJavaExecutable` | das Interface, das jeder Block erfüllt |
| alle `import`-Zeilen aus Blöcken des Projekts | was du selbst importierst |
| alle Typen und statischen Mitglieder aus Blöcken | `Held`, `wuerfel` aus dem Beispiel oben |

`de.swfdtf.parser.*` und `de.swfdtf.game.*` sind nicht dabei. Für `ScriptRuntime` schreibst du `import de.swfdtf.parser.ScriptRuntime;` in einen Block oder den vollen Namen.

Eigene `.java`-Klassen des Projekts sind in Blöcken nicht sichtbar. Der Compiler meldet dann `cannot find symbol`. Rufe sie im Skript auf und reiche das Ergebnis über eine Variable weiter.

### Injizierte Variablen

| Name | Typ | Inhalt |
| :--- | :--- | :--- |
| `state` | [`StateStore`](pakete/de.swfdtf.state-4.md) | alle Skriptvariablen des laufenden Spiels |
| `persistent` | [`PersistentAccess`](pakete/de.swfdtf.state-2.md) | Daten, die für alle Spielstände gelten |
| `engine` | [`EngineAPI`](engine-api.md#typ-engineapi) | Protokoll, Uhr, Eingabe, Dienste |
| `scene` | [`SceneController`](pakete/de.swfdtf.graphics-11.md) | die 2D-Bühne |

Die vier Namen sind Parameter der erzeugten Methode. Eine eigene lokale Variable mit demselben Namen ist ein Compilerfehler. Eine Variable `game` gibt es in Blöcken nicht. Der erzeugte Rahmen sieht so aus:

```text
public void execute(StateStore state, PersistentAccess persistent,
                    EngineAPI engine, SceneController scene) throws Exception {
    <Anweisungen des Blocks>
}
```

### Rückgabe

Ein Block hat keinen Rückgabewert. `return;` beendet ihn vorzeitig. `return wert;` ist ein Compilerfehler. Ergebnisse gibst du über `state.set("name", wert)` an das Skript zurück.

### Zugriff auf Skriptvariablen

| Aufgabe | Skript | Java-Block |
| :--- | :--- | :--- |
| Lesen | `gold` | `state.getInt("gold", 0)` |
| Lesen ohne Typ | `gold` | `state.get("gold")` |
| Schreiben | `$ gold = 5` | `state.set("gold", 5)` |
| Prüfen | `if gold != null:` | `state.has("gold")` |
| Löschen | | `state.remove("gold")` |

Die typisierten Lesemethoden `getInt`, `getDouble`, `getString` und `getBoolean` verlangen einen Ersatzwert. Er gilt, wenn die Variable fehlt oder nicht passt. Lokale Java-Variablen leben nur bis zum Ende des Blocks. Listen- und Map-Literale aus dem Skript sind unveränderlich. Lege vor dem Ändern eine Kopie an:

```vjava
label start:
    $ taschen = ["Brot", "Seil"]
    @->{
        List<Object> neu = new ArrayList<>((List<?>) state.get("taschen"));
        neu.add("Lampe");
        state.set("taschen", neu);
    }<<
    "Du trägst [taschen.size()] Dinge."
```

### Exceptions und Zeilenzuordnung

| Fehler | Typ | Folge |
| :--- | :--- | :--- |
| Java-Syntax oder Java-Typen falsch | `VJavaCompileException` | Das Spiel startet nicht. |
| Exception im laufenden Block | `IllegalStateException` mit der ursprünglichen Exception als `cause` | Eintrag im Protokoll, danach wird sie an den Aufrufer der Laufzeit weitergegeben. Der Block wird nicht übersprungen. |
| kein JDK vorhanden | `IllegalStateException` mit `System JavaCompiler is unavailable` | Das Spiel startet nicht. |

Die Meldungen haben dieses Format:

```text
[jb_main_vjava_L2_1] main.vjava:3:17 (ERROR): incompatible types: String cannot be converted to int
Error executing VJava block 'jb_main_vjava_L2_1' (main.vjava:2): / by zero
```

`jb_main_vjava_L2_1` ist die Block-ID aus Datei, Startzeile und laufender Nummer. Zwei Dinge solltest du beim Suchen wissen:

- **Laufzeitfehler** nennen die Startzeile des Blocks, nicht die genaue Zeile.
- **Compilerfehler** nennen die Zeile im Block. Beginnt der Java-Code erst in der Zeile nach `@->{`, liegt die Nummer heute um eins zu niedrig. Schau also auch in die nächste Zeile.

`VJavaCompileException` liefert mit `getBlockId()`, `getSourceFile()`, `getLineNumber()` und `getDiagnostics()` dieselben Angaben für Werkzeuge. Der Linter meldet Compilerfehler als `JAVA_COMPILE_ERROR`, siehe [Diagnosen](../diagnostics-and-lints.md).

Willst du einen Fehler überleben, fange ihn im Block:

```vjava
label start:
    $ eingabe = "zwölf"
    @->{
        try {
            state.set("zahl", Integer.parseInt(state.getString("eingabe", "0")));
        } catch (NumberFormatException e) {
            engine.logWarn("Keine Zahl: " + e.getMessage());
            state.set("zahl", 0);
        }
    }<<
    "Zahl: [zahl]"
```

### Threading

Ein Block läuft auf dem Haupt-Thread im Spiel-Takt. Das Bild steht, bis er fertig ist. Es gibt kein Zeitlimit. Der Linter warnt bei `Thread.sleep(` mit `BLOCKING_CALL_IN_JAVA_BLOCK`. Nimm für Pausen die Anweisung `pause`.

Eigene Threads sind möglich. `state.set` ist gegen gleichzeitige Zugriffe gesichert. `scene`, `engine.getInput()` und `engine.getClock()` dürfen nur auf dem Haupt-Thread benutzt werden. Ein fremder Thread wird beim Laden, Zurückrollen und Beenden nicht von der Engine angehalten.

### Sperren

**Für Java-Blöcke gilt heute keine Sperre.** Ein Block darf alles, was Java in diesem Prozess darf: Dateien lesen und schreiben, das Netz benutzen, Programme starten, Reflexion benutzen. `"fullAccess"` in `project.vjava.json` hat darauf keinen Einfluss. Die Klasse `JavaBlockCompiler` hat zwar einen Schalter `setSandboxEnabled`. Er ist aber aus und wird im Programm nirgends eingeschaltet.

Öffne deshalb fremde Projekte nur, wenn du ihrem Autor vertraust. Mehr dazu unter [Persistenz und Sicherheit](../../explanation/persistence-and-security.md).

### Savegame

| Was | Wird gespeichert? |
| :--- | :--- |
| Werte, die du mit `state.set` ablegst | Ja, siehe [Werttypen](types-and-enums.md#werttypen-im-spielstand) |
| Objekte von Klassen aus Blöcken in `state` | Ja, alle Felder außer `static` und `transient` |
| Objekte, die sich im Kreis verweisen | Nein, das Speichern schlägt fehl |
| lokale Variablen eines Blocks | Nein |
| statische Felder aus Blöcken | Nein |
| Werte in `persistent` | Ja, sofort und für alle Spielstände |

> [!WARNING]
> Lege keine Objekte von Block-Klassen in `persistent` ab. Beim nächsten Start ist die Klasse noch nicht übersetzt. Das Laden bricht dann mit `Cannot resolve saved class` ab, und das Spiel startet nicht. Lege Zahlen, Texte, Listen oder Maps ab.

Beim Zurückrollen stellt die Engine die Variablen wieder her und führt Blöcke danach erneut aus. Schreibe Blöcke so, dass ein zweiter Lauf nichts kaputt macht. `state.blockRollback()` verhindert das Zurückrollen über eine Stelle hinaus.

### Hot-Reload

Beim Neuladen eines Skripts werden geänderte Blöcke neu übersetzt. Schlägt das fehl, läuft die alte Fassung weiter und eine Meldung erscheint. Objekte in Skriptvariablen werden auf die neue Klasse übertragen, passend nach Feldnamen.

## Eigene Java-Klassen

**Kategorie:** Java-Einbettung | **Kontext:** `.java`-Dateien im Projektordner | **Visual-Graph-Support:** Nein

### `@Java import`

```text
@Java import {<Klasse>, <paket.Klasse>}
```

| Regel | Meldung bei Verstoß |
| :--- | :--- |
| Die Zeile steht am Anfang der Datei, vor allen Deklarationen. Mehrere Zeilen sind erlaubt. Kommentare davor sind erlaubt. | `'@Java import' must be at the start of the file` |
| Die Klammern enthalten Klassennamen, durch Komma getrennt. | `Expected '@Java import {Name, paket.Name}'` |
| Jeder Name ist ein gültiger Java-Name. | `Invalid class name in '@Java import'` |
| Die Klasse liegt im Projekt. | `'@Java import': keine Klasse 'X'. Vorhanden: <Liste>` |

Ein Name ist der einfache Klassenname, der volle Name mit Paket oder das Ende des Ordnerpfads. Für `inventar/Rucksack.java` gehen also `Rucksack` und `inventar.Rucksack`. Importierte Namen gelten im ganzen Projekt für Ausdrücke. Ein Aufruf als eigene Zeile, etwa `Kampf.angriff(5)`, wird nur in Dateien erkannt, die selbst eine `@Java import`-Zeile haben.

```vjava
@Java import {Kampf, inventar.Rucksack}

label start:
    $ schaden = Kampf.angriff(5)
    Rucksack.nimm("Seil")
    "Du machst [schaden] Schaden."
```

### Welche Dateien übersetzt werden

Sobald irgendeine Datei `@Java import` enthält, werden alle `.java`-Dateien des Projekts übersetzt. Ohne diese Zeile fasst die Engine keine `.java`-Datei an.

| Ausgelassen | Grund |
| :--- | :--- |
| Ordner, deren Name mit `.` beginnt | versteckt |
| `lib` | fremde JAR-Dateien |
| `test`, `tests` | eigene Tests |
| `.git`, `.gradle`, `build`, `out`, `dist`, `saves` | erzeugte Daten |
| Dateien, deren Name mit `.` beginnt | versteckt |
| `module-info.java`, `package-info.java` | ohne Spielklasse |

| Regel | Meldung bei Verstoß |
| :--- | :--- |
| Jeder einfache Klassenname kommt nur einmal vor. | `Zwei Klassen heissen 'X': <Pfad> und <Pfad>` |
| Die Pakete `de.swfdtf`, `java` und `javax` und ihre Unterpakete sind reserviert. | `Paket '<Name>' ist reserviert` |
| Zum Übersetzen braucht es ein JDK. | `Fuer eigene .java-Dateien braucht die Engine ein JDK (jdk.compiler)` |

Quelltext und Bytecode haben Java-Version 21. Ändert sich nichts, wird das letzte Ergebnis weiterbenutzt.

### Sichtbarkeit im Skript

| Element | Aus dem Skript erreichbar? | Schreibweise |
| :--- | :--- | :--- |
| `public`-Methode mit `@VJava` | Ja | `Kampf.angriff(5)` |
| `@VJava`-Methode ohne Parameter | Ja, auch ohne Klammern | `Kampf.hp` |
| Methode ohne `@VJava` | Nein: `Keine @VJava-Methode 'x' mit n Argument(en) in <Klasse>` | |
| `@VJava`-Methode, die nicht `public` ist | Fehler beim Start: `@VJava-Methode 'x' muss public sein` | |
| öffentliches Feld | Ja, lesend | `wolf.name` |
| Enum-Konstante | Ja | `Farbe.ROT` |
| Konstruktor | Ja | `Gegner("Wolf", 30)` oder `new Gegner("Wolf", 30)` |

`Kampf.angriff(5)` läuft auf dem einen gemeinsamen Objekt der Klasse. Die Engine legt es selbst an und braucht dafür einen Konstruktor ohne Parameter. Fehlt er, meldet sie `kann nicht erzeugt werden`. Weitere Objekte legst du mit dem Konstruktor an. Innere Klassen müssen `static` sein.

Eine nicht gefundene `@VJava`-Methode ist ein harter Fehler: Die `IllegalArgumentException` wird an den Aufrufer weitergegeben.

### Erlaubte Typen

**Argumente.** Die Engine sucht die am besten passende Überladung. Zahlen werden umgewandelt, auch in einen kleineren Typ. `null` passt nicht auf primitive Parameter. Variable Argumentlisten gehen. Ein Text passt auf einen Parameter vom Typ `Runnable`: Wird das `Runnable` ausgeführt, springt das Spiel zum Label mit diesem Namen.

**Rückgabewerte.** Jeder Typ ist erlaubt. `Await<T>` hat eine besondere Bedeutung mit `await`. In Variablen gehören nur Werte, die der Spielstand kennt.

**`@Save`-Felder.** Erlaubt sind:

| Typ | Hinweis |
| :--- | :--- |
| primitive Typen und ihre Wrapper | |
| `String`, `BigInteger`, `BigDecimal`, `Number`, `Object` | |
| Enums | |
| `Collection`, `Map` und ihre Untertypen | Inhalte müssen selbst speicherbar sein |
| eigene Klassen des Projekts | Konstruktor ohne Parameter empfohlen |
| Arrays aus primitiven Typen, `String`, Zahlentypen, `Boolean`, `Object` | |

Alles andere meldet beim Start `@Save-Feld '<Name>' hat den nicht speicherbaren Typ <Typ>`. `static` ist mit `@Save` verboten.

### Exceptions und Zeilenzuordnung

| Fehler | Folge |
| :--- | :--- |
| Compilerfehler | `VJavaCompileException` mit Datei und Zeile, etwa `Kaputt.java:2: incompatible types`. Das Spiel startet nicht. |
| Exception in einer Methode | Meldung `Java-Fehler Kampf.java:12: <Exception>` im Protokoll und als Hinweis im Spiel, je Stelle einmal. Die Anweisung wird übersprungen, eine Zuweisung unterbleibt. |
| Exception in einem Ausdruck im Dialogtext | dieselbe Meldung; im Text bleibt der Ausdruck in eckigen Klammern stehen |
| `StackOverflowError` | wie eine Exception |
| andere `VirtualMachineError`, etwa zu wenig Speicher | wird weitergegeben, das Spiel endet |
| Aufruf dauert über 100 ms | eine Warnung `Java-Aufruf <Name> dauerte <n> ms und haelt das Spiel an` |
| Endlosschleife | das Spiel steht; es gibt kein Zeitlimit |

### Threading

Alle Aufrufe, Ereignisse und `game.after`-Aufgaben laufen auf dem Haupt-Thread. `Await` ist gegen gleichzeitige Zugriffe gesichert, du darfst `complete` also aus einem eigenen Thread aufrufen. Alle Methoden von `Game` gehören auf den Haupt-Thread. Eigene Threads brauchen `"fullAccess": true`.

### Sperren

Ohne Freischaltung prüft die Engine eigene Klassen zweimal: erst den Quelltext, dann den Bytecode. Fertig übersetzte Klassen aus einem Export werden beim Laden ebenfalls geprüft. Die Meldung nennt Datei und Fund:

```text
Sandbox: Boese.java benutzt java.io.File. Freischalten: project.vjava.json "java": {"fullAccess": true}
```

**Prüfung des Quelltexts.** Diese Zeichenfolgen dürfen nicht vorkommen. Kommentare zählen nicht mit, Texte in Anführungszeichen schon:

| Bereich | Gesperrt |
| :--- | :--- |
| Dateien | `java.io.File`, `java.io.FileInputStream`, `java.io.FileOutputStream`, `java.io.FileWriter`, `java.io.FileReader`, `java.io.RandomAccessFile`, `java.nio.file.` |
| Prozesse und System | `Runtime.getRuntime`, `ProcessBuilder`, `System.exit`, `System.load` |
| Netz | `java.net.Socket`, `java.net.ServerSocket`, `java.net.URL`, `java.net.HttpURLConnection`, `java.net.http.` |
| Reflexion | `Class.forName`, `java.lang.reflect.` |

Gesucht wird der Textanfang. `java.net.URL` trifft deshalb auch `java.net.URLEncoder`.

**Prüfung des Bytecodes.** Hier gilt eine Liste des Erlaubten. Alles andere ist gesperrt.

| Paket | Erlaubt |
| :--- | :--- |
| eigene Klassen des Projekts | alles |
| `de.swfdtf.game` | alles |
| `java.lang` | alles außer `Runtime`, `Process`, `ProcessBuilder`, `ProcessHandle`, `Thread`, `ThreadGroup`, `ThreadLocal`, `InheritableThreadLocal`, `ClassLoader`, `SecurityManager`, `Module`, `ModuleLayer`, `StackWalker`, `Compiler`, `ScopedValue` |
| `java.lang.annotation`, `java.lang.runtime` | alles |
| `java.lang.invoke` | nur was der Compiler selbst einsetzt: `LambdaMetafactory`, `StringConcatFactory`, `ConstantBootstraps`, `ObjectMethods`, `SwitchBootstraps` |
| `java.util` | alles außer `Timer`, `TimerTask`, `ServiceLoader`, `Formatter` |
| `java.util.function`, `java.util.stream`, `java.util.regex`, `java.util.random` | alles, aber keine parallelen Streams |
| `java.util.concurrent` | nur Klassen, deren Name mit `ConcurrentHash` oder `CopyOnWrite` beginnt |
| `java.util.concurrent.atomic` | alles |
| `java.math`, `java.text`, `java.time` samt Unterpaketen | alles |
| `java.io` | nur `Serializable`, `Closeable`, `IOException`, `UncheckedIOException` und `PrintStream` ohne Konstruktor |

Einzelne Mitglieder sind weiter eingeschränkt:

| Klasse | Erlaubt oder gesperrt |
| :--- | :--- |
| `System` | nur `currentTimeMillis`, `nanoTime`, `arraycopy`, `identityHashCode`, `lineSeparator`, `out`, `err` |
| `Class` | nur `getSimpleName`, `getName`, `getTypeName`, `getEnumConstants`, `isInstance`, `cast`, `hashCode`, `equals`, `toString`, `desiredAssertionStatus` |
| `Object` | gesperrt: `wait`, `notify`, `notifyAll` |
| `Collection` und Streams | gesperrt: `parallelStream`, `parallel` |
| `Arrays` | gesperrt: alle Methoden, deren Name mit `parallel` beginnt |
| `native`-Methoden | gesperrt |

Damit sind unter anderem diese Pakete gesperrt: `java.net`, `java.nio`, `java.sql`, `java.awt`, `javax.*`, `java.lang.reflect` und alle Pakete der Engine außer `de.swfdtf.game`.

**Freischalten** in `project.vjava.json`:

```json
{
  "title": "Mein Spiel",
  "java": { "fullAccess": true }
}
```

Damit entfallen beide Prüfungen, und die Engine schreibt beim Start eine Warnung ins Protokoll.

Die Sperre schützt vor Versehen, sie ist keine Sicherheitsgrenze. Ein fremdes Projekt kann `fullAccess` selbst setzen oder einen Java-Block benutzen.

### Der Ordner `lib`

Mit `"fullAccess": true` kommen alle `*.jar`-Dateien direkt in `lib/` auf den Klassenpfad. Unterordner zählen nicht. Ohne Freischaltung werden sie übergangen, mit der Warnung `lib/*.jar wird ohne "java": {"fullAccess": true} ignoriert`. Java-Blöcke sehen diese JARs nicht.

### Savegame

| Was | Wird gespeichert? |
| :--- | :--- |
| `@Save`-Felder des gemeinsamen Objekts einer Klasse | Ja, im Schlüssel `__java.save` |
| Felder ohne `@Save` am gemeinsamen Objekt | Nein |
| Objekte in Skriptvariablen | Ja, alle Felder außer `static` und `transient` |
| Objekte in `persistent` | Ja |
| offenes `await` | Der Wartezustand ja. Nach dem Laden wird die Methode erneut aufgerufen. |
| offenes `game.call` und offene `game.after`-Aufgaben | Nein |
| zwei Variablen mit demselben Objekt | Ja, aber nach dem Laden sind es zwei Objekte |
| Objekte, die sich im Kreis verweisen | Nein, das Speichern meldet einen Fehler |

`@Save transient` wird zwar geschrieben, beim Laden aber nicht zurückgesetzt. Benutze die beiden nicht zusammen. Passt ein gespeicherter Wert nicht mehr zum Feldtyp, meldet die Engine das und behält die übrigen Werte.

### Hot-Reload

Im Studio prüft die Engine jede halbe Sekunde, ob sich eine `.java`-Datei geändert hat. Dann übersetzt sie neu und tauscht die Klassen aus. Variablen, Stelle im Skript und `@Save`-Werte bleiben, danach läuft `@OnLoad`. Offene `game.after`-Aufgaben gehen verloren. Bei einem Compilerfehler erscheint `Reload Error`, und die alte Fassung läuft weiter. Aus eigenem Code löst `EngineAPI.requestLiveReload()` dasselbe aus.

In exportierten Spielen und im Web gibt es kein Neuladen, weil dort kein Quelltext liegt.

## Siehe auch

- [Java einbetten](../../how-to/embed-java.md)
- [Engine-API](engine-api.md)
- [Ereignisse und Hooks](events-and-hooks.md)
- [Typen und Enums](types-and-enums.md)
- [Aufbau des Spielstands](../save-schema.md)
