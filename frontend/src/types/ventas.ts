export type MetodoPago = 'EFECTIVO' | 'TARJETA' | 'TRANSFERENCIA' | 'QR';

export type EstadoSesionCaja = 'ABIERTA' | 'CERRADA';

export interface SesionCaja {
  id: number;
  numeroCaja: string;
  sucursalId: number;
  sucursalNombre: string;
  cajeroId: number;
  cajeroNombre: string;
  fechaApertura: string;
  fechaCierre: string | null;
  montoInicial: number;
  efectivoSistema: number;
  efectivoDeclarado: number | null;
  digitalSistema: number;
  diferencia: number | null;
  estado: EstadoSesionCaja;
  cantidadVentas: number;
  totalVentas: number;
}

export interface ProductoPos {
  id: number;
  nombre: string;
  categoriaNombre: string;
  unidadMedida: string;
  precioVenta: number;
  stockActual: number;
  porcentajeImpuesto: number;
  disponible: boolean;
}

export interface ItemVentaPayload {
  productoId: number;
  cantidad: number;
}

export interface CrearVentaPayload {
  clienteId: number | null;
  metodoPago: MetodoPago;
  referenciaPasarela?: string | null;
  items: ItemVentaPayload[];
}

export interface DetalleVenta {
  id: number;
  productoId: number;
  productoNombre: string;
  categoriaNombre: string;
  unidadMedida: string;
  cantidad: number;
  precioUnitario: number;
  porcentajeImpuesto: number;
  subtotal: number;
}

export interface PagoVenta {
  id: number;
  metodoPago: MetodoPago;
  monto: number;
  referenciaPasarela: string | null;
  estado: string;
}

export interface Venta {
  id: number;
  numeroFactura: string;
  sucursalId: number;
  sucursalNombre: string;
  sesionCajaId: number;
  numeroCaja: string;
  clienteId: number | null;
  clienteNombre: string | null;
  usuarioCajeroId: number;
  cajeroNombre: string;
  fechaHora: string;
  subtotal: number;
  totalImpuestos: number;
  total: number;
  detalles: DetalleVenta[];
  pagos: PagoVenta[];
}

export interface VentaResumen {
  id: number;
  numeroFactura: string;
  sucursalId: number;
  sucursalNombre: string;
  sesionCajaId: number;
  numeroCaja: string;
  clienteNombre: string | null;
  cajeroNombre: string;
  fechaHora: string;
  total: number;
  metodoPago: MetodoPago | null;
}

export interface Cliente {
  id: number;
  tipoDocumento: string;
  numeroDocumento: string;
  nombre: string;
  telefono: string | null;
  email: string | null;
  fechaPrimerVenta: string | null;
}

export interface ClientePayload {
  tipoDocumento: string;
  numeroDocumento: string;
  nombre: string;
  telefono?: string | null;
  email?: string | null;
}

export interface AbrirSesionCajaPayload {
  numeroCaja: string;
  montoInicial: number;
}

export interface CerrarSesionCajaPayload {
  efectivoDeclarado: number;
}
