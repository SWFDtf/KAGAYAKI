# Referenz

<!-- Erzeugt von scripts/docs/check_docs.py --write-index. Nicht von Hand ändern. -->

Gesamtindex mit 441 Einträgen. Die Suche im Browser (`Strg+F`) oder die Suche der Website findet jeden Namen.

## Bereiche

- [Anweisungen und Deklarationen](statements/index.md)
- [Funktionen und Objekte](functions/index.md)
- [UI-Elemente](ui/index.md)
- [Eingebettetes Java: Regeln und Umfang](api/embedded-java-scope.md)
- [Engine-API für Java](api/engine-api.md)
- [Ereignisse und Hooks](api/events-and-hooks.md)
- [Typen und Enums](api/types-and-enums.md)
- [Java-API aller Pakete](api/pakete/index.md)
- [Assets und Konventionen](assets-and-conventions.md)
- [Kommandozeile und Build-Tasks](cli-and-build-tasks.md)
- [Konfiguration und Dateiformate](config-and-file-formats.md)
- [Diagnosen und Lint-Regeln](diagnostics-and-lints.md)
- [Parser-, Compiler- und Laufzeitmeldungen](diagnostics-parser-errors.md)
- [Aufbau des Spielstands](save-schema.md)
- [Projektvorlagen](templates.md)
- [vJava auf einen Blick](vjava-cheatsheet.md)
- [vJava-Spezifikation](vjava-specification.md)

## Anweisungen und Deklarationen

