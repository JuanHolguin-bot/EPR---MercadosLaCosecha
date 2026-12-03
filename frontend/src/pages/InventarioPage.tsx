import { useEffect, useState } from 'react';
import { AlertTriangle, ArrowLeftRight, Boxes, Tags } from 'lucide-react';
import { AlertasTab } from '../components/inventario/AlertasTab';
import { CatalogoTab } from '../components/inventario/CatalogoTab';
import { StockTab } from '../components/inventario/StockTab';
import { TrasladosTab } from '../components/inventario/TrasladosTab';
import { inventarioApi } from '../services/inventarioApi';
import type { Sucursal } from '../types/auth';
import type { Categoria } from '../types/inventario';

type TabKey = 'stock' | 'alertas' | 'catalogo' | 'traslados';

const TABS: { key: TabKey; label: string; icon: typeof Boxes }[] = [
  { key: 'stock', label: 'Stock por Sucursal', icon: Boxes },
  { key: 'alertas', label: 'Alertas', icon: AlertTriangle },
  { key: 'catalogo', label: 'Catálogo Maestro', icon: Tags },
  { key: 'traslados', label: 'Traslados', icon: ArrowLeftRight },
];

export function InventarioPage() {
  const [activeTab, setActiveTab] = useState<TabKey>('stock');
  const [sucursales, setSucursales] = useState<Sucursal[]>([]);
  const [categorias, setCategorias] = useState<Categoria[]>([]);

  const cargarMaestros = async () => {
    const [sucData, catData] = await Promise.all([
      inventarioApi.listarSucursales(),
      inventarioApi.listarCategorias(),
    ]);
    setSucursales(sucData);
    setCategorias(catData);
  };

  useEffect(() => {
    void cargarMaestros();
  }, []);

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-slate-900">Productos, Inventario y Traslados</h1>
        <p className="text-sm text-slate-500">
          Control de stock por sucursal, catálogo maestro, ajustes inmutables, alertas y traslados.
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

      {activeTab === 'stock' && <StockTab sucursales={sucursales} categorias={categorias} />}
      {activeTab === 'alertas' && <AlertasTab sucursales={sucursales} categorias={categorias} />}
      {activeTab === 'catalogo' && (
        <CatalogoTab categorias={categorias} onCategoriasChanged={cargarMaestros} />
      )}
      {activeTab === 'traslados' && <TrasladosTab sucursales={sucursales} />}
    </div>
  );
}
