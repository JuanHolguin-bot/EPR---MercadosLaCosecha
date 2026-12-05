import { CheckCircle2, Printer, X } from 'lucide-react';
import type { Venta } from '../../types/ventas';

interface Props {
  venta: Venta;
  onClose: () => void;
}

const money = (value: number) =>
  value.toLocaleString('es-CO', { style: 'currency', currency: 'COP', minimumFractionDigits: 0 });

export function TicketVentaModal({ venta, onClose }: Props) {
  const fecha = new Date(venta.fechaHora).toLocaleString('es-CO');

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/40 p-4">
      <div className="max-h-[90vh] w-full max-w-md space-y-4 overflow-y-auto rounded-xl bg-white p-6 shadow-xl">
        <div className="flex items-start justify-between">
          <div className="flex items-center gap-2 text-emerald-700">
            <CheckCircle2 className="h-6 w-6" />
            <div>
              <h3 className="text-lg font-bold text-slate-900">Venta registrada</h3>
              <p className="text-xs text-slate-500">{venta.numeroFactura}</p>
            </div>
          </div>
          <button
            type="button"
            onClick={onClose}
            className="rounded p-1 text-slate-400 hover:bg-slate-100 hover:text-slate-700"
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        <div className="space-y-1 rounded-lg bg-slate-50 px-4 py-3 text-xs text-slate-600">
          <p><span className="font-medium text-slate-800">Sucursal:</span> {venta.sucursalNombre}</p>
          <p><span className="font-medium text-slate-800">Caja:</span> {venta.numeroCaja} · {venta.cajeroNombre}</p>
          <p><span className="font-medium text-slate-800">Cliente:</span> {venta.clienteNombre ?? 'Consumidor final'}</p>
          <p><span className="font-medium text-slate-800">Fecha:</span> {fecha}</p>
        </div>

        <div className="space-y-1.5">
          {venta.detalles.map((d) => (
            <div key={d.id} className="flex items-start justify-between gap-2 text-sm">
              <div className="min-w-0">
                <p className="truncate font-medium text-slate-800">{d.productoNombre}</p>
                <p className="text-xs text-slate-500">
                  {d.cantidad} {d.unidadMedida} × {money(d.precioUnitario)}
                </p>
              </div>
              <p className="shrink-0 font-medium text-slate-900">{money(d.subtotal)}</p>
            </div>
          ))}
        </div>

        <div className="space-y-1 border-t border-slate-200 pt-3 text-sm">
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
          <div className="flex justify-between text-slate-600">
            <span>Método de pago</span>
            <span>{venta.pagos[0]?.metodoPago ?? '—'}</span>
          </div>
        </div>

        <div className="flex gap-2 pt-1">
          <button
            type="button"
            onClick={() => window.print()}
            className="inline-flex flex-1 items-center justify-center gap-2 rounded-lg border border-slate-300 px-4 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50"
          >
            <Printer className="h-4 w-4" /> Imprimir
          </button>
          <button
            type="button"
            onClick={onClose}
            className="flex-1 rounded-lg bg-emerald-600 px-4 py-2 text-sm font-semibold text-white hover:bg-emerald-700"
          >
            Nueva venta
          </button>
        </div>
      </div>
    </div>
  );
}
