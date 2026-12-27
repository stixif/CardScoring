# CardScoring

CardScoring ist eine Android-App zum Erfassen von Punkteständen für Kartenspiele. Spielerinnen und Spieler werden am Tisch angelegt; je nach Spiel werden Rundenpunkte, Restkarten, Phasen oder Teams erfasst.

## Funktionen

- Spielauswahl mit Varianten unter anderem für UNO, Mau-Mau, Phase 10, Elfer raus!, Wizard und weitere Kartenspiele.
- Freie Wertung mit Punktziel oder vereinbarter Rundenzahl.
- Spielabhängige Eingaben und Wertungsregeln, darunter UNO No Mercy, UNO Teams und Mau-Mau Extreme.
- Rangliste und Anzeige geteilter Siege.
- Kurze Regelübersichten; für ausgewählte Spiele mit Link zur jeweiligen Quelle.
- Lokale Nutzung ohne Konto. Spielstände werden nur während der laufenden App-Sitzung gehalten.

## Sprache

Die App verwendet die Gerätesprache und ist auf Deutsch und Englisch verfügbar. Für andere Gerätesprachen dient Deutsch als Fallback. Verlinkte externe Regelquellen sind überwiegend deutsch.

Die deutschen Standardtexte stehen in `app/src/main/res/values/`, die englischen Übersetzungen in `app/src/main/res/values-en/`. Für eine weitere Sprache die String- und Pluralressourcen in einem entsprechenden `values-<Sprachcode>`-Verzeichnis übersetzen. Spielnamen und interne Spielkennungen bleiben dabei getrennt.

## Voraussetzungen und Start

- Android 16 (API 36) oder neuer.
- Android Studio mit Android SDK Platform 37 und JDK 21.

Das Projekt in Android Studio öffnen, Gradle synchronisieren und die App auf einem Gerät oder Emulator starten. Die Anwendungs-ID lautet `de.cardscoring`.

Tests und Release-Build können auch über den Gradle Wrapper gestartet werden:

```shell
./gradlew :app:testDebugUnitTest :app:assembleRelease
```

Unter Windows `gradlew.bat` verwenden. Der lokale Release-Build ist unsigniert.

## GitHub-Release

Der Workflow unter `.github/workflows/release.yml` führt beim Push eines Tags `v<versionName>` die Unit-Tests aus, erstellt eine signierte `CardScoring.apk` und veröffentlicht sie als GitHub-Release. Dafür braucht der Workflow Schreibrechte auf Repository-Inhalte.

Ein manuell gestarteter Workflow prüft Build und Signierung, veröffentlicht aber keinen Release.

Vor dem Release `versionName` und `versionCode` in `app/build.gradle.kts` festlegen. Der Tag muss zum `versionName` passen. Für installierbare Updates muss der `versionCode` erhöht und derselbe Signaturschlüssel verwendet werden.

Unter **Settings → Secrets and variables → Actions** diese Repository-Secrets einrichten:

| Secret | Inhalt |
| --- | --- |
| `ANDROID_KEYSTORE_BASE64` | Base64-kodierter Release-Keystore |
| `ANDROID_KEYSTORE_PASSWORD` | Keystore-Passwort |
| `ANDROID_KEY_ALIAS` | Alias des Signaturschlüssels |
| `ANDROID_KEY_PASSWORD` | Passwort des Signaturschlüssels |

Den Keystore sicher aufbewahren und weder ihn noch Passwörter ins Repository einchecken. Nach dem Push des Projekts und dem Einrichten der Secrets den passenden Tag erstellen und pushen, beispielsweise:

```shell
git tag v1.0
git push origin v1.0
```
