import { fechaHora } from '../../utils/fechas';
import type { Cambio } from '../../types';

/**
 * E7 #3: qué cambió, de qué a qué, quién lo hizo y cuándo. Lo ve cualquiera de
 * los dos roles para el insumo que abre; el historial general sigue siendo del
 * dueño (D7).
 */
export function Historial({ cambios }: { cambios: Cambio[] }) {
  if (cambios.length === 0) {
    return <p className="text-sm text-tinta">Todavía no se ha corregido nada de este insumo.</p>;
  }

  return (
    <ol className="space-y-2">
      {cambios.map((c) => (
        <li key={c.id} className="border-l-2 border-borde pl-3 text-sm">
          {/* La frase viene armada de la API: antes esto pegaba el tipo de
              cambio con el nombre del campo y salia "Creó Creación". */}
          <p className="text-tinta">
            {c.resumen}
            <span className="text-tinta-sue"> · {c.entidadCodigo}</span>
          </p>
          <p className="text-xs text-tinta-sue">
            {c.usuario ?? 'el sistema'} · {fechaHora(c.fecha)}
          </p>
        </li>
      ))}
    </ol>
  );
}
