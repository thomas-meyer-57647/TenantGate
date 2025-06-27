# TenantGate Migration Tool

Das Tool führt Legacy-Benutzer kontrolliert in ein Zielmodell über. Phase 1 ist bewusst als Dry-Run ausgelegt.

## Modi

- `mock` nutzt lokale Demo-Daten.
- `http` liest per Client-Credentials aus dem `legacy-user-service`.

## Ablauf

1. Legacy-Benutzer lesen.
2. Altrollen mit `LegacyRoleCatalog` in neue Rollen und Permissions überführen.
3. Zielmodell als `TargetUserDraft` erzeugen.
4. Jede Migration als `MigrationStep` protokollieren.
5. Ergebnis als `MigrationReport` ausgeben.

## Regeln

- Dry-Run ist der Standard.
- Unbekannte Altrollen markieren den Schritt als `MANUAL_REVIEW_REQUIRED`.
- Unvollständige Legacy-Daten führen zu einem Fehler statt zu stillen Defaults.

## Lokaler Start

```powershell
cd tools/migration-tool
mvn test
mvn package
```

Beispiel:

```powershell
cd tools/migration-tool
mvn exec:java -Dexec.mainClass=com.metho.tenantgate.migration.Main -Dexec.args="--source=mock --tenants=tenant-alpha --dryRun=true"
```
