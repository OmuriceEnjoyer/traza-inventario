import type { EstadoStock } from '../../types';

const RELLENOS: Record<EstadoStock, string> = {
  STOCK_BAJO: 'bg-rojo',
  QUEDA_POCO: 'bg-ambar',
  BIEN: 'bg-verde',
};

interface BarraNivelProps {
  nivelPct: number;
  estado: EstadoStock;
  /** Para que quien use lector de pantalla oiga lo mismo que se ve. */
  descripcion: string;
}

/**
 * La barra "Nivel" del prototipo: cuánto hay respecto al minimo, cortada en
 * 100 % aunque sobre. Nunca va sola — al lado siempre está el EstadoBadge con
 * la palabra.
 */
export function BarraNivel({ nivelPct, estado, descripcion }: BarraNivelProps) {
  return (
    <div
      role="progressbar"
      aria-valuenow={nivelPct}
      aria-valuemin={0}
      aria-valuemax={100}
      aria-label={descripcion}
      className="h-2.5 w-full overflow-hidden rounded-full bg-borde"
    >
      <div className={`h-full rounded-full ${RELLENOS[estado]}`} style={{ width: `${nivelPct}%` }} />
    </div>
  );
}
