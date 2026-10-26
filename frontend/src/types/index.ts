// Los tipos del dominio de Traza (Insumo, Lote, Movimiento, Alerta, Compras)
// se escriben en F4a, cuando exista la API. Aqui solo queda lo de autenticacion.

export interface AuthUser {
  userId: number;
  // El backend pasa a DUENO / ENCARGADO en F3.
  role: 'ADMIN' | 'USER';
  empresaId: number;
  username: string;
}

export interface RegisterData {
  username: string;
  firstName: string;
  lastName: string;
  email: string;
  password: string;
  empresaNombre: string;
}
