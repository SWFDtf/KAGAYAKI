# ADR-0001: Vulkan-Backend hinter einer Pipeline-SPI, OpenGL bleibt Produktivpfad

| Feld | Wert |
| :--- | :--- |
| Nummer | ADR-0001 |
| Status | `Akzeptiert` |
| Erstellt | 2026-12-18 |
| Geprüft am | 2026-12-18 |
| Geprüft von | ADR-Strukturtest `AdrDocumentationTest` (Kernteam-Review ausstehend) |
| Betroffene Pakete | `de.swfdtf.graphics`, `de.swfdtf.platform` |
| Roadmap-Ziele | `#4622`–`#4821` (Kapitel 19: Vulkan-Backend, Render-Graph) |

## Kontext

- Das Kapitel 19 der Roadmap verlangt ein Vulkan-Backend. Der heutige Produktivpfad ist OpenGL 3.3 Core
  (`ShaderProgram`, `RenderPipeline2D`, `RenderPipeline3D`).
- Vulkan-Code existiert bereits, aber nur als Schicht darüber: `VulkanBackendPipelineFactory` implementiert den
  `PipelineBackend`-SPI, `ShaderTranspiler` setzt GLSL-Stufen nach Vulkan-GLSL um und validiert sie. Der Build
  enthält kein `lwjgl-vulkan` und keine native Vulkan-Laufzeit. Der Pfad läuft nur headless und ist nicht in das
  Studio-Fenster verdrahtet.
- Die Entwicklungsmaschine (Apple M3) liefert OpenGL 4.1 Core. Ein echter Vulkan-Lauf ist dort nicht möglich
  (macOS benötigt zusätzlich eine Übersetzungsschicht wie MoltenVK).
- Die Projektregel verlangt, Bibliotheken nur nach Rückfrage hinzuzufügen.

## Entscheidung

1. Rendering läuft über den `PipelineBackend`-SPI. OpenGL bleibt der produktive Standardpfad.
2. Ein Vulkan-Backend wird als zweite Implementierung des SPI geführt. Es wird erst aktiviert, wenn eine native
   Vulkan-Bindung im Build liegt und ein echter Testlauf möglich ist.
3. Shader werden einmal als GLSL geschrieben und über `ShaderTranspiler` für Vulkan übersetzt. Die Pipeline-
   Erzeugung wird je Quelltext-Hash gecacht.
4. Tests für das Vulkan-Backend laufen headless gegen den SPI. Echte Vulkan-Tests sind als offen zu melden, solange
   keine Vulkan-Hardware oder Übersetzungsschicht verfügbar ist.

## Verworfene Alternativen

- **Vulkan als einziger Pfad sofort:** verworfen. Auf der Entwicklungsmaschine wäre kein Produktivlauf möglich, und
  der OpenGL-Pfad würde ohne Ersatz entfallen.
- **Native Vulkan-Bindung jetzt einbinden (`lwjgl-vulkan` und MoltenVK):** verworfen für diese Entscheidung, weil
  neue Abhängigkeiten nur nach Rückfrage erlaubt sind. Vorschlag für eine spätere Entscheidung: `lwjgl-vulkan`
  (LWJGL 3.3.6, BSD-3-Clause), für macOS MoltenVK (Apache-2.0). Beides ist nicht umgesetzt und nicht geprüft.
- **Keine Abstraktion, Vulkan-Code direkt in die Pipelines:** verworfen, weil jede Pipeline dann zwei Pfade pflegen
  müsste.

## Konsequenzen

- Der Produktivpfad bleibt testbar ohne neue Abhängigkeit. Der Vulkan-Pfad ist headless verifiziert, aber nicht
  in der Laufzeit verdrahtet.
- Offen: native Vulkan-Anbindung, Verdrahtung ins Studio, Render-Graph auf Vulkan. Jede dieser Arbeiten braucht eine
  eigene Rückfrage wegen Abhängigkeiten.

## Entscheidungsprotokoll

| Datum | Status | Entscheidung / Begründung |
| :--- | :--- | :--- |
| 2026-12-18 | `Akzeptiert` | Beschreibt den Stand des Codes (SPI und headless Vulkan-Pfad) als retrospektive Entscheidung. |
