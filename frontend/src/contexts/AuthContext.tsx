import { createContext, useContext, useState } from 'react';
import type { ReactNode } from 'react';
import { apiClient } from '../api/apiClient';
import type { AuthUser, RegisterData } from '../types';

interface AuthContextType {
  user: AuthUser | null;
  token: string | null;
  login: (username: string, password: string) => Promise<void>;
  register: (data: RegisterData) => Promise<void>;
  logout: () => void;
}

function parseJwt(token: string): AuthUser {
  const base64 = token
    .split('.')[1]
    .replace(/-/g, '+')
    .replace(/_/g, '/')
    .padEnd(Math.ceil(token.split('.')[1].length / 4) * 4, '=');
  // atob devuelve bytes, no texto: sin TextDecoder "Ñopo" llega como "Ã‘opo".
  const bytes = Uint8Array.from(atob(base64), (c) => c.charCodeAt(0));
  const json = JSON.parse(new TextDecoder().decode(bytes));
  return {
    userId: json.userId,
    role: json.role,
    empresaId: json.empresaId,
    username: json.sub ?? json.username ?? '',
  };
}

/** Lee el token guardado. Si esta corrupto lo borra y arranca sin sesion. */
function sesionGuardada(): { token: string | null; user: AuthUser | null } {
  const stored = localStorage.getItem('token');
  if (!stored) return { token: null, user: null };
  try {
    return { token: stored, user: parseJwt(stored) };
  } catch {
    localStorage.removeItem('token');
    return { token: null, user: null };
  }
}

const AuthContext = createContext<AuthContextType | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  // localStorage es sincrono: la sesion se conoce en el primer render y no
  // hace falta un estado de carga.
  const [sesion, setSesion] = useState(sesionGuardada);

  const guardar = (nuevoToken: string) => {
    localStorage.setItem('token', nuevoToken);
    setSesion({ token: nuevoToken, user: parseJwt(nuevoToken) });
  };

  const login = async (username: string, password: string) => {
    const { data } = await apiClient.post('/auth/login', { username, password });
    guardar(data.token);
  };

  const register = async (registerData: RegisterData) => {
    const { data } = await apiClient.post('/auth/register', registerData);
    guardar(data.token);
  };

  const logout = () => {
    localStorage.removeItem('token');
    setSesion({ token: null, user: null });
  };

  return (
    <AuthContext.Provider
      value={{ user: sesion.user, token: sesion.token, login, register, logout }}
    >
      {children}
    </AuthContext.Provider>
  );
}

// eslint-disable-next-line react-refresh/only-export-components -- el hook vive junto a su contexto
export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used within AuthProvider');
  return ctx;
}
