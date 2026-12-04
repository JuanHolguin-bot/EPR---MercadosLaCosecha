import { useEffect, useState } from 'react';
import { Pencil, Plus, Trash2, X } from 'lucide-react';
import { abastecimientoApi } from '../../services/abastecimientoApi';
import { inventarioApi } from '../../services/inventarioApi';
import type { Producto } from '../../types/inventario';
import type { ProductoProveedor, Proveedor } from '../../types/abastecimiento';

interface Props {
  proveedor: Proveedor;
  onClose: () => void;
  onChanged: () => Promise<void>;
}

export function ProductosProveedorModal({ proveedor, onClose, onChanged }: Props) {
  const [asociaciones, setAsociaciones] = useState<ProductoProveedor[]>([]);
  const [productos, setProductos] = useState<Producto[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const [nuevoProductoId, setNuevoProductoId] = useState('');
  const [nuevoPrecio, setNuevoPrecio] = useState('0');
  const [nuevoDias, setNuevoDias] = useState('1');
  const [saving, setSaving] = useState(false);

  const [editTarget, setEditTarget] = useState<ProductoProveedor | null>(null);
  const [editPrecio, setEditPrecio] = useState('0');
  const [editDias, setEditDias] = useState('1');

  const cargar = async () => {
    setLoading(true);
    setError(null);
    try {
      const [asocData, prodData] = await Promise.all([
        abastecimientoApi.listarProductosProveedor(proveedor.id),
        inventarioApi.listarProductos(),
      ]);
      setAsociaciones(asocData);
      setProductos(prodData);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error cargando productos del proveedor');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void cargar();
  }, [proveedor.id]);

  const disponibles = productos.filter(
    (p) => !asociaciones.some((a) => a.productoId === p.id),
  );

  const agregar = async (e: React.FormEvent) => {
    e.preventDefault();
    setSaving(true);
    setError(null);
    try {
      await abastecimientoApi.asociarProductoProveedor(proveedor.id, {
        productoId: Number(nuevoProductoId),
        precioCompra: Number(nuevoPrecio),
        tiempoEntregaPactadoDias: Number(nuevoDias),
      });
      setNuevoPrecio('0');
      setNuevoDias('1');
      setNuevoProductoId('');
      await cargar();
      await onChanged();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error asociando producto');
    } finally {
      setSaving(false);
    }
  };

  const abrirEditar = (a: ProductoProveedor) => {
    setEditTarget(a);
    setEditPrecio(String(a.precioCompra));
    setEditDias(String(a.tiempoEntregaPactadoDias));
  };

  const guardarEdicion = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!editTarget) return;
    setSaving(true);
    setError(null);
    try {
      await abastecimientoApi.actualizarProductoProveedor(proveedor.id, editTarget.productoId, {
        productoId: editTarget.productoId,
        precioCompra: Number(editPrecio),
        tiempoEntregaPactadoDias: Number(editDias),
      });
      setEditTarget(null);
      await cargar();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error actualizando asociación');
    } finally {
      setSaving(false);
    }
  };

  const eliminar = async (productoId: number) => {
    if (!window.confirm('¿Quitar este producto del proveedor?')) return;
    setError(null);
    try {
      await abastecimientoApi.eliminarProductoProveedor(proveedor.id, productoId);
      await cargar();
      await onChanged();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error quitando producto');
    }
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/40 p-4">
      <div className="w-full max-w-3xl space-y-4 rounded-xl bg-white p-6 shadow-xl">
        <div className="flex items-start justify-between">
          <div>
            <h3 className="text-lg font-bold text-slate-900">Productos del proveedor</h3>
            <p className="text-xs text-slate-500">{proveedor.razonSocial} · NIT {proveedor.nit}</p>
          </div>
          <button onClick={onClose} className="rounded p-1 text-slate-400 hover:bg-slate-100 hover:text-slate-700">
            <X className="h-5 w-5" />
          </button>
        </div>

        {error && (
          <div className="rounded-lg border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">
            {error}
          </div>
        )}

        {disponibles.length > 0 && (
          <form onSubmit={agregar} className="grid grid-cols-1 items-end gap-3 rounded-lg border border-slate-200 bg-slate-50 p-3 md:grid-cols-4">
            <div className="md:col-span-2">
              <label className="block text-xs font-medium text-slate-700">Producto</label>
              <select
                required
                value={nuevoProductoId}
                onChange={(e) => setNuevoProductoId(e.target.value)}
                className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              >
                <option value="">Selecciona un producto…</option>
                {disponibles.map((p) => (
                  <option key={p.id} value={p.id}>{p.nombre} ({p.unidadMedida})</option>
                ))}
              </select>
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-700">Precio compra</label>
              <input type="number" step="0.01" min="0.01" required value={nuevoPrecio} onChange={(e) => setNuevoPrecio(e.target.value)} className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-700">Días entrega</label>
              <div className="mt-1 flex gap-2">
                <input type="number" step="1" min="0" required value={nuevoDias} onChange={(e) => setNuevoDias(e.target.value)} className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
                <button type="submit" disabled={saving || !nuevoProductoId} className="inline-flex items-center gap-1 rounded-lg bg-emerald-600 px-3 py-2 text-xs font-semibold text-white hover:bg-emerald-700 disabled:opacity-50">
                  <Plus className="h-4 w-4" />
                </button>
              </div>
            </div>
          </form>
        )}

        <div className="overflow-hidden rounded-lg border border-slate-200">
          <table className="min-w-full divide-y divide-slate-200 text-sm">
            <thead className="bg-slate-50 text-left text-xs font-semibold uppercase text-slate-600">
              <tr>
                <th className="px-4 py-3">Producto</th>
                <th className="px-4 py-3 text-right">Precio Compra</th>
                <th className="px-4 py-3 text-right">Días Entrega</th>
                <th className="px-4 py-3 text-right">Acciones</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {loading ? (
                <tr><td colSpan={4} className="px-4 py-6 text-center text-slate-500">Cargando…</td></tr>
              ) : asociaciones.length === 0 ? (
                <tr><td colSpan={4} className="px-4 py-6 text-center text-slate-500">Este proveedor aún no tiene productos asociados.</td></tr>
              ) : (
                asociaciones.map((a) => (
                  <tr key={a.id}>
                    <td className="px-4 py-2 font-medium text-slate-800">
                      {a.productoNombre} <span className="text-xs text-slate-500">({a.unidadMedida})</span>
                    </td>
                    <td className="px-4 py-2 text-right">${a.precioCompra.toLocaleString('es-CO')}</td>
                    <td className="px-4 py-2 text-right">{a.tiempoEntregaPactadoDias} días</td>
                    <td className="px-4 py-2 text-right">
                      <div className="inline-flex items-center gap-1">
                        <button onClick={() => abrirEditar(a)} title="Editar" className="rounded p-1.5 text-slate-500 hover:bg-slate-100 hover:text-slate-800">
                          <Pencil className="h-4 w-4" />
                        </button>
                        <button onClick={() => eliminar(a.productoId)} title="Quitar" className="rounded p-1.5 text-rose-500 hover:bg-rose-50 hover:text-rose-700">
                          <Trash2 className="h-4 w-4" />
                        </button>
                      </div>
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>

        <div className="flex justify-end">
          <button onClick={onClose} className="rounded-lg border border-slate-300 px-4 py-2 text-sm">Cerrar</button>
        </div>

        {editTarget && (
          <div className="fixed inset-0 z-[60] flex items-center justify-center bg-slate-900/50 p-4">
            <form onSubmit={guardarEdicion} className="w-full max-w-sm space-y-4 rounded-xl bg-white p-6 shadow-xl">
              <h4 className="text-base font-bold text-slate-900">Editar: {editTarget.productoNombre}</h4>
              <div>
                <label className="block text-xs font-medium text-slate-700">Precio de compra</label>
                <input type="number" step="0.01" min="0.01" required value={editPrecio} onChange={(e) => setEditPrecio(e.target.value)} className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
              </div>
              <div>
                <label className="block text-xs font-medium text-slate-700">Tiempo de entrega (días)</label>
                <input type="number" step="1" min="0" required value={editDias} onChange={(e) => setEditDias(e.target.value)} className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
              </div>
              <div className="flex justify-end gap-2">
                <button type="button" onClick={() => setEditTarget(null)} className="rounded-lg border border-slate-300 px-4 py-2 text-sm">Cancelar</button>
                <button type="submit" disabled={saving} className="rounded-lg bg-emerald-600 px-4 py-2 text-sm font-semibold text-white hover:bg-emerald-700 disabled:opacity-50">Guardar</button>
              </div>
            </form>
          </div>
        )}
      </div>
    </div>
  );
}
