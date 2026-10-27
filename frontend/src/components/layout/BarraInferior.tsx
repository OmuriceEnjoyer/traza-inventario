import { NavLink } from 'react-router-dom';
import { DESTINOS } from './navegacion';

/**
 * La navegación en celular (regla 4: pensado también para tablet y celular).
 *
 * Icono <strong>y</strong> palabra: un icono solo obliga a adivinar, y aquí
 * manda "cero aprendizaje". Cada destino ocupa un cuarto del ancho y 56 px de
 * alto, por encima del mínimo de 44.
 */
export function BarraInferior() {
  return (
    <nav
      aria-label="Secciones"
      className="fixed bottom-0 inset-x-0 z-20 flex border-t border-borde bg-superficie md:hidden"
    >
      {DESTINOS.map(({ to, label, icon: Icon }) => (
        <NavLink
          key={to}
          to={to}
          end={to === '/'}
          className={({ isActive }) =>
            `toque flex flex-1 flex-col items-center justify-center gap-1 py-2 text-xs font-medium ${
              isActive ? 'text-acento-fuerte' : 'text-tinta-sue'
            }`
          }
        >
          {({ isActive }) => (
            <>
              <Icon size={22} strokeWidth={isActive ? 2.4 : 1.8} aria-hidden />
              {label}
            </>
          )}
        </NavLink>
      ))}
    </nav>
  );
}
