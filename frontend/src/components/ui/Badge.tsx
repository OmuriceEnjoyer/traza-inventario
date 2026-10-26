type StockStatus = 'DISPONIBLE' | 'BAJO' | 'AGOTADO';

const config: Record<StockStatus, { label: string; className: string }> = {
  DISPONIBLE: { label: 'Disponible',  className: 'bg-green-100 text-green-700' },
  BAJO:       { label: 'Stock Bajo',  className: 'bg-yellow-100 text-yellow-700' },
  AGOTADO:    { label: 'Agotado',     className: 'bg-red-100 text-red-700' },
};

export function StockBadge({ status }: { status: StockStatus }) {
  const { label, className } = config[status] ?? config.DISPONIBLE;
  return (
    <span className={`inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-medium ${className}`}>
      {label}
    </span>
  );
}
