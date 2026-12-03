export type TipoMovimientoInventario =
  | 'ENTRADA_COMPRA'
  | 'SALIDA_VENTA'
  | 'MERMA'
  | 'VENCIMIENTO'
  | 'AJUSTE_CONTEO'
  | 'TRASLADO_ENTRADA'
  | 'TRASLADO_SALIDA';

export type EstadoTraslado =
  | 'SOLICITADO'
  | 'AUTORIZADO'
  | 'EN_TRANSITO'
  | 'RECIBIDO'
  | 'RECHAZADO';

export type TipoAlertaInventario = 'STOCK_MINIMO' | 'SOBRESTOCK' | 'BAJA_ROTACION';

export interface Categoria {
  id: number;
  nombre: string;
  descripcion: string | null;
}

export interface CategoriaPayload {
  nombre: string;
  descripcion: string;
}

export interface Producto {
  id: number;
  nombre: string;
  descripcion: string | null;
  categoriaId: number;
  categoriaNombre: string;
  unidadMedida: string;
  precioVenta: number;
  perecedero: boolean;
}

export interface ProductoPayload {
  nombre: string;
  descripcion: string;
  categoriaId: number;
  unidadMedida: string;
  precioVenta: number;
  perecedero: boolean;
}

export interface InventarioSucursal {
  id: number;
  sucursalId: number;
  sucursalNombre: string;
  productoId: number;
  productoNombre: string;
  categoriaId: number;
  categoriaNombre: string;
  unidadMedida: string;
  precioVenta: number;
  perecedero: boolean;
  stockActual: number;
  stockMinimo: number;
  stockMaximo: number;
  costoPromedio: number;
  fechaUltimaVenta: string | null;
}

export interface InventarioParametrosPayload {
  sucursalId: number | null;
  productoId: number;
  stockMinimo: number;
  stockMaximo: number;
  costoPromedio?: number;
  stockActual?: number;
}

export interface AjusteInventarioPayload {
  inventarioSucursalId: number;
  tipoMovimiento: 'MERMA' | 'VENCIMIENTO' | 'AJUSTE_CONTEO';
  cantidad: number;
  motivo: string;
}

export interface MovimientoInventario {
  id: number;
  inventarioSucursalId: number;
  sucursalId: number;
  sucursalNombre: string;
  productoId: number;
  productoNombre: string;
  usuarioId: number;
  usuarioNombre: string;
  tipoMovimiento: TipoMovimientoInventario;
  cantidad: number;
  stockAnterior: number;
  stockNuevo: number;
  motivo: string | null;
  fechaHora: string;
}

export interface AlertaInventario {
  inventarioSucursalId: number;
  sucursalId: number;
  sucursalNombre: string;
  productoId: number;
  productoNombre: string;
  categoriaNombre: string;
  unidadMedida: string;
  tipoAlerta: TipoAlertaInventario;
  stockActual: number;
  stockMinimo: number;
  stockMaximo: number;
  costoPromedio: number;
  valorInmovilizado: number;
  fechaUltimaVenta: string | null;
  diasSinMovimiento: number | null;
}

export interface DetalleTraslado {
  id: number;
  productoId: number;
  productoNombre: string;
  unidadMedida: string;
  cantidadSolicitada: number;
  cantidadRecibida: number;
}

export interface TrasladoSucursal {
  id: number;
  sucursalOrigenId: number;
  sucursalOrigenNombre: string;
  sucursalDestinoId: number;
  sucursalDestinoNombre: string;
  usuarioSolicitaId: number;
  usuarioSolicitaNombre: string;
  usuarioAutorizaId: number | null;
  usuarioAutorizaNombre: string | null;
  fechaSolicitud: string;
  fechaRecepcion: string | null;
  estado: EstadoTraslado;
  detalles: DetalleTraslado[];
}

export interface CrearTrasladoPayload {
  sucursalOrigenId: number;
  sucursalDestinoId?: number | null;
  detalles: { productoId: number; cantidadSolicitada: number }[];
}

export interface RecibirTrasladoPayload {
  detalles: { detalleId: number; cantidadRecibida: number }[];
}
