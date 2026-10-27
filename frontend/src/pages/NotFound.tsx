import { Link } from 'react-router-dom';

export function NotFound() {
  return (
    <div className="flex flex-col items-center justify-center min-h-[60vh] text-center">
      <h1 className="text-6xl font-bold text-borde">404</h1>
      <h2 className="text-xl font-semibold text-tinta mt-4">Página no encontrada</h2>
      <p className="text-tinta-sue text-sm mt-2">La página que buscas no existe.</p>
      <Link
        to="/"
        className="mt-6 bg-verde text-white px-4 py-2 rounded-lg text-sm font-medium hover:bg-verde/90 transition-colors"
      >
        Volver al inicio
      </Link>
    </div>
  );
}
