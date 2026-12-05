import { useState } from 'react';
import { LockKeyhole, Wallet } from 'lucide-react';
import { ventasApi } from '../../services/ventasApi';
import type { SesionCaja } from '../../types/ventas';

interface Props {
  onOpened: (sesion: SesionCaja) => void;
  cajeroNombre: string;
  sucursalNombre: string | null;
}

export function AperturaCaja({ onOpened, cajeroNombre, sucursalNombre }: Props) {
  const [numeroCaja, setNumeroCaja] = useState('CAJA-01');
  const [montoInicial, setMontoInicial] = useState('0');
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const abrir = async (e: React.FormEvent) => {
    e.preventDefault();
    setSaving(true);
    setError(null);
    try {
      const sesion = await ventasApi.abrirSesion({
        numeroCaja: numeroCaja.trim(),
        montoInicial: Number(montoInicial),
      });
      onOpened(sesion);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error abriendo la caja');
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="flex min-h-[70vh] items-center justify-center">
      <form
        onSubmit={abrir}
        className="w-full max-w-md space-y-5 rounded-xl border border-slate-200 bg-white p-8 shadow-sm"
      >
        <div className="flex items-center gap-3">
          <div className="flex h-11 w-11 items-center justify-center rounded-lg bg-emerald-600 text-white">
            <LockKeyhole className="h-5 w-5" />
          </div>
          <div>
            <h2 className="text-lg font-bold text-slate-900">Apertura de caja</h2>
            <p className="text-xs text-slate-500">
              {cajeroNombre} · {sucursalNombre ?? 'Sin sucursal'}
            </p>
          </div>
        </div>

        <p className="rounded-lg bg-slate-50 px-4 py-3 text-sm text-slate-600">
          Debes abrir una sesión de caja antes de registrar ventas.
        </p>

        {error && (
          <div className="rounded-lg border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">
            {error}
          </div>
        )}

        <div>
          <label className="block text-xs font-medium text-slate-700">Número de caja</label>
          <input
            required
            maxLength={20}
            value={numeroCaja}
            onChange={(e) => setNumeroCaja(e.target.value)}
            className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
            placeholder="CAJA-01"
          />
        </div>

        <div>
          <label className="block text-xs font-medium text-slate-700">Monto inicial en efectivo</label>
          <div className="relative mt-1">
            <Wallet className="pointer-events-none absolute left-3 top-2.5 h-4 w-4 text-slate-400" />
            <input
              required
              type="number"
              min="0"
              step="0.01"
              value={montoInicial}
              onChange={(e) => setMontoInicial(e.target.value)}
              className="w-full rounded-lg border border-slate-300 py-2 pl-9 pr-3 text-sm"
            />
          </div>
        </div>

        <button
          type="submit"
          disabled={saving}
          className="w-full rounded-lg bg-emerald-600 px-4 py-2.5 text-sm font-semibold text-white hover:bg-emerald-700 disabled:opacity-50"
        >
          {saving ? 'Abriendo…' : 'Abrir caja'}
        </button>
      </form>
    </div>
  );
}
