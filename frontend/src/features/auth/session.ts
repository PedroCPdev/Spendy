const KEY = 'gastos.token'
export const SESSION_EXPIRED = 'gastos:session-expired'

export function getToken(): string | null {
  return localStorage.getItem(KEY)
}

export function saveToken(token: string): void {
  localStorage.setItem(KEY, token)
}

export function clearToken(): void {
  localStorage.removeItem(KEY)
}
