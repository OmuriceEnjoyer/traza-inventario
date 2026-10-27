import { NavLink } from 'react-router-dom';
import { LogOut, UserCircle } from 'lucide-react';
import { useAuth } from '../../contexts/AuthContext';
import { DESTINOS } from './navegacion';

/** La navegación en escritorio. En celular la sustituye la barra inferior. */
export function Sidebar() {
  const { logout, user } = useAuth();

  return (
    <aside className="hidden w-60 shrink-0 flex-col bg-tinta text-fondo md:flex">
      <div className="px-6 py-7">
        <p className="font-display text-2xl font-bold text-fondo">Traza</p>
        <p className="mt-1 text-xs text-acento-claro">Lo que vence y lo que se acaba</p>
      </div>

      <nav aria-label="Secciones" className="flex-1 space-y-1 px-3">
        {DESTINOS.map(({ to, label, icon: Icon }) => (
          <NavLink
            key={to}
            to={to}
            end={to === '/'}
            className={({ isActive }) =>
              `toque flex items-center gap-3 rounded-xl px-3 text-sm font-medium transition-colors ${
                isActive
                  ? 'bg-acento-fuerte text-superficie'
                  : 'text-fondo/70 hover:bg-superficie/10 hover:text-fondo'
              }`
            }
          >
            <Icon size={18} aria-hidden />
            {label}
          </NavLink>
        ))}
      </nav>

      <div className="space-y-3 border-t border-superficie/15 p-4">
        <div className="flex items-center gap-3 px-2">
          <UserCircle size={30} className="shrink-0 text-fondo/50" aria-hidden />
          <div className="min-w-0">
            <p className="truncate text-sm font-medium text-fondo">{user?.username ?? '—'}</p>
            <p className="text-xs text-fondo/60">
              {user?.role === 'DUENO' ? 'Dueño' : 'Encargado'}
            </p>
          </div>
        </div>
        <button
          type="button"
          onClick={logout}
          className="toque flex w-full items-center gap-3 rounded-xl px-3 text-sm font-medium text-fondo/70 transition-colors hover:bg-superficie/10 hover:text-fondo"
        >
          <LogOut size={18} aria-hidden />
          Cerrar sesión
        </button>
      </div>
    </aside>
  );
}
