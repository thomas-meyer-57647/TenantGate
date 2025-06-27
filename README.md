# TenantGate Phase 1

Phase 1 bildet die lokal lauffähige Grundlage von TenantGate. Enthalten sind eine Keycloak-Integration, ein React-Login sowie eine geschützte Backend-API. Ziel dieser Phase ist kein vollständiges Produkt, sondern ein stabiler technischer Ausgangspunkt, auf dem die nächsten Ausbaustufen aufsetzen können.

## Referenzdokumentation

Für Details zur Architektur und zum Verhalten der Anwendung gibt es ergänzende Unterlagen:

- [Architekturübersicht](docs/architecture.md)
- [Sequenzdiagramme](docs/sequences.md)
- [Security-Konzept](docs/security-concept.md)
- [Demo-Daten](docs/demo-data.md)
- [Abnahmetests](docs/acceptance-tests.md)

## Lokaler Start

Für einen lokalen Start werden zuerst die Infrastruktur-Komponenten hochgefahren, danach Backend und Frontend.

1. Keycloak und PostgreSQL starten:

   ```powershell
   docker compose up -d
   ```

2. Backend starten:

   ```powershell
   .\mvnw.cmd spring-boot:run
   ```

3. Frontend starten:

   ```powershell
   cd frontend
   npm install
   npm run dev
   ```

## Demo-Zugänge

Für die lokale Demo stehen folgende Zugänge und Endpunkte bereit:

- Keycloak Admin: `http://localhost:8180`
- Demo-User: `demo-admin` / `demo-admin`
- Demo-Tenant: `tenant-alpha`
- Backend API: `http://localhost:8080/api/me`
- Frontend: `http://localhost:5173`

## Validierung

Zur schnellen Prüfung der Basisfunktionalität können folgende Kommandos verwendet werden:

- Backend-Tests:

  ```powershell
  .\mvnw.cmd test
  ```

- Frontend-Build:

  ```powershell
  cd frontend && npm run build
  ```

Die wichtigsten Prüffälle sind außerdem in [docs/acceptance-tests.md](docs/acceptance-tests.md) dokumentiert.

## Frontend-Pfade

Das Frontend ist in zwei Hauptbereiche unterteilt:

### Partner-Portal

Das Partner-Portal ist für Benutzer mit den Rollen `viewer`, `editor` und `tenant_admin` sichtbar. Dort werden Profil, Projekte und Dokumente des jeweils eigenen `tenant_id` angezeigt.

### Admin-Portal

Das Admin-Portal ist nur für `tenant_admin` sowie für Rollen mit Audit-Berechtigungen gedacht. Dort befindet sich auch die Audit-Ansicht, die auf `GET /api/audit/events` zugreift.

### Empfohlener Schnelltest

Nach dem Start der Anwendung bietet sich folgender kurzer Prüflauf an:

1. Mit einem `viewer` anmelden und kontrollieren, dass das Partner-Portal erreichbar ist, das Admin-Portal jedoch gesperrt bleibt.
2. Mit einem `tenant_admin` anmelden, das Admin-Portal öffnen und die Audit-Ansicht laden.
3. Mit einem Benutzer aus einem anderen Mandanten prüfen, dass Backend-Endpunkte weiterhin sauber tenant-scoped arbeiten.

## Project-Service

Der Project-Service ist konsequent mandantenbezogen aufgebaut.

- `GET /api/projects` liefert ausschließlich Projekte des eigenen `tenant_id`.
- `GET /api/projects/{id}` gibt bei Projekten fremder Mandanten kein Ergebnis zurück, sondern `404`.
- `POST /api/projects` und `PUT /api/projects/{id}` sind innerhalb des eigenen Mandanten für `editor` und `tenant_admin` vorgesehen.
- `POST /api/projects/{id}/members` sowie `DELETE /api/projects/{id}/members/{memberId}` sind auf `tenant_admin` beschränkt.

### Empfohlener Schnelltest

Nach dem Start von Keycloak und Backend sollte mit einem angemeldeten Benutzer – entweder über das Frontend oder direkt per Bearer-Token – geprüft werden, ob `/api/projects` und `/api/me` korrekt reagieren.

## Document-Service

Auch der Document-Service hält die Mandantengrenzen strikt ein.

- `GET /api/documents` und `GET /api/documents/{id}` liefern nur Dokumente des eigenen `tenant_id`.
- `POST /api/documents` und `PUT /api/documents/{id}` stehen mindestens Benutzern mit der Rolle `editor` offen.
- `POST /api/documents/{id}/publish` ist für `tenant_admin` oder eine explizit vergebene Berechtigung wie `document:publish` vorgesehen.

### Empfohlener Schnelltest

Sinnvoll ist ein Test mit einem angemeldeten Benutzer gegen folgende Endpunkte:

