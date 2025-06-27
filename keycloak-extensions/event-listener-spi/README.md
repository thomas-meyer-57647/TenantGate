# TenantGate Event Listener SPI

Dieser Subtree enthält den Keycloak Event Listener, der Login-, Login-Fehler-, Admin- und Rollenereignisse an den TenantGate `audit-service` weiterleitet.

## Technischer Ablauf

`Keycloak Event -> Event Listener SPI -> /api/internal/audit/events -> audit-service`

## Erfasste Ereignisse

- `LOGIN` -> `LOGIN_SUCCESS`
- `LOGIN_ERROR` -> `LOGIN_ERROR`
- `CLIENT_LOGIN` -> `LOGIN_SUCCESS`
- `CLIENT_LOGIN_ERROR` -> `LOGIN_ERROR`
- Admin-Änderungen -> `ADMIN_CHANGE`
- Rollen- und Berechtigungsänderungen -> `ROLE_CHANGED`

## Payload

Der Listener sendet ein stabiles JSON mit folgenden Feldern:

- `timestamp`
- `eventType`
- `source`
- `tenantId`
- `actorType`
- `actorId`
- `clientId`
- `targetType`
- `targetId`
- `details`

## Quellen der Werte

- `tenantId` wird aus dem betroffenen Benutzer oder aus der betroffenen Zielressource abgeleitet.
- `actorId` kommt aus `userId`, `username` oder `clientId`.
- `details` enthält nur konservative, nicht-sensitive Metadaten wie `operationType`, `resourceType`, `resourcePath`, `ip_address`, `error` und `login_type`.
- Sensible Felder wie Token-, Session- oder Representation-Inhalte werden nicht ungefiltert weitergereicht.

## Konfiguration

Der Listener liest standardmäßig diese Werte:

- `TENANTGATE_AUDIT_SERVICE_URL`
- `TENANTGATE_AUDIT_TOKEN_URL`
- `TENANTGATE_AUDIT_CLIENT_ID`
- `TENANTGATE_AUDIT_CLIENT_SECRET`
- `TENANTGATE_AUDIT_TIMEOUT_MS`

Lokale Defaults sind für den Compose-Stack vorbelegt.

## Build

```powershell
cd keycloak-extensions/event-listener-spi
mvn test
mvn package
```

## Prüfung nach dem Login

1. Provider-JAR nach `keycloak/providers` kopieren.
2. Keycloak per `docker compose up -d` starten.
3. Einen Login oder eine Admin-Änderung ausführen.
4. Im Backend `/api/audit/events` prüfen, dass ein Event mit passendem `tenantId` angekommen ist.

Beispiel:

```powershell
Copy-Item .\target\event-listener-spi-0.0.1-SNAPSHOT.jar ..\..\keycloak\providers\
```
