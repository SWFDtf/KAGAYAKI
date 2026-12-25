# Alle Funktionen und eingebauten Objekte

<!-- Erzeugt von scripts/docs/check_docs.py --write-index. Nicht von Hand ändern. -->

Alphabetische Übersicht der eingebauten Funktionen, Methoden und Objekte.

## Seiten nach Bereich

- [Ausdrücke, Methoden und Funktionen im Skript](ausdruecke-und-methoden.md)
- [Eingebaute Objekte](eingebaute-objekte.md)
- [Eingebaute Funktionen der Kernsprache](kernsprache-builtins.md)
- [Netzwerk-Skripte](netzwerk-skripte.md)

## Alphabetisch

| Name | Seite | Kurzbeschreibung |
| :--- | :--- | :--- |
| [`$`](netzwerk-skripte.md#) | Netzwerk-Skripte | Gibt einer Variablen einen neuen Wert. |
| [`3D-Objekte`](eingebaute-objekte.md#3d-objekte) | Eingebaute Objekte | Der Name eines mit `spawn3d` platzierten Objekts ist selbst ein Wert. |
| [`atan2`](kernsprache-builtins.md#atan2) | Eingebaute Funktionen der Kernsprache | Winkel vom Nullpunkt zu einem Punkt. |
| [`await`](netzwerk-skripte.md#await) | Netzwerk-Skripte | Wartet, bis eine Bedingung wahr ist. |
| [`await_all`](kernsprache-builtins.md#await_all) | Eingebaute Funktionen der Kernsprache | Wartet, bis alle Aufgaben einer Liste fertig sind. |
| [`await_race`](kernsprache-builtins.md#await_race) | Eingebaute Funktionen der Kernsprache | Wartet auf die erste erfolgreiche Aufgabe und bricht die anderen ab. |
| [`cancel`](kernsprache-builtins.md#cancel) | Eingebaute Funktionen der Kernsprache | Bricht alle Aufgaben eines Bereichs ab und beendet den Bereich. |
| [`cancel_task`](kernsprache-builtins.md#cancel_task) | Eingebaute Funktionen der Kernsprache | Bricht eine einzelne Aufgabe ab. |
| [`channel`](kernsprache-builtins.md#channel) | Eingebaute Funktionen der Kernsprache | Legt einen Kanal an, über den Aufgaben Werte austauschen. |
| [`clone`](kernsprache-builtins.md#clone) | Eingebaute Funktionen der Kernsprache | Liefert eine Kopie. |
| [`close`](kernsprache-builtins.md#close) | Eingebaute Funktionen der Kernsprache | Schließt einen Kanal. |
| [`compare`](kernsprache-builtins.md#compare) | Eingebaute Funktionen der Kernsprache | Vergleicht zwei Werte nach ihrer Reihenfolge. |
| [`default`](netzwerk-skripte.md#default) | Netzwerk-Skripte | Legt eine eigene Variable an, die nur auf diesem Rechner gilt. |
| [`engine.version und engine.vjava`](eingebaute-objekte.md#engineversion-und-enginevjava) | Eingebaute Objekte | Zeigt die Version der Engine und der Sprache im Text an. |
| [`filter`](kernsprache-builtins.md#filter) | Eingebaute Funktionen der Kernsprache | Behält nur Elemente, für die eine Bedingung gilt. |
| [`flag`](ausdruecke-und-methoden.md#flag) | Ausdrücke, Methoden und Funktionen im Skript | Fragt, ob ein Schalter eingeschaltet ist. |
| [`fold`](kernsprache-builtins.md#fold) | Eingebaute Funktionen der Kernsprache | Fasst eine Liste zu einem Wert zusammen, zum Beispiel zu einer Summe. |
| [`frame`](kernsprache-builtins.md#frame) | Eingebaute Funktionen der Kernsprache | Wartet bis zum nächsten Bild. |
| [`host`](netzwerk-skripte.md#host) | Netzwerk-Skripte | Öffnet eine Sitzung. |
| [`if`](netzwerk-skripte.md#if) | Netzwerk-Skripte | Führt einen Block nur bei wahrer Bedingung aus. |
| [`is_cancelled`](kernsprache-builtins.md#is_cancelled) | Eingebaute Funktionen der Kernsprache | Fragt, ob eine Aufgabe abgebrochen wurde. |
| [`join`](netzwerk-skripte.md#join) | Netzwerk-Skripte | Tritt einer Sitzung bei und wartet auf die Verbindung. |
| [`Listen-Methoden`](ausdruecke-und-methoden.md#listen-methoden) | Ausdrücke, Methoden und Funktionen im Skript | Listen lesen und ändern. |
| [`lobby und rpc.sender`](netzwerk-skripte.md#lobby-und-rpcsender) | Netzwerk-Skripte | Feste Namen mit Angaben zur Sitzung. |
| [`log`](netzwerk-skripte.md#log) | Netzwerk-Skripte | Schreibt eine Zeile in das Protokoll. |
| [`map`](kernsprache-builtins.md#map) | Eingebaute Funktionen der Kernsprache | Wendet eine Funktion auf jedes Element an. |
| [`Map-Methoden`](ausdruecke-und-methoden.md#map-methoden) | Ausdrücke, Methoden und Funktionen im Skript | Eine Map ordnet Schlüsseln Werte zu. |
| [`Math`](ausdruecke-und-methoden.md#math) | Ausdrücke, Methoden und Funktionen im Skript | Rechenfunktionen und die Konstanten `Math.PI`, `Math.E` und `Math.TAU`. |
| [`Math (Verweis)`](eingebaute-objekte.md#math-verweis) | Eingebaute Objekte | Rechenfunktionen. |
| [`param`](netzwerk-skripte.md#param) | Netzwerk-Skripte | Legt einen Wert fest, den der Start von außen mitgibt. |
| [`persistent`](eingebaute-objekte.md#persistent) | Eingebaute Objekte | Speicher, der für alle Spielstände gemeinsam gilt. |
| [`print`](kernsprache-builtins.md#print) | Eingebaute Funktionen der Kernsprache | Schreibt einen Wert in das Protokoll des Interpreters. |
| [`recv`](kernsprache-builtins.md#recv) | Eingebaute Funktionen der Kernsprache | Holt den nächsten Wert aus einem Kanal. |
| [`@replicated`](netzwerk-skripte.md#replicated) | Netzwerk-Skripte | Legt eine gemeinsame Variable an. |
| [`rpc`](netzwerk-skripte.md#rpc) | Netzwerk-Skripte | Legt eine Funktion an, die beim Host läuft, oder ruft sie auf. |
| [`send`](kernsprache-builtins.md#send) | Eingebaute Funktionen der Kernsprache | Legt einen Wert in einen Kanal. |
| [`sleep`](kernsprache-builtins.md#sleep) | Eingebaute Funktionen der Kernsprache | Wartet eine Zeit lang, ohne andere Aufgaben anzuhalten. |
| [`spawn`](kernsprache-builtins.md#spawn) | Eingebaute Funktionen der Kernsprache | Startet eine Aufgabe in einem Bereich, ohne auf sie zu warten. |
| [`sqrt`](kernsprache-builtins.md#sqrt) | Eingebaute Funktionen der Kernsprache | Quadratwurzel. |
| [`state`](eingebaute-objekte.md#state) | Eingebaute Objekte | Der Speicher aller Variablen der Geschichte. |
| [`str`](kernsprache-builtins.md#str) | Eingebaute Funktionen der Kernsprache | Macht aus jedem Wert einen Text. |
| [`take`](kernsprache-builtins.md#take) | Eingebaute Funktionen der Kernsprache | Holt die nächsten Werte aus einem Generator. |
| [`Text-Methoden`](ausdruecke-und-methoden.md#text-methoden) | Ausdrücke, Methoden und Funktionen im Skript | Texte untersuchen, zerlegen und umformen. |
| [`toFloat`](kernsprache-builtins.md#tofloat) | Eingebaute Funktionen der Kernsprache | Macht aus einer ganzen Zahl eine Kommazahl. |
| [`toInt`](kernsprache-builtins.md#toint) | Eingebaute Funktionen der Kernsprache | Macht aus einer Kommazahl eine ganze Zahl. |
| [`trace`](kernsprache-builtins.md#trace) | Eingebaute Funktionen der Kernsprache | Merkt sich eine Zahl für Tests und Messungen. |
| [`Zahlen-Methoden`](ausdruecke-und-methoden.md#zahlen-methoden) | Ausdrücke, Methoden und Funktionen im Skript | Zahlen umwandeln und vergleichen. |