- `/api/documents`
- `/api/documents/{id}`
- `/api/documents/{id}/publish`

## Audit-Service

Der Audit-Service dient der tenant-spezifischen Erfassung technischer Ereignisse.

- `GET /api/audit/events` und `GET /api/audit/events/{id}` sind ausschließlich für berechtigte Admin-Rollen innerhalb des eigenen Mandanten verfügbar.
- `POST /api/audit/events` nimmt tenant-scoped technische Audit-Events append-only entgegen.
- `POST /api/internal/audit/events` ist als interner Ingest-Pfad für den Keycloak Event Listener SPI vorgesehen und erwartet eine Service-to-Service-Authentifizierung.

Ein Audit-Event besteht aus den Feldern:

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

### Empfohlener Schnelltest

- Mit `tenant_admin` lesend auf `/api/audit/events` zugreifen
- Mit einem technischen Token, das `audit:write` besitzt, auf `/api/audit/events` schreiben

## Legacy-User-Service

Der Legacy-User-Service stellt Altbenutzer tenant-bezogen bereit und bereitet deren Daten für eine spätere Migration auf.

- `GET /api/legacy-users` liefert nur Legacy-Benutzer des eigenen `tenant_id`.
- `GET /api/legacy-users/{legacyUserId}` gibt die Rohdaten eines Legacy-Benutzers im eigenen Mandanten zurück.
- `GET /api/legacy-users/{legacyUserId}/mapping` zeigt die fachliche Aufbereitung in das Zielmodell.

Die Trennung zwischen Ausgangsdaten und Zielstruktur ist bewusst umgesetzt:

- Rohdaten: `LegacyUserRecord`
- Zielmodell: `LegacyUserTarget`
- Rollenmapping: `LegacyRoleCatalog`

Aktuell wird konservativ gemappt:

- `LEGACY_ADMIN` → `tenant_admin` plus weitreichende Admin-Permissions
- `LEGACY_EDITOR` → `editor` plus Schreib-Permissions
- `LEGACY_VIEWER` → `viewer` plus Lese-Permissions

Unbekannte Altrollen werden nicht automatisch interpretiert. In solchen Fällen wird die Migration mit `MANUAL_REVIEW_REQUIRED` markiert.

Der Service ist außerdem so aufgebaut, dass `User Storage SPI` und spätere Migrationstools die zentralen Komponenten `LegacyUserService` und `LegacyUserMapper` wiederverwenden können.

### Empfohlener Schnelltest

- Mit `tenant_admin` `/api/legacy-users` abrufen
- Mit `tenant_admin` `/api/legacy-users/{legacyUserId}/mapping` prüfen
- Mit einem Benutzer aus einem anderen Mandanten testen, dass kein Zugriff auf fremde `legacyUserId` möglich ist

## Keycloak User Storage SPI

Der lokale SPI liegt unter `keycloak-extensions/user-storage-spi`.

Für Demo- und Testzwecke läuft der Provider standardmäßig im `mock`-Modus. Optional kann er auch im `http`-Modus arbeiten und seine Daten über den `legacy-user-service` beziehen.

Für diesen HTTP-Pfad sind der Client `tenantgate-legacy-user-reader` sowie das Backend-Endpoint `/api/internal/legacy-users/...` vorgesehen.

Ziel der lokalen Prüfung ist es, sichtbar zu machen, dass Legacy-Benutzer mit folgenden Attributen korrekt bereitgestellt werden:

- `tenant_id`
- `department`
- `risk_level`
- `legacy_roles`
- `permissions`

### Build

```powershell
cd keycloak-extensions/user-storage-spi
mvn test
mvn package
```

### Empfohlener Schnelltest

1. Die erzeugte JAR nach `keycloak/providers` kopieren.
2. Keycloak starten.
3. In der Admin-Konsole den Provider `tenantgate-legacy-user-storage` anlegen.
4. Im `mock`-Modus nach `alpha.admin` oder `alpha.editor` suchen.
5. Im `http`-Modus prüfen, ob die Backend-Quelle über den internen Legacy-Reader-Client korrekt angesprochen wird.

## Migration Tool

Das lokale Migration Tool befindet sich unter `tools/migration-tool`.

Es liest Legacy-Benutzer entweder aus dem `legacy-user-service` oder aus einer konservativen `mock`-Quelle. Standardmäßig läuft es im `dry-run`, da eine echte Vollmigration in Phase 1 bewusst noch nicht vorgesehen ist.

Für jeden Benutzer werden folgende Informationen protokolliert:

- Quelle
- Altrolle(n)
- gemappte Zielrollen und Permissions
- Status `READY` oder `MANUAL_REVIEW_REQUIRED`

Der Ablauf sieht derzeit so aus:

1. Legacy-Quelle im `legacy-user-service` oder in der Mock-Quelle lesen
2. Altrollen über `LegacyRoleCatalog` auf neue Rollen und Permissions abbilden
3. Zielmodell als `TargetUserDraft` erzeugen
4. Dry-Run-Report ausgeben

