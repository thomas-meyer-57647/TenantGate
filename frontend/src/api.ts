import type {
  AuditQueryResponse,
  DocumentResponse,
  ProjectResponse,
  TenantProfileResponse
} from './types'

const apiBaseUrl = import.meta.env.VITE_API_BASE_URL ?? 'http://localhost:8080'

export async function loadTenantProfile(token: string): Promise<TenantProfileResponse> {
  const response = await fetchJson(`${apiBaseUrl}/api/me`, token)
  return response as TenantProfileResponse
}

export async function loadProjects(token: string): Promise<ProjectResponse[]> {
  const response = await fetchJson(`${apiBaseUrl}/api/projects`, token)
  return response as ProjectResponse[]
}

export async function loadDocuments(token: string): Promise<DocumentResponse[]> {
  const response = await fetchJson(`${apiBaseUrl}/api/documents`, token)
  return response as DocumentResponse[]
}

export async function loadAuditEvents(token: string): Promise<AuditQueryResponse> {
  const response = await fetchJson(`${apiBaseUrl}/api/audit/events`, token)
  return response as AuditQueryResponse
}

async function fetchJson(url: string, token: string): Promise<unknown> {
  const response = await fetch(url, {
    headers: {
      Authorization: `Bearer ${token}`
    }
  })

  if (!response.ok) {
    throw new Error(`API request failed with status ${response.status}`)
  }

  return response.json() as Promise<unknown>
}
