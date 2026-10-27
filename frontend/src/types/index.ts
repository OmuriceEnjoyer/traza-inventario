// Los tipos del dominio de Traza (Insumo, Lote, Movimiento, Alerta, Compras)
// se escriben en F4a, cuando exista la API. Aqui solo queda lo de autenticacion.

/** Los dos roles de un restaurante. El encargado no ve montos en soles (D27). */
export type Rol = 'DUENO' | 'ENCARGADO';

export interface AuthUser {
  userId: number;
  role: Rol;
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
