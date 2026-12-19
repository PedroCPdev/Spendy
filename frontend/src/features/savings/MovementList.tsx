import { formatMoney } from '../../lib/money'
import { useDeleteMovement } from './api'
import type { Movement } from './api'

/** "2026-12-19" → "19/12/2026". */
const dateLabel = (iso: string) => iso.split('-').reverse().join('/')

/** Movimentos de todas as caixinhas, cada um com o nome da sua. */
export function MovementList({ items, names }: { items: Movement[]; names: Map<string, string> }) {
  const remove = useDeleteMovement()
  if (items.length === 0)
    return <p className="text-sm text-slate-500">Nenhum aporte ou resgate ainda.</p>

  return (
    <ul aria-label="Movimentos do guardado" className="divide-y divide-slate-100">
      {items.map((m) => {
        const deposit = m.type === 'DEPOSIT'
        const box = names.get(m.boxId) ?? 'Caixinha'
        const name = `${deposit ? 'aporte' : 'resgate'} de ${formatMoney(m.amount)} em ${dateLabel(m.date)}`
        return (
          <li key={m.id} className="flex items-center justify-between gap-3 py-2 text-sm">
            <span className="min-w-0">
              <span className="block font-medium text-slate-700">
                {deposit ? 'Aporte' : 'Resgate'}
              </span>
              <span className="block truncate text-xs text-slate-500">
                {box} · {dateLabel(m.date)}
              </span>
            </span>
            <span className="flex items-center gap-2">
              <span
                className={`tabular-nums ${deposit ? 'text-teal-600 dark:text-teal-400' : 'text-rose-600 dark:text-rose-400'}`}
              >
                {deposit ? '+' : '−'}
                {formatMoney(m.amount)}
              </span>
              <button
                type="button"
                aria-label={`Excluir ${name}`}
                disabled={remove.isPending}
                onClick={() => remove.mutate(m.id)}
                className="rounded-md px-2 py-1 text-slate-400 hover:bg-slate-100 hover:text-rose-600"
              >
                ✕
              </button>
            </span>
          </li>
        )
      })}
    </ul>
  )
}
