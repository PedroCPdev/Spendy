import { useState } from 'react'
import { Button, Modal, SecondaryButton } from '../../components'
import { dayLabel, formatMoney } from '../../lib/money'
import { useDeleteTransaction } from './api'
import type { DeleteScope, Transaction } from './api'
import { TransactionForm } from './TransactionForm'

/** Agrupa por data mantendo a ordem da API (mais recente primeiro). */
function groupByDay(items: Transaction[]): { date: string; items: Transaction[] }[] {
  const groups: { date: string; items: Transaction[] }[] = []
  for (const t of items) {
    const last = groups.at(-1)
    if (last?.date === t.date) last.items.push(t)
    else groups.push({ date: t.date, items: [t] })
  }
  return groups
}

export function TransactionList({ items }: { items: Transaction[] }) {
  const remove = useDeleteTransaction()
  const [editing, setEditing] = useState<Transaction | null>(null)
  const [deleting, setDeleting] = useState<Transaction | null>(null)
  const close = () => setEditing(null)

  // Recorrente pede o alcance numa caixa; lançamento comum exclui direto.
  const onDelete = (t: Transaction) => (t.recurring ? setDeleting(t) : remove.mutate({ id: t.id }))
  const deleteWith = (scope: DeleteScope) => {
    if (deleting) remove.mutate({ id: deleting.id, scope })
    setDeleting(null)
  }

  return (
    <section
      aria-labelledby="transactions"
      className="rounded-xl border border-slate-200 bg-card p-5"
    >
      <h2 id="transactions" className="text-sm font-semibold text-slate-900">
        Lançamentos
      </h2>
      {remove.isError && (
        <p
          role="alert"
          className="mt-3 rounded-lg bg-rose-50 px-3 py-2 text-sm text-rose-700 dark:text-rose-400"
        >
          Não foi possível excluir o lançamento. Tente de novo.
        </p>
      )}
      {items.length === 0 ? (
        <p className="mt-4 text-sm text-slate-500">Nenhum lançamento neste mês.</p>
      ) : (
        groupByDay(items).map((group) => (
          <div key={group.date} role="group" aria-label={dayLabel(group.date)} className="mt-4">
            <h3 className="border-b border-slate-100 pb-1.5 text-xs font-medium text-slate-500">
              {dayLabel(group.date)}
            </h3>
            <ul className="divide-y divide-slate-100">
              {group.items.map((t) => {
                const income = t.type === 'INCOME'
                return (
                  <li key={t.id} className="flex items-center gap-2 py-2.5 sm:gap-3">
                    <div className="min-w-0 flex-1">
                      <p className="truncate text-sm font-medium text-slate-800">{t.description}</p>
                      <span className="mt-0.5 inline-flex items-center gap-1.5 text-xs text-slate-500">
                        <span
                          className="size-2 rounded-full"
                          style={{ backgroundColor: t.categoryColor }}
                        />
                        {t.categoryName}
                        {t.recurring && (
                          <span className="ml-1 rounded-full bg-indigo-100 px-1.5 py-0.5 text-[11px] font-medium text-indigo-700 dark:text-indigo-300">
                            <span aria-hidden="true">↻ </span>Recorrente
                          </span>
                        )}
                      </span>
                    </div>
                    <span
                      className={`text-sm font-semibold whitespace-nowrap tabular-nums sm:whitespace-normal ${income ? 'text-emerald-600 dark:text-emerald-400' : 'text-rose-600 dark:text-rose-400'}`}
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
                      onClick={() => onDelete(t)}
                      className="-mx-1 rounded-md p-2 text-slate-400 sm:mx-0 sm:px-2 sm:py-1 hover:bg-rose-50 hover:text-rose-600"
                    >
                      ✕
                    </button>
                  </li>
                )
              })}
            </ul>
          </div>
        ))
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
      {deleting && (
        <Modal title="Excluir lançamento recorrente" onClose={() => setDeleting(null)}>
          <p className="text-sm text-slate-600">
            "{deleting.description}" se repete todo mês. O que você quer excluir?
          </p>
          <div className="mt-4 flex flex-col gap-2">
            <SecondaryButton type="button" onClick={() => deleteWith('ONE')}>
              Só este mês
            </SecondaryButton>
            <Button
              type="button"
              className="bg-rose-600 hover:bg-rose-700"
              onClick={() => deleteWith('FOLLOWING')}
            >
              Este e os próximos
            </Button>
          </div>
        </Modal>
      )}
    </section>
  )
}
