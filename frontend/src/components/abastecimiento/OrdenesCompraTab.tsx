import { useEffect, useState } from 'react';
import { Ban, Eye, PackageCheck, Pencil, Plus, Search, Send, Trash2, X } from 'lucide-react';
import { useAuth } from '../../context/AuthContext';
import { abastecimientoApi } from '../../services/abastecimientoApi';
import type { Sucursal } from '../../types/auth';
import type {
  EstadoOrdenCompra,
  OrdenCompra,
  OrdenCompraResumen,
  Proveedor,
} from '../../types/abastecimiento';
import { OrdenCompraModal } from './OrdenCompraModal';
import { RecibirOrdenModal } from './RecibirOrdenModal';

interface Props {
  proveedores: Proveedor[];
  sucursales: Sucursal[];
}

const ESTADOS: EstadoOrdenCompra[] = [
  'BORRADOR',
  'ENVIADA',
  'RETRASADA',
  'RECIBIDA_PARCIAL',
  'RECIBIDA_COMPLETA',
  'CANCELADA',
];

const BADGE: Record<EstadoOrdenCompra, string> = {
  BORRADOR: 'bg-slate-100 text-slate-700',
  ENVIADA: 'bg-blue-100 text-blue-700',
  RETRASADA: 'bg-rose-100 text-rose-700',
  RECIBIDA_PARCIAL: 'bg-amber-100 text-amber-800',
  RECIBIDA_COMPLETA: 'bg-emerald-100 text-emerald-700',
  CANCELADA: 'bg-slate-200 text-slate-500',
};

