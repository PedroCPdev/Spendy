import { useState } from 'react'
import { Button, Modal, SecondaryButton } from '../../components'
import { currentMonth, formatMoney } from '../../lib/money'
import { BoxForm } from './BoxForm'
import { MovementForm } from './MovementForm'
import { MovementList } from './MovementList'
import { boxLabel, formatRate, useBoxes, useDeleteBox, useSavingsOptions } from './api'
import type { Box, SavingsOption } from './api'
import { boxColor } from './colors'
import { balanceAt } from './projection'

/** Aba "Guardado": caixinhas com o saldo do mês, aporte ou resgate e os movimentos. */
export function SavingsPanel() {
  const boxes = useBoxes()
  const options = useSavingsOptions()
  const [adding, setAdding] = useState(false)
  const [editing, setEditing] = useState<Box | null>(null)
  const [deleting, setDeleting] = useState<Box | null>(null)

  if (boxes.isPending) return <p className="text-sm text-slate-500">Carregando...</p>
  if (boxes.isError)
    return (
      <p role="alert" className="text-sm text-rose-600 dark:text-rose-400">
        Não foi possível carregar o guardado.
      </p>
    )

  const items = boxes.data
  const month = currentMonth()
  const movements = items.flatMap((b) => b.movements).sort((a, b) => b.date.localeCompare(a.date))
  const names = new Map(items.map((b) => [b.id, boxLabel(b, options.data)]))

  return (
    <div className="space-y-6">
      <section aria-labelledby="boxes-title" className="space-y-2">
        <h3 id="boxes-title" className="text-sm font-semibold text-slate-900">
          Caixinhas
        </h3>
        {items.length === 0 ? (
          <p className="text-sm text-slate-500">Nenhuma caixinha ainda.</p>
        ) : (
          <ul aria-label="Caixinhas" className="divide-y divide-slate-100">
            {items.map((box, i) => (
              <BoxRow
                key={box.id}
                box={box}
                color={boxColor(i)}
                options={options.data}
                balance={balanceAt(box, month)}
                onEdit={() => setEditing(box)}
                onDelete={() => setDeleting(box)}
              />
            ))}
          </ul>
        )}
        <SecondaryButton type="button" className="w-full" onClick={() => setAdding(true)}>
          + Adicionar caixinha
        </SecondaryButton>
      </section>

      <div className="border-t border-slate-200 pt-5">
        {items.length === 0 ? (
          <p className="text-sm text-slate-500">Adicione uma caixinha para registrar aportes.</p>
        ) : (
          // Remonta quando a lista muda: uma caixinha excluída não fica escolhida.
          <MovementForm key={items.map((b) => b.id).join()} boxes={items} names={names} />
        )}
      </div>

      {items.length > 0 && (
        <section aria-labelledby="movements-title" className="space-y-2">
          <h3 id="movements-title" className="text-sm font-semibold text-slate-900">
            Movimentos
          </h3>
          <MovementList items={movements} names={names} />
        </section>
      )}

      {adding && (
        <Modal title="Nova caixinha" onClose={() => setAdding(false)}>
          <BoxForm onDone={() => setAdding(false)} onCancel={() => setAdding(false)} />
        </Modal>
      )}
      {editing && (
        <Modal title="Editar caixinha" onClose={() => setEditing(null)}>
          <BoxForm
            box={editing}
            onDone={() => setEditing(null)}
            onCancel={() => setEditing(null)}
          />
        </Modal>
      )}
      {deleting && (
        <DeleteBox
          box={deleting}
          name={names.get(deleting.id) ?? 'Caixinha'}
          onClose={() => setDeleting(null)}
        />
      )}
    </div>
  )
}

function BoxRow({
  box,
  color,
  options,
  balance,
  onEdit,
  onDelete,
}: {
  box: Box
  color: string
  options: SavingsOption[] | undefined
  balance: number
  onEdit: () => void
  onDelete: () => void
}) {
  const name = boxLabel(box, options)
  return (
    <li className="flex items-center gap-2 py-2 text-sm">
      <span className="size-2.5 shrink-0 rounded-full" style={{ backgroundColor: color }} />
      <span className="min-w-0 flex-1">
        <span className="block truncate font-medium text-slate-700">{name}</span>
        <span className="block text-xs text-slate-500">
          {box.annualRate === null ? 'Sem taxa' : formatRate(box.annualRate)}
        </span>
      </span>
      <span className="text-right tabular-nums text-slate-900">{formatMoney(balance)}</span>
      <button
        type="button"
        aria-label={`Editar ${name}`}
        onClick={onEdit}
        className="rounded-md p-2 text-slate-400 sm:px-2 sm:py-1 hover:bg-slate-100 hover:text-indigo-600"
      >
        ✎
      </button>
      <button
        type="button"
        aria-label={`Excluir ${name}`}
        onClick={onDelete}
        className="rounded-md p-2 text-slate-400 sm:px-2 sm:py-1 hover:bg-rose-50 hover:text-rose-600"
      >
        ✕
      </button>
    </li>
  )
}

function DeleteBox({ box, name, onClose }: { box: Box; name: string; onClose: () => void }) {
  const remove = useDeleteBox()
  const count = box.movements.length
  return (
    <Modal title="Excluir caixinha" onClose={onClose}>
      <p className="text-sm text-slate-600">
        Excluir a caixinha <strong className="text-slate-800">"{name}"</strong>?{' '}
        {count === 0
          ? 'Ela não tem aportes nem resgates.'
          : count === 1
            ? 'O movimento dela também será apagado e sairá do saldo do mês.'
            : `Os ${count} movimentos dela também serão apagados e sairão do saldo do mês.`}
      </p>
      {remove.isError && (
        <p role="alert" className="mt-3 text-sm text-rose-600 dark:text-rose-400">
          Não foi possível excluir. Tente de novo.
        </p>
      )}
      <div className="mt-5 flex gap-2">
        <SecondaryButton type="button" className="flex-1" onClick={onClose}>
          Cancelar
        </SecondaryButton>
        <Button
          type="button"
          className="flex-1 bg-rose-600 hover:bg-rose-700"
          disabled={remove.isPending}
          onClick={() => remove.mutate(box.id, { onSuccess: onClose })}
        >
          {remove.isPending ? 'Excluindo...' : 'Excluir'}
        </Button>
      </div>
    </Modal>
  )
}
