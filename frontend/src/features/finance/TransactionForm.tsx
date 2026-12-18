import { zodResolver } from '@hookform/resolvers/zod'
import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { z } from 'zod'
import { Button, Field, inputClass } from '../../components'
import { ApiError } from '../../lib/http'
import { todayIso } from '../../lib/money'
import { amountField, parseAmount } from './amount'
import { useCategories, useCreateTransaction } from './api'
import type { TransactionType } from './categories'

const schema = z.object({
  description: z.string().trim().min(1, 'Informe a descrição').max(120, 'Descrição muito longa'),
  amount: amountField({ allowZero: false, label: 'um valor' }),
  categoryId: z.string().min(1, 'Escolha a categoria'),
  date: z.string().min(1, 'Informe a data'),
})

type FormValues = z.infer<typeof schema>

export function TransactionForm({
  type,
  onNewCategory,
}: {
  type: TransactionType
  onNewCategory: () => void
}) {
  const create = useCreateTransaction()
  const categories = useCategories()
  const options = (categories.data ?? []).filter((c) => c.type === type)
  const [saved, setSaved] = useState(false)
  const isExpense = type === 'EXPENSE'
  const {
    register,
    handleSubmit,
    reset,
    setError,
    formState: { errors, isSubmitting },
  } = useForm<FormValues>({
    resolver: zodResolver(schema),
    defaultValues: { description: '', amount: '', categoryId: '', date: todayIso() },
  })

  const onSubmit = handleSubmit(async (values) => {
    setSaved(false)
    try {
      await create.mutateAsync({ ...values, type, amount: parseAmount(values.amount) ?? 0 })
      reset({ description: '', amount: '', categoryId: values.categoryId, date: values.date })
      setSaved(true)
    } catch (error) {
      if (!(error instanceof ApiError)) throw error
      const fields = Object.entries(error.fieldErrors)
      fields.forEach(([name, message]) => setError(name as keyof FormValues, { message }))
      if (fields.length === 0) setError('root', { message: error.message })
    }
  })

  const prefix = isExpense ? 'expense' : 'income'
  return (
    <form
      onSubmit={onSubmit}
      noValidate
      aria-label={isExpense ? 'Novo gasto' : 'Nova entrada'}
      className="space-y-4"
    >
      <Field
        label="Descrição"
        htmlFor={`${prefix}-description`}
        error={errors.description?.message}
      >
        <input
          id={`${prefix}-description`}
          placeholder={isExpense ? 'Ex.: mercado' : 'Ex.: projeto freelance'}
          className={inputClass}
          aria-invalid={!!errors.description}
          {...register('description')}
        />
      </Field>
      <div className="grid grid-cols-2 gap-3">
        <Field label="Valor (R$)" htmlFor={`${prefix}-amount`} error={errors.amount?.message}>
          <input
            id={`${prefix}-amount`}
            inputMode="decimal"
            placeholder="0,00"
            className={inputClass}
            aria-invalid={!!errors.amount}
            {...register('amount')}
          />
        </Field>
        <Field label="Data" htmlFor={`${prefix}-date`} error={errors.date?.message}>
          <input
            id={`${prefix}-date`}
            type="date"
            className={inputClass}
            aria-invalid={!!errors.date}
            {...register('date')}
          />
        </Field>
      </div>
      <Field label="Categoria" htmlFor={`${prefix}-category`} error={errors.categoryId?.message}>
        <select
          id={`${prefix}-category`}
          className={inputClass}
          aria-invalid={!!errors.categoryId}
          {...register('categoryId')}
        >
          <option value="">{categories.isPending ? 'Carregando...' : 'Escolha...'}</option>
          {options.map((c) => (
            <option key={c.id} value={c.id}>
              {c.name}
            </option>
          ))}
        </select>
        <button
          type="button"
          onClick={onNewCategory}
          className="text-xs font-medium text-indigo-600 hover:underline"
        >
          + Nova categoria
        </button>
      </Field>
      {errors.root && (
        <p role="alert" className="text-sm text-rose-600">
          {errors.root.message}
        </p>
      )}
      {saved && (
        <p role="status" className="text-sm text-emerald-700">
          {isExpense ? 'Gasto adicionado.' : 'Entrada adicionada.'}
        </p>
      )}
      <Button
        type="submit"
        disabled={isSubmitting}
        className={`w-full ${isExpense ? '' : 'bg-emerald-600 hover:bg-emerald-700'}`}
      >
        {isSubmitting ? 'Salvando...' : isExpense ? 'Adicionar gasto' : 'Adicionar entrada'}
      </Button>
    </form>
  )
}
