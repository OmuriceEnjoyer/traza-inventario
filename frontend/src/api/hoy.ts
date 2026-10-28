import { obtenerInicio } from './inicio';

/**
 * El día de hoy según el backend (`America/Lima`).
 *
 * <p>Las opciones "En 1 semana", "En 1 mes" y "En 3 meses" se calculan sobre
 * esta fecha y no sobre el reloj del navegador: una tablet con la hora corrida
 * registraría vencimientos equivocados, que es el único dato que la app no se
 * puede permitir tener mal.
 *
 * <p>Se guarda en memoria durante la sesión: no cambia mientras el usuario
 * registra una compra, y pedirlo en cada pantalla sería una consulta de más.
 */
let cache: string | null = null;

export async function obtenerHoy(): Promise<string> {
  if (cache) return cache;
  const { fecha } = await obtenerInicio();
  cache = fecha;
  return fecha;
}

/** Para las pruebas y para cuando se sabe que el día ya cambió. */
export function olvidarHoy(): void {
  cache = null;
}
