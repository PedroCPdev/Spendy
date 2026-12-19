import { zodResolver } from '@hookform/resolvers/zod'
import { useEffect, useState } from 'react'
import { useForm } from 'react-hook-form'
import { z } from 'zod'
import { Button, Field, inputClass } from '../../components'
import { ApiError } from '../../lib/http'
import { amountField, parseAmount } from '../finance/amount'
import { formatRate, useSavings, useSavingsOptions, useUpdateSavings } from './api'
import type { SavingsOptionId } from './api'

const schema = z
  .object({
    amount: amountField({ allowZero: true, label: 'o valor guardado' }),
    monthlyDeposit: z
      .string()
      .refine(
        (raw) => !raw.trim() || parseAmount(raw) !== null,
        'Informe o aporte com até 2 casas',
      ),
    option: z.string().min(1, 'Escolha o investimento'),
    customRate: z.string(),
  })
  .superRefine((values, ctx) => {
    if (values.option !== 'CUSTOM') return
    const rate = parseAmount(values.customRate)
    if (rate === null || rate <= 0 || rate > 100)
      ctx.addIssue({
        code: 'custom',
        path: ['customRate'],
        message: 'Informe a taxa ao ano (entre 0,01 e 100)',
      })
  })
type FormValues = z.infer<typeof schema>

const toText = (value: number | null) => (value ? String(value).replace('.', ',') : '')

export function SavingsForm() {
  const savings = useSavings()
  const options = useSavingsOptions()
  const update = useUpdateSavings()
  const [saved, setSaved] = useState(false)
  const {
    register,
    handleSubmit,
    reset,
    watch,
    setError,
    formState: { errors, isSubmitting },
  } = useForm<FormValues>({
    resolver: zodResolver(schema),
    defaultValues: { amount: '', monthlyDeposit: '', option: '', customRate: '' },
  })

  useEffect(() => {
    if (!savings.data) return
    reset({
      amount: String(savings.data.amount).replace('.', ','),
      monthlyDeposit: toText(savings.data.monthlyDeposit),
      option: savings.data.option,
      customRate: toText(savings.data.customRate),
    })
  }, [savings.data, reset])

  const chosen = options.data?.find((o) => o.id === watch('option'))

  const onSubmit = handleSubmit(async (values) => {
    setSaved(false)
    const custom = values.option === 'CUSTOM'
    try {
      await update.mutateAsync({
        amount: parseAmount(values.amount) ?? 0,
        monthlyDeposit: parseAmount(values.monthlyDeposit) ?? 0,
        option: values.option as SavingsOptionId,
        customRate: custom ? parseAmount(values.customRate) : null,
      })
      setSaved(true)
    } catch (error) {
      if (!(error instanceof ApiError)) throw error
      const field = (['amount', 'monthlyDeposit', 'option', 'customRate'] as const).find(
        (f) => error.fieldErrors[f],
      )
      setError(field ?? 'amount', {
        message: field ? error.fieldErrors[field] : error.message,
      })
    }
  })

  return (
    <form onSubmit={onSubmit} noValidate aria-label="Dinheiro guardado" className="space-y-4">
      <p className="text-sm text-slate-500">
        Quanto você tem guardado hoje e onde está rendendo. A projeção começa neste mês.
      </p>
      <Field label="Valor guardado (R$)" htmlFor="savings-amount" error={errors.amount?.message}>
        <input
          id="savings-amount"
          inputMode="decimal"
          className={inputClass}
          aria-invalid={!!errors.amount}
          {...register('amount')}
        />
      </Field>
      <Field
        label="Aporte mensal (R$, opcional)"
        htmlFor="savings-deposit"
        error={errors.monthlyDeposit?.message}
      >
        <input
          id="savings-deposit"
          inputMode="decimal"
          placeholder="0,00"
          className={inputClass}
          aria-invalid={!!errors.monthlyDeposit}
          {...register('monthlyDeposit')}
        />
      </Field>
      <Field label="Investimento" htmlFor="savings-option" error={errors.option?.message}>
        <select
          id="savings-option"
          className={inputClass}
          aria-invalid={!!errors.option}
          {...register('option')}
        >
          {!options.data && <option value="">Carregando...</option>}
          {options.data?.map((o) => (
            <option key={o.id} value={o.id}>
              {o.annualRate === null ? o.label : `${o.label} · ${formatRate(o.annualRate, true)}`}
            </option>
          ))}
        </select>
        {chosen && <p className="text-xs text-slate-500">{chosen.description}</p>}
      </Field>
      {watch('option') === 'CUSTOM' && (
        <Field label="Taxa ao ano (%)" htmlFor="savings-rate" error={errors.customRate?.message}>
          <input
            id="savings-rate"
            inputMode="decimal"
            placeholder="12,5"
            className={inputClass}
            aria-invalid={!!errors.customRate}
            {...register('customRate')}
          />
        </Field>
      )}
      <p className="text-xs text-slate-400">
        Taxas brutas estimadas para 2027 (Focus de 14/12/2026: Selic de 13,75% caindo para 13%). Sem
        imposto de renda.
      </p>
      {saved && (
        <p role="status" className="text-sm text-emerald-700 dark:text-emerald-400">
          Guardado atualizado.
        </p>
      )}
      <Button type="submit" className="w-full" disabled={isSubmitting}>
        {isSubmitting ? 'Salvando...' : 'Salvar guardado'}
      </Button>
    </form>
  )
}
