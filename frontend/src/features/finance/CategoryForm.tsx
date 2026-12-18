import { zodResolver } from '@hookform/resolvers/zod'
import { useId, useState } from 'react'
import { useForm, useWatch } from 'react-hook-form'
import { z } from 'zod'
import { Button, Field, SecondaryButton, inputClass } from '../../components'
import { ApiError } from '../../lib/http'
import { useCreateCategory, useUpdateCategory } from './api'
import type { Category } from './api'
import { COLOR_PRESETS } from './categories'
import type { TransactionType } from './categories'

const schema = z.object({
  type: z.enum(['EXPENSE', 'INCOME']),
  name: z.string().trim().min(1, 'Informe o nome').max(40, 'Use no máximo 40 caracteres'),
  color: z.string().regex(/^#[0-9a-fA-F]{6}$/, 'Escolha uma cor válida'),
})

type FormValues = z.infer<typeof schema>

/**
 * Cria (sem `category`) ou edita (com `category`) uma categoria.
 * Com `onDone`, roda dentro de uma caixa: chama `onDone` ao salvar em vez de mostrar a mensagem.
 * `type` fixa o tipo e esconde a escolha; na edição o tipo nunca muda.
 */
export function CategoryForm({
  category,
  type,
  onDone,
  onCancel,
}: {
  category?: Category
  type?: TransactionType
  onDone?: (saved: Category) => void
  onCancel?: () => void
}) {
  const create = useCreateCategory()
  const update = useUpdateCategory()
  const nameId = useId()
  const [saved, setSaved] = useState<string | null>(null)
  const fixedType = category?.type ?? type
  const {
    register,
    handleSubmit,
    reset,
    control,
    setValue,
    setError,
    formState: { errors, isSubmitting },
  } = useForm<FormValues>({
    resolver: zodResolver(schema),
    defaultValues: {
      type: fixedType ?? 'EXPENSE',
      name: category?.name ?? '',
      color: category?.color ?? COLOR_PRESETS[0],
    },
  })
  const color = useWatch({ control, name: 'color' })
  const name = useWatch({ control, name: 'name' })

  const onSubmit = handleSubmit(async (values) => {
    setSaved(null)
    const input = { ...values, name: values.name.trim() }
    try {
      const result = category
        ? await update.mutateAsync({ id: category.id, name: input.name, color: input.color })
        : await create.mutateAsync(input)
      if (onDone) return onDone(result)
      reset({ type: values.type, name: '', color: values.color })
      setSaved(result.name)
    } catch (error) {
      if (!(error instanceof ApiError)) throw error
      const fields = Object.entries(error.fieldErrors)
      fields.forEach(([field, message]) => setError(field as keyof FormValues, { message }))
      if (fields.length === 0) setError('root', { message: error.message })
    }
  })

  const idle = category ? 'Salvar alterações' : 'Criar categoria'
  return (
    <form
      onSubmit={onSubmit}
      noValidate
      aria-label={category ? 'Editar categoria' : 'Nova categoria'}
      className="space-y-4"
    >
      {!fixedType && (
        <fieldset className="space-y-1">
          <legend className="text-xs font-medium text-slate-600">Tipo</legend>
          <div className="flex gap-4 text-sm">
            <label className="flex items-center gap-1.5">
              <input type="radio" value="EXPENSE" {...register('type')} /> Gasto
            </label>
            <label className="flex items-center gap-1.5">
              <input type="radio" value="INCOME" {...register('type')} /> Entrada
            </label>
          </div>
        </fieldset>
      )}
      <Field label="Nome" htmlFor={nameId} error={errors.name?.message}>
        <input
          id={nameId}
          placeholder="Ex.: Pet, Academia"
          className={inputClass}
          aria-invalid={!!errors.name}
          {...register('name')}
        />
      </Field>
      <fieldset className="space-y-2">
        <legend className="text-xs font-medium text-slate-600">Cor</legend>
        <div className="grid grid-cols-6 gap-2">
          {COLOR_PRESETS.map((preset) => (
            <button
              key={preset}
              type="button"
              aria-label={`Cor ${preset}`}
              aria-pressed={color.toLowerCase() === preset}
              onClick={() => setValue('color', preset, { shouldValidate: true })}
              className="size-7 rounded-full ring-offset-2 ring-offset-card aria-pressed:ring-2 aria-pressed:ring-slate-700"
              style={{ backgroundColor: preset }}
            />
          ))}
        </div>
        <label className="flex items-center gap-2 text-xs text-slate-600">
          Outra cor
          <input
            type="color"
            aria-label="Escolher outra cor"
            className="h-7 w-10 cursor-pointer rounded border border-slate-300"
            {...register('color')}
          />
        </label>
        {errors.color && (
          <p role="alert" className="text-xs text-rose-600 dark:text-rose-400">
            {errors.color.message}
          </p>
        )}
      </fieldset>
      <p className="flex items-center gap-2 text-sm text-slate-600">
        Prévia:
        <span className="inline-flex items-center gap-1.5 rounded-full bg-slate-100 px-2.5 py-0.5">
          <span className="size-2.5 rounded-full" style={{ backgroundColor: color }} />
          {name.trim() || 'Nova categoria'}
        </span>
      </p>
      {errors.root && (
        <p role="alert" className="text-sm text-rose-600 dark:text-rose-400">
          {errors.root.message}
        </p>
      )}
      {saved && (
        <p role="status" className="text-sm text-emerald-700 dark:text-emerald-400">
          Categoria "{saved}" criada.
        </p>
      )}
      <div className="flex gap-2">
        {onCancel && (
          <SecondaryButton type="button" className="flex-1" onClick={onCancel}>
            Cancelar
          </SecondaryButton>
        )}
        <Button type="submit" className="flex-1" disabled={isSubmitting}>
          {isSubmitting ? 'Salvando...' : idle}
        </Button>
      </div>
    </form>
  )
}
