import { useEffect, useState } from 'react';
import { Plus, Trash2, X } from 'lucide-react';
import { abastecimientoApi } from '../../services/abastecimientoApi';
import type { Sucursal } from '../../types/auth';
import type { ProductoProveedor, Proveedor, OrdenCompra } from '../../types/abastecimiento';

interface ItemState {
  productoId: string;
  cantidadSolicitada: string;
  costoUnitario: string;
}

interface Props {
  orden: OrdenCompra | null;
  proveedores: Proveedor[];
  sucursales: Sucursal[];
  sucursalPorDefecto: number | null;
  onClose: () => void;
  onSaved: () => Promise<void>;
}

function hoyISO(): string {
  const d = new Date();
  const offset = d.getTimezoneOffset();
  return new Date(d.getTime() - offset * 60000).toISOString().slice(0, 10);
}

export function OrdenCompraModal({
  orden,
  proveedores,
  sucursales,
  sucursalPorDefecto,
  onClose,
  onSaved,
}: Props) {
  const [proveedorId, setProveedorId] = useState(
    orden ? String(orden.proveedorId) : proveedores[0] ? String(proveedores[0].id) : '',
  );
  const [sucursalDestinoId, setSucursalDestinoId] = useState(
    orden
      ? String(orden.sucursalDestinoId)
      : sucursalPorDefecto
        ? String(sucursalPorDefecto)
        : sucursales[0]
          ? String(sucursales[0].id)
          : '',
  );
  const [fechaEntrega, setFechaEntrega] = useState(
    orden ? orden.fechaEntregaEstimada : hoyISO(),
  );
  const [items, setItems] = useState<ItemState[]>(
    orden
      ? orden.detalles.map((d) => ({
          productoId: String(d.productoId),
          cantidadSolicitada: String(d.cantidadSolicitada),
          costoUnitario: String(d.costoUnitario),
        }))
      : [],
  );

  const [asociados, setAsociados] = useState<ProductoProveedor[]>([]);
  const [loadingAsociados, setLoadingAsociados] = useState(false);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!proveedorId) {
      setAsociados([]);
      return;
    }
    setLoadingAsociados(true);
    abastecimientoApi
      .listarProductosProveedor(Number(proveedorId))
      .then(setAsociados)
      .catch((err) => setError(err instanceof Error ? err.message : 'Error cargando productos'))
      .finally(() => setLoadingAsociados(false));
  }, [proveedorId]);

  const agregarItem = () => {
    const libre = asociados.find((a) => !items.some((i) => i.productoId === String(a.productoId)));
    setItems((prev) => [
      ...prev,
      {
        productoId: libre ? String(libre.productoId) : '',
        cantidadSolicitada: '1',
        costoUnitario: libre ? String(libre.precioCompra) : '0',
      },
    ]);
  };

  const actualizarItem = (index: number, patch: Partial<ItemState>) => {
    setItems((prev) => prev.map((it, i) => (i === index ? { ...it, ...patch } : it)));
  };

  const alCambiarProducto = (index: number, productoId: string) => {
    const asoc = asociados.find((a) => String(a.productoId) === productoId);
    actualizarItem(index, {
      productoId,
      costoUnitario: asoc ? String(asoc.precioCompra) : '0',
    });
  };

  const eliminarItem = (index: number) => {
    setItems((prev) => prev.filter((_, i) => i !== index));
  };

  const guardar = async (e: React.FormEvent) => {
    e.preventDefault();
    setSaving(true);
    setError(null);
    try {
      const payload = {
        proveedorId: Number(proveedorId),
        sucursalDestinoId: Number(sucursalDestinoId),
        fechaEntregaEstimada: fechaEntrega,
        detalles: items.map((i) => ({
          productoId: Number(i.productoId),
          cantidadSolicitada: Number(i.cantidadSolicitada),
          costoUnitario: Number(i.costoUnitario),
        })),
      };
      if (orden) {
        await abastecimientoApi.actualizarOrden(orden.id, payload);
      } else {
        await abastecimientoApi.crearOrden(payload);
      }
      await onSaved();
      onClose();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error guardando orden');
    } finally {
      setSaving(false);
    }
  };

  const productosDisponibles = asociados.filter(
    (a) => !items.some((i) => i.productoId === String(a.productoId)),
  );

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/40 p-4">
      <form onSubmit={guardar} className="max-h-[90vh] w-full max-w-3xl space-y-4 overflow-y-auto rounded-xl bg-white p-6 shadow-xl">
        <div className="flex items-start justify-between">
          <h3 className="text-lg font-bold text-slate-900">
            {orden ? `Editar Orden ${orden.codigoOrden}` : 'Nueva Orden de Compra'}
          </h3>
          <button type="button" onClick={onClose} className="rounded p-1 text-slate-400 hover:bg-slate-100 hover:text-slate-700">
            <X className="h-5 w-5" />
          </button>
        </div>

        {error && <div className="rounded-lg border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">{error}</div>}

        <div className="grid grid-cols-1 gap-3 md:grid-cols-3">
          <div>
            <label className="block text-xs font-medium text-slate-700">Proveedor</label>
            <select required value={proveedorId} onChange={(e) => setProveedorId(e.target.value)} className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm">
              <option value="">Selecciona…</option>
              {proveedores.map((p) => (
                <option key={p.id} value={p.id}>{p.razonSocial}</option>
              ))}
            </select>
          </div>
          <div>
            <label className="block text-xs font-medium text-slate-700">Sucursal destino</label>
            <select required value={sucursalDestinoId} onChange={(e) => setSucursalDestinoId(e.target.value)} className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm">
              {sucursales.map((s) => (
                <option key={s.id} value={s.id}>{s.nombre}</option>
              ))}
            </select>
          </div>
          <div>
            <label className="block text-xs font-medium text-slate-700">Fecha entrega estimada</label>
            <input type="date" required min={hoyISO()} value={fechaEntrega} onChange={(e) => setFechaEntrega(e.target.value)} className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
          </div>
        </div>

        <div className="space-y-2">
          <div className="flex items-center justify-between">
            <h4 className="text-sm font-semibold text-slate-800">Productos</h4>
            <button type="button" onClick={agregarItem} disabled={loadingAsociados || productosDisponibles.length === 0} className="inline-flex items-center gap-1 rounded-lg border border-slate-300 px-3 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-100 disabled:opacity-50">
              <Plus className="h-3.5 w-3.5" /> Agregar producto
            </button>
          </div>
          {proveedorId && asociados.length === 0 && !loadingAsociados && (
            <p className="text-xs text-amber-700">Este proveedor no tiene productos asociados. Asócialos primero en la pestaña Proveedores.</p>
          )}
          <div className="overflow-hidden rounded-lg border border-slate-200">
            <table className="min-w-full divide-y divide-slate-200 text-sm">
              <thead className="bg-slate-50 text-left text-xs font-semibold uppercase text-slate-600">
                <tr>
                  <th className="px-3 py-2">Producto</th>
                  <th className="px-3 py-2 w-32 text-right">Cantidad</th>
                  <th className="px-3 py-2 w-32 text-right">Costo Unit.</th>
                  <th className="px-3 py-2 w-28 text-right">Subtotal</th>
                  <th className="px-3 py-2 w-10" />
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {items.length === 0 ? (
                  <tr><td colSpan={5} className="px-3 py-4 text-center text-xs text-slate-500">Agrega al menos un producto.</td></tr>
                ) : (
                  items.map((item, index) => (
                    <tr key={index}>
                      <td className="px-3 py-2">
                        <select required value={item.productoId} onChange={(e) => alCambiarProducto(index, e.target.value)} className="w-full rounded border border-slate-300 px-2 py-1 text-sm">
                          <option value="">Selecciona…</option>
                          {asociados
                            .filter((a) => String(a.productoId) === item.productoId || !items.some((i, idx) => idx !== index && i.productoId === String(a.productoId)))
                            .map((a) => (
                              <option key={a.productoId} value={a.productoId}>{a.productoNombre} ({a.unidadMedida})</option>
                            ))}
                        </select>
                      </td>
                      <td className="px-3 py-2">
                        <input type="number" step="0.001" min="0.001" required value={item.cantidadSolicitada} onChange={(e) => actualizarItem(index, { cantidadSolicitada: e.target.value })} className="w-full rounded border border-slate-300 px-2 py-1 text-right text-sm" />
                      </td>
                      <td className="px-3 py-2">
                        <input type="number" step="0.01" min="0" required value={item.costoUnitario} onChange={(e) => actualizarItem(index, { costoUnitario: e.target.value })} className="w-full rounded border border-slate-300 px-2 py-1 text-right text-sm" />
                      </td>
                      <td className="px-3 py-2 text-right font-medium text-slate-700">
                        ${(Number(item.cantidadSolicitada) * Number(item.costoUnitario)).toLocaleString('es-CO', { maximumFractionDigits: 2 })}
                      </td>
                      <td className="px-3 py-2 text-right">
                        <button type="button" onClick={() => eliminarItem(index)} className="rounded p-1 text-rose-500 hover:bg-rose-50">
                          <Trash2 className="h-4 w-4" />
                        </button>
                      </td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
        </div>

        <div className="flex justify-end gap-2 pt-2">
          <button type="button" onClick={onClose} className="rounded-lg border border-slate-300 px-4 py-2 text-sm">Cancelar</button>
          <button type="submit" disabled={saving || items.length === 0 || !proveedorId} className="rounded-lg bg-emerald-600 px-4 py-2 text-sm font-semibold text-white hover:bg-emerald-700 disabled:opacity-50">
            {saving ? 'Guardando…' : 'Guardar Orden'}
          </button>
        </div>
      </form>
    </div>
  );
}
