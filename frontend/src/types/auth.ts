export type RolUsuario = 'CAJERO' | 'JEFE_SUCURSAL' | 'JEFE_COMPRAS' | 'GERENCIA';

export interface Usuario {
  id: number;
  nombre: string;
  nombreUsuario: string;
  rol: RolUsuario;
  sucursalId: number | null;
  sucursalNombre: string | null;
}

export interface Sucursal {
  id: number;
  nombre: string;
  direccion: string;
}

export interface LoginResponse {
  token: string;
  usuario: Usuario;
}

export interface CrearUsuarioPayload {
  nombre: string;
  nombreUsuario: string;
  password: string;
  rol: RolUsuario;
  sucursalId: number | null;
}

export interface ActualizarUsuarioPayload {
  nombre: string;
  password?: string;
  rol: RolUsuario;
  sucursalId: number | null;
}
