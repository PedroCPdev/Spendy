import { useState } from 'react'
import { Button, Modal, SecondaryButton } from '../../components'
import { useCategories, useDeleteCategory } from './api'
import type { Category } from './api'
import { CategoryForm } from './CategoryForm'

/** Aba Categoria: criar, e editar ou excluir as categorias próprias em caixas. */
export function CategoryManager() {
  const categories = useCategories()
  const [editing, setEditing] = useState<Category | null>(null)
  const [deleting, setDeleting] = useState<Category | null>(null)
  const custom = (categories.data ?? []).filter((c) => c.custom)

  return (
    <div className="space-y-6">
      <CategoryForm />

      <section aria-labelledby="my-categories">
        <h3 id="my-categories" className="text-xs font-medium text-slate-600">
          Minhas categorias
        </h3>
        {custom.length === 0 ? (
          <p className="mt-2 text-xs text-slate-500">Você ainda não criou categorias.</p>
        ) : (
          <ul className="mt-2 divide-y divide-slate-100">
            {custom.map((c) => (
              <li key={c.id} className="flex items-center gap-2 py-1.5 text-sm text-slate-700">
                <span className="size-2.5 rounded-full" style={{ backgroundColor: c.color }} />
                <span className="min-w-0 flex-1 truncate">
                  {c.name}
                  <span className="text-xs text-slate-400">
                    {' '}
                    · {c.type === 'EXPENSE' ? 'gasto' : 'entrada'}
                  </span>
                </span>
                <button
                  type="button"
                  aria-label={`Editar ${c.name}`}
                  onClick={() => setEditing(c)}
                  className="rounded-md p-2 text-slate-400 sm:px-2 sm:py-1 hover:bg-slate-100 hover:text-indigo-600"
                >
                  ✎
                </button>
                <button
                  type="button"
                  aria-label={`Excluir ${c.name}`}
                  onClick={() => setDeleting(c)}
                  className="rounded-md p-2 text-slate-400 sm:px-2 sm:py-1 hover:bg-rose-50 hover:text-rose-600"
                >
                  ✕
                </button>
              </li>
            ))}
          </ul>
        )}
      </section>

      {editing && (
        <Modal title="Editar categoria" onClose={() => setEditing(null)}>
          <CategoryForm
            category={editing}
            onDone={() => setEditing(null)}
            onCancel={() => setEditing(null)}
          />
        </Modal>
      )}
      {deleting && <DeleteCategory category={deleting} onClose={() => setDeleting(null)} />}
    </div>
  )
}

function DeleteCategory({ category, onClose }: { category: Category; onClose: () => void }) {
  const remove = useDeleteCategory()
  return (
    <Modal title="Excluir categoria" onClose={onClose}>
      <p className="text-sm text-slate-600">
        Excluir a categoria <strong className="text-slate-800">"{category.name}"</strong>? Os
        lançamentos dela passam para a categoria "Outros".
      </p>
      {remove.isError && (
        <p role="alert" className="mt-3 text-sm text-rose-600 dark:text-rose-400">
          Não foi possível excluir a categoria. Tente de novo.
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
          onClick={() => remove.mutate(category.id, { onSuccess: onClose })}
        >
          {remove.isPending ? 'Excluindo...' : 'Excluir'}
        </Button>
      </div>
    </Modal>
  )
}
