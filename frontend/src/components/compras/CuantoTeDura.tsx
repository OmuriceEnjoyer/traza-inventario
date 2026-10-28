import { Link } from 'react-router-dom';
import { Seccion } from '../ui/Seccion';
import type { Cobertura, Nivel } from '../../types';

/** Rojo ≤1 día, ámbar 2–3, verde ≥4 (D23). Nunca solo color: al lado va el texto. */
const TONOS: Record<Nivel, string> = {
  ROJO: 'border-rojo/40 bg-rojo-sue',
  AMBAR: 'border-ambar/50 bg-ambar-sue',
  VERDE: 'border-verde/40 bg-verde-sue',
  NEUTRO: 'border-borde bg-fondo',
};

/**
 * §4.2: convierte "8 kg" en "me quedo sin pollo el jueves", que es lo que el
 * dueño necesita saber. Sin historia suficiente no se inventa un número.
 */
export function CuantoTeDura({ cobertura }: { cobertura: Cobertura[] }) {
  return (
    <Seccion
      titulo="Cuánto te dura"
      ayuda="Con lo que usas normalmente, para cuántos días te alcanza lo que tienes."
      vacio="Todavía no hay insumos que seguir."
      hayDatos={cobertura.length > 0}
    >
      <ul className="space-y-2">
        {cobertura.map((c) => (
          <li key={c.insumoId} className={`rounded-xl border p-3 ${TONOS[c.nivel]}`}>
            <div className="flex flex-wrap items-baseline justify-between gap-x-3">
              <p className="font-semibold text-tinta">{c.nombre}</p>
              <p className="text-sm font-medium text-tinta">{c.etiqueta}</p>
            </div>
            <p className="mt-0.5 text-sm text-tinta-sue">
              Hay {c.stockEtiqueta}
              {c.consumoEtiqueta && ` · ${c.consumoEtiqueta}`}
            </p>
            <p className="mt-1 text-xs text-tinta-sue">
              {c.minimoCubreEtiqueta ?? 'Su mínimo todavía no se puede contrastar con tu consumo.'}
            </p>
            {/* Enlace suelto y no dentro de la frase: dentro media 16 px de
                alto y hay que acertarle con el dedo. */}
            <Link
              to={`/stock/${c.insumoId}`}
              className="toque -ml-2 mt-1 inline-flex items-center px-2 text-sm font-medium text-acento-fuerte underline underline-offset-2"
            >
              Ajustar mínimo
            </Link>
          </li>
        ))}
      </ul>
    </Seccion>
  );
}
