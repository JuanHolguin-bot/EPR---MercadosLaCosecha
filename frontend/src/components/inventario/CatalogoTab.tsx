import { useEffect, useState } from 'react';
import { Pencil, Plus, Trash2 } from 'lucide-react';
import { useAuth } from '../../context/AuthContext';
import { inventarioApi } from '../../services/inventarioApi';
import type { Categoria, Producto } from '../../types/inventario';

interface Props {
  categorias: Categoria[];
  onCategoriasChanged: () => Promise<void>;
}

export function CatalogoTab({ categorias, onCategoriasChanged }: Props) {
  const { usuario } = useAuth();
  const puedeEditar = usuario?.rol === 'JEFE_COMPRAS';

  const [productos, setProductos] = useState<Producto[]>([]);
  const [busqueda, setBusqueda] = useState('');
  const [catFiltro, setCatFiltro] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  // Modal Categoría
  const [showCatModal, setShowCatModal] = useState(false);
  const [catNombre, setCatNombre] = useState('');
  const [catDesc, setCatDesc] = useState('');

  // Modal Producto
  const [editProd, setEditProd] = useState<Producto | null>(null);
  const [showProdModal, setShowProdModal] = useState(false);
  const [prodNombre, setProdNombre] = useState('');
  const [prodDesc, setProdDesc] = useState('');
  const [prodCatId, setProdCatId] = useState('');
  const [prodUnidad, setProdUnidad] = useState('UND');
  const [prodPrecio, setProdPrecio] = useState('1000');
  const [prodPerecedero, setProdPerecedero] = useState(false);

  const cargarProductos = async () => {
    setLoading(true);
    setError(null);
    try {
      const data = await inventarioApi.listarProductos(catFiltro ? Number(catFiltro) : null, busqueda);
      setProductos(data);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error cargando catálogo');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void cargarProductos();
  }, [catFiltro, busqueda]);

  const crearCategoria = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    try {
      await inventarioApi.crearCategoria({ nombre: catNombre, descripcion: catDesc });
      setCatNombre('');
      setCatDesc('');
      setShowCatModal(false);
      await onCategoriasChanged();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error creando categoría');
    }
  };

  const abrirProdModal = (p?: Producto) => {
    if (p) {
      setEditProd(p);
      setProdNombre(p.nombre);
      setProdDesc(p.descripcion || '');
      setProdCatId(String(p.categoriaId));
      setProdUnidad(p.unidadMedida);
      setProdPrecio(String(p.precioVenta));
      setProdPerecedero(p.perecedero);
    } else {
      setEditProd(null);
      setProdNombre('');
      setProdDesc('');
      setProdCatId(categorias[0] ? String(categorias[0].id) : '');
      setProdUnidad('UND');
      setProdPrecio('1000');
      setProdPerecedero(false);
    }
    setShowProdModal(true);
  };

  const guardarProducto = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    try {
      const payload = {
        nombre: prodNombre,
        descripcion: prodDesc,
        categoriaId: Number(prodCatId),
        unidadMedida: prodUnidad,
        precioVenta: Number(prodPrecio),
        perecedero: prodPerecedero,
      };
      if (editProd) {
        await inventarioApi.actualizarProducto(editProd.id, payload);
      } else {
        await inventarioApi.crearProducto(payload);
      }
      setShowProdModal(false);
      await cargarProductos();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error guardando producto');
    }
  };

  const eliminarProducto = async (id: number) => {
    if (!confirm('¿Eliminar este producto del catálogo?')) return;
    setError(null);
    try {
      await inventarioApi.eliminarProducto(id);
      await cargarProductos();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error eliminando producto');
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="flex flex-wrap items-center gap-3">
          <input
            type="text"
            placeholder="Buscar producto..."
            value={busqueda}
            onChange={(e) => setBusqueda(e.target.value)}
            className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm"
          />
          <select value={catFiltro} onChange={(e) => setCatFiltro(e.target.value)} className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm">
            <option value="">Todas las categorías</option>
            {categorias.map((c) => (
              <option key={c.id} value={c.id}>{c.nombre}</option>
            ))}
          </select>
        </div>

        {puedeEditar && (
          <div className="flex items-center gap-2">
            <button onClick={() => setShowCatModal(true)} className="inline-flex items-center gap-1.5 rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50">
              <Plus className="h-4 w-4" /> Nueva Categoría
            </button>
            <button onClick={() => abrirProdModal()} disabled={categorias.length === 0} className="inline-flex items-center gap-1.5 rounded-lg bg-emerald-600 px-4 py-2 text-sm font-semibold text-white hover:bg-emerald-700 disabled:opacity-50">
              <Plus className="h-4 w-4" /> Nuevo Producto
            </button>
          </div>
        )}
      </div>

      {error && <div className="rounded-lg border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">{error}</div>}

      <div className="overflow-hidden rounded-xl border border-slate-200 bg-white shadow-sm">
        <div className="overflow-x-auto">
          <table className="min-w-full divide-y divide-slate-200 text-sm">
            <thead className="bg-slate-50 text-left text-xs font-semibold uppercase text-slate-600">
              <tr>
                <th className="px-4 py-3">Producto</th>
                <th className="px-4 py-3">Categoría</th>
                <th className="px-4 py-3">Unidad</th>
                <th className="px-4 py-3 text-right">Precio Venta</th>
                <th className="px-4 py-3">Perecedero</th>
                {puedeEditar && <th className="px-4 py-3 text-right">Acciones</th>}
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {loading ? (
                <tr><td colSpan={6} className="px-4 py-8 text-center text-slate-500">Cargando catálogo...</td></tr>
              ) : productos.length === 0 ? (
                <tr><td colSpan={6} className="px-4 py-8 text-center text-slate-500">No hay productos registrados.</td></tr>
              ) : (
                productos.map((p) => (
                  <tr key={p.id} className="hover:bg-slate-50">
                    <td className="px-4 py-3">
                      <p className="font-medium text-slate-900">{p.nombre}</p>
                      {p.descripcion && <p className="text-xs text-slate-500">{p.descripcion}</p>}
                    </td>
                    <td className="px-4 py-3 text-slate-700">{p.categoriaNombre}</td>
                    <td className="px-4 py-3 text-slate-600">{p.unidadMedida}</td>
                    <td className="px-4 py-3 text-right font-semibold text-slate-900">${p.precioVenta.toLocaleString('es-CO')}</td>
                    <td className="px-4 py-3">
                      <span className={`rounded-full px-2.5 py-0.5 text-xs font-medium ${p.perecedero ? 'bg-amber-100 text-amber-800' : 'bg-slate-100 text-slate-700'}`}>
                        {p.perecedero ? 'Perecedero' : 'No perecedero'}
                      </span>
                    </td>
                    {puedeEditar && (
                      <td className="px-4 py-3 text-right">
                        <div className="inline-flex items-center gap-2">
                          <button onClick={() => abrirProdModal(p)} className="rounded p-1.5 text-slate-500 hover:bg-slate-100 hover:text-slate-800"><Pencil className="h-4 w-4" /></button>
                          <button onClick={() => eliminarProducto(p.id)} className="rounded p-1.5 text-rose-500 hover:bg-rose-50 hover:text-rose-700"><Trash2 className="h-4 w-4" /></button>
                        </div>
                      </td>
                    )}
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </div>

      {showCatModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/40 p-4">
          <form onSubmit={crearCategoria} className="w-full max-w-md space-y-4 rounded-xl bg-white p-6 shadow-xl">
            <h3 className="text-lg font-bold text-slate-900">Nueva Categoría</h3>
            <div>
              <label className="block text-xs font-medium text-slate-700">Nombre</label>
              <input type="text" required maxLength={100} value={catNombre} onChange={(e) => setCatNombre(e.target.value)} className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-700">Descripción</label>
              <textarea value={catDesc} onChange={(e) => setCatDesc(e.target.value)} className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" rows={2} />
            </div>
            <div className="flex justify-end gap-2">
              <button type="button" onClick={() => setShowCatModal(false)} className="rounded-lg border border-slate-300 px-4 py-2 text-sm">Cancelar</button>
              <button type="submit" className="rounded-lg bg-emerald-600 px-4 py-2 text-sm font-semibold text-white hover:bg-emerald-700">Crear</button>
            </div>
          </form>
        </div>
      )}

      {showProdModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/40 p-4">
          <form onSubmit={guardarProducto} className="w-full max-w-md space-y-4 rounded-xl bg-white p-6 shadow-xl">
            <h3 className="text-lg font-bold text-slate-900">{editProd ? 'Editar Producto' : 'Nuevo Producto'}</h3>
            <div>
              <label className="block text-xs font-medium text-slate-700">Nombre</label>
              <input type="text" required maxLength={150} value={prodNombre} onChange={(e) => setProdNombre(e.target.value)} className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-700">Categoría</label>
              <select required value={prodCatId} onChange={(e) => setProdCatId(e.target.value)} className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm">
                {categorias.map((c) => <option key={c.id} value={c.id}>{c.nombre}</option>)}
              </select>
            </div>
            <div className="grid grid-cols-2 gap-3">
              <div>
                <label className="block text-xs font-medium text-slate-700">Unidad de Medida</label>
                <input type="text" required maxLength={30} value={prodUnidad} onChange={(e) => setProdUnidad(e.target.value)} placeholder="UND, KG, L" className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
              </div>
              <div>
                <label className="block text-xs font-medium text-slate-700">Precio Venta</label>
                <input type="number" step="0.01" min="0.01" required value={prodPrecio} onChange={(e) => setProdPrecio(e.target.value)} className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" />
              </div>
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-700">Descripción</label>
              <textarea value={prodDesc} onChange={(e) => setProdDesc(e.target.value)} className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm" rows={2} />
            </div>
            <label className="flex items-center gap-2 text-sm text-slate-700">
              <input type="checkbox" checked={prodPerecedero} onChange={(e) => setProdPerecedero(e.target.checked)} className="rounded border-slate-300" />
              Producto perecedero
            </label>
            <div className="flex justify-end gap-2">
              <button type="button" onClick={() => setShowProdModal(false)} className="rounded-lg border border-slate-300 px-4 py-2 text-sm">Cancelar</button>
              <button type="submit" className="rounded-lg bg-emerald-600 px-4 py-2 text-sm font-semibold text-white hover:bg-emerald-700">Guardar</button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
}
