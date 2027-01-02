# vJava-Spezifikation

Diese Seite legt fest, wie die Sprache vJava 1.1 aufgebaut ist: Zeichen, Wörter, Ausdrücke, Namen, Typen und Fehler. Einzelne Anweisungen stehen in den [Anweisungsseiten](statements/index.md). Die vollständige, durch einen Test an den Parser gebundene Grammatik steht in [VJAVA_EBNF.md](../VJAVA_EBNF.md).

## Drei Sprachebenen

| Ebene | Wofür | Parser | Ausführung |
| :--- | :--- | :--- | :--- |
| Geschichte | `label`, Dialoge, Bühne, Deklarationen | `VJavaParser` | `ScriptRuntime`, Ausdrücke über `ConditionEvaluator` |
| Java-Block | `@->{ }<<` | Java-Compiler | als übersetzte Klasse, siehe [Java-Umgebung](api/embedded-java-scope.md) |
| Kernsprache | typisierte Funktionen und Daten | `VJavaCoreParser` | nur über die Java-API, siehe [Kernsprache](statements/kernsprache.md) |

Die Ebenen haben **verschiedene Ausdrucksregeln**. Ein Beispiel: In der Geschichte heißt "und" `and` oder `&&`, in der Kernsprache nur `&&`. Achte deshalb auf die Überschriften unten.

```vjava
default mut = 1

def verdoppeln(x: Int) -> Int = x * 2

label start:
    @->{
        state.set("glueck", 7);
    }<<
    if mut == 1 and glueck > 5:
        "Du bist mutig und hast Glück."
    return
```

## Dateien und Projekt

- Skripte heißen `*.vjava`. Der Projektscan findet sie in jedem Unterordner und liest sie sortiert nach dem relativen Pfad.
- Übersprungen werden die Ordner `.git`, `build`, `.gradle`, `saves`, `out` und `dist`.
- Alle Dateien bilden ein gemeinsames Projekt. Gibt es einen Namen doppelt, gilt die zuletzt gelesene Deklaration, und es gibt eine Warnung.
- Das Spiel beginnt beim Label `start`, solange `entryLabel` in `project.vjava.json` nichts anderes sagt.

