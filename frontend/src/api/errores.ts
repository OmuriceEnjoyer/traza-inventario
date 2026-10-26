import { isAxiosError } from 'axios';

/**
 * Saca el mensaje que el backend manda en ErrorResponseDTO. Si no hay ninguno
 * (red caida, respuesta inesperada), devuelve el texto por defecto.
 */
export function mensajeDeError(error: unknown, porDefecto: string): string {
  if (isAxiosError(error)) {
    const data = error.response?.data as
      | { message?: string; validationErrors?: Record<string, string> }
      | undefined;

    if (data?.validationErrors) {
      const detalles = Object.values(data.validationErrors).filter(Boolean);
      if (detalles.length > 0) return detalles.join('. ');
    }
    if (data?.message) return data.message;
  }
  return porDefecto;
}
