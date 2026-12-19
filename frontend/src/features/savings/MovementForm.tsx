import { zodResolver } from '@hookform/resolvers/zod'
import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { z } from 'zod'
import { Button, Field, inputClass } from '../../components'
import { ApiError } from '../../lib/http'
import { formatMoney, todayIso } from '../../lib/money'
import { amountField, parseAmount } from '../finance/amount'
import { useAddMovement } from './api'
import type { Movement } from './api'

const schema = z.object({
  amount: amountField({ allowZero: false, label: 'o valor' }),
  date: z.string().min(1, 'Informe a data'),
})
type FormValues = z.infer<typeof schema>

const TYPES: { id: Movement['type']; label: string }[] = [
  { id: 'DEPOSIT', label: 'Aporte' },
  { id: 'WITHDRAWAL', label: 'Resgate' },
]

/** Aporte põe dinheiro na caixinha e tira do saldo do mês; resgate faz o contrário. */
export function MovementForm() {
  const add = useAddMovement()
  const [type, setType] = useState<Movement['type']>('DEPOSIT')
  const [done, setDone] = useState<string | null>(null)
  const {
    register,
    handleSubmit,
    reset,
    setError,
    formState: { errors, isSubmitting },
  } = useForm<FormValues>({
    resolver: zodResolver(schema),
    defaultValues: { amount: '', date: todayIso() },
  })

  const deposit = type === 'DEPOSIT'

  const onSubmit = handleSubmit(async (values) => {
    setDone(null)
    const amount = parseAmount(values.amount) ?? 0
    try {
      await add.mutateAsync({ type, amount, date: values.date })
      reset({ amount: '', date: values.date })
      setDone(`${deposit ? 'Aporte' : 'Resgate'} de ${formatMoney(amount)} registrado.`)
    } catch (error) {
      if (!(error instanceof ApiError)) throw error
      setError(error.fieldErrors.date ? 'date' : 'amount', {
        message: error.fieldErrors.date ?? error.fieldErrors.amount ?? error.message,
      })
    }
  })

  return (
    <form onSubmit={onSubmit} noValidate aria-label="Movimentar guardado" className="space-y-4">
      <div role="radiogroup" aria-label="Tipo de movimento" className="grid grid-cols-2 gap-2">
        {TYPES.map((t) => (
          <button
            key={t.id}
            type="button"
            role="radio"
            aria-checked={type === t.id}
            onClick={() => setType(t.id)}
            className={`rounded-lg py-2 text-sm font-medium ring-1 ${
              type === t.id
                ? 'bg-emerald-50 text-emerald-700 ring-emerald-400 dark:text-emerald-400'
                : 'text-slate-500 ring-slate-200 hover:bg-slate-50'
            }`}
          >
            {t.label}
          </button>
        ))}
      </div>
      <div className="grid grid-cols-2 gap-3">
        <Field label="Valor (R$)" htmlFor="movement-amount" error={errors.amount?.message}>
          <input
            id="movement-amount"
            inputMode="decimal"
            placeholder="0,00"
            className={inputClass}
            aria-invalid={!!errors.amount}
            {...register('amount')}
          />
        </Field>
        <Field label="Data" htmlFor="movement-date" error={errors.date?.message}>
          <input
            id="movement-date"
            type="date"
            className={inputClass}
            aria-invalid={!!errors.date}
            {...register('date')}
          />
        </Field>
      </div>
      <p className="text-xs text-slate-500">
        {deposit
          ? 'Sai do saldo do mês e entra na caixinha.'
          : 'Sai da caixinha e volta para o saldo do mês.'}
      </p>
      {done && (
        <p role="status" className="text-sm text-emerald-700 dark:text-emerald-400">
          {done}
        </p>
      )}
      <Button type="submit" className="w-full" disabled={isSubmitting}>
        {isSubmitting ? 'Salvando...' : deposit ? 'Registrar aporte' : 'Registrar resgate'}
      </Button>
    </form>
  )
}
