# Security Policy (`SECURITY.md`)

## 1. Vertrauensmodell: `.vjava`-Skripte vs. `@->{ ... }<<`-Java-Blöcke vs. `.vpak`-Mods

| Artefakt | Risikoprofil & Schutzmechanismen |
| :--- | :--- |
| Reiner `.vjava`-Dialog & DSL | Läuft über `ConditionEvaluator` mit strikter Reflection-Allowlist (`ClassLoader`, `Runtime`, `ProcessBuilder`, `java.nio.file.*` blockiert). |
| Eingebettete `@->{ ... }<<` Java-Blöcke | Echter Java-21-Code im Engine-Prozess — **nur aus vertrauenswürdigen Projektquellen** kompilieren und ausführen. |
| `.vpak`-Archive & DLCs | `VpakArchiver` prüft Magic-Header (`VPAK`), Entry-Bounds, CRC32 je Datei, Pfadnormalisierung gegen **Zip Slip** (`../`) und optionale AES-256-CTR-Verschlüsselung / Ed25519-Manifestsignaturen. |
| Eigene `.java`-Klassen (`@Java import`) | Eine Sperrliste weist gefährliche APIs beim Übersetzen ab. Sie ist **keine Sandbox**. |
| Laufzeit-Plugins (`plugins/*.jar`) | `PluginLoader` lädt sie mit einem normalen Klassenlader und **vollen Rechten**, ohne Signaturprüfung. Nur Plugins aus vertrauenswürdiger Quelle einsetzen. |

Einzelheiten: [Speichern und Sicherheit](docs/explanation/persistence-and-security.md).

## 2. Sicherheitslücken melden

Bitte melde Sicherheitsprobleme (z. B. Sandbox-Bypässe in `ConditionEvaluator`, Path-Traversal in `VpakArchiver` oder Ressourcen-Leaks) direkt über das Repository unter <https://github.com/SWFDtf/KAGAYAKI> mit Schritten zur Reproduktion, betroffener Version (`EngineVersion.VERSION`) und erwarteter Auswirkung.
