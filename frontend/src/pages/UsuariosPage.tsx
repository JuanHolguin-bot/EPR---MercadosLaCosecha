import { useEffect, useState, type FormEvent } from 'react';
import { Pencil, Plus, Trash2, X } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { apiRequest } from '../services/api';
import type {
  ActualizarUsuarioPayload,
  CrearUsuarioPayload,
  RolUsuario,
  Sucursal,
  Usuario,
} from '../types/auth';

const ALL_ROLES: RolUsuario[] = ['CAJERO', 'JEFE_SUCURSAL', 'JEFE_COMPRAS', 'GERENCIA'];

export function UsuariosPage() {
  const { usuario: actor } = useAuth();
  const isGerencia = actor?.rol === 'GERENCIA';

  const [usuarios, setUsuarios] = useState<Usuario[]>([]);
  const [sucursales, setSucursales] = useState<Sucursal[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const [modalOpen, setModalOpen] = useState(false);
  const [editing, setEditing] = useState<Usuario | null>(null);

  const [nombre, setNombre] = useState('');
  const [nombreUsuario, setNombreUsuario] = useState('');
  const [password, setPassword] = useState('');
  const [rol, setRol] = useState<RolUsuario>('CAJERO');
  const [sucursalId, setSucursalId] = useState<string>('');
  const [saving, setSaving] = useState(false);

  const loadData = async () => {
    setLoading(true);
    setError(null);
    try {
      const [usersData, sucursalesData] = await Promise.all([
        apiRequest<Usuario[]>('/api/usuarios'),
        apiRequest<Sucursal[]>('/api/sucursales'),
      ]);
      setUsuarios(usersData);
      setSucursales(sucursalesData);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Error al cargar usuarios');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadData();
  }, []);

  const openCreateModal = () => {
    setEditing(null);
    setNombre('');
    setNombreUsuario('');
    setPassword('');
    setRol('CAJERO');
    setSucursalId(isGerencia ? '' : String(actor?.sucursalId ?? ''));
    setModalOpen(true);
  };

  const openEditModal = (user: Usuario) => {
    setEditing(user);
    setNombre(user.nombre);
    setNombreUsuario(user.nombreUsuario);
    setPassword('');
    setRol(user.rol);
    setSucursalId(user.sucursalId ? String(user.sucursalId) : '');
    setModalOpen(true);
  };

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    setSaving(true);
    setError(null);
    try {
      const parsedSucursal = sucursalId ? Number(sucursalId) : null;
      if (editing) {
        const payload: ActualizarUsuarioPayload = {
          nombre,
          rol: isGerencia ? rol : 'CAJERO',
          sucursalId: isGerencia ? parsedSucursal : actor?.sucursalId ?? null,
          ...(password.trim() ? { password } : {}),
        };
        await apiRequest<Usuario>(`/api/usuarios/${editing.id}`, {
          method: 'PUT',
          body: JSON.stringify(payload),
        });
      } else {
        const payload: CrearUsuarioPayload = {
          nombre,
          nombreUsuario,
          password,
          rol: isGerencia ? rol : 'CAJERO',
          sucursalId: isGerencia ? parsedSucursal : actor?.sucursalId ?? null,
        };
        await apiRequest<Usuario>('/api/usuarios', {
          method: 'POST',
          body: JSON.stringify(payload),
        });
      }
      setModalOpen(false);
      await loadData();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'No se pudo guardar el usuario');
    } finally {
      setSaving(false);
    }
  };

  const handleDelete = async (user: Usuario) => {
    if (!window.confirm(`¿Eliminar al usuario ${user.nombreUsuario}?`)) return;
    setError(null);
    try {
      await apiRequest<void>(`/api/usuarios/${user.id}`, { method: 'DELETE' });
      await loadData();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'No se pudo eliminar el usuario');
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Gestión de Usuarios</h1>
          <p className="text-sm text-slate-500">
            {isGerencia
              ? 'Administración global de empleados y sucursales'
              : `Cajeros asignados a ${actor?.sucursalNombre ?? 'tu sucursal'}`}
          </p>
        </div>

        <button
          onClick={openCreateModal}
          className="inline-flex items-center gap-2 rounded-lg bg-emerald-600 px-4 py-2 text-sm font-semibold text-white hover:bg-emerald-700"
        >
          <Plus className="h-4 w-4" />
          Nuevo usuario
        </button>
      </div>

      {error && (
        <div className="rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">
          {error}
        </div>
      )}

      <div className="overflow-hidden rounded-xl border border-slate-200 bg-white">
        <table className="min-w-full divide-y divide-slate-200 text-sm">
          <thead className="bg-slate-50 text-left text-xs font-semibold uppercase tracking-wider text-slate-500">
            <tr>
              <th className="px-4 py-3">Nombre</th>
              <th className="px-4 py-3">Usuario</th>
              <th className="px-4 py-3">Rol</th>
              <th className="px-4 py-3">Sucursal</th>
              <th className="px-4 py-3 text-right">Acciones</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100">
            {loading ? (
              <tr>
                <td colSpan={5} className="px-4 py-8 text-center text-slate-500">
                  Cargando usuarios...
                </td>
              </tr>
            ) : usuarios.length === 0 ? (
              <tr>
                <td colSpan={5} className="px-4 py-8 text-center text-slate-500">
                  No hay usuarios registrados en este alcance.
                </td>
              </tr>
            ) : (
              usuarios.map((user) => (
                <tr key={user.id} className="hover:bg-slate-50">
                  <td className="px-4 py-3 font-medium text-slate-900">{user.nombre}</td>
                  <td className="px-4 py-3 text-slate-600">{user.nombreUsuario}</td>
                  <td className="px-4 py-3">
                    <span className="inline-flex rounded-full bg-emerald-50 px-2.5 py-0.5 text-xs font-medium text-emerald-700">
                      {user.rol}
                    </span>
                  </td>
                  <td className="px-4 py-3 text-slate-600">
                    {user.sucursalNombre ?? 'Global'}
                  </td>
                  <td className="px-4 py-3 text-right">
                    <div className="inline-flex gap-2">
                      <button
                        onClick={() => openEditModal(user)}
                        className="rounded p-1.5 text-slate-500 hover:bg-slate-100 hover:text-slate-900"
                        title="Editar"
                      >
                        <Pencil className="h-4 w-4" />
                      </button>
                      {actor?.id !== user.id && (
                        <button
                          onClick={() => handleDelete(user)}
                          className="rounded p-1.5 text-slate-500 hover:bg-red-50 hover:text-red-600"
                          title="Eliminar"
                        >
                          <Trash2 className="h-4 w-4" />
                        </button>
                      )}
                    </div>
                  </td>
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>

      {modalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/40 p-4">
          <div className="w-full max-w-md rounded-2xl bg-white p-6 shadow-xl">
            <div className="mb-4 flex items-center justify-between">
              <h2 className="text-lg font-bold text-slate-900">
                {editing ? 'Editar usuario' : 'Crear usuario'}
              </h2>
              <button
                onClick={() => setModalOpen(false)}
                className="rounded p-1 text-slate-400 hover:bg-slate-100 hover:text-slate-700"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            <form onSubmit={handleSubmit} className="space-y-4">
              <div>
                <label className="mb-1 block text-sm font-medium text-slate-700">Nombre</label>
                <input
                  type="text"
                  required
                  value={nombre}
                  onChange={(e) => setNombre(e.target.value)}
                  className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                />
              </div>

              {!editing && (
                <div>
                  <label className="mb-1 block text-sm font-medium text-slate-700">
                    Nombre de usuario
                  </label>
                  <input
                    type="text"
                    required
                    minLength={3}
                    value={nombreUsuario}
                    onChange={(e) => setNombreUsuario(e.target.value)}
                    className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                  />
                </div>
              )}

              <div>
                <label className="mb-1 block text-sm font-medium text-slate-700">
                  {editing ? 'Nueva contraseña (opcional)' : 'Contraseña'}
                </label>
                <input
                  type="password"
                  required={!editing}
                  minLength={6}
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                />
              </div>

              {isGerencia && (
                <>
                  <div>
                    <label className="mb-1 block text-sm font-medium text-slate-700">Rol</label>
                    <select
                      value={rol}
                      onChange={(e) => setRol(e.target.value as RolUsuario)}
                      className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                    >
                      {ALL_ROLES.map((r) => (
                        <option key={r} value={r}>
                          {r}
                        </option>
                      ))}
                    </select>
                  </div>

                  <div>
                    <label className="mb-1 block text-sm font-medium text-slate-700">
                      Sucursal
                    </label>
                    <select
                      value={sucursalId}
                      required={rol === 'CAJERO' || rol === 'JEFE_SUCURSAL'}
                      onChange={(e) => setSucursalId(e.target.value)}
                      className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                    >
                      <option value="">Global (Sin sucursal específica)</option>
                      {sucursales.map((s) => (
                        <option key={s.id} value={s.id}>
                          {s.nombre}
                        </option>
                      ))}
                    </select>
                  </div>
                </>
              )}

              <div className="flex justify-end gap-2 pt-2">
                <button
                  type="button"
                  onClick={() => setModalOpen(false)}
                  className="rounded-lg border border-slate-300 px-4 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50"
                >
                  Cancelar
                </button>
                <button
                  type="submit"
                  disabled={saving}
                  className="rounded-lg bg-emerald-600 px-4 py-2 text-sm font-semibold text-white hover:bg-emerald-700 disabled:opacity-60"
                >
                  {saving ? 'Guardando...' : 'Guardar'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
