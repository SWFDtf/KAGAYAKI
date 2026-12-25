# KAGAYAKI auf Maven Central veröffentlichen

Koordinaten: `io.github.swfdtf:kagayaki`, Gradle-Plugin `io.github.swfdtf`.

| Auslöser | Version | Signatur | Ziel |
| :--- | :--- | :--- | :--- |
| Push auf `main` (CI grün) | `1.4.0-SNAPSHOT` | nicht nötig | Snapshot-Repository |
| Tag `v1.3.0` (CI grün) | `1.3.0` | GPG | Maven Central |

Der Job `publish` in `.github/workflows/ci.yml` überspringt alle Schritte mit einem Hinweis, solange Secrets fehlen.

## Einmalige Einrichtung

Zugangsdaten gehören nur in GitHub-Secrets, nie ins Repository, in Logs oder in einen Chat. Wurde ein Token
irgendwo eingefügt, widerrufe es im Portal und erzeuge ein neues.

1. Auf <https://central.sonatype.com> mit GitHub anmelden.
2. Unter <https://central.sonatype.com/publishing/namespaces> den Namensraum `io.github.swfdtf` bestätigen und
   im Menü des Namensraums **Enable SNAPSHOTs** wählen.
3. Ein User-Token erzeugen und als Secrets hinterlegen (`gh` fragt den Wert verdeckt ab):

   ```bash
   gh secret set CENTRAL_USERNAME --repo SWFDtf/KAGAYAKI
   gh secret set CENTRAL_PASSWORD --repo SWFDtf/KAGAYAKI
   ```

4. Nur für feste Versionen: GPG-Schlüssel erzeugen, den öffentlichen Teil auf einen Schlüsselserver laden
   (Anleitung: <https://central.sonatype.org/publish/requirements/gpg/>) und hinterlegen:

   ```bash
   gpg --full-generate-key
   gpg --list-secret-keys --keyid-format=long
   gpg --keyserver keyserver.ubuntu.com --send-keys <KEY-ID>
   gpg --armor --export-secret-keys <KEY-ID> | gh secret set SIGNING_KEY --repo SWFDtf/KAGAYAKI
   gh secret set SIGNING_PASSWORD --repo SWFDtf/KAGAYAKI
   ```

## Feste Version herausgeben

```bash
git tag v1.3.0
git push origin v1.3.0
```

Der Job lädt beide Teile hoch und übergibt sie mit `publishing_type=automatic`: Besteht die Prüfung des Portals,
wird die Version ohne weiteren Klick veröffentlicht. **Was auf Maven Central liegt, lässt sich nicht mehr löschen
oder ersetzen.** Wer vorher im Portal selbst freigeben will, ändert den Wert in `ci.yml` auf `user_managed`.
Den Stand zeigt <https://central.sonatype.com/publishing/deployments>.

Nach einem Release den Standardwert `1.4.0-SNAPSHOT` in `build.gradle` (und im Gradle-Plugin) auf die nächste
Version anheben.

## Lokal prüfen

Braucht weder Konto noch Schlüssel:

```bash
./gradlew publishToMavenLocal -Dmaven.repo.local=/tmp/kagayaki-m2
```

## Hinweise zum Build

- Die Bibliotheksversion (`-PkagayakiVersion`) ist zugleich die Engine-Version (Über-Menü, `[engine.version]`) und
  von der Projekt-Version in `build.gradle` getrennt.
- Die LWJGL-Natives aller sechs Desktop-Plattformen stehen nur im veröffentlichten POM. Gradle-Modul-Metadaten
  sind deshalb abgeschaltet.

## Offizielle Dokumentation

- Snapshots: <https://central.sonatype.org/publish/publish-portal-snapshots/>
- Upload mit `maven-publish` (OSSRH Staging API):
  <https://central.sonatype.org/publish/publish-portal-ossrh-staging-api/>
- Anforderungen: <https://central.sonatype.org/publish/requirements/>
- Gradle und das Central Portal: <https://central.sonatype.org/publish/publish-portal-gradle/>
