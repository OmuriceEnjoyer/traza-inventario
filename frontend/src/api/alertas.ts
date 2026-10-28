import { apiClient } from './apiClient';
import type { Alerta, ConfiguracionAlerta, ResultadoAccion } from '../types';

/**
 * Las alertas pendientes. Se pide `estado=ACTIVA` a propósito: sin filtro la
 * API devuelve también las resueltas, con su mensaje congelado del momento en
 * que nacieron ("Quedan 0 baldes" de algo que ya se repuso), y esa pantalla
 * estaría mintiendo.
 */
export async function listarAlertas(): Promise<Alerta[]> {
  const { data } = await apiClient.get<Alerta[]>('/alertas', { params: { estado: 'ACTIVA' } });
  return data;
}

/** "Ya la usé". Sin cantidad se usa todo lo que queda del lote. */
export async function marcarUsada(id: number, cantidad?: number): Promise<ResultadoAccion> {
  const { data } = await apiClient.post<ResultadoAccion>(`/alertas/${id}/usada`, { cantidad });
  return data;
}

/**
 * "Se malogró". Sobre un lote ya vencido responde 200 con
 * `movimientoCreado: false`: esa pérdida ya se contó al vencer (D30), así que
 * no es un error que haya que enseñar como tal.
 */
export async function marcarMalograda(id: number, cantidad?: number): Promise<ResultadoAccion> {
  const { data } = await apiClient.post<ResultadoAccion>(`/alertas/${id}/malograda`, { cantidad });
  return data;
}

export async function marcarLeida(id: number): Promise<Alerta> {
  const { data } = await apiClient.patch<Alerta>(`/alertas/${id}/leida`);
  return data;
}

/** El panel "Cómo te avisamos". Solo dueño. */
export async function obtenerConfiguracion(): Promise<ConfiguracionAlerta> {
  const { data } = await apiClient.get<ConfiguracionAlerta>('/configuracion-alertas');
  return data;
}
