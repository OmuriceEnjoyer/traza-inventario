function SkeletonBox({ className = '' }: { className?: string }) {
  return <div className={`bg-slate-200 animate-pulse rounded ${className}`} />;
}

export function TableSkeleton({ rows = 6, cols = 5 }: { rows?: number; cols?: number }) {
  return (
    <div className="bg-white rounded-xl border border-slate-200 shadow-sm overflow-hidden">
      <div className="border-b border-slate-100 bg-slate-50 px-4 py-3 flex gap-4">
        {Array.from({ length: cols }).map((_, i) => (
          <SkeletonBox key={i} className="h-3 flex-1" />
        ))}
      </div>
      <div className="divide-y divide-slate-100">
        {Array.from({ length: rows }).map((_, i) => (
          <div key={i} className="px-4 py-3 flex gap-4 items-center">
            {Array.from({ length: cols }).map((_, j) => (
              <SkeletonBox
                key={j}
                className={`h-3 ${j === 0 ? 'w-2/5' : j === cols - 1 ? 'w-16' : 'flex-1'}`}
              />
            ))}
          </div>
        ))}
      </div>
    </div>
  );
}

export function StatCardsSkeleton({ count = 4 }: { count?: number }) {
  return (
    <div className={`grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-${count} gap-4`}>
      {Array.from({ length: count }).map((_, i) => (
        <div key={i} className="bg-white rounded-xl border border-slate-200 shadow-sm p-5 space-y-3">
          <div className="flex items-center justify-between">
            <SkeletonBox className="h-3 w-24" />
            <SkeletonBox className="h-8 w-8 rounded-lg" />
          </div>
          <SkeletonBox className="h-7 w-20" />
          <SkeletonBox className="h-2.5 w-28" />
        </div>
      ))}
    </div>
  );
}

export function DashboardSkeleton() {
  return (
    <div className="space-y-6">
      <div className="space-y-1">
        <SkeletonBox className="h-7 w-40" />
        <SkeletonBox className="h-4 w-64" />
      </div>
      <StatCardsSkeleton count={4} />
      <StatCardsSkeleton count={4} />
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-4">
        <div className="lg:col-span-2 bg-white rounded-xl border border-slate-200 shadow-sm p-5 space-y-4">
          <SkeletonBox className="h-5 w-44" />
          <SkeletonBox className="h-52 w-full rounded-lg" />
        </div>
        <div className="bg-white rounded-xl border border-slate-200 shadow-sm p-5 space-y-4">
          <SkeletonBox className="h-5 w-40" />
          {Array.from({ length: 5 }).map((_, i) => (
            <div key={i} className="flex items-center gap-3">
              <SkeletonBox className="h-3 w-4" />
              <div className="flex-1 space-y-1.5">
                <SkeletonBox className="h-3 w-full" />
                <SkeletonBox className="h-1.5 w-full" />
              </div>
              <SkeletonBox className="h-3 w-10" />
            </div>
          ))}
        </div>
      </div>
    </div>
  );
}
