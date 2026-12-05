export interface AnaliticaFiltros {
  desde: string;
  hasta: string;
  sucursalId: number | null;
  categoriaId: number | null;
  proveedorId: number | null;
  diasInactividad: number;
}

export interface VentaPorSucursal {
  sucursalId: number;
  nombre: string;
  total: number;
  facturas: number;
}

export interface KpiVentas {
  total: number;
  facturas: number;
  porSucursal: VentaPorSucursal[];
}

export interface PuntoTendencia {
  fecha: string;
  total: number;
  facturas: number;
  ticketPromedio: number;
}

export interface KpiTicketPromedio {
  valor: number;
  tendencia: PuntoTendencia[];
}

export interface ProductoRiesgo {
  sucursalId: number;
  sucursal: string;
  productoId: number;
  producto: string;
  categoria: string;
  stockActual: number;
  stockMinimo: number;
  faltante: number;
}

export interface KpiAgotamiento {
  porcentaje: number;
  alerta: 'ROJO' | 'AMARILLO' | 'VERDE' | string;
  totalProductos: number;
  productosEnRiesgo: number;
  topRiesgo: ProductoRiesgo[];
}

export interface CategoriaInmovilizada {
  categoria: string;
  capital: number;
  productos: number;
}

export interface ProductoInmovilizado {
  sucursalId: number;
  sucursal: string;
  productoId: number;
  producto: string;
  categoria: string;
  stockActual: number;
  costoPromedio: number;
  capital: number;
  fechaUltimaVenta: string | null;
}

export interface KpiBajaRotacion {
  capitalInmovilizado: number;
  productosSinRotacion: number;
  diasInactividad: number;
  porCategoria: CategoriaInmovilizada[];
  detalle: ProductoInmovilizado[];
}

export interface MargenCategoria {
  categoria: string;
  ventas: number;
  costo: number;
  margenPorcentaje: number;
}

export interface KpiMargen {
  ventasBase: number;
  costoVentas: number;
  porcentaje: number;
  porCategoria: MargenCategoria[];
}

export interface ProveedorCumplimiento {
  proveedorId: number;
  razonSocial: string;
  recibidas: number;
  aTiempo: number;
  cumplimiento: number;
}

export interface KpiProveedores {
  cumplimiento: number;
  ordenesRecibidas: number;
  ordenesATiempo: number;
  porProveedor: ProveedorCumplimiento[];
}

export interface DashboardResponse {
  filtros: AnaliticaFiltros;
  generadoEn: string;
  ventas: KpiVentas;
  ticketPromedio: KpiTicketPromedio;
  agotamiento: KpiAgotamiento;
  bajaRotacion: KpiBajaRotacion;
  margen: KpiMargen;
  proveedores: KpiProveedores;
}

export interface DashboardQuery {
  desde?: string;
  hasta?: string;
  sucursalId?: number | null;
  categoriaId?: number | null;
  proveedorId?: number | null;
  diasInactividad?: number;
}
