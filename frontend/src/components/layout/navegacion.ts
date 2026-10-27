import { Bell, Home, Package, ShoppingBasket } from 'lucide-react';
import type { LucideIcon } from 'lucide-react';

/**
 * Los 4 destinos de Traza, en un solo sitio: los usan la barra lateral de
 * escritorio y la barra inferior de celular. Son los mismos para dueño y
 * encargado (D22, D27).
 */
export interface Destino {
  to: string;
  label: string;
  icon: LucideIcon;
}

export const DESTINOS: Destino[] = [
  { to: '/', label: 'Inicio', icon: Home },
  { to: '/stock', label: 'Stock', icon: Package },
  { to: '/alertas', label: 'Alertas', icon: Bell },
  { to: '/compras', label: 'Compras', icon: ShoppingBasket },
];
