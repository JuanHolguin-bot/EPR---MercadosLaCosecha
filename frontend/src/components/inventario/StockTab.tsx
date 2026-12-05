import { useEffect, useState } from 'react';
import { History, Plus, SlidersHorizontal, Wrench } from 'lucide-react';
import { useAuth } from '../../context/AuthContext';
import { inventarioApi } from '../../services/inventarioApi';
import type { Sucursal } from '../../types/auth';
import type {
  Categoria,
  InventarioSucursal,
  MovimientoInventario,
  Producto,
} from '../../types/inventario';
import { TableSearch } from '../common/TableSearch';
import { TableScroll } from '../common/TableScroll';
import { useDebouncedValue, useTableSearch } from '../../hooks/useTableSearch';

interface Props {
  sucursales: Sucursal[];
  categorias: Categoria[];
}

const textoInventario = (inv: InventarioSucursal) =>
  `${inv.sucursalNombre} ${inv.productoNombre} ${inv.categoriaNombre} ${inv.unidadMedida}`;

export function StockTab({ sucursales, categorias }: Props) {
  const { usuario } = useAuth();
  const esJefeSucursal = usuario?.rol === 'JEFE_SUCURSAL';
  const esGerencia = usuario?.rol === 'GERENCIA';

  const [sucursalFiltro, setSucursalFiltro] = useState<string>(
    esJefeSucursal && usuario?.sucursalId ? String(usuario.sucursalId) : '',
  );
  const [categoriaFiltro, setCategoriaFiltro] = useState<string>('');
  const [inventarios, setInventarios] = useState<InventarioSucursal[]>([]);
  const [movimientos, setMovimientos] = useState<MovimientoInventario[]>([]);
  const [productos, setProductos] = useState<Producto[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [busquedaMov, setBusquedaMov] = useState('');
  const [busquedaMovDebounced] = useDebouncedValue(busquedaMov, 250);
  const busquedaInventario = useTableSearch(inventarios, textoInventario);

  // Modal configurar parámetros
  const [showParamModal, setShowParamModal] = useState(false);
  const [paramSucursalId, setParamSucursalId] = useState<string>(
    esJefeSucursal && usuario?.sucursalId ? String(usuario.sucursalId) : '',
  );
  const [paramProductoId, setParamProductoId] = useState<string>('');
  const [paramMin, setParamMin] = useState('5');
  const [paramMax, setParamMax] = useState('50');
  const [paramCosto, setParamCosto] = useState('0');
  const [paramStockInicial, setParamStockInicial] = useState('0');
  const [savingParam, setSavingParam] = useState(false);

  // Modal ajuste físico
  const [ajusteTarget, setAjusteTarget] = useState<InventarioSucursal | null>(null);
  const [ajusteTipo, setAjusteTipo] = useState<'MERMA' | 'VENCIMIENTO' | 'AJUSTE_CONTEO'>('MERMA');
  const [ajusteCantidad, setAjusteCantidad] = useState('1');
  const [ajusteMotivo, setAjusteMotivo] = useState('');
  const [savingAjuste, setSavingAjuste] = useState(false);

  const cargar = async () => {
    setLoading(true);
    setError(null);
    try {
      const suc = sucursalFiltro ? Number(sucursalFiltro) : null;
      const cat = categoriaFiltro ? Number(categoriaFiltro) : null;
      const [invData, movData, prodData] = await Promise.all([
        inventarioApi.listarInventario(suc, cat),
        inventarioApi.listarMovimientos(suc, null, busquedaMovDebounced || undefined),
        inventarioApi.listarProductos(),
      ]);
      setInventarios(invData);
      setMovimientos(movData);
      setProductos(prodData);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error cargando inventario');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void cargar();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [sucursalFiltro, categoriaFiltro, busquedaMovDebounced]);

  const abrirParamModal = (inv?: InventarioSucursal) => {
    if (inv) {
      setParamSucursalId(String(inv.sucursalId));
      setParamProductoId(String(inv.productoId));
      setParamMin(String(inv.stockMinimo));
      setParamMax(String(inv.stockMaximo));
      setParamCosto(String(inv.costoPromedio));
      setParamStockInicial(String(inv.stockActual));
    } else {
      setParamSucursalId(
        esJefeSucursal && usuario?.sucursalId
          ? String(usuario.sucursalId)
          : sucursales[0]
            ? String(sucursales[0].id)
            : '',
      );
      setParamProductoId(productos[0] ? String(productos[0].id) : '');
      setParamMin('5');
      setParamMax('50');
      setParamCosto('0');
      setParamStockInicial('0');
    }
    setShowParamModal(true);
  };

  const guardarParametros = async (e: React.FormEvent) => {
    e.preventDefault();
    setSavingParam(true);
    setError(null);
    try {
      await inventarioApi.configurarParametros({
        sucursalId: paramSucursalId ? Number(paramSucursalId) : null,
        productoId: Number(paramProductoId),
        stockMinimo: Number(paramMin),
        stockMaximo: Number(paramMax),
        costoPromedio: Number(paramCosto),
        stockActual: Number(paramStockInicial),
      });
      setShowParamModal(false);
      await cargar();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error guardando parámetros');
    } finally {
      setSavingParam(false);
    }
  };

  const guardarAjuste = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!ajusteTarget) return;
    setSavingAjuste(true);
    setError(null);
    try {
      await inventarioApi.registrarAjuste({
        inventarioSucursalId: ajusteTarget.id,
        tipoMovimiento: ajusteTipo,
        cantidad: Number(ajusteCantidad),
        motivo: ajusteMotivo,
      });
      setAjusteTarget(null);
      setAjusteMotivo('');
      await cargar();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error registrando ajuste');
    } finally {
      setSavingAjuste(false);
    }
  };

  const estadoBadge = (inv: InventarioSucursal) => {
    if (inv.stockActual <= inv.stockMinimo) {
      return <span className="rounded-full bg-rose-100 px-2.5 py-0.5 text-xs font-medium text-rose-700">Bajo mínimo</span>;
    }
    if (inv.stockMaximo > 0 && inv.stockActual > inv.stockMaximo) {
      return <span className="rounded-full bg-amber-100 px-2.5 py-0.5 text-xs font-medium text-amber-700">Sobrestock</span>;
    }
    return <span className="rounded-full bg-emerald-100 px-2.5 py-0.5 text-xs font-medium text-emerald-700">Normal</span>;
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="flex flex-wrap items-center gap-3">
          {!esJefeSucursal && (
            <select
              value={sucursalFiltro}
              onChange={(e) => setSucursalFiltro(e.target.value)}
              className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm"
            >
              <option value="">Todas las sucursales</option>
              {sucursales.map((s) => (
                <option key={s.id} value={s.id}>{s.nombre}</option>
              ))}
            </select>
          )}
          <select
            value={categoriaFiltro}
            onChange={(e) => setCategoriaFiltro(e.target.value)}
            className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm"
          >
            <option value="">Todas las categorías</option>
            {categorias.map((c) => (
              <option key={c.id} value={c.id}>{c.nombre}</option>
            ))}
          </select>
          <TableSearch
            value={busquedaInventario.query}
            onChange={busquedaInventario.setQuery}
            placeholder="Producto, sucursal o categoría"
            filtered={busquedaInventario.filtered.length}
            total={busquedaInventario.total}
            loading={loading}
          />
        </div>

        {!esGerencia && (
          <button
            onClick={() => abrirParamModal()}
            disabled={productos.length === 0}
            className="inline-flex items-center gap-2 rounded-lg bg-emerald-600 px-4 py-2 text-sm font-semibold text-white hover:bg-emerald-700 disabled:opacity-50"
          >
            <Plus className="h-4 w-4" />
            Asignar / Configurar Stock
          </button>
        )}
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
              <th className="px-4 py-3">Sucursal</th>
              <th className="px-4 py-3">Producto</th>
              <th className="px-4 py-3">Categoría</th>
              <th className="px-4 py-3 text-right">Stock Actual</th>
              <th className="px-4 py-3 text-right">Mín / Máx</th>
              <th className="px-4 py-3 text-right">Costo Prom.</th>
              <th className="px-4 py-3">Estado</th>
              {!esGerencia && <th className="px-4 py-3 text-right">Acciones</th>}
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100">
            {loading ? (
              <tr><td colSpan={8} className="px-4 py-8 text-center text-slate-500">Cargando inventario...</td></tr>
            ) : busquedaInventario.filtered.length === 0 ? (
              <tr><td colSpan={8} className="px-4 py-8 text-center text-slate-500">No hay registros de inventario para los filtros seleccionados.</td></tr>
            ) : (
              busquedaInventario.filtered.map((inv) => (
                  <tr key={inv.id} className="hover:bg-slate-50">
                    <td className="px-4 py-3 font-medium text-slate-800">{inv.sucursalNombre}</td>
                    <td className="px-4 py-3">
                      <p className="font-medium text-slate-900">{inv.productoNombre}</p>
                      <p className="text-xs text-slate-500">{inv.unidadMedida}</p>
                    </td>
                    <td className="px-4 py-3 text-slate-600">{inv.categoriaNombre}</td>
                    <td className="px-4 py-3 text-right font-semibold text-slate-900">{inv.stockActual}</td>
                    <td className="px-4 py-3 text-right text-slate-600">{inv.stockMinimo} / {inv.stockMaximo}</td>
                    <td className="px-4 py-3 text-right text-slate-700">${inv.costoPromedio.toLocaleString('es-CO')}</td>
                    <td className="px-4 py-3">{estadoBadge(inv)}</td>
                    {!esGerencia && (
                      <td className="px-4 py-3 text-right">
                        <div className="inline-flex items-center gap-2">
                          <button
                            onClick={() => abrirParamModal(inv)}
                            title="Configurar límites"
                            className="rounded p-1.5 text-slate-500 hover:bg-slate-100 hover:text-slate-800"
                          >
                            <SlidersHorizontal className="h-4 w-4" />
                          </button>
                          {esJefeSucursal && (
                            <button
                              onClick={() => {
                                setAjusteTarget(inv);
                                setAjusteTipo('MERMA');
                                setAjusteCantidad('1');
                                setAjusteMotivo('');
                              }}
                              title="Registrar ajuste físico"
                              className="inline-flex items-center gap-1 rounded bg-amber-50 px-2.5 py-1 text-xs font-medium text-amber-800 hover:bg-amber-100"
                            >
                              <Wrench className="h-3.5 w-3.5" />
                              Ajustar
                            </button>
                          )}
                        </div>
                      </td>
                    )}
                  </tr>
                ))
              )}
          </tbody>
        </table>
      </TableScroll>

      {/* Historial inmutable de movimientos */}
      <div className="rounded-xl border border-slate-200 bg-white p-4 shadow-sm">
        <div className="mb-3 flex flex-wrap items-center justify-between gap-2">
          <div className="flex items-center gap-2">
            <History className="h-4 w-4 text-slate-600" />
            <h3 className="text-sm font-semibold text-slate-800">Historial de Movimientos de Inventario (Inmutables)</h3>
          </div>
          <TableSearch
            value={busquedaMov}
            onChange={setBusquedaMov}
            placeholder="Producto, sucursal, usuario o motivo"
            loading={loading}
          />
        </div>
        <TableScroll maxHeightClassName="max-h-[26rem]" bordered={false}>
          <table className="min-w-full divide-y divide-slate-200 text-xs">
            <thead className="bg-slate-50 text-left font-semibold uppercase text-slate-500">
              <tr>
                <th className="px-3 py-2">Fecha</th>
                <th className="px-3 py-2">Sucursal</th>
                <th className="px-3 py-2">Producto</th>
                <th className="px-3 py-2">Tipo</th>
                <th className="px-3 py-2 text-right">Cant.</th>
                <th className="px-3 py-2 text-right">Ant. → Nuevo</th>
                <th className="px-3 py-2">Usuario</th>
                <th className="px-3 py-2">Motivo</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {movimientos.length === 0 ? (
                <tr><td colSpan={8} className="px-3 py-4 text-center text-slate-400">Sin movimientos recientes.</td></tr>
              ) : (
                movimientos.map((m) => (
                  <tr key={m.id}>
                    <td className="px-3 py-2 text-slate-600">{new Date(m.fechaHora).toLocaleString('es-CO')}</td>
                    <td className="px-3 py-2 text-slate-700">{m.sucursalNombre}</td>
                    <td className="px-3 py-2 font-medium text-slate-800">{m.productoNombre}</td>
                    <td className="px-3 py-2"><span className="rounded bg-slate-100 px-2 py-0.5 font-medium text-slate-700">{m.tipoMovimiento}</span></td>
                    <td className="px-3 py-2 text-right font-semibold">{m.cantidad}</td>
                    <td className="px-3 py-2 text-right text-slate-600">{m.stockAnterior} → {m.stockNuevo}</td>
                    <td className="px-3 py-2 text-slate-700">{m.usuarioNombre}</td>
                    <td className="px-3 py-2 text-slate-600">{m.motivo || '—'}</td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </TableScroll>
      </div>

      {/* Modal Configurar Parámetros */}
      {showParamModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/40 p-4">
          <form onSubmit={guardarParametros} className="w-full max-w-md space-y-4 rounded-xl bg-white p-6 shadow-xl">
            <h3 className="text-lg font-bold text-slate-900">Configurar Stock por Sucursal</h3>
            {!esJefeSucursal && (
              <div>
                <label className="block text-xs font-medium text-slate-700">Sucursal</label>
                <select
                  required
                  value={paramSucursalId}
                  onChange={(e) => setParamSucursalId(e.target.value)}
                  className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                >
                  {sucursales.map((s) => (
                    <option key={s.id} value={s.id}>{s.nombre}</option>
                  ))}
                </select>
              </div>
            )}
            <div>
              <label className="block text-xs font-medium text-slate-700">Producto</label>
              <select
                required
                value={paramProductoId}
                onChange={(e) => setParamProductoId(e.target.value)}
                className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              >
                {productos.map((p) => (
                  <option key={p.id} value={p.id}>{p.nombre} ({p.unidadMedida})</option>
                ))}
              </select>
            </div>
            <div className="grid grid-cols-2 gap-3">
              <div>
                <label className="block text-xs font-medium text-slate-700">Stock Mínimo</label>
                <input type="number" step="0.001" min="0" required value={paramMin} onChange={(e) => setParamMin(e.target.value)} className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
              </div>
              <div>
                <label className="block text-xs font-medium text-slate-700">Stock Máximo</label>
                <input type="number" step="0.001" min="0" required value={paramMax} onChange={(e) => setParamMax(e.target.value)} className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
              </div>
              <div>
                <label className="block text-xs font-medium text-slate-700">Costo Promedio</label>
                <input type="number" step="0.01" min="0" required value={paramCosto} onChange={(e) => setParamCosto(e.target.value)} className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
              </div>
              <div>
                <label className="block text-xs font-medium text-slate-700">Stock Inicial (si es nuevo)</label>
                <input type="number" step="0.001" min="0" required value={paramStockInicial} onChange={(e) => setParamStockInicial(e.target.value)} className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
              </div>
            </div>
            <div className="flex justify-end gap-2 pt-2">
              <button type="button" onClick={() => setShowParamModal(false)} className="rounded-lg border border-slate-300 px-4 py-2 text-sm">Cancelar</button>
              <button type="submit" disabled={savingParam} className="rounded-lg bg-emerald-600 px-4 py-2 text-sm font-semibold text-white hover:bg-emerald-700 disabled:opacity-50">
                {savingParam ? 'Guardando...' : 'Guardar'}
              </button>
            </div>
          </form>
        </div>
      )}

      {/* Modal Ajuste Físico */}
      {ajusteTarget && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/40 p-4">
          <form onSubmit={guardarAjuste} className="w-full max-w-md space-y-4 rounded-xl bg-white p-6 shadow-xl">
            <h3 className="text-lg font-bold text-slate-900">Ajuste Físico: {ajusteTarget.productoNombre}</h3>
            <p className="text-xs text-slate-500">Stock actual en sistema: <strong>{ajusteTarget.stockActual} {ajusteTarget.unidadMedida}</strong></p>
            <div>
              <label className="block text-xs font-medium text-slate-700">Tipo de Movimiento</label>
              <select value={ajusteTipo} onChange={(e) => setAjusteTipo(e.target.value as 'MERMA' | 'VENCIMIENTO' | 'AJUSTE_CONTEO')} className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm">
                <option value="MERMA">MERMA (Descontar)</option>
                <option value="VENCIMIENTO">VENCIMIENTO (Descontar)</option>
                <option value="AJUSTE_CONTEO">AJUSTE_CONTEO (Nuevo stock contado)</option>
              </select>
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-700">
                {ajusteTipo === 'AJUSTE_CONTEO' ? 'Nuevo Stock Contado' : 'Cantidad a Descontar'}
              </label>
              <input type="number" step="0.001" min="0" required value={ajusteCantidad} onChange={(e) => setAjusteCantidad(e.target.value)} className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-700">Motivo (obligatorio)</label>
              <input type="text" required maxLength={255} value={ajusteMotivo} onChange={(e) => setAjusteMotivo(e.target.value)} placeholder="Ej: Producto dañado en bodega" className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
            </div>
            <div className="flex justify-end gap-2 pt-2">
              <button type="button" onClick={() => setAjusteTarget(null)} className="rounded-lg border border-slate-300 px-4 py-2 text-sm">Cancelar</button>
              <button type="submit" disabled={savingAjuste} className="rounded-lg bg-amber-600 px-4 py-2 text-sm font-semibold text-white hover:bg-amber-700 disabled:opacity-50">
                {savingAjuste ? 'Registrando...' : 'Confirmar Ajuste'}
              </button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
}
