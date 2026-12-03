import { createContext, useContext, useEffect, useState, type ReactNode } from 'react';
import { apiRequest, getStoredToken, setStoredToken } from '../services/api';
import type { LoginResponse, Usuario } from '../types/auth';

interface AuthContextValue {
  usuario: Usuario | null;
  loading: boolean;
  login: (nombreUsuario: string, password: string) => Promise<Usuario>;
  logout: () => void;
}

const AuthContext = createContext<AuthContextValue | undefined>(undefined);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [usuario, setUsuario] = useState<Usuario | null>(null);
  const [loading, setLoading] = useState<boolean>(() => Boolean(getStoredToken()));

  useEffect(() => {
    const token = getStoredToken();
    if (!token) {
      setLoading(false);
      return;
    }

    apiRequest<Usuario>('/api/auth/me')
      .then((user) => setUsuario(user))
      .catch(() => {
        setStoredToken(null);
        setUsuario(null);
      })
      .finally(() => setLoading(false));
  }, []);

  const login = async (nombreUsuario: string, password: string): Promise<Usuario> => {
    const data = await apiRequest<LoginResponse>('/api/auth/login', {
      method: 'POST',
      body: JSON.stringify({ nombreUsuario, password }),
    });
    setStoredToken(data.token);
    setUsuario(data.usuario);
    return data.usuario;
  };

  const logout = () => {
    setStoredToken(null);
    setUsuario(null);
  };

  return (
    <AuthContext.Provider value={{ usuario, loading, login, logout }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error('useAuth debe usarse dentro de AuthProvider');
  }
  return ctx;
}
