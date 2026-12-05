import { apiRequest } from './api';
import type {
  AbrirSesionCajaPayload,
  CerrarSesionCajaPayload,
  Cliente,
  ClientePayload,
  CrearVentaPayload,
  ProductoPos,
  SesionCaja,
  Venta,
  VentaResumen,
} from '../types/ventas';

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

export const ventasApi = {
  // Caja
  sesionActual: () => apiRequest<SesionCaja | undefined>('/api/sesiones-caja/actual'),
  abrirSesion: (payload: AbrirSesionCajaPayload) =>
    apiRequest<SesionCaja>('/api/sesiones-caja', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),
  cerrarSesion: (id: number, payload: CerrarSesionCajaPayload) =>
    apiRequest<SesionCaja>(`/api/sesiones-caja/${id}/cerrar`, {
      method: 'POST',
      body: JSON.stringify(payload),
    }),
  listarSesiones: (sucursalId?: number | null, desde?: string, hasta?: string, q?: string) =>
    apiRequest<SesionCaja[]>(`/api/sesiones-caja${buildQuery({ sucursalId, desde, hasta, q })}`),

  // POS
  buscarProductos: (q?: string) =>
    apiRequest<ProductoPos[]>(`/api/pos/productos${buildQuery({ q })}`),
  registrarVenta: (payload: CrearVentaPayload) =>
    apiRequest<Venta>('/api/ventas', { method: 'POST', body: JSON.stringify(payload) }),

  // Ventas (lectura)
  listarVentas: (sucursalId?: number | null, desde?: string, hasta?: string, q?: string) =>
    apiRequest<VentaResumen[]>(`/api/ventas${buildQuery({ sucursalId, desde, hasta, q })}`),
  obtenerVenta: (id: number) => apiRequest<Venta>(`/api/ventas/${id}`),

  // Clientes
  buscarClientes: (q: string) => apiRequest<Cliente[]>(`/api/clientes${buildQuery({ q })}`),
  crearCliente: (payload: ClientePayload) =>
    apiRequest<Cliente>('/api/clientes', { method: 'POST', body: JSON.stringify(payload) }),
};
