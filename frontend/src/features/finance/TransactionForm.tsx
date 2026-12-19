import { zodResolver } from '@hookform/resolvers/zod'
import { useEffect, useId, useState } from 'react'
import { useForm } from 'react-hook-form'
import { z } from 'zod'
import { Button, Field, Modal, SecondaryButton, inputClass } from '../../components'
import { ApiError } from '../../lib/http'
import { todayIso } from '../../lib/money'
import { amountField, parseAmount } from './amount'
import { useCategories, useCreateTransaction, useUpdateTransaction } from './api'
import type { Transaction } from './api'
import { CategoryForm } from './CategoryForm'
import type { TransactionType } from './categories'

const schema = z.object({
  description: z.string().trim().min(1, 'Informe a descrição').max(120, 'Descrição muito longa'),
  amount: amountField({ allowZero: false, label: 'um valor' }),
  categoryId: z.string().min(1, 'Escolha a categoria'),
  date: z.string().min(1, 'Informe a data'),
  recurring: z.boolean(),
})

type FormValues = z.infer<typeof schema>

/**
 * Cria (sem `transaction`) ou edita (com `transaction`) um lançamento.
 * Na edição, `onDone` fecha a caixa depois de salvar; o tipo do lançamento não muda.
 */
export function TransactionForm({
  type,
  transaction,
  onDone,
  onCancel,
}: {
  type: TransactionType
  transaction?: Transaction
  onDone?: () => void
  onCancel?: () => void
}) {
  const create = useCreateTransaction()
  const update = useUpdateTransaction()
  const categories = useCategories()
  const options = (categories.data ?? []).filter((c) => c.type === type)
  const [saved, setSaved] = useState(false)
  const [creatingCategory, setCreatingCategory] = useState(false)
  const [createdCategoryId, setCreatedCategoryId] = useState<string | null>(null)
  const prefix = useId()
  const isExpense = type === 'EXPENSE'
  const {
    register,
    handleSubmit,
    reset,
    setValue,
    setError,
    formState: { errors, isSubmitting },
  } = useForm<FormValues>({
    resolver: zodResolver(schema),
    defaultValues: transaction
      ? {
          description: transaction.description,
          amount: String(transaction.amount).replace('.', ','),
          categoryId: transaction.categoryId,
          date: transaction.date,
          recurring: transaction.recurring,
        }
      : { description: '', amount: '', categoryId: '', date: todayIso(), recurring: false },
  })

  // A categoria criada na caixa só pode ser selecionada depois que a opção existir no <select>.
  useEffect(() => {
    if (createdCategoryId && options.some((c) => c.id === createdCategoryId)) {
      setValue('categoryId', createdCategoryId, { shouldValidate: true })
      setCreatedCategoryId(null)
    }
  }, [createdCategoryId, options, setValue])

  const onSubmit = handleSubmit(async (values) => {
    setSaved(false)
    const input = { ...values, type, amount: parseAmount(values.amount) ?? 0 }
    try {
      if (transaction) {
        await update.mutateAsync({ ...input, id: transaction.id })
        onDone?.()
        return
      }
      await create.mutateAsync(input)
      reset({
        description: '',
        amount: '',
        categoryId: values.categoryId,
        date: values.date,
        recurring: false,
      })
      setSaved(true)
    } catch (error) {
      if (!(error instanceof ApiError)) throw error
      const fields = Object.entries(error.fieldErrors)
      fields.forEach(([name, message]) => setError(name as keyof FormValues, { message }))
      if (fields.length === 0) setError('root', { message: error.message })
    }
  })

  const label = transaction ? 'Editar lançamento' : isExpense ? 'Novo gasto' : 'Nova entrada'
  const idle = transaction
    ? 'Salvar alterações'
    : isExpense
      ? 'Adicionar gasto'
      : 'Adicionar entrada'
  return (
    <>
      <form onSubmit={onSubmit} noValidate aria-label={label} className="space-y-4">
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
            onClick={() => setCreatingCategory(true)}
            className="text-xs font-medium text-indigo-600 dark:text-indigo-400 hover:underline"
          >
            + Nova categoria
          </button>
        </Field>
        <div>
          <label className="flex items-center gap-2 text-sm text-slate-700">
            <input
              type="checkbox"
              className="size-4 rounded accent-indigo-600"
              {...register('recurring')}
            />
            Repetir todo mês
          </label>
          <p className="mt-1 text-xs text-slate-500">
            {transaction?.recurring
              ? 'Mudanças valem para este mês e os próximos. Desmarque para parar de repetir.'
              : 'Aparece de novo nos próximos meses até você desmarcar.'}
          </p>
        </div>
        {errors.root && (
          <p role="alert" className="text-sm text-rose-600 dark:text-rose-400">
            {errors.root.message}
          </p>
        )}
        {saved && (
          <p role="status" className="text-sm text-emerald-700 dark:text-emerald-400">
            {isExpense ? 'Gasto adicionado.' : 'Entrada adicionada.'}
          </p>
        )}
        <div className="flex gap-2">
          {onCancel && (
            <SecondaryButton type="button" className="flex-1" onClick={onCancel}>
              Cancelar
            </SecondaryButton>
          )}
          <Button
            type="submit"
            disabled={isSubmitting}
            className={`flex-1 ${isExpense ? '' : 'bg-emerald-600 hover:bg-emerald-700'}`}
          >
            {isSubmitting ? 'Salvando...' : idle}
          </Button>
        </div>
      </form>
      {/* Fora do <form>: o submit da caixa não pode borbulhar para o lançamento. */}
      {creatingCategory && (
        <Modal
          title={isExpense ? 'Nova categoria de gasto' : 'Nova categoria de entrada'}
          onClose={() => setCreatingCategory(false)}
        >
          <CategoryForm
            type={type}
            onDone={(created) => {
              setCreatedCategoryId(created.id)
              setCreatingCategory(false)
            }}
            onCancel={() => setCreatingCategory(false)}
          />
        </Modal>
      )}
    </>
  )
}
