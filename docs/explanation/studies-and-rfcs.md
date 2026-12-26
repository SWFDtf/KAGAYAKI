# Studien, ADRs und RFCs

Hier stehen alle großen Entscheidungen und Studien des Projekts mit Status und Kurzfassung. Die Übersicht zeigt auch, was davon im laufenden Spiel schon wirkt und was nur beschlossen ist.

## Zwei Arten von Dokumenten

- Ein **ADR** (Architecture Decision Record) hält eine getroffene Entscheidung fest: Lage, Entscheidung, verworfene Wege, Folgen.
- Ein **RFC** (Request for Comments) ist ein Vorschlag für eine große Änderung, über den erst beraten wird.

```mermaid
stateDiagram-v2
    [*] --> Entwurf
    Entwurf --> Diskussion: vollständig
    Diskussion --> Angenommen: nach mindestens sieben Tagen
    Diskussion --> Abgelehnt
    Entwurf --> Zurueckgezogen
    Diskussion --> Zurueckgezogen
    Angenommen --> Umgesetzt: Code ist da
```

| Status bei RFCs | Bedeutung |
| :--- | :--- |
| `Entwurf` | in Arbeit |
| `In Diskussion` | vollständig, Rückmeldungen erwünscht |
| `Angenommen` | entschieden, Umsetzung darf beginnen |
| `Abgelehnt` | entschieden dagegen |
| `Zurückgezogen` | vom Verfasser zurückgenommen |
| `Umgesetzt` | angenommen und fertig |

ADRs kennen `Vorgeschlagen`, `Akzeptiert` und `Ersetzt`. Den Ablauf für RFCs beschreibt [rfcs/README.md](../rfcs/README.md).

> [!IMPORTANT]
> `Akzeptiert` und `Angenommen` heißen nicht, dass die Engine es schon benutzt. Die Spalte „Im Spiel wirksam“ sagt, was heute gilt.

## Entscheidungen (ADR)

| ADR | Status | Im Spiel wirksam |
| :--- | :--- | :--- |
| [0000 Vorlage](../adr/0000-vorlage.md) | Vorlage | entfällt |
| [0001 Vulkan hinter einer Schnittstelle](../adr/0001-vulkan-backend-spi.md) | `Akzeptiert` | OpenGL ja, Vulkan nein |
| [0002 ECS mit Archetypen](../adr/0002-ecs-archetypen-und-chunks.md) | `Akzeptiert` | nein, Bibliothek |
| [0003 Netzwerk über UDP und Rollback](../adr/0003-netzwerk-sync-udp-und-rollback.md) | `Akzeptiert` | nein, Bibliothek |
| [0004 Sandbox für Mod-Skripte](../adr/0004-mod-skript-sandbox.md) | `Akzeptiert` | nein, nicht angeschlossen |
| [0005 Paketgrenzen](../adr/0005-paketgrenzen-kernpakete-v2-v3.md) | `Akzeptiert` | ja, durch Tests |
| [0006 Schnittstelle für eigene Java-Klassen](../adr/0006-api-fuer-eigene-java-klassen.md) | `Akzeptiert` | ja |

### ADR-0000: Vorlage

Die Vorlage legt die Pflichtabschnitte jeder Entscheidung fest. Kopiere sie, wenn du ein neues ADR anlegst.

### ADR-0001: Vulkan hinter einer Schnittstelle

Das Zeichnen läuft über die Schnittstelle `PipelineBackend`, und OpenGL bleibt der Weg für echte Spiele. Vulkan ist nur ohne echte Grafikkarte getestet und wird erst eingeschaltet, wenn eine echte Anbindung vorliegt.

### ADR-0002: ECS mit Archetypen

Ein Entity-Component-System speichert Eigenschaften vieler Objekte in dichten Tabellen, damit der Prozessor sie schnell durchläuft. Änderungen am Aufbau passieren nur an festen Punkten; das Umziehen eines Objekts dauert rund 28 ns, das Ziel von 15 ns ist offen.

### ADR-0003: Netzwerk über UDP und Rollback

Mitspieler tauschen Eingaben über ein eigenes Protokoll aus, und bei falscher Vorhersage wird der Zustand zurückgesetzt und neu berechnet. Das ist nur auf einem einzelnen Rechner getestet; Vermittlungsserver und Schlüsselverwaltung fehlen.

### ADR-0004: Sandbox für Mod-Skripte

