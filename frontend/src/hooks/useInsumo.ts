import { useCallback, useEffect, useState } from 'react';
import toast from 'react-hot-toast';
import { editarInsumo, historialDeInsumo, obtenerInsumo } from '../api/insumos';
import { editarLote } from '../api/lotes';
import { mensajeDeError } from '../api/errores';
import type { Cambio, InsumoDetalle, NuevoInsumo } from '../types';

/** El detalle de un insumo: sus lotes, sus movimientos y su historial (E7 #3). */
export function useInsumo(id: number) {
  const [detalle, setDetalle] = useState<InsumoDetalle | null>(null);
  const [historial, setHistorial] = useState<Cambio[]>([]);
  const [cargando, setCargando] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const cargar = useCallback(async () => {
    try {
      const [datos, cambios] = await Promise.all([obtenerInsumo(id), historialDeInsumo(id)]);
      setDetalle(datos);
      setHistorial(cambios);
      setError(null);
    } catch (e) {
      setError(mensajeDeError(e, 'No se pudo cargar el insumo.'));
    } finally {
      setCargando(false);
    }
  }, [id]);

  useEffect(() => {
    // La regla no ve a traves del await: cargar() no toca el estado hasta
    // despues de la respuesta, asi que no hay render en cascada.
    // eslint-disable-next-line react-hooks/set-state-in-effect
    void cargar();
  }, [cargar]);

  const recargar = useCallback(() => {
    setCargando(true);
    void cargar();
  }, [cargar]);

  const guardarInsumo = useCallback(
    async (cambios: NuevoInsumo) => {
      try {
        const insumo = await editarInsumo(id, cambios);
        toast.success(`${insumo.nombre} actualizado`);
        await cargar();
        return true;
      } catch (e) {
        toast.error(mensajeDeError(e, 'No se pudo guardar.'));
        return false;
      }
    },
    [id, cargar],
  );

  /**
   * E7 #1. Corregir la fecha reevalúa las alertas del lote y puede devolverlo
   * al stock si estaba vencido por un error de dedo (D21), así que se recarga
   * todo y se dice cómo quedó.
   */
  const guardarLote = useCallback(
    async (
      loteId: number,
      cambios: { cantidadRestante?: number; fechaVencimiento?: string | null },
    ) => {
      try {
        const lote = await editarLote(loteId, cambios);
        toast.success(`Lote #${lote.codigo}: ${lote.cantidadEtiqueta}, ${lote.etiqueta}`);
        await cargar();
        return true;
      } catch (e) {
        toast.error(mensajeDeError(e, 'No se pudo guardar el lote.'));
        return false;
      }
    },
    [cargar],
  );

  return { detalle, historial, cargando, error, recargar, guardarInsumo, guardarLote };
}