export function OrdenesCompraTab({ proveedores, sucursales }: Props) {
  const { usuario } = useAuth();
  const esJefeCompras = usuario?.rol === 'JEFE_COMPRAS';
  const esJefeSucursal = usuario?.rol === 'JEFE_SUCURSAL';

  const [ordenes, setOrdenes] = useState<OrdenCompraResumen[]>([]);
  const [estadoFiltro, setEstadoFiltro] = useState<EstadoOrdenCompra | ''>('');
  const [sucursalFiltro, setSucursalFiltro] = useState('');
  const [proveedorFiltro, setProveedorFiltro] = useState('');
  const [busqueda, setBusqueda] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const [showCrear, setShowCrear] = useState(false);
  const [editarTarget, setEditarTarget] = useState<OrdenCompra | null>(null);
  const [recibirTarget, setRecibirTarget] = useState<OrdenCompra | null>(null);
  const [detalle, setDetalle] = useState<OrdenCompra | null>(null);
  const [detalleLoading, setDetalleLoading] = useState(false);

  const cargar = async () => {
    setLoading(true);
    setError(null);
    try {
      setOrdenes(
        await abastecimientoApi.listarOrdenes({
          estado: estadoFiltro,
          sucursalId: sucursalFiltro ? Number(sucursalFiltro) : null,
          proveedorId: proveedorFiltro ? Number(proveedorFiltro) : null,
          q: busqueda,
        }),
      );
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error cargando órdenes');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void cargar();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [estadoFiltro, sucursalFiltro, proveedorFiltro]);

  const buscar = (e: React.FormEvent) => {
    e.preventDefault();
    void cargar();
  };

  const ejecutar = async (fn: () => Promise<unknown>) => {
    setError(null);
    try {
      await fn();
      await cargar();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error procesando la orden');
    }
  };

  const abrirDetalle = async (id: number) => {
    setDetalleLoading(true);
    setError(null);
    try {
      setDetalle(await abastecimientoApi.obtenerOrden(id));
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error cargando detalle');
    } finally {
      setDetalleLoading(false);
    }
  };

  const abrirEditar = async (id: number) => {
    try {
      setEditarTarget(await abastecimientoApi.obtenerOrden(id));
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error cargando orden');
    }
  };

  const abrirRecibir = async (id: number) => {
    try {
      setRecibirTarget(await abastecimientoApi.obtenerOrden(id));
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error cargando orden');
    }
  };

  const eliminar = async (orden: OrdenCompraResumen) => {
    if (!window.confirm(`¿Eliminar la orden ${orden.codigoOrden}?`)) return;
    await ejecutar(() => abastecimientoApi.eliminarOrden(orden.id));
  };

  const puedeRecibir = (o: OrdenCompraResumen) =>
    esJefeSucursal &&
    usuario?.sucursalId === o.sucursalDestinoId &&
    (o.estado === 'ENVIADA' || o.estado === 'RETRASADA' || o.estado === 'RECIBIDA_PARCIAL');

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <form onSubmit={buscar} className="flex flex-wrap items-center gap-2">
          <div className="relative">
            <Search className="pointer-events-none absolute left-3 top-2.5 h-4 w-4 text-slate-400" />
            <input value={busqueda} onChange={(e) => setBusqueda(e.target.value)} placeholder="Código o proveedor" className="w-56 rounded-lg border border-slate-300 bg-white py-2 pl-9 pr-3 text-sm" />
          </div>
          <select value={estadoFiltro} onChange={(e) => setEstadoFiltro(e.target.value as EstadoOrdenCompra | '')} className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm">
            <option value="">Todos los estados</option>
            {ESTADOS.map((e) => <option key={e} value={e}>{e}</option>)}
          </select>
          {!esJefeSucursal && (
            <select value={sucursalFiltro} onChange={(e) => setSucursalFiltro(e.target.value)} className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm">
              <option value="">Todas las sucursales</option>
              {sucursales.map((s) => <option key={s.id} value={s.id}>{s.nombre}</option>)}
            </select>
          )}
          <select value={proveedorFiltro} onChange={(e) => setProveedorFiltro(e.target.value)} className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm">
            <option value="">Todos los proveedores</option>
            {proveedores.map((p) => <option key={p.id} value={p.id}>{p.razonSocial}</option>)}
          </select>
          <button type="submit" className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm font-medium text-slate-700 hover:bg-slate-100">Filtrar</button>
        </form>

        {esJefeCompras && (
          <button onClick={() => setShowCrear(true)} disabled={proveedores.length === 0} className="inline-flex items-center gap-2 rounded-lg bg-emerald-600 px-4 py-2 text-sm font-semibold text-white hover:bg-emerald-700 disabled:opacity-50">
            <Plus className="h-4 w-4" /> Nueva Orden
          </button>
        )}
      </div>

      {error && <div className="rounded-lg border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">{error}</div>}

      <div className="overflow-hidden rounded-xl border border-slate-200 bg-white shadow-sm">
        <div className="overflow-x-auto">
          <table className="min-w-full divide-y divide-slate-200 text-sm">
            <thead className="bg-slate-50 text-left text-xs font-semibold uppercase text-slate-600">
              <tr>
                <th className="px-4 py-3">Código</th>
                <th className="px-4 py-3">Proveedor</th>
                <th className="px-4 py-3">Sucursal</th>
                <th className="px-4 py-3">Entrega</th>
                <th className="px-4 py-3 text-center">Ítems</th>
                <th className="px-4 py-3 text-right">Total</th>
                <th className="px-4 py-3">Estado</th>
                <th className="px-4 py-3 text-right">Acciones</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {loading ? (
                <tr><td colSpan={8} className="px-4 py-8 text-center text-slate-500">Cargando órdenes…</td></tr>
              ) : ordenes.length === 0 ? (
                <tr><td colSpan={8} className="px-4 py-8 text-center text-slate-500">No hay órdenes para los filtros seleccionados.</td></tr>
              ) : (
                ordenes.map((o) => (
                  <tr key={o.id} className="hover:bg-slate-50">
                    <td className="px-4 py-3 font-mono text-xs font-semibold text-slate-800">{o.codigoOrden}</td>
                    <td className="px-4 py-3 text-slate-700">{o.proveedorRazonSocial}</td>
                    <td className="px-4 py-3 text-slate-700">{o.sucursalDestinoNombre}</td>
                    <td className="px-4 py-3 text-slate-600">
                      <p>{o.fechaEntregaEstimada}</p>
                      {o.fechaEntregaReal && <p className="text-xs text-emerald-700">Recibida: {new Date(o.fechaEntregaReal).toLocaleDateString('es-CO')}</p>}
                    </td>
                    <td className="px-4 py-3 text-center text-slate-600">{o.totalItems}</td>
                    <td className="px-4 py-3 text-right font-semibold text-slate-900">${o.total.toLocaleString('es-CO', { maximumFractionDigits: 2 })}</td>
                    <td className="px-4 py-3">
                      <span className={`rounded-full px-2.5 py-0.5 text-xs font-semibold ${BADGE[o.estado]}`}>{o.estado}</span>
                      {o.retrasada && o.estado !== 'RETRASADA' && (
                        <span className="ml-1 rounded-full bg-rose-50 px-2 py-0.5 text-[10px] font-semibold text-rose-600">retrasada</span>
                      )}
                    </td>
                    <td className="px-4 py-3 text-right">
                      <div className="inline-flex items-center gap-1">
                        <button onClick={() => abrirDetalle(o.id)} title="Ver detalle" className="rounded p-1.5 text-slate-500 hover:bg-slate-100 hover:text-slate-800">
                          <Eye className="h-4 w-4" />
                        </button>
                        {esJefeCompras && o.estado === 'BORRADOR' && (
                          <>
                            <button onClick={() => abrirEditar(o.id)} title="Editar" className="rounded p-1.5 text-slate-500 hover:bg-slate-100 hover:text-slate-800">
                              <Pencil className="h-4 w-4" />
                            </button>
                            <button onClick={() => ejecutar(() => abastecimientoApi.enviarOrden(o.id))} title="Enviar" className="inline-flex items-center gap-1 rounded bg-blue-50 px-2 py-1 text-xs font-medium text-blue-700 hover:bg-blue-100">
                              <Send className="h-3.5 w-3.5" /> Enviar
                            </button>
                            <button onClick={() => eliminar(o)} title="Eliminar" className="rounded p-1.5 text-rose-500 hover:bg-rose-50 hover:text-rose-700">
                              <Trash2 className="h-4 w-4" />
                            </button>
                          </>
                        )}
                        {esJefeCompras && (o.estado === 'BORRADOR' || o.estado === 'ENVIADA' || o.estado === 'RETRASADA') && (
                          <button onClick={() => ejecutar(() => abastecimientoApi.cancelarOrden(o.id))} title="Cancelar orden" className="inline-flex items-center gap-1 rounded bg-rose-50 px-2 py-1 text-xs font-medium text-rose-700 hover:bg-rose-100">
                            <Ban className="h-3.5 w-3.5" /> Cancelar
                          </button>
                        )}
                        {puedeRecibir(o) && (
                          <button onClick={() => abrirRecibir(o.id)} className="inline-flex items-center gap-1 rounded bg-emerald-600 px-2 py-1 text-xs font-semibold text-white hover:bg-emerald-700">
                            <PackageCheck className="h-3.5 w-3.5" /> Recibir
                          </button>
                        )}
                      </div>
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </div>

      {(showCrear || editarTarget) && (
        <OrdenCompraModal
          orden={editarTarget}
          proveedores={proveedores}
          sucursales={sucursales}
          sucursalPorDefecto={usuario?.sucursalId ?? null}
          onClose={() => {
            setShowCrear(false);
            setEditarTarget(null);
          }}
          onSaved={cargar}
        />
      )}

      {recibirTarget && (
        <RecibirOrdenModal
          orden={recibirTarget}
          onClose={() => setRecibirTarget(null)}
          onReceived={cargar}
        />
      )}

      {(detalle || detalleLoading) && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/40 p-4">
          <div className="max-h-[90vh] w-full max-w-2xl space-y-4 overflow-y-auto rounded-xl bg-white p-6 shadow-xl">
            <div className="flex items-start justify-between">
              <h3 className="text-lg font-bold text-slate-900">
                {detalle ? `Orden ${detalle.codigoOrden}` : 'Cargando detalle…'}
              </h3>
              <button onClick={() => setDetalle(null)} className="rounded p-1 text-slate-400 hover:bg-slate-100 hover:text-slate-700">
                <X className="h-5 w-5" />
              </button>
            </div>

            {detalle && (
              <>
                <div className="grid grid-cols-2 gap-2 text-sm text-slate-700">
                  <p><span className="text-slate-500">Proveedor:</span> {detalle.proveedorRazonSocial}</p>
                  <p><span className="text-slate-500">Sucursal:</span> {detalle.sucursalDestinoNombre}</p>
                  <p><span className="text-slate-500">Comprador:</span> {detalle.usuarioCompradorNombre}</p>
                  <p><span className="text-slate-500">Estado:</span> {detalle.estado}</p>
                  <p><span className="text-slate-500">Emisión:</span> {new Date(detalle.fechaEmision).toLocaleString('es-CO')}</p>
                  <p><span className="text-slate-500">Entrega estimada:</span> {detalle.fechaEntregaEstimada}</p>
                  {detalle.fechaEntregaReal && (
                    <p><span className="text-slate-500">Entrega real:</span> {new Date(detalle.fechaEntregaReal).toLocaleString('es-CO')}</p>
                  )}
                </div>

                <div className="overflow-hidden rounded-lg border border-slate-200">
                  <table className="min-w-full divide-y divide-slate-200 text-sm">
                    <thead className="bg-slate-50 text-left text-xs font-semibold uppercase text-slate-600">
                      <tr>
                        <th className="px-3 py-2">Producto</th>
                        <th className="px-3 py-2 text-right">Solicitado</th>
                        <th className="px-3 py-2 text-right">Recibido</th>
                        <th className="px-3 py-2 text-right">Pendiente</th>
                        <th className="px-3 py-2 text-right">Costo Unit.</th>
                        <th className="px-3 py-2 text-right">Subtotal</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-slate-100">
                      {detalle.detalles.map((d) => (
                        <tr key={d.id}>
                          <td className="px-3 py-2 font-medium text-slate-800">{d.productoNombre} <span className="text-xs text-slate-500">({d.unidadMedida})</span></td>
                          <td className="px-3 py-2 text-right">{d.cantidadSolicitada}</td>
                          <td className="px-3 py-2 text-right text-emerald-700">{d.cantidadRecibida}</td>
                          <td className="px-3 py-2 text-right text-amber-700">{d.cantidadPendiente}</td>
                          <td className="px-3 py-2 text-right">${d.costoUnitario.toLocaleString('es-CO')}</td>
                          <td className="px-3 py-2 text-right font-medium">${d.subtotal.toLocaleString('es-CO', { maximumFractionDigits: 2 })}</td>
                        </tr>
                      ))}
                    </tbody>
                    <tfoot>
                      <tr className="bg-slate-50">
                        <td colSpan={5} className="px-3 py-2 text-right text-xs font-semibold uppercase text-slate-600">Total</td>
                        <td className="px-3 py-2 text-right font-bold text-slate-900">${detalle.total.toLocaleString('es-CO', { maximumFractionDigits: 2 })}</td>
                      </tr>
                    </tfoot>
                  </table>
                </div>

                {detalle.observacionesRecepcion && (
                  <div className="rounded-lg border border-slate-200 bg-slate-50 p-3">
                    <p className="text-xs font-semibold uppercase text-slate-600">Observaciones de recepción</p>
                    <p className="mt-1 whitespace-pre-line text-sm text-slate-700">{detalle.observacionesRecepcion}</p>
                  </div>
                )}
              </>
            )}
          </div>
        </div>
      )}
    </div>
  );
}
