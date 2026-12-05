import { useEffect, useState } from 'react';
import { Receipt, Wallet } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { inventarioApi } from '../services/inventarioApi';
import type { Sucursal } from '../types/auth';
import { SesionesTab } from '../components/ventas/SesionesTab';
import { VentasTab } from '../components/ventas/VentasTab';

type TabKey = 'ventas' | 'sesiones';

const TABS: { key: TabKey; label: string; icon: typeof Receipt }[] = [
  { key: 'ventas', label: 'Ventas', icon: Receipt },
  { key: 'sesiones', label: 'Sesiones de Caja', icon: Wallet },
];

export function VentasPage() {
  const { usuario } = useAuth();
  const [activeTab, setActiveTab] = useState<TabKey>('ventas');
  const [sucursales, setSucursales] = useState<Sucursal[]>([]);
  const [error, setError] = useState<string | null>(null);

  const puedeElegirSucursal = usuario?.rol === 'GERENCIA';

  useEffect(() => {
    inventarioApi
      .listarSucursales()
      .then(setSucursales)
      .catch((err) => setError(err instanceof Error ? err.message : 'Error cargando sucursales'));
  }, []);

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-slate-900">Ventas y Caja</h1>
        <p className="text-sm text-slate-500">
          Consulta de facturas emitidas y cuadre de las sesiones de caja.
        </p>
      </div>

      <div className="flex flex-wrap gap-2 border-b border-slate-200 pb-2">
        {TABS.map((tab) => {
          const Icon = tab.icon;
          const active = activeTab === tab.key;
          return (
            <button
              key={tab.key}
              onClick={() => setActiveTab(tab.key)}
              className={`inline-flex items-center gap-2 rounded-lg px-4 py-2 text-sm font-medium transition ${
                active
                  ? 'bg-emerald-600 text-white shadow-sm'
                  : 'bg-white text-slate-600 hover:bg-slate-100'
              }`}
            >
              <Icon className="h-4 w-4" />
              {tab.label}
            </button>
          );
        })}
      </div>

      {error && (
        <div className="rounded-lg border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">
          {error}
        </div>
      )}

      {activeTab === 'ventas' && (
        <VentasTab sucursales={sucursales} puedeElegirSucursal={puedeElegirSucursal} />
      )}
      {activeTab === 'sesiones' && (
        <SesionesTab sucursales={sucursales} puedeElegirSucursal={puedeElegirSucursal} />
      )}
    </div>
  );
}
