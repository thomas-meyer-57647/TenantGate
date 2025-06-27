# TenantGate User Storage SPI

Dieser SPI liest Legacy-Benutzer read-only aus einer externen Quelle und bereitet sie für die schrittweise Migration vor.

## Modi

- `mock` ist der lokale Standard und nutzt konservative Demo-Daten.
- `http` liest aus dem `legacy-user-service` über Client-Credentials.

## Wichtige Felder

- `tenant_id`
- `legacy_user_id`
- `source_system`
- `department`
- `risk_level`
- `legacy_roles`
- `permissions`
- `migration_status`

## Lokale Prüfung

1. Provider-JAR bauen:
   ```powershell
   cd keycloak-extensions/user-storage-spi
   mvn test
   mvn package
   ```
2. JAR nach `keycloak/providers` kopieren.
3. Keycloak starten.
4. In der Keycloak-Admin-Konsole den User-Storage-Provider `tenantgate-legacy-user-storage` anlegen.
5. Modus `mock` für lokale Demo oder `http` für den Backend-Adapter auswählen.
6. Nach dem Login oder über den User-Finder prüfen, ob `tenant_id` und die Legacy-Attribute am Benutzer hängen.
