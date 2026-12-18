import { zodResolver } from '@hookform/resolvers/zod'
import { useState } from 'react'
import { useForm, useWatch } from 'react-hook-form'
import { z } from 'zod'
import { Button, Field, inputClass } from '../../components'
import { ApiError } from '../../lib/http'
import { useCategories, useCreateCategory } from './api'
import { COLOR_PRESETS } from './categories'

const schema = z.object({
  type: z.enum(['EXPENSE', 'INCOME']),
  name: z.string().trim().min(1, 'Informe o nome').max(40, 'Use no máximo 40 caracteres'),
  color: z.string().regex(/^#[0-9a-fA-F]{6}$/, 'Escolha uma cor válida'),
})

type FormValues = z.infer<typeof schema>

export function CategoryForm() {
  const categories = useCategories()
  const create = useCreateCategory()
  const [saved, setSaved] = useState<string | null>(null)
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
    defaultValues: { type: 'EXPENSE', name: '', color: COLOR_PRESETS[0] },
  })
  const color = useWatch({ control, name: 'color' })
  const name = useWatch({ control, name: 'name' })
  const custom = (categories.data ?? []).filter((c) => c.custom)

  const onSubmit = handleSubmit(async (values) => {
    setSaved(null)
    try {
      const created = await create.mutateAsync({ ...values, name: values.name.trim() })
      reset({ type: values.type, name: '', color: values.color })
      setSaved(created.name)
    } catch (error) {
      if (!(error instanceof ApiError)) throw error
      const fields = Object.entries(error.fieldErrors)
      fields.forEach(([field, message]) => setError(field as keyof FormValues, { message }))
      if (fields.length === 0) setError('root', { message: error.message })
    }
  })

  return (
    <div className="space-y-6">
      <form onSubmit={onSubmit} noValidate aria-label="Nova categoria" className="space-y-4">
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
        <Field label="Nome" htmlFor="category-name" error={errors.name?.message}>
          <input
            id="category-name"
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
                className="size-7 rounded-full ring-offset-2 aria-pressed:ring-2 aria-pressed:ring-slate-700"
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
            <p role="alert" className="text-xs text-rose-600">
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
          <p role="alert" className="text-sm text-rose-600">
            {errors.root.message}
          </p>
        )}
        {saved && (
          <p role="status" className="text-sm text-emerald-700">
            Categoria "{saved}" criada.
          </p>
        )}
        <Button type="submit" className="w-full" disabled={isSubmitting}>
          {isSubmitting ? 'Salvando...' : 'Criar categoria'}
        </Button>
      </form>

      <section aria-labelledby="my-categories">
        <h3 id="my-categories" className="text-xs font-medium text-slate-600">
          Minhas categorias
        </h3>
        {custom.length === 0 ? (
          <p className="mt-2 text-xs text-slate-500">Você ainda não criou categorias.</p>
        ) : (
          <ul className="mt-2 flex flex-wrap gap-2">
            {custom.map((c) => (
              <li
                key={c.id}
                className="inline-flex items-center gap-1.5 rounded-full bg-slate-100 px-2.5 py-0.5 text-xs text-slate-700"
              >
                <span className="size-2 rounded-full" style={{ backgroundColor: c.color }} />
                {c.name}
                <span className="text-slate-400">
                  · {c.type === 'EXPENSE' ? 'gasto' : 'entrada'}
                </span>
              </li>
            ))}
          </ul>
        )}
      </section>
    </div>
  )
}
