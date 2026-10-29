import { Seccion } from '../ui/Seccion';
import { fechaLarga, soles } from '../../utils/fechas';
import type { Botado } from '../../types';

/**
 * §4.4: pérdidas reales de los últimos 7 días rodantes (D4, D25).
 *
 * <p>Al encargado `total` le llega en `null` (D27): entonces no se enseña
 * ninguna línea de dinero, ni un "S/ —" ni un hueco. Ve qué se botó, que es lo
 * que le sirve para comprar mejor.
 *
 * <p>La lista son **eventos de pérdida**, no lotes: un lote mermado a medias y
 * vencido después sale dos veces, porque son dos pérdidas distintas (D30).
 */
export function LoQueSeBoto({ botado }: { botado: Botado }) {
  const hayMontos = botado.total !== null;
  const hayPerdidas = botado.items.length > 0;

  return (
    <Seccion
      titulo="Lo que se botó"
      ayuda={`Lo que se perdió entre el ${fechaLarga(botado.desde)} y el ${fechaLarga(
        botado.hasta,
      )}. Es un número real, no una estimación.`}
      vacio="No se botó nada en los últimos 7 días."
      hayDatos={hayPerdidas}
    >
      {hayMontos && (
        <p className="font-display text-2xl font-bold text-rojo">
          {soles(botado.total!)}{' '}
          {botado.semanaAnterior !== null && (
            <span className="ml-2 font-sans text-sm font-normal text-tinta-sue">
              (la semana anterior: {soles(botado.semanaAnterior)})
            </span>
          )}
        </p>
      )}

      <ul className="mt-2 space-y-1">
        {botado.items.map((item) => (
          <li key={item.id} className="flex flex-wrap justify-between gap-x-3 text-sm text-tinta">
            <span>
              {/* La fecha delante: el mismo lote puede salir dos veces (D30) y
                  sin ella parecen la misma linea repetida. */}
              <span className="text-tinta-sue">{item.fechaEtiqueta} · </span>
              {item.cantidadEtiqueta} de {item.insumoNombre}
              <span className="text-tinta-sue"> · lote #{item.loteCodigo}</span>
            </span>
            <span className="text-tinta-sue">{item.motivo}</span>
          </li>
        ))}
      </ul>
    </Seccion>
  );
}
