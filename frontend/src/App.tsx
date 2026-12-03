import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { AppLayout } from './components/AppLayout';
import { ProtectedRoute } from './components/ProtectedRoute';
import { AuthProvider, useAuth } from './context/AuthContext';
import { LoginPage } from './pages/LoginPage';
import { PlaceholderPage } from './pages/PlaceholderPage';
import { UsuariosPage } from './pages/UsuariosPage';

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
                <Route
                  path="/dashboard"
                  element={<PlaceholderPage title="Dashboard Analítico y KPIs" milestone="Hito 6" />}
                />
              </Route>

              <Route element={<ProtectedRoute allowedRoles={['CAJERO']} />}>
                <Route
                  path="/pos"
                  element={<PlaceholderPage title="Punto de Venta (POS)" milestone="Hito 5" />}
                />
              </Route>

              <Route element={<ProtectedRoute allowedRoles={['JEFE_SUCURSAL', 'JEFE_COMPRAS']} />}>
                <Route
                  path="/inventario"
                  element={<PlaceholderPage title="Productos, Inventario y Traslados" milestone="Hito 3" />}
                />
              </Route>

              <Route element={<ProtectedRoute allowedRoles={['JEFE_COMPRAS', 'JEFE_SUCURSAL']} />}>
                <Route
                  path="/abastecimiento"
                  element={<PlaceholderPage title="Proveedores y Órdenes de Compra" milestone="Hito 4" />}
                />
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
