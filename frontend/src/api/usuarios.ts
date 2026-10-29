import { apiClient } from './apiClient';
import type { Cambio, TipoEntidad, Usuario, UsuarioNuevo } from '../types';

/** Solo dueño: el encargado recibe 403. */
export async function listarUsuarios(): Promise<Usuario[]> {
  const { data } = await apiClient.get<Usuario[]>('/usuarios');
  return data;
}

export async function crearUsuario(usuario: UsuarioNuevo): Promise<Usuario> {
  const { data } = await apiClient.post<Usuario>('/usuarios', usuario);
  return data;
}

/**
 * Desactivar no borra: el historial tiene que seguir diciendo quién registró
 * cada cosa. El backend responde 409 si dejaría al restaurante sin dueño.
 */
export async function cambiarEstado(id: number, enabled: boolean): Promise<Usuario> {
  const { data } = await apiClient.patch<Usuario>(`/usuarios/${id}`, { enabled });
  return data;
}

/** El historial general (E7 #3), solo del dueño. */
export async function historialGeneral(filtros: {
  tipoEntidad?: TipoEntidad;
  desde?: string;
  hasta?: string;
}): Promise<Cambio[]> {
  const { data } = await apiClient.get<Cambio[]>('/historial', { params: filtros });
  return data;
}
