import { useState } from 'react';
import { Search, UserPlus, X } from 'lucide-react';
import { ventasApi } from '../../services/ventasApi';
import type { Cliente, ClientePayload } from '../../types/ventas';

interface Props {
  cliente: Cliente | null;
  onSelect: (cliente: Cliente | null) => void;
}

const emptyForm: ClientePayload = {
  tipoDocumento: 'CC',
  numeroDocumento: '',
  nombre: '',
  telefono: '',
  email: '',
};

export function ClienteSelector({ cliente, onSelect }: Props) {
  const [open, setOpen] = useState(false);
  const [q, setQ] = useState('');
  const [resultados, setResultados] = useState<Cliente[]>([]);
  const [buscando, setBuscando] = useState(false);
  const [showForm, setShowForm] = useState(false);
  const [form, setForm] = useState<ClientePayload>(emptyForm);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const buscar = async (texto: string) => {
    setQ(texto);
    if (texto.trim().length < 2) {
      setResultados([]);
      return;
    }
    setBuscando(true);
    setError(null);
    try {
      setResultados(await ventasApi.buscarClientes(texto.trim()));
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error buscando clientes');
    } finally {
      setBuscando(false);
    }
  };

  const crear = async (e: React.FormEvent) => {
    e.preventDefault();
    setSaving(true);
    setError(null);
    try {
      const nuevo = await ventasApi.crearCliente(form);
      onSelect(nuevo);
      setForm(emptyForm);
      setShowForm(false);
      setOpen(false);
      setQ('');
      setResultados([]);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error creando cliente');
    } finally {
      setSaving(false);
    }
  };

  if (!open) {
    return (
      <div className="flex items-center justify-between gap-2 rounded-lg border border-slate-200 px-3 py-2">
        <div className="min-w-0">
          <p className="text-xs text-slate-500">Cliente (opcional)</p>
          <p className="truncate text-sm font-medium text-slate-800">
            {cliente ? `${cliente.nombre} · ${cliente.numeroDocumento}` : 'Consumidor final'}
          </p>
        </div>
        <div className="flex shrink-0 items-center gap-1">
          {cliente && (
            <button
              type="button"
              onClick={() => onSelect(null)}
              className="rounded p-1 text-slate-400 hover:bg-slate-100 hover:text-slate-700"
              title="Quitar cliente"
            >
              <X className="h-4 w-4" />
            </button>
          )}
          <button
            type="button"
            onClick={() => setOpen(true)}
            className="rounded-lg border border-slate-300 px-2.5 py-1 text-xs font-medium text-slate-700 hover:bg-slate-50"
          >
            Buscar
          </button>
        </div>
      </div>
    );
  }

  return (
    <div className="space-y-2 rounded-lg border border-slate-200 p-3">
      <div className="flex items-center justify-between">
        <p className="text-sm font-semibold text-slate-800">Cliente</p>
        <button
          type="button"
          onClick={() => setOpen(false)}
          className="rounded p-1 text-slate-400 hover:bg-slate-100 hover:text-slate-700"
        >
          <X className="h-4 w-4" />
        </button>
      </div>

      {error && (
        <div className="rounded border border-rose-200 bg-rose-50 px-2 py-1.5 text-xs text-rose-700">
          {error}
        </div>
      )}

      {!showForm ? (
        <>
          <div className="relative">
            <Search className="pointer-events-none absolute left-2.5 top-2 h-4 w-4 text-slate-400" />
            <input
              autoFocus
              value={q}
              onChange={(e) => void buscar(e.target.value)}
              placeholder="Documento o nombre…"
              className="w-full rounded-lg border border-slate-300 py-1.5 pl-8 pr-2 text-sm"
            />
          </div>

          <div className="max-h-40 overflow-y-auto rounded-lg border border-slate-100">
            {buscando ? (
              <p className="px-3 py-2 text-xs text-slate-500">Buscando…</p>
            ) : resultados.length === 0 ? (
              <p className="px-3 py-2 text-xs text-slate-500">
                {q.trim().length < 2 ? 'Escribe al menos 2 caracteres.' : 'Sin resultados.'}
              </p>
            ) : (
              resultados.map((c) => (
                <button
                  key={c.id}
                  type="button"
                  onClick={() => {
                    onSelect(c);
                    setOpen(false);
                    setQ('');
                    setResultados([]);
                  }}
                  className="block w-full px-3 py-2 text-left text-sm hover:bg-emerald-50"
                >
                  <span className="font-medium text-slate-800">{c.nombre}</span>
                  <span className="ml-2 text-xs text-slate-500">
                    {c.tipoDocumento} {c.numeroDocumento}
                  </span>
                </button>
              ))
            )}
          </div>

          <button
            type="button"
            onClick={() => setShowForm(true)}
            className="inline-flex items-center gap-1 text-xs font-medium text-emerald-700 hover:text-emerald-800"
          >
            <UserPlus className="h-3.5 w-3.5" /> Crear cliente nuevo
          </button>
        </>
      ) : (
        <form onSubmit={crear} className="space-y-2">
          <div className="grid grid-cols-2 gap-2">
            <select
              value={form.tipoDocumento}
              onChange={(e) => setForm((prev) => ({ ...prev, tipoDocumento: e.target.value }))}
              className="rounded-lg border border-slate-300 px-2 py-1.5 text-sm"
            >
              <option value="CC">CC</option>
              <option value="NIT">NIT</option>
              <option value="CE">CE</option>
              <option value="PAS">PAS</option>
            </select>
            <input
              required
              placeholder="Número"
              value={form.numeroDocumento}
              onChange={(e) => setForm((prev) => ({ ...prev, numeroDocumento: e.target.value }))}
              className="rounded-lg border border-slate-300 px-2 py-1.5 text-sm"
            />
          </div>
          <input
            required
            placeholder="Nombre completo"
            value={form.nombre}
            onChange={(e) => setForm((prev) => ({ ...prev, nombre: e.target.value }))}
            className="w-full rounded-lg border border-slate-300 px-2 py-1.5 text-sm"
          />
          <div className="grid grid-cols-2 gap-2">
            <input
              placeholder="Teléfono"
              value={form.telefono ?? ''}
              onChange={(e) => setForm((prev) => ({ ...prev, telefono: e.target.value }))}
              className="rounded-lg border border-slate-300 px-2 py-1.5 text-sm"
            />
            <input
              type="email"
              placeholder="Correo"
              value={form.email ?? ''}
              onChange={(e) => setForm((prev) => ({ ...prev, email: e.target.value }))}
              className="rounded-lg border border-slate-300 px-2 py-1.5 text-sm"
            />
          </div>
          <div className="flex justify-end gap-2">
            <button
              type="button"
              onClick={() => setShowForm(false)}
              className="rounded-lg border border-slate-300 px-3 py-1.5 text-xs"
            >
              Volver
            </button>
            <button
              type="submit"
              disabled={saving}
              className="rounded-lg bg-emerald-600 px-3 py-1.5 text-xs font-semibold text-white hover:bg-emerald-700 disabled:opacity-50"
            >
              {saving ? 'Guardando…' : 'Guardar cliente'}
            </button>
          </div>
        </form>
      )}
    </div>
  );
}
