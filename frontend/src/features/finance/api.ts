import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { z } from 'zod'
import { http } from '../../lib/http'
import type { TransactionType } from './categories'

const userSchema = z.object({
  id: z.string(),
  name: z.string(),
  email: z.string(),
  salary: z.number(),
})

const categorySchema = z.object({
  id: z.string(),
  type: z.enum(['INCOME', 'EXPENSE']),
  name: z.string(),
  color: z.string(),
  custom: z.boolean(),
})

const transactionSchema = z.object({
  id: z.string(),
  type: z.enum(['INCOME', 'EXPENSE']),
  categoryId: z.string(),
  categoryName: z.string(),
  categoryColor: z.string(),
  description: z.string(),
  amount: z.number(),
  date: z.string(),
  // Padrão falso: o front publicado antes da API nova continua lendo a resposta antiga.
  recurring: z.boolean().default(false),
})

const summarySchema = z.object({
  month: z.string(),
  salary: z.number(),
  extraIncome: z.number(),
  totalIncome: z.number(),
  totalExpenses: z.number(),
  balance: z.number(),
  // Aportes menos resgates do guardado no mês, já fora do saldo. Padrão 0 para a API antiga.
  saved: z.number().default(0),
  byCategory: z.array(
    z.object({
      categoryId: z.string(),
      name: z.string(),
      color: z.string(),
      total: z.number(),
      percent: z.number(),
    }),
  ),
})

export type Category = z.infer<typeof categorySchema>
export type Transaction = z.infer<typeof transactionSchema>
export type MonthlySummary = z.infer<typeof summarySchema>

export type NewTransaction = {
  type: TransactionType
  categoryId: string
  description: string
  amount: number
  date: string
  recurring: boolean
}

/** Alcance da exclusão de um lançamento recorrente. Sem escopo, exclui só ele. */
export type DeleteScope = 'ONE' | 'FOLLOWING'

export type NewCategory = { type: TransactionType; name: string; color: string }

export type CategoryChanges = { id: string; name: string; color: string }

const keys = {
  me: ['me'] as const,
  categories: ['categories'] as const,
  summary: (month: string) => ['summary', month] as const,
  transactions: (month: string) => ['transactions', month] as const,
}

export function useMe() {
  return useQuery({ queryKey: keys.me, queryFn: () => http('/api/me', { schema: userSchema }) })
}

export function useCategories() {
  return useQuery({
    queryKey: keys.categories,
    queryFn: () => http('/api/categories', { schema: z.array(categorySchema) }),
    select: sortByName,
    staleTime: 5 * 60 * 1000,
  })
}

const byName = new Intl.Collator('pt-BR', { sensitivity: 'base', numeric: true })

/** Categorias em ordem alfabética, sem diferenciar maiúsculas e acentos. */
function sortByName(categories: Category[]): Category[] {
  return [...categories].sort((a, b) => byName.compare(a.name, b.name))
}

export function useCreateCategory() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (input: NewCategory) =>
      http('/api/categories', { method: 'POST', body: input, schema: categorySchema }),
    onSuccess: (created) => {
      // Entra no cache na hora: o formulário de lançamento já pode selecioná-la.
      queryClient.setQueryData<Category[]>(keys.categories, (old) => old && [...old, created])
      return queryClient.invalidateQueries({ queryKey: keys.categories })
    },
  })
}

/** Nome e cor aparecem também nos lançamentos e no resumo: invalida tudo. */
function useInvalidateCategories() {
  const queryClient = useQueryClient()
  return () =>
    Promise.all(
      ['categories', 'summary', 'transactions'].map((key) =>
        queryClient.invalidateQueries({ queryKey: [key] }),
      ),
    )
}

export function useUpdateCategory() {
  const invalidate = useInvalidateCategories()
  return useMutation({
    mutationFn: ({ id, ...input }: CategoryChanges) =>
      http(`/api/categories/${id}`, { method: 'PUT', body: input, schema: categorySchema }),
    onSuccess: invalidate,
  })
}

export function useDeleteCategory() {
  const invalidate = useInvalidateCategories()
  return useMutation({
    mutationFn: (id: string) => http(`/api/categories/${id}`, { method: 'DELETE' }),
    onSuccess: invalidate,
  })
}

export function useSummary(month: string) {
  return useQuery({
    queryKey: keys.summary(month),
    queryFn: () => http(`/api/summary?month=${month}`, { schema: summarySchema }),
  })
}

export function useTransactions(month: string) {
  return useQuery({
    queryKey: keys.transactions(month),
    queryFn: () => http(`/api/transactions?month=${month}`, { schema: z.array(transactionSchema) }),
  })
}

/** Qualquer mudança afeta lista, resumo e perfil: invalida os três. */
function useInvalidateFinance() {
  const queryClient = useQueryClient()
  return () =>
    Promise.all(
      ['summary', 'transactions', 'me'].map((key) =>
        queryClient.invalidateQueries({ queryKey: [key] }),
      ),
    )
}

export function useCreateTransaction() {
  const invalidate = useInvalidateFinance()
  return useMutation({
    mutationFn: (input: NewTransaction) =>
      http('/api/transactions', { method: 'POST', body: input, schema: transactionSchema }),
    onSuccess: invalidate,
  })
}

export function useUpdateTransaction() {
  const invalidate = useInvalidateFinance()
  return useMutation({
    mutationFn: ({ id, ...input }: NewTransaction & { id: string }) =>
      http(`/api/transactions/${id}`, { method: 'PUT', body: input, schema: transactionSchema }),
    onSuccess: invalidate,
  })
}

export function useDeleteTransaction() {
  const invalidate = useInvalidateFinance()
  return useMutation({
    mutationFn: ({ id, scope }: { id: string; scope?: DeleteScope }) =>
      http(`/api/transactions/${id}${scope ? `?scope=${scope}` : ''}`, { method: 'DELETE' }),
    onSuccess: invalidate,
  })
}

export function useUpdateSalary() {
  const invalidate = useInvalidateFinance()
  return useMutation({
    mutationFn: (salary: number) =>
      http('/api/me/salary', { method: 'PUT', body: { salary }, schema: userSchema }),
    onSuccess: invalidate,
  })
}
