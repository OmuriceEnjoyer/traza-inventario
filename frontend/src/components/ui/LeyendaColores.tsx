import { useState } from 'react';
import { X } from 'lucide-react';
import { useAuth } from '../../contexts/AuthContext';

/**
 * E7 #4: qué significan los colores, en una línea que se puede cerrar.
 *
 * <p>Se recuerda **por usuario** (`traza.leyenda.<userId>`): en una tablet
 * compartida, que el dueño la cierre no debería esconderla para el encargado,
 * que es quien acaba de entrar al puesto.
 *
 * <p>Toda lectura y escritura va en `try/catch`: en una ventana privada o con
 * el almacenamiento bloqueado, `localStorage` lanza. Si falla, la leyenda sale,
 * que es el lado seguro del error.
 */
const COLORES = [
  { clase: 'bg-rojo', palabra: 'Rojo', significado: 'vence ya o está muy bajo' },
  { clase: 'bg-ambar', palabra: 'Ámbar', significado: 'vence pronto o queda poco' },
  { clase: 'bg-verde', palabra: 'Verde', significado: 'está bien' },
];

function claveDe(userId: number | undefined): string {
  return `traza.leyenda.${userId ?? 'anon'}`;
}

function estabaCerrada(userId: number | undefined): boolean {
  try {
    return localStorage.getItem(claveDe(userId)) === 'cerrada';
  } catch {
    return false;
  }
}

export function LeyendaColores() {
  const { user } = useAuth();
  const [cerrada, setCerrada] = useState(() => estabaCerrada(user?.userId));

  const recordar = (valor: 'cerrada' | null) => {
    try {
      if (valor) localStorage.setItem(claveDe(user?.userId), valor);
      else localStorage.removeItem(claveDe(user?.userId));
    } catch {
      // Sin almacenamiento la leyenda vuelve a salir al recargar. No es grave.
    }
  };

  if (cerrada) {
    return (
      <button
        type="button"
        onClick={() => {
          setCerrada(false);
          recordar(null);
        }}
        className="toque -ml-2 mb-3 inline-flex items-center px-2 text-sm font-medium text-acento-fuerte underline underline-offset-4"
      >
        ¿Qué significan los colores?
      </button>
    );
  }

  return (
    <div className="mb-4 flex flex-wrap items-center gap-x-4 gap-y-2 rounded-tarjeta border border-borde bg-superficie px-4 py-3">
      {COLORES.map((color) => (
        <span key={color.palabra} className="flex items-center gap-2 text-sm text-tinta">
          <span className={`h-3 w-3 shrink-0 rounded-full ${color.clase}`} aria-hidden />
          <span>
            <span className="font-semibold">{color.palabra}</span>: {color.significado}
          </span>
        </span>
      ))}
      <span className="text-sm text-tinta-sue">
        El color nunca va solo: al lado siempre está la palabra.
      </span>
      <button
        type="button"
        onClick={() => {
          setCerrada(true);
          recordar('cerrada');
        }}
        aria-label="Cerrar la leyenda de colores"
        className="toque ml-auto inline-flex items-center justify-center rounded-xl px-2 text-tinta-sue hover:text-tinta"
      >
        <X size={18} aria-hidden />
      </button>
    </div>
  );
}
