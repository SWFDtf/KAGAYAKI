# ADR-0004: Mod-Skript-Sandbox über ClassLoader-Filter und Bytecode-Prüfung

| Feld | Wert |
| :--- | :--- |
| Nummer | ADR-0004 |
| Status | `Akzeptiert` |
| Erstellt | 2026-12-18 |
| Geprüft am | 2026-12-18 |
| Geprüft von | ADR-Strukturtest `AdrDocumentationTest` (Kernteam-Review ausstehend) |
| Betroffene Pakete | `de.swfdtf.core`, `de.swfdtf.parser`, `de.swfdtf.gameplay` |
| Roadmap-Ziele | `#3235` (erledigt), `#3215` (offen: `SafeModPluginSandbox`) |

## Kontext

- Community-Mods und Skripte können Java-Code enthalten, der nicht vertrauenswürdig ist.
- `ModScriptSandbox` (`#3235`) ist eine gehärtete `ClassLoader`-Sandbox. Vor dem Definieren jeder Klasse prüft sie
  den Bytecode statisch nach JVMS §4.4: Konstantenpool, Feld- und Methodendeskriptoren, Verbot von `ACC_NATIVE` und
  Verbot von `Object.getClass()`. Zusätzlich gibt es eine Allowlist für erlaubte Klassen.
- `PluginQuotaWatchdog` begrenzt Ressourcen von Plugins. `ConditionEvaluator` und `ScriptRuntime` führen vJava-
  Ausdrücke aus, ohne Java-Reflection.
- Der Zugriff auf `java.io.File`, `java.net` und Reflection soll blockiert sein. Die Abnahme verlangt die Blockierung
  aller 25 definierten Escape-Vektoren.

## Entscheidung

1. Mod-Code wird ausschließlich in einem eigenen `ClassLoader` geladen, der nur eine Allowlist an Klassen sieht.
2. Vor dem Definieren wird jede Klasse statisch geprüft. Verdächtige Konstrukte führen zur Ablehnung, nicht zur
   Laufzeitkontrolle.
3. vJava-Skripte laufen über die Laufzeit des Parsers, ohne direkten Zugriff auf das Dateisystem oder Netzwerk.
4. Jeder Sandbox-Fehler wird als Test mit einem bösartigen Beispiel abgedeckt.

## Verworfene Alternativen

- **Java `SecurityManager`:** verworfen. Er ist seit Java 17 zur Entfernung vorgesehen (JEP 411) und deshalb keine
  tragfähige Grundlage.
- **Eigener Prozess pro Mod:** verworfen wegen des Aufwands für Interprozess-Kommunikation je Tick. Für eine spätere
  Stufe offen.
- **Nur Laufzeitprüfungen ohne Bytecode-Prüfung:** verworfen, weil Reflection und native Methoden dann nicht zuverlässig
  abgefangen werden.

## Konsequenzen

- Die Sandbox ist eine Verteidigung in mehreren Schichten. Ein Fehler in der Allowlist allein reicht nicht zum Ausbruch.
- Offen: `SafeModPluginSandbox` (`#3215`) als eigene Capability-Schicht für Templates ist nicht umgesetzt.
- Jede Erweiterung der Allowlist braucht einen Test gegen die Escape-Vektoren und eine Anpassung dieser ADR.

## Entscheidungsprotokoll

| Datum | Status | Entscheidung / Begründung |
| :--- | :--- | :--- |
| 2026-12-18 | `Akzeptiert` | Beschreibt den Stand von `#3235` als retrospektive Entscheidung. |
