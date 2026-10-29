import { useEffect, useRef, useState } from 'react';
import { Link } from 'react-router-dom';
import { ClipboardList, LogOut, Users } from 'lucide-react';
import { useAuth } from '../../contexts/AuthContext';

/**
 * Lo que es de la cuenta y no del día a día: usuarios, historial general y
 * cerrar sesión.
 *
 * <p>No van en la barra principal a propósito. La barra son los cuatro
 * destinos de `producto.md` —Inicio, Stock, Alertas, Compras— y son los mismos
 * para los dos roles; meter aquí un quinto que solo ve el dueño rompería esa
 * promesa y empujaría los otros cuatro.
 */
export function MenuUsuario({ comoBoton = false }: { comoBoton?: boolean }) {
  const { user, logout } = useAuth();
  const [abierto, setAbierto] = useState(false);
  const caja = useRef<HTMLDivElement>(null);

  useEffect(() => {
    if (!abierto) return;
    const fuera = (e: MouseEvent) => {
      if (caja.current && !caja.current.contains(e.target as Node)) setAbierto(false);
    };
    const escape = (e: KeyboardEvent) => {
      if (e.key === 'Escape') setAbierto(false);
    };
    document.addEventListener('mousedown', fuera);
    document.addEventListener('keydown', escape);
    return () => {
      document.removeEventListener('mousedown', fuera);
      document.removeEventListener('keydown', escape);
    };
  }, [abierto]);

  const esDuenio = user?.role === 'DUENO';

  return (
    <div className="relative" ref={caja}>
      <button
        type="button"
        onClick={() => setAbierto((previo) => !previo)}
        aria-expanded={abierto}
        aria-haspopup="menu"
        className={
          comoBoton
            ? 'toque flex w-full items-center gap-3 rounded-xl px-3 text-left text-sm font-medium text-fondo/70 transition-colors hover:bg-superficie/10 hover:text-fondo'
            : 'toque flex items-center justify-center rounded-xl px-2 text-tinta-sue'
        }
      >
        {comoBoton ? (
          <>
            <ClipboardList size={18} aria-hidden />
            Mi cuenta
          </>
        ) : (
          <>
            <span className="sr-only">Mi cuenta</span>
            <ClipboardList size={20} aria-hidden />
          </>
        )}
      </button>

      {abierto && (
        <div
          role="menu"
          /* En la barra lateral el botón está pegado abajo: si el menú cae
             hacia abajo se sale de la pantalla y hay que rodar la rueda. */
          className={`absolute z-20 w-56 overflow-hidden rounded-tarjeta border border-borde bg-superficie py-1 shadow-lg ${
            comoBoton ? 'bottom-full left-0 mb-2' : 'right-0 mt-2'
          }`}
        >
          <p className="px-4 py-2 text-xs text-tinta-sue">
            {user?.username} · {esDuenio ? 'Dueño' : 'Encargado'}
          </p>

          {esDuenio && (
            <>
              <Link
                to="/usuarios"
                role="menuitem"
                onClick={() => setAbierto(false)}
                className="toque flex items-center gap-3 px-4 text-sm font-medium text-tinta hover:bg-fondo"
              >
                <Users size={18} aria-hidden />
                Usuarios
              </Link>
              <Link
                to="/historial"
                role="menuitem"
                onClick={() => setAbierto(false)}
                className="toque flex items-center gap-3 px-4 text-sm font-medium text-tinta hover:bg-fondo"
              >
                <ClipboardList size={18} aria-hidden />
                Historial
              </Link>
            </>
          )}

          <button
            type="button"
            role="menuitem"
            onClick={logout}
            className="toque flex w-full items-center gap-3 px-4 text-left text-sm font-medium text-tinta hover:bg-fondo"
          >
            <LogOut size={18} aria-hidden />
            Cerrar sesión
          </button>
        </div>
      )}
    </div>
  );
}
