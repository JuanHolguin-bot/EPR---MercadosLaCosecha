import { CreditCard, Minus, Plus, Receipt, ShieldCheck, Trash2 } from 'lucide-react';
import type { Cliente, MetodoPago, ProductoPos } from '../../types/ventas';
import { ClienteSelector } from './ClienteSelector';

export interface CartItem {
  producto: ProductoPos;
  cantidad: number;
}

interface Props {
  items: CartItem[];
  cliente: Cliente | null;
  metodoPago: MetodoPago;
  referencia: string;
  cobrando: boolean;
  error: string | null;
  onCantidad: (productoId: number, cantidad: number) => void;
  onRemove: (productoId: number) => void;
  onSelectCliente: (cliente: Cliente | null) => void;
  onMetodoPago: (metodo: MetodoPago) => void;
  onReferencia: (referencia: string) => void;
  onCobrar: () => void;
}

const money = (value: number) =>
  value.toLocaleString('es-CO', { style: 'currency', currency: 'COP', minimumFractionDigits: 0 });

const METODOS: { value: MetodoPago; label: string }[] = [
  { value: 'EFECTIVO', label: 'Efectivo' },
  { value: 'TARJETA', label: 'Tarjeta' },
  { value: 'TRANSFERENCIA', label: 'Transferencia' },
  { value: 'QR', label: 'QR' },
];