Mehr dazu: [Dateien und Konventionen](assets-and-conventions.md), [Dateiformate](config-and-file-formats.md), [Aufbau einer Datei](statements/deklarationen.md#aufbau-einer-datei).

## Zeichen und Zeilen

| Regel | Verhalten |
| :--- | :--- |
| Zeichensatz | UTF-8. Eine unsichtbare Kennung am Dateianfang (BOM) wird entfernt. |
| Zeilenende | `\r\n` und `\r` werden zu `\n`. |
| Anweisung | Eine Anweisung steht in einer Zeile. Ein Semikolon trennt nichts. |
| Block | beginnt nach einem `:` am Zeilenende und ist tiefer eingerückt |

### Einrückung

Der Lexer (der Teil, der Text in Bausteine zerlegt) führt einen Stapel von Einrückungen. Eine tiefere Zeile erzeugt `INDENT`, eine flachere `DEDENT`.

- Üblich sind 4 Leerzeichen. Ein Tabulator zählt als 4 Spalten.
- Kehrt eine Zeile auf eine Tiefe zurück, die es vorher nicht gab, bricht das Einlesen mit `Invalid dedent alignment` ab.
- Leere Zeilen und reine Kommentarzeilen zählen nicht.
- Blöcke dürfen höchstens 64 Ebenen tief sein.
- Geschweifte Klammern bilden in der Geschichte keine Blöcke. Ausnahmen sind `behavior`, `@platform` und Java-Blöcke.

### Kommentare

`#` und `//` leiten einen Kommentar bis zum Zeilenende ein, solange sie nicht in `"` oder `'` stehen. Blockkommentare gibt es nur in Java-Blöcken. Schreib Farben deshalb immer in Anführungszeichen: `"#ff0000"`.

`#`-Kommentare direkt vor einem Eintrag in `translate` haben eine Bedeutung: Sie enthalten den Originaltext. `///` vor einer Deklaration ist ein [Doc-Kommentar](statements/deklarationen.md#doc-kommentare).

### Java-Blöcke

- Beginn `@->{`, Ende `}<<`. Davor darf eine Beschreibung mit `::` stehen, in derselben Zeile oder in der Zeile darüber. Ein Anfang wie `Kode für VN:` wird aus der Beschreibung entfernt.
- Java-Kommentare, Texte, Textblöcke und Zeichen werden erkannt. Ein `}<<` darin beendet den Block nicht.
- Nach `}<<` darf nur noch ein Kommentar folgen, sonst: `Unexpected content after '}<<'`.
- Fehlt das Ende: `Unterminated native Java block`. Folgt auf `::` kein Block: `Expected '@->{' after '::' Java block header`.
- In Kerndeklarationen sind Java-Blöcke verboten.

## Literale

Ein Literal ist ein fester Wert im Quelltext.

| Art | Geschichte | Kernsprache |
| :--- | :--- | :--- |
| Ganze Zahl | `42`, `1_000`, `0xFF`, `5L` | `42` |
| Kommazahl | `1.5`, `.5`, `1e-3`, `1.25f`, `2d` | `1.5`, `1e3` |
| Text | `"Text"`, `'Text'` | `"Text"`, `"""Text"""` |
| Escapes im Text | `\n`, `\t`, `\r`, `\\`, `\"`, `\'` | `\n`, `\t`, sonst das Zeichen selbst |
| Wahrheitswert | `true`, `false` | `true`, `false` |
| Kein Wert | `null` | `null` |
| Leerer Wert | gibt es nicht | `()` |
| Liste | `[1, 2]` | `[1, 2]` |
| Map | `{"a": 1}` | gibt es nicht |
| Bereich | `0..3`, `0..=3` | gibt es nur als Typ `Int<0..3>` |
| Besondere Texte | gibt es nicht | `r""`, `regex""`, `path""`, `color""` |

- Ganze Zahlen der Geschichte haben 32 Bit. Passt der Wert nicht, werden es 64 Bit. Die Kernsprache rechnet immer mit 64 Bit.
- Binärzahlen wie `0b11` gibt es nicht. Unicode-Escapes wie `\u0041` gibt es auch nicht.
- Unbekannte Escapes in Ausdrücken der Geschichte verlieren den Schrägstrich. In Dialogzeilen bleiben sie stehen.
- `True`, `False` und `None` sind keine Literale. Als unbekannte Namen ergeben sie in einem Ausdruck `null`. Nur `Character(None)` hat eine eigene Bedeutung.

## Schlüsselwörter

vJava reserviert Wörter nur an ihrer Stelle. An einer Namensposition, etwa als Feldname, sind sie erlaubt.

### Am linken Rand

`define`, `default`, `image`, `layeredimage`, `transform`, `screen`, `translate`, `label`, `config`, `startup`, `include`, `textstyle`, `theme`, `macro`, `object3d`, `room3d`, `music_graph`, `dsp_bus`, `dsp_node`, `audio_zone`, `input_set`, `combo`, `trigger_profile`, `body`, `tilemap`, `behavior`, `$`, `::`, `@->{`, `@Java import`, `@Rigidbody`, `@BoxCollider`, `@SphereCollider`, `@CapsuleCollider`, `@Trigger`, `@tilemap`, `@layer`, `@autotile`, `@platform`

### Im Label

`scene`, `show`, `hide`, `with`, `play`, `queue`, `stop`, `voice`, `nvl`, `window`, `pause`, `preload`, `jump`, `call`, `return`, `input`, `if`, `elif`, `else`, `menu`, `pass`, `match`, `case`, `default`, `repeat`, `while`, `random`, `weight`, `set`, `local`, `parallel`, `after`, `on_event`, `spawn_cutscene`, `block_rollback`, `await`, `move`, `move_by`, `move_path`, `rotate`, `scale`, `wait_move`, `on_tween_end`, `collision_mask`, `hitbox`, `on_overlap`, `on_collide`, `on_interact`, `solid_platform`, `moving_platform`, `collider`, `climb_zone`, `surface_friction`, `trigger_zone`, `camera`, `wasd_init`, `wasd_stop`, `point_click_init`, `physics_init`, `physics_stop`, `patrol`, `follow`, `attract`, `impulse`, `knockback`, `spawn`, `despawn`, `attach`, `ysort`, `anim_state`, `shake`, `time_scale`, `scene3d`, `spawn3d`, `despawn3d`, `set3d`, `camera3d`, `wasd3d_init`, `fog3d`, `material3d`, `light3d`, `sun3d`, `sky3d`, `bloom3d`, `hide3d`, `explore3d`, `zone3d`, `vfx`, `$`

### Kernsprache

- Deklarationen: `module`, `import`, `from`, `export`, `pub`, `use`, `as`, `def`, `fn`, `async`, `gen`, `record`, `struct`, `enum`, `sealed`, `trait`, `impl`, `for`, `extend`, `typealias`, `newtype`, `defmacro`, `quote`, `unquote`, `let`, `var`, `invariant`
- Anweisungen: `return`, `if`, `elif`, `else`, `while`, `pass`, `yield`, `requires`, `ensures`, `select`, `recv`, `send`, `task_scope`
- Ausdrücke: `if`, `then`, `else`, `match`, `when`, `await`, `in`, `for`, `true`, `false`, `null`, `self`, `Self`, `result`
- Annotationen: `@tailrec`, `@inline`, `@pure`, `@serializable`, `@deprecated`, `@hot`, `@async_iter`, `@trace`, `@derive`

Alle Wörter samt Eigenschaften wie `duration` oder `ease` listet die [Regel Keyword](../VJAVA_EBNF.md#6-schlüsselwörter-und-attributnamen) auf.

## Vorverarbeitung

Diese Schritte laufen auf dem Text, bevor der Parser ihn liest.

| Form | Wirkung | Wo sie gilt |
| :--- | :--- | :--- |
| `macro name(a, b):` | Ersetzt Aufrufzeilen durch den Text des Makros, höchstens 16 Ebenen tief. Siehe [`macro`](statements/deklarationen.md#macro). | je Datei, im Projektscan |
| `@platform(web, mobile) {` | Entfernt Blöcke für fremde Ziele. Siehe [`@platform`](statements/deklarationen.md#platform). | nur bei `VJavaParser.parse(pfad, quelle, ziel)`, nicht im Projektscan |
| `// vJava-Edition: 1.1` | Nennt den Sprachstand im Dateikopf. Es gibt nur `1.1`. | nur `LanguageEdition` prüft die Angabe und lehnt Unbekanntes ab. Der Projektscan behandelt die Zeile als Kommentar. |

## Ausdrücke der Geschichte

Diese Regeln gelten für `$`, `if`, `elif`, `while`, `repeat`, `match`, `default`, `define`, `return`, Argumente von `call`, `jump expression`, Bedingungen in Menüs und Screens. Der Auswerter heißt `ConditionEvaluator`.

### Operatoren und Vorrang

Oben steht der schwächste Operator. Was weiter unten steht, wird zuerst gerechnet. Gleich starke Operatoren gelten von links nach rechts, nur `? :` von rechts.

| Stufe | Operatoren | Bedeutung |
| :--- | :--- | :--- |
| 1 | `a ? b : c` | Auswahl. Nur der gewählte Teil wird berechnet. |
| 2 | `\|\|`, `or` | Oder. Rechts nur, wenn links falsch ist. |
| 3 | `&&`, `and` | Und. Rechts nur, wenn links wahr ist. |
| 4 | `==`, `!=` | Gleich, ungleich |
| 5 | `<`, `<=`, `>`, `>=`, `in a..b`, `between a and b` | Vergleich. Bei `in` und `between` gehören beide Grenzen dazu. |
| 6 | `a..b`, `a..=b` | Bereich als Liste. Bei `..` fehlt das Ende, bei `..=` ist es dabei. |
| 7 | `+`, `-` | Plus, Minus, Text verbinden |
| 8 | `*`, `/`, `%` | Mal, Geteilt, Rest |
| 9 | `!`, `not`, `-`, `+` | Nicht, Vorzeichen |
| 10 | `.name`, `.name()`, `[i]`, `[a:b]`, `.get?(i)` | Zugriff, siehe [Methoden](functions/ausdruecke-und-methoden.md) |

- `not` bindet stark. `not a == b` bedeutet `(not a) == b`. Schreib `not (a == b)` oder `a != b`.
- `and`, `or` und `not` schreibst du klein. `in` und `between` gehen auch groß.
- `x in a..b` funktioniert nur mit einem Bereich. Für Listen nimm `liste.contains(x)`. `x in a..=b` ist ein Fehler.
- `&&` und `||` liefern immer `true` oder `false`.
- Vergleiche lassen sich nicht verketten. `1 < x < 5` bricht ab.
- Ein Bereich darf höchstens 1.000.000 Elemente haben.

Die Kurzformen `$ x += e`, `-=`, `*=` und `/=` setzt der Parser als `x + e`, `x - e`, `x * e` und `x / e` ein, ohne Klammern um `e`. Aus `$ x *= 2 + 3` wird deshalb `x * 2 + 3`. Schreib `$ x *= (2 + 3)`.

### Umwandlung von Zahlen und Texten

| Fall | Ergebnis |
| :--- | :--- |
| ein Teil ist eine Kommazahl | Kommazahl (`Double`) |
| sonst ein Teil hat 64 Bit | ganze Zahl mit 64 Bit (`Long`) |
| sonst | ganze Zahl mit 32 Bit (`Integer`). Zu große Werte laufen über und werden negativ. |
| `7 / 2` | `3`, der Rest fällt weg |
| `7 / 2.0` | `3.5` |
| `7 / 0` und `7 % 0` | `ArithmeticException`: `Division by zero` oder `Modulo by zero` |
| `7.0 / 0` | `Infinity` |
| `+` mit einem Text | Text. `"x" + null` ergibt `xnull`. |
| andere Rechnung mit Text, Liste oder `null` | `IllegalArgumentException` |
| `1 == 1.0` | `true`, Zahlen werden nach Wert verglichen |
| `"1" == 1` | `false` |
| `<` mit `null` oder verschiedenen Arten | `IllegalArgumentException` |

### Was zählt als wahr?

| Wert | wahr? |
| :--- | :--- |
| `null` | nein |
| Wahrheitswert | der Wert selbst |
| Zahl | ja, außer bei 0 und `NaN` |
| Text | ja, außer beim leeren Text |
| einzelnes Zeichen | ja, außer beim Zeichen mit der Nummer 0 |
| Ergebnis von `get?` | ja, wenn ein Wert da ist |
| alles andere | ja, **auch eine leere Liste**. Prüf mit `liste.isEmpty()`. |

```vjava
default gold = 7
default tasche = []

label start:
    $ gold *= (2 + 3)
    $ preis = gold > 30 ? "teuer" : "billig"
    if gold in 1..50 and not tasche.isEmpty():
        "Du kannst tauschen."
    elif tasche.isEmpty():
        "Leere Tasche, [gold] Gold, also [preis]."
    return
```

### Fehler in Ausdrücken

Ein Fehler beim Auswerten bricht den Ablauf der Geschichte mit einer Ausnahme ab. In `[name]` im Text wird sie dagegen verschluckt, und der Platzhalter bleibt stehen. Gesperrte Zugriffe werfen `SecurityException`, siehe [Gesperrte Namen](functions/ausdruecke-und-methoden.md#gesperrte-namen).

## Operatoren der Kernsprache

Oben steht der schwächste Operator. Alle gelten von links nach rechts, nur `?:` von rechts.

| Stufe | Operatoren | Bedeutung |
| :--- | :--- | :--- |
| 1 | `\|>` | Wert als erstes Argument weiterreichen |
| 2 | `>>` | zwei Funktionen verbinden |
| 3 | `\|\|` | Oder |
| 4 | `&&` | Und |
| 5 | `==`, `!=` | Gleich, ungleich, nach Inhalt |
| 6 | `<`, `<=`, `>`, `>=` | Vergleich von `Int`, `Float`, `String` |
| 7 | `?:` | Ersatzwert bei `null` |
| 8 | `+`, `-` | Plus (auch Text), Minus |
| 9 | `*`, `/`, `%` | Mal, Geteilt, Rest |
| 10 | `-`, `!`, `await` | Vorzeichen, Nicht, Warten |
| 11 | `f()`, `?`, `.feld`, `?.feld` | Aufruf, Auspacken, Zugriff |

Eine automatische Umwandlung zwischen `Int` und `Float` gibt es nicht. `1 + 1.0` ist ein `TYPE_MISMATCH`. Beide Seiten brauchen denselben Typ. `Int`-Rechnungen laufen bei 64 Bit über. `Int` geteilt durch 0 wirft `ArithmeticException`.

## Gültigkeit und Verdecken von Namen

### In der Geschichte

- Variablen sind **global**. Eine Variable aus einem Label gilt in allen anderen Labels weiter. Blöcke von `if` oder `while` haben keinen eigenen Bereich.
- `default` setzt einen Wert nur, wenn es die Variable noch nicht gibt. `define` und `$` überschreiben immer.
- [`local`](statements/kontrollfluss.md#local) gilt bis zum Ende des aktuellen `call`. Danach kehrt der alte Wert zurück.
- `call` legt seine Argumente in `_call_args` ab, `return` seinen Wert in `_return`.
- Labels, Bilder, Screens und Figuren haben eigene Namensräume. Eine Variable darf also heißen wie ein Label.
- In welcher Reihenfolge ein Name gesucht wird, steht unter [Welcher Name gewinnt?](functions/eingebaute-objekte.md#welcher-name-gewinnt). Eine Variable namens `state`, `persistent` oder `Math` ist nicht lesbar, weil die eingebauten Objekte Vorrang haben.

### In der Kernsprache

- Jeder Block hat einen eigenen Bereich. Ein inneres `let` verdeckt ein äußeres.
- Auch im selben Block darfst du einen Namen mit `let` neu anlegen. Auf der obersten Ebene ist das ein `DUPLICATE_SYMBOL`.
- Lambdas und lokale Funktionen sehen die Variablen ihrer Umgebung. Spätere Änderungen an einer `var` wirken auch dort.
- Namen aus einem Muster gelten nur in ihrem Zweig.
- Makros sind "hygienisch": Ihre eigenen Variablen treffen nie auf deine.

## Namensauflösung in der Kernsprache

1. lokale Namen und Parameter, von innen nach außen
2. Namen des eigenen Moduls
3. Importe
4. eingebaute Funktionen und Typen

Eigene Typen haben also Vorrang vor eingebauten. Ein Modulname vor dem Punkt greift nur auf exportierte Namen zu. Module dürfen sich nicht im Kreis importieren.

## Typen der Geschichte

Variablen haben keinen festen Typ. Eine Variable darf erst eine Zahl und später ein Text sein. Der Linter meldet trotzdem erkennbare Fehler wie `true + "bild.png"` als `TYPE_MISMATCH`. Welche Werte ein Spielstand speichern kann, steht im [Speicherformat](save-schema.md).

## Typen der Kernsprache

Die Kernsprache ermittelt fehlende Typen selbst (Typinferenz nach Hindley und Milner). Du musst sie meist nur bei öffentlichen Funktionen, leeren Listen und Kanälen angeben.

| Typ | Bedeutung | AST-Knoten |
| :--- | :--- | :--- |
| `Int` | ganze Zahl, 64 Bit | `NamedTypeRef` |
| `Float` | Kommazahl, 64 Bit | `NamedTypeRef` |
| `Bool` | `true` oder `false` | `NamedTypeRef` |
| `String` | Text | `NamedTypeRef` |
| `Unit` | nur der Wert `()` | `NamedTypeRef` |
| `List[T]` | unveränderliche Liste | `NamedTypeRef` |
| `Async[T]` | Aufgabe mit späterem Ergebnis | `NamedTypeRef` |
| `Channel[T]` | Kanal zwischen Aufgaben | `NamedTypeRef` |
| `Gen[T]` | Generator | `NamedTypeRef` |
| `TaskScope` | Bereich aus `task_scope` | `NamedTypeRef` |
| `Name`, `Name[A]`, `modul.Name` | eigener oder importierter Typ, auch mit `<A>` | `NamedTypeRef` |
| `T?` | Wert oder `null` | `NullableTypeRef` |
| `(A, B)` | Tupel | `TupleTypeRef` |
| `A \| B` | Union: einer der Typen | `UnionTypeRef` |
| `(A) -> B` | Funktion | `FunctionTypeRef` |
| `Int<0..100>` | `Int` von 0 bis 99 | `NamedTypeRef` |
| `Int<0..=100>` | `Int` von 0 bis 100 | `NamedTypeRef` |
| `NonEmptyList[T]` | Liste mit mindestens einem Element | `NamedTypeRef` |
| `Self` | nur in `trait`, `impl` und `extend`: der eigene Typ | `NamedTypeRef` |

### Regeln

- **Nullbar:** Einen Wert vom Typ `T` darfst du als `T?` benutzen. Umgekehrt brauchst du `?:`, `?.` oder eine Prüfung mit `if x != null`. Danach gilt `x` im Block als `T`, solange `x` unveränderlich ist. Sonst: `NULLABLE_DEREF`.
- **Union:** Ein Wert eines Mitgliedstyps passt in den Union-Typ. Heraus kommt er mit `match` und Typmustern.
- **Eingeschränkte Typen:** Ein fester Wert außerhalb der Grenzen ist schon beim Prüfen ein Fehler (`REFINEMENT_OUT_OF_RANGE`). Ein berechneter Wert wird beim Ausführen geprüft und wirft `ContractViolationException`.
- **Typparameter:** `[T]` steht für jeden Typ. `[T: A + B]` verlangt Traits. Die Varianz `+T` oder `-T` (`Variance`: `COVARIANT`, `CONTRAVARIANT`, sonst `INVARIANT`) wird nur gelesen.
- **Records** sind gleich, wenn Typ und Felder gleich sind. **Newtypes** sind nie mit ihrem Inhalt austauschbar.
- **Eingebaute Traits:** `Comparable` und `Clone`, siehe [Funktionen](functions/kernsprache-builtins.md#compare).

```vjava
def begruesse(name: String?) -> String:
    if name == null:
        return "Hallo, Unbekannte!"
    return "Hallo, " + name

def prozent(x: Int<0..=100>) -> String = str(x) + " Prozent"

def beispiel() -> String = begruesse("Mia") + " " + prozent(100)

label start:
    return
```

## Fehlermodell

| Zeitpunkt | Was passiert | Klasse oder Form |
| :--- | :--- | :--- |
| Einlesen | Abbruch bei der ersten falschen Zeile mit Datei und Zeilennummer | `VJavaParseException` |
| Java-Block übersetzen | Meldungen mit der Zeile aus der `.vjava`-Datei | `VJavaCompileException` |
| Linter | Liste aus Fehlern und Warnungen | `LintReport`, siehe [Diagnosen](diagnostics-and-lints.md) |
| Prüfung der Kernsprache | Liste aus Fehlern und Warnungen | `VJavaDiagnostic`, bei Fehlern `CompilationFailure` |
| Geschichte läuft | Ausnahme aus Ausdruck oder Anweisung | `IllegalArgumentException`, `IllegalStateException`, `ArithmeticException`, `SecurityException` |
| Kernsprache läuft | Ausnahme beim Aufruf | `ScriptExecutionException`, `ContractViolationException`, `ArithmeticException` |

`try` und `catch` gibt es weder in der Geschichte noch in der Kernsprache. In der Kernsprache gibst du Fehler als Wert zurück und reichst sie mit [`?`](statements/kernsprache.md#ergebnis) weiter.

### Codes der Kernsprache

Der Linter zeigt davon nur `DEPRECATED_SYMBOL`. Die übrigen siehst du im Editor über den Sprachserver und beim Ausführen aus Java.

| Code | Bedeutung |
| :--- | :--- |
| `TYPE_MISMATCH` | Zwei Typen passen nicht zusammen. |
| `UNKNOWN_SYMBOL` | Name ist unbekannt. |
| `UNKNOWN_TYPE` | Typname ist unbekannt. |
| `UNKNOWN_FIELD` | Feld gibt es nicht. |
| `AMBIGUOUS_FIELD` | Feld passt zu mehreren Typen. |
| `ARITY_MISMATCH` | Falsche Zahl an Argumenten. |
| `INFINITE_TYPE` | Ein Typ enthält sich selbst. |
| `IMMUTABLE_ASSIGNMENT` | Zuweisung an `let` oder ein Record-Feld. |
| `NON_EXHAUSTIVE_MATCH` | `match` behandelt nicht alle Fälle. |
| `UNREACHABLE_MATCH_ARM` | Ein Zweig kommt nie dran. |
| `AWAIT_OUTSIDE_ASYNC` | `await` außerhalb von `async def`. |
| `AWAIT_POSITION` | `await` mitten in einem Ausdruck. |
| `DUPLICATE_SYMBOL` | Name doppelt angelegt. |
| `CYCLIC_MODULE_IMPORT` | Module importieren sich im Kreis. |
| `UNKNOWN_MODULE` | Modul fehlt. |
| `DUPLICATE_MODULE` | Zwei Dateien mit gleichem Modulnamen. |
| `SYMBOL_NOT_EXPORTED` | Name ist nicht freigegeben. |
| `UNSUPPORTED_BYTECODE` | Funktion lässt sich nicht in Bytecode übersetzen. |
| `UNSATISFIED_TYPE_BOUND` | Typ erfüllt einen verlangten Trait nicht. |
| `NULLABLE_DEREF` | Zugriff ohne Prüfung auf `null`. |
| `INVALID_TAILREC` | Selbstaufruf ist nicht der letzte Schritt. |
| `MISSING_TRAIT_METHOD` | Methode eines Traits fehlt. |
| `INVALID_TYPE_DECLARATION` | Alias, Union oder Newtype ist falsch benutzt. |
| `INVALID_TRY_OPERATOR` | `?` ohne `Result` oder `Option` als Rückgabe. |
| `AMBIGUOUS_METHOD` | Methode ist mehrfach vorhanden. |
| `MIXED_INDENTATION` | Tabulatoren und Leerzeichen gemischt. |
| `INCONSISTENT_DEDENT` | Einrückung passt zu keinem Block. |
| `IMPURE_IN_PURE_FN` | `@pure`-Funktion ändert eine Modulvariable. |
| `ORPHAN_IMPL_FORBIDDEN` | Trait und Typ stammen beide aus fremden Modulen. |
| `UNDECLARED_EFFECT` | Effekt ist beim Aufrufer nicht angegeben. |
| `REFINEMENT_OUT_OF_RANGE` | Fester Wert außerhalb des erlaubten Bereichs. |
| `DEPRECATED_SYMBOL` | Funktion ist veraltet. |
| `HIGH_COGNITIVE_COMPLEXITY` | Funktion ist zu verschachtelt. |

## Grammatik der Ausdrücke

Die Regeln sind in EBNF geschrieben: `[ ]` heißt "darf fehlen", `{ }` "beliebig oft", `|` "oder".

### Geschichte

```ebnf
StoryExpr      = StoryOr [ "?" StoryExpr ":" StoryExpr ] ;
StoryOr        = StoryAnd { ( "||" | "or" ) StoryAnd } ;
StoryAnd       = StoryEquality { ( "&&" | "and" ) StoryEquality } ;
StoryEquality  = StoryRelation { ( "==" | "!=" ) StoryRelation } ;
StoryRelation  = StoryRange { ( "<" | "<=" | ">" | ">=" ) StoryRange
                            | "in" StoryAdd ".." StoryAdd
                            | "between" StoryAdd "and" StoryAdd } ;
StoryRange     = StoryAdd [ ( ".." | "..=" ) StoryAdd ] ;
StoryAdd       = StoryMul { ( "+" | "-" ) StoryMul } ;
StoryMul       = StoryUnary { ( "*" | "/" | "%" ) StoryUnary } ;
StoryUnary     = ( "!" | "not" | "-" | "+" ) StoryUnary | StoryPostfix ;
StoryPostfix   = StoryPrimary { "." Ident [ "(" [ StoryArgs ] ")" ]
                              | "." "get" "?" "(" StoryExpr ")"
                              | "[" StoryExpr "]"
                              | "[" [ StoryExpr ] ":" [ StoryExpr ] "]" } ;
StoryPrimary   = Number | String | "true" | "false" | "null"
               | "flag" "(" StoryExpr ")"
               | [ "new" ] ClassName "(" [ StoryArgs ] ")"
               | [ "$" ] Ident
               | "(" StoryExpr ")"
               | "[" [ StoryArgs ] "]"
               | "{" [ StoryExpr ":" StoryExpr { "," StoryExpr ":" StoryExpr } ] "}" ;
StoryArgs      = StoryExpr { "," StoryExpr } ;
```

### Kernsprache

```ebnf
CoreExpr       = CoreComposition { "|>" CoreOr { ">" ">" CoreOr } } ;
CoreComposition = CoreOr { ">" ">" CoreOr } ;
CoreOr         = CoreAnd { "||" CoreAnd } ;
CoreAnd        = CoreEquality { "&&" CoreEquality } ;
CoreEquality   = CoreRelational { ( "==" | "!=" ) CoreRelational } ;
CoreRelational = CoreElvis { ( "<" | "<=" | ">" | ">=" ) CoreElvis } ;
CoreElvis      = CoreAdditive [ "?:" CoreElvis ] ;
CoreAdditive   = CoreTerm { ( "+" | "-" ) CoreTerm } ;
CoreTerm       = CoreUnary { ( "*" | "/" | "%" ) CoreUnary } ;
CoreUnary      = ( "-" | "!" | "await" ) CoreUnary | CorePostfix ;
```

Alle übrigen Regeln, also oberste Ebene, Anweisungen, Zusatzblöcke, Deklarationen, Typen und Muster, stehen in [VJAVA_EBNF.md](../VJAVA_EBNF.md). Ein Test prüft dort, dass jede Anweisung und jedes Schlüsselwort des Parsers vorkommt.

## Teile, die nur Java-Code nutzt

Diese Klassen gehören zur Sprache, sind aber nicht mit der Geschichte verbunden:

| Klasse | Aufgabe |
| :--- | :--- |
| `PrattExpressionParser` | Ausdrucksparser für Werkzeuge, mit eigenen Operatoren über `infixl` und `infixr` |
| `ReactiveSignals` | Werte, die sich gegenseitig aktualisieren (`signal $x = ausdruck`). Meldet `CYCLIC_SIGNAL_GRAPH`, `DUPLICATE_SIGNAL`, `INVALID_SIGNAL`, `READONLY_SIGNAL`. |
| `NetScriptBindings` | eigene kleine Sprache für Netz-Skripte, siehe [Netzwerk-Skripte](functions/netzwerk-skripte.md) |

## Siehe auch

- [vJava auf einen Blick](vjava-cheatsheet.md)
- [Text-Tags](statements/dialog-und-text.md#text-tags) und [Werte im Text](functions/eingebaute-objekte.md#werte-im-text-anzeigen)
- [Aufbau der Sprache erklärt](../explanation/hybrid-dsl-design.md)
