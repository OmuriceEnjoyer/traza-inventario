import { useCallback, useEffect, useState } from 'react';
import toast from 'react-hot-toast';
import { avisarConDeshacer } from '../utils/deshacer';
import { obtenerInicio } from '../api/inicio';
import { usarLote as usarLoteApi } from '../api/movimientos';
import { mensajeDeError } from '../api/errores';
import type { Inicio, Lote } from '../types';

/**
 * Los datos de la pantalla Inicio.
 *
 * <p>`usarLote` registra el uso y **vuelve a pedir los datos**, de modo que los
 * contadores y la lista quedan al día sin recargar la página.
 *
 * <p>`cargar` no toca el estado antes del `await`: el estado de carga arranca
 * en `true` y lo vuelve a encender el botón de reintentar, que es un evento.
 * Así el efecto de montaje no dispara renders en cascada.
 */
export function useInicio() {
  const [inicio, setInicio] = useState<Inicio | null>(null);
  const [cargando, setCargando] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [usando, setUsando] = useState<number | null>(null);

  const cargar = useCallback(async () => {
    try {
      const datos = await obtenerInicio();
      setInicio(datos);
      setError(null);
    } catch (e) {
      setError(mensajeDeError(e, 'No se pudo cargar Inicio.'));
    } finally {
      setCargando(false);
    }
  }, []);

  useEffect(() => {
    // La regla no ve a traves del await: cargar() no toca el estado hasta
    // despues de la respuesta, asi que no hay render en cascada. Es el caso
    // normal de pedir datos al montar.
    // eslint-disable-next-line react-hooks/set-state-in-effect
    void cargar();
  }, [cargar]);

  const recargar = useCallback(() => {
    setCargando(true);
    void cargar();
  }, [cargar]);

  const usarLote = useCallback(
    async (lote: Lote, cantidad?: number) => {
      setUsando(lote.id);
      try {
        const resultado = await usarLoteApi(lote.id, cantidad);
        // Con las palabras de la API: ya vienen pluralizadas. Si se uso solo
        // una parte, la cantidad buena es la del movimiento, no la del lote.
        // La etiqueta del movimiento viene con el signo de salida ("− 50
        // gramos"), que aquí sobra: la frase ya dice que se usó.
        const cuanto = (resultado.movimientos[0]?.cantidadEtiqueta ?? lote.cantidadEtiqueta)
          .replace(/^[−-]\s*/, '');
        avisarConDeshacer(
          `Registrado: ${cuanto} de ${lote.insumoNombre}`,
          resultado.movimientos.map((m) => m.id),
          cargar,
        );
        await cargar();
      } catch (e) {
        toast.error(mensajeDeError(e, 'No se pudo registrar el uso.'));
      } finally {
        setUsando(null);
      }
    },
    [cargar],
  );

  return { inicio, cargando, error, recargar, usarLote, usando };
}
