import { useEffect, useState } from 'react';
import { Check, PackageCheck, Plus, Send, X } from 'lucide-react';
import { useAuth } from '../../context/AuthContext';
import { inventarioApi } from '../../services/inventarioApi';
import type { Sucursal } from '../../types/auth';
import type { EstadoTraslado, Producto, TrasladoSucursal } from '../../types/inventario';

interface Props {
  sucursales: Sucursal[];
}

export function TrasladosTab({ sucursales }: Props) {
  const { usuario } = useAuth();
  const esJefeSucursal = usuario?.rol === 'JEFE_SUCURSAL';
  const esJefeCompras = usuario?.rol === 'JEFE_COMPRAS';

  const [estadoFiltro, setEstadoFiltro] = useState<EstadoTraslado | ''>('');
  const [traslados, setTraslados] = useState<TrasladoSucursal[]>([]);
  const [productos, setProductos] = useState<Producto[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  // Modal solicitar traslado
  const [showSolicitar, setShowSolicitar] = useState(false);
  const [origenId, setOrigenId] = useState('');
  const [productoId, setProductoId] = useState('');
  const [cantidadSol, setCantidadSol] = useState('1');

  // Modal recibir traslado
  const [recibirTarget, setRecibirTarget] = useState<TrasladoSucursal | null>(null);
  const [cantidadesRecibidas, setCantidadesRecibidas] = useState<Record<number, string>>({});

  const cargar = async () => {
    setLoading(true);
    setError(null);
    try {
      const [tData, pData] = await Promise.all([
        inventarioApi.listarTraslados(estadoFiltro),
        inventarioApi.listarProductos(),
      ]);
      setTraslados(tData);
      setProductos(pData);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error cargando traslados');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void cargar();
  }, [estadoFiltro]);

  const abrirSolicitar = () => {
    const otras = sucursales.filter((s) => s.id !== usuario?.sucursalId);
    setOrigenId(otras[0] ? String(otras[0].id) : '');
    setProductoId(productos[0] ? String(productos[0].id) : '');
    setCantidadSol('1');
    setShowSolicitar(true);
  };

  const enviarSolicitud = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    try {
      await inventarioApi.solicitarTraslado({
        sucursalOrigenId: Number(origenId),
        detalles: [{ productoId: Number(productoId), cantidadSolicitada: Number(cantidadSol) }],
      });
      setShowSolicitar(false);
      await cargar();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error solicitando traslado');
    }
  };

  const ejecutarAccion = async (fn: () => Promise<unknown>) => {
    setError(null);
    try {
      await fn();
      await cargar();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error procesando traslado');
    }
  };

  const abrirRecibir = (t: TrasladoSucursal) => {
    const init: Record<number, string> = {};
    t.detalles.forEach((d) => {
      init[d.id] = String(d.cantidadSolicitada);
    });
    setCantidadesRecibidas(init);
    setRecibirTarget(t);
  };

  const confirmarRecepcion = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!recibirTarget) return;
    setError(null);
    try {
      await inventarioApi.recibirTraslado(recibirTarget.id, {
        detalles: recibirTarget.detalles.map((d) => ({
          detalleId: d.id,
          cantidadRecibida: Number(cantidadesRecibidas[d.id] ?? 0),
        })),
      });
      setRecibirTarget(null);
      await cargar();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error confirmando recepción');
    }
  };

  const badgeEstado = (estado: EstadoTraslado) => {
    const map: Record<EstadoTraslado, string> = {
      SOLICITADO: 'bg-slate-100 text-slate-700',
      AUTORIZADO: 'bg-blue-100 text-blue-700',
      EN_TRANSITO: 'bg-amber-100 text-amber-800',
      RECIBIDO: 'bg-emerald-100 text-emerald-700',
      RECHAZADO: 'bg-rose-100 text-rose-700',
    };
    return <span className={`rounded-full px-2.5 py-0.5 text-xs font-semibold ${map[estado]}`}>{estado}</span>;
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <select value={estadoFiltro} onChange={(e) => setEstadoFiltro(e.target.value as EstadoTraslado | '')} className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm">
          <option value="">Todos los estados</option>
          <option value="SOLICITADO">SOLICITADO</option>
          <option value="AUTORIZADO">AUTORIZADO</option>
          <option value="EN_TRANSITO">EN_TRANSITO</option>
          <option value="RECIBIDO">RECIBIDO</option>
          <option value="RECHAZADO">RECHAZADO</option>
        </select>

        {esJefeSucursal && (
          <button onClick={abrirSolicitar} disabled={productos.length === 0} className="inline-flex items-center gap-2 rounded-lg bg-emerald-600 px-4 py-2 text-sm font-semibold text-white hover:bg-emerald-700 disabled:opacity-50">
            <Plus className="h-4 w-4" /> Solicitar Traslado
          </button>
        )}
      </div>

      {error && <div className="rounded-lg border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">{error}</div>}

      <div className="space-y-3">
        {loading ? (
          <div className="rounded-xl border border-slate-200 bg-white p-8 text-center text-sm text-slate-500">Cargando traslados...</div>
        ) : traslados.length === 0 ? (
          <div className="rounded-xl border border-slate-200 bg-white p-8 text-center text-sm text-slate-500">No hay traslados registrados.</div>
        ) : (
          traslados.map((t) => (
            <div key={t.id} className="rounded-xl border border-slate-200 bg-white p-4 shadow-sm">
              <div className="flex flex-wrap items-center justify-between gap-3 border-b border-slate-100 pb-3">
                <div>
                  <div className="flex items-center gap-2">
                    <span className="text-sm font-bold text-slate-900">Traslado #{t.id}</span>
                    {badgeEstado(t.estado)}
                  </div>
                  <p className="mt-1 text-xs text-slate-600">
                    <strong>{t.sucursalOrigenNombre}</strong> → <strong>{t.sucursalDestinoNombre}</strong> · Solicitado por {t.usuarioSolicitaNombre} ({new Date(t.fechaSolicitud).toLocaleString('es-CO')})
                  </p>
                </div>

                <div className="flex flex-wrap items-center gap-2">
                  {esJefeCompras && t.estado === 'SOLICITADO' && (
                    <>
                      <button onClick={() => ejecutarAccion(() => inventarioApi.autorizarTraslado(t.id))} className="inline-flex items-center gap-1 rounded-lg bg-blue-600 px-3 py-1.5 text-xs font-semibold text-white hover:bg-blue-700">
                        <Check className="h-3.5 w-3.5" /> Autorizar
                      </button>
                      <button onClick={() => ejecutarAccion(() => inventarioApi.rechazarTraslado(t.id))} className="inline-flex items-center gap-1 rounded-lg bg-rose-600 px-3 py-1.5 text-xs font-semibold text-white hover:bg-rose-700">
                        <X className="h-3.5 w-3.5" /> Rechazar
                      </button>
                    </>
                  )}
                  {esJefeSucursal && t.estado === 'AUTORIZADO' && usuario?.sucursalId === t.sucursalOrigenId && (
                    <button onClick={() => ejecutarAccion(() => inventarioApi.despacharTraslado(t.id))} className="inline-flex items-center gap-1 rounded-lg bg-amber-600 px-3 py-1.5 text-xs font-semibold text-white hover:bg-amber-700">
                      <Send className="h-3.5 w-3.5" /> Despachar
                    </button>
                  )}
                  {esJefeSucursal && t.estado === 'EN_TRANSITO' && usuario?.sucursalId === t.sucursalDestinoId && (
                    <button onClick={() => abrirRecibir(t)} className="inline-flex items-center gap-1 rounded-lg bg-emerald-600 px-3 py-1.5 text-xs font-semibold text-white hover:bg-emerald-700">
                      <PackageCheck className="h-3.5 w-3.5" /> Confirmar Recepción
                    </button>
                  )}
                </div>
              </div>

              <div className="mt-3 overflow-x-auto">
                <table className="min-w-full text-xs">
                  <thead>
                    <tr className="text-left font-semibold text-slate-500">
                      <th className="py-1">Producto</th>
                      <th className="py-1 text-right">Solicitado</th>
                      <th className="py-1 text-right">Recibido</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100">
                    {t.detalles.map((d) => (
                      <tr key={d.id}>
                        <td className="py-1.5 font-medium text-slate-800">{d.productoNombre} ({d.unidadMedida})</td>
                        <td className="py-1.5 text-right">{d.cantidadSolicitada}</td>
                        <td className="py-1.5 text-right font-semibold text-emerald-700">{d.cantidadRecibida}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          ))
        )}
      </div>

      {showSolicitar && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/40 p-4">
          <form onSubmit={enviarSolicitud} className="w-full max-w-md space-y-4 rounded-xl bg-white p-6 shadow-xl">
            <h3 className="text-lg font-bold text-slate-900">Solicitar Traslado hacia {usuario?.sucursalNombre}</h3>
            <div>
              <label className="block text-xs font-medium text-slate-700">Sucursal Origen</label>
              <select required value={origenId} onChange={(e) => setOrigenId(e.target.value)} className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm">
                {sucursales.filter((s) => s.id !== usuario?.sucursalId).map((s) => (
                  <option key={s.id} value={s.id}>{s.nombre}</option>
                ))}
              </select>
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-700">Producto</label>
              <select required value={productoId} onChange={(e) => setProductoId(e.target.value)} className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm">
                {productos.map((p) => (
                  <option key={p.id} value={p.id}>{p.nombre} ({p.unidadMedida})</option>
                ))}
              </select>
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-700">Cantidad Solicitada</label>
              <input type="number" step="0.001" min="0.001" required value={cantidadSol} onChange={(e) => setCantidadSol(e.target.value)} className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
            </div>
            <div className="flex justify-end gap-2">
              <button type="button" onClick={() => setShowSolicitar(false)} className="rounded-lg border border-slate-300 px-4 py-2 text-sm">Cancelar</button>
              <button type="submit" className="rounded-lg bg-emerald-600 px-4 py-2 text-sm font-semibold text-white hover:bg-emerald-700">Enviar Solicitud</button>
            </div>
          </form>
        </div>
      )}

      {recibirTarget && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/40 p-4">
          <form onSubmit={confirmarRecepcion} className="w-full max-w-md space-y-4 rounded-xl bg-white p-6 shadow-xl">
            <h3 className="text-lg font-bold text-slate-900">Confirmar Recepción — Traslado #{recibirTarget.id}</h3>
            {recibirTarget.detalles.map((d) => (
              <div key={d.id} className="space-y-1">
                <label className="block text-xs font-medium text-slate-700">
                  {d.productoNombre} (Solicitado: {d.cantidadSolicitada} {d.unidadMedida})
                </label>
                <input
                  type="number"
                  step="0.001"
                  min="0"
                  max={d.cantidadSolicitada}
                  required
                  value={cantidadesRecibidas[d.id] ?? ''}
                  onChange={(e) => setCantidadesRecibidas((prev) => ({ ...prev, [d.id]: e.target.value }))}
                  className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                />
              </div>
            ))}
            <div className="flex justify-end gap-2">
              <button type="button" onClick={() => setRecibirTarget(null)} className="rounded-lg border border-slate-300 px-4 py-2 text-sm">Cancelar</button>
              <button type="submit" className="rounded-lg bg-emerald-600 px-4 py-2 text-sm font-semibold text-white hover:bg-emerald-700">Confirmar</button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
}
