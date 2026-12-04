import { useState } from 'react';
import { X } from 'lucide-react';
import { abastecimientoApi } from '../../services/abastecimientoApi';
import type { OrdenCompra } from '../../types/abastecimiento';

interface Props {
  orden: OrdenCompra;
  onClose: () => void;
  onReceived: () => Promise<void>;
}

export function RecibirOrdenModal({ orden, onClose, onReceived }: Props) {
  const [cantidades, setCantidades] = useState<Record<number, string>>(() => {
    const init: Record<number, string> = {};
    orden.detalles.forEach((d) => {
      init[d.id] = String(d.cantidadPendiente);
    });
    return init;
  });
  const [observaciones, setObservaciones] = useState('');
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const confirmar = async (e: React.FormEvent) => {
    e.preventDefault();
    setSaving(true);
    setError(null);
    try {
      await abastecimientoApi.recibirOrden(orden.id, {
        observacionesRecepcion: observaciones,
        detalles: orden.detalles.map((d) => ({
          detalleId: d.id,
          cantidadEntrega: Number(cantidades[d.id] ?? 0),
        })),
      });
      await onReceived();
      onClose();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error confirmando recepción');
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/40 p-4">
      <form onSubmit={confirmar} className="max-h-[90vh] w-full max-w-2xl space-y-4 overflow-y-auto rounded-xl bg-white p-6 shadow-xl">
        <div className="flex items-start justify-between">
          <div>
            <h3 className="text-lg font-bold text-slate-900">Recibir mercancía</h3>
            <p className="text-xs text-slate-500">{orden.codigoOrden} · {orden.proveedorRazonSocial} → {orden.sucursalDestinoNombre}</p>
          </div>
          <button type="button" onClick={onClose} className="rounded p-1 text-slate-400 hover:bg-slate-100 hover:text-slate-700">
            <X className="h-5 w-5" />
          </button>
        </div>

        {error && <div className="rounded-lg border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">{error}</div>}

        <div className="overflow-hidden rounded-lg border border-slate-200">
          <table className="min-w-full divide-y divide-slate-200 text-sm">
            <thead className="bg-slate-50 text-left text-xs font-semibold uppercase text-slate-600">
              <tr>
                <th className="px-3 py-2">Producto</th>
                <th className="px-3 py-2 text-right">Solicitado</th>
                <th className="px-3 py-2 text-right">Recibido</th>
                <th className="px-3 py-2 text-right">Pendiente</th>
                <th className="px-3 py-2 text-right w-36">Esta entrega</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {orden.detalles.map((d) => (
                <tr key={d.id}>
                  <td className="px-3 py-2 font-medium text-slate-800">{d.productoNombre} <span className="text-xs text-slate-500">({d.unidadMedida})</span></td>
                  <td className="px-3 py-2 text-right">{d.cantidadSolicitada}</td>
                  <td className="px-3 py-2 text-right text-slate-600">{d.cantidadRecibida}</td>
                  <td className="px-3 py-2 text-right font-semibold text-amber-700">{d.cantidadPendiente}</td>
                  <td className="px-3 py-2">
                    <input
                      type="number"
                      step="0.001"
                      min="0"
                      max={d.cantidadPendiente}
                      required
                      value={cantidades[d.id] ?? ''}
                      onChange={(e) => setCantidades((prev) => ({ ...prev, [d.id]: e.target.value }))}
                      className="w-full rounded border border-slate-300 px-2 py-1 text-right text-sm"
                    />
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>

        <div>
          <label className="block text-xs font-medium text-slate-700">Observaciones de recepción</label>
          <textarea
            rows={3}
            value={observaciones}
            onChange={(e) => setObservaciones(e.target.value)}
            placeholder="Ej: Faltaron 2 unidades, producto en buen estado…"
            className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
          />
        </div>

        <div className="flex justify-end gap-2 pt-2">
          <button type="button" onClick={onClose} className="rounded-lg border border-slate-300 px-4 py-2 text-sm">Cancelar</button>
          <button type="submit" disabled={saving} className="rounded-lg bg-emerald-600 px-4 py-2 text-sm font-semibold text-white hover:bg-emerald-700 disabled:opacity-50">
            {saving ? 'Registrando…' : 'Confirmar Recepción'}
          </button>
        </div>
      </form>
    </div>
  );
}
