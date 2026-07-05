import type { ReactNode } from 'react'
import { Navigate, Route, Routes } from 'react-router-dom'
import { AuthProvider, useAuth } from './auth/AuthContext'
import { DashboardPage } from './pages/DashboardPage'
import { LoginPage } from './pages/LoginPage'
import { ManualEntryPage } from './pages/ManualEntryPage'
import { ReviewPage } from './pages/ReviewPage'
import { UnitFormPage } from './pages/UnitFormPage'
import { UnitsPage } from './pages/UnitsPage'

function RequireAuth({ children }: { children: ReactNode }) {
  const { isLoggedIn } = useAuth()
  if (!isLoggedIn) return <Navigate to="/login" replace />
  return <>{children}</>
}

function AppRoutes() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />
      <Route path="/" element={<RequireAuth><DashboardPage /></RequireAuth>} />
      <Route path="/units" element={<RequireAuth><UnitsPage /></RequireAuth>} />
      <Route path="/units/:id" element={<RequireAuth><UnitFormPage /></RequireAuth>} />
      <Route path="/review" element={<RequireAuth><ReviewPage /></RequireAuth>} />
      <Route path="/manual-entry" element={<RequireAuth><ManualEntryPage /></RequireAuth>} />
    </Routes>
  )
}

export function App() {
  return (
    <AuthProvider>
      <AppRoutes />
    </AuthProvider>
  )
}
