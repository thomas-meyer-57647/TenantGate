# TenantGate Required Action SPI

Dieser SPI erzwingt nach dem Login eine minimale Profilbestätigung.

## Wann greift die Pflichtaktion?

- wenn `profile_confirmed` nicht auf `true` steht
- konservativ auch bei fehlendem `tenant_id`, `department` oder `risk_level`

## Wie wird sie abgeschlossen?

- Der Benutzer bestätigt im Formular die Profildaten.
- Nach erfolgreichem Abschluss werden die Attribute gesetzt:
  - `profile_confirmed=true`
  - `profile_confirmed_at=<timestamp>`
- Danach entfernt Keycloak die Required Action und der Login wird fortgesetzt.

## Lokaler Prüfpfad

1. Provider-JAR bauen:
   ```powershell
   cd keycloak-extensions/required-action-spi
   mvn test
   mvn package
   ```
2. JAR nach `keycloak/providers` kopieren.
3. Keycloak starten.
4. In der Realm-Import-Datei für den Demo-User `demo-admin` die Required Action `tenantgate-profile-confirmation` setzen oder die Action in der Admin-Konsole dem Benutzer hinzufügen.
5. Mit `demo-admin` anmelden.
6. Die Profilbestätigung im Browser abschließen.
7. Nach dem erfolgreichen Abschluss erneut anmelden und prüfen, dass die Pflichtaktion nicht mehr ausgelöst wird.
