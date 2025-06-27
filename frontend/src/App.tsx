import { useEffect, useState } from 'react'
import './index.css'
import {
  canAccessAdminPortal,
  canAccessPartnerPortal,
  initializeAuth,
  keycloak,
  permissions,
  roles,
  tenantId,
  tokenClaims
} from './auth'
import {
  loadAuditEvents,
  loadDocuments,
  loadProjects,
  loadTenantProfile
} from './api'
import type {
  AuditEventResponse,
  DocumentResponse,
  ProjectResponse,
  TenantProfileResponse
} from './types'

export default function App() {
  const [ready, setReady] = useState(false)
  const [bootstrapError, setBootstrapError] = useState<string | null>(null)
  const [profile, setProfile] = useState<TenantProfileResponse | null>(null)
  const [projects, setProjects] = useState<ProjectResponse[]>([])
  const [documents, setDocuments] = useState<DocumentResponse[]>([])
  const [auditEvents, setAuditEvents] = useState<AuditEventResponse[]>([])
  const [partnerError, setPartnerError] = useState<string | null>(null)
  const [adminError, setAdminError] = useState<string | null>(null)
  const [loadingProfile, setLoadingProfile] = useState(false)
  const [loadingProjects, setLoadingProjects] = useState(false)
  const [loadingDocuments, setLoadingDocuments] = useState(false)
  const [loadingAudit, setLoadingAudit] = useState(false)

  useEffect(() => {
    let active = true

    initializeAuth()
      .then(() => {
        if (active) {
          setReady(true)
        }
      })
      .catch((cause: unknown) => {
        if (active) {
          setBootstrapError(cause instanceof Error ? cause.message : 'Login initialization failed')
        }
      })

    return () => {
      active = false
    }
  }, [])

  async function refreshProfile() {
    if (!keycloak.token) {
      return
    }
    setLoadingProfile(true)
    setPartnerError(null)

    try {
      setProfile(await loadTenantProfile(keycloak.token))
    } catch (cause) {
      setPartnerError(cause instanceof Error ? cause.message : 'Profile request failed')
    } finally {
      setLoadingProfile(false)
    }
  }

  async function refreshProjects() {
    if (!keycloak.token) {
      return
    }
    setLoadingProjects(true)
    setPartnerError(null)

    try {
      setProjects(await loadProjects(keycloak.token))
    } catch (cause) {
      setPartnerError(cause instanceof Error ? cause.message : 'Project request failed')
    } finally {
      setLoadingProjects(false)
    }
  }

  async function refreshDocuments() {
    if (!keycloak.token) {
      return
    }
    setLoadingDocuments(true)
    setPartnerError(null)

    try {
      setDocuments(await loadDocuments(keycloak.token))
    } catch (cause) {
      setPartnerError(cause instanceof Error ? cause.message : 'Document request failed')
    } finally {
      setLoadingDocuments(false)
    }
  }

  async function refreshAudit() {
    if (!keycloak.token) {
      return
    }
    setLoadingAudit(true)
    setAdminError(null)

    try {
      const response = await loadAuditEvents(keycloak.token)
      setAuditEvents(response.items)
    } catch (cause) {
      setAdminError(cause instanceof Error ? cause.message : 'Audit request failed')
    } finally {
      setLoadingAudit(false)
    }
  }

  if (!ready) {
    return (
      <main className="shell">
        <section className="panel">
          <p className="eyebrow">TenantGate</p>
          <h1>Authentifizierung wird vorbereitet</h1>
          <p>Keycloak übernimmt den Login per Authorization Code + PKCE.</p>
          {bootstrapError ? <p className="error">{bootstrapError}</p> : null}
        </section>
      </main>
    )
  }

  const claims = tokenClaims()
  const partnerPortalAllowed = canAccessPartnerPortal()
  const adminPortalAllowed = canAccessAdminPortal()

  return (
    <main className="shell">
      <section className="hero">
        <p className="eyebrow">TenantGate Phase 1</p>
        <h1>Admin-Portal und Partner-Funktionen getrennt</h1>
        <p>
          Der aktuelle Token zeigt den Mandantenkontext, die Rollen und die Claims, die
          serverseitig ausgewertet werden. Die Audit-Ansicht ist auf berechtigte Admin-Rollen
          begrenzt.
        </p>

        <div className="status-row">
          <span className="status-chip">Partner: {partnerPortalAllowed ? 'sichtbar' : 'gesperrt'}</span>
          <span className="status-chip">Admin: {adminPortalAllowed ? 'sichtbar' : 'gesperrt'}</span>
          <span className="status-chip">tenant_id: {tenantId() ?? '-'}</span>
        </div>
      </section>

      <section className="grid">
        <article className="card">
          <h2>Token-Kontext</h2>
          <dl>
            <div>
              <dt>Benutzer</dt>
              <dd>{claims?.preferred_username ?? keycloak.subject ?? '-'}</dd>
            </div>
            <div>
              <dt>Rollen</dt>
              <dd>{roles().join(', ') || '-'}</dd>
            </div>
            <div>
              <dt>Permissions</dt>
              <dd>{permissions().join(', ') || '-'}</dd>
            </div>
            <div>
              <dt>Department</dt>
              <dd>{claims?.department ?? '-'}</dd>
            </div>
            <div>
              <dt>Risk Level</dt>
              <dd>{claims?.risk_level ?? '-'}</dd>
            </div>
          </dl>
          <div className="actions">
            <button type="button" className="secondary" onClick={() => keycloak.logout()}>
              Logout
            </button>
          </div>
        </article>

        <article className="card">
          <h2>Partner-Portal</h2>
          {partnerPortalAllowed ? (
            <>
              <p className="muted">
                Sichtbar für `viewer`, `editor` und `tenant_admin`. Serverseitig bleiben alle
                Daten im eigenen Mandanten. `viewer` ist read-only, `editor` darf im Kern
                fachlich schreiben, `tenant_admin` sieht zusätzlich Verwaltungsfunktionen.
              </p>
              <div className="actions">
                <button type="button" onClick={refreshProfile} disabled={loadingProfile}>
                  {loadingProfile ? 'Lade Profil...' : 'Profil laden'}
                </button>
                <button type="button" onClick={refreshProjects} disabled={loadingProjects}>
                  {loadingProjects ? 'Lade Projekte...' : 'Projekte laden'}
                </button>
                <button type="button" onClick={refreshDocuments} disabled={loadingDocuments}>
                  {loadingDocuments ? 'Lade Dokumente...' : 'Dokumente laden'}
                </button>
              </div>

              {profile ? (
                <section className="result-block">
                  <h3>Profil</h3>
                  <pre>{JSON.stringify(profile, null, 2)}</pre>
                </section>
              ) : null}

              {projects.length > 0 ? (
                <section className="result-block">
                  <h3>Projekte</h3>
                  <div className="stack">
                    {projects.map((project) => (
                      <article key={project.id} className="list-card">
                        <strong>{project.name}</strong>
                        <p>{project.description ?? 'Keine Beschreibung'}</p>
                        <small>
                          tenant_id: {project.tenantId} | Mitglieder: {project.members.join(', ') || '-'}
                        </small>
                      </article>
                    ))}
                  </div>
                </section>
              ) : null}

              {documents.length > 0 ? (
                <section className="result-block">
                  <h3>Dokumente</h3>
                  <div className="stack">
                    {documents.map((document) => (
                      <article key={document.id} className="list-card">
                        <strong>{document.title}</strong>
                        <p>{document.content}</p>
                        <small>
                          tenant_id: {document.tenantId} | published: {document.published ? 'ja' : 'nein'}
                        </small>
                      </article>
                    ))}
                  </div>
                </section>
              ) : null}

              {partnerError ? <p className="error">{partnerError}</p> : null}
            </>
          ) : (
            <div className="blocked-state">
              <h3>Zugriff eingeschränkt</h3>
              <p>Für diesen Benutzer ist das Partner-Portal nicht freigeschaltet.</p>
            </div>
          )}
        </article>

        <article className="card admin-card">
          <h2>Admin-Portal</h2>
          {adminPortalAllowed ? (
            <>
              <p className="muted">
                Nur berechtigte Admin-Rollen sehen hier Verwaltung und Auditdaten. Der Zugriff
                wird zusätzlich serverseitig über `/api/audit/events` geprüft.
              </p>
              <div className="actions">
                <button type="button" onClick={refreshAudit} disabled={loadingAudit}>
                  {loadingAudit ? 'Lade Audit...' : 'Audit-Ansicht laden'}
                </button>
              </div>

              {auditEvents.length > 0 ? (
                <section className="result-block">
                  <h3>Audit-Events</h3>
                  <div className="stack">
                    {auditEvents.map((event) => (
                      <article key={event.id} className="list-card">
                        <strong>{event.eventType}</strong>
                        <p>
                          {event.source} | {event.timestamp}
                        </p>
                        <small>
                          tenant_id: {event.tenantId} | actor: {event.actorType}:{event.actorId}
                        </small>
                        {event.targetType || event.targetId ? (
                          <small>
                            target: {event.targetType ?? '-'}:{event.targetId ?? '-'}
                          </small>
                        ) : null}
                      </article>
                    ))}
                  </div>
                </section>
              ) : null}

              {adminError ? <p className="error">{adminError}</p> : null}
            </>
          ) : (
            <div className="blocked-state">
              <h3>Admin-Bereich gesperrt</h3>
              <p>Audit- und Verwaltungsfunktionen sind nur für autorisierte Admin-Rollen sichtbar.</p>
            </div>
          )}
        </article>
      </section>
    </main>
  )
}
