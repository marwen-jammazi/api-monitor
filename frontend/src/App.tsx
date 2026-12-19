import { lazy, Suspense, type ReactElement } from 'react'
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom'
import { AuthProvider } from './AuthProvider'
import { useAuth } from './authContext'
import Dashboard from './pages/Dashboard'
import Login from './pages/Login'

// the chart library is large, so this page is only downloaded when someone opens a monitor
const MonitorDetail = lazy(() => import('./pages/MonitorDetail'))

function RequireAuth({ children }: { children: ReactElement }) {
  const { isLoggedIn } = useAuth()
  return isLoggedIn ? children : <Navigate to="/login" replace />
}

export default function App() {
  return (
    <BrowserRouter>
      <AuthProvider>
        <Routes>
          <Route path="/login" element={<Login />} />
          <Route path="/" element={<RequireAuth><Dashboard /></RequireAuth>} />
          <Route path="/monitors/:id" element={<RequireAuth><Suspense fallback={<p className="muted">Loading…</p>}><MonitorDetail /></Suspense></RequireAuth>} />
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </AuthProvider>
    </BrowserRouter>
  )
}