# Alle Anweisungen und Deklarationen

<!-- Erzeugt von scripts/docs/check_docs.py --write-index. Nicht von Hand ändern. -->

Alphabetische Übersicht aller Anweisungen, Deklarationen und Sprachelemente von vJava.

## Seiten nach Bereich

- [Audio](audio.md)
- [Bewegung und Physik](bewegung-und-physik.md)
- [Bühne in 2D](buehne-2d.md)
- [3D-Bühne](buehne-3d.md)
- [Deklarationen](deklarationen.md)
- [Dialog und Text](dialog-und-text.md)
- [Eingabe, Körper, Tilemaps und Verhalten](eingabe-koerper-tilemap.md)
- [Kernsprache](kernsprache.md)
- [Kontrollfluss](kontrollfluss.md)

## Alphabetisch

| Name | Seite | Kurzbeschreibung |
| :--- | :--- | :--- |
| [`_`](kernsprache.md#_) | Kernsprache | Passt auf alles und merkt sich nichts. |
| [`(a, b)`](kernsprache.md#a-b) | Kernsprache | Fasst mehrere Werte mit verschiedenen Typen zusammen, genannt Tupel. |
| [`[a, b]`](kernsprache.md#a-b-1) | Kernsprache | Erzeugt eine unveränderliche Liste. |
| [`action`, `analog` und `digital`](eingabe-koerper-tilemap.md#action-analog-und-digital) | Eingabe, Körper, Tilemaps und Verhalten | Bindet eine Aktion an ein oder mehrere Steuerelemente. |
| [`after`](kontrollfluss.md#after) | Kontrollfluss | Startet einen Zeitgeber. |
| [`$` am linken Rand](deklarationen.md#-am-linken-rand) | Deklarationen | Eine Zuweisung außerhalb eines Labels. |
| [`anim_state`](buehne-2d.md#anim_state) | Bühne in 2D | Wechselt das Bild eines Sprites von selbst, je nachdem ob er steht, läuft oder springt. |
| [`apply_snapshot`](audio.md#apply_snapshot) | Audio | Blendet auf eine `audio_snapshot`-Mischeinstellung über. |
| [`@async_iter`](kernsprache.md#async_iter) | Kernsprache | Macht aus einer asynchronen Funktion eine Quelle: Jedes `yield` sendet in einen Kanal. |
| [`async def`](kernsprache.md#async-def) | Kernsprache | Legt eine Funktion an, die warten kann, ohne das Spiel anzuhalten (eine Koroutine). |
| [`attach`](buehne-2d.md#attach) | Bühne in 2D | Hängt einen Sprite an einen anderen, zum Beispiel ein Schwert an eine Hand. |
| [`attract`](bewegung-und-physik.md#attract) | Bewegung und Physik | Zieht einen Sprite wie ein Magnet zu einem anderen, sobald dieser nah genug ist. |
| [`@audio_material`](audio.md#audio_material) | Audio | Ordnet einer Fläche ein Material für die Raumakustik zu. **Wird gelesen und vom Linter geprüft, ohne Wirkung im Spiel.** |
| [`@audio_portal`](audio.md#audio_portal) | Audio | Beschreibt eine Öffnung zwischen zwei Räumen, durch die Schall geht. **Wird nur gelesen, ohne Wirkung im Spiel.** |
| [`audio_snapshot`](audio.md#audio_snapshot) | Audio | Beschreibt eine Mischeinstellung: Wie viel leiser jeder genannte Kanal werden soll. |
| [`audio_zone`](audio.md#audio_zone) | Audio | Beschreibt einen Bereich im Raum mit eigenem Klang. **Wird nur gelesen, ohne Prüfung und ohne Wirkung.** |
| [`ausdruck als anweisung`](kernsprache.md#ausdruck-als-anweisung) | Kernsprache | Ein Ausdruck, meist ein Aufruf, steht allein in einer Zeile. |
| [`@autotile`](eingabe-koerper-tilemap.md#autotile) | Eingabe, Körper, Tilemaps und Verhalten | Nennt die Regel, nach der Ränder und Ecken einer Ebene passend zu den Nachbarn gewählt werden sollen. |
| [`await`](kernsprache.md#await) | Kernsprache | Wartet auf das Ergebnis einer Aufgabe. |
| [`await`](kontrollfluss.md#await) | Kontrollfluss | Wartet, bis eine Java-Methode fertig ist. |
| [`behavior`](eingabe-koerper-tilemap.md#behavior) | Eingabe, Körper, Tilemaps und Verhalten | Beschreibt einen Verhaltensbaum. |
| [`block_rollback`](dialog-und-text.md#block_rollback) | Dialog und Text | Verhindert, dass der Spieler über diese Stelle zurückblättert. |
| [`bloom3d`](buehne-3d.md#bloom3d) | 3D-Bühne | Schaltet Bloom ein oder aus. |
| [`body`](eingabe-koerper-tilemap.md#body) | Eingabe, Körper, Tilemaps und Verhalten | Beschreibt einen Physikkörper für die 3D-Physik der Engine. |
| [`@BoxCollider`, `@SphereCollider` und `@CapsuleCollider`](eingabe-koerper-tilemap.md#boxcollider-spherecollider-und-capsulecollider) | Eingabe, Körper, Tilemaps und Verhalten | Legen die Form des Körpers fest: Quader, Kugel oder Kapsel. |
| [`call`](kontrollfluss.md#call) | Kontrollfluss | Führt ein anderes Label aus und kehrt danach zurück. |
| [`camera`](buehne-2d.md#camera) | Bühne in 2D | Verschiebt den Hintergrund passend zur Lage eines Sprites. |
| [`camera3d`](buehne-3d.md#camera3d) | 3D-Bühne | Fährt die Kamera an einen Punkt oder richtet sie auf einen Punkt. |
| [`climb_zone`](bewegung-und-physik.md#climb_zone) | Bewegung und Physik | Legt eine Leiter oder Ranke an: Darin ruht die Schwerkraft, und hoch und runter funktionieren. |
| [`collider`](bewegung-und-physik.md#collider) | Bewegung und Physik | Legt unsichtbare Wände an, die mit `wasd_init` gesteuerte Sprites aufhalten. |
| [`collision_mask`](bewegung-und-physik.md#collision_mask) | Bewegung und Physik | Ordnet einen Sprite einer Schicht zu und legt fest, mit welchen Schichten er zusammenstößt. |
| [`combo`](eingabe-koerper-tilemap.md#combo) | Eingabe, Körper, Tilemaps und Verhalten | Beschreibt eine Folge von Aktionen, die schnell nacheinander kommen soll. |
| [`condition`, `action` und `subtree`](eingabe-koerper-tilemap.md#condition-action-und-subtree) | Eingabe, Körper, Tilemaps und Verhalten | Blätter haben keine Kinder. |
| [`config`](deklarationen.md#config) | Deklarationen | Setzt Einstellungen für das ganze Projekt. |
| [`def`](kernsprache.md#def) | Kernsprache | Legt eine Funktion an. |
| [`default`](deklarationen.md#default) | Deklarationen | Gibt einer Variable ihren Startwert. |
| [`define`](deklarationen.md#define) | Deklarationen | Legt eine Figur mit Name und Farbe an. |
| [`def (lokal)`](kernsprache.md#def-lokal) | Kernsprache | Legt eine Funktion in einer Funktion an. |
| [`defmacro`](kernsprache.md#defmacro) | Kernsprache | Legt ein Makro an: eine Vorlage aus Anweisungen, die an der Aufrufstelle eingesetzt wird. |
| [`@deprecated`](kernsprache.md#deprecated) | Kernsprache | Kennzeichnet eine Funktion als veraltet. |
| [`@derive`](kernsprache.md#derive) | Kernsprache | Bittet um fertige Hilfen für einen Datentyp. |
| [`despawn`](buehne-2d.md#despawn) | Bühne in 2D | Entfernt einen Sprite samt allen Einstellungen, die an seinem Tag hängen. |
| [`despawn3d`](buehne-3d.md#despawn3d) | 3D-Bühne | Entfernt ein platziertes Objekt. |
| [Doc-Kommentare](deklarationen.md#doc-kommentare) | Deklarationen | Kommentare mit drei Schrägstrichen beschreiben die Deklaration darunter. |
| [`dsp_bus`](audio.md#dsp_bus) | Audio | Beschreibt einen Mischbus: eine Sammelstelle, die mehrere Klänge gemeinsam regelt. **Die Engine schließt ihn nicht an.** Aus Java kannst du ihn mit `AudioBusMatrix` benutzen. |
| [`dsp_node`](audio.md#dsp_node) | Audio | Beschreibt einen Effekt mit Art und Namen. **Wird nur gelesen. |
| [`!effekt`](kernsprache.md#effekt) | Kernsprache | Macht Nebenwirkungen sichtbar. |
| [`ensures`](kernsprache.md#ensures) | Kernsprache | Verspricht eine Bedingung für das Ergebnis. |
| [`enum`](kernsprache.md#enum) | Kernsprache | Legt einen Typ an, der genau eine von mehreren Varianten ist. |
| [`ergebnis?`](kernsprache.md#ergebnis) | Kernsprache | Packt ein Ergebnis aus oder beendet die Funktion sofort mit dem Fehlerwert. |
| [`explore3d`](buehne-3d.md#explore3d) | 3D-Bühne | Übergibt die Steuerung an den Spieler. |
| [`export`](kernsprache.md#export) | Kernsprache | Gibt Namen für andere Module frei. |
| [`extend`](kernsprache.md#extend) | Kernsprache | Gibt einem vorhandenen Typ neue Methoden, auch einem eingebauten wie `Int`. |
| [`f >> g`](kernsprache.md#f--g) | Kernsprache | Verbindet zwei Funktionen zu einer neuen: erst `f`, dann `g`. |
| [`fog3d`](buehne-3d.md#fog3d) | 3D-Bühne | Setzt Farbe und Dichte des Nebels. |
| [`follow`](bewegung-und-physik.md#follow) | Bewegung und Physik | Lässt einen Sprite einem anderen nachlaufen, zum Beispiel einen Begleiter oder Gegner. |
| [`funktion(argumente)`](kernsprache.md#funktionargumente) | Kernsprache | Ruft eine Funktion, einen Konstruktor oder eine Methode auf. |
| [`gen fn`](kernsprache.md#gen-fn) | Kernsprache | Legt einen Generator an. |
| [`goap_action`](eingabe-koerper-tilemap.md#goap_action) | Eingabe, Körper, Tilemaps und Verhalten | Beschreibt eine Aktion für den Planer (GOAP). |
| [`hide`](buehne-2d.md#hide) | Bühne in 2D | Nimmt einen Sprite von der Bühne. |
| [`hide3d`](buehne-3d.md#hide3d) | 3D-Bühne | Blendet die 3D-Bühne aus. |
| [`hitbox`](bewegung-und-physik.md#hitbox) | Bewegung und Physik | Gibt einem Sprite eine eigene Fläche für Kollisionen, meist kleiner als das Bild. |
| [Host-Befehle](kontrollfluss.md#host-befehle) | Kontrollfluss | Reicht eine Zeile an Java-Code weiter, der dafür angemeldet ist. |
| [`@hot`](kernsprache.md#hot) | Kernsprache | Kennzeichnet eine Funktion, die sehr oft läuft. |
| [`if`](kernsprache.md#if) | Kernsprache | Führt je nach Bedingung einen von mehreren Blöcken aus. |
| [`if`](kontrollfluss.md#if) | Kontrollfluss | Führt einen Block nur aus, wenn eine Bedingung stimmt. |
| [`if then else`](kernsprache.md#if-then-else) | Kernsprache | Wählt einen von zwei Werten. |
| [`image`](deklarationen.md#image) | Deklarationen | Gibt einer Bilddatei einen kurzen Namen für `scene` und `show`. |
| [`impl`](kernsprache.md#impl) | Kernsprache | Setzt einen Trait für einen Typ um. |
| [`import`](kernsprache.md#import) | Kernsprache | Macht Namen eines anderen Moduls sichtbar. |
| [`impulse`](bewegung-und-physik.md#impulse) | Bewegung und Physik | Gibt einem Sprite einen Stoß, zum Beispiel an einem Trampolin. |
| [`include`](deklarationen.md#include) | Deklarationen | Nennt eine andere Skriptdatei. |
| [`@inline`](kernsprache.md#inline) | Kernsprache | Bittet darum, eine kleine Funktion direkt an der Aufrufstelle einzusetzen. |
| [`input`](dialog-und-text.md#input) | Dialog und Text | Fragt den Spieler nach einem Text und legt ihn in einer Variable ab. |
| [`input_set`](eingabe-koerper-tilemap.md#input_set) | Eingabe, Körper, Tilemaps und Verhalten | Fasst Aktionen zu einem Satz zusammen. |
| [`inverter`, `force_success`, `repeater`, `cooldown`, `timeout` und `blackboard`](eingabe-koerper-tilemap.md#inverter-force_success-repeater-cooldown-timeout-und-blackboard) | Eingabe, Körper, Tilemaps und Verhalten | Dekoratoren haben genau ein Kind. |
| [Java-Block](kontrollfluss.md#java-block) | Kontrollfluss | Führt Java-Code mitten in der Geschichte aus. |
| [Java-Block am linken Rand](deklarationen.md#java-block-am-linken-rand) | Deklarationen | Java-Code, der einmal je neuem Spiel läuft. |
| [`@Java import`](deklarationen.md#java-import) | Deklarationen | Macht Java-Klassen aus deinem Projekt im Skript bekannt. |
| [`jump`](kontrollfluss.md#jump) | Kontrollfluss | Springt zu einem anderen Label und kommt nicht zurück. |
| [Klassenaufruf](kontrollfluss.md#klassenaufruf) | Kontrollfluss | Ruft eine Methode deiner Java-Klasse in einer eigenen Zeile auf. |
| [`knockback`](bewegung-und-physik.md#knockback) | Bewegung und Physik | Stößt einen Sprite zurück und lässt den Schub abklingen. |
| [`label`](deklarationen.md#label) | Deklarationen | Ein benannter Abschnitt der Geschichte. |
| [`@layer`](eingabe-koerper-tilemap.md#layer) | Eingabe, Körper, Tilemaps und Verhalten | Fügt der Karte eine Ebene hinzu, zum Beispiel Boden oder Dächer. |
| [`layeredimage`](deklarationen.md#layeredimage) | Deklarationen | Baut eine Figur aus mehreren Bildebenen zusammen, etwa Körper, Kleidung und Gesicht. |
| [`let`](kernsprache.md#let) | Kernsprache | Legt einen Wert mit festem Namen an. |
| [`light3d`](buehne-3d.md#light3d) | 3D-Bühne | Setzt, ersetzt oder entfernt ein Punktlicht. |
| [`links + rechts`](kernsprache.md#links--rechts) | Kernsprache | Rechnet, vergleicht oder verknüpft zwei Werte. |
| [`literale`](kernsprache.md#literale) | Kernsprache | Feste Werte, direkt im Quelltext geschrieben. |
| [`literal (muster)`](kernsprache.md#literal-muster) | Kernsprache | Passt, wenn der Wert gleich dem Literal ist. |
| [`local`](kontrollfluss.md#local) | Kontrollfluss | Setzt eine Variable nur bis zum Ende des aktuellen `call`. |
| [`macro`](deklarationen.md#macro) | Deklarationen | Eine Textvorlage für wiederkehrende Zeilen. |
| [`match`](kernsprache.md#match) | Kernsprache | Vergleicht einen Wert nacheinander mit Mustern und liefert den Wert des ersten passenden Zweigs. |
| [`match`](kontrollfluss.md#match) | Kontrollfluss | Vergleicht einen Wert mit mehreren Möglichkeiten. |
| [`material3d`](buehne-3d.md#material3d) | 3D-Bühne | Färbt ein platziertes Objekt sofort um. |
| [`menu`](dialog-und-text.md#menu) | Dialog und Text | Lässt den Spieler wählen. |
| [`module`](kernsprache.md#module) | Kernsprache | Gibt dem Modul einen festen Namen. |
| [`move`](bewegung-und-physik.md#move) | Bewegung und Physik | Bewegt einen Sprite geradlinig zu einem festen Punkt. |
| [`move_by`](bewegung-und-physik.md#move_by) | Bewegung und Physik | Verschiebt einen Sprite um einen Abstand, ausgehend von seiner aktuellen Lage. |
| [`move_path`](bewegung-und-physik.md#move_path) | Bewegung und Physik | Bewegt einen Sprite auf einer Bézier-Kurve, zum Beispiel für einen Wurf. |
| [`moving_platform`](bewegung-und-physik.md#moving_platform) | Bewegung und Physik | Lässt eine Plattform zwischen zwei Punkten pendeln und Mitfahrer tragen. |
| [`music_graph`](audio.md#music_graph) | Audio | Beschreibt Musik als Zustände und Übergänge. **Wird nur gelesen und vom Linter geprüft. |
| [`name`](kernsprache.md#name) | Kernsprache | Liest einen Wert über seinen Namen. |
| [`name (muster)`](kernsprache.md#name-muster) | Kernsprache | Passt auf alles und gibt dem Wert einen Namen. |
| [`Name(muster)`](kernsprache.md#namemuster) | Kernsprache | Passt auf eine Variante oder einen Record und zerlegt die Felder. |
| [`name: Typ`](kernsprache.md#name-typ) | Kernsprache | Passt, wenn der Wert eines Union-Typs gerade diesen Typ hat. |
| [`Name.unapply`](kernsprache.md#nameunapply) | Kernsprache | Legt ein eigenes Muster an, ein "aktives Muster". |
| [`name = wert`](kernsprache.md#name--wert) | Kernsprache | Gibt einer vorhandenen Variablen einen neuen Wert. |
| [`newtype`](kernsprache.md#newtype) | Kernsprache | Macht aus einem vorhandenen Typ einen eigenen, nicht austauschbaren Typ. |
| [`nvl`](dialog-und-text.md#nvl) | Dialog und Text | Schaltet die Darstellung als Textseite ein und aus oder leert die Seite. |
| [`object3d`](buehne-3d.md#object3d) | 3D-Bühne | Deklariert eine Vorlage für 3D-Objekte: Form, Aussehen und Verhalten. |
| [`on_collide`](bewegung-und-physik.md#on_collide) | Bewegung und Physik | Springt zu einem Label, sobald sich zwei Sprites berühren. |
| [`on_event`](kontrollfluss.md#on_event) | Kontrollfluss | Verbindet ein Ereignis der Engine mit einem Label. **Im ausgelieferten Spiel feuert die Verbindung nicht von selbst.** Java-Code muss zuerst einen Ereignisbus anschließen. |
| [`on_interact`](bewegung-und-physik.md#on_interact) | Bewegung und Physik | Startet ein Label, wenn der Spieler nah genug an einem Sprite die Interaktionstaste drückt. |
| [`on_overlap`](bewegung-und-physik.md#on_overlap) | Bewegung und Physik | Ruft ein Label auf, wenn eine Überlappung zweier Sprites beginnt, andauert oder endet. |
| [`on_tween_end`](bewegung-und-physik.md#on_tween_end) | Bewegung und Physik | Startet einmalig ein Label, sobald alle Tweens eines Sprites fertig sind. |
| [`parallel`](kontrollfluss.md#parallel) | Kontrollfluss | Startet mehrere Anweisungen im selben Augenblick. |
| [`pass`](kernsprache.md#pass) | Kernsprache | Tut nichts. |
| [`pass`](kontrollfluss.md#pass) | Kontrollfluss | Tut nichts. |
| [`patrol`](bewegung-und-physik.md#patrol) | Bewegung und Physik | Lässt einen Sprite endlos zwischen zwei Punkten laufen. |
| [`pause`](buehne-2d.md#pause) | Bühne in 2D | Hält das Skript an: bis zum Klick oder für eine feste Zeit. |
| [`physics_init`](bewegung-und-physik.md#physics_init) | Bewegung und Physik | Gibt einem Sprite Schwerkraft, einen Boden und einen Sprung. |
| [`physics_stop`](bewegung-und-physik.md#physics_stop) | Bewegung und Physik | Schaltet Schwerkraft und Sprung für einen Sprite oder für alle ab. |
| [`@platform`](deklarationen.md#platform) | Deklarationen | Markiert Zeilen für bestimmte Zielsysteme. **Beim normalen Laden eines Projekts wird diese Form nicht verarbeitet und führt zu einem Fehler.** |
| [`play`](audio.md#play) | Audio | Startet eine Audiodatei auf einem Kanal. |
| [`point_click_init`](bewegung-und-physik.md#point_click_init) | Bewegung und Physik | Merkt einen Sprite für „Klicken zum Gehen“ vor. **Im Spiel passiert dabei nichts von selbst:** Die Engine leitet Mausklicks derzeit nicht an diese Funktion weiter. |
| [`polyphony_group`](audio.md#polyphony_group) | Audio | Begrenzt, wie viele Stimmen einer Gruppe gleichzeitig klingen sollen. **Wird nur gelesen, ohne Wirkung im Spiel.** |
| [`(p, q)`](kernsprache.md#p-q) | Kernsprache | Zerlegt ein Tupel. |
| [`preload`](kontrollfluss.md#preload) | Kontrollfluss | Bittet darum, Dateien früher zu laden. **Engine und Studio melden dafür keinen Empfänger an. |
| [`[p, ..rest]`](kernsprache.md#p-rest) | Kernsprache | Zerlegt eine Liste. |
| [`pub use`](kernsprache.md#pub-use) | Kernsprache | Importiert einen Namen und gibt ihn sofort wieder frei. |
| [`@pure`](kernsprache.md#pure) | Kernsprache | Verspricht, dass die Funktion keine Modulvariable ändert. |
| [`queue`](audio.md#queue) | Audio | Reiht Dateien hinter der laufenden Datei eines Kanals ein. |
| [`random`](kontrollfluss.md#random) | Kontrollfluss | Wählt zufällig einen von mehreren Blöcken. |
| [`record`](kernsprache.md#record) | Kernsprache | Legt einen Datentyp mit festen, unveränderlichen Feldern an. |
| [`repeat`](kontrollfluss.md#repeat) | Kontrollfluss | Führt einen Block mehrmals hintereinander aus. |
| [`requires`](kernsprache.md#requires) | Kernsprache | Verlangt beim Start der Funktion eine Bedingung. |
| [`return`](kernsprache.md#return) | Kernsprache | Beendet die Funktion und liefert einen Wert. |
| [`return`](kontrollfluss.md#return) | Kontrollfluss | Beendet das Label. |
| [`@Rigidbody`](eingabe-koerper-tilemap.md#rigidbody) | Eingabe, Körper, Tilemaps und Verhalten | Macht den Körper beweglich. |
| [`room3d`](buehne-3d.md#room3d) | 3D-Bühne | Deklariert einen Raum: einen Boden und eine Liste von 3D-Anweisungen. |
| [`rotate`](bewegung-und-physik.md#rotate) | Bewegung und Physik | Dreht einen Sprite auf dem kürzesten Weg zu einem Winkel. |
| [`say`](dialog-und-text.md#say) | Dialog und Text | Zeigt eine Zeile Text und wartet, bis der Spieler weiterklickt. |
| [`scale`](bewegung-und-physik.md#scale) | Bewegung und Physik | Vergrößert, verkleinert oder spiegelt einen Sprite. |
| [`scene`](buehne-2d.md#scene) | Bühne in 2D | Leert die Bühne und setzt einen neuen Hintergrund. |
| [`scene3d`](buehne-3d.md#scene3d) | 3D-Bühne | Leert die Bühne und baut einen Raum auf. |
| [`screen`](deklarationen.md#screen) | Deklarationen | Beschreibt eine eigene Oberfläche, etwa eine Anzeige oder ein Menü. |
| [`select`](kernsprache.md#select) | Kernsprache | Wartet auf mehrere Kanäle zugleich und führt den ersten bereiten Zweig aus. |
| [`sequence`, `selector`, `reactive_sequence`, `reactive_selector` und `parallel`](eingabe-koerper-tilemap.md#sequence-selector-reactive_sequence-reactive_selector-und-parallel) | Eingabe, Körper, Tilemaps und Verhalten | Diese Knoten haben mehrere Kinder und bestimmen, welche davon laufen. |
| [`@serializable`](kernsprache.md#serializable) | Kernsprache | Wird gelesen und gespeichert, hat aber derzeit keine Wirkung. |
| [`set`](kontrollfluss.md#set) | Kontrollfluss | Setzt mehrere Variablen auf einmal. |
| [`set3d`](buehne-3d.md#set3d) | 3D-Bühne | Ändert eine Eigenschaft eines platzierten Objekts, sofort oder als Übergang. |
| [`shake`](buehne-2d.md#shake) | Bühne in 2D | Startet das Wackeln einer einzelnen Ebene. |
| [`show`](buehne-2d.md#show) | Bühne in 2D | Zeigt einen Sprite oder tauscht Bild, Position und Animation eines schon sichtbaren Sprites aus. |
| [`sky3d`](buehne-3d.md#sky3d) | 3D-Bühne | Setzt den Himmel als Farbe oder als Rundumbild. |
| [`solid_platform`](bewegung-und-physik.md#solid_platform) | Bewegung und Physik | Macht einen Sprite zur Plattform, auf der Körper aus `physics_init` landen. |
| [`spawn`](buehne-2d.md#spawn) | Bühne in 2D | Setzt einen Sprite mit frei gewähltem Tag und Bild auf die Bühne, auf Wunsch gleich an Koordinaten. |
| [`spawn3d`](buehne-3d.md#spawn3d) | 3D-Bühne | Platziert ein Objekt auf der Bühne. |
| [`spawn_cutscene`](kontrollfluss.md#spawn_cutscene) | Kontrollfluss | Führt die Anweisungen eines Labels im Hintergrund aus, während die Geschichte weiterläuft. |
| [`startup`](deklarationen.md#startup) | Deklarationen | Gestaltet den Startbildschirm, der beim Öffnen des Spiels erscheint. |
| [`state`](audio.md#state) | Audio | Ein Zustand des Musikgraphen mit seinen Stems. |
| [`stinger`](audio.md#stinger) | Audio | Benennt einen kurzen musikalischen Akzent. **Nur gelesen und geprüft.** |
| [`stop`](audio.md#stop) | Audio | Hält einen Kanal oder alle Kanäle an. |
| [`struct`](kernsprache.md#struct) | Kernsprache | Wie `record`, aber die Felder sind änderbar. |
| [`sun3d`](buehne-3d.md#sun3d) | 3D-Bühne | Stellt Sonne und Umgebungslicht ein. |
| [`surface_friction`](bewegung-und-physik.md#surface_friction) | Bewegung und Physik | Macht einen Bereich rutschig oder zäh. |
| [`@tailrec`](kernsprache.md#tailrec) | Kernsprache | Verlangt, dass der Selbstaufruf der letzte Schritt ist. |
| [`task_scope`](kernsprache.md#task_scope) | Kernsprache | Öffnet einen Bereich für mehrere Aufgaben. |
| [`textstyle`](deklarationen.md#textstyle) | Deklarationen | Gestaltet den Dialogtext: mehrere Schatten, Kontur, innerer Schein und Verlauf. |
| [`theme`](deklarationen.md#theme) | Deklarationen | Sammelt Farben und andere Werte für Screens unter Namen. |
| [`tilemap`](eingabe-koerper-tilemap.md#tilemap) | Eingabe, Körper, Tilemaps und Verhalten | Beschreibt den Aufbau einer Karte aus Kacheln: Größe, Ebenen und Regeln für automatische Übergänge. |
| [`@tilemap`](eingabe-koerper-tilemap.md#tilemap-1) | Eingabe, Körper, Tilemaps und Verhalten | Legt Größe und Standard-Atlas der Karte fest. |
| [`time_scale`](buehne-2d.md#time_scale) | Bühne in 2D | Stellt Zeitlupe oder Zeitraffer ein. |
| [`@trace`](kernsprache.md#trace) | Kernsprache | Schreibt bei jedem Eintritt in die Funktion ein Ereignis mit, um Abläufe zu untersuchen. |
| [`trait`](kernsprache.md#trait) | Kernsprache | Beschreibt Methoden, die ein Typ anbieten kann. |
| [`transform`](deklarationen.md#transform) | Deklarationen | Beschreibt Lage und Bewegung eines Bildes unter einem Namen. |
| [`transition`](audio.md#transition) | Audio | Beschreibt den Wechsel zwischen zwei Zuständen. **Nur gelesen und geprüft.** |
| [`translate`](deklarationen.md#translate) | Deklarationen | Enthält Übersetzungen für eine Sprache. |
| [`@Trigger`](eingabe-koerper-tilemap.md#trigger) | Eingabe, Körper, Tilemaps und Verhalten | Macht den Körper zu einer unsichtbaren Zone. |
| [`trigger_profile`](eingabe-koerper-tilemap.md#trigger_profile) | Eingabe, Körper, Tilemaps und Verhalten | Beschreibt den Widerstand einer adaptiven Schultertaste, wie sie der DualSense-Controller hat. |
| [`trigger_zone`](bewegung-und-physik.md#trigger_zone) | Bewegung und Physik | Legt eine unsichtbare Fläche an, die beim Betreten ein Label startet. |
| [`typealias`](kernsprache.md#typealias) | Kernsprache | Gibt einem Typ einen zweiten Namen. |
| [`var`](kernsprache.md#var) | Kernsprache | Legt eine Variable an, die du später ändern darfst. |
| [`voice`](audio.md#voice) | Audio | Spielt eine Sprachaufnahme und verbindet sie mit der nächsten Dialogzeile. |
| [`wait_move`](bewegung-und-physik.md#wait_move) | Bewegung und Physik | Hält das Skript an, bis alle Tweens eines Sprites fertig sind. |
| [`wasd3d_init`](buehne-3d.md#wasd3d_init) | 3D-Bühne | Setzt Laufgeschwindigkeit und Öffnungswinkel der Kamera. |
| [`wasd_init`](bewegung-und-physik.md#wasd_init) | Bewegung und Physik | Lässt den Spieler einen Sprite mit Tastatur oder linkem Stick steuern. |
| [`wasd_stop`](bewegung-und-physik.md#wasd_stop) | Bewegung und Physik | Beendet die Steuerung eines Sprites oder aller Sprites. |
| [`wert ?: ersatz`](kernsprache.md#wert--ersatz) | Kernsprache | Nimmt den linken Wert, außer er ist `null`. |
| [`wert.feld`](kernsprache.md#wertfeld) | Kernsprache | Liest ein Feld eines Records, eines Structs oder den Inhalt eines Newtypes. |
| [`wert?.feld`](kernsprache.md#wertfeld-1) | Kernsprache | Liest ein Feld nur, wenn der Wert nicht `null` ist. |
| [`wert.feld = wert`](kernsprache.md#wertfeld--wert) | Kernsprache | Ändert ein Feld eines `struct`. |
| [`wert |> funktion`](kernsprache.md#wert--funktion) | Kernsprache | Reicht einen Wert als erstes Argument weiter, genannt Pipeline. |
| [`-wert und !wert`](kernsprache.md#-wert-und-wert) | Kernsprache | Dreht das Vorzeichen (`-`) oder den Wahrheitswert (`!`) um. |
| [`while`](kernsprache.md#while) | Kernsprache | Wiederholt einen Block, solange die Bedingung wahr ist. |
| [`while`](kontrollfluss.md#while) | Kontrollfluss | Wiederholt einen Block, solange eine Bedingung stimmt. |
| [`window`](dialog-und-text.md#window) | Dialog und Text | Merkt sich einen Wunsch für das Textfenster. **Die mitgelieferten Oberflächen werten ihn nicht aus. |
| [`with`](buehne-2d.md#with) | Bühne in 2D | Eigene Zeile für Bildschirmwackeln. |
| [`x => ausdruck`](kernsprache.md#x--ausdruck) | Kernsprache | Eine Funktion ohne Namen, kurz Lambda. |
| [`[x for x in liste]`](kernsprache.md#x-for-x-in-liste) | Kernsprache | Baut aus einer Liste eine neue. |
| [`yield`](kernsprache.md#yield) | Kernsprache | Liefert in einem Generator den nächsten Wert und pausiert. |
| [`ysort`](buehne-2d.md#ysort) | Bühne in 2D | Zeichnet Sprites mit größerem `ypos` weiter vorn. |
| [`zone3d`](buehne-3d.md#zone3d) | 3D-Bühne | Legt einen unsichtbaren Kasten an. |
| [`$`-Zuweisung](kontrollfluss.md#-zuweisung) | Kontrollfluss | Setzt oder ändert eine Variable. |
