import { BrowserRouter, Routes, Route } from 'react-router-dom';
import { AuthProvider } from './contexts/AuthContext';
import { PrivateRoute } from './components/layout/PrivateRoute';
import { Layout } from './components/layout/Layout';
import { Login } from './pages/Login';
import { Register } from './pages/Register';
import { Inicio } from './pages/Inicio';
import { Stock } from './pages/Stock';
import { EnConstruccion } from './pages/EnConstruccion';
import { NotFound } from './pages/NotFound';

/**
 * Inicio y Stock ya son reales (F4a). La pantalla de 3 toques, Alertas y
 * Compras llegan en la F4b.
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
              <Route path="/" element={<Inicio />} />
              <Route path="/stock" element={<Stock />} />
              <Route path="/stock/nuevo" element={<EnConstruccion seccion="Registrar compra" />} />
              <Route path="/stock/usar" element={<EnConstruccion seccion="Registrar uso" />} />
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
