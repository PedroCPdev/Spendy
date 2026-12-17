import { formatMoney } from '../../lib/money'
import type { MonthlySummary } from './api'
import { categoryColor } from './categories'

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
            <li key={item.category}>
              <div className="flex items-baseline justify-between text-sm">
                <span className="flex items-center gap-2 font-medium text-slate-700">
                  <span className={`size-2.5 rounded-full ${categoryColor(item.category)}`} />
                  {item.label}
                </span>
                <span className="tabular-nums text-slate-600">
                  {formatMoney(item.total)}{' '}
                  <span className="text-xs text-slate-400">
                    ({item.percent.toLocaleString('pt-BR')}%)
                  </span>
                </span>
              </div>
              <div className="mt-1.5 h-2 rounded-full bg-slate-100">
                <div
                  className={`h-2 rounded-full ${categoryColor(item.category)}`}
                  style={{ width: `${Math.min(item.percent, 100)}%` }}
                />
              </div>
            </li>
          ))}
        </ul>
      )}
    </section>
  )
}
