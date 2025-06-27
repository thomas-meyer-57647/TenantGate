import Keycloak from 'keycloak-js'
import type { TenantGateTokenParsed } from './types'

const keycloakUrl = import.meta.env.VITE_KEYCLOAK_URL ?? 'http://localhost:8180'
const keycloakRealm = import.meta.env.VITE_KEYCLOAK_REALM ?? 'tenantgate'
const keycloakClientId = import.meta.env.VITE_KEYCLOAK_CLIENT_ID ?? 'tenantgate-frontend'

export const keycloak = new Keycloak({
  url: keycloakUrl,
  realm: keycloakRealm,
  clientId: keycloakClientId
})

export async function initializeAuth(): Promise<boolean> {
  return keycloak.init({
    onLoad: 'login-required',
    pkceMethod: 'S256',
    checkLoginIframe: false
  })
}

export function tokenClaims(): TenantGateTokenParsed | undefined {
  return keycloak.tokenParsed as TenantGateTokenParsed | undefined
}

export function tenantId(): string | undefined {
  return tokenClaims()?.tenant_id
}

export function roles(): string[] {
  return tokenClaims()?.realm_access?.roles ?? []
}

export function permissions(): string[] {
  const claim = tokenClaims()?.permissions
  if (Array.isArray(claim)) {
    return claim
  }
  if (typeof claim === 'string') {
    return claim.split(',').map((value) => value.trim()).filter(Boolean)
  }
  return []
}

export function hasRole(role: string): boolean {
  return roles().includes(role)
}

export function canAccessPartnerPortal(): boolean {
  return ['viewer', 'editor', 'tenant_admin'].some((role) => hasRole(role)) ||
    permissions().some((permission) => ['tenant:read', 'tenant:write', 'tenant:admin'].includes(permission))
}

export function canAccessAdminPortal(): boolean {
  return hasRole('tenant_admin') || hasRole('audit_admin') || permissions().includes('audit:read')
}

export function canReadAudit(): boolean {
  return canAccessAdminPortal()
}
