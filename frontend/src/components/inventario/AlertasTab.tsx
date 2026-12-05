import { useEffect, useState } from 'react';
import { AlertTriangle, Clock, PackagePlus } from 'lucide-react';
import { useAuth } from '../../context/AuthContext';
import { inventarioApi } from '../../services/inventarioApi';
import type { Sucursal } from '../../types/auth';
import type { AlertaInventario, Categoria } from '../../types/inventario';
import { TableSearch } from '../common/TableSearch';
import { TableScroll } from '../common/TableScroll';
import { useTableSearch } from '../../hooks/useTableSearch';

interface Props {
  sucursales: Sucursal[];
  categorias: Categoria[];
}

const textoAlerta = (a: AlertaInventario) =>
  `${a.tipoAlerta} ${a.sucursalNombre} ${a.productoNombre} ${a.categoriaNombre}`;

export function AlertasTab({ sucursales, categorias }: Props) {
  const { usuario } = useAuth();
  const esJefeSucursal = usuario?.rol === 'JEFE_SUCURSAL';

  const [sucursalFiltro, setSucursalFiltro] = useState<string>(
    esJefeSucursal && usuario?.sucursalId ? String(usuario.sucursalId) : '',
  );
  const [categoriaFiltro, setCategoriaFiltro] = useState<string>('');
  const [diasSinMov, setDiasSinMov] = useState<number>(30);
  const [alertas, setAlertas] = useState<AlertaInventario[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const busqueda = useTableSearch(alertas, textoAlerta);

  useEffect(() => {
    const cargar = async () => {
      setLoading(true);
      setError(null);
      try {
        const suc = sucursalFiltro ? Number(sucursalFiltro) : null;
        const cat = categoriaFiltro ? Number(categoriaFiltro) : null;
        const data = await inventarioApi.listarAlertas(suc, cat, diasSinMov);
        setAlertas(data);
      } catch (err) {
        setError(err instanceof Error ? err.message : 'Error cargando alertas');
      } finally {
        setLoading(false);
      }
    };
    void cargar();
  }, [sucursalFiltro, categoriaFiltro, diasSinMov]);

  const countMinimo = alertas.filter((a) => a.tipoAlerta === 'STOCK_MINIMO').length;
  const countSobrestock = alertas.filter((a) => a.tipoAlerta === 'SOBRESTOCK').length;
  const countBajaRot = alertas.filter((a) => a.tipoAlerta === 'BAJA_ROTACION').length;

  const badgeAlerta = (tipo: AlertaInventario['tipoAlerta']) => {
    switch (tipo) {
      case 'STOCK_MINIMO':
        return <span className="rounded-full bg-rose-100 px-2.5 py-0.5 text-xs font-semibold text-rose-700">Stock Mínimo</span>;
      case 'SOBRESTOCK':
        return <span className="rounded-full bg-amber-100 px-2.5 py-0.5 text-xs font-semibold text-amber-700">Sobrestock</span>;
      case 'BAJA_ROTACION':
        return <span className="rounded-full bg-indigo-100 px-2.5 py-0.5 text-xs font-semibold text-indigo-700">Baja Rotación</span>;
    }
  };

  return (
    <div className="space-y-6">
      <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
        <div className="flex items-center gap-3 rounded-xl border border-rose-200 bg-rose-50 p-4">
          <AlertTriangle className="h-8 w-8 text-rose-600" />
          <div>
            <p className="text-xs font-medium text-rose-700">Riesgo de Agotamiento</p>
            <p className="text-2xl font-bold text-rose-900">{countMinimo}</p>
          </div>
        </div>
        <div className="flex items-center gap-3 rounded-xl border border-amber-200 bg-amber-50 p-4">
          <PackagePlus className="h-8 w-8 text-amber-600" />
          <div>
            <p className="text-xs font-medium text-amber-700">Sobrestock</p>
            <p className="text-2xl font-bold text-amber-900">{countSobrestock}</p>
          </div>
        </div>
        <div className="flex items-center gap-3 rounded-xl border border-indigo-200 bg-indigo-50 p-4">
          <Clock className="h-8 w-8 text-indigo-600" />
          <div>
            <p className="text-xs font-medium text-indigo-700">Baja Rotación (&gt;{diasSinMov}d)</p>
            <p className="text-2xl font-bold text-indigo-900">{countBajaRot}</p>
          </div>
        </div>
      </div>

      <div className="flex flex-wrap items-center gap-3">
        {!esJefeSucursal && (
          <select value={sucursalFiltro} onChange={(e) => setSucursalFiltro(e.target.value)} className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm">
            <option value="">Todas las sucursales</option>
            {sucursales.map((s) => (
              <option key={s.id} value={s.id}>{s.nombre}</option>
            ))}
          </select>
        )}
        <select value={categoriaFiltro} onChange={(e) => setCategoriaFiltro(e.target.value)} className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm">
          <option value="">Todas las categorías</option>
          {categorias.map((c) => (
            <option key={c.id} value={c.id}>{c.nombre}</option>
          ))}
        </select>
        <div className="flex items-center gap-2 text-sm text-slate-700">
          <span>Días sin venta:</span>
          <select value={diasSinMov} onChange={(e) => setDiasSinMov(Number(e.target.value))} className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm">
            <option value={15}>15 días</option>
            <option value={30}>30 días</option>
            <option value={60}>60 días</option>
            <option value={90}>90 días</option>
          </select>
        </div>
        <TableSearch
          value={busqueda.query}
          onChange={busqueda.setQuery}
          placeholder="Tipo, sucursal, producto o categoría"
          filtered={busqueda.filtered.length}
          total={busqueda.total}
          loading={loading}
          className="ml-auto"
        />
      </div>

      {error && <div className="rounded-lg border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">{error}</div>}

      <TableScroll>
        <table className="min-w-full divide-y divide-slate-200 text-sm">
          <thead className="bg-slate-50 text-left text-xs font-semibold uppercase text-slate-600">
            <tr>
              <th className="px-4 py-3">Tipo</th>
              <th className="px-4 py-3">Sucursal</th>
              <th className="px-4 py-3">Producto</th>
              <th className="px-4 py-3 text-right">Stock</th>
              <th className="px-4 py-3 text-right">Mín / Máx</th>
              <th className="px-4 py-3 text-right">Valor Inmovilizado</th>
              <th className="px-4 py-3 text-right">Días sin Venta</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100">
            {loading ? (
              <tr><td colSpan={7} className="px-4 py-8 text-center text-slate-500">Analizando alertas...</td></tr>
            ) : busqueda.filtered.length === 0 ? (
              <tr><td colSpan={7} className="px-4 py-8 text-center text-slate-500">No hay alertas activas con los filtros actuales.</td></tr>
            ) : (
              busqueda.filtered.map((a, idx) => (
                  <tr key={`${a.inventarioSucursalId}-${a.tipoAlerta}-${idx}`} className="hover:bg-slate-50">
                    <td className="px-4 py-3">{badgeAlerta(a.tipoAlerta)}</td>
                    <td className="px-4 py-3 font-medium text-slate-800">{a.sucursalNombre}</td>
                    <td className="px-4 py-3">
                      <p className="font-medium text-slate-900">{a.productoNombre}</p>
                      <p className="text-xs text-slate-500">{a.categoriaNombre}</p>
                    </td>
                    <td className="px-4 py-3 text-right font-semibold">{a.stockActual} {a.unidadMedida}</td>
                    <td className="px-4 py-3 text-right text-slate-600">{a.stockMinimo} / {a.stockMaximo}</td>
                    <td className="px-4 py-3 text-right font-medium text-slate-800">${a.valorInmovilizado.toLocaleString('es-CO')}</td>
                    <td className="px-4 py-3 text-right text-slate-600">{a.diasSinMovimiento !== null ? `${a.diasSinMovimiento} d` : '—'}</td>
                  </tr>
                ))
              )}
          </tbody>
        </table>
      </TableScroll>
    </div>
  );
}
