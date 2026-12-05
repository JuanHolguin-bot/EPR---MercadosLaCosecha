import { useEffect, useState } from 'react';
import { RefreshCw } from 'lucide-react';
import { ventasApi } from '../../services/ventasApi';
import type { Sucursal } from '../../types/auth';
import type { SesionCaja } from '../../types/ventas';
import { TableSearch } from '../common/TableSearch';
import { TableScroll } from '../common/TableScroll';
import { useDebouncedValue } from '../../hooks/useTableSearch';

interface Props {
  sucursales: Sucursal[];
  puedeElegirSucursal: boolean;
}

const money = (value: number | null) =>
  value === null || value === undefined
    ? '—'
    : value.toLocaleString('es-CO', { style: 'currency', currency: 'COP', minimumFractionDigits: 0 });

export function SesionesTab({ sucursales, puedeElegirSucursal }: Props) {
  const [sucursalId, setSucursalId] = useState('');
  const [desde, setDesde] = useState('');
  const [hasta, setHasta] = useState('');
  const [busqueda, setBusqueda] = useState('');
  const [busquedaDebounced] = useDebouncedValue(busqueda, 250);
  const [sesiones, setSesiones] = useState<SesionCaja[]>([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const cargar = async () => {
    setLoading(true);
    setError(null);
    try {
      const data = await ventasApi.listarSesiones(
        sucursalId ? Number(sucursalId) : null,
        desde || undefined,
        hasta || undefined,
        busquedaDebounced || undefined,
      );
      setSesiones(data);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error cargando sesiones');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void cargar();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [busquedaDebounced]);

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-end gap-3">
        {puedeElegirSucursal && (
          <div>
            <label className="block text-xs font-medium text-slate-700">Sucursal</label>
            <select
              value={sucursalId}
              onChange={(e) => setSucursalId(e.target.value)}
              className="mt-1 rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm"
            >
              <option value="">Todas</option>
              {sucursales.map((s) => (
                <option key={s.id} value={s.id}>{s.nombre}</option>
              ))}
            </select>
          </div>
        )}
        <div>
          <label className="block text-xs font-medium text-slate-700">Desde</label>
          <input
            type="date"
            value={desde}
            onChange={(e) => setDesde(e.target.value)}
            className="mt-1 rounded-lg border border-slate-300 px-3 py-2 text-sm"
          />
        </div>
        <div>
          <label className="block text-xs font-medium text-slate-700">Hasta</label>
          <input
            type="date"
            value={hasta}
            onChange={(e) => setHasta(e.target.value)}
            className="mt-1 rounded-lg border border-slate-300 px-3 py-2 text-sm"
          />
        </div>
        <button
          type="button"
          onClick={() => void cargar()}
          className="inline-flex items-center gap-2 rounded-lg bg-emerald-600 px-4 py-2 text-sm font-semibold text-white hover:bg-emerald-700"
        >
          <RefreshCw className="h-4 w-4" /> Filtrar
        </button>
        <TableSearch
          value={busqueda}
          onChange={setBusqueda}
          placeholder="Caja, sucursal o cajero"
          loading={loading}
          className="min-w-[16rem] flex-1"
        />
      </div>

      {error && (
        <div className="rounded-lg border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">
          {error}
        </div>
      )}

      <TableScroll>
        <table className="min-w-full divide-y divide-slate-200 text-sm">
            <thead className="bg-slate-50 text-left text-xs font-semibold uppercase text-slate-600">
              <tr>
                <th className="px-4 py-3">Caja</th>
                <th className="px-4 py-3">Sucursal</th>
                <th className="px-4 py-3">Cajero</th>
                <th className="px-4 py-3">Apertura</th>
                <th className="px-4 py-3">Cierre</th>
                <th className="px-4 py-3 text-right">Ventas</th>
                <th className="px-4 py-3 text-right">Total</th>
                <th className="px-4 py-3 text-right">Efectivo</th>
                <th className="px-4 py-3 text-right">Digital</th>
                <th className="px-4 py-3 text-right">Diferencia</th>
                <th className="px-4 py-3">Estado</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {loading ? (
                <tr><td colSpan={11} className="px-4 py-8 text-center text-slate-500">Cargando sesiones…</td></tr>
              ) : sesiones.length === 0 ? (
                <tr><td colSpan={11} className="px-4 py-8 text-center text-slate-500">No hay sesiones de caja para los filtros seleccionados.</td></tr>
              ) : (
                sesiones.map((s) => (
                  <tr key={s.id} className="hover:bg-slate-50">
                    <td className="px-4 py-3 font-medium text-slate-900">{s.numeroCaja}</td>
                    <td className="px-4 py-3 text-slate-600">{s.sucursalNombre}</td>
                    <td className="px-4 py-3 text-slate-600">{s.cajeroNombre}</td>
                    <td className="px-4 py-3 text-slate-600">{new Date(s.fechaApertura).toLocaleString('es-CO')}</td>
                    <td className="px-4 py-3 text-slate-600">
                      {s.fechaCierre ? new Date(s.fechaCierre).toLocaleString('es-CO') : '—'}
                    </td>
                    <td className="px-4 py-3 text-right text-slate-600">{s.cantidadVentas}</td>
                    <td className="px-4 py-3 text-right font-semibold text-slate-900">{money(s.totalVentas)}</td>
                    <td className="px-4 py-3 text-right text-slate-600">{money(s.efectivoSistema)}</td>
                    <td className="px-4 py-3 text-right text-slate-600">{money(s.digitalSistema)}</td>
                    <td className={`px-4 py-3 text-right font-semibold ${
                      s.diferencia === null ? 'text-slate-400' : s.diferencia === 0 ? 'text-emerald-700' : 'text-rose-700'
                    }`}>
                      {money(s.diferencia)}
                    </td>
                    <td className="px-4 py-3">
                      <span className={`rounded-full px-2.5 py-0.5 text-xs font-medium ${
                        s.estado === 'ABIERTA'
                          ? 'bg-emerald-100 text-emerald-700'
                          : 'bg-slate-100 text-slate-600'
                      }`}>
                        {s.estado}
                      </span>
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
      </TableScroll>
    </div>
  );
}
