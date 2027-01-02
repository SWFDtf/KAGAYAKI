# `de.swfdtf.liveops`

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `AgeGateProfile`

```text
final class AgeGateProfile
```

Altersabfrage mit Jugendschutzprofil (`#5854`). Spieler unter dem konfigurierten Mindestalter (Standard `{@value #DEFAULT_MINIMUM_AGE}` Jahre nach Art. 8 DSGVO) werden in das Jugendschutzprofil versetzt: Sämtliche optionalen Datenübertragungen (Telemetrie, Absturzberichte, Ankündigungen) sowie Community-Funktionen werden dauerhaft deaktiviert und auch gegen nachträgliche Freigabeversuche gesperrt. Gespeichert wird ausschließlich das Prüfergebnis, nicht das genaue Alter.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_MINIMUM_AGE` | `int` | `16` | Standard-Mindestalter in Jahren. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AgeGateProfile()` | Erzeugt ein Profil mit dem Standard-Mindestalter (`{@value #DEFAULT_MINIMUM_AGE}` Jahre). | – | – |
| `AgeGateProfile(int minimumAge)` | Erzeugt ein Profil mit konfigurierbarem Mindestalter. | `minimumAge`: Mindestalter in Jahren (`>= 1`) | `IllegalArgumentException`: bei `minimumAge < 1` |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int minimumAge()` | Konfiguriertes Mindestalter in Jahren. | – | Mindestalter | – |
| `void submitAge(int ageYears)` | Wertet das eingegebene Alter aus. Liegt es unter `minimumAge()`, wird das Jugendschutzprofil aktiviert und ein angebundener `ConsentManager` sofort vollständig widerrufen. | `ageYears`: eingegebenes Alter in Jahren (`>= 0`) | – | `IllegalArgumentException`: bei negativem Alter |
| `void enforceOn(ConsentManager consent)` | Erzwingt das Jugendschutzprofil auf einem `ConsentManager`: Solange der Jugendschutz aktiv ist (einschließlich vor abgeschlossener Altersabfrage), werden alle Kategorien widerrufen und erneute Freigaben sofort rückgängig gemacht. | `consent`: Einwilligungsverwaltung | – | – |
| `boolean isAgeVerified()` | Ob eine Altersabfrage bereits durchgeführt wurde. | – | `true` nach `submitAge(int)` | – |
| `boolean isMinorProtected()` | Ob das Jugendschutzprofil aktiv ist (auch solange noch kein Alter angegeben wurde). | – | `true`, wenn das Alter unter dem Mindestalter liegt oder nicht geprüft wurde | – |
| `boolean isOptionalDataAllowed()` | Ob optionale Datenübertragungen (Telemetrie, Absturzberichte, Feeds) grundsätzlich erlaubt sind. | – | `true` nur bei erfülltem Mindestalter | – |
| `boolean isFeatureAllowed(AgeGateProfile.CommunityFeature feature)` | Ob eine Community-Funktion erlaubt ist. | `feature`: geprüfte Funktion | `true` nur außerhalb des Jugendschutzprofils | – |
| `void save(Path file)` | Speichert ausschließlich das Ergebnis der Altersprüfung (kein Geburtsdatum, kein genaues Alter). | `file`: Zieldatei | – | `IOException`: bei Schreibfehlern |
| `static AgeGateProfile load(Path file, int minimumAge)` | Lädt das gespeicherte Jugendschutzprofil; bei fehlender Datei oder geändertem Mindestalter gilt sicherheitshalber Jugendschutz aktiv. | `file`: Quelldatei<br>`minimumAge`: aktuelles Mindestalter | Profil | – |

## `AgeGateProfile.CommunityFeature`

```text
static final enum AgeGateProfile.CommunityFeature
```

Community-Funktionen, die im Jugendschutzprofil gesperrt werden.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MODS` | Mod-Browser und Community-Mods. |
| `RATINGS` | Mod-Bewertungen und Kommentare. |
| `GALLERY` | Community-Screenshotgalerie. |
| `ANNOUNCEMENTS` | Neuigkeiten- und Community-Feeds. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AgeGateProfile.CommunityFeature[] values()` | – | – | – | – |
| `static AgeGateProfile.CommunityFeature valueOf(String name)` | – | `name` | – | – |

## `ChapterProgressTracker`

```text
final class ChapterProgressTracker
```

Bindet Kapitelfortschritts-Ereignisse (`TelemetryEvents.ChapterProgress`) an den Kapitelfluss einer `ScriptRuntime` (`#5836`). Beim Betreten eines registrierten Kapitel-Startlabels wird für das vorherige aktive Kapitel `TelemetryEvents.ChapterStep#COMPLETE` und für das neue Kapitel `TelemetryEvents.ChapterStep#START` erzeugt. Beim Skriptende wird das laufende Kapitel abgeschlossen; bei Endungs-Labels wird zusätzlich `TelemetryEvents.ChapterStep#ENDING` gemeldet. Alle Sendungen laufen ausschließlich über `TelemetryRecorder` (also nur bei aktiver Einwilligung).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ChapterProgressTracker(TelemetryRecorder recorder, Map<String, Integer> chapterStartLabels, Set<String> endingLabels)` | Erstellt einen Tracker mit den Start-Labels der Kapitel und optionalen Endungs-Labels. | `recorder`: Telemetrie-Recorder (einwilligungsgeschützt)<br>`chapterStartLabels`: Zuordnung Start-Labelname → Kapitelindex<br>`endingLabels`: Labelnamen, die ein Ende markieren (darf leer sein) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `ChapterProgressTracker attach(ScriptRuntime runtime)` | Hängt diesen Tracker an eine `ScriptRuntime`, sodass Labelwechsel und Skriptende automatisch Fortschrittsereignisse erzeugen. | `runtime`: aktive Skript-Laufzeit | `this` | – |
| `void onLabelEntered(String labelName)` | Reagiert auf ein betretenes Skript-Label. | `labelName`: betretenes Label | – | – |
| `void onScriptEnded()` | Schließt ein noch laufendes Kapitel am Skriptende ab. | – | – | – |
| `int emittedCount()` | Anzahl bisher erfolgreich (mit Einwilligung) gesendeter Fortschrittsereignisse. | – | Anzahl gesendeter Ereignisse | – |

## `ClientMetricsAggregator`

```text
final class ClientMetricsAggregator
```

Clientseitige Datenminimierung (`#5856`): aggregiert Messwerte lokal zu Zählern und Histogrammen in Minuten-Zeitfenstern, bevor sie über die Einwilligungs-Schranke übertragen werden. Es werden niemals Einzelereignisse und niemals Zeitstempel unterhalb einer vollen Minute (`{@value #BUCKET_MILLIS}` ms) gespeichert oder übertragen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `BUCKET_MILLIS` | `long` | `60000` | Minimale Zeitauflösung der übertragenen Aggregate (1 Minute). |
| `AGGREGATES_PATH` | `String` | `"/v1/aggregates"` | Ingest-Pfad für aggregierte Client-Metriken. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ClientMetricsAggregator()` | Erstellt einen leeren Aggregator. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static long truncateToMinute(long timestampMillis)` | Rundet einen Zeitstempel abwärts auf die volle Minute (`{@value #BUCKET_MILLIS}` ms). | `timestampMillis`: Zeitstempel in Millisekunden | Minuten-Zeitstempel (stets ganzzahliges Vielfaches von `{@value #BUCKET_MILLIS}`) | – |
| `void recordCounter(String metric, long delta, long nowMillis)` | Addiert einen Zählerwert im passenden Minutenfenster. | `metric`: Metrikname (`snake_case`)<br>`delta`: Zuwachs (`>= 0`)<br>`nowMillis`: lokaler Zeitstempel in Millisekunden (wird sofort auf volle Minuten gekürzt) | – | – |
| `void recordHistogramSample(String metric, long valueMicros, long nowMillis)` | Fügt eine Dauer-Messung (in Mikrosekunden) in das lokale Histogramm des Minutenfensters ein. | `metric`: Metrikname (`snake_case`)<br>`valueMicros`: Messwert in Mikrosekunden (`>= 0`)<br>`nowMillis`: lokaler Zeitstempel in Millisekunden (wird sofort auf volle Minuten gekürzt) | – | – |
| `int pendingBucketCount()` | Anzahl gepufferter Minutenfenster. | – | Anzahl Minutenfenster | – |
| `long pendingSampleCount()` | Anzahl bisher lokal verdichteter Einzelmessungen seit dem letzten Versand. | – | Anzahl verdichteter Einzelmessungen | – |
| `byte[] encodePayload()` | Kodiert die lokal aggregierten Zähler und Histogramme als JSON ohne Einzelereignisse oder Sub-Minuten-Zeitstempel. | – | UTF-8-JSON-Nutzdaten | – |
| `boolean flush(ConsentGatedTransport transport)` | Überträgt alle gesammelten Aggregate über die Einwilligungs-Schranke und leert den lokalen Puffer bei Erfolg. | `transport`: einwilligungsgeschützte Übertragung | `true`, wenn Daten übertragen wurden; `false` bei leerem Puffer oder fehlender Einwilligung | `IOException`: bei Transportfehlern |

## `ConsentAuditLog`

```text
final class ConsentAuditLog
```

Lokales Einwilligungsprotokoll mit Datenschutztext-Version (`#5853`). Protokolliert für jede Zustimmung oder jeden Widerruf Zeitpunkt, `ConsentCategory`, Entscheidung und Version des angezeigten Datenschutztexts. Ändert sich die Version des Datenschutztexts, meldet `requiresReconsent(String)` `true`, sodass eine erneute Einwilligung eingeholt wird.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ConsentAuditLog()` | Erstellt ein leeres Protokoll. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `ConsentAuditLog.Entry record(ConsentCategory category, boolean granted, String policyTextVersion, long timestampMillis)` | Hängt eine Einwilligungsentscheidung an das Protokoll an. | `category`: betroffene Kategorie<br>`granted`: `true` bei Zustimmung, `false` bei Widerruf<br>`policyTextVersion`: Version des Datenschutztexts<br>`timestampMillis`: Zeitpunkt in Millisekunden | erzeugter Eintrag | – |
| `void attachTo(ConsentManager manager, String policyTextVersion, LongSupplier clockMillis, Path persistFile)` | Bindet das Protokoll an einen `ConsentManager`, sodass jede Änderung automatisch mit Zeitstempel und Datenschutztext-Version vermerkt (und optional sofort gespeichert) wird. | `manager`: Einwilligungsverwaltung<br>`policyTextVersion`: aktuelle Version des Datenschutztexts<br>`clockMillis`: Zeitquelle<br>`persistFile`: optionale Speicherdatei (darf `null` sein) | – | – |
| `List<ConsentAuditLog.Entry> entries()` | Liefert alle protokollierten Einträge in zeitlicher Aufzeichnungsreihenfolge. | – | unveränderliche Kopie der Einträge | – |
| `Optional<ConsentAuditLog.Entry> latestFor(ConsentCategory category)` | Liefert den jüngsten Eintrag für eine Kategorie. | `category`: Kategorie | jüngster Eintrag oder leer | – |
| `boolean requiresReconsent(String currentPolicyTextVersion)` | Prüft, ob für die angegebene Datenschutztext-Version erneut zur Zustimmung aufgefordert werden muss. | `currentPolicyTextVersion`: aktuelle Version des Datenschutztexts | `true`, wenn kein Eintrag vorliegt oder der jüngste Eintrag zu einer anderen Textversion gehört | – |
| `boolean requiresReconsent(ConsentCategory category, String currentPolicyTextVersion)` | Prüft für eine einzelne Kategorie, ob eine gültige Entscheidung zur aktuellen Textversion vorliegt. | `category`: Kategorie<br>`currentPolicyTextVersion`: aktuelle Datenschutztext-Version | `true`, wenn die Kategorie für diese Textversion erneut bestätigt werden muss | – |
| `void save(Path file)` | Speichert das Protokoll atomar als UTF-8-Datei. | `file`: Zieldatei | – | `IOException`: bei Schreibfehlern |
| `static ConsentAuditLog load(Path file)` | Lädt ein lokal gespeichertes Protokoll; bei fehlender Datei entsteht ein leeres Protokoll. | `file`: Quelldatei | geladenes Protokoll | `IOException`: bei Lesefehlern |

## `ConsentAuditLog.Entry`

```text
static final record ConsentAuditLog.Entry
```

Ein unveränderlicher Protokolleintrag.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `timestampMillis` | `long` | Zeitpunkt der Entscheidung in Millisekunden seit Epoch |
| `category` | `ConsentCategory` | betroffene Kategorie |
| `granted` | `boolean` | `true` = zugestimmt, `false` = abgelehnt/widerrufen |
| `policyTextVersion` | `String` | Kennung der Datenschutztext-Version (z. B. `"2026-01-v1"`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Entry(long timestampMillis, ConsentCategory category, boolean granted, String policyTextVersion)` | Prüft Pflichtfelder. | `timestampMillis`<br>`category`<br>`granted`<br>`policyTextVersion` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long timestampMillis()` | – | – | – | – |
| `ConsentCategory category()` | – | – | – | – |
| `boolean granted()` | – | – | – | – |
| `String policyTextVersion()` | – | – | – | – |

## `ConsentCategory`

```text
final enum ConsentCategory
```

Getrennte Opt-in-Kategorien der Einwilligungsverwaltung nach DSGVO (`#5822`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `TELEMETRY` | Anonyme Nutzungs-Telemetrie. |
| `CRASH_REPORTS` | Absturzberichte. |
| `ANNOUNCEMENTS` | Abruf von Ankündigungen/News (verrät die IP-Adresse an den Server). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ConsentCategory[] values()` | – | – | – | – |
| `static ConsentCategory valueOf(String name)` | – | `name` | – | – |

## `ConsentGatedTransport`

```text
final class ConsentGatedTransport
```

Einwilligungs-Schranke vor jedem `LiveOpsTransport` (`#5822`). Die Zustimmung wird bei jeder Anfrage unmittelbar vor dem Netzwerkzugriff geprüft; ohne aktive Zustimmung zur Kategorie der Anfrage wird der Transport nicht aufgerufen und `Optional#empty()` geliefert. Ein Widerruf wirkt dadurch ab der nächsten Anfrage.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ConsentGatedTransport(ConsentManager consent, LiveOpsTransport delegate)` | Erzeugt die Schranke. | `consent`: Einwilligungsverwaltung<br>`delegate`: eigentlicher Transport | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Optional<byte[]> exchange(LiveOpsRequest request)` | Leitet die Anfrage nur bei aktiver Zustimmung weiter. | `request`: Anfrage | Antwort oder leer, wenn die Zustimmung fehlt | `IOException`: bei Transportfehlern |
| `long blockedRequests()` | Wegen fehlender Zustimmung blockierte Anfragen. | – | Anzahl | – |
| `long forwardedRequests()` | An den Transport weitergeleitete Anfragen. | – | Anzahl | – |

