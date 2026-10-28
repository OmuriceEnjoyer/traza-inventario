import { Seccion } from '../ui/Seccion';
import type { Sobrecompra } from '../../types';

/**
 * §4.3: convierte la merma en una decisión de compra concreta (D24). Si no hay
 * consumo con el que sugerir una cantidad, solo se informa lo perdido: nunca un
 * número inventado.
 */
export function ComprandoDeMas({ compraDeMas }: { compraDeMas: Sobrecompra[] }) {
  return (
    <Seccion
      titulo="Qué estás comprando de más"
      ayuda="Lo que se botó por comprar más de lo que alcanzas a usar, y cuánto convendría comprar."
      vacio="Nada que ajustar: en los últimos 30 días no se botó nada por comprar de más."
      hayDatos={compraDeMas.length > 0}
    >
      <ul className="space-y-2">
        {compraDeMas.map((s) => (
          <li key={s.insumoId} className="rounded-xl border border-ambar/50 bg-ambar-sue p-3">
            <p className="font-semibold text-tinta">{s.nombre}</p>
            <p className="mt-0.5 text-sm text-tinta">
              {s.resumenEtiqueta} · <span className="font-semibold">{s.sugerenciaEtiqueta}</span>
            </p>
            <p className="mt-1 text-xs text-tinta-sue">
              {s.lotesPerdidos} de {s.lotesCerrados}{' '}
              {s.lotesCerrados === 1 ? 'compra cerrada' : 'compras cerradas'} en los últimos 30 días
              terminaron en pérdida.
            </p>
          </li>
        ))}
      </ul>
    </Seccion>
  );
}
