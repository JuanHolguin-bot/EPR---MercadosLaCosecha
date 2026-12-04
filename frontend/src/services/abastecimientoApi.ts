import { apiRequest } from './api';
import type {
  CrearOrdenCompraPayload,
  EstadoOrdenCompra,
  OrdenCompra,
  OrdenCompraResumen,
  ProductoProveedor,
  ProductoProveedorPayload,
  Proveedor,
  ProveedorPayload,
  RecibirOrdenCompraPayload,
} from '../types/abastecimiento';

function buildQuery(params: Record<string, string | number | undefined | null>): string {
  const sp = new URLSearchParams();
  Object.entries(params).forEach(([key, val]) => {
    if (val !== undefined && val !== null && val !== '') {
      sp.set(key, String(val));
    }
  });
  const q = sp.toString();
  return q ? `?${q}` : '';
}

export const abastecimientoApi = {
  // Proveedores
  listarProveedores: (q?: string) =>
    apiRequest<Proveedor[]>(`/api/proveedores${buildQuery({ q })}`),
  crearProveedor: (payload: ProveedorPayload) =>
    apiRequest<Proveedor>('/api/proveedores', { method: 'POST', body: JSON.stringify(payload) }),
  actualizarProveedor: (id: number, payload: ProveedorPayload) =>
    apiRequest<Proveedor>(`/api/proveedores/${id}`, {
      method: 'PUT',
      body: JSON.stringify(payload),
    }),
  eliminarProveedor: (id: number) =>
    apiRequest<void>(`/api/proveedores/${id}`, { method: 'DELETE' }),

  // Productos por proveedor
  listarProductosProveedor: (proveedorId: number) =>
    apiRequest<ProductoProveedor[]>(`/api/proveedores/${proveedorId}/productos`),
  asociarProductoProveedor: (proveedorId: number, payload: ProductoProveedorPayload) =>
    apiRequest<ProductoProveedor>(`/api/proveedores/${proveedorId}/productos`, {
      method: 'POST',
      body: JSON.stringify(payload),
    }),
  actualizarProductoProveedor: (
    proveedorId: number,
    productoId: number,
    payload: ProductoProveedorPayload,
  ) =>
    apiRequest<ProductoProveedor>(`/api/proveedores/${proveedorId}/productos/${productoId}`, {
      method: 'PUT',
      body: JSON.stringify(payload),
    }),
  eliminarProductoProveedor: (proveedorId: number, productoId: number) =>
    apiRequest<void>(`/api/proveedores/${proveedorId}/productos/${productoId}`, {
      method: 'DELETE',
    }),

  // Órdenes de compra
  listarOrdenes: (filtros: {
    estado?: EstadoOrdenCompra | '';
    sucursalId?: number | null;
    proveedorId?: number | null;
    q?: string;
  }) =>
    apiRequest<OrdenCompraResumen[]>(
      `/api/ordenes-compra${buildQuery({
        estado: filtros.estado,
        sucursalId: filtros.sucursalId,
        proveedorId: filtros.proveedorId,
        q: filtros.q,
      })}`,
    ),
  obtenerOrden: (id: number) => apiRequest<OrdenCompra>(`/api/ordenes-compra/${id}`),
  crearOrden: (payload: CrearOrdenCompraPayload) =>
    apiRequest<OrdenCompra>('/api/ordenes-compra', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),
  actualizarOrden: (id: number, payload: CrearOrdenCompraPayload) =>
    apiRequest<OrdenCompra>(`/api/ordenes-compra/${id}`, {
      method: 'PUT',
      body: JSON.stringify(payload),
    }),
  eliminarOrden: (id: number) =>
    apiRequest<void>(`/api/ordenes-compra/${id}`, { method: 'DELETE' }),
  enviarOrden: (id: number) =>
    apiRequest<OrdenCompra>(`/api/ordenes-compra/${id}/enviar`, { method: 'POST' }),
  cancelarOrden: (id: number) =>
    apiRequest<OrdenCompra>(`/api/ordenes-compra/${id}/cancelar`, { method: 'POST' }),
  recibirOrden: (id: number, payload: RecibirOrdenCompraPayload) =>
    apiRequest<OrdenCompra>(`/api/ordenes-compra/${id}/recibir`, {
      method: 'POST',
      body: JSON.stringify(payload),
    }),
};
