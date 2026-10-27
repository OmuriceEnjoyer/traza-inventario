// Los tipos del dominio se completan en el siguiente bloque de la F4a, cuando
// se escriba la capa de api/ y los hooks. Por ahora estan los que ya usan los
// componentes de UI.

/** Los 3 colores de la tabla Stock (D1). La palabra la manda la API. */
export type EstadoStock = 'BIEN' | 'QUEDA_POCO' | 'STOCK_BAJO';

/** Urgencia de un vencimiento, tal como la calcula el backend. */
export type Nivel = 'ROJO' | 'AMBAR' | 'VERDE' | 'NEUTRO';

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
