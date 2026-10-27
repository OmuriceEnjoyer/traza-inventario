/** Hueco gris con la forma de lo que va a llegar: menos salto que un spinner suelto. */
export function Skeleton({ className = '' }: { className?: string }) {
  return <div className={`animate-pulse rounded-lg bg-borde/60 ${className}`} />;
}
