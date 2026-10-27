import { TriangleAlert } from 'lucide-react';

interface MensajeErrorProps {
  mensaje: string;
  onReintentar?: () => void;
}

/** Un error que se puede resolver desde la propia pantalla, sin recargar. */
export function MensajeError({ mensaje, onReintentar }: MensajeErrorProps) {
  return (
    <div
      role="alert"
      className="flex flex-col items-start gap-3 rounded-tarjeta border border-rojo/30 bg-rojo-sue p-4 sm:flex-row sm:items-center sm:justify-between"
    >
      <p className="flex items-start gap-2 text-sm text-tinta">
        <TriangleAlert size={18} className="mt-0.5 shrink-0 text-rojo" aria-hidden />
        {mensaje}
      </p>
      {onReintentar && (
        <button
          type="button"
          onClick={onReintentar}
          className="toque shrink-0 rounded-xl bg-tinta px-4 text-sm font-medium text-superficie"
        >
          Reintentar
        </button>
      )}
    </div>
  );
}