| Name | Seite | Kurzbeschreibung |
| :--- | :--- | :--- |
| [`_`](statements/kernsprache.md#_) | Kernsprache | Passt auf alles und merkt sich nichts. |
| [`(a, b)`](statements/kernsprache.md#a-b) | Kernsprache | Fasst mehrere Werte mit verschiedenen Typen zusammen, genannt Tupel. |
| [`[a, b]`](statements/kernsprache.md#a-b-1) | Kernsprache | Erzeugt eine unveränderliche Liste. |
| [`action`, `analog` und `digital`](statements/eingabe-koerper-tilemap.md#action-analog-und-digital) | Eingabe, Körper, Tilemaps und Verhalten | Bindet eine Aktion an ein oder mehrere Steuerelemente. |
| [`after`](statements/kontrollfluss.md#after) | Kontrollfluss | Startet einen Zeitgeber. |
| [`$` am linken Rand](statements/deklarationen.md#-am-linken-rand) | Deklarationen | Eine Zuweisung außerhalb eines Labels. |
| [`anim_state`](statements/buehne-2d.md#anim_state) | Bühne in 2D | Wechselt das Bild eines Sprites von selbst, je nachdem ob er steht, läuft oder springt. |
| [`apply_snapshot`](statements/audio.md#apply_snapshot) | Audio | Blendet auf eine `audio_snapshot`-Mischeinstellung über. |
| [`@async_iter`](statements/kernsprache.md#async_iter) | Kernsprache | Macht aus einer asynchronen Funktion eine Quelle: Jedes `yield` sendet in einen Kanal. |
| [`async def`](statements/kernsprache.md#async-def) | Kernsprache | Legt eine Funktion an, die warten kann, ohne das Spiel anzuhalten (eine Koroutine). |
| [`attach`](statements/buehne-2d.md#attach) | Bühne in 2D | Hängt einen Sprite an einen anderen, zum Beispiel ein Schwert an eine Hand. |
| [`attract`](statements/bewegung-und-physik.md#attract) | Bewegung und Physik | Zieht einen Sprite wie ein Magnet zu einem anderen, sobald dieser nah genug ist. |
| [`@audio_material`](statements/audio.md#audio_material) | Audio | Ordnet einer Fläche ein Material für die Raumakustik zu. **Wird gelesen und vom Linter geprüft, ohne Wirkung im Spiel.** |
| [`@audio_portal`](statements/audio.md#audio_portal) | Audio | Beschreibt eine Öffnung zwischen zwei Räumen, durch die Schall geht. **Wird nur gelesen, ohne Wirkung im Spiel.** |
| [`audio_snapshot`](statements/audio.md#audio_snapshot) | Audio | Beschreibt eine Mischeinstellung: Wie viel leiser jeder genannte Kanal werden soll. |
| [`audio_zone`](statements/audio.md#audio_zone) | Audio | Beschreibt einen Bereich im Raum mit eigenem Klang. **Wird nur gelesen, ohne Prüfung und ohne Wirkung.** |
| [`ausdruck als anweisung`](statements/kernsprache.md#ausdruck-als-anweisung) | Kernsprache | Ein Ausdruck, meist ein Aufruf, steht allein in einer Zeile. |
| [`@autotile`](statements/eingabe-koerper-tilemap.md#autotile) | Eingabe, Körper, Tilemaps und Verhalten | Nennt die Regel, nach der Ränder und Ecken einer Ebene passend zu den Nachbarn gewählt werden sollen. |
| [`await`](statements/kernsprache.md#await) | Kernsprache | Wartet auf das Ergebnis einer Aufgabe. |
| [`await`](statements/kontrollfluss.md#await) | Kontrollfluss | Wartet, bis eine Java-Methode fertig ist. |
| [`behavior`](statements/eingabe-koerper-tilemap.md#behavior) | Eingabe, Körper, Tilemaps und Verhalten | Beschreibt einen Verhaltensbaum. |
| [`block_rollback`](statements/dialog-und-text.md#block_rollback) | Dialog und Text | Verhindert, dass der Spieler über diese Stelle zurückblättert. |
| [`bloom3d`](statements/buehne-3d.md#bloom3d) | 3D-Bühne | Schaltet Bloom ein oder aus. |
| [`body`](statements/eingabe-koerper-tilemap.md#body) | Eingabe, Körper, Tilemaps und Verhalten | Beschreibt einen Physikkörper für die 3D-Physik der Engine. |
| [`@BoxCollider`, `@SphereCollider` und `@CapsuleCollider`](statements/eingabe-koerper-tilemap.md#boxcollider-spherecollider-und-capsulecollider) | Eingabe, Körper, Tilemaps und Verhalten | Legen die Form des Körpers fest: Quader, Kugel oder Kapsel. |
| [`call`](statements/kontrollfluss.md#call) | Kontrollfluss | Führt ein anderes Label aus und kehrt danach zurück. |
| [`camera`](statements/buehne-2d.md#camera) | Bühne in 2D | Verschiebt den Hintergrund passend zur Lage eines Sprites. |
| [`camera3d`](statements/buehne-3d.md#camera3d) | 3D-Bühne | Fährt die Kamera an einen Punkt oder richtet sie auf einen Punkt. |
| [`climb_zone`](statements/bewegung-und-physik.md#climb_zone) | Bewegung und Physik | Legt eine Leiter oder Ranke an: Darin ruht die Schwerkraft, und hoch und runter funktionieren. |
| [`collider`](statements/bewegung-und-physik.md#collider) | Bewegung und Physik | Legt unsichtbare Wände an, die mit `wasd_init` gesteuerte Sprites aufhalten. |
| [`collision_mask`](statements/bewegung-und-physik.md#collision_mask) | Bewegung und Physik | Ordnet einen Sprite einer Schicht zu und legt fest, mit welchen Schichten er zusammenstößt. |
| [`combo`](statements/eingabe-koerper-tilemap.md#combo) | Eingabe, Körper, Tilemaps und Verhalten | Beschreibt eine Folge von Aktionen, die schnell nacheinander kommen soll. |
| [`condition`, `action` und `subtree`](statements/eingabe-koerper-tilemap.md#condition-action-und-subtree) | Eingabe, Körper, Tilemaps und Verhalten | Blätter haben keine Kinder. |
| [`config`](statements/deklarationen.md#config) | Deklarationen | Setzt Einstellungen für das ganze Projekt. |
| [`def`](statements/kernsprache.md#def) | Kernsprache | Legt eine Funktion an. |
| [`default`](statements/deklarationen.md#default) | Deklarationen | Gibt einer Variable ihren Startwert. |
| [`define`](statements/deklarationen.md#define) | Deklarationen | Legt eine Figur mit Name und Farbe an. |
| [`def (lokal)`](statements/kernsprache.md#def-lokal) | Kernsprache | Legt eine Funktion in einer Funktion an. |
| [`defmacro`](statements/kernsprache.md#defmacro) | Kernsprache | Legt ein Makro an: eine Vorlage aus Anweisungen, die an der Aufrufstelle eingesetzt wird. |
| [`@deprecated`](statements/kernsprache.md#deprecated) | Kernsprache | Kennzeichnet eine Funktion als veraltet. |
| [`@derive`](statements/kernsprache.md#derive) | Kernsprache | Bittet um fertige Hilfen für einen Datentyp. |
| [`despawn`](statements/buehne-2d.md#despawn) | Bühne in 2D | Entfernt einen Sprite samt allen Einstellungen, die an seinem Tag hängen. |
| [`despawn3d`](statements/buehne-3d.md#despawn3d) | 3D-Bühne | Entfernt ein platziertes Objekt. |
| [Doc-Kommentare](statements/deklarationen.md#doc-kommentare) | Deklarationen | Kommentare mit drei Schrägstrichen beschreiben die Deklaration darunter. |
| [`dsp_bus`](statements/audio.md#dsp_bus) | Audio | Beschreibt einen Mischbus: eine Sammelstelle, die mehrere Klänge gemeinsam regelt. **Die Engine schließt ihn nicht an.** Aus Java kannst du ihn mit `AudioBusMatrix` benutzen. |
| [`dsp_node`](statements/audio.md#dsp_node) | Audio | Beschreibt einen Effekt mit Art und Namen. **Wird nur gelesen. |
| [`!effekt`](statements/kernsprache.md#effekt) | Kernsprache | Macht Nebenwirkungen sichtbar. |
| [`ensures`](statements/kernsprache.md#ensures) | Kernsprache | Verspricht eine Bedingung für das Ergebnis. |
| [`enum`](statements/kernsprache.md#enum) | Kernsprache | Legt einen Typ an, der genau eine von mehreren Varianten ist. |
| [`ergebnis?`](statements/kernsprache.md#ergebnis) | Kernsprache | Packt ein Ergebnis aus oder beendet die Funktion sofort mit dem Fehlerwert. |
| [`explore3d`](statements/buehne-3d.md#explore3d) | 3D-Bühne | Übergibt die Steuerung an den Spieler. |
| [`export`](statements/kernsprache.md#export) | Kernsprache | Gibt Namen für andere Module frei. |
| [`extend`](statements/kernsprache.md#extend) | Kernsprache | Gibt einem vorhandenen Typ neue Methoden, auch einem eingebauten wie `Int`. |
| [`f >> g`](statements/kernsprache.md#f--g) | Kernsprache | Verbindet zwei Funktionen zu einer neuen: erst `f`, dann `g`. |
| [`fog3d`](statements/buehne-3d.md#fog3d) | 3D-Bühne | Setzt Farbe und Dichte des Nebels. |
| [`follow`](statements/bewegung-und-physik.md#follow) | Bewegung und Physik | Lässt einen Sprite einem anderen nachlaufen, zum Beispiel einen Begleiter oder Gegner. |
| [`funktion(argumente)`](statements/kernsprache.md#funktionargumente) | Kernsprache | Ruft eine Funktion, einen Konstruktor oder eine Methode auf. |
| [`gen fn`](statements/kernsprache.md#gen-fn) | Kernsprache | Legt einen Generator an. |
| [`goap_action`](statements/eingabe-koerper-tilemap.md#goap_action) | Eingabe, Körper, Tilemaps und Verhalten | Beschreibt eine Aktion für den Planer (GOAP). |
| [`hide`](statements/buehne-2d.md#hide) | Bühne in 2D | Nimmt einen Sprite von der Bühne. |
| [`hide3d`](statements/buehne-3d.md#hide3d) | 3D-Bühne | Blendet die 3D-Bühne aus. |
| [`hitbox`](statements/bewegung-und-physik.md#hitbox) | Bewegung und Physik | Gibt einem Sprite eine eigene Fläche für Kollisionen, meist kleiner als das Bild. |
| [Host-Befehle](statements/kontrollfluss.md#host-befehle) | Kontrollfluss | Reicht eine Zeile an Java-Code weiter, der dafür angemeldet ist. |
| [`@hot`](statements/kernsprache.md#hot) | Kernsprache | Kennzeichnet eine Funktion, die sehr oft läuft. |
| [`if`](statements/kernsprache.md#if) | Kernsprache | Führt je nach Bedingung einen von mehreren Blöcken aus. |
| [`if`](statements/kontrollfluss.md#if) | Kontrollfluss | Führt einen Block nur aus, wenn eine Bedingung stimmt. |
| [`if then else`](statements/kernsprache.md#if-then-else) | Kernsprache | Wählt einen von zwei Werten. |
| [`image`](statements/deklarationen.md#image) | Deklarationen | Gibt einer Bilddatei einen kurzen Namen für `scene` und `show`. |
| [`impl`](statements/kernsprache.md#impl) | Kernsprache | Setzt einen Trait für einen Typ um. |
| [`import`](statements/kernsprache.md#import) | Kernsprache | Macht Namen eines anderen Moduls sichtbar. |
| [`impulse`](statements/bewegung-und-physik.md#impulse) | Bewegung und Physik | Gibt einem Sprite einen Stoß, zum Beispiel an einem Trampolin. |
| [`include`](statements/deklarationen.md#include) | Deklarationen | Nennt eine andere Skriptdatei. |
| [`@inline`](statements/kernsprache.md#inline) | Kernsprache | Bittet darum, eine kleine Funktion direkt an der Aufrufstelle einzusetzen. |
| [`input`](statements/dialog-und-text.md#input) | Dialog und Text | Fragt den Spieler nach einem Text und legt ihn in einer Variable ab. |
| [`input_set`](statements/eingabe-koerper-tilemap.md#input_set) | Eingabe, Körper, Tilemaps und Verhalten | Fasst Aktionen zu einem Satz zusammen. |
| [`inverter`, `force_success`, `repeater`, `cooldown`, `timeout` und `blackboard`](statements/eingabe-koerper-tilemap.md#inverter-force_success-repeater-cooldown-timeout-und-blackboard) | Eingabe, Körper, Tilemaps und Verhalten | Dekoratoren haben genau ein Kind. |
| [Java-Block](statements/kontrollfluss.md#java-block) | Kontrollfluss | Führt Java-Code mitten in der Geschichte aus. |
| [Java-Block am linken Rand](statements/deklarationen.md#java-block-am-linken-rand) | Deklarationen | Java-Code, der einmal je neuem Spiel läuft. |
| [`@Java import`](statements/deklarationen.md#java-import) | Deklarationen | Macht Java-Klassen aus deinem Projekt im Skript bekannt. |
| [`jump`](statements/kontrollfluss.md#jump) | Kontrollfluss | Springt zu einem anderen Label und kommt nicht zurück. |
| [Klassenaufruf](statements/kontrollfluss.md#klassenaufruf) | Kontrollfluss | Ruft eine Methode deiner Java-Klasse in einer eigenen Zeile auf. |
| [`knockback`](statements/bewegung-und-physik.md#knockback) | Bewegung und Physik | Stößt einen Sprite zurück und lässt den Schub abklingen. |
| [`label`](statements/deklarationen.md#label) | Deklarationen | Ein benannter Abschnitt der Geschichte. |
| [`@layer`](statements/eingabe-koerper-tilemap.md#layer) | Eingabe, Körper, Tilemaps und Verhalten | Fügt der Karte eine Ebene hinzu, zum Beispiel Boden oder Dächer. |
| [`layeredimage`](statements/deklarationen.md#layeredimage) | Deklarationen | Baut eine Figur aus mehreren Bildebenen zusammen, etwa Körper, Kleidung und Gesicht. |
| [`let`](statements/kernsprache.md#let) | Kernsprache | Legt einen Wert mit festem Namen an. |
| [`light3d`](statements/buehne-3d.md#light3d) | 3D-Bühne | Setzt, ersetzt oder entfernt ein Punktlicht. |
| [`links + rechts`](statements/kernsprache.md#links--rechts) | Kernsprache | Rechnet, vergleicht oder verknüpft zwei Werte. |
| [`literale`](statements/kernsprache.md#literale) | Kernsprache | Feste Werte, direkt im Quelltext geschrieben. |
| [`literal (muster)`](statements/kernsprache.md#literal-muster) | Kernsprache | Passt, wenn der Wert gleich dem Literal ist. |
| [`local`](statements/kontrollfluss.md#local) | Kontrollfluss | Setzt eine Variable nur bis zum Ende des aktuellen `call`. |
| [`macro`](statements/deklarationen.md#macro) | Deklarationen | Eine Textvorlage für wiederkehrende Zeilen. |
| [`match`](statements/kernsprache.md#match) | Kernsprache | Vergleicht einen Wert nacheinander mit Mustern und liefert den Wert des ersten passenden Zweigs. |
| [`match`](statements/kontrollfluss.md#match) | Kontrollfluss | Vergleicht einen Wert mit mehreren Möglichkeiten. |
| [`material3d`](statements/buehne-3d.md#material3d) | 3D-Bühne | Färbt ein platziertes Objekt sofort um. |
| [`menu`](statements/dialog-und-text.md#menu) | Dialog und Text | Lässt den Spieler wählen. |
| [`module`](statements/kernsprache.md#module) | Kernsprache | Gibt dem Modul einen festen Namen. |
| [`move`](statements/bewegung-und-physik.md#move) | Bewegung und Physik | Bewegt einen Sprite geradlinig zu einem festen Punkt. |
| [`move_by`](statements/bewegung-und-physik.md#move_by) | Bewegung und Physik | Verschiebt einen Sprite um einen Abstand, ausgehend von seiner aktuellen Lage. |
| [`move_path`](statements/bewegung-und-physik.md#move_path) | Bewegung und Physik | Bewegt einen Sprite auf einer Bézier-Kurve, zum Beispiel für einen Wurf. |
| [`moving_platform`](statements/bewegung-und-physik.md#moving_platform) | Bewegung und Physik | Lässt eine Plattform zwischen zwei Punkten pendeln und Mitfahrer tragen. |
| [`music_graph`](statements/audio.md#music_graph) | Audio | Beschreibt Musik als Zustände und Übergänge. **Wird nur gelesen und vom Linter geprüft. |
| [`name`](statements/kernsprache.md#name) | Kernsprache | Liest einen Wert über seinen Namen. |
| [`name (muster)`](statements/kernsprache.md#name-muster) | Kernsprache | Passt auf alles und gibt dem Wert einen Namen. |
| [`Name(muster)`](statements/kernsprache.md#namemuster) | Kernsprache | Passt auf eine Variante oder einen Record und zerlegt die Felder. |
| [`name: Typ`](statements/kernsprache.md#name-typ) | Kernsprache | Passt, wenn der Wert eines Union-Typs gerade diesen Typ hat. |
| [`Name.unapply`](statements/kernsprache.md#nameunapply) | Kernsprache | Legt ein eigenes Muster an, ein "aktives Muster". |
| [`name = wert`](statements/kernsprache.md#name--wert) | Kernsprache | Gibt einer vorhandenen Variablen einen neuen Wert. |
| [`newtype`](statements/kernsprache.md#newtype) | Kernsprache | Macht aus einem vorhandenen Typ einen eigenen, nicht austauschbaren Typ. |
| [`nvl`](statements/dialog-und-text.md#nvl) | Dialog und Text | Schaltet die Darstellung als Textseite ein und aus oder leert die Seite. |
| [`object3d`](statements/buehne-3d.md#object3d) | 3D-Bühne | Deklariert eine Vorlage für 3D-Objekte: Form, Aussehen und Verhalten. |
| [`on_collide`](statements/bewegung-und-physik.md#on_collide) | Bewegung und Physik | Springt zu einem Label, sobald sich zwei Sprites berühren. |
| [`on_event`](statements/kontrollfluss.md#on_event) | Kontrollfluss | Verbindet ein Ereignis der Engine mit einem Label. **Im ausgelieferten Spiel feuert die Verbindung nicht von selbst.** Java-Code muss zuerst einen Ereignisbus anschließen. |
| [`on_interact`](statements/bewegung-und-physik.md#on_interact) | Bewegung und Physik | Startet ein Label, wenn der Spieler nah genug an einem Sprite die Interaktionstaste drückt. |
| [`on_overlap`](statements/bewegung-und-physik.md#on_overlap) | Bewegung und Physik | Ruft ein Label auf, wenn eine Überlappung zweier Sprites beginnt, andauert oder endet. |
| [`on_tween_end`](statements/bewegung-und-physik.md#on_tween_end) | Bewegung und Physik | Startet einmalig ein Label, sobald alle Tweens eines Sprites fertig sind. |
| [`parallel`](statements/kontrollfluss.md#parallel) | Kontrollfluss | Startet mehrere Anweisungen im selben Augenblick. |
| [`pass`](statements/kernsprache.md#pass) | Kernsprache | Tut nichts. |
| [`pass`](statements/kontrollfluss.md#pass) | Kontrollfluss | Tut nichts. |
| [`patrol`](statements/bewegung-und-physik.md#patrol) | Bewegung und Physik | Lässt einen Sprite endlos zwischen zwei Punkten laufen. |
| [`pause`](statements/buehne-2d.md#pause) | Bühne in 2D | Hält das Skript an: bis zum Klick oder für eine feste Zeit. |
| [`physics_init`](statements/bewegung-und-physik.md#physics_init) | Bewegung und Physik | Gibt einem Sprite Schwerkraft, einen Boden und einen Sprung. |
| [`physics_stop`](statements/bewegung-und-physik.md#physics_stop) | Bewegung und Physik | Schaltet Schwerkraft und Sprung für einen Sprite oder für alle ab. |
| [`@platform`](statements/deklarationen.md#platform) | Deklarationen | Markiert Zeilen für bestimmte Zielsysteme. **Beim normalen Laden eines Projekts wird diese Form nicht verarbeitet und führt zu einem Fehler.** |
| [`play`](statements/audio.md#play) | Audio | Startet eine Audiodatei auf einem Kanal. |
| [`point_click_init`](statements/bewegung-und-physik.md#point_click_init) | Bewegung und Physik | Merkt einen Sprite für „Klicken zum Gehen“ vor. **Im Spiel passiert dabei nichts von selbst:** Die Engine leitet Mausklicks derzeit nicht an diese Funktion weiter. |
| [`polyphony_group`](statements/audio.md#polyphony_group) | Audio | Begrenzt, wie viele Stimmen einer Gruppe gleichzeitig klingen sollen. **Wird nur gelesen, ohne Wirkung im Spiel.** |
| [`(p, q)`](statements/kernsprache.md#p-q) | Kernsprache | Zerlegt ein Tupel. |
| [`preload`](statements/kontrollfluss.md#preload) | Kontrollfluss | Bittet darum, Dateien früher zu laden. **Engine und Studio melden dafür keinen Empfänger an. |
| [`[p, ..rest]`](statements/kernsprache.md#p-rest) | Kernsprache | Zerlegt eine Liste. |
| [`pub use`](statements/kernsprache.md#pub-use) | Kernsprache | Importiert einen Namen und gibt ihn sofort wieder frei. |
| [`@pure`](statements/kernsprache.md#pure) | Kernsprache | Verspricht, dass die Funktion keine Modulvariable ändert. |
| [`queue`](statements/audio.md#queue) | Audio | Reiht Dateien hinter der laufenden Datei eines Kanals ein. |
| [`random`](statements/kontrollfluss.md#random) | Kontrollfluss | Wählt zufällig einen von mehreren Blöcken. |
| [`record`](statements/kernsprache.md#record) | Kernsprache | Legt einen Datentyp mit festen, unveränderlichen Feldern an. |
| [`repeat`](statements/kontrollfluss.md#repeat) | Kontrollfluss | Führt einen Block mehrmals hintereinander aus. |
| [`requires`](statements/kernsprache.md#requires) | Kernsprache | Verlangt beim Start der Funktion eine Bedingung. |
| [`return`](statements/kernsprache.md#return) | Kernsprache | Beendet die Funktion und liefert einen Wert. |
| [`return`](statements/kontrollfluss.md#return) | Kontrollfluss | Beendet das Label. |
| [`@Rigidbody`](statements/eingabe-koerper-tilemap.md#rigidbody) | Eingabe, Körper, Tilemaps und Verhalten | Macht den Körper beweglich. |
| [`room3d`](statements/buehne-3d.md#room3d) | 3D-Bühne | Deklariert einen Raum: einen Boden und eine Liste von 3D-Anweisungen. |
| [`rotate`](statements/bewegung-und-physik.md#rotate) | Bewegung und Physik | Dreht einen Sprite auf dem kürzesten Weg zu einem Winkel. |
| [`say`](statements/dialog-und-text.md#say) | Dialog und Text | Zeigt eine Zeile Text und wartet, bis der Spieler weiterklickt. |
| [`scale`](statements/bewegung-und-physik.md#scale) | Bewegung und Physik | Vergrößert, verkleinert oder spiegelt einen Sprite. |
| [`scene`](statements/buehne-2d.md#scene) | Bühne in 2D | Leert die Bühne und setzt einen neuen Hintergrund. |
| [`scene3d`](statements/buehne-3d.md#scene3d) | 3D-Bühne | Leert die Bühne und baut einen Raum auf. |
| [`screen`](statements/deklarationen.md#screen) | Deklarationen | Beschreibt eine eigene Oberfläche, etwa eine Anzeige oder ein Menü. |
| [`select`](statements/kernsprache.md#select) | Kernsprache | Wartet auf mehrere Kanäle zugleich und führt den ersten bereiten Zweig aus. |
| [`sequence`, `selector`, `reactive_sequence`, `reactive_selector` und `parallel`](statements/eingabe-koerper-tilemap.md#sequence-selector-reactive_sequence-reactive_selector-und-parallel) | Eingabe, Körper, Tilemaps und Verhalten | Diese Knoten haben mehrere Kinder und bestimmen, welche davon laufen. |
| [`@serializable`](statements/kernsprache.md#serializable) | Kernsprache | Wird gelesen und gespeichert, hat aber derzeit keine Wirkung. |
| [`set`](statements/kontrollfluss.md#set) | Kontrollfluss | Setzt mehrere Variablen auf einmal. |
| [`set3d`](statements/buehne-3d.md#set3d) | 3D-Bühne | Ändert eine Eigenschaft eines platzierten Objekts, sofort oder als Übergang. |
| [`shake`](statements/buehne-2d.md#shake) | Bühne in 2D | Startet das Wackeln einer einzelnen Ebene. |
| [`show`](statements/buehne-2d.md#show) | Bühne in 2D | Zeigt einen Sprite oder tauscht Bild, Position und Animation eines schon sichtbaren Sprites aus. |
| [`sky3d`](statements/buehne-3d.md#sky3d) | 3D-Bühne | Setzt den Himmel als Farbe oder als Rundumbild. |
| [`solid_platform`](statements/bewegung-und-physik.md#solid_platform) | Bewegung und Physik | Macht einen Sprite zur Plattform, auf der Körper aus `physics_init` landen. |
| [`spawn`](statements/buehne-2d.md#spawn) | Bühne in 2D | Setzt einen Sprite mit frei gewähltem Tag und Bild auf die Bühne, auf Wunsch gleich an Koordinaten. |
| [`spawn3d`](statements/buehne-3d.md#spawn3d) | 3D-Bühne | Platziert ein Objekt auf der Bühne. |
| [`spawn_cutscene`](statements/kontrollfluss.md#spawn_cutscene) | Kontrollfluss | Führt die Anweisungen eines Labels im Hintergrund aus, während die Geschichte weiterläuft. |
| [`startup`](statements/deklarationen.md#startup) | Deklarationen | Gestaltet den Startbildschirm, der beim Öffnen des Spiels erscheint. |
| [`state`](statements/audio.md#state) | Audio | Ein Zustand des Musikgraphen mit seinen Stems. |
| [`stinger`](statements/audio.md#stinger) | Audio | Benennt einen kurzen musikalischen Akzent. **Nur gelesen und geprüft.** |
| [`stop`](statements/audio.md#stop) | Audio | Hält einen Kanal oder alle Kanäle an. |
| [`struct`](statements/kernsprache.md#struct) | Kernsprache | Wie `record`, aber die Felder sind änderbar. |
| [`sun3d`](statements/buehne-3d.md#sun3d) | 3D-Bühne | Stellt Sonne und Umgebungslicht ein. |
| [`surface_friction`](statements/bewegung-und-physik.md#surface_friction) | Bewegung und Physik | Macht einen Bereich rutschig oder zäh. |
| [`@tailrec`](statements/kernsprache.md#tailrec) | Kernsprache | Verlangt, dass der Selbstaufruf der letzte Schritt ist. |
| [`task_scope`](statements/kernsprache.md#task_scope) | Kernsprache | Öffnet einen Bereich für mehrere Aufgaben. |
| [`textstyle`](statements/deklarationen.md#textstyle) | Deklarationen | Gestaltet den Dialogtext: mehrere Schatten, Kontur, innerer Schein und Verlauf. |
| [`theme`](statements/deklarationen.md#theme) | Deklarationen | Sammelt Farben und andere Werte für Screens unter Namen. |
| [`tilemap`](statements/eingabe-koerper-tilemap.md#tilemap) | Eingabe, Körper, Tilemaps und Verhalten | Beschreibt den Aufbau einer Karte aus Kacheln: Größe, Ebenen und Regeln für automatische Übergänge. |
| [`@tilemap`](statements/eingabe-koerper-tilemap.md#tilemap-1) | Eingabe, Körper, Tilemaps und Verhalten | Legt Größe und Standard-Atlas der Karte fest. |
| [`time_scale`](statements/buehne-2d.md#time_scale) | Bühne in 2D | Stellt Zeitlupe oder Zeitraffer ein. |
| [`@trace`](statements/kernsprache.md#trace) | Kernsprache | Schreibt bei jedem Eintritt in die Funktion ein Ereignis mit, um Abläufe zu untersuchen. |
| [`trait`](statements/kernsprache.md#trait) | Kernsprache | Beschreibt Methoden, die ein Typ anbieten kann. |
| [`transform`](statements/deklarationen.md#transform) | Deklarationen | Beschreibt Lage und Bewegung eines Bildes unter einem Namen. |
| [`transition`](statements/audio.md#transition) | Audio | Beschreibt den Wechsel zwischen zwei Zuständen. **Nur gelesen und geprüft.** |
| [`translate`](statements/deklarationen.md#translate) | Deklarationen | Enthält Übersetzungen für eine Sprache. |
| [`@Trigger`](statements/eingabe-koerper-tilemap.md#trigger) | Eingabe, Körper, Tilemaps und Verhalten | Macht den Körper zu einer unsichtbaren Zone. |
| [`trigger_profile`](statements/eingabe-koerper-tilemap.md#trigger_profile) | Eingabe, Körper, Tilemaps und Verhalten | Beschreibt den Widerstand einer adaptiven Schultertaste, wie sie der DualSense-Controller hat. |
| [`trigger_zone`](statements/bewegung-und-physik.md#trigger_zone) | Bewegung und Physik | Legt eine unsichtbare Fläche an, die beim Betreten ein Label startet. |
| [`typealias`](statements/kernsprache.md#typealias) | Kernsprache | Gibt einem Typ einen zweiten Namen. |
| [`var`](statements/kernsprache.md#var) | Kernsprache | Legt eine Variable an, die du später ändern darfst. |
| [`voice`](statements/audio.md#voice) | Audio | Spielt eine Sprachaufnahme und verbindet sie mit der nächsten Dialogzeile. |
| [`wait_move`](statements/bewegung-und-physik.md#wait_move) | Bewegung und Physik | Hält das Skript an, bis alle Tweens eines Sprites fertig sind. |
| [`wasd3d_init`](statements/buehne-3d.md#wasd3d_init) | 3D-Bühne | Setzt Laufgeschwindigkeit und Öffnungswinkel der Kamera. |
| [`wasd_init`](statements/bewegung-und-physik.md#wasd_init) | Bewegung und Physik | Lässt den Spieler einen Sprite mit Tastatur oder linkem Stick steuern. |
| [`wasd_stop`](statements/bewegung-und-physik.md#wasd_stop) | Bewegung und Physik | Beendet die Steuerung eines Sprites oder aller Sprites. |
| [`wert ?: ersatz`](statements/kernsprache.md#wert--ersatz) | Kernsprache | Nimmt den linken Wert, außer er ist `null`. |
| [`wert.feld`](statements/kernsprache.md#wertfeld) | Kernsprache | Liest ein Feld eines Records, eines Structs oder den Inhalt eines Newtypes. |
| [`wert?.feld`](statements/kernsprache.md#wertfeld-1) | Kernsprache | Liest ein Feld nur, wenn der Wert nicht `null` ist. |
| [`wert.feld = wert`](statements/kernsprache.md#wertfeld--wert) | Kernsprache | Ändert ein Feld eines `struct`. |
| [`wert |> funktion`](statements/kernsprache.md#wert--funktion) | Kernsprache | Reicht einen Wert als erstes Argument weiter, genannt Pipeline. |
| [`-wert und !wert`](statements/kernsprache.md#-wert-und-wert) | Kernsprache | Dreht das Vorzeichen (`-`) oder den Wahrheitswert (`!`) um. |
| [`while`](statements/kernsprache.md#while) | Kernsprache | Wiederholt einen Block, solange die Bedingung wahr ist. |
| [`while`](statements/kontrollfluss.md#while) | Kontrollfluss | Wiederholt einen Block, solange eine Bedingung stimmt. |
| [`window`](statements/dialog-und-text.md#window) | Dialog und Text | Merkt sich einen Wunsch für das Textfenster. **Die mitgelieferten Oberflächen werten ihn nicht aus. |
| [`with`](statements/buehne-2d.md#with) | Bühne in 2D | Eigene Zeile für Bildschirmwackeln. |
| [`x => ausdruck`](statements/kernsprache.md#x--ausdruck) | Kernsprache | Eine Funktion ohne Namen, kurz Lambda. |
| [`[x for x in liste]`](statements/kernsprache.md#x-for-x-in-liste) | Kernsprache | Baut aus einer Liste eine neue. |
| [`yield`](statements/kernsprache.md#yield) | Kernsprache | Liefert in einem Generator den nächsten Wert und pausiert. |
| [`ysort`](statements/buehne-2d.md#ysort) | Bühne in 2D | Zeichnet Sprites mit größerem `ypos` weiter vorn. |
| [`zone3d`](statements/buehne-3d.md#zone3d) | 3D-Bühne | Legt einen unsichtbaren Kasten an. |
| [`$`-Zuweisung](statements/kontrollfluss.md#-zuweisung) | Kontrollfluss | Setzt oder ändert eine Variable. |

## Funktionen und Objekte

| Name | Seite | Kurzbeschreibung |
| :--- | :--- | :--- |
| [`$`](functions/netzwerk-skripte.md#) | Netzwerk-Skripte | Gibt einer Variablen einen neuen Wert. |
| [`3D-Objekte`](functions/eingebaute-objekte.md#3d-objekte) | Eingebaute Objekte | Der Name eines mit `spawn3d` platzierten Objekts ist selbst ein Wert. |
| [`atan2`](functions/kernsprache-builtins.md#atan2) | Eingebaute Funktionen der Kernsprache | Winkel vom Nullpunkt zu einem Punkt. |
| [`await`](functions/netzwerk-skripte.md#await) | Netzwerk-Skripte | Wartet, bis eine Bedingung wahr ist. |
| [`await_all`](functions/kernsprache-builtins.md#await_all) | Eingebaute Funktionen der Kernsprache | Wartet, bis alle Aufgaben einer Liste fertig sind. |
| [`await_race`](functions/kernsprache-builtins.md#await_race) | Eingebaute Funktionen der Kernsprache | Wartet auf die erste erfolgreiche Aufgabe und bricht die anderen ab. |
| [`cancel`](functions/kernsprache-builtins.md#cancel) | Eingebaute Funktionen der Kernsprache | Bricht alle Aufgaben eines Bereichs ab und beendet den Bereich. |
| [`cancel_task`](functions/kernsprache-builtins.md#cancel_task) | Eingebaute Funktionen der Kernsprache | Bricht eine einzelne Aufgabe ab. |
| [`channel`](functions/kernsprache-builtins.md#channel) | Eingebaute Funktionen der Kernsprache | Legt einen Kanal an, über den Aufgaben Werte austauschen. |
| [`clone`](functions/kernsprache-builtins.md#clone) | Eingebaute Funktionen der Kernsprache | Liefert eine Kopie. |
| [`close`](functions/kernsprache-builtins.md#close) | Eingebaute Funktionen der Kernsprache | Schließt einen Kanal. |
| [`compare`](functions/kernsprache-builtins.md#compare) | Eingebaute Funktionen der Kernsprache | Vergleicht zwei Werte nach ihrer Reihenfolge. |
| [`default`](functions/netzwerk-skripte.md#default) | Netzwerk-Skripte | Legt eine eigene Variable an, die nur auf diesem Rechner gilt. |
| [`engine.version und engine.vjava`](functions/eingebaute-objekte.md#engineversion-und-enginevjava) | Eingebaute Objekte | Zeigt die Version der Engine und der Sprache im Text an. |
| [`filter`](functions/kernsprache-builtins.md#filter) | Eingebaute Funktionen der Kernsprache | Behält nur Elemente, für die eine Bedingung gilt. |
| [`flag`](functions/ausdruecke-und-methoden.md#flag) | Ausdrücke, Methoden und Funktionen im Skript | Fragt, ob ein Schalter eingeschaltet ist. |
| [`fold`](functions/kernsprache-builtins.md#fold) | Eingebaute Funktionen der Kernsprache | Fasst eine Liste zu einem Wert zusammen, zum Beispiel zu einer Summe. |
| [`frame`](functions/kernsprache-builtins.md#frame) | Eingebaute Funktionen der Kernsprache | Wartet bis zum nächsten Bild. |
| [`host`](functions/netzwerk-skripte.md#host) | Netzwerk-Skripte | Öffnet eine Sitzung. |
| [`if`](functions/netzwerk-skripte.md#if) | Netzwerk-Skripte | Führt einen Block nur bei wahrer Bedingung aus. |
| [`is_cancelled`](functions/kernsprache-builtins.md#is_cancelled) | Eingebaute Funktionen der Kernsprache | Fragt, ob eine Aufgabe abgebrochen wurde. |
| [`join`](functions/netzwerk-skripte.md#join) | Netzwerk-Skripte | Tritt einer Sitzung bei und wartet auf die Verbindung. |
| [`Listen-Methoden`](functions/ausdruecke-und-methoden.md#listen-methoden) | Ausdrücke, Methoden und Funktionen im Skript | Listen lesen und ändern. |
| [`lobby und rpc.sender`](functions/netzwerk-skripte.md#lobby-und-rpcsender) | Netzwerk-Skripte | Feste Namen mit Angaben zur Sitzung. |
| [`log`](functions/netzwerk-skripte.md#log) | Netzwerk-Skripte | Schreibt eine Zeile in das Protokoll. |
| [`map`](functions/kernsprache-builtins.md#map) | Eingebaute Funktionen der Kernsprache | Wendet eine Funktion auf jedes Element an. |
| [`Map-Methoden`](functions/ausdruecke-und-methoden.md#map-methoden) | Ausdrücke, Methoden und Funktionen im Skript | Eine Map ordnet Schlüsseln Werte zu. |
| [`Math`](functions/ausdruecke-und-methoden.md#math) | Ausdrücke, Methoden und Funktionen im Skript | Rechenfunktionen und die Konstanten `Math.PI`, `Math.E` und `Math.TAU`. |
| [`Math (Verweis)`](functions/eingebaute-objekte.md#math-verweis) | Eingebaute Objekte | Rechenfunktionen. |
| [`param`](functions/netzwerk-skripte.md#param) | Netzwerk-Skripte | Legt einen Wert fest, den der Start von außen mitgibt. |
| [`persistent`](functions/eingebaute-objekte.md#persistent) | Eingebaute Objekte | Speicher, der für alle Spielstände gemeinsam gilt. |
| [`print`](functions/kernsprache-builtins.md#print) | Eingebaute Funktionen der Kernsprache | Schreibt einen Wert in das Protokoll des Interpreters. |
| [`recv`](functions/kernsprache-builtins.md#recv) | Eingebaute Funktionen der Kernsprache | Holt den nächsten Wert aus einem Kanal. |
| [`@replicated`](functions/netzwerk-skripte.md#replicated) | Netzwerk-Skripte | Legt eine gemeinsame Variable an. |
| [`rpc`](functions/netzwerk-skripte.md#rpc) | Netzwerk-Skripte | Legt eine Funktion an, die beim Host läuft, oder ruft sie auf. |
| [`send`](functions/kernsprache-builtins.md#send) | Eingebaute Funktionen der Kernsprache | Legt einen Wert in einen Kanal. |
| [`sleep`](functions/kernsprache-builtins.md#sleep) | Eingebaute Funktionen der Kernsprache | Wartet eine Zeit lang, ohne andere Aufgaben anzuhalten. |
| [`spawn`](functions/kernsprache-builtins.md#spawn) | Eingebaute Funktionen der Kernsprache | Startet eine Aufgabe in einem Bereich, ohne auf sie zu warten. |
| [`sqrt`](functions/kernsprache-builtins.md#sqrt) | Eingebaute Funktionen der Kernsprache | Quadratwurzel. |
| [`state`](functions/eingebaute-objekte.md#state) | Eingebaute Objekte | Der Speicher aller Variablen der Geschichte. |
| [`str`](functions/kernsprache-builtins.md#str) | Eingebaute Funktionen der Kernsprache | Macht aus jedem Wert einen Text. |
| [`take`](functions/kernsprache-builtins.md#take) | Eingebaute Funktionen der Kernsprache | Holt die nächsten Werte aus einem Generator. |
| [`Text-Methoden`](functions/ausdruecke-und-methoden.md#text-methoden) | Ausdrücke, Methoden und Funktionen im Skript | Texte untersuchen, zerlegen und umformen. |
| [`toFloat`](functions/kernsprache-builtins.md#tofloat) | Eingebaute Funktionen der Kernsprache | Macht aus einer ganzen Zahl eine Kommazahl. |
| [`toInt`](functions/kernsprache-builtins.md#toint) | Eingebaute Funktionen der Kernsprache | Macht aus einer Kommazahl eine ganze Zahl. |
| [`trace`](functions/kernsprache-builtins.md#trace) | Eingebaute Funktionen der Kernsprache | Merkt sich eine Zahl für Tests und Messungen. |
| [`Zahlen-Methoden`](functions/ausdruecke-und-methoden.md#zahlen-methoden) | Ausdrücke, Methoden und Funktionen im Skript | Zahlen umwandeln und vergleichen. |

## UI-Elemente

| Name | Seite | Kurzbeschreibung |
| :--- | :--- | :--- |
| [`bar`](ui/elements.md#bar) | UI-Elemente | Waagerechter Balken. |
| [`button`](ui/elements.md#button) | UI-Elemente | Anderer Name für `textbutton` mit demselben Verhalten. |
| [`checkbox`](ui/elements.md#checkbox) | UI-Elemente | Kästchen für Ja oder Nein. |
| [`@container`](ui/styling-and-css-support.md#container) | Styling und CSS-Unterstützung | – |
| [`cssgrid`](ui/elements.md#cssgrid) | UI-Elemente | Raster nach dem Grid-Modell aus CSS mit Spuren, Flächen und Spannen. |
| [`custom`](ui/elements.md#custom) | UI-Elemente | Bindet eine eigene Java-Klasse als Widget ein. |
| [`drag`](ui/elements.md#drag) | UI-Elemente | Ein ziehbares Element oder ein Ziel in einer `draggroup`. |
| [`draggroup`](ui/elements.md#draggroup) | UI-Elemente | Fläche für Elemente, die man mit der Maus zieht. |
| [`draw`](ui/elements.md#draw) | UI-Elemente | Zeichenfläche für Java-Methoden mit `@Draw("<Name>")`. |
| [`elif`](ui/elements.md#elif) | UI-Elemente | Weitere Bedingung nach `if`. |
| [`else`](ui/elements.md#else) | UI-Elemente | Zweig, wenn keine Bedingung davor galt. |
| [`fixed`](ui/elements.md#fixed) | UI-Elemente | Freie Fläche. |
| [`flexbox`](ui/elements.md#flexbox) | UI-Elemente | Verteilt Kinder nach dem Flexbox-Modell aus CSS auf einer Achse, auf Wunsch mit Umbruch. |
| [`frame`](ui/elements.md#frame) | UI-Elemente | Kasten mit Hintergrund und Rahmen. |
| [`grid`](ui/elements.md#grid) | UI-Elemente | Raster mit gleich großen Zellen. |
| [`gridbox`](ui/elements.md#gridbox) | UI-Elemente | Raster mit fester Spaltenzahl, das die ganze verfügbare Fläche füllt. |
| [`hbox`](ui/elements.md#hbox) | UI-Elemente | Ordnet Kinder nebeneinander an. |
| [`hotbar`](ui/elements.md#hotbar) | UI-Elemente | Balken als Teil einer Bildkarte. |
| [`hotspot`](ui/elements.md#hotspot) | UI-Elemente | Unsichtbare klickbare Fläche. |
| [`if`](ui/elements.md#if) | UI-Elemente | Baut Kinder nur auf, wenn eine Bedingung gilt. |
| [`imagebutton`](ui/elements.md#imagebutton) | UI-Elemente | Knopf aus Bildern. |
| [`imagemap`](ui/elements.md#imagemap) | UI-Elemente | Bild mit klickbaren Flächen. |
| [`input`](ui/elements.md#input) | UI-Elemente | Einzeiliges Textfeld. |
| [`key`](ui/elements.md#key) | UI-Elemente | Bindet eine Taste an eine Action. |
| [`keyframes`](ui/styling-and-css-support.md#keyframes) | Styling und CSS-Unterstützung | Bewegt Werte über feste Zeitpunkte. |
| [`label`](ui/elements.md#label) | UI-Elemente | Anderer Name für `text` mit demselben Verhalten. |
| [`@media`](ui/styling-and-css-support.md#media) | Styling und CSS-Unterstützung | – |
| [`screen`](ui/elements.md#screen) | UI-Elemente | Legt eine Oberfläche mit einem Namen an, zum Beispiel ein Menü oder eine Statusanzeige. |
| [`selectbox`](ui/elements.md#selectbox) | UI-Elemente | Auswahlliste zum Aufklappen. |
| [`slider`](ui/elements.md#slider) | UI-Elemente | Schieberegler für eine Zahl. |
| [`startup`](ui/elements.md#startup) | UI-Elemente | Stellt den Startbildschirm ein, der beim Laden des Spiels erscheint. |
| [`tab`](ui/elements.md#tab) | UI-Elemente | Ein Reiter in einem `tabpanel`. |
| [`tabpanel`](ui/elements.md#tabpanel) | UI-Elemente | Fläche mit Reitern. |
| [`text`](ui/elements.md#text) | UI-Elemente | Zeigt Text. |
| [`textbutton`](ui/elements.md#textbutton) | UI-Elemente | Knopf mit Text. |
| [`theme`](ui/elements.md#theme) | UI-Elemente | Sammelt benannte Werte (Tokens), die Screens mit `var(--name)` lesen. |
| [`timer`](ui/elements.md#timer) | UI-Elemente | Führt nach einer Zeit eine Action aus. |
| [`toggleswitch`](ui/elements.md#toggleswitch) | UI-Elemente | Schalter für An oder Aus. |
| [`transition`](ui/styling-and-css-support.md#transition) | Styling und CSS-Unterstützung | Lässt Werte bei einem Zustandswechsel wie an einer Feder weich übergehen. |
| [`vbar`](ui/elements.md#vbar) | UI-Elemente | Senkrechter Balken, der sich von unten füllt. |
| [`vbox`](ui/elements.md#vbox) | UI-Elemente | Ordnet Kinder untereinander an. |
| [`viewport`](ui/elements.md#viewport) | UI-Elemente | Ausschnitt mit Bildlauf für hohen Inhalt. |
| [`vpgrid`](ui/elements.md#vpgrid) | UI-Elemente | Rollbares Raster mit festen Zellen. |
| [`window`](ui/elements.md#window) | UI-Elemente | Kasten mit Titelleiste. |

## Java-Schnittstellen für Spiele

| Name | Seite | Kurzbeschreibung |
| :--- | :--- | :--- |
| [`@->{ }<<`](api/embedded-java-scope.md#--) | Eingebettetes Java: Regeln und Umfang | – |
| [`Await.complete`](api/engine-api.md#awaitcomplete) | Engine-API für Java | Erfüllt das Ergebnis. |
| [`Await.isDone`](api/engine-api.md#awaitisdone) | Engine-API für Java | Fragt, ob das Ergebnis da ist. |
| [`Await.value`](api/engine-api.md#awaitvalue) | Engine-API für Java | Liest das Ergebnis. |
| [`@Draw`](api/events-and-hooks.md#draw) | Ereignisse und Hooks | Zeichnet eigene Grafik über das Spiel oder in ein Widget eines Screens. |
| [`engine.consumeLiveReloadRequested`](api/engine-api.md#engineconsumelivereloadrequested) | Engine-API für Java | Liest die Bitte um Neuladen und löscht sie. |
| [`engine.getClock`](api/engine-api.md#enginegetclock) | Engine-API für Java | Liefert die Uhr der Simulation. |
| [`engine.getConfig`](api/engine-api.md#enginegetconfig) | Engine-API für Java | Liefert die Einstellungen dieses Laufs. |
| [`engine.getEngineVersion`](api/engine-api.md#enginegetengineversion) | Engine-API für Java | Liefert Name und Version der Engine. |
| [`engine.getInput`](api/engine-api.md#enginegetinput) | Engine-API für Java | Liefert den Zustand von Tastatur, Maus und Gamepad. |
| [`engine.getLogger`](api/engine-api.md#enginegetlogger) | Engine-API für Java | Liefert das Protokoll mit eigenen Kategorien und Zuhörern. |
| [`engine.getProjectDescriptor`](api/engine-api.md#enginegetprojectdescriptor) | Engine-API für Java | Liefert die Angaben aus `project.vjava.json`. |
| [`engine.getPropertiesSnapshot`](api/engine-api.md#enginegetpropertiessnapshot) | Engine-API für Java | Kopiert alle freien Eigenschaften. |
| [`engine.getProperty`](api/engine-api.md#enginegetproperty) | Engine-API für Java | Liest eine freie Eigenschaft. |
| [`engine.getRenderBackendName`](api/engine-api.md#enginegetrenderbackendname) | Engine-API für Java | Liefert den Namen der Grafikausgabe. |
| [`engine.getService`](api/engine-api.md#enginegetservice) | Engine-API für Java | Sucht einen Dienst. |
| [`engine.hasService`](api/engine-api.md#enginehasservice) | Engine-API für Java | Fragt, ob ein Dienst angemeldet ist. |
| [`engine.isQuitRequested`](api/engine-api.md#engineisquitrequested) | Engine-API für Java | Fragt, ob das Beenden angefordert wurde. |
| [`engine.logDebug`](api/engine-api.md#enginelogdebug) | Engine-API für Java | Schreibt eine Meldung für die Fehlersuche. |
| [`engine.logError`](api/engine-api.md#enginelogerror) | Engine-API für Java | Schreibt einen Fehler ins Protokoll, auf Wunsch mit Exception. |
| [`engine.logInfo`](api/engine-api.md#engineloginfo) | Engine-API für Java | Schreibt einen Hinweis ins Protokoll. |
| [`engine.logWarn`](api/engine-api.md#enginelogwarn) | Engine-API für Java | Schreibt eine Warnung ins Protokoll. |
| [`engine.registerService`](api/engine-api.md#engineregisterservice) | Engine-API für Java | Legt ein Objekt unter einem Typ ab, damit anderer Code es findet. |
| [`engine.removeProperty`](api/engine-api.md#engineremoveproperty) | Engine-API für Java | Löscht eine freie Eigenschaft. |
| [`engine.requestLiveReload`](api/engine-api.md#enginerequestlivereload) | Engine-API für Java | Bittet die Engine, Skripte und Dateien im nächsten Bild neu zu laden. |
| [`engine.requestQuit`](api/engine-api.md#enginerequestquit) | Engine-API für Java | Bittet die Anwendung, am Ende des Bildes zu beenden. |
| [`engine.requireService`](api/engine-api.md#enginerequireservice) | Engine-API für Java | Sucht einen Dienst, der da sein muss. |
| [`engine.setProjectDescriptor`](api/engine-api.md#enginesetprojectdescriptor) | Engine-API für Java | Ersetzt die Projektangaben im Speicher. |
| [`engine.setProperty`](api/engine-api.md#enginesetproperty) | Engine-API für Java | Schreibt eine freie Eigenschaft. |
| [`engine.unregisterService`](api/engine-api.md#engineunregisterservice) | Engine-API für Java | Meldet einen Dienst ab. |
| [`@EveryFrame`](api/events-and-hooks.md#everyframe) | Ereignisse und Hooks | Läuft in jedem Takt der Simulation. |
| [`FakeGame.advance`](api/engine-api.md#fakegameadvance) | Engine-API für Java | Lässt Spielzeit vergehen und führt fällige `after`-Aufgaben aus. |
| [`FakeGame.events`](api/engine-api.md#fakegameevents) | Engine-API für Java | Liefert das Protokoll aller Aufrufe in Reihenfolge. |
| [`FakeGame.inject`](api/engine-api.md#fakegameinject) | Engine-API für Java | Setzt alle Felder vom Typ `Game` in einem Objekt auf dieses `FakeGame`. |
| [`FakeGame.jumps`](api/engine-api.md#fakegamejumps) | Engine-API für Java | Liefert die Ziele aller `jump`-Aufrufe. |
| [`FakeGame.returnFrom`](api/engine-api.md#fakegamereturnfrom) | Engine-API für Java | Beendet einen offenen `call` und ruft dessen `onReturn` auf. |
| [`Game.after`](api/engine-api.md#gameafter) | Engine-API für Java | Führt eine Aufgabe nach einer Spielzeit im Spiel-Takt aus. |
| [`Game.audio`](api/engine-api.md#gameaudio) | Engine-API für Java | Liefert den Zugriff auf Musik und Klänge. |
| [`GameAudio.music`](api/engine-api.md#gameaudiomusic) | Engine-API für Java | Spielt eine Datei auf dem Kanal `music` in einer Schleife. |
| [`GameAudio.sound`](api/engine-api.md#gameaudiosound) | Engine-API für Java | Spielt eine Datei einmal auf dem Kanal `sound`. |
| [`GameAudio.stopMusic`](api/engine-api.md#gameaudiostopmusic) | Engine-API für Java | Hält die Musik sofort an. |
| [`Game.call`](api/engine-api.md#gamecall) | Engine-API für Java | Ruft ein Label als Unterprogramm auf. |
| [`GameCanvas.clicked`](api/engine-api.md#gamecanvasclicked) | Engine-API für Java | Fragt, ob in diesem Takt geklickt oder getippt wurde. |
| [`GameCanvas.height`](api/engine-api.md#gamecanvasheight) | Engine-API für Java | Höhe der Fläche. |
| [`GameCanvas.image`](api/engine-api.md#gamecanvasimage) | Engine-API für Java | Zeichnet ein Bild und zieht es auf die angegebene Größe. |
| [`GameCanvas.line`](api/engine-api.md#gamecanvasline) | Engine-API für Java | Zeichnet eine Strecke. |
| [`GameCanvas.mouseX`](api/engine-api.md#gamecanvasmousex) | Engine-API für Java | Waagerechte Position des Zeigers, bezogen auf die Fläche. |
| [`GameCanvas.mouseY`](api/engine-api.md#gamecanvasmousey) | Engine-API für Java | Senkrechte Position des Zeigers, bezogen auf die Fläche. |
| [`GameCanvas.pressed`](api/engine-api.md#gamecanvaspressed) | Engine-API für Java | Fragt, ob eine Aktion in diesem Takt neu gedrückt wurde. |
| [`GameCanvas.rect`](api/engine-api.md#gamecanvasrect) | Engine-API für Java | Zeichnet ein gefülltes Rechteck. |
| [`GameCanvas.text`](api/engine-api.md#gamecanvastext) | Engine-API für Java | Zeichnet eine Textzeile in 28 logischen Pixeln Höhe. |
| [`GameCanvas.width`](api/engine-api.md#gamecanvaswidth) | Engine-API für Java | Breite der Fläche. |
| [`Game.jump`](api/engine-api.md#gamejump) | Engine-API für Java | Springt ohne Rückkehr in ein Label. |
| [`Game.log`](api/engine-api.md#gamelog) | Engine-API für Java | Liefert den Zugriff auf das Protokoll der Engine. |
| [`GameLog.info`](api/engine-api.md#gameloginfo) | Engine-API für Java | Schreibt einen Hinweis. |
| [`GameLog.warn`](api/engine-api.md#gamelogwarn) | Engine-API für Java | Schreibt eine Warnung. |
| [`Game.scene`](api/engine-api.md#gamescene) | Engine-API für Java | Liefert den Zugriff auf Hintergrund und Figuren der 2D-Bühne. |
| [`GameScene.background`](api/engine-api.md#gamescenebackground) | Engine-API für Java | Setzt den Hintergrund. |
| [`GameScene.hide`](api/engine-api.md#gamescenehide) | Engine-API für Java | Entfernt eine Figur. |
| [`GameScene.show`](api/engine-api.md#gamesceneshow) | Engine-API für Java | Stellt ein Bild an eine Position. |
| [`Game.stage3d`](api/engine-api.md#gamestage3d) | Engine-API für Java | Liefert den Zugriff auf Objekte der 3D-Bühne. |
| [`GameStage.despawn`](api/engine-api.md#gamestagedespawn) | Engine-API für Java | Entfernt ein Objekt. |
| [`GameStage.move`](api/engine-api.md#gamestagemove) | Engine-API für Java | Setzt ein Objekt sofort an eine neue Position. |
| [`GameStage.position`](api/engine-api.md#gamestageposition) | Engine-API für Java | Liest die Position eines Objekts. |
| [`GameStage.spawn`](api/engine-api.md#gamestagespawn) | Engine-API für Java | Stellt ein Objekt in die Welt. |
| [`Game.vars`](api/engine-api.md#gamevars) | Engine-API für Java | Liefert den Zugriff auf die Skriptvariablen. |
| [`GameVars.get`](api/engine-api.md#gamevarsget) | Engine-API für Java | Liest eine Variable. |
| [`GameVars.getInt`](api/engine-api.md#gamevarsgetint) | Engine-API für Java | Liest eine Zahl als `int`. |
| [`GameVars.set`](api/engine-api.md#gamevarsset) | Engine-API für Java | Schreibt eine Variable. |
| [`IsolatedPlugin.invoke`](api/engine-api.md#isolatedplugininvoke) | Engine-API für Java | Führt einen Befehl aus. |
| [`IsolatedPlugin.start`](api/engine-api.md#isolatedpluginstart) | Engine-API für Java | Startet das Plugin. |
| [`IsolatedPlugin.stop`](api/engine-api.md#isolatedpluginstop) | Engine-API für Java | Beendet das Plugin. |
| [`@Keep`](api/events-and-hooks.md#keep) | Ereignisse und Hooks | Behält den Namen beim Verschleiern. |
| [`new Await`](api/engine-api.md#new-await) | Engine-API für Java | Erzeugt ein offenes Ergebnis. |
| [`new EngineAPI`](api/engine-api.md#new-engineapi) | Engine-API für Java | Erzeugt eine Engine-Fassade. |
| [`new FakeGame`](api/engine-api.md#new-fakegame) | Engine-API für Java | Erzeugt eine leere Umgebung ohne Variablen. |
| [`new PluginSecurityException`](api/engine-api.md#new-pluginsecurityexception) | Engine-API für Java | Erzeugt die Exception. |
| [`@OnClick`](api/events-and-hooks.md#onclick) | Ereignisse und Hooks | Läuft, wenn der Spieler ein 3D-Objekt oder ein 2D-Bild anklickt oder benutzt. |
| [`@OnLabel`](api/events-and-hooks.md#onlabel) | Ereignisse und Hooks | Läuft, wenn das Skript ein Label betritt. |
| [`@OnLoad`](api/events-and-hooks.md#onload) | Ereignisse und Hooks | Läuft, nachdem ein Zustand wiederhergestellt wurde. |
| [`@OnSave`](api/events-and-hooks.md#onsave) | Ereignisse und Hooks | Läuft unmittelbar vor dem Speichern. |
| [`@OnZone`](api/events-and-hooks.md#onzone) | Ereignisse und Hooks | Läuft, wenn die Spielfigur eine 3D-Zone betritt. |
| [`persistent.get`](api/engine-api.md#persistentget) | Engine-API für Java | Liest einen dauerhaften Wert. |
| [`persistent.getOrDefault`](api/engine-api.md#persistentgetordefault) | Engine-API für Java | Liest einen dauerhaften Wert mit Ersatzwert. |
| [`persistent.getUnlockedAchievements`](api/engine-api.md#persistentgetunlockedachievements) | Engine-API für Java | Liefert die Ids aller freigeschalteten Erfolge. |
| [`persistent.getUnlockedCgs`](api/engine-api.md#persistentgetunlockedcgs) | Engine-API für Java | Liefert die Ids aller freigeschalteten Galeriebilder. |
| [`persistent.getUnlockedEndings`](api/engine-api.md#persistentgetunlockedendings) | Engine-API für Java | Liefert die Ids aller freigeschalteten Enden. |
| [`persistent.getUnlockedTracks`](api/engine-api.md#persistentgetunlockedtracks) | Engine-API für Java | Liefert die Ids aller freigeschalteten Musikstücke. |
| [`persistent.has`](api/engine-api.md#persistenthas) | Engine-API für Java | Fragt, ob ein dauerhafter Wert gesetzt ist. |
| [`persistent.isAchievementUnlocked`](api/engine-api.md#persistentisachievementunlocked) | Engine-API für Java | Fragt, ob ein Erfolg freigeschaltet ist. |
| [`persistent.isCgUnlocked`](api/engine-api.md#persistentiscgunlocked) | Engine-API für Java | Fragt, ob ein Galeriebild freigeschaltet ist. |
| [`persistent.isEndingUnlocked`](api/engine-api.md#persistentisendingunlocked) | Engine-API für Java | Fragt, ob ein Ende freigeschaltet ist. |
| [`persistent.isLineRead`](api/engine-api.md#persistentislineread) | Engine-API für Java | Fragt, ob eine Dialogzeile gelesen wurde. |
| [`persistent.isTrackUnlocked`](api/engine-api.md#persistentistrackunlocked) | Engine-API für Java | Fragt, ob ein Musikstück freigeschaltet ist. |
| [`persistent.markLineRead`](api/engine-api.md#persistentmarklineread) | Engine-API für Java | Merkt eine Dialogzeile als gelesen. |
| [`persistent.set`](api/engine-api.md#persistentset) | Engine-API für Java | Schreibt einen dauerhaften Wert. |
| [`persistent.unlockAchievement`](api/engine-api.md#persistentunlockachievement) | Engine-API für Java | Schaltet einen Erfolg frei. |
| [`persistent.unlockCg`](api/engine-api.md#persistentunlockcg) | Engine-API für Java | Schaltet ein Galeriebild frei. |
| [`persistent.unlockEnding`](api/engine-api.md#persistentunlockending) | Engine-API für Java | Schaltet ein Ende frei. |
| [`persistent.unlockTrack`](api/engine-api.md#persistentunlocktrack) | Engine-API für Java | Schaltet ein Musikstück frei. |
| [`PluginCapability.fromId`](api/engine-api.md#plugincapabilityfromid) | Engine-API für Java | Sucht ein Recht nach seiner Kennung. |
| [`PluginCapability.id`](api/engine-api.md#plugincapabilityid) | Engine-API für Java | Liefert die Kennung für das Manifest. |
| [`PluginContext.grantedCapabilities`](api/engine-api.md#plugincontextgrantedcapabilities) | Engine-API für Java | Liefert die Rechte aus dem Manifest. |
| [`PluginContext.log`](api/engine-api.md#plugincontextlog) | Engine-API für Java | Schreibt einen Hinweis ins Protokoll der Engine. |
| [`PluginContext.pluginId`](api/engine-api.md#plugincontextpluginid) | Engine-API für Java | Liefert die Id aus dem Manifest. |
| [`PluginContext.service`](api/engine-api.md#plugincontextservice) | Engine-API für Java | Liefert einen Dienst des Hosts. |
| [`PluginEventBus.publish`](api/engine-api.md#plugineventbuspublish) | Engine-API für Java | Schickt eine Nachricht sofort an alle passenden Empfänger, im Thread des Senders. |
| [`PluginEventBus.subscribe`](api/engine-api.md#plugineventbussubscribe) | Engine-API für Java | Meldet alle öffentlichen Methoden mit `@PluginEventListener` eines Objekts an. |
| [`PluginEventBus.unsubscribe`](api/engine-api.md#plugineventbusunsubscribe) | Engine-API für Java | Meldet alle Methoden eines Objekts ab. |
| [`PluginFileService.read`](api/engine-api.md#pluginfileserviceread) | Engine-API für Java | Liest eine Datei. |
| [`PluginFileService.root`](api/engine-api.md#pluginfileserviceroot) | Engine-API für Java | Liefert den Namen des Datenordners. |
| [`PluginFileService.write`](api/engine-api.md#pluginfileservicewrite) | Engine-API für Java | Schreibt eine Datei. |
| [`PluginSecurityException.missingCapability`](api/engine-api.md#pluginsecurityexceptionmissingcapability) | Engine-API für Java | Liefert das fehlende Recht. |
| [`PluginSecurityException.pluginId`](api/engine-api.md#pluginsecurityexceptionpluginid) | Engine-API für Java | Liefert die Id des Plugins. |
| [`@Save`](api/events-and-hooks.md#save) | Ereignisse und Hooks | Nimmt ein Feld in den Spielstand auf. |
| [`scene.despawnSprite`](api/engine-api.md#scenedespawnsprite) | Engine-API für Java | Entfernt ein Bild samt Bewegungen und Bindungen. |
| [`scene.getActiveSprite`](api/engine-api.md#scenegetactivesprite) | Engine-API für Java | Sucht eine Figur auf der Bühne. |
| [`scene.getActiveSprites`](api/engine-api.md#scenegetactivesprites) | Engine-API für Java | Liefert alle Figuren auf der Bühne. |
| [`scene.getBackgroundTag`](api/engine-api.md#scenegetbackgroundtag) | Engine-API für Java | Liefert den Namen des Hintergrunds. |
| [`scene.hideSprite`](api/engine-api.md#scenehidesprite) | Engine-API für Java | Entfernt eine Figur. |
| [`scene.imagePath`](api/engine-api.md#sceneimagepath) | Engine-API für Java | Löst einen Bildnamen in einen Pfad auf. |
| [`scene.moveSprite`](api/engine-api.md#scenemovesprite) | Engine-API für Java | Bewegt eine Figur. |
| [`scene.registerImageDefinition`](api/engine-api.md#sceneregisterimagedefinition) | Engine-API für Java | Meldet einen Bildnamen an, wie `image` im Skript. |
| [`scene.registerTransform`](api/engine-api.md#sceneregistertransform) | Engine-API für Java | Meldet eine Position unter einem Namen an, wie `transform` im Skript. |
| [`scene.setScene`](api/engine-api.md#scenesetscene) | Engine-API für Java | Setzt den Hintergrund und entfernt alle Figuren und Bewegungen. |
| [`scene.setTimeScale`](api/engine-api.md#scenesettimescale) | Engine-API für Java | Setzt das Tempo von Bewegungen und Animationen. |
| [`scene.setYSortEnabled`](api/engine-api.md#scenesetysortenabled) | Engine-API für Java | Schaltet die Sortierung nach der Höhe ein: Figuren weiter unten liegen vorn. |
| [`scene.showSprite`](api/engine-api.md#sceneshowsprite) | Engine-API für Java | Zeigt eine Figur. |
| [`scene.spawnSprite`](api/engine-api.md#scenespawnsprite) | Engine-API für Java | Stellt ein Bild an eine Pixelposition. |
| [`state.blockRollback`](api/engine-api.md#stateblockrollback) | Engine-API für Java | Setzt eine Grenze: Der Spieler kann nicht mehr hinter diese Stelle zurückrollen. |
| [`state.clear`](api/engine-api.md#stateclear) | Engine-API für Java | Löscht alle Variablen und alle Punkte zum Zurückrollen. |
| [`state.get`](api/engine-api.md#stateget) | Engine-API für Java | Liest eine Variable. |
| [`state.getBoolean`](api/engine-api.md#stategetboolean) | Engine-API für Java | Liest eine Variable als Wahrheitswert. |
| [`state.getDouble`](api/engine-api.md#stategetdouble) | Engine-API für Java | Liest eine Variable als `double`. |
| [`state.getInt`](api/engine-api.md#stategetint) | Engine-API für Java | Liest eine Variable als `int`. |
| [`state.getOrDefault`](api/engine-api.md#stategetordefault) | Engine-API für Java | Liest eine Variable mit Ersatzwert. |
| [`state.getString`](api/engine-api.md#stategetstring) | Engine-API für Java | Liest eine Variable als Text. |
| [`state.has`](api/engine-api.md#statehas) | Engine-API für Java | Fragt, ob eine Variable gesetzt ist. |
| [`state.isRollbackBlocked`](api/engine-api.md#stateisrollbackblocked) | Engine-API für Java | Fragt, ob an der jetzigen Stelle eine Grenze gilt. |
| [`state.keys`](api/engine-api.md#statekeys) | Engine-API für Java | Liefert die Namen aller Variablen. |
| [`state.remove`](api/engine-api.md#stateremove) | Engine-API für Java | Löscht eine Variable. |
| [`state.restoreMap`](api/engine-api.md#staterestoremap) | Engine-API für Java | Ersetzt alle Variablen durch den Inhalt einer Map. |
| [`state.set`](api/engine-api.md#stateset) | Engine-API für Java | Schreibt eine Variable. |
| [`state.snapshotMap`](api/engine-api.md#statesnapshotmap) | Engine-API für Java | Kopiert alle Variablen. |
| [`state.transaction`](api/engine-api.md#statetransaction) | Engine-API für Java | Führt mehrere Änderungen zusammen aus. |
| [`@VJava`](api/events-and-hooks.md#vjava) | Ereignisse und Hooks | Macht eine öffentliche Methode aus dem Skript aufrufbar. |
