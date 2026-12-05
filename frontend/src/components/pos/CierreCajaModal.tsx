import { useState } from 'react';
import { X } from 'lucide-react';
import { ventasApi } from '../../services/ventasApi';
import type { SesionCaja } from '../../types/ventas';

interface Props {
  sesion: SesionCaja;
  onClose: () => void;
  onClosed: (sesion: SesionCaja) => void;
}

const money = (value: number) =>
  value.toLocaleString('es-CO', { style: 'currency', currency: 'COP', minimumFractionDigits: 0 });

export function CierreCajaModal({ sesion, onClose, onClosed }: Props) {
  const [efectivoDeclarado, setEfectivoDeclarado] = useState(String(sesion.efectivoSistema));
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const diferencia = Number(efectivoDeclarado || 0) - sesion.efectivoSistema;

  const cerrar = async (e: React.FormEvent) => {
    e.preventDefault();
    setSaving(true);
    setError(null);
    try {
      const cerrada = await ventasApi.cerrarSesion(sesion.id, {
        efectivoDeclarado: Number(efectivoDeclarado),
      });
      onClosed(cerrada);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error cerrando la caja');
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/40 p-4">
      <form
        onSubmit={cerrar}
        className="w-full max-w-lg space-y-4 rounded-xl bg-white p-6 shadow-xl"
      >
        <div className="flex items-start justify-between">
          <div>
            <h3 className="text-lg font-bold text-slate-900">Cierre de caja</h3>
            <p className="text-xs text-slate-500">
              {sesion.numeroCaja} · {sesion.sucursalNombre} · {sesion.cajeroNombre}
            </p>
          </div>
          <button
            type="button"
            onClick={onClose}
            className="rounded p-1 text-slate-400 hover:bg-slate-100 hover:text-slate-700"
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        {error && (
          <div className="rounded-lg border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">
            {error}
          </div>
        )}

        <div className="grid grid-cols-2 gap-3 text-sm">
          <div className="rounded-lg bg-slate-50 px-4 py-3">
            <p className="text-xs text-slate-500">Ventas de la sesión</p>
            <p className="font-semibold text-slate-900">{sesion.cantidadVentas}</p>
          </div>
          <div className="rounded-lg bg-slate-50 px-4 py-3">
            <p className="text-xs text-slate-500">Total vendido</p>
            <p className="font-semibold text-slate-900">{money(sesion.totalVentas)}</p>
          </div>
          <div className="rounded-lg bg-slate-50 px-4 py-3">
            <p className="text-xs text-slate-500">Monto inicial</p>
            <p className="font-semibold text-slate-900">{money(sesion.montoInicial)}</p>
          </div>
          <div className="rounded-lg bg-slate-50 px-4 py-3">
            <p className="text-xs text-slate-500">Efectivo sistema</p>
            <p className="font-semibold text-slate-900">{money(sesion.efectivoSistema)}</p>
          </div>
          <div className="rounded-lg bg-slate-50 px-4 py-3">
            <p className="text-xs text-slate-500">Digital sistema</p>
            <p className="font-semibold text-slate-900">{money(sesion.digitalSistema)}</p>
          </div>
          <div className="rounded-lg bg-slate-50 px-4 py-3">
            <p className="text-xs text-slate-500">Diferencia estimada</p>
            <p className={`font-semibold ${diferencia === 0 ? 'text-emerald-700' : 'text-rose-700'}`}>
              {money(diferencia)}
            </p>
          </div>
        </div>

        <div>
          <label className="block text-xs font-medium text-slate-700">
            Efectivo declarado (contado físicamente)
          </label>
          <input
            required
            type="number"
            min="0"
            step="0.01"
            value={efectivoDeclarado}
            onChange={(e) => setEfectivoDeclarado(e.target.value)}
            className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
          />
          <p className="mt-1 text-xs text-slate-500">
            El sistema calcula la diferencia contra {money(sesion.efectivoSistema)}.
          </p>
        </div>

        <div className="flex justify-end gap-2 pt-2">
          <button type="button" onClick={onClose} className="rounded-lg border border-slate-300 px-4 py-2 text-sm">
            Cancelar
          </button>
          <button
            type="submit"
            disabled={saving}
            className="rounded-lg bg-rose-600 px-4 py-2 text-sm font-semibold text-white hover:bg-rose-700 disabled:opacity-50"
          >
            {saving ? 'Cerrando…' : 'Confirmar cierre'}
          </button>
        </div>
      </form>
    </div>
  );
}
