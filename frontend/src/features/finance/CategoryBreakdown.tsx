import { formatMoney } from '../../lib/money'
import type { MonthlySummary } from './api'

export function CategoryBreakdown({ items }: { items: MonthlySummary['byCategory'] }) {
  return (
    <section
      aria-labelledby="by-category"
      className="rounded-xl border border-slate-200 bg-white p-5"
    >
      <h2 id="by-category" className="text-sm font-semibold text-slate-900">
        Gastos por categoria
      </h2>
      {items.length === 0 ? (
        <p className="mt-4 text-sm text-slate-500">Nenhum gasto neste mês.</p>
      ) : (
        <ul className="mt-4 space-y-3">
          {items.map((item) => (
            <li key={item.categoryId}>
              <div className="flex items-baseline justify-between gap-3 text-sm sm:gap-0">
                <span className="flex min-w-0 items-center gap-2 sm:min-w-auto font-medium text-slate-700">
                  <span
                    className="size-2.5 shrink-0 rounded-full"
                    style={{ backgroundColor: item.color }}
                  />
                  <span className="truncate sm:overflow-visible sm:whitespace-normal">
                    {item.name}
                  </span>
                </span>
                <span className="whitespace-nowrap tabular-nums text-slate-600 sm:whitespace-normal">
                  {formatMoney(item.total)}{' '}
                  <span className="text-xs text-slate-400">
                    ({item.percent.toLocaleString('pt-BR')}%)
                  </span>
                </span>
              </div>
              <div className="mt-1.5 h-2 rounded-full bg-slate-100">
                <div
                  className="h-2 rounded-full"
                  data-testid="category-bar"
                  style={{ width: `${Math.min(item.percent, 100)}%`, backgroundColor: item.color }}
                />
              </div>
            </li>
          ))}
        </ul>
      )}
    </section>
  )
}
