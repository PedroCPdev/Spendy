import { useQueryClient } from '@tanstack/react-query'
import { useCallback, useEffect, useMemo, useState } from 'react'
import type { ReactNode } from 'react'
import { logout } from './api'
import { SESSION_EXPIRED, clearToken, getToken, saveToken } from './session'
import { AuthContext } from './useAuth'

export function AuthProvider({ children }: { children: ReactNode }) {
  const queryClient = useQueryClient()
  const [token, setToken] = useState(getToken)

  const signIn = useCallback((value: string) => {
    saveToken(value)
    setToken(value)
  }, [])

  const signOut = useCallback(() => {
    // O http lê o token antes de qualquer await, então a chamada sai com ele mesmo após o clearToken.
    // Sem rede, a saída local acontece igual; o token só expira no prazo normal.
    logout().catch(() => {})
    clearToken()
    setToken(null)
    queryClient.clear()
  }, [queryClient])

  // O http.ts avisa quando a API responde 401 (token expirado ou inválido).
  useEffect(() => {
    const onExpired = () => {
      setToken(null)
      queryClient.clear()
    }
    window.addEventListener(SESSION_EXPIRED, onExpired)
    return () => window.removeEventListener(SESSION_EXPIRED, onExpired)
  }, [queryClient])

  const value = useMemo(() => ({ token, signIn, signOut }), [token, signIn, signOut])
  return <AuthContext value={value}>{children}</AuthContext>
}
