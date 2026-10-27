import { Outlet } from 'react-router-dom';
import { LogOut } from 'lucide-react';
import { useAuth } from '../../contexts/AuthContext';
import { BarraInferior } from './BarraInferior';
import { Sidebar } from './Sidebar';

/**
 * El armazón de la aplicación, pensado desde el celular hacia arriba
 * (producto.md §Navegación): barra inferior en pantalla pequeña, barra lateral
 * a partir de `md`.
 */
export function Layout() {
  const { logout, user } = useAuth();

  return (
    <div className="flex min-h-screen bg-fondo">
      <Sidebar />

      <div className="flex min-w-0 flex-1 flex-col">
        {/* Cabecera solo en celular: en escritorio la marca vive en la barra lateral. */}
        <header className="sticky top-0 z-10 flex items-center justify-between border-b border-borde bg-fondo px-4 py-3 md:hidden">
          <div>
            <p className="font-display text-xl font-bold text-tinta">Traza</p>
            <p className="text-xs text-tinta-sue">{user?.username ?? ''}</p>
          </div>
          <button
            type="button"
            onClick={logout}
            aria-label="Cerrar sesión"
            className="toque flex items-center justify-center rounded-xl text-tinta-sue"
          >
            <LogOut size={20} aria-hidden />
          </button>
        </header>

        {/* El padding de abajo deja sitio a la barra inferior para que no
            tape la última fila. */}
        <main className="min-w-0 flex-1 px-4 pb-28 pt-5 md:px-8 md:pb-10 md:pt-8">
          <Outlet />
        </main>
      </div>

      <BarraInferior />
    </div>
  );
}
