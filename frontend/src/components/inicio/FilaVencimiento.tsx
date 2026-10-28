import type { Lote, Nivel } from '../../types';

/**
 * Una fila de "Vence primero", como en el prototipo: barra de color a la
 * izquierda, fondo tenue, y la etiqueta de tiempo en una píldora.
 *
 * <p>El texto va siempre en tinta sobre los fondos tenues — blanco ahí no se
 * lee. Y la etiqueta ("Vence mañana") la manda la API: aquí solo se elige el
 * color.
 */
const FONDOS: Record<Nivel, string> = {
  ROJO: 'bg-rojo-sue',
  AMBAR: 'bg-ambar-sue',
  VERDE: 'bg-verde-sue',
  NEUTRO: 'bg-superficie',
};

const BARRAS: Record<Nivel, string> = {
  ROJO: 'bg-rojo',
  AMBAR: 'bg-ambar',
  VERDE: 'bg-verde',
  NEUTRO: 'bg-borde',
};

interface FilaVencimientoProps {
  lote: Lote;
  onUsar: (lote: Lote) => void;
  usando: boolean;
}

export function FilaVencimiento({ lote, onUsar, usando }: FilaVencimientoProps) {
  return (
    <li className={`flex overflow-hidden rounded-tarjeta ${FONDOS[lote.nivel]}`}>
      <span className={`w-1.5 shrink-0 ${BARRAS[lote.nivel]}`} aria-hidden />

      <div className="flex min-w-0 flex-1 flex-wrap items-center gap-x-4 gap-y-2 p-3 md:flex-nowrap md:p-4">
        <div className="min-w-0 flex-1">
          <p className="truncate font-semibold text-tinta">{lote.insumoNombre}</p>
          <p className="text-sm text-tinta-sue md:hidden">{lote.cantidadEtiqueta}</p>
        </div>

        <p className="hidden shrink-0 text-sm text-tinta-sue md:block">{lote.cantidadEtiqueta}</p>

        <span className="shrink-0 rounded-full bg-superficie px-3 py-1 text-xs font-semibold text-tinta">
          {lote.etiqueta}
        </span>

        <button
          type="button"
          onClick={() => onUsar(lote)}
          disabled={usando}
          className="toque shrink-0 rounded-xl bg-verde px-4 text-sm font-semibold text-superficie transition-colors hover:bg-verde/90 disabled:opacity-60"
        >
          {usando ? 'Registrando…' : 'Ya la usé'}
        </button>
      </div>
    </li>
  );
}
