export type TransactionType = 'INCOME' | 'EXPENSE'

type CategoryInfo = { value: string; label: string; color: string }

export const EXPENSE_CATEGORIES: CategoryInfo[] = [
  { value: 'COMIDA', label: 'Comida', color: 'bg-orange-500' },
  { value: 'TRANSPORTE', label: 'Transporte', color: 'bg-sky-500' },
  { value: 'LAZER', label: 'Lazer', color: 'bg-fuchsia-500' },
  { value: 'EDUCACAO', label: 'Educação', color: 'bg-indigo-500' },
  { value: 'SAUDE', label: 'Saúde', color: 'bg-rose-500' },
  { value: 'MORADIA', label: 'Moradia', color: 'bg-amber-600' },
  { value: 'CONTAS', label: 'Contas', color: 'bg-slate-500' },
  { value: 'COMPRAS', label: 'Compras', color: 'bg-teal-500' },
  { value: 'OUTROS', label: 'Outros', color: 'bg-zinc-400' },
]

export const INCOME_CATEGORIES: CategoryInfo[] = [
  { value: 'FREELANCE', label: 'Freelance', color: 'bg-emerald-500' },
  { value: 'INVESTIMENTOS', label: 'Investimentos', color: 'bg-emerald-600' },
  { value: 'PRESENTE', label: 'Presente', color: 'bg-lime-500' },
  { value: 'REEMBOLSO', label: 'Reembolso', color: 'bg-green-500' },
  { value: 'OUTRAS_ENTRADAS', label: 'Outros', color: 'bg-green-400' },
]

export function categoriesFor(type: TransactionType): CategoryInfo[] {
  return type === 'EXPENSE' ? EXPENSE_CATEGORIES : INCOME_CATEGORIES
}

const ALL = [...EXPENSE_CATEGORIES, ...INCOME_CATEGORIES]

export function categoryColor(value: string): string {
  return ALL.find((c) => c.value === value)?.color ?? 'bg-zinc-400'
}
