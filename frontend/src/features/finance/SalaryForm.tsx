import { zodResolver } from '@hookform/resolvers/zod'
import { useEffect, useState } from 'react'
import { useForm } from 'react-hook-form'
import { z } from 'zod'
import { Button, Field, inputClass } from '../../components'
import { ApiError } from '../../lib/http'
import { formatMoney } from '../../lib/money'
import { amountField, parseAmount } from './amount'
import { useMe, useUpdateSalary } from './api'

const schema = z.object({ salary: amountField({ allowZero: true, label: 'o salário' }) })
type FormValues = z.infer<typeof schema>

export function SalaryForm() {
  const me = useMe()
  const update = useUpdateSalary()
  const [saved, setSaved] = useState(false)
  const {
    register,
    handleSubmit,
    reset,
    setError,
    formState: { errors, isSubmitting },
  } = useForm<FormValues>({ resolver: zodResolver(schema), defaultValues: { salary: '' } })

  useEffect(() => {
    if (me.data) reset({ salary: String(me.data.salary).replace('.', ',') })
  }, [me.data, reset])

  const onSubmit = handleSubmit(async (values) => {
    setSaved(false)
    try {
      await update.mutateAsync(parseAmount(values.salary) ?? 0)
      setSaved(true)
    } catch (error) {
      if (!(error instanceof ApiError)) throw error
      setError('salary', { message: error.fieldErrors.salary ?? error.message })
    }
  })

  return (
    <form onSubmit={onSubmit} noValidate aria-label="Salário mensal" className="space-y-4">
      <p className="text-sm text-slate-500">
        O salário entra como receita em todos os meses.
        {me.data && (
          <>
            {' '}
            Atual: <strong className="text-slate-700">{formatMoney(me.data.salary)}</strong>
          </>
        )}
      </p>
      <Field label="Salário mensal (R$)" htmlFor="salary" error={errors.salary?.message}>
        <input
          id="salary"
          inputMode="decimal"
          className={inputClass}
          aria-invalid={!!errors.salary}
          {...register('salary')}
        />
      </Field>
      {saved && (
        <p role="status" className="text-sm text-emerald-700 dark:text-emerald-400">
          Salário atualizado.
        </p>
      )}
      <Button type="submit" className="w-full" disabled={isSubmitting}>
        {isSubmitting ? 'Salvando...' : 'Salvar salário'}
      </Button>
    </form>
  )
}
