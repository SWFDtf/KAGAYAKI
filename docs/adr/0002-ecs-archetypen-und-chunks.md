# ADR-0002: ECS mit Archetypen, Off-Heap-Chunks und deterministischen Befehlspuffern

| Feld | Wert |
| :--- | :--- |
| Nummer | ADR-0002 |
| Status | `Akzeptiert` |
| Erstellt | 2026-12-18 |
| Geprüft am | 2026-12-18 |
| Geprüft von | ADR-Strukturtest `AdrDocumentationTest` (Kernteam-Review ausstehend) |
| Betroffene Pakete | `de.swfdtf.ecs` |
| Roadmap-Ziele | `#3422`–`#3427`, `#3428`–`#3445` (P1-7 und P1-8) |

## Kontext

- Das Paket `de.swfdtf.ecs` speichert Komponenten in Archetypen (`Archetype`, `ArchetypeChunk`) mit Off-Heap-Chunks
  über `ByteBuffer`. Strukturelle Änderungen (`spawn`, `despawn`, Komponenten hinzufügen oder entfernen) laufen
  über `CommandBuffer` und `CommandBufferSet`, Systeme werden durch `SystemScheduler` in Phasen geplant.
- Die Messungen aus P1-7 zeigen: Die Kantensuche bei Archetyp-Wechseln kostet 0,9 ns. Eine vollständige Migration
  kostet rund 28 ns und überschreitet damit das Ziel von 15 ns (`#3429` bleibt offen).
- Java 21 bietet `MemorySegment` nur als Preview. Die Chunks nutzen deshalb `ByteBuffer`.

## Entscheidung

1. Komponenten werden spaltenweise in Archetyp-Chunks gespeichert, Iteration über `forEachChunk` ist
   allokationsfrei.
2. Strukturelle Mutation ist nicht thread-sicher. Sie geschieht auf dem Haupt-Thread oder am deterministischen
   Sync-Point eines `CommandBufferSet`.
3. Systeme deklarieren ihre Lese- und Schreibzugriffe (`Read`, `Write`, `ReadResource`, `WriteResource`). Der
   `SystemScheduler` erkennt Konflikte und bricht bei Zyklen mit `SchedulerCycleException` ab.
4. Sparse-Speicher für reine Tags (`SparseTagStorage`) ist von der Archetyp-Speicherung getrennt.

## Verworfene Alternativen

- **Objektbasierte Komponenten (ein Objekt je Komponente):** verworfen wegen Speicherdruck und GC-Pausen bei vielen
  Entitäten.
- **Nur Sparse-Sets ohne Archetypen:** verworfen, weil die Iteration über mehrere Komponenten dann Sprünge im Speicher
  erzeugt. Tags bleiben als Sparse-Speicher erhalten.
- **`MemorySegment`/FFM für die Chunks:** verworfen, da Preview-API in Java 21. Umgesetzt mit `ByteBuffer`.
- **Direkte Strukturänderung aus parallelen Systemen:** verworfen, weil die Reihenfolge dann nicht deterministisch
  wäre.

## Konsequenzen

- Iteration ist cache-freundlich und allokationsfrei. Die Reihenfolge der Änderungen ist über die Befehlspuffer
  reproduzierbar.
- Strukturänderungen sind an Sync-Points gebunden und haben eine Latenz von einem Tick.
- Offen: die Migrationskosten von rund 28 ns (Ziel 15 ns). Eine Verbesserung braucht eine Messung vor jeder
  Änderung.

## Entscheidungsprotokoll

| Datum | Status | Entscheidung / Begründung |
| :--- | :--- | :--- |
| 2026-12-18 | `Akzeptiert` | Beschreibt den Stand der P1-7- und P1-8-Umsetzung als retrospektive Entscheidung. |
