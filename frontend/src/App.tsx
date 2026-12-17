import { Navigate, Route, Routes } from 'react-router'
import type { ReactNode } from 'react'
import { AuthPage } from './features/auth/AuthPage'
import { useAuth } from './features/auth/useAuth'
import { Dashboard } from './features/finance/Dashboard'

function Protected({ children }: { children: ReactNode }) {
  const { token } = useAuth()
  return token ? children : <Navigate to="/login" replace />
}

function GuestOnly({ children }: { children: ReactNode }) {
  const { token } = useAuth()
  return token ? <Navigate to="/" replace /> : children
}

export function App() {
  return (
    <Routes>
      <Route
        path="/"
        element={
          <Protected>
            <Dashboard />
          </Protected>
        }
      />
      <Route
        path="/login"
        element={
          <GuestOnly>
            <AuthPage mode="login" />
          </GuestOnly>
        }
      />
      <Route
        path="/cadastro"
        element={
          <GuestOnly>
            <AuthPage mode="register" />
          </GuestOnly>
        }
      />
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  )
}
