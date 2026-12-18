import { useState } from 'react'
import { Modal } from '../../components'
import { formatMoney, shortDate } from '../../lib/money'
import { useDeleteTransaction } from './api'
import type { Transaction } from './api'
import { TransactionForm } from './TransactionForm'

export function TransactionList({ items }: { items: Transaction[] }) {
  const remove = useDeleteTransaction()
  const [editing, setEditing] = useState<Transaction | null>(null)
  const close = () => setEditing(null)

  return (
    <section
      aria-labelledby="transactions"
      className="rounded-xl border border-slate-200 bg-white p-5"
    >
      <h2 id="transactions" className="text-sm font-semibold text-slate-900">
        Lançamentos
      </h2>
      {remove.isError && (
        <p role="alert" className="mt-3 rounded-lg bg-rose-50 px-3 py-2 text-sm text-rose-700">
          Não foi possível excluir o lançamento. Tente de novo.
        </p>
      )}
      {items.length === 0 ? (
        <p className="mt-4 text-sm text-slate-500">Nenhum lançamento neste mês.</p>
      ) : (
        <ul className="mt-3 divide-y divide-slate-100">
          {items.map((t) => {
            const income = t.type === 'INCOME'
            return (
              <li key={t.id} className="flex items-center gap-2 py-2.5 sm:gap-3">
                <span className="hidden w-11 text-xs tabular-nums text-slate-400 sm:inline">
                  {shortDate(t.date)}
                </span>
                <div className="min-w-0 flex-1">
                  <p className="truncate text-sm font-medium text-slate-800">{t.description}</p>
                  <span className="mt-0.5 inline-flex items-center gap-1.5 text-xs text-slate-500">
                    <span className="tabular-nums text-slate-400 sm:hidden">
                      {shortDate(t.date)} ·
                    </span>
                    <span
                      className="size-2 rounded-full"
                      style={{ backgroundColor: t.categoryColor }}
                    />
                    {t.categoryName}
                  </span>
                </div>
                <span
                  className={`text-sm font-semibold whitespace-nowrap tabular-nums sm:whitespace-normal ${income ? 'text-emerald-600' : 'text-rose-600'}`}
                >
                  {income ? '+' : '−'} {formatMoney(t.amount)}
                </span>
                <button
                  type="button"
                  aria-label={`Editar ${t.description}`}
                  onClick={() => setEditing(t)}
                  className="-mx-1 rounded-md p-2 text-slate-400 sm:mx-0 sm:px-2 sm:py-1 hover:bg-slate-100 hover:text-indigo-600"
                >
                  ✎
                </button>
                <button
                  type="button"
                  aria-label={`Excluir ${t.description}`}
                  disabled={remove.isPending}
                  onClick={() => remove.mutate(t.id)}
                  className="-mx-1 rounded-md p-2 text-slate-400 sm:mx-0 sm:px-2 sm:py-1 hover:bg-rose-50 hover:text-rose-600"
                >
                  ✕
                </button>
              </li>
            )
          })}
        </ul>
      )}
      {editing && (
        <Modal
          title={editing.type === 'EXPENSE' ? 'Editar gasto' : 'Editar entrada'}
          onClose={close}
        >
          <TransactionForm
            type={editing.type}
            transaction={editing}
            onDone={close}
            onCancel={close}
          />
        </Modal>
      )}
    </section>
  )
}
