export type EstadoOrdenCompra =
  | 'BORRADOR'
  | 'ENVIADA'
  | 'RECIBIDA_PARCIAL'
  | 'RECIBIDA_COMPLETA'
  | 'RETRASADA'
  | 'CANCELADA';

export interface Proveedor {
  id: number;
  nit: string;
  razonSocial: string;
  contactoNombre: string | null;
  telefono: string | null;
  email: string | null;
  productosAsociados: number;
}

export interface ProveedorPayload {
  nit: string;
  razonSocial: string;
  contactoNombre: string;
  telefono: string;
  email: string;
}

export interface ProductoProveedor {
  id: number;
  proveedorId: number;
  proveedorRazonSocial: string;
  productoId: number;
  productoNombre: string;
  unidadMedida: string;
  precioCompra: number;
  tiempoEntregaPactadoDias: number;
}

export interface ProductoProveedorPayload {
  productoId: number;
  precioCompra: number;
  tiempoEntregaPactadoDias: number;
}

export interface DetalleOrdenCompra {
  id: number;
  productoId: number;
  productoNombre: string;
  unidadMedida: string;
  cantidadSolicitada: number;
  cantidadRecibida: number;
  cantidadPendiente: number;
  costoUnitario: number;
  subtotal: number;
}

export interface OrdenCompraResumen {
  id: number;
  codigoOrden: string;
  proveedorId: number;
  proveedorRazonSocial: string;
  sucursalDestinoId: number;
  sucursalDestinoNombre: string;
  usuarioCompradorId: number;
  usuarioCompradorNombre: string;
  fechaEmision: string;
  fechaEntregaEstimada: string;
  fechaEntregaReal: string | null;
  estado: EstadoOrdenCompra;
  retrasada: boolean;
  total: number;
  totalItems: number;
}

export interface OrdenCompra {
  id: number;
  codigoOrden: string;
  proveedorId: number;
  proveedorRazonSocial: string;
  sucursalDestinoId: number;
  sucursalDestinoNombre: string;
  usuarioCompradorId: number;
  usuarioCompradorNombre: string;
  fechaEmision: string;
  fechaEntregaEstimada: string;
  fechaEntregaReal: string | null;
  estado: EstadoOrdenCompra;
  retrasada: boolean;
  observacionesRecepcion: string | null;
  total: number;
  detalles: DetalleOrdenCompra[];
}

export interface ItemOrdenCompraPayload {
  productoId: number;
  cantidadSolicitada: number;
  costoUnitario: number;
}

export interface CrearOrdenCompraPayload {
  proveedorId: number;
  sucursalDestinoId: number;
  fechaEntregaEstimada: string;
  detalles: ItemOrdenCompraPayload[];
}

export interface ItemRecepcionPayload {
  detalleId: number;
  cantidadEntrega: number;
}

export interface RecibirOrdenCompraPayload {
  observacionesRecepcion: string;
  detalles: ItemRecepcionPayload[];
}
