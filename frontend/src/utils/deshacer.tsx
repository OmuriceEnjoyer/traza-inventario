import toast from 'react-hot-toast';
import { Undo2 } from 'lucide-react';
import { deshacerMovimientos } from '../api/movimientos';
import { mensajeDeError } from '../api/errores';

/** Segundos que se queda el aviso con el botón. */
const SEGUNDOS = 8;

/**
 * El aviso de "ya quedó registrado" con un **Deshacer** al lado.
 *
 * <p>Registrar un uso es un toque sin confirmación sobre algo que mueve el
 * stock, y equivocarse de fila es fácil. En vez de añadir un "¿seguro?" —que
 * estorbaría las cien veces que uno acierta— el error se puede deshacer las
 * pocas veces que ocurre.
 *
 * <p>Deshacer **no borra**: el backend compensa con un ajuste y lo deja en el
 * historial. Por eso se puede ofrecer sin miedo.
 *
 * @param movimientoIds los movimientos que deshace; vacío cuando no se creó
 *                      ninguno (una merma sobre un lote ya vencido, D30), y
 *                      entonces no sale el botón: no hay nada que deshacer.
 */
export function avisarConDeshacer(
  mensaje: string,
  movimientoIds: number[],
  alDeshacer: () => Promise<void> | void,
): void {
  if (movimientoIds.length === 0) {
    toast.success(mensaje);
    return;
  }

  toast.success(
    (t) => (
      <span className="flex items-center gap-3">
        <span>{mensaje}</span>
        <button
          type="button"
          onClick={() => {
            toast.dismiss(t.id);
            void (async () => {
              try {
                await deshacerMovimientos(movimientoIds);
                toast('Deshecho', { icon: '↩️' });
                await alDeshacer();
              } catch (e) {
                toast.error(mensajeDeError(e, 'No se pudo deshacer.'));
              }
            })();
          }}
          className="toque -my-2 inline-flex shrink-0 items-center gap-1 rounded-xl px-3 text-sm font-semibold text-acento-fuerte underline underline-offset-4"
        >
          <Undo2 size={16} aria-hidden />
          Deshacer
        </button>
      </span>
    ),
    { duration: SEGUNDOS * 1000 },
  );
}
