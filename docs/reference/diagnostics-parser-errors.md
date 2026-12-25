# Parser-, Compiler- und Laufzeitmeldungen

Diese Seite listet jede Fehlermeldung auf, die der Parser, der Compiler und die Laufzeit an dich ausgeben. Du suchst den Text deiner Meldung und findest Ursache und Korrektur. Lint-Codes wie `VJ0024` stehen in [Diagnosen und Lint-Regeln](diagnostics-and-lints.md).

## So liest du die Tabellen

- Teile in spitzen Klammern wie `<Name>` oder `<Zeile>` sind Platzhalter. In der echten Meldung steht dort ein Wert aus deinem Projekt.
- Namen in kleinen Buchstaben wie `<tag>` oder `<label>` gehören meist zum Text der Meldung. Sie zeigen dir die verlangte Form.
- Eckige Klammern in einer Form zeigen freiwillige Teile.
- Der Parser stellt jeder Meldung `[<Datei>:<Zeile>]` voran. Die Kernsprache hängt `(Spalte <Zahl>)` an.
- Der Parser bricht beim ersten Fehler einer Datei ab. Behebe ihn und starte die Prüfung neu.
- „Nur Java-API“ heißt: Die Meldung erscheint nur, wenn du die Klasse selbst aus Java aufrufst.

Suche mit der Suchfunktion deines Editors nach einem festen Teil der Meldung, nicht nach deinem eigenen Namen darin.

## Quelltext lesen, Einrückung und Blöcke

| Meldung | Ursache | Korrektur |
| :--- | :--- | :--- |
| `Input length = <Position> (MalformedInputException)` | Die Datei ist nicht als UTF-8 gespeichert. | Speichere das Skript im Editor als UTF-8. |
| `Unbekannte vJava-Edition: <Version>` | Der Kopfkommentar der Datei nennt eine Edition, die es nicht gibt. | Trage eine vorhandene Edition ein oder lösche die Angabe. Ohne Angabe gilt die aktuelle Edition. |
| `Unterminated string literal at column <Spalte>` | Eine Zeichenkette beginnt mit `"`, endet aber nicht in derselben Zeile. | Ergänze das schließende `"`. Schreibe ein Anführungszeichen im Text als `\"`. |
| `Expected '@->{' after '::' Java block header` | Nach dem Kopf `::` fehlt der Beginn des Java-Blocks. | Setze `@->{` hinter `::` oder in die nächste Zeile. |
| `Expected '@->{' after '::' Java block header before end of file` | Nach dem Kopf `::` fehlt der Beginn des Java-Blocks. | Setze `@->{` hinter `::` oder in die nächste Zeile. |
| `Invalid dedent alignment: expected <Spalten> indentation columns, but found <Spalten>` | Eine Zeile ist weiter links als ihr Block, trifft aber keine der offenen Einrückungen. | Rücke die Zeile genau so weit ein wie die anderen Zeilen des Blocks, zu dem sie gehört. |
| `Unterminated native Java block '@->{' (missing closing '}<<')` | Ein Java-Block beginnt mit `@->{`, endet aber nicht. | Schließe den Block mit `}<<`. |
| `Unexpected content after '}<<': <Rest>` | Hinter `}<<` steht noch Text in derselben Zeile. | Beginne nach `}<<` eine neue Zeile. |
| `Nicht geschlossenes """-Literal` | Ein mehrzeiliger Text beginnt mit `"""`, endet aber nicht. | Schließe den Text mit `"""`. |
| `Gemischte Einrückung: <Zeichenart> in Zeile <Zeilennummer>, Spalte <Spalte>, die Datei rückt aber mit <Zeichenart> ein. Bitte durchgehend <Zeichenart> verwenden.` | Tabulatoren und Leerzeichen sind in der Einrückung gemischt. | Nutze in der ganzen Datei nur Leerzeichen oder nur Tabulatoren. Der Formatter setzt Leerzeichen. |
| `Ausrückung passt zu keinem offenen Block (Zeile <Zeilennummer>).` | Eine Zeile ist ausgerückt, passt aber zu keinem offenen Block. | Rücke die Zeile auf die Stufe eines umgebenden Blocks ein. |
| `Unerwartetes Ende der Eingabe im Modus <Modus>` | Der Quelltext endet mitten in einer Zeichenkette, einem Kommentar oder einem Java-Block. | Schließe den genannten Abschnitt. |
| `Java-Block nicht mit }<< geschlossen` | Ein Java-Block hat kein Ende. | Schließe den Block mit `}<<`. |
| `String nicht geschlossen` | Eine Zeichenkette endet nicht. | Ergänze das Anführungszeichen. |
| `Interpolation nicht geschlossen` | `[` im Text endet nicht. | Ergänze `]`. |
| `Tag nicht geschlossen` | `{` im Text endet nicht. | Ergänze `}`. |
| `maxExpansionDepth must be >= 1` | Das Programm hat eine Tiefe unter 1 eingestellt (nur Java-API). | Übergib mindestens 1. |
| `name must not be blank` | Ein Makro wurde ohne Namen registriert (nur Java-API). | Gib dem Makro einen Namen. |
| `Unknown parameterized macro: <Name>` | Ein Makro mit Parametern wird aufgerufen, ist aber nicht deklariert. | Prüfe den Namen oder deklariere das Makro. |
| `Macro '<Name>' expects <Soll> arguments, got <Anzahl>` | Die Zahl der Argumente passt nicht zur Deklaration des Makros. | Übergib genau so viele Argumente, wie das Makro Parameter hat. |
| `Macro expansion exceeded maximum depth (16) at '<Zeile>'` | Makros setzen sich zu oft gegenseitig ein. | Entferne die Rekursion oder verkürze die Kette der Makros. |
| `Cyclic macro expansion detected: <Kette>` | Ein Makro ruft sich direkt oder über andere Makros selbst auf. | Unterbrich den gezeigten Kreis. |
| `Macro expansion exceeded maximum depth (16) while expanding '<Name>'` | Makros setzen sich zu oft gegenseitig ein. | Entferne die Rekursion oder verkürze die Kette der Makros. |

## vJava-DSL (Spielskript)

