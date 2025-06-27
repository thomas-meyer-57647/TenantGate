import type { KeycloakTokenParsed } from 'keycloak-js'

export interface TenantGateTokenParsed extends KeycloakTokenParsed {
  tenant_id?: string
  department?: string
  risk_level?: string
  permissions?: string[] | string
  realm_access?: {
    roles: string[]
  }
}

export interface TenantProfileResponse {
  subject: string
  username?: string | null
  tenantId: string
  roles: string[]
  permissions: string[]
  department?: string | null
  riskLevel?: string | null
}

export interface ProjectResponse {
  id: number
  tenantId: string
  name: string
  description?: string | null
  members: string[]
}

export interface DocumentResponse {
  id: number
  tenantId: string
  title: string
  content: string
  published: boolean
  sharedWith: string[]
  permissions: string[]
}

export interface AuditEventResponse {
  id: number
  revision: number
  timestamp: string
  eventType: string
  source: string
  tenantId: string
  actorType: string
  actorId: string
  clientId?: string | null
  targetType?: string | null
  targetId?: string | null
  details: Record<string, string | null>
}

export interface AuditQueryResponse {
  items: AuditEventResponse[]
}