Mod-Code soll nur erlaubte Klassen sehen und vor dem Laden im Bytecode geprüft werden. Die Klasse `ModScriptSandbox` setzt das um, aber die Engine ruft sie nicht auf; was das heißt, steht unter [Vertrauensmodell](persistence-and-security.md#vertrauensmodell).

### ADR-0005: Paketgrenzen

Abhängigkeiten zeigen nur nach unten, und neue Kernpakete müssen eine Entscheidung verlinken. Tests brechen den Build ab, wenn das fehlt.

### ADR-0006: Schnittstelle für eigene Java-Klassen

Eigene Klassen sprechen nur mit `de.swfdtf.game`, und dieses Paket wird nur erweitert, nicht umgebaut. Das ADR sagt ausdrücklich, dass die Schnittstelle keine Sandbox ist.

## Vorschläge (RFC)

Alle vier nennen als Zielversion 3.0.

| RFC | Status | Im Spiel wirksam |
| :--- | :--- | :--- |
| [0000 Vorlage](../rfcs/0000-vorlage.md) | Vorlage | entfällt |
| [0001 EngineKernel](../rfcs/0001-engine-kernel-lebenszyklus.md) | `Angenommen` | nein, Start läuft über `EngineApplication` |
| [0002 FrameDriver](../rfcs/0002-framedriver-als-einzige-hauptschleife.md) | `In Diskussion` | nein |
| [0003 KI-Anbieter nur mit Zustimmung](../rfcs/0003-ki-opt-in-und-herkunftspflicht.md) | `Angenommen` | nein, Bausteine als Bibliothek |
| [0004 Paketzyklus auflösen](../rfcs/0004-aufloesung-des-v1-altzyklus.md) | `Entwurf` | nein |

### RFC-0000: Vorlage

Die Vorlage enthält die Abschnitte, die jeder Vorschlag haben muss. Ein Test prüft Format, Status und Protokoll aller RFCs.

### RFC-0001: EngineKernel

Ein Kern soll alle Teilsysteme in der richtigen Reihenfolge starten und stoppen, und Ringabhängigkeiten sollen den Start abbrechen. Die Klasse `EngineKernel` gibt es als Beispiel, die Anwendung ist noch nicht umgestellt.

### RFC-0002: FrameDriver als einzige Hauptschleife

Web, Handy und VR geben den Takt selbst vor, deshalb soll die Engine sich aufrufen lassen, statt selbst eine Schleife zu drehen. Die Klassen sind vorhanden, aber `EngineApplication` nutzt weiter die eigene Schleife.

### RFC-0003: KI-Anbieter nur mit Zustimmung

Sprach- und Bildmodelle sollen nur über eine Schnittstelle erreichbar sein, Cloud-Anbieter sind ohne ausdrückliche Freigabe des Projekts gesperrt. Erzeugte Assets sollen ihre Herkunft in der `.vmeta`-Datei tragen.

### RFC-0004: Paketzyklus auflösen

Die Pakete `core`, `graphics`, `audio`, `parser` und `state` hängen im Kreis voneinander ab, was getrennte Module verhindert. Der Vorschlag verschiebt die Verdrahtung in ein neues Paket darüber.

## Studien und Pläne

| Dokument | Status | Kurz |
| :--- | :--- | :--- |
| [WebAssembly-Studie](../WEBASSEMBLY_FEASIBILITY.md) | teilweise überholt | Machbarkeit im Browser |
| [Web-Build-Plan](../WEB_BUILD_PLAN.md) | freigegeben am 2026-12-22, in Arbeit | Stufen W0 bis W2 |
| [Benchmarks](../BENCHMARKS.md) | Messung mit Version 1.0.0 | Zeiten einzelner Arbeitsschritte |

### WebAssembly-Studie

Die Studie listet auf, was außer LWJGL einer Browser-Fassung im Weg steht: der Java-Compiler zur Laufzeit, dynamisches Laden, Unterprozesse, Dateizugriff und Reflection. Ihre drei Phasen sind teilweise überholt, denn `webBuild` übersetzt inzwischen Skript-Laufzeit, Ton, 2D- und 3D-Bühne für den Browser.

### Web-Build-Plan

Der Plan teilt die Arbeit in ein Fundament (W0), Darstellung und Plattformfunktionen (W1) und Fortgeschrittenes (W2), und als Abnahme zählt nur eine Messung in echten Browser-Engines. Von W0 liegen Build, Tests in drei Browser-Engines, Speicher und Ton vor; was heute im Browser geht, steht unter [Plattformgrenzen](platform-constraints.md#web).

## Experimentelle Zielplattformen

| Ziel | Stand |
| :--- | :--- |
| Browser | experimentell, mit Tests in drei Engines |
| Android und iOS als WebView-App | experimentell |
| Android nativ | experimentell, 3D-Leistung nicht auf echtem Gerät gemessen |
| iOS nativ | inoffiziell, im Simulator geprüft |
| WebGPU und WebXR | nur eigene Testseiten, nicht Teil des Spiels |
| VR auf dem Desktop | Bibliothek gegen eine simulierte Laufzeit |
| Konsolen | kein Build |

## Siehe auch

- [Architektur](architecture.md)
- [Änderungsprotokoll für Entwickler](../CHANGELOG_DEV.md)
