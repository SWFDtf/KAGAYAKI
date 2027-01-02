# Alle Exceptions

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `AiAccessDeniedException`

Paket `de.swfdtf.ai`. Wird geworfen, wenn kein freigegebener Anbieter eine Anfrage bedienen darf (`#6022`).

## `BtCompileException`

Paket `de.swfdtf.ai`. Übersetzungsfehler der Behavior-DSL mit allen Diagnosen (`#4428`).

## `AssetMemoryBudget.BudgetExceededException`

Paket `de.swfdtf.assets`. Wird geworfen, wenn ein Asset trotz Verdrängung nicht ins Kategorie-Limit passt.

## `ImportCycleDetector.ImportCycleException`

Paket `de.swfdtf.assets`. Ausnahme bei erkanntem Abhängigkeitszyklus inklusive vollständigem Zykluspfad.

## `KagayakiException`

Paket `de.swfdtf.core`. Common unchecked base exception hierarchy for KAGAYAKI engine subsystems (`#0974`). Allows UI crash boundaries and tooling diagnostics to distinguish structured engine failures (script syntax, Java block compilation, save corruption, and driver initialization) from unexpected internal bugs.

## `KernelCycleException`

Paket `de.swfdtf.core`. Zyklische Abhängigkeit zwischen Subsystemen, erkannt beim Start des `EngineKernel` (`#6026`).

## `KshaderException`

Paket `de.swfdtf.core`. Übersetzungsfehler eines `kshader`-Quelltexts mit Zeilennummer (`#5602`).

## `MemoryBudgetGuard.BudgetExceededException`

Paket `de.swfdtf.core`. Abweisung einer Allokation wegen Budgetüberschreitung.

## `ModScriptSandbox.ModSandboxException`

Paket `de.swfdtf.core`. Ausnahme bei blockiertem Sandbox-Zugriff oder verbotener Bytecode-Referenz.

## `NetScriptBindings.NetScriptException`

Paket `de.swfdtf.core`. Typ- oder Laufzeitfehler eines Netz-Skripts mit Zeilennummer.

## `PropertyCheck.PropertyFailure`

Paket `de.swfdtf.core`. Gegenbeispiel einer verletzten Eigenschaft.

## `SaveCorruptionException`

Paket `de.swfdtf.core`. Unchecked engine exception signaling corrupted, truncated, or schema-incompatible save slot data (`#0974`).

## `PluginSecurityException`

Paket `de.swfdtf.core.api`. Wird ausgelöst, wenn ein Plugin eine nicht im Manifest gewährte Capability nutzt — beim Laden durch den Bytecode-Verifier oder zur Laufzeit durch einen Capability-Proxy (`#2823`).

## `SchedulerCycleException`

Paket `de.swfdtf.ecs`. Wird vom `SystemScheduler` geworfen, wenn explizite Ordnungsabhängigkeiten einen Zyklus bilden (`#3424`).

## `FrameGraph2D.FrameGraphCycleException`

Paket `de.swfdtf.graphics`. Ausnahme für zirkuläre Pass-Abhängigkeiten.

## `ShaderGraphCompiler.GraphException`

Paket `de.swfdtf.graphics`. Ungültiger Graph (Typfehler, fehlende Ausgabe, ungültiger Name).

## `ShaderUniformLayout.ShaderLayoutException`

Paket `de.swfdtf.graphics`. Fehler beim Laden von SPIR-V-Layouts oder beim Binden eines Materials; trägt einen Diagnosecode.

## `SpirvReflector.SpirvFormatException`

Paket `de.swfdtf.graphics`. Ungültiges oder nicht unterstütztes SPIR-V-Modul.

## `VkProfileChecker.UnsupportedDeviceException`

Paket `de.swfdtf.graphics`. Ausnahme beim Start, wenn das gewählte Vulkan-Gerät das geforderte Mindestprofil nicht erfüllt.

## `VulkanDevice.VulkanUnavailableException`

Paket `de.swfdtf.graphics`. Kein passendes Gerät bzw. kein Loader vorhanden.

## `VulkanDriver.VulkanException`

Paket `de.swfdtf.graphics`. Fehler eines Vulkan-Aufrufs (`VkResult` ungleich `VK_SUCCESS`).

## `ModCapabilityException`

Paket `de.swfdtf.liveops`. Laufzeitfehler, wenn ein Mod eine nicht deklarierte Fähigkeit benutzt (`#5843`).

## `ModManifestException`

Paket `de.swfdtf.liveops`. Fehler beim Lesen einer `mod.toml` – mit verständlicher Meldung inklusive Datei und Zeile (`#5826`).

## `ParallelQueryExecutor.CyclicQueryException`

Paket `de.swfdtf.lsp`. Wird geworfen, wenn der Abhängigkeitsgraph einen Zyklus enthält.

## `RenameProvider.RenameRejectedException`

Paket `de.swfdtf.lsp`. Abgelehnte Umbenennung (Konflikt, ungültiger Name, kein Symbol).

## `ContractViolationException`

Paket `de.swfdtf.parser`. Verletzter Vertrag (`requires`, `ensures`, `invariant`) oder Refinement-Guard zur Laufzeit (`#1071`, `#1114`).

## `GameFault`

Paket `de.swfdtf.parser`. Eine Ausnahme aus einer eigenen Java-Klasse; `getCause()` ist die urspruengliche.

## `MmlParser.MmlException`

