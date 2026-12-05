import { Search, X } from 'lucide-react';

interface Props {
  value: string;
  onChange: (value: string) => void;
  placeholder?: string;
  /** Filas visibles luego del filtro. */
  filtered?: number;
  /** Total de filas disponibles. */
  total?: number;
  className?: string;
  loading?: boolean;
}

export function TableSearch({
  value,
  onChange,
  placeholder = 'Buscar…',
  filtered,
  total,
  className = '',
  loading = false,
}: Props) {
  const mostrarContador = filtered !== undefined && total !== undefined;

  return (
    <div className={`flex flex-wrap items-center gap-2 ${className}`}>
      <div className="relative">
        <Search className="pointer-events-none absolute left-2.5 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
        <input
          type="text"
          value={value}
          onChange={(e) => onChange(e.target.value)}
          placeholder={placeholder}
          className="w-64 rounded-lg border border-slate-300 bg-white py-2 pl-8 pr-8 text-sm text-slate-700 placeholder:text-slate-400 focus:border-emerald-500 focus:outline-none focus:ring-1 focus:ring-emerald-500"
        />
        {value && (
          <button
            type="button"
            onClick={() => onChange('')}
            title="Limpiar búsqueda"
            className="absolute right-1.5 top-1/2 -translate-y-1/2 rounded p-1 text-slate-400 hover:bg-slate-100 hover:text-slate-700"
          >
            <X className="h-3.5 w-3.5" />
          </button>
        )}
      </div>
      {mostrarContador && (
        <span className="text-xs text-slate-500">
          {loading ? 'Buscando…' : `${filtered} de ${total}`}
        </span>
      )}
    </div>
  );
}
