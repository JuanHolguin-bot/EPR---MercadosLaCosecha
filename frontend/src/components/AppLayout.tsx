import { Link, Outlet, useLocation } from 'react-router-dom';
import {
  BarChart3,
  Boxes,
  LogOut,
  Receipt,
  ShoppingCart,
  Store,
  Truck,
  Users,
} from 'lucide-react';
import { ChatbotWidget } from './ChatbotWidget';
import { useAuth } from '../context/AuthContext';
import type { RolUsuario } from '../types/auth';

interface NavItem {
  to: string;
  label: string;
  roles: RolUsuario[];
  icon: typeof Users;
}

const NAV_ITEMS: NavItem[] = [
  { to: '/dashboard', label: 'Dashboard KPIs', roles: ['GERENCIA', 'JEFE_COMPRAS'], icon: BarChart3 },
  { to: '/pos', label: 'Punto de Venta (POS)', roles: ['CAJERO'], icon: ShoppingCart },
  { to: '/ventas', label: 'Ventas y Caja', roles: ['JEFE_SUCURSAL', 'GERENCIA'], icon: Receipt },
  { to: '/inventario', label: 'Inventario y Traslados', roles: ['JEFE_SUCURSAL', 'JEFE_COMPRAS', 'GERENCIA'], icon: Boxes },
  { to: '/abastecimiento', label: 'Proveedores y Compras', roles: ['JEFE_COMPRAS', 'JEFE_SUCURSAL', 'GERENCIA'], icon: Truck },
  { to: '/usuarios', label: 'Usuarios', roles: ['GERENCIA', 'JEFE_SUCURSAL'], icon: Users },
];

const CHAT_ROLES: RolUsuario[] = ['JEFE_SUCURSAL', 'JEFE_COMPRAS', 'GERENCIA'];

export function AppLayout() {
  const { usuario, logout } = useAuth();
  const location = useLocation();

  if (!usuario) return null;

  const visibleItems = NAV_ITEMS.filter((item) => item.roles.includes(usuario.rol));

  return (
    <div className="flex min-h-screen bg-slate-50">
      <aside className="flex w-64 flex-col border-r border-slate-200 bg-white">
        <div className="flex items-center gap-3 border-b border-slate-200 px-5 py-4">
          <div className="flex h-9 w-9 items-center justify-center rounded-lg bg-emerald-600 text-white">
            <Store className="h-5 w-5" />
          </div>
          <div>
            <p className="text-sm font-bold text-slate-900">La Cosecha</p>
            <p className="text-xs text-slate-500">ERP Supermercados</p>
          </div>
        </div>

        <nav className="flex-1 space-y-1 p-3">
          {visibleItems.map((item) => {
            const Icon = item.icon;
            const active = location.pathname.startsWith(item.to);
            return (
              <Link
                key={item.to}
                to={item.to}
                className={`flex items-center gap-3 rounded-lg px-3 py-2 text-sm font-medium transition ${
                  active
                    ? 'bg-emerald-50 text-emerald-700'
                    : 'text-slate-600 hover:bg-slate-100 hover:text-slate-900'
                }`}
              >
                <Icon className="h-4 w-4" />
                {item.label}
              </Link>
            );
          })}
        </nav>

        <div className="border-t border-slate-200 p-4">
          <p className="truncate text-sm font-semibold text-slate-900">{usuario.nombre}</p>
          <p className="text-xs font-medium text-emerald-700">{usuario.rol}</p>
          <p className="text-xs text-slate-500">
            {usuario.sucursalNombre ?? 'Acceso Global (4 sedes)'}
          </p>
          <button
            onClick={logout}
            className="mt-3 flex w-full items-center justify-center gap-2 rounded-lg border border-slate-200 px-3 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-100"
          >
            <LogOut className="h-3.5 w-3.5" />
            Cerrar sesión
          </button>
        </div>
      </aside>

      <main className="flex-1 p-6">
        <Outlet />
      </main>
      {CHAT_ROLES.includes(usuario.rol) && <ChatbotWidget />}
    </div>
  );
}
