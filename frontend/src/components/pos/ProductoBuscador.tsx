import { useEffect, useMemo, useState } from 'react';
import { PackageSearch, Plus, Search } from 'lucide-react';
import { ventasApi } from '../../services/ventasApi';
import type { ProductoPos } from '../../types/ventas';

interface Props {
  enCarrito: Record<number, number>;
  onAdd: (producto: ProductoPos) => void;
}

const money = (value: number) =>
  value.toLocaleString('es-CO', { style: 'currency', currency: 'COP', minimumFractionDigits: 0 });

export function ProductoBuscador({ enCarrito, onAdd }: Props) {
  const [q, setQ] = useState('');
  const [productos, setProductos] = useState<ProductoPos[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let activo = true;
    const timer = setTimeout(() => {
      setLoading(true);
      ventasApi
        .buscarProductos(q.trim() || undefined)
        .then((data) => {
          if (activo) {
            setProductos(data);
            setError(null);
          }
        })
        .catch((err) => {
          if (activo) setError(err instanceof Error ? err.message : 'Error cargando productos');
        })
        .finally(() => {
          if (activo) setLoading(false);
        });
    }, 250);

    return () => {
      activo = false;
      clearTimeout(timer);
    };
  }, [q]);

  const disponibles = useMemo(
    () => productos.filter((p) => p.stockActual > (enCarrito[p.id] ?? 0)),
    [productos, enCarrito],
  );

  return (
    <div className="flex h-full flex-col gap-4">
      <div className="relative">
        <Search className="pointer-events-none absolute left-3 top-2.5 h-4 w-4 text-slate-400" />
        <input
          value={q}
          onChange={(e) => setQ(e.target.value)}
          placeholder="Buscar por nombre o código de producto…"
          className="w-full rounded-lg border border-slate-300 bg-white py-2 pl-9 pr-3 text-sm"
        />
      </div>

      {error && (
        <div className="rounded-lg border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">
          {error}
        </div>
      )}

      {loading ? (
        <p className="py-8 text-center text-sm text-slate-500">Cargando productos…</p>
      ) : disponibles.length === 0 ? (
        <div className="flex flex-1 flex-col items-center justify-center gap-2 py-8 text-slate-500">
          <PackageSearch className="h-8 w-8" />
          <p className="text-sm">No hay productos disponibles con ese criterio.</p>
        </div>
      ) : (
        <div className="grid grid-cols-1 gap-3 overflow-y-auto pr-1 sm:grid-cols-2 xl:grid-cols-3">
          {disponibles.map((p) => {
            const enCarro = enCarrito[p.id] ?? 0;
            return (
              <button
                key={p.id}
                type="button"
                onClick={() => onAdd(p)}
                className="group flex flex-col rounded-xl border border-slate-200 bg-white p-3 text-left shadow-sm transition hover:border-emerald-400 hover:shadow"
              >
                <div className="flex items-start justify-between gap-2">
                  <div className="min-w-0">
                    <p className="truncate text-sm font-semibold text-slate-900">{p.nombre}</p>
                    <p className="text-xs text-slate-500">{p.categoriaNombre} · {p.unidadMedida}</p>
                  </div>
                  <span className="flex h-7 w-7 shrink-0 items-center justify-center rounded-full bg-emerald-50 text-emerald-700 group-hover:bg-emerald-600 group-hover:text-white">
                    <Plus className="h-4 w-4" />
                  </span>
                </div>
                <div className="mt-3 flex items-end justify-between">
                  <p className="text-base font-bold text-slate-900">{money(p.precioVenta)}</p>
                  <p className={`text-xs font-medium ${enCarro > 0 ? 'text-emerald-700' : 'text-slate-500'}`}>
                    Stock {p.stockActual}
                    {enCarro > 0 ? ` · ${enCarro} en carrito` : ''}
                  </p>
                </div>
              </button>
            );
          })}
        </div>
      )}
    </div>
  );
}
