# TenantGate Protocol Mapper SPI

Dieser Subtree enthält den Keycloak Protocol Mapper für die TenantGate-Claims.

## Was der Mapper liefert

- `tenant_id` aus dem verpflichtenden Benutzerattribut `tenant_id`
- `permissions` aus dem Benutzerattribut `permissions` und ergänzend aus Realm-Rollen
- `department` aus dem Benutzerattribut `department`, mit konservativem Fallback `unknown`
- `risk_level` aus dem Benutzerattribut `risk_level`, mit konservativem Fallback `medium`

## Rollen-zu-Permissions-Mapping

- `tenant_admin` -> `tenant:read`, `tenant:write`, `tenant:admin`, `document:read`, `document:write`, `document:publish`, `audit:read`, `audit:write`
- `editor` -> `tenant:read`, `tenant:write`, `document:read`, `document:write`
- `viewer` -> `tenant:read`, `document:read`, `audit:read`

## Build

```powershell
cd keycloak-extensions/protocol-mapper-spi
mvn test
mvn package
```

## Keycloak-Integration

- Das Build-Artefakt ist ein Provider-JAR und muss in Keycloak unter `/opt/keycloak/providers` verfügbar sein.
- Für den lokalen Compose-Stack kann ein Bind-Mount auf `./keycloak/providers` genutzt werden.

## Prüfen nach dem Login

- Im Browser-Frontend kann der Access Token über `keycloak.tokenParsed` oder `keycloak.token` geprüft werden.
- Alternativ den Access Token in `jwt.io` oder ein lokales JWT-Decode-Tool kopieren und die Claims `tenant_id`, `permissions`, `department` und `risk_level` kontrollieren.
