import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { AppLayout } from './components/AppLayout';
import { ProtectedRoute } from './components/ProtectedRoute';
import { AuthProvider, useAuth } from './context/AuthContext';
import { LoginPage } from './pages/LoginPage';
import { InventarioPage } from './pages/InventarioPage';
import { AbastecimientoPage } from './pages/AbastecimientoPage';
import { DashboardPage } from './pages/DashboardPage';
import { UsuariosPage } from './pages/UsuariosPage';
import { PosPage } from './pages/PosPage';
import { VentasPage } from './pages/VentasPage';

function HomeRedirect() {
  const { usuario } = useAuth();
  if (!usuario) return <Navigate to="/login" replace />;

  switch (usuario.rol) {
    case 'CAJERO':
      return <Navigate to="/pos" replace />;
    case 'JEFE_SUCURSAL':
      return <Navigate to="/inventario" replace />;
    case 'JEFE_COMPRAS':
    case 'GERENCIA':
      return <Navigate to="/dashboard" replace />;
  }
}

export default function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <Routes>
          <Route path="/login" element={<LoginPage />} />

          <Route element={<ProtectedRoute />}>
            <Route element={<AppLayout />}>
              <Route path="/" element={<HomeRedirect />} />

              <Route element={<ProtectedRoute allowedRoles={['GERENCIA', 'JEFE_COMPRAS']} />}>
                <Route path="/dashboard" element={<DashboardPage />} />
              </Route>

              <Route element={<ProtectedRoute allowedRoles={['CAJERO']} />}>
                <Route path="/pos" element={<PosPage />} />
              </Route>

              <Route element={<ProtectedRoute allowedRoles={['JEFE_SUCURSAL', 'GERENCIA']} />}>
                <Route path="/ventas" element={<VentasPage />} />
              </Route>

              <Route element={<ProtectedRoute allowedRoles={['JEFE_SUCURSAL', 'JEFE_COMPRAS', 'GERENCIA']} />}>
                <Route path="/inventario" element={<InventarioPage />} />
              </Route>

              <Route element={<ProtectedRoute allowedRoles={['JEFE_COMPRAS', 'JEFE_SUCURSAL', 'GERENCIA']} />}>
                <Route path="/abastecimiento" element={<AbastecimientoPage />} />
              </Route>

              <Route element={<ProtectedRoute allowedRoles={['GERENCIA', 'JEFE_SUCURSAL']} />}>
                <Route path="/usuarios" element={<UsuariosPage />} />
              </Route>
            </Route>
          </Route>

          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </BrowserRouter>
    </AuthProvider>
  );
}
