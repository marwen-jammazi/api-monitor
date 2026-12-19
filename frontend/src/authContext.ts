import { createContext, useContext } from 'react'

export interface AuthState {
  isLoggedIn: boolean
  login: (email: string, password: string) => Promise<void>
  register: (email: string, password: string) => Promise<void>
  guest: () => Promise<void>
  logout: () => void
}

export const AuthContext = createContext<AuthState | null>(null)

export function useAuth(): AuthState {
  const context = useContext(AuthContext)
  if (!context) throw new Error('useAuth must be used inside AuthProvider')
  return context

}
export interface AuthState {
  isLoggedIn: boolean
  isGuest: boolean
  login: (email: string, password: string) => Promise<void>}