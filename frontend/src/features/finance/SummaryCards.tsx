import { formatMoney } from '../../lib/money'
import type { MonthlySummary } from './api'

type Card = { label: string; value: number; tone: string; hint?: string; wide?: boolean }

/** `saved`: soma dos saldos projetados das caixinhas no fim do mês. O líquido movimentado no mês vem em `summary.saved`. */
export function SummaryCards({ summary, saved }: { summary: MonthlySummary; saved?: number }) {
  const negative = summary.balance < 0
  const cards: Card[] = [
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
      hint: negative
        ? 'Saldo negativo'
        : summary.saved > 0
          ? `Sobra depois de guardar ${formatMoney(summary.saved)}`
          : 'Sobra do mês',
    },
  ]
  if (saved !== undefined)
    cards.push({
      label: 'Guardado',
      value: saved,
      tone: 'text-teal-600 dark:text-teal-400',
      hint:
        summary.saved === 0
          ? 'Com rendimento'
          : `${summary.saved > 0 ? '+' : '−'}${formatMoney(Math.abs(summary.saved))} neste mês`,
      wide: true,
    })

  return (
    <dl
      className={`grid grid-cols-2 gap-3 ${cards.length > 4 ? 'sm:grid-cols-3 2xl:grid-cols-5' : 'lg:grid-cols-4'}`}
    >
      {cards.map((c) => (
        <div
          key={c.label}
          className={`min-w-0 rounded-xl border bg-card p-3 sm:p-4 ${c.wide ? 'col-span-2 sm:col-span-1' : ''} ${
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
