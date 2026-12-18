import { formatMoney } from '../../lib/money'
import type { MonthlySummary } from './api'

export function SummaryCards({ summary }: { summary: MonthlySummary }) {
  const negative = summary.balance < 0
  const cards = [
    { label: 'Salário', value: summary.salary, tone: 'text-slate-900' },
    {
      label: 'Total de entradas',
      value: summary.totalIncome,
      tone: 'text-emerald-600 dark:text-emerald-400',
      hint: `inclui ${formatMoney(summary.extraIncome)} extras`,
    },
    {
      label: 'Total gasto',
      value: summary.totalExpenses,
      tone: 'text-rose-600 dark:text-rose-400',
    },
    {
      label: 'Saldo',
      value: summary.balance,
      tone: negative ? 'text-rose-600 dark:text-rose-400' : 'text-indigo-600 dark:text-indigo-400',
      hint: negative ? 'Saldo negativo' : 'Sobra do mês',
    },
  ]

  return (
    <dl className="grid grid-cols-2 gap-3 lg:grid-cols-4">
      {cards.map((c) => (
        <div
          key={c.label}
          className={`min-w-0 rounded-xl border bg-card p-3 sm:p-4 ${
            c.label === 'Saldo' && negative ? 'border-rose-200 bg-rose-50' : 'border-slate-200'
          }`}
        >
          <dt className="text-xs font-medium text-slate-500">{c.label}</dt>
          <dd
            className={`mt-1 text-lg font-semibold break-words tabular-nums sm:break-normal sm:text-xl ${c.tone}`}
          >
            {formatMoney(c.value)}
          </dd>
          {c.hint && <dd className="mt-0.5 text-xs text-slate-500">{c.hint}</dd>}
        </div>
      ))}
    </dl>
  )
}
