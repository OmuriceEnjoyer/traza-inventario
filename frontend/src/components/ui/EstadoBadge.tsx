import type { EstadoStock } from '../../types';

/**
 * El estado de un insumo, con <strong>color y palabra</strong> (regla 2 de
 * CLAUDE.md). Nunca solo color: quien no distingue rojo de verde tiene que
 * poder leerlo igual.
 *
 * <p>La palabra la manda la API en {@code estadoEtiqueta}; aquí solo se elige
 * el color, para no tener los textos en dos sitios.
 */
const TONOS: Record<EstadoStock, string> = {
  STOCK_BAJO: 'bg-rojo-sue text-tinta ring-rojo/40',
  QUEDA_POCO: 'bg-ambar-sue text-tinta ring-ambar/50',
  BIEN: 'bg-verde-sue text-tinta ring-verde/40',
};

interface EstadoBadgeProps {
  estado: EstadoStock;
  etiqueta: string;
}

export function EstadoBadge({ estado, etiqueta }: EstadoBadgeProps) {
  return (
    <span
      className={`inline-flex items-center rounded-full px-2.5 py-1 text-xs font-semibold ring-1 ring-inset ${TONOS[estado]}`}
    >
      {etiqueta}
    </span>
  );
}