export function CarritoVenta({
  items,
  cliente,
  metodoPago,
  referencia,
  cobrando,
  error,
  onCantidad,
  onRemove,
  onSelectCliente,
  onMetodoPago,
  onReferencia,
  onCobrar,
}: Props) {
  const totales = items.reduce(
    (acc, item) => {
      const totalLinea = Math.round(item.cantidad * item.producto.precioVenta * 100) / 100;
      const factor = 1 + item.producto.porcentajeImpuesto / 100;
      const base = Math.round((totalLinea / factor) * 100) / 100;
      return {
        total: acc.total + totalLinea,
        base: acc.base + base,
        impuesto: acc.impuesto + (totalLinea - base),
      };
    },
    { total: 0, base: 0, impuesto: 0 },
  );

  const cantidadTotal = items.reduce((acc, item) => acc + item.cantidad, 0);
  const ivaPorcentaje = items[0]?.producto.porcentajeImpuesto ?? 0;

  return (
    <div className="flex h-full flex-col gap-3">
      <div className="flex items-center justify-between">
        <h3 className="flex items-center gap-2 text-sm font-bold text-slate-900">
          <Receipt className="h-4 w-4" /> Carrito
        </h3>
        <span className="rounded-full bg-slate-100 px-2 py-0.5 text-xs font-medium text-slate-600">
          {cantidadTotal} ítems
        </span>
      </div>

      <div className="min-h-0 flex-1 space-y-2 overflow-y-auto">
        {items.length === 0 ? (
          <div className="flex h-full flex-col items-center justify-center gap-2 rounded-lg border border-dashed border-slate-300 py-10 text-center text-slate-400">
            <Receipt className="h-8 w-8" />
            <p className="text-sm">Agrega productos para iniciar la venta.</p>
          </div>
        ) : (
          items.map((item) => {
            const subtotal = Math.round(item.cantidad * item.producto.precioVenta * 100) / 100;
            return (
              <div
                key={item.producto.id}
                className="rounded-lg border border-slate-200 bg-white p-2.5"
              >
                <div className="flex items-start justify-between gap-2">
                  <div className="min-w-0">
                    <p className="truncate text-sm font-medium text-slate-900">
                      {item.producto.nombre}
                    </p>
                    <p className="text-xs text-slate-500">
                      {money(item.producto.precioVenta)} / {item.producto.unidadMedida}
                    </p>
                  </div>
                  <button
                    type="button"
                    onClick={() => onRemove(item.producto.id)}
                    className="rounded p-1 text-slate-400 hover:bg-rose-50 hover:text-rose-600"
                    title="Quitar"
                  >
                    <Trash2 className="h-4 w-4" />
                  </button>
                </div>
                <div className="mt-2 flex items-center justify-between">
                  <div className="inline-flex items-center rounded-lg border border-slate-300">
                    <button
                      type="button"
                      onClick={() => onCantidad(item.producto.id, item.cantidad - 1)}
                      className="px-2 py-1 text-slate-600 hover:bg-slate-100"
                    >
                      <Minus className="h-3.5 w-3.5" />
                    </button>
                    <input
                      type="number"
                      min={0.001}
                      step="0.001"
                      max={item.producto.stockActual}
                      value={item.cantidad}
                      onChange={(e) => onCantidad(item.producto.id, Number(e.target.value))}
                      className="w-16 border-x border-slate-200 px-1 py-1 text-center text-sm"
                    />
                    <button
                      type="button"
                      onClick={() => onCantidad(item.producto.id, item.cantidad + 1)}
                      disabled={item.cantidad >= item.producto.stockActual}
                      className="px-2 py-1 text-slate-600 hover:bg-slate-100 disabled:opacity-40"
                    >
                      <Plus className="h-3.5 w-3.5" />
                    </button>
                  </div>
                  <p className="text-sm font-semibold text-slate-900">{money(subtotal)}</p>
                </div>
              </div>
            );
          })
        )}
      </div>

      <ClienteSelector cliente={cliente} onSelect={onSelectCliente} />

      <div>
        <label className="block text-xs font-medium text-slate-700">Método de pago</label>
        <div className="mt-1 grid grid-cols-2 gap-2">
          {METODOS.map((m) => (
            <button
              key={m.value}
              type="button"
              onClick={() => onMetodoPago(m.value)}
              className={`flex items-center justify-center gap-1.5 rounded-lg border px-2 py-2 text-xs font-medium transition ${
                metodoPago === m.value
                  ? 'border-emerald-600 bg-emerald-50 text-emerald-700'
                  : 'border-slate-300 text-slate-600 hover:bg-slate-50'
              }`}
            >
              <CreditCard className="h-3.5 w-3.5" />
              {m.label}
            </button>
          ))}
        </div>
        {metodoPago !== 'EFECTIVO' && (
          <input
            value={referencia}
            onChange={(e) => onReferencia(e.target.value)}
            maxLength={100}
            placeholder="Referencia / comprobante (opcional)"
            className="mt-2 w-full rounded-lg border border-slate-300 px-3 py-1.5 text-sm"
          />
        )}
      </div>

      <div className="space-y-1 rounded-lg bg-slate-50 px-4 py-3 text-sm">
        <div className="flex justify-between text-slate-600">
          <span>Subtotal (sin IVA)</span>
          <span>{money(totales.base)}</span>
        </div>
        <div className="flex justify-between text-slate-600">
          <span>IVA ({ivaPorcentaje}%)</span>
          <span>{money(totales.impuesto)}</span>
        </div>
        <div className="flex justify-between border-t border-slate-200 pt-1 text-base font-bold text-slate-900">
          <span>Total</span>
          <span>{money(totales.total)}</span>
        </div>
      </div>

      {error && (
        <div className="rounded-lg border border-rose-200 bg-rose-50 px-3 py-2 text-xs text-rose-700">
          {error}
        </div>
      )}

      <button
        type="button"
        onClick={onCobrar}
        disabled={items.length === 0 || cobrando}
        className="flex w-full items-center justify-center gap-2 rounded-lg bg-emerald-600 px-4 py-3 text-sm font-bold text-white shadow-sm hover:bg-emerald-700 disabled:opacity-50"
      >
        <ShieldCheck className="h-4 w-4" />
        {cobrando ? 'Registrando venta…' : `Cobrar ${money(totales.total)}`}
      </button>
    </div>
  );
}