## `ConsentManager`

```text
final class ConsentManager
```

Einwilligungsverwaltung nach DSGVO (`#5822`). Jede `ConsentCategory` ist ein eigenes Opt-in und standardmäßig abgelehnt . Zustimmungen gelten nur für die beim Erteilen gültige Datenschutz-Richtlinienversion; ändert sich die Version, verfallen alle Zustimmungen beim Laden. Abfragen sind lock-frei (`volatile`-Schnappschuss), so dass ein Widerruf beim nächsten `isGranted(ConsentCategory)` sofort wirkt. Listener werden synchron nach jeder Änderung benachrichtigt (z. B. um bei Widerruf lokal gepufferte Daten zu löschen).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ConsentManager(int policyVersion)` | Erzeugt eine Verwaltung ohne erteilte Zustimmungen. | `policyVersion`: aktuelle Version der Datenschutzerklärung (≥ 1) | `IllegalArgumentException`: bei `policyVersion < 1` |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void grant(ConsentCategory category, long nowMillis)` | Erteilt die Zustimmung für eine Kategorie. | `category`: Kategorie<br>`nowMillis`: Zeitpunkt der Zustimmung (Nachweis nach Art. 7 Abs. 1 DSGVO) | – | – |
| `void revoke(ConsentCategory category)` | Widerruft die Zustimmung für eine Kategorie; wirkt sofort. | `category`: Kategorie | – | – |
| `void revokeAll()` | Widerruft alle Zustimmungen. | – | – | – |
| `boolean isGranted(ConsentCategory category)` | Prüft, ob für eine Kategorie eine aktive Zustimmung vorliegt. | `category`: Kategorie | `true` nur bei ausdrücklicher Zustimmung | – |
| `long grantedAtMillis(ConsentCategory category)` | Zeitpunkt der Zustimmung. | `category`: Kategorie | Millisekunden oder `-1`, wenn nicht erteilt | – |
| `int policyVersion()` | Version der Datenschutzerklärung, auf die sich die Zustimmungen beziehen. | – | Richtlinienversion | – |
| `void addListener(BiConsumer<ConsentCategory, Boolean> listener)` | Registriert einen Listener für Änderungen (`true` = erteilt, `false` = widerrufen). | `listener`: Listener | – | – |
| `void save(Path file)` | Speichert die Zustimmungen atomar als Properties-Datei. | `file`: Zieldatei | – | `IOException`: bei Schreibfehlern |
| `static ConsentManager load(Path file, int policyVersion)` | Lädt Zustimmungen; bei fehlender Datei, Lesefehler oder abweichender Richtlinienversion bleibt alles abgelehnt. | `file`: Quelldatei<br>`policyVersion`: aktuelle Version der Datenschutzerklärung | Verwaltung mit den gültigen Zustimmungen | – |

## `CrashDialogModel`

```text
final class CrashDialogModel
```

