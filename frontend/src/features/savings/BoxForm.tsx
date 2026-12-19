import { zodResolver } from '@hookform/resolvers/zod'
import { useForm } from 'react-hook-form'
import { z } from 'zod'
import { Button, Field, SecondaryButton, inputClass } from '../../components'
import { ApiError } from '../../lib/http'
import { amountField, parseAmount } from '../finance/amount'
import { formatRate, useCreateBox, useSavingsOptions, useUpdateBox } from './api'
import type { Box, SavingsOptionId } from './api'

const schema = z
  .object({
    name: z.string().max(60, 'Use no máximo 60 caracteres'),
    amount: amountField({ allowZero: true, label: 'o valor guardado' }),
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

/** Cria uma caixinha ou, com `box`, edita a existente. O mês de início é definido pela API. */
export function BoxForm({
  box,
  onDone,
  onCancel,
}: {
  box?: Box
  onDone: () => void
  onCancel: () => void
}) {
  const options = useSavingsOptions()
  const create = useCreateBox()
  const update = useUpdateBox()
  const {
    register,
    handleSubmit,
    watch,
    setError,
    formState: { errors, isSubmitting },
  } = useForm<FormValues>({
    resolver: zodResolver(schema),
    defaultValues: box
      ? {
          name: box.name ?? '',
          amount: String(box.amount).replace('.', ','),
          option: box.option,
          customRate: toText(box.customRate),
        }
      : { name: '', amount: '', option: 'NUBANK_CAIXINHA', customRate: '' },
  })

  const chosen = options.data?.find((o) => o.id === watch('option'))

  const onSubmit = handleSubmit(async (values) => {
    const input = {
      name: values.name.trim() || null,
      amount: parseAmount(values.amount) ?? 0,
      option: values.option as SavingsOptionId,
      customRate: values.option === 'CUSTOM' ? parseAmount(values.customRate) : null,
    }
    try {
      if (box) await update.mutateAsync({ id: box.id, ...input })
      else await create.mutateAsync(input)
      onDone()
    } catch (error) {
      if (!(error instanceof ApiError)) throw error
      const field = (['name', 'amount', 'option', 'customRate'] as const).find(
        (f) => error.fieldErrors[f],
      )
      setError(field ?? 'amount', {
        message: field ? error.fieldErrors[field] : error.message,
      })
    }
  })

  return (
    <form
      onSubmit={onSubmit}
      noValidate
      aria-label={box ? 'Editar caixinha' : 'Nova caixinha'}
      className="space-y-4"
    >
      <Field label="Nome (opcional)" htmlFor="box-name" error={errors.name?.message}>
        <input
          id="box-name"
          placeholder="Reserva de emergência"
          className={inputClass}
          aria-invalid={!!errors.name}
          {...register('name')}
        />
      </Field>
      <Field label="Já tinha guardado (R$)" htmlFor="box-amount" error={errors.amount?.message}>
        <input
          id="box-amount"
          inputMode="decimal"
          placeholder="0,00"
          className={inputClass}
          aria-invalid={!!errors.amount}
          {...register('amount')}
        />
      </Field>
      <Field label="Investimento" htmlFor="box-option" error={errors.option?.message}>
        <select
          id="box-option"
          className={inputClass}
          aria-invalid={!!errors.option}
          {...register('option')}
        >
          {!options.data && <option value="NUBANK_CAIXINHA">Carregando...</option>}
          {options.data?.map((o) => (
            <option key={o.id} value={o.id}>
              {o.annualRate === null ? o.label : `${o.label} · ${formatRate(o.annualRate, true)}`}
            </option>
          ))}
        </select>
        {chosen && <p className="text-xs text-slate-500">{chosen.description}</p>}
      </Field>
      {watch('option') === 'CUSTOM' && (
        <Field label="Taxa ao ano (%)" htmlFor="box-rate" error={errors.customRate?.message}>
          <input
            id="box-rate"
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
      <div className="flex gap-2">
        <SecondaryButton type="button" className="flex-1" onClick={onCancel}>
          Cancelar
        </SecondaryButton>
        <Button type="submit" className="flex-1" disabled={isSubmitting}>
          {isSubmitting ? 'Salvando...' : box ? 'Salvar' : 'Adicionar'}
        </Button>
      </div>
    </form>
  )
}
