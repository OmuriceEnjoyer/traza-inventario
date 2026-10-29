import { useState } from 'react';
import toast from 'react-hot-toast';
import { Trash2 } from 'lucide-react';
import { darDeBajaInsumo } from '../../api/insumos';
import { mensajeDeError } from '../../api/errores';

/**
 * Dejar de usar un insumo (D12). No borra: lo marca inactivo, deja de
 * ofrecerse al registrar y desaparece de Stock, pero el historial y las cifras
 * de Compras siguen cuadrando porque los movimientos viejos lo nombran.
 *
 * <p>Pregunta antes, en el sitio, sin un diálogo del navegador: el texto de
 * confirmación tiene que decir qué pasa, y «¿Estás seguro?» no lo dice.
 *
 * <p>Solo dueño (D31): `DELETE /insumos/{id}` es `hasRole('DUENO')`.
 */
export function DarDeBaja({
  id,
  nombre,
  onHecho,
  empiezaPreguntando = false,
  onCancelar,
}: {
  id: number;
  nombre: string;
  onHecho: () => void;
  /** Desde la lista de registro la pregunta ya viene abierta: el botón es de allá. */
  empiezaPreguntando?: boolean;
  onCancelar?: () => void;
}) {
  const [preguntando, setPreguntando] = useState(empiezaPreguntando);
  const [dandoDeBaja, setDandoDeBaja] = useState(false);

  const cancelar = () => {
    setPreguntando(false);
    onCancelar?.();
  };

  const confirmar = async () => {
    setDandoDeBaja(true);
    try {
      await darDeBajaInsumo(id);
      toast.success(`${nombre} ya no se ofrece`);
      onHecho();
    } catch (e) {
      // El backend explica por qué no se puede ("todavía quedan 8 kg"), que
      // dice mucho más que un "no se pudo".
      toast.error(mensajeDeError(e, 'No se pudo dar de baja.'));
      cancelar();
    } finally {
      setDandoDeBaja(false);
    }
  };

  if (!preguntando) {
    return (
      <button
        type="button"
        onClick={() => setPreguntando(true)}
        className="toque inline-flex items-center gap-2 rounded-xl border border-tinta/25 px-4 text-sm font-medium text-tinta"
      >
        <Trash2 size={16} aria-hidden />
        Dejar de usarlo
      </button>
    );
  }

  return (
    <div className="w-full rounded-xl border border-rojo/40 bg-rojo-sue p-3">
      <p className="text-sm text-tinta">
        <strong className="font-semibold">{nombre}</strong> dejará de salir en Stock y al registrar
        una compra. No se borra nada: el historial y las cifras de Compras se quedan como están, y
        si queda stock sin consumir no se podrá.
      </p>
      <div className="mt-2 flex gap-2">
        <button
          type="button"
          onClick={() => void confirmar()}
          disabled={dandoDeBaja}
          className="toque rounded-xl bg-rojo px-4 text-sm font-semibold text-superficie disabled:opacity-50"
        >
          {dandoDeBaja ? 'Dando de baja…' : 'Sí, dejar de usarlo'}
        </button>
        <button
          type="button"
          onClick={cancelar}
          className="toque rounded-xl border border-tinta/25 px-4 text-sm font-medium text-tinta"
        >
          Cancelar
        </button>
      </div>
    </div>
  );
}
