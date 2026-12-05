import { useEffect, useState } from 'react';
import { X } from 'lucide-react';
import { ventasApi } from '../../services/ventasApi';
import type { Venta } from '../../types/ventas';

interface Props {
  ventaId: number;
  onClose: () => void;
}

const money = (value: number) =>
  value.toLocaleString('es-CO', { style: 'currency', currency: 'COP', minimumFractionDigits: 0 });

export function VentaDetalleModal({ ventaId, onClose }: Props) {
  const [venta, setVenta] = useState<Venta | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    ventasApi
      .obtenerVenta(ventaId)
      .then(setVenta)
      .catch((err) => setError(err instanceof Error ? err.message : 'Error cargando la venta'));
  }, [ventaId]);

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/40 p-4">
      <div className="max-h-[90vh] w-full max-w-2xl space-y-4 overflow-y-auto rounded-xl bg-white p-6 shadow-xl">
        <div className="flex items-start justify-between">
          <div>
            <h3 className="text-lg font-bold text-slate-900">Factura {venta?.numeroFactura ?? '…'}</h3>
            <p className="text-xs text-slate-500">Detalle de la venta y sus pagos.</p>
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

        {!venta ? (
          <p className="py-8 text-center text-sm text-slate-500">Cargando factura…</p>
        ) : (
          <>
            <div className="grid grid-cols-2 gap-2 rounded-lg bg-slate-50 px-4 py-3 text-xs text-slate-600">
              <p><span className="font-medium text-slate-800">Sucursal:</span> {venta.sucursalNombre}</p>
              <p><span className="font-medium text-slate-800">Caja:</span> {venta.numeroCaja}</p>
              <p><span className="font-medium text-slate-800">Cajero:</span> {venta.cajeroNombre}</p>
              <p><span className="font-medium text-slate-800">Cliente:</span> {venta.clienteNombre ?? 'Consumidor final'}</p>
              <p className="col-span-2">
                <span className="font-medium text-slate-800">Fecha:</span>{' '}
                {new Date(venta.fechaHora).toLocaleString('es-CO')}
              </p>
            </div>

            <div className="overflow-hidden rounded-lg border border-slate-200">
              <table className="min-w-full divide-y divide-slate-200 text-sm">
                <thead className="bg-slate-50 text-left text-xs font-semibold uppercase text-slate-600">
                  <tr>
                    <th className="px-3 py-2">Producto</th>
                    <th className="px-3 py-2 text-right">Cantidad</th>
                    <th className="px-3 py-2 text-right">Precio</th>
                    <th className="px-3 py-2 text-right">IVA</th>
                    <th className="px-3 py-2 text-right">Total</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {venta.detalles.map((d) => (
                    <tr key={d.id}>
                      <td className="px-3 py-2 font-medium text-slate-800">
                        {d.productoNombre}
                        <span className="ml-1 text-xs text-slate-500">({d.unidadMedida})</span>
                      </td>
                      <td className="px-3 py-2 text-right">{d.cantidad}</td>
                      <td className="px-3 py-2 text-right">{money(d.precioUnitario)}</td>
                      <td className="px-3 py-2 text-right text-slate-600">{d.porcentajeImpuesto}%</td>
                      <td className="px-3 py-2 text-right font-semibold">{money(d.subtotal)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>

            <div className="space-y-1 rounded-lg bg-slate-50 px-4 py-3 text-sm">
              <div className="flex justify-between text-slate-600">
                <span>Subtotal (sin IVA)</span>
                <span>{money(venta.subtotal)}</span>
              </div>
              <div className="flex justify-between text-slate-600">
                <span>IVA</span>
                <span>{money(venta.totalImpuestos)}</span>
              </div>
              <div className="flex justify-between text-base font-bold text-slate-900">
                <span>Total</span>
                <span>{money(venta.total)}</span>
              </div>
              <div className="flex justify-between border-t border-slate-200 pt-1 text-xs text-slate-600">
                <span>Pago</span>
                <span>
                  {venta.pagos.map((p) => `${p.metodoPago} · ${money(p.monto)} (${p.estado})`).join(', ')}
                </span>
              </div>
            </div>
          </>
        )}
      </div>
    </div>
  );
}
