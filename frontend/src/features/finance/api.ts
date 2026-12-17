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

const transactionSchema = z.object({
  id: z.string(),
  type: z.enum(['INCOME', 'EXPENSE']),
  category: z.string(),
  categoryLabel: z.string(),
  description: z.string(),
  amount: z.number(),
  date: z.string(),
})

const summarySchema = z.object({
  month: z.string(),
  salary: z.number(),
  extraIncome: z.number(),
  totalIncome: z.number(),
  totalExpenses: z.number(),
  balance: z.number(),
  byCategory: z.array(
    z.object({ category: z.string(), label: z.string(), total: z.number(), percent: z.number() }),
  ),
})

export type Transaction = z.infer<typeof transactionSchema>
export type MonthlySummary = z.infer<typeof summarySchema>

export type NewTransaction = {
  type: TransactionType
  category: string
  description: string
  amount: number
  date: string
}

const keys = {
  me: ['me'] as const,
  summary: (month: string) => ['summary', month] as const,
  transactions: (month: string) => ['transactions', month] as const,
}

export function useMe() {
  return useQuery({ queryKey: keys.me, queryFn: () => http('/api/me', { schema: userSchema }) })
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

export function useDeleteTransaction() {
  const invalidate = useInvalidateFinance()
  return useMutation({
    mutationFn: (id: string) => http(`/api/transactions/${id}`, { method: 'DELETE' }),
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
