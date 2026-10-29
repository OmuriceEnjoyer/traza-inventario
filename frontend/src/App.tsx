import { BrowserRouter, Routes, Route } from 'react-router-dom';
import { AuthProvider } from './contexts/AuthContext';
import { PrivateRoute } from './components/layout/PrivateRoute';
import { Layout } from './components/layout/Layout';
import { Login } from './pages/Login';
import { Register } from './pages/Register';
import { Inicio } from './pages/Inicio';
import { Stock } from './pages/Stock';
import { Registrar } from './pages/Registrar';
import { Alertas } from './pages/Alertas';
import { Compras } from './pages/Compras';
import { InsumoDetalle } from './pages/InsumoDetalle';
import { Usuarios } from './pages/Usuarios';
import { Historial } from './pages/Historial';
import { NotFound } from './pages/NotFound';

/**
 * Inicio y Stock son de la F4a; el registro en 3 toques, Alertas, Compras y el
 * detalle de insumo, de la F4b.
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
              <Route path="/stock/:id" element={<InsumoDetalle />} />
              <Route path="/stock/nuevo" element={<Registrar modo="compra" />} />
              <Route path="/stock/usar" element={<Registrar modo="uso" />} />
              <Route path="/alertas" element={<Alertas />} />
              <Route path="/compras" element={<Compras />} />
              {/* Fuera de la barra: son de la cuenta, no del dia a dia. */}
              <Route path="/usuarios" element={<Usuarios />} />
              <Route path="/historial" element={<Historial />} />
            </Route>
          </Route>

          <Route path="*" element={<NotFound />} />
        </Routes>
      </AuthProvider>
    </BrowserRouter>
  );
}
