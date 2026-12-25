# Ausdrücke, Methoden und Funktionen im Skript

Diese Seite zeigt, was du in einem Ausdruck der Geschichte aufrufen darfst. Ein Ausdruck steht zum Beispiel hinter `$ x =`, hinter `if` oder in `[name]` im Text. Die Regeln für Zahlen, Texte und Operatoren stehen in der [Spezifikation](../vjava-specification.md#ausdrücke-der-geschichte).

## Das Wichtigste zuerst

- Es gibt genau **eine** freie eingebaute Funktion: [`flag`](#flag). `len`, `str`, `random`, `min` und `print` gibt es in Ausdrücken der Geschichte nicht. Der Versuch bricht mit `Unknown function or class` ab.
- Zum Rechnen gibt es das Objekt [`Math`](#math). Die Länge einer Liste liefert `liste.size()`.
- Bei Texten, Zahlen, Listen und Maps darfst du ihre öffentlichen Java-Methoden aufrufen. Gesperrt sind nur die Namen unter [Gesperrte Namen](#gesperrte-namen).
- Statische Methoden gehen nur bei `Math`. `String.format` und `String.join` sind nicht erreichbar.
- Eigene Klassen aus `@Java import` darfst du mit `Name()` oder `new Name()` erzeugen. Siehe [Java einbetten](../../how-to/embed-java.md).
- Funktionen der [Kernsprache](../statements/kernsprache.md) kannst du hier nicht aufrufen.

Eine Methode ohne Argumente darfst du auch ohne Klammern schreiben: `liste.size` und `liste.size()` liefern dasselbe. Zuerst sucht die Engine ein Feld mit dem Namen, dann eine Methode `name()`, dann `getName()`, dann `isName()` und bei einer Map zuletzt den Schlüssel.

### Eine Methode allein in einer Zeile

`$` verlangt immer ein `=`. Eine Zeile wie `$ liste.add("x")` ist ein Parserfehler. Speichere das Ergebnis in einer Variablen: `$ ok = liste.add("x")`. Ganz ohne `$` geht ein Aufruf nur in Dateien, die mit `@Java import {Klasse}` beginnen.

### Welche Liste darf ich ändern?

`[1, 2]` und `{"a": 1}` im Skript sind **unveränderlich**. `add` oder `put` darauf bricht mit `IllegalStateException` ab. Eine änderbare Liste oder Map legst du in einem Java-Block an:

```vjava
label start:
    @->{
        state.set("tasche", new java.util.ArrayList<String>());
    }<<
    $ ok = tasche.add("Trank")
    $ ok = tasche.add("Seil")
    if tasche.contains("Seil"):
        "Du hast [tasche.size()] Dinge dabei."
    return
```

## `flag`

**Kategorie:** Freie Funktion | **Kontext:** Ausdrücke in `$`, `if`, `elif`, `while`, `repeat`, `match`, `default`, `define`, `return`, Screens und `[name]` im Text | **Visual-Graph-Support:** Nein

**Herkunft:** eingebaut (`ConditionEvaluator`, `ScriptFlags`) | **Thread-Safety:** Die Quelle ist `volatile` und darf aus jedem Thread gesetzt werden.

### Kurzbeschreibung

Fragt, ob ein Schalter eingeschaltet ist. So lässt sich ein Teil des Spiels von außen an- und abschalten, zum Beispiel ein Winterfest.

### Signaturen & Überladungen

```text
flag(name: String) -> Boolean
```

### Argumente (`args`)

| Name | Typ | Wertebereich/Constraints | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `name` | Text | beliebiger Text, genau ein Argument | ja | keiner | Name des Schalters. |

### Rückgabewert

- **Typ:** `Boolean`
- **Bedeutung:** `true`, wenn die Quelle den Schalter als eingeschaltet meldet. Ohne Quelle immer `false`.

### Fehler / Exceptions

| Fehler | Wann |
| :--- | :--- |
| `IllegalArgumentException`: `flag() erwartet genau einen Namen` | kein oder mehr als ein Argument |
| `IllegalArgumentException`: `flag() erwartet einen Text als Namen` | Argument ist kein Text |

### Beispiel

```vjava
label start:
    if flag("winterfest"):
        "Überall hängen Lichter."
    else:
        "Ein ganz normaler Tag."
    return
```

Die Quelle setzt dein Java-Programm einmal beim Start:

```java
class SchalterSetzen {
    static void start() {
        de.swfdtf.core.ScriptFlags.install(name -> name.equals("winterfest"));
    }
}
```

## `Math`

**Kategorie:** Eingebautes Objekt | **Kontext:** Ausdrücke in `$`, `if`, `elif`, `while`, `repeat`, `match`, `default`, `define`, `return`, Screens und `[name]` im Text | **Visual-Graph-Support:** Nein

**Herkunft:** Java-Klasse `java.lang.Math` | **Thread-Safety:** Threadsicher.

### Kurzbeschreibung

Rechenfunktionen und die Konstanten `Math.PI`, `Math.E` und `Math.TAU`.

### Signaturen & Überladungen

```text
Math.<methode>(<zahl> {, <zahl>}) -> Zahl
Math.PI
Math.E
Math.TAU
```

### Argumente (`args`)

| Name | Typ | Wertebereich/Constraints | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `zahl` | Zahl | ganze Zahl oder Kommazahl | je nach Methode | keiner | Die Engine wählt die passende Überladung und wandelt Zahlen um. `Math.max(1, 2.5)` rechnet mit Kommazahlen. |

### Rückgabewert

- **Typ:** `Integer`, `Long`, `Float` oder `Double`
- **Bedeutung:** Ergebnis der Rechnung. Der Typ hängt von der Überladung ab.

### Fehler / Exceptions

| Fehler | Wann |
| :--- | :--- |
| `IllegalArgumentException`: `No matching method` | Name oder Zahl der Argumente passt nicht |
| `IllegalStateException` | Die Methode selbst wirft einen Fehler, zum Beispiel `addExact` bei Überlauf |

### Beispiel

```vjava
label start:
    $ wurf = (Math.random() * 6).intValue() + 1
    $ schaden = Math.max(0, wurf - 2)
    "Du würfelst [wurf] und machst [schaden] Schaden."
    return
```

**Alle Methoden** (Stand Java 21, spätere Versionen bringen zusätzliche mit):

| Methode | Überladungen | Wirkung |
| :--- | :--- | :--- |
| `abs` | `abs(int), abs(long), abs(float), abs(double)` | Betrag, also ohne Minus. |
| `absExact` | `absExact(int), absExact(long)` | Betrag, mit Fehler bei Überlauf. |
| `acos` | `acos(double)` | Arkuskosinus in Radiant. |
| `addExact` | `addExact(int, int), addExact(long, long)` | Summe, mit Fehler bei Überlauf. |
| `asin` | `asin(double)` | Arkussinus in Radiant. |
| `atan` | `atan(double)` | Arkustangens in Radiant. |
| `atan2` | `atan2(double y, double x)` | Winkel eines Punkts in Radiant. |
| `cbrt` | `cbrt(double)` | Kubikwurzel. |
| `ceil` | `ceil(double)` | Aufrunden, Ergebnis `Double`. |
| `ceilDiv` | `ceilDiv(int, int), ceilDiv(long, int), ceilDiv(long, long)` | Teilen und aufrunden. |
| `ceilDivExact` | `ceilDivExact(int, int), ceilDivExact(long, long)` | Wie `ceilDiv`, mit Fehler bei Überlauf. |
| `ceilMod` | `ceilMod(int, int), ceilMod(long, int), ceilMod(long, long)` | Rest zu `ceilDiv`. |
| `clamp` | `clamp(long, int, int), clamp(long, long, long), clamp(double, double, double), clamp(float, float, float)` | Begrenzt den ersten Wert auf den Bereich vom zweiten bis zum dritten. |
| `copySign` | `copySign(double, double), copySign(float, float)` | Betrag des ersten mit Vorzeichen des zweiten Werts. |
| `cos` | `cos(double)` | Kosinus, Winkel in Radiant. |
| `cosh` | `cosh(double)` | Kosinus hyperbolicus. |
| `decrementExact` | `decrementExact(int), decrementExact(long)` | Minus eins, mit Fehler bei Überlauf. |
| `divideExact` | `divideExact(int, int), divideExact(long, long)` | Teilen, mit Fehler bei Überlauf. |
| `exp` | `exp(double)` | e hoch x. |
| `expm1` | `expm1(double)` | e hoch x, minus 1. |
| `floor` | `floor(double)` | Abrunden, Ergebnis `Double`. |
| `floorDiv` | `floorDiv(int, int), floorDiv(long, int), floorDiv(long, long)` | Teilen und abrunden. |
| `floorDivExact` | `floorDivExact(int, int), floorDivExact(long, long)` | Wie `floorDiv`, mit Fehler bei Überlauf. |
| `floorMod` | `floorMod(int, int), floorMod(long, int), floorMod(long, long)` | Rest, der bei positivem Teiler nie negativ ist. |
| `fma` | `fma(double, double, double), fma(float, float, float)` | a mal b plus c, nur einmal gerundet. |
| `getExponent` | `getExponent(double), getExponent(float)` | Zweierexponent der Zahl. |
| `hypot` | `hypot(double, double)` | Länge der längsten Seite im rechtwinkligen Dreieck. Gut für Abstände. |
| `IEEEremainder` | `IEEEremainder(double, double)` | Rest nach IEEE 754. |
| `incrementExact` | `incrementExact(int), incrementExact(long)` | Plus eins, mit Fehler bei Überlauf. |
| `log` | `log(double)` | Natürlicher Logarithmus. |
| `log10` | `log10(double)` | Logarithmus zur Basis 10. |
| `log1p` | `log1p(double)` | Natürlicher Logarithmus von 1 plus x. |
| `max` | `max(int, int), max(long, long), max(float, float), max(double, double)` | Größerer Wert. |
| `min` | `min(int, int), min(long, long), min(float, float), min(double, double)` | Kleinerer Wert. |
| `multiplyExact` | `multiplyExact(int, int), multiplyExact(long, int), multiplyExact(long, long)` | Produkt, mit Fehler bei Überlauf. |
| `multiplyFull` | `multiplyFull(int, int)` | Produkt zweier `int` als `long`. |
| `multiplyHigh` | `multiplyHigh(long, long)` | Obere 64 Bit des Produkts. |
| `negateExact` | `negateExact(int), negateExact(long)` | Vorzeichen drehen, mit Fehler bei Überlauf. |
| `nextAfter` | `nextAfter(double, double), nextAfter(float, double)` | Nächste darstellbare Zahl in Richtung des zweiten Werts. |
| `nextDown` | `nextDown(double), nextDown(float)` | Nächstkleinere darstellbare Zahl. |
| `nextUp` | `nextUp(double), nextUp(float)` | Nächstgrößere darstellbare Zahl. |
| `pow` | `pow(double, double)` | Potenz. |
| `random` | `random()` | Zufallszahl von 0 bis unter 1. Kein fester Startwert, daher nicht wiederholbar. |
| `rint` | `rint(double)` | Rundet zur nächsten ganzen Zahl, bei genau der Mitte zur geraden. Ergebnis `Double`. |
| `round` | `round(float), round(double)` | Kaufmännisch runden. Ergebnis `Integer` bei `float`, sonst `Long`. |
| `scalb` | `scalb(double, int), scalb(float, int)` | Zahl mal 2 hoch n. |
| `signum` | `signum(double), signum(float)` | -1, 0 oder 1 als Vorzeichen. |
| `sin` | `sin(double)` | Sinus, Winkel in Radiant. |
| `sinh` | `sinh(double)` | Sinus hyperbolicus. |
| `sqrt` | `sqrt(double)` | Wurzel. Bei negativen Zahlen `NaN`. |
| `subtractExact` | `subtractExact(int, int), subtractExact(long, long)` | Differenz, mit Fehler bei Überlauf. |
| `tan` | `tan(double)` | Tangens, Winkel in Radiant. |
| `tanh` | `tanh(double)` | Tangens hyperbolicus. |
| `toDegrees` | `toDegrees(double)` | Radiant in Grad. |
| `toIntExact` | `toIntExact(long)` | `long` zu `int`, mit Fehler bei Überlauf. |
| `toRadians` | `toRadians(double)` | Grad in Radiant. |
| `ulp` | `ulp(double), ulp(float)` | Abstand zur nächsten darstellbaren Zahl. |
| `unsignedMultiplyHigh` | `unsignedMultiplyHigh(long, long)` | Obere 64 Bit des vorzeichenlosen Produkts. |

Zufallszweige ohne Rechnen baust du mit [`random`](../statements/kontrollfluss.md#random).

## `Text-Methoden`

**Kategorie:** Methoden von Texten | **Kontext:** Ausdrücke in `$`, `if`, `elif`, `while`, `repeat`, `match`, `default`, `define`, `return`, Screens und `[name]` im Text | **Visual-Graph-Support:** Nein

**Herkunft:** Java-Klasse `java.lang.String` | **Thread-Safety:** Threadsicher, Texte sind unveränderlich.

### Kurzbeschreibung

Texte untersuchen, zerlegen und umformen. Keine Methode ändert den alten Text. Alle liefern einen neuen Wert.

### Signaturen & Überladungen

```text
<text>.<methode>({<argument>}) -> Wert
<text>[<i>] -> Text
<text>[<von>:<bis>] -> Text
```

### Argumente (`args`)

| Name | Typ | Wertebereich/Constraints | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `argument` | je nach Methode | siehe Tabelle unten | je nach Methode | keiner | Stellen zählen ab 0. |
| `i` | ganze Zahl | 0 bis Länge minus 1 | ja | keiner | Ein Zeichen als Text. |
| `von` | ganze Zahl | negativ zählt vom Ende | nein | 0 | Anfang, ist dabei. |
| `bis` | ganze Zahl | negativ zählt vom Ende | nein | Länge | Ende, ist nicht dabei. |

### Rückgabewert

- **Typ:** je nach Methode Text, Zahl oder Wahrheitswert
- **Bedeutung:** siehe Tabelle unten

### Fehler / Exceptions

| Fehler | Wann |
| :--- | :--- |
| `IllegalArgumentException`: `Index i out of bounds for length n` | `text[i]` außerhalb |
| `IllegalStateException`: `Error invoking method` | Die Methode selbst scheitert, zum Beispiel `substring(99)` |
| `IllegalArgumentException`: `No matching method` | Name oder Argumente passen nicht |
| `IllegalStateException`: `Cannot access member` | Der Wert ist `null` |

### Beispiel

```vjava
default name = "Lena"

label start:
    $ gross = name.toUpperCase()
    $ anfang = name[0]
    if name.startsWith("L") and name.length() == 4:
        "[gross] beginnt mit [anfang]."
    return
```

**Alle Methoden:**

| Methode | Überladungen | Wirkung |
| :--- | :--- | :--- |
| `charAt` | `charAt(int)` | Einzelnes Zeichen. Ist kein Text: `name.charAt(0) == "L"` ist immer falsch. Nimm `name[0]`. |
| `chars` | `chars()` | Zeichen als Datenstrom. |
| `codePointAt` | `codePointAt(int)` | Unicode-Nummer an der Stelle. |
| `codePointBefore` | `codePointBefore(int)` | Unicode-Nummer vor der Stelle. |
| `codePointCount` | `codePointCount(int, int)` | Zahl der Unicode-Zeichen im Bereich. |
| `codePoints` | `codePoints()` | Unicode-Nummern als Datenstrom. |
| `compareTo` | `compareTo(String)` | Kleiner 0, 0 oder größer 0 nach Reihenfolge. |
| `compareToIgnoreCase` | `compareToIgnoreCase(String)` | Wie `compareTo`, Groß und Klein egal. |
| `concat` | `concat(String)` | Hängt an. |
| `contains` | `contains(CharSequence)` | Kommt der Text vor? |
| `contentEquals` | `contentEquals(CharSequence), contentEquals(StringBuffer)` | Gleicher Inhalt? |
| `describeConstable` | `describeConstable()` | Für Java-Werkzeuge, im Skript ohne Nutzen. |
| `endsWith` | `endsWith(String)` | Endet der Text so? |
| `equals` | `equals(Object)` | Gleich? Einfacher ist `==`. |
| `equalsIgnoreCase` | `equalsIgnoreCase(String)` | Gleich, Groß und Klein egal? |
| `formatted` | `formatted(Object[])` | Setzt Werte in `%s`, `%d` und `%.1f` ein. Komma oder Punkt richtet sich nach der Sprache des Systems. |
| `getBytes` | `getBytes(), getBytes(String), getBytes(Charset), getBytes(int, int, byte[], int)` | Bytes des Texts. |
| `getChars` | `getChars(int, int, char[], int)` | Kopiert Zeichen in ein Feld. |
| `hashCode` | `hashCode()` | Hashwert. |
| `indent` | `indent(int)` | Rückt Zeilen ein oder aus. |
| `indexOf` | `indexOf(String), indexOf(String, int), indexOf(String, int, int), indexOf(int), indexOf(int, int), indexOf(int, int, int)` | Erste Stelle, sonst -1. |
| `intern` | `intern()` | Gemeinsame Kopie des Texts. |
| `isBlank` | `isBlank()` | Leer oder nur Leerzeichen? |
| `isEmpty` | `isEmpty()` | Leer? |
| `lastIndexOf` | `lastIndexOf(String), lastIndexOf(String, int), lastIndexOf(int), lastIndexOf(int, int)` | Letzte Stelle, sonst -1. |
| `length` | `length()` | Zahl der Zeichen. |
| `lines` | `lines()` | Zeilen als Datenstrom. |
| `matches` | `matches(String)` | Passt der ganze Text auf den regulären Ausdruck? |
| `offsetByCodePoints` | `offsetByCodePoints(int, int)` | Stelle nach n Unicode-Zeichen. |
| `regionMatches` | `regionMatches(int, String, int, int), regionMatches(boolean, int, String, int, int)` | Vergleicht Teilstücke. |
| `repeat` | `repeat(int)` | Wiederholt den Text. |
| `replace` | `replace(CharSequence, CharSequence), replace(char, char)` | Ersetzt alle Vorkommen. |
| `replaceAll` | `replaceAll(String, String)` | Ersetzt nach regulärem Ausdruck. |
| `replaceFirst` | `replaceFirst(String, String)` | Ersetzt den ersten Treffer eines regulären Ausdrucks. |
| `split` | `split(String), split(String, int)` | Teilt auf. Ergebnis ist ein Feld mit `length` und `[i]`. |
| `splitWithDelimiters` | `splitWithDelimiters(String, int)` | Wie `split`, behält die Trenner. |
| `startsWith` | `startsWith(String), startsWith(String, int)` | Beginnt der Text so? |
| `strip` | `strip()` | Entfernt Leerraum an beiden Enden. |
| `stripIndent` | `stripIndent()` | Entfernt gemeinsame Einrückung. |
| `stripLeading` | `stripLeading()` | Entfernt Leerraum am Anfang. |
| `stripTrailing` | `stripTrailing()` | Entfernt Leerraum am Ende. |
| `subSequence` | `subSequence(int, int)` | Teilstück. |
| `substring` | `substring(int), substring(int, int)` | Teiltext ab der Stelle, das Ende ist nicht dabei. Kürzer: `text[1:3]`. |
| `toCharArray` | `toCharArray()` | Feld mit allen Zeichen. |
| `toLowerCase` | `toLowerCase(), toLowerCase(Locale)` | Kleinbuchstaben. |
| `toString` | `toString()` | Der Text selbst. |
| `toUpperCase` | `toUpperCase(), toUpperCase(Locale)` | Großbuchstaben. |
| `translateEscapes` | `translateEscapes()` | Übersetzt Zeichenfolgen wie `\n`. |
| `trim` | `trim()` | Entfernt Leerzeichen an beiden Enden. |

`transform` und `resolveConstantDesc` brauchen Java-Funktionsobjekte und sind im Skript nicht nutzbar. `format`, `join`, `valueOf`, `copyValueOf` sind statisch und scheitern.

## `Listen-Methoden`

**Kategorie:** Methoden von Listen | **Kontext:** Ausdrücke in `$`, `if`, `elif`, `while`, `repeat`, `match`, `default`, `define`, `return`, Screens und `[name]` im Text | **Visual-Graph-Support:** Nein

**Herkunft:** Java-Klassen, die `java.util.List` umsetzen | **Thread-Safety:** Nicht threadsicher.

### Kurzbeschreibung

Listen lesen und ändern. Listen aus dem Skript, also `[1, 2]`, `0..3` und Teilstücke, sind unveränderlich. Siehe [Welche Liste darf ich ändern?](#welche-liste-darf-ich-ändern).

### Signaturen & Überladungen

```text
<liste>.<methode>({<argument>}) -> Wert
<liste>[<i>] -> Element
<liste>[<von>:<bis>] -> Liste
<liste>.get?(<i>) -> Option
```

### Argumente (`args`)

| Name | Typ | Wertebereich/Constraints | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `argument` | je nach Methode | siehe Tabelle unten | je nach Methode | keiner | Stellen zählen ab 0. |
| `i` | ganze Zahl | bei `[i]` ab 0, bei `get?` auch negativ vom Ende | ja | keiner | Stelle. |
| `von` | ganze Zahl | negativ zählt vom Ende | nein | 0 | Anfang, ist dabei. |
| `bis` | ganze Zahl | negativ zählt vom Ende | nein | Länge | Ende, ist nicht dabei. |

### Rückgabewert

- **Typ:** je nach Methode
- **Bedeutung:** siehe Tabelle unten

### Fehler / Exceptions

| Fehler | Wann |
| :--- | :--- |
| `IllegalArgumentException`: `Index i out of bounds for length n` | `liste[i]` außerhalb, auch bei negativer Zahl |
| `IllegalStateException`: `Error invoking method 'add'` | Die Liste ist unveränderlich |
| `IllegalArgumentException`: `get?() requires a list` | `get?` auf etwas anderem als einer Liste |

### Beispiel

```vjava
default farben = ["rot", "blau", "gelb"]

label start:
    $ letzte = farben[-1:]
    $ vierte = farben.get?(3)
    if vierte.present:
        "Es gibt eine vierte Farbe."
    else:
        "Es sind nur [farben.size()] Farben."
    return
```

**Alle Methoden** einer änderbaren Liste (`ArrayList`):

| Methode | Überladungen | Wirkung |
| :--- | :--- | :--- |
| `add` | `add(Object), add(int, Object)` | Hängt an oder fügt an der Stelle ein. |
| `addAll` | `addAll(Collection), addAll(int, Collection)` | Fügt alle Elemente einer Liste ein. |
| `addFirst` | `addFirst(Object)` | Fügt vorn ein. |
| `addLast` | `addLast(Object)` | Hängt hinten an. |
| `clear` | `clear()` | Leert die Liste. |
| `contains` | `contains(Object)` | Ist das Element enthalten? |
| `containsAll` | `containsAll(Collection)` | Sind alle enthalten? |
| `ensureCapacity` | `ensureCapacity(int)` | Reserviert Speicher. |
| `equals` | `equals(Object)` | Gleicher Inhalt? Einfacher ist `==`. |
| `get` | `get(int)` | Element an der Stelle. Einfacher ist `liste[i]`. |
| `getFirst` | `getFirst()` | Erstes Element. |
| `getLast` | `getLast()` | Letztes Element. |
| `hashCode` | `hashCode()` | Hashwert. |
| `indexOf` | `indexOf(Object)` | Erste Stelle, sonst -1. |
| `isEmpty` | `isEmpty()` | Leer? |
| `iterator` | `iterator()` | Java-Iterator. |
| `lastIndexOf` | `lastIndexOf(Object)` | Letzte Stelle, sonst -1. |
| `listIterator` | `listIterator(), listIterator(int)` | Java-Listeniterator. |
| `parallelStream` | `parallelStream()` | Datenstrom, parallel. |
| `remove` | `remove(int), remove(Object)` | Bei einer Zahl wird die Stelle entfernt, sonst das Element. |
| `removeAll` | `removeAll(Collection)` | Entfernt alle genannten Elemente. |
| `removeFirst` | `removeFirst()` | Entfernt das erste Element und liefert es. |
| `removeLast` | `removeLast()` | Entfernt das letzte Element und liefert es. |
| `retainAll` | `retainAll(Collection)` | Behält nur die genannten Elemente. |
| `reversed` | `reversed()` | Sicht in umgekehrter Reihenfolge. |
| `set` | `set(int, Object)` | Ersetzt ein Element und liefert das alte. |
| `size` | `size()` | Zahl der Elemente. |
| `sort` | `sort(null)` | Sortiert aufsteigend. Als Argument geht nur `null`. |
| `spliterator` | `spliterator()` | Java-Spliterator. |
| `stream` | `stream()` | Datenstrom. Nützlich ist zum Beispiel `liste.stream().distinct().toList()`. |
| `subList` | `subList(int, int)` | Sicht auf einen Teil. Einfacher ist `liste[1:3]`. |
| `toArray` | `toArray(), toArray(Object[])` | Java-Feld. |
| `toString` | `toString()` | Text wie `[a, b]`. |
| `trimToSize` | `trimToSize()` | Gibt Speicher frei. |

`forEach`, `removeIf`, `replaceAll` und `toArray` mit Funktion brauchen Java-Funktionsobjekte und sind im Skript nicht nutzbar.

`get?(i)` liefert ein Ergebnis mit zwei Feldern: `present` sagt, ob es den Wert gibt, `value` ist der Wert oder `null`. In einer Bedingung zählt es als wahr, wenn `present` wahr ist.

## `Map-Methoden`

**Kategorie:** Methoden von Maps | **Kontext:** Ausdrücke in `$`, `if`, `elif`, `while`, `repeat`, `match`, `default`, `define`, `return`, Screens und `[name]` im Text | **Visual-Graph-Support:** Nein

**Herkunft:** Java-Klassen, die `java.util.Map` umsetzen | **Thread-Safety:** Nicht threadsicher.

### Kurzbeschreibung

Eine Map ordnet Schlüsseln Werte zu. Maps aus dem Skript, also `{"a": 1}`, sind unveränderlich.

### Signaturen & Überladungen

```text
<map>.<methode>({<argument>}) -> Wert
<map>[<schluessel>] -> Wert oder null
<map>.<schluessel> -> Wert oder null
```

### Argumente (`args`)

| Name | Typ | Wertebereich/Constraints | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `argument` | je nach Methode | siehe Tabelle unten | je nach Methode | keiner | Eingaben der Methode. |
| `schluessel` | beliebig | bei der Punktform ein einfacher Name | ja | keiner | Gesuchter Schlüssel. |

### Rückgabewert

- **Typ:** je nach Methode
- **Bedeutung:** siehe Tabelle unten. Ein fehlender Schlüssel ergibt `null`, keinen Fehler.

### Fehler / Exceptions

| Fehler | Wann |
| :--- | :--- |
| `IllegalStateException`: `Error invoking method 'put'` | Die Map ist unveränderlich |
| `IllegalStateException`: `Cannot access member` | Der Wert vor dem Punkt ist `null` |

### Beispiel

```vjava
default held = {"name": "Mia", "hp": 7}

label start:
    $ mut = held.getOrDefault("mut", 1)
    "[held.name] hat [held.hp] Leben und Mut [mut]."
    return
```

**Alle Methoden** einer änderbaren Map mit fester Reihenfolge (`LinkedHashMap`). `HashMap` und `TreeMap` haben nicht alle davon:

| Methode | Überladungen | Wirkung |
| :--- | :--- | :--- |
| `clear` | `clear()` | Leert die Map. |
| `containsKey` | `containsKey(Object)` | Gibt es den Schlüssel? |
| `containsValue` | `containsValue(Object)` | Gibt es den Wert? |
| `entrySet` | `entrySet()` | Alle Paare. |
| `equals` | `equals(Object)` | Gleicher Inhalt? |
| `firstEntry` | `firstEntry()` | Erstes Paar. |
| `get` | `get(Object)` | Wert oder `null`. Einfacher ist `map["schluessel"]`. |
| `getOrDefault` | `getOrDefault(Object, Object)` | Wert oder Ersatzwert. |
| `hashCode` | `hashCode()` | Hashwert. |
| `isEmpty` | `isEmpty()` | Leer? |
| `keySet` | `keySet()` | Alle Schlüssel. |
| `lastEntry` | `lastEntry()` | Letztes Paar. |
| `pollFirstEntry` | `pollFirstEntry()` | Entfernt das erste Paar und liefert es. |
| `pollLastEntry` | `pollLastEntry()` | Entfernt das letzte Paar und liefert es. |
| `put` | `put(Object, Object)` | Setzt einen Wert und liefert den alten. |
| `putAll` | `putAll(Map)` | Übernimmt alle Paare. |
| `putFirst` | `putFirst(Object, Object)` | Setzt den Wert an den Anfang. |
| `putIfAbsent` | `putIfAbsent(Object, Object)` | Setzt nur, wenn der Schlüssel fehlt. |
| `putLast` | `putLast(Object, Object)` | Setzt den Wert ans Ende. |
| `remove` | `remove(Object), remove(Object, Object)` | Entfernt den Schlüssel, mit zweitem Argument nur bei passendem Wert. |
| `replace` | `replace(Object, Object), replace(Object, Object, Object)` | Ersetzt nur einen vorhandenen Wert. |
| `reversed` | `reversed()` | Sicht in umgekehrter Reihenfolge. |
| `sequencedEntrySet` | `sequencedEntrySet()` | Alle Paare, mit fester Reihenfolge. |
| `sequencedKeySet` | `sequencedKeySet()` | Alle Schlüssel, mit fester Reihenfolge. |
| `sequencedValues` | `sequencedValues()` | Alle Werte, mit fester Reihenfolge. |
| `size` | `size()` | Zahl der Paare. |
| `toString` | `toString()` | Text wie `{a=1}`. |
| `values` | `values()` | Alle Werte. |

`compute`, `computeIfAbsent`, `computeIfPresent`, `forEach`, `merge` und `replaceAll` brauchen Java-Funktionsobjekte und sind im Skript nicht nutzbar.

Setz Schlüssel in Anführungszeichen. `{name: 1}` nimmt den **Inhalt** der Variablen `name` als Schlüssel. Heißt ein Schlüssel wie eine Methode, etwa `size`, gewinnt bei der Punktform die Methode. Schreib dann `map["size"]`.

## `Zahlen-Methoden`

**Kategorie:** Methoden von Zahlen, Wahrheitswerten und Zeichen | **Kontext:** Ausdrücke in `$`, `if`, `elif`, `while`, `repeat`, `match`, `default`, `define`, `return`, Screens und `[name]` im Text | **Visual-Graph-Support:** Nein

**Herkunft:** Java-Klassen `Integer`, `Long`, `Float`, `Double`, `Boolean`, `Character` | **Thread-Safety:** Threadsicher, Werte sind unveränderlich.

### Kurzbeschreibung

Zahlen umwandeln und vergleichen.

### Signaturen & Überladungen

```text
<wert>.<methode>({<argument>}) -> Wert
```

### Argumente (`args`)

| Name | Typ | Wertebereich/Constraints | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `argument` | je nach Methode | siehe Tabelle unten | je nach Methode | keiner | Vergleichswert. |

### Rückgabewert

- **Typ:** je nach Methode
- **Bedeutung:** siehe Tabelle unten

### Fehler / Exceptions

| Fehler | Wann |
| :--- | :--- |
| `IllegalArgumentException`: `Unknown member` | Der Name existiert nicht |
| `IllegalArgumentException`: `No matching method` | Argumente passen nicht |

### Beispiel

```vjava
label start:
    $ preis = 7 / 2.0
    $ ganz = preis.intValue()
    "Genau [preis], gerundet nach unten [ganz]."
    return
```

**Alle Methoden:**

| Methode | Überladungen | Wirkung |
| :--- | :--- | :--- |
| `intValue` | `intValue()` | Ganze Zahl, Nachkommastellen fallen weg. |
| `longValue` | `longValue()` | Große ganze Zahl. |
| `doubleValue` | `doubleValue()` | Kommazahl. |
| `floatValue` | `floatValue()` | Kommazahl mit weniger Stellen. |
| `shortValue` | `shortValue()` | Ganze Zahl mit 16 Bit. |
| `byteValue` | `byteValue()` | Ganze Zahl mit 8 Bit. |
| `compareTo` | `compareTo(gleicher Zahltyp)` | -1, 0 oder 1. |
| `equals` | `equals(Object)` | Gleich, auch der Typ muss passen. `==` ist bequemer. |
| `hashCode` | `hashCode()` | Hashwert. |
| `toString` | `toString()` | Zahl als Text. |
| `describeConstable` | `describeConstable()` | Für Java-Werkzeuge, im Skript ohne Nutzen. |
| `isNaN` | `isNaN()` | Nur Kommazahlen: Ist das Ergebnis keine Zahl? |
| `isInfinite` | `isInfinite()` | Nur Kommazahlen: Ist der Wert unendlich? |
| `booleanValue` | `booleanValue()` | Nur Wahrheitswerte: der Wert selbst. |
| `charValue` | `charValue()` | Nur einzelne Zeichen aus `charAt`: das Zeichen selbst. |

Konstanten der Klasse sind lesbar, zum Beispiel `x.MAX_VALUE` bei einer ganzen Zahl.

## Gesperrte Namen

Eine Sperre (Sandbox) verhindert, dass ein Skript über Java an das System herankommt. Jeder Verstoß wirft `SecurityException` mit `Sandbox blocked`. Der Ablauf der Geschichte bricht dann ab. Im Text `[name]` bleibt stattdessen der Platzhalter stehen. Die Sperre prüft auch Rückgabewerte.

Die Sperre ist kein vollständiger Schutz gegen fremden Code. Java-Blöcke in einem Projekt haben eigene Regeln. Siehe [Sicherheit](../../explanation/persistence-and-security.md).

### Gesperrte Felder (`BLOCKED_MEMBERS`)

`class`, `classLoader`, `module`, `protectionDomain`, `declaredFields`, `declaredMethods`, `declaredConstructors`, `runtime`, `securityManager`

### Gesperrte Methoden (`BLOCKED_METHODS`)

`getClass`, `forName`, `getClassLoader`, `getContextClassLoader`, `setContextClassLoader`, `getModule`, `getProtectionDomain`, `getDeclaredMethod`, `getMethod`, `getDeclaredMethods`, `getMethods`, `getDeclaredField`, `getField`, `getDeclaredFields`, `getFields`, `getDeclaredConstructor`, `getConstructor`, `getConstructors`, `getDeclaredConstructors`, `newInstance`, `defineClass`, `loadClass`, `exit`, `halt`, `exec`, `load`, `loadLibrary`, `getRuntime`, `setSecurityManager`, `getSecurityManager`, `start`, `wait`, `notify`, `notifyAll`, `clone`, `finalize`

### Gesperrte Typen

- Alles, was mit einem dieser Namen beginnt: `java.lang.reflect.`, `java.lang.invoke.`, `java.lang.instrument.`, `java.lang.management.`, `java.lang.module.`, `javax.script.`, `sun.misc.`, `jdk.internal.`, `java.nio.file.`, `dalvik.`, `libcore.`, `android.`, `com.android.`
- Diese Klassen: `Class` (außer als `Math`), `ClassLoader`, `Module`, `Runtime`, `System`, `ProcessBuilder`, `Process`, `Thread`, `ThreadGroup`, `java.lang.reflect.Member`, `java.io.File`
