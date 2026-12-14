import { useEffect, useMemo, useState, type ReactNode } from 'react'
import { api, AUTH_EXPIRED, getToken, setToken } from './api'
import { AuthContext, type AuthState } from './authContext'
import type { TokenResponse } from './types'

export function AuthProvider({ children }: { children: ReactNode }) {
  const [token, setTokenState] = useState<string | null>(getToken)

  useEffect(() => {
    const onExpired = () => {
      setToken(null)
      setTokenState(null)
    }
    window.addEventListener(AUTH_EXPIRED, onExpired)
    return () => window.removeEventListener(AUTH_EXPIRED, onExpired)
  }, [])

  const value = useMemo<AuthState>(() => {
    const accept = (response: TokenResponse) => {
      setToken(response.token)
      setTokenState(response.token)
    }
    return {
      isLoggedIn: token !== null,
      login: async (email, password) =>
        accept(await api<TokenResponse>('/api/auth/login', { method: 'POST', body: { email, password } })),
      register: async (email, password) =>
        accept(await api<TokenResponse>('/api/auth/register', { method: 'POST', body: { email, password } })),
      guest: async () => accept(await api<TokenResponse>('/api/auth/guest', { method: 'POST' })),
      logout: () => {
        setToken(null)
        setTokenState(null)
      },
    }
  }, [token])

  return <AuthContext value={value}>{children}</AuthContext>
}