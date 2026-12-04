import { useEffect, useState } from 'react';
import { ClipboardList, Truck } from 'lucide-react';
import { abastecimientoApi } from '../services/abastecimientoApi';
import { inventarioApi } from '../services/inventarioApi';
import type { Sucursal } from '../types/auth';
import type { Proveedor } from '../types/abastecimiento';
import { ProveedoresTab } from '../components/abastecimiento/ProveedoresTab';
import { OrdenesCompraTab } from '../components/abastecimiento/OrdenesCompraTab';

type TabKey = 'proveedores' | 'ordenes';

const TABS: { key: TabKey; label: string; icon: typeof Truck }[] = [
  { key: 'proveedores', label: 'Proveedores', icon: Truck },
  { key: 'ordenes', label: 'Órdenes de Compra', icon: ClipboardList },
];

export function AbastecimientoPage() {
  const [activeTab, setActiveTab] = useState<TabKey>('proveedores');
  const [proveedores, setProveedores] = useState<Proveedor[]>([]);
  const [sucursales, setSucursales] = useState<Sucursal[]>([]);
  const [error, setError] = useState<string | null>(null);

  const cargarMaestros = async () => {
    try {
      const [provData, sucData] = await Promise.all([
        abastecimientoApi.listarProveedores(),
        inventarioApi.listarSucursales(),
      ]);
      setProveedores(provData);
      setSucursales(sucData);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error cargando datos maestros');
    }
  };

  useEffect(() => {
    void cargarMaestros();
  }, []);

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-slate-900">Proveedores y Abastecimiento</h1>
        <p className="text-sm text-slate-500">
          Gestión de proveedores, productos por proveedor, órdenes de compra y recepción de mercancía.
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

      {activeTab === 'proveedores' && <ProveedoresTab onChanged={cargarMaestros} />}
      {activeTab === 'ordenes' && (
        <OrdenesCompraTab proveedores={proveedores} sucursales={sucursales} />
      )}
    </div>
  );
}
