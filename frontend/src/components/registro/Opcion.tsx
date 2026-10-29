import type { ReactNode } from 'react';

interface OpcionProps {
  seleccionada?: boolean;
  onClick: () => void;
  children: ReactNode;
  /** Texto pequeño a la derecha, como el código del insumo. */
  detalle?: string;
  /** Al ancho de su texto, para las filas en horizontal. */
  auto?: boolean;
  /**
   * Deja que el texto parta en dos líneas en vez de cortarlo con puntos
   * suspensivos. Para las unidades: "mili…" y "bid…" no se entienden.
   */
  textoCompleto?: boolean;
  /** Botón pequeño que se dibuja dentro de la fila, a la derecha. */
  accion?: ReactNode;
}

/**
 * Un botón de elección: grande, con la palabra entera, pensado para un dedo
 * sobre una tablet con las manos ocupadas (regla 4 de CLAUDE.md).
 */
export function Opcion({
  seleccionada = false,
  onClick,
  children,
  detalle,
  auto = false,
  textoCompleto = false,
  accion,
}: OpcionProps) {
  const boton = (
    <button
      type="button"
      onClick={onClick}
      aria-pressed={seleccionada}
      className={`toque flex items-center justify-between gap-2 rounded-xl border px-4 py-3 text-left font-medium transition-colors ${
        auto ? 'text-sm' : 'w-full text-base'
      } ${accion ? 'flex-1' : ''} ${
        seleccionada
          ? 'border-acento-fuerte bg-acento-fuerte text-superficie'
          : 'border-borde bg-fondo text-tinta hover:border-acento-fuerte'
      }`}
    >
      <span className={textoCompleto ? 'min-w-0' : 'min-w-0 truncate'}>{children}</span>
      {detalle && (
        <span className={`shrink-0 text-xs ${seleccionada ? 'text-superficie/80' : 'text-tinta-sue'}`}>
          {detalle}
        </span>
      )}
    </button>
  );

  // La acción va fuera del botón, no dentro: un botón dentro de otro no es
  // HTML válido y el teclado no sabría a cuál de los dos está llegando.
  return accion ? <div className="flex items-stretch gap-2">{boton}{accion}</div> : boton;
}