Der Linter meldet diese Texte mit dem Code [VJ0032](diagnostics-and-lints.md#vj0032-syntaxfehler).

### Dateiaufbau, Import und eingebettete Blöcke

| Meldung | Ursache | Korrektur |
| :--- | :--- | :--- |
| `Expected '@Java import {Name, paket.Name}': <Zeile>` | Die Import-Zeile hat nicht die verlangte Form. | Schreibe `@Java import {Name, paket.Name}`. |
| `Invalid class name in '@Java import': '<Name>'` | In den Klammern steht kein gültiger Java-Klassenname. | Trage nur Klassennamen ein, getrennt mit Kommas. |
| `'@Java import' must be at the start of the file` | Vor `@Java import` steht schon eine andere Deklaration. | Verschiebe alle `@Java import`-Zeilen an den Dateianfang. |
| `Unexpected top-level declaration: '<Text>'` | Auf der obersten Ebene steht keine bekannte Deklaration. Oft fehlt ein `label` oder die Einrückung. | Setze Anweisungen eingerückt unter ein `label name:` oder korrigiere das Schlüsselwort. |
| `Unexpected indentation at top level` | Eine Zeile auf der obersten Ebene ist eingerückt, gehört aber zu keinem Block. | Entferne die Einrückung oder ergänze die Kopfzeile des Blocks. |
| `Unexpected dedent at top level` | Eine Ausrückung passt zu keinem Block. | Gleiche die Einrückung an die Zeilen davor an. |
| `Physik-Annotation ohne nachfolgende 'body'-Deklaration` | Eine Physik-Annotation wie `@Rigidbody` steht allein. | Schreibe direkt darunter `body <Name>`. |
| `Tilemap-Annotation ohne nachfolgende 'tilemap'-Deklaration` | `@tilemap` oder `@layer` steht allein. | Schreibe unter die Annotationen `tilemap <Name>`. |
| `Unclosed 'behavior' block` | Der `behavior`-Block endet nicht. | Schließe alle geöffneten Klammern und Einrückungen des Blocks. |
| `Annotation '<Schlüsselwort>' ohne nachfolgende Funktion` | Die Annotation steht allein, danach folgt keine Funktion. | Schreibe direkt darunter die Funktion mit `def`. |
| `Native Java blocks are not allowed inside vJava core declarations` | In einer Deklaration der Kernsprache steht ein Java-Block `@->{`. | Verschiebe den Java-Block in ein Label oder auf die oberste Ebene. |
| `Unterminated vJava core declaration` | Eine Deklaration der Kernsprache endet nicht. | Schließe Klammern und rücke den Rumpf richtig ein. |

### config, theme, startup

| Meldung | Ursache | Korrektur |
| :--- | :--- | :--- |
| `Unexpected header text after 'config:': <Rest>` | Hinter `config:` steht noch Text. | Schreibe die Einträge eingerückt in die nächsten Zeilen. |
| `Expected 'theme <name> [extends <parent>]:', got: <Zeile>` | Die Kopfzeile des Themes ist unvollständig. | Schreibe `theme <name>:` oder `theme <name> extends <parent>:`. |
| `Theme tokens must start with '--': <Schlüssel>` | Ein Eintrag im Theme beginnt nicht mit `--`. | Stelle dem Namen `--` voran, zum Beispiel `--accent`. |
| `Unexpected header text after 'startup:': <Rest>` | Hinter `startup:` steht noch Text. | Schreibe die Einträge eingerückt in die nächsten Zeilen. |
| `Expected '<key> = <value>' in config block: <Zeile>` | Eine Zeile im Block hat kein Gleichheitszeichen. | Schreibe jeden Eintrag als `schlüssel = wert`. |

### include, define, Character und Variablen

| Meldung | Ursache | Korrektur |
| :--- | :--- | :--- |
| `Expected script path after 'include'` | Nach `include` fehlt der Pfad des Skripts. | Schreibe den Pfad des Skripts direkt hinter `include`. |
| `Expected '=' in define declaration: <Zeile>` | In der `define`-Zeile fehlt `=`. | Schreibe `define name = Wert`. |
| `Malformed define declaration: <Zeile>` | Vor oder hinter dem `=` in der `define`-Zeile fehlt etwas. | Ergänze Namen und Wert. |
| `Unexpected extra positional argument in Character(): <Argument>` | `Character()` hat mehr als ein Argument ohne Namen. | Gib nur den Anzeigenamen ohne Schlüssel an, alles andere als `schlüssel=wert`. |
| `Empty '$' variable assignment` | Hinter `$` steht nichts. | Schreibe eine Zuweisung, zum Beispiel `$ punkte = 1`. |
| `Invalid compound assignment: <Ausdruck>` | Bei `+=`, `-=`, `*=` oder `/=` fehlt der Name oder der Wert. | Ergänze die fehlende Seite. |
| `Expected '=' in variable assignment: <Ausdruck>` | Die `$`-Zeile oder `default`-Zeile enthält keine Zuweisung. | Schreibe `name = Wert`. Rufe Java-Methoden in einem Java-Block auf. |
| `Invalid variable assignment: <Ausdruck>` | Vor oder hinter `=` fehlt etwas. | Ergänze Namen und Wert. |

### Bilder: image und layeredimage

| Meldung | Ursache | Korrektur |
| :--- | :--- | :--- |
| `Expected '=' in image declaration: <Zeile>` | In der `image`-Zeile fehlt `=`. | Schreibe `image name = "bild.png"`. |
| `Malformed image declaration: <Zeile>` | Vor oder hinter `=` in der `image`-Zeile fehlt etwas. | Ergänze Bildnamen und Pfad. |
| `Expected name after 'layeredimage'` | Nach `layeredimage` fehlt der Name. | Schreibe den Name direkt hinter `layeredimage`. |
| `Unexpected entry in layeredimage: <Zeile>` | Der Eintrag ist in `layeredimage` nicht erlaubt. | Nutze `always`, `group`, `attribute`, `if`, `elif` oder `else`. |
| `Expected group name after 'group'` | Nach `group` fehlt der Gruppenname. | Schreibe den Gruppenname direkt hinter `group`. |
| `Expected 'attribute' inside layeredimage group, found: <Zeile>` | In einer `group` steht etwas anderes als `attribute`. | Schreibe in die Gruppe nur `attribute`-Zeilen. |
| `Expected condition expression after 'if' in attribute` | Nach `if` fehlt die Bedingung. | Schreibe die Bedingung direkt hinter `if`. |
| `Expected attribute name in layeredimage attribute` | Hinter `attribute` fehlt der Name. | Ergänze den Namen des Attributs. |
| `Expected condition expression after '<Schlüsselwort>'` | Nach `<Schlüsselwort>` fehlt die Bedingung. | Schreibe die Bedingung direkt hinter `<Schlüsselwort>`. |
| `Unexpected condition after 'else:'` | `else:` hat eine Bedingung. | Lösche die Bedingung oder nutze `elif`. |

### transform

| Meldung | Ursache | Korrektur |
| :--- | :--- | :--- |
| `Expected transform name after 'transform'` | Nach `transform` fehlt der Name des Transforms. | Schreibe den Name des Transforms direkt hinter `transform`. |
| `Empty ATL step` | Eine Zeile im Transform ist leer oder besteht nur aus `:`. | Lösche die Zeile oder schreibe einen Schritt. |
| `ATL '<Schlüsselwort>' requires ':' followed by indented steps` | Der Container-Schritt hat keinen Block. | Beende die Zeile mit `:` und rücke die Schritte darunter ein. |
| `ATL 'on <event>:' requires event name and indented block` | `on` hat keinen Ereignisnamen oder keinen Block. | Schreibe `on show:` und rücke die Schritte darunter ein. |
| `ATL 'warp' requires warper expression and duration` | Bei `warp` fehlt die Kurve oder die Dauer. | Schreibe `warp <Kurve> <Sekunden>` und danach die Eigenschaften. |
| `ATL '<Schlüsselwort>' requires a duration in seconds` | Hinter dem Namen der Kurve fehlt die Dauer. | Schreibe die Dauer in Sekunden dahinter, zum Beispiel `linear 0.5 alpha 1.0`. |
| `Unexpected ':' in ATL property line: <Text>` | Eine Zeile mit Eigenschaften endet mit `:`. | Lösche den Doppelpunkt. |

### screen

| Meldung | Ursache | Korrektur |
| :--- | :--- | :--- |
| `Expected screen name after 'screen'` | Nach `screen` fehlt der Name des Screens. | Schreibe den Name des Screens direkt hinter `screen`. |
| `Unclosed parameter list in screen declaration: <Zeile>` | In der Kopfzeile des Screens fehlt `)`. | Schließe die Parameterliste. |
| `Screen name must not be empty` | Vor der Parameterliste fehlt der Name des Screens. | Schreibe `screen name():`. |
| `@media/@container must be nested inside a widget block: <Text>` | Die Abfrage steht direkt im Screen. | Verschiebe `@media` oder `@container` in den Block eines Widgets. |
| `Empty screen item` | Ein Eintrag im Screen ist leer. | Lösche die Zeile. |
| `Pseudo-class needs an indented property block: <Text>` | Unter der Pseudoklasse fehlt der Block. | Rücke die Eigenschaften unter der Kopfzeile ein. |
| `Expected ':' after responsive query: <Text>` | Hinter der Abfrage fehlt `:`. | Beende die Zeile mit `:`. |
| `Responsive query needs a condition, e.g. (orientation: portrait): <Text>` | `@media` oder `@container` hat keine Bedingung. | Schreibe zum Beispiel `@media (orientation: portrait):`. |
| `Responsive query needs an indented property block: <Text>` | Unter der Abfrage fehlt der Block. | Rücke die Eigenschaften unter der Abfrage ein. |

### translate

| Meldung | Ursache | Korrektur |
| :--- | :--- | :--- |
| `Expected 'translate <lang> <id>:', got: <Zeile>` | Die Kopfzeile des Übersetzungsblocks ist unvollständig. | Schreibe `translate <lang> <id>:`. |
| `Invalid entry inside translate block: <Zeile>` | Die Zeile ist im Übersetzungsblock nicht erlaubt. | Nutze Paare aus `old` und `new`, Dialogzeilen mit Sprecher oder nur den Text in Anführungszeichen. |

### label und Anweisungsblöcke

| Meldung | Ursache | Korrektur |
| :--- | :--- | :--- |
| `Expected label name after 'label'` | Nach `label` fehlt der Labelname. | Schreibe den Labelname direkt hinter `label`. |
| `Unexpected token inside statement block: <Tokentyp>` | Im Block steht ein Zeichen, das der Parser dort nicht erwartet. Meist ist die Einrückung falsch. | Rücke alle Zeilen des Blocks gleich weit ein. |
| `Unexpected arguments after 'block_rollback': <Rest>` | `block_rollback` hat keine Angaben. | Lösche den Text hinter dem Wort. |
| `Orphaned '<Schlüsselwort>' outside 'match' block` | `case` oder `default` steht außerhalb von `match`. | Rücke die Zeile in den `match`-Block ein. |
| `Orphaned '<Schlüsselwort>' without preceding 'if'` | `elif` oder `else` folgt nicht auf ein `if` derselben Stufe. | Prüfe die Einrückung oder ergänze das `if`. |
| `Unknown statement: '<Zeile>' — erwartet wird <Schlüsselwörter>. Meinten Sie '<Wort>'? Vorschlag: '<korrigierte Zeile>'` | Die Zeile beginnt mit keinem bekannten Schlüsselwort und ist keine Dialogzeile. Der Teil ab `Meinten Sie` erscheint nur bei einem ähnlichen Wort. Die Liste in der Meldung nennt nicht alle Schlüsselwörter. | Korrigiere das Schlüsselwort oder setze Dialogtext in Anführungszeichen. |
| `Maximum <Blockart> nesting depth (64) exceeded` | Blöcke sind tiefer als 64 Stufen verschachtelt. | Lagere innere Teile in ein eigenes Label aus und rufe es mit `call` auf. |

### Bühne: scene, show, hide, with

| Meldung | Ursache | Korrektur |
| :--- | :--- | :--- |
| `Expected background tag after 'scene'` | Hinter `scene` fehlt das Bild. | Schreibe `scene <Tag>`. |
| `Expected transition expression after 'with'` | Nach `with` fehlt der Übergang, zum Beispiel `fade`. | Schreibe den Übergang, zum Beispiel `fade` direkt hinter `with`. |
| `Expected sprite tag after 'show'` | Nach `show` fehlt das Sprite-Tag. | Schreibe das Sprite-Tag direkt hinter `show`. |
| `Expected position expression after 'at'` | Nach `at` fehlt die Position. | Schreibe die Position direkt hinter `at`. |
| `Expected sprite tag after 'hide'` | Nach `hide` fehlt das Sprite-Tag. | Schreibe das Sprite-Tag direkt hinter `hide`. |

### Audio: play, queue, stop, voice

| Meldung | Ursache | Korrektur |
| :--- | :--- | :--- |
| `Expected 'play <channel> "<asset>"', got: <Zeile>` | Die Zeile passt nicht zur festgelegten Form: Ein Teil fehlt, ist zu viel oder steht an der falschen Stelle. | Schreibe die Zeile in der Form `play <channel> "<asset>"`. |
| `Expected duration after '<Option>'` | Hinter `fadein` oder `crossfade` fehlt die Dauer. | Schreibe eine Zahl in Sekunden dahinter. |
| `Invalid negative '<Option>' value: <Zahl>` | Die Dauer der Blende ist negativ. | Nutze 0 oder eine positive Zahl. |
| `Expected volume value after 'volume'` | Nach `volume` fehlt die Lautstärke. | Schreibe die Lautstärke direkt hinter `volume`. |
| `Expected duration in seconds after 'loop_start_sec'` | Nach `loop_start_sec` fehlt die Dauer in Sekunden. | Schreibe die Dauer in Sekunden direkt hinter `loop_start_sec`. |
| `Invalid negative 'loop_start_sec' value: <Zahl>` | Der Startpunkt der Schleife ist negativ. | Nutze 0 oder eine positive Zahl. |
| `Unknown option in 'play' statement: <Option>` | Die Option gibt es bei `play` nicht, oder sie steht an der falschen Stelle. | Nutze nur diese Optionen: `fadein`, `crossfade`, `volume`, `noloop`, `loop_start_sec`. |
| `Expected channel name after 'queue'` | Nach `queue` fehlt der Name des Audiokanals. | Schreibe den Name des Audiokanals direkt hinter `queue`. |
| `Expected at least one asset path in 'queue' statement` | `queue` nennt keine Datei. | Gib mindestens einen Pfad in Anführungszeichen an. |
| `Expected channel name after 'stop'` | Nach `stop` fehlt der Name des Audiokanals. | Schreibe den Name des Audiokanals direkt hinter `stop`. |
| `Invalid options in 'stop' statement: <Zeile>` | Hinter dem Kanal steht etwas anderes als `fadeout`. | Schreibe `stop <channel>` oder `stop <channel> fadeout <Sekunden>`. |
| `Expected audio asset path after 'voice'` | Nach `voice` fehlt der Pfad der Audiodatei. | Schreibe den Pfad der Audiodatei direkt hinter `voice`. |

### nvl und window

| Meldung | Ursache | Korrektur |
| :--- | :--- | :--- |
| `Expected 'nvl show', 'nvl hide', or 'nvl clear', got: <Zeile>` | `nvl` hat keinen oder einen unbekannten Befehl. | Schreibe `nvl show`, `nvl hide` oder `nvl clear`. |
| `Expected 'window show', 'window hide', or 'window auto', got: <Zeile>` | `window` hat keinen oder einen unbekannten Befehl. | Schreibe `window show`, `window hide` oder `window auto`. |

### Bewegung und Steuerung

| Meldung | Ursache | Korrektur |
| :--- | :--- | :--- |
| `Expected sprite tag after '<Schlüsselwort>'` | Nach `<Schlüsselwort>` fehlt das Sprite-Tag. | Schreibe das Sprite-Tag direkt hinter `<Schlüsselwort>`. |
| `Expected coordinates '<x> <y>' in '<Schlüsselwort>' statement` | Es fehlt mindestens eine Koordinate. | Gib nach dem Tag X und Y als Zahlen an. |
| `Expected duration value after 'duration'` | Nach `duration` fehlt die Dauer in Sekunden. | Schreibe die Dauer in Sekunden direkt hinter `duration`. |
| `Expected easing type after '<Option>'` | Nach `<Option>` fehlt der Name der Easing-Kurve. | Schreibe den Name der Easing-Kurve direkt hinter `<Option>`. |
| `Unknown option in '<Schlüsselwort>' statement: <Option>` | Die Option gibt es bei `<Schlüsselwort>` nicht, oder sie steht an der falschen Stelle. | Nutze nur diese Optionen: `duration`, `ease`, `easing`. |
| `Expected sprite tag after 'wasd_init'` | Nach `wasd_init` fehlt das Sprite-Tag. | Schreibe das Sprite-Tag direkt hinter `wasd_init`. |
| `Expected speed value after 'speed'` | Nach `speed` fehlt die Geschwindigkeit. | Schreibe die Geschwindigkeit direkt hinter `speed`. |
| `Expected 'bounds <x1> <y1> <x2> <y2>'` | Die Zeile passt nicht zur festgelegten Form: Ein Teil fehlt, ist zu viel oder steht an der falschen Stelle. | Schreibe die Zeile in der Form `bounds <x1> <y1> <x2> <y2>`. |
| `Expected boolean after 'diagonal_norm'` | Nach `diagonal_norm` fehlt `true` oder `false`. | Schreibe `true` oder `false` direkt hinter `diagonal_norm`. |
| `Expected numeric value after 'friction'` | Nach `friction` fehlt eine Zahl. | Schreibe eine Zahl direkt hinter `friction`. |
| `Expected numeric value after '<Option>'` | Nach `<Option>` fehlt eine Zahl. | Schreibe eine Zahl direkt hinter `<Option>`. |
| `Expected boolean after 'auto_flip'` | Nach `auto_flip` fehlt `true` oder `false`. | Schreibe `true` oder `false` direkt hinter `auto_flip`. |
| `Expected key identifier after 'dash_key'` | Nach `dash_key` fehlt der Tastenname. | Schreibe den Tastenname direkt hinter `dash_key`. |
| `Unknown option in 'wasd_init': <Option>` | Die Option gibt es bei `wasd_init` nicht, oder sie steht an der falschen Stelle. | Nutze nur diese Optionen: `speed`, `accel`, `acceleration`, `friction`, `bounds`, `diagonal_norm`, `auto_flip`, `dash_key`. |
| `Expected optional single sprite tag after 'wasd_stop'` | Hinter `wasd_stop` steht mehr als ein Tag. | Nenne kein Tag oder genau eines. |
| `Expected sprite tag after 'physics_init'` | Nach `physics_init` fehlt das Sprite-Tag. | Schreibe das Sprite-Tag direkt hinter `physics_init`. |
| `Expected gravity value after 'gravity'` | Nach `gravity` fehlt der Wert der Schwerkraft. | Schreibe den Wert der Schwerkraft direkt hinter `gravity`. |
| `Expected jump force value after 'jump_force'` | Nach `jump_force` fehlt die Sprungkraft. | Schreibe die Sprungkraft direkt hinter `jump_force`. |
| `Expected ground Y coordinate after 'ground_y'` | Nach `ground_y` fehlt die Y-Koordinate des Bodens. | Schreibe die Y-Koordinate des Bodens direkt hinter `ground_y`. |
| `Unknown option in 'physics_init': <Option>` | Die Option gibt es bei `physics_init` nicht, oder sie steht an der falschen Stelle. | Nutze nur diese Optionen: `gravity`, `jump_force`, `ground_y`. |
| `Expected optional single sprite tag after 'physics_stop'` | Hinter `physics_stop` steht mehr als ein Tag. | Nenne kein Tag oder genau eines. |
| `Expected 'on_collide <tagA> <tagB> jump <label>', got: <Zeile>` | Die Zeile passt nicht zur festgelegten Form: Ein Teil fehlt, ist zu viel oder steht an der falschen Stelle. | Schreibe die Zeile in der Form `on_collide <tagA> <tagB> jump <label>`. |
| `Expected 'move_path <tag> <x1> <y1> <x2> <y2> <x3> <y3> [duration <sec>] [ease <name>]'` | Die Zeile passt nicht zur festgelegten Form: Ein Teil fehlt, ist zu viel oder steht an der falschen Stelle. | Schreibe die Zeile in der Form `move_path <tag> <x1> <y1> <x2> <y2> <x3> <y3> [duration <sec>] [ease <name>]`. |
| `Unknown option in 'move_path' statement: <Option>` | Die Option gibt es bei `move_path` nicht, oder sie steht an der falschen Stelle. | Nutze nur diese Optionen: `duration`, `ease`, `easing`. |
| `Expected sprite tag after 'rotate'` | Nach `rotate` fehlt das Sprite-Tag. | Schreibe das Sprite-Tag direkt hinter `rotate`. |
| `Expected target degrees in 'rotate' statement` | Der Zielwinkel fehlt. | Schreibe `rotate <tag> <Grad>`. |
| `Unknown option in 'rotate' statement: <Option>` | Die Option gibt es bei `rotate` nicht, oder sie steht an der falschen Stelle. | Nutze nur diese Optionen: `duration`, `ease`, `easing`. |
| `Expected sprite tag after 'scale'` | Nach `scale` fehlt das Sprite-Tag. | Schreibe das Sprite-Tag direkt hinter `scale`. |
| `Expected zoom factor in 'scale' statement` | Der Zoomfaktor fehlt. | Schreibe `scale <tag> <Faktor>`. |
| `Unknown option in 'scale' statement: <Option>` | Die Option gibt es bei `scale` nicht, oder sie steht an der falschen Stelle. | Nutze nur diese Optionen: `duration`, `ease`, `easing`. |

### Kollision, Plattformen und parallel

| Meldung | Ursache | Korrektur |
| :--- | :--- | :--- |
| `Expected 'collision_mask <tag> <layer> [collides_with <mask1> ...]'` | Die Zeile passt nicht zur festgelegten Form: Ein Teil fehlt, ist zu viel oder steht an der falschen Stelle. | Schreibe die Zeile in der Form `collision_mask <tag> <layer> [collides_with <mask1> ...]`. |
| `Expected 'collides_with <mask>...' in 'collision_mask' statement` | Die Zeile passt nicht zur festgelegten Form: Ein Teil fehlt, ist zu viel oder steht an der falschen Stelle. | Schreibe die Zeile in der Form `collides_with <mask>...`. |
| `Expected 'hitbox <tag> circle <radius>' or 'hitbox <tag> rect <w> <h>'` | Die Zeile passt nicht zur festgelegten Form: Ein Teil fehlt, ist zu viel oder steht an der falschen Stelle. | Schreibe die Zeile in der Form `hitbox <tag> circle <radius>` oder `hitbox <tag> rect <w> <h>`. |
| `Expected 'hitbox <tag> circle <radius>'` | Die Zeile passt nicht zur festgelegten Form: Ein Teil fehlt, ist zu viel oder steht an der falschen Stelle. | Schreibe die Zeile in der Form `hitbox <tag> circle <radius>`. |
| `Hitbox circle radius must be positive, got: <Radius>` | Der Radius ist 0 oder negativ. | Nutze eine Zahl größer als 0. |
| `Expected 'hitbox <tag> rect <w> <h>'` | Die Zeile passt nicht zur festgelegten Form: Ein Teil fehlt, ist zu viel oder steht an der falschen Stelle. | Schreibe die Zeile in der Form `hitbox <tag> rect <w> <h>`. |
| `Hitbox rect dimensions must be positive, got: <Breite>x<Höhe>` | Breite oder Höhe ist 0 oder negativ. | Nutze Zahlen größer als 0. |
| `Unsupported hitbox shape '<Wert>' (expected circle or rect)` | Diese Form gibt es nicht. | Nutze `circle` oder `rect`. |
| `Expected 'on_overlap <tagA> <tagB> <enter\|stay\|exit> <label>'` | Die Zeile passt nicht zur festgelegten Form. | Schreibe `on_overlap <tagA> <tagB> enter <label>`. Statt `enter` gehen `stay` und `exit`. |
| `Invalid overlap phase '<Wert>' (expected enter, stay, or exit)` | Die Phase gibt es nicht. | Nutze `enter`, `stay` oder `exit`. |
| `Expected 'solid_platform <tag> [one_way]'` | Die Zeile passt nicht zur festgelegten Form: Ein Teil fehlt, ist zu viel oder steht an der falschen Stelle. | Schreibe die Zeile in der Form `solid_platform <tag> [one_way]`. |
| `Unknown option in 'solid_platform': <Wert>` | Die Option gibt es bei `solid_platform` nicht, oder sie steht an der falschen Stelle. | Nutze nur diese Optionen: `one_way`. |
| `Unexpected header arguments in 'parallel:' statement: <Rest>` | Hinter `parallel:` steht noch Text. | Lösche den Text. |
| `Expected indented body after 'parallel:'` | `parallel:` hat keinen Block. | Rücke die Anweisungen darunter ein. |

### Kamera, Patrouille und Auslöser

| Meldung | Ursache | Korrektur |
| :--- | :--- | :--- |
| `Expected 'wait_move <tag>', got: <Zeile>` | Die Zeile passt nicht zur festgelegten Form: Ein Teil fehlt, ist zu viel oder steht an der falschen Stelle. | Schreibe die Zeile in der Form `wait_move <tag>`. |
| `Expected subcommand after 'camera' (follow <tag>, clamp <x1 y1 x2 y2>, or stop)` | Hinter `camera` fehlt der Befehl, oder er ist unbekannt. | Schreibe `camera follow <tag>`, `camera clamp <x1> <y1> <x2> <y2>` oder `camera stop`. |
| `Expected 'camera clamp <x1> <y1> <x2> <y2>', got: <Zeile>` | Die Zeile passt nicht zur festgelegten Form: Ein Teil fehlt, ist zu viel oder steht an der falschen Stelle. | Schreibe die Zeile in der Form `camera clamp <x1> <y1> <x2> <y2>`. |
| `Expected 'camera follow <tag> [smooth <factor>]', got: <Zeile>` | Die Zeile passt nicht zur festgelegten Form: Ein Teil fehlt, ist zu viel oder steht an der falschen Stelle. | Schreibe die Zeile in der Form `camera follow <tag> [smooth <factor>]`. |
| `Expected numeric factor after 'smooth'` | Nach `smooth` fehlt eine Zahl. | Schreibe eine Zahl direkt hinter `smooth`. |
| `Unknown option in 'camera follow': <Option>` | Die Option gibt es bei `camera follow` nicht, oder sie steht an der falschen Stelle. | Nutze nur diese Optionen: `smooth`. |
| `Expected 'patrol <tag> between <x1> <y1> <x2> <y2> [speed <s>] [loop <bool>]'` | Die Zeile passt nicht zur festgelegten Form. | Schreibe `patrol <tag> between <x1> <y1> <x2> <y2>`, danach bei Bedarf `speed <s>` und `loop true`. |
| `Unknown option in 'patrol': <Option>` | Die Option gibt es bei `patrol` nicht, oder sie steht an der falschen Stelle. | Nutze nur diese Optionen: `speed`, `loop`. |
| `Expected 'follow <tag> target <targetTag> [speed <s>] [stop_radius <r>]'` | Die Zeile passt nicht zur festgelegten Form: Ein Teil fehlt, ist zu viel oder steht an der falschen Stelle. | Schreibe die Zeile in der Form `follow <tag> target <targetTag> [speed <s>] [stop_radius <r>]`. |
| `Unknown option in 'follow': <Option>` | Die Option gibt es bei `follow` nicht, oder sie steht an der falschen Stelle. | Nutze nur diese Optionen: `speed`, `stop_radius`, `resume_radius`. |
| `Expected 'after <seconds> <jump\|call> <label>'` | Die Zeile passt nicht zur festgelegten Form. | Schreibe `after <seconds> jump <label>` oder `after <seconds> call <label>`. |
| `Expected 'jump' or 'call' in 'after', got: <Wert>` | Zwischen Auslöser und Label steht weder `jump` noch `call`. | Nutze `jump` oder `call`. |
| `Expected 'on_interact <tag> <dist> <jump\|call> <label>'` | Die Zeile passt nicht zur festgelegten Form. | Schreibe `on_interact <tag> <dist> jump <label>` oder mit `call` statt `jump`. |
| `Expected 'jump' or 'call' in 'on_interact', got: <Wert>` | Zwischen Auslöser und Label steht weder `jump` noch `call`. | Nutze `jump` oder `call`. |

### repeat, while, anim_state und collider

| Meldung | Ursache | Korrektur |
| :--- | :--- | :--- |
| `Expected repetition count after 'repeat'` | Nach `repeat` fehlt die Anzahl der Wiederholungen. | Schreibe die Anzahl der Wiederholungen direkt hinter `repeat`. |
| `Expected condition expression after 'while'` | Nach `while` fehlt die Bedingung. | Schreibe die Bedingung direkt hinter `while`. |
| `Expected 'anim_state <tag> idle <a1> walk <a2> jump <a3>'` | Die Zeile passt nicht zur festgelegten Form: Ein Teil fehlt, ist zu viel oder steht an der falschen Stelle. | Schreibe die Zeile in der Form `anim_state <tag> idle <a1> walk <a2> jump <a3>`. |
| `Unknown option in 'anim_state': <Option>` | Die Option gibt es bei `anim_state` nicht, oder sie steht an der falschen Stelle. | Nutze nur diese Optionen: `idle`, `walk`, `jump`. |
| `Expected 'collider wall <id> <x> <y> <w> <h>'` | Die Zeile passt nicht zur festgelegten Form: Ein Teil fehlt, ist zu viel oder steht an der falschen Stelle. | Schreibe die Zeile in der Form `collider wall <id> <x> <y> <w> <h>`. |
| `Expected '<x> <y> <w> <h>' in collider block` | Ein Kasten im Block hat nicht genau vier Zahlen. | Schreibe pro Zeile `<x> <y> <w> <h>`. |
| `Malformed 'collider' statement: <Zeile>` | Die `collider`-Zeile hat keine bekannte Form. | Schreibe `collider wall <id> <x> <y> <w> <h>` oder `collider wall <id>:` mit Kästen darunter. |

### Spielmechanik, Zufall und Ereignisse

| Meldung | Ursache | Korrektur |
| :--- | :--- | :--- |
| `Expected 'shake <layer> amp <px> dur <s>'` | Die Zeile passt nicht zur festgelegten Form: Ein Teil fehlt, ist zu viel oder steht an der falschen Stelle. | Schreibe die Zeile in der Form `shake <layer> amp <px> dur <s>`. |
| `Unknown option in 'shake': <Option>` | Die Option gibt es bei `shake` nicht, oder sie steht an der falschen Stelle. | Nutze nur diese Optionen: `amp`, `dur`, `duration`. |
| `Expected 'knockback <tag> vx <x> vy <y> [invuln <s>]'` | Die Zeile passt nicht zur festgelegten Form: Ein Teil fehlt, ist zu viel oder steht an der falschen Stelle. | Schreibe die Zeile in der Form `knockback <tag> vx <x> vy <y> [invuln <s>]`. |
| `Unknown option in 'knockback': <Option>` | Die Option gibt es bei `knockback` nicht, oder sie steht an der falschen Stelle. | Nutze nur diese Optionen: `vx`, `vy`, `invuln`. |
| `Expected 'climb_zone <id> rect <x> <y> <w> <h>'` | Die Zeile passt nicht zur festgelegten Form: Ein Teil fehlt, ist zu viel oder steht an der falschen Stelle. | Schreibe die Zeile in der Form `climb_zone <id> rect <x> <y> <w> <h>`. |
| `Expected 'moving_platform <tag> between <x1> <y1> <x2> <y2> [speed <s>] [one_way]'` | Die Zeile passt nicht zur festgelegten Form: Ein Teil fehlt, ist zu viel oder steht an der falschen Stelle. | Schreibe die Zeile in der Form `moving_platform <tag> between <x1> <y1> <x2> <y2> [speed <s>] [one_way]`. |
| `Unknown option in 'moving_platform': <Option>` | Die Option gibt es bei `moving_platform` nicht, oder sie steht an der falschen Stelle. | Nutze nur diese Optionen: `speed`, `one_way`. |
| `Expected 'attract <tag> target <player> radius <r> [speed <s>]'` | Die Zeile passt nicht zur festgelegten Form: Ein Teil fehlt, ist zu viel oder steht an der falschen Stelle. | Schreibe die Zeile in der Form `attract <tag> target <player> radius <r> [speed <s>]`. |
| `Unknown option in 'attract': <Option>` | Die Option gibt es bei `attract` nicht, oder sie steht an der falschen Stelle. | Nutze nur diese Optionen: `target`, `radius`, `speed`. |
| `Expected 'spawn <tag> <assetOrTag> [at <x> <y>]'` | Die Zeile passt nicht zur festgelegten Form: Ein Teil fehlt, ist zu viel oder steht an der falschen Stelle. | Schreibe die Zeile in der Form `spawn <tag> <assetOrTag> [at <x> <y>]`. |
| `Expected 'despawn <tag>'` | Die Zeile passt nicht zur festgelegten Form: Ein Teil fehlt, ist zu viel oder steht an der falschen Stelle. | Schreibe die Zeile in der Form `despawn <tag>`. |
| `Expected 'on_tween_end <tag> <jump\|call> <label>'` | Die Zeile passt nicht zur festgelegten Form. | Schreibe `on_tween_end <tag> jump <label>` oder mit `call` statt `jump`. |
| `Expected 'jump' or 'call' in 'on_tween_end'` | Zwischen Auslöser und Label steht weder `jump` noch `call`. | Nutze `jump` oder `call`. |
| `Expected 'on_event "<name>" <call\|jump> <label>'` | Die Zeile passt nicht zur festgelegten Form. | Schreibe `on_event "<name>" call <label>` oder mit `jump` statt `call`. |
| `Expected 'call' or 'jump' in 'on_event'` | Zwischen Auslöser und Label steht weder `jump` noch `call`. | Nutze `jump` oder `call`. |
| `Expected label name after 'spawn_cutscene'` | Nach `spawn_cutscene` fehlt der Labelname. | Schreibe den Labelname direkt hinter `spawn_cutscene`. |
| `Unexpected arguments in 'random:' header` | Hinter `random:` steht noch Text. | Lösche den Text. Gewichte gehören an die Zweige. |
| `Empty 'random:' block requires at least one weighted branch` | `random:` hat keinen Zweig. | Ergänze mindestens einen Zweig mit Gewicht. |
| `Unexpected arguments in 'set:' header` | Hinter `set:` steht noch Text. | Lösche den Text und rücke die Zuweisungen darunter ein. |
| `Expected '<namespace>.<command>(...)': <Text>` | Der Aufruf eines Host-Befehls ist unvollständig. | Schreibe `namensraum.befehl(argumente)`. |

### Zeit, Anhängen und Physikwerte

| Meldung | Ursache | Korrektur |
| :--- | :--- | :--- |
| `Expected 'attach <child> to <parent> [offset <x> <y>]'` | Die Zeile passt nicht zur festgelegten Form: Ein Teil fehlt, ist zu viel oder steht an der falschen Stelle. | Schreibe die Zeile in der Form `attach <child> to <parent> [offset <x> <y>]`. |
| `Expected sprite tag after 'point_click_init'` | Nach `point_click_init` fehlt das Sprite-Tag. | Schreibe das Sprite-Tag direkt hinter `point_click_init`. |
| `Unknown option in 'point_click_init': <Option>` | Die Option gibt es bei `point_click_init` nicht, oder sie steht an der falschen Stelle. | Nutze nur diese Optionen: `speed`, `bounds`. |
| `Expected 'surface_friction <id> rect <x> <y> <w> <h> factor <f>'` | Die Zeile passt nicht zur festgelegten Form: Ein Teil fehlt, ist zu viel oder steht an der falschen Stelle. | Schreibe die Zeile in der Form `surface_friction <id> rect <x> <y> <w> <h> factor <f>`. |
| `Expected 'impulse <tag> vx <x> vy <y>'` | Die Zeile passt nicht zur festgelegten Form: Ein Teil fehlt, ist zu viel oder steht an der falschen Stelle. | Schreibe die Zeile in der Form `impulse <tag> vx <x> vy <y>`. |
| `Unknown option in 'impulse': <Option>` | Die Option gibt es bei `impulse` nicht, oder sie steht an der falschen Stelle. | Nutze nur diese Optionen: `vx`, `vy`. |

### 3D und Auslösezonen

| Meldung | Ursache | Korrektur |
| :--- | :--- | :--- |
| `Expected 'scene3d <prefabOrAsset>'` | Die Zeile passt nicht zur festgelegten Form: Ein Teil fehlt, ist zu viel oder steht an der falschen Stelle. | Schreibe die Zeile in der Form `scene3d <prefabOrAsset>`. |
| `Not allowed in 'room3d': <Zeile>` | Die Anweisung ist in `room3d` nicht erlaubt. | Erlaubt sind `floor`, `spawn3d`, `despawn3d`, `set3d`, `camera3d`, `fog3d`, `material3d`, `light3d`, `sun3d`, `sky3d`, `bloom3d` und `zone3d`. |
| `Expected 'object3d <name>:'` | Der Name fehlt oder enthält verbotene Zeichen. | Nutze Buchstaben, Ziffern und `_`. Das erste Zeichen ist keine Ziffer. |
| `Expected 'room3d <name>:'` | Der Name fehlt oder enthält verbotene Zeichen. | Nutze Buchstaben, Ziffern und `_`. Das erste Zeichen ist keine Ziffer. |
| `'room3d <Name>' has more than one floor` | Der Raum hat zwei `floor`-Zeilen. | Lösche eine davon. |
| `Expected 'material3d <id> tint <hex> [roughness <r>] [metallic <m>]'` | Die Zeile passt nicht zur festgelegten Form: Ein Teil fehlt, ist zu viel oder steht an der falschen Stelle. | Schreibe die Zeile in der Form `material3d <id> tint <hex> [roughness <r>] [metallic <m>]`. |
| `Unknown option in 'material3d': <Option>` | Die Option gibt es bei `material3d` nicht, oder sie steht an der falschen Stelle. | Nutze nur diese Optionen: `tint`, `roughness`, `metallic`. |
| `Expected 'trigger_zone <id> rect <x> <y> <w> <h> <call\|jump> <label>', got: <Zeile>` | Die Zeile passt nicht zur festgelegten Form. | Schreibe `trigger_zone <id> rect <x> <y> <w> <h> call <label>` oder mit `jump` statt `call`. |
| `trigger_zone dimensions must be positive` | Breite oder Höhe ist 0 oder negativ. | Nutze Zahlen größer als 0. |
| `trigger_zone action must be 'call' or 'jump', got: <Aktion>` | Die Aktion ist weder `call` noch `jump`. | Nutze `call` oder `jump`. |

### match

| Meldung | Ursache | Korrektur |
| :--- | :--- | :--- |
| `Expected ':' at end of 'match' header: <Zeile>` | Hinter dem Ausdruck von `match` fehlt `:`. | Beende die Zeile mit `:`. |
| `Expected expression after 'match'` | Nach `match` fehlt der Ausdruck. | Schreibe den Ausdruck direkt hinter `match`. |
| `Expected ':' after 'case' pattern: <Zeile>` | Der Zweig hat keinen Doppelpunkt. | Schreibe `case <Muster>:` oder `default:`. |
| `Expected pattern expression after 'case'` | Nach `case` fehlt das Muster. | Schreibe das Muster direkt hinter `case`. |
| `Expected ':' after 'default': <Zeile>` | Der Zweig hat keinen Doppelpunkt. | Schreibe `case <Muster>:` oder `default:`. |
| `Unexpected expression after 'default': <Rest>` | `default` hat einen Ausdruck. | Schreibe nur `default:`. |
| `Duplicate 'default:' branch in 'match' statement` | Der `match`-Block hat zwei `default:`-Zweige. | Lösche einen davon. |
| `Expected 'case <expr>:' or 'default:' inside 'match' block, got: <Zeile>` | Im `match`-Block steht etwas anderes als `case` oder `default`. | Rücke Anweisungen unter einen Zweig ein. |
| `Empty 'match' block requires at least one 'case' or 'default' branch` | Der `match`-Block ist leer. | Ergänze mindestens einen Zweig. |

### preload und pause

| Meldung | Ursache | Korrektur |
| :--- | :--- | :--- |
| `Expected 'preload chapter "<label>"' or 'preload asset "<path>"', got: <Zeile>` | Die Zeile passt nicht zur festgelegten Form: Ein Teil fehlt, ist zu viel oder steht an der falschen Stelle. | Schreibe die Zeile in der Form `preload chapter "<label>"` oder `preload asset "<path>"`. |
| `Expected a name after 'preload <Art>'` | Hinter `preload chapter` oder `preload asset` fehlt der Name. | Schreibe Label oder Pfad in Anführungszeichen dahinter. |
| `Expected target expression after 'jump expression'` | Nach `jump expression` fehlt der Ausdruck für das Ziel. | Schreibe den Ausdruck für das Ziel direkt hinter `jump expression`. |

### jump, call und input

| Meldung | Ursache | Korrektur |
| :--- | :--- | :--- |
| `Expected target label after 'jump'` | Nach `jump` fehlt das Ziel-Label. | Schreibe das Ziel-Label direkt hinter `jump`. |
| `Expected target label after 'call'` | Nach `call` fehlt das Ziel-Label. | Schreibe das Ziel-Label direkt hinter `call`. |
| `Unclosed '(' in call statement: <Zeile>` | Bei `call` fehlt `)`. | Schließe die Argumentliste. |
| `Target label in 'call' must not be empty` | Vor der Klammer fehlt das Label. | Schreibe `call label(argumente)`. |
| `Expected 'input <var> "<prompt>"', got: <Zeile>` | Die Zeile passt nicht zur festgelegten Form: Ein Teil fehlt, ist zu viel oder steht an der falschen Stelle. | Schreibe die Zeile in der Form `input <var> "<prompt>"`. |
| `Unknown option in 'input' statement: <Schlüssel>` | Die Option gibt es bei `input` nicht. | Nutze nur diese Optionen: `default`, `length`, `allow`. |

### if, elif, else

| Meldung | Ursache | Korrektur |
| :--- | :--- | :--- |
| `Expected condition expression after 'if'` | Nach `if` fehlt die Bedingung. | Schreibe die Bedingung direkt hinter `if`. |
| `Expected condition expression after 'elif'` | Nach `elif` fehlt die Bedingung. | Schreibe die Bedingung direkt hinter `elif`. |
| `Unexpected expression after 'else'` | `else` hat eine Bedingung. | Schreibe nur `else:` oder nutze `elif`. |

### menu

| Meldung | Ursache | Korrektur |
| :--- | :--- | :--- |
| `Menu 'timeout:' block must contain a 'jump <label>' statement` | Der `timeout:`-Block enthält keinen Sprung. | Ergänze `jump <label>` im Block. |
| `Expected '-> jump <label>' or ':' in menu timeout` | Hinter der Zeit fehlt das Ziel. | Schreibe `timeout <Sekunden> -> jump <label>` oder `timeout <Sekunden>:` mit einem Block. |
| `Menu choice must end with '-> jump <label>' or ':'` | Hinter dem Text der Auswahl fehlt das Ziel. | Beende die Zeile mit `-> jump <label>` oder mit `:` und einem Block. |
| `Unexpected entry inside 'menu:': <Zeile>` | Im Menü steht etwas anderes als eine Auswahl, eine Überschrift oder `timeout`. | Rücke Anweisungen unter eine Auswahl ein. |
| `Menu choice must specify '-> jump <label>' or ':' block` | Hinter dem Text der Auswahl fehlt das Ziel. | Beende die Zeile mit `-> jump <label>` oder mit `:` und einem Block. |
| `Expected 'if <condition>' or 'disabled' on menu choice, found: <Text>` | Hinter dem Text der Auswahl steht ein unbekannter Zusatz. | Erlaubt sind `if <Bedingung>` und `disabled`. |
| `Expected condition expression after 'if' on menu choice` | Nach `if` fehlt die Bedingung. | Schreibe die Bedingung direkt hinter `if`. |
| `Expected jump target after '->'` | Nach `->` fehlt das Sprungziel. | Schreibe das Sprungziel direkt hinter `->`. |
| `Expected label name after '-> jump'` | Nach `-> jump` fehlt der Labelname. | Schreibe den Labelname direkt hinter `-> jump`. |

### Dialogzeilen, Blöcke, Texte und Zahlen

| Meldung | Ursache | Korrektur |
| :--- | :--- | :--- |
| `Expected transition expression after 'with'` | Nach `with` fehlt der Übergang, zum Beispiel `fade`. | Schreibe den Übergang, zum Beispiel `fade` direkt hinter `with`. |
| `Unexpected trailing tokens in dialogue line: <Rest>` | Hinter dem Dialogtext steht noch Text. | Setze den ganzen Satz in Anführungszeichen. Dahinter ist nur `with <Übergang>` erlaubt. |
| `Expected indented block after: <Zeile>` | Nach einer Zeile mit `:` fehlt der eingerückte Block. | Rücke mindestens eine Anweisung darunter ein. Für einen leeren Block nutze `pass`. |
| `Expected end of indented block started at line <Zeilennummer>` | Der Block endet nicht dort, wo der Parser es erwartet. | Prüfe die Einrückung ab der genannten Zeile. |
| `Expected script line in <Stelle>, found <Tokentyp>` | Im genannten Block steht keine normale Zeile, sondern zum Beispiel ein Java-Block oder eine weitere Einrückung. Die Stellen stehen in einer eigenen Tabelle weiter unten. | Rücke die Einträge gleich weit ein und entferne Java-Blöcke an dieser Stelle. |
| `Expected quoted string literal, got: <Text>` | An dieser Stelle muss ein Text in Anführungszeichen stehen. | Setze den Text in `"`. |
| `Unterminated string literal: <Text>` | Das schließende `"` fehlt. | Ergänze es. |
| `Unexpected trailing content after string literal: <Rest>` | Hinter dem Text steht noch etwas. | Lösche den Rest oder nimm ihn in die Anführungszeichen auf. |
| `Expected arguments after '<Schlüsselwort>'` | Nach dem Schlüsselwort steht nichts. | Ergänze die Angaben, die die Anweisung verlangt. |
| `Expected ':' at end of line: <Zeile> — hier wird ein Doppelpunkt ':' erwartet, gefunden wurde das Zeilenende. Vorschlag: ':' nach '<Zeile>' einfügen: '<Zeile>:'` | Am Zeilenende fehlt `:`. | Übernimm den Vorschlag aus der Meldung. |
| `Invalid number for <Stelle>: '<Text>'` | Der Wert ist keine Zahl. Alle Stellen stehen in einer eigenen Tabelle weiter unten. | Trage eine Zahl mit Punkt als Dezimalzeichen ein. Variablen sind hier nicht erlaubt. |
| `Invalid integer for <Stelle>: '<Text>'` | Der Wert ist keine ganze Zahl. | Trage eine ganze Zahl ein. |
| `Invalid boolean for <Stelle>: '<Text>'` | Der Wert ist kein Wahrheitswert. | Trage `true` oder `false` ein. |

### Stellen für Zahlen, Wahrheitswerte und Zeilen

Drei Meldungen nennen eine Stelle, an der ein Wert falsch ist: `Invalid number for`, `Invalid integer for` und `Invalid boolean for`. Eine vierte Meldung nennt den Block, in dem eine normale Zeile fehlt: `Expected script line in`. Die Tabelle zählt jede Stelle auf.

| Stelle in der Meldung | Meldung | Verlangt wird |
| :--- | :--- | :--- |
| `config block` | `Expected script line in` | eine normale Zeile ohne Java-Block |
| `layeredimage body` | `Expected script line in` | eine normale Zeile ohne Java-Block |
| `always block` | `Expected script line in` | eine normale Zeile ohne Java-Block |
| `layeredimage group` | `Expected script line in` | eine normale Zeile ohne Java-Block |
| `attribute body` | `Expected script line in` | eine normale Zeile ohne Java-Block |
| `conditional layer` | `Expected script line in` | eine normale Zeile ohne Java-Block |
| `ATL block` | `Expected script line in` | eine normale Zeile ohne Java-Block |
| `pause duration` | `Invalid number for` | eine Zahl |
| `warp duration` | `Invalid number for` | eine Zahl |
| `<Schlüsselwort> duration` | `Invalid number for` | eine Zahl |
| `ATL interpolation properties` | `Expected script line in` | eine normale Zeile ohne Java-Block |
| `screen body` | `Expected script line in` | eine normale Zeile ohne Java-Block |
| `modal` | `Invalid boolean for` | `true` oder `false` |
| `zorder` | `Invalid integer for` | eine ganze Zahl |
| `screen item body` | `Expected script line in` | eine normale Zeile ohne Java-Block |
| `pseudo-class body` | `Expected script line in` | eine normale Zeile ohne Java-Block |
| `responsive query body` | `Expected script line in` | eine normale Zeile ohne Java-Block |
| `translate block` | `Expected script line in` | eine normale Zeile ohne Java-Block |
| `volume` | `Invalid number for` | eine Zahl |
| `loop_start_sec` | `Invalid number for` | eine Zahl |
| `queue asset list` | `Expected script line in` | eine normale Zeile ohne Java-Block |
| `fadeout` | `Invalid number for` | eine Zahl |
| `<Schlüsselwort> x` | `Invalid number for` | eine Zahl |
| `<Schlüsselwort> y` | `Invalid number for` | eine Zahl |
| `duration` | `Invalid number for` | eine Zahl |
| `speed` | `Invalid number for` | eine Zahl |
| `bounds x1` | `Invalid number for` | eine Zahl |
| `bounds y1` | `Invalid number for` | eine Zahl |
| `bounds x2` | `Invalid number for` | eine Zahl |
| `bounds y2` | `Invalid number for` | eine Zahl |
| `diagonal_norm` | `Invalid boolean for` | `true` oder `false` |
| `friction` | `Invalid number for` | eine Zahl |
| `auto_flip` | `Invalid boolean for` | `true` oder `false` |
| `gravity` | `Invalid number for` | eine Zahl |
| `jump_force` | `Invalid number for` | eine Zahl |
| `ground_y` | `Invalid number for` | eine Zahl |
| `move_path x1` | `Invalid number for` | eine Zahl |
| `move_path y1` | `Invalid number for` | eine Zahl |
| `move_path x2` | `Invalid number for` | eine Zahl |
| `move_path y2` | `Invalid number for` | eine Zahl |
| `move_path x3` | `Invalid number for` | eine Zahl |
| `move_path y3` | `Invalid number for` | eine Zahl |
| `rotate degrees` | `Invalid number for` | eine Zahl |
| `scale xzoom` | `Invalid number for` | eine Zahl |
| `scale yzoom` | `Invalid number for` | eine Zahl |
| `hitbox circle radius` | `Invalid number for` | eine Zahl |
| `hitbox rect width` | `Invalid number for` | eine Zahl |
| `hitbox rect height` | `Invalid number for` | eine Zahl |
| `camera clamp x1` | `Invalid number for` | eine Zahl |
| `camera clamp y1` | `Invalid number for` | eine Zahl |
| `camera clamp x2` | `Invalid number for` | eine Zahl |
| `camera clamp y2` | `Invalid number for` | eine Zahl |
| `camera smooth` | `Invalid number for` | eine Zahl |
| `patrol x1` | `Invalid number for` | eine Zahl |
| `patrol y1` | `Invalid number for` | eine Zahl |
| `patrol x2` | `Invalid number for` | eine Zahl |
| `patrol y2` | `Invalid number for` | eine Zahl |
| `patrol speed` | `Invalid number for` | eine Zahl |
| `patrol loop` | `Invalid boolean for` | `true` oder `false` |
| `follow speed` | `Invalid number for` | eine Zahl |
| `stop_radius` | `Invalid number for` | eine Zahl |
| `resume_radius` | `Invalid number for` | eine Zahl |
| `after delay` | `Invalid number for` | eine Zahl |
| `on_interact distance` | `Invalid number for` | eine Zahl |
| `wall x` | `Invalid number for` | eine Zahl |
| `wall y` | `Invalid number for` | eine Zahl |
| `wall w` | `Invalid number for` | eine Zahl |
| `wall h` | `Invalid number for` | eine Zahl |
| `collider box list` | `Expected script line in` | eine normale Zeile ohne Java-Block |
| `box x` | `Invalid number for` | eine Zahl |
| `box y` | `Invalid number for` | eine Zahl |
| `box w` | `Invalid number for` | eine Zahl |
| `box h` | `Invalid number for` | eine Zahl |
| `shake amp` | `Invalid number for` | eine Zahl |
| `shake dur` | `Invalid number for` | eine Zahl |
| `knockback vx` | `Invalid number for` | eine Zahl |
| `knockback vy` | `Invalid number for` | eine Zahl |
| `knockback invuln` | `Invalid number for` | eine Zahl |
| `climb_zone x` | `Invalid number for` | eine Zahl |
| `climb_zone y` | `Invalid number for` | eine Zahl |
| `climb_zone w` | `Invalid number for` | eine Zahl |
| `climb_zone h` | `Invalid number for` | eine Zahl |
| `moving_platform x1` | `Invalid number for` | eine Zahl |
| `moving_platform y1` | `Invalid number for` | eine Zahl |
| `moving_platform x2` | `Invalid number for` | eine Zahl |
| `moving_platform y2` | `Invalid number for` | eine Zahl |
| `moving_platform speed` | `Invalid number for` | eine Zahl |
| `attract radius` | `Invalid number for` | eine Zahl |
| `attract speed` | `Invalid number for` | eine Zahl |
| `spawn x` | `Invalid number for` | eine Zahl |
| `spawn y` | `Invalid number for` | eine Zahl |
| `random branch` | `Expected script line in` | eine normale Zeile ohne Java-Block |
| `random weight` | `Invalid number for` | eine Zahl |
| `set block` | `Expected script line in` | eine normale Zeile ohne Java-Block |
| `time_scale` | `Invalid number for` | eine Zahl |
| `attach offsetX` | `Invalid number for` | eine Zahl |
| `attach offsetY` | `Invalid number for` | eine Zahl |
| `ysort` | `Invalid boolean for` | `true` oder `false` |
| `point_click_init speed` | `Invalid number for` | eine Zahl |
| `surface_friction x` | `Invalid number for` | eine Zahl |
| `surface_friction y` | `Invalid number for` | eine Zahl |
| `surface_friction w` | `Invalid number for` | eine Zahl |
| `surface_friction h` | `Invalid number for` | eine Zahl |
| `surface_friction factor` | `Invalid number for` | eine Zahl |
| `impulse vx` | `Invalid number for` | eine Zahl |
| `impulse vy` | `Invalid number for` | eine Zahl |
| `object3d block` | `Expected script line in` | eine normale Zeile ohne Java-Block |
| `room3d block` | `Expected script line in` | eine normale Zeile ohne Java-Block |
| `wasd3d_init speed` | `Invalid number for` | eine Zahl |
| `wasd3d_init fov` | `Invalid number for` | eine Zahl |
| `material3d roughness` | `Invalid number for` | eine Zahl |
| `material3d metallic` | `Invalid number for` | eine Zahl |
| `trigger_zone x` | `Invalid number for` | eine Zahl |
| `trigger_zone y` | `Invalid number for` | eine Zahl |
| `trigger_zone width` | `Invalid number for` | eine Zahl |
| `trigger_zone height` | `Invalid number for` | eine Zahl |
| `match body` | `Expected script line in` | eine normale Zeile ohne Java-Block |
| `pause` | `Invalid number for` | eine Zahl |
| `input length` | `Invalid integer for` | eine ganze Zahl |
| `menu body` | `Expected script line in` | eine normale Zeile ohne Java-Block |
| `menu timeout` | `Invalid number for` | eine Zahl |

## Audio-DSL

Betrifft `music_graph`, `dsp_bus`, `dsp_node` und `audio_zone`.

| Meldung | Ursache | Korrektur |
| :--- | :--- | :--- |
| `Unexpected token <Tokentyp>` | An dieser Stelle steht keine normale Zeile. Meist ist die Einrückung falsch. | Prüfe die Einrückung des Blocks. |
| `Unterminated audio DSL block` | Der Block endet nicht. | Prüfe die Einrückung bis zum Dateiende. |
| `Unknown audio DSL declaration '<Schlüsselwort>'` | Das Schlüsselwort beginnt keine Audio-Deklaration. | Nutze `music_graph`, `dsp_bus`, `dsp_node` oder `audio_zone`. |
| `Expected audio DSL line, got <Tokentyp>` | An dieser Stelle steht keine normale Zeile. Meist ist die Einrückung falsch. | Prüfe die Einrückung des Blocks. |
| `Native Java blocks are not allowed inside audio DSL declarations` | In der Audio-Deklaration steht ein Java-Block. | Verschiebe ihn in ein Label. |
| `Expected ':' at end of block header` | Unter der Zeile folgt ein Block, aber `:` fehlt. | Beende die Kopfzeile mit `:`. |
| `Block header ends with ':' but has no indented body` | Die Kopfzeile endet mit `:`, darunter folgt nichts. | Rücke Eigenschaften darunter ein oder lösche `:`. |
| `Expected 'music_graph NAME'` | Die Zeile passt nicht zur festgelegten Form: Ein Teil fehlt, ist zu viel oder steht an der falschen Stelle. | Schreibe die Zeile in der Form `music_graph NAME`. |
| `Expected 'state NAME'` | Die Zeile passt nicht zur festgelegten Form: Ein Teil fehlt, ist zu viel oder steht an der falschen Stelle. | Schreibe die Zeile in der Form `state NAME`. |
| `Duplicate music state '<Name>'` | Zwei Zustände im selben Graphen haben denselben Namen. | Benenne einen um. |
| `Expected 'stinger NAME [ASSET]'` | Die Zeile passt nicht zur festgelegten Form: Ein Teil fehlt, ist zu viel oder steht an der falschen Stelle. | Schreibe die Zeile in der Form `stinger NAME [ASSET]`. |
| `Duplicate stinger '<Name>'` | Zwei Stinger im selben Graphen haben denselben Namen. | Benenne einen um. |
| `Transition references unknown state '<Zustand>'` | Der Ausgangszustand des Übergangs ist nicht deklariert. | Ergänze `state <Name>` oder nutze `*` für jeden Zustand. |
| `Transition references unknown stinger <Werte>` | Der Übergang nennt keinen oder einen unbekannten Stinger. | Nenne genau einen Stinger aus demselben Graphen. |
| `Expected 'transition FROM -> TO [on TRIGGER]'` | Die Zeile passt nicht zur festgelegten Form: Ein Teil fehlt, ist zu viel oder steht an der falschen Stelle. | Schreibe die Zeile in der Form `transition FROM -> TO [on TRIGGER]`. |
| `Expected 'dsp_bus NAME [-> PARENT]'` | Die Zeile passt nicht zur festgelegten Form: Ein Teil fehlt, ist zu viel oder steht an der falschen Stelle. | Schreibe die Zeile in der Form `dsp_bus NAME [-> PARENT]`. |
| `dsp_bus '<Bus>' cannot route into itself` | Der Bus ist sein eigenes Ziel. | Nenne einen anderen Bus oder lösche den Teil ab `->`. |
| `Duplicate dsp_node '<Name>' in bus '<Bus>'` | Zwei Knoten im selben Bus haben denselben Namen. | Benenne einen um. |
| `Expected 'dsp_node KIND NAME'` | Die Zeile passt nicht zur festgelegten Form: Ein Teil fehlt, ist zu viel oder steht an der falschen Stelle. | Schreibe die Zeile in der Form `dsp_node KIND NAME`. |
| `Expected 'audio_zone NAME'` | Die Zeile passt nicht zur festgelegten Form: Ein Teil fehlt, ist zu viel oder steht an der falschen Stelle. | Schreibe die Zeile in der Form `audio_zone NAME`. |
| `Expected '<Schlüsselwort>'` | Die Zeile beginnt nicht mit dem Schlüsselwort des Blocks. | Beginne die Zeile mit dem genannten Wort. |
| `Unexpected ':' inside header` | In der Kopfzeile steht ein Doppelpunkt in der Mitte. | Setze `:` nur ans Zeilenende. |
| `Property '<Text>' must not have an indented body` | Unter einer Eigenschaft folgt ein eingerückter Block. | Rücke die Zeilen darunter aus. |
| `'<Schlüssel>' is not allowed here` | Das Schlüsselwort ist an dieser Stelle keine Eigenschaft. | Verschiebe die Deklaration auf die richtige Ebene. |
| `Expected property key, got '<Schlüssel>'` | Die Zeile beginnt mit einem Text oder Zeichen statt mit einem Namen. | Schreibe `eigenschaft wert`. |
| `Unexpected ':' in property '<Schlüssel>'` | In der Eigenschaft steht `:`. | Trenne Name und Wert mit einem Leerzeichen. |
| `Zyklus in den DSP-Verbindungen: <Kette>` | Signalwege im Bus oder zwischen Bussen bilden einen Kreis. Lint-Code `AUDIO_GRAPH_CYCLE`. | Entferne eine der gezeigten Verbindungen. |
| `Musik-Zustand '<Name>' in '<Graph>' ist vom Startzustand '<Zustand>' aus nicht erreichbar` | Kein Übergang führt vom Startzustand zu diesem Zustand. Lint-Code `UNREACHABLE_MUSIC_STATE`. | Ergänze einen Übergang oder lösche den Zustand. |
| `Stinger-Datei '<Pfad>' fehlt` | Die Audiodatei des Stingers gibt es nicht. Lint-Code `MISSING_STEM_FILE`. | Lege die Datei an oder korrigiere den Pfad. |
| `Stem-Datei '<Pfad>' in Zustand '<Name>' fehlt` | Die Audiodatei eines Zustands gibt es nicht. Lint-Code `MISSING_STEM_FILE`. | Lege die Datei an oder korrigiere den Pfad. |
| `Stem '<Pfad>' hat <Zahl> Hz, '<Pfad>' aber <Zahl> Hz` | Zwei Stems im Graphen haben verschiedene Abtastraten. Lint-Code `STEM_SAMPLE_RATE_MISMATCH`. | Exportiere alle mit derselben Rate. |
| `Stem '<Pfad>' ist <Zahl> s lang, '<Pfad>' aber <Zahl> s (Zustand '<Name>')` | Zwei Stems eines Zustands sind verschieden lang. Lint-Code `STEM_DURATION_MISMATCH`. | Schneide sie auf dieselbe Länge. |

## Input-DSL

Betrifft `input_set`, `combo` und `trigger_profile`. Meldungen mit einem Code `KGY-INP` findet auch der Linter.

| Meldung | Ursache | Korrektur |
| :--- | :--- | :--- |
| `Unexpected token <Tokentyp>` | An dieser Stelle steht keine normale Zeile. Meist ist die Einrückung falsch. | Prüfe die Einrückung des Blocks. |
| `Empty input DSL declaration` | Die Deklaration hat keinen Inhalt. | Beginne mit `input_set`, `combo` oder `trigger_profile`. |
| `Unknown input DSL declaration '<Schlüsselwort>'` | Das Schlüsselwort beginnt keine Eingabe-Deklaration. | Nutze `input_set`, `combo` oder `trigger_profile`. |
| `Duplicate input_set '<Name>'` | Zwei `input_set` haben denselben Namen. Code `KGY-INP-102`. | Benenne einen um. |
| `Duplicate combo '<Name>'` | Zwei `combo` haben denselben Namen. Code `KGY-INP-102`. | Benenne eine um. |
| `Duplicate trigger_profile '<Name>'` | Zwei `trigger_profile` haben denselben Namen. Code `KGY-INP-102`. | Benenne eines um. |
| `Action layer '<Name>' references undefined parent input_set '<Name>'` | Das Eltern-Set hinter `extends` gibt es nicht. Code `KGY-INP-104`. | Deklariere es oder korrigiere den Namen. |
| `Combo '<Name>' requires positive window_ms, got <Zahl>` | Das Zeitfenster ist 0 oder negativ. Code `KGY-INP-101`. | Setze `window_ms` auf eine Zahl größer als 0. |
| `Combo '<Name>' requires at least 2 actions in sequence` | Die Folge hat weniger als zwei Aktionen. Code `KGY-INP-101`. | Nenne mindestens zwei Aktionen bei `sequence`. |
| `Combo '<Name>' references undefined action '<Aktion>'` | Die Folge nennt eine Aktion, die kein `input_set` und keine `combo` anlegt. Code `KGY-INP-104`. | Deklariere die Aktion oder korrigiere den Namen. |
| `Circular action layer inheritance detected: <Kette>` | Sets erben im Kreis voneinander. Code `KGY-INP-104`. | Entferne ein `extends` aus der gezeigten Kette. |
| `Duplicate action '<Aktion>' in input_set '<Name>'` | Dieselbe Aktion steht zweimal im Set. Code `KGY-INP-102`. | Fasse alle Tasten in einer Zeile zusammen. |
| `Action '<Aktion>' has no bound controls` | Die Aktion hat keine Taste. Code `KGY-INP-101`. | Ergänze mindestens eine Taste. |
| `Invalid control ID '<Taste>' for action '<Aktion>'` | Die Tastenkennung ist ungültig. Code `KGY-INP-101`. | Nutze `key:`, `mouse:`, `pad:`, `axis:`, `axis+:` oder `axis-:` mit einer Zahl ab 0, zum Beispiel `key:87`. |
| `Analog action '<Aktion>' cannot bind digital control '<Taste>'` | Eine analoge Aktion nutzt eine Taste, die nur an oder aus kennt. Code `KGY-INP-101`. | Nutze `axis:<Zahl>` oder mache die Aktion digital. |
| `Digital action '<Aktion>' cannot bind continuous axis '<Taste>' (use axis+:/axis-: or analog)` | Eine digitale Aktion nutzt eine ganze Achse. Code `KGY-INP-101`. | Nutze `axis+:<Zahl>` oder `axis-:<Zahl>` oder mache die Aktion analog. |
| `Control '<Taste>' in input_set '<Name>' is bound to both '<Aktion>' and '<Aktion>'` | Dieselbe Taste löst zwei Aktionen aus. Nur eine Warnung, Code `KGY-INP-103`. | Belege eine Aktion mit einer anderen Taste, falls das nicht gewollt ist. |
| `Trigger profile '<Name>' references undefined action '<Aktion>'` | Das Profil nennt eine unbekannte Aktion. Code `KGY-INP-104`. | Deklariere die Aktion oder korrigiere den Namen. |
| `Trigger profile '<Name>' has invalid trigger '<Trigger>'` | Der Trigger ist weder `L2` noch `R2`. Code `KGY-INP-101`. | Nutze `L2` oder `R2`. |
| `Trigger profile '<Name>' has invalid mode or out-of-range parameters` | Modus oder Zahlen des Profils sind ungültig. Code `KGY-INP-101`. | Prüfe `mode`, `start_zone`, `end_zone`, `force`, `end_force`, `amplitude` und `frequency`. |
| `Expected input_set <Name> [extends <Parent>]:` | Der Name des Sets fehlt. | Schreibe `input_set <Name>:` oder `input_set <Name> extends <Parent>:`. |
| `Invalid input_set header: <Zeile>` | Die Kopfzeile hat zu viele oder falsche Wörter. | Schreibe `input_set <Name>:` oder `input_set <Name> extends <Parent>:`. |
| `Invalid integer for 'priority': <Text>` | Der Wert ist keine ganze Zahl. | Trage eine ganze Zahl ein. |
| `Invalid boolean for 'blocking': <Text>` | Der Wert ist kein Wahrheitswert. | Trage `true` oder `false` ein. |
| `Unknown input_set property '<Schlüssel>'` | Die Eigenschaft gibt es im Set nicht. | Nutze `parent`, `extends`, `priority`, `consumes`, `consumes_input`, `blocking`, `action`, `analog` oder `digital`. |
| `Expected action <name> = <control...>` | Die Aktion hat keinen Namen oder keine Taste. | Schreibe zum Beispiel `action jump = key:32`. |
| `Expected action type after ':'` | Hinter dem `:` der Aktion fehlt der Typ. | Schreibe `analog` oder `digital`. |
| `Unknown action value type '<Klasse>'` | Der Typ der Aktion ist unbekannt. | Nutze `analog` oder `digital`. |
| `Action '<Aktion>' requires at least one control binding` | Hinter `=` steht keine Taste. | Ergänze mindestens eine Taste. |
| `Expected combo <Name>:` | Die Kopfzeile hat nicht genau einen Namen. | Schreibe `combo <Name>:`. |
| `Unknown combo property '<Schlüssel>'` | Die Eigenschaft gibt es in `combo` nicht. | Nutze `sequence`, `steps`, `window_ms`, `window`, `triggers` oder `result`. |
| `Expected trigger_profile <Name>:` | Die Kopfzeile hat nicht genau einen Namen. | Schreibe `trigger_profile <Name>:`. |
| `Unknown trigger_profile property '<Schlüssel>'` | Die Eigenschaft gibt es im Profil nicht. | Nutze `trigger`, `mode`, `start_zone`, `end_zone`, `force`, `end_force`, `amplitude`, `frequency` oder `action`. |
| `Expected input DSL line, got <Tokentyp>` | An dieser Stelle steht keine normale Zeile. Meist ist die Einrückung falsch. | Prüfe die Einrückung des Blocks. |
| `Native Java blocks are not allowed inside input DSL declarations` | In der Eingabe-Deklaration steht ein Java-Block. | Verschiebe ihn in ein Label. |
| `Unterminated input DSL block` | Der Block endet nicht sauber. | Prüfe die Einrückung bis zum Dateiende. |
| `Missing DEDENT in input DSL block` | Der Block endet nicht sauber. | Prüfe die Einrückung bis zum Dateiende. |
| `Unterminated string literal at column <Spalte>` | Eine Zeichenkette hat kein schließendes `"`. | Ergänze es. |
| `Missing argument for '<Eigenschaft>'` | Hinter der Eigenschaft fehlt der Wert. | Ergänze den Wert. |
| `Invalid integer for '<Feld>': <Text>` | Der Wert ist keine ganze Zahl. | Trage eine ganze Zahl ein. |
| `Invalid boolean for '<Feld>': <Text>` | Der Wert ist kein Wahrheitswert. | Trage `true` oder `false` ein. |

## Physik-DSL

Betrifft `body` und die Annotationen darüber.

| Meldung | Ursache | Korrektur |
| :--- | :--- | :--- |
| `Annotation ohne nachfolgende 'body'-Deklaration` | Eine Annotation steht allein. | Schreibe direkt darunter `body <Name>`. |
| `Unerwarteter Text nach der body-Deklaration: <Text>` | Nach `body <Name>` folgt noch Text. | Lösche den Text. |
| `Erwartet 'body <Name>', gefunden: '<Text>'` | Der Name fehlt oder enthält verbotene Zeichen. | Schreibe `body <Name>` mit Buchstaben, Ziffern und `_`. |
| `Unerwartete Zeile in Physik-Deklaration: <Text>` | Zwischen den Annotationen steht eine fremde Zeile. | Lösche oder verschiebe sie. |
| `Physik-Deklaration ohne 'body <Name>'` | Die Deklaration hat Annotationen, aber keinen Körper. | Ergänze `body <Name>`. |
| `Ungültige Annotation: <Text>` | Die Annotation hat keine gültige Form. | Schreibe `@Name` oder `@Name(schlüssel=wert)`. |
| `Unbekannte Annotation '@<Name>' (erlaubt: [BoxCollider, CapsuleCollider, Rigidbody, SphereCollider, Trigger])` | Die Annotation gibt es nicht. | Nutze eine aus der Liste in der Meldung. |
| `Erwartet 'name=wert' in @<Name>: <Teil>` | Ein Argument hat kein `=`. | Schreibe `schlüssel=wert`. |
| `Unbekanntes Argument '<Schlüssel>' für @<Name> (erlaubt: <erlaubte Werte>)` | Das Argument gibt es bei dieser Annotation nicht. | Nutze eines aus der Liste in der Meldung. |
| `Argument '<Schlüssel>' doppelt in @<Name>` | Dasselbe Argument steht zweimal in der Annotation. | Lösche eines davon. |
| `Ungültige Zahl in Liste: '<Wert>'` | Ein Eintrag der Liste ist keine Zahl. | Schreibe Zahlen, getrennt mit Kommas. |
| `Ungültiger Wert: '<Text>'` | Der Wert ist weder Zahl noch Liste noch Wahrheitswert. | Korrigiere den Wert. |
| `Annotation '@<Name>' doppelt` | Dieselbe Annotation steht zweimal am Körper. | Lösche eine davon. |
| `@BoxCollider benötigt size=[x,y,z]` | Bei `@BoxCollider` fehlt die Größe. | Schreibe `@BoxCollider(size=[1, 1, 1])`. |
| `@BoxCollider size muss drei positive Zahlen enthalten` | Die Größe hat nicht drei positive Zahlen. | Gib Breite, Höhe und Tiefe größer als 0 an. |
| `@CapsuleCollider height muss mindestens 2 * radius betragen` | Die Kapsel ist niedriger als zwei Radien. | Vergrößere `height` oder verkleinere `radius`. |
| `body '<Name>' benötigt einen Collider (@BoxCollider, @SphereCollider oder @CapsuleCollider)` | Der Körper hat keine Form für Kollisionen. | Ergänze `@BoxCollider`, `@SphereCollider` oder `@CapsuleCollider`. |
| `body '<Name>' darf nur einen Collider besitzen` | Der Körper hat mehrere Formen. | Lasse nur einen Collider stehen. |
| `@<Name> <Schlüssel> hat den falschen Typ` | Der Wert hat den falschen Typ. | `ccd` verlangt `true` oder `false`, die anderen Argumente verlangen Zahlen. |
| `@<Name> benötigt <Schlüssel>=<Zahl>` | Eine Pflichtangabe fehlt. | Ergänze das genannte Argument mit einer Zahl. |
| `@<Name> <Schlüssel> muss eine positive Zahl sein` | Der Wert ist 0, negativ oder keine Zahl. | Nutze eine Zahl größer als 0. |
| `@<Name> <Schlüssel> muss eine nicht negative Zahl sein` | Der Wert ist negativ oder keine Zahl. | Nutze 0 oder eine positive Zahl. |

## Tilemap-DSL

Betrifft `tilemap` und die Annotationen darüber.

| Meldung | Ursache | Korrektur |
| :--- | :--- | :--- |
| `Annotation ohne nachfolgende 'tilemap'-Deklaration` | Annotationen stehen ohne Tilemap. | Schreibe darunter `tilemap <Name>`. |
| `Unerwarteter Text nach der tilemap-Deklaration` | Nach `tilemap <Name>` folgt noch Text. | Lösche den Text. |
| `Ungültige Annotation: <Text>` | Die Annotation hat keine gültige Form. | Schreibe `@tilemap`, `@layer` oder `@autotile` mit `schlüssel=wert` in runden Klammern. |
| `@tilemap doppelt` | `@tilemap` steht zweimal. | Lösche eine der beiden Zeilen. |
| `Ungültiger Ebenenname: <Ebene>` | Der Name der Ebene enthält verbotene Zeichen. | Nutze Buchstaben, Ziffern und `_`. |
| `Ebene '<Ebene>' doppelt` | Zwei Ebenen haben denselben Namen. | Benenne eine um. |
| `parallax muss >= 0 sein` | `parallax` ist negativ. | Nutze 0 oder eine positive Zahl. |
| `after muss ein String sein` | `after` ist kein Text. | Setze den Namen der Ebene in Anführungszeichen. |
| `Unbekannte Auto-Tile-Regel '<Regel>' (erlaubt: [blob47, wang-corner, wang-edge])` | Die Regel für automatische Kacheln gibt es nicht. | Nutze `blob47`, `wang-edge` oder `wang-corner`. |
| `Erwartet 'tilemap <Name>', gefunden: '<Text>'` | Der Name fehlt oder ist ungültig. | Schreibe `tilemap <Name>`. |
| `Unerwartete Zeile in Tilemap-Deklaration: <Text>` | Zwischen den Annotationen steht eine fremde Zeile. | Lösche oder verschiebe sie. |
| `Tilemap-Deklaration ohne 'tilemap <Name>'` | Es gibt Annotationen, aber keine Zeile `tilemap <Name>`. | Ergänze sie. |
| `tilemap '<Name>' benötigt @tilemap(...)` | Die Grunddaten der Tilemap fehlen. | Ergänze `@tilemap` mit den Grunddaten über der Zeile. |
| `tilemap '<Name>' benötigt mindestens ein @layer` | Die Tilemap hat keine Ebene. | Ergänze mindestens eine Zeile mit `@layer`. |
| `Missing atlas reference for layer '<Name>' of tilemap '<Name>'` | Weder Ebene noch Tilemap nennt ein Atlas-Bild. Code `WLD-104`. | Ergänze `atlas=` mit dem Bildpfad. |
| `@autotile references unknown layer '<Ebene>'` | `@autotile` nennt eine unbekannte Ebene. Code `WLD-105`. | Korrigiere den Namen bei `layer`. |
| `Layer '<Name>' depends on unknown layer '<Ebene>'` | `after` nennt eine unbekannte Ebene. Code `WLD-105`. | Korrigiere den Namen bei `after`. |
| `Cyclic layer dependency in tilemap '<Name>': <Kette>` | Ebenen hängen über `after` im Kreis voneinander ab. Code `WLD-104`. | Entferne ein `after` aus der Kette. |
| `cyclic layer dependency in tilemap <Name>` | Ebenen hängen über `after` im Kreis voneinander ab. Code `WLD-104`. | Entferne ein `after` aus der Kette. |
| `unknown layer <Name>` | Beim Sortieren fehlt eine Ebene. | Korrigiere den Namen bei `after`. |
| `Missing atlas reference '<Pfad>' in <Angabe>` | Die Bilddatei des Atlas gibt es nicht. Code `WLD-104`. | Lege die Datei an oder korrigiere den Pfad. |
| `Erwartet 'name=wert' in @<Annotation>: <Teil>` | Ein Argument hat kein `=`. | Schreibe `schlüssel=wert`. |
| `Unbekanntes Argument '<Schlüssel>' für @<Annotation> (erlaubt: <erlaubte Werte>)` | Das Argument gibt es bei dieser Annotation nicht. | Nutze eines aus der Liste in der Meldung. |
| `Argument '<Schlüssel>' doppelt in @<Annotation>` | Dasselbe Argument steht zweimal. | Lösche eines davon. |
| `Ungültiger Wert: '<Wert>'` | Der Wert ist weder Text noch Zahl. | Setze Text in Anführungszeichen. |
| `@<Annotation> benötigt <Schlüssel>="..."` | Eine Pflichtangabe fehlt oder ist leer. | Ergänze sie als Text in Anführungszeichen. |
| `<Schlüssel> muss ein nicht leerer String sein` | Der Text ist leer oder kein Text. | Trage einen Text in Anführungszeichen ein. |
| `<Schlüssel> muss eine Zahl sein` | Der Wert ist keine Zahl. | Trage eine Zahl ein. |
| `@tilemap benötigt <Schlüssel>=<Ganzzahl>` | Eine Pflichtzahl fehlt. | Ergänze die genannte Angabe. |
| `<Schlüssel> muss eine positive Ganzzahl sein` | Der Wert ist keine ganze Zahl zwischen 1 und 1048576. | Trage eine ganze Zahl in diesem Bereich ein. |

## 3D-DSL

Betrifft 3D-Anweisungen und die Schalter `world3d.` im Block `config:`.

| Meldung | Ursache | Korrektur |
| :--- | :--- | :--- |
| `Expected 'spawn3d [<id>] <object> at <x> <y> <z>'` | Die Zeile passt nicht zur festgelegten Form: Ein Teil fehlt, ist zu viel oder steht an der falschen Stelle. | Schreibe die Zeile in der Form `spawn3d [<id>] <object> at <x> <y> <z>`. |
| `Expected 'despawn3d <id>'` | Die Zeile passt nicht zur festgelegten Form: Ein Teil fehlt, ist zu viel oder steht an der falschen Stelle. | Schreibe die Zeile in der Form `despawn3d <id>`. |
| `Expected 'set3d <id> position\|rotation\|scale\|color\|visible\|animation <values> [duration <s>]'` | Die Zeile passt nicht zur festgelegten Form. | Schreibe `set3d <id> position <x> <y> <z>`. Statt `position` gehen `rotation`, `scale`, `color`, `visible` und `animation`. Danach ist `duration <s>` möglich. |
| `'set3d ... <Eigenschaft>' expects <Soll> value(s)` | Die Eigenschaft hat zu viele oder zu wenige Werte. | Gib genau so viele Werte an, wie die Meldung nennt. |
| `'set3d ... <Eigenschaft>' has no duration` | Diese Eigenschaft wechselt sofort und hat keine Dauer. | Lösche `duration`. |
| `Expected 'camera3d <move\|look_at> <x> <y> <z> [duration <s>]'` | Die Zeile passt nicht zur festgelegten Form. | Schreibe `camera3d move <x> <y> <z>` oder `camera3d look_at <x> <y> <z>`, danach bei Bedarf `duration <s>`. |
| `Unknown camera3d mode '<Wert>', expected 'move' or 'look_at'` | Der Modus ist unbekannt. | Nutze `move` oder `look_at`. |
| `Expected 'fog3d <color> [density <d>] [falloff <f>]'` | Die Zeile passt nicht zur festgelegten Form: Ein Teil fehlt, ist zu viel oder steht an der falschen Stelle. | Schreibe die Zeile in der Form `fog3d <color> [density <d>] [falloff <f>]`. |
| `Unknown option in 'fog3d': <Option>` | Die Option gibt es bei `fog3d` nicht, oder sie steht an der falschen Stelle. | Nutze nur diese Optionen: `density`, `falloff`. |
| `Expected 'light3d <id> at <x> <y> <z> [color <c>] [strength <s>] [range <r>]' or 'light3d <id> off'` | Die Zeile passt nicht zur festgelegten Form: Ein Teil fehlt, ist zu viel oder steht an der falschen Stelle. | Schreibe die Zeile in der Form `light3d <id> at <x> <y> <z> [color <c>] [strength <s>] [range <r>]` oder `light3d <id> off`. |
| `Unknown option in 'light3d': <Option>` | Die Option gibt es bei `light3d` nicht, oder sie steht an der falschen Stelle. | Nutze nur diese Optionen: `color`, `strength`, `range`. |
| `'sun3d <Schlüssel>' expects <Anzahl> value(s)` | Die Option hat zu wenige Werte. | `direction` braucht drei Zahlen, alle anderen Optionen brauchen einen Wert. |
| `Unknown option in 'sun3d': <Schlüssel>` | Die Option gibt es bei `sun3d` nicht, oder sie steht an der falschen Stelle. | Nutze nur diese Optionen: `direction`, `color`, `strength`, `shadows`, `ambient`. |
| `Expected 'sun3d [direction <x> <y> <z>] [color <c>] [strength <s>] [shadows on\|off] [ambient <c>]'` | `sun3d` hat keine Angabe. | Gib mindestens eine Option an, zum Beispiel `sun3d strength 1.2`. |
| `Expected 'sky3d [<color>] [texture "<image>"]'` | Die Zeile passt nicht zur festgelegten Form: Ein Teil fehlt, ist zu viel oder steht an der falschen Stelle. | Schreibe die Zeile in der Form `sky3d [<color>] [texture "<image>"]`. |
| `Expected 'bloom3d on\|off'` | Es fehlt `on` oder `off`. | Schreibe `bloom3d on` oder `bloom3d off`. |
| `Unexpected arguments after 'hide3d'` | `hide3d` hat keine Angaben. | Lösche den Rest der Zeile. |
| `Expected 'explore3d [first\|third\|off]'` | Die Angabe ist unbekannt. | Schreibe `explore3d`, `explore3d first`, `explore3d third` oder `explore3d off`. |
| `Expected 'zone3d <id> at <x> <y> <z> size <w> <h> <d> jump <label>' or 'zone3d <id> off'` | Die Zeile passt nicht zur festgelegten Form: Ein Teil fehlt, ist zu viel oder steht an der falschen Stelle. | Schreibe die Zeile in der Form `zone3d <id> at <x> <y> <z> size <w> <h> <d> jump <label>` oder `zone3d <id> off`. |
| `Expected 'on_click jump <label>'` | Bei `on_click` ist nur ein Sprung erlaubt. | Schreibe `on_click jump <label>`. |
| `Unknown property in 'object3d': <Schlüssel>` | Die Eigenschaft gibt es in `object3d` nicht. | Nutze `mesh`, `box`, `sphere`, `cylinder`, `plane`, `billboard`, `texture`, `color`, `repeat`, `scale`, `solid`, `dynamic`, `mass`, `animation` oder `on_click`. |
| `'object3d <Name>' has more than one shape` | Das Objekt hat zwei Formen. | Lasse nur eine Formzeile stehen. |
| `Expected 'floor <width> <depth> [texture "<image>"] [color "#rrggbb"]'` | Die Zeile passt nicht zur festgelegten Form: Ein Teil fehlt, ist zu viel oder steht an der falschen Stelle. | Schreibe die Zeile in der Form `floor <width> <depth> [texture "<image>"] [color "#rrggbb"]`. |
| `Unknown option in 'floor': <Option>` | Die Option gibt es bei `floor` nicht, oder sie steht an der falschen Stelle. | Nutze nur diese Optionen: `texture`, `color`. |
| `Expected exactly one value: <Zeile>` | Die Zeile braucht genau einen Wert. | Setze Text mit Leerzeichen in Anführungszeichen. |
| `'<Schlüssel>' expects <Anzahl> number(s)` | Die Zahl der Werte stimmt nicht. | Gib so viele Zahlen an, wie die Meldung nennt. |
| `Invalid number for <Stelle>: '<Text>'` | Der Wert ist keine gültige Zahl. | Trage eine Zahl mit Punkt als Dezimalzeichen ein. |
| `Expected true or false, got '<Text>'` | Der Wert ist kein Wahrheitswert. | Nutze `true` oder `false`. |
| `Expected on or off, got '<Text>'` | Der Wert ist kein Schalter. | Nutze `on` oder `off`. |
| `Expected colour '#rrggbb', got '<Farbe>'` | Die Farbe hat nicht die Form `#rrggbb`. | Schreibe sechs Hex-Ziffern, zum Beispiel `"#ffcc00"`. |
| `Unknown setting '<Schlüssel>'` | Im Block `config:` steht ein unbekannter Schlüssel mit `world3d.`. Lint-Code `INVALID_WORLD3D_SETTING`. | Nutze `camera`, `collision`, `physics`, `flow`, `touch`, `speed`, `distance` oder `mouselock` hinter `world3d.`. |
| `Setting 'world3d.<Schlüssel>' expects <erlaubte Werte>, got '<Wert>'` | Der Wert steht nicht in der Liste der erlaubten Werte. Lint-Code `INVALID_WORLD3D_SETTING`. | Nutze einen Wert aus der Meldung. |
| `Setting 'world3d.<Schlüssel>' expects a number in (0, 100], got '<Wert>'` | Der Wert ist keine Zahl größer als 0 und höchstens 100. Lint-Code `INVALID_WORLD3D_SETTING`. | Trage eine Zahl in diesem Bereich ein. |

## UI-Bindungen und Responsive-Abfragen

Der Linter meldet diese Texte als `VJ-UI-101` ([VJ0044](diagnostics-and-lints.md#vj0044-ungültige-ui-bindung)) und `VJ-UI-102` ([VJ0045](diagnostics-and-lints.md#vj0045-ungültige-responsive-abfrage)).

| Meldung | Ursache | Korrektur |
| :--- | :--- | :--- |
| `Eigenschaft '<Schlüssel>' von '<Widget>' unterstützt keine Bindung` | Diese Eigenschaft lässt sich nicht an eine Variable binden. | Nutze einen festen Wert oder eine andere Eigenschaft. |
| `Typfehler: '<Schlüssel>' von '<Widget>' erwartet <Soll>, erhalten <Ist>` | Der Ausdruck liefert einen anderen Typ, als die Eigenschaft braucht. | Ändere den Ausdruck oder den Startwert der Variable. |
| `twoWay verlangt genau einen $pfad: <Ausdruck>` | `twoWay` enthält einen Ausdruck statt eines einzelnen Pfads. | Schreibe `twoWay($name)`. |
| `twoWay ist nur für 'value' von Eingabe-Widgets erlaubt, nicht '<Schlüssel>' von '<Widget>'` | `twoWay` steht an einer Eigenschaft ohne Eingabe. | Nutze es nur bei `value` von `slider`, `input`, `checkbox`, `toggleswitch` oder `selectbox`. |
| `Keine Bindungs-Direktive: <Text>` | Der Text ist keine Bindung. | Nutze `bind`, `twoWay` oder `expr` mit runden Klammern. |
| `Schließende Klammer fehlt: <Text>` | Eine Klammer ist offen. | Ergänze `)`. |
| `Unbekannter StateStore-Pfad '$<Pfad>'` | Die Variable gibt es nicht. | Lege sie mit `default` an oder korrigiere den Namen. |
| `Typfehler: '<Operator>' erwartet <Soll>, erhalten <Ist>` | Ein Operator bekommt den falschen Typ. | Nutze Werte vom verlangten Typ. |
| `Typfehler: '<Operator>' vergleicht <Wert> mit <Wert>` | Es werden Werte verschiedener Typen verglichen. | Vergleiche nur Werte desselben Typs. |
| `Typfehler: '?:' mischt <Wert> und <Wert>` | Beide Seiten von `? :` haben verschiedene Typen. | Gib auf beiden Seiten denselben Typ zurück. |
| `Ausdruck zu tief verschachtelt: <Text>` | Der Ausdruck hat zu viele Klammern ineinander. | Vereinfache ihn oder berechne einen Teil vorher. |
| `':' erwartet in: <Text>` | Bei `? :` fehlt der Teil nach dem Doppelpunkt. | Ergänze `: wert`. |
| `Unerwartetes Ende: <Text>` | Der Ausdruck endet zu früh. | Ergänze den fehlenden Wert. |
| `')' erwartet in: <Text>` | Eine Klammer ist offen. | Ergänze `)`. |
| `Offene Zeichenkette: <Text>` | Eine Zeichenkette ist nicht geschlossen. | Ergänze das Anführungszeichen. |
| `Pfad erwartet in: <Text>` | Hinter `$` fehlt der Name. | Schreibe `$name`. |
| `Unbekanntes Symbol '<Wort>' in: <Text>` | Ein Wort ohne `$` ist unbekannt. | Stelle Variablen `$` voran. Setze Text in Anführungszeichen. |
| `Unerwarteter Rest '<Rest>' in: <Text>` | Hinter dem Ausdruck steht noch Text. | Lösche ihn oder ergänze einen Operator. |
| `Eigenschaft nicht responsiv: <Schlüssel>` | Diese Eigenschaft lässt sich nicht pro Bildschirm ändern. | Nutze eine erlaubte Eigenschaft, siehe [Styling](ui/styling-and-css-support.md). |
| `Ungültige Bedingung: <condition>` | Die Bedingung hat keine gültige Form. | Schreibe `(merkmal: wert)` und verbinde mehrere mit `and`. |
| `orientation: portrait\|landscape\|square, nicht <Wert>` | Die Ausrichtung ist unbekannt. | Nutze `portrait`, `landscape` oder `square`. |
| `Unbekanntes Merkmal '<Name>' in <condition>` | Das Merkmal ist unbekannt. | Nutze `orientation`, `aspect`, `min-aspect`, `max-aspect`, `min-width`, `max-width`, `min-height` oder `max-height`. |
| `Ungültiges Seitenverhältnis: <Wert>` | Das Seitenverhältnis ist ungültig. | Schreibe es zum Beispiel als `16/9`. |
| `Ungültige Länge: <Wert>` | Die Länge ist ungültig. | Trage eine Zahl ein, bei Bedarf mit `px`. |
| `Regelschlüssel ohne Eigenschaft: <Schlüssel>` | In einer Regel fehlt der Name der Eigenschaft. | Rücke unter die Abfrage `eigenschaft wert` ein. |

## Texte: ICU-Nachrichten, Pluralregeln und Dialog-Auszeichnung

| Meldung | Ursache | Korrektur |
| :--- | :--- | :--- |
| `Argument fehlt: <Schlüssel>` | Beim Anzeigen fehlt der Wert für ein Argument. | Setze die Variable, bevor der Text erscheint. |
| `Argument <Schlüssel> muss eine Zahl sein` | Das Argument braucht eine Zahl. | Weise der Variable eine Zahl zu. |
| `Argument <Schlüssel> muss ein Datum sein` | Das Argument braucht ein Datum. | Übergib einen Datumswert. |
| `Nicht unterstütztes Number-Skeleton-Token: <Token>` | Das Zahlenformat enthält ein unbekanntes Wort. | Lösche oder ersetze das genannte Wort. |
| `Unerwartetes '}'` | Es gibt mehr `}` als `{`. | Lösche die überzählige Klammer. |
| `<Schlüssel>: <Ursache>` | Ein Text im Projekt hat einen Syntaxfehler. Davor steht der Schlüssel des Textes. | Korrigiere den Text an der genannten Stelle. |
| `<Ursache> an Position <Position> in "<Ausdruck>"` | Rahmen für alle Syntaxfehler dieser Tabelle. Er nennt die Position im Text. | Korrigiere die Stelle. |
| `Bezeichner erwartet` | Nach `{` fehlt der Name des Arguments. | Schreibe `{name}`. |
| `'<Zeichen>' erwartet` | Es fehlt ein Zeichen, meist `}` oder `,`. | Ergänze es. |
| `Argument <Name> wird als <Typ> und <Typ> verwendet` | Dasselbe Argument wird mit zwei Typen genutzt. | Nutze überall denselben Typ. |
| `Unbekannter Datumsstil: <Stil>` | Der Stil des Datums ist unbekannt. | Nutze `short`, `medium`, `long` oder `full`. |
| `select ohne 'other'-Fall` | `select` hat keinen Fall für alle übrigen Werte. | Ergänze einen Fall `other`. |
| `Unbekannter Argumenttyp: <Typ>` | Der Typ hinter dem Komma ist unbekannt. | Nutze `number`, `date`, `time`, `plural`, `selectordinal` oder `select`. |
| `Unbekanntes Plural-Schlüsselwort: <Wort>` | Das Schlüsselwort ist keine Pluralform. | Nutze `zero`, `one`, `two`, `few`, `many`, `other` oder `=<Zahl>`. |
| `plural ohne 'other'-Fall` | `plural` hat keinen Fall für alle übrigen Zahlen. | Ergänze einen Fall `other`. |
| `Unbekannter Operand: <Text>` | Eine Pluralregel nutzt eine unbekannte Größe. Das betrifft nur die Regeldaten der Engine. | Installiere die Engine neu, falls die Meldung im Spiel erscheint. |
| `Keine CLDR-Pluralregeln für Sprache: <Sprache>` | Für diese Sprache gibt es keine Pluralregeln. | Prüfe das Sprachkürzel, zum Beispiel `de` oder `en`. |
| `Ungültige Relation: <Text>` | Eine Pluralregel ist fehlerhaft. Das betrifft nur die Regeldaten der Engine. | Installiere die Engine neu, falls die Meldung im Spiel erscheint. |
| `Unbekannter Operand in Relation: <Text>` | Eine Pluralregel nutzt eine unbekannte Größe. Das betrifft nur die Regeldaten der Engine. | Installiere die Engine neu, falls die Meldung im Spiel erscheint. |
| `Tag {<Tag>} wird nicht geschlossen (erwartet {/<Tag>})` | Ein Tag wird geöffnet, aber bis zum Textende nicht geschlossen. | Ergänze das schließende Tag, zum Beispiel `{/b}`. |
| `Interpolation [ wird nicht mit ] geschlossen` | `[` hat keine schließende Klammer. | Ergänze `]`. Schreibe eine echte Klammer als `[[`. |
| `Tag { wird nicht mit } geschlossen` | `{` hat keine schließende Klammer. | Ergänze `}`. Schreibe eine echte Klammer als `{{`. |
| `Leeres Tag {}` | Zwischen `{` und `}` steht nichts. | Lösche die Klammern oder trage ein Tag ein. |
| `Ungültiges Tag <Text>` | Das Tag hat keine gültige Form. | Schreibe `{name}` oder `{name=wert}`. |
| `Schließendes Tag {/<Tag>} ohne öffnendes Tag` | Ein Tag wird geschlossen, das nicht offen ist. | Lösche es oder ergänze das öffnende Tag. |
| `Tag {<Tag>} wird nicht geschlossen, bevor {/<Tag>} folgt` | Tags überkreuzen sich. | Schließe zuerst das zuletzt geöffnete Tag. |

## Kernsprache: Syntax

| Meldung | Ursache | Korrektur |
| :--- | :--- | :--- |
| `Mehrere 'module'-Deklarationen in einer Datei: <Name>, <Name>` | Die Datei hat zwei `module`-Zeilen. | Lasse nur eine stehen. Lege weitere Module in eigene Dateien. |
| `Unerwartetes Token auf Top-Level: <Tokentyp>` | Auf der obersten Ebene steht etwas, das keine Deklaration ist, oft durch falsche Einrückung. | Rücke die Zeile richtig ein oder lösche sie. |
| `'(' erwartet, gefunden '<Token>'` | An dieser Stelle verlangt die Syntax `(`. | Ergänze `(` vor dem genannten Token. |
| `')' erwartet, gefunden '<Token>'` | An dieser Stelle verlangt die Syntax `)`. | Ergänze `)` vor dem genannten Token. |
| `Unbekannte Annotation '@<Name>' (erlaubt: [async_iter, deprecated, hot, inline, pure, serializable, tailrec, trace])` | Die Annotation gibt es nicht. | Nutze eine aus der Liste in der Meldung. |
| `'@deprecated' erwartet einen String` | Der Hinweis bei `@deprecated` ist kein Text. | Schreibe zum Beispiel `@deprecated("Nutze neu()")`. |
| `Annotationen sind nur vor 'def' erlaubt` | Die Annotation steht vor etwas anderem als einer Funktion. | Verschiebe sie direkt über ein `def`. |
| `'pub' erwartet eine Deklaration` | Hinter `pub` folgt keine Deklaration. | Schreibe `pub def`, `pub let`, `pub record` oder eine andere Deklaration. |
| `Doppelte 'module'-Deklaration` | Die Datei hat zwei `module`-Zeilen. | Lasse nur eine stehen. Lege weitere Module in eigene Dateien. |
| `'import' erwartet, gefunden '<Token>'` | An dieser Stelle verlangt die Syntax `import`. | Ergänze `import` vor dem genannten Token. |
| `'=' erwartet, gefunden '<Token>'` | An dieser Stelle verlangt die Syntax `=`. | Ergänze `=` vor dem genannten Token. |
| `Unbekannte Kerndeklaration: '<Token>'` | Das Schlüsselwort beginnt keine Deklaration der Kernsprache. | Korrigiere das Schlüsselwort. |
| `Unbekanntes Derive-Trait oder Annotation: <Name> (erlaubt: [Debug, Eq, Hash, Json])` | `@derive` nennt ein unbekanntes Trait, oder die Annotation ist unbekannt. | Nutze `Debug`, `Eq`, `Hash` oder `Json`. |
| `']' erwartet, gefunden '<Token>'` | An dieser Stelle verlangt die Syntax `]`. | Ergänze `]` vor dem genannten Token. |
| `'def' erwartet, gefunden '<Token>'` | An dieser Stelle verlangt die Syntax `def`. | Ergänze `def` vor dem genannten Token. |
| `@async_iter erwartet 'async def' mit einem Parameter vom Typ Channel[T]` | Die Funktion passt nicht zu `@async_iter`. | Mache sie zu `async def` mit genau einem Parameter vom Typ `Channel[T]`. |
| `':' erwartet, gefunden '<Token>'` | An dieser Stelle verlangt die Syntax `:`. | Ergänze `:` vor dem genannten Token. |
| `'use' erwartet, gefunden '<Token>'` | An dieser Stelle verlangt die Syntax `use`. | Ergänze `use` vor dem genannten Token. |
| `'gen' benötigt '-> Elementtyp' und darf nicht 'async' sein` | Dem Generator fehlt der Elementtyp, oder er ist `async`. | Schreibe `-> Typ` und lösche `async`. |
| `'extend' erwartet, gefunden '<Token>'` | An dieser Stelle verlangt die Syntax `extend`. | Ergänze `extend` vor dem genannten Token. |
| `Methode in 'extend' benötigt einen Rumpf` | Eine Methode in `extend` hat nur eine Signatur. | Ergänze `:` und den Rumpf. |
| `'defmacro' erwartet, gefunden '<Token>'` | An dieser Stelle verlangt die Syntax `defmacro`. | Ergänze `defmacro` vor dem genannten Token. |
| `'quote:' erwartet` | Der Rumpf des Makros beginnt nicht mit `quote:`. | Schreibe `quote:` als erste Zeile des Makros. |
| `'quote' erwartet, gefunden '<Token>'` | An dieser Stelle verlangt die Syntax `quote`. | Ergänze `quote` vor dem genannten Token. |
| `Makro '<Name>' ist doppelt deklariert` | Zwei Makros haben denselben Namen. | Benenne eines um. |
| `Variadischer Parameter benötigt einen Elementtyp` | Dem Parameter für beliebig viele Argumente fehlt der Typ. | Schreibe den Elementtyp hinter `:`. |
| `Standardwert von '<Name>' muss eine Konstante sein` | Der Standardwert wird berechnet. | Nutze einen festen Wert wie Zahl, Text oder `true`. |
| `'enum' erwartet, gefunden '<Token>'` | An dieser Stelle verlangt die Syntax `enum`. | Ergänze `enum` vor dem genannten Token. |
| `Enum-Variante erwartet` | In `enum` steht keine Variante. | Schreibe pro Zeile einen Variantennamen, bei Bedarf mit Feldern. |
| `Enum '<Name>' benötigt mindestens eine Variante` | Das `enum` ist leer. | Ergänze mindestens eine Variante. |
| `'trait' erwartet, gefunden '<Token>'` | An dieser Stelle verlangt die Syntax `trait`. | Ergänze `trait` vor dem genannten Token. |
| `'impl' erwartet, gefunden '<Token>'` | An dieser Stelle verlangt die Syntax `impl`. | Ergänze `impl` vor dem genannten Token. |
| `'for' erwartet, gefunden '<Token>'` | An dieser Stelle verlangt die Syntax `for`. | Ergänze `for` vor dem genannten Token. |
| `Methodensignatur erwartet` | In `trait` oder `impl` steht etwas anderes als `def`. | Schreibe dort nur Methoden. |
| `'->' nach leerer Parameterliste erwartet` | Ein Funktionstyp ohne Parameter hat keinen Rückgabetyp. | Schreibe `() -> Typ`. |
| `'.' erwartet, gefunden '<Token>'` | An dieser Stelle verlangt die Syntax `.`. | Ergänze `.` vor dem genannten Token. |
| `'>' erwartet, gefunden '<Token>'` | An dieser Stelle verlangt die Syntax `>`. | Ergänze `>` vor dem genannten Token. |
| `Ganzzahlige Bereichsgrenze erwartet` | Die Grenze des Zahlenbereichs ist keine ganze Zahl. | Trage ganze Zahlen ein, zum Beispiel `Int<0..100>`. |
| `Anweisung erwartet, gefunden: <Tokentyp>` | Im Rumpf steht etwas, das keine Anweisung ist. | Prüfe Einrückung und Schlüsselwort. |
| `Lokale Funktionen dürfen nicht 'async' sein` | Eine Funktion in einer Funktion ist `async`. | Verschiebe sie auf die oberste Ebene oder lösche `async`. |
| `'<Schlüsselwort>' ohne vorangehendes 'if'` | `elif` oder `else` folgt nicht auf ein `if` derselben Stufe. | Prüfe die Einrückung oder ergänze das `if`. |
| `Ungültiges Zuweisungsziel` | Links vom `=` steht etwas, dem du nichts zuweisen kannst. | Schreibe links eine Variable oder ein Feld. |
| `select-Zweig erwartet` | Im `select` steht etwas anderes als ein Zweig. | Nutze `recv(ch) as v:`, `send(ch, wert):` oder `else:`. |
| `Doppelter 'else'-Zweig im select` | `select` hat zwei `else`-Zweige. | Lösche einen davon. |
| `',' erwartet, gefunden '<Token>'` | An dieser Stelle verlangt die Syntax `,`. | Ergänze `,` vor dem genannten Token. |
| `select-Zweig 'recv(ch) as v:', 'send(ch, wert):' oder 'else:' erwartet` | Im `select` steht etwas anderes als ein Zweig. | Nutze `recv(ch) as v:`, `send(ch, wert):` oder `else:`. |
| `select benötigt mindestens einen Zweig` | `select` ist leer. | Ergänze mindestens einen Zweig. |
| `'in' erwartet, gefunden '<Token>'` | An dieser Stelle verlangt die Syntax `in`. | Ergänze `in` vor dem genannten Token. |
| `Ganzzahl außerhalb des Int-Bereichs: <Token>` | Die ganze Zahl passt nicht in 64 Bit. | Nutze eine kleinere Zahl oder eine Kommazahl. |
| `Annotation '<Token>' ist hier nicht erlaubt` | Die Annotation steht mitten in einem Ausdruck. | Verschiebe sie über die Funktion. |
| `Ausdruck erwartet, gefunden '<Token>'` | Es fehlt ein Wert, zum Beispiel nach einem Operator. | Ergänze den Ausdruck. |
| `Ausdruck erwartet, Zeilenende erreicht` | Es fehlt ein Wert, zum Beispiel nach einem Operator. | Ergänze den Ausdruck. |
| `'then' erwartet, gefunden '<Token>'` | An dieser Stelle verlangt die Syntax `then`. | Ergänze `then` vor dem genannten Token. |
| `'else' erwartet, gefunden '<Token>'` | An dieser Stelle verlangt die Syntax `else`. | Ergänze `else` vor dem genannten Token. |
| `'=>' erwartet, gefunden '<Token>'` | An dieser Stelle verlangt die Syntax `=>`. | Ergänze `=>` vor dem genannten Token. |
| `match-Zweig erwartet` | Im `match` steht etwas anderes als ein Zweig. | Schreibe pro Zweig `Muster => Ausdruck`. |
| `match benötigt mindestens einen Zweig` | `match` ist leer. | Ergänze mindestens einen Zweig. |
| `Eingerückter Block nach '<Zeile>' erwartet` | Nach der Kopfzeile fehlt der Block. | Rücke mindestens eine Anweisung darunter ein. |
| `Ende des Blocks von Zeile <Zeilennummer> erwartet` | Der Block endet nicht dort, wo der Parser es erwartet. | Prüfe die Einrückung ab der genannten Zeile. |
| `Nicht geschlossenes Quasi-Quote (Spalte <Spalte>)` | Ein Literal mit Präfix beginnt mit einem Anführungszeichen, endet aber nicht. | Ergänze das Anführungszeichen. |
| `<Präfix>-Literal: <Ursache> (Zeichen <Position> im String, Spalte <Spalte>)` | Der Inhalt eines Literals mit Präfix ist ungültig. Die Ursache steht in der Meldung. | Korrigiere das genannte Zeichen. |
| `Nicht geschlossenes String-Literal (Spalte <Spalte>)` | Eine Zeichenkette endet nicht. | Ergänze das schließende `"`. |
| `Unerwartetes Zeichen '<Zeichen>' (Spalte <Spalte>)` | Das Zeichen gehört nicht zur Sprache. | Lösche es oder setze es in eine Zeichenkette. |
| `Nicht geschlossenes Regex-Literal (Spalte <Spalte>)` | Ein regulärer Ausdruck endet nicht. | Schließe das Literal. |
| `Ungültiger regulärer Ausdruck: <Ursache> (Spalte <Spalte>)` | Der reguläre Ausdruck ist fehlerhaft. | Korrigiere ihn nach den Regeln von `java.util.regex.Pattern`. |
| `'<Zeichen>' erwartet, gefunden '<Token>'` | An dieser Stelle verlangt die Syntax `<Zeichen>`. | Ergänze `<Zeichen>` vor dem genannten Token. |
| `'<Wort>' erwartet, gefunden '<Token>'` | An dieser Stelle verlangt die Syntax `<Wort>`. | Ergänze `<Wort>` vor dem genannten Token. |
| `Bezeichner erwartet, gefunden '<Token>'` | Es fehlt ein Name, oder dort steht ein Schlüsselwort. | Schreibe einen gültigen Namen. |
| `Unerwartetes '<Token>' am Zeilenende` | Hinter einer fertigen Anweisung steht noch etwas. | Lösche den Rest oder beginne eine neue Zeile. |
| `Unbekanntes Präfix <Präfix>` | Vor dem Text steht ein unbekanntes Präfix. | Nutze `path`, `regex` oder `color` oder lösche das Präfix. |
| `'#' erwartet` | Die Farbe beginnt nicht mit `#`. | Schreibe `#RRGGBB`. |
| `Hex-Ziffer erwartet` | In der Farbe steht ein Zeichen, das keine Hex-Ziffer ist. | Nutze nur `0` bis `9` und `a` bis `f`. |
| `#RRGGBB oder #RRGGBBAA erwartet` | Die Farbe ist zu kurz oder zu lang. | Schreibe sechs oder acht Hex-Ziffern. |
| `Pfad muss mit 'M' beginnen` | Der Vektorpfad beginnt nicht mit `M`. | Setze `M x y` an den Anfang. |
| `Unbekannter Pfadbefehl '<Befehl>'` | Der Pfad enthält einen unbekannten Buchstaben. | Nutze nur Befehle für SVG-Pfade. |
| `Zahl erwartet für '<Befehl>'` | Nach dem Pfadbefehl fehlt eine Zahl. | Ergänze die Koordinaten. |
| `Benannte und gespreizte Argumente sind nur beim direkten Aufruf einer Funktion desselben Moduls möglich` | Benannte Argumente oder `..liste` stehen an einem Aufruf über Variable, Methode oder anderes Modul. | Übergib die Argumente dort der Reihe nach. |
| `'<Name>' hat keinen Parameter '<Name>'` | Den genannten Parameter gibt es nicht. | Prüfe den Namen in der Funktion. |
| `Parameter '<Name>' ist doppelt belegt` | Ein Parameter bekommt zwei Werte. | Lösche einen davon. |
| `Positionsargument nach benanntem Argument` | Nach `name=wert` folgt ein Argument ohne Namen. | Stelle Argumente ohne Namen nach vorn. |
| `Zu viele Argumente für '<Name>'` | Der Aufruf hat mehr Argumente als die Funktion Parameter. | Lösche die überzähligen. |
| `'..' ist nur für variadische Parameter erlaubt` | `..` steht bei einem normalen Parameter. | Übergib den Wert ohne `..`. |
| `Gespreizte Liste und Einzelargumente lassen sich nicht mischen` | Für denselben Parameter stehen `..liste` und einzelne Werte. | Nutze nur eine der beiden Formen. |
| `Argument für Parameter '<Name>' fehlt` | Ein Parameter ohne Standardwert bekommt keinen Wert. | Übergib das Argument. |
| `Makro '<Name>' erwartet <Soll> Argument(e)` | Die Zahl der Argumente passt nicht zum Makro. | Übergib genau so viele Argumente, wie die Meldung nennt. |
| `Makro '<Name>' expandiert zu tief (Rekursion?)` | Das Makro ruft sich selbst zu oft auf. Die Grenze liegt bei 32 Ebenen. | Entferne die Rekursion. |
| `Zuweisungsziel '<Parameter>' muss eine Variable sein` | Das Makro weist einem Parameter etwas zu, der Aufruf übergibt aber keine Variable. | Übergib eine Variable. |
| `unquote erwartet genau einen Makroparameter` | `unquote` hat kein oder mehrere Argumente. | Schreibe `unquote(parameter)`. |
| `'<Parameter>' ist kein Parameter von '<Name>'` | `unquote` nennt einen Namen, der kein Parameter ist. | Nutze einen Parameter des Makros. |
| `Ungültige Operator-Deklaration: '<Deklaration>'` | Eine eigene Operator-Deklaration ist ungültig. | Prüfe Zeichen und Präzedenz des Operators. |
| `Unerwartetes Token '<Token>' in: <Ausdruck>` | Nach dem fertigen Ausdruck folgt noch ein Token. | Lösche es oder ergänze einen Operator. |
| `Ungültiger Operator '<Operator>' mit Präzedenz <Präzedenz>` | Eine eigene Operator-Deklaration ist ungültig. | Prüfe Zeichen und Präzedenz des Operators. |
| `':' erwartet in: <Ausdruck>` | Im Ausdruck fehlt das genannte Zeichen. | Ergänze es. |
| `'..' erwartet in: <Ausdruck>` | Im Ausdruck fehlt das genannte Zeichen. | Ergänze es. |
| `'&&' erwartet in: <Ausdruck>` | Im Ausdruck fehlt das genannte Zeichen. | Ergänze es. |
| `')' erwartet in: <Ausdruck>` | Im Ausdruck fehlt das genannte Zeichen. | Ergänze es. |
| `Operand erwartet, gefunden '<Token>' in: <Ausdruck>` | Nach einem Operator fehlt ein Wert. | Ergänze den Wert. |
| `']' erwartet in: <Ausdruck>` | Im Ausdruck fehlt das genannte Zeichen. | Ergänze es. |
| `',' erwartet in: <Ausdruck>` | Im Ausdruck fehlt das genannte Zeichen. | Ergänze es. |
| `Nicht geschlossener String in: <Ausdruck>` | Eine Zeichenkette im Ausdruck endet nicht. | Ergänze das Anführungszeichen. |
| `Unerwartetes Zeichen '<Zeichen>' in: <Ausdruck>` | Das Zeichen ist in Ausdrücken nicht erlaubt. | Lösche es. |
| `Unerwartetes Ende in: <Ausdruck>` | Der Ausdruck endet zu früh. | Ergänze den fehlenden Teil. |
| `'<Zeichen>' erwartet in: <Ausdruck>` | Im Ausdruck fehlt das genannte Zeichen. | Ergänze es. |
| `<Ursache> in: <Ausdruck>` | Rahmen für alle Meldungen des Ausdrucks-Parsers. Er zeigt den ganzen Ausdruck. | Korrigiere die genannte Stelle. |
| `Fragment braucht zwei führende Literale: <Muster>` | Ein Sprachzusatz beginnt nicht mit zwei festen Wörtern (nur Java-API). | Beginne das Muster mit zwei Wörtern, zum Beispiel `quest start`. |
| `Reserviertes Schlüsselwort: <Wert>` | Das erste Wort gehört schon zur Sprache (nur Java-API). | Wähle ein anderes Wort. |
| `Ungültiger Teil '<Teil>' in: <Muster>` | Ein Teil des Musters ist weder Wort noch Platzhalter (nur Java-API). | Schreibe Platzhalter als `{name:string}`. |
| `Bereits registriert: <Fragment>` | Das Muster ist schon angemeldet (nur Java-API). | Melde es nur einmal an. |
| `Ungültige Änderung` | Ein Editor meldet eine Textänderung mit ungültigen Grenzen (nur Java-API). | Öffne die Datei im Editor neu. |
| `Änderung außerhalb des Texts: <Bereich>` | Ein Editor meldet eine Textänderung mit ungültigen Grenzen (nur Java-API). | Öffne die Datei im Editor neu. |
| `Fehlendes Element in <Stelle>` | Im Syntaxbaum fehlt ein Teil der Anweisung. Erscheint nur in Werkzeugen. | Ergänze das genannte Element. |
| `Unerwartete Eingabe in <Stelle>: '<Text>'` | Der Syntaxbaum enthält Text, der nicht zur Anweisung passt. Erscheint nur in Werkzeugen. | Lösche oder korrigiere den Text. |

## Kernsprache: Typen und Regeln

Alle Codes stehen auch in der [Liste der Kernsprache-Codes](diagnostics-and-lints.md#codes-der-kernsprache).

| Meldung | Ursache | Korrektur |
| :--- | :--- | :--- |
| `Unbekannte Trait-Schranke '<Trait>' für Typparameter '<Name>'` | Die Bedingung am Typparameter nennt ein unbekanntes Trait. Code `UNKNOWN_TYPE`. | Deklariere das Trait oder korrigiere den Namen. |
| `Feld '<Name>' ist mehrfach deklariert` | Zwei Felder haben denselben Namen. Code `DUPLICATE_SYMBOL`. | Benenne eines um. |
| `Typfehler: erwartet <Typ>, gefunden <Typ> (Rückgabetyp von '<Name>')` | Der Typ passt an dieser Stelle nicht: `Rückgabetyp von '<Name>'`. Code `TYPE_MISMATCH`. | Ändere den Wert oder die Typangabe an der genannten Stelle. |
| `@tailrec ist für 'async def' nicht erlaubt ('<Name>')` | `@tailrec` steht an einer `async def`. Code `INVALID_TAILREC`. | Lösche die Annotation. |
| `Rekursiver Aufruf von '<Name>' steht nicht in Endposition (@tailrec erlaubt nur 'return <Name>(…)')` | Nach dem Aufruf der Funktion in sich selbst wird noch gerechnet. Code `INVALID_TAILREC`. | Gib das Ergebnis des Aufrufs direkt zurück. |
| `Feld '<Feld>' von '<Typ>' ist unveränderlich (nur 'struct'-Felder sind zuweisbar)` | Felder von `record` und `enum` sind fest. Code `IMMUTABLE_ASSIGNMENT`. | Nutze `struct` oder erzeuge einen neuen Wert. |
| `Typfehler: erwartet <Typ>, gefunden <Typ> (return)` | Der Typ passt an dieser Stelle nicht: `return`. Code `TYPE_MISMATCH`. | Ändere den Wert oder die Typangabe an der genannten Stelle. |
| `'select' ist nur in 'async def' erlaubt` | Die Anweisung steht in einer normalen Funktion. Code `AWAIT_OUTSIDE_ASYNC`. | Mache die Funktion zu `async def`. |
| `'task_scope' ist nur in 'async def' erlaubt` | Die Anweisung steht in einer normalen Funktion. Code `AWAIT_OUTSIDE_ASYNC`. | Mache die Funktion zu `async def`. |
| `'<Name>' ist unveränderlich (mit 'var' deklarieren)` | Die Variable ist mit `let` angelegt. Code `IMMUTABLE_ASSIGNMENT`. | Lege sie mit `var` an. |
| `'<Name>' ist nicht zuweisbar` | Der Name gehört zu einer Funktion, einem Typ oder einem Import. Code `IMMUTABLE_ASSIGNMENT`. | Weise nur Variablen etwas zu. |
| `Unbekannte Variable '<Name>'` | Die Variable gibt es nicht. Code `UNKNOWN_SYMBOL`. | Lege sie mit `var` an oder korrigiere den Namen. |
| `Typfehler: erwartet <Typ>, gefunden <Typ> (Lambda-Parameter '<Name>')` | Der Typ passt an dieser Stelle nicht: `Lambda-Parameter '<Name>'`. Code `TYPE_MISMATCH`. | Ändere den Wert oder die Typangabe an der genannten Stelle. |
| `Typfehler: erwartet <Typ>, gefunden <Typ>` | Der gefundene Typ passt nicht zum erwarteten. In Klammern steht oft die Stelle. Code `TYPE_MISMATCH`. | Ändere den Wert oder die Typangabe. Wandle Zahlen mit `toFloat`, `toInt` oder `str` um. |
| `'await' ist nur in 'async def' erlaubt` | Die Anweisung steht in einer normalen Funktion. Code `AWAIT_OUTSIDE_ASYNC`. | Mache die Funktion zu `async def`. |
| `'await' ist nur als eigene Anweisung, als 'let x = await …' oder 'x = await …' erlaubt` | `await` steht mitten in einem größeren Ausdruck. Code `AWAIT_POSITION`. | Speichere das Ergebnis zuerst mit `let x = await f()`. |
| `'?' ist nur in Funktionen mit Rückgabetyp Result oder Option erlaubt, und dort nur als zuerst ausgewerteter Teil einer Anweisung` | `?` steht in einer Funktion mit falschem Rückgabetyp oder an falscher Stelle. Code `INVALID_TRY_OPERATOR`. | Gib `Result` oder `Option` zurück und nutze `?` am Anfang der Anweisung. |
| `'yield' ist nur in 'gen fn' erlaubt` | `yield` steht außerhalb eines Generators. Code `TYPE_MISMATCH`. | Deklariere die Funktion mit `gen`. |
| `Aufruf eines Werts vom Typ '<Typ>' ohne Null-Prüfung` | Der aufgerufene Wert kann `null` sein. Code `NULLABLE_DEREF`. | Prüfe vorher mit `if x != null:`. |
| `Typfehler: erwartet <Typ>, gefunden <Typ> (Aufruf)` | Der Typ passt an dieser Stelle nicht: `Aufruf`. Code `TYPE_MISMATCH`. | Ändere den Wert oder die Typangabe an der genannten Stelle. |
| `Typfehler: '<Typ>' ist keine Funktion` | Hinter einem Wert, der keine Funktion ist, stehen Klammern. Code `TYPE_MISMATCH`. | Lösche die Klammern oder korrigiere den Namen. |
| `Erwartet <Soll> Argument(e), gefunden <Anzahl>` | Die Zahl der Argumente stimmt nicht. Code `ARITY_MISMATCH`. | Übergib so viele Argumente, wie die Meldung nennt. |
| `Zugriff auf '.<Mitglied>' von '<Typ>' ohne Null-Prüfung (mit '?.', '?:' oder 'if x != null:' absichern)` | Der Wert vor dem Punkt kann `null` sein. Code `NULLABLE_DEREF`. | Nutze `?.`, `?:` oder prüfe mit `if x != null:`. |
| `Typfehler: erwartet <Typ>, gefunden <Typ> (Elvis-Operator)` | Der Typ passt an dieser Stelle nicht: `Elvis-Operator`. Code `TYPE_MISMATCH`. | Ändere den Wert oder die Typangabe an der genannten Stelle. |
| `Feld '<Feld>' kann keinem eindeutigen Typ zugeordnet werden (Annotation ergänzen)` | Mehrere Typen haben ein Feld mit diesem Namen, oder kein Typ passt. Code `AMBIGUOUS_FIELD` oder `UNKNOWN_FIELD`. | Schreibe den Typ der Variable oder des Parameters dazu. |
| `Typfehler: erwartet <Typ>, gefunden <Typ> (Feldzugriff)` | Der Typ passt an dieser Stelle nicht: `Feldzugriff`. Code `TYPE_MISMATCH`. | Ändere den Wert oder die Typangabe an der genannten Stelle. |
| `Typ '<Typ>' hat kein Feld '<Feld>'` | Der Typ hat kein Feld mit diesem Namen. Code `UNKNOWN_FIELD`. | Korrigiere den Feldnamen. |
| `Typfehler: erwartet <Typ>, gefunden <Typ> (Tupelmuster)` | Der Typ passt an dieser Stelle nicht: `Tupelmuster`. Code `TYPE_MISMATCH`. | Ändere den Wert oder die Typangabe an der genannten Stelle. |
| `Typfehler: erwartet <Typ>, gefunden <Typ> (Listenmuster)` | Der Typ passt an dieser Stelle nicht: `Listenmuster`. Code `TYPE_MISMATCH`. | Ändere den Wert oder die Typangabe an der genannten Stelle. |
| `Typmuster auf Newtype '<Typ>' ist zur Laufzeit nicht unterscheidbar` | Ein `newtype` lässt sich zur Laufzeit nicht erkennen. Code `INVALID_TYPE_DECLARATION`. | Nutze ein `record` statt `newtype`. |
| `Typ '<Typ>' ist kein Mitglied von '<Typ>'` | Der Typ im Muster gehört nicht zur Union. Code `TYPE_MISMATCH`. | Nutze einen Typ aus der Union. |
| `Typfehler: erwartet <Typ>, gefunden <Typ> (Typmuster)` | Der Typ passt an dieser Stelle nicht: `Typmuster`. Code `TYPE_MISMATCH`. | Ändere den Wert oder die Typangabe an der genannten Stelle. |
| `Typfehler: erwartet <Typ>, gefunden <Typ> (Muster '<Name>')` | Der Typ passt an dieser Stelle nicht: `Muster '<Name>'`. Code `TYPE_MISMATCH`. | Ändere den Wert oder die Typangabe an der genannten Stelle. |
| `Muster '<Name>' erwartet <Soll> Teilmuster, gefunden <Anzahl>` | Das Muster hat zu viele oder zu wenige Teile. Code `ARITY_MISMATCH`. | Gib für jedes Feld ein Teilmuster an, bei Bedarf `_`. |
| `Unbekannter Konstruktor '<Name>'` | Den Konstruktor im Muster gibt es nicht. Code `UNKNOWN_SYMBOL`. | Korrigiere den Namen oder importiere ihn. |
| `match-Zweig ist unerreichbar: frühere Zweige decken ihn ab` | Frühere Zweige fangen alle Werte ab. Nur eine Warnung, Code `UNREACHABLE_MATCH_ARM`. | Lösche den Zweig oder verschiebe ihn nach oben. |
| `match über '<Typ>' deckt nicht ab: <Liste>` | Für die genannten Fälle fehlt ein Zweig. Code `NON_EXHAUSTIVE_MATCH`. | Ergänze die Zweige oder `_`. |
| `match ohne '_'-Zweig ist möglicherweise nicht erschöpfend, z. B. <Beispiel>` | Vielleicht fehlt ein Zweig. Nur eine Warnung, Code `NON_EXHAUSTIVE_MATCH`. | Ergänze einen Zweig `_`. |
| `Trait '<Name>' ist mehrfach deklariert` | Zwei Traits haben denselben Namen. Code `DUPLICATE_SYMBOL`. | Benenne eines um. |
| `Methode '<Name>' ist im Trait '<Name>' mehrfach deklariert` | Eine Methode steht zweimal im Trait. Code `DUPLICATE_SYMBOL`. | Lösche eine davon. |
| `Unbekannter Trait '<Trait>'` | Das Trait gibt es nicht. Code `UNKNOWN_TYPE`. | Deklariere oder importiere es. |
| `impl <Trait> benötigt einen konkreten Zieltyp` | `impl` nennt keinen festen Zieltyp. Code `TYPE_MISMATCH`. | Schreibe `impl Trait for Typ` mit einem festen Typ. |
| `Methode '<Name>' ist im impl mehrfach definiert` | Eine Methode steht zweimal im `impl`. Code `DUPLICATE_SYMBOL`. | Lösche eine davon. |
| `impl <Trait> für '<Typ>' lässt Pflichtmethode(n) aus; fehlende Signatur: <Liste>` | Im `impl` fehlen Methoden des Traits. Code `MISSING_TRAIT_METHOD`. | Ergänze die genannten Methoden. |
| `impl <Trait> für '<Typ>' ist unvollständig; fehlende Signatur: <Liste>` | Methoden im `impl` haben die falsche Signatur. Code `UNSATISFIED_TYPE_BOUND`. | Passe sie an die genannte Signatur an. |
| `Methode '<Name>' ist für '<Typ>' mehrdeutig (mehrfach durch 'extend'/'impl' definiert)` | Mehrere `extend` oder `impl` liefern dieselbe Methode. Code `AMBIGUOUS_METHOD`. | Benenne eine davon um. |
| `Unbekannter Bezeichner '<Name>'` | Den Namen gibt es nicht. Code `UNKNOWN_SYMBOL`. | Deklariere oder importiere ihn oder korrigiere den Namen. |
| `Async erwartet genau ein Typargument` | Der Typ braucht genau einen Typ in Klammern. Code `ARITY_MISMATCH`. | Schreibe zum Beispiel `List[Int]`. |
| `Channel erwartet genau ein Typargument` | Der Typ braucht genau einen Typ in Klammern. Code `ARITY_MISMATCH`. | Schreibe zum Beispiel `List[Int]`. |
| `List erwartet genau ein Typargument` | Der Typ braucht genau einen Typ in Klammern. Code `ARITY_MISMATCH`. | Schreibe zum Beispiel `List[Int]`. |
| `Newtype '<Name>' hat keine Typparameter` | Hinter einem `newtype` stehen Typen in Klammern. Code `ARITY_MISMATCH`. | Lösche die Klammern. |
| `Typ '<Name>' erwartet <Soll> Typargument(e), gefunden <Anzahl>` | Die Zahl der Typargumente stimmt nicht. Code `ARITY_MISMATCH`. | Gib so viele Typen an, wie die Meldung nennt. |
| `Alias '<Name>' erwartet <Größe> Typargument(e), gefunden <Anzahl>` | Die Zahl der Typargumente stimmt nicht. Code `ARITY_MISMATCH`. | Gib so viele Typen an, wie die Meldung nennt. |
| `Typ-Alias '<Name>' ist zirkulär definiert` | Der Alias verweist auf sich selbst. Code `INVALID_TYPE_DECLARATION`. | Nutze ein `record` oder `enum`. |
| `Newtype '<Typ>' kann nicht Mitglied einer Union sein (zur Laufzeit nicht unterscheidbar)` | Ein `newtype` steht in einer Union. Code `INVALID_TYPE_DECLARATION`. | Nutze ein `record` statt `newtype`. |
| `Wert vom Typ '<Typ>' wird ohne Null-Prüfung als '<Typ>' verwendet (mit '?:' oder 'if x != null:' absichern) (<Stelle>)` | Ein Wert, der `null` sein kann, steht an einer Stelle ohne `null`. Code `NULLABLE_DEREF`. | Gib mit `?:` einen Ersatzwert an oder prüfe mit `if x != null:`. |
| `Unendlicher Typ: <Typ> = <Typ> (<Stelle>)` | Der Typ müsste sich selbst enthalten. Code `INFINITE_TYPE`. | Prüfe, ob du eine Funktion oder Liste in sich selbst steckst. |
| `Typfehler: erwartet <Typ>, gefunden <Typ> (<Stelle>)` | Der gefundene Typ passt nicht zum erwarteten. In Klammern steht oft die Stelle. Code `TYPE_MISMATCH`. | Ändere den Wert oder die Typangabe. Wandle Zahlen mit `toFloat`, `toInt` oder `str` um. |
| `impl <Trait> for <Ziel>: weder Trait noch Zieltyp stammen aus Modul '<Name>'` | Trait und Typ kommen beide aus anderen Modulen. Code `ORPHAN_IMPL_FORBIDDEN`. | Verschiebe das `impl` in das Modul des Traits oder des Typs. |
| `impl <Trait> for <Typ>: weder Trait noch Zieltyp stammen aus Modul '<Name>'` | Trait und Typ kommen beide aus anderen Modulen. Code `ORPHAN_IMPL_FORBIDDEN`. | Verschiebe das `impl` in das Modul des Traits oder des Typs. |
| `'<Name>' ruft '<Name>' mit Effekt !<Effekt> auf, deklariert ihn aber nicht` | Die Funktion nutzt einen Effekt, ohne ihn zu nennen. Code `UNDECLARED_EFFECT`. | Ergänze den Effekt in der Signatur. |
| `'<Name>' ist veraltet: <Hinweis>` | Die Funktion ist mit `@deprecated` markiert. Nur eine Warnung, Code `DEPRECATED_SYMBOL`. | Nutze den Ersatz aus dem Hinweis. |
| `@pure fn '<Name>' schreibt globale Variable '<Variable>'` | Eine Funktion mit `@pure` ändert eine globale Variable, direkt oder über eine andere Funktion. Code `IMPURE_IN_PURE_FN`. | Gib den Wert zurück oder lösche `@pure`. |
| `@pure fn '<Name>' schreibt globale Variable '<Variable>' (über '<Name>')` | Eine Funktion mit `@pure` ändert eine globale Variable, direkt oder über eine andere Funktion. Code `IMPURE_IN_PURE_FN`. | Gib den Wert zurück oder lösche `@pure`. |
| `Leere Liste für NonEmptyList` | Eine leere Liste steht, wo mindestens ein Element nötig ist. Code `REFINEMENT_OUT_OF_RANGE`. | Trage ein Element ein. |
| `Wert <Wert> liegt außerhalb von Int<<von>..<bis>>` | Die Zahl liegt außerhalb des erlaubten Bereichs. Code `REFINEMENT_OUT_OF_RANGE`. | Nutze eine Zahl im genannten Bereich. |
| `Funktion '<Name>' hat kognitive Komplexität <Zahl> (Schwellwert 15)` | Die Funktion ist stark verschachtelt. Nur eine Warnung, Code `HIGH_COGNITIVE_COMPLEXITY`. | Teile sie in kleinere Funktionen. |
| `<Typ> leitet <Trait> nicht ab` | Der Typ hat das nötige `@derive` nicht. | Ergänze `@derive` mit dem genannten Trait. |
| `@derive(Json) braucht einen Typ ohne Typparameter: <Typ>` | `@derive(Json)` steht an einem Typ mit Typparametern. | Nutze einen Typ ohne Parameter. |
| `<Name> braucht @derive(Json)` | Der Typ soll als JSON gespeichert werden, ist dafür aber nicht markiert. | Ergänze `@derive(Json)`. |
| `Feld fehlt: <Feld>` | Im JSON fehlt ein Feld. | Ergänze das Feld in den Daten. |
| `Feldtyp ist nicht serialisierbar: <Typ>` | Ein Feld hat einen Typ, der sich nicht als JSON schreiben lässt. | Ändere den Feldtyp. |
| `Feldtyp ohne @derive(Json): <Name>` | Der Typ eines Feldes hat selbst kein `@derive(Json)`. | Ergänze es auch dort. |
| `Funktion nicht übersetzt: <Funktion>` | Die Funktion wurde nicht in Bytecode übersetzt (nur Java-API). | Rufe sie über den Interpreter auf. |
| `Programm enthält Typfehler` | Das Programm hat noch Typfehler. | Behebe zuerst die Typfehler. |
| `Unbekanntes Modul: <Modul>` | Das Modul ist nicht geladen. | Prüfe den Modulnamen. |
| `'<Name>' hat keine monomorphe skalare Signatur` | Die Funktion nutzt Typen, die der schnelle Weg nicht unterstützt. Nur eine Warnung, Code `UNSUPPORTED_BYTECODE`. | Du musst nichts tun. Die Funktion läuft im Interpreter. |
| `'<Name>': <Ursache>` | Ein Teil der Funktion lässt sich nicht in Bytecode übersetzen. Nur eine Warnung, Code `UNSUPPORTED_BYTECODE`. | Du musst nichts tun. Die Funktion läuft im Interpreter. |
| `Unerwarteter Wert <Art>` | Interner Fehler beim Übersetzen. | Melde den Fehler mit deinem Skript. |

## Kernsprache: Module und Pakete

| Meldung | Ursache | Korrektur |
| :--- | :--- | :--- |
| `Modul '<Name>' ist mehrfach deklariert` | Zwei Dateien nennen denselben Modulnamen. Code `DUPLICATE_MODULE`. | Benenne ein Modul um. |
| `Export eines unbekannten Symbols '<Name>'` | Exportiert wird ein Name, den es im Modul nicht gibt. Code `UNKNOWN_SYMBOL`. | Deklariere ihn oder lösche den Export. |
| `Symbol '<Name>' ist im Modul '<Name>' mehrfach deklariert` | Der Name ist im selben Modul zweimal vergeben. Code `DUPLICATE_SYMBOL`. | Benenne eines um. |
| `Typ '<Name>' ist im Modul '<Name>' mehrfach deklariert` | Der Name ist im selben Modul zweimal vergeben. Code `DUPLICATE_SYMBOL`. | Benenne eines um. |
| `Unbekanntes Modul '<Modul>'` | Das importierte Modul gibt es nicht. Code `UNKNOWN_MODULE`. | Korrigiere den Namen oder lege die Datei an. |
| `Namensraum-Alias '<Name>' ist mehrfach vergeben` | Zwei Importe nutzen denselben Kurznamen. Code `DUPLICATE_SYMBOL`. | Vergib mit `as` einen anderen Namen. |
| `Modul '<Modul>' deklariert kein Symbol '<Name>'` | Das Modul hat keinen Eintrag mit diesem Namen. Code `UNKNOWN_SYMBOL`. | Korrigiere den Namen. |
| `Symbol '<Name>' wird von Modul '<Name>' nicht exportiert` | Der Name ist im anderen Modul privat. Code `SYMBOL_NOT_EXPORTED`. | Setze dort `pub` davor. |
| `Typ '<Name>' ist mehrfach importiert` | Derselbe Name wird zweimal importiert. Code `DUPLICATE_SYMBOL`. | Lösche einen Import oder vergib mit `as` einen anderen Namen. |
| `Symbol '<Name>' ist mehrfach importiert` | Derselbe Name wird zweimal importiert. Code `DUPLICATE_SYMBOL`. | Lösche einen Import oder vergib mit `as` einen anderen Namen. |
| `Zirkuläre Modulabhängigkeit: <Kette>` | Module importieren sich im Kreis. Code `CYCLIC_MODULE_IMPORT`. | Verschiebe gemeinsame Teile in ein drittes Modul. |
| `Ungültige Version: <Text>` | Die Version hat nicht die Form `x`, `x.y` oder `x.y.z`. | Schreibe zum Beispiel `1.2.0`. |
| `Ungültige Versionseinschränkung: <Text>` | Die Bedingung für die Version ist ungültig. | Schreibe zum Beispiel `^1.2.0`. |

## Zustandstabellen (StateMachineTable)

| Meldung | Ursache | Korrektur |
| :--- | :--- | :--- |
| `Zeile <Position>1 ist kein Übergang: <Zeile>` | Die Zeile hat nicht drei Teile. | Schreibe `zustand -> ereignis -> ziel`. |
| `Zeile <Position>1 widerspricht einem früheren Übergang: <Zustand> -> <Ereignis>` | Derselbe Zustand hat für dasselbe Ereignis zwei Ziele. | Lösche eines davon. |
| `FSM_UNKNOWN_STATE` | Der Startzustand kommt in der Tabelle nicht vor. Lint-Code `FSM_UNKNOWN_STATE`. | Ergänze ihn oder korrigiere den Namen. |
| `Startzustand nicht deklariert: <Position>` | Der Startzustand kommt in der Tabelle nicht vor. Lint-Code `FSM_UNKNOWN_STATE`. | Ergänze ihn oder korrigiere den Namen. |
| `FSM_UNDECLARED_TRANSITION` | Für dieses Ereignis hat der Zustand keinen Übergang. Lint-Code `FSM_UNDECLARED_TRANSITION`. | Ergänze die Zeile in der Tabelle. |
| `Unerlaubter Übergang: <Zustand> -> <Ereignis>` | Für dieses Ereignis hat der Zustand keinen Übergang. Lint-Code `FSM_UNDECLARED_TRANSITION`. | Ergänze die Zeile in der Tabelle. |

## Eingebettetes Java und eigene Java-Klassen

Die Zeile in diesen Meldungen gehört zur `.vjava`-Datei oder `.java`-Datei, nicht zum erzeugten Code. Die Spalte zählt bei Java-Blöcken im erzeugten Code und kann deshalb abweichen.

| Meldung | Ursache | Korrektur |
| :--- | :--- | :--- |
| `No compiled VJava executable found for block id: <Block>` | Für den Block gibt es kein Kompilat (nur Java-API). | Übersetze das Projekt neu. |
| `Unknown compiled VJava user type: <Klasse>` | Der Typ wurde in keinem Java-Block deklariert (nur Java-API). | Prüfe den Klassennamen. |
| `System JavaCompiler is unavailable (ToolProvider.getSystemJavaCompiler() returned null). Ensure KAGAYAKI runs on a full JDK with jdk.compiler.` | Das Programm läuft auf einer Java-Laufzeit ohne Compiler. | Starte mit einem vollständigen JDK oder liefere das Spiel vorübersetzt aus. |
| `SHA-256 MessageDigest unavailable` | Der Java-Laufzeit fehlt SHA-256. | Nutze ein vollständiges JDK. |
| `Cached VJavaUserTypes could not be loaded` | Der Zwischenspeicher für übersetzte Blöcke ist beschädigt oder veraltet. | Starte neu und übersetze das Projekt neu. |
| `Failed to instantiate cached snippet '<Block>': <Ursache>` | Der Zwischenspeicher für übersetzte Blöcke ist beschädigt oder veraltet. | Starte neu und übersetze das Projekt neu. |
| `Sandbox security violation in Java block '<Block>': forbidden API reference '<API>'` | Der Block nutzt eine gesperrte Klasse. Die Sperre für Blöcke ist normal aus und lässt sich nur per Java-API einschalten. Auch der Name in einem Kommentar löst den Fehler aus. | Entferne den Namen aus dem Block. Nutze die Engine-API. |
| `Failed to compile VJava user types: [<Block>] <Datei>:<Zeilennummer>:<Spalte> (<Art>): <javac-Meldung>` | javac meldet Fehler im Java-Block. Mehrere Fehler sind mit senkrechtem Strich getrennt, höchstens fünf. | Korrigiere den Java-Code an der genannten Zeile. |
| `I/O failure while compiling VJava user types: <Ursache>` | Beim Übersetzen ließ sich etwas nicht lesen oder schreiben. | Prüfe Speicherplatz und Rechte. |
| `Failed to compile VJava snippet: [<Block>] <Datei>:<Zeilennummer>:<Spalte> (<Art>): <javac-Meldung>` | javac meldet Fehler im Java-Block. Mehrere Fehler sind mit senkrechtem Strich getrennt, höchstens fünf. | Korrigiere den Java-Code an der genannten Zeile. |
| `I/O failure while compiling VJava snippets: <Ursache>` | Beim Übersetzen ließ sich etwas nicht lesen oder schreiben. | Prüfe Speicherplatz und Rechte. |
| `Class bytes not found for <Klasse>` | Eine übersetzte Klasse fehlt. | Übersetze das Projekt neu. |
| `Fuer eigene .java-Dateien braucht die Engine ein JDK (jdk.compiler)` | Das Projekt hat `.java`-Dateien, aber der Laufzeit fehlt der Compiler. | Starte mit einem vollständigen JDK. |
| `Fehler in .java-Dateien: <Datei>:<Zeilennummer>: <javac-Meldung>` | javac meldet Fehler in deinen `.java`-Dateien. Pro Fehler erscheint eine Zeile. | Korrigiere den Code an der genannten Zeile. |
| `Zwei Klassen heissen '<Name>': <Pfad> und <Pfad>` | Zwei Dateien enthalten eine Klasse mit demselben Namen. | Benenne eine Klasse samt Datei um. |
| `<Pfad>: Paket '<Paket>' ist reserviert` | Die Klasse liegt in einem Paket der Engine oder von Java. | Nutze ein eigenes Paket, nicht `de.swfdtf`, `java` oder `javax`. |
| `Sandbox: <Pfad> benutzt <API>. Freischalten: project.vjava.json "java": {"fullAccess": true}` | Die Datei nutzt eine gesperrte Klasse. | Entferne den Zugriff oder erlaube ihn mit `"fullAccess": true`. |
| `Cannot read .java files in <Ordner>` | Ordner oder Bibliothek ist nicht lesbar. | Prüfe Pfad und Rechte. |
| `Cannot list <Pfad>` | Ordner oder Bibliothek ist nicht lesbar. | Prüfe Pfad und Rechte. |
| `SHA-256 unavailable` | Der Java-Laufzeit fehlt SHA-256. | Nutze ein vollständiges JDK. |
| `Sandbox: <Datei> benutzt <API>. Freischalten: project.vjava.json "java": {"fullAccess": true}` | Der übersetzte Code einer Klasse oder Bibliothek nutzt eine gesperrte Klasse. | Entferne den Zugriff oder erlaube ihn mit `"fullAccess": true`. |
| `Unknown constant pool tag <Wert>` | Eine Klassendatei ist beschädigt oder zu neu. | Übersetze sie neu. |
| `'@Java import': keine Klasse '<Name>'. Vorhanden: <Klassenliste>` | `@Java import` nennt eine Klasse, die es im Projekt nicht gibt. | Korrigiere den Namen. Die Meldung zeigt alle vorhandenen Klassen. |
| `<Klasse>: <Ursache>` | Eine Regel für eigene Klassen ist verletzt. Die Ursache steht in der Meldung. | Siehe die Einträge mit `<Klasse>:` in dieser Tabelle. |
| `Klasse <Name> laesst sich nicht laden: <Ursache>` | Beim Laden der Klasse tritt ein Fehler auf. | Prüfe statische Felder und fehlende Bibliotheken. |
| `<Klasse> laesst sich fuer das Zurueckrollen nicht kopieren (ein Konstruktor ohne Parameter hilft): <Ursache>` | Für das Zurückblättern muss die Engine das Objekt kopieren, kann es aber nicht. | Ergänze einen Konstruktor ohne Parameter. |
| `Cannot resolve saved class '<Klasse>'` | Der Spielstand enthält eine Klasse, die es nicht mehr gibt. | Lege die Klasse wieder an oder starte ein neues Spiel. |
| `<Klasse>: @Save auf statischem Feld '<Name>'` | `@Save` steht an einem statischen Feld. | Entferne `static`. |
| `<Klasse>: @Save-Feld '<Name>' hat den nicht speicherbaren Typ <Typ>` | `@Save` steht an einem Feld, dessen Typ sich nicht speichern lässt. | Nutze Zahlen, Text, Wahrheitswerte, Listen, Maps oder eigene speicherbare Klassen. |
| `<Klasse>: @VJava-Methode '<Name>' muss public sein` | Eine Methode mit `@VJava` ist nicht öffentlich. | Ergänze `public`. |
| `<Klasse>: Methode '<Name>' darf keine Parameter haben` | Eine Methode mit fester Aufgabe hat falsche Parameter. | Passe die Parameter an die Meldung an. |
| `<Klasse>: Methode '<Name>' darf nur den Parameter <Klasse> haben` | Eine Methode mit fester Aufgabe hat falsche Parameter. | Passe die Parameter an die Meldung an. |
| `<Klasse>: kann nicht erzeugt werden` | Die Klasse ist abstrakt, ein Interface, oder ihr Konstruktor scheitert. | Nutze eine normale Klasse mit erreichbarem Konstruktor. |
| `<Klasse>: kein Konstruktor passt zu <Anzahl> Argument(en)` | Der Aufruf mit `new` hat falsche Argumente. | Passe Zahl und Typen der Argumente an. |
| `<Name> kann nicht erzeugt werden: <Ursache>` | Die Klasse ist abstrakt, ein Interface, oder ihr Konstruktor scheitert. | Nutze eine normale Klasse mit erreichbarem Konstruktor. |
| `Game-Feld '<Name>' ist nicht setzbar` | Das Feld für die Engine ist nicht beschreibbar. | Entferne `final`. |
| `Keine @VJava-Methode '<Methode>' mit <Anzahl> Argument(en) in <Name>` | Es gibt keine passende Methode mit `@VJava`. | Ergänze `@VJava` oder passe die Argumente an. |
| `Methode '<Name>' ist nicht zugaenglich` | Java erlaubt den Zugriff nicht. | Mache Klasse und Mitglied `public`. |
| `<Ausnahme der eigenen Java-Klasse> (GameFault)` | Dein eigener Java-Code hat eine Ausnahme geworfen. | Suche die Ursache in der Spur unter `Caused by`. |
| `Feld '<Mitglied>' ist nicht zugaenglich` | Java erlaubt den Zugriff nicht. | Mache Klasse und Mitglied `public`. |
| `<Klasse>: innere Klassen muessen zum Speichern static sein` | Eine innere Klasse ist nicht `static`. | Ergänze `static`. |
| `<Name>: @Save-Feld '<Name>' enthaelt einen nicht speicherbaren Wert (<Klasse>)` | Im Feld liegt ein Wert, der sich nicht speichern lässt. | Speichere nur einfache Werte oder speicherbare Klassen. |
| `Feld '<Name>' ist nicht lesbar` | Java erlaubt den Zugriff nicht. | Mache Klasse und Mitglied `public`. |
| `Gespeicherter Wert passt nicht zu <Name>.<Schlüssel>: <Ursache>` | Der Typ des Feldes hat sich seit dem Speichern geändert. | Setze den alten Typ zurück oder starte ein neues Spiel. |
| `<Klasse>: kein Konstruktor zum Laden` | Die Klasse lässt sich beim Laden nicht erzeugen. | Ergänze einen Konstruktor ohne Parameter. |
| `<Name> laesst sich nicht laden; ein Konstruktor ohne Parameter hilft: <Ursache>` | Die Klasse lässt sich beim Laden nicht erzeugen. | Ergänze einen Konstruktor ohne Parameter. |
| `<Klasse>: @Save-Feld '<Name>' hat einen nicht speicherbaren Typ` | Ein Feld mit `@Save` hat einen Typ oder Wert, der sich nicht speichern lässt. | Nutze einfache Werte oder speicherbare Klassen. |
| `<Klasse>: @Save-Feld '<Name>' enthaelt einen nicht speicherbaren Wert` | Ein Feld mit `@Save` hat einen Typ oder Wert, der sich nicht speichern lässt. | Nutze einfache Werte oder speicherbare Klassen. |
| `Gespeicherter Wert passt nicht zu <Klasse>.<Schlüssel>: <Ursache>` | Der Typ des Feldes hat sich seit dem Speichern geändert. | Setze den alten Typ zurück oder starte ein neues Spiel. |
| `<Klasse> laesst sich nicht laden; ein Konstruktor ohne Parameter hilft: <Ursache>` | Die Klasse lässt sich beim Laden nicht erzeugen. | Ergänze einen Konstruktor ohne Parameter. |
| `Nicht genehmigter Zugriff: <Verstöße>` | Das Skript nutzt etwas, das der Aufrufer nicht erlaubt hat (nur Java-API). | Erlaube die Fähigkeit oder entferne den Zugriff. |
| `Dynamische Codegenerierung ist im No-JIT-Modus verboten: <Vorgang>` | Der Modus ohne Übersetzen zur Laufzeit ist aktiv, das Spiel hat aber noch nicht übersetzten Code. | Übersetze das Spiel vor der Auslieferung. |
| `Neu übersetztes Modul nicht ladbar: <Klasse>` | Ein geändertes Modul lässt sich nicht neu laden. | Starte das Spiel neu. |

## Projekt laden, übersetzte Spiele und Import

| Meldung | Ursache | Korrektur |
| :--- | :--- | :--- |
| `Project root does not exist or is not a directory: <Pfad>` | Der Projektordner fehlt, oder der Pfad zeigt auf eine Datei. | Prüfe den Pfad hinter `--project`. |
| `Failed to read packed .vjava script: <Pfad>` | Ein Skript ist nicht lesbar. | Prüfe Rechte und UTF-8. |
| `Failed to load packed project.vjava.json` | `project.vjava.json` ist nicht lesbar oder kein gültiges JSON. | Korrigiere die Datei. |
| `Failed to load <Pfad>` | `project.vjava.json` ist nicht lesbar oder kein gültiges JSON. | Korrigiere die Datei. |
| `Failed to scan project scripts in <Pfad>` | Der Ordner ist nicht lesbar. | Prüfe die Rechte. |
| `Failed to scan assets directory in <Pfad>` | Der Ordner ist nicht lesbar. | Prüfe die Rechte. |
| `Failed to read .vjava script: <Datei>` | Ein Skript ist nicht lesbar. | Prüfe Rechte und UTF-8. |
| `<Pfad>/project.vjava.json (NoSuchFileException)` | Im Projektordner fehlt `project.vjava.json`. | Lege die Datei an. |
| `Empty project descriptor file: <Pfad>` | `project.vjava.json` ist leer. | Trage mindestens `{}` ein. |
| `Failed to parse <Pfad>: <Ursache>` | `project.vjava.json` ist kein gültiges JSON. | Korrigiere die Stelle, die in der Ursache steht. |
| `Empty project descriptor JSON` | `project.vjava.json` ist leer. | Trage mindestens `{}` ein. |
| `Failed to parse project descriptor JSON: <Ursache>` | `project.vjava.json` ist kein gültiges JSON. | Korrigiere die Stelle, die in der Ursache steht. |
| `Keine KAGAYAKI-Klassendaten` | Die Datei enthält keine übersetzten Spielklassen. | Baue das Spiel neu. |
| `Ungueltiger Bibliotheksname: <Name>` | Der Name einer Bibliothek enthält verbotene Zeichen. | Benenne die Datei um. |
| `Kein KAGAYAKI-Spielarchiv: <Pfad>` | Die JAR-Datei ist kein Spiel von KAGAYAKI. | Prüfe den Pfad oder baue das Spiel neu. |
| `Skriptklassen nicht ladbar: <Klasse>` | Die Klassen im Archiv lassen sich nicht laden. | Baue das Spiel mit derselben Engine-Version neu. |
| `Nicht im Spielarchiv: <Pfad>` | Eine Datei fehlt im Archiv. | Prüfe den Pfad und baue das Spiel neu. |
| `Fehlender Eintrag: <Name>` | Dem Archiv fehlt ein Pflichteintrag. | Baue das Spiel neu. |
| `Failed serializing CompiledScriptBundle payload` | Das Bündel ließ sich nicht schreiben. | Prüfe Speicherplatz und Rechte. |
| `Failed writing CompiledScriptBundle container` | Das Bündel ließ sich nicht schreiben. | Prüfe Speicherplatz und Rechte. |
| `Invalid CompiledScriptBundle magic header: 0x<Wert>` | Die Datei ist kein Bündel. | Prüfe den Pfad. |
| `Unsupported CompiledScriptBundle version: <Version>` | Das Bündel stammt aus einer anderen Version der Engine. | Baue es neu. |
| `Invalid CompiledScriptBundle payload length: <Länge>` | Das Bündel ist beschädigt oder abgeschnitten. | Baue es neu oder kopiere es noch einmal. |
| `Truncated CompiledScriptBundle payload` | Das Bündel ist beschädigt oder abgeschnitten. | Baue es neu oder kopiere es noch einmal. |
| `CompiledScriptBundle CRC32 mismatch` | Das Bündel ist beschädigt oder abgeschnitten. | Baue es neu oder kopiere es noch einmal. |
| `Truncated AST metadata inside CompiledScriptBundle` | Das Bündel ist beschädigt oder abgeschnitten. | Baue es neu oder kopiere es noch einmal. |
| `Truncated bytecode for class <Name>` | Das Bündel ist beschädigt oder abgeschnitten. | Baue es neu oder kopiere es noch einmal. |
| `Corrupt CompiledScriptBundle data: <Ursache>` | Das Bündel ist beschädigt oder abgeschnitten. | Baue es neu oder kopiere es noch einmal. |
| `Out-of-bounds <Label>: <Wert>` | Das Bündel ist beschädigt oder abgeschnitten. | Baue es neu oder kopiere es noch einmal. |
| `label '<Name>' bereits definiert in <Datei>:<Zeilennummer>` | Zwei Labels haben denselben Namen. | Benenne eines um. |
| `unaufgelöste <Art>-Referenz '<Ziel>'` | Ein Ziel wird genannt, aber nirgends angelegt. | Lege es an oder korrigiere den Namen. |
| `targetLanguage must not be blank` | Beim Export der Übersetzung fehlt die Sprache (nur Java-API). | Übergib ein Sprachkürzel wie `en`. |
| `Keine Nodes in der Yarn-Datei` | Die Datei enthält keinen Knoten. | Prüfe, ob es eine Yarn-Datei ist. |
| `Doppelter Node-Titel: <Titel>` | Zwei Knoten haben denselben Titel. | Benenne einen um. |
| `Node ohne '---' nach den Kopfzeilen` | Nach den Kopfzeilen fehlt `---`. | Ergänze die Zeile `---`. |
| `Node ohne '---' nach den Kopfzeilen (Zeile <Zeilennummer>)` | Nach den Kopfzeilen fehlt `---`. | Ergänze die Zeile `---`. |
| `Node ohne title (Zeile <Zeilennummer>)` | Dem Knoten fehlt `title:`. | Ergänze die Kopfzeile. |
| `Node '<Titel>' nicht mit '===' beendet` | Am Ende des Knotens fehlt `===`. | Ergänze die Zeile `===`. |
| `Zeile <Zeilennummer>: <<<Befehl>>> ohne <<if>>` | `<<elseif>>`, `<<else>>` oder `<<endif>>` steht ohne `<<if>>`. | Ergänze `<<if>>` davor oder lösche den Befehl. |
| `Zeile <Zeilennummer>: ungültiges <<set>>: <Text>` | Der Befehl `<<set>>` ist unvollständig. | Schreibe `<<set $name to wert>>`. |
| `Zeile <Zeilennummer>: ungültiges <<declare>>: <Text>` | Der Befehl `<<declare>>` ist unvollständig. | Schreibe `<<declare $name = wert>>`. |
| `Zeile <Zeilennummer>: <<if>> ohne <<endif>>` | Der Bedingungsblock endet nicht. | Ergänze `<<endif>>`. |
| `Zeile <Zeilennummer>: <<else>> ohne <<endif>>` | Der Bedingungsblock endet nicht. | Ergänze `<<endif>>`. |
| `Zeile <Zeilennummer>: Node-Kopfzeile erwartet: <Ausdruck>` | Im Kopf des Knotens steht keine Zeile `name: wert`. | Korrigiere die Kopfzeile. |
| `Zeile <Zeilennummer>: Befehl ohne schließendes '>>': <Ausdruck>` | Ein Befehl endet nicht mit `>>`. | Ergänze `>>`. |
| `Ungültige .ink.json: <Ursache>` | Die Datei ist kein gültiges JSON. | Übersetze die Ink-Datei neu mit inklecate. |
| `Keine kompilierte Ink-Story (inkVersion/root fehlt)` | Das JSON ist keine übersetzte Ink-Geschichte. | Nutze die Ausgabe von inklecate, nicht die `.ink`-Datei. |

## Laufzeit: Skript und Ausdrücke

Diese Fehler treten erst auf, wenn das Spiel die Stelle erreicht.

| Meldung | Ursache | Korrektur |
| :--- | :--- | :--- |
| `Cannot choose menu option when runtime status is <Status>` | Eine Auswahl wurde getroffen, obwohl kein Menü offen ist (Java-API). | Prüfe vorher den Status der Laufzeit. |
| `Menu option index out of range: <Index>` | Die Nummer der Auswahl gibt es nicht (Java-API). | Nutze eine Nummer ab 0 bis zur letzten Auswahl. |
| `Menu option <Index> ('<Text>') is disabled or hidden` | Die gewählte Auswahl ist gesperrt oder verborgen. | Wähle eine freie Auswahl. |
| `Cannot submit input when runtime status is <Status>` | Eine Eingabe wurde gesendet, obwohl keine offen ist (Java-API). | Prüfe vorher den Status der Laufzeit. |
| `maxLoopIterations must be >= 1` | Die Grenze für Schleifen ist kleiner als 1 (Java-API). | Übergib mindestens 1. |
| `Exceeded maximum consecutive non-blocking steps (100000) near label '<Label>' index <Index>` | 100000 Anweisungen liefen ohne Pause, meist springen Labels im Kreis. | Baue Dialog, Menü oder `pause` in den Kreis ein. |
| `While loop exceeded maximum iterations (1000) near label '<Label>'` | Die Bedingung von `while` wird nicht falsch. | Ändere im Rumpf eine Variable der Bedingung. Die Grenze liegt bei 1000 Durchläufen. |
| `No host handler for '<Namensraum>.<Befehl>' at <Datei>:<Zeilennummer>` | Das Programm, das das Spiel startet, kennt den Host-Befehl nicht. | Melde den Befehl in Java an oder lösche die Zeile. |
| `Repeat loop count (<Anzahl>) exceeds limit (1000)` | `repeat` hat eine zu große Zahl. | Nutze höchstens 1000. |
| `Unsupported AST statement type: <Klasse>` | Interner Fehler: Die Laufzeit kennt die Anweisung nicht. | Melde den Fehler mit deinem Skript. |
| `Exceeded maximum steps inside callback label '<Label>'` | Ein Label, das von einem Ereignis gerufen wird, endet nicht. | Beende das Label mit `return`. |
| `Error executing VJava block '<Block>' (<Datei>:<Zeilennummer>): <Ursache>` | Dein Java-Block hat eine Ausnahme geworfen. | Behebe die Ursache am Ende der Meldung. |
| `Unknown script label: '<Label>'` | Das Ziel eines Sprungs gibt es nicht, oft bei `jump expression`. | Lege das Label an oder prüfe den Wert des Ausdrucks. |
| `Call stack overflow: maximum recursion depth 128 exceeded at label '<Label>'` | `call` ist mehr als 128 Ebenen tief. Meist ruft sich ein Label selbst auf. | Beende Labels mit `return` oder nutze `jump`. |
| `Expression must not be null or blank` | Der Ausdruck ist leer. | Schreibe eine Bedingung oder einen Wert. |
| `Unterminated string literal at position <Position> in: <Ausdruck>` | Eine Zeichenkette im Ausdruck endet nicht. | Ergänze das Anführungszeichen. |
| `Unexpected character '<Zeichen>' at position <Position> in: <Ausdruck>` | Das Zeichen ist in Ausdrücken nicht erlaubt. | Lösche es oder setze es in eine Zeichenkette. |
| `Unexpected token '<Token>' at position <Position> in expression: <Ausdruck>` | Nach dem fertigen Ausdruck folgt noch ein Token. | Lösche es oder ergänze einen Operator. |
| `Expected ':' in ternary expression, found '<Token>' at position <Position> in expression: <Ausdruck>` | Bei `? :` fehlt der Doppelpunkt. | Schreibe `bedingung ? a : b`. |
| `Expected '..' in range expression '<value> in <low>..<high>' at position <Position> in expression: <Ausdruck>` | Beim Bereich fehlt `..`. | Schreibe `wert in 1..10`. |
| `Expected 'and' in range expression '<value> between <low> and <high>' at position <Position> in expression: <Ausdruck>` | Beim Bereich fehlt `and`. | Schreibe `wert between 1 and 10`. |
| `Expected field or method name after '.', found '<Token>' at position <Position> in expression: <Ausdruck>` | Nach dem Punkt fehlt der Name. | Ergänze Feld oder Methode. |
| `Expected '(' after 'get?', found '<Token>' at position <Position> in expression: <Ausdruck>` | Nach `get?` fehlt die Klammer. | Schreibe `liste.get?(0)`. |
| `get?() expects exactly one argument at position <Position> in expression: <Ausdruck>` | `get?` hat kein oder mehrere Argumente. | Übergib genau einen Index. |
| `Expected ']' after slice expression, found '<Token>' at position <Position> in expression: <Ausdruck>` | Eine eckige Klammer ist offen. | Ergänze `]`. |
| `Expected ']' after index expression, found '<Token>' at position <Position> in expression: <Ausdruck>` | Eine eckige Klammer ist offen. | Ergänze `]`. |
| `Expected ')' after method arguments, found '<Token>' at position <Position> in expression: <Ausdruck>` | Eine runde Klammer ist offen. | Ergänze `)`. |
| `flag() erwartet genau einen Namen` | `flag()` hat keinen Namen, mehrere Namen oder einen Wert, der kein Text ist. | Schreibe `flag("name")`. |
| `Expected '(' after 'new <Klasse>', found '<Token>' at position <Position> in expression: <Ausdruck>` | Nach dem Klassennamen hinter `new` fehlt `(`. | Schreibe `new Klasse()`. |
| `Expected matching ')', found '<Token>' at position <Position> in expression: <Ausdruck>` | Eine runde Klammer ist offen. | Ergänze `)`. |
| `Expected closing ']' in list literal, found '<Token>' at position <Position> in expression: <Ausdruck>` | Eine eckige Klammer ist offen. | Ergänze `]`. |
| `Expected ':' in map literal, found '<Token>' at position <Position> in expression: <Ausdruck>` | In einer Map fehlt der Doppelpunkt. | Schreibe `{"schlüssel": wert}`. |
| `Expected closing '}' in map literal, found '<Token>' at position <Position> in expression: <Ausdruck>` | Eine geschweifte Klammer ist offen. | Ergänze `}`. |
| `Expected expression near '<Token>' at position <Position> in expression: <Ausdruck>` | An der Stelle fehlt ein Wert. | Ergänze ihn. |
| `flag() erwartet einen Text als Namen` | `flag()` hat keinen Namen, mehrere Namen oder einen Wert, der kein Text ist. | Schreibe `flag("name")`. |
| `Unsupported unary operator: <Operator>` | Den Operator gibt es nicht. | Nutze einen Operator der Sprache. |
| `Unsupported binary operator: <Operator>` | Den Operator gibt es nicht. | Nutze einen Operator der Sprache. |
| `Unknown function or class '<Name>'` | Die Funktion oder Klasse gibt es nicht. | Korrigiere den Namen oder importiere die Klasse mit `@Java import`. |
| `Cannot index into null value` | Vor der eckigen Klammer steht ein leerer Wert. | Prüfe vorher auf `null`. |
| `Type <Klasse> does not support indexing` | Der Wert ist keine Liste, keine Map und kein Text. | Nutze eckige Klammern nur bei diesen Typen. |
| `Range too large: <Größe>` | Der Zahlenbereich ist zu groß. | Verkleinere ihn. |
| `Only lists and strings can be sliced` | Ein Ausschnitt `[a:b]` geht nur bei Listen und Texten. | Wandle den Wert vorher um. |
| `get?() requires a list` | `get?` steht an einem Wert, der keine Liste ist. | Nutze es nur bei Listen. |
| `Index <Position> out of bounds for length <Länge>` | Die Liste oder der Text hat diese Stelle nicht. | Prüfe die Länge oder nutze `get?`. |
| `Operator '<Operator>' requires numeric operand, got null` | Ein Rechenzeichen bekommt einen Wert, der keine Zahl ist. | Prüfe den Startwert der Variable. |
| `Operator '<Operator>' requires numeric operand, got <Klasse> (<Wert>)` | Ein Rechenzeichen bekommt einen Wert, der keine Zahl ist. | Prüfe den Startwert der Variable. |
| `Division by zero` | Der Teiler ist 0. | Prüfe den Teiler vorher. |
| `Modulo by zero` | Bei `%` steht rechts eine 0. | Prüfe den Wert vorher. |
| `Cannot compare null values: <Wert> vs <Wert>` | Bei `<`, `>`, `<=` oder `>=` ist ein Wert leer. | Gib der Variable einen Startwert. |
| `Incompatible types for relational comparison: <Klasse> and <Klasse>` | Es werden Werte verschiedener Typen der Größe nach verglichen. | Vergleiche Zahlen mit Zahlen und Text mit Text. |
| `Sandbox blocked reflection access to Class '<Klasse>' during <Vorgang>` | Der Zugriff ist in der Sandbox gesperrt. | Nutze nur Felder und Methoden deiner Klassen und der Engine-API. |
| `Sandbox blocked restricted type '<Klasse>' during <Vorgang>` | Der Zugriff ist in der Sandbox gesperrt. | Nutze nur Felder und Methoden deiner Klassen und der Engine-API. |
| `Sandbox blocked restricted return value of type '<Klasse>' from <Stelle>` | Der Zugriff ist in der Sandbox gesperrt. | Nutze nur Felder und Methoden deiner Klassen und der Engine-API. |
| `Cannot access member '<Mitglied>' on null` | Vor dem Punkt steht ein leerer Wert. | Prüfe vorher auf `null`. |
| `Sandbox blocked restricted member access '<Mitglied>' on <Klasse>` | Der Zugriff ist in der Sandbox gesperrt. | Nutze nur Felder und Methoden deiner Klassen und der Engine-API. |
| `Sandbox blocked reflection accessor '<Name>' on <Klasse>` | Der Zugriff ist in der Sandbox gesperrt. | Nutze nur Felder und Methoden deiner Klassen und der Engine-API. |
| `Failed invoking accessor '<Name>' on <Klasse>` | Die aufgerufene Methode hat selbst einen Fehler ausgelöst. | Suche die Ursache in der Methode. |
| `Unknown member '<Mitglied>' on type <Klasse>` | Der Typ hat kein solches Feld. | Korrigiere den Namen. |
| `Cannot invoke method '<Methode>' on null` | Vor dem Punkt steht ein leerer Wert. | Prüfe vorher auf `null`. |
| `Sandbox blocked reflection/restricted method '<Methode>' on <Klasse>` | Der Zugriff ist in der Sandbox gesperrt. | Nutze nur Felder und Methoden deiner Klassen und der Engine-API. |
| `No matching method '<Methode>' with <Anzahl> argument(s) on <Klasse>` | Es gibt keine Methode mit diesem Namen und dieser Zahl von Argumenten. | Korrigiere Namen oder Argumente. |
| `Error invoking method '<Methode>' on <Klasse>: <Ursache>` | Die aufgerufene Methode hat selbst einen Fehler ausgelöst. | Suche die Ursache in der Methode. |
| `Unknown 3D id '<Name>' (not placed) at <Datei>:<Zeilennummer>` | Das 3D-Objekt steht nicht in der Welt. | Setze es vorher mit `spawn3d`. |
| `Unknown 3D id '<Id>' (not placed) at <Datei>:<Zeilennummer>` | Das 3D-Objekt steht nicht in der Welt. | Setze es vorher mit `spawn3d`. |
| `Unknown 3D property '<Eigenschaft>' of '<Id>' at <Datei>:<Zeilennummer>` | Das Objekt hat diese Eigenschaft nicht. | Nutze eine Eigenschaft, die `set3d` kennt. |
| `Unknown <Art> '<Name>' at <Datei>:<Zeilennummer>` | Objekt oder Raum ist nicht deklariert. | Ergänze `object3d` oder `room3d`. |
| `Unknown light3d id '<Id>' at <Datei>:<Zeilennummer>` | Das Licht wird ausgeschaltet, ist aber nicht an. | Prüfe die Id bei `light3d`. |
| `Unknown zone3d id '<Id>' at <Datei>:<Zeilennummer>` | Die Zone wird entfernt, ist aber nicht da. | Prüfe die Id bei `zone3d`. |
| `Unknown 3D id '<Id>' at <Datei>:<Zeilennummer>` | Das 3D-Objekt steht nicht in der Welt. | Setze es vorher mit `spawn3d`. |
| `Invalid 3D value '<Ausdruck>': <Ursache> at <Datei>:<Zeile>` | Der Ausdruck lässt sich nicht berechnen. | Behebe die Ursache aus der Meldung. |
| `Expected a number for '<Angabe>', got <Wert> at <Datei>:<Zeilennummer>` | Der Ausdruck liefert keine Zahl. | Prüfe die Variable. |
| `Expected true or false for '<Angabe>', got <Wert> at <Datei>:<Zeilennummer>` | Der Ausdruck liefert keinen Wahrheitswert. | Prüfe die Variable. |
| `Expected colour '#rrggbb', got '<Farbe>' at <Datei>:<Zeilennummer>` | Die Farbe hat nicht die Form `#rrggbb`. | Schreibe sechs Hex-Ziffern. |
| `Asset nicht gefunden: <Pfad>` | Die Modelldatei gibt es nicht. | Lege sie unter `assets/` ab oder korrigiere den Pfad. |
| `Kollisionsmodell '<Pfad>': <Ursache>` | Das Modell für die Kollision lässt sich nicht laden. | Prüfe Datei und Format des Modells. |

## Laufzeit: Kernsprache

| Meldung | Ursache | Korrektur |
| :--- | :--- | :--- |
| `Vertrag verletzt: <Art> (<Datei>:<Zeilennummer>)` | Eine Vorbedingung oder Nachbedingung ist nicht erfüllt (`ContractViolationException`). | Prüfe die Werte beim Aufruf. |
| `Vertrag verletzt: refinement (<Datei>:<Zeilennummer>)` | Eine Zahl liegt außerhalb des Bereichs ihres Typs (`ContractViolationException`). | Begrenze den Wert vorher. |
| `Vertrag verletzt: NonEmptyList (<core>:0)` | Eine leere Liste kommt an, wo `NonEmptyList` verlangt ist (`ContractViolationException`). | Prüfe die Liste vorher. |
| `vJava-Übersetzung fehlgeschlagen: <Diagnosen>` | Der Code hat Fehler beim Übersetzen. Darunter steht pro Fehler eine Zeile. | Behebe die genannten Fehler. |
| `Unbekanntes Symbol <Modul>::<Name>` | Der Name ist zur Laufzeit unbekannt. | Prüfe Namen und Modul. |
| `<Name> erwartet <Anzahl> Argumente` | Die Funktion bekommt zu viele oder zu wenige Argumente. | Passe den Aufruf an. |
| `Wert ist nicht aufrufbar: <Wert>` | Der Wert ist keine Funktion. | Rufe nur Funktionen auf. |
| `'await' außerhalb einer Coroutine in <Name>` | `await` steht an einer verbotenen Stelle. | Nutze `await` nur als eigene Anweisung in `async def`. |
| `Coroutine <Name> wird bereits erwartet` | Zwei Stellen warten auf dieselbe Coroutine. | Warte nur an einer Stelle. |
| `Wert ist nicht erwartbar: <Wert>` | Hinter `await` steht ein Wert, auf den man nicht warten kann. | Warte auf Aufrufe von `async def`, auf `sleep(1.0)` oder `frame()`. |
| `Keine Top-Level-Funktion: <Name>` | Der Name ist zur Laufzeit unbekannt. | Prüfe Namen und Modul. |
| `Kein Await vor Op <Nummer> in <Name>` | Interner Fehler des Interpreters. | Melde den Fehler mit deinem Skript. |
| `<Modul>::<Funktion> ist keine 'async def'` | Eine normale Funktion wird als Coroutine gestartet. | Mache sie zu `async def`. |
| `'<Name>' ist noch nicht initialisiert` | Eine globale Variable wird vor ihrer Deklaration gelesen. | Verschiebe die Deklaration nach oben. |
| `Wert ist nicht aufrufbar: <Zeichen>` | Der Wert ist keine Funktion. | Rufe nur Funktionen auf. |
| `Methode '<Name>' ist für '<Schlüssel>' nicht implementiert (im impl nur als Signatur vorhanden)` | Das `impl` nennt nur die Signatur der Methode. | Ergänze den Rumpf. |
| `Operator <Operator> nicht für String definiert` | Der Operator gilt nicht für Text. | Bei Text gehen nur `+` und Vergleiche. Wandle den Text sonst vorher um. |
| `Operator <Operator> nicht anwendbar auf <Wert>, <Wert>` | Der Operator passt nicht zu den Werten. | Wandle beide Werte in denselben Typ um. |
| `Kein passender match-Zweig für <Wert>` | Kein Zweig passt zum Wert. | Ergänze einen Zweig `_`. |
| `Unbekannte Variable '<Name>'` | Der Name ist zur Laufzeit unbekannt. | Prüfe Namen und Modul. |
| `Variable '<Name>' wird eingefangen, liegt aber nicht in einer Cell (interner Fehler)` | Interner Fehler des Interpreters. | Melde den Fehler mit deinem Skript. |
| `'await' an unzulässiger Position` | `await` steht an einer verbotenen Stelle. | Nutze `await` nur als eigene Anweisung in `async def`. |
| `Unzugängliches Symbol <Modul>.<Name> (<Ursache>)` | Das Modul gibt den Namen nicht frei. | Setze `pub` davor oder korrigiere den Namen. |
| `Unbekannter Konstruktor <Name>` | Der Name ist zur Laufzeit unbekannt. | Prüfe Namen und Modul. |
| `Unbekannter Bezeichner '<Name>'` | Der Name ist zur Laufzeit unbekannt. | Prüfe Namen und Modul. |
| `<Konstruktor> erwartet <Soll> Felder, erhalten <Soll>` | Ein Wert wird mit falscher Zahl von Feldern erzeugt. | Gib für jedes Feld einen Wert an. |
| `<Konstruktor> hat kein Feld '<Feld>'` | Das Feld gibt es nicht. | Korrigiere den Namen. |
| `<Konstruktor> ist unveränderlich` | Der Wert ist fest. | Erzeuge einen neuen Wert oder nutze `struct`. |
| `Kanalkapazität darf nicht negativ sein: <Wert>` | Die Größe des Kanals ist negativ. | Nutze 0 oder mehr. |
| `send auf einem geschlossenen Kanal` | Es wird in einen geschlossenen Kanal gesendet. | Sende vor dem Schließen. |
| `Kanal wurde während eines wartenden send geschlossen` | Der Kanal wurde geschlossen, während ein `send` wartete. | Schließe den Kanal erst nach dem letzten `send`. |
| `await_race: kein Task wurde erfolgreich beendet` | Alle Aufgaben in `await_race` sind gescheitert. | Fange Fehler in den Aufgaben ab. |
| `Task '<Name>' ist bereits gestartet oder gebunden` | Dieselbe Aufgabe wird zweimal gestartet. | Starte sie nur einmal. |
| `Coroutine <Name> ist keinem Scheduler zugeordnet` | Die Coroutine wurde nie gestartet. | Starte sie über den Scheduler. |
| `Task '<Name>' wurde abgebrochen` | Die Aufgabe wurde abgebrochen. | Prüfe, wer sie abbricht, oder fange den Fehler ab. |
| `Coroutine <Name> ist noch nicht beendet` | Das Ergebnis wird zu früh gelesen. | Warte mit `await`. |
| `Coroutine ist bereits registriert` | Die Coroutine ist schon angemeldet. | Melde sie nur einmal an. |
| `<Ausnahme aus einer Coroutine>` | Eine Coroutine wurde durch eine Ausnahme beendet. Die Meldung enthält Klasse und Text dieser Ausnahme. | Behebe die Ursache aus der Meldung. |
| `Coroutine <Name> hat einen Closure-Frame` | Die laufende Coroutine enthält Werte, die sich nicht speichern lassen. | Speichere erst, wenn die Coroutine fertig ist. |
| `Schnappschuss passt nicht zu <Funktion>` | Der Spielstand passt nicht mehr zum Skript. | Starte die Szene neu. |
| `Nicht serialisierbarer Coroutine-Wert: <Wert>` | Die laufende Coroutine enthält Werte, die sich nicht speichern lassen. | Speichere erst, wenn die Coroutine fertig ist. |

## Laufzeit: Spielstände

| Meldung | Ursache | Korrektur |
| :--- | :--- | :--- |
| `autoSaveSlotCount must be >= 1, got <Wert>` | Das Programm übergibt eine ungültige Zahl (nur Java-API). | Übergib einen Wert im erlaubten Bereich. |
| `Thumbnail dimensions must be positive, got <Breite>x<Höhe>` | Das Programm übergibt eine ungültige Zahl (nur Java-API). | Übergib einen Wert im erlaubten Bereich. |
| `Expected <Anzahl> RGBA bytes for <Breite>x<Höhe>, got <Anzahl>` | Das Programm übergibt eine ungültige Zahl (nur Java-API). | Übergib einen Wert im erlaubten Bereich. |
| `STBImageWrite.stbi_write_png_to_func failed to encode PNG` | Das Vorschaubild ließ sich nicht erzeugen. | Speichere erneut. Prüfe den Grafiktreiber, wenn es bleibt. |
| `pageIndex must be >= 0, got <Wert>` | Das Programm übergibt eine ungültige Zahl (nur Java-API). | Übergib einen Wert im erlaubten Bereich. |
| `slotsPerPage must be > 0, got <Wert>` | Das Programm übergibt eine ungültige Zahl (nur Java-API). | Übergib einen Wert im erlaubten Bereich. |
| `slotIndexInPage out of bounds: <Wert>` | Das Programm übergibt eine ungültige Zahl (nur Java-API). | Übergib einen Wert im erlaubten Bereich. |
| `Failed to serialize save slot '<Slot>': <Ursache>` | Der Spielstand ließ sich nicht umwandeln. Die Ursache steht in der Meldung. | Entferne den Wert, der sich nicht speichern lässt. |
| `<Pfad> (NoSuchFileException)` | Den Spielstand gibt es nicht. | Prüfe vorher, ob der Platz belegt ist. |
| `Failed to deserialize save slot '<Slot>': <Ursache>` | Der Spielstand ist beschädigt oder passt nicht zur Version. | Lade einen anderen Platz. |
| `Failed to parse metadata for save slot '<Slot>': <Ursache>` | Der Spielstand ist beschädigt oder passt nicht zur Version. | Lade einen anderen Platz. |
| `slotId must not be null or blank` | Der Name des Speicherplatzes ist leer oder enthält verbotene Zeichen. | Nutze Buchstaben, Ziffern, `.`, `_` und `-`, höchstens 128 Zeichen. |
| `Invalid save slotId: '<Slot>'` | Der Name des Speicherplatzes ist leer oder enthält verbotene Zeichen. | Nutze Buchstaben, Ziffern, `.`, `_` und `-`, höchstens 128 Zeichen. |
| `slotId escapes saves directory: '<Slot>'` | Der Name des Speicherplatzes ist leer oder enthält verbotene Zeichen. | Nutze Buchstaben, Ziffern, `.`, `_` und `-`, höchstens 128 Zeichen. |
| `Invalid save slot root JSON in <Datei>` | Die Datei ist kein gültiger Spielstand oder nicht lesbar. | Prüfe Rechte und lade einen anderen Platz. |
| `Failed to read save file <Datei>: <Ursache>` | Die Datei ist kein gültiger Spielstand oder nicht lesbar. | Prüfe Rechte und lade einen anderen Platz. |
| `Cyclic reference while saving <Klasse>` | Ein Objekt enthält sich über Umwege selbst. | Speichere statt des Objekts eine Id. |
| `Project class outside of a project session: '<Name>'` | Ein Spielstand mit eigenen Klassen wird ohne laufendes Projekt gelesen. | Lade ihn im Spiel. |
| `Circular object reference detected while serializing <Klasse>` | Ein Objekt enthält sich über Umwege selbst. | Speichere statt des Objekts eine Id. |
| `Cannot access field '<Name>' on <Klasse>` | Java erlaubt den Zugriff auf das Feld nicht. | Nutze eine öffentliche Klasse mit einfachen Feldern. |
| `Unsupported encoded __ktype: <Typ>` | Der Spielstand enthält einen unbekannten Datentyp. | Nutze eine passende Version der Engine. |
| `Class is not an enum: <Klasse>` | Die Klasse war früher ein `enum`. | Stelle das `enum` wieder her. |
| `Failed to instantiate <Klasse> via no-arg constructor` | Die Klasse lässt sich nicht aus dem Spielstand aufbauen. | Ergänze einen Konstruktor ohne Parameter oder stelle die alten Felder wieder her. |
| `No constructors declared on <Klasse>` | Die Klasse lässt sich nicht aus dem Spielstand aufbauen. | Ergänze einen Konstruktor ohne Parameter oder stelle die alten Felder wieder her. |
| `Failed to reconstruct custom object of type <Klasse>` | Die Klasse lässt sich nicht aus dem Spielstand aufbauen. | Ergänze einen Konstruktor ohne Parameter oder stelle die alten Felder wieder her. |
| `Failed to instantiate record <Name>` | Die Klasse lässt sich nicht aus dem Spielstand aufbauen. | Ergänze einen Konstruktor ohne Parameter oder stelle die alten Felder wieder her. |
| `No canonical constructor with parameter names on <Name>` | Die Klasse lässt sich nicht aus dem Spielstand aufbauen. | Ergänze einen Konstruktor ohne Parameter oder stelle die alten Felder wieder her. |
| `Disallowed __vjavaClass not on allowlist: '<Klasse>'` | Der Spielstand nennt eine Klasse, die nicht erlaubt ist. Das schützt vor gefälschten Dateien. | Speichere nur einfache Werte oder Klassen deines Projekts. |
| `Cannot resolve saved class '<Klasse>'` | Der Spielstand nennt eine Klasse, die es nicht mehr gibt. | Stelle sie wieder her. |
| `Cannot resolve component class '<Name>'` | Der Spielstand nennt eine Klasse, die es nicht mehr gibt. | Stelle sie wieder her. |
| `KST2-Länge ungültig: <Länge>` | Der Spielstand ist beschädigt oder verändert (`CorruptSaveHeaderException`). | Lade einen anderen Platz. |
| `Header-CRC32C stimmt nicht` | Der Spielstand ist beschädigt oder verändert (`CorruptSaveHeaderException`). | Lade einen anderen Platz. |
| `Magic-Bytes sind nicht KST2` | Der Spielstand ist beschädigt oder verändert (`CorruptSaveHeaderException`). | Lade einen anderen Platz. |
| `Unbekannte Formatversion oder Flags` | Der Spielstand stammt aus einer anderen Version (`CorruptSaveHeaderException`). | Nutze die passende Version. |
| `Reservierte Header-Bytes sind nicht 0` | Der Spielstand ist beschädigt oder verändert (`CorruptSaveHeaderException`). | Lade einen anderen Platz. |
| `Payload-Länge passt nicht zum Container` | Der Spielstand ist beschädigt oder verändert (`CorruptSaveHeaderException`). | Lade einen anderen Platz. |
| `Payload-CRC32C stimmt nicht` | Der Spielstand ist beschädigt oder verändert (`CorruptSaveHeaderException`). | Lade einen anderen Platz. |
| `Payload nicht dekodierbar: <Ursache>` | Der Spielstand ist beschädigt oder verändert (`CorruptSaveHeaderException`). | Lade einen anderen Platz. |
| `Payload enthält überzählige Bytes` | Der Spielstand ist beschädigt oder verändert (`CorruptSaveHeaderException`). | Lade einen anderen Platz. |
| `Nicht unterstützter KStateV2-Werttyp: <Klasse>` | Der Wert lässt sich in diesem Format nicht speichern. | Nutze Zahlen, Text, Wahrheitswerte, Listen oder Maps. |
| `Unbekanntes Typ-Tag <Tag>` | Die Daten sind beschädigt. | Lade einen anderen Platz. |
| `Varint überläuft` | Die Daten sind beschädigt. | Lade einen anderen Platz. |
| `Varint zu lang` | Die Daten sind beschädigt. | Lade einen anderen Platz. |
| `master key must be 32 bytes` | Der Schlüssel hat nicht 32 Byte (nur Java-API). | Übergib genau 32 Byte. |
| `stream closed` | Es wird nach dem Schließen geschrieben (nur Java-API). | Schließe den Strom erst am Ende. |
| `chunk encryption failed` | Verschlüsseln oder Entschlüsseln ist gescheitert. | Prüfe die Java-Laufzeit. |
| `missing or corrupt stream header` | Die verschlüsselte Datei ist verändert, abgeschnitten, oder der Schlüssel ist falsch (`StreamTamperException`). | Nutze eine unveränderte Kopie und den richtigen Schlüssel. |
| `stream truncated before final chunk <Index>` | Die verschlüsselte Datei ist verändert, abgeschnitten, oder der Schlüssel ist falsch (`StreamTamperException`). | Nutze eine unveränderte Kopie und den richtigen Schlüssel. |
| `authentication failed at chunk <Index> (unexpected end of stream)` | Die verschlüsselte Datei ist verändert, abgeschnitten, oder der Schlüssel ist falsch (`StreamTamperException`). | Nutze eine unveränderte Kopie und den richtigen Schlüssel. |
| `authentication failed at chunk <Index>` | Die verschlüsselte Datei ist verändert, abgeschnitten, oder der Schlüssel ist falsch (`StreamTamperException`). | Nutze eine unveränderte Kopie und den richtigen Schlüssel. |
| `chunk decryption failed` | Verschlüsseln oder Entschlüsseln ist gescheitert. | Prüfe die Java-Laufzeit. |

## Laufzeit: Archive (.vpak, .vpatch)

| Meldung | Ursache | Korrektur |
| :--- | :--- | :--- |
| `Project directory does not exist or is not a directory: <Pfad>` | Der Projektordner fehlt. | Prüfe den Pfad. |
| `Invalid VPAK archive (too small): <Pfad>` | Die Datei ist kein `.vpak`-Archiv. | Prüfe den Pfad. |
| `Invalid VPAK magic header in <Pfad>` | Die Datei ist kein `.vpak`-Archiv. | Prüfe den Pfad. |
| `Unsupported VPAK format version: <Version>` | Das Archiv hat eine unbekannte Version. | Packe es neu oder nutze eine passende Engine. |
| `Corrupt VPAK header metadata in <Pfad>` | Das Archiv ist beschädigt oder abgeschnitten. | Kopiere es noch einmal oder packe es neu. |
| `Encrypted VPAK archive requires a decryption key (--vpak-key).` | Das Archiv ist verschlüsselt, aber es fehlt der Schlüssel. | Übergib `--vpak-key`. |
| `VPAK table of contents exceeds maximum buffer size` | Das Archiv ist beschädigt oder abgeschnitten. | Kopiere es noch einmal oder packe es neu. |
| `VPAK integrity/decryption error: invalid key or corrupt TOC in <Pfad>` | Der Schlüssel ist falsch, oder das Archiv ist beschädigt. | Prüfe zuerst den Schlüssel. |
| `VPAK decryption error: wrong decryption key or corrupted archive TOC in <Pfad>` | Der Schlüssel ist falsch, oder das Archiv ist beschädigt. | Prüfe zuerst den Schlüssel. |
| `Truncated VPAK table of contents at entry <Position>` | Das Archiv ist beschädigt oder abgeschnitten. | Kopiere es noch einmal oder packe es neu. |
| `Invalid VPAK entry path length at entry <Position>` | Das Archiv ist beschädigt oder abgeschnitten. | Kopiere es noch einmal oder packe es neu. |
| `Truncated VPAK entry metadata for '<Pfad>'` | Das Archiv ist beschädigt oder abgeschnitten. | Kopiere es noch einmal oder packe es neu. |
| `Corrupt VPAK offsets/sizes for entry '<Pfad>'` | Das Archiv ist beschädigt oder abgeschnitten. | Kopiere es noch einmal oder packe es neu. |
| `Corrupt trailing bytes in VPAK table of contents: <Pfad>` | Das Archiv ist beschädigt oder abgeschnitten. | Kopiere es noch einmal oder packe es neu. |
| `Entry not found in VPAK archive: <Pfad>` | Die Datei ist nicht im Archiv. | Prüfe Pfad und Schreibweise und packe neu. |
| `Entry exceeds single-array size limit: <Pfad>` | Die Datei ist zu groß, um sie auf einmal zu lesen. | Teile die Datei auf. |
| `CRC32 integrity check failed for VPAK entry '<Pfad>' (expected=<Wert>, actual=<Wert>)` | Der Inhalt passt nicht zur Prüfsumme oder Größe. | Packe das Archiv neu. |
| `Blocked unsafe VPAK entry path outside targetDir: <Pfad>` | Ein Eintrag will außerhalb des Zielordners schreiben. | Nutze das Archiv nicht. Hole es aus einer sicheren Quelle. |
| `VpakArchive is already closed` | Das Archiv wird nach dem Schließen gelesen (nur Java-API). | Öffne es neu. |
| `Decompressed size mismatch for VPAK entry '<Pfad>'` | Der Inhalt passt nicht zur Prüfsumme oder Größe. | Packe das Archiv neu. |
| `Truncated decompressed data for VPAK entry '<Pfad>' (expected <Anzahl> bytes, got <Anzahl>)` | Das Archiv ist beschädigt oder abgeschnitten. | Kopiere es noch einmal oder packe es neu. |
| `Corrupt compressed data for VPAK entry '<Pfad>': <Ursache>` | Das Archiv ist beschädigt oder abgeschnitten. | Kopiere es noch einmal oder packe es neu. |
| `Unexpected end of VPAK file at offset <Position>` | Das Archiv ist beschädigt oder abgeschnitten. | Kopiere es noch einmal oder packe es neu. |
| `SHA-256 unavailable for VPAK encryption` | Der Java-Laufzeit fehlt ein Verfahren zum Verschlüsseln. | Nutze ein vollständiges JDK. |
| `VPAK AES-CTR cipher failure: <Ursache>` | Der Java-Laufzeit fehlt ein Verfahren zum Verschlüsseln. | Nutze ein vollständiges JDK. |
| `Nur .vpak v3 kann versiegelt werden: <Pfad>` | Nur Archive der Version 3 lassen sich versiegeln. | Packe das Archiv im Format v3. |
| `Archiv ist nicht versiegelt, Wurzel aber erwartet` | Das Spiel erwartet ein versiegeltes Archiv (`VpakIntegrityException`). | Versiegle das Archiv oder erwarte keine Wurzel. |
| `Merkle-Kopf abgeschnitten` | Kopf oder Wurzel des Siegels stimmt nicht (`VpakIntegrityException`). | Hole das Archiv neu. |
| `Merkle-Kopf passt nicht zur Dateigröße` | Kopf oder Wurzel des Siegels stimmt nicht (`VpakIntegrityException`). | Hole das Archiv neu. |
| `Merkle-Wurzel stimmt nicht` | Kopf oder Wurzel des Siegels stimmt nicht (`VpakIntegrityException`). | Hole das Archiv neu. |
| `SHA-256 nicht verfügbar` | Der Java-Laufzeit fehlt SHA-256. | Nutze ein vollständiges JDK. |
| `Unerwartetes Dateiende bei <Position>` | Das Archiv ist abgeschnitten. | Hole es neu. |
| `Block <Block> (Offset <Position>) manipuliert` | Ein Teil des Archivs wurde verändert (`VpakIntegrityException`). | Hole das Archiv neu. |
| `transferTo umginge die Prüfung` | Der Aufruf würde die Prüfung umgehen (nur Java-API). | Lies die Daten mit `read`. |
| `Mapping umginge die Prüfung` | Der Aufruf würde die Prüfung umgehen (nur Java-API). | Lies die Daten mit `read`. |
| `Keine Sperren auf der Nutzdaten-Sicht` | Der Aufruf würde die Prüfung umgehen (nur Java-API). | Lies die Daten mit `read`. |
| `Keine VPAK-Datei: <Datei>` | Die Datei ist kein Archiv der Version 3. | Prüfe den Pfad oder packe neu. |
| `Keine VPAK-v3-Datei (Version <Version>): <Datei>` | Die Datei ist kein Archiv der Version 3. | Prüfe den Pfad oder packe neu. |
| `Beschädigter VPAK-v3-Kopf: <Datei>` | Das Archiv ist beschädigt oder abgeschnitten. | Hole es neu oder packe es neu. |
| `Eintrag außerhalb des Datenbereichs: <Pfad>` | Das Archiv ist beschädigt oder abgeschnitten. | Hole es neu oder packe es neu. |
| `Beschädigtes VPAK-v3-Archiv: <Datei>` | Das Archiv ist beschädigt oder abgeschnitten. | Hole es neu oder packe es neu. |
| `Kein Codec für ID <Id> registriert (<Pfad>)` | Das Verfahren zum Entpacken ist nicht angemeldet. | Nutze dieselbe Engine-Version wie beim Packen. |
| `Beschädigte Seek-Table in <Pfad>` | Ein Eintrag im Archiv ist beschädigt. | Packe das Archiv neu. |
| `Seek-Table ist kein Zstd-Skippable-Frame in <Pfad>` | Ein Eintrag im Archiv ist beschädigt. | Packe das Archiv neu. |
| `Ungültiger Seek-Table-Eintrag <Position> in <Pfad>` | Ein Eintrag im Archiv ist beschädigt. | Packe das Archiv neu. |
| `Seek-Table passt nicht zur Eintragsgröße in <Pfad>` | Ein Eintrag im Archiv ist beschädigt. | Packe das Archiv neu. |
| `offset/length negativ` | Eine Position ist negativ (nur Java-API). | Übergib 0 oder mehr. |
| `Position negativ` | Eine Position ist negativ (nur Java-API). | Übergib 0 oder mehr. |
| `Frame <Nummer> abgeschnitten` | Ein Eintrag im Archiv ist beschädigt. | Packe das Archiv neu. |
| `Frame <Nummer> liefert <Zahl> statt <Zahl> Bytes` | Ein Eintrag im Archiv ist beschädigt. | Packe das Archiv neu. |
| `frameSize muss zwischen 4 KiB und 16 MiB liegen: <Zahl>` | Die Blockgröße ist ungültig (nur Java-API). | Nutze 4 KiB bis 16 MiB. |
| `Ungültiger oder doppelter Archivpfad: <Pfad>` | Der Pfad im Archiv ist ungültig oder doppelt. | Nutze einen eindeutigen relativen Pfad. |
| `VpakV3Writer ist geschlossen` | Der Schreiber ist schon geschlossen (nur Java-API). | Erzeuge einen neuen. |
| `Keine .vpatch-Datei: <Pfad>` | Die Datei ist kein `.vpatch`. | Prüfe den Pfad. |
| `Quellarchiv passt nicht zum Patch (Größe/SHA-256): <Pfad>` | Der Patch gehört zu einer anderen Version des Archivs. | Nutze das passende alte Archiv. |
| `COPY außerhalb des Quellarchivs` | Der Patch ist beschädigt. | Lade ihn neu. |
| `BSDIFF-Quelle außerhalb des Quellarchivs` | Der Patch ist beschädigt. | Lade ihn neu. |
| `BSDIFF-Ergebnis hat falsche Länge` | Der Patch ist beschädigt. | Lade ihn neu. |
| `Unbekannte .vpatch-Operation <Typ>` | Der Patch ist beschädigt. | Lade ihn neu. |
| `Überzählige Daten am Ende des Patches` | Der Patch ist beschädigt. | Lade ihn neu. |
| `Ziel-Verifikation fehlgeschlagen (SHA-256/Größe) — Ziel unverändert` | Das Ergebnis stimmt nicht. Das alte Archiv bleibt unverändert. | Lade den Patch neu. |
| `Ungültige INSERT-Länge` | Der Patch ist beschädigt. | Lade ihn neu. |
| `INSERT-Block hat falsche Länge` | Der Patch ist beschädigt. | Lade ihn neu. |
| `Unbekanntes Label: <Label>` | Das Label steht nicht im Manifest zum Nachladen. | Erzeuge das Manifest neu. |
| `Unzulässige CDN-Adresse: <Adresse>` | Die Adresse zum Herunterladen ist nicht erlaubt. | Prüfe die Adresse im Manifest. |
| `Download fehlgeschlagen: HTTP <Status> <Adresse>` | Der Download ist gescheitert. | Prüfe Netz und Server und versuche es erneut. |
| `Chunk größer als im Manifest: <Id>` | Die geladene Datei passt nicht zum Manifest. | Lade Dateien und Manifest gemeinsam neu hoch. |
| `Prüfsumme oder Größe falsch: <Id>` | Die geladene Datei passt nicht zum Manifest. | Lade Dateien und Manifest gemeinsam neu hoch. |
| `Download abgebrochen: <Adresse>` | Der Download ist gescheitert. | Prüfe Netz und Server und versuche es erneut. |
| `Chunk entpackt zu groß` | Das geladene Archiv ist zu groß oder hat verbotene Pfade. | Erzeuge die Pakete neu. |
| `Unzulässiger Archivpfad: <Pfad>` | Das geladene Archiv ist zu groß oder hat verbotene Pfade. | Erzeuge die Pakete neu. |
| `Manifest zu groß: <Datei>` | Das Manifest ist zu groß. | Erzeuge es neu. |
| `Ungültige Chunk-Gruppe: <Id>` | Das Manifest zum Nachladen ist ungültig. | Erzeuge es neu. |
| `Manifest ohne führende Bootstrap-Gruppe` | Das Manifest zum Nachladen ist ungültig. | Erzeuge es neu. |
| `Unbekanntes Schema` | Das Manifest zum Nachladen ist ungültig. | Erzeuge es neu. |
| `Beschädigtes Streaming-Manifest` | Das Manifest zum Nachladen ist ungültig. | Erzeuge es neu. |
| `Episoden-Skript fehlt: <Pfad>` | Das Skript der Episode fehlt. | Prüfe den Pfad. |

## Mods und Plugins

Diese Meldungen sehen Spieler im Mod-Browser und Autoren von Mods.

| Meldung | Ursache | Korrektur |
| :--- | :--- | :--- |
| `ungültige Mod-ID: <Id>` | Die Id enthält verbotene Zeichen. | Beginne mit einem Kleinbuchstaben. Danach sind Kleinbuchstaben, Ziffern, `_` und `-` erlaubt, höchstens 64 Zeichen. |
| `<Datei>:<Zeilennummer>: unbekannte Tabelle [<Tabelle>]` | Die Tabelle gibt es in `mod.toml` nicht. | Korrigiere oder lösche sie. |
| `<Datei>:<Zeilennummer>: erwartet 'schlüssel = "wert"' oder '[tabelle]', gefunden: <Zeile>` | Die Zeile ist weder Eintrag noch Tabelle. | Schreibe `schlüssel = "wert"` oder `[tabelle]`. |
| `<Ausdruck>:<Zeilennummer>: Schlüssel '<Schlüssel>' doppelt` | Derselbe Eintrag steht zweimal. | Lösche einen davon. |
| `<Datei>:<Zeilennummer>: <Ursache>` | Ein Wert ist ungültig. Die Ursache steht in der Meldung. | Korrigiere den Wert. |
| `<Ausdruck>:<Zeilennummer>: Eintrag '<Schlüssel>' doppelt` | Derselbe Eintrag steht zweimal. | Lösche einen davon. |
| `<Ausdruck>: Pflichtfeld 'id' fehlt` | Ein Pflichtfeld fehlt. | Ergänze es in `mod.toml`. |
| `<Ausdruck>: Pflichtfeld 'version' fehlt` | Ein Pflichtfeld fehlt. | Ergänze es in `mod.toml`. |
| `<Datei>: <Ursache>` | Ein Wert ist ungültig. Die Ursache steht in der Meldung. | Korrigiere den Wert. |
| `ungültige Version '<Text>' (erwartet x.y.z)` | Die Version hat nicht drei Zahlen. | Schreibe zum Beispiel `1.0.0`. |
| `leerer Versionsbereich` | Der Bereich für die Version ist leer. | Trage eine Bedingung ein. |
| `unbekannte Fähigkeit '<Id>'` | Die Fähigkeit in `mod.toml` gibt es nicht. | Korrigiere den Namen. |
| `Bewertung außerhalb 0 bis 5: <Wert>` | Der Katalog liefert ungültige Daten. | Versuche es später erneut. |
| `Negative Größe: <Wert>` | Der Katalog liefert ungültige Daten. | Versuche es später erneut. |
| `Paket zu groß: <Id>` | Das Mod-Paket ist zu groß oder hat zu viele Dateien. | Verkleinere das Paket. |
| `Prüfsumme stimmt nicht: <Id>` | Der Download ist beschädigt. | Lade das Mod erneut. |
| `Paket enthält <Id> <Version>, erwartet <Id> <Version>` | Das Paket enthält ein anderes Mod oder eine andere Version als im Katalog. | Lade das Paket mit passender `mod.toml` neu hoch. |
| `mod.toml fehlt oder ist zu groß` | Im Paket fehlt `mod.toml`, oder die Datei ist zu groß. | Lege sie an die Wurzel des Pakets. |
| `zu viele Einträge im Paket` | Das Mod-Paket ist zu groß oder hat zu viele Dateien. | Verkleinere das Paket. |
| `unzulässiger Pfad im Paket: <Name>` | Das Paket hat verbotene oder doppelte Pfade. | Packe es neu. |
| `doppelter Eintrag im Paket: <Name>` | Das Paket hat verbotene oder doppelte Pfade. | Packe es neu. |
| `Paket entpackt zu groß` | Das Mod-Paket ist zu groß oder hat zu viele Dateien. | Verkleinere das Paket. |
| `unerwartete Antwort von mod.io` | mod.io hat einen Fehler oder eine unerwartete Antwort geliefert. | Versuche es später erneut und prüfe den Zugangsschlüssel. |
| `Download-Adresse abgelehnt: <Adresse>` | Die Adresse zum Herunterladen ist nicht erlaubt. | Prüfe den Eintrag bei mod.io. |
| `mod.io antwortete mit HTTP <Status>` | mod.io hat einen Fehler oder eine unerwartete Antwort geliefert. | Versuche es später erneut und prüfe den Zugangsschlüssel. |
| `Antwort zu groß` | mod.io hat einen Fehler oder eine unerwartete Antwort geliefert. | Versuche es später erneut und prüfe den Zugangsschlüssel. |
| `Anfrage unterbrochen` | Die Anfrage wurde abgebrochen. | Versuche es erneut. |
| `Mod '<Id>': Java-Blöcke sind in Mods gesperrt.` | Das Mod enthält einen Java-Block. | Schreibe Mods nur mit vJava-Anweisungen. |
| `nur http/https: <Adresse>` | Die Adresse nutzt weder `http` noch `https`. | Nutze `https`. |
| `Abruf abgelehnt: HTTP <Status>` | Der Abruf aus dem Netz ist gescheitert. | Prüfe Adresse und Server. |
| `Abruf unterbrochen` | Der Abruf aus dem Netz ist gescheitert. | Prüfe Adresse und Server. |
| `Datei zu groß: <Name>` | Die Datei des Mods ist zu groß. | Speichere weniger Daten. |
| `Inhalt zu groß` | Die Datei des Mods ist zu groß. | Speichere weniger Daten. |
| `Pfad verlässt das Mod-Datenverzeichnis: <Name>` | Der Pfad führt aus dem Ordner des Mods heraus. | Nutze nur Dateinamen im eigenen Ordner. |
| `Symbolische Links sind gesperrt: <Name>` | Der Pfad führt aus dem Ordner des Mods heraus. | Nutze nur Dateinamen im eigenen Ordner. |
| `Mod '<Id>' hat die Fähigkeit '<Id>' nicht deklariert.` | Das Mod nutzt eine Fähigkeit, die nicht in `mod.toml` steht. | Ergänze sie in `mod.toml`. |
| `Unbekannte Plugin-Capability: <Id>` | Das Plugin verlangt eine unbekannte Fähigkeit. | Korrigiere das Manifest des Plugins. |

## Siehe auch

- [Diagnosen und Lint-Regeln](diagnostics-and-lints.md)
- [vJava-Spezifikation](vjava-specification.md)
- [Anweisungen](statements/index.md)
- [Prüfwerkzeuge einrichten](../how-to/setup-tooling-and-linting.md)
