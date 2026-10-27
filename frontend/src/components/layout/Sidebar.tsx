import { NavLink } from 'react-router-dom';
import { Home, Package, Bell, ShoppingBasket, LogOut, UserCircle } from 'lucide-react';
import { useAuth } from '../../contexts/AuthContext';

// Los 4 destinos de Traza, los mismos para dueño y encargado (D22, D27).
const navItems = [
  { to: '/',        label: 'Inicio',  icon: Home },
  { to: '/stock',   label: 'Stock',   icon: Package },
  { to: '/alertas', label: 'Alertas', icon: Bell },
  { to: '/compras', label: 'Compras', icon: ShoppingBasket },
];

export function Sidebar() {
  const { logout, user } = useAuth();

  return (
    <aside className="w-64 min-h-screen bg-slate-900 text-white flex flex-col flex-shrink-0">
      <div className="p-6 border-b border-slate-700">
        <h1 className="text-xl font-bold text-blue-400">Traza</h1>
        <p className="text-xs text-slate-400 mt-1">Lo que vence y lo que se acaba</p>
      </div>

      <nav className="flex-1 p-4 space-y-1">
        {navItems.map(({ to, label, icon: Icon }) => (
          <NavLink
            key={to}
            to={to}
            end={to === '/'}
            className={({ isActive }: { isActive: boolean }) =>
              `flex items-center gap-3 px-3 py-2 rounded-lg transition-colors text-sm font-medium ${
                isActive
                  ? 'bg-blue-600 text-white'
                  : 'text-slate-400 hover:bg-slate-800 hover:text-white'
              }`
            }
          >
            <Icon size={18} />
            {label}
          </NavLink>
        ))}
      </nav>

      <div className="p-4 border-t border-slate-700 space-y-3">
        <div className="flex items-center gap-3 px-3">
          <UserCircle size={32} className="text-slate-500 flex-shrink-0" />
          <div className="min-w-0">
            <p className="text-sm font-medium text-slate-200 truncate">
              {user?.username || '—'}
            </p>
            <p className="text-xs text-slate-500">
              {user?.role === 'DUENO' ? 'Dueño' : 'Encargado'}
            </p>
          </div>
        </div>
        <button
          onClick={logout}
          className="flex items-center gap-3 px-3 py-2 w-full text-slate-400 hover:text-white hover:bg-slate-800 rounded-lg transition-colors text-sm font-medium"
        >
          <LogOut size={18} />
          Cerrar sesión
        </button>
      </div>
    </aside>
  );
}
