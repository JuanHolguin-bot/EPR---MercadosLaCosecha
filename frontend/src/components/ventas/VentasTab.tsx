import { useEffect, useState } from 'react';
import { Eye, RefreshCw } from 'lucide-react';
import { ventasApi } from '../../services/ventasApi';
import type { Sucursal } from '../../types/auth';
import type { VentaResumen } from '../../types/ventas';
import { TableSearch } from '../common/TableSearch';
import { TableScroll } from '../common/TableScroll';
import { useDebouncedValue } from '../../hooks/useTableSearch';
import { VentaDetalleModal } from './VentaDetalleModal';

interface Props {
  sucursales: Sucursal[];
  puedeElegirSucursal: boolean;
}

const money = (value: number) =>
  value.toLocaleString('es-CO', { style: 'currency', currency: 'COP', minimumFractionDigits: 0 });

export function VentasTab({ sucursales, puedeElegirSucursal }: Props) {
  const [sucursalId, setSucursalId] = useState('');
  const [desde, setDesde] = useState('');
  const [hasta, setHasta] = useState('');
  const [busqueda, setBusqueda] = useState('');
  const [busquedaDebounced] = useDebouncedValue(busqueda, 250);
  const [ventas, setVentas] = useState<VentaResumen[]>([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [detalleId, setDetalleId] = useState<number | null>(null);

  const cargar = async () => {
    setLoading(true);
    setError(null);
    try {
      const data = await ventasApi.listarVentas(
        sucursalId ? Number(sucursalId) : null,
        desde || undefined,
        hasta || undefined,
        busquedaDebounced || undefined,
      );
      setVentas(data);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error cargando ventas');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void cargar();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [busquedaDebounced]);

  const totalPeriodo = ventas.reduce((acc, v) => acc + v.total, 0);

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
          placeholder="Factura, cliente o cajero"
          loading={loading}
          className="min-w-[16rem] flex-1"
        />
        <div className="ml-auto rounded-lg bg-slate-100 px-4 py-2 text-sm">
          <span className="text-slate-500">Total listado: </span>
          <span className="font-bold text-slate-900">{money(totalPeriodo)}</span>
        </div>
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
                <th className="px-4 py-3">Factura</th>
                <th className="px-4 py-3">Fecha</th>
                <th className="px-4 py-3">Sucursal</th>
                <th className="px-4 py-3">Caja / Cajero</th>
                <th className="px-4 py-3">Cliente</th>
                <th className="px-4 py-3">Pago</th>
                <th className="px-4 py-3 text-right">Total</th>
                <th className="px-4 py-3 text-right">Ver</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {loading ? (
                <tr><td colSpan={8} className="px-4 py-8 text-center text-slate-500">Cargando ventas…</td></tr>
              ) : ventas.length === 0 ? (
                <tr><td colSpan={8} className="px-4 py-8 text-center text-slate-500">No hay ventas para los filtros seleccionados.</td></tr>
              ) : (
                ventas.map((v) => (
                  <tr key={v.id} className="hover:bg-slate-50">
                    <td className="px-4 py-3 font-medium text-slate-900">{v.numeroFactura}</td>
                    <td className="px-4 py-3 text-slate-600">{new Date(v.fechaHora).toLocaleString('es-CO')}</td>
                    <td className="px-4 py-3 text-slate-600">{v.sucursalNombre}</td>
                    <td className="px-4 py-3 text-slate-600">{v.numeroCaja} · {v.cajeroNombre}</td>
                    <td className="px-4 py-3 text-slate-600">{v.clienteNombre ?? 'Consumidor final'}</td>
                    <td className="px-4 py-3 text-slate-600">{v.metodoPago ?? '—'}</td>
                    <td className="px-4 py-3 text-right font-semibold text-slate-900">{money(v.total)}</td>
                    <td className="px-4 py-3 text-right">
                      <button
                        type="button"
                        onClick={() => setDetalleId(v.id)}
                        className="inline-flex items-center gap-1 rounded-lg border border-slate-300 px-2.5 py-1 text-xs font-medium text-slate-700 hover:bg-slate-50"
                      >
                        <Eye className="h-3.5 w-3.5" /> Detalle
                      </button>
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
      </TableScroll>

      {detalleId !== null && (
        <VentaDetalleModal ventaId={detalleId} onClose={() => setDetalleId(null)} />
      )}
    </div>
  );
}
