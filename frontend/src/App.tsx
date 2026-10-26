import { BrowserRouter, Routes, Route } from 'react-router-dom';
import { AuthProvider } from './contexts/AuthContext';
import { PrivateRoute } from './components/layout/PrivateRoute';
import { Layout } from './components/layout/Layout';
import { Login } from './pages/Login';
import { Register } from './pages/Register';
import { EnConstruccion } from './pages/EnConstruccion';
import { NotFound } from './pages/NotFound';

/**
 * Las cuatro secciones de Traza (Inicio, Stock, Alertas, Compras) todavia
 * muestran la misma pantalla vacia: se construyen en F4a y F4b.
 */
export default function App() {
  return (
    <BrowserRouter>
      <AuthProvider>
        <Routes>
          <Route path="/login" element={<Login />} />
          <Route path="/registro" element={<Register />} />

          <Route element={<PrivateRoute />}>
            <Route element={<Layout />}>
              <Route path="/" element={<EnConstruccion seccion="Inicio" />} />
              <Route path="/stock" element={<EnConstruccion seccion="Stock" />} />
              <Route path="/alertas" element={<EnConstruccion seccion="Alertas" />} />
              <Route path="/compras" element={<EnConstruccion seccion="Compras" />} />
            </Route>
          </Route>

          <Route path="*" element={<NotFound />} />
        </Routes>
      </AuthProvider>
    </BrowserRouter>
  );
}
