import { useEffect, useMemo, useState } from 'react';
import { Banknote, LogOut, ShoppingBag, Store } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { ventasApi } from '../services/ventasApi';
import type { Cliente, MetodoPago, ProductoPos, SesionCaja, Venta } from '../types/ventas';
import { AperturaCaja } from '../components/pos/AperturaCaja';
import { CarritoVenta, type CartItem } from '../components/pos/CarritoVenta';
import { CierreCajaModal } from '../components/pos/CierreCajaModal';
import { ProductoBuscador } from '../components/pos/ProductoBuscador';
import { TicketVentaModal } from '../components/pos/TicketVentaModal';

const money = (value: number) =>
  value.toLocaleString('es-CO', { style: 'currency', currency: 'COP', minimumFractionDigits: 0 });

export function PosPage() {
  const { usuario } = useAuth();
  const [sesion, setSesion] = useState<SesionCaja | undefined>(undefined);
  const [loading, setLoading] = useState(true);
  const [errorCarga, setErrorCarga] = useState<string | null>(null);

  const [items, setItems] = useState<CartItem[]>([]);
  const [cliente, setCliente] = useState<Cliente | null>(null);
  const [metodoPago, setMetodoPago] = useState<MetodoPago>('EFECTIVO');
  const [referencia, setReferencia] = useState('');
  const [cobrando, setCobrando] = useState(false);
  const [errorVenta, setErrorVenta] = useState<string | null>(null);

  const [showCierre, setShowCierre] = useState(false);
  const [venta, setVenta] = useState<Venta | null>(null);

  const cargarSesion = async () => {
    setLoading(true);
    try {
      const actual = await ventasApi.sesionActual();
      setSesion(actual);
      setErrorCarga(null);
    } catch (err) {
      setErrorCarga(err instanceof Error ? err.message : 'Error consultando la caja');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void cargarSesion();
  }, []);

  const enCarrito = useMemo(() => {
    const mapa: Record<number, number> = {};
    items.forEach((item) => {
      mapa[item.producto.id] = item.cantidad;
    });
    return mapa;
  }, [items]);

  const agregarProducto = (producto: ProductoPos) => {
    setErrorVenta(null);
    setItems((prev) => {
      const existente = prev.find((item) => item.producto.id === producto.id);
      if (existente) {
        if (existente.cantidad >= producto.stockActual) return prev;
        return prev.map((item) =>
          item.producto.id === producto.id ? { ...item, cantidad: item.cantidad + 1 } : item,
        );
      }
      return [...prev, { producto, cantidad: 1 }];
    });
  };

  const actualizarCantidad = (productoId: number, cantidad: number) => {
    setItems((prev) =>
      prev
        .map((item) => {
          if (item.producto.id !== productoId) return item;
          const limitada = Math.min(Math.max(cantidad, 0), item.producto.stockActual);
          return { ...item, cantidad: limitada };
        })
        .filter((item) => item.cantidad > 0),
    );
  };

  const quitarProducto = (productoId: number) => {
    setItems((prev) => prev.filter((item) => item.producto.id !== productoId));
  };

  const cobrar = async () => {
    if (items.length === 0) return;
    setCobrando(true);
    setErrorVenta(null);
    try {
      const registrada = await ventasApi.registrarVenta({
        clienteId: cliente?.id ?? null,
        metodoPago,
        referenciaPasarela: metodoPago === 'EFECTIVO' ? null : referencia.trim() || null,
        items: items.map((item) => ({
          productoId: item.producto.id,
          cantidad: item.cantidad,
        })),
      });
      setVenta(registrada);
      setItems([]);
      setCliente(null);
      setReferencia('');
      setMetodoPago('EFECTIVO');
      await cargarSesion();
    } catch (err) {
      setErrorVenta(err instanceof Error ? err.message : 'Error registrando la venta');
    } finally {
      setCobrando(false);
    }
  };

  if (loading) {
    return <div className="py-20 text-center text-sm text-slate-500">Consultando caja…</div>;
  }

  if (errorCarga) {
    return (
      <div className="rounded-lg border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">
        {errorCarga}
      </div>
    );
  }

  if (!sesion) {
    return (
      <div className="space-y-4">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Punto de Venta</h1>
          <p className="text-sm text-slate-500">Apertura de sesión de caja.</p>
        </div>
        <AperturaCaja
          onOpened={(nueva) => setSesion(nueva)}
          cajeroNombre={usuario?.nombre ?? ''}
          sucursalNombre={usuario?.sucursalNombre ?? null}
        />
      </div>
    );
  }

  return (
    <div className="flex h-[calc(100vh-3rem)] flex-col gap-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Punto de Venta</h1>
          <p className="text-sm text-slate-500">
            {sesion.numeroCaja} · {sesion.sucursalNombre} · {sesion.cajeroNombre}
          </p>
        </div>
        <div className="flex items-center gap-2">
          <span className="inline-flex items-center gap-1.5 rounded-full bg-emerald-100 px-3 py-1 text-xs font-semibold text-emerald-700">
            <Store className="h-3.5 w-3.5" /> Caja abierta
          </span>
          <span className="inline-flex items-center gap-1.5 rounded-full bg-slate-100 px-3 py-1 text-xs font-medium text-slate-600">
            <Banknote className="h-3.5 w-3.5" /> Inicial {money(sesion.montoInicial)}
          </span>
          <button
            type="button"
            onClick={() => setShowCierre(true)}
            className="inline-flex items-center gap-1.5 rounded-lg border border-rose-300 px-3 py-1.5 text-xs font-semibold text-rose-700 hover:bg-rose-50"
          >
            <LogOut className="h-3.5 w-3.5" /> Cerrar caja
          </button>
        </div>
      </div>

      <div className="grid min-h-0 flex-1 grid-cols-1 gap-4 lg:grid-cols-[1fr_380px]">
        <section className="flex min-h-0 flex-col rounded-xl border border-slate-200 bg-white p-4 shadow-sm">
          <div className="mb-3 flex items-center gap-2 text-sm font-semibold text-slate-700">
            <ShoppingBag className="h-4 w-4" /> Productos
          </div>
          <div className="min-h-0 flex-1">
            <ProductoBuscador enCarrito={enCarrito} onAdd={agregarProducto} />
          </div>
        </section>

        <aside className="flex min-h-0 flex-col rounded-xl border border-slate-200 bg-white p-4 shadow-sm">
          <CarritoVenta
            items={items}
            cliente={cliente}
            metodoPago={metodoPago}
            referencia={referencia}
            cobrando={cobrando}
            error={errorVenta}
            onCantidad={actualizarCantidad}
            onRemove={quitarProducto}
            onSelectCliente={setCliente}
            onMetodoPago={setMetodoPago}
            onReferencia={setReferencia}
            onCobrar={() => void cobrar()}
          />
        </aside>
      </div>

      {showCierre && (
        <CierreCajaModal
          sesion={sesion}
          onClose={() => setShowCierre(false)}
          onClosed={() => {
            setShowCierre(false);
            setSesion(undefined);
            setItems([]);
          }}
        />
      )}

      {venta && <TicketVentaModal venta={venta} onClose={() => setVenta(null)} />}
    </div>
  );
}