Zustandsmodell des Absturzdialogs mit Datenvorschau (`#5833`). Der Dialog zeigt genau die Bytes, die beim Senden übertragen würden (`previewText()`), ein optionales Kommentarfeld und die Wahl `Choice#SEND` oder `Choice#DISCARD`. Ein Bericht wird nur bei `Choice#SEND` über die Einwilligungs-Schranke übertragen; bei `Choice#DISCARD` findet kein Netzwerkzugriff statt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_COMMENT_CHARS` | `int` | `1000` | Maximale Länge des Kommentars in Zeichen. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CrashDialogModel(CrashReport report)` | Erzeugt den Dialog für einen gesicherten Bericht. | `report`: Absturzbericht | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setComment(String text)` | Setzt den Kommentar; Steuerzeichen werden entfernt und der Text auf `{@value #MAX_COMMENT_CHARS}` Zeichen gekürzt. | `text`: Eingabe des Nutzers, `null` leert das Feld | – | – |
| `String comment()` | Aktueller Kommentar. | – | Kommentar, leer ohne Eingabe | – |
| `byte[] payload()` | Die Nutzdaten, die beim Senden übertragen würden. | – | kodierter Bericht inklusive Kommentar | `IOException`: bei Kodierungsfehlern |
| `String previewText()` | Vorschau der zu sendenden Daten als Text (exakt die Übertragungsbytes). | – | UTF-8-Text der Nutzdaten | `IOException`: bei Kodierungsfehlern |
| `Optional<byte[]> choose(CrashDialogModel.Choice choice, ConsentGatedTransport gate)` | Führt die Nutzerwahl aus. Nur `Choice#SEND` erreicht den Transport. | `choice`: Nutzerwahl<br>`gate`: Einwilligungs-Schranke für Absturzberichte | Antwort des Servers bei erfolgreichem Versand, leer bei `Choice#DISCARD` oder ohne Einwilligung | `IOException`: bei Transport- oder Kodierungsfehlern<br>`IllegalStateException`: wenn bereits entschieden wurde |

## `CrashDialogModel.Choice`

```text
static final enum CrashDialogModel.Choice
```

Nutzerwahl im Absturzdialog.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SEND` | Bericht mit Kommentar senden. |
| `DISCARD` | Bericht verwerfen, nichts übertragen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CrashDialogModel.Choice[] values()` | – | – | – | – |
| `static CrashDialogModel.Choice valueOf(String name)` | – | `name` | – | – |

## `CrashGrouping`

```text
final class CrashGrouping
```

Gruppiert Absturzberichte über einen Stacktrace-Fingerabdruck (`#5832`). Der Fingerabdruck besteht aus Absturzart, Ausnahmetyp (ohne Meldung), den Engine-Frames (`de.swfdtf.*`) als `Klasse#Methode` ohne Zeilennummern sowie den Dateinamen des vJava-Stapels. Frames aus Bibliotheken fließen nur ein, wenn keine Engine-Frames vorliegen, und dann ebenfalls ohne Zeilen. Dadurch landen gleichartige Abstürze unabhängig von Zeilenständen in Fremdbibliotheken in einer Gruppe.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String fingerprint(CrashReport report)` | Berechnet den Fingerabdruck eines Berichts. | `report`: Bericht | 16 Hexzeichen (gekürzter SHA-256) | – |
| `static String normalize(CrashReport report)` | Normalisiert einen Bericht zu der Zeichenkette, aus der der Fingerabdruck entsteht. | `report`: Bericht | normalisierte Form | – |
| `static Map<String, List<CrashReport>> group(Collection<CrashReport> reports)` | Gruppiert Berichte nach Fingerabdruck; Reihenfolge der Gruppen und Berichte bleibt erhalten. | `reports`: Berichte | Fingerabdruck → Berichte derselben Gruppe | – |

## `CrashReport`

```text
final record CrashReport
```

Ein gesicherter Absturzbericht (`#5824`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `pid` | `long` | Prozess-ID des abgestürzten Prozesses |
| `kind` | `CrashReport.Kind` | Art des Absturzes |
| `signal` | `String` | POSIX-Signal (z. B. `SIGSEGV`) oder leer |
| `timestampMillis` | `long` | Zeitpunkt der Sicherung |
| `engineVersion` | `String` | Engine-Version des abgestürzten Prozesses |
| `javaVersion` | `String` | Java-Version des abgestürzten Prozesses |
| `osName` | `String` | Betriebssystem |
| `osArch` | `String` | Architektur |
| `threadName` | `String` | betroffener Thread |
| `detail` | `String` | einzeilige Zusammenfassung (Ausnahme bzw. Fehlerzeile des hs\_err-Protokolls) |
| `stackTrace` | `String` | Java-Stacktrace bzw. Inhalt des hs\_err-Protokolls |
| `scriptStack` | `List<String>` | vJava-Aufrufstapel, oberste Zeile zuerst (z. B. `ch02.vjava:118 label`); leer ohne Skript |
| `logTail` | `List<String>` | bereinigte letzte Logzeilen (höchstens `CrashReporter#LOG_TAIL_LINES`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CrashReport(long pid, CrashReport.Kind kind, String signal, long timestampMillis, String engineVersion, String javaVersion, String osName, String osArch, String threadName, String detail, String stackTrace)` | Erzeugt einen Bericht ohne Skript-Aufrufstapel und ohne Logauszug. | `pid`: Prozess-ID des abgestürzten Prozesses<br>`kind`: Art des Absturzes<br>`signal`: POSIX-Signal oder leer<br>`timestampMillis`: Zeitpunkt der Sicherung<br>`engineVersion`: Engine-Version<br>`javaVersion`: Java-Version<br>`osName`: Betriebssystem<br>`osArch`: Architektur<br>`threadName`: betroffener Thread<br>`detail`: einzeilige Zusammenfassung<br>`stackTrace`: Java-Stacktrace bzw. hs\_err-Protokoll | – |
| `CrashReport(long pid, CrashReport.Kind kind, String signal, long timestampMillis, String engineVersion, String javaVersion, String osName, String osArch, String threadName, String detail, String stackTrace, List<String> scriptStack, List<String> logTail)` | Normalisiert `null`-Texte und -Listen zu leeren Werten. | `pid`<br>`kind`<br>`signal`<br>`timestampMillis`<br>`engineVersion`<br>`javaVersion`<br>`osName`<br>`osArch`<br>`threadName`<br>`detail`<br>`stackTrace`<br>`scriptStack`<br>`logTail` | `NullPointerException`: wenn `kind` fehlt |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] encode(String userComment)` | Kodiert den Bericht mit einem optionalen Kommentar des Nutzers als Properties-Text (UTF-8). Genau diese Bytes gehen beim Versand hinaus (`#5833`). | `userComment`: Kommentar des Nutzers, leer für keinen | Properties-Bytes | `IOException`: bei Schreibfehlern |
| `boolean isComplete()` | Prüft, ob alle Pflichtfelder gefüllt sind (bei `Kind#NATIVE_SIGNAL` inklusive Signal). | – | `true` bei vollständigem Bericht | – |
| `void writeTo(Path file)` | Schreibt den Bericht atomar als Properties-Datei. | `file`: Zieldatei | – | `IOException`: bei Schreibfehlern |
| `static CrashReport readFrom(Path file)` | Liest einen Bericht. | `file`: Quelldatei | Bericht | `IOException`: bei Lese- oder Formatfehlern |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long pid()` | – | – | – | – |
| `CrashReport.Kind kind()` | – | – | – | – |
| `String signal()` | – | – | – | – |
| `long timestampMillis()` | – | – | – | – |
| `String engineVersion()` | – | – | – | – |
| `String javaVersion()` | – | – | – | – |
| `String osName()` | – | – | – | – |
| `String osArch()` | – | – | – | – |
| `String threadName()` | – | – | – | – |
| `String detail()` | – | – | – | – |
| `String stackTrace()` | – | – | – | – |
| `List<String> scriptStack()` | – | – | – | – |
| `List<String> logTail()` | – | – | – | – |

## `CrashReport.Kind`

```text
static final enum CrashReport.Kind
```

Art des Absturzes.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `UNCAUGHT_EXCEPTION` | Unbehandelte Java-Ausnahme, im Prozess gefangen. |
| `JVM_FATAL_ERROR` | Fataler JVM-Fehler (z. B. `CrashOnOutOfMemoryError`, interner Fehler), vom Wächter gesichert. |
| `NATIVE_SIGNAL` | Nativer Absturz durch Signal (z. B. `SIGSEGV`), vom Wächter gesichert. |
| `UNKNOWN_TERMINATION` | Prozessende ohne sauberes Herunterfahren und ohne hs\_err-Protokoll (z. B. `kill -9`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CrashReport.Kind[] values()` | – | – | – | – |
| `static CrashReport.Kind valueOf(String name)` | – | `name` | – | – |

## `CrashReporter`

```text
final class CrashReporter implements Thread.UncaughtExceptionHandler, AutoCloseable
```

Absturzerfassung mit In-Prozess-Handler und Wächterprozess (`#5824`). `install()` registriert den Handler für unbehandelte Ausnahmen und legt eine Sitzungsdatei `session-<pid>.properties` (Engine-/Java-Version, OS, Startzeit) an. `startWatchdog()` startet `CrashWatchdog` als schlanke, eigenständige JVM, die das Prozessende abwartet: Fehlt danach die Sauber-beendet-Marke (`markCleanShutdown()`) und liegt kein In-Prozess-Bericht vor, sichert der Wächter einen Bericht aus dem hs\_err-Protokoll der JVM (Signal, Fehlerzeile, Thread, vollständiges Protokoll). Beim nächsten Start liefert `collectPendingReports(Path)` alle gesicherten Berichte; `uploadPending(Path, ConsentGatedTransport)` sendet sie nur mit Zustimmung zu `ConsentCategory#CRASH_REPORTS`. Damit das hs\_err-Protokoll im Absturzverzeichnis landet, sollte die Spiel-JVM mit `-XX:ErrorFile=<crashDir>/hs_err_pid%p.log` gestartet werden (`errorFileJvmOption(Path)`); sonst sucht der Wächter im Arbeitsverzeichnis und im temporären Verzeichnis.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `REPORT_SUFFIX` | `String` | `".report"` | Dateiendung gesicherter Berichte. |
| `LOG_TAIL_LINES` | `int` | `200` | Anzahl der Logzeilen, die ein Bericht mitführt (`#5830`). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CrashReporter(Path crashDir)` | Erzeugt den Reporter für den aktuellen Prozess. | `crashDir`: Verzeichnis für Sitzungsdaten und Berichte | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String errorFileJvmOption(Path crashDir)` | JVM-Option, die das hs\_err-Protokoll in das Absturzverzeichnis lenkt. | `crashDir`: Absturzverzeichnis | `-XX:ErrorFile=…` | – |
| `void install()` | Registriert den Handler für unbehandelte Ausnahmen und schreibt die Sitzungsdatei. | – | – | `IOException`: wenn das Verzeichnis oder die Sitzungsdatei nicht geschrieben werden kann |
| `Process startWatchdog()` | Startet den Wächterprozess (`CrashWatchdog`) mit dem Klassenpfad der aktuellen JVM. | – | gestarteter Prozess | `IOException`: wenn der Prozess nicht gestartet werden kann |
| `void uncaughtException(Thread thread, Throwable error)` | Sichert einen Bericht für eine unbehandelte Ausnahme und reicht sie an den vorherigen Handler weiter. | `thread`: betroffener Thread<br>`error`: Ausnahme | – | – |
| `CrashReport reportFor(Thread thread, Throwable error)` | Baut einen Bericht für eine Ausnahme. | `thread`: betroffener Thread<br>`error`: Ausnahme | vollständiger Bericht | – |
| `void attachLogger(EngineLogger engineLogger)` | Hinterlegt das Engine-Log, dessen letzte Zeilen in jeden Bericht wandern (`#5830`). | `engineLogger`: Logger, `null` entfernt ihn | – | – |
| `void attachScriptStack(Supplier<List<String>> provider)` | Hinterlegt die Quelle des vJava-Aufrufstapels (oberste Zeile zuerst, z. B. `ch02.vjava:118 label`). | `provider`: Quelle, `null` setzt den Standard (leerer Stapel) zurück | – | – |
| `void attachScriptRuntime(ScriptRuntime runtime)` | Bindet eine `ScriptRuntime` direkt als Quelle für den vJava-Aufrufstapel (`#5830`). | `runtime`: aktive Skript-Laufzeit, `null` entfernt die Bindung | – | – |
| `Path writeReport(CrashReport report)` | Schreibt einen Bericht in das Absturzverzeichnis. | `report`: Bericht | geschriebene Datei | `IOException`: bei Schreibfehlern |
| `void markCleanShutdown()` | Markiert ein sauberes Herunterfahren (der Wächter sichert dann keinen Bericht) und meldet den Handler ab. | – | – | `IOException`: wenn die Marke nicht geschrieben werden kann |
| `void close()` | Entspricht `markCleanShutdown()`. | – | – | `IOException`: wenn die Marke nicht geschrieben werden kann |
| `static List<CrashReport> collectPendingReports(Path crashDir)` | Liefert alle gesicherten, noch nicht hochgeladenen Berichte (Aufruf beim nächsten Start). | `crashDir`: Absturzverzeichnis | Berichte, nach Dateiname sortiert; unlesbare Dateien werden übersprungen | `IOException`: wenn das Verzeichnis nicht gelesen werden kann |
| `static int uploadPending(Path crashDir, ConsentGatedTransport gate)` | Lädt gesicherte Berichte hoch – nur mit Zustimmung zu `ConsentCategory#CRASH_REPORTS`; erfolgreich gesendete Berichte werden lokal gelöscht. | `crashDir`: Absturzverzeichnis<br>`gate`: Einwilligungs-Schranke | Anzahl hochgeladener Berichte | `IOException`: bei Transport- oder Dateifehlern |
| `long pid()` | Prozess-ID, für die dieser Reporter zuständig ist. | – | PID | – |
| `Path crashDir()` | Absturzverzeichnis. | – | absoluter Pfad | – |

## `CrashWatchdog`

```text
final class CrashWatchdog
```

Schlanker Wächterprozess der Absturzerfassung (`#5824`). Läuft als eigene JVM (`CrashReporter#startWatchdog()`), wartet per `ProcessHandle#onExit()` auf das Ende des überwachten Prozesses und sichert – falls weder eine Sauber-beendet-Marke noch ein In-Prozess-Bericht existiert – einen Bericht aus dem hs\_err-Protokoll der JVM. Erkannt werden native Signale (`SIGSEGV`, `SIGBUS`, `SIGILL`, `SIGFPE`, `SIGABRT` …) und fatale JVM-Fehler (`Internal Error`, `OutOfMemory`); ohne Protokoll wird `CrashReport.Kind#UNKNOWN_TERMINATION` gemeldet.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void main(String[] args)` | Einstiegspunkt des Wächterprozesses. | `args`: `<pid> <crashDir> <workingDir>` | – | `Exception`: bei unerwarteten Fehlern (nur im Wächterprozess sichtbar) |
| `static Optional<Path> afterExit(long pid, Path crashDir, Path workingDir)` | Wertet das Ende eines überwachten Prozesses aus und sichert bei Bedarf einen Bericht. | `pid`: überwachte Prozess-ID<br>`crashDir`: Absturzverzeichnis<br>`workingDir`: Arbeitsverzeichnis des überwachten Prozesses | geschriebene Berichtsdatei oder leer (sauber beendet bzw. bereits im Prozess gemeldet) | `IOException`: bei Dateifehlern |
| `static CrashReport buildReport(long pid, Properties session, String errorLog)` | Baut einen Bericht aus Sitzungsdaten und hs\_err-Inhalt. | `pid`: Prozess-ID<br>`session`: Sitzungsdaten (darf leer sein)<br>`errorLog`: Inhalt des hs\_err-Protokolls (leer = nicht gefunden) | Bericht | – |

## `EventStore`

```text
interface EventStore extends AutoCloseable
```

Speicher für validierte Ingest-Zeilen (`#5835`). Konfigurierbar: Arbeitsspeicher oder anhängende Datei.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void append(String line)` | Hängt eine bereits validierte Zeile an. | `line`: validierte Zeile ohne Zeilenumbruch | – | `IOException`: bei Schreibfehlern |
| `void flush()` | Schreibt ausstehende Zeilen auf den Datenträger. | – | – | `IOException`: bei Schreibfehlern |
| `long count()` | Anzahl gespeicherter Zeilen. | – | Anzahl | – |
| `List<String> lines()` | Gibt alle gespeicherten Zeilen zurück (nur für Speicher im Arbeitsspeicher und Tests). | – | Kopie der Zeilen | – |
| `List<String> findByInstallationId(String installationId)` | Liefert alle gespeicherten Zeilen, die einer Installations-ID zugeordnet sind (Art. 15 DSGVO, `#5829`). | `installationId`: pseudonyme Installations-ID | zugeordnete Zeilen | `IOException`: bei Lesefehlern |
| `long deleteByInstallationId(String installationId)` | Entfernt alle gespeicherten Zeilen einer Installations-ID dauerhaft (Art. 17 DSGVO, `#5829`). | `installationId`: pseudonyme Installations-ID | Anzahl entfernter Zeilen | `IOException`: bei Schreibfehlern |
| `static boolean matchesInstallationId(String line, String installationId)` | Prüft, ob eine gespeicherte JSON-Zeile die angegebene `installationId` trägt. | `line`: JSON-Zeile<br>`installationId`: gesuchte Installations-ID | `true` bei exakter Übereinstimmung | – |
| `void close()` | Schließt den Speicher. | – | – | `IOException`: bei Schreibfehlern |

## `EventStore.FileStore`

```text
static final class EventStore.FileStore implements EventStore
```

Anhängende Datei, eine Zeile je Ereignis (Append-only).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FileStore(Path file)` | Öffnet die Datei zum Anhängen; sie wird bei Bedarf angelegt. | `file`: Zieldatei | `IOException`: wenn die Datei nicht geöffnet werden kann |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void append(String line)` | – | `line` | – | `IOException` |
| `void flush()` | – | – | – | `IOException` |
| `long count()` | – | – | – | – |
| `List<String> lines()` | – | – | – | – |
| `List<String> findByInstallationId(String installationId)` | – | `installationId` | – | `IOException` |
| `long deleteByInstallationId(String installationId)` | – | `installationId` | – | `IOException` |
| `void close()` | – | – | – | `IOException` |

## `EventStore.MemoryStore`

```text
static final class EventStore.MemoryStore implements EventStore
```

Speicher im Arbeitsspeicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MemoryStore()` | Erstellt einen leeren Speicher. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void append(String line)` | – | `line` | – | – |
| `void flush()` | – | – | – | – |
| `long count()` | – | – | – | – |
| `List<String> lines()` | – | – | – | – |
| `List<String> findByInstallationId(String installationId)` | – | `installationId` | – | – |
| `long deleteByInstallationId(String installationId)` | – | `installationId` | – | – |
| `void close()` | – | – | – | – |

## `FrameHistogram`

```text
final class FrameHistogram
```

Lokales Frame-Zeit-Histogramm einer Szene mit festen Zweierpotenz-Buckets in Mikrosekunden (`#5839`). Bucket `b` zählt Frames mit `2^(b-1) ≤ µs < 2^b` (Bucket 0: 0 µs, letzter Bucket: alles darüber). Nur die Zählwerte verlassen das Gerät, nie einzelne Messungen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `BUCKETS` | `int` | `24` | Anzahl fester Buckets. |
| `EVENT_NAME` | `String` | `"frame_histogram"` | Ereignisname des Aggregat-Pakets. |
| `VERSION` | `int` | `1` | Schemaversion des Aggregat-Pakets. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FrameHistogram()` | Erstellt ein leeres Histogramm. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void record(long frameMicros)` | Zählt eine Frame-Zeit. | `frameMicros`: Frame-Zeit in Mikrosekunden (negative Werte zählen als 0) | – | – |
| `long samples()` | Anzahl gezählter Frames. | – | Anzahl der Messungen | – |
| `long count(int bucket)` | Zählwert eines Buckets. | `bucket`: Bucket-Index zwischen 0 und `BUCKETS` − 1 | Anzahl der Frames im Bucket | – |
| `byte[] toPacket(int scene)` | Kodiert das Histogramm als kompaktes JSON-Paket für eine Szene. | `scene`: Szenen-Index | UTF-8-Bytes des Pakets | – |

## `HttpLiveOpsTransport`

```text
final class HttpLiveOpsTransport implements LiveOpsTransport
```

HTTP-Implementierung von `LiveOpsTransport` auf Basis von `HttpClient` (`#5822`). Jede Anfrage wird als `POST` an `baseUri + path` gesendet. Es ist kein Endpunkt fest eingebaut; in Tests zeigt die Basis-URI auf einen lokalen Loopback-Server.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HttpLiveOpsTransport(URI baseUri, Duration timeout)` | Erzeugt den Transport. | `baseUri`: Basis-URI (sollte mit `/` enden)<br>`timeout`: Zeitlimit je Anfrage | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] exchange(LiveOpsRequest request)` | – | `request` | – | `IOException` |

## `IngestPipeline`

```text
final class IngestPipeline
```

Verarbeitung eingehender Ereignisse des Ingest-Servers (`#5835`): validiert gegen die eingebauten Schemata, speichert gültige Zeilen und pflegt die Aggregate für das Dashboard (`#5837`, `#5838`, `#5836`, `#5839`). Ungültige Zeilen (unbekannter Name oder Version, fehlende oder zusätzliche Felder, falscher Typ, unbekannter Enum-Wert) werden verworfen und nur gezählt. Die Verarbeitung ist threadsicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `IngestPipeline(EventStore store)` | Erstellt die Pipeline über einem Speicher. | `store`: Ziel für gültige Zeilen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `IngestPipeline.Result ingestEvents(String ndjson)` | Verarbeitet einen NDJSON-Stapel (eine Ereignis-Zeile je Zeile). | `ndjson`: Stapel mit Zeilen getrennt durch `\n` | Anzahl gespeicherter und verworfener Zeilen | `IOException`: bei Schreibfehlern im Speicher |
| `boolean ingestHistogram(String json)` | Verarbeitet ein Frame-Zeit-Aggregat einer Szene (`#5839`). | `json`: Paket gemäß `FrameHistogram#toPacket(int)` | `true`, wenn das Paket gespeichert wurde | `IOException`: bei Schreibfehlern im Speicher |
| `String exportByInstallationId(String installationId)` | Exportiert alle gespeicherten Ereignisse einer Installations-ID als JSON (Art. 15 DSGVO, `#5829`). | `installationId`: pseudonyme Installations-ID | JSON-Dokument mit `installationId`, `count` und `events` | `IOException`: bei Lesefehlern im Speicher |
| `long deleteByInstallationId(String installationId)` | Entfernt alle gespeicherten Ereignisse einer Installations-ID (Art. 17 DSGVO, `#5829`). | `installationId`: pseudonyme Installations-ID | Anzahl gelöschter Ereignisse | `IOException`: bei Schreibfehlern im Speicher |
| `String dashboardJson()` | Liefert das Dashboard als JSON: Auswahlverteilung je Menü, Sitzungsdaten, Kapitelfortschritt, Histogramme. | – | JSON-Text | – |

## `IngestPipeline.Result`

```text
static final record IngestPipeline.Result
```

Ergebnis einer Stapelverarbeitung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `accepted` | `int` | Anzahl gespeicherter Zeilen |
| `rejected` | `int` | Anzahl verworfener Zeilen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(int accepted, int rejected)` | – | `accepted`<br>`rejected` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int accepted()` | – | – | – | – |
| `int rejected()` | – | – | – | – |

## `IngestServer`

```text
final class IngestServer implements AutoCloseable
```

Selbst hostbarer Referenz-Ingest-Server (`#5835`) für Ereignisse, Frame-Aggregate und das Dashboard. Lauscht ausschließlich auf dem Loopback-Interface (`127.0.0.1`). Alle Anfragen werden von einem einzigen Arbeitsthread verarbeitet; Anfragekörper sind auf `MAX_BODY_BYTES` begrenzt. Ungültige Eingaben werden abgewiesen, nie verarbeitet. Endpunkte: `POST /v1/events` (NDJSON), `POST /v1/histograms` (Frame-Aggregat), `GET /v1/dashboard` (JSON).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_BODY_BYTES` | `int` | `65536` | Obergrenze eines Anfragekörpers in Bytes. |
| `DASHBOARD_PATH` | `String` | `"/v1/dashboard"` | Pfad für Dashboard-Abfragen. |
| `HISTOGRAMS_PATH` | `String` | `"/v1/histograms"` | Pfad für Frame-Aggregate. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `IngestServer(IngestPipeline pipeline, int port)` | Startet den Server auf dem Loopback-Interface. | `pipeline`: Verarbeitung der Anfragen<br>`port`: Port, `0` für einen freien Port | `IOException`: wenn der Port nicht geöffnet werden kann |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int port()` | Tatsächlich gebundener Port. | – | Port | – |
| `void close()` | Stoppt den Server und seinen Arbeitsthread. | – | – | – |
| `static void main(String[] args)` | Startet den Server eigenständig: `<port> <datei.ndjson>`. | `args`: Port (Standard 8080) und Speicherdatei (Standard `ingest-events.ndjson`) | – | `IOException`: bei Start- oder Schreibfehlern<br>`InterruptedException`: wenn der Haltepunkt unterbrochen wird |

## `InstallationId`

```text
final class InstallationId
```

Rotierbare pseudonyme Installations-ID (`#5828`). Die ID ist eine zufällige UUID (Version 4, aus `java.security.SecureRandom`) ohne Bezug zu Hardware, Konto oder Netzwerk. Sie wird in einer Textdatei gehalten und kann jederzeit über `reset()` ersetzt werden; die alte ID wird danach nicht mehr verwendet.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static InstallationId loadOrCreate(Path file)` | Lädt die gespeicherte ID oder erzeugt und speichert eine neue, wenn keine gültige vorhanden ist. | `file`: Speicherdatei der ID | ID-Verwaltung | `IOException`: bei Lese- oder Schreibfehlern |
| `String value()` | Liefert die aktuelle ID. | – | ID im UUID-Format | – |
| `String reset()` | Ersetzt die ID durch eine neue, zufällige. Die neue ID wird sofort gespeichert und ist ab dann die einzige gültige. | – | neue ID | `IOException`: bei Schreibfehlern; die alte ID bleibt dann gültig |

## `InstalledMod`

```text
final record InstalledMod
```

Installierter Mod.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `manifest` | `ModManifest` | Manifest |
| `directory` | `Path` | Mod-Verzeichnis |
| `enabled` | `boolean` | vom Nutzer aktiviert |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `InstalledMod(ModManifest manifest, Path directory, boolean enabled)` | – | `manifest`<br>`directory`<br>`enabled` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `ModManifest manifest()` | – | – | – | – |
| `Path directory()` | – | – | – | – |
| `boolean enabled()` | – | – | – | – |

## `LiveEventSchedule`

```text
final class LiveEventSchedule
```

Zeitgesteuerter Ereigniskalender (`#5841`). Ein Ereignis ist im halboffenen Intervall `[Start, Ende)` aktiv; maßgeblich ist allein die `VerifiedClock`. Ohne verifizierte Zeit ist nichts freigeschaltet.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LiveEventSchedule(VerifiedClock clock, List<LiveEventSchedule.Event> events)` | Erzeugt den Kalender. | `clock`: verifizierte Uhr<br>`events`: geplante Ereignisse | `IllegalArgumentException`: bei doppelter ID |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<LiveEventSchedule.Event> activeEvents()` | Aktive Ereignisse. | – | Ereignisse in Planungsreihenfolge; leer ohne verifizierte Zeit | – |
| `boolean isActive(String id)` | Prüft, ob ein Ereignis aktiv ist. | `id`: Ereignis-ID | `true`, wenn aktiv | – |

## `LiveEventSchedule.Event`

```text
static final record LiveEventSchedule.Event
```

Zeitlich begrenzter Inhalt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | Ereignis-ID |
| `start` | `LocalDateTime` | Ortszeit des Beginns (einschließlich) |
| `end` | `LocalDateTime` | Ortszeit des Endes (ausschließlich) |
| `zone` | `ZoneId` | Zeitzone von Beginn und Ende |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Event(String id, LocalDateTime start, LocalDateTime end, ZoneId zone)` | Prüft die Angaben. | `id`<br>`start`<br>`end`<br>`zone` | `IllegalArgumentException`: wenn das Ende nicht nach dem Beginn liegt |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean isActiveAt(Instant now)` | Prüft, ob das Ereignis zu einem Zeitpunkt läuft. | `now`: Zeitpunkt | `true` in `[Start, Ende)` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `LocalDateTime start()` | – | – | – | – |
| `LocalDateTime end()` | – | – | – | – |
| `ZoneId zone()` | – | – | – | – |

## `LiveOpsRequest`

```text
final record LiveOpsRequest
```

Eine ausgehende LiveOps-Anfrage, immer einer `ConsentCategory` zugeordnet (`#5822`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `category` | `ConsentCategory` | Einwilligungskategorie, unter die die Anfrage fällt |
| `path` | `String` | relativer Endpunkt-Pfad (z. B. `"telemetry"`) |
| `body` | `byte[]` | Nutzdaten (leer für reine Abrufe) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LiveOpsRequest(ConsentCategory category, String path, byte[] body)` | Validiert die Anfrage. | `category`<br>`path`<br>`body` | `NullPointerException`: bei fehlenden Werten |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `ConsentCategory category()` | – | – | – | – |
| `String path()` | – | – | – | – |
| `byte[] body()` | – | – | – | – |

## `LiveOpsTransport`

```text
interface LiveOpsTransport
```

SPI für den Netzwerkzugang der LiveOps-Dienste (`#5822`). Implementierungen werden ausschließlich über `ConsentGatedTransport` angesprochen, damit kein Byte ohne Zustimmung das Gerät verlässt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] exchange(LiveOpsRequest request)` | Sendet eine Anfrage und liefert die Antwort. | `request`: Anfrage | Antwort-Nutzdaten | `IOException`: bei Netzwerk- oder Serverfehlern |

## `ModBrowser`

```text
final class ModBrowser
```

Mod-Browser-Logik (`#5849`): Katalog anzeigen, Mod installieren und die Überlagerung sofort neu aufbauen, damit die Installation ohne Neustart des Spiels wirkt. Die Paketprüfung (Prüfsumme, ID, Version, Zip-Slip, Größenlimits) übernimmt `ModInstaller`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ModBrowser(ModCatalog catalog, ModProvider provider, ModLibrary library, ModOverlay overlay)` | Erzeugt den Browser. | `catalog`: Angebotsquelle<br>`provider`: Anbieter für den Paket-Download<br>`library`: installierte Mods<br>`overlay`: Überlagerung, die nach jeder Installation neu aufgebaut wird | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<ModCatalogEntry> entries()` | Angebotene Mods. | – | Einträge | `IOException`: bei Zugriffsfehlern |
| `boolean isInstalled(ModCatalogEntry entry)` | Prüft, ob das angebotene Paket oder eine neuere Version bereits installiert ist. | `entry`: Katalogeintrag | `true`, wenn nichts zu tun ist | `IOException`: bei Lesefehlern |
| `ModManifest install(ModCatalogEntry entry)` | Lädt, installiert und aktiviert einen Mod und baut die Überlagerung neu auf. Ein bereits aktueller Mod wird nicht erneut geladen. | `entry`: Katalogeintrag | Manifest des installierten Mods | `IOException`: bei Download-, Prüf- oder Schreibfehlern |

## `ModCapability`

```text
final enum ModCapability
```

Fähigkeiten, die ein Mod im Manifest deklarieren muss (`#5843`). Ohne Deklaration ist alles gesperrt.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NET` | Netzwerkzugriff. |
| `FS_READ` | Lesen im Mod-Datenverzeichnis. |
| `FS_WRITE` | Schreiben im Mod-Datenverzeichnis. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ModCapability[] values()` | – | – | – | – |
| `static ModCapability valueOf(String name)` | – | `name` | – | – |
| `String id()` | Schreibweise im Manifest. | – | z. B. `net` | – |
| `static ModCapability fromId(String id)` | Findet die Fähigkeit zur Manifest-Schreibweise. | `id`: Schreibweise | Fähigkeit | `IllegalArgumentException`: bei unbekannter Fähigkeit |

## `ModCapabilityException`

```text
final class ModCapabilityException extends SecurityException
```

Laufzeitfehler, wenn ein Mod eine nicht deklarierte Fähigkeit benutzt (`#5843`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ModCapabilityException(String modId, ModCapability capability)` | Erzeugt den Fehler. | `modId`: Mod-ID<br>`capability`: fehlende Fähigkeit | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `ModCapability capability()` | Fehlende Fähigkeit. | – | Fähigkeit | – |

## `ModCatalog`

```text
interface ModCatalog
```

Katalog der im Mod-Browser sichtbaren Mods (`#5849`). Die Quelle ist austauschbar, etwa ein Steam-Workshop oder ein mod.io-Endpunkt; die Schnittstelle selbst öffnet keine Verbindung.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<ModCatalogEntry> entries()` | Angebotene Mods. | – | Einträge | `IOException`: bei Zugriffsfehlern |

## `ModCatalogEntry`

```text
final record ModCatalogEntry
```

Ein im Mod-Browser angebotener Mod (`#5849`): Installationsangebot plus Anzeigedaten.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `listing` | `ModListing` | Installationsangebot (Mod-ID, Version, Prüfsumme, Verweis auf das Paket) |
| `name` | `String` | Anzeigename |
| `rating` | `double` | Bewertung von `0.0` bis `5.0` |
| `sizeBytes` | `long` | Paketgröße in Bytes (`>= 0`) |
| `summary` | `String` | Kurztext als Vorschau; reiner Text ohne Bilder oder Verweise |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ModCatalogEntry(ModListing listing, String name, double rating, long sizeBytes, String summary)` | Prüft die Pflichtangaben und Wertebereiche. | `listing`<br>`name`<br>`rating`<br>`sizeBytes`<br>`summary` | `IllegalArgumentException`: bei Bewertung außerhalb von 0 bis 5 oder negativer Größe |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `ModListing listing()` | – | – | – | – |
| `String name()` | – | – | – | – |
| `double rating()` | – | – | – | – |
| `long sizeBytes()` | – | – | – | – |
| `String summary()` | – | – | – | – |

## `ModConflicts`

```text
final class ModConflicts
```

Mod-Konflikterkennung (`#5845`): dieselbe Datei oder derselbe Hook in mehreren aktiven Mods. Es gewinnt die oberste, also in der Ladereihenfolge letzte Ebene.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<ModConflicts.Conflict> detect(List<InstalledMod> loadOrder)` | Sucht Konflikte. | `loadOrder`: aktive Mods in Ladereihenfolge | Konflikte, sortiert nach Art und Name | `IOException`: wenn ein Mod-Verzeichnis nicht lesbar ist |

## `ModConflicts.Conflict`

```text
static final record ModConflicts.Conflict
```

Ein Konflikt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `kind` | `ModConflicts.Kind` | Art |
| `name` | `String` | Dateipfad oder Hook-Name |
| `mods` | `List<String>` | beteiligte Mod-IDs, niedrigste Ebene zuerst |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Conflict(ModConflicts.Kind kind, String name, List<String> mods)` | Kopiert die Liste. | `kind`<br>`name`<br>`mods` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String winner()` | Gewinnende Ebene. | – | Mod-ID | – |
| `String warning()` | Warntext für das Mod-Menü. | – | Text | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `ModConflicts.Kind kind()` | – | – | – | – |
| `String name()` | – | – | – | – |
| `List<String> mods()` | – | – | – | – |

## `ModConflicts.Kind`

```text
static final enum ModConflicts.Kind
```

Art der Überschneidung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FILE` | Gleiche Datei. |
| `HOOK` | Gleicher Hook. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ModConflicts.Kind[] values()` | – | – | – | – |
| `static ModConflicts.Kind valueOf(String name)` | – | `name` | – | – |

## `ModInstaller`

```text
final class ModInstaller
```

Installiert Mod-Pakete aus nicht vertrauenswürdigen Quellen (`#5847`, `#5848`): Prüfsumme, Zip-Slip-Schutz, Größen- und Anzahlgrenzen, Abgleich von ID und Version, Entpacken in ein Zwischenverzeichnis.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_PACKAGE_BYTES` | `int` | `67108864` | Maximale Paketgröße (gepackt). |
| `MAX_UNPACKED_BYTES` | `long` | `268435456` | Maximale entpackte Gesamtgröße. |
| `MAX_ENTRIES` | `int` | `4096` | Maximale Zahl der Einträge. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ModManifest install(byte[] zip, ModListing listing, Path modsRoot)` | Installiert oder aktualisiert einen Mod nach `modsRoot/<id>`. | `zip`: Paket<br>`listing`: erwartete ID, Version und Prüfsumme<br>`modsRoot`: Mod-Wurzelverzeichnis | Manifest des installierten Mods | `IOException`: bei Lese-/Schreibfehlern oder abgelehntem Paket |

## `ModIoProvider`

```text
final class ModIoProvider implements ModProvider
```

`ModProvider` über die REST-API von mod.io (`#5848`): `GET me/subscribed` und der Download über `modfile.download.binary_url`. Das Zugriffstoken geht nur an die API-Adresse, nie an die Download-Adresse.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ModIoProvider(URI base, long gameId, String token)` | Erzeugt den Anbieter. | `base`: API-Wurzel mit abschließendem `/`, z. B. `https://api.mod.io/v1/`<br>`gameId`: Spiel-ID<br>`token`: OAuth-Zugriffstoken des Nutzers oder `null` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<ModListing> subscribed()` | – | – | – | `IOException` |
| `byte[] download(ModListing listing)` | – | `listing` | – | `IOException` |

## `ModLibrary`

```text
final class ModLibrary
```

Installierte Mods eines Verzeichnisses samt Aktivierungszustand. Alles wird von der Platte gelesen, ein Neustart stellt also denselben Stand wieder her. Neu installierte Mods sind aktiv.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ModLibrary(Path root)` | Öffnet das Mod-Verzeichnis. | `root`: Mod-Wurzelverzeichnis | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Path root()` | Mod-Wurzelverzeichnis, in das Pakete installiert werden. | – | Wurzelverzeichnis | – |
| `List<InstalledMod> installed()` | Installierte Mods, nach Verzeichnisname sortiert. Verzeichnisse ohne gültiges Manifest und Links fehlen. | – | Mods | `IOException`: bei Lesefehlern |
| `List<InstalledMod> loadOrder()` | Aktive Mods in Ladereihenfolge; leer, wenn die Auflösung scheitert (siehe `problems()`). | – | Ladereihenfolge | `IOException`: bei Lesefehlern |
| `List<String> order()` | Gespeicherte Wunschreihenfolge. | – | Mod-IDs, niedrigste Ebene zuerst; leer ohne Vorgabe | `IOException`: bei Lesefehlern |
| `void setOrder(List<String> modIds)` | Speichert die Wunschreihenfolge. | `modIds`: Mod-IDs, niedrigste Ebene zuerst | – | `IOException`: bei Schreibfehlern |
| `List<String> problems()` | Auflösungsprobleme der aktiven Mods. | – | Meldungen (leer = alles ladbar) | `IOException`: bei Lesefehlern |
| `void setEnabled(String modId, boolean enabled)` | Aktiviert oder deaktiviert einen Mod dauerhaft. | `modId`: Mod-ID<br>`enabled`: neuer Zustand | – | `IOException`: bei Schreibfehlern |
| `List<String> synchronize(ModProvider provider)` | Installiert fehlende und aktualisiert veraltete Abonnements eines Anbieters. | `provider`: Anbieter | IDs der installierten oder aktualisierten Mods | `IOException`: bei Zugriffsfehlern oder abgelehntem Paket |

## `ModListing`

```text
final record ModListing
```

Ein abonnierter Mod bei einem `ModProvider`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `modId` | `String` | Mod-ID, muss der ID im Paket-Manifest entsprechen |
| `version` | `ModManifest.Version` | aktuell angebotene Version |
| `md5` | `String` | MD5 des Pakets (hex) oder `null` |
| `location` | `String` | anbieterspezifischer Verweis auf das Paket |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ModListing(String modId, ModManifest.Version version, String md5, String location)` | Prüft die Pflichtangaben. | `modId`<br>`version`<br>`md5`<br>`location` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String modId()` | – | – | – | – |
| `ModManifest.Version version()` | – | – | – | – |
| `String md5()` | – | – | – | – |
| `String location()` | – | – | – | – |

## `ModManifest`

```text
final record ModManifest
```

Mod-Manifest aus `mod.toml` (`#5826`). Unterstützt wird die für Manifeste nötige TOML-Teilmenge: Kommentare (`#`), Tabellen `[name]`, Schlüssel `key = "string"`. Beispiel: id = "better\_ui" version = "1.2.0" name = "Better UI" \[dependencies\] core\_pack = "&gt;=1.0.0, &lt;2.0.0" \[conflicts\] old\_ui = "\*"

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | Mod-ID (`[a-z][a-z0-9_-]*`) |
| `version` | `ModManifest.Version` | Version |
| `name` | `String` | Anzeigename (Standard: ID) |
| `dependencies` | `Map<String, ModManifest.VersionRange>` | benötigte Mods mit Versionsbereich |
| `conflicts` | `Map<String, ModManifest.VersionRange>` | unverträgliche Mods mit Versionsbereich |
| `capabilities` | `Set<ModCapability>` | deklarierte Fähigkeiten (`capabilities = "net, fs.read"`); ohne Angabe keine |
| `hooks` | `Set<String>` | überschriebene Hooks (`hooks = "on_start, on_save"`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ModManifest(String id, ModManifest.Version version, String name, Map<String, ModManifest.VersionRange> dependencies, Map<String, ModManifest.VersionRange> conflicts, Set<ModCapability> capabilities, Set<String> hooks)` | Validiert und kopiert die Felder. | `id`<br>`version`<br>`name`<br>`dependencies`<br>`conflicts`<br>`capabilities`<br>`hooks` | `IllegalArgumentException`: bei ungültiger ID |
| `ModManifest(String id, ModManifest.Version version, String name, Map<String, ModManifest.VersionRange> dependencies, Map<String, ModManifest.VersionRange> conflicts)` | Manifest ohne Fähigkeiten und Hooks. | `id`: Mod-ID<br>`version`: Version<br>`name`: Anzeigename<br>`dependencies`: Abhängigkeiten<br>`conflicts`: Konflikte | `IllegalArgumentException`: bei ungültiger ID |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ModManifest parse(String source, String toml)` | Parst den Inhalt einer `mod.toml`. | `source`: Dateiname für Fehlermeldungen<br>`toml`: Inhalt | Manifest | `ModManifestException`: bei Syntax- oder Inhaltsfehlern (mit Zeilennummer) |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `ModManifest.Version version()` | – | – | – | – |
| `String name()` | – | – | – | – |
| `Map<String, ModManifest.VersionRange> dependencies()` | – | – | – | – |
| `Map<String, ModManifest.VersionRange> conflicts()` | – | – | – | – |
| `Set<ModCapability> capabilities()` | – | – | – | – |
| `Set<String> hooks()` | – | – | – | – |

## `ModManifest.Version`

```text
static final record ModManifest.Version implements Comparable<ModManifest.Version>
```

Semantische Version `major.minor.patch`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `major` | `int` | Hauptversion |
| `minor` | `int` | Nebenversion |
| `patch` | `int` | Patch-Version |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Version(int major, int minor, int patch)` | – | `major`<br>`minor`<br>`patch` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ModManifest.Version parse(String text)` | Parst `x.y.z`. | `text`: Text | Version | `IllegalArgumentException`: bei ungültigem Format |
| `int compareTo(ModManifest.Version o)` | – | `o` | – | – |
| `String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int major()` | – | – | – | – |
| `int minor()` | – | – | – | – |
| `int patch()` | – | – | – | – |

## `ModManifest.VersionRange`

```text
static final record ModManifest.VersionRange
```

Versionsbereich als Konjunktion von Bedingungen (`*`, `=`, `>=`, `>`, `<=`, `<`, `^`, `~`), durch Komma oder Leerzeichen getrennt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `text` | `String` | Originaltext (für Meldungen) |
| `bounds` | `List<ModManifest.VersionRange.Bound>` | Bedingungen (leer = beliebig) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VersionRange(String text, List<ModManifest.VersionRange.Bound> bounds)` | Kopiert die Bedingungen. | `text`<br>`bounds` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ModManifest.VersionRange parse(String text)` | Parst einen Versionsbereich. | `text`: Text, z. B. `">=1.0.0, <2.0.0"` oder `"^1.2.0"` | Bereich | `IllegalArgumentException`: bei ungültiger Syntax |
| `boolean matches(ModManifest.Version v)` | Prüft, ob eine Version im Bereich liegt. | `v`: Version | `true`, wenn alle Bedingungen erfüllt sind | – |
| `String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String text()` | – | – | – | – |
| `List<ModManifest.VersionRange.Bound> bounds()` | – | – | – | – |

## `ModManifest.VersionRange.Bound`

```text
static final record ModManifest.VersionRange.Bound
```

Eine einzelne Vergleichsbedingung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `op` | `String` | Operator (`=`, `>=`, `>`, `<=`, `<`) |
| `version` | `ModManifest.Version` | Vergleichsversion |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Bound(String op, ModManifest.Version version)` | – | `op`<br>`version` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String op()` | – | – | – | – |
| `ModManifest.Version version()` | – | – | – | – |

## `ModManifestException`

```text
final class ModManifestException extends Exception
```

Fehler beim Lesen einer `mod.toml` – mit verständlicher Meldung inklusive Datei und Zeile (`#5826`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ModManifestException(String message)` | Erzeugt die Ausnahme. | `message`: verständliche Meldung | – |

## `ModOverlay`

```text
final class ModOverlay
```

Hängt aktive Mods als zusätzliche Ebenen in das `VirtualFileSystem` ein (`#5844`). Originaldateien bleiben unverändert; spätere Mods der Ladereihenfolge liegen oben.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ModOverlay(VirtualFileSystem vfs, String scheme)` | Erzeugt die Überlagerung. | `vfs`: Dateisystem, dessen Schema überlagert wird<br>`scheme`: Schema, z. B. `VirtualFileSystem#RES` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void addChangeListener(Runnable listener)` | Registriert einen Beobachter, der nach jeder Änderung der Mod-Ebenen sofort aufgerufen wird (`#5844`). | `listener`: Rückruf bei Aktivieren oder Deaktivieren von Mods | – | – |
| `void apply(List<InstalledMod> loadOrder)` | Ersetzt alle Mod-Ebenen und benachrichtigt registrierte Beobachter sofort. | `loadOrder`: aktive Mods in Ladereihenfolge | – | – |
| `UnaryOperator<Path> pathOverlay(Path baseRoot)` | Pfad-Umleitung für Lader, die mit Dateipfaden arbeiten (z. B. `TextureManager.setPathOverlay`). Dateien unterhalb von `baseRoot`, die eine Mod-Ebene enthält, werden auf deren Datei umgeleitet. | `baseRoot`: Wurzel der Originaldateien | Umleitung; unverändert, wenn keine Ebene die Datei enthält | – |

## `ModProvider`

```text
interface ModProvider
```

Gemeinsame Mod-Schnittstelle für Vertriebsplattformen (`#5847`, `#5848`). Pakete sind ZIP-Archive mit `mod.toml` in der Wurzel.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<ModListing> subscribed()` | Abonnierte Mods mit ihrer aktuellen Version. | – | Abonnements | `IOException`: bei Zugriffsfehlern |
| `byte[] download(ModListing listing)` | Lädt ein Paket. | `listing`: Eintrag aus `subscribed()` | ZIP-Bytes (höchstens `ModInstaller#MAX_PACKAGE_BYTES`) | `IOException`: bei Zugriffsfehlern |

## `ModResolver`

```text
final class ModResolver
```

Abhängigkeitsauflöser für Mods (`#5826`). Prüft doppelte IDs, fehlende und versionsunverträgliche Abhängigkeiten, Konflikte und Zyklen und berechnet per topologischer Sortierung (Kahn, bei Gleichstand alphabetisch für Determinismus) eine Ladereihenfolge, in der jede Abhängigkeit vor ihrem Nutzer steht. Fehler werden nie als Ausnahme geworfen, sondern als verständliche deutsche Meldungen in `Resolution#problems()` geliefert; die Ladereihenfolge ist dann leer.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MANIFEST_FILE` | `String` | `"mod.toml"` | Dateiname des Manifests in jedem Mod-Verzeichnis. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ModResolver.Resolution resolveDirectory(Path modsRoot)` | Liest alle `<modsRoot>/<mod>/mod.toml` und löst sie auf; Lese- und Syntaxfehler werden als Probleme gemeldet. | `modsRoot`: Mod-Wurzelverzeichnis | Ergebnis | – |
| `static ModResolver.Resolution resolve(Collection<ModManifest> mods)` | Löst eine Menge von Manifesten auf. | `mods`: installierte Mods | Ergebnis mit Ladereihenfolge oder Problemen | – |

## `ModResolver.Resolution`

```text
static final record ModResolver.Resolution
```

Ergebnis der Auflösung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `loadOrder` | `List<ModManifest>` | gültige Ladereihenfolge (leer bei Problemen) |
| `problems` | `List<String>` | verständliche Fehlermeldungen (leer = Erfolg) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Resolution(List<ModManifest> loadOrder, List<String> problems)` | Kopiert die Listen. | `loadOrder`<br>`problems` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean ok()` | Erfolg der Auflösung. | – | `true`, wenn keine Probleme vorliegen | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<ModManifest> loadOrder()` | – | – | – | – |
| `List<String> problems()` | – | – | – | – |

## `ModScriptRunner`

```text
final class ModScriptRunner
```

Führt die vJava-Skripte eines Mods nur mit den im Manifest deklarierten Fähigkeiten aus (`#5843`). Das Skript erreicht Netzwerk und Dateisystem ausschließlich über die Objekte `net` und `fs` im Skript-State; jeder Aufruf prüft die Fähigkeit und wirft sonst `ModCapabilityException`. Eingebettete Java-Blöcke (`@->{ … }<<`) könnten diese Prüfung umgehen und werden deshalb vor der Ausführung abgelehnt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ModScriptRunner(ModManifest manifest, Path modDir, Path dataDir)` | Erzeugt den Ausführer. | `manifest`: Manifest mit den deklarierten Fähigkeiten<br>`modDir`: Mod-Verzeichnis mit den Skripten<br>`dataDir`: einziges Verzeichnis, das der Mod über `fs` erreicht | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `ScriptRuntime run()` | Führt das Skript ab dem Einstiegslabel aus. Dialoge werden weitergeschaltet; bei Menü oder Eingabe hält die Ausführung an. | – | Laufzeit mit dem Ergebniszustand | `ModCapabilityException`: wenn das Skript Java-Blöcke enthält oder das Manifest sie nicht zulässt<br>`IllegalStateException`: bei Skriptfehlern; bei fehlender Fähigkeit mit `ModCapabilityException` als Ursache |

## `ModScriptRunner.FileAccess`

```text
final class ModScriptRunner.FileAccess
```

Dateizugriff eines Mods, beschränkt auf sein Datenverzeichnis (`fs.read`, `fs.write`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String read(String name)` | Liest eine Textdatei. | `name`: relativer Pfad | Inhalt | `ModCapabilityException`: ohne Fähigkeit `fs.read` |
| `boolean write(String name, String text)` | Schreibt eine Textdatei. | `name`: relativer Pfad<br>`text`: Inhalt | `true` | `ModCapabilityException`: ohne Fähigkeit `fs.write` |

## `ModScriptRunner.NetAccess`

```text
final class ModScriptRunner.NetAccess
```

Netzwerkzugriff eines Mods (`net.fetch("…")` im Skript).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String fetch(String url)` | Ruft eine HTTP(S)-Adresse ab (höchstens 1 MiB, ohne Weiterleitungen). | `url`: Adresse | Antworttext | `ModCapabilityException`: ohne Fähigkeit `net` |

## `NewsFeed`

```text
final class NewsFeed
```

Signierter Neuigkeiten-Feed mit lokalem Cache (`#5851`). Das Dokument hat dieselbe Hülle wie `RemoteConfig`: `{"keyId", "payload", "signature"}` mit Ed25519 über die Nutzlast-Bytes. Nur ein gültig signiertes Dokument wird angezeigt. Der Cache speichert die signierte Hülle und prüft sie beim Laden erneut, sodass eine manipulierte Cache-Datei nicht angezeigt wird. Ein ungültiges Dokument überschreibt einen gültigen Cache nicht. Der Feed lädt keine Bilder und folgt keinen Verweisen, damit es keine Tracking-Pixel gibt. Die Abfrage läuft über `ConsentGatedTransport` mit der Kategorie `ConsentCategory#ANNOUNCEMENTS`; ohne Zustimmung wird nur der Cache gelesen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_ENVELOPE_BYTES` | `int` | `262144` | Größenlimit des signierten Dokuments in Bytes. |
| `MAX_ITEMS` | `int` | `50` | Höchstzahl übernommener Einträge. |
| `MAX_TITLE_CHARS` | `int` | `200` | Höchstlänge einer Überschrift in Zeichen. |
| `MAX_BODY_CHARS` | `int` | `2000` | Höchstlänge eines Fließtextes in Zeichen. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `NewsFeed(Map<String, PublicKey> trustedKeys, Path cacheDirectory)` | Erzeugt den Feed. | `trustedKeys`: vertrauenswürdige Ed25519-Schlüssel nach Schlüssel-ID<br>`cacheDirectory`: Verzeichnis für den lokalen Cache | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Optional<List<NewsItem>> parse(byte[] envelope)` | Prüft ein signiertes Dokument und liefert die bereinigten Einträge. Jeder Fehler ergibt leer. | `envelope`: signiertes Dokument | Einträge, wenn Signatur und Format gültig sind; sonst leer | – |
| `List<NewsItem> loadCached()` | Liest den Cache und prüft die Signatur erneut. | – | Einträge des Caches, leer wenn kein gültiger Cache vorliegt | `IOException`: bei Lesefehlern |
| `List<NewsItem> refresh(ConsentGatedTransport gate, String path)` | Holt den Feed über die Einwilligungs-Schranke. Ist ein neues Dokument gültig, wird es zwischengespeichert und angezeigt; sonst bleibt der bisherige Cache erhalten. | `gate`: Einwilligungs-Schranke für `ConsentCategory#ANNOUNCEMENTS`<br>`path`: Feed-Pfad am Dienst | angezeigte Einträge | `IOException`: bei Netz- oder Schreibfehlern |

## `NewsItem`

```text
final record NewsItem
```

Eine Ankündigung aus dem signierten Neuigkeiten-Feed (`#5851`). Alle Felder sind bereinigter Klartext ohne Markup und ohne Verweise.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | eindeutige Kennung innerhalb des Feeds |
| `title` | `String` | Überschrift |
| `date` | `String` | Datum als Text, wie vom Feed geliefert |
| `body` | `String` | Fließtext |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `NewsItem(String id, String title, String date, String body)` | – | `id`<br>`title`<br>`date`<br>`body` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String title()` | – | – | – | – |
| `String date()` | – | – | – | – |
| `String body()` | – | – | – | – |

## `PrivacyRequests`

```text
final class PrivacyRequests
```

Datenschutzanfragen aus dem Spiel über die Ingest-API (`#5829`): Auskunft nach Art. 15 DSGVO (Export der zur Installations-ID gespeicherten Daten) und Löschung nach Art. 17 DSGVO (Entfernen aller Ereignisse dieser ID serverseitig). Beide Anfragen gehen ohne Telemetrie-Einwilligung direkt über den `LiveOpsTransport`: Auskunft und Löschung sind Betroffenenrechte und müssen gerade nach einem Widerruf erreichbar bleiben. Sie werden nur auf ausdrücklichen Aufruf gesendet, nutzen ausschließlich die beiden festen Endpunkte und übertragen nur die eigene, aktuelle Installations-ID. Nach `InstallationId#reset()` sind Daten der alten ID hierüber nicht mehr erreichbar. Der echte Server muss Löschungen auf genau diese ID begrenzen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `EXPORT_PATH` | `String` | `"privacy/export"` | Relativer Endpunkt für den Datenexport (Art. 15). |
| `DELETION_PATH` | `String` | `"privacy/delete"` | Relativer Endpunkt für die Löschanfrage (Art. 17). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PrivacyRequests(LiveOpsTransport transport, InstallationId installation)` | Erzeugt die Anfragen für eine Installation. | `transport`: Transport zur Ingest-API (bewusst ohne Einwilligungs-Schranke)<br>`installation`: Installations-ID, auf die sich die Anfragen beziehen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] requestExport()` | Fordert alle gespeicherten Daten der aktuellen Installations-ID an (Art. 15 DSGVO). | – | Antwort des Servers mit den Daten | `IOException`: bei Netzwerkfehlern |
| `byte[] requestDeletion()` | Bittet den Server, alle Ereignisse der aktuellen Installations-ID zu löschen (Art. 17 DSGVO). | – | Bestätigung des Servers | `IOException`: bei Netzwerkfehlern |

## `RemoteConfig`

```text
final class RemoteConfig
```

Ed25519-signierte Ferneinstellungen mit Rückfall auf eingebaute Standardwerte (`#5827`). Dokumentformat (UTF-8-JSON): \{"keyId":"live-1","payload":"&lt;Base64 der Nutzlast&gt;","signature":"&lt;Base64 Ed25519(payload-Bytes)&gt;"\} Nutzlast: \{"configVersion":7,"notBefore":…,"expiresAt":…,"values":\{"schluessel":wert,…\}\} Signiert werden die exakten Nutzlast-Bytes (keine JSON-Kanonisierung nötig). `load(byte[], long)` prüft Format, vertrauenswürdige Schlüssel-ID, Signatur, Gültigkeitszeitraum und Rollback-Schutz (Version nie kleiner als die zuletzt akzeptierte). Bei jedem Fehler werden die Werte vollständig auf die eingebauten Standardwerte zurückgesetzt; es wird nie eine Ausnahme geworfen. Ferne Werte werden nur für Schlüssel mit eingebautem Standardwert und passendem Typ übernommen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RemoteConfig(Map<String, PublicKey> trustedKeys, Map<String, Object> defaults)` | Erzeugt die Konfiguration mit eingebauten Standardwerten. | `trustedKeys`: vertrauenswürdige Ed25519-Schlüssel nach Schlüssel-ID<br>`defaults`: Standardwerte (`Integer`, `Long`, `Double`, `Boolean`, `String`) | `IllegalArgumentException`: bei nicht unterstützten Standardwert-Typen |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `RemoteConfig.Status loadFrom(RemoteConfig.Source source, long nowMillis)` | Lädt ein Dokument aus einer Quelle; Abruffehler führen zu `Status#FETCH_FAILED` und Standardwerten. | `source`: Quelle<br>`nowMillis`: aktuelle Zeit (Epoch-ms) | Status | – |
| `RemoteConfig.Status load(byte[] document, long nowMillis)` | Prüft und übernimmt ein Dokument. | `document`: Dokument-Bytes<br>`nowMillis`: aktuelle Zeit (Epoch-ms) | Status; bei allem außer `Status#APPLIED` gelten die Standardwerte | – |
| `RemoteConfig.Status status()` | Status des letzten Ladeversuchs. | – | Status | – |
| `boolean usingDefaults()` | Prüft, ob aktuell ausschließlich Standardwerte gelten. | – | `true`, wenn kein gültiges Dokument übernommen ist | – |
| `int getInt(String key)` | Ganzzahliger Wert. | `key`: Schlüssel mit `Integer`-Standardwert | wirksamer Wert | `IllegalArgumentException`: bei unbekanntem Schlüssel oder falschem Typ |
| `long getLong(String key)` | Langer ganzzahliger Wert. | `key`: Schlüssel mit `Long`-Standardwert | wirksamer Wert | `IllegalArgumentException`: bei unbekanntem Schlüssel oder falschem Typ |
| `double getDouble(String key)` | Gleitkommawert. | `key`: Schlüssel mit `Double`-Standardwert | wirksamer Wert | `IllegalArgumentException`: bei unbekanntem Schlüssel oder falschem Typ |
| `boolean getBoolean(String key)` | Wahrheitswert. | `key`: Schlüssel mit `Boolean`-Standardwert | wirksamer Wert | `IllegalArgumentException`: bei unbekanntem Schlüssel oder falschem Typ |
| `String getString(String key)` | Zeichenkette. | `key`: Schlüssel mit `String`-Standardwert | wirksamer Wert | `IllegalArgumentException`: bei unbekanntem Schlüssel oder falschem Typ |
| `Map<String, Object> snapshot()` | Schnappschuss aller wirksamen Werte. | – | unveränderliche Abbildung | – |
| `static byte[] signDocument(String payloadJson, String keyId, PrivateKey privateKey)` | Erzeugt ein signiertes Dokument (Werkzeug für Release-Pipeline und Tests). | `payloadJson`: Nutzlast-JSON<br>`keyId`: Schlüssel-ID<br>`privateKey`: privater Ed25519-Schlüssel | Dokument-Bytes | `GeneralSecurityException`: bei Signaturfehlern |
| `static PublicKey publicKeyFromRaw(byte[] raw)` | Erzeugt einen öffentlichen Ed25519-Schlüssel aus den 32 Rohbytes (RFC 8032), z. B. für eingebettete Schlüssel. | `raw`: 32 Bytes | öffentlicher Schlüssel | `GeneralSecurityException`: bei ungültigem Schlüssel |

## `RemoteConfig.Source`

```text
static interface RemoteConfig.Source
```

SPI: Quelle des Konfigurationsdokuments (z. B. HTTP, Datei, Cache).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] fetch()` | Ruft das Dokument ab. | – | Dokument-Bytes | `IOException`: bei Abruffehlern |

## `RemoteConfig.Status`

```text
static final enum RemoteConfig.Status
```

Ergebnis des letzten Ladeversuchs.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DEFAULTS` | Noch nichts geladen: Standardwerte. |
| `APPLIED` | Dokument geprüft und übernommen. |
| `MALFORMED` | Dokument syntaktisch ungültig. |
| `UNKNOWN_KEY` | Schlüssel-ID nicht vertrauenswürdig. |
| `SIGNATURE_INVALID` | Signatur ungültig (manipuliertes Dokument). |
| `NOT_YET_VALID` | Gültigkeitszeitraum hat noch nicht begonnen. |
| `EXPIRED` | Gültigkeitszeitraum abgelaufen. |
| `ROLLBACK` | Version älter als die zuletzt akzeptierte. |
| `FETCH_FAILED` | Abruf fehlgeschlagen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static RemoteConfig.Status[] values()` | – | – | – | – |
| `static RemoteConfig.Status valueOf(String name)` | – | `name` | – | – |

## `RemoteFlags`

```text
final class RemoteFlags
```

Verbindet `RemoteConfig` mit der vJava-Funktion `flag("name")` (`#5840`). Der Wert kommt aus der Ferneinstellung, sonst aus dem eingebauten Standard der Konfiguration. Unbekannte Namen sind ausgeschaltet. Die Quelle liest bei jedem Aufruf die aktuelle Konfiguration; ein neues Dokument wird aber nur beim Laden der Konfiguration übernommen, also beim Start.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ScriptFlags.Source fromRemoteConfig(RemoteConfig config)` | Erstellt die Flag-Quelle für eine Ferneinstellung. | `config`: geladene Konfiguration mit booleschen Standardwerten | Quelle für `ScriptFlags#install(ScriptFlags.Source)` | – |

## `SceneFrameTimes`

```text
final class SceneFrameTimes
```

Sammelt lokal Frame-Zeit-Histogramme je Szene und liefert nur deren Aggregat-Pakete (`#5839`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SceneFrameTimes()` | Erstellt einen leeren Sammler. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void record(int scene, long frameMicros)` | Zählt eine Frame-Zeit für eine Szene. | `scene`: Szenen-Index<br>`frameMicros`: Frame-Zeit in Mikrosekunden | – | – |
| `Optional<byte[]> drainPacket(int scene)` | Entnimmt das Aggregat-Paket einer Szene und setzt deren Histogramm zurück. | `scene`: Szenen-Index | Paket oder leer, wenn für die Szene keine Messung vorliegt | – |

## `SessionTimer`

```text
final class SessionTimer
```

Misst Sitzungsdauer und Pausen über einen monotonen Takt, ohne Uhrzeit oder Ortszeit (`#5838`). Die Sitzungsdauer (`sessionMillis`) zählt nur die aktive Spielzeit; Pausen werden getrennt als `TelemetryEvents.SessionPause` gemeldet.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SessionTimer(LongSupplier nanoClock)` | Erstellt einen Timer über einem monotonen Nanosekunden-Takt. | `nanoClock`: Takt in Nanosekunden, z. B. `System::nanoTime` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void start()` | Startet die Sitzung. | – | – | `IllegalStateException`: wenn die Sitzung bereits läuft |
| `void pause()` | Beginnt eine Pause. | – | – | `IllegalStateException`: wenn keine Sitzung läuft oder bereits pausiert ist |
| `TelemetryEvents.SessionPause resume()` | Beendet die Pause und liefert deren Dauer. | – | Pausenereignis | `IllegalStateException`: wenn keine Pause läuft |
| `TelemetryEvents.SessionEnd end()` | Beendet die Sitzung und liefert die aktive Dauer ohne Pausen. | – | Sitzungsende | `IllegalStateException`: wenn keine Sitzung läuft |

## `SteamWorkshopProvider`

```text
final class SteamWorkshopProvider implements ModProvider
```

`ModProvider` über den Steam-Workshop (`#5847`); der Zugriff auf Steam läuft über `WorkshopUgc`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SteamWorkshopProvider(WorkshopUgc ugc)` | Erzeugt den Anbieter. | `ugc`: UGC-Adapter | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long publish(String modId, ModManifest.Version version, byte[] zip)` | Veröffentlicht ein Paket. | `modId`: Mod-ID<br>`version`: Version<br>`zip`: Paket | Workshop-Objekt-ID | `IOException`: bei Fehlern oder zu großem Paket |
| `void subscribe(long itemId)` | Abonniert ein Objekt. | `itemId`: Objekt-ID | – | `IOException`: bei Fehlern |
| `List<ModListing> subscribed()` | – | – | – | `IOException` |
| `byte[] download(ModListing listing)` | – | `listing` | – | `IOException` |

## `SymbolMappingStore`

```text
final class SymbolMappingStore
```

Speichert ProGuard-Mapping-Dateien pro Build und deobfuskiert Stacktraces anhand der Build-ID (`#5831`). Ein Mapping wird beim Hochladen geprüft und als `<buildId>.map` abgelegt. Beim Symbolisieren werden Klassennamen in Frames und Ausnahmetypen sowie Methodennamen (über die Klasse eindeutig) auf die Originalnamen zurückgeführt. Zeilennummern bleiben unverändert, und Mehrdeutigkeiten von Methoden bleiben obfuskiert.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SymbolMappingStore(Path dir)` | Erzeugt den Speicher im angegebenen Verzeichnis. | `dir`: Verzeichnis für die Mapping-Dateien | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void upload(String buildId, String mapping)` | Lädt das Mapping eines Builds hoch und legt es atomar ab. | `buildId`: Build-ID (Buchstaben, Ziffern, `. _ -`; höchstens 64 Zeichen)<br>`mapping`: Inhalt der ProGuard-Mapping-Datei | – | `IOException`: bei Schreibfehlern<br>`IllegalArgumentException`: bei ungültiger Build-ID oder Mapping ohne Klassenzuordnung |
| `boolean hasBuild(String buildId)` | Prüft, ob für einen Build ein Mapping vorliegt. | `buildId`: Build-ID | `true`, wenn ein Mapping gespeichert ist | – |
| `Optional<String> symbolicate(String buildId, String stackTrace)` | Deobfuskiert einen Stacktrace mit dem Mapping des angegebenen Builds. | `buildId`: Build-ID des abgestürzten Builds<br>`stackTrace`: obfuskierter Stacktrace | deobfuskierter Stacktrace, oder leer, wenn kein Mapping für den Build vorliegt | `IOException`: wenn das Mapping nicht gelesen werden kann |

## `TelemetryEvent`

```text
interface TelemetryEvent
```

Marker für typisierte, versionierte Telemetrie-Ereignisse (`#5823`). Implementierungen müssen `record`s mit `TelemetrySchema`-Annotation sein, deren Komponenten ausschließlich Whitelist-Namen und strukturierte Typen (Zahlen, Wahrheitswerte, Enums) verwenden; das prüft `TelemetrySchemaValidator`. Freitext (`String`, `char[]` …) ist strukturell ausgeschlossen.

## `TelemetryEvents`

```text
final class TelemetryEvents
```

Eingebaute Telemetrie-Ereignisse der Engine (`#5823`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `BUILT_IN` | `List<Class<? extends TelemetryEvent>>` | – | Alle eingebauten Ereignistypen (Eingabe für das Schema-Gate im Build). |

## `TelemetryEvents.ChapterProgress`

```text
static final record TelemetryEvents.ChapterProgress implements TelemetryEvent
```

Kapitelfortschritt (`#5836`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `chapterIndex` | `int` | Kapitelindex |
| `step` | `TelemetryEvents.ChapterStep` | Schritt (Start, Abschluss oder Ende) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ChapterProgress(int chapterIndex, TelemetryEvents.ChapterStep step)` | – | `chapterIndex`<br>`step` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int chapterIndex()` | – | – | – | – |
| `TelemetryEvents.ChapterStep step()` | – | – | – | – |

## `TelemetryEvents.ChapterReached`

```text
static final record TelemetryEvents.ChapterReached implements TelemetryEvent
```

Kapitel erreicht.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `chapterIndex` | `int` | Kapitelindex |
| `playMillis` | `long` | bisherige Spielzeit |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ChapterReached(int chapterIndex, long playMillis)` | – | `chapterIndex`<br>`playMillis` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int chapterIndex()` | – | – | – | – |
| `long playMillis()` | – | – | – | – |

## `TelemetryEvents.ChapterStep`

```text
static final enum TelemetryEvents.ChapterStep
```

Schritt eines Kapitels im Fortschritts-Funnel (`#5836`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `START` | Kapitel begonnen. |
| `COMPLETE` | Kapitel abgeschlossen. |
| `ENDING` | Kapitel endete in einem Ende. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TelemetryEvents.ChapterStep[] values()` | – | – | – | – |
| `static TelemetryEvents.ChapterStep valueOf(String name)` | – | `name` | – | – |

## `TelemetryEvents.ChoiceSelected`

```text
static final record TelemetryEvents.ChoiceSelected implements TelemetryEvent
```

Auswahl in einem Auswahlmenü (`#5837`). Enthält bewusst weder Sitzungs- noch Installations-ID.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `menuId` | `int` | Menükennung |
| `choiceIndex` | `int` | gewählte Option |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ChoiceSelected(int menuId, int choiceIndex)` | – | `menuId`<br>`choiceIndex` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int menuId()` | – | – | – | – |
| `int choiceIndex()` | – | – | – | – |

## `TelemetryEvents.FrameStats`

```text
static final record TelemetryEvents.FrameStats implements TelemetryEvent
```

Aggregierte Frame-Statistik.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `frameP50Micros` | `int` | Median der Frame-Zeit |
| `frameP99Micros` | `int` | 99. Perzentil der Frame-Zeit |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FrameStats(int frameP50Micros, int frameP99Micros)` | – | `frameP50Micros`<br>`frameP99Micros` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int frameP50Micros()` | – | – | – | – |
| `int frameP99Micros()` | – | – | – | – |

## `TelemetryEvents.Platform`

```text
static final enum TelemetryEvents.Platform
```

Grobe Plattformklasse (keine Geräte-IDs).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `WINDOWS` | Windows. |
| `MACOS` | macOS. |
| `LINUX` | Linux. |
| `OTHER` | Sonstige. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TelemetryEvents.Platform[] values()` | – | – | – | – |
| `static TelemetryEvents.Platform valueOf(String name)` | – | `name` | – | – |

## `TelemetryEvents.SessionEnd`

```text
static final record TelemetryEvents.SessionEnd implements TelemetryEvent
```

Sitzungsende.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `sessionMillis` | `long` | Sitzungsdauer |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SessionEnd(long sessionMillis)` | – | `sessionMillis` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long sessionMillis()` | – | – | – | – |

## `TelemetryEvents.SessionPause`

```text
static final record TelemetryEvents.SessionPause implements TelemetryEvent
```

Sitzungspause (`#5838`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `pauseMillis` | `long` | Dauer der Pause in Millisekunden |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SessionPause(long pauseMillis)` | – | `pauseMillis` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long pauseMillis()` | – | – | – | – |

## `TelemetryEvents.SessionStart`

```text
static final record TelemetryEvents.SessionStart implements TelemetryEvent
```

Sitzungsbeginn.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `platform` | `TelemetryEvents.Platform` | Plattformklasse |
| `engineMajor` | `int` | Engine-Hauptversion |
| `engineMinor` | `int` | Engine-Nebenversion |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SessionStart(TelemetryEvents.Platform platform, int engineMajor, int engineMinor)` | – | `platform`<br>`engineMajor`<br>`engineMinor` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `TelemetryEvents.Platform platform()` | – | – | – | – |
| `int engineMajor()` | – | – | – | – |
| `int engineMinor()` | – | – | – | – |

## `TelemetryRecorder`

```text
final class TelemetryRecorder
```

Sendet Telemetrie-Ereignisse ausschließlich über die Einwilligungs-Schranke (`#5836`, `#5838`). Ohne aktive Zustimmung zur Kategorie `ConsentCategory#TELEMETRY` wird nichts übertragen. Ereignisse werden über `TelemetrySchemaValidator#encode(TelemetryEvent)` validiert und als NDJSON (eine Zeile je Ereignis) an `EVENTS_PATH` gesendet.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `EVENTS_PATH` | `String` | `"/v1/events"` | Ingest-Pfad für Ereignisse (NDJSON, je Zeile ein Ereignis). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TelemetryRecorder(ConsentGatedTransport transport)` | Erstellt den Recorder über einer einwilligungsgeschützten Übertragung. | `transport`: einwilligungsgeschützte Übertragung | – |
| `TelemetryRecorder(ConsentGatedTransport transport, InstallationId installationId)` | Erstellt den Recorder mit optionaler pseudonymer Installations-ID im Umschlag (`#5829`). Anonyme Ereignisse (`TelemetryEvents.ChoiceSelected`) tragen die ID nie. | `transport`: einwilligungsgeschützte Übertragung<br>`installationId`: pseudonyme Installations-ID oder `null` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean record(TelemetryEvent event)` | Sendet ein einzelnes Ereignis. | `event`: Ereignis | `true`, wenn es übertragen wurde; `false` ohne Einwilligung | `IOException`: bei Transportfehlern |
| `boolean recordBatch(List<? extends TelemetryEvent> events)` | Sendet mehrere Ereignisse in einer Anfrage. | `events`: Ereignisse | `true`, wenn die Anfrage übertragen wurde; `false` ohne Einwilligung | `IOException`: bei Transportfehlern |

## `TelemetrySchema`

```text
@interface TelemetrySchema
```

Kennzeichnet einen `TelemetryEvent`-Record mit Ereignisname und Schemaversion (`#5823`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String name()` | Stabiler Ereignisname in `snake_case`. | – | Ereignisname | – |
| `int version()` | Schemaversion (≥ 1); wird bei jeder Feldänderung erhöht. | – | Schemaversion | – |

## `TelemetrySchemaValidator`

```text
final class TelemetrySchemaValidator
```

Schema-Validator und Encoder für `TelemetryEvent`s (`#5823`). Ein Ereignistyp ist gültig, wenn er ein `record` mit `TelemetrySchema` (Name in `snake_case`, Version ≥ 1) ist und jede Komponente einen Namen aus `ALLOWED_FIELDS` sowie einen strukturierten Typ (`int`, `long`, `short`, `byte`, `double`, `float`, `boolean` oder ein `enum`) besitzt. Freitext-Typen (`String`, `CharSequence`, `char`, Arrays, Collections, `Object`, verschachtelte Records …) und unbekannte Feldnamen werden abgewiesen. Das Build-Gate (`TelemetrySchemaGateTest`) wendet `validateAll(Collection)` auf alle kompilierten Ereignistypen an, so dass ein Verstoß den Build (`./gradlew check`) bricht; `encode(TelemetryEvent)` validiert zusätzlich zur Laufzeit.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `ALLOWED_FIELDS` | `Set<String>` | – | Whitelist zulässiger Feldnamen (keine Freitext- oder Identifikationsfelder). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<String> validate(Class<?> type)` | Prüft einen Ereignistyp. | `type`: zu prüfende Klasse | Liste der Verstöße (leer = gültig) | – |
| `static List<String> validateAll(Collection<? extends Class<?>> types)` | Prüft mehrere Ereignistypen inklusive Eindeutigkeit von (Name, Version). | `types`: zu prüfende Klassen | alle Verstöße (leer = gültig) | – |
| `static byte[] encode(TelemetryEvent event)` | Kodiert ein Ereignis als kompaktes JSON; ungültige Ereignistypen werden abgewiesen. | `event`: Ereignis | UTF-8-JSON `{"event":…,"v":…,"fields":{…}}` | `IllegalArgumentException`: wenn der Ereignistyp das Schema verletzt |

## `VerifiedClock`

```text
final class VerifiedClock
```

Verifizierte Zeit (`#5841`): ein vertrauenswürdiger Zeitstempel (z. B. aus einer signierten Serverantwort) plus die seither monoton vergangene Zeit. Die verstellbare Systemuhr wird nie gelesen; ohne Zeitstempel gibt es keine Zeit.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VerifiedClock()` | Uhr auf Basis von `System#nanoTime()`. | – | – |
| `VerifiedClock(LongSupplier nanoTime)` | Uhr mit eigener monotoner Quelle. | `nanoTime`: monotone Nanosekunden | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void anchor(Instant trustedNow)` | Setzt den verifizierten Zeitpunkt „jetzt“. | `trustedNow`: vertrauenswürdiger Zeitstempel | – | – |
| `Optional<Instant> now()` | Aktuelle verifizierte Zeit. | – | Zeit oder leer, solange nichts verifiziert wurde | – |

## `WorkshopUgc`

```text
interface WorkshopUgc
```

Schmale SPI über die Steamworks-UGC-Schnittstelle (`#5847`). Die Engine enthält keinen nativen Adapter; er muss mit dem Steamworks-SDK implementiert werden.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long upload(String modId, ModManifest.Version version, byte[] zip)` | Lädt ein Paket als neues Workshop-Objekt oder neue Fassung hoch. | `modId`: Mod-ID<br>`version`: Version<br>`zip`: Paket | Workshop-Objekt-ID | `IOException`: bei Fehlern |
| `void subscribe(long itemId)` | Abonniert ein Objekt. | `itemId`: Objekt-ID | – | `IOException`: bei Fehlern |
| `List<ModListing> subscribedItems()` | Abonnierte Objekte; `ModListing#location()` ist die Objekt-ID. | – | Abonnements | `IOException`: bei Fehlern |
| `byte[] content(long itemId)` | Inhalt eines abonnierten Objekts als ZIP. | `itemId`: Objekt-ID | Paket | `IOException`: bei Fehlern |
