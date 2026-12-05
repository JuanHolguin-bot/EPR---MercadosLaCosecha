import { apiRequest } from './api';
import type { Sucursal } from '../types/auth';
import type {
  AjusteInventarioPayload,
  AlertaInventario,
  Categoria,
  CategoriaPayload,
  CrearTrasladoPayload,
  EstadoTraslado,
  InventarioParametrosPayload,
  InventarioSucursal,
  MovimientoInventario,
  Producto,
  ProductoPayload,
  RecibirTrasladoPayload,
  TrasladoSucursal,
} from '../types/inventario';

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

export const inventarioApi = {
  listarSucursales: () => apiRequest<Sucursal[]>('/api/sucursales'),

  // Categorías
  listarCategorias: () => apiRequest<Categoria[]>('/api/categorias'),
  crearCategoria: (payload: CategoriaPayload) =>
    apiRequest<Categoria>('/api/categorias', { method: 'POST', body: JSON.stringify(payload) }),
  actualizarCategoria: (id: number, payload: CategoriaPayload) =>
    apiRequest<Categoria>(`/api/categorias/${id}`, { method: 'PUT', body: JSON.stringify(payload) }),
  eliminarCategoria: (id: number) =>
    apiRequest<void>(`/api/categorias/${id}`, { method: 'DELETE' }),

  // Productos
  listarProductos: (categoriaId?: number | null, q?: string) =>
    apiRequest<Producto[]>(`/api/productos${buildQuery({ categoriaId, q })}`),
  crearProducto: (payload: ProductoPayload) =>
    apiRequest<Producto>('/api/productos', { method: 'POST', body: JSON.stringify(payload) }),
  actualizarProducto: (id: number, payload: ProductoPayload) =>
    apiRequest<Producto>(`/api/productos/${id}`, { method: 'PUT', body: JSON.stringify(payload) }),
  eliminarProducto: (id: number) =>
    apiRequest<void>(`/api/productos/${id}`, { method: 'DELETE' }),

  // Inventario, Ajustes y Alertas
  listarInventario: (sucursalId?: number | null, categoriaId?: number | null) =>
    apiRequest<InventarioSucursal[]>(`/api/inventario${buildQuery({ sucursalId, categoriaId })}`),
  configurarParametros: (payload: InventarioParametrosPayload) =>
    apiRequest<InventarioSucursal>('/api/inventario/parametros', {
      method: 'PUT',
      body: JSON.stringify(payload),
    }),
  registrarAjuste: (payload: AjusteInventarioPayload) =>
    apiRequest<MovimientoInventario>('/api/inventario/ajustes', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),
  listarMovimientos: (sucursalId?: number | null, inventarioSucursalId?: number | null, q?: string, limite?: number) =>
    apiRequest<MovimientoInventario[]>(
      `/api/inventario/movimientos${buildQuery({ sucursalId, inventarioSucursalId, q, limite })}`,
    ),
  listarAlertas: (sucursalId?: number | null, categoriaId?: number | null, diasSinMovimiento = 30) =>
    apiRequest<AlertaInventario[]>(
      `/api/inventario/alertas${buildQuery({ sucursalId, categoriaId, diasSinMovimiento })}`,
    ),

  // Traslados
  listarTraslados: (estado?: EstadoTraslado | '') =>
    apiRequest<TrasladoSucursal[]>(`/api/traslados${buildQuery({ estado })}`),
  solicitarTraslado: (payload: CrearTrasladoPayload) =>
    apiRequest<TrasladoSucursal>('/api/traslados', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),
  autorizarTraslado: (id: number) =>
    apiRequest<TrasladoSucursal>(`/api/traslados/${id}/autorizar`, { method: 'POST' }),
  rechazarTraslado: (id: number) =>
    apiRequest<TrasladoSucursal>(`/api/traslados/${id}/rechazar`, { method: 'POST' }),
  despacharTraslado: (id: number) =>
    apiRequest<TrasladoSucursal>(`/api/traslados/${id}/despachar`, { method: 'POST' }),
  recibirTraslado: (id: number, payload: RecibirTrasladoPayload) =>
    apiRequest<TrasladoSucursal>(`/api/traslados/${id}/recibir`, {
      method: 'POST',
      body: JSON.stringify(payload),
    }),
};
