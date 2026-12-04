import { useEffect, useState } from 'react';
import { Package, Pencil, Plus, Search, Trash2 } from 'lucide-react';
import { useAuth } from '../../context/AuthContext';
import { abastecimientoApi } from '../../services/abastecimientoApi';
import type { Proveedor, ProveedorPayload } from '../../types/abastecimiento';
import { ProductosProveedorModal } from './ProductosProveedorModal';

const EMPTY_FORM: ProveedorPayload = {
  nit: '',
  razonSocial: '',
  contactoNombre: '',
  telefono: '',
  email: '',
};

interface Props {
  onChanged: () => Promise<void>;
}

export function ProveedoresTab({ onChanged }: Props) {
  const { usuario } = useAuth();
  const puedeEditar = usuario?.rol === 'JEFE_COMPRAS';

  const [proveedores, setProveedores] = useState<Proveedor[]>([]);
  const [busqueda, setBusqueda] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const [showModal, setShowModal] = useState(false);
  const [editandoId, setEditandoId] = useState<number | null>(null);
  const [form, setForm] = useState<ProveedorPayload>(EMPTY_FORM);
  const [saving, setSaving] = useState(false);

  const [productosTarget, setProductosTarget] = useState<Proveedor | null>(null);

  const cargar = async () => {
    setLoading(true);
    setError(null);
    try {
      setProveedores(await abastecimientoApi.listarProveedores(busqueda));
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error cargando proveedores');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void cargar();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [busqueda]);

  const abrirCrear = () => {
    setForm(EMPTY_FORM);
    setEditandoId(null);
    setShowModal(true);
  };

  const abrirEditar = (p: Proveedor) => {
    setForm({
      nit: p.nit,
      razonSocial: p.razonSocial,
      contactoNombre: p.contactoNombre ?? '',
      telefono: p.telefono ?? '',
      email: p.email ?? '',
    });
    setEditandoId(p.id);
    setShowModal(true);
  };

  const guardar = async (e: React.FormEvent) => {
    e.preventDefault();
    setSaving(true);
    setError(null);
    try {
      if (editandoId) {
        await abastecimientoApi.actualizarProveedor(editandoId, form);
      } else {
        await abastecimientoApi.crearProveedor(form);
      }
      setShowModal(false);
      await cargar();
      await onChanged();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error guardando proveedor');
    } finally {
      setSaving(false);
    }
  };

  const eliminar = async (p: Proveedor) => {
    if (!window.confirm(`¿Eliminar el proveedor ${p.razonSocial}?`)) return;
    setError(null);
    try {
      await abastecimientoApi.eliminarProveedor(p.id);
      await cargar();
      await onChanged();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error eliminando proveedor');
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="relative">
          <Search className="pointer-events-none absolute left-3 top-2.5 h-4 w-4 text-slate-400" />
          <input
            value={busqueda}
            onChange={(e) => setBusqueda(e.target.value)}
            placeholder="Buscar por NIT o razón social"
            className="w-72 rounded-lg border border-slate-300 bg-white py-2 pl-9 pr-3 text-sm"
          />
        </div>
        {puedeEditar && (
          <button onClick={abrirCrear} className="inline-flex items-center gap-2 rounded-lg bg-emerald-600 px-4 py-2 text-sm font-semibold text-white hover:bg-emerald-700">
            <Plus className="h-4 w-4" /> Nuevo Proveedor
          </button>
        )}
      </div>

      {error && <div className="rounded-lg border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">{error}</div>}

      <div className="overflow-hidden rounded-xl border border-slate-200 bg-white shadow-sm">
        <div className="overflow-x-auto">
          <table className="min-w-full divide-y divide-slate-200 text-sm">
            <thead className="bg-slate-50 text-left text-xs font-semibold uppercase text-slate-600">
              <tr>
                <th className="px-4 py-3">NIT</th>
                <th className="px-4 py-3">Razón Social</th>
                <th className="px-4 py-3">Contacto</th>
                <th className="px-4 py-3">Teléfono</th>
                <th className="px-4 py-3">Email</th>
                <th className="px-4 py-3 text-center">Productos</th>
                <th className="px-4 py-3 text-right">Acciones</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {loading ? (
                <tr><td colSpan={7} className="px-4 py-8 text-center text-slate-500">Cargando proveedores…</td></tr>
              ) : proveedores.length === 0 ? (
                <tr><td colSpan={7} className="px-4 py-8 text-center text-slate-500">No hay proveedores registrados.</td></tr>
              ) : (
                proveedores.map((p) => (
                  <tr key={p.id} className="hover:bg-slate-50">
                    <td className="px-4 py-3 font-mono text-xs text-slate-700">{p.nit}</td>
                    <td className="px-4 py-3 font-medium text-slate-900">{p.razonSocial}</td>
                    <td className="px-4 py-3 text-slate-600">{p.contactoNombre || '—'}</td>
                    <td className="px-4 py-3 text-slate-600">{p.telefono || '—'}</td>
                    <td className="px-4 py-3 text-slate-600">{p.email || '—'}</td>
                    <td className="px-4 py-3 text-center">
                      <span className="rounded-full bg-slate-100 px-2.5 py-0.5 text-xs font-semibold text-slate-700">{p.productosAsociados}</span>
                    </td>
                    <td className="px-4 py-3 text-right">
                      <div className="inline-flex items-center gap-1">
                        <button
                          onClick={() => setProductosTarget(p)}
                          title="Gestionar productos"
                          className="inline-flex items-center gap-1 rounded bg-slate-50 px-2.5 py-1 text-xs font-medium text-slate-700 hover:bg-slate-100"
                        >
                          <Package className="h-3.5 w-3.5" /> Productos
                        </button>
                        {puedeEditar && (
                          <>
                            <button onClick={() => abrirEditar(p)} title="Editar" className="rounded p-1.5 text-slate-500 hover:bg-slate-100 hover:text-slate-800">
                              <Pencil className="h-4 w-4" />
                            </button>
                            <button onClick={() => eliminar(p)} title="Eliminar" className="rounded p-1.5 text-rose-500 hover:bg-rose-50 hover:text-rose-700">
                              <Trash2 className="h-4 w-4" />
                            </button>
                          </>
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

      {showModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/40 p-4">
          <form onSubmit={guardar} className="w-full max-w-md space-y-4 rounded-xl bg-white p-6 shadow-xl">
            <h3 className="text-lg font-bold text-slate-900">{editandoId ? 'Editar Proveedor' : 'Nuevo Proveedor'}</h3>
            <div className="grid grid-cols-2 gap-3">
              <div>
                <label className="block text-xs font-medium text-slate-700">NIT</label>
                <input required maxLength={30} value={form.nit} onChange={(e) => setForm((f) => ({ ...f, nit: e.target.value }))} className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
              </div>
              <div>
                <label className="block text-xs font-medium text-slate-700">Teléfono</label>
                <input maxLength={30} value={form.telefono} onChange={(e) => setForm((f) => ({ ...f, telefono: e.target.value }))} className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
              </div>
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-700">Razón Social</label>
              <input required maxLength={150} value={form.razonSocial} onChange={(e) => setForm((f) => ({ ...f, razonSocial: e.target.value }))} className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-700">Contacto</label>
              <input maxLength={120} value={form.contactoNombre} onChange={(e) => setForm((f) => ({ ...f, contactoNombre: e.target.value }))} className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-700">Email</label>
              <input type="email" maxLength={120} value={form.email} onChange={(e) => setForm((f) => ({ ...f, email: e.target.value }))} className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
            </div>
            <div className="flex justify-end gap-2 pt-2">
              <button type="button" onClick={() => setShowModal(false)} className="rounded-lg border border-slate-300 px-4 py-2 text-sm">Cancelar</button>
              <button type="submit" disabled={saving} className="rounded-lg bg-emerald-600 px-4 py-2 text-sm font-semibold text-white hover:bg-emerald-700 disabled:opacity-50">
                {saving ? 'Guardando…' : 'Guardar'}
              </button>
            </div>
          </form>
        </div>
      )}

      {productosTarget && (
        <ProductosProveedorModal
          proveedor={productosTarget}
          onClose={() => setProductosTarget(null)}
          onChanged={cargar}
        />
      )}
    </div>
  );
}
