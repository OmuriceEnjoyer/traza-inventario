export function LoadingSpinner({ label = 'Cargando…' }: { label?: string }) {
  return (
    <div className="flex items-center justify-center gap-3 py-10 text-tinta-sue" role="status">
      <span className="h-5 w-5 animate-spin rounded-full border-2 border-borde border-t-acento-fuerte" />
      <span className="text-sm">{label}</span>
    </div>
  );
}