Paket `de.swfdtf.parser`. Fehler mit Spaltenangabe.

## `ReactiveSignals.SignalException`

Paket `de.swfdtf.parser`. Fehler im Signalgraphen mit stabilem Code.

## `ScriptExecutionException`

Paket `de.swfdtf.parser`. Unchecked runtime exception thrown when a `.vjava` script violates an execution guard (such as `while` loop iteration limits or recursive call depth bounds).

## `VJavaCompileException`

Paket `de.swfdtf.parser`. Exception thrown when compiling embedded `@->{ ... }<<` Java blocks fails. Carries the originating `.vjava` block identifier, source file path, 1-based line number, and structured `javac` diagnostic messages for editor error highlighting and Studio console reporting.

## `VJavaDiagnostic.CompilationFailure`

Paket `de.swfdtf.parser`. Ausnahme, die eine fehlgeschlagene Übersetzung mit allen Diagnosen transportiert.

## `VJavaParseException`

Paket `de.swfdtf.parser`. Unchecked exception thrown when lexical analysis, indentation validation, or syntax parsing of a `.vjava` script fails.

## `VJavaQuasiQuotes.QuoteError`

Paket `de.swfdtf.parser`. Fehler in einem Literal mit 0-basierter Zeichenposition.

## `VJavaSsaIr.UnsupportedConstructException`

Paket `de.swfdtf.parser`. Ausnahme für Konstrukte außerhalb der übersetzbaren Teilsprache.

## `MoltenVkLoader.MoltenVkException`

Paket `de.swfdtf.platform`. Fehler beim Laden oder Verwenden von MoltenVK.

## `NativeIntegrityException`

Paket `de.swfdtf.platform`. Eine native Bibliothek stimmt nicht mit dem erwarteten SHA-256-Wert überein (`#5428`); sie wird nicht geladen.

## `QuotaExceededException`

Paket `de.swfdtf.platform`. Der Browser-Speicher ist erschöpft (`QuotaExceededError`, `#5438`).

## `StoreSdkException`

Paket `de.swfdtf.platform`. Fehler eines Store-SDK-Adapters (SDK nicht initialisiert, Client beendet, Netzwerk weg) (`#2826`). `SdkStorefrontService` fängt ihn ab und fällt auf den Offline-Dienst zurück.

## `CorruptSaveHeaderException`

Paket `de.swfdtf.state`. Ungeprüfte Ausnahme für manipulierte oder beschädigte `KST2`-Container (Magic, Header-CRC32C, reservierte Bytes, Längen oder Payload-Prüfsumme) im `KStateV2Codec` (`#2222`).

## `CowArena.UseAfterFreeException`

Paket `de.swfdtf.state`. Ausnahme bei Zugriff auf eine bereits freigegebene Seite oder einen freigegebenen Puffer.

## `SealedSaveEnvelope.OpenException`

Paket `de.swfdtf.state`. Failure with its code.

## `StateCoreEnhancements.TypeSafeStateView.StateTypeMismatchException`

Paket `de.swfdtf.state`. Exception raised when a stored variable exists with an incompatible runtime type.

## `StreamTamperException`

Paket `de.swfdtf.state`. Manipulation eines `SegmentedAeadStream` erkannt (Truncation, Reordering, Bitfehler) (`#2242`).

## `StructSchemaRegistry.SchemaMigrationException`

Paket `de.swfdtf.state`. Fehler beim Laden/Migrieren versionierter Instanzen.

## `FormatterConfig.FormatterConfigException`

Paket `de.swfdtf.tools`. Fehler bei ungültiger Formatter-Konfiguration.

## `IrBinaryFormat.IrFormatException`

Paket `de.swfdtf.tools`. Ungültige oder inkompatible Binärdaten.

## `IrInterpreter.IrExecutionException`

Paket `de.swfdtf.tools`. Laufzeitfehler bei der KIR-Ausführung.

## `IrLowering.UnsupportedConstructException`

Paket `de.swfdtf.tools`. Nicht senkbares Konstrukt (mit Quellposition, soweit bekannt).

## `IrVerifier.IrVerificationException`

Paket `de.swfdtf.tools`. Wird von `verifyOrThrow(KagayakiIr.Module)` bei Verstößen geworfen.

## `KagayakiIr.KirParseException`

Paket `de.swfdtf.tools`. Syntaxfehler im KIR-Text.

## `ModLockFile.HashMismatchException`

Paket `de.swfdtf.tools`. Wird geworfen, wenn eine Mod-JAR nicht exakt der Lock-Datei entspricht.

## `ShaderHotReloader.ShaderCompileException`

Paket `de.swfdtf.tools`. Fehler beim Kompilieren oder Linken einer Pipeline.

## `ShaderIncludeGraph.IncludeCycleException`

Paket `de.swfdtf.tools`. Ausnahme bei zyklischen `#include`-Abhängigkeiten.

## `VpakIntegrityException`

Paket `de.swfdtf.tools`. Ein gelesener Block oder der Merkle-Baum eines versiegelten `.vpak` passt nicht (`#2829`).

## `VfxFormatException`

Paket `de.swfdtf.vfx`. Ungültige `.kagvfx`-Daten oder ungültiger Modul-Stack (`#4825`).

## `XrException`

Paket `de.swfdtf.xr`. Fehler einer OpenXR-Laufzeit, benannt nach dem `XrResult`-Code (`#6023`).