### Build

```powershell
cd tools/migration-tool
mvn test
mvn package
```

### Beispiel für einen Dry-Run

```powershell
cd tools/migration-tool
mvn exec:java -Dexec.mainClass=com.metho.tenantgate.migration.Main -Dexec.args="--source=mock --tenants=tenant-alpha --dryRun=true"
```

## Keycloak Protocol Mapper

Der lokale SPI liegt unter `keycloak-extensions/protocol-mapper-spi`.

Der Keycloak-Container lädt Provider über einen Bind-Mount aus `./keycloak/providers`. Nach erfolgreichem Login lassen sich die Claims entweder im Frontend über `keycloak.tokenParsed` oder direkt im dekodierten Access Token kontrollieren.

## Keycloak Event Listener

Der lokale SPI liegt unter `keycloak-extensions/event-listener-spi`.

Der Listener arbeitet per Client Credentials mit dem lokalen `audit-service` zusammen und sendet Events an `/api/internal/audit/events`. Beim Realm-Import sind sowohl der Event-Listener selbst als auch der Confidential Client `tenantgate-audit-listener` bereits vorbereitet.

Nach einem Login oder nach administrativen Änderungen in Keycloak lässt sich der Effekt über `/api/audit/events` im Backend prüfen.

### Build

```powershell
cd keycloak-extensions/event-listener-spi
mvn test
mvn package
```

## Keycloak Custom Authenticator

Der lokale SPI liegt unter `keycloak-extensions/custom-authenticator-spi`.

Ein Step-up wird ausgelöst, wenn `risk_level=high|critical` gesetzt ist oder wenn ein Benutzer sensible Rollen besitzt, standardmäßig `tenant_admin`.

Die zusätzliche Prüfung arbeitet mit dem Benutzerattribut `step_up_code`. Beim Demo-User `demo-admin` ist dafür der Wert `246810` hinterlegt.

### Empfohlener Prüfpfad

1. Provider-JAR nach `keycloak/providers` kopieren.
2. In Keycloak einen Browser-Flow anlegen.
3. Den Authenticator nach `Username Password Form` als `REQUIRED` einbinden.
4. Mit `demo-admin` anmelden und den Step-up-Code `246810` eingeben.

### Build

```powershell
cd keycloak-extensions/custom-authenticator-spi
mvn test
mvn package
```

## Keycloak Required Action

Der lokale SPI liegt unter `keycloak-extensions/required-action-spi`.

Die Required Action `tenantgate-profile-confirmation` greift immer dann, wenn eine Profilbestätigung noch aussteht oder Pflichtattribute fehlen. Im Demo-Import ist `demo-admin` bereits entsprechend vorkonfiguriert.

Nach erfolgreichem Abschluss werden am Benutzer folgende Werte gespeichert:

- `profile_confirmed=true`
- `profile_confirmed_at=<timestamp>`

### Empfohlener Prüfpfad

1. Provider-JAR nach `keycloak/providers` kopieren.
2. Keycloak starten.
3. Mit `demo-admin` anmelden.
4. Die Profilbestätigung im Browser abschließen.
5. Beim nächsten Login kontrollieren, dass die Required Action nicht erneut erscheint.

### Build

```powershell
cd keycloak-extensions/required-action-spi
mvn test
mvn package
```

## Service-to-Service

Für die Kommunikation vom `project-service` zum `document-service` ist ein technischer Client vorgesehen:

- Client: `tenantgate-project-service`
- Authentifizierung: Client Credentials
- Secret: `tenantgate-project-secret`

Die internen Pfade sind:

- Document-Pfad:
  - `GET /api/internal/documents/tenant/{tenantId}`
- Project-Pfad:
  - `GET /api/internal/projects/{tenantId}/documents`

Technische Tokens werden auf dieselbe Weise geprüft wie Benutzer-JWTs, also über Issuer und Signatur. Der interne Pfad akzeptiert keinen Benutzerkontext; erlaubt ist ausschließlich der Zugriff über den technischen Client.

### Empfohlener Prüfpfad

1. Realm importieren und Keycloak starten.
2. Backend starten.
3. Mit einem Token des Clients `tenantgate-project-service` den internen Project-Pfad aufrufen.
4. Prüfen, dass der Aufruf an den internen Document-Pfad weitergereicht wird und weiterhin nur tenant-scoped Daten liefert.

## Hinweis

Zum Abschluss noch einmal die wichtigsten technischen Leitplanken von Phase 1:

- Das Frontend verwendet Authorization Code Flow mit PKCE.
- Das Backend ist als OAuth2 Resource Server umgesetzt.
- Die Mandantentrennung wird serverseitig über `tenant_id` vorbereitet und durchgesetzt.
