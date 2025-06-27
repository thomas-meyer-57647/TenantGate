# TenantGate Custom Authenticator SPI

Dieser Subtree enthält den minimalen Step-up-Authenticator für TenantGate.

## Wann Step-up greift

- wenn `risk_level` des Benutzers `high` oder `critical` ist
- wenn der Benutzer eine sensitive Realm-Rolle besitzt, standardmäßig `tenant_admin`

## Basis der Entscheidung

- Benutzerattribut `risk_level`
- Realm-Rollen des Benutzers
- optional konfigurierbare Listen für Trigger-Risikostufen und sensitive Rollen

## Ablauf

1. Der Browser-Flow authentifiziert den Benutzer regulär.
2. Der Custom Authenticator prüft `risk_level` und Rollen.
3. Wenn Step-up nötig ist, zeigt Keycloak die TOTP-Seite an.
4. Der Benutzer gibt den konfigurierten Step-up-Code ein.
5. Bei Erfolg wird die Authentifizierung fortgesetzt.

## Lokale Prüfung

1. Provider-JAR nach `keycloak/providers` kopieren.
2. In Keycloak einen Browser-Flow anlegen oder den Beispiel-Flow aus dem Realm übernehmen.
3. Den Authenticator nach dem Username/Password-Schritt einhängen.
4. Mit einem Benutzer wie `demo-admin` testen.

Für den lokalen Demo-User ist der Step-up-Code im Benutzerattribut `step_up_code` hinterlegt.

## Build

```powershell
cd keycloak-extensions/custom-authenticator-spi
mvn test
mvn package
```
